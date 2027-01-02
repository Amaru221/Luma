<div align="center">
  <img src="docs/readme/banner.png" alt="Luma — Sua ilha dinâmica sobre qualquer app" width="100%" />

  <h3>Uma ilha dinâmica, viva e interativa para qualquer Android.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC98?style=for-the-badge&logo=android&logoColor=white">
    <img alt="Kotlin 2.0" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Jetpack Compose · Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%206-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  </p>
  <p>
    <img alt="315 testes unitários" src="https://img.shields.io/badge/tests-315%20passando-2EA043?style=flat-square">
    <img alt="108 goldens" src="https://img.shields.io/badge/goldens-108-2EA043?style=flat-square">
    <img alt="APK release 1,9 MB" src="https://img.shields.io/badge/APK%20release-1%2C9%20MB-7C5CFF?style=flat-square">
    <img alt="Consumo ≈ 0,10 %/h" src="https://img.shields.io/badge/consumo-≈%200%2C10%20%25%2Fh-7C5CFF?style=flat-square">
  </p>
</div>

<p align="center">
  <a href="README.md">English</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <b>Português</b>
</p>

O **Luma** transforma o recorte da câmera do seu celular em uma **ilha dinâmica**: uma cápsula preta que flutua sobre qualquer app e se transforma em cartões vivos para música, carregamento, lanterna, notificações, chamadas, clima ou VPN. Não é uma demo estática: lê o estado real do telefone, reage aos seus toques e sai da frente quando você não precisa.

Feito em **Kotlin + Jetpack Compose**, com um núcleo puro (sem Android) para a máquina de estados e a física das molas, um renderer compartilhado entre a demo e o overlay real, e um laboratório para inspecionar o morphing quadro a quadro.

> **Nota da marca:** na rodada 31 o app passou de *Floating Island* para **Luma** (novo nome, ícone adaptativo aurora, camada monochrome e ícone de status redesenhado). O `applicationId` `com.floatingisland.app` e os nomes internos foram mantidos para não quebrar atualizações.

<p align="center">
  <img src="docs/readme/icon.png" width="96" alt="Ícone do Luma" />
</p>

---

## 📥 Baixar · Release 1.8.5

| Arquivo | O que é |
|---|---|
| **[`releases/luma-1.8.5.apk`](releases/luma-1.8.5.apk)** | APK release **assinado** (R8 + shrinkResources, 2 046 191 B ~ 2,05 MB), pronto para Android 8.0+. Inclui todos os recursos e correções da 1.8.4 (pílula e widgets Liquid Glass claros, gaveta de apps ao segurar com até 8 apps e ferramentas, seek de vídeo, chamadas VoIP, widget de clima e mais) além da **1.8.5**: avisos de bateria minimalistas («100%» carga completa e «15%» bateria baixa com tick de alerta/exclamação personalizável), ícone riscado + X nos avisos de estado desconectados/desligados, gaveta de apps só com ícones sem nomes, correção do rodapé do seletor de apps e seek de vídeo/mídia mais confiável. |
| [`releases/RELEASE_NOTES.md`](releases/RELEASE_NOTES.md) | Notas da versão em inglês apenas desta versão (novidades, instalação, permissões, assinatura e como reproduzir). É também o corpo da release no GitHub. |
| [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt) | SHA-256 do APK e do mapping R8 comprimido (`luma-1.8.5-mapping.txt.gz`). |
| [`signing/`](signing/README.md) | Chave de distribuição autoassinada (`luma-release.jks` + `keystore.properties`) para gerar a release com a mesma assinatura. |

SHA-256 do APK: `64bc7a2f52b7b43c4fdc893c18da147f21a7a6528800fe5cbb57c5cb0cf87135`.

