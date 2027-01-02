<div align="center">
  <img src="docs/readme/banner.png" alt="Luma — Tu isla dinámica sobre cualquier app" width="100%" />

  <h3>Una isla dinámica, viva y táctil para cualquier Android.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC98?style=for-the-badge&logo=android&logoColor=white">
    <img alt="Kotlin 2.0" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Jetpack Compose · Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%206-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  </p>
  <p>
    <img alt="315 tests unitarios" src="https://img.shields.io/badge/tests-315%20en%20verde-2EA043?style=flat-square">
    <img alt="108 goldens" src="https://img.shields.io/badge/goldens-108-2EA043?style=flat-square">
    <img alt="APK release 1,9 MB" src="https://img.shields.io/badge/APK%20release-1%2C9%20MB-7C5CFF?style=flat-square">
    <img alt="Consumo ≈ 0,10 %/h" src="https://img.shields.io/badge/consumo-≈%200%2C10%20%25%2Fh-7C5CFF?style=flat-square">
  </p>
</div>

<p align="center">
  <a href="README.md">English</a> · <b>Español</b> · <a href="README.fr.md">Français</a> · <a href="README.pt.md">Português</a>
</p>

**Luma** convierte el hueco de la cámara de tu móvil en una **isla dinámica**: una cápsula negra que flota por encima de cualquier app y se transforma en tarjetas vivas para música, carga, linterna, notificaciones, llamadas, clima o VPN. No es una demo estática: lee el estado real del teléfono, responde a tus toques y se aparta cuando no la necesitas.

Hecha en **Kotlin + Jetpack Compose**, con un núcleo puro (sin Android) para la máquina de estados y la física de los muelles, un renderer que comparten la demo y el overlay real, y un laboratorio para inspeccionar el morphing frame a frame.

> **Nota de marca:** en la ronda 31 la app pasó de llamarse *Floating Island* a **Luma** (nuevo nombre, icono adaptativo aurora, capa monochrome e icono de estado rediseñado). El `applicationId` `com.floatingisland.app` y los nombres internos se mantienen para no romper actualizaciones.

<p align="center">
  <img src="docs/readme/icon.png" width="96" alt="Icono de Luma" />
</p>

---

## 📥 Descargar · Release 1.8.5

| Archivo | Qué es |
|---|---|
| **[`releases/luma-1.8.5.apk`](releases/luma-1.8.5.apk)** | APK release **firmado** (R8 + shrinkResources, 2 046 191 B ~ 2,05 MB), listo para Android 8.0+. Incluye todas las funciones y correcciones de 1.8.4 (píldora y widgets Liquid Glass claros, cajón de apps al mantener pulsado con hasta 8 apps y herramientas, seek de vídeo, llamadas VoIP, widget del tiempo y más) más **1.8.5**: avisos de batería minimalistas («100%» al cargar completa y «15%» con batería baja con tic de alerta/exclamación personalizable), icono tachado + X en los avisos de estado desconectados/apagados, cajón de aplicaciones solo con iconos sin nombres, fix del pie del selector de apps del cajón y seek de vídeo más fiable. |
| [`releases/RELEASE_NOTES.md`](releases/RELEASE_NOTES.md) | Notas de la versión en inglés solo de esta versión (novedades, instalación, permisos, firma y cómo reproducirla). Es también el cuerpo de la release de GitHub. |
| [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt) | SHA-256 del APK y del mapping de R8 comprimido (`luma-1.8.5-mapping.txt.gz`). |
| [`signing/`](signing/README.md) | Clave de distribución autofirmada (`luma-release.jks` + `keystore.properties`) para regenerar la release con la misma firma. |

SHA-256 del APK: `64bc7a2f52b7b43c4fdc893c18da147f21a7a6528800fe5cbb57c5cb0cf87135`.

