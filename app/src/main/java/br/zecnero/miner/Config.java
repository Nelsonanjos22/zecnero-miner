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
    public static final int VERSION_CODE = 8;
    public static final String VERSION_NAME = "1.6.1";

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

    /**
     * Validação completa do endereço unificado Zecnero (nu1...):
     * formato bech32m (BIP-350) com HRP "nu", incluindo a conferência
     * do checksum de 6 caracteres (constante 0x2bc830a3). Um erro de
     * digitação em qualquer caractere faz o checksum falhar, então o
     * usuário nunca minera para um endereço inválido por engano.
     * Apenas minúsculas, como emitido pelas carteiras.
     */
    private static final String BECH32_CHARSET =
            "qpzry9x8gf2tvdw0s3jn54khce6mua7l";
    private static final int BECH32M_CONST = 0x2bc830a3;

    public static boolean isValidAddress(String addr) {
        if (addr == null) return false;
        String a = addr.trim();
        // "nu1" + dados + checksum de 6; endereços unificados reais têm
        // bem mais que 30 caracteres (o de Orchard tem 107 no total).
        if (!a.startsWith("nu1") || a.length() < 30 || a.length() > 200) {
            return false;
        }
        String data = a.substring(3);
        int[] values = new int[data.length()];
        for (int i = 0; i < data.length(); i++) {
            int v = BECH32_CHARSET.indexOf(data.charAt(i));
            if (v < 0) return false;
            values[i] = v;
        }
        return bech32Polymod("nu", values) == BECH32M_CONST;
    }

    private static int bech32Polymod(String hrp, int[] data) {
        int chk = 1;
        int[] gen = {0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3};
        // hrpExpand: parte alta, zero, parte baixa dos caracteres do HRP.
        for (int i = 0; i < hrp.length(); i++) chk = polymodStep(chk, hrp.charAt(i) >> 5, gen);
        chk = polymodStep(chk, 0, gen);
        for (int i = 0; i < hrp.length(); i++) chk = polymodStep(chk, hrp.charAt(i) & 31, gen);
        for (int v : data) chk = polymodStep(chk, v, gen);
        return chk;
    }

    private static int polymodStep(int chk, int value, int[] gen) {
        int top = chk >>> 25;
        chk = ((chk & 0x1ffffff) << 5) ^ value;
        for (int i = 0; i < 5; i++) {
            if (((top >>> i) & 1) == 1) chk ^= gen[i];
        }
        return chk;
    }
}
