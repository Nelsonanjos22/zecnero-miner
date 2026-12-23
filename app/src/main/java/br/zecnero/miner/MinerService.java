package br.zecnero.miner;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Serviço em primeiro plano que executa o binário xmrig-zecnero
 * (empacotado como libxmrig.so em jniLibs/arm64-v8a e executado a partir
 * de nativeLibraryDir, que é executável mesmo no Android 10+).
 *
 * Taxa do desenvolvedor: 1% do tempo. Ciclo de 100 min = 99 min para o
 * endereço do usuário + 1 min para Config.DEV_ADDRESS (worker .devfee).
 * A troca é feita reiniciando o processo com outro login -u; o dataset
 * do RandomX (~2,3 GB) é remontado a cada troca, o que leva alguns
 * segundos — por isso o ciclo é longo (100 min), para a perda ser mínima.
 * Se o endereço do desenvolvedor for inválido/placeholder, a taxa é
 * desativada e 100% do tempo minera para o usuário.
 */
public class MinerService extends Service {

    public static final String ACTION_START = "br.zecnero.miner.START";
    public static final String ACTION_STOP = "br.zecnero.miner.STOP";
    public static final String ACTION_REFRESH_LANGUAGE = "br.zecnero.miner.REFRESH_LANGUAGE";
    public static final String EXTRA_ADDRESS = "address";
    public static final String EXTRA_THREADS = "threads";
    public static final String EXTRA_POOL_INDEX = "pool_index";

    private static final String CHANNEL_ID = "mineracao";
    private static final int NOTIF_ID = 1;
    private static final int MAX_LOG_LINES = 60;

    // ---- Estado compartilhado com a tela ----
    public interface Listener { void onStateChanged(); }
    private static volatile Listener listener;
    public static void setListener(Listener l) { listener = l; }

    public static volatile boolean running = false;
    public static volatile boolean devFeePhase = false;
    public static volatile String speed = "-";
    /** Velocidade atual em H/s (0 quando parado/sem leitura). */
    public static volatile double speedValue = 0;
    public static volatile int accepted = 0;
    public static volatile long startedAtMs = 0;
    /** Núcleos e pool da sessão atual (para os cartões da tela). */
    public static volatile int activeThreads = 0;
    public static volatile int activePoolIndex = 0;
    /** true depois que a pool manda o primeiro trabalho da sessão. */
    public static volatile boolean poolConnected = false;

    // Histórico de velocidade (amostras em H/s com horário) para o
    // gráfico e para as médias de 10 s / 60 s / 15 min. Amostra a cada
    // 2 s; 900 amostras cobrem 30 minutos.
    private static final int MAX_SAMPLES = 900;
    private static final ArrayDeque<Double> speedHistory = new ArrayDeque<>();
    private static final ArrayDeque<Long> speedTimes = new ArrayDeque<>();
    private static long lastSampleMs = 0;

    public static synchronized List<Double> speedHistorySnapshot() {
        return new ArrayList<>(speedHistory);
    }

    /** Registra uma amostra da velocidade atual (no máximo a cada 2 s). */
    public static synchronized void recordSample() {
        if (!running || speedValue <= 0) return;
        long now = System.currentTimeMillis();
        if (now - lastSampleMs < 2000) return;
        lastSampleMs = now;
        speedHistory.addLast(speedValue);
        speedTimes.addLast(now);
        while (speedHistory.size() > MAX_SAMPLES) {
            speedHistory.removeFirst();
            speedTimes.removeFirst();
        }
    }

    /**
     * Média de velocidade (H/s) nos últimos {@code seconds} segundos,
     * calculada das amostras coletadas. Retorna -1 se ainda não há
     * amostras na janela.
     */
    public static synchronized double averageSpeed(int seconds) {
        if (speedHistory.isEmpty()) return -1;
        long cutoff = System.currentTimeMillis() - seconds * 1000L;
        double sum = 0;
        int count = 0;
        java.util.Iterator<Double> values = speedHistory.iterator();
        java.util.Iterator<Long> times = speedTimes.iterator();
        while (values.hasNext() && times.hasNext()) {
            double v = values.next();
            long t = times.next();
            if (t >= cutoff) { sum += v; count++; }
        }
        return count == 0 ? -1 : sum / count;
    }
    /** Chave de Strings para o status atual (traduzida na tela/notificação). */
    public static volatile String statusKey = "stopped";
    /** Detalhe extra do status (ex.: mensagem de erro), sem tradução. */
    public static volatile String statusDetail = "";

