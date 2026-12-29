package br.zecnero.miner;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.util.List;
import java.util.Locale;

/**
 * Tela principal v1.3, parecida com o poster: cabeçalho com ícone Z,
 * cartão HASHRATE com gráfico, THREADS/UPTIME/SHARES, botão laranja,
 * cartão POOL e navegação inferior Miner/Pool/Settings/About.
 * Uma Activity só, com troca de painéis; o serviço de mineração
 * continua rodando ao trocar de aba.
 */
public class MainActivity extends Activity {

    private static final int[] THREAD_OPTIONS = {4, 6, 8};
    private static final int TAB_MINER = 0, TAB_POOL = 1, TAB_SETTINGS = 2, TAB_ABOUT = 3;

    private String lang = "pt";
    private int currentTab = TAB_MINER;
    private int poolIndex = 0;

    private View[] panels;
    private View[] navTabs;
    private ImageView[] navIcons;
    private TextView[] navLabels;

    private TextView subtitleText;
    private TextView feeNotice;
    private TextView feeShortText;
    private TextView languageLabel;
    private Spinner languageSpinner;
    private TextView addressLabel;
    private EditText addressInput;
    private TextView threadsLabel;
    private Spinner threadsSpinner;
    private Button toggleButton;
    private Button updateButton;
    private CheckBox lightModeCheck;
    private TextView lightModeDesc;
    private CheckBox bootCheck;
    private TextView bootDesc;
    private Button batteryOptButton;
    private TextView batteryOptDesc;
    private TextView temperatureText;
    private TextView statusText;
    private TextView speedText;
    private HashrateChartView chart;
    private TextView threadsValue;
    private TextView uptimeValue;
    private TextView sharesValue;
    private View statusDot;
    private TextView speedLabel;
    private TextView threadsCardLabel;
    private TextView uptimeCardLabel;
    private TextView sharesCardLabel;
    private TextView poolCardLabel;
    private View poolDot;
    private TextView poolNameText;
    private TextView poolUrlText;
    private TextView poolStateText;
    private TextView averagesText;
    private TextView poolPingText;
    private TextView payoutText;
    private ProgressBar payoutProgress;
    private Button poolPageButton;
    // Ping da pool exibida (ms; -1 = ainda não medido) e saldo real da
    // pool oficial em ZMR (balance + immature da API pública; -1 = sem
    // leitura). Atualizados em threads de fundo, nunca na UI.
    private volatile long pingMs = -1;
    private volatile int pingPoolIndex = -1;
    private volatile double poolBalanceZmr = -1;
    private volatile String poolBalanceAddress = "";
    private volatile long lastBalanceFetchMs = 0;
    private TextView poolDetailsText;
    private View[] poolOptions;
    private View[] poolChecks;
    private TextView[] poolOptionNames;
    private TextView[] poolTlsTexts;
    private TextView aboutVersionText;
    private TextView aboutIndependentText;
    private TextView aboutCreditsText;
    private TextView aboutWarningsText;
    private TextView independentFooter;
    private ObjectAnimator dotPulse;
    private TextView logLabel;
    private TextView logText;
    private ScrollView logScroll;
    private boolean applyingLanguage = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            MinerService.recordSample();
            refresh();
            handler.postDelayed(this, 1000);
        }
    };
    private final Runnable pingTicker = new Runnable() {
        @Override public void run() {
            measurePing();
            handler.postDelayed(this, 15000);
        }
    };
    private final Runnable balanceTicker = new Runnable() {
        @Override public void run() {
            fetchPoolBalance();
            // A API pública da pool pede no máximo 1 consulta por minuto.
            handler.postDelayed(this, 60000);
        }
    };

    private String t(String key) { return Strings.t(lang, key); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        lang = Strings.currentLang(this);

        panels = new View[]{
                findViewById(R.id.panel_miner), findViewById(R.id.panel_pool),
                findViewById(R.id.panel_settings), findViewById(R.id.panel_about)};
        navTabs = new View[]{
                findViewById(R.id.nav_miner), findViewById(R.id.nav_pool),
                findViewById(R.id.nav_settings), findViewById(R.id.nav_about)};
        navIcons = new ImageView[]{
                findViewById(R.id.nav_miner_icon), findViewById(R.id.nav_pool_icon),
                findViewById(R.id.nav_settings_icon), findViewById(R.id.nav_about_icon)};
        navLabels = new TextView[]{
                findViewById(R.id.nav_miner_label), findViewById(R.id.nav_pool_label),
                findViewById(R.id.nav_settings_label), findViewById(R.id.nav_about_label)};
        for (int i = 0; i < navTabs.length; i++) {
            final int tab = i;
            navTabs[i].setOnClickListener(v -> selectTab(tab));
        }

        subtitleText = findViewById(R.id.subtitle_text);
        feeNotice = findViewById(R.id.fee_notice);
        feeShortText = findViewById(R.id.fee_short_text);
        languageLabel = findViewById(R.id.language_label);
        languageSpinner = findViewById(R.id.language_spinner);
        addressLabel = findViewById(R.id.address_label);
        addressInput = findViewById(R.id.address_input);
        threadsLabel = findViewById(R.id.threads_label);
        threadsSpinner = findViewById(R.id.threads_spinner);
        toggleButton = findViewById(R.id.toggle_button);
        updateButton = findViewById(R.id.update_button);
        lightModeCheck = findViewById(R.id.light_mode_check);
        lightModeDesc = findViewById(R.id.light_mode_desc);
        bootCheck = findViewById(R.id.boot_check);
        bootDesc = findViewById(R.id.boot_desc);
        batteryOptButton = findViewById(R.id.battery_opt_button);
        batteryOptDesc = findViewById(R.id.battery_opt_desc);
        temperatureText = findViewById(R.id.temperature_text);
        ((TextView) findViewById(R.id.version_text))
                .setText("v" + Config.VERSION_NAME);
        statusDot = findViewById(R.id.status_dot);
        speedLabel = findViewById(R.id.speed_label);
        threadsCardLabel = findViewById(R.id.threads_card_label);
        uptimeCardLabel = findViewById(R.id.uptime_card_label);
        sharesCardLabel = findViewById(R.id.shares_card_label);
        statusText = findViewById(R.id.status_text);
        speedText = findViewById(R.id.speed_text);
        chart = findViewById(R.id.hashrate_chart);
        threadsValue = findViewById(R.id.threads_value);
        uptimeValue = findViewById(R.id.uptime_value);
        sharesValue = findViewById(R.id.shares_value);
        poolCardLabel = findViewById(R.id.pool_card_label);
        poolDot = findViewById(R.id.pool_dot);
        poolNameText = findViewById(R.id.pool_name_text);
        poolUrlText = findViewById(R.id.pool_url_text);
        poolStateText = findViewById(R.id.pool_state_text);
        averagesText = findViewById(R.id.averages_text);
        poolPingText = findViewById(R.id.pool_ping_text);
        payoutText = findViewById(R.id.payout_text);
        payoutProgress = findViewById(R.id.payout_progress);
        poolPageButton = findViewById(R.id.pool_page_button);
        poolDetailsText = findViewById(R.id.pool_details_text);
        poolOptions = new View[]{
                findViewById(R.id.pool_option_0), findViewById(R.id.pool_option_1)};
        poolChecks = new View[]{
                findViewById(R.id.pool_check_0), findViewById(R.id.pool_check_1)};
        poolOptionNames = new TextView[]{
                findViewById(R.id.pool_option_name_0), findViewById(R.id.pool_option_name_1)};
        poolTlsTexts = new TextView[]{
                findViewById(R.id.pool_tls_0), findViewById(R.id.pool_tls_1)};
        for (int i = 0; i < poolOptions.length; i++) {
            final int idx = i;
            poolOptions[i].setOnClickListener(v -> {
                if (MinerService.running) return;
                poolIndex = idx;
                getSharedPreferences(Strings.PREFS, MODE_PRIVATE).edit()
                        .putInt("pool_index", poolIndex).apply();
                refresh();
            });
        }
        aboutVersionText = findViewById(R.id.about_version_text);
        aboutIndependentText = findViewById(R.id.about_independent_text);
        aboutCreditsText = findViewById(R.id.about_credits_text);
        aboutWarningsText = findViewById(R.id.about_warnings_text);
        independentFooter = findViewById(R.id.independent_footer);
        logLabel = findViewById(R.id.log_label);
        logText = findViewById(R.id.log_text);
        logScroll = findViewById(R.id.log_scroll);

        SharedPreferences prefs = getSharedPreferences(Strings.PREFS, MODE_PRIVATE);
        addressInput.setText(prefs.getString("address", ""));
        // Modo leve desligado na v1.6: rx/zecnero2 na mainnet exige
        // RandomX rápido com JIT e, em modo leve, não envia shares.
        lightModeCheck.setChecked(false);
        lightModeCheck.setEnabled(false);
        lightModeCheck.setVisibility(View.GONE);
        lightModeDesc.setVisibility(View.GONE);
        prefs.edit().putBoolean(MinerService.PREF_LIGHT_MODE, false).apply();
        bootCheck.setChecked(prefs.getBoolean(MinerService.PREF_BOOT_START, false));
        bootCheck.setOnCheckedChangeListener((v, checked) ->
                getSharedPreferences(Strings.PREFS, MODE_PRIVATE).edit()
                        .putBoolean(MinerService.PREF_BOOT_START, checked).apply());
        batteryOptButton.setOnClickListener(v -> requestIgnoreBatteryOptimization());
        poolIndex = Math.max(0, Math.min(prefs.getInt("pool_index", 0),
                Pools.ALL.length - 1));

        ArrayAdapter<String> langAdapter = new ArrayAdapter<>(this,
                R.layout.spinner_item, Strings.NAMES);
        langAdapter.setDropDownViewResource(R.layout.spinner_dropdown);
        languageSpinner.setAdapter(langAdapter);
        languageSpinner.setSelection(Strings.langIndex(lang));
        languageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                String chosen = Strings.CODES[pos];
                if (applyingLanguage || chosen.equals(lang)) return;
                lang = chosen;
                getSharedPreferences(Strings.PREFS, MODE_PRIVATE).edit()
                        .putString(Strings.PREF_LANG, lang).apply();
                applyTexts();
                // Atualiza a notificação no novo idioma sem reiniciar a mineração.
                if (MinerService.running) {
                    startService(new Intent(MainActivity.this, MinerService.class)
                            .setAction(MinerService.ACTION_REFRESH_LANGUAGE));
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        applyTexts();
        threadsSpinner.setSelection(prefs.getInt("threads_index", 1));
        selectTab(TAB_MINER);

        toggleButton.setOnClickListener(v -> {
            if (MinerService.running || MinerService.stopping) {
                startService(new Intent(this, MinerService.class)
                        .setAction(MinerService.ACTION_STOP));
            } else {
                startMining();
            }
        });
        updateButton.setOnClickListener(v -> checkForUpdate());
        poolPageButton.setOnClickListener(v -> {
            int idx = shownPoolIndex();
            String url;
            if (idx == 1) {
                url = Pools.ALL[1].dashboardUrl;
            } else {
                String address = currentAddress();
                url = Config.isValidAddress(address)
                        ? "https://pool.zecnero.org/miner/" + address
                        : Pools.ALL[0].dashboardUrl;
            }
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        });

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void selectTab(int tab) {
        currentTab = tab;
        for (int i = 0; i < panels.length; i++) {
            panels[i].setVisibility(i == tab ? View.VISIBLE : View.GONE);
            boolean selected = i == tab;
            navTabs[i].setBackgroundResource(selected
                    ? R.drawable.bg_tab_selected : android.R.color.transparent);
            navIcons[i].setColorFilter(selected ? 0xFFF26822 : 0xFFA6A6A6);
            navLabels[i].setTextColor(selected ? 0xFFF26822 : 0xFFA6A6A6);
            navLabels[i].setTypeface(null,
                    selected ? android.graphics.Typeface.BOLD
                             : android.graphics.Typeface.NORMAL);
        }
        refresh();
    }

    /** Aplica todos os textos no idioma atual, preservando seleções. */
    private void applyTexts() {
        applyingLanguage = true;
        int threadsIdx = Math.max(0, threadsSpinner.getSelectedItemPosition());

        navLabels[TAB_MINER].setText(t("nav_miner"));
        navLabels[TAB_POOL].setText(t("nav_pool"));
        navLabels[TAB_SETTINGS].setText(t("nav_settings"));
        navLabels[TAB_ABOUT].setText(t("nav_about"));

        subtitleText.setText(t("subtitle"));
        feeNotice.setText(Config.devFeeEnabled() ? t("fee_on") : t("fee_off"));
        feeShortText.setText(Config.devFeeEnabled() ? t("fee_short") : t("fee_off"));
        languageLabel.setText(t("language"));
        addressLabel.setText(t("address_label"));
        addressInput.setHint(t("address_hint"));
        threadsLabel.setText(t("threads_label"));
        speedLabel.setText(t("speed"));
        threadsCardLabel.setText(t("threads_card"));
        uptimeCardLabel.setText(t("uptime_card"));
        sharesCardLabel.setText(t("shares_card"));
        poolCardLabel.setText(t("pool_label"));
        poolDetailsText.setText(t("pool_details"));
        for (int i = 0; i < Pools.ALL.length && i < poolOptionNames.length; i++) {
            poolOptionNames[i].setText(poolName(i));
            poolTlsTexts[i].setText(Pools.ALL[i].tls ? t("pool_tls") : t("pool_no_tls"));
        }
        aboutVersionText.setText("Zecnero Miner — " + t("version_label")
                + " " + Config.VERSION_NAME);
        aboutIndependentText.setText(t("independent_notice"));
        independentFooter.setText(t("independent_notice"));
        aboutCreditsText.setText(t("about_credits"));
        aboutWarningsText.setText(t("about_warnings"));
        logLabel.setText(t("log"));
        updateButton.setText(t("check_update"));
        lightModeCheck.setText(t("light_mode_label"));
        lightModeDesc.setText(t("light_mode_desc"));
        lightModeCheck.setVisibility(View.GONE);
        lightModeDesc.setVisibility(View.GONE);
        bootCheck.setText(t("boot_label"));
        bootDesc.setText(t("boot_desc"));
        batteryOptDesc.setText(t("battery_opt_desc"));
        poolPageButton.setText(t("view_pool_page"));

        String[] threadLabels = {t("threads_4"), t("threads_6"), t("threads_8")};
        ArrayAdapter<String> threadsAdapter = new ArrayAdapter<>(this,
                R.layout.spinner_item, threadLabels);
        threadsAdapter.setDropDownViewResource(R.layout.spinner_dropdown);
        threadsSpinner.setAdapter(threadsAdapter);
        threadsSpinner.setSelection(Math.min(threadsIdx, threadLabels.length - 1));

        applyingLanguage = false;
        selectTab(currentTab);
    }

    private String poolName(int idx) {
        return idx == 0 ? t("pool_official_name") : t("pool_rabid_name");
    }

    private void startMining() {
        String address = addressInput.getText().toString().trim();
        if (!Config.isValidAddress(address)) {
            Toast.makeText(this, t("toast_invalid"), Toast.LENGTH_LONG).show();
            selectTab(TAB_SETTINGS);
            return;
        }
        int threadsIdx = Math.max(0, Math.min(
                threadsSpinner.getSelectedItemPosition(), THREAD_OPTIONS.length - 1));
        getSharedPreferences(Strings.PREFS, MODE_PRIVATE).edit()
                .putString("address", address)
                .putInt("threads_index", threadsIdx)
                .putInt("pool_index", poolIndex)
                .putBoolean(MinerService.PREF_LIGHT_MODE, false)
                .apply();

        Intent intent = new Intent(this, MinerService.class)
                .setAction(MinerService.ACTION_START)
                .putExtra(MinerService.EXTRA_ADDRESS, address)
                .putExtra(MinerService.EXTRA_THREADS, THREAD_OPTIONS[threadsIdx])
                .putExtra(MinerService.EXTRA_POOL_INDEX, poolIndex)
                .putExtra(MinerService.EXTRA_LIGHT_MODE, false);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    /** Abre a tela do sistema para ignorar a otimização de bateria. */
    private void requestIgnoreBatteryOptimization() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())) {
            Toast.makeText(this, t("battery_opt_done"), Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivity(new Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent(
                        Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception ignored) {}
        }
    }

    private boolean ignoringBatteryOptimization() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    // ---- Verificação de atualização ----
    private void checkForUpdate() {
        if (!Config.updateConfigured()) {
            Toast.makeText(this, t("update_not_configured"), Toast.LENGTH_LONG).show();
            return;
        }
        updateButton.setEnabled(false);
        Toast.makeText(this, t("checking_update"), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String result;
            int remoteCode = -1;
            String remoteName = "";
            String apkUrl = "";
            try {
                HttpURLConnection conn =
                        (HttpURLConnection) new URL(Config.UPDATE_URL).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent",
                        "ZecneroMiner/" + Config.VERSION_NAME + " (Android)");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                // Formato GitHub Releases: tag_name ("v1.4") + assets[] com
                // browser_download_url. O formato antigo (versionCode /
                // versionName / apkUrl) continua aceito por compatibilidade.
                remoteCode = json.optInt("versionCode", -1);
                remoteName = json.optString("tag_name",
                        json.optString("versionName", ""));
                if (remoteName.startsWith("v") || remoteName.startsWith("V")) {
                    remoteName = remoteName.substring(1);
                }
                apkUrl = json.optString("apkUrl", "");
                if (!apkUrl.startsWith("https://")) {
                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject asset = assets.optJSONObject(i);
                            if (asset == null) continue;
                            String assetName = asset.optString("name", "");
                            if (assetName.toLowerCase(Locale.US).endsWith(".apk")) {
                                apkUrl = asset.optString("browser_download_url", "");
                                break;
                            }
                        }
                    }
                }
                if (!apkUrl.startsWith("https://")) {
                    apkUrl = json.optString("html_url", "");
                }
                boolean newer = remoteCode > Config.VERSION_CODE
                        || compareVersions(remoteName, Config.VERSION_NAME) > 0;
                if (remoteName.isEmpty() && remoteCode < 0) {
                    result = "error";
                } else {
                    result = (newer && apkUrl.startsWith("https://"))
                            ? "available" : "latest";
                }
            } catch (Exception e) {
                result = "error";
            }
            final String res = result;
            final String name = remoteName;
            final String url = apkUrl;
            handler.post(() -> {
                updateButton.setEnabled(true);
                if ("available".equals(res)) {
                    new AlertDialog.Builder(this)
                            .setTitle(t("update_available_title"))
                            .setMessage(String.format(t("update_available_body"), name))
                            .setPositiveButton(t("download"), (d, w) ->
                                    startActivity(new Intent(Intent.ACTION_VIEW,
                                            Uri.parse(url))))
                            .setNegativeButton(t("cancel"), null)
                            .show();
                } else if ("latest".equals(res)) {
                    Toast.makeText(this, t("update_latest"), Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, t("update_error"), Toast.LENGTH_LONG).show();
                }
            });
        }, "update-check").start();
    }

    /** Compara versões "x.y.z" numericamente: >0 se a for maior que b. */
    private static int compareVersions(String a, String b) {
        if (a == null || a.isEmpty()) return -1;
        if (b == null || b.isEmpty()) return 1;
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? leadingInt(pa[i]) : 0;
            int vb = i < pb.length ? leadingInt(pb[i]) : 0;
            if (va != vb) return va - vb;
        }
        return 0;
    }

    private static int leadingInt(String part) {
        int value = 0;
        for (int i = 0; i < part.length(); i++) {
            char c = part.charAt(i);
            if (c < '0' || c > '9') break;
            value = value * 10 + (c - '0');
        }
        return value;
    }

    @Override
    protected void onResume() {
        super.onResume();
        MinerService.setListener(() -> handler.post(this::refresh));
        handler.post(ticker);
        handler.post(pingTicker);
        handler.post(balanceTicker);
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        MinerService.setListener(null);
        handler.removeCallbacks(ticker);
        handler.removeCallbacks(pingTicker);
        handler.removeCallbacks(balanceTicker);
    }

    private int shownPoolIndex() {
        return MinerService.running ? MinerService.activePoolIndex : poolIndex;
    }

    private String currentAddress() {
        String address = addressInput == null ? ""
                : addressInput.getText().toString().trim();
        if (!Config.isValidAddress(address)) {
            address = getSharedPreferences(Strings.PREFS, MODE_PRIVATE)
                    .getString("address", "");
        }
        return address == null ? "" : address.trim();
    }

    /** Mede o tempo de conexão TCP até o stratum da pool exibida. */
    private void measurePing() {
        final int idx = shownPoolIndex();
        final Pools.Pool pool = Pools.ALL[idx];
        new Thread(() -> {
            long ms = -1;
            long start = System.nanoTime();
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(pool.host(), pool.port()), 3000);
                ms = (System.nanoTime() - start) / 1_000_000L;
            } catch (Exception ignored) {
                ms = -1;
            }
            pingMs = ms;
            pingPoolIndex = idx;
            handler.post(this::refresh);
        }, "pool-ping").start();
    }

    /**
     * Busca o saldo real do endereço na pool oficial pela API pública
     * documentada em https://pool.zecnero.org/api
     * (GET /api/miner/<endereço>; valores em zatoshis, 1 ZMR = 10^8).
     * Progresso = balance (creditado) + immature (aguardando maturar).
     * Sem leitura confiável, poolBalanceZmr fica -1 e a tela mostra só
     * o mínimo de pagamento, sem inventar número.
     */
    private void fetchPoolBalance() {
        if (shownPoolIndex() != 0) return; // só a pool oficial tem API aqui
        final String address = currentAddress();
        if (!Config.isValidAddress(address)) return;
        long now = System.currentTimeMillis();
        if (now - lastBalanceFetchMs < 60000
                && address.equals(poolBalanceAddress)) return;
        lastBalanceFetchMs = now;
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        "https://pool.zecnero.org/api/miner/" + address)
                        .openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("User-Agent",
                        "ZecneroMiner/" + Config.VERSION_NAME + " (Android)");
                if (conn.getResponseCode() != 200) return;
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject miner = new JSONObject(sb.toString())
                        .optJSONObject("miner");
                if (miner == null) return;
                long balance = miner.optLong("balance", 0);
                long immature = miner.optLong("immature", 0);
                poolBalanceZmr = (balance + immature) / 100_000_000.0;
                poolBalanceAddress = address;
                handler.post(this::refresh);
            } catch (Exception ignored) {
                // Sem internet/erro: mantém a última leitura ou o mínimo.
            }
        }, "pool-balance").start();
    }

    private static String fmtAvg(double v) {
        if (v < 0) return "—";
        return v >= 100 ? String.format(Locale.US, "%,.0f", v)
                        : String.format(Locale.US, "%.1f", v);
    }

    private void refresh() {
        if (toggleButton == null) return;
        boolean running = MinerService.running || MinerService.stopping;
        toggleButton.setText(running ? t("stop") : t("mine"));
        // Minerar: Seam Orange com texto Night. Parar: cartão escuro, borda/texto laranja.
        toggleButton.setBackgroundResource(running
                ? R.drawable.bg_button_stop : R.drawable.bg_button_mine);
        toggleButton.setTextColor(running ? 0xFFF26822 : 0xFF1F1F1F);
        // Ponto de status: laranja pulsante minerando, cinza parado.
        statusDot.setBackgroundResource(running ? R.drawable.dot_on : R.drawable.dot_off);
        if (running && dotPulse == null) {
            dotPulse = ObjectAnimator.ofFloat(statusDot, "alpha", 1f, 0.25f);
            dotPulse.setDuration(700);
            dotPulse.setRepeatMode(ValueAnimator.REVERSE);
            dotPulse.setRepeatCount(ValueAnimator.INFINITE);
            dotPulse.start();
        } else if (!running && dotPulse != null) {
            dotPulse.cancel();
            dotPulse = null;
            statusDot.setAlpha(1f);
        }
        addressInput.setEnabled(!running);
        threadsSpinner.setEnabled(!running);
        lightModeCheck.setEnabled(false);
        lightModeCheck.setVisibility(View.GONE);
        lightModeDesc.setVisibility(View.GONE);
        batteryOptButton.setText(ignoringBatteryOptimization()
                ? t("battery_opt_done") : t("battery_opt_button"));
        float temp = MinerService.running
                ? MinerService.batteryTempC
                : MinerService.readBatteryTempC(this);
        temperatureText.setText(temp > 0
                ? t("temperature_card") + ": "
                        + String.format(Locale.US, t("temperature_value"), temp)
                : t("temperature_card") + ": —");
        temperatureText.setTextColor(temp >= 45f ? 0xFFF26822 : 0xFFA6A6A6);
        for (View option : poolOptions) option.setEnabled(!running);

        statusText.setText(MinerService.statusText(lang));
        double speedValue = MinerService.speedValue;
        if (running && speedValue > 0) {
            speedText.setText(speedValue >= 100
                    ? String.format(Locale.US, "%,.0f", speedValue)
                    : String.format(Locale.US, "%.1f", speedValue));
            speedText.setTextColor(0xFFF2F2F2);
        } else {
            speedText.setText("0");
            speedText.setTextColor(0xFF7A7A7A);
        }
        chart.setSamples(MinerService.speedHistorySnapshot(), !running);
        averagesText.setText(String.format(t("averages"),
                fmtAvg(running ? MinerService.averageSpeed(10) : -1),
                fmtAvg(running ? MinerService.averageSpeed(60) : -1),
                fmtAvg(running ? MinerService.averageSpeed(900) : -1)));

        int threadsIdx = Math.max(0, Math.min(
                threadsSpinner.getSelectedItemPosition(), THREAD_OPTIONS.length - 1));
        threadsValue.setText(String.valueOf(running
                ? MinerService.activeThreads : THREAD_OPTIONS[threadsIdx]));
        uptimeValue.setText(MinerService.elapsedText());
        sharesValue.setText(String.valueOf(MinerService.accepted));

        int shownPool = running ? MinerService.activePoolIndex : poolIndex;
        poolNameText.setText(poolName(shownPool));
        poolUrlText.setText(Pools.ALL[shownPool].url);
        boolean connected = running && MinerService.poolConnected;
        poolDot.setBackgroundResource(connected
                ? R.drawable.dot_green : R.drawable.dot_off);
        poolStateText.setText(connected ? t("connected") : t("disconnected"));
        poolStateText.setTextColor(connected ? 0xFFF26822 : 0xFF7A7A7A);
        poolPingText.setText(pingMs >= 0 && pingPoolIndex == shownPool
                ? String.format(t("ping"), pingMs) : t("ping_unknown"));
        double minPayout = Pools.ALL[shownPool].minPayout;
        boolean hasBalance = shownPool == 0 && poolBalanceZmr >= 0
                && poolBalanceAddress.equals(currentAddress());
        if (hasBalance) {
            payoutText.setText(String.format(t("payout_progress"),
                    String.format(Locale.US, "%.6f", poolBalanceZmr),
                    String.format(Locale.US, "%.1f", minPayout)));
            payoutProgress.setVisibility(View.VISIBLE);
            payoutProgress.setProgress((int) Math.min(1000,
                    Math.round(poolBalanceZmr / minPayout * 1000)));
        } else if (shownPool == 1) {
            payoutText.setText(String.format(t("payout_min_only"),
                    String.format(Locale.US, "%.1f", minPayout))
                    + "\n" + t("payout_rabid_note"));
            payoutProgress.setVisibility(View.GONE);
        } else {
            payoutText.setText(String.format(t("payout_min_only"),
                    String.format(Locale.US, "%.1f", minPayout)));
            payoutProgress.setVisibility(View.GONE);
        }
        poolPageButton.setVisibility(View.VISIBLE);
        for (int i = 0; i < poolChecks.length; i++) {
            poolChecks[i].setBackgroundResource(i == poolIndex
                    ? R.drawable.dot_on : R.drawable.dot_off);
            poolOptions[i].setBackgroundResource(i == poolIndex
                    ? R.drawable.bg_fee_card : R.drawable.bg_card);
        }

        List<String> lines = MinerService.logSnapshot();
        StringBuilder sb = new StringBuilder();
        for (String line : lines) sb.append(line).append('\n');
        if (!sb.toString().equals(logText.getText().toString())) {
            logText.setText(sb.toString());
            logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
        }
    }
}
