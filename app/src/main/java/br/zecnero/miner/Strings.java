package br.zecnero.miner;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

/** Textos da interface em 4 idiomas: pt (padrão), en, es, ru. */
public final class Strings {
    private Strings() {}

    public static final String[] CODES = {"pt", "en", "es", "ru"};
    public static final String[] NAMES = {"Português", "English", "Español", "Русский"};
    public static final String PREFS = "zecnero_miner";
    public static final String PREF_LANG = "language";

    /**
     * Idioma atual: o escolhido manualmente em Ajustes; se o usuário
     * nunca escolheu, segue o idioma do celular (pt/en/es/ru) e, para
     * qualquer outro idioma do sistema, cai para português.
     */
    public static String currentLang(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String lang = p.getString(PREF_LANG, null);
        if (lang != null) {
            for (String c : CODES) if (c.equals(lang)) return lang;
        }
        String system = java.util.Locale.getDefault().getLanguage();
        for (String c : CODES) if (c.equals(system)) return system;
        return "pt";
    }

    public static int langIndex(String lang) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(lang)) return i;
        return 0;
    }

    private static final Map<String, String[]> T = new HashMap<>();
    static {
        // ordem: pt, en, es, ru
        put("subtitle",
            "Minere ZMR neste celular. Use só em aparelho parado, na tomada e sem capa.",
            "Mine ZMR on this phone. Use only on a spare device, plugged in and without a case.",
            "Mina ZMR en este celular. Úsalo solo en un equipo en desuso, conectado a la corriente y sin funda.",
            "Майните ZMR на этом телефоне. Используйте только запасное устройство, подключённое к зарядке и без чехла.");
        put("fee_on",
            "Taxa do desenvolvedor: 1% do tempo de mineração (a cada 100 minutos, 99 são para o seu endereço e 1 minuto para o endereço do desenvolvedor, worker .devfee).",
            "Developer fee: 1% of mining time (every 100 minutes, 99 go to your address and 1 minute to the developer's address, worker .devfee).",
            "Comisión del desarrollador: 1% del tiempo de minería (cada 100 minutos, 99 son para tu dirección y 1 minuto para la dirección del desarrollador, worker .devfee).",
            "Комиссия разработчика: 1% времени майнинга (каждые 100 минут 99 идут на ваш адрес и 1 минута — на адрес разработчика, воркер .devfee).");
        put("fee_off",
            "Taxa do desenvolvedor: desativada nesta versão (100% do tempo minera para o seu endereço).",
            "Developer fee: disabled in this version (100% of the time mines to your address).",
            "Comisión del desarrollador: desactivada en esta versión (el 100% del tiempo mina para tu dirección).",
            "Комиссия разработчика: отключена в этой версии (100% времени майнинг идёт на ваш адрес).");
        put("language", "Idioma", "Language", "Idioma", "Язык");
        put("address_label",
            "Seu endereço Zecnero (nu1...)",
            "Your Zecnero address (nu1...)",
            "Tu dirección Zecnero (nu1...)",
            "Ваш адрес Zecnero (nu1...)");
        put("address_hint",
            "Cole aqui o endereço nu1... (nunca a frase de recuperação)",
            "Paste your nu1... address here (never the recovery phrase)",
            "Pega aquí tu dirección nu1... (nunca la frase de recuperación)",
            "Вставьте сюда адрес nu1... (никогда не вводите фразу восстановления)");
        put("threads_label", "Núcleos", "Threads", "Núcleos", "Потоки");
        put("threads_4", "4 núcleos", "4 threads", "4 núcleos", "4 потока");
        put("threads_6",
            "6 núcleos (recomendado)", "6 threads (recommended)",
            "6 núcleos (recomendado)", "6 потоков (рекомендуется)");
        put("threads_8", "8 núcleos", "8 threads", "8 núcleos", "8 потоков");
        put("pool_label", "Pool", "Pool", "Pool", "Пул");
        put("pool_official",
            "Oficial (stratum.zecnero.org:3334, TLS)",
            "Official (stratum.zecnero.org:3334, TLS)",
            "Oficial (stratum.zecnero.org:3334, TLS)",
            "Официальный (stratum.zecnero.org:3334, TLS)");
        put("mine", "Minerar", "Start mining", "Minar", "Майнить");
        put("stop",
            "Parar mineração", "Stop mining",
            "Detener minería", "Остановить майнинг");
        put("nav_miner", "Minerar", "Miner", "Minar", "Майнинг");
        put("nav_pool", "Pool", "Pool", "Pool", "Пул");
        put("nav_settings",
            "Ajustes", "Settings", "Ajustes", "Настройки");
        put("nav_about", "Sobre", "About", "Acerca de", "О приложении");
        put("threads_card", "Núcleos", "Threads", "Núcleos", "Потоки");
        put("uptime_card",
            "Tempo ativo", "Uptime", "Tiempo activo", "Время работы");
        put("shares_card", "Shares", "Shares", "Shares", "Shares");
        put("connected", "Conectado", "Connected", "Conectado", "Подключено");
        put("disconnected",
            "Desconectado", "Disconnected", "Desconectado", "Отключено");
        put("pool_official_name",
            "Pool Oficial", "Official Pool", "Pool Oficial", "Официальный пул");
        put("pool_rabid_name",
            "Rabid Pool", "Rabid Pool", "Rabid Pool", "Rabid Pool");
        put("pool_details",
            "Escolha a pool de mineração. A troca vale na próxima vez que você tocar em Minerar.",
            "Choose the mining pool. The change applies next time you tap Start mining.",
            "Elige la pool de minería. El cambio se aplica la próxima vez que toques Minar.",
            "Выберите пул для майнинга. Изменение применится при следующем запуске майнинга.");
        put("pool_tls", "Conexão segura (TLS)", "Secure connection (TLS)",
            "Conexión segura (TLS)", "Безопасное соединение (TLS)");
        put("pool_no_tls", "Sem TLS", "No TLS", "Sin TLS", "Без TLS");
        put("fee_short",
            "Seu endereço, sua moeda: 99% do tempo minera para você. Taxa do desenvolvedor: só 1% do tempo (worker .devfee), mostrada aqui. Detalhes em Sobre.",
            "Your address, your coin: 99% of the time mines for you. Developer fee: only 1% of the time (worker .devfee), shown right here. Details in About.",
            "Tu dirección, tu moneda: el 99% del tiempo mina para ti. Comisión del desarrollador: solo el 1% del tiempo (worker .devfee), mostrada aquí. Detalles en Acerca de.",
            "Ваш адрес, ваша монета: 99% времени майнинг идёт для вас. Комиссия разработчика: только 1% времени (воркер .devfee), показана прямо здесь. Подробнее — в разделе «О приложении».");
        put("averages",
            "Médias 10s / 60s / 15min: %s / %s / %s H/s",
            "Averages 10s / 60s / 15min: %s / %s / %s H/s",
            "Promedios 10s / 60s / 15min: %s / %s / %s H/s",
            "Средние 10с / 60с / 15мин: %s / %s / %s H/s");
        put("ping", "Ping: %d ms", "Ping: %d ms", "Ping: %d ms", "Пинг: %d мс");
        put("ping_unknown",
            "Ping: —", "Ping: —", "Ping: —", "Пинг: —");
        put("payout_progress",
            "Minerado: %s / %s ZMR para pagamento",
            "Mined: %s / %s ZMR to payout",
            "Minado: %s / %s ZMR para el pago",
            "Намайнено: %s / %s ZMR до выплаты");
        put("payout_min_only",
            "Pagamento mínimo da pool: %s ZMR",
            "Pool minimum payout: %s ZMR",
            "Pago mínimo de la pool: %s ZMR",
            "Минимальная выплата пула: %s ZMR");
        put("view_pool_page",
            "Ver na página da pool", "View on pool page",
            "Ver en la página de la pool", "Открыть страницу пула");
        put("version_label", "Versão", "Version", "Versión", "Версия");
        put("independent_notice",
            "O Zecnero Miner é um projeto independente da comunidade. Não é feito, revisado nem endossado pela equipe da Zecnero.",
            "Zecnero Miner is an independent community project. It is not made, reviewed or endorsed by the Zecnero team.",
            "Zecnero Miner es un proyecto independiente de la comunidad. No está hecho, revisado ni respaldado por el equipo de Zecnero.",
            "Zecnero Miner — независимый проект сообщества. Он не создан, не проверялся и не одобрен командой Zecnero.");
        put("about_credits",
            "Minerador embutido: xmrig-zecnero (código aberto, GPL-3.0), algoritmo rx/zecnero2. Este app apenas facilita o uso em celulares Android parados.",
            "Built-in miner: xmrig-zecnero (open source, GPL-3.0), rx/zecnero2 algorithm. This app simply makes it easy to use on spare Android phones.",
            "Minero integrado: xmrig-zecnero (código abierto, GPL-3.0), algoritmo rx/zecnero2. Esta app solo facilita su uso en celulares Android en desuso.",
            "Встроенный майнер: xmrig-zecnero (открытый код, GPL-3.0), алгоритм rx/zecnero2. Это приложение просто упрощает его использование на запасных Android-телефонах.");
        put("about_warnings",
            "Mineração esquenta e desgasta a bateria: use só em aparelho parado, na tomada, sem capa e em lugar ventilado. Precisa de cerca de 2,3 GB de RAM livre e processador arm64. Zecnero é uma rede nova, sem garantia de ganho — minere como experimento. Nunca informe sua frase de recuperação a ninguém; o app só usa seu endereço público nu1...",
            "Mining heats up and wears the battery: use only on a spare device, plugged in, without a case, in a ventilated place. It needs about 2.3 GB of free RAM and an arm64 processor. Zecnero is a new network with no guarantee of earnings — mine as an experiment. Never share your recovery phrase with anyone; the app only uses your public nu1... address.",
            "La minería calienta y desgasta la batería: úsala solo en un equipo en desuso, conectado a la corriente, sin funda y en un lugar ventilado. Necesita unos 2,3 GB de RAM libre y procesador arm64. Zecnero es una red nueva, sin garantía de ganancias: mina como experimento. Nunca compartas tu frase de recuperación; la app solo usa tu dirección pública nu1...",
            "Майнинг нагревает устройство и изнашивает батарею: используйте только запасной телефон, подключённый к зарядке, без чехла, в проветриваемом месте. Нужно около 2,3 ГБ свободной оперативной памяти и процессор arm64. Zecnero — новая сеть без гарантии дохода: майните в качестве эксперимента. Никогда не сообщайте фразу восстановления; приложение использует только ваш публичный адрес nu1...");
        put("status_label", "Status", "Status", "Estado", "Статус");
        put("stopped", "Parado", "Stopped", "Detenido", "Остановлено");
        put("mining_you",
            "Minerando para você", "Mining for you",
            "Minando para ti", "Майнинг для вас");
        put("mining_dev",
            "Minerando taxa do desenvolvedor (1%)",
            "Mining developer fee (1%)",
            "Minando comisión del desarrollador (1%)",
            "Майнинг комиссии разработчика (1%)");
        put("starting",
            "Iniciando minerador...", "Starting miner...",
            "Iniciando el minero...", "Запуск майнера...");
        put("invalid_address",
            "Endereço inválido (precisa começar com nu1)",
            "Invalid address (must start with nu1)",
            "Dirección no válida (debe empezar con nu1)",
            "Неверный адрес (должен начинаться с nu1)");
        put("toast_invalid",
            "Cole um endereço válido começando com nu1 (nunca a frase de recuperação!)",
            "Paste a valid address starting with nu1 (never the recovery phrase!)",
            "Pega una dirección válida que empiece con nu1 (¡nunca la frase de recuperación!)",
            "Вставьте действительный адрес, начинающийся с nu1 (никогда не вводите фразу восстановления!)");
        put("speed", "Velocidade", "Hashrate", "Velocidad", "Хешрейт");
        put("accepted",
            "Shares aceitos", "Accepted shares",
            "Shares aceptados", "Принято shares");
        put("elapsed",
            "Tempo rodando", "Uptime", "Tiempo activo", "Время работы");
        put("log", "Registro", "Log", "Registro", "Журнал");
        put("check_update",
            "Verificar atualização", "Check for updates",
            "Buscar actualización", "Проверить обновления");
        put("checking_update",
            "Verificando atualização...", "Checking for updates...",
            "Buscando actualización...", "Проверка обновлений...");
        put("update_not_configured",
            "Atualizações ainda não configuradas nesta versão.",
            "Updates are not configured yet in this version.",
            "Las actualizaciones aún no están configuradas en esta versión.",
            "Обновления в этой версии ещё не настроены.");
        put("update_latest",
            "Você já está na versão mais recente.",
            "You are already on the latest version.",
            "Ya tienes la versión más reciente.",
            "У вас уже установлена последняя версия.");
        put("update_available_title",
            "Nova versão disponível", "New version available",
            "Nueva versión disponible", "Доступна новая версия");
        put("update_available_body",
            "Versão %s disponível. Baixar agora?",
            "Version %s is available. Download now?",
            "La versión %s está disponible. ¿Descargar ahora?",
            "Доступна версия %s. Скачать сейчас?");
        put("download", "Baixar", "Download", "Descargar", "Скачать");
        put("cancel", "Cancelar", "Cancel", "Cancelar", "Отмена");
        put("update_error",
            "Não foi possível verificar a atualização. Confira sua internet e tente de novo.",
            "Could not check for updates. Check your internet connection and try again.",
            "No se pudo buscar la actualización. Revisa tu conexión a internet e inténtalo de nuevo.",
            "Не удалось проверить обновления. Проверьте интернет и попробуйте ещё раз.");
        put("notif_channel_name",
            "Mineração Zecnero", "Zecnero mining",
            "Minería Zecnero", "Майнинг Zecnero");
        put("notif_channel_desc",
            "Mostra que o minerador está rodando",
            "Shows that the miner is running",
            "Muestra que el minero está en ejecución",
            "Показывает, что майнер работает");
        put("error_binary_missing",
            "Erro: binário do minerador ausente",
            "Error: miner binary missing",
            "Error: falta el binario del minero",
            "Ошибка: отсутствует бинарный файл майнера");
        put("error_prefix", "Erro: ", "Error: ", "Error: ", "Ошибка: ");
        put("log_starting",
            "Iniciando: pool %s, %d núcleos",
            "Starting: pool %s, %d threads",
            "Iniciando: pool %s, %d núcleos",
            "Запуск: пул %s, потоков: %d");
        put("log_fee_on",
            "Taxa do desenvolvedor: 1% do tempo (1 min a cada 100 min, worker .devfee)",
            "Developer fee: 1% of the time (1 min every 100 min, worker .devfee)",
            "Comisión del desarrollador: 1% del tiempo (1 min cada 100 min, worker .devfee)",
            "Комиссия разработчика: 1% времени (1 мин каждые 100 мин, воркер .devfee)");
        put("log_fee_off",
            "Taxa do desenvolvedor desativada (endereço não configurado)",
            "Developer fee disabled (address not configured)",
            "Comisión del desarrollador desactivada (dirección no configurada)",
            "Комиссия разработчика отключена (адрес не настроен)");
        put("log_dev_minute",
            "--- 1 minuto de taxa do desenvolvedor (.devfee) ---",
            "--- 1 minute of developer fee (.devfee) ---",
            "--- 1 minuto de comisión del desarrollador (.devfee) ---",
            "--- 1 минута комиссии разработчика (.devfee) ---");
        put("log_back",
            "--- Voltando a minerar para você ---",
            "--- Back to mining for you ---",
            "--- Volviendo a minar para ti ---",
            "--- Возврат к майнингу для вас ---");
        put("log_stopped",
            "Minerador parado.", "Miner stopped.",
            "Minero detenido.", "Майнер остановлен.");
        put("log_binary_missing",
            "ERRO: binário do minerador (libxmrig.so) não encontrado no app.",
            "ERROR: miner binary (libxmrig.so) not found in the app.",
            "ERROR: no se encontró el binario del minero (libxmrig.so) en la app.",
            "ОШИБКА: бинарный файл майнера (libxmrig.so) не найден в приложении.");
        put("log_run_error",
            "ERRO ao executar minerador: ",
            "ERROR running miner: ",
            "ERROR al ejecutar el minero: ",
            "ОШИБКА запуска майнера: ");
        // ---- v1.6 ----
        put("temperature_card",
            "Temperatura", "Temperature", "Temperatura", "Температура");
        put("temperature_value",
            "%.0f °C", "%.0f °C", "%.0f °C", "%.0f °C");
        put("paused_heat",
            "Pausado por calor (retoma ao esfriar)",
            "Paused due to heat (resumes when cooler)",
            "Pausado por calor (se reanuda al enfriarse)",
            "Пауза из-за нагрева (продолжится после охлаждения)");
        put("restarting",
            "Minerador caiu, reiniciando...",
            "Miner crashed, restarting...",
            "El minero se detuvo, reiniciando...",
            "Майнер остановился, перезапуск...");
        put("log_heat_pause",
            "Temperatura alta (%.0f °C): mineração pausada para proteger o aparelho. Retoma abaixo de 40 °C.",
            "High temperature (%.0f °C): mining paused to protect the phone. Resumes below 40 °C.",
            "Temperatura alta (%.0f °C): minería pausada para proteger el equipo. Se reanuda por debajo de 40 °C.",
            "Высокая температура (%.0f °C): майнинг приостановлен для защиты телефона. Продолжится ниже 40 °C.");
        put("log_heat_resume",
            "Aparelho esfriou (%.0f °C): retomando a mineração.",
            "Phone cooled down (%.0f °C): resuming mining.",
            "El equipo se enfrió (%.0f °C): reanudando la minería.",
            "Телефон остыл (%.0f °C): майнинг продолжается.");
        put("log_crash_restart",
            "Minerador parou inesperadamente. Reiniciando a mesma fase em %d s (o ciclo da taxa de 1%% não é antecipado).",
            "Miner stopped unexpectedly. Restarting the same phase in %d s (the 1%% fee cycle is not advanced).",
            "El minero se detuvo inesperadamente. Reiniciando la misma fase en %d s (el ciclo de la comisión del 1%% no se adelanta).",
            "Майнер неожиданно остановился. Перезапуск той же фазы через %d с (цикл комиссии 1%% не сдвигается).");
        put("log_light_mode",
            "Modo leve de memória desligado nesta versão: rx/zecnero2 só minera em modo rápido com JIT.",
            "Light memory mode is off in this version: rx/zecnero2 only mines in fast mode with the JIT.",
            "Modo ligero de memoria desactivado en esta versión: rx/zecnero2 solo mina en modo rápido con JIT.",
            "Лёгкий режим памяти в этой версии выключен: rx/zecnero2 майнит только в быстром режиме с JIT.");
        put("log_miner_refused",
            "ERRO: o minerador recusou o trabalho (modo leve, falta de RAM ou JIT indisponível). Nenhum share seria enviado.",
            "ERROR: the miner refused the job (light mode, not enough RAM, or JIT unavailable). No shares would be sent.",
            "ERROR: el minero rechazó el trabajo (modo ligero, poca RAM o JIT no disponible). No se enviaría ningún share.",
            "ОШИБКА: майнер отклонил задание (лёгкий режим, мало ОЗУ или JIT недоступен). Shares не отправлялись бы.");
        put("log_heat_no_reading",
            "Sem leitura de temperatura durante a pausa por calor: a mineração permanece pausada.",
            "No temperature reading during the heat pause: mining stays paused.",
            "Sin lectura de temperatura durante la pausa por calor: la minería permanece pausada.",
            "Нет показания температуры во время паузы из-за нагрева: майнинг остаётся на паузе.");
        put("log_fgs_denied",
            "O Android recusou iniciar o serviço de mineração em segundo plano. Abra o app e toque em Minerar.",
            "Android refused to start the mining service in the background. Open the app and tap Start mining.",
            "Android rechazó iniciar el servicio de minería en segundo plano. Abre la app y toca Minar.",
            "Android отказал в запуске службы майнинга в фоне. Откройте приложение и нажмите «Майнить».");
        put("alert_channel_name",
            "Alertas do minerador", "Miner alerts",
            "Alertas del minero", "Оповещения майнера");
        put("alert_channel_desc",
            "Avisa se a mineração parar ou pausar por calor",
            "Warns if mining stops or pauses due to heat",
            "Avisa si la minería se detiene o se pausa por calor",
            "Предупреждает, если майнинг остановится или встанет на паузу из-за нагрева");
        put("alert_stopped_title",
            "Mineração interrompida", "Mining interrupted",
            "Minería interrumpida", "Майнинг прерван");
        put("alert_stopped_body",
            "O minerador parou e está sendo reiniciado automaticamente.",
            "The miner stopped and is being restarted automatically.",
            "El minero se detuvo y se está reiniciando automáticamente.",
            "Майнер остановился и автоматически перезапускается.");
        put("alert_heat_title",
            "Mineração pausada por calor", "Mining paused due to heat",
            "Minería pausada por calor", "Майнинг на паузе из-за нагрева");
        put("alert_heat_body",
            "Temperatura alta no aparelho. A mineração retoma sozinha quando esfriar.",
            "Phone temperature is high. Mining resumes by itself when it cools down.",
            "Temperatura alta en el equipo. La minería se reanuda sola cuando se enfríe.",
            "Высокая температура телефона. Майнинг продолжится сам после охлаждения.");
        put("light_mode_label",
            "Modo leve de memória (indisponível)",
            "Light memory mode (unavailable)",
            "Modo ligero de memoria (no disponible)",
            "Лёгкий режим памяти (недоступен)");
        put("light_mode_desc",
            "Desligado na v1.6: na mainnet o rx/zecnero2 só minera em modo rápido com JIT. Em modo leve o minerador não envia shares.",
            "Off in v1.6: on mainnet, rx/zecnero2 only mines in fast mode with the JIT. In light mode the miner sends no shares.",
            "Desactivado en la v1.6: en mainnet, rx/zecnero2 solo mina en modo rápido con JIT. En modo ligero el minero no envía shares.",
            "В v1.6 выключено: в mainnet rx/zecnero2 майнит только в быстром режиме с JIT. В лёгком режиме майнер не отправляет shares.");
        put("payout_rabid_note",
            "O ZMR minerado fica na Rabid Pool até atingir o pagamento mínimo.",
            "Mined ZMR stays on Rabid Pool until the minimum payout is reached.",
            "El ZMR minado permanece en Rabid Pool hasta alcanzar el pago mínimo.",
            "Намайненный ZMR остаётся на Rabid Pool до минимальной выплаты.");
        put("error_fgs",
            "Não foi possível iniciar a mineração em segundo plano",
            "Could not start mining in the background",
            "No se pudo iniciar la minería en segundo plano",
            "Не удалось запустить майнинг в фоне");
        put("error_miner_refused",
            "Minerador recusou o trabalho: ",
            "Miner refused the job: ",
            "El minero rechazó el trabajo: ",
            "Майнер отклонил задание: ");
        put("alert_fgs_title",
            "Mineração não iniciou", "Mining did not start",
            "La minería no empezó", "Майнинг не запустился");
        put("alert_fgs_body",
            "Abra o Zecnero Miner e toque em Minerar. O Android bloqueou o início automático.",
            "Open Zecnero Miner and tap Start mining. Android blocked the automatic start.",
            "Abre Zecnero Miner y toca Minar. Android bloqueó el inicio automático.",
            "Откройте Zecnero Miner и нажмите «Майнить». Android заблокировал автозапуск.");
        put("alert_miner_refused_title",
            "Mineração interrompida", "Mining stopped",
            "Minería detenida", "Майнинг остановлен");
        put("alert_miner_refused_body",
            "O minerador recusou o trabalho e nenhum share seria enviado. Confira o registro no app.",
            "The miner refused the job and no shares would be sent. Check the in-app log.",
            "El minero rechazó el trabajo y no se enviaría ningún share. Revisa el registro en la app.",
            "Майнер отклонил задание, shares не отправлялись бы. Проверьте журнал в приложении.");
        put("boot_label",
            "Iniciar ao ligar o celular",
            "Start when the phone boots",
            "Iniciar al encender el celular",
            "Запуск при включении телефона");
        put("boot_desc",
            "Se o celular reiniciar, a mineração volta sozinha com o último endereço, núcleos e pool usados.",
            "If the phone restarts, mining resumes by itself with the last address, threads and pool used.",
            "Si el celular se reinicia, la minería vuelve sola con la última dirección, núcleos y pool usados.",
            "Если телефон перезагрузится, майнинг продолжится сам с последним адресом, потоками и пулом.");
        put("battery_opt_button",
            "Ignorar otimização de bateria",
            "Ignore battery optimization",
            "Ignorar optimización de batería",
            "Игнорировать оптимизацию батареи");
        put("battery_opt_done",
            "Otimização de bateria já desativada para este app",
            "Battery optimization already off for this app",
            "Optimización de batería ya desactivada para esta app",
            "Оптимизация батареи уже отключена для этого приложения");
        put("battery_opt_desc",
            "Recomendado para minerar por muitas horas sem o Android encerrar o app.",
            "Recommended so Android does not kill the app during long mining sessions.",
            "Recomendado para minar durante muchas horas sin que Android cierre la app.",
            "Рекомендуется, чтобы Android не закрывал приложение при долгом майнинге.");
    }

    private static void put(String key, String pt, String en, String es, String ru) {
        T.put(key, new String[]{pt, en, es, ru});
    }

    public static String t(String lang, String key) {
        String[] v = T.get(key);
        if (v == null) return key;
        return v[langIndex(lang)];
    }

    public static String t(Context ctx, String key) {
        return t(currentLang(ctx), key);
    }
}