**Atualizações in-app:** em Início → **Sobre a versão**, o Luma verifica a última release publicada em [GitHub Releases](https://github.com/Amaru221/Luma/releases) e baixa e instala com um toque (com a permissão «Instalar apps desconhecidos»). Para publicar uma nova versão: aumente `versionCode`/`versionName`, compile `.\gradlew.bat :app:assembleRelease`, copie o APK para `releases/luma-X.Y.Z.apk` e crie a release do GitHub com a tag `vX.Y.Z` e esse APK (`gh release create vX.Y.Z releases/luma-X.Y.Z.apk --notes-file releases/RELEASE_NOTES.md`). Substitua `RELEASE_NOTES.md` pelas **notas em inglês apenas dessa versão** — não copie versões anteriores. Impressão digital do certificado de assinatura (SHA-256): `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`.

```powershell
adb install -r releases\luma-1.8.5.apk
```

> **Vindo de um APK debug?** A release é assinada com a chave do Luma, não com a chave debug: o Android não atualiza por cima de outra assinatura (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Desinstale primeiro a versão anterior (os ajustes são perdidos) e instale este APK; as próximas releases com a mesma chave serão instaladas por cima.

### ⚠️ O Play Protect ou os « ajustes restritos » bloqueiam a instalação? (aviso amigável)

O Luma é distribuído **fora do Google Play**, assinado com sua própria chave de distribuição (SHA-256 acima) e usa permissões sensíveis (acessibilidade, sobreposição e acesso a notificações). Por isso o Android e o Play Protect podem mostrar um aviso ou bloquear a instalação. **O app está limpo**: sem rastreadores, sem anúncios e sem conexões ocultas; todo o código está neste repositório e o APK corresponde ao SHA-256 publicado.

- **O Play Protect diz que o app é perigoso ou bloqueia a instalação:** abra **Play Store → perfil → Play Protect → engrenagem**, desative temporariamente **Analisar apps com o Play Protect**, instale `luma-1.8.5.apk` **de Arquivos ou do navegador** (o atualizador interno nem sempre mostra o atalho «Instalar mesmo assim») e reative o Play Protect depois. Se aparecer **Mais detalhes → Instalar mesmo assim**, use essa opção.
- **«Acesso negado» ao ativar Acessibilidade (ajustes restritos do Android 13+):** abra **Ajustes → Apps → Ver todos os apps → Luma → ⋮ → Permitir ajustes restritos** e confirme com PIN/biometria; depois ative **Acessibilidade → Apps baixados → Luma**. Se o menu não aparecer, tente ativar Acessibilidade uma vez para surgir a negação e repita.
- **Verifique você mesmo:** compare o SHA-256 do APK com `releases/SHA256SUMS.txt` ou deixe seu **agente de IA de confiança** revisar o repositório e o APK antes de instalar. Conferir é sempre uma boa ideia, sem problema nenhum.

---

## ✨ O que torna o Luma especial

- **Uma só ilha, dois renderers gêmeos.** O mesmo `IslandStage` é usado na demo, no Lab e no overlay real: o que você vê na tela é exatamente o que flutuará sobre seus apps.
- **Overlay real por acessibilidade.** Desenha **acima da barra de status**, da tela de bloqueio e de apps em tela cheia; os toques fora da ilha passam para o app de baixo.
- **Duas janelas de limites fixos.** Uma compacta ao redor do recorte e outra em tela cheia para cartões, alertas e morphing. Nenhuma muda de tamanho ou posição: adeus tremor do Android 16.
- **Alertas que não interrompem.** Os alertas são visíveis mas **não táteis**; só o cartão aberto captura toques. A ilha se esconde com a gaveta de notificações ou quando a barra de status desaparece (jogos, vídeo em tela cheia).
- **Integrações de verdade.** Notificações com resposta inline, **mídia de música e vídeo** (YouTube, Flow…), lanterna, volume, bateria, chamadas telefônicas, **WhatsApp, Telegram, Signal, Discord, X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky e Mastodon** (mensagens e notificações sociais com o **ícone próprio da marca por padrão**, nome ou foto do contato, resposta inline e chamadas VoIP), Tailscale, **clima com reserva Open-Meteo e paisagem noturna** e alertas de estado do sistema.
- **Onboarding guiado, regras e recuperação.** Onboarding de permissões em duas etapas com status ao vivo; **Não perturbe**, cooldown por app, TTL configurável e limpeza ao voltar; recuperação da pílula ativa e da fila após a morte do processo; e **ordem livre das pílulas** com widgets Idle de relógio e clima simultâneos.
- **Cada pílula do seu jeito.** Toque na bolha de ícone (com lápis) de qualquer linha do Início para abrir seu **painel de personalização**: pré-visualização fiel da pílula real, lados Esq./Dir., animação e variantes de conteúdo, **nome ou foto do contato**, **ícone próprio de cada app**, 16 cores por lado, preenchimento, 5 formas, 4 efeitos, animação de entrada própria com sua cor e o tick direito (8 ícones, 5 molduras, 15 cores + Automático). Os 29 ícones de pílulas, alertas e cartões continuam disponíveis; os de Demo/Lab ficam em Ajustes → Ícones → «Outros ícones».
- **Dois acabamentos de cápsula.** **Normal** (preta clássica) ou **Liquid Glass** (vidro claro com brilho diagonal branco, borda branca, brilho interno e controles de widgets de vidro), com pré-visualização ao vivo e troca instantânea.
- **Recorte da câmera ajustável.** Guia vermelha com anel branco sobre a pílula real enquanto você move os sliders de largura e altura; a altura aumenta a cápsula (até 38 dp) e as setas ↑ ↓ ← → movem a ilha em passos de 2 dp, sempre com **Redefinir**.
- **Rápida e leve.** APK release com R8 de **~2,0 MB**; inicialização a frio de **273,7 ms** com Baseline Profile em um Nothing A065; **≈ 0,10 %/h** de bateria medidos em uso real.

---

## 📸 Capturas

### Pílulas

<p align="center">
  <img src="docs/readme/pills.png" width="620" alt="Pílulas do Luma em um Nothing Phone 2: carregamento, mensagem do Signal com nome, mensagem do Discord, chamada e relógio em repouso" />
</p>

<p align="center"><sub>Pílulas capturadas em um Nothing Phone 2 (A065) real com Luma 1.7.0: anel de carga, mensagem do Signal com o nome do contato, mensagem do Discord, chamada do Signal, pílula de chamada e relógio em repouso.</sub></p>

### Cartões

<p align="center">
  <img src="docs/readme/cards.jpg" width="860" alt="Cartões do Luma: música, clima, controles, notificação, timer, código de barras, notas, navegação, transferência e Tailscale" />
</p>

### Mensagens e chamadas

<p align="center">
  <img src="docs/readme/messages.png" width="860" alt="Luma no Nothing Phone 2: cartão de chamada recebida do Signal, cartão de mensagem do Discord e pílulas de Signal/Discord com seus ícones de marca" />
</p>

### No celular

| Início | Ajustes | Overlay no launcher | Tela de bloqueio |
|:---:|:---:|:---:|:---:|
| <img src="docs/readme/home.jpg" width="190" alt="Início do Luma" /> | <img src="docs/readme/settings.jpg" width="190" alt="Folha de ajustes" /> | <img src="docs/readme/overlay.jpg" width="190" alt="Pílula do Signal sobre o launcher" /> | <img src="docs/readme/lock.jpg" width="190" alt="Alerta de bloqueio com cadeado e tick" /> |

### Personalização por pílula (Nothing Phone 2)

<p align="center">
  <img src="docs/readme/customization.png" width="860" alt="Painel de personalização por pílula no Nothing Phone 2: nome e foto do contato e opções de ícone de marca" />
</p>

<p align="center"><sub>Painel real em um Nothing Phone 2: pré-visualização fiel da pílula e do alerta de exemplo, <b>Contador / Nome / Foto</b> para o contato na pílula (esquerda e centro) e o ícone próprio do app como opção padrão na aba Ícone (direita).</sub></p>

### Clima: paisagem noturna e Open-Meteo (Nothing Phone 2)

<p align="center">
  <img src="docs/readme/weather.png" width="860" alt="Cartão de clima noturno com lua crescente e aviso de localização por IP da Open-Meteo no Nothing Phone 2" />
</p>

<p align="center"><sub>Esquerda: cartão Idle do clima real à noite em um Nothing Phone 2 (céu profundo, lua crescente, estrelas, chuva) em vez da paisagem diurna. Direita: o Início mostra a fonte Open-Meteo, o selo de localização aproximada por IP, um aviso claro e <b>Atualizar / Permitir GPS</b>.</sub></p>

### Cartão do Tailscale

<p align="center">
  <img src="docs/readme/tailscale.png" width="860" alt="Cartão do Tailscale: 160 dp antes e 100 dp agora, conectado e desconectado" />
</p>

<p align="center"><sub>De 160 dp para 100 dp: cabeçalho compacto com estado em uma linha, sem chip «On/Off» e ações mais finas. Com a VPN desconectada, o Tailscale Off espera na fila sem cobrir o Idle, mas pode ser visto deslizando a pílula lateralmente entre as ativas.</sub></p>

### Animações de entrada

<p align="center">
  <img src="docs/readme/effects.jpg" width="100%" alt="Oito animações de entrada: nenhuma, faíscas, radar, ondulado, halo, pixels, Vice City e halftone" />
</p>

<details>
<summary><b>Alertas de estado do sistema (22 capturas)</b></summary>
<br/>

<p align="center">
  <img src="docs/readme/alerts.png" width="720" alt="Alertas de estado: bloqueio, Wi-Fi, fones, Bluetooth, modo avião, Não perturbe, localização, USB e mais" />
</p>
</details>

Mais de 200 capturas do processo (emulador e Nothing A065) em [`docs/screenshots/`](docs/screenshots).

---

## 🧩 Funcionalidades

| Área | O que inclui |
|---|---|
| **Cápsula e cartões** | Cápsula compacta com recorte da câmera + **16 cartões**: Música, Carregamento, Lanterna, Notificação, Gravação, Timer, Controles rápidos, Volume, Transferência, Código de barras, Notas, Navegação, Busca de apps e Idle (relógio + clima). Pilha de cartões com mini-cartões promovíveis, swipe horizontal para alternar pílulas e gestos de arrasto em seek/brilho. |
| **Gaveta de apps ao manter pressionado** | Mantenha a pílula compacta pressionada para abrir um cartão Material 3 com até **8 acessos**: apps instaladas (ícones reais, busca, máximo 8) e ferramentas integradas: lanterna (acende o flash real e abre o widget), gravador (gravação real AAC/MP4 com permissão de microfone, pausa/retomar e parar) e cronômetro (pausa e reinício). A grade se adapta ao número de acessos (1-4 em uma linha, 5-6 em 3 colunas, 7-8 em 4 colunas) e a pílula anterior volta ao fechar a gaveta. Os tiles mostram apenas ícones (sem nomes de apps/ferramentas); o nome fica como descrição de acessibilidade. |
| **Carregamento** | Anel verde luminoso que começa no topo central, varre para a direita e fecha em 100 %; a pílula de carregamento permanece enquanto o celular está conectado e deixa música, notificações e HUD de volume passarem por cima. Alertas de **carga completa** e **bateria fraca**. |
| **Notificações** | `NotificationListenerService` real: agrupamento por app, texto longo, ações diretas, descarte real e **resposta inline** com `RemoteInput` (`ReplyActivity`). Pulsos compactos apenas com o remetente. Interruptores por tipo em Início. |
| **Chats: WhatsApp, Telegram, Signal e Discord** | Mensagens de WhatsApp / Business, Telegram / X / Plus, **Signal** e **Discord** com identidade de cor própria, remetente, pré-visualização e resposta inline. **Chamadas VoIP** de voz e vídeo via `Notification.CallStyle`: pílula com o **logo do app**, cartão e ações reais Atender / Recusar / Desligar / Silenciar. As mensagens são anunciadas pela própria pílula compacta (sem alerta secundária), as chamadas recebidas mostram o nome do contato na pílula compacta e as mensagens vêm ativadas por padrão; as chamadas são opcionais por app, com interruptores próprios em Início. |
| **Chamadas telefônicas** | Pílula e cartão próprios com `TelephonyCallback`; Atender, Recusar, Desligar e Silenciar; convive com chamadas VoIP. |
| **Música, vídeo e volume** | `MediaSessionManager`: título, artista, capa real, play/pause, anterior/próxima e seek no `MediaController`; `MediaSessionPolicy` também reconhece **vídeos** (YouTube, Flow…): sessões em `BUFFERING` ou sem metadados, com tecla de mídia de reserva se o app ignorar o transporte. Volume real do sistema com `AudioManager`, mudo/desmudo, sincronização com teclas físicas e **HUD** no overlay. |
| **Pílulas de mensagem: nome ou foto do contato** | Escolha **Contador / Nome / Foto** para cada app de chat no painel da pílula. **Nome** substitui o contador da asa direita pelo nome de quem escreve na cor da marca do app; **Foto** usa a foto enviada pela notificação (ícone do remetente de `MessagingStyle` ou ícone grande) e, se faltar, mostra a inicial. A cápsula cresce de forma simétrica para manter o recorte centralizado, e o contador ganha espaço extra para não ser cortado. |
| **Liquid Glass** | Estilo opcional (**Normal / Liquid Glass**) com pré-visualização ao vivo: vidro claro tipo CSS desenhado em Compose (véu índigo `#0f1021` para legibilidade, brilho diagonal branco, manchas de luz do tema, borda branca com brilho/reflexo interno, traços especulares e lente inferior colorida; sem pontos de luz); aplicado à pílula, alertas, pílulas empilhadas e **aos 16 cartões** (fundos translúcidos ~34 % + casca de vidro) com controles de widgets como teclas/botões de vidro e tiles de controles rápidos; salvo em DataStore (`pill_style`). Sem blur nativo de janela para não bloquear a tela de bloqueio (introduzido na 1.3.4 retirada e corrigido na 1.3.5). Início, Ajustes e o estilo sólido mantêm seu tema original. |
| **Lanterna, bateria e relógio** | Lanterna real com `CameraManager` (brilho por níveis se o HAL suportar; no Nothing A065 é indicado que o brilho é fixo). Bateria, carregamento e Idle com hora, clima e bateria. |
| **Estado do sistema** | Alertas com ícone + tick animado para bloqueio/desbloqueio (o cadeado fecha ao bloquear e abre com a animação inversa ao desbloquear, também sobre a tela de bloqueio), Wi-Fi, fones, Bluetooth, modo avião, Não perturbe, localização, USB, roteador, NFC, economia de bateria, silencioso/vibração e dados móveis. Em Início, **interruptores individuais** (mesmo estilo dos demais, com o ícone de cada alerta) para escolher quais exibir, com «Desmarcar todos / Marcar todos», salvos em DataStore. Os avisos de desconexão/desligado mantêm o ícone riscado e mostram um X à direita. |
| **Tailscale, clima e controles rápidos** | Pílula com cadeado animado e **cartão minimalista de 100 dp** (estado em uma linha «VPN conectada / desconectada», conectar / desconectar e chip discreto «Abrir app»). **Com a VPN desconectada não cobre a pílula Idle**, mas continua sendo uma pílula ativa: **deslize lateralmente para vê-la** (ou promova-a da pilha) e conecte-a; quando a fila esvazia, o Idle volta. **Clima:** leitura real do app de clima do celular ou reserva **Open-Meteo** pela internet (sem app extra nem chave de API). A localização vem do **GPS/rede** se houver permissão; se não, de uma **consulta de IP** aproximada; Início e Live mostram a fonte, o selo **Localização por IP (aprox.) / Localização por GPS / Notificação do celular**, um aviso claro e botões **Atualizar / Permitir GPS**. Temperatura, condição, sensação, H/L, UV, vento e umidade. O cartão Idle usa **paisagem noturna com lua crescente** à noite e a paisagem diurna de dia (`is_day` da Open-Meteo se existir; se não, o relógio real 24 h: noite 19:00–05:59); o chip do clima mostra lua em vez de sol à noite. Controles rápidos com painel de Internet, Bluetooth, DND e lanterna. |
| **Início, Demo, Lab e Live** | Início localizado em **ES / EN / FR / PT** (idioma do sistema automático, inglês como reserva) com estado do overlay, permissões e interruptores persistidos (DataStore) agrupados por natureza: Carregamento e bateria, Ilha e repouso, Mensageria, Chamadas e notificações, Música/lanterna/volume, Rede e clima, Bloqueio e tela. Demo interativa com 14 toggles; Lab com scrub 0–1, rigidez, damping, slow-mo, HUD e replay; Live com o estado de cada fonte, o selo IP/GPS do clima e testes de ponta a ponta de mensagens e chamadas de WhatsApp, Telegram, Signal e Discord, clima, mídia e respostas. |
| **Ajustes** | Folha Material 3: **recorte da câmera primeiro**; ao abrir a folha a **pílula real fica ancorada no topo sobre a barra de status** com o recorte destacado em **vermelho e anel branco**, ajustado ao vivo com os sliders de largura e altura (a altura aumenta a cápsula até 38 dp); **setas ↑ ↓ ← →** abaixo dos sliders movem a ilha em passos de 2 dp (janela, recorte da câmera e pré-visualização se movem juntos) com **Redefinir**; cartões expandidos sempre centralizados; diálogo próprio que não fecha ao rolar; aparência (Material You ou 6 paletas), animação, auto-recolhimento, hápticos, overlay, efeitos de entrada, botão **Redefinir valores** com confirmação e mais. O rodapé **Concluído** fica acima da barra de gestos em celulares Android 16 como o Nothing A065. |
| **Painel de personalização por pílula** | Abre pela bolha de ícone (com lápis) de qualquer linha do Início: **pré-visualização fiel ao vivo** da pílula real e de um alerta de exemplo em tamanho real (geometria exata de `IslandDimens`, asas divididas pelo recorte da câmera, recorte escuro, anel de carga, Liquid Glass, tamanho real) com seletores **Esq. / Dir.** ao redor da cápsula. **Conteúdo:** animação (Parada / Pulso / Brilho), velocidade (0,5x–2x), variante de conteúdo (Original / Compacto / Destaque) e **Contato na pílula** (Contador / Nome / Foto) em linhas de mensagem. **Ícone:** opções de desenho por pílula, incluindo o **ícone próprio de cada app** de chat (WhatsApp, Telegram, Signal, Discord) como opção padrão em mensagens. **Cor:** 16 paletas por lado (Automático + 15), sincronizadas com o Início e o tick direito. **Estilo:** preenchimento do ícone (Tonificado / Preenchido / Simples), 5 formas e 4 efeitos (Nenhum / Brilho / Halo / Sombra), aplicados de forma consistente a Carregamento, Clima em repouso, ícones de marca, Tailscale, chamadas e pulsos de alerta. **Entrada:** animação de entrada própria por pílula (Global herdada, Nenhum ou qualquer um dos 7 efeitos) com sua própria cor (Automático + 15 cores); o Vice City mantém sua paleta fixa de pôr do sol. **Mostrar evento** reproduz o alerta de exemplo; **Redefinir lado / tudo** e persistência em DataStore; personalizações antigas continuam compatíveis. |
| **Ticks e biblioteca de ícones** | Cada pílula guarda seu próprio tick direito (11 ícones: tick, alerta, exclamação, cruz, brilho, estrela, coração, raio, sino, tick duplo e polegar; 5 molduras: redondo, quadrado arredondado, quadrado, losango ou sem moldura; e 15 cores + Automático). Os **29 ícones** de pílulas, alertas e cartões continuam disponíveis; os de Demo/Lab ficam em Ajustes → Ícones → «Outros ícones». Todos os seletores (ticks, ícones, cores, estilos, efeitos, paletas) usam um **`ChoiceCarousel`** horizontal e são salvos em DataStore. |
| **Entrada e acabamento visual** | 8 animações de entrada (Nenhuma, **Faíscas, Radar e Ondulado renovados**, Halo, Pixels, Vice City e Halftone) com **pré-visualização ao vivo** acima dos chips, `AnimatedTick` personalizável, `AnimatedPadlock`, `WaveSlider`, anel de carregamento, cartões full-bleed ao redor do recorte e **desdobramento da pílula do centro (a câmera) para os lados** ao fechar a gaveta de notificações. |

> A interface, os textos do sistema e os alertas estão localizados em **ES / EN / FR / PT** (idioma do sistema automático, inglês como reserva). Algumas capturas de referência e o conteúdo de exemplo do laboratório mantêm textos em inglês.

---

## 🏗️ Arquitetura

```mermaid
flowchart TB
    subgraph sources["Fontes reais"]
        direction TB
        N["Notificações<br/>ListenerService · ações · RemoteInput"]
        M["MediaSession · Volume · Lanterna · Bateria"]
        S["Estado do sistema<br/>Wi-Fi · BT · DND · VPN · clima"]
        C["Chamadas<br/>Telefone · WhatsApp · Telegram · Signal · Discord"]
    end

    subgraph core["island-core · Kotlin/JVM puro"]
        R["IslandReducer<br/>Hidden · Compact · Expanded · Alert · Dismissing"]
        T["IslandDimens + IslandMotionTokens<br/>geometria e molas"]
        R --> T
    end

    subgraph app[":app · Android + Compose"]
        CO["IslandCoordinator<br/>ator · único escritor"]
        ST["StateFlow de IslandState"]
        STAGE["IslandStage<br/>mesmo renderer em Demo e Overlay"]
        DEMO["Início · Demo · Lab · Live"]
        OV["IslandOverlaySession<br/>janelas Tight + Fullscreen"]
        CO --> ST --> STAGE
        STAGE --> DEMO
        STAGE --> OV
    end

    sources --> CO
    CO -- "reduce(state, intent)" --> R
    T --> STAGE
    OV --> WM["WindowManager<br/>Acessibilidade / System overlay"]
```

- **`island-core`** não conhece Android: modelo (`IslandItem`, `IslandAlert`, prioridades), máquina de estados (`IslandState`, `IslandIntent`, `IslandReducer`) e tokens de movimento/geometria. Testado como Kotlin/JVM puro.
- **`IslandCoordinator`** é o único escritor do estado: recebe eventos por um `Channel`, reduz, agenda timers de retenção/auto-recolhimento e expõe `StateFlow<IslandState>`.
- **`IslandStage`** desenha a cápsula, os alertas e os cartões com um `StageController` que anima a partir do estado; demo e overlay compartilham exatamente o mesmo renderer.
- **`IslandOverlaySession`** traduz esse estado em duas janelas `WindowManager` de limites fixos e decide qual janela é tocável a cada momento.

### O overlay em detalhe

| Peça | Como funciona |
|---|---|
| **Motor** | `Auto` usa `IslandAccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`) se ativo, pois é o único que o Android deixa desenhar sobre a barra de status e a tela de bloqueio. Também existe o motor `System overlay` (`TYPE_APPLICATION_OVERLAY`, requer «Desenhar sobre outros apps»). |
| **Duas janelas** | `Tight` (compacta, ao redor do recorte) e `main` (tela cheia, para cartões, alertas e morphing). Nenhuma muda de tamanho ou posição; o hand-off é sincronizado com `OnDrawListener` para não haver quadros vazios nem saltos. |
| **Modos de `main`** | `Hidden`, `Passthrough` (visível mas `FLAG_NOT_TOUCHABLE`) e `Touchable` (só com cartão expandido). Alertas são sempre `Passthrough`: visíveis, mas os toques chegam ao app de baixo. |
| **Gaveta e imersivo** | `SystemUiRules` classifica as janelas do sistema: se a gaveta ocupa ≥ 35 % da tela ou a barra de status desaparece, a ilha se esconde; ao fechar ou voltar a barra, reaparece. |
| **Configuração e rotação** | A sessão se ancora ao cutout real, suporta mudanças de orientação e reposiciona as janelas. |
| **Privacidade** | O serviço de acessibilidade só usa eventos de janela para saber o que está na frente (gaveta, apps imersivos); não lê nem armazena o texto da tela. Toques fora da ilha não passam pelo Luma. |

> Após instalar uma nova versão pode ser necessário **desativar e reativar** o serviço de acessibilidade para o Android vinculá-lo novamente. `uiautomator dump` também reconecta o serviço e pode causar erros transitórios de `addView`; desativar/reativar recupera.

---

## 🚀 Compilar e executar

**Requisitos:** JDK 17, Android SDK Platform 35 e um emulador ou dispositivo com Android 8.0+ (API 26). O projeto usa Gradle 8.11.1 (wrapper incluído), AGP 8.7.3 e Kotlin 2.0.21. Sem Hilt nem framework de rede: apenas Compose, DataStore e ProfileInstaller.

```bash
git clone https://github.com/Amaru221/Luma.git
cd Luma

# Testes JVM (96 do núcleo + 219 do app = 315)
./gradlew :island-core:test :app:testDebugUnitTest

# APK debug
./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk  (~21 MB)

# APK release minificado R8 e ASSINADO (chave signing/luma-release.jks; ver signing/README.md)
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk  (~2,05 MB, assinado e instalável)
# (se faltar signing/keystore.properties, o build gera app-release-unsigned.apk sem assinatura)

# Build release-like não debugável para medir desempenho
./gradlew :app:assembleBenchmark
# → app/build/outputs/apk/benchmark/app-benchmark.apk
```

No Windows use `.\gradlew.bat` com os mesmos argumentos. Instalar e abrir:

```powershell
# release empacotada (assinada) ou APK debug recém-compilado
adb install -r releases\luma-1.8.5.apk
# adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

### Ativar o overlay

No app: **Início → Ativar ilha flutuante** (abre Ajustes → Acessibilidade se necessário). Via ADB:

```powershell
adb shell settings put secure enabled_accessibility_services com.floatingisland.app/com.floatingisland.app.overlay.IslandAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener com.floatingisland.app/com.floatingisland.app.events.IslandNotificationListenerService
adb shell pm grant com.floatingisland.app android.permission.POST_NOTIFICATIONS
adb shell appops set com.floatingisland.app SYSTEM_ALERT_WINDOW allow
```

A aba **Live** permite publicar notificações de teste (resposta inline, WhatsApp, Telegram, Signal e Discord com voz/vídeo, clima, mídia…) e ver o estado de cada fonte em tempo real.

### Testes, goldens e desempenho

```powershell
# Verificar os 108 goldens em emulador/dispositivo
$env:ANDROID_SERIAL = "emulator-5554"
.\gradlew.bat :app:connectedDebugAndroidTest

# Regravar goldens (a instrumentação é lançada manualmente para extraí-los)
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w -e recordGoldens true com.floatingisland.app.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.floatingisland.app/files/goldens/. app\src\androidTest\assets\goldens\

# Baseline Profile de classes (regenerar se as fontes mudarem) e medições
python tools\generate_baseline_profile.py
python tools\perf_suite.py
.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
```

---

## 📊 Desempenho, qualidade e bateria

| Métrica | Resultado | Onde |
|---|---|---|
| Testes unitários | **315 passando** (96 `island-core` + 219 `:app`) | `./gradlew :island-core:test :app:testDebugUnitTest` |
| Golden screenshots | **108** capturas de referência Compose | `app/src/androidTest/assets/goldens/` |
| Inicialização a frio · Nothing A065 (Android 16) | **273,7 ms** com Baseline Profile vs 311,2 ms sem (**−12,1 %**) | [`macrobenchmark_phone.md`](docs/measurements/macrobenchmark_phone.md) |
| Animação com toques reais · Nothing A065 | 1 153 quadros, **0,35 % janky**, 0 vsync perdidos, **89,8 Hz** | [`perf_phone.md`](docs/measurements/perf_phone.md) |
| Inicialização e quadros · emulador API 34 (sem GPU) | 1 354 ms de inicialização; linha de base comparável entre rodadas | [`perf_emulator.md`](docs/measurements/perf_emulator.md) |
| Consumo · Nothing A065 | **≈ 0,10 %/h** em média (≈ 2,4 %/dia): 0,15 %/h com tela ligada, 0,04 %/h em repouso; só CPU | `workflow_state.md` (R30) |
| Tamanho do APK | debug **~18–21 MB** · release R8 assinado **2,05 MB** (`releases/luma-1.8.5.apk`) · benchmark **1,63 MB** | `releases/` · `app/build/outputs/apk/` |

O **Baseline Profile** (290 regras de classe) fica empacotado em `assets/dexopt/baseline.prof` com `profileinstaller`. O módulo `:benchmark` usa Macrobenchmark oficial (`StartupTimingMetric` e `FrameTimingMetric`). O Luma 1.8.5 limita animações decorativas lentas a 20-30 fps, separa o wallpaper da Demo em camadas estáticas e móveis, pausa a Demo fora do primeiro plano e substitui os sondeos em segundo plano por fontes orientadas a eventos; o morphing e os gestos interativos mantêm atualização completa. A validação final de FPS/bateria em hardware físico ainda está pendente (N18) e 120 Hz não é forçado.

---

## 📁 Estrutura do repositório

```text
Luma/
├── island-core/                  # Kotlin/JVM puro + testes
│   └── src/main/kotlin/com/floatingisland/core/
│       ├── model/                # IslandItem, IslandAlert, prioridades
│       ├── machine/              # IslandState, IslandIntent, IslandReducer
│       └── motion/               # IslandDimens, IslandMotionTokens
├── app/                          # Android + Jetpack Compose + Material 3
│   └── src/main/java/com/floatingisland/app/
│       ├── data/                 # IslandSettings, SettingsRepository (DataStore), IconCustomization
│       ├── events/               # notificações, mídia, chamadas, WhatsApp/Telegram/Signal/Discord, clima + Open-Meteo, Tailscale…
│       ├── island/               # IslandCoordinator
│       ├── overlay/              # IslandOverlaySession, AccessibilityService, SystemUiRules, OverlayState
│       └── ui/
│           ├── brand/            # LumaMark
│           ├── home/             # HomeScreen
│           ├── island/           # IslandStage, pílulas, cartões, pilha, animações, IconStyle
│           ├── demo/             # DemoDock, DemoScreen, GlassControls, AuroraWallpaper
│           ├── settings/         # IslandSettingsSheet, IconCustomizationDialog, diálogos de atualização
│           └── reply/            # ReplyActivity (RemoteInput)
├── benchmark/                    # Macrobenchmark (Startup + FrameTiming)
├── docs/
│   ├── readme/                   # Assets do README
│   ├── MOTION_SPEC.md            # estados, transições, tokens, gestos e overlay
│   ├── ITERATION_LOG.md          # diário de rodadas do ciclo de refinamento
│   ├── screenshots/              # 200+ capturas de emulador e telefone
│   └── measurements/             # perfis, transições e resultados de desempenho
├── tools/                        # analisadores de desempenho e baseline profile
├── workflow_state.md             # estado vivo do projeto e contrato por rodada
├── README.md                     # README em inglês (padrão)
├── README.es.md / README.fr.md / README.pt.md
└── releases/                     # APK, mapping, RELEASE_NOTES.md, SHA256SUMS.txt
```

---

## 📚 Documentação

- [`README.md`](README.md) · [`README.es.md`](README.es.md) · [`README.fr.md`](README.fr.md) — este README em inglês, espanhol e francês.
- [`docs/MOTION_SPEC.md`](docs/MOTION_SPEC.md) — especificação de estados, curvas, geometria e gestos.
- [`docs/ITERATION_LOG.md`](docs/ITERATION_LOG.md) — o que mudou em cada rodada e por quê.
- [`workflow_state.md`](workflow_state.md) — estado detalhado, decisões, verificações e débito técnico.
- [`docs/measurements/`](docs/measurements) — inicialização, quadros, transições e consumo.
- [`docs/screenshots/`](docs/screenshots) — evidência visual do emulador e do Nothing A065.

### Roteiro

1. **Experiência de atualização:** diálogo redesenhado com notas estruturadas e modal de novidades após atualizar.
2. **Documentação:** README em inglês por padrão com versões em espanhol, francês e português; notas de release em inglês por versão.
3. **Internacionalização:** localização do app ES / EN / FR / PT entregue na 1.7.0 (idioma do sistema automático, inglês como reserva); manter as novas strings sincronizadas nos quatro idiomas.
4. **Melhorias da auditoria UX:** swipe/hora com Tailscale, Idle honesto sem clima demo, prioridades e HUD de volume coerentes, polimento de Início/Ajustes.
5. **N6 - Onboarding guiado de permissões (feito):** boas-vindas em 2 etapas com Pular, checklist ao vivo de sobreposição de acessibilidade, acesso às notificações e permissão de notificações, reutilizada em Início e Live.
6. **N18 - Demo/overlay a 60/90/120 fps:** validar em hardware físico as otimizações de desempenho/bateria da 1.8.5 e decidir sobre 120 Hz.
7. **N19 — Baseline Profile method-level:** executar `BaselineProfileRule` em um ambiente que permita.

---

## 🙌 Créditos

- Código, design de marca e ícones originais deste repositório; os ícones de interface são **Material Symbols** via `material-icons-extended`.
- Inspiração de arquitetura e comportamento: **SmartIsland** de Animesh Gupta (apenas ideias: prioridades, física de colapso e abordagem de overlay; nenhum código copiado).
- Inspiração da linguagem visual e recursos: **Material Capsules: Island-Style** de Pryshedko Apps.
- Tipografias: família do sistema (Roboto / Material 3).

---

## 📄 Licença

Luma é **source-available** (código disponível), não open source aprovado pela OSI. O código é distribuído sob a **licença MIT** juntamente com a **Commons Clause License Condition v1.0**:

- Você pode visualizar, usar, copiar, modificar e compartilhar o código para fins pessoais, educacionais ou internos nos termos da MIT.
- **Você não pode vender** o Software nem oferecer um produto ou serviço cujo valor derive total ou substancialmente da funcionalidade do Luma (revenda, hospedagem/SaaS pago ou consultoria/suporte pago em torno do Software). Apenas o autor (Amaru221) pode vendê-lo ou conceder licenças comerciais.
- Termos completos: [`LICENSE`](LICENSE).

<p align="center"><sub>Feita com carinho, muitas molas e um Nothing Phone como cobaia.</sub></p>
