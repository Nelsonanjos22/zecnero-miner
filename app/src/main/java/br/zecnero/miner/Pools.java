package br.zecnero.miner;

public final class Pools {
    private Pools() {}

    public static final class Pool {
        public final String name;
        public final String url;
        public final boolean tls;
        /**
         * Impressão digital SHA-256 do certificado TLS da pool, ou null
         * quando a pool não usa TLS. Sem este valor o XMRig aceitaria
         * qualquer certificado apresentado pelo servidor.
         */
        public final String tlsFingerprint;
        /** Pagamento mínimo da pool, em ZMR. */
        public final double minPayout;
        /** Página pública da pool (saldo / painel do minerador). */
        public final String dashboardUrl;

        Pool(String name, String url, boolean tls, String tlsFingerprint,
                double minPayout, String dashboardUrl) {
            this.name = name;
            this.url = url;
            this.tls = tls;
            this.tlsFingerprint = tlsFingerprint;
            this.minPayout = minPayout;
            this.dashboardUrl = dashboardUrl;
        }

        public String host() {
            int i = url.lastIndexOf(':');
            return i > 0 ? url.substring(0, i) : url;
        }

        public int port() {
            int i = url.lastIndexOf(':');
            try { return Integer.parseInt(url.substring(i + 1)); }
            catch (Exception e) { return 3333; }
        }

        @Override public String toString() { return name; }
    }

    /**
     * Fingerprint TLS oficial da pool Zecnero, publicado em
     * https://docs.zecnero.org/docs/mining/xmrig-config
     * Se o certificado da pool mudar, este valor precisa ser atualizado
     * junto com uma nova versão do app.
     */
    public static final String OFFICIAL_TLS_FINGERPRINT =
            "7b9008238d300004c54c1aa4652eaeca6a75263f0bbc0fb37216f329b5fbeb19";

    public static final Pool[] ALL = new Pool[] {
            new Pool("Oficial (stratum.zecnero.org:3334, TLS)",
                    "stratum.zecnero.org:3334", true, OFFICIAL_TLS_FINGERPRINT, 0.5,
                    "https://pool.zecnero.org/"),
            new Pool("Rabid Pool (zmr.rabidmining.com:9033)",
                    "zmr.rabidmining.com:9033", false, null, 0.3,
                    "https://pool.rabidmining.com/zmr"),
            // K1Pool omitida: o endereço stratum público dela não foi
            // confirmado nas fontes consultadas; melhor não chutar.
    };
}
