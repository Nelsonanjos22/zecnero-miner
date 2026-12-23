# Zecnero Miner (Android) — v1.5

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

1. Download `zecnero-miner.apk` from the
   [latest release](https://github.com/Nelsonanjos22/zecnero-miner/releases).
2. Open the file and allow **install from unknown sources** when Android asks
   (direct APK install, debug-signed, not on the Play Store).
3. In **Settings**, paste your public `nu1...` receiving address and pick the
   number of cores (default: 6). In **Pool**, pick a pool (default: official).
   Then tap **Mine**.
4. To stop, tap **Stop** in the app or in the notification.

Included pools: Official (`stratum.zecnero.org:3334`, TLS) and Rabid Pool
(`zmr.rabidmining.com:9033`, no TLS). Algorithm: `rx/zecnero2`.

## Features

- **4 languages:** Português, English, Español, Русский (Settings).
- **Update check:** since v1.4 the app checks this repository's releases and
  offers the new APK when one is published. Nothing downloads automatically.
  (v1.3 and earlier need one manual update to v1.4+.)
- **v1.5:** 10 s / 60 s / 15 min hashrate averages, pool ping, and real
  progress toward the 0.5 ZMR payout minimum on the official pool
  (credited + maturing balance, read from the pool's public API).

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
no Gradle). The embedded miner binary (`libxmrig.so`) is cross-compiled from
the official xmrig-zecnero source with Android NDK r26d; the script shows how.

---

# Zecnero Miner (Android) — v1.5 (Português)

App simples para minerar **Zecnero (ZMR)** em celulares parados (arm64,
Android 8.0+), sem Termux. Cole seu endereço público `nu1...` — o campo nunca
vem preenchido e o app nunca pede frase de recuperação. Taxa do desenvolvedor
de **1%** (99 de cada 100 minutos para o seu endereço), visível na tela
principal e auditável no código-fonte público deste repositório.

Instalação: baixe o APK na
[release mais recente](https://github.com/Nelsonanjos22/zecnero-miner/releases),
permita instalar de fontes desconhecidas, cole seu endereço em **Ajustes**,
escolha a pool e toque em **Minerar**. Use só em aparelho parado, na tomada e
ventilado: mineração esquenta e desgasta a bateria, e não há garantia de ganho.
