package br.zecnero.miner;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.BatteryManager;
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
 *
 * v1.6:
 * - O tempo de cada fase é contabilizado pelo tempo restante: se o
 *   xmrig cair no meio de uma fase, a mesma fase é retomada pelo tempo
 *   que faltava (com espera crescente entre reinícios). Uma queda
 *   NUNCA antecipa o minuto da taxa de 1%.
 * - Proteção térmica: com a bateria a 45 °C ou mais, a mineração
 *   pausa (processo encerrado) e retoma sozinha abaixo de 40 °C.
 *   O tempo pausado não conta para nenhuma das fases.
 * - Retomada automática: endereço, núcleos, pool e modo leve ficam
 *   salvos; se o Android matar e reiniciar o serviço (Intent nulo,
 *   START_STICKY) ou o celular reiniciar (BootReceiver, se o usuário
 *   ligou a opção), a mineração volta com a última configuração.
 * - Shares aceitos acumulam durante toda a sessão, sem zerar a cada
 *   troca de fase ou reinício do processo.
 * - Alerta (notificação) se a mineração parar inesperadamente ou
 *   pausar por calor.
 */
public class MinerService extends Service {

    public static final String ACTION_START = "br.zecnero.miner.START";
    public static final String ACTION_STOP = "br.zecnero.miner.STOP";
    public static final String ACTION_REFRESH_LANGUAGE = "br.zecnero.miner.REFRESH_LANGUAGE";
    public static final String EXTRA_ADDRESS = "address";
    public static final String EXTRA_THREADS = "threads";
    public static final String EXTRA_POOL_INDEX = "pool_index";
    public static final String EXTRA_LIGHT_MODE = "light_mode";

    // Chaves de SharedPreferences (Strings.PREFS).
    public static final String PREF_MINING_ACTIVE = "mining_active";
    public static final String PREF_BOOT_START = "boot_start";
    public static final String PREF_LIGHT_MODE = "light_mode";
    private static final String PREF_SESSION_SHARES = "session_shares";

    private static final String CHANNEL_ID = "mineracao";
    private static final String ALERT_CHANNEL_ID = "alertas";
    private static final int NOTIF_ID = 1;
    private static final int ALERT_NOTIF_ID = 2;
    private static final int MAX_LOG_LINES = 60;

    /** Pausa por calor a partir desta temperatura da bateria (°C). */
    private static final float TEMP_PAUSE_C = 45f;
    /** Retoma quando a bateria esfriar até esta temperatura (°C). */
    private static final float TEMP_RESUME_C = 40f;

    // ---- Estado compartilhado com a tela ----
    public interface Listener { void onStateChanged(); }
    private static volatile Listener listener;
    public static void setListener(Listener l) { listener = l; }

    public static volatile boolean running = false;
    public static volatile boolean devFeePhase = false;
    public static volatile boolean pausedHeat = false;
    public static volatile String speed = "-";
    /** Velocidade atual em H/s (0 quando parado/sem leitura). */
    public static volatile double speedValue = 0;
    /** Shares aceitos acumulados na sessão (todas as fases). */
    public static volatile int accepted = 0;
    /** Temperatura da bateria em °C (-1 = ainda não lida). */
    public static volatile float batteryTempC = -1f;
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

