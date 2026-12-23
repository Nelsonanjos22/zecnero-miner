# Zecnero Miner (Android) — v1.5

App Android simples para minerar **Zecnero (ZMR)** em celulares parados
(arm64, Android 8.0+). Cole seu endereço `nu1...`, escolha núcleos e pool,
toque em **Minerar**. Mostra velocidade (H/s), shares aceitos, tempo rodando
e log, e continua minerando em segundo plano com a tela apagada
(serviço em primeiro plano + wake-lock).

## Instalação

1. Copie `zecnero-miner.apk` para o celular (ex.: pelo WhatsApp ou cabo USB).
2. Toque no arquivo e permita **instalar de fontes desconhecidas** quando o
   Android pedir (é um APK fora da Play Store, assinado com chave de debug).
3. Abra o app **Zecnero Miner**. Na aba **Ajustes**, cole seu endereço
   `nu1...` (só o endereço público de receber — **nunca** a frase de
   recuperação/seed; o app não pede seed em momento nenhum) e escolha os
   núcleos (padrão: 6). Na aba **Pool**, escolha a pool (padrão: oficial).
   Na aba **Minerar**, toque em **Minerar**.
4. Para parar, toque em **Parar** no app ou na notificação.

Pools incluídas: Oficial (`stratum.zecnero.org:3334`, TLS) e Rabid Pool
(`zmr.rabidmining.com:9033`, sem TLS). Algoritmo: `rx/zecnero2`.

## Tela estilo poster (novo na v1.3)

A tela principal ficou parecida com o poster do app: cabeçalho com o ícone
Z + "Zecnero Miner / ZMR", cartão grande de velocidade (HASHRATE) com
número em destaque e **gráfico de linha laranja** do histórico recente
(amostras em memória, desenhado com Canvas, sem biblioteca externa), três
cartões **Núcleos / Tempo ativo / Shares**, botão laranja grande
Minerar/Parar, cartão **Pool** com ponto verde quando conectado e
**navegação inferior** com 4 abas funcionais: **Minerar** (tela principal
+ registro), **Pool** (escolher Oficial/Rabid e ver detalhes), **Ajustes**
(idioma, endereço `nu1...`, núcleos e botão Verificar atualização) e
**Sobre** (versão, aviso completo da taxa do desenvolvedor, créditos ao
xmrig-zecnero e avisos de calor/bateria). Trocar de aba não interrompe a
mineração. O resumo da taxa de 1% continua visível na tela principal.

## Design (desde a v1.2)

Interface redesenhada nas cores oficiais da marca Zecnero: fundo escuro
Night (`#1F1F1F`)/Ink (`#141414`), cartões Panel (`#242424`) com cantos
arredondados e borda Edge (`#3A3A3A`), e Seam Orange (`#F26822`) como
destaque pontual — botão Minerar laranja com texto Night, ponto de status
laranja pulsante enquanto minera, acento no cartão da taxa do desenvolvedor
e no título. Números de status grandes (velocidade em destaque, shares e
tempo lado a lado), rótulos pequenos em maiúsculas e registro em cartão
escuro com texto mono. Ícone redesenhado: disco dividido na diagonal
(a "seam") laranja acima/cinza abaixo com Z claro. Nenhuma funcionalidade
mudou em relação à v1.1.

## Idiomas (desde a v1.1)

Na aba **Ajustes** há um seletor **Idioma** com 4 línguas: **Português** (padrão),
**English**, **Español** e **Русский**. A escolha fica salva no aparelho e
vale para todos os textos do app, incluindo o aviso da taxa do
desenvolvedor, status, botão Minerar/Parar e a notificação. Trocar o idioma
com a mineração rodando não interrompe o minerador. As linhas do registro
vindas do xmrig continuam em inglês (são a saída original do minerador).

## Botão "Verificar atualização" (configurado na v1.4)

Na aba **Ajustes** há o botão **Verificar atualização**. Desde a v1.4 ele
consulta a API pública do GitHub
(`https://api.github.com/repos/Nelsonanjos22/zecnero-miner/releases/latest`,
constante `UPDATE_URL` em `Config.java`) e compara a tag da Release mais
recente (ex.: `v1.4`) com a versão instalada.

- Se houver Release com tag maior e um APK anexado, o app mostra um diálogo
  com a nova versão e o botão **Baixar**, que abre o download do APK da
  Release no navegador. Nada é baixado nem instalado automaticamente.
- Se a Release mais recente for a própria versão instalada (ou menor),
  avisa que você já está na versão mais recente.
- Sem internet ou com erro de rede, mostra mensagem amigável.
- Para lançar uma atualização, basta publicar uma Release nova no GitHub
  com tag maior (ex.: `v1.5`) e o APK anexado — nenhum arquivo extra.