    public static String statusText(String lang) {
        String base = Strings.t(lang, statusKey);
        return statusDetail == null || statusDetail.isEmpty()
                ? base : base + statusDetail;
    }
    private static final ArrayDeque<String> logLines = new ArrayDeque<>();

    public static synchronized List<String> logSnapshot() {
        return new ArrayList<>(logLines);
    }

    private static synchronized void addLog(String line) {
        logLines.addLast(line);
        while (logLines.size() > MAX_LOG_LINES) logLines.removeFirst();
    }

    private String t(String key) { return Strings.t(this, key); }

    private static void notifyUi() {
        Listener l = listener;
        if (l != null) l.onStateChanged();
    }

    // ---- Instância ----
    private PowerManager.WakeLock wakeLock;
    private volatile Process process;
    private volatile boolean stopRequested = false;
    private Thread workerThread;
    private String userAddress;
    private int threads = 6;
    private Pools.Pool pool = Pools.ALL[0];

    private static final Pattern SPEED_RE =
            Pattern.compile("speed\\s+10s/60s/15m\\s+([0-9.]+)\\s+([0-9.]+|n/a)\\s+([0-9.]+|n/a)");
    private static final Pattern ACCEPTED_RE =
            Pattern.compile("accepted\\s+\\((\\d+)/(\\d+)\\)");

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopMining();
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_REFRESH_LANGUAGE.equals(intent.getAction())) {
            if (running) updateNotification();
            return START_STICKY;
        }
        if (running) return START_STICKY;

        userAddress = intent != null ? intent.getStringExtra(EXTRA_ADDRESS) : null;
        threads = intent != null ? intent.getIntExtra(EXTRA_THREADS, 6) : 6;
        int poolIdx = intent != null ? intent.getIntExtra(EXTRA_POOL_INDEX, 0) : 0;
        if (poolIdx < 0 || poolIdx >= Pools.ALL.length) poolIdx = 0;
        pool = Pools.ALL[poolIdx];

        if (!Config.isValidAddress(userAddress)) {
            statusKey = "invalid_address"; statusDetail = "";
            notifyUi();
            stopSelf();
            return START_NOT_STICKY;
        }

        createChannel();
        Notification notif = buildNotification(t("starting"));
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, notif);
        }

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ZecneroMiner::mineracao");
        wakeLock.setReferenceCounted(false);
        wakeLock.acquire();

        stopRequested = false;
        running = true;
        devFeePhase = false;
        accepted = 0;
        speed = "-";
        speedValue = 0;
        activeThreads = threads;
        activePoolIndex = poolIdx;
        poolConnected = false;
        synchronized (MinerService.class) { speedHistory.clear(); speedTimes.clear(); lastSampleMs = 0; }
        startedAtMs = System.currentTimeMillis();
        statusKey = "mining_you"; statusDetail = "";
        synchronized (MinerService.class) { logLines.clear(); }
        addLog(String.format(t("log_starting"), pool.url, threads));
        if (Config.devFeeEnabled()) {
            addLog(t("log_fee_on"));
        } else {
            addLog(t("log_fee_off"));
        }
        notifyUi();

        workerThread = new Thread(this::runCycle, "miner-worker");
        workerThread.start();
        return START_STICKY;
    }

    /** Alterna entre fase do usuário (99 min) e fase da taxa (1 min). */
    private void runCycle() {
        try {
            while (!stopRequested) {
                devFeePhase = false;
                statusKey = "mining_you"; statusDetail = "";
                notifyUi();
                updateNotification();
                runMiner(userAddress + "." + Config.USER_WORKER,
                        Config.USER_MINUTES * 60_000L);
                if (stopRequested) break;

                if (Config.devFeeEnabled()) {
                    devFeePhase = true;
                    statusKey = "mining_dev"; statusDetail = "";
                    addLog(t("log_dev_minute"));
                    notifyUi();
                    updateNotification();
                    runMiner(Config.DEV_ADDRESS + "." + Config.DEV_WORKER,
                            Config.DEV_MINUTES * 60_000L);
                    if (!stopRequested) addLog(t("log_back"));
                }
            }
        } finally {
            running = false;
            devFeePhase = false;
            speed = "-";
            speedValue = 0;
            poolConnected = false;
            statusKey = "stopped"; statusDetail = "";
            addLog(t("log_stopped"));
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
            stopForeground(STOP_FOREGROUND_REMOVE);
            notifyUi();
            stopSelf();
        }
    }

    /** Executa o xmrig por até durationMs, lendo e interpretando a saída. */
    private void runMiner(String login, long durationMs) {
        File binary = new File(getApplicationInfo().nativeLibraryDir, "libxmrig.so");
        if (!binary.exists()) {
            addLog(t("log_binary_missing"));
            statusKey = "error_binary_missing"; statusDetail = "";
            stopRequested = true;
            notifyUi();
            return;
        }
        List<String> cmd = new ArrayList<>();
        cmd.add(binary.getAbsolutePath());
        cmd.add("-a"); cmd.add("rx/zecnero2");
        cmd.add("-o"); cmd.add(pool.url);
        if (pool.tls) cmd.add("--tls");
        cmd.add("-u"); cmd.add(login);
        cmd.add("-p"); cmd.add("x");
        cmd.add("-t"); cmd.add(String.valueOf(threads));
        cmd.add("--no-color");
        cmd.add("--donate-level=0");

        Process p = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(getFilesDir());
            pb.redirectErrorStream(true);
            p = pb.start();
            process = p;
            final Process proc = p;
            final long deadline = System.currentTimeMillis() + durationMs;

            Thread watchdog = new Thread(() -> {
                while (proc.isAlive() && !stopRequested
                        && System.currentTimeMillis() < deadline) {
                    try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                }
                if (proc.isAlive()) proc.destroy();
            }, "miner-watchdog");
            watchdog.setDaemon(true);
            watchdog.start();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    handleLine(line.trim());
                }
            }
            p.waitFor();
        } catch (Exception e) {
            addLog(t("log_run_error") + e.getMessage());
            statusKey = "error_prefix"; statusDetail = String.valueOf(e.getMessage());
            notifyUi();
            // Evita loop rápido de reinício em caso de erro permanente.
            try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
        } finally {
            if (p != null && p.isAlive()) p.destroyForcibly();
            process = null;
        }
    }

    private void handleLine(String line) {
        if (line.isEmpty()) return;
        if (line.contains("new job")) poolConnected = true;
        Matcher sm = SPEED_RE.matcher(line);
        if (sm.find()) {
            speed = sm.group(1);
            try { speedValue = Double.parseDouble(sm.group(1)); }
            catch (NumberFormatException ignored) {}
            poolConnected = true;
            recordSample();
            updateNotification();
        }
        Matcher am = ACCEPTED_RE.matcher(line);
        if (am.find()) {
            try { accepted = Integer.parseInt(am.group(1)); } catch (NumberFormatException ignored) {}
        }
        addLog(line);
        notifyUi();
    }

    private void stopMining() {
        stopRequested = true;
        Process p = process;
        if (p != null) p.destroy();
        if (workerThread != null) workerThread.interrupt();
    }

    @Override
    public void onDestroy() {
        stopMining();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        running = false;
        super.onDestroy();
    }

    // ---- Notificação ----
    private void createChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, t("notif_channel_name"), NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(t("notif_channel_desc"));
            nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, MinerService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Zecnero Miner")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentIntent(pi)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, t("stop"), stopPi).build())
                .build();
    }

    private void updateNotification() {
        String text = Strings.t(this, devFeePhase ? "mining_dev" : "mining_you")
                + " — " + speed + " H/s";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIF_ID, buildNotification(text));
    }

    public static String elapsedText() {
        if (!running || startedAtMs == 0) return "00:00:00";
        long s = (System.currentTimeMillis() - startedAtMs) / 1000;
        return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
}
