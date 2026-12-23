package br.zecnero.miner;

public final class Pools {
    private Pools() {}

    public static final class Pool {
        public final String name;
        public final String url;
        public final boolean tls;
        /** Pagamento mínimo da pool, em ZMR. */
        public final double minPayout;

        Pool(String name, String url, boolean tls, double minPayout) {
            this.name = name;
            this.url = url;
            this.tls = tls;
            this.minPayout = minPayout;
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

    public static final Pool[] ALL = new Pool[] {
            new Pool("Oficial (stratum.zecnero.org:3334, TLS)",
                    "stratum.zecnero.org:3334", true, 0.5),
            new Pool("Rabid Pool (zmr.rabidmining.com:9033)",
                    "zmr.rabidmining.com:9033", false, 0.3),
            // K1Pool omitida: o endereço stratum público dela não foi
            // confirmado nas fontes consultadas; melhor não chutar.
    };
}
