# Zecnero Miner (Android) — v1.6.1

Mine **Zecnero (ZMR)** on a spare Android phone — one tap, no Termux.
Arm64, Android 8.0+. Paste your `nu1...` address, pick cores and pool, tap **Mine**.
Shows hashrate (H/s), accepted shares, running time and log, and keeps mining
in the background with the screen off (foreground service + wake-lock).

**Zecnero Miner is an independent community project. It is not made, reviewed
or endorsed by the Zecnero team.** The release signing certificate uses
`O=Zecnero` as a label only; that field does not mean the Zecnero team
produced or approved this app.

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
  See [Embedded miner](#embedded-miner-libxmrigso) for the exact commit and
  rebuild steps.

## Install

1. Download the signed APK from the
   [latest release](https://github.com/Nelsonanjos22/zecnero-miner/releases).
   Until v1.6.1 is published, the current signed APK is `zecnero-miner-v1.6.apk`.
   SHA-256 of the signed v1.6 APK:
   `49d9fe0ef37e23d98fec56278d0b18abc1fad8ca456c1ba19e6980f70aa21a66`.
   Signing certificate (`CN=Zecnero Miner, O=Zecnero, C=BR`) SHA-256:
   `a56be8eb8f5317487eb0fdd51eeda1294f37926ce77b82f21b7283465f31c6b1`.
   The `O=Zecnero` field is only a certificate label. Do not use a hash from
   an earlier unsigned or debug build.
2. On a computer, verify the download before installing:

   ```
   sha256sum zecnero-miner-v1.6.apk
   ```

   The output must match the SHA-256 published with that Release (and the
   contents of the matching `.sha256` file). On Android you can compare
   the same hash with a SHA-256 checksum app.
3. **Upgrading from v1.5 or earlier? Uninstall the old version first.**
   Since v1.6 the APK is signed with the project's own release key
   (previous versions used a debug key), and Android refuses to update
   across different signing keys. Your address is not stored anywhere
   else, so copy your `nu1...` address before uninstalling, then paste it again.
   Updates from v1.6 to v1.6.1 keep the same signing key.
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
  Light-memory mode is **not** offered: on mainnet, `rx/zecnero2`
  only mines in fast mode with the JIT, and light mode sends no shares.
- **v1.6.1:** in-app and README statement that this is an independent
  community project, not made, reviewed or endorsed by the Zecnero team;
  documented, pinned rebuild of the embedded `libxmrig.so`. Mining
  behavior, the 1% fee, colors, and the empty wallet field are unchanged
  from v1.6.

## Honest limitations

- Mining heats the phone and wears the battery: use **spare phones only**,
  plugged in, no case, ventilated place. Not for your daily phone.
- Needs ~2.3 GB of free RAM for the RandomX dataset; 4 GB phones work at the
  limit (a Galaxy A03s mines at ~85 H/s with 6 cores), 3 GB probably not.
- Arm64 only (most current Android phones). No 32-bit support.
- Zecnero is a new network (mainnet since 12/12/2026) with no established
  market: no earnings are guaranteed. Mine as an experiment.

## Embedded miner (`libxmrig.so`)

The miner binary is **not** stored in this git repository. Rebuild it with
`scripts/build-libxmrig.sh`.

The published v1.6 / v1.6.1 `libxmrig.so` was built from
[xmrig-zecnero](https://gitlab.com/zecnero/xmrig-zecnero) commit
`4b7e89dffcbd8a28c22aeee35fd18308784f2c84` (2026-12-10,
`Merge docs/testnet-pool-names`) with **one** local change in
`CMakeLists.txt`: on Android, `EXTRA_LIBS` is `dl log` instead of
`pthread rt dl log`, because Android has no separate pthread/rt
libraries. That change is shipped as
`scripts/xmrig-zecnero-android-extra-libs.patch`.

| Component | Pin |
| --- | --- |
| xmrig-zecnero | `4b7e89dffcbd8a28c22aeee35fd18308784f2c84` |
| Local patch | `scripts/xmrig-zecnero-android-extra-libs.patch` |
| Reported version | `XMRig 6.26.0-zmr` |
| Android NDK | r26d (`26.3.11579264`), clang 17.0.2 |
| ABI / platform | `arm64-v8a` / `android-26` |
| CMake | `CMAKE_BUILD_TYPE=Release`, `WITH_HWLOC=OFF`, `WITH_TLS=ON` |
| OpenSSL | 3.3.2 (`openssl-3.3.2`), static |
| libuv | 1.48.0 (`v1.48.0`), static |
| Donate | default 0 in this fork; the app also passes `--donate-level=0` |

Published `libxmrig.so` SHA-256 (v1.6 APK, kept for v1.6.1):

`9c67cc175c6185e37f14684292d4db6e71702668f3d52bf6de31dc40dc393976`

That binary reports `XMRig 6.26.0-zmr`, built on 20 Dec 2026 with NDK
r26d. v1.6.1 keeps this same verified file.

A rebuild on 29 Dec 2026 from the pins above produced SHA-256
`762228404bd2ba64a1d60cee22e213676f651b42226386a15fa56f11434f0e24`
(7,358,144 bytes). That rebuild reports the same version, NDK, OpenSSL
and libuv, and exposes the same CLI options the app uses, but it is
**not** byte-identical to the published binary (6,778,848 bytes). Builds
are not bit-for-bit reproducible here (timestamps, paths, and possibly
other local toolchain details). Ship the published hash above.

Rebuild (Linux x86_64, NDK r26d, cmake, ninja, perl, make, git):

```
export ANDROID_NDK_HOME=/path/to/android-ndk-r26d
./scripts/build-libxmrig.sh
sha256sum app/src/main/jniLibs/arm64-v8a/libxmrig.so
```

The script checks out the full commit SHA, applies the Android
`EXTRA_LIBS` patch, refuses any other NDK, builds static libuv 1.48.0
and OpenSSL 3.3.2, configures xmrig for `arm64-v8a` / `android-26` with
`-DCMAKE_BUILD_TYPE=Release -DWITH_HWLOC=OFF -DWITH_TLS=ON`, strips the
binary, and writes `app/src/main/jniLibs/arm64-v8a/libxmrig.so`.

The app starts that binary with:

```
libxmrig.so -a rx/zecnero2 -o <pool> [--tls --tls-fingerprint <hex>] \
  -u <address>.<worker> -p x -t <threads> --no-color --donate-level=0
```

## Build

APK assembled with `build-apk.sh` (aapt2 → javac → d8 → zipalign → apksigner,
no Gradle). First rebuild `libxmrig.so` as above.

- `./build-apk.sh --debug` — local test APK (`zecnero-miner-v1.6.1-debug.apk`),
  debug key, not for publication.
- `./build-apk.sh --unsigned` — publication candidate
  (`zecnero-miner-v1.6.1-unsigned.apk`). Requires `LIBXMRIG_SHA256` and a
  matching `libxmrig.so`. Does **not** read a keystore. The owner signs this
  file with the existing release key.
- `./build-apk.sh --release` — signed publication APK
  (`zecnero-miner-v1.6.1.apk`). Release signing reads the keystore path and
  passwords from environment variables (`RELEASE_KEYSTORE`,
  `RELEASE_KEY_ALIAS`, `RELEASE_KEYSTORE_PASS`, `RELEASE_KEY_PASS`); the key
  itself is never in this repository. `--release` also requires
  `LIBXMRIG_SHA256` and fails immediately if any of those variables is
  missing, if `libxmrig.so` is absent, if the `libxmrig.so` hash does not
  match `LIBXMRIG_SHA256`, or if `RELEASE_CERT_SHA256` is set and does not
  match. After signing, the release build writes
  `zecnero-miner-v1.6.1.apk.sha256` and prints the signing certificate
  SHA-256 fingerprint.

Keep the existing release certificate. Changing it would break in-place
updates from v1.6.

Licensed under the GNU General Public License v3.0 — see [LICENSE](LICENSE).

---

# Zecnero Miner (Android) — v1.6.1 (Português)

App simples para minerar **Zecnero (ZMR)** em celulares parados (arm64,
Android 8.0+), sem Termux. Cole seu endereço público `nu1...` — o campo nunca
vem preenchido e o app nunca pede frase de recuperação. Taxa do desenvolvedor
de **1%** (99 de cada 100 minutos para o seu endereço), visível na tela
principal e auditável no código-fonte público deste repositório.

**O Zecnero Miner é um projeto independente da comunidade. Não é feito,
revisado nem endossado pela equipe da Zecnero.** O certificado de assinatura
traz `O=Zecnero` só como rótulo; isso não significa que a equipe da Zecnero
fez ou aprovou este app.

## Instalação

1. Baixe o APK assinado na
   [release mais recente](https://github.com/Nelsonanjos22/zecnero-miner/releases).
   Enquanto a v1.6.1 não for publicada, o APK assinado atual é
   `zecnero-miner-v1.6.apk`.
   SHA-256 do APK v1.6 assinado:
   `49d9fe0ef37e23d98fec56278d0b18abc1fad8ca456c1ba19e6980f70aa21a66`.
   SHA-256 do certificado de assinatura (`CN=Zecnero Miner, O=Zecnero, C=BR`):
   `a56be8eb8f5317487eb0fdd51eeda1294f37926ce77b82f21b7283465f31c6b1`.
   O campo `O=Zecnero` é só um rótulo do certificado. Não use um hash de
   build anterior, não assinado ou de debug.
2. No computador, confira o arquivo antes de instalar:

   ```
   sha256sum zecnero-miner-v1.6.apk
   ```

   O resultado precisa ser igual ao SHA-256 publicado nessa Release (e ao
   conteúdo do arquivo `.sha256` correspondente). No Android, compare o mesmo
   hash com um aplicativo de checksum SHA-256.
3. **Quem vem da v1.5 ou anterior precisa desinstalar a versão antiga antes.**
   A partir da v1.6 o APK é assinado com a chave de release do projeto
   (as versões anteriores usavam chave de debug), e o Android recusa
   atualizar entre chaves diferentes. O endereço não fica salvo em outro
   lugar: copie o seu endereço `nu1...` antes de desinstalar e cole de novo.
   Da v1.6 para a v1.6.1 a chave é a mesma.
4. Abra o arquivo e permita **instalar de fontes desconhecidas** quando o
   Android pedir (instalação direta do APK, fora da Play Store).
5. Em **Ajustes**, cole seu endereço público `nu1...` e escolha o número de
   núcleos (padrão: 6). Em **Pool**, escolha a pool (padrão: oficial).
   Depois toque em **Minerar**.
6. Para parar, toque em **Parar** no app ou na notificação.

O `libxmrig.so` publicado (v1.6 e v1.6.1) foi compilado a partir de
[xmrig-zecnero](https://gitlab.com/zecnero/xmrig-zecnero) no commit
`4b7e89dffcbd8a28c22aeee35fd18308784f2c84`, com um único ajuste local em
`CMakeLists.txt` (no Android, `EXTRA_LIBS` = `dl log`), Android NDK r26d,
plataforma `android-26`, OpenSSL 3.3.2 e libuv 1.48.0. SHA-256 do
binário publicado:
`9c67cc175c6185e37f14684292d4db6e71702668f3d52bf6de31dc40dc393976`.
Os passos estão na seção em inglês *Embedded miner (`libxmrig.so`)* e
no script `scripts/build-libxmrig.sh`.

Use só em aparelho parado, na tomada e ventilado: mineração esquenta e
desgasta a bateria, e não há garantia de ganho. O modo leve de memória
**não** está disponível: na mainnet o `rx/zecnero2` só minera em
modo rápido com JIT.
