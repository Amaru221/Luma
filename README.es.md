<div align="center">
  <img src="docs/readme/banner.png" alt="Luma — Tu isla dinámica sobre cualquier app" width="100%" />

  <h3>Una isla dinámica, viva y táctil para cualquier Android.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC98?style=for-the-badge&logo=android&logoColor=white">
    <img alt="Kotlin 2.0" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Jetpack Compose · Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  </p>
  <p>
    <img alt="236 tests unitarios" src="https://img.shields.io/badge/tests-236%20en%20verde-2EA043?style=flat-square">
    <img alt="98 goldens" src="https://img.shields.io/badge/goldens-98-2EA043?style=flat-square">
    <img alt="APK release 1,7 MB" src="https://img.shields.io/badge/APK%20release-1%2C7%20MB-7C5CFF?style=flat-square">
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

## 📥 Descargar · Release 1.7.0

| Archivo | Qué es |
|---|---|
| **[`releases/luma-1.7.0.apk`](releases/luma-1.7.0.apk)** | APK release **firmado** (R8 + shrinkResources, 1 857 527 B ~ 1,86 MB), listo para Android 8.0+. Incluye **panel de personalización por píldora** con vista previa fiel, mensajes y llamadas de **Signal y Discord**, píldoras con **nombre/foto** del contacto, respaldo meteorológico **Open-Meteo** con avisos IP/GPS y **paisaje nocturno** con luna creciente en la tarjeta del clima. |
| [`releases/RELEASE_NOTES.md`](releases/RELEASE_NOTES.md) | Notas de la versión en inglés solo de esta versión (novedades, instalación, permisos, firma y cómo reproducirla). Es también el cuerpo de la release de GitHub. |
| [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt) | SHA-256 del APK y del mapping de R8 comprimido (`luma-1.7.0-mapping.txt.gz`). |
| [`signing/`](signing/README.md) | Clave de distribución autofirmada (`luma-release.jks` + `keystore.properties`) para regenerar la release con la misma firma. |

SHA-256 del APK: `060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353`.

