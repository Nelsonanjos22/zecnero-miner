package br.zecnero.miner;

/**
 * Configuração central do app.
 *
 * TAXA DO DESENVOLVEDOR: 1% do tempo de mineração.
 * A cada ciclo de 100 minutos, 99 minutos mineram para o endereço do
 * usuário e 1 minuto minera para DEV_ADDRESS (worker ".devfee").
 * Isso é avisado de forma visível na tela principal do app.
 *
 * Para trocar o endereço do desenvolvedor, edite apenas DEV_ADDRESS abaixo.
 * Se DEV_ADDRESS estiver com o placeholder "SUBSTITUIR_PELO_ENDERECO_DO_NELSON"
 * (ou inválido), a taxa fica DESATIVADA e 100% do tempo vai para o usuário.
 */
public final class Config {
    private Config() {}

    /** Endereço público (nu1...) do desenvolvedor. Nunca coloque seed aqui. */
    public static final String DEV_ADDRESS =
            "nu1vx9u32ea63hrj0wlm0tggjurwzyff7zjssjh2mlxjctv6g9wdedz2ve9qgu6j3ak25tqn4y2qy70q68peksh6yk00xlxxu6wyy43l7m9";

    /** Versão atual do app (manter igual ao AndroidManifest). */
    public static final int VERSION_CODE = 6;
    public static final String VERSION_NAME = "1.5";

    /**
     * URL consultada pelo botão "Verificar atualização": a API pública do
     * GitHub devolve a Release mais recente do repositório oficial do app
     * (tag_name, ex.: "v1.4", e os assets com browser_download_url do APK).
     * Assim, basta publicar uma Release nova no GitHub com tag maior e o
     * APK anexado para o botão passar a oferecê-la — sem arquivo extra
     * para manter.
     */
    public static final String UPDATE_URL =
            "https://api.github.com/repos/Nelsonanjos22/zecnero-miner/releases/latest";

    public static boolean updateConfigured() {
        return UPDATE_URL != null && UPDATE_URL.startsWith("https://");
    }

    /** Worker usado durante o minuto da taxa do desenvolvedor. */
    public static final String DEV_WORKER = "devfee";

    /** Worker usado para o usuário. */
    public static final String USER_WORKER = "app";

    /** Minutos por ciclo minerando para o usuário. */
    public static final int USER_MINUTES = 99;

    /** Minutos por ciclo minerando para o desenvolvedor (1% do ciclo). */
    public static final int DEV_MINUTES = 1;

    public static boolean devFeeEnabled() {
        return isValidAddress(DEV_ADDRESS);
    }

    public static boolean isValidAddress(String addr) {
        if (addr == null) return false;
        String a = addr.trim();
        return a.startsWith("nu1") && a.length() >= 100 && a.matches("[a-z0-9]+");
    }
}