    /** Lê a temperatura da bateria (°C) do intent sticky do sistema. */
    public static float readBatteryTempC(Context ctx) {
        try {
            Intent battery = ctx.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                int tenths = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
                if (tenths > 0) return tenths / 10f;
            }
        } catch (Exception ignored) {}
        return -1f;
    }

    // ---- Instância ----
    private PowerManager.WakeLock wakeLock;
    private volatile Process process;
    private volatile boolean stopRequested = false;
    private Thread workerThread;
    private String userAddress;
    private int threads = 6;
    private Pools.Pool pool = Pools.ALL[0];
    private boolean lightMode = false;
    /** Shares do processo xmrig atual (para calcular o delta acumulado). */
    private volatile int processAccepted = 0;

    private static final Pattern SPEED_RE =
            Pattern.compile("speed\\s+10s/60s/15m\\s+([0-9.]+)\\s+([0-9.]+|n/a)\\s+([0-9.]+|n/a)");
    private static final Pattern ACCEPTED_RE =
            Pattern.compile("accepted\\s+\\((\\d+)/(\\d+)\\)");

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            prefs().edit().putBoolean(PREF_MINING_ACTIVE, false).apply();
            stopMining();
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_REFRESH_LANGUAGE.equals(intent.getAction())) {
            if (running) updateNotification();
            return START_STICKY;
        }
        if (running) return START_STICKY;

        SharedPreferences prefs = prefs();
        boolean explicit = intent != null && intent.hasExtra(EXTRA_ADDRESS);
        if (explicit) {
            userAddress = intent.getStringExtra(EXTRA_ADDRESS);
            threads = intent.getIntExtra(EXTRA_THREADS, 6);
            int poolIdx = intent.getIntExtra(EXTRA_POOL_INDEX, 0);
            if (poolIdx < 0 || poolIdx >= Pools.ALL.length) poolIdx = 0;
            pool = Pools.ALL[poolIdx];
            lightMode = intent.getBooleanExtra(EXTRA_LIGHT_MODE,
                    prefs.getBoolean(PREF_LIGHT_MODE, false));
            // Salva a configuração para retomada automática (serviço
            // reiniciado pelo Android ou celular reiniciado).
            prefs.edit()
                    .putString("address", userAddress)
                    .putInt("threads_value", threads)
                    .putInt("pool_index", poolIdx)
                    .putBoolean(PREF_LIGHT_MODE, lightMode)
                    .putBoolean(PREF_MINING_ACTIVE, true)
                    .putInt(PREF_SESSION_SHARES, 0)
                    .apply();
            accepted = 0;
        } else {
            // Intent nulo (START_STICKY) ou início pelo boot: relê a
            // última configuração salva, se a mineração estava ativa.
            if (!prefs.getBoolean(PREF_MINING_ACTIVE, false)) {
                stopSelf();
                return START_NOT_STICKY;
            }
            userAddress = prefs.getString("address", null);
            threads = prefs.getInt("threads_value", 6);
            int poolIdx = prefs.getInt("pool_index", 0);
            if (poolIdx < 0 || poolIdx >= Pools.ALL.length) poolIdx = 0;
            pool = Pools.ALL[poolIdx];
            lightMode = prefs.getBoolean(PREF_LIGHT_MODE, false);
            accepted = prefs.getInt(PREF_SESSION_SHARES, 0);
        }

        if (!Config.isValidAddress(userAddress)) {
            statusKey = "invalid_address"; statusDetail = "";
            prefs.edit().putBoolean(PREF_MINING_ACTIVE, false).apply();
            notifyUi();
            stopSelf();
            return START_NOT_STICKY;
        }

        createChannels();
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
        pausedHeat = false;
        processAccepted = 0;
        speed = "-";
        speedValue = 0;
        activeThreads = threads;
        activePoolIndex = poolIndexOf(pool);
        poolConnected = false;
        batteryTempC = readBatteryTempC(this);
        synchronized (MinerService.class) { speedHistory.clear(); speedTimes.clear(); lastSampleMs = 0; }
        startedAtMs = System.currentTimeMillis();
        statusKey = "mining_you"; statusDetail = "";
        synchronized (MinerService.class) { logLines.clear(); }
        addLog(String.format(t("log_starting"), pool.url, threads));
        if (lightMode) addLog(t("log_light_mode"));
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

    private SharedPreferences prefs() {
        return getSharedPreferences(Strings.PREFS, MODE_PRIVATE);
    }

    private static int poolIndexOf(Pools.Pool p) {
        for (int i = 0; i < Pools.ALL.length; i++) {
            if (Pools.ALL[i] == p) return i;
        }
        return 0;
    }

    /**
     * Alterna entre fase do usuário (99 min) e fase da taxa (1 min).
     * Cada fase roda pelo seu tempo restante: quedas e pausas por
     * calor não encurtam nem antecipam fase alguma.
     */
    private void runCycle() {
        try {
            while (!stopRequested) {
                devFeePhase = false;
                statusKey = "mining_you"; statusDetail = "";
                notifyUi();
                updateNotification();
                runPhase(userAddress + "." + Config.USER_WORKER,
                        Config.USER_MINUTES * 60_000L);
                if (stopRequested) break;

                if (Config.devFeeEnabled()) {
                    devFeePhase = true;
                    statusKey = "mining_dev"; statusDetail = "";
                    addLog(t("log_dev_minute"));
                    notifyUi();
                    updateNotification();
                    runPhase(Config.DEV_ADDRESS + "." + Config.DEV_WORKER,
                            Config.DEV_MINUTES * 60_000L);
                    if (!stopRequested) addLog(t("log_back"));
                }
            }
        } finally {
            running = false;
            devFeePhase = false;
            pausedHeat = false;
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

    private enum SegmentResult { COMPLETED, CRASHED, HEAT_PAUSE, STOPPED, FATAL }

    /**
     * Roda uma fase inteira (login + duração), retomando a mesma fase
     * pelo tempo restante após queda do xmrig ou pausa por calor.
     */
    private void runPhase(String login, long durationMs) {
        long remainingMs = durationMs;
        long backoffMs = 5_000L;
        int crashStreak = 0;
        while (!stopRequested && remainingMs > 0) {
            // Não começa (nem retoma) com o aparelho quente demais.
            if (!waitForCoolDown()) return;

            long segmentStart = System.currentTimeMillis();
            SegmentResult result = runMinerSegment(login, remainingMs);
            long elapsed = System.currentTimeMillis() - segmentStart;
            remainingMs -= Math.min(elapsed, remainingMs);

            switch (result) {
                case COMPLETED:
                case STOPPED:
                case FATAL:
                    return;
                case HEAT_PAUSE:
                    // Tempo pausado não conta; waitForCoolDown no topo
                    // do laço segura a retomada até esfriar.
                    crashStreak = 0;
                    break;
                case CRASHED:
                default:
                    if (stopRequested || remainingMs <= 0) return;
                    crashStreak++;
                    // Um segmento que rodou bem por um tempo zera a
                    // espera crescente; quedas seguidas aumentam.
                    if (elapsed > 60_000L) backoffMs = 5_000L;
                    statusKey = "restarting"; statusDetail = "";
                    addLog(String.format(t("log_crash_restart"), backoffMs / 1000));
                    notifyUi();
                    updateNotification();
                    if (crashStreak == 1) {
                        alert(t("alert_stopped_title"), t("alert_stopped_body"));
                    }
                    sleepInterruptibly(backoffMs);
                    backoffMs = Math.min(backoffMs * 2, 60_000L);
                    break;
            }
        }
    }

    /**
     * Se a bateria estiver a TEMP_PAUSE_C ou mais, pausa (status +
     * alerta) e espera esfriar até TEMP_RESUME_C. Retorna false se o
     * usuário pediu para parar durante a espera.
     */
    private boolean waitForCoolDown() {
        float temp = readBatteryTempC(this);
        if (temp > 0) batteryTempC = temp;
        // Histerese: quem pausou por calor só retoma abaixo de
        // TEMP_RESUME_C, não assim que sair de TEMP_PAUSE_C.
        if (temp < TEMP_PAUSE_C && !(pausedHeat && temp > TEMP_RESUME_C)) {
            if (pausedHeat) {
                pausedHeat = false;
                addLog(String.format(t("log_heat_resume"), temp));
                statusKey = devFeePhase ? "mining_dev" : "mining_you";
                statusDetail = "";
                notifyUi();
                updateNotification();
            }
            return !stopRequested;
        }
        boolean firstPause = !pausedHeat;
        pausedHeat = true;
        speed = "-";
        speedValue = 0;
        poolConnected = false;
        statusKey = "paused_heat"; statusDetail = "";
        if (firstPause) {
            addLog(String.format(t("log_heat_pause"), temp));
            alert(t("alert_heat_title"), t("alert_heat_body"));
        }
        notifyUi();
        updateNotification();
        while (!stopRequested) {
            sleepInterruptibly(15_000L);
            temp = readBatteryTempC(this);
            if (temp > 0) batteryTempC = temp;
            notifyUi();
            if (temp > 0 && temp <= TEMP_RESUME_C) break;
            if (temp <= 0) break; // sem leitura: não trava para sempre
        }
        if (stopRequested) return false;
        pausedHeat = false;
        addLog(String.format(t("log_heat_resume"), batteryTempC));
        statusKey = devFeePhase ? "mining_dev" : "mining_you";
        statusDetail = "";
        notifyUi();
        updateNotification();
        return true;
    }

    private void sleepInterruptibly(long ms) {
        long end = System.currentTimeMillis() + ms;
        while (!stopRequested && System.currentTimeMillis() < end) {
            try {
                Thread.sleep(Math.min(1000L, end - System.currentTimeMillis()));
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    /**
     * Executa o xmrig por até durationMs, lendo e interpretando a
     * saída. Distingue fim normal do prazo, queda inesperada, pausa
     * por calor e parada pedida pelo usuário.
     */
    private SegmentResult runMinerSegment(String login, long durationMs) {
        File binary = new File(getApplicationInfo().nativeLibraryDir, "libxmrig.so");
        if (!binary.exists()) {
            addLog(t("log_binary_missing"));
            statusKey = "error_binary_missing"; statusDetail = "";
            stopRequested = true;
            prefs().edit().putBoolean(PREF_MINING_ACTIVE, false).apply();
            notifyUi();
            return SegmentResult.FATAL;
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
        if (lightMode) {
            // Dataset reduzido do RandomX: bem menos RAM (para
            // celulares de 4 GB que fecham o app), bem mais lento.
            cmd.add("--randomx-mode=light");
        }

        processAccepted = 0;
        Process p = null;
        final SegmentResult[] outcome = {SegmentResult.CRASHED};
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(getFilesDir());
            pb.redirectErrorStream(true);
            p = pb.start();
            process = p;
            final Process proc = p;
            final long deadline = System.currentTimeMillis() + durationMs;

            Thread watchdog = new Thread(() -> {
                long lastTempCheck = 0;
                while (proc.isAlive()) {
                    long now = System.currentTimeMillis();
                    if (stopRequested) {
                        outcome[0] = SegmentResult.STOPPED;
                        proc.destroy();
                        return;
                    }
                    if (now >= deadline) {
                        outcome[0] = SegmentResult.COMPLETED;
                        proc.destroy();
                        return;
                    }
                    if (now - lastTempCheck >= 10_000L) {
                        lastTempCheck = now;
                        float temp = readBatteryTempC(MinerService.this);
                        if (temp > 0) batteryTempC = temp;
                        if (temp >= TEMP_PAUSE_C) {
                            outcome[0] = SegmentResult.HEAT_PAUSE;
                            proc.destroy();
                            return;
                        }
                    }
                    try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                }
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
            watchdog.interrupt();
        } catch (Exception e) {
            if (stopRequested) return SegmentResult.STOPPED;
            addLog(t("log_run_error") + e.getMessage());
            statusKey = "error_prefix"; statusDetail = String.valueOf(e.getMessage());
            notifyUi();
            return SegmentResult.CRASHED;
        } finally {
            if (p != null && p.isAlive()) p.destroyForcibly();
            process = null;
            speedValue = 0;
            poolConnected = false;
        }
        if (stopRequested) return SegmentResult.STOPPED;
        return outcome[0];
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
            try {
                int current = Integer.parseInt(am.group(1));
                // Acumula o delta do processo atual no total da
                // sessão: trocar de fase ou reiniciar não zera.
                int delta = current >= processAccepted
                        ? current - processAccepted : current;
                processAccepted = current;
                if (delta > 0) {
                    accepted += delta;
                    prefs().edit().putInt(PREF_SESSION_SHARES, accepted).apply();
                }
            } catch (NumberFormatException ignored) {}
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
        // Não limpa PREF_MINING_ACTIVE aqui: se o Android matar o
        // serviço, a retomada automática precisa saber que estava
        // minerando. Só o botão Parar (ACTION_STOP) limpa a marca.
        stopMining();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        running = false;
        super.onDestroy();
    }

    // ---- Notificações ----
    private void createChannels() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, t("notif_channel_name"), NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(t("notif_channel_desc"));
            nm.createNotificationChannel(ch);
        }
        if (nm.getNotificationChannel(ALERT_CHANNEL_ID) == null) {
            NotificationChannel ch = new NotificationChannel(
                    ALERT_CHANNEL_ID, t("alert_channel_name"),
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription(t("alert_channel_desc"));
            nm.createNotificationChannel(ch);
        }
    }

    private PendingIntent openAppIntent() {
        Intent open = new Intent(this, MainActivity.class);
        return PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification buildNotification(String text) {
        Intent stop = new Intent(this, MinerService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Zecnero Miner")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(openAppIntent())
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, t("stop"), stopPi).build())
                .build();
    }

    private void updateNotification() {
        String text;
        if (pausedHeat) {
            text = t("paused_heat");
        } else if ("restarting".equals(statusKey)) {
            text = t("restarting");
        } else {
            text = Strings.t(this, devFeePhase ? "mining_dev" : "mining_you")
                    + " — " + speed + " H/s";
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIF_ID, buildNotification(text));
    }

    /** Alerta visível quando a mineração para ou pausa por calor. */
    private void alert(String title, String body) {
        Notification n = new Notification.Builder(this, ALERT_CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(openAppIntent())
                .setAutoCancel(true)
                .build();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(ALERT_NOTIF_ID, n);
    }

    public static String elapsedText() {
        if (!running || startedAtMs == 0) return "00:00:00";
        long s = (System.currentTimeMillis() - startedAtMs) / 1000;
        return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
}
