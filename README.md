# Zecnero Miner (Android) — v1.6

Mine **Zecnero (ZMR)** on a spare Android phone — one tap, no Termux.
Arm64, Android 8.0+. Paste your `nu1...` address, pick cores and pool, tap **Mine**.
Shows hashrate (H/s), accepted shares, running time and log, and keeps mining
in the background with the screen off (foreground service + wake-lock).

## Transparency first

- **Your address, your coins.** The address field is never pre-filled — you
  paste your own public `nu1...` address. The app never asks for your seed
  phrase, and you should never enter it anywhere.
- **1% dev fee, shown on the main screen.** Out of every 100 minutes of
  mining, 99 minutes go to your address and 1 minute to the developer address
  (`.devfee` worker). The full source code is public in this repository,
  including the dev-fee logic, for anyone to audit.
- **Open source.** The embedded miner is
  [xmrig-zecnero](https://gitlab.com/zecnero/xmrig-zecnero) (GPL-3.0);
  libuv (MIT) and OpenSSL (Apache-2.0) are statically linked for arm64-android.

## Install

1. Download `zecnero-miner-v1.6.apk` from the
   [latest release](https://github.com/Nelsonanjos22/zecnero-miner/releases).
   SHA-256 of the signed v1.6 APK:
   `49d9fe0ef37e23d98fec56278d0b18abc1fad8ca456c1ba19e6980f70aa21a66`.
   Signing certificate (`CN=Zecnero Miner, O=Zecnero, C=BR`) SHA-256:
   `a56be8eb8f5317487eb0fdd51eeda1294f37926ce77b82f21b7283465f31c6b1`.
   Do not use a hash from an earlier unsigned or debug build.
2. On a computer, verify the download before installing:

   ```
   sha256sum zecnero-miner-v1.6.apk
   ```

   The output must match the SHA-256 published with that Release (and the
   contents of `zecnero-miner-v1.6.apk.sha256`). On Android you can compare
   the same hash with a SHA-256 checksum app.
3. **Upgrading from v1.5 or earlier? Uninstall the old version first.**
   Since v1.6 the APK is signed with the project's own release key
   (previous versions used a debug key), and Android refuses to update
   across different signing keys. Your address is not stored anywhere
   else, so copy your `nu1...` address before uninstalling, then paste it again.
4. Open the file and allow **install from unknown sources** when Android asks
   (direct APK install, not on the Play Store).
5. In **Settings**, paste your public `nu1...` receiving address and pick the
   number of cores (default: 6). In **Pool**, pick a pool (default: official).
   Then tap **Mine**.
6. To stop, tap **Stop** in the app or in the notification.

Included pools: Official (`stratum.zecnero.org:3334`, TLS with the official
certificate fingerprint) and Rabid Pool (`zmr.rabidmining.com:9033`, no TLS).
Algorithm: `rx/zecnero2`.

## Features

- **4 languages:** Português, English, Español, Русский (Settings).
- **Update check:** since v1.4 the app checks this repository's releases and
  offers the new APK when one is published. Nothing downloads automatically.
  (v1.3 and earlier need one manual update to v1.4+.)
- **v1.5:** 10 s / 60 s / 15 min hashrate averages, pool ping, and real
  progress toward the 0.5 ZMR payout minimum on the official pool
  (credited + maturing balance, read from the pool's public API).
- **v1.6:** battery temperature on screen with automatic heat pause
  (pauses at 45 °C, resumes below 40 °C); alert notification if mining
  stops; automatic restart of the same phase if the miner crashes
  (a crash never advances the 1% dev-fee minute) and after Android
  restarts the service; optional start on boot (off by default);
  shares accumulate across phases; full bech32m checksum validation of
  the `nu1...` address; default language follows the phone; new icon;
  signed with the project's release key (see the uninstall note above).
  Light-memory mode is **not** offered in v1.6: on mainnet, `rx/zecnero2`
  only mines in fast mode with the JIT, and light mode sends no shares.

## Honest limitations

- Mining heats the phone and wears the battery: use **spare phones only**,
  plugged in, no case, ventilated place. Not for your daily phone.
- Needs ~2.3 GB of free RAM for the RandomX dataset; 4 GB phones work at the
  limit (a Galaxy A03s mines at ~85 H/s with 6 cores), 3 GB probably not.
- Arm64 only (most current Android phones). No 32-bit support.
- Zecnero is a new network (mainnet since 12/12/2026) with no established
  market: no earnings are guaranteed. Mine as an experiment.

## Build

APK assembled with `build-apk.sh` (aapt2 → javac → d8 → zipalign → apksigner,
no Gradle). Use `./build-apk.sh --debug` for a local test APK
(`zecnero-miner-v1.6-debug.apk`) or `./build-apk.sh --release` for the
publication APK (`zecnero-miner-v1.6.apk`). Release signing reads the
keystore path and passwords from environment variables (`RELEASE_KEYSTORE`,
`RELEASE_KEY_ALIAS`, `RELEASE_KEYSTORE_PASS`, `RELEASE_KEY_PASS`); the key
itself is never in this repository. `--release` also requires
`LIBXMRIG_SHA256` and fails immediately if any of those variables is
missing, if `libxmrig.so` is absent, if the `libxmrig.so` hash does not
match `LIBXMRIG_SHA256`, or if `RELEASE_CERT_SHA256` is set and does not
match. After
signing, the release build writes `zecnero-miner-v1.6.apk.sha256` and prints
the signing certificate SHA-256 fingerprint. The embedded miner binary
(`libxmrig.so`) is cross-compiled from the official xmrig-zecnero source
with Android NDK r26d.

Licensed under the GNU General Public License v3.0 — see [LICENSE](LICENSE).

---

# Zecnero Miner (Android) — v1.6 (Português)

App simples para minerar **Zecnero (ZMR)** em celulares parados (arm64,
Android 8.0+), sem Termux. Cole seu endereço público `nu1...` — o campo nunca
vem preenchido e o app nunca pede frase de recuperação. Taxa do desenvolvedor
de **1%** (99 de cada 100 minutos para o seu endereço), visível na tela
principal e auditável no código-fonte público deste repositório.

## Instalação

1. Baixe `zecnero-miner-v1.6.apk` na
   [release mais recente](https://github.com/Nelsonanjos22/zecnero-miner/releases).
   SHA-256 do APK v1.6 assinado:
   `49d9fe0ef37e23d98fec56278d0b18abc1fad8ca456c1ba19e6980f70aa21a66`.
   SHA-256 do certificado de assinatura (`CN=Zecnero Miner, O=Zecnero, C=BR`):
   `a56be8eb8f5317487eb0fdd51eeda1294f37926ce77b82f21b7283465f31c6b1`.
   Não use um hash de build anterior, não assinado ou de debug.
2. No computador, confira o arquivo antes de instalar:

   ```
   sha256sum zecnero-miner-v1.6.apk
   ```

   O resultado precisa ser igual ao SHA-256 publicado nessa Release (e ao
   conteúdo de `zecnero-miner-v1.6.apk.sha256`). No Android, compare o mesmo
   hash com um aplicativo de checksum SHA-256.
3. **Quem vem da v1.5 ou anterior precisa desinstalar a versão antiga antes.**
   A partir da v1.6 o APK é assinado com a chave de release do projeto
   (as versões anteriores usavam chave de debug), e o Android recusa
   atualizar entre chaves diferentes. O endereço não fica salvo em outro
   lugar: copie o seu endereço `nu1...` antes de desinstalar e cole de novo.
4. Abra o arquivo e permita **instalar de fontes desconhecidas** quando o
   Android pedir (instalação direta do APK, fora da Play Store).
5. Em **Ajustes**, cole seu endereço público `nu1...` e escolha o número de
   núcleos (padrão: 6). Em **Pool**, escolha a pool (padrão: oficial).
   Depois toque em **Minerar**.
6. Para parar, toque em **Parar** no app ou na notificação.

Use só em aparelho parado, na tomada e ventilado: mineração esquenta e
desgasta a bateria, e não há garantia de ganho. O modo leve de memória
**não** está disponível na v1.6: na mainnet o `rx/zecnero2` só minera em
modo rápido com JIT.