- Atenção: quem está na v1.3 ou anterior tem o botão ainda não configurado
  e precisa baixar a v1.4 uma vez manualmente pelo GitHub; da v1.4 em
  diante o botão funciona.

## Taxa do desenvolvedor: 1% (transparente)

A cada 100 minutos de mineração, **99 minutos são para o seu endereço e
1 minuto para o endereço do desenvolvedor** (worker `.devfee`), com aviso
visível na tela do app. É o modelo clássico dos mineradores e ajuda a manter
o projeto. O endereço do desenvolvedor fica numa constante única
(`DEV_ADDRESS` em `Config.java`); se estiver inválido, a taxa é desativada.

## Limitações honestas

- A v1.0 foi testada pelo Nelson num Moto G86 (~438 H/s, shares aceitos).
  As **v1.1 (multilíngue + botão de atualização), v1.2 (design nas cores
  da moeda) e v1.3 (tela estilo poster com gráfico e abas) ainda não foram
  testadas em aparelho real**; o minerador embutido é o mesmo da v1.0.
  Acompanhe os primeiros minutos: velocidade, gráfico, shares aceitos,
  troca de abas com a mineração rodando e calor.
- Mineração esquenta e desgasta a bateria: use **só em aparelhos parados**,
  na tomada, sem capa, em lugar ventilado. Não use no celular do dia a dia.
- Precisa de ~2,3 GB de RAM livre para o dataset do RandomX; aparelhos com
  4 GB funcionam no limite (o A03s do Nelson minerou a ~85 H/s com 6 núcleos
  via Termux), 3 GB provavelmente não.
- Só arm64 (a maioria dos Android atuais). Sem suporte a 32 bits.
- Zecnero é uma rede nova (mainnet desde 12/12/2026), sem mercado
  estabelecido: não há garantia de ganho. Minere como experimento.
- O APK é assinado com chave debug, para instalação direta (sideload);
  não está publicado em nenhuma loja.

## Código aberto / licenças

O minerador embutido é o **xmrig-zecnero**
(https://gitlab.com/zecnero/xmrig-zecnero), licença **GPL-3.0**; este app
deve manter o código aberto ao ser distribuído. libuv (MIT) e OpenSSL
(Apache-2.0) compilados estaticamente para arm64-android.

Ajuste feito para compilar no Android: em `CMakeLists.txt`, a linha
`set(EXTRA_LIBS pthread rt dl log)` do ramo Android virou `dl log`, porque
no Android (bionic) pthread/rt já fazem parte da libc.

## Como foi construído e verificado

- Minerador cross-compilado com Android NDK r26d (API 26, arm64-v8a,
  `-DWITH_HWLOC=OFF`, Release; OpenCL/CUDA e algoritmos não usados
  desativados), com libuv 1.48.0 e OpenSSL 3.3.2 estáticos.
  Binário: ELF aarch64, ~6,5 MB, dependendo só de bibliotecas do sistema
  (libc, libm, libdl, liblog) — verificado com `llvm-readelf -d`.
- APK montado com `build-apk.sh` (aapt2 → javac → d8 → zipalign →
  apksigner, sem Gradle).
- Verificações: `apksigner verify` OK (esquemas v2/v3), `aapt dump badging`
  (pacote `br.zecnero.miner`, versão 1.4 / versionCode 5, minSdk 26, targetSdk 34) e
  `unzip -l` confirmando `lib/arm64-v8a/libxmrig.so` dentro do APK.
- SHA-256 do APK entregue: ver relatório de entrega (o hash muda a cada
  rebuild).

## Novidades da v1.5

- Médias de velocidade de 10 s / 60 s / 15 min ao lado do hashrate
  principal, calculadas das amostras coletadas para o gráfico.
- Ping da pool selecionada (tempo de conexão TCP ao stratum), no cartão
  da pool, atualizado a cada 15 s sem travar a tela.
- Progresso até o pagamento mínimo: na pool oficial, o app consulta a
  API pública documentada (`GET https://pool.zecnero.org/api/miner/<endereço>`,
  no máximo 1 vez por minuto) e mostra "Minerado: X / 0,5 ZMR" com barra
  de progresso (saldo creditado + aguardando maturar). Sem leitura
  confiável — ou na Rabid Pool (mínimo 0,3 ZMR) — mostra só o mínimo de
  pagamento, sem inventar número. Botão abre a página do endereço na
  pool oficial.
- Transparência reforçada na tela principal: "Seu endereço, sua moeda:
  99% do tempo minera para você. Taxa do desenvolvedor: só 1% do tempo".
  A mecânica da taxa não mudou.