**Actualizaciones in-app:** en Inicio → **Acerca de la versión** se comprueba la última release publicada en [GitHub Releases](https://github.com/Amaru221/Luma/releases) y se descarga e instala en un toque (con permiso «Instalar apps desconocidas»). Para publicar una nueva versión: sube `versionCode`/`versionName`, compila `.\gradlew.bat :app:assembleRelease`, copia el APK a `releases/luma-X.Y.Z.apk` y crea la release de GitHub con el tag `vX.Y.Z` y ese APK como asset (`gh release create vX.Y.Z releases/luma-X.Y.Z.apk --notes-file releases/RELEASE_NOTES.md`). Sustituye `RELEASE_NOTES.md` por las **notas en inglés solo de esa versión** — no arrastres versiones anteriores. Certificado de firma (SHA-256): `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`.

```powershell
adb install -r releases\luma-1.8.5.apk
```

> **¿Venís de un APK debug?** La release está firmada con la clave de Luma, no con la clave de debug: Android no deja actualizar por encima de otra firma (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Desinstala primero la versión anterior (se pierden sus ajustes) e instala este APK; las siguientes releases con la misma clave ya se instalarán encima.

### ⚠️ ¿Play Protect o los «ajustes restringidos» bloquean la instalación? (aviso amistoso)

Luma se distribuye **fuera de Google Play**, firmada con su propia clave de distribución (SHA-256 arriba) y usa permisos sensibles (accesibilidad, superposición, acceso a notificaciones). Por eso Android y Play Protect pueden mostrar un aviso o bloquear la instalación. **La app está limpia**: no tiene rastreadores, ni anuncios, ni conexiones ocultas; todo el código está en este repositorio y el APK coincide con el SHA-256 publicado.

- **Play Protect dice que la app es peligrosa o bloquea la instalación:** abre **Play Store → perfil → Play Protect → engranaje**, desactiva temporalmente **Analizar apps con Play Protect**, instala `luma-1.8.5.apk` **desde Archivos o el navegador** (el actualizador interno no siempre muestra el bypass «Instalar de todos modos»), y vuelve a activar Play Protect después. Si aparece **Más detalles → Instalar de todos modos**, úsalo.
- **«Se ha denegado el acceso» al activar Accesibilidad (ajustes restringidos de Android 13+):** abre **Ajustes → Aplicaciones → Ver todas las apps → Luma → ⋮ → Permitir ajustes restringidos** y confirma con tu PIN/huella; después activa **Accesibilidad → Apps descargadas → Luma**. Si el menú no aparece, intenta activar Accesibilidad una vez para que salga la denegación y repite el paso.
- **Compruébalo tú mismo:** compara el SHA-256 del APK con `releases/SHA256SUMS.txt` o deja que tu **agente de IA de confianza** revise el repositorio y el APK antes de instalar. No hay ningún problema en comprobarlo: hacerlo es siempre buena idea.

---

## ✨ Lo que hace especial a Luma

- **Una sola isla, dos renderers gemelos.** El mismo `IslandStage` se usa en la demo, en el Lab y en el overlay real: lo que ves en pantalla es exactamente lo que flotará sobre tus apps.
- **Overlay real por accesibilidad.** Dibuja **por encima de la barra de estado**, de la pantalla de bloqueo y de apps a pantalla completa; los toques fuera de la isla pasan a la app de abajo.
- **Dos ventanas de bounds fijos.** Una compacta alrededor del hueco y otra fullscreen para tarjetas, alertas y morphing. Ninguna cambia de tamaño ni de posición: adiós al temblor de Android 16.
- **Avisos que no interrumpen.** Las alertas son visibles pero **no táctiles**; solo la tarjeta abierta captura toques. La isla se esconde sola con la persiana de notificaciones o cuando desaparece la barra de estado (juegos, vídeo a pantalla completa).
- **Integraciones de verdad.** Notificaciones con respuesta inline, **media de música y vídeo** (YouTube, Flow…), linterna, volumen, batería, llamadas del teléfono, **WhatsApp, Telegram, Signal, Discord, X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon** (mensajes y notificaciones sociales con su **icono de marca por defecto**, nombre o foto del contacto, respuesta inline y llamadas VoIP), Tailscale, **clima con respaldo Open-Meteo y paisaje nocturno** y avisos de estado del sistema.
- **Onboarding guiado, reglas y recuperación.** Onboarding de permisos en dos pasos con estado en vivo; **No molestar**, cooldown por app, TTL configurable y limpieza al volver; recuperación de la píldora activa y la cola tras la muerte del proceso; y **orden libre de píldoras** con widgets Idle de reloj y tiempo simultáneos.
- **Cada píldora, a tu manera.** Toca la burbuja de icono (con lápiz) de cualquier fila de Inicio para abrir su **panel de personalización**: vista previa fiel de la píldora real, lados Izq./Der., animación y variantes de contenido, **nombre o foto del contacto**, **icono propio de cada app**, 16 colores por lado, relleno, 5 formas, 4 efectos, animación de entrada propia con su color y el tic derecho (8 iconos, 5 cuadros, 15 colores + Automático). Los 29 iconos de píldoras, avisos y tarjetas siguen disponibles; los de Demo/Lab están en Ajustes → Iconos → «Otros iconos».
- **Dos acabados de cápsula.** **Normal** (negra clásica) o **Liquid Glass** (cristal claro con brillo diagonal blanco, borde blanco, brillo interior y controles de widgets de cristal), con vista previa en vivo y cambio al instante.
- **Hueco de cámara ajustable.** Guía roja con aro blanco sobre la píldora real mientras mueves los sliders de ancho y alto; el alto agranda la cápsula (hasta 38 dp) y las flechas ↑ ↓ ← → mueven la isla en pasos de 2 dp, siempre con **Restablecer**.
- **Rápida y ligera.** APK release con R8 de **~2,0 MB**; arranque en frío de **273,7 ms** con Baseline Profile en un Nothing A065; **≈ 0,10 %/h** de batería medidos en uso real.

---

## 📸 Capturas

### Píldoras

<p align="center">
  <img src="docs/readme/pills.png" width="620" alt="Píldoras de Luma en un Nothing Phone 2: carga, mensaje de Signal con nombre, mensaje de Discord, llamada y reloj en reposo" />
</p>

<p align="center"><sub>Píldoras capturadas en un Nothing Phone 2 (A065) real con Luma 1.7.0: anillo de carga, mensaje de Signal con el nombre del contacto, mensaje de Discord, llamada de Signal, píldora de llamada y reloj en reposo.</sub></p>

### Tarjetas

<p align="center">
  <img src="docs/readme/cards.jpg" width="860" alt="Tarjetas de Luma: música, clima, controles, notificación, timer, barcode, notas, navegación, transferencia y Tailscale" />
</p>

### Mensajes y llamadas

<p align="center">
  <img src="docs/readme/messages.png" width="860" alt="Luma en Nothing Phone 2: tarjeta de llamada entrante de Signal, tarjeta de mensaje de Discord y píldoras de Signal/Discord con sus iconos de marca" />
</p>

### En el móvil

| Inicio | Ajustes | Overlay en el launcher | Pantalla de bloqueo |
|:---:|:---:|:---:|:---:|
| <img src="docs/readme/home.jpg" width="190" alt="Inicio de Luma" /> | <img src="docs/readme/settings.jpg" width="190" alt="Hoja de ajustes" /> | <img src="docs/readme/overlay.jpg" width="190" alt="Píldora de Signal sobre el launcher" /> | <img src="docs/readme/lock.jpg" width="190" alt="Aviso de bloqueo con candado y tic" /> |

### Personalización por píldora (Nothing Phone 2)

<p align="center">
  <img src="docs/readme/customization.png" width="860" alt="Panel de personalización por píldora en Nothing Phone 2: nombre y foto del contacto y opciones de icono de marca" />
</p>

<p align="center"><sub>Panel real en un Nothing Phone 2: vista previa fiel de la píldora y del aviso de ejemplo, <b>Contador / Nombre / Foto</b> para el contacto en la píldora (izquierda y centro) y el icono propio de la app como opción por defecto en la pestaña Icono (derecha).</sub></p>

### Clima: paisaje nocturno y Open-Meteo (Nothing Phone 2)

<p align="center">
  <img src="docs/readme/weather.png" width="860" alt="Tarjeta del clima nocturna con luna creciente y aviso de ubicación por IP de Open-Meteo en Nothing Phone 2" />
</p>

<p align="center"><sub>Izquierda: tarjeta Idle del clima real de noche en un Nothing Phone 2 (cielo profundo, luna creciente, estrellas, lluvia) en lugar del paisaje diurno. Derecha: Inicio muestra la fuente Open-Meteo, la insignia de ubicación aproximada por IP, un aviso claro y <b>Actualizar / Permitir GPS</b>.</sub></p>

### Tarjeta de Tailscale

<p align="center">
  <img src="docs/readme/tailscale.png" width="860" alt="Tarjeta de Tailscale: antes 160 dp y ahora 100 dp, conectada y desconectada" />
</p>

<p align="center"><sub>De 160 dp a 100 dp: cabecera compacta con estado en una línea, sin chip «On/Off» y acciones más finas. Con la VPN desconectada, Tailscale Off espera en la cola sin tapar a Idle, pero se puede ver deslizando la píldora lateralmente entre las activas.</sub></p>

### Animaciones de entrada

<p align="center">
  <img src="docs/readme/effects.jpg" width="100%" alt="Ocho animaciones de entrada: ninguna, chispas, radar, ondulado, halo, pixels, Vice City y halftone" />
</p>

<details>
<summary><b>Avisos de estado del sistema (22 capturas)</b></summary>
<br/>

<p align="center">
  <img src="docs/readme/alerts.png" width="720" alt="Avisos de estado: bloqueo, Wi-Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB y más" />
</p>
</details>

Más de 200 capturas del proceso (emulador y Nothing A065) en [`docs/screenshots/`](docs/screenshots).

---

## 🧩 Funciones

| Área | Qué incluye |
|---|---|
| **Cápsula y tarjetas** | Cápsula compacta con hueco de cámara + **16 tarjetas**: Música, Carga, Linterna, Notificación, Grabación, Timer, Quick controls, Volumen, Transferencia, Barcode, Notas, Navegación, Búsqueda de apps e Idle (reloj + clima). Pila de tarjetas con mini-tarjetas promovibles, swipe horizontal para ciclar píldoras y gestos de arrastre en seek/brillo. |
| **Cajón de apps al mantener pulsado** | Mantén pulsada la píldora compacta para abrir una tarjeta Material 3 con hasta **8 accesos**: apps instaladas (iconos reales, buscador, máximo 8) y herramientas integradas: linterna (enciende el flash real y abre su widget), grabadora (grabación real AAC/MP4 con permiso de micrófono, pausa/reanudar y parar) y cronómetro (pausa y reinicio). La rejilla se adapta al número de accesos (1-4 en una fila, 5-6 en 3 columnas, 7-8 en 4 columnas) y la píldora anterior vuelve al cerrar el cajón. Las fichas son solo iconos (sin nombres de apps/herramientas); el nombre queda como descripción de accesibilidad. |
| **Carga** | Anillo verde luminoso que empieza arriba-centro, barre a la derecha y se cierra al 100 %; la píldora de carga permanece mientras el móvil está enchufado y deja pasar música, notificaciones y HUD de volumen por encima. Avisos de **carga completa** y **batería baja**. |
| **Notificaciones** | `NotificationListenerService` real: agrupación por app, texto largo, acciones directas, descarte real y **respuesta inline** con `RemoteInput` (`ReplyActivity`). Pulsos compactos solo con el remitente. Interruptores por tipo en Inicio. |
| **Chats: WhatsApp, Telegram, Signal y Discord** | Mensajes de WhatsApp / Business, Telegram / X / Plus, **Signal** y **Discord** con identidad de color propia, remitente, vista previa y respuesta inline. **Llamadas VoIP** de voz y vídeo vía `Notification.CallStyle`: píldora con el **logo de la app**, tarjeta y acciones reales Responder / Rechazar / Colgar / Silenciar. Los mensajes se anuncian con la propia píldora compacta (sin alerta secundaria), las llamadas entrantes muestran el nombre del contacto en la píldora compacta y los mensajes vienen activados por defecto; las llamadas son opcionales por app, con interruptores propios en Inicio. |
| **Llamadas telefónicas** | Píldora y tarjeta propias con `TelephonyCallback`; Responder, Rechazar, Colgar y Silenciar; convive con las llamadas VoIP. |
| **Música, vídeo y volumen** | `MediaSessionManager`: título, artista, carátula real, play/pausa, anterior/siguiente y seek sobre el `MediaController`; `MediaSessionPolicy` reconoce también **vídeos** (YouTube, Flow…): sesiones en `BUFFERING` o sin metadatos, con tecla multimedia de respaldo si la app ignora el transporte. Volumen real del sistema con `AudioManager`, mute/unmute, sincronización con teclas físicas y **HUD** en el overlay. |
| **Píldoras de mensaje: nombre o foto del contacto** | Elige **Contador / Nombre / Foto** para cada app de chat en el panel de la píldora. **Nombre** sustituye el contador del ala derecha por el nombre de quien escribe en el color de marca de la app; **Foto** usa la foto que trae la notificación (icono del remitente de `MessagingStyle` o icono grande) y, si falta, muestra su inicial. La cápsula crece de forma simétrica para mantener el hueco centrado, y el contador gana espacio extra para no cortarse. |
| **Liquid Glass** | Estilo opcional (**Normal / Liquid Glass**) con vista previa en vivo: cristal claro tipo CSS dibujado en Compose (velo índigo `#0f1021` para legibilidad, brillo diagonal blanco, manchas de luz del tema, borde blanco con brillo/reflejo interior, destellos especulares y lente inferior coloreada; sin puntos de luz); se aplica a la píldora, avisos, píldoras apiladas y **las 16 tarjetas** (fondos translúcidos al ~34 % + carcasa de cristal) con controles de widgets como teclas/botones de cristal y tiles de controles rápidos; se guarda en DataStore (`pill_style`). Sin blur nativo de ventana para no bloquear la pantalla de bloqueo (la 1.3.4, retirada, lo introdujo y se corrigió en la 1.3.5). Inicio, Ajustes y el estilo sólido mantienen su tema original. |
| **Linterna, batería y reloj** | Linterna real con `CameraManager` (brillo por niveles si el HAL lo soporta; en Nothing A065 se indica que el brillo es fijo). Batería, carga e Idle con hora, clima y batería. |
| **Estado del sistema** | Avisos con icono + tic animado para bloqueo/desbloqueo (el candado se cierra al bloquear y se abre, con la animación inversa, al desbloquear, también sobre la pantalla de bloqueo), Wi‑Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB, hotspot, NFC, ahorro de batería, silencio/vibración y datos móviles. En Inicio, **interruptores individuales** (mismo estilo que el resto de switches, con el icono de cada aviso) para elegir cuáles quieres ver, con «Quitar todos / Marcar todos», guardados en DataStore. Los avisos de desconexión/apagado conservan el icono tachado y muestran una X a la derecha. |
| **Tailscale, clima y quick controls** | Píldora con candado animado y **tarjeta minimalista de 100 dp** (estado en una línea «VPN conectada / VPN desconectada», Conectar / Desconectar y chip discreto «Abrir app»). **Con la VPN desconectada no tapa la píldora Idle**, pero sigue siendo una píldora activa: **desliza lateralmente para verla** (o promociónala desde la pila) y conéctala; al vaciarse la cola vuelve Idle. **Clima:** lectura real de la app del tiempo del teléfono o respaldo **Open-Meteo** por internet (sin app extra ni clave API). La ubicación sale de **GPS/red** si hay permiso; si no, de una **consulta IP** aproximada; Inicio y Live muestran la fuente, la insignia **Ubicación por IP (aprox.) / Ubicación por GPS / Notificación del teléfono**, un aviso claro y botones **Actualizar / Permitir GPS**. Temperatura, condición, sensación, H/L, UV, viento y humedad. La tarjeta Idle usa **paisaje nocturno con luna creciente** de noche y el paisaje diurno de día (`is_day` de Open-Meteo si existe; si no, la hora real 24 h: noche 19:00–05:59); el chip del clima muestra luna en lugar de sol de noche. Quick controls con panel de Internet, Bluetooth, DND y linterna. |
| **Home, Demo, Lab y Live** | Inicio localizado en **ES / EN / FR / PT** (idioma del sistema automático, inglés como respaldo) con estado del overlay, permisos y switches persistidos (DataStore) agrupados por naturaleza: Carga y batería, Isla y reposo, Mensajería, Llamadas y notificaciones, Música/linterna/volumen, Red y tiempo, Bloqueo y pantalla. Demo interactiva con 14 toggles; Lab con scrub 0–1, rigidez, damping, slow-mo, HUD y replay; Live con el estado de cada fuente, la insignia IP/GPS del clima y pruebas de extremo a extremo de mensajes y llamadas de WhatsApp, Telegram, Signal y Discord, clima, media y respuestas. |
| **Ajustes** | Hoja Material 3: **Hueco de cámara primero**; al abrir la hoja la **píldora real se ancla arriba sobre la barra de estado** con el hueco resaltado en **rojo y aro blanco**, y se ajusta en directo con los sliders de ancho y alto (el alto agranda la cápsula hasta 38 dp); **flechas ↑ ↓ ← →** bajo los sliders mueven la isla en pasos de 2 dp (la ventana, el hueco de cámara y la vista previa se desplazan juntos en directo) con **Restablecer**; las tarjetas expandidas siempre quedan centradas en pantalla; y la hoja usa un diálogo propio que no se cierra al hacer scroll; apariencia (Material You o 6 paletas), animación, auto-colapso, hápticos, overlay, efectos de entrada, botón **Restablecer valores** con confirmación y más. El pie **Listo** queda por encima de la barra de gestos en móviles Android 16 como el Nothing A065. |
| **Panel de personalización por píldora** | Se abre desde la burbuja de icono (con lápiz) de cualquier fila de Inicio: **vista previa fiel en vivo** de la píldora real y de un aviso de ejemplo a tamaño real (geometría exacta de `IslandDimens`, alas partidas por el hueco de cámara, hueco oscuro, anillo de carga, Liquid Glass, tamaño real) con selectores **Izq. / Der.** alrededor de la cápsula. **Contenido:** animación (Quieta / Pulso / Brillo), velocidad (0,5x–2x), variante de contenido (Original / Compacto / Destacado) y **Contacto en la píldora** (Contador / Nombre / Foto) en filas de mensajería. **Icono:** opciones de dibujo por píldora, incluido el **icono propio de cada app** de chat (WhatsApp, Telegram, Signal, Discord) como opción por defecto en mensajes. **Color:** 16 paletas por lado (Automático + 15), sincronizadas con Inicio y el tic derecho. **Estilo:** relleno del icono (Tonificado / Relleno / Simple), 5 formas y 4 efectos (Ninguno / Resplandor / Halo / Sombra), aplicados de forma coherente a Carga, Clima en reposo, iconos de marca, Tailscale, llamadas y pulsos de aviso. **Entrada:** animación de entrada propia por píldora (Global heredada, Ninguna o cualquiera de los 7 efectos) con su propio color (Automático + 15 colores); Vice City conserva su paleta fija de atardecer. **Mostrar evento** reproduce el aviso de ejemplo; **Restablecer lado / todo** y persistencia en DataStore; las personalizaciones antiguas siguen siendo compatibles. |
| **Tics y biblioteca de iconos** | Cada píldora guarda su propio tic derecho (11 iconos: tic, alerta, exclamación, cruz, destello, estrella, corazón, rayo, campana, doble tic y pulgar; 5 cuadros: redondo, cuadrado redondeado, cuadrado, rombo o sin cuadro; y 15 colores + Automático). Los **29 iconos** de píldoras, avisos y tarjetas siguen disponibles; los de Demo/Lab están en Ajustes → Iconos → «Otros iconos». Todos los selectores (tics, iconos, colores, estilos, efectos, paletas) usan un **`ChoiceCarousel`** horizontal y se guardan en DataStore. |
| **Entrada y pulido visual** | 8 animaciones de entrada (Ninguna, **Chispas, Radar y Ondulado renovadas**, Halo, Pixels, Vice City y Halftone) con **previsualización en vivo** encima de los chips, `AnimatedTick` personalizable, `AnimatedPadlock`, `WaveSlider`, anillo de carga, tarjetas full-bleed alrededor del hueco y **despliegue de la píldora desde el centro (la cámara) hacia los lados** al cerrar la persiana de notificaciones. |

> La interfaz, los textos del sistema y los avisos están localizados en **ES / EN / FR / PT** (idioma del sistema automático, inglés como respaldo). Algunas capturas de referencia y el contenido de ejemplo del laboratorio conservan textos en inglés.

---

## 🏗️ Arquitectura

```mermaid
flowchart TB
    subgraph fuentes["Fuentes reales"]
        direction TB
        N["Notificaciones<br/>ListenerService · acciones · RemoteInput"]
        M["MediaSession · Volumen · Linterna · Batería"]
        S["Estado del sistema<br/>Wi-Fi · BT · DND · VPN · clima"]
        C["Llamadas<br/>Teléfono · WhatsApp · Telegram · Signal · Discord"]
    end

    subgraph core["island-core · Kotlin/JVM puro"]
        R["IslandReducer<br/>Hidden · Compact · Expanded · Alert · Dismissing"]
        T["IslandDimens + IslandMotionTokens<br/>geometría y springs"]
        R --> T
    end

    subgraph app[":app · Android + Compose"]
        CO["IslandCoordinator<br/>actor · un solo escritor"]
        ST["StateFlow de IslandState"]
        STAGE["IslandStage<br/>mismo renderer en Demo y Overlay"]
        DEMO["Home · Demo · Lab · Live"]
        OV["IslandOverlaySession<br/>ventanas Tight + Fullscreen"]
        CO --> ST --> STAGE
        STAGE --> DEMO
        STAGE --> OV
    end

    fuentes --> CO
    CO -- "reduce(state, intent)" --> R
    T --> STAGE
    OV --> WM["WindowManager<br/>Accesibilidad / System overlay"]
```

- **`island-core`** no conoce Android: modelo (`IslandItem`, `IslandAlert`, prioridades), máquina de estados (`IslandState`, `IslandIntent`, `IslandReducer`) y tokens de movimiento/geometría. Se testea como Kotlin/JVM puro.
- **`IslandCoordinator`** es el único escritor del estado: recibe eventos por un `Channel`, reduce, programa los timers de hold/auto-colapso y expone `StateFlow<IslandState>`.
- **`IslandStage`** dibuja la cápsula, las alertas y las tarjetas con un `StageController` que anima desde el estado; la demo y el overlay comparten exactamente el mismo renderer.
- **`IslandOverlaySession`** traduce ese estado a dos ventanas de `WindowManager` con bounds fijos y decide qué ventana es táctil en cada momento.

### El overlay en detalle

| Pieza | Cómo funciona |
|---|---|
| **Motor** | `Auto` usa `IslandAccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`) si está activo, porque es el único que Android deja dibujar sobre la barra de estado y la pantalla de bloqueo. También existe el motor `System overlay` (`TYPE_APPLICATION_OVERLAY`, requiere «Dibujar sobre otras apps»). |
| **Dos ventanas** | `Tight` (compacta, alrededor del hueco) y `main` (fullscreen, para tarjetas, alertas y morphing). Ninguna cambia de tamaño o posición; el hand-off se sincroniza con `OnDrawListener` para que no haya frames vacíos ni saltos. |
| **Modos de `main`** | `Hidden`, `Passthrough` (visible pero `FLAG_NOT_TOUCHABLE`) y `Touchable` (solo con una tarjeta expandida). Las alertas son siempre `Passthrough`: se ven, pero los toques llegan a la app de abajo. |
| **Persiana e inmersiva** | `SystemUiRules` clasifica las ventanas del sistema: si la persiana ocupa ≥ 35 % de la pantalla o desaparece la barra de estado, la isla se oculta; al cerrarse o volver la barra, reaparece. |
| **Configuración y rotación** | La sesión se ancla al cutout real, admite cambios de orientación y recoloca las ventanas. |
| **Privacidad** | El servicio de accesibilidad solo usa los eventos de ventana para saber qué hay delante (persiana, apps inmersivas); no lee ni almacena el texto de la pantalla. Los toques fuera de la isla no pasan por Luma. |

> Tras instalar una nueva versión puede ser necesario **desactivar y reactivar** el servicio de accesibilidad para que Android lo vuelva a enlazar. `uiautomator dump` también reconecta el servicio y puede provocar errores transitorios de `addView`; desactivar/reactivar lo recupera.

---

## 🚀 Compilar y ejecutar

**Requisitos:** JDK 17, Android SDK Platform 35 y un emulador o dispositivo con Android 8.0+ (API 26). El proyecto usa Gradle 8.11.1 (wrapper incluido), AGP 8.7.3 y Kotlin 2.0.21. Sin Hilt ni framework de red: solo Compose, DataStore y ProfileInstaller.

```bash
git clone https://github.com/Amaru221/Luma.git
cd Luma

# Tests JVM (96 del núcleo + 219 de la app = 315)
./gradlew :island-core:test :app:testDebugUnitTest

# APK debug
./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk  (~21 MB)

# APK release minificado con R8 y FIRMADO (firma de signing/luma-release.jks; ver signing/README.md)
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk  (~2,05 MB, firmado e instalable)
# (si falta signing/keystore.properties, el build genera app-release-unsigned.apk sin firmar)

# Build release-like no debuggable para medir rendimiento
./gradlew :app:assembleBenchmark
# → app/build/outputs/apk/benchmark/app-benchmark.apk
```

En Windows usa `.\gradlew.bat` con los mismos argumentos. Instalar y abrir:

```powershell
# release empaquetada (firmada) o APK debug recién compilado
adb install -r releases\luma-1.8.5.apk
# adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

### Activar el overlay

En la app: **Inicio → Activar isla flotante** (abre Ajustes → Accesibilidad si hace falta). Para hacerlo por ADB:

```powershell
adb shell settings put secure enabled_accessibility_services com.floatingisland.app/com.floatingisland.app.overlay.IslandAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener com.floatingisland.app/com.floatingisland.app.events.IslandNotificationListenerService
adb shell pm grant com.floatingisland.app android.permission.POST_NOTIFICATIONS
adb shell appops set com.floatingisland.app SYSTEM_ALERT_WINDOW allow
```

La pestaña **Live** permite publicar notificaciones de prueba (respuesta inline, WhatsApp, Telegram, Signal y Discord con voz/vídeo, clima, media…) y ver el estado de cada fuente en tiempo real.

### Tests, goldens y rendimiento

```powershell
# Verificar los 108 goldens en emulador/dispositivo
$env:ANDROID_SERIAL = "emulator-5554"
.\gradlew.bat :app:connectedDebugAndroidTest

# Regrabar goldens (la instrumentación se lanza a mano para poder extraerlos)
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w -e recordGoldens true com.floatingisland.app.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.floatingisland.app/files/goldens/. app\src\androidTest\assets\goldens\

# Baseline Profile de clases (regenerar si cambian las fuentes) y mediciones
python tools\generate_baseline_profile.py
python tools\perf_suite.py
.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
```

---

## 📊 Rendimiento, calidad y batería

| Métrica | Resultado | Dónde |
|---|---|---|
| Tests unitarios | **315 en verde** (96 `island-core` + 219 `:app`) | `./gradlew :island-core:test :app:testDebugUnitTest` |
| Golden screenshots | **108** capturas de referencia Compose | `app/src/androidTest/assets/goldens/` |
| Arranque en frío · Nothing A065 (Android 16) | **273,7 ms** con Baseline Profile vs 311,2 ms sin perfil (**−12,1 %**) | [`macrobenchmark_phone.md`](docs/measurements/macrobenchmark_phone.md) |
| Animación con toques reales · Nothing A065 | 1 153 frames, **0,35 % janky**, 0 vsync perdidos, **89,8 Hz** | [`perf_phone.md`](docs/measurements/perf_phone.md) |
| Arranque y frames · emulador API 34 (sin GPU) | 1 354 ms de arranque; línea base comparable entre rondas | [`perf_emulator.md`](docs/measurements/perf_emulator.md) |
| Consumo · Nothing A065 | **≈ 0,10 %/h** de media (≈ 2,4 %/día): 0,15 %/h con pantalla encendida, 0,04 %/h en reposo; solo CPU | `workflow_state.md` (R30) |
| Tamaño APK | debug **~18–21 MB** · release R8 firmado **2,05 MB** (`releases/luma-1.8.5.apk`) · benchmark **1,63 MB** | `releases/` · `app/build/outputs/apk/` |

El **Baseline Profile** (290 reglas de clase) va empaquetado en `assets/dexopt/baseline.prof` con `profileinstaller`. El módulo `:benchmark` usa Macrobenchmark oficial (`StartupTimingMetric` y `FrameTimingMetric`). Luma 1.8.5 limita las animaciones decorativas lentas a 20-30 fps, separa el wallpaper del Demo en capas estáticas y móviles, pausa Demo fuera de primer plano y sustituye los sondeos en segundo plano por fuentes basadas en eventos; el morphing y los gestos interactivos mantienen refresco completo. La validación final de FPS/batería en hardware físico sigue pendiente (N18) y no se fuerza 120 Hz.

---

## 📁 Estructura del repositorio

```text
Luma/
├── island-core/                  # Kotlin/JVM puro + tests
│   └── src/main/kotlin/com/floatingisland/core/
│       ├── model/                # IslandItem, IslandAlert, prioridades
│       ├── machine/              # IslandState, IslandIntent, IslandReducer
│       └── motion/               # IslandDimens, IslandMotionTokens
├── app/                          # Android + Jetpack Compose + Material 3
│   └── src/main/java/com/floatingisland/app/
│       ├── data/                 # IslandSettings, SettingsRepository (DataStore), IconCustomization
│       ├── events/               # notificaciones, media, llamadas, WhatsApp/Telegram/Signal/Discord, clima + Open-Meteo, Tailscale…
│       ├── island/               # IslandCoordinator
│       ├── overlay/              # IslandOverlaySession, AccessibilityService, SystemUiRules, OverlayState
│       └── ui/
│           ├── brand/            # LumaMark
│           ├── home/             # HomeScreen
│           ├── island/           # IslandStage, píldoras, tarjetas, pila, animaciones, IconStyle
│           ├── demo/             # DemoDock, DemoScreen, GlassControls, AuroraWallpaper
│           ├── settings/         # IslandSettingsSheet, IconCustomizationDialog, diálogos de actualización
│           └── reply/            # ReplyActivity (RemoteInput)
├── benchmark/                    # Macrobenchmark (Startup + FrameTiming)
├── docs/
│   ├── readme/                   # Assets curados de este README
│   ├── MOTION_SPEC.md            # estados, transiciones, tokens, gestos y overlay
│   ├── ITERATION_LOG.md          # bitácora de rondas del bucle de refinado
│   ├── screenshots/              # 200+ capturas de emulador y teléfono
│   └── measurements/             # perfiles, transiciones y resultados de rendimiento
├── tools/                        # analizadores de rendimiento y baseline profile
├── workflow_state.md             # estado vivo del proyecto y contrato de cada ronda
├── README.md                     # README en inglés (por defecto)
├── README.es.md / README.fr.md / README.pt.md
└── releases/                     # APK, mapping, RELEASE_NOTES.md, SHA256SUMS.txt
```

---

## 📚 Documentación

- [`README.md`](README.md) · [`README.fr.md`](README.fr.md) · [`README.pt.md`](README.pt.md) — este README en inglés, francés y portugués.
- [`docs/MOTION_SPEC.md`](docs/MOTION_SPEC.md) — especificación de estados, curvas, geometría y gestos.
- [`docs/ITERATION_LOG.md`](docs/ITERATION_LOG.md) — qué cambió en cada ronda y por qué.
- [`workflow_state.md`](workflow_state.md) — estado detallado, decisiones, verificaciones y deuda técnica.
- [`docs/measurements/`](docs/measurements) — arranque, frames, transiciones y consumo.
- [`docs/screenshots/`](docs/screenshots) — evidencia visual de emulador y Nothing A065.

### Hoja de ruta

1. **Experiencia de actualización:** diálogo rediseñado con notas estructuradas y modal de novedades tras actualizar.
2. **Documentación:** README en inglés por defecto con versiones en español, francés y portugués; notas de release en inglés por versión.
3. **Internacionalización:** localización de la app ES / EN / FR / PT entregada en 1.7.0 (idioma del sistema automático, inglés como respaldo); mantener las cadenas nuevas sincronizadas en los cuatro idiomas.
4. **Mejoras de la auditoría UX:** swipe/hora con Tailscale, Idle honesto sin clima demo, prioridades y HUD de volumen coherentes, pulido de Inicio/Ajustes.
5. **N6 - Onboarding guiado de permisos (hecho):** bienvenida de 2 pasos con Omitir, checklist en vivo de overlay de accesibilidad, acceso a notificaciones y permiso de notificaciones, reutilizada en Inicio y Live.
6. **N18 - Demo/overlay a 60/90/120 fps:** validar en hardware físico las optimizaciones de rendimiento/batería de 1.8.5 y decidir sobre 120 Hz.
7. **N19 — Baseline Profile method-level:** ejecutar `BaselineProfileRule` en un entorno que lo permita.

---

## 🙌 Créditos

- Código, diseño de marca e iconos originales de este repositorio; los iconos de interfaz son **Material Symbols** vía `material-icons-extended`.
- Inspiración de arquitectura y comportamiento: **SmartIsland** de Animesh Gupta (solo referencia de ideas: prioridades, física de colapso y enfoque de overlay; no se copió código).
- Inspiración del lenguaje visual y funciones: **Material Capsules: Island-Style** de Pryshedko Apps.
- Tipografías: familia del sistema (Roboto / Material 3).

---

## 📄 Licencia

Luma es **source-available** (código disponible), no open source aprobado por la OSI. El código se distribuye bajo la **licencia MIT** junto con la **Commons Clause License Condition v1.0**:

- Puedes ver, usar, copiar, modificar y compartir el código para fines personales, educativos o internos según los términos de MIT.
- **No puedes vender** el Software ni ofrecer un producto o servicio cuyo valor derive entera o sustancialmente de la funcionalidad de Luma (reventa, hosting/SaaS de pago o consultoría/soporte de pago alrededor del Software). Solo el autor (Amaru221) puede venderlo o conceder licencias comerciales.
- Términos completos: [`LICENSE`](LICENSE).

<p align="center"><sub>Hecha con cariño, muchos springs y un Nothing Phone como conejillo de indias.</sub></p>