**Actualizaciones in-app:** en Inicio → **Acerca de la versión** se comprueba la última release publicada en [GitHub Releases](https://github.com/Amaru221/Luma/releases) y se descarga e instala en un toque (con permiso «Instalar apps desconocidas»). Para publicar una nueva versión: sube `versionCode`/`versionName`, compila `.\gradlew.bat :app:assembleRelease`, copia el APK a `releases/luma-X.Y.Z.apk` y crea la release de GitHub con el tag `vX.Y.Z` y ese APK como asset (`gh release create vX.Y.Z releases/luma-X.Y.Z.apk --notes-file releases/RELEASE_NOTES.md`). Sustituye `RELEASE_NOTES.md` por las **notas en inglés solo de esa versión** — no arrastres versiones anteriores. Certificado de firma (SHA-256): `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`.

```powershell
adb install -r releases\luma-1.7.0.apk
```

> **¿Venís de un APK debug?** La release está firmada con la clave de Luma, no con la clave de debug: Android no deja actualizar por encima de otra firma (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Desinstala primero la versión anterior (se pierden sus ajustes) e instala este APK; las siguientes releases con la misma clave ya se instalarán encima.

---

## ✨ Lo que hace especial a Luma

- **Una sola isla, dos renderers gemelos.** El mismo `IslandStage` se usa en la demo, en el Lab y en el overlay real: lo que ves en pantalla es exactamente lo que flotará sobre tus apps.
- **Overlay real por accesibilidad.** Dibuja **por encima de la barra de estado**, de la pantalla de bloqueo y de apps a pantalla completa; los toques fuera de la isla pasan a la app de abajo.
- **Dos ventanas de bounds fijos.** Una compacta alrededor del hueco y otra fullscreen para tarjetas, alertas y morphing. Ninguna cambia de tamaño ni de posición: adiós al temblor de Android 16.
- **Avisos que no interrumpen.** Las alertas son visibles pero **no táctiles**; solo la tarjeta abierta captura toques. La isla se esconde sola con la persiana de notificaciones o cuando desaparece la barra de estado (juegos, vídeo a pantalla completa).
- **Integraciones de verdad.** Notificaciones con respuesta inline, **media de música y vídeo** (YouTube, Flow…), linterna, volumen, batería, llamadas del teléfono, **WhatsApp** y **Telegram** (mensajes con su **logo de marca por defecto** en la píldora, la tarjeta y el aviso, y llamadas VoIP), Tailscale, clima y avisos de estado del sistema.
- **Iconos a tu manera, píldora a píldora.** Toca la burbuja de icono (con lápiz) de cada fila en Inicio para elegir el dibujo y el color de **esa** píldora o aviso y, cuando lleva tic, su tic derecho (8 iconos: tic, destello, estrella, corazón, rayo, campana, doble tic y pulgar; 5 cuadros: redondo, cuadrado redondeado, cuadrado, rombo o sin cuadro; y 15 colores + Automático). Los **29 iconos** de píldoras, avisos y tarjetas siguen disponibles; los de Demo/Lab están en Ajustes → Iconos → «Otros iconos».
- **Dos acabados de cápsula.** **Normal** (negra clásica) o **Liquid Glass** (cristal translúcido con cáusticas de color, brillo líquido y borde luminoso), con vista previa en vivo y cambio al instante.
- **Hueco de cámara ajustable.** Guía roja con aro blanco sobre la píldora real mientras mueves los sliders de ancho y alto; el alto agranda la cápsula (hasta 38 dp) y las flechas ↑ ↓ ← → mueven la isla en pasos de 2 dp, siempre con **Restablecer**.
- **Rápida y ligera.** APK release con R8 de **~1,7 MB**; arranque en frío de **273,7 ms** con Baseline Profile en un Nothing A065; **≈ 0,10 %/h** de batería medidos en uso real.

---

## 📸 Capturas

### Píldoras

<p align="center">
  <img src="docs/readme/pills.png" width="620" alt="Píldoras de Luma: música, carga, notificación, controles, reloj y descarga" />
</p>

<p align="center"><sub>Izquierda, con el hueco de la cámara integrado; derecha, cápsula equivalente. Música, carga con anillo verde, notificación agrupada, controles rápidos, reloj con batería y transferencia.</sub></p>

### Tarjetas

<p align="center">
  <img src="docs/readme/cards.jpg" width="860" alt="Tarjetas de Luma: música, clima, controles, notificación, timer, barcode, notas, navegación, transferencia y Tailscale" />
</p>

### Mensajes y llamadas

<p align="center">
  <img src="docs/readme/telegram.jpg" width="860" alt="Luma con Telegram: píldora de mensaje, tarjeta con respuesta inline y llamada entrante" />
</p>

### En el móvil

| Inicio | Ajustes | Overlay en el launcher | Pantalla de bloqueo |
|:---:|:---:|:---:|:---:|
| <img src="docs/readme/home.jpg" width="190" alt="Inicio de Luma" /> | <img src="docs/readme/settings.jpg" width="190" alt="Hoja de ajustes" /> | <img src="docs/readme/overlay.jpg" width="190" alt="Pulso de ubicación sobre el launcher" /> | <img src="docs/readme/lock.jpg" width="190" alt="Aviso de bloqueo con candado y tic" /> |

### Iconos a tu manera

<p align="center">
  <img src="docs/screenshots/188_emulator_home_inline_icons.png" width="300" alt="Filas de interruptores de Inicio con burbuja de icono y lápiz para editar cada píldora" />
  <img src="docs/screenshots/189_emulator_inline_icon_editor.png" width="300" alt="Editor de icono y tic de una píldora abierto desde su fila en Inicio" />
  <img src="docs/screenshots/192_emulator_tick_editor.png" width="300" alt="Editor del tic derecho con vista previa del aviso" />
</p>

<p align="center"><sub>Iconos por píldora: cada fila de Inicio lleva su burbuja con lápiz (izquierda); al tocarla se abre el editor de esa píldora con sus dibujos, color y el tic derecho (centro); las filas con aviso pero sin icono propio abren el editor del tic (derecha).</sub></p>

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
| **Cápsula y tarjetas** | Cápsula compacta con hueco de cámara + **14 tarjetas**: Música, Carga, Linterna, Notificación, Grabación, Timer, Quick controls, Volumen, Transferencia, Barcode, Notas, Navegación, Búsqueda de apps e Idle (reloj + clima). Pila de tarjetas con mini-tarjetas promovibles, swipe horizontal para ciclar píldoras y gestos de arrastre en seek/brillo. |
| **Carga** | Anillo verde luminoso que empieza arriba-centro, barre a la derecha y se cierra al 100 %; la píldora de carga permanece mientras el móvil está enchufado y deja pasar música, notificaciones y HUD de volumen por encima. Avisos de **carga completa** y **batería baja**. |
| **Notificaciones** | `NotificationListenerService` real: agrupación por app, texto largo, acciones directas, descarte real y **respuesta inline** con `RemoteInput` (`ReplyActivity`). Pulsos compactos solo con el remitente. Interruptores por tipo en Inicio. |
| **WhatsApp y Telegram** | Mensajes de WhatsApp / Business y Telegram / X / Plus con identidad de color propia y respuesta inline. **Llamadas VoIP** de voz y vídeo vía `Notification.CallStyle`: píldora con el **logo de la app** (WhatsApp / Telegram) en lugar de las siglas «WA» / «TG», tarjeta y acciones reales Responder / Rechazar / Colgar / Silenciar. |
| **Llamadas telefónicas** | Píldora y tarjeta propias con `TelephonyCallback`; Responder, Rechazar, Colgar y Silenciar; convive con las llamadas VoIP. |
| **Música, vídeo y volumen** | `MediaSessionManager`: título, artista, carátula real, play/pausa, anterior/siguiente y seek sobre el `MediaController`; `MediaSessionPolicy` reconoce también **vídeos** (YouTube, Flow…): sesiones en `BUFFERING` o sin metadatos, con tecla multimedia de respaldo si la app ignora el transporte. Volumen real del sistema con `AudioManager`, mute/unmute, sincronización con teclas físicas y **HUD** en el overlay. |
| **WhatsApp y Telegram por defecto** | Los mensajes muestran el **logo de WhatsApp / Telegram** en la cápsula (con y sin hueco), la tarjeta y el pulso compacto, en lugar de la inicial del remitente; color y dibujo siguen respetando la personalización del icono «Mensaje». |
| **Liquid Glass** | Estilo opcional (**Normal / Liquid Glass**) con vista previa en vivo: cristal claro y neutro estilo iPhone/Astro dibujado en Compose (alfa ~0,3–0,44, brillo lechoso, gotas, borde blanco nítido con halo, doble refracción y luz inferior); se aplica a píldora, avisos, píldoras apiladas y **las 16 tarjetas** (fondos translúcidos al ~34 % + marco de cristal), y se guarda en DataStore (`pill_style`). Sin blur nativo de ventana para no bloquear la pantalla de bloqueo (la 1.3.4, retirada, lo introdujo y se corrigió en la 1.3.5). |
| **Linterna, batería y reloj** | Linterna real con `CameraManager` (brillo por niveles si el HAL lo soporta; en Nothing A065 se indica que el brillo es fijo). Batería, carga e Idle con hora, clima y batería. |
| **Estado del sistema** | Avisos con icono + tic animado para bloqueo/desbloqueo (el candado se cierra al bloquear y se abre, con la animación inversa, al desbloquear, también sobre la pantalla de bloqueo), Wi‑Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB, hotspot, NFC, ahorro de batería, silencio/vibración y datos móviles. En Inicio, **interruptores individuales** (mismo estilo que el resto de switches, con el icono de cada aviso) para elegir cuáles quieres ver, con «Quitar todos / Marcar todos», guardados en DataStore. |
| **Tailscale, clima y quick controls** | Píldora con candado animado y **tarjeta minimalista de 100 dp** (estado en una línea «VPN conectada / VPN desconectada», Conectar / Desconectar y chip discreto «Abrir app»). **Con la VPN desconectada no tapa la píldora Idle**, pero sigue siendo una píldora activa: **desliza lateralmente para verla** (o promociónala desde la pila) y conéctala; al vaciarse la cola vuelve Idle. Clima real desde la app del tiempo del teléfono (temperatura, condición, sensación, H/L, UV, viento, humedad). Quick controls con panel de Internet, Bluetooth, DND y linterna. |
| **Home, Demo, Lab y Live** | Inicio con estado del overlay, permisos y switches persistidos (DataStore) agrupados por naturaleza: Carga y batería, Isla y reposo, Mensajería, Llamadas y notificaciones, Música/linterna/volumen, Red y tiempo, Bloqueo y pantalla. Demo interactiva con 14 toggles; Lab con scrub 0→1, rigidez, damping, slow-mo, HUD y replay; Live con el estado de cada fuente y pruebas de extremo a extremo. |
| **Ajustes** | Hoja Material 3: **Hueco de cámara primero**; al abrir la hoja la **píldora real se ancla arriba sobre la barra de estado** con el hueco resaltado en **rojo y aro blanco**, y se ajusta en directo con los sliders de ancho y alto (el alto agranda la cápsula hasta 38 dp); **flechas ↑ ↓ ← →** bajo los sliders mueven la isla en pasos de 2 dp (la ventana, el hueco de cámara y la vista previa se desplazan juntos en directo) con **Restablecer**; las tarjetas expandidas siempre quedan centradas en pantalla; y la hoja usa un diálogo propio que no se cierra al hacer scroll; apariencia (Material You o 6 paletas), animación, auto-colapso, hápticos, overlay, efectos de entrada, botón **Restablecer valores** con confirmación y más. |
| **Iconos personalizables** | **Edición por píldora desde Inicio:** la burbuja de icono de cada fila (con lápiz) abre el editor de esa píldora o aviso (dibujos y color) y su **tic derecho individual** (cada píldora guarda su propio dibujo, cuadro y color de tic): 8 iconos (tic, destello, estrella, corazón, rayo, campana, doble tic y pulgar), 5 cuadros (redondo, cuadrado redondeado, cuadrado, rombo y sin cuadro) y 15 colores + Automático. **29 iconos** con 2–6 dibujos y color propio; vista previa animada y restablecer por icono o todos. Ajustes → Iconos solo conserva **Otros iconos (Demo/Lab)** (el tic ya no se edita globalmente). Todos los selectores de opciones (ticks, iconos, colores, estilos, efectos, paletas) usan **carrusel horizontal** (`ChoiceCarousel`); todo se guarda con DataStore. |
| **Entrada y pulido visual** | 8 animaciones de entrada (Ninguna, **Chispas, Radar y Ondulado renovadas**, Halo, Pixels, Vice City y Halftone) con **previsualización en vivo** encima de los chips, `AnimatedTick` personalizable, `AnimatedPadlock`, `WaveSlider`, anillo de carga, tarjetas full-bleed alrededor del hueco y **despliegue de la píldora desde el centro (la cámara) hacia los lados** al cerrar la persiana de notificaciones. |

> La interfaz y los avisos están todavía en **español**; la **internacionalización ES/EN/FR/PT** es el siguiente hito. Algunas capturas de referencia y el contenido de ejemplo del laboratorio conservan textos en inglés.

---

## 🏗️ Arquitectura

```mermaid
flowchart TB
    subgraph fuentes["Fuentes reales"]
        direction TB
        N["Notificaciones<br/>ListenerService · acciones · RemoteInput"]
        M["MediaSession · Volumen · Linterna · Batería"]
        S["Estado del sistema<br/>Wi-Fi · BT · DND · VPN · clima"]
        C["Llamadas<br/>Teléfono · WhatsApp · Telegram"]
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

# Tests JVM (70 del núcleo + 166 de la app = 236)
./gradlew :island-core:test :app:testDebugUnitTest

# APK debug
./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk  (~21 MB)

# APK release minificado con R8 y FIRMADO (firma de signing/luma-release.jks; ver signing/README.md)
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk  (~1,86 MB, firmado e instalable)
# (si falta signing/keystore.properties, el build genera app-release-unsigned.apk sin firmar)

# Build release-like no debuggable para medir rendimiento
./gradlew :app:assembleBenchmark
# → app/build/outputs/apk/benchmark/app-benchmark.apk
```

En Windows usa `.\gradlew.bat` con los mismos argumentos. Instalar y abrir:

```powershell
# release empaquetada (firmada) o APK debug recién compilado
adb install -r releases\luma-1.7.0.apk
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

La pestaña **Live** permite publicar notificaciones de prueba (respuesta inline, WhatsApp, Telegram con voz/vídeo, clima, media…) y ver el estado de cada fuente en tiempo real.

### Tests, goldens y rendimiento

```powershell
# Verificar los 98 goldens en emulador/dispositivo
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
| Tests unitarios | **236 en verde** (70 `island-core` + 166 `:app`) | `./gradlew :island-core:test :app:testDebugUnitTest` |
| Golden screenshots | **98** capturas de referencia Compose | `app/src/androidTest/assets/goldens/` |
| Arranque en frío · Nothing A065 (Android 16) | **273,7 ms** con Baseline Profile vs 311,2 ms sin perfil (**−12,1 %**) | [`macrobenchmark_phone.md`](docs/measurements/macrobenchmark_phone.md) |
| Animación con toques reales · Nothing A065 | 1 153 frames, **0,35 % janky**, 0 vsync perdidos, **89,8 Hz** | [`perf_phone.md`](docs/measurements/perf_phone.md) |
| Arranque y frames · emulador API 34 (sin GPU) | 1 354 ms de arranque; línea base comparable entre rondas | [`perf_emulator.md`](docs/measurements/perf_emulator.md) |
| Consumo · Nothing A065 | **≈ 0,10 %/h** de media (≈ 2,4 %/día): 0,15 %/h con pantalla encendida, 0,04 %/h en reposo; solo CPU | `workflow_state.md` (R30) |
| Tamaño APK | debug **~18–21 MB** · release R8 firmado **1,86 MB** (`releases/luma-1.7.0.apk`) · benchmark **1,63 MB** | `releases/` · `app/build/outputs/apk/` |

El **Baseline Profile** (93 reglas de clase) va empaquetado en `assets/dexopt/baseline.prof` con `profileinstaller`. El módulo `:benchmark` usa Macrobenchmark oficial (`StartupTimingMetric` y `FrameTimingMetric`). Lectura honesta del rendimiento: con toques reales la app mantiene 90 Hz casi sin jank; el escenario con UiAutomator + Perfetto reporta overrun positivo y no sostiene 120 fps (el coste continuo lo concentran el wallpaper animado a pantalla completa y el waveform del Laboratorio, anotado como N18).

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
│       ├── events/               # notificaciones, media, llamadas, WhatsApp/Telegram, clima, Tailscale…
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
3. **Internacionalización:** traducción completa ES / EN / FR / PT con detección automática del idioma del sistema y fallback a inglés.
4. **Mejoras de la auditoría UX:** swipe/hora con Tailscale, Idle honesto sin clima demo, prioridades y HUD de volumen coherentes, pulido de Inicio/Ajustes.
5. **N6 — Onboarding guiado de permisos:** checklist con estado real y flujo de primera apertura.
6. **N18 — Demo a 60/90/120 fps:** optimizar el coste continuo del wallpaper y el waveform.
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
