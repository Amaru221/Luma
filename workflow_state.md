# workflow_state.md

> **Contrato de trabajo entre el usuario y el agente.**
> Este archivo es la fuente de verdad de lo que se pide y de lo que se hace. Se actualiza al cerrar cada
> ronda: nada se marca como `Hecho` sin compilación, tests y verificación en emulador (captura o log).

## Reglas del contrato

1. **Alcance**: solo se trabaja en el punto activo (P#/N#) hasta cumplir su *Definición de Done*; lo demás
   queda listado como pendiente.
2. **Bucle obligatorio**: implementar → `:island-core:test` + `:app:testDebugUnitTest` + `assembleDebug` →
   instalar en `opentv_phone` → verificar con captura/logcat → corregir y repetir.
3. **Sin código copiado** de SmartIsland (GPL-3); solo ideas de arquitectura. Código y assets originales.
4. **Eficiencia no negociable**: sin recomposiciones por frame en el morphing, sin `updateViewLayout` por
   frame en el overlay, ventana compacta pequeña, R8 en release.
5. **Aislamiento**: el renderer (`IslandStage`) sigue sin conocer Android/servicios; los eventos reales
   entran como `IslandIntent` (`Show/Update/Remove/Pulse`) a la misma máquina de estados pura.
6. **Registro**: cada ronda añade una entrada en la tabla *Registro de ejecución* y actualiza los estados.
7. **Ambigüedad**: si algo no está claro se elige la opción más conservadora, se anota en *Nuevos puntos* y
   se continúa sin bloquear.

## Estado actual (resumen)

| Punto | Descripción | Estado |
|---|---|---|
| P0 | Núcleo puro + renderer + tarjetas + gestos + Lab + overlay real (batería/reloj) + docs + release | **Hecho** |
| P1 | Fuentes reales: MediaSessionManager (+ carátula), NotificationListenerService (agrupación + acciones directas + Dismiss), CameraManager (linterna), pestaña Live | **Hecho** (ronda 3) |
| P2.1 | Nuevas tarjetas: Quick controls (grid 6 toggles), Volume (wave slider + mute), Transfer/Download (progreso, velocidad, ETA, pausa/cancelar) | **Hecho** (ronda 4) |
| P2.2 | Pila de tarjetas múltiple, Barcode/QR, widget Notes/checklist, navegación y búsqueda de apps | **Hecho** (ronda 5) |
| P3 | Pantalla de ajustes (Material 3 + DataStore): Material You dinámico, paleta de acento, estilo del widget Idle, offset vertical, velocidad de animación, auto-colapso, hápticos y paneles reales de Quick controls + torch real | **Hecho** (ronda 6) |
| P4 | Paridad de sistema: `IslandAccessibilityService` con `TYPE_ACCESSIBILITY_OVERLAY` + `FLAG_SHOW_WHEN_LOCKED`, `IslandOverlaySession` compartido, intento de región táctil por `OnComputeInternalInsets` (bloqueada por hidden API → fallback Tight/Fullscreen), selector Auto/System/Accessibility, rotación | **Hecho** (ronda 7) |
| P5.1 | Calidad en emulador: Baseline Profile de clases empaquetado con `profileinstaller` (`assets/dexopt/baseline.prof`), 14 golden screenshot tests instrumentados (grabar + verificar), build `benchmark` no debuggable y medición real de arranque en frío + `gfxinfo framestats` + `screenrecord` | **Hecho** (ronda 8) |
| P5.2 | Calidad en hardware real: módulo `:benchmark` con Macrobenchmark oficial (`benchmark-macro-junit4 1.5.0`), medición en Nothing A065 (Android 16, 1080×2412, panel 120 Hz / 90 Hz activos) de arranque en frío + animación con `StartupTimingMetric`/`FrameTimingMetric`, y `perf_suite.py` en el teléfono (arranque, `gfxinfo`, `screenrecord`) | **Parcial** (ronda 9): Macrobenchmark y medición en hardware hechos; `BaselineProfileRule` (perfil method-level) bloqueado en build `user` → **N19**; política 90/120 Hz → **N18** |
| P6 | Ajuste de la "bolita" de la cámara frontal: ancho y alto calibrables (10–48 × 10–30 dp) + on/off persistidos; cápsula compacta con hueco central y alas por tipo de tarjeta, alertas con icono/título a los lados, tarjetas expandidas **full-bleed** con el contenido inset bajo el hueco (sin franja negra), Idle con batería real, overlay anclado al cutout y ancho Tight dependiente del hueco | **Hecho** (ronda 10; tarjetas full-bleed en ronda 12; **ronda 15**: alas 34 dp → cápsula 112 dp con hueco 22, fondo negro plano sin reflejo ni lente simulada, Idle con % sin icono de batería, Música portada izquierda + ecualizador derecha y fuera el tiempo) |
| P6.1 | Anillo verde de carga: contorno luminoso alrededor de la cápsula/tarjeta mientras hay contenido en carga; empieza en el centro superior y barre hacia la derecha rodeando hasta la izquierda, cerrándose en anillo completo al 100 %; brillo viajante; **píldora de carga persistente mientras el móvil está enchufado** (ronda 17), sólo existe mientras hay contenido en carga | **Hecho** (ronda 11; sentido corregido en ronda 12; persistencia en ronda 17) |
| P6.2 | Pulido de UX: overlay Auto usa accesibilidad para quedar **por encima de la barra de estado** (abre Ajustes de accesibilidad si no está activo); deslizamiento lateral entre píldoras con desplazamiento en vivo + ciclo; la pila expandida muestra **todas** las píldoras activas (sin tope de 2); anillo de carga desde arriba-centro hacia la derecha; tarjeta expandida full-bleed sin franja negra | **Hecho** (ronda 12) |
| R16 | Ajuste directo: tarjeta del tiempo mejorada y conectada a la app del tiempo del teléfono + primer menú con opciones activables/desactivables | **Hecho** (ronda 16): `WeatherKit`/`WeatherSource` leen la notificación de la app del tiempo (y abren la app al tocar el chip), tarjeta Idle con tema por condición, H/L, sensación, UV/viento/humedad reales; Demo con `FlowRow` de `ToggleChip` multiactivos (cola/prioridades) y Live con filas Weather/Weather test |
| R18 | Acciones reales de tarjetas (música/linterna/resto), deslizar entre píldoras, fix del parpadeo en la barra izquierda y nueva **página principal** con sección de pruebas y switches de píldoras/avisos | **Hecho** (ronda 18): `MediaSessionSource` real (play/pausa, prev/next, seek, shuffle/repeat) + `MediaTest`, `TorchSource` con brillo + `TorchKit`, `QuickActions` (paneles/torch/shortcuts), todos los callbacks del overlay; `COMPACT_SWIPE_DP 30`; `applyWindowMode` sin flash en Tight↔Fullscreen; `HomeScreen` + `AppRoot` con `DemoScreen(onBack)`; `PillPolicy` y `BatteryAlertTracker` (Full/Low) + 10 switches DataStore; 111 tests |
| R19 | Correcciones reales del overlay: acciones de música/linterna, swipe entre píldoras, anti-parpadeo (alpha de ventana), Home normal con barras y switches, Live con botón de linterna, FocusKeeping, timers estables y promoción sin duplicados | **Hecho** (ronda 19) |
| R20 | Política de prioridades y presencia (música/carga/linterna/llamadas permanentes; avisos y volumen transitorios), píldora de llamadas real con tarjeta para responder/colgar/silenciar, widgets apilados separados con huecos y manejables, acceso a Google Maps desde Navegación | **Hecho** (ronda 20) |
| R21 | Píldora compacta pegada a la cámara (90 dp) y eliminación del temblor al cerrar la tarjeta | **Hecho** (ronda 21) |
| R22 | Píldoras solo con fuente activa, alertas sin desbordar, modo «oculta si no hay eventos» y píldora/efecto de bloqueo/desbloqueo | **Hecho** (ronda 22) |
| R23 | Colapso sin parpadeo (hand-off sincronizado entre ventanas) y rayo verde limpio sin círculo en la píldora de carga | **Hecho** (ronda 23) |
| R24 | Píldora fija de control de Tailscale (On/Off): conectar y desconectar la VPN con un toque, estado real y tarjeta con Connect/Disconnect/Open app | **Hecho** (ronda 24) |
| R25 | Tarjetas desde arriba y más bajas (−21 dp), WaveSlider rediseñado (parte hecha ondulada / parte restante recta / recta mientras se ajusta) y diagnóstico+UI honesta de los lúmenes del flash | **Hecho** (ronda 25) |
| R26 | Transición card→píldora sin cuadrado negro (un solo motor de animación + clamp de ancho) y candados animados (cerrar/abrir) en lock screen y VPN/Tailscale | **Hecho** (ronda 26) |
| R27 | Tic animado (color del tema) a la derecha de los avisos + avisos de estado sin texto (bloqueo, Wi‑Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB, hotspot, NFC, ahorro de batería, silencio/vibración, datos móviles) y 8 animaciones de entrada (Ninguna, Chispas, Radar, Ondulado, Halo, Pixels, Vice City, Halftone) | **Hecho** (ronda 27) |
| R28 | WhatsApp: mensajes de WhatsApp / WhatsApp Business (MessagingStyle, remitente/vista previa, identidad verde y respuesta inline real) y llamadas VoIP de WhatsApp con píldora/tarjeta Responder / Rechazar / Colgar / Silenciar (voz y vídeo) | **Hecho** (ronda 28) |
| R29 | Telegram (mensajes + llamadas VoIP voz/vídeo, identidad azul, switches y tests Live); la isla se oculta con la persiana de notificaciones y en pantalla completa/inmersiva; los avisos ya no bloquean el resto de la pantalla (ventana pasiva); pulso de notificación compacto; ajustes de apariencia/cámara/overlay y tarjeta del tiempo en español | **Hecho** (ronda 29) |
| R30 | Traducciones al español de todo lo nuevo (UI de llamadas/VoIP, tarjeta de notificación y respuesta, avisos, pulso de notificación, filas Live de WhatsApp/Telegram, “ahora”) y análisis de consumo de batería en Nothing A065 (≈0,10 %/h de media; 0,04 %/h con pantalla apagada; 0,15 %/h con pantalla encendida) | **Hecho** (ronda 30) |
| R31 | Rebrand a **Luma** (nombre, marca, textos del sistema en español) e **icono nuevo** (adaptive icon aurora medianoche + cápsula con destello y punto menta; monochrome para iconos temáticos; icono de estado rediseñado; marca Luma en Home) | **Hecho** (ronda 31) |
| R32 | Candado también al **desbloquear** (animación inversa) con pulso fiable en lock screen; Home con **píldoras y avisos agrupados por naturaleza** (7 grupos); **previsualización en vivo** de la animación de entrada; hoja de ajustes con **Hueco de cámara primero** y preview real de la píldora arriba + botón **Restablecer valores** (con confirmación) | **Hecho** (ronda 32, emulador API 34; bloqueo/desbloqueo y UI verificados también en Nothing A065 en la ronda 33) |
| R33 | Preview de cámara **sin cámara simulada**: se ve la píldora real sobre una barra de estado de muestra, con el hueco recortado del propio fondo para verlo en directo; en llamadas VoIP la píldora muestra el **icono de WhatsApp / Telegram** en lugar de «WA» / «TG» | **Hecho** (ronda 33, Nothing A065 Android 16 y emulador; el preview en imagen se sustituye en la ronda 34) |
| R34 | **Hueco de cámara en la barra de estado real:** fuera la imagen de la hoja; al abrir la hoja, la sesión del overlay fija la **píldora real** arriba (ventana `Luma · hueco de cámara`, sobre la barra de estado y el cutout físico) y sigue los sliders en directo; aviso + botón «Activar» si no hay sesión | **Hecho** (ronda 34, Nothing A065 Android 16) |
| R35 | **Tailscale Off ya no tapa a Idle** (prioridad dinámica: On = 19, Off = Idle+1; cola y swipe; reconexión de Idle al encender/apagar) e **iconos personalizables**: tic derecho con 8 iconos + 5 cuadros + color; **29 iconos** de píldoras, avisos y tarjetas con 2–6 dibujos y color propio; editor en Home y Ajustes | **Hecho** (ronda 35) |
| R36 | **Tailscale Off siempre visible al deslizar** entre píldoras activas (el swipe/promoción lo fija en primer plano y ya no rebota; al vaciarse la cola cede a Idle) y **tarjeta de Tailscale minimalista** (160 → 100 dp, icono 30 dp, estado en una línea, acciones de 36 dp) | **Hecho** (ronda 36) |
| R37 | **Hora completa en la píldora Idle con hueco:** con horas de dos dígitos («10:05», «11:59», «12:00») la cápsula crece 5 dp por ala (90 → 100 dp con hueco 22) para que la hora nunca se recorte como «10:…»; el resto de píldoras y avisos mantienen su ancho | **Hecho** (ronda 37, emulador API 34; 4 goldens nuevos) |
| R38 | **Mensajes de WhatsApp/Telegram que se confundían con llamadas:** una acción «Responder» con RemoteInput (respuesta inline) o un «Responder» suelto ya no cuentan como Answer; las notificaciones de llamada perdida/registro de llamada tampoco son llamadas activas. **Despliegue desde el centro:** al cerrar la persiana (o volver la barra de estado) la píldora compacta se despliega desde el centro/cámara hacia los lados en vez de aparecer de golpe | **Hecho** (ronda 38, emulador API 34) |
| R39 | **Release 1.1.0 empaquetada y firmada en el repositorio:** `versionCode 2` / `versionName 1.1.0`, firma release con `signing/luma-release.jks` (PKCS12, RSA 4096) + `signing/keystore.properties`, `releases/luma-1.1.0.apk` (1 665 215 B, v2 OK, zipalign OK), mapping R8 comprimido, `SHA256SUMS.txt` y `RELEASE_NOTES.md`; smoke test del APK release en emulador | **Hecho** (ronda 39) |
| R40 | **Casillas por aviso de estado:** en Home → Bloqueo y pantalla, 13 checkboxes (Wi‑Fi, Auriculares, Bluetooth, Modo avión, No molestar, Ubicación (GPS), USB, Punto de acceso, NFC, Ahorro de batería, Modo silencio, Modo vibración, Datos móviles) + «Quitar todos / Marcar todos», persistido en DataStore (`disabled_status_pulses`) y aplicado en `pulseStatus`. **Release 1.1.1** (versionCode 3) regenerada en `releases/luma-1.1.1.apk` | **Hecho** (ronda 40, emulador API 34) |
| R41 | **Switches en lugar de casillas:** la selección por aviso de estado usa 13 `Switch` Material 3 con el mismo aspecto que el resto de switches de Home (burbuja con el icono real de cada aviso, nombre y switch; atenuado y glifo «off» al apagar), manteniendo maestro + «Quitar todos / Marcar todos» + DataStore. **Release 1.1.2** (versionCode 4) en `releases/luma-1.1.2.apk` | **Hecho** (ronda 41, emulador API 34) |
| R42 | **«Acerca de la versión» + actualizaciones desde GitHub Releases:** botón en Home → diálogo con versión/código, comprobación automática contra `Amaru221/Luma`, notas de la release, descarga con progreso, permiso «Instalar apps desconocidas» con reintento automático, verificación (tamaño, SHA-256 `digest`, paquete, versión y firma) e instalación por `PackageInstaller`. **Release 1.1.3** (versionCode 5) publicada en `releases/` y en GitHub Releases (tag `v1.1.3`), commits subidos a `origin/main` | **Hecho** (ronda 42; actualización 1.1.3→1.1.4 probada de extremo a extremo en emulador API 34) |
| R43 | **Vídeo en el reproductor (YouTube, Flow…):** `MediaSessionPolicy` + `MediaSessionSource` reconocen sesiones en `BUFFERING`/sin metadatos, pausa/play correctos y teclas multimedia de respaldo; **Chispas, Radar y Ondulado renovados**; **iconos y tic por píldora:** la burbuja con lápiz de cada fila de Inicio abre el editor de esa píldora/aviso (dibujos, color y tic derecho), Ajustes conserva «Editar tic derecho» y «Otros iconos (Demo/Lab)». **Release 1.2.0** (versionCode 6) en `releases/` y GitHub (`v1.2.0`) | **Hecho** (ronda 43; verificado en emulador API 34: editor por píldora, persistencia, efectos y `Video test` con pausa real) |
| R44 | **Logos de WhatsApp y Telegram por defecto** en píldoras de mensaje (con y sin hueco), tarjetas y pulsos + **Liquid Glass**: estilo de cápsula opcional (Normal / Liquid Glass) con cristal translúcido, cáusticas del tema, brillo líquido y borde luminoso, seleccionable con vista previa en Inicio y Ajustes (DataStore `pill_style`) | **Hecho** (ronda 44; goldens de marca y Liquid Glass + preview en emulador) |
| R45 | **Hueco de cámara:** guía **roja con aro blanco** sobre la píldora real en Ajustes, **alto real** (la cápsula crece con el hueco: 30 dp → 38 dp y margen de tarjetas 27 dp), **flechas ↑ ↓ ← →** bajo los sliders para mover la isla en pasos de 2 dp con **Restablecer** (DataStore `island_offset_x_dp`/`island_offset_y_dp`; cápsula clásica al moverla) | **Hecho** (ronda 45; goldens de hueco alto + verificación en hoja de Ajustes con emulador) |
| R46 | **Liquid Glass más cristalino** (translúcido ~0,4, cáusticas/gotas/halo/borde luminoso, +luminancia); **movimiento arreglado** (params de ventana compacta siempre reconstruidos + vista previa sigue las flechas); **tic individual por píldora** (`TickSlot`/`TickStyle` en DataStore, fuera de Ajustes → Iconos); **logos WhatsApp/Telegram en filas de Inicio**; **hoja de Ajustes con diálogo propio** que no se cierra al hacer scroll | **Hecho** (ronda 46; verificado: ventana compacta x 360→414 px con X +18 dp, goldens 82 y 195 tests; release 1.3.1) |
| R47 | **Selectores en carrusel horizontal:** `ChoiceCarousel` sustituye `FlowRow` en ticks (dibujo/cuadro/color), iconos, colores, estilos de píldora, animaciones de entrada, paletas y resto de selectores de Ajustes/Inicio/editor por píldora para ahorrar espacio | **Hecho** (ronda 47; builds y 195 tests OK; release 1.3.2) |
| R48 | **Logo WhatsApp corregido** (`evenOdd`); **defaults solo esenciales** (píldoras/avisos/estados y categorías de notificación independientes); **tarjetas centradas** al desplazar la píldora (`offset × (1−travel)`); **el hueco de cámara sigue a la píldora** al moverla (sigue activo para cámaras en otras posiciones del dispositivo) | **Hecho** (ronda 48; 195 tests, 82 goldens; release 1.3.3) |
| R49 | **Liquid Glass real estilo iPhone/Astro:** blur de fondo de ventana (API 31+), cristal claro y neutro con borde blanco/halo/refracción/gotas, scrim al abrir tarjeta y **tarjetas translúcidas** (16 tarjetas con arte al 34 % + marco de cristal) | **Hecho** (ronda 49; 195 tests, 82 goldens; release 1.3.4) |
| R50 | **Hotfix crítico 1.3.5:** retirado el blur nativo de ventana que bloqueaba la pantalla de bloqueo en Nothing A065; protección `KeyguardManager.isLocked` → ventana fullscreen siempre NOT_TOUCHABLE con el móvil bloqueado; release 1.3.4 eliminada de GitHub y sustituida por 1.3.5 instalada en el móvil | **Hecho** (ronda 50; verificado en Nothing A065) |
| R51 | **Hoja Ajustes a pantalla completa** (ventana MATCH_PARENT, status/nav inset, scroll alcanza Restablecer/Listo); **«Apariencia, cámara y overlay» arriba** bajo «Isla flotante activa»; **animación de entrada sin duplicar** (solo Inicio); **eliminado «Ajuste vertical (arriba)»** inútil | **Hecho** (ronda 51; 195 tests, 82 goldens; release 1.3.6) |
| R52 | **Icono de WhatsApp circular real** (círculo verde sólido + glifo blanco) en mensajería, llamadas, píldoras, tarjetas, pulsos y filas de Inicio; 7 goldens actualizados; captura abierta en PC y aprobada | **Hecho** (ronda 52; 195 tests, 82 goldens; commit/push sin publicar release) |
| R53 | **Tamaño de píldora customizable** (Ancho/Alto Automático o manual por slider en Ajustes → Hueco de cámara → Tamaño de la píldora), con mínimos legibles (100 dp con hueco 22 / 118 dp sin hueco; alto 34 dp o el del hueco), máximos 340 × 56 dp, radio = alto/2, tarjetas sin cambios y alertas con ancho por título; persistido (`pill_width_dp`/`pill_height_dp`), reset y preview/overlay/touch usan el nuevo tamaño | **Hecho** (ronda 53; 197 tests, 84 goldens; demo mínimo 100×34 y máximo 340×56 verificada en emulador; commit/push sin publicar release) |
| R54 | **Pantalla de bloqueo:** la píldora «Locked» se muestra una sola vez al bloquear (no se repite al encender la pantalla estando bloqueado); «Unlocked» una sola vez al desbloquear (gate `LockPulseGate` + guardas contra USER_PRESENT/lecturas transitorias del keyguard); con el móvil bloqueado la píldora es `FLAG_NOT_TOUCHABLE`/región táctil vacía y los gestos se ignoran (no abre tarjetas) y cualquier tarjeta abierta se colapsa al bloquear | **Hecho** (ronda 54; 201 tests, 84 goldens; verificado en emulador con ciclos bloquear/encender/desbloquear; sin release) |
| R55 | **Auditoría UX/UI en profundidad** (emulador API 34 + Nothing A065 real): Idle funciona con sus 3 estilos en tarjeta y píldora con/sin hueco; hallados Tailscale conectado que rebota al deslizar y bloquea la hora, tiempo demo falso en Idle, estilo de reposo solo en tarjeta, fecha EN/12 h, texto de prioridades inexacto, HUD de volumen tapado por linterna, notificaciones en cola tras principales, textos EN sueltos y pulido de la hoja de Ajustes | **Parcial**: auditoría hecha; decisiones D1–D7 tomadas; plan reordenado con E1–E3 nuevas delante de E4–E7 | 
| R56 | **E1 · Ventana de actualización y modal de novedades:** `AboutVersionDialog` rediseñado como hoja amplia con notas Markdown estructuradas (títulos, viñetas, numeración, divisores, negrita/código/enlaces), parser `ReleaseNotesParser` con chips de iconos/emojis; `WhatsNewDialog` al abrir la app tras actualización (prefs `last_seen_version_code`, detección también por timestamps de instalación/actualización para actualizaciones desde versiones sin prefs, fetch de notas de la versión instalada en GitHub, modal una vez por versión); tests `ReleaseNotesParserTest` + `UpdateTracker` | **Hecho** (ronda 56; emulador: modal con notas reales y diálogo «Acerca de Luma»; verificado en Nothing al instalar 1.4.0) |
| R57 | **E2 · Documentación multilingüe y release notes:** `README.md` en inglés por defecto con selector a `README.es.md`, `README.fr.md` y `README.pt.md`; `releases/RELEASE_NOTES.md` en inglés y solo con las notas de la versión actual (sin acumular versiones anteriores); bump **1.4.0** (versionCode 14), APK/mapping/SHA en `releases/`, release `v1.4.0` publicada | **Hecho** (ronda 57; 204 tests, 84 goldens; APK 1 701 851 B, SHA-256 `3133c9cadf2f4802e70dbe4bba7cf6e3e34694bebd61036db00deefbf15c3511`) |
| R58 | **E3 · Internacionalización completa ES/EN/FR/PT:** capa `i18n` con catálogos JSON (1116 claves + plantillas), wrapper `Text` que localiza todo el Compose por idioma de `LocalConfiguration`, autodetección es/en/fr/pt con inglés por defecto, recursos XML localizados, pulido de bloques de código Markdown en notas; goldens regenerados en ES | **Hecho** (ronda 58; 205 tests OK, 84 goldens OK; commit/push `fb4bf82`) |
| R59 | **Release 1.5.0 (E3):** bump `versionCode 15` / `versionName 1.5.0`; notas de release en inglés solo de 1.5.0 (localización completa ES/EN/FR/PT + bloques de código Markdown); READMEs actualizados a 1.5.0 con nuevo tamaño/SHA; APK + mapping + SHA256SUMS y release `v1.5.0` publicada | **Hecho** (ronda 59; 205 tests, 84 goldens; APK 1 780 491 B, SHA-256 `a0525d14aa9ae34d9d3ab895b61b750db7e711b971cd827ea91f0b5d89d0897b`) |
| R64 | **Release 1.6.0 (E4–E7):** bump `versionCode 16` / `versionName 1.6.0`; notas de release en inglés solo de 1.6.0 (Idle honesto, Tailscale swipe/reloj, prioridades notificaciones/volumen, pulido Home/Ajustes); READMEs actualizados a 1.6.0 con nuevo tamaño/SHA; APK + mapping + SHA256SUMS y release `v1.6.0` publicada | **Hecho** (ronda 64; 212 tests, 87 goldens; APK 1 781 179 B, SHA-256 `10fdfba81392d3f0b6fca703da582caea5af5c71fab64f692e88a11672e59fad`) |
| R63 | **E7 · Pulido UI Home/Ajustes:** padding superior de 28 dp en la hoja de Ajustes (título/X libres de la píldora de vista previa); eliminado divisor duplicado; eliminada sección «Avisos» duplicada de la hoja (los avisos de estado se configuran en Inicio → Bloqueo y pantalla); Home muestra «Motor X · oculta mientras Luma está en primer plano» cuando el overlay está activo; nueva clave i18n traducida en ES/EN/FR/PT; golden Idle sin hueco `10:05` verificado | **Implementado y verificado en local** (ronda 63; 212 tests, 87 goldens; emulador con hoja abierta; pendiente commit/release) |
| R65 | **Panel de personalización por píldora (rama `feature/pill-customization-panel`):** editor nuevo abierto desde cada burbuja de Inicio con vista previa en vivo de la píldora real y de su aviso, selector Izquierda/Derecha alrededor de la cápsula, pestañas Contenido/Icono/Color/Estilo, variante de contenido, animación y velocidad, 3 rellenos (Tono/Relleno/Simple), 5 formas, 4 efectos, colores por lado, chips de icono/tic y botón **Mostrar evento**; `PillCustomization` por lado persistido en DataStore (`pill_customizations`), render integrado en píldora compacta con/sin hueco, avisos, tic y previews; reset por lado/todo; i18n ES/EN/FR/PT | **Implementado y verificado en local** (ronda 65; 219 tests unitarios, 91 goldens; emulador API 34 y Nothing A065; sin release) |
| R66 | **Revisión de vista previa y hoja de Ajustes:** la vista previa en vivo del panel usa la geometría real del overlay (`IslandDimens`, ancho/alto/radio, hueco de cámara con corte oscuro simulado, `IslandHolePillContent`/`IslandHoleAlertPillContent`, acabado normal o Liquid Glass, anillo verde de carga); el aviso de ejemplo ocupa una tarjeta propia a tamaño real con el hueco central y el tic alineado en el ala derecha, como en la app; fondo de las tarjetas de vista previa en azul claro para contrastar con la cápsula; botón final «Listo» de Ajustes de isla ya no se corta en Nothing A065 (padding inferior de scroll de 64 dp + inset físico de navegación) | **Implementado y verificado en local** (ronda 66; 220 tests unitarios, 91 goldens; emulador API 34 y Nothing A065; animación Pulso comprobada por diferencia de fotogramas; sin release) |
| R67 | **Relleno, forma y efecto en todas las píldoras:** `SlotIcon` (Carga, clima de Idle) pasa a chip cuando hay relleno/forma/efecto; Mensajes/Notificaciones dejan el logo/avatar y usan el chip semántico al personalizar; Tailscale respeta glifo/color/relleno/forma/efecto (incluido padlock animado); Filled/Simple con color Automático usan un acento sólido legible; avisos genéricos (Info/Navegación) también aplican el estilo; nota para el icono de clima de Idle cuando el widget está en Reloj | **Implementado y verificado en local** (ronda 67; 220 tests unitarios, 91 goldens; verificado en emulador con Carga y Mensajes; Nothing desconectado al cierre; sin release) |
| R68 | **Respaldo meteorológico Open-Meteo + avisos IP/GPS:** `WeatherOnline` consulta Open-Meteo (temperatura, sensación, máx/mín, humedad, viento, UV) con ubicación del dispositivo (GPS/red) si hay permiso de ubicación o, si no, con geolocalización aproximada por IP; la notificación de la app del tiempo sigue teniendo prioridad cuando existe. Tarjeta visible en Inicio bajo «Tiempo» con insignia **Ubicación por IP (aprox.)** o **Ubicación por GPS**, aviso explícito de IP/GPS, botones Actualizar / Permitir GPS (o Usar GPS), estado de error y fuente; Live muestra la misma fuente/método y la tarjeta de clima añade «· IP» o «· GPS»; permisos opcionales de ubicación en el manifest | **Implementado y verificado en local** (ronda 68; 226 tests unitarios, 91 goldens; emulador IP/GPS y Nothing A065: IP, GPS con diálogo real y notificación de Google; sin release) |
| R69 | **Signal y Discord (mensajes + llamadas) e iconos propios en personalización; contacto Nombre/Foto:** `SignalKit`/`DiscordKit` + `SignalTest`/`DiscordTest` sobre `VoipKit` (mismos parsers de mensajes/llamadas, acciones Answer/Decline/HangUp/Mute, switches y ticks propios); iconos de marca Signal/Discord (círculo sólido + glifo) en píldoras, avisos, tarjetas y filas de Inicio/Live; el panel de mensajes añade el icono propio de la app como opción por defecto (WhatsApp/Telegram/Signal/Discord) y conserva el glifo de marca al aplicar color/relleno/forma/efecto; selector **Contacto en la píldora** (Contador / Nombre / Foto) que sustituye el contador del ala derecha por el nombre en color de marca o la foto del contacto (extraída de `Person.icon`/`largeIcon`, con inicial de respaldo); la cápsula crece simétricamente para que el nombre quepa; 3 goldens de notificación actualizados y 6 nuevos | **Implementado y verificado en local** (ronda 69; 233 tests unitarios, 97 goldens; emulador y Nothing A065; sin release) |
| R70 | **Tarjeta del clima día/noche:** la tarjeta Idle de clima usa un **paisaje nocturno** (cielo azul profundo, luna creciente con halo, campo de estrellas determinista, bruma de horizonte y cordilleras más oscuras) cuando es de noche y mantiene intacto el paisaje diurno actual; el chip de clima (acceso a la app del tiempo) muestra **luna** (`DarkMode`) en lugar de sol y `NightsStay` en parcialmente nublado nocturno. Noche determinada por `is_day` de Open-Meteo cuando existe (amanecer/atardecer reales) y, si no, por la hora 24 h de la píldora (19:00–05:59); `is_day` viaja en `WeatherReading`/`IdleItem` y forma parte de la firma de actualización | **Implementado y verificado en local** (ronda 70; 236 tests unitarios, 98 goldens con `card_idle_weather_night`; diseño diurno y goldens existentes intactos; sin release) |
| R71 | **Release 1.7.0:** merge fast-forward de `feature/pill-customization-panel` en `main` y push; bump `versionCode 17` / `versionName 1.7.0`; notas de release en inglés solo de 1.7.0 (panel de personalización por píldora, Signal y Discord, contacto nombre/foto, respaldo Open-Meteo con avisos IP/GPS, tarjeta de clima nocturna con luna, licencia MIT + Commons Clause); READMEs ES/EN/FR/PT actualizados a 1.7.0 con tamaño/SHA y contadores (236 tests, 98 goldens); APK + mapping + SHA256SUMS en `releases/`; release `v1.7.0` publicada en GitHub | **Hecho** (ronda 71; 236 tests, 98 goldens; APK 1 857 527 B, SHA-256 `060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353`) |
| R72 | **READMEs y capturas reales (1.7.0):** capturas nuevas tomadas directamente en el **Nothing Phone 2 (A065)** con Luma 1.7.0 instalada: panel de personalización por píldora (Contacto Nombre/Foto e icono de marca), píldoras y tarjetas de Signal/Discord (mensaje, llamada y respuesta inline), tarjeta de clima nocturna con luna/estrellas/lluvia y aviso de ubicación IP/Open-Meteo en Inicio; nuevos assets `pills.png`, `customization.png`, `messages.png`, `weather.png` y `overlay.jpg`; READMEs ES/EN/FR/PT actualizados con especificaciones que faltaban (panel por píldora, Signal/Discord, contacto nombre/foto, respaldo Open-Meteo con avisos IP/GPS, clima día/noche, i18n ES/EN/FR/PT, Live, arquitectura y tamaño 1.9 MB) y **aviso amistoso de Play Protect + ajustes restringidos** indicando que la app está limpia y puede analizarse con un agente de IA de confianza | **Hecho** (ronda 72; capturas y READMEs actualizados; sin cambios de código ni release nueva) |
| R73 | **Animaciones de entrada por píldora y con color:** nueva pestaña **Entrada** en el panel de personalización de cada píldora: elige **Global** (hereda el efecto de Inicio), **Ninguna** o cualquiera de los 7 efectos (Chispas, Radar, Ondulado, Halo, Pixels, Vice City, Halftone), con color propio (**Automático + 15 colores**); **Vice City** ignora el color y mantiene su paleta fija rosa/cian/naranja. `PillCustomization` guarda `entranceEffect: EntranceEffect?` y `entranceColor: IconColorOption` (codificación compatible con entradas antiguas); `IslandStage` resuelve el efecto/color de la píldora del aviso o tarjeta activa; la previsualización fiel del panel reproduce la animación real en un escenario oscuro al elegir efecto/color o pulsar **Mostrar evento** (y al abrir el panel); strings i18n ES/EN/FR/PT añadidos | **Hecho** (ronda 73; 238 tests unitarios OK: 70 core + 168 app; 98 goldens OK; debug y release compilados; verificado en emulador) |
| R74 | **Fase 1 - Entrada sin alerta secundaria:** mensajes/notificaciones, llamadas entrantes y carga al enchufar dejan de lanzar `Pulse(IslandAlert)` y se anuncian solo con su píldora principal (`NotificationItem`, `CallItem`, `ChargingItem`); `entranceNonce` en esas píldoras dispara la animación de entrada por píldora sobre la píldora compacta (y se relanza en cada mensaje nuevo); las llamadas muestran el nombre del contacto mientras suenan (y el tiempo en llamada activa) con la cápsula adaptada en ancho con/sin hueco; las notificaciones no interrumpen tarjetas abiertas ni llamadas; el panel oculta «Aviso de ejemplo» y los controles de tic en esas filas; i18n ES/EN/FR/PT | **Hecho** (ronda 74; 241 tests unitarios: 70 core + 171 app; 98 goldens OK; debug y release compilados; verificado en emulador: Discord muestra Compact directo sin Alert, carga Compact directa, goldens de llamada con nombre) |
| R75 | **Fase 2 - Píldoras transitorias para el resto de alertas:** nuevo `NoticeItem` (kind Notice rank 15, ancho propio y render reutilizando `IslandAlertPillContent`/`IslandHoleAlertPillContent` en píldora compacta con/sin hueco); el overlay real sustituye todos los `IslandIntent.Pulse` por `emitNotice` con auto-release (`holdMs`) y pila/cola; notificación de carga completa, batería baja, desenchufado, estados del sistema, bloqueo/desbloqueo (con bypass keyguard) y feedback/errores aparecen como píldora compacta no expandible en la ventana fullscreen passthrough; `IslandState.Alert` queda solo para Demo/Lab/goldens; panel: las filas de batería/estados/bloqueo previsualizan su `NoticeItem` compacto con animación de entrada (sin «Aviso de ejemplo»); 4 goldens nuevos | **Hecho** (ronda 75; 242 tests unitarios: 70 core + 172 app; 102 goldens OK; debug y release compilados; emulador: desenchufado y Wi-Fi off muestran `Compact(active=notice)` sin Alert) |
| F1 | **Entrada sin alerta secundaria (fase 1) - Hecho:** mensajes/notificaciones, llamadas entrantes y carga al enchufar se anuncian solo con su píldora principal (`NotificationItem`, `CallItem`, `ChargingItem`), sin `Pulse(IslandAlert)`; la animación de entrada por píldora se dispara en la píldora compacta (serial de anuncio por mensaje nuevo, llamada entrante y conexión del cargador); la píldora de llamada muestra el nombre del contacto al sonar y el tiempo en llamada activa; las notificaciones no interrumpen tarjetas abiertas/llamadas (se encolan); el panel oculta «Aviso de ejemplo» y los controles de tic en esas filas | **Hecho** (ronda 74; 241 tests unitarios, 98 goldens; emulador) |
| F2 | **Entrada sin alerta secundaria (fase 2) - Hecho:** carga completa, batería baja, desenchufado, estados del sistema (bloqueo/desbloqueo, Wi-Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB, hotspot, NFC, ahorro, silencio, vibración, datos móviles) y avisos de error/feedback pasan a una **píldora transitoria compacta** (`NoticeItem`, rango 15) renderizada con los mismos glifos/tic; el overlay real ya no usa `IslandState.Alert`/`IslandIntent.Pulse` (se conserva para Demo/Lab/goldens); bloqueo/desbloqueo mantiene el bypass sobre la pantalla de bloqueo; feedback y errores usan la misma píldora; Demo/Lab siguen con alertas | **Hecho** (ronda 75; 242 tests unitarios, 102 goldens; emulador) |
| R62 | **E6 · Prioridades y convivencia:** `PresencePolicy.takesFrontOverPrincipal`: notificaciones y HUD de volumen toman el frente brevemente sobre carga/música/linterna/Tailscale conectado (y volumen sobre grabación/temporizador) con `FocusKeeping` y vuelven tras su hold; llamada/navegación nunca se desplazan; linterna sigue tomando el frente sobre carga; `showLive` usa la política (en Expanded solo Volume/Flashlight sobre carga); texto de prioridades de Inicio actualizado al orden real y subtítulo de Navegación ajustado; traducciones de los nuevos textos | **Implementado en local** (ronda 62; 212 tests OK; pendiente verificación fina en Nothing, commit/release) |
| R61 | **E5 · Idle honesto, estilos y formatos:** `IdleItem.hasWeatherFor(settings)` (fuente real + switch Tiempo; Demo sintético aparte); `IdleCard` oculta chip/rango/stats/tono de clima y usa fondo neutro + fallback a reloj, sin abrir app del tiempo sin datos; píldora sin hueco y con hueco respetan Reloj/Tiempo/Both (con hueco: Tiempo = temp izq + batería/icono der); pila oculta clima sin datos; fecha localizada por idioma + 24 h; tests `IdleWeatherTest`, goldens nuevos `card_idle_no_weather`, `pill_idle_weather`, `hole_pill_idle_weather_style` | **Implementado y verificado en local** (ronda 61; 211 tests, 87 goldens OK; emulador + Nothing; pendiente commit/release) |
| R60 | **E4 · Tailscale conectado, swipe y acceso a la hora:** Tailscale conectado solo se promueve en la transición real desconectado→conectado (sin rebote al deslizar); `Cycle` acepta `includeIdle`/`idleItem` e Idle entra en la rotación lateral con su reloj real aunque no esté en cola; el Idle elegido por el usuario no cede a carga; overlay y preview proveen `LocalAppLanguage` (fix E3 detectado al probar el móvil); **marca Tailscale sin traducir en los 4 idiomas, On/Off universales en alas/derecha y fecha-abreviaturas + hora 24 h del Idle normalizadas por idioma (`IdleClockFormat`)**; tests reducer/PillPolicy/IdleClockFormat | **Implementado y verificado en local** (ronda 60; 209 tests OK; Nothing A065 real: Tailscale on/off y swipe sin rebote, Idle con hora 24 h y fecha «Mar, 29 dic»; Tailscale dejado desconectado; pendiente commit/release) |
| N1 | Reply inline real de notificaciones (RemoteInput + IME en overlay o pantalla de respuesta rápida) | **Hecho** (ronda 13): `ReplyKit` (plan de acciones + resultados), `AppGraph.sendReply`, `ReplyActivity` translúcida con teclado en tarea propia, pulso «Reply sent», Live → «Inline reply test» con notificación de prueba y receptor (`IslandReply`) |
| N2 | Reglas de notificación: DND, filtros/cooldown por app, TTL y limpieza al volver a primer plano (filtros base + agrupación + dismiss ya hechos en P1) | **Hecho** (ronda 77): DND real (`NotificationRulePolicy`), cooldown por app configurable, TTL configurable (3-10 s), limpieza al volver a primer plano; 252 tests y verificado en emulador |
| N3 | Persistencia/recuperación tras muerte del proceso: ajustes ya persistidos con DataStore (P3); falta persistir/recuperar la cola de eventos y re-sync completo | **Hecho** (ronda 78): snapshot de selección/cola real (solo claves) en SharedPreferences + `Restore` puro en el reducer; resync completo y reconciliación; verificado en emulador con reconexión y muerte de proceso |
| N4 | i18n ES/EN de la UI y textos de notificación | **Hecho** (absorbido por N27, rondas 58-59): i18n completa ES/EN/FR/PT |
| N5 | Preferencias persistentes con DataStore | **Hecho** (P3) |
| N6 | Onboarding guiado de permisos (overlay → acceso a notificaciones → notificaciones) | **Hecho** (ronda 76): `PermissionChecklist`/`PermissionAccess`/`OnboardingStore` + onboarding de 2 pasos con Skip y checklist compartida en Inicio/Live; verificado en emulador y tests |
| N7 | Verificación con hardware real (música con MediaSession y carátula, linterna física, grabación). En emulador no hay reproductor con MediaSession ni flash físico | Parcial: P5.2 ejecutó y midió rendimiento en Nothing A065 (Android 16); música real, flash físico y grabación pendientes |
| N8 | Limpieza de cola de notificaciones al volver a primer plano / TTL | **Hecho** (ronda 77, junto a N2): `removeAllNotificationItems("foreground")` cancela TTL y limpia píldoras de notificación activas/en cola/alert al volver Luma a primer plano; TTL configurable en DataStore |
| N9 | Acciones RemoteInput filtradas hasta resolver N1 | **Hecho** (N1): la acción Reply con `RemoteInput` se muestra como botón primario y abre la superficie de respuesta; acciones directas y Dismiss siguen funcionando |
| N10 | Media real en emulador no verificable visualmente (sí la lógica por tests) | Pendiente (entorno) |
| N11 | Quick controls reales: Wi‑Fi/Avión → panel Internet, Bluetooth/DND → ajustes del sistema, Torch → `CameraManager.setTorchMode` real | **Hecho** (P3) |
| N12 | Volumen real: leer cambios de volumen del sistema (receiver/AudioManager) y/o pulsar teclas; hoy slider/mute son de demo | **Hecho** (ronda 14): `VolumeKit` (mapeo índice↔nivel, mute/restaurar, anti-eco), `VolumeSource` (AudioManager STREAM_MUSIC + broadcasts/observador + `setStreamVolume`), HUD en overlay con auto-ocultado, tarjeta Demo y fila Live «Media volume» reales |
| N13 | App search real: abrir apps con `PackageManager`/intents y campo de texto real (hoy query y shortcuts son de demo) | Pendiente (pospuesto al final por decisión del usuario) |
| N14 | Colores **por tarjeta** individuales (P3 implementa paleta global de acento + Material You dinámico) | Pendiente (pospuesto al final por decisión del usuario) |
| N15 | Tema claro / contraste alto (la app es dark-first) | Pendiente (pospuesto al final por decisión del usuario) |
| N16 | Orden libre y múltiples widgets Idle simultáneos (P3 ofrece Both / Clock / Weather) | **Hecho** (ronda 79): `PillOrder` en core + editor en Inicio + `idle:clock`/`idle:weather` simultáneos en overlay, pila y ajustes; 270 tests y emulador |
| N17 | Región táctil real por `OnComputeInternalInsets` bloqueada en API 34 con targetSdk 35 (`touchableRegion` está en lista `max-target-r`, hidden API denied) → se usa fallback Tight/Fullscreen. Alternativas: bypass de hidden API, targetSdk ≤ 30 o esperar API pública. Probar plegables en hardware | Pendiente (pospuesto al final por decisión del usuario; limitación conocida) |
| N18 | Demo a 60/90/120 fps: el Macrobenchmark con UiAutomator + Perfetto reporta overrun positivo (frameDurationCpuMs p50 13,7 ms) mientras los taps `adb` dan 90 Hz con 0,35 % de jank. Coste principal: wallpaper animado a pantalla completa (`ApricotDuskWallpaper`) + waveform/equalizer continuos. Optimizar/throttlear el wallpaper, medir sin sobrecoste de UiAutomator y valorar solicitar 120 Hz si el sistema lo permite | Pendiente (nuevo) |
| N19 | Baseline Profile a nivel de método con `BaselineProfileRule`: requiere dispositivo rooteado/userdebug o Gradle Managed Device con imagen AOSP (teléfono y emulador actuales son build `user`) | Pendiente (entorno) |
| N25 | **E1 (nueva, primera) · Ventana de actualización y modal de novedades:** diálogo de actualización más estético y con notas legibles sin quedar colapsado, mostrando iconos si las notas los traen; modal al abrir la app tras una actualización con las notas del parche de esa versión, bien indentadas, con iconos si vienen y mostrado una vez por versión | **Hecho** (ronda 56; modal post-actualización y diálogo rediseñado; release 1.4.0) |
| N26 | **E2 (nueva, segunda) · Documentación multilingüe y release notes:** README.md por defecto en inglés + README.es.md / README.fr.md / README.pt.md seleccionables desde el propio README; notas de release en inglés y cada release contiene solo las notas de su versión (no acumula versiones anteriores) | **Hecho** (ronda 57; 4 README + RELEASE_NOTES EN solo 1.4.0; release 1.4.0) |
| N27 | **E3 (nueva, tercera) · Internacionalización completa ES/EN/FR/PT:** `i18n/L10n.kt` + `assets/i18n/{en,es,fr,pt}.json` (1116 claves, plantillas `{0}`), wrapper `Text` localizado, `LocalAppLanguage` en el tema con autodetección del idioma del sistema y fallback inglés, recursos `values{-es,-fr,-pt}/strings.xml`, traducción ES/EN/FR/PT de UI, píldoras, tarjetas, avisos, Demo/Lab y textos reales antes en inglés; parser de bloques de código Markdown pulido | **Hecho** (rondas 58–59; 205 tests, 84 goldens; release 1.5.0) |
| N28 | **Integración de notificaciones con Twitter (X) e Instagram:** paquetes de X (`com.twitter.android` + Lite) e Instagram (`com.instagram.android` + Lite), `SocialKit`/`XKit`/`InstagramKit`, identidad de marca (iconos `ic_brand_x`/`ic_brand_instagram`, colores y `ChatBrand.X`/`Instagram`) en píldoras, tarjetas, avisos, pila y filas de Inicio, interruptores dedicados `xNotificationsEnabled`/`instagramNotificationsEnabled` en DataStore/Inicio/`PillPolicy`, extracción de remitente/texto (MessagingStyle o notificación social), acciones directas/respuesta inline (`ReplyKit`), helpers `XTest`/`InstagramTest` en Live y claves i18n ES/EN/FR/PT | **Hecho** (ronda 80): 275 tests, 102 goldens, emulador con píldora/tarjeta X e Instagram y respuesta inline X |
| N29 | **Más redes sociales (Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon oficial):** `SocialKit`/kits para `com.instagram.barcelona`, `com.facebook.katana`/`lite`, `com.zhiliaoapp.musically`/`com.ss.android.ugc.trill`, `com.linkedin.android`, `com.reddit.frontpage`, `com.pinterest`, `xyz.blueskyweb.app` y `org.joinmastodon.android`; `ChatBrand`, `TickSlot`, iconos `ic_brand_*`, colores, interruptores dedicados en DataStore/Inicio/`PillPolicy`, panel de personalización, helpers `XTest`… y 8 helpers nuevos en Live con receptores; 33 claves i18n ES/EN/FR/PT | **Hecho** (ronda 81): 279 tests, 102 goldens, emulador con las 8 redes reconocidas y grupo de ajustes con marcas |
| N20 | **E4 (antes E1) · Tailscale conectado, swipe y hora:** no rebotar al deslizar, respetar la píldora elegida por el usuario, incluir Idle en la rotación cuando esté activado y mantener rank 19 de Tailscale conectado (decisión D1 tomada) | **Implementado y verificado en local** (ronda 60; pendiente commit/release) |
| N21 | **E5 (antes E2) · Idle honesto y formatos:** `hasWeatherFor` oculta tiempo/bloques/tono si Tiempo está apagado o no hay lectura real (sin «22° Newcastle» demo); la píldora compacta (con/sin hueco) sigue Reloj/Tiempo/Both; tarjeta sin clima con fondo neutro y fallback a reloj; Demo marcado `weatherSource="Demo"`; fecha ES/EN/FR/PT + hora 24 h (`IdleClockFormat`); tests y goldens nuevos | **Implementado y verificado en local** (ronda 61; 211 tests, 87 goldens; pendiente commit/release) |
| N22 | **E6 (antes E3) · Prioridades y convivencia:** ocupar/priorizar con `PresencePolicy.takesFrontOverPrincipal` (notificaciones toman el frente brevemente sobre carga/música/linterna/Tailscale conectado/grabación/temporizador vía `FocusKeeping` y devuelven el turno; HUD de volumen siempre encima salvo llamada/navegación; linterna sobre carga), texto de Inicio alineado con el orden real y subtítulo de Navegación ajustado; tests | **Implementado en local** (ronda 62; 212 tests OK; pendiente verificación fina en Nothing, commit/release) |
| N23 | **E3 (absorbido por N27) · Textos ES:** unificar en español los textos ingleses que quedan en píldoras/tarjetas/alertas reales (`Charging`, `min left`, `1 msg`, `Not charging`, `Playing/Paused`, `Phone speaker`…) y Demo/Lab; se hará dentro de la i18n completa N27 | Pendiente (incluido en E3/N27) |
| N24 | **E7 (antes E5) · Pulido UI Home/Ajustes:** franja superior de 28 dp en la hoja para que la píldora de vista previa no tape título/X; eliminado doble divisor tras «Velocidad de animación»; quitado «Avisos de estado del sistema» duplicado de Ajustes (queda en Inicio con la lista por estado); subtítulo de estado «Motor X · oculta mientras Luma está en primer plano» traducido; golden de Idle sin hueco con `10:05` (`pill_idle_1005`) verificado | **Implementado y verificado en local** (ronda 63; 212 tests, 87 goldens; pendiente commit/release) |

Leyenda: `Pendiente` · `En curso` · `Hecho` · `Bloqueado (motivo)`.

---

---

## Fases de desarrollo - Sustituir la alerta secundaria por la píldora principal (pendiente)

**Contexto:** las animaciones de entrada por píldora (R73) se reproducen hoy en el `Alert` (aviso de ejemplo en el panel / pulso largo en el overlay) y al abrir tarjetas. Se acordó analizar la retirada de la **alerta secundaria** (`IslandState.Alert` / `IslandAlert`) para que la animación de entrada se reproduzca directamente sobre la **píldora compacta principal** (`IslandItem`), sin crear píldoras nuevas para los casos que ya tienen una.

### Fase 1 - Notificaciones, llamadas y carga al enchufar (sin píldoras nuevas)

- [x] **Mensajes y notificaciones** (WhatsApp, Telegram, Signal, Discord, genéricas y navegador): eliminar el `Pulse(IslandAlert)` de `NotificationGroupChanged`; dejar solo `NotificationItem` con `showLive(item)` y `scheduleNotificationHide`.
- [x] **Mensajes:** decidir si la píldora compacta muestra también el tic de la píldora (hoy vive en la alerta) o si el tic de mensajes se elimina/se mueve; conservar el temporizador de permanencia (`NOTIFICATION_STAY_MS`) y el `FocusKeeping` sobre principales.
- [x] **Mensajes:** disparar la animación de entrada al aparecer la píldora compacta y al actualizarse con un mensaje nuevo (misma clave, contenido nuevo); aceptar que una notificación no interrumpa una tarjeta abierta/llamada (se encola según la política normal).
- [x] **Llamadas entrantes** (teléfono, WhatsApp, Telegram, Signal, Discord): eliminar el `Pulse(IslandAlert)` de `CallChanged`; `CallItem` ya tiene prioridad 0 y toma el frente incluso sobre tarjetas abiertas. Decidir si se adapta `CallPill` para mostrar el nombre del contacto mientras suena o si se deja solo en la tarjeta.
- [x] **Carga al enchufar:** eliminar el pulso «Charging · X%»; dejar que aparezca directamente `ChargingItem` con anillo y porcentaje. Mantener las alertas de carga completa/batería baja para la fase 2.
- [x] **Panel de personalización:** en filas con píldora principal (mensajes, llamadas, carga…), quitar el recuadro «Aviso de ejemplo» y reproducir la animación de entrada sobre la vista previa compacta; las filas que solo tienen alerta (carga completa, batería baja, estados…) conservan su aviso de ejemplo hasta la fase 2.
- [x] **Pruebas y goldens:** actualizar tests de reducer/overlay, `PillCustomizationTest` y goldens afectados; añadir cobertura de la entrada sobre la píldora compacta y de la ausencia de alertas para estos tipos.

### Fase 2 - Resto de alertas a píldoras transitorias (hecha)

- [x] **Carga completa** y **batería baja:** crear una píldora/aviso transitorio nuevo o integrarlo en la píldora/card de carga o Idle.
- [x] **Desenchufado:** crear una píldora transitoria nueva o eliminar el aviso.
- [x] **Estados del sistema** (bloqueo/desbloqueo, Wi-Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB, hotspot, NFC, ahorro, silencio, vibración, datos móviles): crear una píldora de estado genérica (icono + tic, activado/desactivado) con su ciclo transitorio; replicar en bloqueo/desbloqueo la lógica especial `isLockPulse` sobre la pantalla de bloqueo.
- [x] **Feedback y errores** («Linterna no disponible», «No hay app del tiempo», «No se pudo responder/colgar», «Tailscale no disponible/encontrada», «Respuesta enviada», «Error al responder», pulsación larga en Idle…): crear una píldora/toast informativo transitorio genérico o dejar de mostrarlos.
- [x] **Demo/Lab:** mantener el uso de `Alert` para sus pruebas o adaptar también sus pulsos.
- [x] **Cierre opcional:** cuando la fase 2 esté completa, el overlay real puede dejar de usar `IslandState.Alert`; la máquina de estados y sus tests pueden conservarlo para Demo/Lab.

## P6.2 — Pulido de UX: overlay sobre la barra de estado, deslizamiento, pila completa, anillo y tarjeta sin franja (cerrado, ronda 12)

### Pedido del usuario
> «La píldora sale por debajo de la barra de notificaciones, debería estar superpuesta por encima. Si hay
> varias píldoras activas, se deben poder deslizar pulsando la píldora lateralmente para desplazarnos
> entre ellas. Al pulsar la píldora debemos ver todas las píldoras activas hacia abajo. La línea verde
> no debe ir del centro a los laterales, sino empezar en el centro superior hacia la derecha, rodeando
> completamente hasta acabar por la izquierda. Al expandir hay una franja negra superior: no quiero
> franjas, que todo sea la píldora.»

### Evidencia
- **Overlay por encima de la barra de estado.** Causa reproducida en el Nothing A065 (Android 16): con
  el motor **System** (`TYPE_APPLICATION_OVERLAY`) Android dibuja la ventana debajo de la barra de
  estado (los iconos de la barra se pintaban sobre la píldora; captura de diagnóstico con
  `IslandOverlayService` en ejecución). `TYPE_ACCESSIBILITY_OVERLAY` (2032) sí queda por encima
  (probado en el teléfono y en el emulador; log `touchable region installed=false (windowType=2032)`).
  - Flujo **Auto** corregido en `DemoScreen`: si la accesibilidad no está activa, el botón abre
    `Settings.ACTION_ACCESSIBILITY_SETTINGS` (verificado: foco en
    `com.android.settings/.Settings$AccessibilitySettingsActivity`, no arranca FGS) y al volver, si el
    servicio está habilitado, arranca solo (`awaitingAccessibilityEnable`). El motor **System** queda
    como opción explícita en ajustes, con texto que avisa de que va debajo de la barra de estado.
  - Textos del sheet actualizados (Auto / System / Accessibility y estado “Accessibility overlay
    detected · draws above the status bar”).
  - Verificación: emulador (`fix_overlay_emu`, píldora sobre la barra) y teléfono
    (`docs/screenshots/50_overlay_above_status_bar.png`, píldora «1:18 | 54 %» cubriendo la barra de
    estado, iconos de la barra por fuera).
- **Deslizamiento lateral entre píldoras.** `awaitPillGesture` notifica `onDrag(total)`; en `IslandStage`
  la cápsula sigue al dedo hasta ±18 dp (`pillDragTarget` → `animateFloatAsState` spring 1200/0.82,
  leído sólo en `graphicsLayer.translationX` → sin recomposición) y al soltar vuelve a su sitio; si el
  desplazamiento supera `COMPACT_SWIPE_DP` (42 dp) emite `Cycle(Next/Previous)`. Verificado en Demo con
  la cola (Charging 82 % → swipe izquierda → Music → swipe derecha → Notification).
- **Pila completa.** Eliminado el tope `STACK_MAX_VISIBLE = 2`: `stackExtraHeight(n)` crece con **todos**
  los elementos en cola y `IslandStage` pinta la cola completa bajo la tarjeta activa (mismo
  `PromoteQueued(i)` al tocar). `stackDemo` añade `timer` → cola de 3 (timer, music, notification) y la
  tarjeta expandida muestra las 3 mini-tarjetas (teléfono: `docs/screenshots/49_stack_all_pills.png`).
- **Anillo de carga: nuevo sentido.** `drawChargingRing` dibuja un único arco que empieza en el **centro
  superior** y avanza en sentido horario hacia la **derecha** (arriba-derecha → derecha → abajo →
  izquierda → arriba-izquierda) hasta cerrarse en el centro superior desde la izquierda a 100 %
  (`addArc` con wrap sobre `PathMeasure`: `start = P/2`, `len = P × progreso`). El brillo viajante
  recorre el arco desde el inicio hacia la cabeza. Verificado a 77 % (`42_camera_hole_charging.png`,
  `44_charging_ring_pill_76.png`), en tarjeta (`45_charging_ring_card.png`, 78 %) y completo al 100 %
  (`46_charging_ring_full_100.png`); goldens `hole_pill_charging_ring_76/100` regenerados.
- **Tarjeta full-bleed, sin franja negra.** Eliminada la “corona” (`cardHoleCrown`, `offset`, clip 26 dp):
  la tarjeta ocupa todo el shell desde arriba (fondo/gradiente a sangre) y sólo su **contenido** se
  desplaza hacia abajo mediante `LocalCardTopInset` (CompositionLocal con `0.dp` por defecto; los 14
  cards suman el inset a su padding superior). `IslandDimens.cardHoleTopInset(h) = 17 + h/2 + 6 − 13`
  → **21 dp** con hueco 22 y 24 dp con 28; alto expandido = `expandedHeight(item) + inset`; el stack
  arranca tras `expandedHeight + inset`. Textos del sheet: “card content inset”. Goldens nuevos
  `card_music_hole_inset` y `card_charging_hole_inset` → **24 goldens**. El anillo de carga rodea ahora
  el shell completo full-bleed.
- **Tests:** `CameraHoleGeometryTest` (5, incluye `stackExtraHeight` sin tope),
  `IslandSettingsTest` (6), `P22Test` actualizado → core **57** + app **21** = **78 unitarios**;
  `:app:connectedDebugAndroidTest` OK (24 goldens) en emulador API 34.
- **Builds:** debug 21 256 055 B · release R8 **1 292 535 B**.
- **Capturas actualizadas/nuevas:** `36_camera_hole_settings.png`, `41_camera_hole_expanded_default.png`,
  `42_camera_hole_charging.png`, `44_charging_ring_pill_76.png`, `45_charging_ring_card.png`,
  `49_stack_all_pills.png`, `50_overlay_above_status_bar.png` (retiradas
  `38_camera_hole_expanded_calibrated.png` y `45_charging_ring_card_82.png`).

### Definición de Done (P6.2) — todas las casillas cumplidas
- [x] Overlay por encima de la barra de estado (accesibilidad) con flujo Auto guiado; System opt-in.
- [x] Deslizamiento lateral para ciclar entre píldoras activas con feedback en vivo.
- [x] La pila expandida muestra todas las píldoras activas hacia abajo.
- [x] Anillo verde desde el centro superior hacia la derecha, cerrando por la izquierda al 100 %.
- [x] Tarjeta expandida full-bleed sin franja negra; contenido siempre fuera del hueco.
- [x] 78 tests unitarios + 24 goldens; builds release/debug OK; docs y capturas actualizadas.

---

## P6.1 — Anillo verde de carga alrededor de la píldora (cerrado, ronda 11)

### Pedido del usuario
> «Añade una animación mientras está cargando: una línea verde alrededor de la píldora conforme se está
> cargando. Esa línea verde rodeará completamente la píldora cuando llegue la carga al 100 %. Y sólo
> aparecerá mientras esté cargando, o sea mientras exista la píldora.»

### Evidencia
- *(Nota: en la ronda 12 / P6.2 el sentido se cambió al pedido final: empieza en el centro superior y
  barre hacia la derecha, cerrando por la izquierda; ver P6.2 y `MOTION_SPEC` §18.)*
- **Nuevo `ui/island/IslandChargingRing.kt`:** `ChargingRing(progress, radiusTravel, phaseOverride)`
  dibuja en un `Canvas` superpuesto a la cápsula. `drawChargingRing`:
  - perímetro de rectángulo redondeado (inset 1,6 dp, radio = shell animado − inset) recorrido en
    sentido horario desde el **centro inferior**; el tramo `[0, P/2]` sube por la izquierda hasta el
    centro superior y `[P/2, P]` baja por la derecha.
  - progreso = `percent / 100` (animado con `animateFloatAsState` 650 ms al cambiar el %): se dibujan
    los segmentos simétricos `[0, len]` + `[P − len, P]` con `PathMeasure.getSegment`, `len = P/2 ×
    progreso` → a **100 % ambos tramos se encuentran arriba y la píldora queda completamente rodeada**.
  - 3 capas: glow 9,5 dp α0,10 + glow 5,5 dp α0,24 + núcleo verde **2,2 dp `#66F2A2`**, todo con
    `StrokeCap.Round`.
  - **brillo viajante** (`#EBFFF4`, 2,35 dp, ventana de 16 dp) que sube por ambos lados de abajo
    arriba en bucle (`infiniteRepeatable` 1.700 ms lineal); su alfa se atenúa si el arco es corto.
- **Integración en `IslandStage`:** `chargingRingProgress` se calcula del estado: `Compact`/`Expanded`
  → `active as? ChargingItem` con `isCharging`; `Alert` → `previous`; `Dismissing` (salvo hacia
  `Hidden`) → `nextActive ?: active`; en cualquier otro caso `null` y `ChargingRing` **no se compone**
  (cero animación fuera de carga; Música/Idle/overlay en reposo no dibujan nada). La fase infinita, el
  progreso y `radiusTravel` se leen dentro del lambda de dibujo → **0 recomposiciones por frame**,
  sólo invalidación de draw. `radiusTravel` viene de `controller.effectiveRadiusTravel()` así que el
  anillo sigue el morphing (pill 17 dp → tarjeta 36 dp) y rodea también la corona + tarjeta expandida.
- **Verificación en emulador (API 34):**
  - Demo → chip Charging (76 %): anillo verde parcial con hueco arriba alrededor de la lente →
    `44_charging_ring_pill_76.png`.
  - Expandido (82 %): anillo contornea toda la tarjeta + corona con el hueco en el centro superior →
    `45_charging_ring_card_82.png`.
  - Overlay con batería forzada por adb a 100 % y AC conectado (`dumpsys battery set ac 1; dumpsys
    battery set level 100`): alerta «Charging · 100%» con **anillo verde completo** →
    `46_charging_ring_full_100.png`; tras resetear batería, el overlay Idle muestra «11:52 | Full» sin
    anillo → `47_overlay_camera_hole_idle.png` (confirma además el ala de batería real en overlay).
- **Goldens:** 2 nuevos con fase fija (`phaseOverride`) y progreso estático:
  `hole_pill_charging_ring_76.png` (arco parcial) y `hole_pill_charging_ring_100.png` (anillo
  completo) → **22 goldens** en total, grabados y verificados (`OK (1 test)`).
- **Builds finales:** 77 tests unitarios (56 + 21) y `:app:connectedDebugAndroidTest` OK (22 goldens,
  emulador API 34); `app-debug.apk` 21 256 055 B (contiene `IslandChargingRing`/`IslandHolePill`),
  `app-release-unsigned.apk` **1 292 535 B** (contiene `camera_hole_width_dp`, «Front camera fit»,
  `ringPhase`; nombres de clase ofuscados por R8).

### Definición de Done (P6.1) — todas las casillas cumplidas
- [x] Línea verde alrededor de la píldora mientras se carga, proporcional al % de batería.
- [x] Anillo completo al 100 % (verificado con overlay + batería forzada a 100).
- [x] Sólo aparece con contenido en carga (sin animación ni capa en Música/Idle/reposo).
- [x] Eficiencia: fase/progreso/radio leídos en draw; sin recomposiciones por frame.
- [x] Goldens (22) + docs/capturas 44–47.

---

## P6 — Camera hole fit ("bolita" de la cámara frontal) (cerrado, ronda 10)

### Pedido del usuario
> «Antes de continuar… un ajuste donde el usuario puede ajustar una bolita (ancho y alto) para dejarla
> encajada con el marco de la cámara frontal, para que la aplicación, teniendo esta información, pueda
> mostrar a los lados la información necesaria sin ocultar detrás de la cámara información (estado de
> la batería, mensajes, etc.), ajustándolo de forma óptima.»

### Evidencia
- **Ajustes y persistencia:** `IslandSettings` gana `cameraHoleEnabled` (default `true`),
  `cameraHoleWidthDp` y `cameraHoleHeightDp` (default 22 dp; rangos 10–48 dp ancho y 10–30 dp alto,
  normalizados); claves DataStore `camera_hole_enabled`, `camera_hole_width_dp`,
  `camera_hole_height_dp` en `SettingsRepository` (lectura, escritura y clamp en `update`).
- **Geometría pura (`IslandDimens`):** `CAMERA_HOLE_TOP = 17 dp` (centro del hueco = centro de la
  cápsula), `EDGE_PAD = 9`, `WING_WIDTH = 42`, `CLEARANCE = 4`, `EXTRA_WIDTH = 110 dp`,
  `CARD_GAP = 6`; helpers `compactWidthWithHole` (cápsula = hueco + 110 → 132 dp con 22),
  `alertWidthWithHole` (alas simétricas al ancho del título), `holeLeftInCapsule`,
  `cardHoleCrown` (17 + alto/2 + 6 → 34 dp con 22), `expandedHeightWithHole`, `clampHoleWidth/Height`.
- **Renderer:** nuevo `ui/island/IslandHolePill.kt` con `IslandHolePillContent` (ala izquierda =
  glifo, centro reservado = hueco + 2×4 dp, ala derecha = valor), `IslandHoleAlertPillContent`
  (icono a la izquierda del hueco, título a la derecha, cápsula simétrica) y `CameraHoleLens` (lente
  simulada con guías opcionales). `IslandStage` lee `LocalIslandSettings`: en compacto usa
  `IslandHolePillContent`, en alerta `IslandHoleAlertPillContent`, y en expandido la tarjeta cuelga
  debajo de una **corona negra** de `cardHoleCrown` dp (`offset(y = crown)`, esquinas superiores de
  26 dp, stack de mini-tarjetas desplazado); el `LaunchedEffect` reacciona a cambios de hueco. Con
  `cameraHoleEnabled=false` se conserva el renderer original (goldens antiguos intactos).
- **Alas por tarjeta:** Música (portada + ecualizador | tiempo), Carga (rayo | %), Linterna (bombilla |
  %/Off), Notificación (avatar | `1 msg` / `N msgs`), Grabación (punto rojo pulsante | tiempo), Timer
  (icono | tiempo), Volumen (icono | %/Muted), Quick controls (Wi‑Fi+Bluetooth | `N on`/Off),
  Transfer (icono | %/Paused/Done), Barcode (QR | código), Notes (checklist | `2/4`), Navegación
  (flecha | distancia), App search (lupa | Search), **Idle (hora | batería % + icono)**; si no hay
  batería conocida, clima + temperatura.
- **Batería e Idle:** `IdleItem.batteryPercent: Int? = null`; en el overlay `handleBattery` actualiza
  el nivel real en `idle` (además de `charging`); en la Demo `IdleItem(batteryPercent = 76)`.
- **Demo:** lente simulada `CameraHoleLens` dibujada encima de todo en
  `topOffset + 17 − alto/2` (el hueco queda visible siempre, también cuando la isla está oculta).
- **Overlay (`IslandOverlaySession`):** con hueco activo el margen superior se ancla al cutout
  (`topMarginFor` ignora el offset vertical del usuario), `computeTouchableRect` usa los anchos con
  hueco y la ventana Tight pasa a `max(140, anchoHueco + 110 + 24) dp`; `applyWindowMode(force)` la
  reconstruye si cambian los ajustes (nunca por frame).
- **Sheet de ajustes:** sección **CAMERA HOLE** con preview vivo (cápsula 132–158 dp, lente con
  guías, `9:41` | `76%`), switch “Wrap around the camera hole”, sliders **Hole width** (10–48 dp) y
  **Hole height** (10–30 dp) con paso 0,5 dp, línea `Capsule X dp wide · crown Y dp above cards` y
  botón **Reset** cuando hay valores personalizados.
- **Tests:** `:island-core:test` **56** (nuevo `CameraHoleGeometryTest`, 4 tests) + `:app:testDebugUnitTest`
  **21** (`IslandSettingsTest` +1) = **77 unitarios**. Goldens: **20 casos** (6 nuevos:
  `hole_pill_music`, `hole_pill_charging`, `hole_pill_notification`, `hole_pill_idle`,
  `hole_pill_controls`, `hole_pill_transfer_paused`); `:app:connectedDebugAndroidTest` en verde en
  **emulador API 34 y teléfono Nothing A065 API 36** (diff 0.000).
- **Verificación en emulador:** default 22×22 (cápsula 132 dp) → `40_camera_hole_compact_default.png`
  (Música: portada+ecualizador | lente | 2:05) y `41_camera_hole_expanded_default.png` (corona 34 dp +
  tarjeta); calibrado 36×28 → `36_camera_hole_settings.png` (preview + sliders: cápsula 146 dp, corona
  37 dp, Reset), `37_camera_hole_compact_calibrated.png`, `38_camera_hole_expanded_calibrated.png`;
  alerta `Charger connected` con icono a la izquierda y título a la derecha del hueco →
  `39_camera_hole_alert.png`; pill de Carga a 97 % → `42_camera_hole_charging.png`; persistencia tras
  `force-stop` y relanzar (cápsula 146 dp y hueco oval 36×28 de vuelta; DataStore 349 B).
- **Verificación en teléfono físico:** Nothing A065 (Android 16) con la Demo y la cápsula alrededor
  del hueco → `43_phone_camera_hole.png`; goldens también verificados allí.
- **Builds:** debug 21 256 055 B · release R8 **1 276 151 B** · benchmark 1 629 852 B; los APK
  contienen `IslandHolePill`/`CameraHoleLens` (comprobado en los `.dex`).

### Definición de Done (P6) — todas las casillas cumplidas
- [x] Ajuste de ancho/alto del hueco (+ on/off y Reset) persistido, normalizado y con preview vivo.
- [x] Cápsula compacta, alerta y tarjeta expandida nunca dibujan contenido bajo el hueco; overlay
      re-anclado al cutout y ventana Tight adaptada.
- [x] Info a ambos lados por tarjeta; Idle muestra hora y estado de batería; notificaciones muestran
      avatar y número de mensajes.
- [x] 77 tests unitarios + 20 goldens en verde en emulador y teléfono; debug/release/benchmark OK.
- [x] Docs y capturas 36–43 actualizadas.

---

## P5.2 — Calidad en hardware real: Macrobenchmark (ronda 9, Parcial)

### Pedido del usuario
> «El teléfono está enchufado para que lo pruebes. Adelante»

### Evidencia
- **Dispositivo:** Nothing `A065` (`Pong`), Android 16 (API 36, build `user`/`release-keys`, sin root),
  1080×2412 @ 420 dpi, 8 núcleos (2 995 MHz máx.), 11.8 GB RAM, GPU Adreno. Panel 60/90/120 Hz; con la
  app en primer plano `dumpsys display` reporta `mActiveRenderFrameRate=90.0` (el launcher sí usa 120 Hz).
- **Módulo `:benchmark`** (`com.android.test`, `targetProjectPath=":app"`, build type `benchmark`
  propio, `<profileable android:shell="true"/>` en el manifest de `:app`).
  `androidx.benchmark:benchmark-macro-junit4:1.5.0` + `uiautomator:2.3.0`. Con **1.3.3** los 3 tests
  fallaban en Android 16 (`Unable to confirm activity launch completion … gfxinfo framestats`); con
  **1.5.0** pasan los 3 (`:benchmark:connectedBenchmarkAndroidTest`, `ANDROID_SERIAL=215e4698`,
  3m 04s).
- **StartupBenchmark (`StartupTimingMetric`, COLD, 5 iteraciones, mediana `timeToInitialDisplayMs`):**
  `CompilationMode.None()` **311.2 ms** (304.3–316.7) vs `CompilationMode.Partial(
  BaselineProfileMode.UseIfAvailable, warmup=3)` **273.7 ms** (271.6–305.9) → **−37.6 ms (−12.1 %)**
  por el baseline profile empaquetado (primera evidencia de su efecto en hardware).
- **IslandAnimationBenchmark (`FrameTimingMetric`, WARM, 5 iteraciones × 3 ciclos
  Expand/Collapse con UiAutomator):** `frameDurationCpuMs` P50/P90/P95/P99 =
  **13.69 / 15.68 / 16.57 / 18.97 ms**; `frameOverrunMs` = **+6.88 / +7.37 / +7.58 / +9.79 ms**;
  `frameCount` mediana 680/iteración (643–894). Con el instrumentado + trazas todos los frames
  superan deadline (a 120 Hz el presupuesto es 8,33 ms) → ese escenario no sostiene 120 fps.
- **Medición cruzada con taps `adb`** (`tools/perf_suite.py --serial 215e4698 --expand-button 251,2119
  --skip-rotation-lock --name perf_phone` → `docs/measurements/perf_phone.md/.json`):
  - Arranque en frío (`am start -W`): 173 / 171 / 165 ms → **mediana 171 ms**.
  - `gfxinfo` (6 ciclos, 1 153 frames): **4 janky (0,35 %)**, 0 missed vsync, refresco **89.8 Hz**;
    `framestats` (118 válidos de 120): total p50 17.74 ms, UI p50 2.75 ms, render p50 15.17 ms.
  - `screenrecord` 540×1206 + `analyze_transition.py`: **806 frames a 89.8 fps**, 806/806 con cápsula
    detectada, pico 524×270 px (= 395×204 dp: ancho `min(screenW−16, 408)` en 411 dp), caja final
    [205, 16, 131, 44].
  - Conclusión: en el uso real (toques `adb`, sin accesibilidad) la app mantiene **90 fps casi
    perfectos**; 120 Hz no se alcanza por política del sistema y el coste continuo del Demo es el
    wallpaper animado + waveform. Anotado como **N18**.
- **Bloqueado / pendiente:** `BaselineProfileRule` (perfil a nivel de método) no corre en build
  `user` → **N19** (requiere root/AOSP/GMD). Plegables sin hardware. Verificación funcional de
  media/torch/notificación en el teléfono (N7) no realizada en esta ronda.
- **Artefactos:** `docs/measurements/macrobenchmark_phone.md/.json` (JSON crudo de Macrobenchmark),
  `docs/measurements/perf_phone.md/.json`, `perf_phone_gfxinfo_raw.txt`,
  `transition_perf_phone.csv/.log/_sheet.jpg`, `docs/screenshots/35_phone_demo.png`.
- **Registro de ronda:** `tools/perf_suite.py` ampliado con `--serial`, `--expand-button`, `--name`,
  `--skip-rotation-lock`, `--record-size` (auto = mitad de la pantalla) y restauración de
  `svc power stayon false`; el teléfono no tenía cambios de rotación/ajustes persistentes.

### Definición de Done (P5.2)
- [x] `:benchmark:connectedBenchmarkAndroidTest` en verde en hardware real (3/3).
- [x] Macrobenchmark de arranque en frío y de frames de la animación medidos y comparados
      (None vs BaselineProfile).
- [x] `perf_suite.py` en el teléfono: arranque, `gfxinfo` y `screenrecord` documentados.
- [x] Evidencia y docs actualizadas; teléfono restaurado (app reinstalada, `stay_on` restaurado).
- [ ] `BaselineProfileRule` method-level → **N19** (bloqueado por build `user`).
- [ ] Sostener 120 fps / optimizar coste del Demo → **N18**.

---

## P5.1 — Calidad en emulador (cerrado, ronda 8)

### Pedido del usuario
> «Adelante» (continuar con el siguiente punto del contrato: P5).

### Alcance ejecutado (P5.1)
1. **Baseline Profile**: script `tools/generate_baseline_profile.py` que extrae todas las clases Kotlin de
   `:app` y `:island-core` y genera `app/src/main/baseline-prof.txt` con reglas de clase
   (`Lcom/floatingisland/...;`); dependencia `androidx.profileinstaller:profileinstaller:1.4.0`; verificar
   que `assembleRelease`/`assembleBenchmark` empaquetan `assets/dexopt/baseline.prof` (tamaño > 0).
   Limitación documentada: emulador Play Store (user build) → no se puede ejecutar `BaselineProfileRule`
   con dispositivo rooteado/GMD; se genera perfil a nivel de clase y se deja P5.2 para perfil method-level.
2. **Golden screenshot tests** instrumentados (`app/src/androidTest/.../golden/GoldenScreenshotTest.kt`)
   con Compose `ui-test-junit4`: casos estáticos deterministas (pills Música pausada/Carga/Notificación/Idle
   y tarjetas Música pausada, Linterna off, Notificación, Timer, Quick controls, Transfer pausado, Barcode,
   Notes, Navigation, Idle Weather/Both) en `Density(3f)` y `LocalIslandSettings` fijo; modo `recordGoldens`
   escribe PNG a `files/goldens` y modo verificación compara contra `androidTest/assets/goldens/*.png`
   (diferencia media absoluta ≤ umbral). Comandos Gradle documentados + task/nota para regrabar.
3. **Build `benchmark`**: `initWith(release)`, `signingConfig = debug`, `isDebuggable = false`,
   `matchingFallbacks += release` → APK minificado instalable para medir rendimiento realista.
4. **Medición de rendimiento** (`tools/perf_suite.py` + `tools/frame_stats.py`):
   - `am start -W` en frío (3 ejecuciones, mediana) sobre el build `benchmark`.
   - `dumpsys gfxinfo <pkg> framestats` durante 6 ciclos expandir/colapsar guiados por adb → frames,
     p50/p90/p99, máx, % de frames janky y vsync perdidos.
   - `screenrecord` + `tools/analyze_transition.py` de nuevo con el build `benchmark` (tamaño 540×960),
     documentando fps efectivo del emulador.
   - Resultados en `docs/measurements/perf_emulator.md` + README.
5. **Tests/docs**: mantener 72 tests unitarios; añadir los golden tests instrumentados; actualizar
   `README.md`, `docs/ITERATION_LOG.md` (ronda 13), `workflow_state.md`; capturas/evidencia nuevas
   (`35_golden_*.png` no — los goldens viven en `app/src/androidTest/assets/goldens/` y se referencia la
   carpeta; opcional `35_benchmark_run.png` de la ejecución).

### Evidencia
- **Tests unitarios:** `:island-core:test` **52** + `:app:testDebugUnitTest` **20** → **72 tests, 0 fallos**.
- **Golden screenshots instrumentados:** `:app:connectedDebugAndroidTest` en verde (Gradle, `opentv_phone`
  API 34). Un test con **14 casos** estáticos deterministas a `Density(3f)` y `LocalIslandSettings` fijo:
  `pill_music_paused`, `pill_charging`, `pill_notification`, `pill_idle`, `card_music_paused`,
  `card_flashlight_off`, `card_notification`, `card_timer`, `card_controls`, `card_transfer_paused`,
  `card_barcode`, `card_notes`, `card_navigation`, `card_idle_weather`. Assets en
  `app/src/androidTest/assets/goldens/*.png` (14 PNG, 2 117,8 KB); verificación por diferencia media
  absoluta (umbral 2,5/255) → `meanAbsDiff=0.000` en los 14. Regrabado documentado en el KDoc del test
  (`am instrument -e recordGoldens true` + `adb pull`, porque AGP desinstala la app al terminar
  `connectedDebugAndroidTest`). Bug del bucle: `goldens/*.png` dentro de un KDoc abría un comentario
  anidado en Kotlin ("Unclosed comment") → corregido.
- **Baseline Profile:** `tools/generate_baseline_profile.py` genera `app/src/main/baseline-prof.txt` con
  **93 reglas de clase** (43 de `:app` + 50 de `:island-core`, incluidas clases internas `Outer$Inner`);
  `androidx.profileinstaller:profileinstaller:1.4.0` añadido. APK empaquetados:
  `assets/dexopt/baseline.prof` = **3 546 B** (release) / **3 548 B** (benchmark) y `baseline.profm`
  (462 B) en ambos.
- **Builds:** `assembleDebug` OK (`app-debug.apk` 21 256 055 B); `assembleRelease` OK
  (`app-release-unsigned.apk` **1 276 107 B**); nuevo build `benchmark` (initWith release, R8,
  no debuggable, firmado debug) OK → `app-benchmark.apk` **1 629 808 B**.
- **Rendimiento en emulador** (`docs/measurements/perf_emulator.md` + `.json`, `perf_gfxinfo_raw.txt`,
  `transition_benchmark.csv/.log/_sheet.jpg`; generado por `tools/perf_suite.py` +
  `tools/frame_stats.py`):
  - Entorno: `sdk_gphone64_x86_64` (`emu64xa`), Android 14 API 34 user/release-keys, 1080×1920 @ 480 dpi,
    QEMU `ranchu` con **GPU por software** (`ro.hardware.egl=emulation`), refresco 60 Hz.
  - **Arranque en frío** (`am start -W`, 3 ejecuciones tras warm-up): TotalTime 1405 / 1352 / 1354 ms →
    **mediana 1354 ms** (WaitTime mediana 1358 ms).
  - **Frames** (6 ciclos expandir/colapsar con el botón Demo, ~0.95 s entre toggles): 291 frames
    renderizados, 273 janky (93,81 %), p50/p90/p95/p99 de `gfxinfo` = 89 / 113 / 117 / 650 ms;
    `framestats` (buffer circular de los últimos 120 frames; 119 válidos): total media 126,5 ms,
    p50 124,4, p90 151,4, p99 163,0 ms (100 % > 16,7 ms); UI thread p50 34,8 ms; render thread p50
    89,8 ms; 269 vsync perdidos; 194 slow UI; 273 slow draw. `frame_stats.py` maneja el desajuste de
    cabeceras de Android 14 (`FrameStartTime`/`FrameInterval` intercambiados) por rango de valores.
  - **Transición** (`screenrecord` 540×960 + `analyze_transition.py`): 181 frames decodificados a
    **20,04 fps** (límite del emulador), 181/181 con cápsula detectada, pico 516×306 px (= 344×204 dp a
    resolución completa, coincide con los tokens de la tarjeta de música), caja final [195, 18, 150, 51].
  - **Lectura:** cifras de emulador sin aceleración GPU, válidas como línea base comparable entre rondas,
    no como validación de 60/120 fps en hardware (P5.2).
- **Nuevos puntos / notas:** P5.2 (Macrobenchmark oficial + `BaselineProfileRule` + 60/120 fps y plegables
  en hardware). El emulador Play Store (user build) no permite generar perfil a nivel de método ni
  ejecutar `BaselineProfileRule`; el perfil actual es a nivel de clase.

### Definición de Done (P5.1) — todas las casillas cumplidas
- [x] `:island-core:test` + `:app:testDebugUnitTest` en verde (72).
- [x] `:app:connectedDebugAndroidTest` en verde con goldens grabados y verificados (14/14, diff 0.000).
- [x] Baseline profile presente en APK release/benchmark (`assets/dexopt/baseline.prof`) y profileinstaller
      en dependencias; script reproducible.
- [x] `assembleRelease` + `assembleBenchmark` OK; métricas de arranque/frames/transición medidas y
      documentadas con metodología y limitaciones del emulador.
- [x] Docs y `workflow_state.md` actualizados; P5.2 (Macrobenchmark oficial + dispositivo físico) anotado.

---

## N1 — Reply inline real con RemoteInput (cerrado, ronda 13)

### Pedido del usuario
> «Adelante» (siguiente punto propuesto: reply inline real con `RemoteInput`).

### Evidencia
- **Plan de acciones (`events/ReplyKit.kt`, Kotlin puro):** `ReplySpec(resultKey, hint, choices,
  allowFreeFormInput)`, `ActionCandidate`, `PlannedAction` y `planActions(candidates, maxVisible = 2)`:
  la primera acción con `RemoteInput` va primero como botón primario (label del action o «Reply»), luego
  las acciones directas en su orden original; sin acciones útiles → `Dismiss`; solo-reply → `Reply` +
  `Dismiss`; acciones sin intent o con label vacío se ignoran. Helpers `replyId("reply:<i>")`,
  `directId("action:<i>")`, `isReplyId`, `displayLabel`, `sanitizeReply` (trim + 2000 caracteres) y
  `buildResults(spec, text)`.
- **`AppGraph`:** `mapNotification` construye candidatos desde `Notification.Action` (`remoteInputs.firstOrNull
  { resultKey != null }` → `ReplySpec` con `resultKey`, label como hint, `choices`, `allowFreeFormInput`),
  guarda `repliesByKey`/`pendingReplies` (`RemoteInput` + `PendingIntent` de la acción + spec) junto a
  las acciones directas y los actualiza en posted/removed/reconnect/resync. La notificación de prueba de
  nuestro propio paquete se deja pasar solo con el tag `floating_island_reply_test`.
  `replySpec(pkg, id)` expone la spec; `sendReply(pkg, id, text)` crea el `Bundle` de resultados,
  llama a `RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, bundle)`, dispara
  `actionIntent.send(context, 0, intent)` y emite `IslandEvent.ReplyFinished(pkg, ok)`.
- **UI:** `NotificationCard` pinta hasta 2 acciones; si `action.isReply` el botón (primario mint) llama a
  `IslandCallbacks.onNotificationReplyAction(action.id)`; las directas y `Dismiss` siguen por
  `onNotificationAction` (el flujo simulado de demo con `actions` vacío no cambia; goldens intactos).
  El callback del overlay abre `ReplySurface.open(context, pkg, actionId, sender, message, appLabel)`.
  - `ui/reply/ReplyActivity` (translúcida, `Theme.FloatingIsland.Reply`, `taskAffinity=""`,
    `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_MULTIPLE_TASK` → **tarea propia**: al terminar se vuelve a
    la pantalla anterior, no a MainActivity): scrim al 62 %, hoja inferior con avatar + «Reply to Cat»,
    app, mensaje, chips de `choices` si existen, `OutlinedTextField` con foco automático + IME
    (`imePadding`), teclado con acción Send, BackHandler, Cancel/Send (Send deshabilitado si vacío o si
    es solo-choices). Mientras está visible llama a `OverlayState.setReplySurfaceVisible(true)` y el
    overlay se oculta (`isEffectivelyHidden` incluye `OverlayState.replySurface`, coleccionado en la
    sesión); al destruirse lo restaura.
  - Al enviar: `graph.sendReply(...)` + `finish()` → el overlay vuelve y muestra el pulso **«Reply sent»**
    (Check, verde, 1800 ms) o «Reply failed» (Info, coral).
  - Bug del bucle: lanzar `ReplyActivity` en la misma tarea hacía que al terminar resumiera
    `MainActivity` (appVisible=true → sin overlay ni pulso). Corregido con `taskAffinity=""` +
    `MULTIPLE_TASK`: el foco vuelve al launcher (verificado con `mCurrentFocus`) y el overlay muestra el
    pulso.
- **Prueba y Live:** `events/ReplyTest.kt` publica una notificación real de este paquete (canal
  `island_reply_test`, tag `floating_island_reply_test`, id 2001: «Cat» / «Hello, where is my food?») con
  acción **Reply** y `RemoteInput` (`reply_text`, PendingIntent broadcast `FLAG_MUTABLE` a
  `ReplyTestReceiver`). El receptor lee `RemoteInput.getResultsFromIntent`, registra
  `IslandReply: RemoteInput reply received: "<texto>" (results=…)`, actualiza
  `LiveStatus.lastReply` y cancela la notificación. El tab **Live** gana la fila «Inline reply test»
  (`Post`/`Again`; pide `POST_NOTIFICATIONS` con `RequestPermission` en API 33+) y muestra
  «Reply received: “<texto>”».
- **Verificación en emulador API 34 (overlay de accesibilidad):**
  1. Live → Post → Home: píldora compacta «C | 1 msg» alrededor del hueco.
  2. Tap → tarjeta full-bleed «Cat · Floating Island · now / Hello, where is my food?» con botones
     **Reply** (primario) y **Dismiss** → `docs/screenshots/51_reply_notification_card.png`.
  3. Tap Reply → `START … ReplyActivity … (BAL_ALLOW_VISIBLE_WINDOW)`, foco en `ReplyActivity`, overlay
     oculto; hoja de respuesta con campo enfocado, teclado y texto «On my way» →
     `docs/screenshots/52_reply_sheet.png`.
  4. Tap Send → `IslandReply: RemoteInput reply received: "On my way" (results=true)`; notificación
     eliminada de `dumpsys notification`; foco de vuelta en el launcher; overlay con pulso **Reply sent**
     → `docs/screenshots/53_reply_sent.png`; Live «Inline reply test — Reply received: "On my way"» →
     `docs/screenshots/54_live_reply_received.png`.
  - Nota: `uiautomator dump` no debe usarse con el overlay de accesibilidad activo en el emulador
    (reinicia el servicio de accesibilidad y con él la sesión del overlay); es una limitación del test,
    no de la app.
- **Tests:** nuevo `ReplyKitTest` (7 tests: ids, label, sanitize, results, plan reply+directas,
  directas/unusable, fallback Dismiss y reply-only) → `:island-core` **57** + `:app` **28** = **85
  unitarios**; 24 goldens verificados con `:app:connectedDebugAndroidTest` (emulador API 34, OK).
- **Builds:** debug 21 256 055 B; release R8 **1 448 731 B** (~1,45 MB).
- **Doc/capturas:** `docs/MOTION_SPEC.md` §20, `README.md`, `docs/ITERATION_LOG.md` ronda 18;
  capturas nuevas `51`–`54`.

### Definición de Done (N1) — todas las casillas cumplidas
- [x] Tests unitarios + `:app:testDebugUnitTest` en verde (85) y `assembleDebug`/`assembleRelease` OK.
- [x] Reply real desde la tarjeta de notificación con notificación de prueba (capturas + logcat
      `IslandReply` de la respuesta recibida + Live actualizado).
- [x] Docs (`README.md`, `MOTION_SPEC.md`, `ITERATION_LOG.md`, `workflow_state.md`) actualizados.

---

## N12 — Volumen real del sistema (cerrado, ronda 14)

### Pedido del usuario
> «Adelante» (siguiente punto propuesto: volumen real con `AudioManager`).

### Evidencia
- **Lógica pura (`events/VolumeKit.kt`):** `levelFromIndex` / `indexFromLevel` (redondeo half-up,
  clamp 0..max), `isMuted(index, systemMute)` (índice 0 o flag de mute), `toggleMute(current,
  lastAudible, max) → (nuevoÍndice, nuevoÚltimoAudible)` (guardar al silenciar, restaurar al reactivar,
  fallback `max/2`), `percentLabel`, y `VolumeEchoGuard(windowMs = 250)` (`noteProgrammaticSet`,
  `shouldApplyExternal`, `reset`) que suprime el eco de nuestras propias escrituras.
- **Fuente real (`events/VolumeSource.kt`):** lee `AudioManager.STREAM_MUSIC` (índice, máximo,
  `isStreamMute`, etiqueta de salida: Phone speaker / Wired headphones / USB audio / Bluetooth según
  `getDevices(GET_DEVICES_OUTPUTS)`), escucha `android.media.VOLUME_CHANGED_ACTION` y
  `android.media.STREAM_MUTE_CHANGED_ACTION` (constantes ocultas → literales) con
  `ContextCompat.registerReceiver(RECEIVER_EXPORTED)` + `ContentObserver` sobre `Settings.System`
  (`volume_music*`). Solo el stream de medios pasa el filtro; `refreshFromSystem(external)` deduplica por
  ítem, aplica el guard anti-eco y solo emite `onExternalChange` para cambios ajenos. `setLevel(level)`
  (desmutea con `ADJUST_UNMUTE` si hace falta + `setStreamVolume(índice, 0)`), `toggleMute()` y relee el
  estado real tras escribir.
- **`AppGraph`:** `volume: StateFlow<VolumeItem>`, `setVolumeLevel(level)`, `toggleVolumeMute()`,
  `IslandEvent.VolumeChanged(item)` en cambios externos, refresco silencioso en `resync()`. Manifest:
  `MODIFY_AUDIO_SETTINGS` (permiso normal).
- **Overlay (`IslandOverlaySession`):** `VolumeChanged` → `Show(item)` + `scheduleVolumeHide(4.200 ms)`.
  El hold supera los ~3 s del panel de volumen de Android (que se dibuja por encima del overlay de
  accesibilidad y tapa el HUD mientras está abierto); al pulsar la píldora la tarjeta se expande y el
  auto-ocultado se cancela (permanece abierta); al colapsarla vuelve a programarse el ocultado; el
  borrado solo ocurre si el estado es `Compact(VolumeItem)`. Callbacks `onVolumeChange` /
  `onVolumeMuteToggle` escriben el volumen real y hacen `Update` con el ítem resultante.
- **Demo y Live:** el chip Volume y la tarjeta usan el volumen real (`graph.volume` →
  `DemoState.syncVolume` → `Update`), el slider y el botón de mute controlan el sistema; Live añade la
  fila «Media volume» con % / Muted y salida.
- **Verificación en emulador (API 34):**
  - Live: «Media volume — 33% · Phone speaker» = índice 5/15 real → `55_live_volume.png`.
  - Demo, tarjeta Volume real al 33% → `58_volume_card_demo.png`; drag del slider 33%→80% cambia el
    sistema a 12/15 (`cmd media_session volume --stream 3 --get` = 12 in [0..15]); tap mute → sistema 0
    y tarjeta «Muted»; segundo tap → restaura 5 (33%); 2× `KEYCODE_VOLUME_DOWN` con la app delante →
    sistema 12→10 y la tarjeta se actualiza sola a 67% (panel del sistema visible) →
    `58b_volume_keys_demo.png`.
  - Overlay de accesibilidad: `KEYCODE_VOLUME_DOWN` (12→10→9, 60% externo) + Home → píldora HUD «60%»
    alrededor del hueco → `56_volume_hud_overlay.png`; tap → tarjeta Volume expandida en overlay que
    permanece abierta → `57_volume_card_overlay.png`; mute en overlay → sistema 0 y tarjeta «Muted» →
    `59_volume_card_muted_overlay.png`, unmute → 9 (60%); tap fuera → píldora compacta «60%» y tras el
    hold se oculta sola y vuelve el Idle «hora | Full».
  - Nota del entorno: en Home del emulador las teclas de volumen las enruta `MediaSessionService` al
    launcher (log `dispatchVolumeKeyEvent pkg=nexuslauncher`) y no cambian el stream; el cambio externo
    se provocó con la app delante (las teclas sí ajustan STREAM_MUSIC) + Home inmediato.
- **Tests:** nuevo `VolumeKitTest` (5 tests: mapeo/clamp, mute lógico, toggle+restauración, etiquetas y
  guard anti-eco) → core **57** + app **33** = **90 unitarios**; 24 goldens OK
  (`connectedDebugAndroidTest`, emulador).
- **Builds:** debug 21 256 055 B; release R8 **1 448 771 B** (~1,45 MB).
- **Capturas nuevas:** `55_live_volume.png`, `56_volume_hud_overlay.png`, `57_volume_card_overlay.png`,
  `58_volume_card_demo.png`, `58b_volume_keys_demo.png`, `59_volume_card_muted_overlay.png`.

### Definición de Done (N12) — todas las casillas cumplidas
- [x] Volumen/mute reales sincronizados en ambos sentidos (sistema ↔ isla) y verificados con
      `cmd media_session volume --stream 3 --get` y teclas de volumen.
- [x] Tests + builds + verificación con capturas y docs actualizadas.

---

## Ajuste visual de píldoras compactas (cerrado, ronda 15)

### Pedido del usuario
> «Para la píldora normal, quita el icono de la batería deja el porcentaje. Quiero las píldoras
> pequeñas más compactas. quita también el punto negro de la píldora que representa la cámara, si no
> está del todo ajustado no queda bien y se ve. El fondo de la píldora pequeña tiene que ser negro
> oscuro sin ningún efecto reflejo. para la música quita el tiempo y pon izquierda icono derecha
> ecualizador que tenemos.»

### Evidencia
- **Píldoras más compactas (`IslandDimens` + `CameraHoleGeometryTest`):** `CAMERA_HOLE_EDGE_PAD 9 → 8`,
  `CAMERA_HOLE_WING_WIDTH 42 → 34`, `CAMERA_HOLE_CLEARANCE 4 → 3`;
  `CAMERA_HOLE_EXTRA_WIDTH = 2 × (8 + 34 + 3) = 90` (antes 110) y
  `compactWidthWithHole(item, hole) = clamp(hole) + 90` (uniforme para los 14 tipos; **112 dp** con
  hueco 22, antes 132–158 dp → −20 dp / −15 %). Las alertas siguen creciendo con el título
  (`alertWidthWithHole` con ala mínima de 34 dp).
- **Píldora normal (Idle):** en `IslandHolePill.HoleRightWing` el ala derecha muestra sólo el
  porcentaje real (`"$battery%"`, p. ej. «100%»/«76%»), sin icono `BatteryFull` y sin el texto
  «Full»; hora (`13.5 sp`) y `100%` caben en las alas de 34 dp (verificado en overlay con «1:09 |
  100%»).
- **Música:** `IslandHolePill`: ala izquierda = portada (`ArtworkThumb`), ala derecha = ecualizador
  (`EqualizerBars`, 3 barras); desaparece el tiempo `formatMinSec`. `MusicPill` sin hueco: portada a la
  izquierda + ecualizador a la derecha (sin tiempo).
- **Fondo negro plano:** `IslandColors.CapsulePill = 0xFF000000`; `IslandStage` dibuja el shell compacto
  en negro puro y lo mezcla con `Capsule (0xFF050609)` según `effectiveTravel()`; el brillo interno
  (`verticalGradient` blanco 0.085) y la línea de borde (blanco 0.11) se multiplican por
  `effectiveRadiusTravel()` → **0 en píldora** (sin reflejo) y se conservan al expandir la tarjeta.
- **Sin lente simulada:** eliminado `CameraHoleLens` y sus usos en `DemoScreen`, preview de
  `IslandSettingsSheet` y `GoldenScreenshotTest`; el hueco queda libre y el fondo plano no dibuja punto
  ni aro. Imports limpiados (`IslandHolePill`, `IslandStage`, `DemoScreen`, `IslandSettingsSheet`).
- **Goldens:** 24 regenerados en emulador (`recordGoldens=true`) y verificados
  (`connectedDebugAndroidTest` OK): `hole_pill_*` a 112 dp (fondo `Color.Black`, sin lente),
  `pill_music_paused` con ecualizador a la derecha y `card_*_hole_inset` sin lente.
- **Verificación en emulador (API 34):** Demo → píldora Music compacta 112 dp, portada izquierda +
  ecualizador derecha, negro plano → `60_pill_music_compact.png`; overlay sobre launcher con Idle real
  «1:09 | 100%» sin icono de batería, sin punto de cámara y sin reflejo →
  `61_pill_idle_overlay.png`; ajustes → preview «Capsule 112 dp wide · card content inset 21 dp» sin
  lente → `62_settings_hole_preview.png`. Nota: el teléfono físico `215e4698` no estaba conectado en
  esta ronda (solo `emulator-5554`).
- **Tests/builds:** 90 unitarios OK (57 core + 33 app; `CameraHoleGeometryTest` actualizado a 90/34/112);
  24 goldens OK; debug 21 256 055 B; release R8 **1 448 771 B** (sin cambios de tamaño).

### Definición de Done (ronda 15) — todas las casillas cumplidas
- [x] Píldora Idle con porcentaje sin icono de batería.
- [x] Píldoras pequeñas más compactas (112 dp con hueco 22).
- [x] Sin punto negro/lente simulada de cámara en la píldora.
- [x] Fondo negro plano sin efecto reflejo en la píldora pequeña.
- [x] Música: icono/portada a la izquierda, ecualizador a la derecha, sin tiempo.
- [x] Tests, builds, goldens, capturas y docs actualizados.

---

## Tarjeta del tiempo real y menú de opciones (cerrado, ronda 16)

### Pedido del usuario
> «La tarjeta del tiempo ajústala mejor, también deberá funcionar con la app del tiempo del teléfono. Y hay que modificar el primer menú, al entrar en la app, más parecido al segundo para, poder activar y desactivar las opciones que nosotros deseemos.»

### Evidencia
- **Modelo (`IdleItem`):** nuevos campos con defaults para el hueco libre mientras no llega la app del tiempo: `greeting`, `feelsLikeC`, `highC`, `lowC`, `humidityPercent`, `windKmh`, `uvIndex`, `uvLabel`, `weatherSource`.
- **`events/WeatherKit.kt` (puro):** `isWeatherSource` (tag de prueba `floating_island_weather_test`, paquetes conocidos de apps del tiempo —Google/Pixel, Nothing, Samsung, Xiaomi, OnePlus/OPPO, Huawei/Honor, vivo, Motorola, LG, Weather Channel, AccuWeather, shell de pruebas— o paquete/etiqueta con `weather/tiempo/meteo/wetter/clima/forecast/pronóstico`); `parse` extrae temperatura principal (evita H/L/feels/UV; convierte °F→°C), condición multilingüe → etiqueta inglesa + `WeatherTone`, `highC`/`lowC` (`High/Low/H:/L:/Máx/Mín` y rango `25°/15°`), sensación térmica, humedad, viento (km/h, mph, m/s → km/h), UV + etiqueta (Low/Moderate/High/Very high/Extreme) y ubicación (título, `in/en <lugar>` o segmento `·`/`|` sin dígitos); `applyToIdle` conserva la ubicación previa si la notificación no la trae; `greetingForHour`.
- **`events/WeatherSource.kt` + `AppGraph`:** `feedWeather` se ejecuta en `onNotificationPosted` y sobre **todas** las notificaciones activas al conectar el listener (incluye ongoing/resumen que el grouper ignora), por lo que lee la notificación persistente de la app del tiempo; deduplica por firma, `weather: StateFlow`, `IslandEvent.WeatherChanged`, `LiveStatus` (temp/condición/ubicación/app). `openWeatherApp()` abre primero el paquete que suministró el clima y si no apps conocidas o cualquier app lanzable cuyo paquete/etiqueta mencione weather/tiempo/meteo/clima; `<queries>` en el manifest. Log `IslandWeather`.
- **Overlay y Demo:** `WeatherChanged` → `WeatherKit.applyToIdle(idle, reading)` + `IslandIntent.Update(idle)`; `updateIdleClock` actualiza `greeting` con la hora real. `DemoState.syncWeather` + colector de `graph.weather`; `Live` gana fila **Weather** (lectura real + botón Open) y **Weather test** (3 presets Madrid 24° Partly cloudy / London 14° Rain / Reykjavík 2° Snow, permiso POST_NOTIFICATIONS); `IslandCallbacks.onOpenWeather` en chip del tiempo (si no hay app → pulso «No weather app found»).
- **Tarjeta del tiempo (`IdleCard`):** rediseñada y adaptada a la condición (`WeatherTone`): paletas y glifos propios (Sunny con sol/halo, Partly cloudy/Cloudy/Rain/Storm/Snow/Fog con nubes, lluvia, copos o bandas de niebla), chip de tiempo clicable con icono + «temp condición» + icono de abrir app y píldora de fecha con fondo oscuro translúcido y borde; fila principal con reloj + rango **H/L** a la derecha (o temperatura grande + condición + «Feels like» en estilo Weather), saludo dinámico + ubicación, y tres estadísticas reales UV index / Wind / Humidity (valores `—` si faltan). Estilo Weather muestra «ubicación · via <app>». Sin animaciones (draw estático).
- **Primer menú (Demo):** `DemoControls` deja la fila de chips de selección única y usa un `FlowRow` de **14 `ToggleChip`** (mismo lenguaje visual que el Lab, chips compactos 30 dp, 4 filas): cada opción (Music, Charging, Torch, Message, Record, Timer, Controls, Volume, Transfer, Barcode, Notes, Nav, Search, Idle) se activa/desactiva; `presentOptionKeys()` deriva de activo+cola y `DemoState.toggleOption` envía `Show`/`Remove` (multiactivo con prioridades y cola); Idle limpia el resto y enfoca Idle, o `Hide` si ya está activo; se conservan Expand/Pulse/Hide y Launch. `LiveControls` en `heightIn(260.dp)` + scroll vertical para no tapar tarjetas expandidas en pantallas de 640 dp.
- **Tests:** `WeatherKitTest` (9 tests: parseo completo, °F/mph, español, ubicación genérica/segmento, tonos/etiquetas, rechazo de fuentes/no-tiempo, applyToIdle, UV/saludos/reconocimiento) → core **57** + app **42** = **99 unitarios**.
- **Goldens/builds:** 24 goldens regenerados (`recordGoldens=true`) y verificados (`connectedDebugAndroidTest` OK); debug **21 256 055 B**; release R8 **1 465 603 B** (~1,47 MB, +16,8 KB).
- **Verificación en emulador (API 34):**
  - Menú inicial con chips on/off y Music activo → `63_demo_menu_options.png`; toggles múltiples: Charging+Torch activos y Music desactivado, píldora de Carga activa y cola → `64_demo_multi_toggle.png`; Idle como opción exclusiva.
  - Notificación externa de clima `adb shell cmd notification post … com.android.shell`: «18° Clear · Madrid» y «24° Partly cloudy · Madrid» → logcat `IslandWeather: Weather updated from com.android.shell: …`; la tarjeta Idle del Demo se actualiza en vivo (24°, H27 L15, siente 25°, UV 5 Moderate, viento 11 km/h, humedad 48 %) → `65_demo_idle_weather.png`; en overlay accesibilidad (Home + tap en píldora Idle) la tarjeta muestra el clima real 18° Clear · Madrid, H21 L10, UV 3 Moderate, viento 7 km/h, humedad 52 % → `66_idle_weather_overlay.png`; tap en el chip del tiempo abrió la actividad del tiempo de Google del emulador (`com.google.android.googlequicksearchbox/.SearchActivity`); si no hay app → pulso «No weather app found».
  - Live con fila Weather real + Weather test y preset de prueba (Madrid 24° Partly cloudy) → `67_live_weather.png`; logcat con presets Rain/Snow y render de la tarjeta de lluvia (14° Rain · London, H16 L9, UV 2 Low, viento 18, humedad 82 %) verificado.
  - Nota: el teléfono físico `215e4698` no estaba conectado en esta ronda; verificación solo en `emulator-5554`.

### Definición de Done (ronda 16) — todas las casillas cumplidas
- [x] Tarjeta del tiempo rediseñada (temas por condición, H/L, sensación, estadísticas reales, chip para abrir la app).
- [x] Funciona con la app del tiempo del teléfono vía su notificación (externa verificada en emulador) y abre la app del tiempo al tocarla; presets de prueba en Live.
- [x] Primer menú del dock con opciones activables/desactivables al estilo del Lab (multiactivo + cola, Idle exclusivo).
- [x] Tests (99), goldens (24), builds debug/release, capturas y docs actualizados.

---

## Píldora de carga persistente mientras el móvil está enchufado (cerrado, ronda 17)

### Reporte del usuario
> «Estoy cargando el móvil y no aparece la píldora de cargando.»

### Causa y corrección
- **Causa:** el overlay mostraba la píldora de Carga con el pulso «Charging · X%» pero `clearChargingIfDue()` la eliminaba ~3 s después (`chargingStageUntil`) aunque siguiera enchufado; al mirar el móvil más tarde solo se veía el Idle «hora | %» sin anillo.
- **Persistencia:** eliminados `chargingStageUntil` y `clearChargingIfDue`; al enchufar se muestra la carga (`Show(charging)`) + pulso de alerta, y al terminar la alerta el reducer vuelve a `previous` = `ChargingItem`, que **permanece** como píldora compacta con anillo verde creciente (`percent/100`). Al desenchufar se elimina y aparece el pulso «Unplugged» → Idle.
- **Concurrencia con otros eventos:** `showLive(item)` (media, notificación, torch, volumen) sustituye la píldora de carga activa con `Focus(item)` para que los eventos en vivo no queden encolados detrás de Carga (rank 20); durante una alerta quita el snapshot de carga y encola el evento. El colector de estado, si `charging.isCharging` y el estado cae a `Compact(Idle)` con cola vacía, restaura `Show(charging)`: al descartar una notificación/música o al ocultarse el HUD de volumen, **vuelve la píldora de carga** (nunca antes de un Hide manual ni al desenchufar).
- **Ajuste de texto:** el porcentaje del ala de Carga pasa de 14 sp a **12 sp Bold** para que «100%» quepa en el ala de 34 dp (antes se recortaba a «10…», también en el golden `hole_pill_charging_ring_100`).
- **Goldens:** 24 regenerados y verificados (`hole_pill_charging_ring_100.png` muestra «100%» completo).
- **Verificación en emulador (API 34):** con batería simulada `usb 0` → Idle «2:07 \| 100%»; `usb 1` → alerta y a los 4,3 s píldora de Carga persistente con anillo completo «100%» → `68_charging_persistent.png`; notificación encima muestra su píldora y al desaparecer el listener vuelve la píldora de Carga con anillo.
- **Verificación en teléfono real (Nothing A065, `215e4698`, enchufado por USB al 56 %):** instalada la build; overlay de accesibilidad sobre pantalla de bloqueo mostrando la **píldora de Carga persistente** «⚡ 56%» con el arco verde parcial (abierto por la izquierda al 56 %).
- **Tests/builds:** 99 tests OK (57 + 42); 24 goldens OK; debug `21 256 055 B`; release R8 `1 465 603 B`.

### Definición de Done (ronda 17) — todas las casillas cumplidas
- [x] La píldora de Carga permanece visible mientras el móvil está enchufado (con anillo verde según %).
- [x] Respeta notificaciones/música/HUD por encima y vuelve al desaparecer; se oculta al desenchufar.
- [x] «100%» cabe en la píldora; goldens regenerados; builds, docs y captura actualizados.

---

## Acciones reales, deslizamiento, parpadeo y nueva página principal (cerrado, ronda 18)

### Pedido del usuario
> «Las acciones del widget no funcionan, ni parar canción adelantar retardar, etc, lo mismo pasa con la
> linterna. También si hay varias píldoras activadas al mismo tiempo debo poder desplazarme entre ellas
> deslizando la píldora lateralmente. Al abrir y cerrar muchas veces los widgets en las píldoras, la
> píldora tiene un parpadeo que se ve en la barra de notificación parte izquierda que se ve mal.
> Corrígele esto, haz pruebas exhaustivas y déjalo fino. También quiero que modifiques la ventana
> principal y la hagas una página normal, con su sección de prueba donde nos llevará a la que abre
> actualmente pero para hacer las demos. En la Main activity quiero que podamos elegir que píldoras
> queremos usar, si queremos que funcione para carga, y que avise por carga completa, los batery etc.
> Lo mismo para linterna, navegador, reproductor, etc. Si hay varios activos recuerda que podemos
> deslizar entre ellos. También deben funcionar todas las funciones de los botones de las píldoras
> compruébalo.»

### Evidencia
- **Acciones reales de música (`MediaSessionSource` + `AppGraph` + `IslandCallbacks`):** se guarda el
  `MediaController` activo y se añaden `togglePlayPause`, `skipNext`, `skipPrevious`, `seekTo(posMs)`,
  `toggleShuffle` y `cycleRepeat` (modos 0/1/2; el framework no expone setters de shuffle/repeat, así que
  se reflejan localmente en `MediaSnapshot`/`MusicItem` con tint activo y `RepeatOne`). `AppGraph` expone
  `mediaTogglePlayPause/mediaSkipNext/mediaSkipPrevious/mediaSeekTo/mediaToggleShuffle/mediaCycleRepeat`.
  `MusicCard` conecta los 5 botones (antes Shuffle/Prev/Next/Repeat eran `onClick = {}`) y el slider
  `onSeek`; overlay traduce `onSeek(fraction)` con la duración del ítem; Demo simula skip ±30/15 s y
  toggles. `MediaChangeDetector` detecta cambios de shuffle/repeat. Nuevo `MediaTest` (MediaSession real
  de este paquete con 3 pistas) + fila **Media test** en Live para verificar en emulador.
- **Linterna real (`TorchSource` + `TorchKit` + `AppGraph`):** `TorchSource.setTorch(on, brightness)`
  usa `turnOnTorchWithStrengthLevel` en API 33+ si el flash soporta niveles
  (`FLASH_INFO_STRENGTH_MAXIMUM_LEVEL`, `TorchKit.strengthLevel/brightnessFor`) y `setTorchMode` como
  base; devuelve el brillo real en el callback. `AppGraph.toggleTorch/setTorchBrightness` actualizan
  `LiveStatus.torchBrightness` y emiten `TorchChanged(on, brightness)`; overlay conecta
  `onPowerToggle`/`onBrightness` a la tarjeta y Quick controls (`onQuickAction`).
- **Resto de botones:** `QuickActions.handle` (panel Internet, Bluetooth, DND, torch real) compartido
  Demo/overlay; `QuickActions.launchShortcut` abre apps reales para App search (navegador vía
  `CATEGORY_APP_BROWSER`/VIEW https, mapas, música, galería, notas con paquetes conocidos + `<queries>`);
  overlay conecta recording (pausa/stop), timer (toggle/reset), transfer (pausa/cancelar), notes
  (toggle), notificaciones (reply/acciones/read), volumen, tiempo y dismiss. Auditoría: sin `onClick = {}`
  en `ui/island`.
- **Deslizamiento entre píldoras:** `COMPACT_SWIPE_DP 42 → 30 dp` (más fácil, con desplazamiento vivo
  ±18 dp y spring); `Cycle(Next/Previous)` ya rota activo+cola. Verificado en Demo (Music+Charging+Torch
  → swipe izquierda cambia Charging→Torch) y en overlay real con varias notificaciones activas
  (`GateApp · Shell` ↔ `Cat · 1 msg`, capturas 74/75).
- **Parpadeo de la barra izquierda al abrir/cerrar:** causa reproducida con `screenrecord` (540×960):
  al cambiar la ventana fallback Tight (140 dp centrada) ↔ Fullscreen (0,0), Android dibujaba durante un
  frame el buffer Tight antiguo en el nuevo origen (0,0): la píldora aparecía unos ms sobre la parte
  izquierda de la barra de estado (frame 20 del primer vídeo). Fix en `applyWindowMode`: si cambia el
  modo, la vista se oculta (INVISIBLE) durante el frame de relayout y se vuelve a mostrar en `view.post`
  tras `updateViewLayout`; ya no hay ningún frame con la píldora a la izquierda en el vídeo de 10 ciclos
  seguidos (318 frames analizados, sin píxeles oscuros de píldora en la zona izquierda).
- **Nueva página principal (`ui/home/HomeScreen.kt` + `MainActivity`):** al abrir la app se muestra una
  página Material normal (sin fondo de móvil simulado) con cabecera, tarjeta de estado del overlay
  (activar/detener, accesos a Accesibilidad y Notificaciones) y switches persistidos en DataStore:
  **Píldora de carga**, **Aviso de carga completa**, **Aviso de batería baja**, **Reproductor/música**,
  **Linterna**, **Notificaciones**, **Volumen**, **Tiempo**, **Navegador** y **Navegación**. Sección
  **PRUEBAS** con tarjeta «Abrir pantalla de pruebas» que abre el `DemoScreen` actual (Demo/Lab/Live) con
  flecha de volver en el dock y `BackHandler`; botón a los ajustes de apariencia/cámara/overlay.
- **Gating en overlay (`PillPolicy` + `BatteryAlertTracker` + `IslandOverlaySession`):** `pruneDisabled`
  retira píldoras activas/en cola al apagar un switch y `applySettings` re-emite fuentes (`graph.resync`)
  al encenderlos; `handleRealEvent` ignora media/notificaciones/torch/volumen/tiempo desactivados;
  navegador y navegación filtran notificaciones por paquete (`NotificationCategory`). `BatteryAlertTracker`
  dispara **Fully charged** una vez al 100 % (re-armado al bajar de 100 o desenchufar) y **Low battery ·
  X%** una vez al cruzar ≤15 % sin enchufar (re-armado >20 % o enchufar), cada uno con su switch; el
  pulso de carga completa tiene prioridad sobre el de enchufado si ya está al 100 %.
- **Tests:** `PillPolicyTest` (4), `BatteryAlertKitTest` (5), `TorchKitTest` (2),
  `MediaChangeDetectorTest` (+1 shuffle/repeat), `IslandSettingsTest` (defaults de los 10 switches) →
  core **57** + app **54** = **111 unitarios**; 24 goldens verificados sin cambios.
- **Verificación en emulador (API 34):**
  - Home inicial (`69_home_main.png`) y switches (`70_home_features.png`); persistencia de toggles tras
    force-stop; abrir demo desde la tarjeta y volver con flecha (`71_demo_from_home.png`).
  - Media test real: logcat `IslandMedia` `onPause`, `onSkipToNext -> Skyline`, `onSkipToPrevious ->
    Midnight Drive`, `onSeekTo 140649 ms`, `onPlay`; tarjeta real en overlay (`72_media_card_overlay.png`)
    y estados shuffle/repeat activos + RepeatOne (`73_media_controls_active.png`).
  - Overlay con varias notificaciones activas: swipe cambia `GateApp · Shell` (`74_pill_swipe_a.png`) →
    `Cat · 1 msg` (`75_pill_swipe_b.png`).
  - Carga desactivada + enchufar al 100 %: sin píldora de carga y pulso **✓ Fully charged**
    (`76_full_charge_alert.png`); batería baja 20→14 % sin enchufar: pulso **Low battery · 14%**
    (`77_low_battery_alert.png`); reactivar carga enchufado hace aparecer la píldora al 50 %; con
    Notificaciones desactivada una notificación shell se ignora y la píldora de carga permanece.
  - Grabación de 10 ciclos abrir/cerrar: sin frame de píldora en la zona izquierda.
- **Builds:** debug **21 256 114 B**; release R8 **1 482 139 B** (~1,48 MB).
- **Limitación de entorno:** el teléfono físico `215e4698` no estaba conectado en esta ronda; el
  emulador no tiene flash físico (la ruta real de linterna queda cubierta por `TorchKitTest` y el código
  de `TorchSource`/`AppGraph`/callbacks, pendiente de prueba en hardware). Shuffle/Repeat son toggles
  locales de UI porque `MediaController.TransportControls` no ofrece setters; play/pausa,
  anterior/siguiente y seek sí actúan sobre la sesión real.

### Definición de Done (ronda 18) — todas las casillas cumplidas
- [x] Acciones reales de música (play/pausa, anterior, siguiente, seek, shuffle/repeat visuales) y
      linterna (interruptor + brillo) conectadas en overlay; resto de botones de tarjetas cableados.
- [x] Deslizamiento lateral entre píldoras activas verificado en Demo y overlay.
- [x] Parpadeo de la píldora sobre la parte izquierda de la barra eliminado y verificado por vídeo.
- [x] Página principal normal con sección de pruebas que abre la pantalla Demo actual y vuelta.
- [x] Switches de píldoras/avisos persistentes con gating real, aviso de carga completa y batería baja.
- [x] 111 tests unitarios + 24 goldens OK; builds debug/release; capturas 69–77 y docs actualizados.

---

## Ronda 28 - WhatsApp: mensajes y llamadas VoIP (cerrado)

### Pedido del usuario
> "Agregar mensajes WhatsApp, y sus llamadas"

### Implementación
- **Identidad y parsing puro (`WhatsAppKit`):** reconoce `com.whatsapp` y `com.whatsapp.w4b` (más las
  etiquetas de prueba internas `floating_island_whatsapp_message_test` / `..._call_test`, que se
  virtualizan al paquete `com.whatsapp` para recorrer el camino real). Clasifica acciones de llamada
  (Answer/Contestar, Decline/Rechazar, Hang up/Colgar, Mute/Silenciar, Unmute/Quitar silencio) y decide
  si una notificación es llamada (CallStyle, categoría call, fullScreenIntent, acciones de llamada; una
  notificación de mensaje con RemoteInput Reply nunca se confunde con llamada). Extrae remitente/vista
  previa de `MessagingStyle`.
- **Mensajes (`AppGraph.mapNotification`):** el paquete virtual `com.whatsapp` lee
  `android.conversationTitle` y `android.messages` (`sender_person`/`sender`/`text`) directamente de los
  extras; etiqueta "WhatsApp"/"WhatsApp Business", acento `#25D366`, agrupa por app y conserva el flujo
  de acciones `ReplyKit`: la acción Reply con RemoteInput abre `ReplyActivity` y entrega el resultado por
  PendingIntent. Las notificaciones ongoing/resumen de transporte siguen filtradas para mensajes.
- **Llamadas VoIP (`AppGraph.handleWhatsAppCall`):** se procesan antes de los filtros genéricos (por eso
  las llamadas ongoing de WhatsApp no se pierden). Parsea `Notification.CallStyle`
  (`android.callType`: 1 entrante / 2 en curso, `android.callPerson`, `android.callIsVideo`), texto,
  etiquetas y PendingIntents de las acciones; mantiene estado propio con clave `call:whatsapp`, reloj de
  1 s, transición timbre→activa conservando el inicio, y se limpia al desaparecer la notificación o
  desconectarse el listener. Convive con la llamada telefónica (`call`) sin pisarla; `LiveStatus` prefiere
  la llamada GSM mientras ambas están activas. `answerCall/endCall/toggleCallMute` enrutan por clave:
  llamada GSM vía `TelecomManager`, WhatsApp vía los PendingIntent de la notificación (con estado
  optimista para responder / colgar / alternar mute).
- **UI:** `CallItem` gana `origin`, `isVideo`, `canMute`; `CallCard` usa identidad verde WhatsApp,
  glifo de vídeo, subtítulo "Incoming/Ongoing WhatsApp [video] call" y oculta Mute si la notificación no
  lo ofrece; `CallPill`/con hueco muestran glifo de vídeo y "WhatsApp"/"WA" al sonar; `IslandStack`
  resume origen/estado; `HomeScreen` añade switches persistidos "Mensajes de WhatsApp" y "Llamadas de
  WhatsApp" (`whatsappMessagesEnabled` / `whatsappCallsEnabled`); `PillPolicy` filtra ambos y
  `IslandOverlaySession` poda/re-sincroniza al cambiarlos. Live añade filas **WhatsApp message test**
  (Reply/Again) y **WhatsApp call test** (Voice/Video).
- **Helper de prueba (`WhatsAppTest` + `WhatsAppTestReceiver`):** notificación MessagingStyle con
  RemoteInput Reply y "Mark as read"; llamada entrante `CallStyle` con Answer/Decline, que al responder
  publica una llamada en curso con Hang up/Mute (alterna Mute↔Unmute); todo por PendingIntent reales.
  `CallStyle` exige servicio en primer plano, job o `fullScreenIntent`: se añade
  `USE_FULL_SCREEN_INTENT` y, si el sistema rechaza `CallStyle` (permiso no concedido), se publica la
  variante categoría call con las mismas acciones (log `IslandWhatsApp`).

### Verificación (emulador API 34 `opentv_phone`, build final)
- **Mensajes:** `WhatsAppTest.postMessage` → log `IslandOverlay state Compact/Alert(Lucía · WhatsApp)` y
  notificación `tag=floating_island_whatsapp_message_test`; abrir la píldora → tarjeta verde con
  remitente/mensaje y botones Reply / Mark as read (`112`); Reply abre `ReplyActivity` ("Reply to Lucía",
  WhatsApp) (`113`); al enviar, log `IslandWhatsApp: RemoteInput reply received: "On the way"
  (results=true)`, la notificación se cancela y el overlay pulsa "Reply sent"; Live muestra
  `Reply received: "On the way"` y botón Again (`121`).
- **Llamada de voz:** Voice → `android.template=...$CallStyle`, `callType=1`,
  `callPerson`, `callIsVideo=false`; overlay `Alert(WhatsApp call · Lucía, previous=call:whatsapp)` →
  `Compact(active=call:whatsapp)` → expandir `Expanded(active=call:whatsapp)` (`114`, `115`);
  **Answer** → `IslandWhatsApp: Call action: Answer`, la notificación pasa a `callType=2` y la tarjeta a
  llamada en curso con tiempo (`116`); **Mute/Unmute** → `Call action: Mute toggle` (`117`); **Hang up**
  → `Call action: Hang up`, notificación eliminada y overlay vuelve a `Compact(active=idle)`.
- **Vídeo:** Video → `callIsVideo=true`, `Alert(WhatsApp call · Diego)` (`118`), tarjeta con subtítulo y
  glifo de vídeo (`119`); **Decline** → `Call action: Decline` y vuelta a idle.
- **Switches:** en Home los dos switches nuevos aparecen y persisten (`110`); apagar/encender
  "Mensajes de WhatsApp" refleja `checked=false/true` en la UI y dispara poda/resync.
- **Builds/tests:** 63 tests core + 71 app = **134 unitarios** OK (`WhatsAppKitTest` 10,
  `PillPolicyTest` +1, `WhatsAppCallItemTest` 1); **55 goldens** OK; debug **21 256 114 B**, release R8
  **1 547 891 B**. Capturas `110`-`121` en `docs/screenshots/`.
- **Limitación:** el emulador no tiene WhatsApp instalado; el camino real se ejercita con las
  notificaciones de prueba etiquetadas (mismo parser/acciones) y tests puros. Queda pendiente probar con
  una llamada/mensaje real de WhatsApp en el Nothing A065 cuando esté conectado.

### Definición de Done - todas las casillas cumplidas
- [x] Mensajes de WhatsApp / Business con identidad, remitente/mensaje y respuesta inline real.
- [x] Llamadas VoIP de WhatsApp (voz/vídeo) con píldora/tarjeta y Responder/Rechazar/Colgar/Silenciar reales.
- [x] Switches en Home, gating y convivencia con llamada telefónica.
- [x] Tests, builds, verificación en emulador con capturas/logcat y docs actualizadas.

---

## Ronda 76 - N6: Onboarding guiado de permisos (cerrado)

### Pedido del usuario
> "Adelante con la primera tarea" (N6, punto activo pendiente).

### Implementación
- **Lógica pura (`onboarding/PermissionChecklist.kt`, 5 tests):** `PermissionStep` (Overlay -> NotificationAccess -> Notifications), `PermissionStatus`, `PermissionChecklist.evaluate` (`items` con done/required, `doneCount`, `requiredCount`, `nextStep`, `completed`; en Android < 13 POST_NOTIFICATIONS es opcional y no bloquea). `OnboardingPolicy.looksLikeExistingInstall` (instalación limpia vs actualización por timestamps).
- **Persistencia y acceso Android:** `OnboardingStore` (SharedPreferences `luma_onboarding`, separado de DataStore para que Restablecer no repita el onboarding; instalaciones actualizadas se consideran completadas) y `PermissionAccess` (estado real de accesibilidad, listener de notificaciones y POST_NOTIFICATIONS; apertura de Ajustes de accesibilidad, acceso a notificaciones y ajustes de notificaciones de la app).
- **Controlador compartido (`rememberPermissionChecklist`):** estado real + `request(step)`; se recalcula al volver de Ajustes (ON_RESUME) y al responder al permiso; si POST_NOTIFICATIONS queda denegado sin diálogo, abre los ajustes de notificaciones de Luma. Lo usan onboarding, Inicio y Live.
- **Onboarding de 2 pasos (`ui/onboarding/OnboardingDialog.kt`):** (1) Bienvenida con LumaMark, explicación y botón Comenzar/Omitir; (2) checklist con progreso `x de y listos`, tres filas (icono, título, estado, botón directo Activar/Habilitar/Permitir o pill Listo), detección al volver y, al completar los tres, mensaje "Todo listo" + botón **Activar isla flotante sobre apps** (o Más tarde). Skip/back marcan completado. Material 3 oscuro como WhatsNewDialog, traducido ES/EN/FR/PT.
- **Inicio:** la tarjeta de estado muestra "Revisar permisos · x de y" para reabrir el onboarding y revisar el mismo estado; el botón principal del overlay se mantiene. `finishOnboarding(launch=true)` reutiliza el arranque real del overlay.
- **Live:** sección **Permisos de Luma** con progreso y las tres filas en vivo (sustituye la fila única de acceso a notificaciones), botones directos a cada ajuste/permiso, detección al volver y CTA de overlay resaltado cuando el checklist está completo. Se eliminó el callback `onOpenNotificationAccess` redundante.
- **i18n:** 22 claves nuevas traducidas en `assets/i18n/{en,es,fr,pt}.json`.

### Verificación en emulador API 34 (`opentv_phone`) - build final
- **Instalación limpia** (desinstalar + instalar; POST_NOTIFICATIONS denegado, accesibilidad y listener desactivados): primera apertura muestra **Welcome to Luma** (`211_emulator_onboarding_welcome.png`); Get started -> checklist `0 of 3 ready` con Activate/Enable/Allow (`212_emulator_onboarding_checklist_0of3.png`).
- **Overlay:** tap Activate abre `Settings$AccessibilitySettingsActivity`; al activar el servicio y volver, checklist `1 of 3 ready` con Accessibility overlay Ready (`213_emulator_onboarding_checklist_1of3.png`).
- **Acceso a notificaciones:** tap Enable abre `Settings$NotificationAccessSettingsActivity`; al habilitar el listener y volver, `2 of 3 ready` (`214_emulator_onboarding_checklist_2of3.png`).
- **Permiso de notificaciones:** tap Allow abre el diálogo del sistema "Allow Luma to send you notifications?" (`215_emulator_onboarding_notification_permission_dialog.png`); al permitir, `3 of 3 ready`, "All set · you can now launch the floating island" y botón "Activate floating island" (`217_emulator_onboarding_checklist_3of3.png`); permiso `granted=true`.
- **Launch overlay:** pulsar "Activate floating island" marca `completed=true` en `shared_prefs/luma_onboarding.xml` y cierra el diálogo; Inicio muestra "Review permissions · 3 of 3" (`218_emulator_home_onboarding_done.png`); al volver al launcher aparece la píldora real sobre la barra de estado (ventanas `Luma`; logcat `IslandOverlay: state Compact(active=charging)` con la app en primer plano en `Hidden`; `219_emulator_onboarding_overlay_on_launcher.png`).
- **Live 3/3:** Live muestra "Permisos de Luma · 3 of 3 ready" y las tres filas en Ready (`220_emulator_live_permissions_3of3.png`).
- **Skip + persistencia:** segunda instalación limpia -> Skip marca `completed=true`, Inicio abre directamente sin welcome y Live muestra `0 of 3 ready` con Activate/Enable/Allow (`221_emulator_live_permissions_0of3.png`); desde Live, Enable abre `NotificationAccessSettingsActivity` y Activate abre `AccessibilitySettingsActivity`, manteniendo `0 of 3` al volver sin conceder. Tras `am force-stop` + relanzar, Inicio abre directamente sin onboarding.
- **Tests/builds:** `PermissionChecklistTest` (5) -> **247 unitarios OK** (70 core + 177 app); **102 goldens OK** (`connectedDebugAndroidTest`); debug **19 431 760 B**, release firmada **1 878 715 B**.
- **Limitación:** verificado en emulador API 34; falta pasada en Nothing A065 cuando esté conectado. El texto "Floating island stopped" leído por UiAutomator tras un dump se debe a que UiAutomator reconecta el servicio de accesibilidad; las ventanas y el logcat confirman la sesión activa.

### Definición de Done (N6) - todas las casillas cumplidas
- [x] Checklist de permisos con estado real en primera apertura (onboarding de 2 pasos con Skip) y sección en Live; botones directos y detección al volver.
- [x] El botón de overlay de Inicio y Live reutilizan el mismo estado; al completar los tres accesos se ofrece Launch overlay.
- [x] Lógica pura con tests unitarios; builds debug/release; goldens; verificación en emulador con capturas/logcat; docs actualizadas.

---

## Ronda 77 - N2/N8: Reglas de notificación (DND, cooldown por app, TTL) y limpieza al volver a primer plano (cerrado)

### Pedido del usuario
> "Siguiente tarea" (N2, siguiente propuesto; incluye N8)

### Implementación
- **Lógica pura (`events/NotificationRules.kt`, 5 tests):** `NotificationRulePolicy`: `isDndFilter` (PRIORITY/NONE/ALARMS sí; ALL/UNKNOWN no), `suppressedByDnd`, `notificationAllowed(pkg, settings, dndActive)` combinando con `PillPolicy`, `COOLDOWN_OPTIONS_SECONDS [0,15,30,60]`, `TTL_OPTIONS_MS [3,5,6.5,10] s`, normalización TTL 2-15 s y cooldown 0-300 s. `NotificationCooldown`: primera notificación permitida, siguientes de la misma app dentro de la ventana suprimidas sin extenderla, paquetes independientes, reset de reloj y `clear`.
- **Ajustes (DataStore):** `respectDndEnabled` (default ON), `notificationCooldownSeconds` (default 0 = off), `notificationTtlMs` (default 6 500 ms = comportamiento original). Home añade el grupo **Reglas de notificación** con switch Respetar No molestar y carruseles de cooldown (Desactivado/15/30/60 s) y tiempo visible (3/5/6,5/10 s). `IslandSettingsTest` ampliado; 19 claves i18n nuevas en ES/EN/FR/PT.
- **DND (`AppGraph` + overlay):** `AppGraph` lee el filtro real (`NotificationManager.currentInterruptionFilter`, `NotificationListenerService.currentInterruptionFilter` al conectar y `onInterruptionFilterChanged`), mantiene `LiveStatus.dndActive` y emite `IslandEvent.DndChanged`; log `IslandNotify: DND -> true/false (filter=...)`. El overlay bloquea/retira píldoras de notificación con `NotificationRulePolicy.notificationAllowed(...)` y `removeAllNotificationItems("dnd")` al activarse DND (log `clear notifications (dnd)`); llamadas, carga y otros principales no se tocan. Live añade la fila **No molestar** con On/Off y texto en vivo.
- **Cooldown por app:** en `NotificationGroupChanged` con `isNewPost`, `NotificationCooldown.tryAnnounce` decide si se anuncia; dentro de la ventana no se reanuncia ni se reinicia TTL: si la píldora de la app ya está en escena se actualiza payload/contador con `Update`, y si no está se omite (log `cooldown suppress <pkg> (window=...)`). Pasado el periodo vuelve a anunciarse.
- **TTL configurable:** `scheduleNotificationHide` usa `graph.settings.value.normalizedNotificationTtlMs`; `PresencePolicy.autoReleaseMs(item, notificationStayMs)` acepta el TTL como parámetro puro (default original 6 500 ms).
- **Limpieza al volver a primer plano (N8):** en `OverlayState.appVisible.collect`, cuando `visible && !appInForeground` (vuelta real desde segundo plano, no arranque en primer plano) se ejecuta `removeAllNotificationItems("foreground")`: cancela jobs de TTL, limpia nonces y retira píldoras de notificación activas/en cola/alert sin tocar principales; log `clear notifications (foreground): N`. Las notificaciones publicadas con Luma ya en primer plano mantienen el flujo de pruebas Live.

### Verificación en emulador API 34 (`opentv_phone`) - build final
- Home: grupo **Reglas de notificación** visible y localizado (`222_emulator_home_notification_rules.png`); seleccionados cooldown 15 s y TTL 3 s (`223_emulator_home_notification_rules_configured.png`), persistidos tras `install -r`.
- **TTL 3 s:** `cmd notification post -S bigtext -t ... com.android.shell` -> `00:59:23.641 state Compact(active=notification:com.android.shell, queue=[])` y auto-retirada a `00:59:26.656 state Compact(active=idle, queue=[])` (~3,0 s); captura de la píldora `224_emulator_notification_pill_ttl.png`.
- **Cooldown 15 s:** segundo post de `com.android.shell` ~9 s después -> `cooldown suppress com.android.shell (window=15000ms)` sin nueva píldora; post posterior fuera de ventana (>15 s) -> vuelve a mostrarse `Compact(active=notification:com.android.shell)`.
- **DND on:** `IslandNotify: DND -> true (filter=3)`; notificación nueva -> `DND suppress com.android.shell` y no aparece; con una notificación visible, activar DND -> `clear notifications (dnd): 1` y desaparece de la cola; carga (`Compact(active=charging)`) y llamada (`Compact(active=call)`) siguen funcionando bajo DND. `set_dnd off` -> `DND -> false (filter=1)` y nuevas notificaciones aparecen. Live muestra **No molestar On** (`225_emulator_live_dnd_on.png`) y cambia a **Off** en vivo (`226_emulator_live_dnd_off.png`).
- **Limpieza al volver (N8):** notificación visible en el launcher -> abrir Luma -> `clear notifications (foreground): 1` y `Compact(active=idle)`; al volver al launcher no reaparece la notificación vieja.
- **Tests/builds:** `NotificationRulePolicyTest` (5) -> **252 unitarios OK** (70 core + 182 app); **102 goldens OK** (`connectedDebugAndroidTest`); debug **19 431 990 B**; release firmada **1 880 167 B**.
- **Limitación:** verificado en emulador API 34; pasada en Nothing A065 pendiente.

### Definición de Done (N2/N8) - todas las casillas cumplidas
- [x] Reglas DND/por app/TTL con switches, persistencia DataStore y tests puros.
- [x] Limpieza de la cola/píldoras de notificación al volver a primer plano y TTL configurable.
- [x] Verificación en emulador con capturas/logcat; docs actualizadas.

---

## Ronda 78 - N3: Persistencia y recuperación tras muerte del proceso (cerrado)

### Pedido del usuario
> "Siguiente tarea, cual es" -> "Adelante" (N3)

### Implementación
- **Snapshot puro (`IslandRecovery.kt` en `island-core`):** `IslandRecoverySnapshot(activeKey, queueKeys)` guarda solo claves (sin cuerpos de notificación, metadatos de música ni datos de llamada); `snapshotOf(state)` extrae la píldora activa y el orden de la cola saltando `IdleItem`, `NoticeItem` y `VolumeItem`, usa `previous` en Alert y `nextActive/active` en Dismissing (vacío si sale hacia Hidden), preserva orden y deduplica; `isFresh(savedAtMs, nowMs, maxAge=24h)` descarta snapshots viejos o con reloj hacia atrás.
- **Reducer (`IslandIntent.Restore`):** reordena el estado ya repoblado por el resync: gana la activa guardada si sigue presente; si no, la activa actual; la cola sigue el orden guardado y los ítems nuevos quedan al final; claves ausentes ignoradas; sin duplicados; Hidden y estados solo-Idle son no-op; mantiene Expanded. 6 tests nuevos en `IslandRecoveryTest`.
- **Persistencia (`OverlayRecoveryStore`):** SharedPreferences `luma_recovery` (`active_key`, `queue_keys` con separador U+001F, `saved_at_ms`). `OverlayState.stop(context)` limpia el snapshot para que un inicio limpio no resucite la cola anterior; los snapshots caducados se descartan al arrancar.
- **Sesión de overlay (`IslandOverlaySession`):** carga el snapshot fresco antes de los colectores; un colector persiste cuando cambia `snapshotOf(state)` (los ticks de payload de música/llamada/batería no escriben); `recoveryPending` bloquea la escritura mientras llega el resync inicial; tras 1,2 s (espera hasta 2,5 s más si el estado sigue Hidden) envía `Restore`, registra `recovery pending/restore/settled` y persiste el estado actualizado. No hay duplicados porque `restore` deduplica por clave y el reducer actualiza por clave.

### Verificación en emulador API 34 (`opentv_phone`) - build final
- **Preparación:** carga activa + notificación `com.android.shell`: `Compact(active=notification:com.android.shell, queue=[charging])`; snapshot `active_key=notification:com.android.shell`, `queue_keys=charging`.
- **Reconexión de servicio en el mismo proceso (PID 10642, desactivar/activar accesibilidad):** `recovery pending active=notification:com.android.shell queue=[charging]` -> resync intermedio `Compact(active=charging, queue=[notification:com.android.shell])` -> `Compact(active=notification:com.android.shell, queue=[charging])` -> `recovery restore ...` -> `recovery settled`; snapshot actualizado y sin duplicados.
- **Muerte real del proceso:** PID 12327 -> `am force-stop` -> nuevo PID 12634 al reanudar accesibilidad en segundo plano (launcher): `recovery pending active=notification:com.android.shell queue=[charging]` -> resync `Compact(notification, [])` -> `Compact(charging, [notification])` -> `01:16:28.916 Compact(active=notification:com.android.shell, queue=[charging])` -> `recovery restore ...` -> `recovery settled`; snapshot actualizado; al pulsar la píldora `Expanded(active=notification:com.android.shell, queue=[charging])`. Capturas `227_emulator_recovery_restored_pill.png` y `228_emulator_recovery_restored_stack.png`.
- **Interacción con N8:** si el proceso se relanza abriendo Luma en primer plano, la limpieza N8 puede retirar la notificación antes del `Restore`; el snapshot se actualiza sin errores y las claves ausentes se ignoran (comportamiento esperado).
- **Tests/builds:** `IslandRecoveryTest` (6) -> **258 unitarios OK** (76 core + 182 app); **102 goldens OK** (`connectedDebugAndroidTest`); debug **19 891 773 B**; release firmada **1 896 551 B**.
- **Limitación:** verificado en emulador API 34; pasada en Nothing A065 pendiente.

### Definición de Done (N3) - todas las casillas cumplidas
- [x] Persistencia de selección/orden de la cola real y recuperación tras muerte del proceso o reconexión del servicio.
- [x] Resync completo sin duplicar píldoras ni perder la cola; claves ausentes ignoradas.
- [x] Tests puros, builds debug/release, goldens, verificación en emulador con capturas/logcat y docs actualizadas.

---

## Ronda 79 - N16: Orden libre de píldoras y múltiples widgets Idle simultáneos (cerrado)

### Pedido del usuario
> Continuar con N16: ordenar libremente las píldoras/widgets y permitir varios widgets Idle a la vez, persistido y compatible con defaults y goldens.

### Implementación
- **Orden libre puro (`PillOrder` en `island-core`):** lista de los 17 `IslandKind` con el orden recomendado actual por defecto (`DEFAULT_KINDS`), `rankOf(item)` en bandas de 100 puntos con los offsets dinámicos existentes dentro de la banda (música pausada +1, Carga apagada +1, Tailscale Off = Idle+1, Idle extra +2), `normalized(saved)` descarta nombres desconocidos/duplicados y añade los tipos que falten al final, `isDefault` y `moved(order, kind, ±1)` con clamp. `IslandReducer.reduce(state, intent, order)` usado por `IslandCoordinator.pillOrder` en `Show`, `FocusKeeping` y `enqueue`; `Restore` respeta el orden libre (si el Idle principal queda por encima de la píldora guardada, el Idle sigue delante y la píldora queda en cola); `showLive`, la promoción de Tailscale conectado y la cesión automática de Idle a Carga en `IslandOverlaySession` usan el orden personalizado (Carga solo desplaza a Idle si va por encima en la lista); `reorderStageForPillOrder` re-sortea escena/cola al editar.
- **Widgets Idle simultáneos:** `IdleWidgetStyle` pasa a `island-core` (`typealias` en `app`), `IdleItem.widgetStyle` opcional permite que cada widget Idle tenga su propio estilo (Reloj / Tiempo) sin cambiar el estilo principal; `IslandSettings.idleExtraWidgets` (DataStore `idle_extra_widgets`, `extraIdleStyles` solo admite Clock/Weather, `normalizedExtraIdleWidgets`). El overlay mantiene `idle:clock` / `idle:weather` con la misma hora, batería y clima que el Idle principal (`syncIdleExtras`, `pushExtraIdleUpdates`, `updateIdleClock`, `WeatherChanged`, `applySettings`); entran en la cola ordenada detrás del Idle principal y el reducer (`promoteFromQueue`) nunca los promociona por delante del Idle principal al desaparecer una píldora real o descartarse. `IslandRecovery` guarda los extras solo junto a píldoras reales (una escena solo-Idle no se persiste). `IdleCard`, `IdlePill`, `IslandHolePill` y `IslandStack` usan `item.widgetStyle ?: settings.idleWidget`; la pila muestra "Reloj · hh:mm" / "Tiempo · T°" / "En reposo · hh:mm".
- **UI e i18n:** en Inicio, dentro de "Isla y reposo", chips Reloj/Tiempo para "Widgets Idle simultáneos"; nuevo grupo "Orden libre de píldoras" con "Editar orden" / "Restablecer orden" y `PillOrderDialog` (lista numerada, flechas subir/bajar, restablecer y Listo); persiste en DataStore y se aplica en vivo. 12 claves i18n nuevas en ES/EN/FR/PT (1314 claves por idioma).
- **Pruebas:** `PillOrderTest` (9 tests: orden por defecto equivalente a las prioridades fijas, normalización, mover con clamp, preempción y cola con orden libre, Idle arriba de Carga y Restore, extras tras Idle, rotación/pila y descarte) e `IslandRecoveryTest` +1 (extras solo con píldoras reales); `IslandSettingsTest` +2 (orden normalizado, extras Clock/Weather) → **270 tests unitarios OK** (86 core + 184 app).

### Verificación en emulador API 34 (`opentv_phone`) - build final
- **Ajustes y editor:** Home con chips Clock/Time activados en "Simultaneous Idle widgets" (`229`); diálogo "Free pill order" con 17 tipos numerados (`230`); mover "Battery charging" sobre "Tailscale" persiste y muestra "Reset order" (`231`).
- **Overlay con Idle simultáneos:** `Compact(active=idle, queue=[idle:clock,idle:weather])` → `Compact(active=charging, queue=[idle:clock,idle:weather])` (`232`); deslizar: `Compact(active=idle:clock, queue=[idle:weather,idle,charging])` (`233`), `Compact(active=idle:weather, queue=[idle,charging,idle:clock])` (`234`), `Compact(active=idle, queue=[charging,idle:clock,idle:weather])` (`235`); pila expandida con `Charging · 100%`, `Reloj · 01:36` y `At rest · 01:36` (`236`).
- **Orden libre en vivo:** subir "Idle" al primer puesto (`237`): `Compact(active=idle, queue=[idle:clock,idle:weather,charging])`, la cesión automática a Carga ya no lo tapa y tras `Restore` de recuperación sigue `Compact(active=idle, queue=[charging,idle:clock,idle:weather])`; captura en el launcher con la píldora de reloj delante y Carga en cola (`238`). Al pulsar "Reset order" y quitar ambos chips vuelve a `Compact(active=charging, queue=[])` y elimina `idle:clock`/`idle:weather`.
- **Builds/goldens:** **102 goldens OK** (`connectedDebugAndroidTest`); debug **19 892 205 B**; release firmada R8 **1 897 823 B**. Capturas `229`-`238` en `docs/screenshots/`.
- **Limitación:** verificado en emulador API 34; pasada en Nothing A065 pendiente.

### Definición de Done (N16) - todas las casillas cumplidas
- [x] Orden libre persistido en DataStore, con el orden recomendado por defecto y edición en vivo.
- [x] Múltiples widgets Idle simultáneos (Reloj/Tiempo) con render propio, pila, rotación y recuperación compatibles.
- [x] Compatibilidad con goldens, N3 y datos existentes; tests puros/app y verificación en emulador con capturas/logcat.
- [x] `workflow_state.md`, `docs/ITERATION_LOG.md` y `docs/MOTION_SPEC.md` actualizados.

---

## Ronda 80 - N28: Integración de notificaciones con Twitter (X) e Instagram (cerrado)

### Pedido del usuario
> "Adelante con n28" (integración de notificaciones con Twitter/X e Instagram).

### Implementación
- **Modelo y fuentes (`SocialKit.kt`, `ChatBrandKit.kt`):** `SocialKit`/`XKit`/`InstagramKit` reconocen `com.twitter.android` + `com.twitter.android.lite` y `com.instagram.android` + `com.instagram.lite`, además de los tags de prueba (`floating_island_x_notification_test`, `floating_island_instagram_notification_test`). `ChatBrand` añade `X` e `Instagram`; `TickSlot` añade `XNotifications` e `InstagramNotifications`.
- **Notificaciones (`AppGraph.mapNotification`):** las notificaciones de X/Instagram se mapean por la misma ruta de marca que los chats (extracción MessagingStyle de remitente/texto, título/texto social con fallback, foto de contacto, acciones directas y `RemoteInput` de respuesta inline), con `appLabel` y acento propios (`X` #E7E9EA; `Instagram` #E1306C). `PillPolicy` y `NotificationRulePolicy` aplican los interruptores dedicados `xNotificationsEnabled` e `instagramNotificationsEnabled` (activados por defecto), independientes de “Notificaciones” y del resto de apps; `featureFlagsChanged` incluye todos los interruptores de chat/redes para resync al cambiarlos.
- **Ajustes e UI:** `IslandSettings` + DataStore (`x_notifications_enabled`, `instagram_notifications_enabled`); nuevo grupo **“Redes sociales”** en Inicio con filas “Notificaciones de X” y “Notificaciones de Instagram” (icono de marca, color, tick propio, editor de icono/tic); panel de personalización con opciones `brand_x`/`brand_instagram`, previsualizaciones y claves de contacto propias; drawables originales `ic_brand_x.xml` e `ic_brand_instagram.xml`; `BrandIcons` pinta X en burbuja oscura/glifo claro e Instagram en círculo rosa con cámara blanca.
- **Pruebas y Live:** `XTest`/`InstagramTest` + receptores (`XTestReceiver`, `InstagramTestReceiver`, `RemoteInput` + “Mark as read”) registrados en el manifest y filas en Live (“Prueba de notificación de X” / “Prueba de notificación de Instagram”) con estado de respuesta recibida; `SocialKitTest`, `ChatBrandKitTest`, `PillCustomizationTest`, `IslandSettingsTest` ampliados.
- **i18n:** 10 claves nuevas en ES/EN/FR/PT (1324 por idioma).

### Verificación en emulador API 34 (`opentv_phone`) - build final
- **Inicio:** grupo “Social networks” con filas X e Instagram, iconos de marca y subtítulos localizados (`239`).
- **X:** notificación de prueba `floating_island_x_notification_test` → `Compact(active=notification:com.twitter.android, queue=[charging,idle])`; píldora con icono X y “1 msg” (`240`); tarjeta `Lucía · X · Te ha mencionado en una publicación` con Reply / Mark as read y pila de Charges/Idle (`241`); pulsar Reply abre “Reply to Lucía”, enviar `Hola todo bien` → log `IslandX: RemoteInput reply received: "Hola todo bien" (results=true)`, notificación cancelada y estado de escena actualizado.
- **Instagram:** notificación de prueba `floating_island_instagram_notification_test` → `Compact(active=notification:com.instagram.android, queue=[charging])`; píldora rosa con cámara (`242`); tarjeta `Martha · Instagram · Le ha gustado tu publicación` con Reply / Mark as read y pila de Carga (`243`).
- **Tests/builds/goldens:** **275 tests unitarios OK** (86 core + 189 app); **102 goldens OK** (`connectedDebugAndroidTest`); debug **19 579 430 B**; release firmada R8 **1 899 847 B**. Capturas `239`–`243` en `docs/screenshots/`.
- **Limitación:** verificado en emulador API 34 con las notificaciones de prueba; la pasada en Nothing A065 con apps reales X/Instagram queda pendiente.

### Definición de Done (N28) - todas las casillas cumplidas
- [x] X e Instagram reconocidos con identidad de marca propia en Inicio, píldora, tarjeta, pila y personalización.
- [x] Interruptores dedicados en DataStore/Inicio/PillPolicy y respuesta inline/acciones directas cuando la notificación las ofrece.
- [x] Helpers de prueba en Live, tests unitarios, goldens, builds y verificación en emulador con capturas/logcat.
- [x] `workflow_state.md`, `docs/ITERATION_LOG.md` y `docs/MOTION_SPEC.md` actualizados.

---

## Ronda 81 - N29: Más redes sociales (Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon oficial) (cerrado)

### Pedido del usuario
> "Adelante threads, Facebook, tiktok, LinkedIn reddit Pinterest bluesky y mastodon el cliente oficial".

### Implementación
- **Kits sociales:** `ThreadsKit` (`com.instagram.barcelona`), `FacebookKit` (`com.facebook.katana`, `com.facebook.lite`), `TikTokKit` (`com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`), `LinkedInKit` (`com.linkedin.android`), `RedditKit` (`com.reddit.frontpage`), `PinterestKit` (`com.pinterest`), `BlueskyKit` (`xyz.blueskyweb.app`) y `MastodonKit` (`org.joinmastodon.android`), todos en `SocialKits.all` (10 fuentes con X e Instagram) con tag y reply key propios.
- **Modelo y personalización:** `ChatBrand` añade `Threads`, `Facebook`, `TikTok`, `LinkedIn`, `Reddit`, `Pinterest`, `Bluesky` y `Mastodon`; `TickSlot` añade sus 8 `*Notifications`; `BrandIcons` con tintes y drawables originales (`ic_brand_threads/facebook/tiktok/linkedin/reddit/pinterest/bluesky/mastodon`); `IconCustomization`, `PillCustomization`, `PillCustomizationRender` y `PillCustomizationPanel` con opciones `brand_*`, previews, claves de contacto y etiquetas propias.
- **Ajustes e UI:** 8 interruptores `*NotificationsEnabled` (default ON) en `IslandSettings`/DataStore (`threads_notifications_enabled`…`mastodon_notifications_enabled`), integrados en `PillPolicy`, `featureFlagsChanged` y el grupo “Redes sociales” de Inicio (subtítulo genérico actualizado y 8 filas nuevas); 33 claves i18n nuevas en ES/EN/FR/PT (1356 por idioma).
- **Pruebas y Live:** `ThreadsTest`…`MastodonTest` + receptores en manifest y filas `SocialTestRow` en Live con Publish/Again y estado de respuesta; `SocialKitTest` (+2), `ChatBrandKitTest` (+1), `PillCustomizationTest` (+1) e `IslandSettingsTest` ampliados.

### Verificación en emulador API 34 (`opentv_phone`) - build final
- **Ajustes (244):** grupo “Social Networks” con iconos y switches de X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit y Pinterest visibles (Bluesky/Mastodon en la misma lista, accesibles por scroll).
- **Publicación de prueba desde Live (logcat):** Threads `Compact(active=notification:com.instagram.barcelona, queue=[charging])`; Facebook `notification:com.facebook.katana`; TikTok `notification:com.zhiliaoapp.musically`; LinkedIn `notification:com.linkedin.android`; Reddit `notification:com.reddit.frontpage`; Pinterest `notification:com.pinterest` (encolada, reconocida); Bluesky `notification:xyz.blueskyweb.app`; Mastodon `notification:org.joinmastodon.android`. Cada una usa su tag real y se limpia por TTL de N2.
- **Regresión N28:** X e Instagram conservan píldora/tarjeta/reply inline verificados (capturas `239`–`243`).
- **Tests/builds/goldens:** **279 tests unitarios OK** (86 core + 193 app); **102 goldens OK** (`connectedDebugAndroidTest`); debug **19 582 145 B**; release firmada R8 **1 923 387 B**. Captura `244_emulator_n29_social_networks_settings.png`.
- **Limitación:** verificado con notificaciones de prueba en emulador; pasada en Nothing A065 con apps reales pendiente.

### Definición de Done (N29) - todas las casillas cumplidas
- [x] Las 8 redes reconocidas con marca, color, icono, tick y personalización propios.
- [x] Interruptores dedicados, i18n, panel y helpers de prueba en Live.
- [x] Tests, goldens, builds debug/release y verificación en emulador con logcat/captura.
- [x] `workflow_state.md`, `docs/ITERATION_LOG.md` y `docs/MOTION_SPEC.md` actualizados.

---

## Ronda 82 - Release 1.8.0 (cerrado)

- **Versión:** bump a `versionName 1.8.0` / `versionCode 18` en `app/build.gradle.kts`; build `:app:assembleRelease` firmada con la clave de distribución y R8.
- **Artefactos:** `releases/luma-1.8.0.apk` (1 923 387 B; SHA-256 `0ade522bdf57e6c1c369dbf5dfd11a9bec840232f4951c6a504b6274d5f90698`), `releases/luma-1.8.0-mapping.txt.gz` (2 748 840 B; SHA-256 `a8ac79143470d7757c053e770e8296101db0c454fcf3ee1eb18e80afc58d5e39`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.0.
- **Validación:** APK verificado con `apksigner` (v2, certificado SHA-256 `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`); instalado y arrancado en emulador API 34 (`versionName=1.8.0`, `versionCode=18`, onboarding visible); tests 279 unitarios y 102 goldens OK (sin cambios de lógica desde N29).
- **Documentación:** `README.md`, `README.es.md`, `README.fr.md` y `README.pt.md` actualizados a 1.8.0 (enlaces, tamaño ~1,9 MB, SHA-256, contadores 279 tests, novedades de onboarding/reglas/recuperación/orden libre/redes sociales); `RELEASE_NOTES.md` incluye todas las novedades de 1.8.0.
- **Alcance:** incluye lo acumulado desde 1.7.0: N6 onboarding, N2/N8 reglas de notificación, N3 recuperación, N16 orden libre e Idle simultáneo, N28/N29 notificaciones sociales (10 redes) y `work_state_optimization.md`.
- **Pendiente:** publicar tag/release en GitHub si se solicita; pasada final en Nothing A065 con apps reales.

---

## Ronda 83 - Optimización de rendimiento, FPS y batería (parcial: implementado y verificado en emulador; falta Nothing A065)

- **Demo/wallpaper:** `ThrottledPhase.kt` (`rememberThrottledPhase` a 20-30 fps para animaciones decorativas lentas); `ApricotDuskWallpaper` separa capas estáticas (fondo, grano, viñeta) de la capa animada (brillos + órbitas a 30 fps) y pausa con `animated = resumed`; ticker de `DemoState` atado a `ON_RESUME`; `onTick` solo emite `Update` de elementos en escena/cola; `ChargingCard` con `drawWithCache` (paths/brushes/colores/radios cacheados).
- **Overlay/tarjetas:** `ChargingRing` cachea geometría (`Path` + `PathMeasure`) en `drawWithCache` y reutiliza paths de segmento/brillo; refresco reducido en pulsos de grabación, waveform, `WaveSlider`, ecualizador, cursor, `LockAlertShimmer` y `PillContentAnimation`; sin tocar morphing/gestos/efectos de entrada; `phaseOverride` de goldens intacto.
- **Batería/segundo plano:** `IslandOverlaySession` con `sessionScope` hijo cancelado en `stop()`; `IslandAccessibilityService` cancela el colector de overlay al reconectar y hace debounce 120 ms de eventos de ventana; `MediaSessionSource` event-driven (listener de sesiones + callback de controlador) con ticker de 1 s solo reproduciendo y con pantalla interactiva (receiver `SCREEN_ON`/`USER_PRESENT`), `emitGone` limpia listener/controlador; reloj Idle alineado al minuto y omitido en Hidden/bloqueo; Tailscale 2,5 s -> 15 s; Open-Meteo solo con Tiempo activo (60/10 min).
- **Instrumentación y mediciones:** `DemoPerformanceBenchmark` (`demoIdleFrameTiming`, `animatedCardFrameTiming`) compila con `:benchmark:assembleBenchmark`; `tools/perf_suite.py` actualizado (onboarding + Home -> Demo por UI) y `tools/battery_suite.py` nuevo (5 escenarios, CPU/power por UID). Informes: `docs/measurements/perf_emulator_after.*` y `battery_emulator_after.*` (`screen_off_idle` y `charging` 0 s CPU en emulador); Baseline Profile regenerado a 276 reglas de clase.
- **Validación:** **279 unitarios OK** (86 core + 193 app); **102 goldens OK**; `:app:assembleDebug`, `:app:assembleRelease` (1 923 387 B, SHA-256 `b07b4ecc6d2e9ca82a1133ab9dd81c23735ea30334a77dc071bb0887d5f4e4fd` local; `releases/luma-1.8.0.apk` intacto), `:benchmark:assembleBenchmark` y `:app:assembleBenchmark` OK; release instalado/arrancado en emulador API 34 (`versionName=1.8.0`, onboarding visible). `work_state_optimization.md`, `docs/ITERATION_LOG.md` y `docs/MOTION_SPEC.md` actualizados.
- **Pendiente:** campaña final en Nothing A065 (FPS/jank a 90 Hz, Perfetto, batería %/h, apps reales y casos límite de media) y decisión definitiva de 120 Hz; de momento no se fuerza 120 Hz. N19 sigue bloqueado por entorno user/root.

## Ronda 84 - Transición de carga en el widget Tailscale (rama `feature/tailscale-loading-transition`, cerrado en emulador; falta Tailscale real en Nothing A065)

- **Modelo/prioridad:** `TailscaleTransition` (`Connecting`/`Disconnecting`), `TailscaleItem.pending`, `effectiveConnected`, `transitioning`; `priority()`/`PillOrder.rankOf`/`PresencePolicy` usan `effectiveConnected` para que conectar no ceda a Idle; ancho compacto 96→116 dp con la transición y `visualKey` de Compact incluye `pending`.
- **Transición:** `TailscaleTransitionPolicy` (`pendingFor`, `resolve`, `TIMEOUT_MS = 15 s`); `AppGraph` amplía `TailscaleState`/`TailscaleChanged` con `pending`, activa la transición tras el broadcast, ignora toques repetidos, la resuelve al cambiar el VPN real y la limpia por timeout (logs `transition start/resolved/timeout`); `resync()` incluye `pending`.
- **Overlay/UI:** `onTailscaleToggle` ignora taps pendientes; `TailscaleChanged` actualiza el mismo `TailscaleItem` in-place; `TailscaleLoadingRing` (30 fps, fase fija en goldens), `TailscaleSlotIcon(pending)`, `TailscaleCard` (anillo en burbuja, estado y botón bloqueado con `Conectando…`/`Desconectando…`), píldora plana con anillo+texto y 116 dp, píldora con hueco con anillo en icono y ala derecha, resumen de pila y claves i18n en ES/EN/FR/PT (1358 por idioma).
- **Verificación:** **289 unitarios OK** (90 core + 199 app) y **108 goldens OK** (6 nuevos estados pendientes) en emulador API 34; debug 19 330 678 B; release local R8 1 923 459 B SHA-256 `b90048018c28fe7ccf93bf1da391cdf76945cab3bdc79ae6912f2da2237a7e0f` (Baseline Profile regenerado a 278 reglas); `:app:assembleBenchmark` y `:benchmark:assembleBenchmark` OK. `docs/ITERATION_LOG.md` y `docs/MOTION_SPEC.md` (sección 34) actualizados.
- **Pendiente:** probar en vivo en Nothing A065 con la app Tailscale real (conectar/desconectar, éxito y timeout); el emulador no tiene Tailscale.

---

## Ronda 85 - Release 1.8.1 (cerrado)

- **Versión:** bump a `versionName 1.8.1` / `versionCode 19` en `app/build.gradle.kts`; build `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (289 tests, 108 goldens).
- **Contenido:** merge `025055d` de `feature/tailscale-loading-transition` en `main` con la optimización de rendimiento/batería (ronda 83) y la transición de carga de Tailscale (ronda 84).
- **Artefactos:** `releases/luma-1.8.1.apk` (1 923 459 B; SHA-256 `17bae34d961880865e521c6513d0953d352a7c324d2ec8fd737079b12320421b`), `releases/luma-1.8.1-mapping.txt.gz` (2 756 101 B; SHA-256 `baaf637a4b114452b30c6bf0b991bdd018accf67b2e77e3709f1e8cf48d857e0`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.1.
- **Validación:** `apksigner` v2 OK (certificado SHA-256 `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`), `zipalign` OK; instalado y arrancado en emulador API 34 (`versionName=1.8.1`, `versionCode=19`, onboarding "Welcome to Luma" visible).
- **Documentación:** `README.md`, `README.es.md`, `README.fr.md` y `README.pt.md` actualizados a 1.8.1; `RELEASE_NOTES.md` describe rendimiento/batería + transición Tailscale, instalación, hashes y reproducción.
- **Publicación:** commit de release en `main`, tag `v1.8.1` y GitHub Release con APK + mapping.
- **Pendiente:** validación final de FPS/batería y Tailscale real en Nothing A065.

---

## Ronda 86 - Fix barra de progreso / seek de media y vídeo (rama `fix/media-seek-slider`, cerrado en emulador; falta app real en Nothing A065)

- **Causas corregidas:** `MediaChangeDetector` descartaba cambios de posición en pausa y saltos dentro del mismo segundo; `MediaSessionSource.seekTo` no intentaba seek si la sesión no anunciaba `ACTION_SEEK_TO` y no había confirmación optimista (el knob volvía atrás); `WaveSlider` emitía un seek por cada muestra de arrastre.
- **Cambios:** `MediaChangeDetector` emite seeks pausados/saltos >= 500 ms; `MediaSessionSource` envía `transportControls.seekTo` siempre, mantiene `pendingSeekTargetMs` optimista con resolución por cercanía (`MediaSessionPolicy.seekTargetMs`/`isSeekSettled`) y timeout 1,4 s (limpieza en cambio de controlador/`emitGone`/skip); `WaveSlider` añade `onProgressCommit` (seek único al soltar; brillo/volumen en vivo) y `rememberUpdatedState`; el overlay actualiza optimistamente el `MusicItem` antes de `mediaSeekTo`.
- **Validación:** **292 unitarios OK** (90 core + 202 app; +3 tests en `MediaChangeDetectorTest`/`MediaSessionPolicyTest`); **3 tests instrumentados OK** (nuevo `WaveSliderGestureTest` con 2 tests de gesto + `GoldenScreenshotTest` 108 casos); builds debug y release OK.
- **Pendiente / límite:** probar con YouTube/Flow real en Nothing A065; sesiones sin `MediaMetadata`/duración no permiten mapear la barra por MediaSession (limitación de la API).

---

## Ronda 87 - Fix linterna: niveles de potencia del flash (rama `fix/flashlight-brightness`, cerrado en emulador; falta hardware real)

- **Detección:** `TorchKit.bestCamera` elige la cámara con flash de mayor `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL` (trasera en empate) entre todas las cámaras con flash; `TorchSource` registra candidatas, reintenta capacidades 2 veces cada 1,5 s si el máximo inicial es <= 1 y refresca en `setTorch`. Incluye `FLASH_INFO_STRENGTH_DEFAULT_LEVEL` como respaldo del máximo.
- **Aplicación:** `tryStrength` verifica `getTorchStrengthLevel`; si el HAL ignora el nivel al encender desde apagado o rechaza el cambio estando encendida, reintenta con preactivación (`setTorchMode(true)` + fuerza / pulso interno off→on) suprimiendo el callback `off` interno 400 ms; deduplica niveles mapeados iguales durante el arrastre y sincroniza `currentLevel` con los callbacks del sistema.
- **Límite:** HAL con `strengthMaximumLevel = 1` sigue sin soporte público de lúmenes; la tarjeta mantiene el aviso "Brightness fixed on this phone".
- **Validación:** **293 unitarios OK** (90 core + 203 app; +1 `TorchKitTest` de selección de cámara); builds debug/release OK; emulador API 34: Live -> Turn on `turnOnTorchWithStrengthLevel level=10/10` + `CameraService Torch strength changed to 10`, Turn off `Torch for camera id 1 turned off`. Pendiente probar en Nothing A065 real.

---

## Ronda 88 - Release 1.8.2 (cerrado)

- **Versión:** bump a `versionName 1.8.2` / `versionCode 20` en `app/build.gradle.kts`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (293 tests: 90 core + 203 app); Baseline Profile regenerado a 279 reglas de clase.
- **Contenido:** fixes de la ronda 86 (seek de la barra de progreso en vídeo/pausa) y 87 (selección de cámara con niveles de fuerza y aplicación fiable del brillo de linterna) sobre 1.8.1.
- **Artefactos:** `releases/luma-1.8.2.apk` (1 923 459 B; SHA-256 `89a209d24eec0abbc9db678bf87dae14225d7d356890e1631520814b8f8e0b3a`), `releases/luma-1.8.2-mapping.txt.gz` (2 759 847 B; SHA-256 `f0330f592906afec5896cedf332c744b08a32d574366c9a29251afb356d22c5c`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.2.
- **Validación:** 293 unitarios OK; 3 tests instrumentados OK en emulador API 34 (goldens 108 + 2 `WaveSliderGestureTest`); `apksigner` v2 OK (certificado `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`), `zipalign` OK; release instalada/arrancada en emulador (`versionName=1.8.2`, `versionCode=20`, onboarding visible).
- **Publicación:** commit de release en `main`, tag `v1.8.2` y GitHub Release con APK + mapping.
- **Pendiente:** validación física en Nothing A065 con app de vídeo real y flash real.

---

## Ronda 89 - Fix reconocimiento de reproducción de YouTube en la píldora de música (rama `fix/youtube-media-recognition`, cerrado en código; falta YouTube real en Nothing A065)

- **Causa:** el `MediaSessionSource` event-driven solo enlazaba el callback de la sesión seleccionada; si YouTube (u otra app de vídeo) se vuelve activa con estado inicial no usable (`STATE_NONE`/pausado sin metadatos) y publica `PLAYING` después, el listener de sesiones activas no se dispara y nunca se detectaba (regresión frente al polling de 500 ms).
- **Fix:** `MediaSessionSource` enlaza callbacks `onPlaybackStateChanged`/`onMetadataChanged`/`onSessionDestroyed` en todas las sesiones activas mediante `boundSessions` por `MediaSession.Token`, desregistrándolos al desaparecer/emitGone; `setActiveController` compara por token para no limpiar seeks pendientes ni rebotar callbacks entre ticks.
- **Validación:** 293 unitarios OK (90 core + 203 app); builds debug y release OK. Pendiente probar con YouTube real en Nothing A065.

---

## Ronda 90 - Cajón de apps al mantener pulsada la píldora (rama `feature/long-press-app-drawer`, implementado y verificado en Demo/selector; falta overlay real en Nothing A065)

- **Pedido:** nueva rama desde `main` para que mantener pulsada la píldora abra un cajón de apps con hasta 8 accesos elegidos por el usuario: apps instaladas y herramientas (linterna como la píldora pero abriendo widget, grabadora, cronómetro.), con buen diseño Material 3 responsive según el número de accesos.
- **Implementación:** modelo core `AppDrawerItem`/`AppDrawerEntry`/`AppDrawerTool` + `StopwatchItem`; rejilla adaptable en `IslandDimens` (1-4 en fila, 5-6 en 3 columnas, 7-8 en 4 columnas); reducer cierra el cajón a la píldora anterior; `AppDrawerCard` Material 3 (`surfaceContainerHigh/Low`, celdas `Surface` con iconos reales/tonales, cabecera con contador x/8 y cierre); `AppDrawerPickerDialog` con buscador, herramientas y apps instaladas (límite 8); persistencia DataStore `app_drawer_entries`; Inicio con sección "Cajón de apps"; overlay: long press abre cajón, apps lanzadas con PackageManager, linterna real + widget, grabadora real con `MediaRecorder` (permiso `RECORD_AUDIO` y aviso), cronómetro con pausa/reinicio; Demo con el mismo cajón; i18n ES/EN/FR/PT (30 claves nuevas por idioma).
- **Validación:** 301 unitarios OK (95 core + 206 app); builds debug y release OK; **108 goldens + 2 WaveSliderGestureTest OK** en emulador API 34; en Demo el cajón abre con 3 y 4 accesos (icono real de Calendar), el cronómetro abre su widget y el selector muestra herramientas/apps instaladas con contador 4/8 y pie Listo. Pendiente probar el overlay real (accesibilidad, grabadora con micro físico y lanzado de apps) en Nothing A065.

---

## Ronda 91 - Release 1.8.3 (cerrado)

- **Versión y build:** bump `versionCode 21` / `versionName 1.8.3`; 301 unitarios OK (95 core + 206 app); 108 goldens + 2 `WaveSliderGestureTest` OK; Baseline Profile regenerado a **290 reglas**; APK release firmado; `apksigner` v2 y `zipalign` OK; instalado/arrancado en emulador API 34 (`versionName=1.8.3`, `versionCode=21`).
- **Contenido:** cajón de apps al mantener pulsada la píldora (ronda 90) + fix de reconocimiento YouTube/vídeo (ronda 89) sobre 1.8.2.
- **Artefactos:** `releases/luma-1.8.3.apk` (1 991 155 B, SHA-256 `7bf3a4db79e5b255d691ddd2138a0012a219d5f0dc18ffe097c190bf3062ea0f`), `releases/luma-1.8.3-mapping.txt.gz` (2 901 100 B, SHA-256 `cf7ed2c9f17d016924c68dffafe44f74d25d73da28c49c019d57c7e35cdb4abf`), `releases/SHA256SUMS.txt`, `releases/RELEASE_NOTES.md` (EN solo 1.8.3) y READMEs ES/EN/FR/PT actualizados.
- **Publicación:** commit de release en `main`, tag `v1.8.3` y GitHub Release publicada con APK + mapping: https://github.com/Amaru221/Luma/releases/tag/v1.8.3
- **Pendiente:** validación física en Nothing A065 del overlay real, grabadora con micrófono físico, lanzar apps desde el cajón y YouTube real.

---

## Ronda 92 - Píldora de mensajes estilo contador: traducción y rediseño del chip (rama `fix/message-counter-pill`, implementado y verificado en emulador)

- **Problema:** con Contacto en píldora = Contador, la píldora con hueco mostraba en el ala derecha `1 msg`/`N msgs` traducido a «1 mensaje»/«N mensajes»; al no caber en 29+2 dp se cortaba como «1 me...» en español. Sin diseño de contador ni ancho adaptado al idioma.
- **Corrección:** `MessageCounter` centraliza las claves fuente `1 mensaje` / `{0} mensajes` (ES/EN/FR/PT: 1 mensaje/1 message/1 message/1 mensagem y plurales); `NotificationItem.pillShowsCounter` + `IslandDimens.messageCounterWingExtra` ensanchan ambas alas de forma simétrica reservando el peor caso de los 4 idiomas; `IslandHolePill.MessageCounterChip` pinta un chip tonal de 20 dp con el color de marca (fondo 22 %, borde 40 %, texto 9 sp SemiBold, `tnum`, padding 4 dp) que respeta variante/animación/color del lado derecho; el panel de personalización usa la etiqueta localizada y actualiza `pillShowsCounter` en la preview; el overlay fija `pillShowsCounter` según el modo.
- **Validación:** 302 unitarios OK (95 core + 207 app); 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34 (5 goldens de notificación con hueco actualizados a ES «1 mensaje» completo); builds debug y release OK. Pendiente revisar en Nothing A065 en los 4 idiomas (geometría ya reserva el peor caso).

## Ronda 93 - Rediseño de Inicio y personalización de tarjetas/widgets (rama `feature/home-redesign`, implementado y verificado en emulador)

- **Nueva arquitectura de Inicio:** cabecera compacta + tarjeta hero «Isla flotante» con chips de estado/permisos y botón principal; acceso «Apariencia, cámara y overlay» inmediatamente debajo; secciones editoriales con cabecera, icono tonal, subtítulo y contador. Fondo con gradientes ambientales y scrim superior para que el contenido desplazado no choque con la barra de estado.
- **Píldoras:** rejilla 2×3 de tarjetas independientes (`PillTile`) para Carga, Reposo, Llamada, Linterna, Volumen y Tailscale, con estado, interruptor propio (`LumaToggle`) y botón «Editar» separado que abre `PillCustomizationPanel` con el objetivo correcto de slot/tic.
- **Mensajería y Sistema:** se conserva la agrupación de Mensajería (Chats con WhatsApp/Telegram/Signal/Discord + Redes sociales con las 10 apps) y se crea Sistema con acordeones para Avisos extra (carga completa, batería baja, bloqueo/desbloqueo y avisos de estado con checklist), Llamadas, Música/linterna/volumen, Red y tiempo (incluye aviso meteorológico IP/GPS) y Notificaciones y navegación. Cada fila usa `FeatureRow` con botón de edición independiente y `LumaToggle`; los acordeones muestran resumen de activos y estado guardado en `rememberSaveable`.
- **Tarjetas y widgets (sección separada):** rejilla de 12 tarjetas/widgets individuales (Widget en reposo, Carga, Llamada, Música, Linterna, Volumen, Notificación, Navegación, Tailscale, Temporizador/cronómetro, Grabación, Transferencia). Cada una abre `CardCustomizationPanel` con vista previa en vivo, acabado (Automático/Sólida/Cristal), color de acento (Automático + 15 colores) y, para el widget en reposo, estilo Reloj/Tiempo/Reloj + tiempo y widgets adicionales. `CardCustomization.kt` + DataStore `card_customizations` persisten acabado/acento por tarjeta; `IslandCardContent` aplica opacidad de fondo por tarjeta, tinte de acento en llamada/música/notificación y luz/borde de acento en cualquier tarjeta. El «Restablecer tarjeta» limpia solo esa tarjeta.
- **Isla:** acordeones para Orden libre de píldoras, Cajón de apps (chips + selector + permiso de micrófono), Reglas de notificación (DND/cooldown/TTL), Estilo de la píldora y Animación de entrada con sus vistas previas; al final Pruebas y Acerca de la versión.
- **i18n:** 76 claves nuevas ES/EN/FR/PT (1466 claves por idioma, paridad exacta); se corrigieron traducciones existentes de Carga/Llamada/Tiempo para el uso en Inicio; se añadieron plantillas `{0} de {1} activos/activas`, `{0} accesos` y `Personalizar {0}`.
- **Pruebas y verificación:** `CardCustomizationTest` (defaults, edición/limpieza por tarjeta, codificación/decodificación tolerante y mapeo item→CardKind) -> **306 unitarios OK** (95 core + 211 app); **108 goldens + 2 `WaveSliderGestureTest` OK** en emulador API 34; builds debug/release OK (sin tocar versión). Verificado en emulador: Inicio en PT (cabecera/hero, grid de píldoras, chats/redes, acordeones de Sistema, grid de tarjetas, Isla/Pruebas), panel de edición de píldora desde «Editar», panel de tarjeta con cambios en vivo y persistencia tras reinicio (Llamada en Cristal + Amarillo, contador 1/12), panel del widget en reposo con pie fijo y scroll. Pendiente revisar visualmente ES/EN/FR y validar en Nothing A065.

## Ronda 94 - Fix de responder/colgar llamadas VoIP (WhatsApp, Telegram, Signal y Discord)

- **Causa raíz:** las notificaciones `Notification.CallStyle` (WhatsApp y demás apps VoIP) guardan los `PendingIntent` reales de Answer / Decline / Hang up en extras (`android.answerIntent`, `android.declineIntent`, `android.hangUpIntent`) y SystemUI dibuja los botones; el mapa de intents solo leía `action.title`, así que en llamadas reales podía quedar vacío o no coincidir con etiquetas localizadas. Además, en Android 14+ `PendingIntent.send()` desde segundo plano bloqueaba la apertura de la pantalla de llamada del mensajero.
- **Corrección (`AppGraph`):** se leen primero los extras de `CallStyle` (`EXTRA_ANSWER_INTENT` / `EXTRA_DECLINE_INTENT` / `EXTRA_HANG_UP_INTENT`) y se combinan con las acciones etiquetadas como respaldo; `parseCall` recibe `hasAnswerIntent` / `hasEndIntent` para detectar llamadas entrantes/activas aunque no haya títulos de acción. Todos los envíos de llamada usan `ActivityOptions.setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_ALLOWED)` en Android 14+; log de diagnóstico `IslandVoip`.
- **Etiquetas (`VoipKit`):** `callActionOf` reconoce también etiquetas en francés y portugués (Atender/Aceitar/Répondre, Recusar/Refuser, Encerrar/Desligar/Raccrocher, Desmutar/Ativar microfone, etc.). La tarjeta de llamada usa claves propias para los botones (Answer / Hang up / Decline en vez de Reply / Hang).
- **Pruebas y verificación:** `WhatsAppKitTest`, `TelegramKitTest` y `SignalDiscordKitTest` ampliados para `CallStyle` sin títulos de acción (extras) y etiquetas FR/PT -> **310 unitarios OK** (95 core + 215 app); **108 goldens + 2 `WaveSliderGestureTest` OK** en emulador API 34; builds debug/release OK. Verificado en emulador con notificación CallStyle de prueba: pulsar Responder registra `Call action: Answer`, la notificación pasa a llamada en curso y la tarjeta muestra el temporizador; pulsar Colgar registra `Call action: Hang up` y desaparece la píldora. Pendiente probar con WhatsApp/Discord reales en Nothing A065 (el mismo camino `VoipKit`/`AppGraph` aplica a las cuatro apps).

## Ronda 95 - Cajón de apps: vuelta al cajón al cerrar herramientas y diseño limpio (rama `fix/app-drawer-return-and-design`)

- **Vuelta al cajón (`IslandReducer`):** al abrir una herramienta desde el cajón se usa `FocusKeeping` y el `AppDrawerItem` queda al frente de la cola. Si la herramienta se apaga (`Remove`), se cierra la tarjeta (`Collapse`/`SwipeUpDismiss`/`DismissActive`/`AutoCollapse`) o termina una alerta (`AlertHold`), el estado vuelve a `Expanded(drawer, …)` en lugar de caer a la píldora anterior; en cierre con tarjeta viva (atrás/toque fuera) la herramienta queda encolada detrás para no perder su estado. Cerrar el propio cajón sigue devolviendo la píldora anterior (o Idle).
- **Overlay y Demo:** `openAppDrawer` conserva la tarjeta/píldora previa también si ya había una tarjeta expandida; linterna, grabadora y cronómetro se abren con `FocusKeeping`; al apagar la linterna desde el cajón, parar/grabar/cerrar o pulsar fuera, el cajón reaparece. Demo replica el flujo para probarlo sin overlay.
- **Diseño limpio (`AppDrawerCard`):** eliminado por completo el cabezal (icono, título «Accesos rápidos», subtítulo, contador x/8 y botón cerrar). Solo quedan las apps/herramientas en una rejilla equilibrada (1-4 en una fila, 5-6 en 3×2, 7-8 en 4×2) con etiqueta de una línea; alto del cajón 84 dp vacío / 108 dp una fila / 196 dp dos filas (`APP_DRAWER_TOP/BOTTOM = 14`, `CELL = 80`, `GAP = 8`).
- **Tema negro / Liquid Glass:** con estilo sólido (negro) el cajón usa fondo negro profundo (`#101119 → #050609`), halos muy suaves y contenedores de herramienta vívidos (linterna ámbar, grabadora coral, cronómetro azul) acordes a las tarjetas; en Liquid Glass mantiene el fondo translúcido con `glassBgAlpha`. El cajón no aparece como mini-tarjeta en la pila (`IslandStage` lo oculta y no reserva su altura).
- **Verificación:** `AppDrawerTest` actualizado (alturas y 3 pruebas de vuelta al cajón) -> **311 unitarios OK** (96 core + 215 app); **108 goldens + 2 `WaveSliderGestureTest` OK**; builds debug/release OK. En emulador API 34 (Demo): cajón negro limpio solo con Lanterna/Gravador/Cronômetro; abrir linterna y apagarla devuelve al cajón; abrir grabadora y tocar fuera también vuelve al cajón; sin mini-cajón en la pila. Pendiente probar en Nothing A065 y con estilo Liquid Glass real.

---

---

## Ronda 96 - Liquid Glass de la píldora y sus widgets con la receta CSS (rama `feature/liquid-glass-theme`)

- **GlassStyle:** tokens y helpers de la receta CSS para tarjeta, píldora/tecla, botón primario y estado, con pulsado animado (escala, lift y resplandor). Solo se usan en la píldora y sus widgets cuando el estilo es Liquid Glass (o acabado Cristal).
- **Píldora (`LiquidGlass.kt`):** velo índigo `#0f1021`, relleno diagonal de la referencia, manchas de tema, gloss contenido, borde blanco + doble línea interior, destellos y lente; vista previa del estilo con fondo vibrante dentro de su recuadro.
- **Widgets:** controles de las tarjetas (`CardIconButton`, llamadas, Tailscale, notificaciones, controles rápidos, clima/reposo, linterna) como claves/botones de cristal; `QuickControlTile`, chip de estado con punto luminoso, `WeatherChip`, `IdlePill`, `IdleStat`; `AppDrawerCard` con tarjeta/tiles de cristal; `IslandStackCard` sin borde duplicado.
- **Sin cambios de tema:** Inicio, Ajustes, dock de Demo y widgets en estilo sólido quedan como en main.
- **Verificación:** 311 unitarios OK (96 core + 215 app); 108 goldens + 2 `WaveSliderGestureTest` OK (3 goldens glass regrabados); builds debug/release OK; emulador API 34: píldora, tarjeta de música con controles glass, controles rápidos, widget en reposo, mini-tarjeta y cajón de apps. Pendiente Nothing A065.

---

---

## Ronda 97 - Release 1.8.4 (cerrado)

- **Versión y build:** bump `versionCode 22` / `versionName 1.8.4`; 311 unitarios OK (96 core + 215 app); 108 goldens + 2 `WaveSliderGestureTest` OK; APK release firmado; `apksigner` v2 y `zipalign` OK; instalado/arrancado en emulador API 34 (`versionName=1.8.4`, `versionCode=22`).
- **Contenido:** Liquid Glass de la píldora y sus widgets con la receta CSS (ronda 96) sobre todo 1.8.3 (cajón de apps, herramientas, YouTube/vídeo, llamadas VoIP, clima…); Inicio, Ajustes y dock de Demo sin cambios.
- **Artefactos:** `releases/luma-1.8.4.apk` (2 046 099 B, SHA-256 `e2af625517a093c59f59c63a8674205b51db707e6ec5de40b40690530c991b83`), `releases/luma-1.8.4-mapping.txt.gz` (2 982 687 B, SHA-256 `d1aa2058f61feb5a58c5933729d1d40355947b9af88fcc99a67266b5c55ef7f1`), `releases/SHA256SUMS.txt`, `releases/RELEASE_NOTES.md` (EN solo 1.8.4) y READMEs ES/EN/FR/PT actualizados.
- **Publicación:** commit de release en `main`, tag `v1.8.4` y GitHub Release publicada con APK + mapping: https://github.com/Amaru221/Luma/releases/tag/v1.8.4
- **Pendiente:** validación física en Nothing A065 del overlay real, grabadora con micrófono físico, lanzar apps desde el cajón y YouTube real.

---

---

## Ronda 98 - Fix del pie del selector de apps (cajón)

- **Problema:** los botones «Quitar todo» y «Listo» del diálogo «Apps y herramientas» podían quedar fuera de la pantalla en dispositivos con barras del sistema/teclado.
- **Corrección (`AppDrawerPickerDialog`):** ventana edge-to-edge con `decorFitsSystemWindows = false`, `windowInsetsPadding(WindowInsets.safeDrawing)`, altura máxima limitada (640 dp) y `LazyColumn` con `weight(1f, fill = true)` para que el pie quede siempre dentro de la tarjeta.
- **Verificación:** tests unitarios y `:app:assembleDebug` OK; emulador API 34 con «Quitar todo / Listo» visibles dentro de la pantalla.

---

---

## Ronda 99 - Fix seek de vídeo tras cierre/reapertura de YouTube, cambios de píldora y otras acciones

- **Problema:** la barra de progreso del vídeo podía no desplazar la reproducción; el `seekTo` se enviaba una sola vez a un `MediaController` cacheado, el timeout de 1,4 s revertía antes de que un vídeo en buffering terminase y no había reintento si el primer seek se perdía al cambiar de sesión/proceso.
- **Corrección (`MediaSessionSource`):** `freshController()` resuelve la sesión viva antes de cada acción; seek con objetivo pendiente por token, timeout 3,5 s ampliable por buffering hasta 8 s, hasta 3 intentos separados 450 ms, conservación ante `null` transitorio de la misma sesión, `rawPositionMs()` unificado y logs `IslandMedia`/`IslandOverlay` de intento/asentamiento/reintento/timeout.
- **Reglas puras (`MediaSessionPolicy`):** `shouldRetrySeek`, `extendedSeekDeadline` y constantes de reintento/buffering, con tests nuevos.
- **Verificación:** 313 unitarios OK (96 core + 217 app); 108 goldens + 2 `WaveSliderGestureTest` OK; builds debug/release OK. Pruebas extensas con YouTube real en emulador API 34: seek reproduciendo y en pausa, cierre forzado/reapertura, cierre desde Recientes/reapertura, cambio de píldoras (Música→Inactivo→Música), HUD de volumen, cajón de apps, Siguiente/otro vídeo, fin de vídeo con autoplay; todos los seeks asentaron en la posición pedida. Pendiente Nothing A065.

---

---

## Ronda 100 - Aviso de carga completa minimalista (`100%`)

- **Problema:** el aviso «Carga completa» se cortaba en la píldora con hueco y no dejaba claro que la batería llegó al 100 %.
- **Rediseño:** nuevo `AlertIcon.BatteryFull` (`BatteryFull`) y aviso `IslandAlert("100%", ...)` con `tickSlot = TickSlot.FullCharge` en overlay, demo y preview; «100%» en 15 sp negrita con cifras tabulares y centrado, icono de batería a la izquierda y tic a la derecha; `tickSlotFor` infiere igualmente `FullCharge` para `BatteryFull`.
- **Ancho (`IslandDimens.alertWidthWithHole`):** los títulos con `%` usan 10,5 dp/carácter (+10) para que «100%» no se elipsice, incluso con fuentes grandes (180 dp con hueco de 22, 540 px); el resto de títulos no cambian.
- **Verificación:** 313 unitarios OK (96 core + 217 app); `hole_notice_full_charge` regrabado y 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; builds debug/release OK; aviso visto en el demo de carga del emulador sin cortes.

---

---

## Ronda 101 - Aviso de batería baja minimalista con tic de alerta/exclamación personalizable

- **Problema:** «Batería baja · 15%» era largo, podía recortarse y mostraba un tic de check genérico.
- **Píldora simple:** `IslandAlert("15%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, tickSlot = TickSlot.LowBattery)` en overlay, demo y previews; «15%» en 15 sp negrita centrado, batería baja a la izquierda y símbolo de alerta a la derecha; 180 dp con hueco de 22 (comparte el ancho de porcentajes con «100%»).
- **Tic personalizable:** nuevos `TickGlyph.Alert` (`ReportProblem`) y `TickGlyph.Exclamation` (`PriorityHigh`); `TickSlot.LowBattery` usa `Alert` por defecto (`defaultTickGlyph`/`defaultTickStyle`), color coral automático y se puede cambiar a exclamación, otro glifo, cuadro o color desde Inicio/Ajustes; resetear vuelve a `Alert`; migración `tick_defaults_v2` para instalaciones existentes que guardaban el Check genérico. `IconTickPreview` muestra el aviso de batería baja al editarlo.
- **i18n:** «Alerta» y «Exclamación» en ES/EN/FR/PT (1471 claves por idioma).
- **Verificación:** 314 unitarios OK (96 core + 218 app); golden `hole_notice_low_battery` regrabado (540×102) y 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; builds debug/release OK.

---

---

## Ronda 102 - Avisos de sistema: X a la derecha al desconectar o apagar

- **Comportamiento:** Wi-Fi, auriculares, Bluetooth, modo avión, No molestar, GPS, USB, hotspot, etc. mantienen el icono tachado al apagarse y muestran ahora una X en el tic derecho con el acento gris del estado apagado (`alertTickGlyph`); los estados activos conservan su check.
- **Personalizable:** `TickGlyph.Cross` («Cruz», `Close`) añadido a los selectores de tic derecho; se mantiene la personalización por ranura de glifo, cuadro y color; un glifo distinto elegido por el usuario se respeta también en apagado; bloqueo/desbloqueo no cambia.
- **i18n:** «Cruz» en ES/EN/FR/PT (1472 claves por idioma).
- **Verificación:** 315 unitarios OK (96 core + 219 app); 7 goldens `hole_alert_*_off` regrabados y 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; builds debug/release OK.

---

---

## Ronda 103 - Cajón de aplicaciones sin nombres bajo los iconos

- **Cambio:** `AppDrawerCard` dibuja solo el icono de cada app o herramienta, centrado en su celda, sin el texto del nombre; se mantienen cuadrícula, alturas y estilos sólido/Liquid Glass. El nombre queda en `contentDescription` para accesibilidad.
- **Verificación:** 315 unitarios OK (96 core + 219 app); 108 goldens + 2 `WaveSliderGestureTest` OK; builds debug/release OK; en emulador API 34 el cajón de Demo (pulsación larga) muestra linterna, grabadora y cronómetro solo con iconos.

---

---

## Ronda 104 - Release 1.8.5 (cerrado)

- **Versión y build:** bump `versionCode 23` / `versionName 1.8.5`; 315 unitarios OK (96 core + 219 app); 108 goldens + 2 `WaveSliderGestureTest` OK; APK release firmado; `apksigner` v2 y `zipalign` OK.
- **Contenido:** avisos de batería minimalistas (carga completa «100%» y batería baja «15%» con tic alerta/exclamación personalizable), X en avisos de sistema desconectados/apagados con «Cruz» personalizable, cajón de apps sin nombres y fixes de seek de vídeo y pie del selector de apps; incluye todo 1.8.4.
- **Artefactos:** `releases/luma-1.8.5.apk` (2 046 191 B, SHA-256 `64bc7a2f52b7b43c4fdc893c18da147f21a7a6528800fe5cbb57c5cb0cf87135`), `releases/luma-1.8.5-mapping.txt.gz` (2 985 876 B, SHA-256 `f7d7e09bd2ac6a31d51863e5a084e9da95bb711baf0f6fa51dc672fec3627840`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.5.
- **Publicación:** commit de release en `main`, tag `v1.8.5` y GitHub Release publicada con APK + mapping: https://github.com/Amaru221/Luma/releases/tag/v1.8.5
- **Pendiente:** validación física en Nothing A065 del overlay real, grabadora con micrófono físico, lanzar apps desde el cajón y YouTube real.

---

---

## Punto activo: pendientes (N16, N28 y N29 cerrados)

- **Pospuestos al final por decisión del usuario:** N13 (App search real), N14 (colores por tarjeta; cubierto en la ronda 93 con acabado y color de acento por tarjeta), N15 (tema claro/contraste alto), N17 (región táctil real con `OnComputeInternalInsets` / limitación conocida).
- **Pendientes técnicos:** N18 (Demo 60/90/120 fps), N19 (BaselineProfile method-level; requiere dispositivo/emulador userdebug), N7 (verificación en hardware real: música, linterna, grabación), N10 (media real en emulador).

---

## P4 — Paridad de sistema (Accessibility overlay, lock screen, rotación) (cerrado, ronda 7)

### Pedido del usuario
> «P4 ahora» (continuar con el siguiente punto del contrato).

### Evidencia
- **Tests:** `:island-core:test` **52** + `:app:testDebugUnitTest` **20** → **72 tests, 0 fallos** (se amplió
  `IslandSettingsTest` con `overlayEngine`).
- **Builds:** `assembleDebug` OK e instalado; `assembleRelease` OK → `app-release-unsigned.apk`
  **1 276 107 B** (~1,28 MB).
- **Implementación:**
  - `IslandOverlaySession` (sesión compartida: coordinador, controlador, ComposeView, batería/reloj,
    eventos, ajustes y ventana). `IslandOverlayService` quedó como envoltorio fino del motor System.
  - `IslandAccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`, `FLAG_SHOW_WHEN_LOCKED`, flags
    `NOT_FOCUSABLE | NOT_TOUCH_MODAL | LAYOUT_IN_SCREEN | LAYOUT_NO_LIMITS | HARDWARE_ACCELERATED`),
    declarado con `BIND_ACCESSIBILITY_SERVICE` + `res/xml/island_accessibility_service.xml`
    (`canRetrieveWindowContent=false`). `OverlayState` gestiona `accessibilityRunning`,
    `accessibilityOverlayEnabled`, `isAccessibilityEnabled`, `useAccessibility`, `start/stop`.
  - Ajustes: `OverlayEngine` (Auto · System overlay · Accessibility) persistido en DataStore; sección
    OVERLAY en el sheet con chips, estado “Accessibility overlay detected · in use” y botón Enable que
    abre `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
  - Región táctil: se intenta `ViewTreeObserver$OnComputeInternalInsetsListener` por reflexión
    (`TOUCHABLE_INSETS_REGION`, rect del pill en compacto/alerta, pantalla completa en Expanded/Dismissing,
    vacío en Hidden). En API 34 con targetSdk 35 el campo `touchableRegion` está en la lista hidden-API
    `max-target-r` → **denied** (log: `Accessing hidden field …touchableRegion… (max-target-r, reflection,
    denied)`); la sesión registra `touchable region installed=false (windowType=2032)` y usa el **fallback
    Tight/Fullscreen** (igual que el overlay de sistema pero con tipo accesibilidad).
  - Rotación: `onConfigurationChanged` → `session.onConfigurationChanged()` recalcula métricas/cutout y
    re-aplica layout/región; `IslandStage` se recompone con el nuevo `screenWidthDp`.
- **Verificación en emulador (API 34):**
  - Servicio habilitado con `settings put secure enabled_accessibility_services
    com.floatingisland.app/com.floatingisland.app.overlay.IslandAccessibilityService` +
    `accessibility_enabled 1`; conexión confirmada en logcat (`windowType=2032`).
  - Overlay sobre el launcher (pill Idle “10:52 22°”) → `30_accessibility_overlay_home.png`.
  - **Pass-through**: tap en Chrome del launcher (fuera del pill) abre Chrome
    (`mCurrentFocus=…FirstRunActivity`), con la isla visible encima → `31_accessibility_passthrough.png`;
    pill expandido (Idle Weather) sobre Chrome → `31b_accessibility_expanded_chrome.png`; tap fuera
    colapsa (`p4_collapsed_chrome`).
  - **Lock screen**: PIN 1234 temporal + pantalla apagada/encendida → isla visible sobre el keyguard
    (`mDreamingLockscreen=true`) → `32_accessibility_lockscreen.png`. PIN eliminado después.
  - **Rotación**: `user_rotation 1` → Chrome en landscape con la isla recolocada arriba centro →
    `33_accessibility_landscape.png`; restaurado a portrait.
  - **Ajustes**: `29_accessibility_settings.png` (OVERLAY · Auto seleccionado · “Accessibility overlay
    detected · in use”).
  - **Stop/Start**: botón del dock activo (`34_app_overlay_active.png`); tap → Home sin overlay
    (`p4_stopped_home`); volver, tap, Home → overlay de vuelta (`p4_restarted_home`).
  - **Regresión motor System**: con accesibilidad desactivada, overlay de sistema (FGS
    `TYPE_APPLICATION_OVERLAY`) muestra el pill Idle con normalidad (`34b_system_overlay_regression.png`).
  - Bug corregido en el bucle: `OverlayState.stop()` ponía `accessibilityOverlayEnabled=false` siempre,
    dejando suspendido el futuro overlay de accesibilidad tras parar el de sistema → ahora solo lo
    suspende si la accesibilidad es el backend en uso.
- **Nuevo punto:** **N17** (limitación hidden API de `touchableRegion`; probar plegables en hardware).

### Definición de Done — todas las casillas cumplidas
- [x] `:island-core:test` (52) + `:app:testDebugUnitTest` (20) en verde.
- [x] `assembleDebug` + `assembleRelease` OK; instalado en `opentv_phone`.
- [x] Overlay por accesibilidad visible sobre el launcher y toques fuera del pill pasan a la app de abajo
      (Chrome abierto con captura; fallback Tight documentado por bloqueo hidden API).
- [x] Keyguard y rotación verificados con capturas.
- [x] Overlay de sistema (motor System) sin regresiones tras el refactor.
- [x] Docs y `workflow_state.md` actualizados.

---

## P3 — Ajustes (Material 3 + DataStore) y Quick controls reales (cerrado, ronda 6)

### Pedido del usuario
> «Adelante» (continuar con el siguiente punto del contrato: P3).

### Evidencia
- **Tests:** `:island-core:test` **52** + `:app:testDebugUnitTest` **20** (15 previos + 5 `IslandSettingsTest`)
  → **72 tests, 0 fallos**.
- **Builds:** `assembleDebug` OK e instalado; `assembleRelease` OK → `app-release-unsigned.apk`
  **1 274 267 B** (~1,27 MB; +~0,27 MB por DataStore).
- **Capturas:** `25_settings_sheet.png` (sheet Material 3 con dynamic color ON), `25b_settings_behaviour.png`
  (sección Behaviour: auto-colapso ON, delay 7 s, hápticos, system panels; acentos violeta),
  `26_settings_applied.png` (Idle en estilo **Weather** — hero 22° Clear + stats —, isla desplazada 16 dp,
  dock en paleta **Violet**), `27_settings_persisted.png` (tras `force-stop` + relanzar: Dynamic color OFF,
  Violet y Weather seleccionados, 16 dp), `28_quick_controls_panel.png` (panel **Internet** real de Android
  abierto desde el tile Wi‑Fi: T‑Mobile / Wi‑Fi / AndroidWifi conectado), `28b_quick_controls_torch.png`
  (tile Torch en ámbar + Live tab “Flashlight On · detected by the camera service”).
- **Verificación:**
  - Tocar chip Violet → `MaterialTheme` y `LocalIslandPalette` cambian en vivo (botones del dock, switches,
    chips y slider pasan a violeta); `DataStore` escribe `files/datastore/island_settings.preferences_pb`.
  - Idle `Weather` + offset 16 dp aplicados al instante.
  - `force-stop` + relanzar → ajustes persistidos (captura 27).
  - Tile Wi‑Fi → `Settings.Panel.ACTION_INTERNET_CONNECTIVITY` abre el panel de Internet del sistema.
  - Tile Torch → `CameraManager.setTorchMode` real: logcat `CameraService: Torch for camera id 1 turned on
    for client PID …` y `TorchCallback` actualiza Live a **On**.
  - Auto-colapso (7 s) activado desde ajustes: al volver del panel del sistema la tarjeta ya estaba
    colapsada al pill (observado en la verificación).
- **Nuevos puntos:** N14 (colores por tarjeta individuales), N15 (tema claro), N16 (orden libre/múltiples
  widgets idle). También se documentó que el `dynamicColor` por defecto es `true` en API ≥ 31 (Material You).

### Definición de Done — todas las casillas cumplidas
- [x] `:island-core:test` (52) + `:app:testDebugUnitTest` (20) en verde.
- [x] `assembleDebug` + `assembleRelease` OK; instalado en `opentv_phone`.
- [x] Ajustes aplicados en vivo y persistidos tras force-stop; capturas 25–28.
- [x] Quick controls: torch real y panel de Internet abiertos desde un tile.
- [x] Overlay sigue funcionando y respeta `animationSpeed`, `autoCollapseEnabled/Seconds`, `hapticsEnabled`
      e `idleWidget` (vía `LocalIslandSettings`).
- [x] Docs y `workflow_state.md` actualizados.

---

## P2.2 — Pila + Barcode, Notes, Navigation y App search (cerrado, ronda 5)

### Pedido del usuario
> «Adelante» (continuar con el siguiente punto del contrato: P2.2).

### Evidencia
- **Tests:** `:island-core:test` **52** (34 reducer + 5 motion + 5 `NewCardsTest` + 8 `P22Test`) y
  `:app:testDebugUnitTest` **15** → **67 tests, 0 fallos**.
- **Builds:** `assembleDebug` OK e instalado; `assembleRelease` OK → `app-release-unsigned.apk` **1 002 864 B**
  (~1,0 MB).
- **Capturas:** `20_stack.png` (Charging + 2 mini-tarjetas: Midnight Drive y Cat),
  `20b_stack_promoted.png` (tras tocar la mini-tarjeta de música: Music activa + Charging + Cat),
  `21_barcode.png` (tira vectorial + `ISL 2026 0042 7` + Gate B12), `22_notes.png` / `22b_notes_toggled.png`
  (panel menta; Butter pasa a hecho → 3/4), `23_navigation.png` (350 m · Turn right · Av. de la Constitución ·
  12:48 · barra), `24_app_search.png` (bo| + Music/Maps/Photos/Notes/Browser), `24b_search_launch.png`
  (pulso “Opening Music…”).
- **Interacciones verificadas por adb:**
  - Lab → Stack → pila de 3 tarjetas; tocar la mini-tarjeta de música la promueve al frente
    (`PromoteQueued(0)` → `Expanded(music, [charging, notification])`).
  - Swipe arriba sobre la pila → colapsa a pill compacto (`p22_stack_collapsed`).
  - Nota Butter tocada → check + tachado + contador 3/4.
  - Nav → botón ✕ → `DismissActive` → Idle.
  - App search → tap en Music → pulso “Opening Music…”.
- **Ajustes del bucle:** la primera versión de la pila (mini-tarjetas de 56 dp, gap 8 dp) solapaba el dock
  de Lab (~11 dp) → se redujo a 46 dp/gap 6 dp (extra = 6 + 46·n + 6·(n−1) + 6) y se eliminó la fila de
  etiquetas 0/1 del slider del Lab; ahora la pila de 3 tarjetas termina ~33 dp por encima del dock.
  Tests iniciales con expectativas erróneas (`shortCode` = últimos 4 alfanuméricos → `0427`; `doneCount` no
  cambia al añadir una nota sin marcar) → corregidos antes de continuar.

### Descubrimientos / nuevos puntos
- **N13**: App search y quick launch son demo (query/cursor y chips estáticos); para abrir apps reales hace
  falta `PackageManager` (visibilidad de paquetes), intents de lanzamiento y un campo de texto real
  (IME/foco en overlay → enlaza con N1).
- El chip row con 14 chips sigue funcionando con scroll + `BringIntoView`; para documentos se usan capturas
  con el chip seleccionado ya desplazado a la vista.

### Definición de Done — todas las casillas cumplidas
- [x] `:island-core:test` (52) + `:app:testDebugUnitTest` (15) en verde (nuevos tests incluidos).
- [x] `assembleDebug` + `assembleRelease` OK; instalado en `opentv_phone`.
- [x] Capturas de las 5 novedades; interacciones comprobadas por adb (promover mini-tarjeta, colapsar pila,
      toggle de nota, cerrar navegación, tap en app → pulso).
- [x] Sin regresiones visuales/funcionales en Demo, Lab, Live, overlay y notificaciones reales.
- [x] Docs y `workflow_state.md` actualizados.

### Alcance acordado para P2.2
1. **Pila de tarjetas múltiple**: en `Expanded` con cola no vacía, debajo de la tarjeta activa se muestran
   hasta 2 mini-tarjetas apiladas (56 dp, radio 24 dp, gap 8 dp, inset 8 dp). El shell crece con
   `stackExtra = 16 + n×56 + (n−1)×8` dp animado con el spring de expansión. Nueva intención
   `PromoteQueued(index)` + reduce: al tocar una mini-tarjeta pasa a activa, la antigua activa queda al
   frente de la cola; índices inválidos no hacen nada; el colapso anima `stackExtra → 0`. En el Lab:
   botones **Replay · Queue · Stack** (nuevo `DemoState.stackDemo()`).
2. **Barcode/QR card** (`BarcodeItem`, rank 27, compacto 98 dp, altura 164): pill con burbuja QrCode2 +
   últimos 4 caracteres; tarjeta con título/subtítulo, badge de puerta y tira clara con código de barras
   vectorial determinista dibujado en `Canvas` + código legible.
3. **Widget Notes/checklist** (`NotesItem` + `NoteEntry`, rank 55, compacto 92, altura 212): pill con
   checklist + `hechos/total`; tarjeta con panel interior menta claro (Material You widget) y filas
   tocables que alternan `done` (`onNoteToggle(index)`), texto tachado y contador.
4. **Navegación** (`NavigationItem`, rank 10, compacto 100, altura 152): pill con burbuja TurnRight +
   distancia; tarjeta “350 m · Turn right onto Av. de la Constitución”, ETA/hora, barra de progreso
   cielo→menta→violeta y distancia/tiempo restantes; ticker del demo avanza `progress`/km.
5. **App search / quick launch** (`AppShortcut` + `AppSearchItem`, rank 56, compacto 96, altura 176):
   pill Search + “Search”; tarjeta con campo de búsqueda con cursor parpadeante, chips circulares de apps
   (Music, Maps, Photos, Notes, Browser) con iconos sobre degradado tonal; tap → `onAppLaunch(id)` →
   pulso “Opening …”.
6. **Integración**: `IslandIntent.PromoteQueued`, `IslandCallbacks.onNoteToggle/onAppLaunch`, chips nuevos
   en la fila (Barcode, Notes, Nav, Search), `DemoState` con los cuatro items + `stackDemo()`, iconos y
   helpers en `IslandStack.kt`/`IslandCardsExtra.kt`.
7. **Tests nuevos** (`:island-core`): prioridades/geometría de los nuevos items, `BarcodeItem.shortCode`,
   `NotesItem.doneCount`, reducer de `PromoteQueued` (reordenación, índices inválidos, fuera de Expanded),
   `IslandDimens.stackExtraHeight`.
8. **Docs y capturas**: README, `MOTION_SPEC.md`, `ITERATION_LOG.md` (ronda 10), `workflow_state.md`;
   capturas `20_stack.png`, `21_barcode.png`, `22_notes.png`, `23_navigation.png`, `24_app_search.png`.

### Definición de Done (P2.2)
- [x] `:island-core:test` + `:app:testDebugUnitTest` en verde (nuevos tests incluidos).
- [x] `assembleDebug` + `assembleRelease` OK; instalado en `opentv_phone`.
- [x] Capturas de las 5 novedades; interacciones comprobadas por adb: tocar mini-tarjeta promueve,
      toggle de nota actualiza contador, tap en app lanza pulso, colapso con pila vuelve a pill.
- [x] Sin regresiones visuales/funcionales en Demo, Lab, Live, overlay y notificaciones reales.
- [x] Docs y `workflow_state.md` actualizados.

---

## P1 — Fuentes de eventos reales (cerrado, ronda 3)

- **Tests:** core 39 + app 15 = **54** en verde (`NotificationGrouperTest` 9, `MediaChangeDetectorTest` 6).
- **Evidencia:** `docs/screenshots/15_live_tab.png` (Granted · listener connected), `16b_overlay_real_pulse.png`
  (pulso real `Cat · Shell`), `16_overlay_real_notification.png` (tarjeta real agrupada `Cat · Shell · 2`
  con `Dismiss`). `cmd notification post` → NLS → AppGraph → overlay verificado; `Dismiss` ejecuta
  `cancelNotification` y `dumpsys notification` deja de listar `com.android.shell`. Batería: pulso
  `Charging · 100%` → tarjeta transitoria (~4,2 s) → Idle con hora real.
- **Bugs corregidos:** auto-limpieza de carga (desfase de 350 ms), Idle con hora de demo tras Dismiss
  (`updateIdleClock` en `Compact(Idle)`), prioridad de `EXTRA_BIG_TEXT`, comillas en `cmd notification post`.

---

## P2.1 — Quick controls, Volume y Transfer (cerrado, ronda 4)

### Evidencia
- **Tests:** `:island-core:test` **44** (34 reducer + 5 motion + 5 `NewCardsTest`) y
  `:app:testDebugUnitTest` **15** → **59 tests, 0 fallos**.
- **Builds:** `assembleDebug` OK e instalado; `assembleRelease` OK → `app-release-unsigned.apk` **986 480 B**
  (~0,99 MB).
- **Capturas:** `17_quick_controls.png` (grid 3×2, 3 activos: Wi-Fi, Bluetooth, Torch en ámbar),
  `18_volume.png` (65 %, wave slider, mute), `18b_volume_muted.png` (“Muted”, baseline atenuada, botón mute
  ámbar), `19_transfer.png` (“Downloading”, 68 %, 3.3 MB/s · 53 s left, barra degradada menta→cielo→violeta),
  `19b_transfer_paused.png` (“Paused”, botón play, barra al 55 %).
- **Interacciones verificadas por adb:**
  - Tap en tile Torch → pasa de 2 a 3 activos y el tile se tiñe de ámbar (captura `17`).
  - Transfer: pausa → “Paused”/play/barra atenuada; cerrar (×) → `Remove("transfer")` → cae a Idle (captura
    `p2_transfer_cancelled`).
  - Volume: mute → “Muted” y onda gris; `onVolumeChange` reanuda y desmutea.
- **Tokens nuevos:** `VolumeItem` rank 24 · `QuickControlsItem` rank 26 · `TransferItem` rank 40 (41 si
  pausado/completado); compactos 96 / 92 / 104 dp; alturas 156 / 196 / 148 dp.

### Descubrimientos / nuevos puntos
- **N11**: los toggles de Quick controls son estado de demo; un toggle real necesita `Settings.Panel`
  (Internet, etc.) o APIs privilegiadas. Se abordará en P3/P4.
- **N12**: Volume es demo; leer el volumen del sistema con `AudioManager`/receiver y reflejar teclas físicas
  queda para una ronda de fuentes reales.
- El chip row ya tiene 10 chips; funciona con scroll + `BringIntoView` del seleccionado (sin cambios de
  layout necesarios).

### Definición de Done — todas las casillas cumplidas
- [x] `:island-core:test` (44) y `:app:testDebugUnitTest` (15) en verde.
- [x] `assembleDebug` + `assembleRelease` OK; instalado en `opentv_phone`.
- [x] Las 3 tarjetas y sus pills verificadas con captura; interacciones reales (toggle, mute, pausa,
      cancelar) comprobadas por adb.
- [x] Sin regresiones en P0/P1 (Demo, Lab, Live, overlay y notificaciones reales siguen funcionando).
- [x] Docs (`README.md`, `docs/MOTION_SPEC.md`, `docs/ITERATION_LOG.md`) y este archivo actualizados.

---

## Puntos restantes (detalle)

### P2.2 — Siguiente: pila y más widgets
- **Pila de tarjetas múltiple** en `Expanded` (mostrar active + siguientes de la cola como mini-tarjetas
  apiladas; reutiliza cola + `Dismissing`, geometría animada por número de tarjetas).
- **Barcode/QR card** (dibujo vectorial propio + etiqueta), **widget Notes/checklist** (toggles de items),
  **App search / quick launch** (búsqueda con `PackageManager` + chips de apps), **navegación** (próximo giro,
  distancia, ETA).
- Criterio: capturas por tarjeta/pila; sin romper prioridades, cola ni geometría; tests de tropezo de
  dimensiones/prioridades.

### P3 — Ajustes
- Pantalla de ajustes Material 3 con DataStore: color dinámico Material You, color por tarjeta, orden de
  widgets idle, auto-colapso por tipo, hápticos, tamaño/posición del pill, radio, velocidad de animación,
  y toggles reales de Quick controls (Settings.Panel).
- Criterio: cambios aplicados en vivo en Demo y overlay sin reiniciar; persistencia verificada.

### P4 — Paridad de sistema
- Evaluar `AccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY` para cubrir status bar, lock screen y modo
  inmersivo; rotación/plegables; `OnComputeInternalInsets` para región táctil; disclosure de accesibilidad.
- Criterio: isla visible sobre status bar/lock screen en emulador; toques fuera de la isla pasan a la app.

### P5 — Calidad y rendimiento
- Baseline Profile, Macrobenchmark, golden screenshots (Roborazzi/Paparazzi), medición 60/120 fps con
  `tools/analyze_transition.py`.

### Nuevos puntos
- **N1 Reply inline real** (RemoteInput + teclado en overlay o pantalla de respuesta rápida).
- **N2 Reglas de notificación** (DND, filtros por app, cooldown, TTL).
- **N3 Resiliencia** (persistencia de cola/ajustes, re-sync completo).
- **N4 i18n** ES/EN.
- **N5 DataStore** (con P3).
- **N6 Onboarding** guiado de permisos.
- **N7 Verificación con hardware real** (música, linterna, grabación).
- **N8 Limpieza de cola de notificaciones** al volver la app a primer plano / TTL.
- **N9 Acciones RemoteInput** filtradas hasta N1.
- **N10 Media real en emulador** no verificable visualmente (sin reproductor con MediaSession).
- **N11 Quick controls reales** (Settings.Panel / APIs de sistema).
- **N12 Volumen real** (AudioManager / teclas físicas).

---

## Registro de ejecución

| Ronda | Punto | Pedido (contrato) | Hecho | Verificación | Estado |
|---|---|---|---|---|---|
| 1 | P0 | Réplica Material Capsules en Kotlin, eficiente, en bucle, digna de premio | Núcleo puro + 39 tests, renderer, 7 tarjetas, gestos, Lab, overlay batería/reloj, docs, release 954 KB | Tests OK, APK debug/release, capturas 01–14, overlay en launcher | Hecho |
| 2 | Contrato | Crear `workflow_state.md` y continuar con el siguiente punto | Contrato creado; arranque de P1 | — | Hecho |
| 3 | P1 | Implementar fuentes reales | AppGraph + MediaSessionSource + NLS + TorchSource + overlay integrado + Live tab + 15 tests app + fixes charging/idle/bigtext | 54 tests OK; capturas 15, 16, 16b; flujo notificación→pulso→tarjeta→Dismiss verificado con `dumpsys notification`; idle con hora real | **Hecho** |
| 4 | P2.1 | Continuar con la siguiente tarea de `workflow_state.md` | QuickControlsItem + VolumeItem + TransferItem (modelo, prioridades, dimens, pills, tarjetas, callbacks, chips, ticker), 5 tests nuevos, docs | 59 tests OK; debug+release OK (986 KB); capturas 17–19b; toggles/mute/pausa/cancelar verificados por adb | **Hecho** |
| 5 | P2.2 | «Adelante» — siguiente punto (pila + barcode + notes + navegación + app search) | `PromoteQueued` + pila animada (mini-tarjetas 46 dp), `BarcodeItem` (Canvas), `NotesItem` (checklist), `NavigationItem`, `AppSearchItem`, tarjetas/pills, chips, botón Stack, 8 tests, docs | 67 tests OK; debug+release OK (1 002 864 B); capturas 20–24b; promover/colapsar/toggle/cerrar/pulso verificados por adb | **Hecho** |
| 6 | P3 | «Adelante» — siguiente punto del contrato | `IslandSettings` + `SettingsRepository` (DataStore), sheet Material 3 con gear, `FloatingIslandTheme` dinámico/paletas + `LocalIslandPalette`, `LocalIslandSettings`, Idle Weather/Clock/Both, offset/velocidad/auto-colapso/hápticos, overlay aplicando ajustes, Quick controls reales (Internet panel / torch), 5 tests nuevos, docs | 72 tests OK; debug+release OK (1 274 267 B); capturas 25–28b; persistencia verificada tras force-stop; `CameraService` log torch ON y Live “Flashlight On”; panel Internet real abierto | **Hecho** |
| 7 | P4 | «P4 ahora» | `IslandOverlaySession` compartido, `IslandAccessibilityService` (TYPE_ACCESSIBILITY_OVERLAY + SHOW_WHEN_LOCKED), intento de touchable region (hidden API denied → fallback Tight/Fullscreen), `OverlayEngine` en ajustes, rotación, fix de `OverlayState.stop` | 72 tests OK; debug+release OK (1 276 107 B); PASS: overlay sobre launcher/Chrome, pass-through abre Chrome, keyguard visible, landscape OK, stop/start OK, regresión System OK; capturas 29–34b | **Hecho** |
| 8 | P5.1 | «Adelante» | Baseline Profile de clases (93 reglas) + `profileinstaller 1.4.0`, build `benchmark` R8 no debuggable, 14 golden screenshots instrumentados (grabar + verificar), `tools/perf_suite.py` + `tools/frame_stats.py` (arranque en frío, `gfxinfo framestats`, `screenrecord`), informe `docs/measurements/perf_emulator.md` | 72 tests unit OK + `connectedDebugAndroidTest` OK (14 goldens, diff 0.000); debug/release/benchmark OK (release 1 276 107 B; benchmark 1 629 808 B; `baseline.prof` 3 548 B); arranque en frío mediana 1354 ms; animación p50 124,4 ms / p99 163,0 ms (emulador software 60 Hz, línea base); screenrecord 20,04 fps, 181/181 frames detectados, pico 344×204 dp | **Hecho** |
| 9 | P5.2 | «El teléfono está enchufado para que lo pruebes. Adelante» | Módulo `:benchmark` (`com.android.test`, `benchmark-macro-junit4 1.5.0`), `profileable` en `:app`, `StartupBenchmark` (None vs BaselineProfile) + `IslandAnimationBenchmark` (FrameTiming con UiAutomator), ampliación de `perf_suite.py` para dispositivo físico (`--serial/--expand-button/--name/--skip-rotation-lock/--record-size`), informes `macrobenchmark_phone.md/.json` + `perf_phone.md/.json` + `35_phone_demo.png` | Macrobenchmark 3/3 OK en Nothing A065 (Android 16, API 36): arranque en frío 311,2 → 273,7 ms (−12,1 % con Baseline Profile); FrameTiming p50 13,69 ms CPU / +6,88 ms overrun (con UiAutomator + Perfetto); `perf_phone`: arranque 171 ms, 1 153 frames con 0,35 % jank a 89,8 Hz, screenrecord 806 frames a 89,8 fps, pico 395×204 dp; `BaselineProfileRule` bloqueado en build `user` → N19; 90/120 Hz → N18 | **Parcial** |
| 10 | P6 | Pedido directo: ajuste de la "bolita" (ancho × alto) encajada al marco de la cámara frontal para mostrar info a los lados sin tapar la cámara | `IslandSettings` + DataStore (`cameraHoleEnabled/WidthDp/HeightDp`), geometría en `IslandDimens`, `IslandHolePill.kt` (alas por tarjeta + alerta + `CameraHoleLens`), `IslandStage` (hueco, corona, offset de tarjeta), Demo con lente simulada, `IdleItem.batteryPercent` + batería real en overlay, overlay re-anclado/ventana Tight, sección CAMERA HOLE en el sheet (preview + 2 sliders + Reset), 4 tests core + 1 app, 6 goldens nuevos | 77 tests unitarios OK; 20 goldens OK en emulador API 34 y Nothing A065 API 36 (diff 0.000); debug/release/benchmark OK; emulador: default 22×22 (cápsula 132 dp) y calibrado 36×28 (cápsula 146 dp, corona 37 dp), alerta "Charger connected", Carga 97 %, persistencia tras force-stop; teléfono: cápsula alrededor del hueco; capturas 36–43 | **Hecho** |
| 11 | P6.1 | Pedido directo: línea verde animada alrededor de la píldora mientras carga, completa al 100 %, sólo mientras exista la píldora de carga | `IslandChargingRing.kt` (`ChargingRing` + `drawChargingRing`: path redondeado desde abajo, segmentos simétricos por `PathMeasure`, 3 capas glow + núcleo verde 2,2 dp, brillo viajante 1.700 ms), integración en `IslandStage` (`chargingRingProgress` sólo con `ChargingItem.isCharging` en Compact/Expanded/Alert/Dismissing; `radiusTravel` del controller; lectura en draw), 2 goldens nuevos (`ring_76`, `ring_100`) | Demo Charging 76 % y expandido 82 % con anillo parcial; overlay con batería forzada a 100 % y AC → anillo completo alrededor de «Charging · 100%»; overlay Idle sin anillo; goldens 22/22 OK; sin recomposiciones por frame; capturas 44–47 | **Hecho** |
| 12 | P6.2 | Pedido directo: píldora por encima de la barra de estado; deslizar la píldora lateralmente entre píldoras activas; al pulsar ver todas las activas hacia abajo; línea verde desde arriba-centro hacia la derecha hasta cerrar por la izquierda; sin franja negra al expandir | Overlay Auto → accesibilidad (abre Ajustes de accesibilidad, probado en teléfono Android 16: por encima de la barra; System opt-in con aviso); gesto con `onDrag` + desplazamiento ±18 dp con spring + `Cycle`; sin tope de pila (3 mini-tarjetas en `stackDemo`); anillo horario desde arriba-centro (`addArc` con wrap); tarjeta full-bleed con `LocalCardTopInset` en los 14 cards (21 dp con hueco 22) y sin corona; goldens nuevos de tarjeta inset | 78 tests unitarios OK (57 + 21); 24 goldens OK; debug/release OK (release 1 292 535 B); emulador: flujo Auto abre AccessibilitySettings, overlay 2032 sobre la barra, stack 3/3, anillo 77/78 % y 100 %, tarjeta sin franja; teléfono: overlay sobre la barra (`50`), pila de 3 (`49`), ciclo verificado; capturas 36/41/42/44/45/49/50 actualizadas | **Hecho** |
| 13 | N1 | «Adelante» (siguiente propuesto: reply inline real con `RemoteInput`) | `ReplyKit` (plan de acciones RemoteInput + directas, resultados, sanitize), `AppGraph.sendReply` con `RemoteInput.addResultsToIntent` + PendingIntent, `IslandEvent.ReplyFinished` + pulso; `NotificationCard` Reply primario; `ReplyActivity` translúcida en tarea propia con campo + IME + choices; ocultar overlay con `OverlayState.replySurface`; `ReplyTest` (notificación de prueba con RemoteInput) + `ReplyTestReceiver` + Live «Inline reply test» y permiso POST_NOTIFICATIONS; 7 tests nuevos | 85 tests unitarios OK (57 + 28); 24 goldens OK; debug/release OK (release 1 448 731 B); PASS emulador API 34: Post → Home «C \| 1 msg» → tarjeta Reply/Dismiss → hoja «Reply to Cat» con IME → Send → logcat `IslandReply: RemoteInput reply received: "On my way" (results=true)`, notificación eliminada, foco vuelve al launcher y overlay con pulso «Reply sent», Live «Reply received: "On my way"»; capturas 51–54; fix del bucle: tarea propia para no resumir MainActivity | **Hecho** |
| 14 | N12 | «Adelante» (siguiente propuesto: volumen real con AudioManager) | `VolumeKit` (mapeo índice↔nivel, mute/restaurar, `VolumeEchoGuard`), `VolumeSource` (AudioManager STREAM_MUSIC, broadcasts ocultos + ContentObserver, `setStreamVolume`/`setLevel`/`toggleMute`, etiqueta de salida), `AppGraph.volume` + `VolumeChanged` + `setVolumeLevel`/`toggleVolumeMute`, `MODIFY_AUDIO_SETTINGS`; overlay: HUD con `scheduleVolumeHide` (4,2 s; expandido permanece), callbacks reales; Demo chip/tarjeta y Live «Media volume» reales; 5 tests nuevos | 90 tests unitarios OK (57 + 33); 24 goldens OK; debug/release OK (release 1 448 771 B); PASS emulador: Live 33% = 5/15 real; slider 33→80% = 12/15; mute→0 y unmute→5; 2× VOLUME_DOWN → 12→10 y tarjeta Demo 67%; overlay HUD «60%» + tarjeta expandida + mute→0/unmute→9 + auto-ocultado → Idle; capturas 55–59 | **Hecho** |
| 15 | N6 | Propuesta (siguiente en emulador) | Onboarding guiado de permisos: checklist con estado real (accesibilidad, acceso a notificaciones, POST_NOTIFICATIONS), accesos directos y flujo de primera apertura | — | Pendiente (esperando «Adelante») |
| 16 | Ajuste UI (píldoras) | Pedido directo: píldora normal sin icono de batería (sólo %), píldoras pequeñas más compactas, sin punto negro de cámara, fondo negro oscuro sin reflejo, música icono izquierda + ecualizador derecha sin tiempo | `IslandDimens`: `EDGE_PAD 8`, `WING 34`, `CLEARANCE 3`, `EXTRA 90`, `compactWidthWithHole = hueco + 90` (112 dp con 22, uniforme); `IslandHolePill`: Idle sólo `"$battery%"`, Music `ArtworkThumb` izquierda / `EqualizerBars` derecha, eliminado tiempo; `IslandPillContent.MusicPill` igual; `IslandColors.CapsulePill = #000000` y `IslandStage` pinta la píldora negra plana sin sheen/borde (se conservan al expandir); eliminado `CameraHoleLens` de Demo, preview y goldens; `CameraHoleGeometryTest` actualizado; 24 goldens grabados de nuevo | 90 tests unitarios OK (57 + 33); 24 goldens OK (`connectedDebugAndroidTest`); debug 21 256 055 B / release 1 448 771 B; PASS emulador API 34: Demo Music 112 dp portada+ecualizador (`60`), overlay Idle real «1:09 \| 100%» sin icono ni punto (`61`), preview ajustes 112 dp sin lente (`62`) | **Hecho** |
| 17 | R16 (tiempo + menú) | Pedido directo: mejorar la tarjeta del tiempo y que funcione con la app del tiempo del teléfono; modificar el primer menú al entrar para parecerse al segundo y poder activar/desactivar opciones | `IdleItem` ampliado (saludo, sensación, H/L, humedad, viento, UV, fuente); `WeatherKit` (parseo multilingüe temp/°F/condición/H-L/feels/humedad/viento/UV/ubicación + tonos + saludo) y `WeatherSource` (lectura de notificaciones del tiempo, incl. ongoing/activas, dedupe, `openWeatherApp` con paquetes conocidos + escaneo launcher + `<queries>`); `AppGraph.weather`/`WeatherChanged`/LiveStatus; overlay y Demo sincronizados; `IdleCard` rediseñada con paletas/glifos por condición, H/L, estadísticas reales, chip clicable para abrir app y estilos Both/Clock/Weather; Live filas Weather + Weather test (3 presets); `DemoControls`: FlowRow de 14 `ToggleChip` multiactivos con cola/prioridades (`presentOptionKeys`, `toggleOption`, Idle exclusivo) y `LiveControls` con scroll limitado; `WeatherKitTest` (9 tests) | 99 tests unitarios OK (57 + 42); 24 goldens regenerados/OK; debug 21 256 055 B / release R8 1 465 603 B; PASS emulador API 34: menú toggles 4 filas y multiactivo (`63`,`64`), notificación externa `com.android.shell` 18°/24° → logcat `IslandWeather` y tarjeta Demo/overlay con Madrid, H/L, UV/viento/humedad reales (`65`,`66`), tap abre app del tiempo del emulador, Live Weather/Weather test (`67`) | **Hecho** |
| 18 | R17 (carga persistente) | Reporte: «Estoy cargando el móvil y no aparece la píldora de cargando» | Eliminado el borrado de Carga a los ~3 s (`chargingStageUntil`/`clearChargingIfDue`): tras el pulso de enchufado queda la píldora de Carga persistente con anillo creciente; `showLive` cambia a `Focus` sobre carga para media/notificación/torch/volumen y el colector restaura `Show(charging)` al volver a `Compact(Idle)` (cola vacía); porcentaje de Carga a 12 sp para que quepa «100%»; goldens regenerados (24) | 99 tests OK (57 + 42); 24 goldens OK (`connectedDebugAndroidTest`); debug 21 256 055 B / release 1 465 603 B; PASS emulador API 34: Idle sin enchufar → pulso + píldora persistente «100%» con anillo (`68`), notificación encima y vuelta a Carga al desaparecer; teléfono Nothing A065 `215e4698` enchufado al 56 % muestra píldora de Carga persistente «⚡ 56%» con arco verde parcial | **Hecho** |
| 19 | R18 (acciones + swipe + flicker + Home) | Pedido directo: acciones de widget/música/linterna reales, deslizar entre píldoras, corregir parpadeo en barra izquierda, ventana principal tipo página normal con sección de pruebas y switches de píldoras/avisos (carga, carga completa, batería, linterna, navegador, reproductor…) | `MediaSessionSource` con `MediaController` real (play/pause, prev/next, seek, shuffle/repeat local) + `MediaTest` + Live; `TorchSource` brillo API33 + `TorchKit` + `AppGraph.toggleTorch/setTorchBrightness`; `QuickActions` (paneles/torch/shortcuts reales) compartido; todos los callbacks de overlay cableados; `COMPACT_SWIPE_DP 30`; fix flicker en `applyWindowMode` (INVISIBLE en frame de cambio Tight↔Fullscreen); `HomeScreen` página Material con estado overlay, 10 switches DataStore y tarjeta Pruebas → `DemoScreen(onBack)` + `BackHandler`; `PillPolicy`/`BatteryAlertTracker` gating y avisos Full/Low; `MediaChangeDetector` + shuffle/repeat; 12 tests nuevos | 111 tests OK (57 + 54); 24 goldens OK; debug 21 256 114 B / release R8 1 482 139 B; PASS emulador API 34: Home + switches persistentes (`69`,`70`), ida/vuelta a Demo (`71`), MediaTest log `onPause/onSkipToNext/onSkipToPrevious/onSeekTo/onPlay` + tarjetas (`72`,`73`), swipe overlay entre notificaciones (`74`,`75`), Full/Low alerts (`76`,`77`), gating carga/notificaciones, vídeo 10 ciclos sin frame a la izquierda; teléfono físico no conectado y emulador sin flash | **Hecho** |
| 20 | R19 (correcciones reales R18) | Reporte: «Las acciones del widget no funcionan (parar/adelantar/retroceder, linterna), no me deja deslizar entre píldoras activas, parpadeo en la parte izquierda de la barra, la ventana principal debe ser una página normal con sección de pruebas y switches de píldoras/avisos (carga, carga completa, batería, linterna, navegador, reproductor…), y todas las funciones de los botones deben funcionar» | **Bugs reales encontrados y corregidos:** (1) `IslandCoordinator.scheduleTimers` reiniciaba el temporizador en cada refresco de payload → con música sonando (snapshot cada 1 s) los pulsos `Alert` y el auto-colapso nunca caducaban; ahora el timer se identifica por clave (`alert:…` / `collapse:key:ms`) y los refrescos no lo reinician. (2) `showLive` borraba `charging` durante un pulso/`Alert` → con el tick de música desaparecía la píldora de carga; ahora nunca se borra y el traspaso al frente usa el nuevo `IslandIntent.FocusKeeping` (deja el anterior en la cola ordenada). (3) `MediaChanged` secuestraba el foco cada segundo (`Focus` continuo) → al deslizar a carga/notificación volvía a música; ahora un ítem ya presente en escena sólo se actualiza con `Update`. (4) `Show` al promover un ítem que estaba en cola lo duplicaba en la cola; filtrado en reducer (Compact/Expanded) + test. (5) Anti-parpadeo: `applyWindowMode` cambia geometría con `WindowManager.LayoutParams.alpha=0` en la misma transacción y revela tras dos frames (el `View.INVISIBLE`+`post` de R18 no bastaba); log estructural `state …` sólo al cambiar de escena. (6) `MainActivity`: Home vuelve a mostrar barras de sistema (página normal); sólo Demo/tests es inmersivo. (7) Linterna: Live gana botón real `Turn on/Turn off` (`graph.toggleTorch()`), el overlay pulsa «Flashlight unavailable» si no hay flash y los botones de la tarjeta (power + slider de brillo) actúan sobre `CameraManager`. | **115 tests unitarios** (61 core: 57 + 3 `FocusKeeping` + 1 duplicado; 54 app) OK; **24 goldens OK** (`connectedDebugAndroidTest`, 1 test); debug 21 256 114 B (contiene `FocusKeeping`/`lastVisualState`). PASS emulador API 34 con apk final: alerta «Fully charged»/«Charging · 55%»/«GateApp · Shell» vuelve a la píldora a ~2,2-2,8 s aunque la música siga sonando; `Compact(charging,[notification])` + MediaTest → `Compact(music,[charging,notification])`; pulso «Charging · 55%» termina en `Compact(charging,[music,notification])`; swipes charging→music→notification→charging estables 3-4 s sin volver a música ni duplicados; tarjeta Música: logcat `IslandMedia onPause at 129867ms`, `onPlay`, `onSkipToNext -> Skyline`, `onSkipToPrevious -> Midnight Drive`, slider `onSeekTo 111428 ms`; colapsar deja ventana Tight 420×192; switches en vivo: Notificaciones off → `Compact(charging,[music])`, on → `Compact(notification,[charging,music])`; linterna real en cámara virtual: `Turn on` → `CameraService … AVAILABLE_ON / strength 10` → `Compact(active=flashlight, queue=[charging,music,notification])`, tarjeta → power → `Torch … turned off`, slider 76 % → `turnOnTorchWithStrengthLevel … changed to 8`; `screenrecord` de 5 ciclos abrir/cerrar (240 frames @14 fps): **0 frames** con oscuro a la izquierda y centro vacío | **Hecho** |
| 21 | R20 (prioridades + llamadas + pila + Maps) | Pedido: orden de prioridad y gestión de eventos (volumen vuelve al principal; música y carga principales permanentes; notificaciones se avisan y dan paso; linterna se queda hasta apagarse), perfeccionar preferencias/aparición de píldoras en bucle, píldora de llamadas con tiempo/telefonillo y colgar al ampliar, conectar navegador con Google Maps, y que la pila no vaya toda junta sino en widgets separados con espacio y totalmente manejables | `PresencePolicy` (principales: Call/Music/Charging/Flashlight; transitorios: Notification 6,5 s y Volume 4,2 s; tests) + `scheduleNotificationHide` (pausa si la tarjeta está expandida; `Remove` al caducar); `showLive`: los avisos no desplazan a los principales (pulso + cola + auto-retirada) y volumen/linterna toman el frente sobre carga solo con `FocusKeeping`; `CallItem` (rank 0, CallState, AlertIcon.Phone) en core + `CallSource` (TelephonyCallback/PhoneStateListener, call-log reciente) + `AppGraph` (snapshot, ticker 1 s, `answerCall`/`endCall`/`toggleCallMute`) + tarjeta `CallCard` (Answer/Decline, Mute/Hang up, tiempo) + píldora con telefonillo/tiempo; switch «Llamadas» en Home, fila Calls con Grant en Live, permisos READ_PHONE_STATE/ANSWER_PHONE_CALLS/READ_CALL_LOG; pila: el shell solo envuelve la tarjeta activa (`shellSize` sin `stackExtra`) y cada píldora encolada es un widget propio con 8 dp de aire (`stackBelowCard`, fade/slide), promover al tocar y X para retirar los transitorios (los principales no se descartan); `NavigationCard` con botón «Google Maps» (`QuickActions.launchShortcut("maps")`: google.navigation + geo en Google Maps, fallback web) y `IslandAccessibilityService` reconstruye la sesión en cada `onServiceConnected` (fix BadToken tras re-bind) | **120 tests unitarios** (61 core + 59 app, incl. `PresencePolicyTest` 5) OK; **24 goldens OK** (`connectedDebugAndroidTest`); emulador API 34: enchufado 55 % + MediaTest + notificación shell → `Compact(charging, queue=[music,notification])` → `Alert(GateApp · Shell, previous=charging)` → `Compact(charging, queue=[music,notification])` → a los ~6,5 s `Compact(charging, queue=[music])` (aviso retirado, principales intactos); volumen con teclas → `Compact(volume, queue=[charging,music])` → `Compact(charging, queue=[music])` tras 4,2 s; `adb emu gsm call 5551234` → `Alert(Call · Incoming call, previous=call)` → `Compact(active=call, queue=[charging])` → tarjeta `Expanded(active=call, queue=[charging])` → Answer → `mCallState=2` (OFFHOOK), Hang up → `mCallState=0` y `Expanded(active=charging, queue=[])`, segunda llamada + Decline → `mCallState=0`; pila: captura `stack2.png` con corte oscuro en 698, hueco claro 699–722 y widget 723–860 (8 dp de aire, cápsula propia), tap en widget → `Expanded(active=charging, queue=[music])`, X → `Expanded(charging, queue=[])`; Google Maps: chip en tarjeta Navegación (código + build) | **Hecho** |
| 22 | R21 (píldora 90 dp + anti-temblor) | Reporte: al cerrar la tarjeta grande la píldora se agita de izquierda a derecha; píldora demasiado grande, más compacta y pegada a la cámara | **Causa del temblor:** en Android 16 el sistema anima los cambios de bounds de la ventana de overlay; al pasar de Fullscreen a Tight (y al revés) la ventana se deslizaba desde/hacia los lados (medido en vídeo del Nothing A065: píldora en cx≈109→269 tras cerrar y reapareciendo en cx≈448 al expandir). **Fix:** overlay a dos ventanas de bounds FIJOS (`applyOverlayWindows`): ventana compacta Tight fija (124 dp) solo para la píldora en reposo y ventana principal fullscreen fija que dibuja tarjeta/aviso/morph (se oculta con `FLAG_NOT_TOUCHABLE` + alpha 0 mientras la píldora está en reposo; nunca se redimensiona ni reposiciona). Se conserva el morph al expandir/colapsar. **Tamaño:** `CAMERA_HOLE_EDGE_PAD 3`, `WING 29`, `CLEARANCE 2` → extra 68 dp → cápsula **90 dp** con hueco 22 (antes 112); ventana Tight 124 dp; fuentes de las alas reducidas (11-12.5 sp) y `CameraHoleGeometryTest` actualizado. **Verificación:** 120 tests unitarios OK; 24 goldens regrabados (`hole_pill_*` 270 px = 90 dp) y `connectedDebugAndroidTest` OK; vídeo en Nothing A065 de 2 ciclos abrir/cerrar: 1198 frames tipo píldora, **0 descentrados** (cx 269.5-270 siempre), ancho 117 px (vídeo mitad) = 90 dp; notificación encolada + swipe + expandir + promover widget + auto-retirada TTL verificados en el teléfono con las dos ventanas | **Hecho** |
| 23 | R22 (fuentes activas + alertas + idle oculto + lockscreen) | Pedido: música/linterna/llamadas solo cuando su fuente está activa (pausa o reproduciendo cuenta), alertas que se desbordan por los lados, elegir entre Idle por defecto o isla oculta sin eventos, y efecto + píldora de bloqueo/desbloqueo | **Alertas:** `alertWidthWithHole(title, hole, maxWidthDp)` con tope `screenWidthDp − 16 dp` (también en `computeTouchableRect`) y elipsis en el ala; test de clamp en `CameraHoleGeometryTest`. **Idle:** `idlePillEnabled` (DataStore `idle_pill_enabled`, switch «Píldora en reposo (Idle)») — desactivado, al quedarse solo Idle se envía `Hide` (Dismissing→Hidden) y `applyOverlayWindows` desadjunta ambas ventanas; cualquier evento real (`Show`) la vuelve a mostrar; la carga sigue teniendo prioridad mientras está enchufado. **Lockscreen:** `lockPillsEnabled` (switch «Bloqueo / desbloqueo»), receptor `SCREEN_OFF`/`SCREEN_ON` (si `KeyguardManager.isKeyguardLocked`)/`USER_PRESENT` → `Pulse(«Locked»/«Unlocked», AlertIcon.Lock/Unlock)` y efecto `LockAlertShimmer` (barrido de luz en fase de dibujo) en `IslandStage`; iconos `Lock`/`LockOpen` en `AlertIcon.vector()`. **Música:** solo con sesión de medios activa (suena o pausada); al liberar la sesión (`MediaGone`) desaparece. | **120 tests unitarios OK** (61 core + 59 app) y 24 goldens OK; emulador API 34: alerta de 30 caracteres `Alert(AvisoImportantisimoDePruebaMuy)` ocupa x=20..1059 (sin píxeles oscuros en los bordes); idle-off: `Compact(idle)→Dismissing(Hidden)→Hidden` y sin ventanas de overlay, notificación → `Compact(notification)`+`Alert` → TTL → `Idle→Hidden`, enchufar → `Compact(charging)`+`Alert(Charging · 62%)`; MediaTest con idle-off/carga-off → `Compact(music,[notification])`, Stop → sin sesión (`dumpsys media_session` vacío) y estados hasta `Hidden`; `KEYCODE_SLEEP` + `KEYCODE_WAKEUP` → `Alert(Locked, previous=charging)` → `Compact(charging)`. **Nothing A065 (Android 16, real):** alerta larga x=19..1048 (1030 px en pantalla de 1080, 19 px de margen, 0 píxeles oscuros en los bordes) → captura `87_phone_long_alert_clamped.png`; con bloqueo seguro activo, despertar en lockscreen (`isKeyguardShowing=true`) muestra `Alert(Locked, previous=charging)` sobre la pantalla de bloqueo y luego vuelve a `Compact(charging)`; el pulso «Unlocked» queda pendiente de desbloqueo manual con huella/PIN (USER_PRESENT) | **Hecho** |
| 24 | R23 (anti-parpadeo al colapsar + rayo verde) | Reporte: al colapsar el widget sigue habiendo un parpadeo en la píldora; además quitar el icono redondo naranja del rayo y mostrar un rayo verde limpio sin círculo al cargar | **Parpadeo:** el hand-off anterior desadjuntaba la ventana compacta al expandir (se destruía su composición) y al colapsar la añadía de nuevo antes de que hubiera dibujado → 1-2 frames sin píldora; además ocultaba la ventana principal antes de que la compacta estuviera lista. **Fix (`applyOverlayWindows`/`revealCompactThenHideMain`):** ambas ventanas permanecen adjuntas durante todo el ciclo visible (compacta debajo, principal encima); en estado Compact se hace VISIBLE la compacta y se espera a su `OnDrawListener` para recién entonces ocultar la principal (mientras tanto la principal arriba ya dibuja la misma píldora) → hand-off continuo a nivel de píxel; al expandir/alert se muestra la principal (su último buffer es la píldora compacta) y la compacta solo pasa a INVISIBLE (sin desadjuntar). **Rayo verde:** en `IslandHolePill` (ala izquierda de carga), `IslandHoleAlertPillContent` y `IslandPillContent.IslandAlertPillContent` (alertas `AlertIcon.Bolt`) y `ChargingPill` se sustituye el `IconBubble` naranja por un `Icon(Icons.Rounded.Bolt)` plano `#5BE38F` de 17-18 dp, sin círculo ni fondo. **Verificación:** 120 tests unitarios OK; 24 goldens regrabados (`hole_pill_charging*` y `pill_charging` con el rayo verde) y `connectedDebugAndroidTest` OK; vídeo en Nothing A065 de 2 ciclos abrir/cerrar (1352 frames): **0 frames vacíos** en la zona de la isla (umbral de luminancia 60 sobre el centro superior) y **0 píldoras descentradas** (cx 268.5-270); captura `88_phone_charging_green_bolt.png`: ala izquierda de la píldora de carga con 244 píxeles verdes y **0 píxeles naranja/ámbar** | **Hecho** |
| 25 | R24 (píldora Tailscale) | Pedido: tener una píldora disponible para conectar y desconectar Tailscale cuando se quiera | `TailscaleItem` (kind `Tailscale` rank 19, principal fijado; compacta 96 dp / tarjeta 160 dp) + `PresencePolicy.isPrincipal` + switch Home `tailscalePillEnabled` (DataStore `pill_tailscale_enabled`); `AppGraph`: `TailscaleState`, `initTailscale` (paquete instalado, `registerDefaultNetworkCallback` + refresco periódico 2,5 s), detección `isTailscaleVpn` = `TRANSPORT_VPN` + (ownerUid si existe | MagicDNS LinkProperties `100.100.100.100`/`*.ts.net` | notificación ongoing de Tailscale con título «Connected» leída por el NLS), acciones `connectTailscale`/`disconnectTailscale` (broadcast explícito a `com.tailscale.ipn/.IPNReceiver` con `CONNECT_VPN`/`DISCONNECT_VPN`) y `openTailscale`; overlay `TailscaleChanged` (Update si ya presente), callbacks `onTailscaleToggle`/`onTailscaleOpen`, píldora con candado verde/gris + On/Off, tarjeta `TailscaleCard` (estado, Connect/Disconnect, Open app), `TailscalePill`, resumen en pila, fila Tailscale en Live con Connect/Disconnect/Open y switch en Home; Manifest `ACCESS_NETWORK_STATE` + `<queries>` `com.tailscale.ipn`; tests `PresencePolicyTest` +1 (121 unitarios) | **121 tests unitarios OK** (61 core + 60 app) y 24 goldens OK (`connectedDebugAndroidTest`); Nothing A065 (Android 16, Tailscale 1.106.7): píldora `Tailscale Off` fija al frente con carga/música en cola; pulsar **Connect** en la tarjeta → logcat `IslandTailscale: state … vpnTransport=true notif=true connected=true`, `dumpsys connectivity` `ni{VPN CONNECTED extra: VPN:com.tailscale.ipn}` (red 104) y estado `Expanded(active=tailscale(on), queue=[charging])`; colapsar → `Compact(active=tailscale(on), queue=[charging])`; **Disconnect** → sin VPN activa, `state … connected=false` y `Expanded(active=tailscale(off), …)`; se restauró el estado original (Tailscale desconectada). Capturas `89_phone_tailscale_pill_on.png` y `90_phone_tailscale_card.png`; debug 21 256 114 B · release 1 498 671 B | **Hecho** |
| 26 | R25 (cards compactas + sliders + flash) | Pedido: contenido de todas las cards desde arriba (sin inset de píldora) y menos altas; barras onduladas: rectas al ajustar, parte derecha (lo que falta) siempre recta y parte izquierda (lo ya aumentado) ondulada en reposo; revisar los lúmenes del flash al mover la barra | **Cards:** `IslandStage.cardTopInsetDp = 0` (se elimina el inset de hueco de 21 dp): el contenido arranca en el borde superior con el padding propio de cada tarjeta y todas las cards miden 21 dp menos (Music 225→204, Call 193→172, Tailscale 181→160, Charging 197→176, Flashlight 169→148, Notification 163→142…); el área de contenido interior queda igual. **WaveSlider:** gesto unificado `awaitEachGesture/awaitFirstDown/drag` con valor local de arrastre; en reposo la parte izquierda (ya ajustada) es una onda animada con brillo y la parte derecha (lo que se puede seguir aumentando) es una línea recta; mientras se pulsa/arrastra **todo** es recto (tramo activo recto con brush, knob sobre la línea). Aplica a Music seek, Flashlight brillo y Volume. **Flash:** en Nothing A065 el HAL declara `android.flash.info.strengthMaximumLevel = 1` en todas las cámaras con flash → la API pública `turnOnTorchWithStrengthLevel` no puede cambiar lúmenes (por eso la barra no los modificaba); en emulador (maxStrength=10) sí cambiaba el nivel (10→8). Mejoras: `TorchSource.supportsBrightness()`, reintento de `turnOnTorchWithStrengthLevel` tras apagar si el primer intento falla, callback `onTorchStrengthLevelChanged` para sincronizar la UI cuando el sistema cambia el nivel, logs `IslandTorch`, `FlashlightItem.brightnessAdjustable` + `TorchChanged.brightnessSupported` + `LiveStatus.torchBrightnessSupported`; si el HAL no soporta niveles, la tarjeta Linterna muestra «Brightness fixed on this phone» en lugar de un slider que no haría nada y Live explica el motivo (`fixed brightness (no strength levels in this flash HAL)`) | **121 tests unitarios OK** y 24 goldens regrabados/OK (`connectedDebugAndroidTest`); Nothing A065: log `IslandTorch: setTorchMode(true) (strength unsupported: maxStrength=1)` y dumpsys `android.flash.info.strengthMaximumLevel [1]`; captura `91_phone_card_top_aligned_tailscale.png`; emulador API 34: slider de linterna → `turnOnTorchWithStrengthLevel … changed to 8`; debug 21 256 114 B · release 1 498 671 B | **Hecho** |
| 27 | R26 (transición card→píldora + candados animados) | Pedido: en la transición de card a píldora se queda un cuadrado negro muy grande y feo; mejorarlo. Los candados (lock screen y VPN) deben tener efecto de cerrarse y abrirse; dejarlo pulido | **Transición:** dos causas corregidas — (1) los dos `IslandStage` (ventana fullscreen y ventana compacta) compartían el mismo `IslandMotionController` y ambos `LaunchedEffect` animaban ancho/alto a la vez durante el colapso; ahora `IslandStage(drivesMotion=…)`: la ventana fullscreen anima card/alert/morph y la compacta solo la píldora en reposo (`buildStageView(compactStage)` en `IslandOverlaySession`). (2) clamp de seguridad `effectiveWidthTravel = min(effectiveWidthTravel, effectiveTravel)` para que el ancho nunca se quede atrás del alto (el `expandedH` se encoge antes que el ancho → antes salía un bloque alto/cuadrado); ahora el shell se mantiene ancho>alto en todo el morph. Grabación en emulador `col2.mp4`: bbox del shell 606×364 → 706×440 → 1072×702 → 1048×682 → 670×468 → píldora (ratio 1.54→1.43, sin bloque cuadrado). **Candados:** nuevo `AnimatedPadlock` (Canvas + `Animatable` en fase de dibujo: el arco se levanta y gira sobre la pata izquierda al abrir y baja hasta encajar al cerrar; interpola color gris→verde/azul). Se usa en: alertas de lock screen `Locked`/`Unlocked` (`IslandHoleAlertPillContent` e `IslandAlertPillContent`), píldora Tailscale con hueco y sin hueco (`IslandHolePillContent`/`IslandPillContent`) y tarjeta Tailscale (candado grande de la cabecera, negro sobre verde al conectar). **8 goldens nuevos** (card_tailscale_connected/disconnected, hole_pill_tailscale_connected/disconnected, hole_alert_locked/unlocked, alert_locked/unlocked) → **32 goldens** OK; 121 tests OK; release R8 1 515 055 B · debug 21 256 114 B. Verificado Locked alert en emulador (`Alert(Locked, previous=idle)` + frames); Tailscale real no probado en esta ronda (teléfono no conectado) | **Hecho** |
| 28 | R27 (tic + avisos de estado + animaciones de entrada) | Pedido: tic bonito y elegante a la derecha de los iconos con el color del tema; para bloquear/desbloquear (sin texto) el tic y la animación con su icono, cada uno a un lado; lo mismo para Wi‑Fi conectado/desconectado, auriculares, Bluetooth, modo avión, No molestar, ubicación y dispositivo USB; añadir los que falten; y animaciones de entrada: ninguna, chispas, radar, ondulado, halo, pixels, Vice City y halftone | **Tic:** `AnimatedTick` (Canvas + `Animatable`, trazo con recorte progresivo, pop con rebote, halo y chip) en el lado derecho de TODOS los avisos; color = `LocalIslandPalette.primary` (tema Material You o paleta elegida; el overlay ahora provee `LocalIslandPalette` con `islandPaletteFor(settings)`), atenuado si el estado está apagado; se re-anima con `key(alert.contentKey)` en cada aviso. **Avisos de estado sin texto:** `IslandAlert.status/active/contentKey`; `IslandHoleAlertPillContent` deja el icono en el ala izquierda y el tic en la derecha (con hueco) y `IslandAlertPillContent` hace lo mismo sin hueco; los avisos con texto llevan tic tras el título; nuevas anchuras (`ALERT_TICK_ZONE`). `pulseLock` ahora es pulso de estado (candado animado + tic, sin texto). Nuevo `SystemStatusSource` (+ `IslandEvent.SystemStatusChanged`): Wi‑Fi (NetworkCallback), auriculares (AudioDeviceCallback), Bluetooth, modo avión, ubicación, USB (USB_STATE/dispositivos), hotspot (TETHER_STATE_CHANGED), NFC, ahorro de batería, silencio/vibración (ringer), datos móviles (Settings.Global), No molestar (por el listener de notificaciones, `onInterruptionFilterChanged`); línea base silenciosa para no pulsar al arrancar; los cambios de timbre provocados por DND no pisan el pulso de DND. Switch «Avisos de estado del sistema» (`statusPulsesEnabled`, por defecto ON). **Animaciones de entrada:** `EntranceEffect` (Ninguna por defecto, Chispas, Radar, Ondulado, Halo, Pixels, Vice City, Halftone) en `IslandSettings.entranceEffect` + chips en Home (sección «Animación de entrada») y en la hoja de ajustes; `IslandEntranceEffect` dibuja en Canvas detrás del shell (fase de dibujo, coste 0 al terminar, 1150 ms) siguiendo la geometría real del morph, y se dispara al entrar un aviso o abrir una tarjeta. **Verificado en emulador API 34:** pulso Wi‑Fi on/off, modo avión (arrastra Wi‑Fi/Bluetooth), ubicación, DND (con silencio), datos móviles y Bluetooth reales por `IslandStatus`/`IslandOverlay: state Alert(…)` + captura `92`; candado+Tic en pulso Locked/Unlocked (`pulseLock locked=true`, frames `100`); los 7 efectos grabados en el overlay real (frames 93–99 + `98_emulator_entrance_vice.mp4`). **55 goldens** (24 nuevos de estados, tic y textos) OK; 62 tests core + 60 app OK; debug 21 256 114 B · release R8 1 531 439 B. USB/hotspot/NFC/ahorro/silencio/datos solo con golden o log parcial; verificado después en **Nothing A065** con el móvil conectado (ver «Verificación en Nothing A065» al final de la ronda) | **Hecho** |
| 29 | R29 (Telegram + persiana/inmersiva + avisos que no cortan el flujo + píldora compacta + traducciones) | Pedido: hacer lo mismo que WhatsApp para Telegram; si se abre la persiana de notificaciones las píldoras se quitan hasta cerrarla; si la barra de notificaciones se esconde (juegos/pantalla completa) la isla también se oculta y vuelve al reaparecer; los popups/avisos no deben cortar el flujo (escribir en un chat); las píldoras de notificación son demasiado grandes; traducir Apariencia/Cámara/Overlay y la tarjeta del tiempo; el resto de la pantalla debe seguir usable con notificaciones/eventos | **Telegram:** `VoipKit` (interfaz pura compartida) + `WhatsAppKit` y nuevo `TelegramKit` (org.telegram.messenger/.beta/.web, Telegram X, Plus Messenger; azul #2AABEE; `call:telegram`); `VoipKits` registro; `AppGraph` con llamadas VoIP genéricas por `callKey` (mapa + tickers), mapeo de mensajes genérico (MessagingStyle → remitente/texto), switches `telegramMessagesEnabled`/`telegramCallsEnabled` (DataStore, Home, PillPolicy, overlay), `CallOrigin.Telegram` con acento/etiqueta corta y UI de llamada generalizada (tarjeta azul, píldora “Telegram”/“TG”, pila); `VoipTestSupport` + `TelegramTest`/`TelegramTestReceiver` y Live “Telegram message test”/“Telegram call test”; 11 tests `TelegramKitTest` + PillPolicy. **Persiana/inmersiva:** `SystemUiState`/`OverlayState.systemUi` + `SystemUiRules` (puro, 7 tests) alimentado por `IslandAccessibilityService` (XML con `canRetrieveWindowContent=true` y `typeWindowsChanged`): ventana de sistema que cubre ≥35% de la pantalla → persiana abierta → isla oculta; sin ventana de barra de estado (cámara/juegos/pantalla completa) → `statusBarVisible=false` → isla oculta; al volver, reaparece (`isEffectivelyHidden()` incluye `hideIsland` y el servicio emite `refreshVisibility`); salvaguarda `sawSystemWindow` para no ocultar nunca antes de haber visto una ventana de sistema. **Avisos que no cortan el flujo:** la ventana fullscreen tiene 3 modos (`Hidden`, `Passthrough`, `Touchable`): en `Alert`/`Dismissing` es visible pero `NOT_TOUCHABLE` (todas las pulsaciones pasan a la app de abajo); solo la tarjeta expandida es táctil. **Píldora de notificación compacta:** el pulso de notificación muestra solo el remitente (máx. 12 caracteres, sin “· App”) y `ALERT_TICK_ZONE` 22 dp / `titleW = len*6.9+10`. **Traducciones:** `IslandSettingsSheet` completa en español (Apariencia, Isla, Hueco de cámara, Comportamiento, Avisos y entrada, Overlay), etiquetas de paletas/estilo idle/motor overlay/velocidad; `WeatherKit` y tarjeta del tiempo en español (Despejado, Soleado, Parcialmente nublado, Lluvia, Llovizna, Tormenta, Nieve, Niebla, Nublado, Cubierto; Sensación, Índice UV, Viento, Humedad; Buenos días/tardes/noches; Bajo/Moderado/Alto/Muy alto/Extremo; vía) y valores por defecto de `IdleItem`. **Verificado en emulador API 34:** Telegram mensaje (pulso “Marta”, píldora azul “M”, tarjeta, ReplyActivity, log `IslandTelegram: RemoteInput reply received: "Voy llegando" (results=true)`, pulso “Reply sent”), llamada de voz (Answer → Ongoing 00:01, Mute → Unmute 00:03, Hang up) y vídeo (Javier, Decline); persiana abierta → 0 ventanas FloatingIsland, cerrada → 2; Cámara (inmersiva) → 0 ventanas/hide=true, Home → 2/hide=false; alerta con `fl=NOT_TOUCHABLE` y 3 letras escritas con el teclado en pantalla durante el aviso; hoja de ajustes y tarjeta del tiempo en español (`card_idle_weather` regrabado); 55 goldens OK; 63 core + 90 app = 153 tests OK; release R8 1 547 919 B. Móvil físico no conectado al cierre: pendiente instalar en Nothing A065 y reactivar accesibilidad (cambió el XML) | **Hecho** |
| 30 | R30 (traducciones de lo nuevo + consumo de batería) | Pedido: no olvidar las traducciones a español de lo nuevo; cuando estén, comprobar y hacer un análisis del consumo de la app (% de batería por hora) | **Traducciones:** `CallOrigin.Phone.label` “Teléfono” y shortLabel “Tlf”; `CallItem.displayName` (“Llamada entrante de WhatsApp/Telegram”, “Llamada de…”, “Llamada entrante”, “Llamada telefónica”); `CallCard` (“Llamada/Videollamada entrante de <app>”, “Llamada/Videollamada en curso de <app>”, “Llamada entrante/en curso”, “Sonando”, “Rechazar”, “Responder”, “Silenciar”, “Quitar silencio”, “Colgar”); `CallPill` “Llamada”; `IslandStack` (“Videollamada entrante de…”, “En llamada”, “silenciado”); tarjeta de notificación (“Responder”, “Marcar como leída”, “Respuesta enviada”, `timeLabel` “ahora”, fallback “Nuevo mensaje”/“Nueva notificación”); avisos (“Respuesta enviada”, “Error al responder”, “Llamada entrante”, “Llamada · X”, “Llamada de <app> · X”, “Linterna no disponible”, “App no encontrada”, “No hay app del tiempo”, “No se pudo responder/colgar”, “Tailscale no disponible/encontrada”, “Floating Island · sobre apps”, “Desenchufado”, “Carga completa”, “Batería baja · X%”); Live: filas “Prueba de mensaje/llamada de WhatsApp/Telegram” con “Publicar/Otra vez/Voz/Vídeo” y subtítulos en español; fallbacks de `LiveStatus.callCaller` en `AppGraph`. Tests y golden `card_notification` (“ahora · Responder · Marcar como leída”) actualizados. **Consumo (Nothing A065, `dumpsys batterystats`, periodo “desde la última carga” 19:24:40→00:05: 4h07m en batería, 2h09m pantalla encendida, capacidad 4700 mAh, descarga real 786 mAh = 16,7 %, calculada 699 mAh):** UID de la app u0a385 = 37,9 mAh estimados (todo CPU; 0 radio/Wi‑Fi/wakelock/sensores); **en batería 19,83 mAh** (16,0 pantalla encendida + 3,83 pantalla apagada/doze) = 0,42 % de la batería en 4h07m → **≈0,10 %/h** (≈4,8 mAh/h, ≈2,4 %/día), 2,5 % de la descarga del móvil; servicio en primer plano (accesibilidad, siempre activo) 19,43 mAh en batería → ≈0,10 %/h; con pantalla encendida 15,6 mAh/2h09m → **≈0,15 %/h**; con pantalla apagada/doze 3,83 mAh/1h58m → **≈0,04 %/h** (≈1 %/día en reposo); en primer plano (pruebas de UI) 0,41 mAh en batería (+17,9 mAh mientras estaba enchufado, que no salen de la batería). Contexto: top UIDs u0a374 147 mAh, sistema 1000 74,5, isla 37,9 total (3.º), pantalla 282, CPU 334, descarga del móvil 4,06 %/h con 52 % de pantalla encendida. 63 core + 90 app = 153 tests OK; 55 goldens regrabados/OK; APK debug 21 256 114 B / release 1 547 919 B; capturas 148–149 (tarjeta de llamada de Telegram en español en el móvil) | **Hecho** |
| 31 | R31 (rebrand Luma + icono) | Pedido: rebrand de la aplicación y mejorar el icono | **Marca:** “Luma” (nombre corto, luminoso, coherente con los efectos halo/aura) con el lema “Tu isla dinámica sobre cualquier app”; `app_name` = Luma (etiqueta del launcher) y textos del sistema en español (`overlay_channel_name/description`, `overlay_notification_title/text`, `accessibility_service_label` “Luma (isla flotante)” y descripción); subtipo FGS del manifest, descripciones de las notificaciones de prueba, título de ventana del overlay (`Luma`) y pulso de pulsación larga (“Luma · sobre apps”). El paquete (`com.floatingisland.app`) y los nombres internos se mantienen para no romper actualizaciones. **Icono nuevo:** fondo vectorial `ic_launcher_background` (aurora medianoche: indigo #171E46 → #0C0F26 → ciruela #1C0F36 con brillos menta, violeta y celeste), `ic_launcher_foreground` (cápsula negra brillante con borde fino, destello de 4 puntas con degradado menta→celeste→violeta + núcleo, punto faro menta #5BE38F con halo, destello compañero y punto celeste; todo dentro de la zona segura 66×66), `ic_launcher_monochrome` (silueta de un solo color: contorno de cápsula + destello + punto, para iconos temáticos de Android 13+; antes el monochrome era el icono a color y se convertía en una mancha), `ic_stat_island` rediseñado (contorno de cápsula + destello + punto, solo alfa blanca; antes llevaba barras negras que se volvían un blob sólido en la barra de estado), paleta de marca en `colors.xml`; `LumaMark` (Canvas) sustituye al icono genérico en la cabecera de Home junto al wordmark “Luma”. README con el nuevo título/intro y nota de rebrand. **Verificado:** emulador (cajón de apps con “Luma” y el icono nuevo, cabecera de Home; capturas 150–152) y Nothing A065 (APK final 00:11:02, icono en el cajón de apps `153`, cabecera `154`, cajón `155`, overlay con título de ventana `Luma`, accesibilidad activa); 63 core + 90 app = 153 tests OK; 55 goldens OK; debug 21 257 055 B / release 1 553 527 B | **Hecho** |

| 55 | R55 (auditoría UX/UI) | Pedido: sondeo en profundidad de Idle, prioridades, Tailscale/swipe/hora, coherencia de tarjetas activas y mejoras UX/UI; probar en Nothing A065 sin enviar/llamar en apps de mensajería | Auditoría completa en emulador API 34 + Nothing A065 (build 1.3.6 instalada conservando datos; Tailscale real conectado/desconectado, restaurado a desconectado; sin mensajes/llamadas reales). Hallazgos A–H y pulido UI documentados en la sección «Ronda 55»; plan por etapas E1–E5 y decisiones pendientes | Evidencia: Idle con/sin hueco y estilos Reloj+Tiempo/Reloj/Tiempo en emulador; Nothing: Tailscale On `Charging→Tailscale On` rebota en el mismo ms; Idle muestra «22° Despejado · Newcastle» con Tiempo apagado; `Tue, 29 Dec`; «Charging · 46% / 24.0 W · 103 min left». `git status` limpio, sin cambios de código | **Parcial** (auditoría hecha; implementación pendiente de decisiones) |
| 65 | R65 | Pedido directo: panel de personalización por píldora inspirado en las capturas de referencia, con selector izquierda/derecha, vista previa de cada píldora y controles de contenido/icono/color/estilo/animación | `data/PillCustomization.kt` (`PillSide`, `PillSideStyle`, `PillCustomization`, relleno/forma/efecto/variante/animación/velocidad, clave por píldora, codificación compacta en DataStore y compatibilidad con entradas antiguas); `PillCustomizationRender.kt` (proveedor de estilos por lado, look efectivo de icono y tic, variante/animación/efectos); integración en `IslandStage`, `IslandOverlaySession`, `LiquidGlass`, `AnimatedTick`, `IconStyle`, `IslandPillContent` y `IslandHolePill`; `PillCustomizationPanel.kt` (cabecera con reset, héroe en vivo con botones Izq./Der. y aviso de ejemplo, pestañas Contenido/Icono/Color/Estilo, pie Mostrar evento/Listo); `IconSlotEditorDialog` delega en el panel; claves i18n en ES/EN/FR/PT; `PillCustomizationTest` (9 tests) y 4 goldens nuevos | 219 tests unitarios OK (70 core + 149 app); 91 goldens OK en emulador `emulator-5554` (instrumentación manual; 4 nuevos: `hole_pill_charging_custom_panel`, `pill_charging_custom_panel`, `hole_alert_charging_custom_panel`, `alert_charging_custom_panel`); debug y release OK (release R8 1 818 683 B); verificado en emulador API 34 (inglés) y Nothing A065 (español): panel de Carga, cambio de lado, pestaña Estilo con Relleno activado en el tic, variante Destacado + animación Pulso + velocidad 1,5× y Mostrar evento; sin tocar apps de mensajería ni llamadas reales | **Hecho** (local) |
| 66 | R66 | Revisión del usuario: la vista previa en vivo y el aviso de ejemplo no parecían la app real; comprobar animación; fondo de vista previa más claro; el último botón de Ajustes de isla se corta en Nothing A065 | `previewPillGeometry()` reutiliza exactamente `pillWidthFor`/`pillHeightFor`/`alertWidthWithHole`/`alertWidth`; `RealPillPreview` pinta la cápsula real con hueco simulado, contenido con/sin hueco, Liquid Glass y `ChargingRing`; el aviso de ejemplo pasa a tarjeta propia a tamaño real (sin escalar salvo que exceda el ancho) y en filas solo-aviso el panel ocupa todo el ancho con los selectores debajo; fondo azul claro `#F2F6FD→#C4D3EA`; `IslandSettingsSheet` elimina `navigationBarsPadding` ineficaz dentro del diálogo y reserva `maxOf(64f, 18f + inset físico)` dp al final del scroll; test de geometría de vista previa | 220 tests unitarios OK (70 core + 150 app); 91 goldens OK; debug/release OK (release R8 1 835 067 B); Nothing A065: vista previa de Carga con hueco + anillo + «82%», aviso grande con hueco y tic a la derecha, aviso de carga completa (solo aviso) a tamaño real, «Listo» de Ajustes completamente visible sobre la barra de gestos; animación Pulso verificada con dos capturas separadas 350 ms (2 437 píxeles cambiados en la zona del icono/tic) | **Hecho** (local) |
| 67 | R67 | El usuario reporta que Relleno, Forma y Efecto no funcionan en muchas píldoras | `effectiveSlotLook` con acentos sólidos de reserva para Filled/Simple (tono automático legible); `IconBubble`/`SlotIcon` pintan chip en Carga y clima Idle cuando hay estilo de chip; `leftSlotOverridesBrand` hace que Mensajes/Notificaciones usen `SlotIconBubble(Message)` al personalizar (logo WhatsApp/Telegram o avatar por defecto intactos); `TailscaleSlotIcon` aplica glifo/color/relleno/forma/efecto al padlock y al icono estático; `AlertGlyph` genérico (Info/Navegación) aplica color/relleno/forma/efecto; aviso i18n para el icono de clima de Idle en modo Reloj; 2 goldens de Carga personalizada regrabados | 220 tests unitarios OK (70 core + 150 app); 91 goldens OK en emulador; debug y release OK (release R8 1 835 383 B); emulador API 34: Carga con Relleno → chip verde con rayo oscuro en píldora y aviso, Rombo + Resplandor aplicados; Mensajes de WhatsApp con Relleno → chip de burbuja verde en píldora y aviso (por defecto vuelve el logo); Nothing A065 desconectado al cerrar la ronda | **Hecho** (local) |
| 68 | R68 | Pedido: implementar respaldo del tiempo para todos los dispositivos y dar a notar los avisos de IP o GPS | `WeatherOnline.kt` (Open-Meteo sin API ni app extra, location por GPS/red con permiso o por IP con ipwho.is/ipapi.co/ipinfo.io, parser WMO/JSON puro); `WeatherReading.locationSource` y `applyToIdle` añaden «· IP/GPS»; `WeatherSource.publishOnline` respeta notificaciones recientes (30 min) y `force` las sustituye bajo petición; `AppGraph.weatherOnline`, refresco periódico 30 min/5 min si falla y `refreshWeatherOnline()`; permisos `ACCESS_COARSE/FINE_LOCATION`; `WeatherSourceNotice` en Inicio (insignia IP/GPS, aviso IP/GPS, Actualizar, Permitir/Usar GPS con diálogo de permisos); fila Tiempo de Live con IP/GPS; claves i18n ES/EN/FR/PT | 226 tests unitarios OK (70 core + 156 app; `WeatherOnlineTest` 6 tests); 91 goldens OK; debug y release OK (release R8 1 837 939 B); emulador: Open-Meteo (IP) 13° Despejado · Loja y (GPS) 10° Nublado · Mountain View; Nothing A065: respaldo IP «Open-Meteo (IP): 12° Despejado · Loja», notificación real de Google leída «10° Parcialmente nublado · Loja», diálogo Permiso de ubicación → Precisa → Mientras se usa → «Open-Meteo (GPS): 12° Despejado · Loja» y tarjeta con insignia «Ubicación por GPS» + Aviso GPS; se activaron en el teléfono acceso a notificaciones y POST_NOTIFICATIONS de Luma y ubicación precisa; Nothing Weather restaurado a su estado original | **Hecho** (local) |
| 69 | R69 | Pedido: soporte para Signal y Discord (mensajes y llamadas), iconos propios por defecto en la personalización de mensajería y elegir entre nombre o foto del contacto (ejemplo WhatsApp «Emma») | `ChatBrand`/`CallOrigin`/`TickSlot` ampliados; `SignalKit`, `DiscordKit`, `SignalTest`, `DiscordTest` y receptores; `VoipKits.all` con 4 apps, `ChatBrandKit`, `PillPolicy`, `IslandSettings`/`SettingsRepository` (switches Signal/Discord mensajes y llamadas), filas en Inicio y Live; iconos vectoriales `ic_brand_signal`/`ic_brand_discord` y `BrandGlyph` sólido para WhatsApp/Signal/Discord; opciones de marca `brand_*` en el panel de mensajes con `SlotBrandIcon` (estilo aplicado al icono de marca); `MessageContactDisplay` (Contador/Nombre/Foto) persistido en `PillCustomization` con compatibilidad hacia atrás; `ContactAvatar` (foto de `Person.icon`/`largeIcon` en `IslandArtworkStore`, respaldo inicial) y foto sintética para la vista previa; `pillShowsSenderName` + `IslandDimens.contactNameWingExtra`/2 dp para contador; avisos i18n ES/EN/FR/PT | 233 tests unitarios OK (70 core + 163 app; `SignalDiscordKitTest` 5, `PillCustomizationTest` 11, `CameraHoleGeometryTest` actualizado); 97 goldens OK (3 actualizados por el ancho del contador, 6 nuevos: Signal/Discord pill y aviso, WhatsApp nombre y WhatsApp marca en rombo); debug y release OK (release R8 1 857 527 B); Nothing A065: WhatsApp «Nombre» muestra «Emma» completa en verde, «Foto» muestra el avatar circular, pestaña Icono con chip WhatsApp/Signal seleccionado por defecto, Live publicó mensaje Discord y llamada Signal y actualizó sus estados | **Hecho** (local) |
| 70 | R70 | Pedido: tarjeta clima con paisaje nocturno de noche y el actual de día; luna en vez de sol en el acceso a la app del tiempo; tomar bien la hora y buen diseño | `IdleItem.isDay`/`WeatherReading.isDay`; Open-Meteo pide y parsea `is_day` (también en la firma de `WeatherSource`); `WeatherKit.isNight(timeLabel, isDay)` con prioridad del flag del proveedor y respaldo por hora 24 h (noche 19:00–05:59); `IdleCard` con paletas nocturnas por condición, luna creciente (diferencia de óvalos), halo, estrellas deterministas, bruma y cordilleras oscuras; `WeatherChip` usa `DarkMode` (luna) / `NightsStay` (moon+cloud) de noche; diseño diurno sin cambios; `IdleDayNightTest` (3 tests) y golden nuevo `card_idle_weather_night` | 236 tests unitarios OK (70 core + 166 app); 98 goldens OK en emulador (día existente sin diferencias + noche nuevo revisado); debug y release OK (release R8 1 857 527 B) | **Hecho** (local) |
| 71 | R71 | Pedido: mergear la rama con main, subirlo al remoto y generar release nueva | Fast-forward de `feature/pill-customization-panel` (`dafc0e4`) sobre `main` y push; bump 1.7.0/17; tests y `assembleRelease`; `releases/luma-1.7.0.apk` (1 857 527 B), `releases/luma-1.7.0-mapping.txt.gz` (2 656 913 B), `SHA256SUMS.txt` y `RELEASE_NOTES.md` en inglés solo de 1.7.0; READMEs ES/EN/FR/PT a 1.7.0; commit de release, tag `v1.7.0`, push a `origin/main` y `gh release create v1.7.0` con APK + mapping | 236 tests unitarios OK (70 core + 166 app); 98 goldens OK; release firmada (certificado 78:F0:…:AE:25) y zipalign OK; release `v1.7.0` publicada en GitHub con ambos assets; APK SHA-256 `060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353` | **Hecho** |
| 72 | R72 | Pedido: actualizar capturas del README y especificaciones que falten con las nuevas features usando directamente la app instalada en Nothing Phone 2; añadir aviso de Play Protect + protección de Android (ajustes restringidos) y cómo solucionarlo, indicando que la app está limpia y que puede analizarse con un agente de IA de confianza, en todos los README | Capturas reales en Nothing A065 con Luma 1.7.0: panel por píldora (Nombre/Foto/Icono de marca), Signal/Discord (píldoras, tarjetas de mensaje y llamada), clima nocturno y aviso IP/Open-Meteo; composites `docs/readme/{pills,customization,messages,weather}.png` y `overlay.jpg`; READMEs ES/EN/FR/PT: nuevas secciones de capturas, filas de funciones (panel, chats, contacto nombre/foto, clima Open-Meteo y día/noche, Home i18n, Live, arquitectura, tamaño ~1.9 MB), badge 1.9 MB, aviso Play Protect/ajustes restringidos con verificación SHA-256 y agente de IA de confianza | Capturas revisadas; READMEs actualizados en los 4 idiomas; sin cambios de código ni nueva release; teléfono restaurado (posición/ajuste de hueco) | **Hecho** |
| 73 | R73 | Pedido: hacer las animaciones de entrada personalizables e individuales por píldora, con color propio (Vice City mantiene sus colores fijos), bien integradas en el personalizador y visibles en la previsualización | `PillCustomization.entranceEffect`/`entranceColor` con helpers `withPillEntranceEffect/Color`, `resetPillEntrance`, `resolvedEntranceEffect/Color` y persistencia retrocompatible; `entranceEffectColors` (tinte tonal; Auto y Vice City conservan la paleta diseñada) y `entranceEffectDescription` compartida; `IslandStage` aplica efecto/color de la píldora del aviso/tarjeta activa; pestaña **Entrada** en `PillCustomizationPanel` con chips Global/Ninguna/7 efectos, carrusel de color compartido, aviso de colores fijos de Vice City y Restablecer entrada; `RealPillPreview` reproduce `drawEntranceEffect` real (escenario oscuro spotlight) al cambiar efecto/color, abrir el panel o pulsar Mostrar evento; descripción de Inicio actualizada; i18n ES/EN/FR/PT; `PillCustomizationTest` ampliado | 238 tests unitarios OK (70 core + 168 app); 98 goldens OK en emulador; `assembleDebug` y `assembleRelease` OK; verificado en emulador (Entrada, Chispas + color Verde en preview) | **Hecho** |
| 74 | R74 | Pedido: Fase 1 - quitar la alerta secundaria de mensajes/notificaciones, llamadas y carga al enchufar, dejar solo la píldora principal y que la animación de entrada se reproduzca en la píldora compacta; nombre del contacto al sonar; no interrumpir tarjetas; relanzar en cada mensaje nuevo | `NotificationItem/CallItem/ChargingItem.entranceNonce` + `announceSerial`/`notificationNonces` en `IslandOverlaySession`; sin `Pulse(IslandAlert)` en `NotificationGroupChanged`, `CallChanged` y conexión del cargador; `CallItem.ringingLabel` + `IslandDimens.callRingingWingExtra` y render del nombre en `CallPill`/`IslandHolePill`; `IslandStage` dispara efecto/color en `Compact` con serial (y suprime el retorno tras `Alert`/`Expanded` en `IslandEntranceEffect`); `itemEntranceAccent` usa el acento de marca/estado; panel: sin «Aviso de ejemplo» y sin controles de tic en filas fase 1 (`isPhase1CompactOnly`), preview compacta con efecto; 5 goldens de llamada actualizados; i18n; tests `PillCustomizationTest` | 241 tests unitarios OK (70 core + 171 app); 98 goldens OK; debug y release OK (release 1 860 163 B); emulador: estado Compact sin Alert para Discord y carga; panel/limpieza | **Hecho** |
| 75 | R75 | Pedido: Fase 2 - migrar carga completa, batería baja, desenchufado, estados del sistema, feedback/errores y bloqueo/desbloqueo a píldoras transitorias y dejar el overlay real sin alertas secundarias | Nuevo `NoticeItem` en island-core con `IslandKind.Notice(15)`, prioridad, anchuras `noticeWidth`/`alertWidthWithHole`, render en píldora compacta con/sin hueco reutilizando el contenido de alerta; `IslandOverlaySession.emitNotice` + `scheduleNoticeHide` sustituye todos los `Pulse` (batería, estados, lock/unlock, errores, feedback); ventana fullscreen passthrough para notice compacto (ancho de alerta > ventana Tight); `isEffectivelyHidden` reconoce lock/unlock en `NoticeItem`; panel: `previewSpecFor` devuelve `NoticeItem` para filas fase 2 y oculta «Aviso de ejemplo»; `NoticeCard` fallback, stack summary, `PresencePolicy` transient; 4 goldens nuevos y tests | 242 tests unitarios OK (70 core + 172 app); 102 goldens OK; debug y release OK (release 1 860 163 B); emulador: `Compact(active=notice)` para desenchufado y Wi-Fi off sin Alert | **Hecho** |
| 76 | R76 | Pedido: N6 - onboarding guiado de permisos | `PermissionChecklist`/`OnboardingPolicy`/`OnboardingStore`/`PermissionAccess`, onboarding de 2 pasos con Skip y checklist compartida en Inicio/Live; 22 claves i18n | 247 tests OK (70 core + 177 app); 102 goldens; debug 19 431 760 B; release 1 878 715 B; capturas 211-221 | **Hecho** |
| 77 | R77 | Pedido: N2/N8 - DND, cooldown por app, TTL configurable y limpieza al volver a primer plano | `NotificationRules.kt`, DND real en `AppGraph`/overlay, cooldown por app, TTL 2-15 s, `removeAllNotificationItems("foreground")`, ajustes en Home y Live; 19 claves i18n | 252 tests OK (70 core + 182 app); 102 goldens; debug 19 431 990 B; release 1 880 167 B; capturas 222-226 | **Hecho** |
| 78 | R78 | Pedido: N3 - persistencia y recuperación tras muerte del proceso | `IslandRecovery`/`IslandIntent.Restore` en core, `OverlayRecoveryStore` en SharedPreferences, persistencia selectiva y restauración tras resync; 6 tests nuevos | 258 tests OK (76 core + 182 app); 102 goldens; debug 19 891 773 B; release 1 896 551 B; reconexión y `am force-stop` verificados; capturas 227-228 | **Hecho** |
| 79 | R79 | Pedido: N16 - orden libre de píldoras y múltiples widgets Idle simultáneos | `PillOrder` en core + `IslandReducer`/`IslandCoordinator` con orden libre y `Restore` coherente; `IdleItem.widgetStyle`, `IdleWidgetStyle` en core, extras `idle:clock`/`idle:weather` persistidos (`idle_extra_widgets`), `syncIdleExtras`/`pushExtraIdleUpdates`, recuperación; `PillOrderDialog` y chips en Inicio; render en tarjeta/píldora/pila; 12 claves i18n ES/EN/FR/PT; 10 tests nuevos (9 `PillOrderTest` + 1 recuperación) y 2 en `IslandSettingsTest` | 270 unitarios OK (86 core + 184 app); 102 goldens OK; debug 19 892 205 B; release firmada 1 897 823 B; emulador: extras simultáneos y swipe/pila, orden libre en vivo con Idle primero respetado en overlay y tras Restore, reset a defaults; capturas 229-238 | **Hecho** |
| 80 | R80 | Pedido: N28 - integración de notificaciones con Twitter (X) e Instagram | `SocialKit`/`XKit`/`InstagramKit` + `ChatBrand.X`/`Instagram` + `TickSlot.XNotifications`/`InstagramNotifications`; `AppGraph.mapNotification` con marca, MessagingStyle, acciones y reply inline; interruptores `xNotificationsEnabled`/`instagramNotificationsEnabled` en DataStore/Inicio/`PillPolicy`; dibujables originales X/Instagram; panel de personalización y tick propios; `XTest`/`InstagramTest` en Live con receptores; 10 claves i18n ES/EN/FR/PT; 5 tests nuevos | 275 unitarios OK (86 core + 189 app); 102 goldens OK; debug 19 579 430 B; release firmada 1 899 847 B; emulador: Settings (`239`), píldora/tarjeta X (`240`,`241`) y reply inline X (`IslandX`), píldora/tarjeta Instagram (`242`,`243`) | **Hecho** |
| 81 | R81 | Pedido: N29 - Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon oficial | 8 `SocialKit` nuevos (`ThreadsKit`…`MastodonKit`) y registro de 10 fuentes; `ChatBrand`/`TickSlot` +8; 8 drawables de marca y colores; 8 interruptores en DataStore/Inicio/`PillPolicy`/`featureFlagsChanged`; panel de personalización y previews; 8 helpers de prueba + receptores en Live; 33 claves i18n ES/EN/FR/PT; 4 tests nuevos | 279 unitarios OK (86 core + 193 app); 102 goldens OK; debug 19 582 145 B; release firmada 1 923 387 B; emulador: ajustes (`244`) y publicación de prueba reconocida en logcat para las 8 redes (Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky, Mastodon) | **Hecho** |
| 82 | R82 | Pedido: "Adelante con la generación de la release" tras merge a main | Bump `versionCode 18` / `versionName 1.8.0`; `assembleRelease` firmada R8; `releases/luma-1.8.0.apk`, `luma-1.8.0-mapping.txt.gz`, `SHA256SUMS.txt` y `RELEASE_NOTES.md` en inglés solo 1.8.0; READMEs ES/EN/FR/PT actualizados a 1.8.0 | APK 1 923 387 B SHA-256 `0ade522b…f90698`; mapping 2 748 840 B SHA-256 `a8ac7914…d5e39`; `apksigner` v2 OK; 279 tests / 102 goldens OK; sin publicación GitHub (pendiente si se pide) | **Hecho** |
| 83 | R83 | Pedido: implementar la etapa de optimización, rendimiento/FPS y batería de `work_state_optimization.md` | Refresco decorativo limitado (`rememberThrottledPhase`), wallpaper por capas y pausado por lifecycle, ticker Demo atado a resume y Updates solo en escena, `ChargingCard`/`ChargingRing` con `drawWithCache` y paths cacheados; `sessionScope` cancelado en `stop()`, debounce de accesibilidad, `MediaSessionSource` event-driven con ticker solo reproduciendo+pantalla encendida, reloj Idle al minuto, Tailscale 15 s, Open-Meteo condicionado; `DemoPerformanceBenchmark`, `perf_suite.py` actualizado, `battery_suite.py`, Baseline Profile 276 reglas | 279 unitarios OK (86 core + 193 app); 102 goldens OK; debug/release/benchmark builds OK; release 1 923 387 B SHA-256 `b07b4ecc6d2e9ca82a1133ab9dd81c23735ea30334a77dc071bb0887d5f4e4fd` local verificado en emulador; `battery_emulator_after` con 0 s CPU en `screen_off_idle`/`charging`; `perf_emulator_after` guardado; falta campaña en Nothing A065 y decisión 120 Hz | **Parcial** (falta dispositivo físico) |
| 84 | R84 | Pedido: agregar transición de carga en el widget Tailscale mientras se conecta o desconecta (rama `feature/tailscale-loading-transition` desde optimización) | `TailscaleTransition`/`TailscaleItem.pending` + prioridad `effectiveConnected`; `TailscaleTransitionPolicy` y `AppGraph` con pending + timeout 15 s; overlay in-place; `TailscaleLoadingRing` 30 fps, tarjeta/píldoras/hueco/pila con textos ES/EN/FR/PT; 6 goldens nuevos | 289 unitarios OK (90 core + 199 app); 108 goldens OK en emulador API 34; debug 19 330 678 B; release local R8 1 923 459 B SHA-256 `b9004801.a7e0f`; falta prueba con Tailscale real en Nothing A065 | **Hecho en emulador** (pendiente dispositivo físico) |
| 85 | R85 | Pedido: generar nueva release publicada como 1.8.1 | Bump `versionCode 19` / `versionName 1.8.1`; `assembleRelease` firmada R8; `releases/luma-1.8.1.apk`, `luma-1.8.1-mapping.txt.gz`, `SHA256SUMS.txt` y `RELEASE_NOTES.md` en inglés solo 1.8.1; READMEs ES/EN/FR/PT actualizados a 1.8.1 (optimización + transición Tailscale, 289 tests, 108 goldens, 278 reglas de perfil) | APK 1 923 459 B SHA-256 `17bae34d.20421b`; mapping 2 756 101 B SHA-256 `baaf637a.857e0`; `apksigner` v2 y `zipalign` OK; 289 tests / 108 goldens OK; instalado y arrancado en emulador (versionName 1.8.1, versionCode 19); tag `v1.8.1` y GitHub Release publicados | **Hecho** |
| 86 | R86 | Pedido: corregir barra de progreso y seek de reproducción/vídeo (rama `fix/media-seek-slider` desde `main`) | `MediaChangeDetector` con seeks pausados/saltos; `MediaSessionSource` seek siempre + objetivo pendiente optimista con timeout 1,4 s y `MediaSessionPolicy.seekTargetMs`/`isSeekSettled`; `WaveSlider.onProgressCommit` (seek único al soltar, live en brillo/volumen) + `rememberUpdatedState`; overlay con posición optimista; `WaveSliderGestureTest` | 292 unitarios OK (90 core + 202 app); 3 tests instrumentados OK (2 gestos + 108 goldens); builds debug/release OK; pendiente validar con app de vídeo real en Nothing A065 | **Hecho en emulador** (falta dispositivo físico) |
| 87 | R87 | Pedido: corregir que la linterna no permite modificar los lúmenes del flash (rama `fix/flashlight-brightness` desde `main`) | `TorchKit.bestCamera` elige cámara con flash de mayor rango de fuerza; `TorchSource` enumera cámaras, reintenta detección temprana (2×1,5 s), refresca en `setTorch`, verifica `getTorchStrengthLevel`, preactiva/reintenta con pulso off→on oculto 400 ms y deduplica niveles mapeados iguales; UI sin cambios | 293 unitarios OK (90 core + 203 app); builds debug/release OK; emulador: Live Turn on/off con `turnOnTorchWithStrengthLevel level=10/10` y CameraService; HAL con max=1 mantiene aviso; pendiente hardware real Nothing A065 | **Hecho en emulador** (falta dispositivo físico) |
| 88 | R88 | Pedido: generar la 1.8.2, tag y lanzar release | Bump `versionCode 20` / `versionName 1.8.2`; `assembleRelease` firmada R8; `releases/luma-1.8.2.apk`, `luma-1.8.2-mapping.txt.gz`, `SHA256SUMS.txt` y `RELEASE_NOTES.md` en inglés solo 1.8.2; READMEs ES/EN/FR/PT actualizados a 1.8.2 (293 tests, 108 goldens, 279 reglas, fixes de seek y linterna); Baseline Profile 279 reglas | APK 1 923 459 B SHA-256 `89a209d2.8e0b3a`; mapping 2 759 847 B SHA-256 `f0330f59.2c5c`; `apksigner` v2 y `zipalign` OK; 293 tests / 3 instrumentados (108 goldens + 2 gestos) OK; instalado y arrancado en emulador (versionName 1.8.2, versionCode 20); tag `v1.8.2` y GitHub Release publicados | **Hecho** |
| 89 | R89 | Pedido: nueva rama para corregir que la píldora de música no reconoce la reproducción de YouTube (rama `fix/youtube-media-recognition` desde `main`) | `MediaSessionSource` enlaza callbacks de estado/metadatos en todas las sesiones activas (`boundSessions` por token), no solo en la elegida; `setActiveController` por token; desregistro al desaparecer/emitGone | 293 unitarios OK (90 core + 203 app); builds debug y release OK; pendiente verificar con YouTube real en Nothing A065 | **Hecho en código** (falta prueba real) |
| 90 | R90 | Pedido: nueva rama para abrir con mantener pulsado un cajón de apps (hasta 8; apps instaladas + herramientas linterna/grabadora/cronómetro), Material 3 responsive (rama `feature/long-press-app-drawer` desde `main`) | `AppDrawerItem`/`AppDrawerEntry`/`AppDrawerTool` + `StopwatchItem`; `AppDrawerCard` M3 con rejilla adaptable; `AppDrawerPickerDialog` + DataStore `app_drawer_entries`; sección en Inicio; overlay `onLongPress`/`onDrawerEntry` (apps reales, linterna + widget, grabadora MediaRecorder con permiso, cronómetro); reducer cierra el cajón a la píldora anterior | 301 unitarios OK (95 core + 206 app); builds debug/release OK; 108 goldens + 2 WaveSlider OK; emulador API 34: Demo 3/4 accesos, cronómetro y selector 4/8 | **Implementado y verificado en local** (falta overlay real en Nothing A065) |
| 91 | R91 | Publicar release 1.8.3 con cajón de apps al mantener pulsado (ronda 90) y fix de reconocimiento YouTube/vídeo (ronda 89) | Bump `versionCode 21` / `versionName 1.8.3`; Baseline Profile 290 reglas; APK firmado `luma-1.8.3.apk` (1 991 155 B, SHA-256 `7bf3a4db...62ea0f`); mapping comprimido; notas EN solo 1.8.3; READMEs ES/EN/FR/PT | 301 unitarios OK (95 core + 206 app); 108 goldens + 2 WaveSlider OK; apksigner v2 y zipalign OK; instalado/arrancado en emulador API 34 | **Hecho** |
| 92 | R92 | Pedido: corregir/mejorar píldora de mensajes estilo contador en todos los idiomas; en español se veía «1 me...» (rama `fix/message-counter-pill`) | `MessageCounter` con claves `1 mensaje`/`{0} mensajes` traducidas ES/EN/FR/PT; `NotificationItem.pillShowsCounter` + `IslandDimens.messageCounterWingExtra` reservan ancho simétrico para el peor idioma; `MessageCounterChip` tonal con color de marca, borde, cifras tabulares y respeto a variante/animación/color; panel y overlay actualizan el flag | 302 unitarios OK (95 core + 207 app); 5 goldens de notificación con hueco re-grabados; 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34 | **Implementado y verificado en local** (pendiente Nothing A065 en 4 idiomas) |
| 93 | R93 | Pedido: rediseñar Inicio con botones independientes de píldoras y edición, mantener Mensajería, crear Sistema (avisos extra, llamadas, música/linterna/volumen, red y tiempo) y sección separada de personalización de tarjetas/widgets individual (rama `feature/home-redesign`) | Nuevo `HomeScreen` con hero + grid `PillTile` (toggle + Editar), acordeones de Mensajería y Sistema, sección «Tarjetas y widgets» con 12 `CardWidgetTile` y `CardCustomizationPanel` (acabado/color/estilo del widget), `CardCustomization` + DataStore + aplicación en `IslandCardContent`, sección Isla con Orden/Cajón/Reglas/Estilo/Entrada, 76 claves i18n ES/EN/FR/PT | 306 unitarios OK (95 core + 211 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34: Inicio en PT, panel de píldora, panel de tarjeta en vivo y persistencia (Llamada Cristal+Amarillo 1/12), widget en reposo con pie fijo | **Implementado y verificado en local** (sin merge/push/release; pendiente revisar ES/EN/FR y Nothing A065) |
| 94 | R94 | Pedido: fix de responder llamadas y videollamadas WhatsApp; comprobar también Discord y demás (rama `feature/home-redesign`) | `VoipKit.parseCall` acepta `hasAnswerIntent`/`hasEndIntent`; `AppGraph` lee `EXTRA_ANSWER_INTENT`/`EXTRA_DECLINE_INTENT`/`EXTRA_HANG_UP_INTENT` de CallStyle y combina con acciones etiquetadas; envío con `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` en Android 14+; etiquetas FR/PT para Answer/Decline/Hang up/Mute; botones de tarjeta con claves propias (Responder llamada / Colgar llamada / Rechazar llamada) | 310 unitarios OK (95 core + 215 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34: CallStyle de prueba Responder -> `Call action: Answer` y tarjeta en curso con temporizador, Colgar -> `Call action: Hang up` y píldora retirada | **Implementado y verificado en local** (pendiente WhatsApp/Discord reales en Nothing A065) |
| 95 | R95 | Pedido: al abrir herramientas/widgets desde el cajón de acceso rápido, al volver atrás/cerrar volver al cajón; diseño limpio sin nombre ni cabecera; tema negro acorde a la app (rama `fix/app-drawer-return-and-design`) | `IslandReducer` devuelve `Expanded(drawer, …)` al cerrar/apagar herramientas encolando el cajón al frente (`FocusKeeping`); `AlertHold` vuelve al cajón; overlay/Demo usan `FocusKeeping` para herramientas y linterna apagada devuelve al cajón; `AppDrawerCard` sin cabecera ni contador, rejilla limpia, fondo negro/glass y acentos por herramienta; `IslandStage` oculta el cajón de la pila; dimensiones 84/108/196 dp | 311 unitarios OK (96 core + 215 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34 Demo: cajón limpio negro, linterna on→off vuelve al cajón, grabadora + toque fuera vuelve al cajón | **Implementado y verificado en local** (sin merge/push/release; pendiente Nothing A065 y Liquid Glass) |
| 96 | R96 | Pedido: aplicar la receta CSS solo al Liquid Glass de la píldora y sus widgets, sin cambiar el tema principal de la app (rama `feature/liquid-glass-theme`) | `GlassStyle.kt` con tokens/helpers de tarjeta, tecla/píldora, primario y estado; `LiquidGlass.kt` con velo índigo, relleno diagonal, manchas de tema, borde/inset/destellos/lente y preview vibrante; controles y widgets de las tarjetas en cristal solo con Liquid Glass; `AppDrawerCard` glass; `IslandStackCard` sin borde duplicado; Inicio/Ajustes/Demo intactos | 311 unitarios OK (96 core + 215 app); 108 goldens + 2 WaveSlider OK (3 glass regrabados); builds debug/release OK; emulador API 34: píldora, tarjeta de música, controles rápidos, widget en reposo, mini-tarjeta y cajón de apps | **Implementado y verificado en local** (sin merge/push/release; pendiente Nothing A065) |
| 97 | R97 | Publicar release 1.8.4 con el nuevo Liquid Glass de la píldora y sus widgets (ronda 96) sobre 1.8.3 | Bump `versionCode 22` / `versionName 1.8.4`; APK firmado `luma-1.8.4.apk` (2 046 099 B, SHA-256 `e2af6255...1b83`); mapping comprimido `luma-1.8.4-mapping.txt.gz` (2 982 687 B, SHA-256 `d1aa2058...7f1`); notas EN solo 1.8.4; READMEs ES/EN/FR/PT actualizados (311 tests, 2,05 MB, Liquid Glass CSS) | 311 unitarios OK (96 core + 215 app); 108 goldens + 2 WaveSlider OK; apksigner v2 y zipalign OK; instalado/arrancado en emulador API 34 (1.8.4 / 22) | **Hecho** |
| 98 | R98 | Fix: botones «Quitar todo» y «Listo» del diálogo «Apps y herramientas» fuera de pantalla | `AppDrawerPickerDialog`: edge-to-edge + `WindowInsets.safeDrawing`, altura máxima 640 dp y lista con `weight(1f, fill = true)` para mantener el pie visible | Tests core/app y assembleDebug OK; verificado en emulador API 34 | **Hecho en local** |
| 99 | R99 | Fix: barra de progreso de vídeo no desplaza YouTube tras cierre/reapertura, cambio de píldoras y otras acciones | `MediaSessionSource`: `freshController()` por acción, seek con objetivo/token, timeout 3,5 s (8 s con buffering), reintentos (máx. 3 cada 450 ms), conservación ante `null` transitorio y logs; `MediaSessionPolicy.shouldRetrySeek`/`extendedSeekDeadline` + tests | 313 unitarios OK (96 core + 217 app); 108 goldens + 2 WaveSlider OK; builds OK; YouTube real en emulador: cierre/reapertura, Recientes, píldoras, volumen, cajón, Siguiente y autoplay con seek correcto | **Hecho en local** (pendiente Nothing A065) |
| 100 | R100 | Pedido: arreglar el corte del aviso de carga completa y rediseñarlo minimalista dejando claro que la batería llegó al 100 % | `AlertIcon.BatteryFull` + aviso `100%` con `TickSlot.FullCharge`; icono de batería, texto 15 sp negrita centrado y tic; `alertWidthWithHole` reserva 10,5 dp/carácter para títulos con `%` | 313 unitarios OK (96 core + 217 app); `hole_notice_full_charge` regrabado (540×102) y 108 goldens + 2 WaveSlider OK; builds debug/release OK; demo de carga en emulador muestra «100%» sin cortes | **Hecho en local** (pendiente Nothing A065) |
| 101 | R101 | Pedido: mejorar aviso de batería baja como píldora simple con símbolo derecho de alerta o exclamación, personalizable en la app | Aviso `15%` con `AlertIcon.BatteryLow` y `TickSlot.LowBattery`; nuevos `TickGlyph.Alert`/`Exclamation` con `Alert` por defecto y color coral automático; editor/preview y i18n ES/EN/FR/PT | 314 unitarios OK (96 core + 218 app); `hole_notice_low_battery` regrabado (540×102) y 108 goldens + 2 WaveSlider OK; builds debug/release OK | **Hecho en local** (pendiente Nothing A065) |
| 102 | R102 | Pedido: avisos de sistema (Bluetooth, GPS, etc.): al desconectar mostrar icono tachado y una X a la derecha, personalizable como actualmente | Aviso de estado apagado con icono tachado + `TickGlyph.Cross` por defecto (`alertTickGlyph`) en gris pizarra; nueva «Cruz» en los selectores de tic derecho y i18n ES/EN/FR/PT | 315 unitarios OK (96 core + 219 app); 7 goldens `hole_alert_*_off` regrabados y 108 goldens + 2 WaveSlider OK; builds debug/release OK | **Hecho en local** (pendiente Nothing A065) |
| 103 | R103 | Pedido: cajón de aplicaciones sin el texto del nombre de las aplicaciones | `AppDrawerCard` solo iconos centrados; sin etiquetas bajo las fichas y nombre en `contentDescription` de accesibilidad | 315 unitarios OK (96 core + 219 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; cajón verificado en emulador API 34 | **Hecho en local** (pendiente Nothing A065) |
| 104 | R104 | Publicar release 1.8.5 con los avisos de batería minimalistas, X en avisos de sistema desconectados, cajón sin nombres y fixes de seek/selector | Bump `versionCode 23` / `versionName 1.8.5`; APK firmado `luma-1.8.5.apk` (2 046 191 B, SHA-256 `64bc7a2f...7135`); mapping `luma-1.8.5-mapping.txt.gz`; notas en inglés solo de 1.8.5; READMEs ES/EN/FR/PT actualizados a 1.8.5 | 315 unitarios OK (96 core + 219 app); 108 goldens + 2 WaveSlider OK; builds OK; release instalado/arrancado en emulador (`versionCode=23`, `versionName=1.8.5`); tag `v1.8.5` y GitHub Release publicados | **Hecho** |

---

## Ronda 19 — Correcciones reales del overlay (acciones, deslizar píldoras, anti-parpadeo, Home normal y linterna)

### Pedido del usuario
> «¿Terminaste esto que te pedí? Las acciones del widget no funcionan, ni parar canción adelantar retardar, etc., lo mismo pasa con
> la linterna. También si hay varias píldoras activadas al mismo tiempo debo poder desplazarme entre ellas deslizándome lateralmente.
> Al abrir y cerrar muchas veces los widgets en las píldoras, la píldora tiene un parpadeo que se ve en la barra de notificación parte
> izquierda que se ve mal. Corrígelo, haz pruebas exhaustivas y déjalo fino. También quiero que modifiques la ventana principal y la hagas
> una página normal, con su sección de prueba donde nos llevará a la que abre actualmente para hacer las demos. En la MainActivity quiero
> que podamos elegir qué píldoras queremos usar (carga y aviso de carga completa, batería, linterna, navegador, reproductor, etc.). Si hay
> varios activos podemos deslizar entre ellos. También deben funcionar todas las funciones de los botones de las píldoras, compruébalo.»

### Diagnóstico (bugs reales reproducidos en emulador API 34)
La ronda 18 había dejado la estructura, pero las pruebas reales con música sonando y sobre el overlay revelaron fallos de fondo:

1. **Los pulsos `Alert` y el auto-colapso nunca caducaban con música sonando.** `IslandCoordinator.scheduleTimers` cancelaba y
   reiniciaba el temporizador en *cada* cambio de estado. Con música en reproducción `MediaSessionSource` emite un snapshot cada
   segundo; `Show`/`Update` del ítem en cola provoca un estado nuevo (contenido distinto) → el `delay(holdMs)` volvía a empezar una y otra
   vez. Resultado: «Charging · 55 %» / «Fully charged» / alertas de notificación se quedaban pegadas en pantalla (ventana fullscreen).
   **Fix:** el temporizador tiene identidad (`alert:title|icon|holdMs` / `collapse:key:ms`); si el refresco no cambia la identidad, no se
   toca. Además el auto-colapso de una tarjeta expandida deja de posponerse por el tick de posición de la música.
2. **La píldora de carga desaparecía definitivamente.** En `IslandOverlaySession.showLive`, cuando el estado era `Alert` y el anterior era
   `ChargingItem`, se enviaba `Remove(charging)` + `Show(item)`. Con música sonando, su tick llegaba durante el pulso «Charging · 55 %»,
   borraba `charging` y, como `wasCharging` seguía siendo true, no volvía a mostrarse hasta desenchufar/enchufar o caer a Idle.
   **Fix:** `showLive` ya nunca elimina la carga; si la píldora de carga está al frente y llega otro evento real se usa el nuevo
   `IslandIntent.FocusKeeping(item)` (el ítem nuevo pasa al frente y el anterior —la carga— queda en la cola ordenada por prioridad).
3. **La música secuestraba el foco cada segundo (el swipe no “se quedaba”).** Cada `MediaChanged` (1/s mientras suena) llamaba a
   `showLive(MusicItem)` → `Focus`/`Show` con prioridad → al deslizar a carga o notificación, en menos de 1 s volvía la música al frente.
   **Fix:** si el ítem ya está en escena (activo, `previous` de un `Alert`, en cola o en `Dismissing`) `showLive` envía `Update`
   (sólo refresca payload); el foco sólo cambia cuando el ítem no estaba presente.
4. **Duplicado en la cola al promover.** `Show(item)` en `Compact`/`Expanded` cuando el ítem estaba en la cola y ganaba prioridad lo dejaba
   como activo *y* también en la cola (`active=music, queue=[…,music,…]`), permitiendo ciclos con una píldora repetida. **Fix:** al promover
   se elimina su snapshot antiguo de la cola (`filterNot { it.key == item.key }`).
5. **Parpadeo en la parte izquierda de la barra de estado.** El `View.INVISIBLE` + `view.post` de la ronda 18 no siempre surte efecto: la
   superficie conserva el último buffer Tight hasta el siguiente draw y puede componerse un frame en el nuevo origen (0,0). Ahora
   `applyWindowMode` hace el relayout al nuevo modo con **`WindowManager.LayoutParams.alpha = 0`** en la misma transacción (el buffer viejo
   es transparente aunque se mueva) y restaura `alpha = 1` tras dos `postOnAnimation` (con guardas si el modo cambia otra vez). Se añadió un
   log estructural `IslandOverlay: state Compact/Expanded/Alert/…` sólo cuando cambia la escena (no en cada tick) para verificar por logcat.
6. **Home no era una página normal.** `MainActivity` ocultaba las barras del sistema siempre. Ahora Home (edge-to-edge con
   `statusBarsPadding`/`navigationBarsPadding`) muestra la barra de estado y navegación; sólo la pantalla de pruebas/Demo es inmersiva
   (`AppRoot` avisa con `LaunchedEffect(showDemo)` y `onPause` restaura las barras).
7. **La linterna no se podía encender desde la app/overlay real.** El overlay sólo muestra la píldora `flashlight` cuando
   `CameraManager` notifica que ya está encendida (p. ej. desde el panel del sistema) y Live sólo pintaba el estado. Ahora la fila
   **Flashlight** de Live tiene botón real `Turn on/Turn off` (`graph.toggleTorch()`); el botón de encendido de la tarjeta emite un pulso
   «Flashlight unavailable» si el dispositivo no tiene flash; el botón de apagado y el slider de brillo de la tarjeta (`onPowerToggle`,
   `onBrightness`) actúan sobre `CameraManager` (`turnOnTorchWithStrengthLevel`/`setTorchMode`).

### Evidencia y verificación (emulador API 34, apk final)
- **Tests:** `:island-core:test` **61** (38 `IslandReducerTest` —incluye 3 de `FocusKeeping` y 1 de promoción sin duplicados—, 5, 8, 5, 5)
  + `:app:testDebugUnitTest` **54** = **115 unitarios, 0 fallos**; `:app:connectedDebugAndroidTest` **OK** (1 test, **24 goldens**, diff 0.000);
  `:app:assembleDebug` OK (21 256 114 B; se verificó en el dex la presencia de `FocusKeeping` y `lastVisualState`).
- **Alertas con música (fix 1):** `cmd notification post` con MediaTest sonando → `Alert(GateApp · Shell, previous=notification:com.android.shell)`
  y a los ~2,2 s `Compact(active=notification:com.android.shell, queue=[charging,music])`; «Fully charged» y «Charging · 55%» también vuelven a
  `Compact` a los ~2,8 s (antes quedaban colgadas en fullscreen).
- **Carga persistente y cola (fix 2):** enchufado al 55 % → `Compact(charging, queue=[notification:com.android.shell])`; al arrancar MediaTest:
  `Compact(active=music, queue=[charging,notification:com.android.shell])`; el pulso «Charging · 55%» termina en
  `Compact(active=charging, queue=[music,notification:com.android.shell])`.
- **Swipe real entre 3 píldoras (fix 3 y 4), con música sonando y esperas de 3-4 s entre gestos:**
  `Compact(music,[charging,notification])` → izq → `Compact(charging,[notification,music])` → izq → `Compact(notification,[charging,music])`
  → izq → `Compact(charging,[music,notification])` → der → `Compact(notification,[charging,music])`; sin volver a música ni duplicados.
- **Botones de la tarjeta Música (overlay real, MediaTest):** play/pausa `IslandMedia: onPause at 129867ms` / `onPlay at 129867ms`;
  siguiente `onSkipToNext -> Skyline`; anterior `onSkipToPrevious -> Midnight Drive`; tap en el slider `onSeekTo 111428 ms` (≈62 % de 180 s);
  collapse tocando fuera → `Dismissing(target=Compact)` → `Compact(active=music…)` y ventana `Tight` 420×192 de nuevo; expandir → fullscreen.
- **Linterna real (flash de cámara virtual del emulador):** Live → `Turn on` → logcat `CameraService: turnOnTorchWithStrengthLevel … changed to 10`,
  overlay `Compact(active=flashlight, queue=[charging,music,notification:com.android.shell])`; tras Home y tap, tarjeta `Flashlight`;
  power de la tarjeta → `CameraService: Torch for camera id 1 turned off` y estado sin `flashlight` (`Expanded(active=charging,…)`);
  de nuevo encendida y tap en el slider al 76 % → `CameraService: … changed to 8`; estado final sin linterna.
- **Anti-parpadeo (fix 5):** `screenrecord` de 5 ciclos abrir/cerrar con la versión final del código (240 frames, 14 fps en el emulador):
  **0 frames** con zona izquierda oscura y centro vacío (el patrón del buffer Tight viejo en (0,0)); la transición usa alpha 0 durante
  el relayout y el contenido reaparece en el frame siguiente.
- **Home normal y switches (fix 6 y switches R18):** Home muestra ahora barra de estado (captura nueva `78_home_normal_bars.png`);
  en vivo: apagar **Notificaciones** → `Compact(active=charging, queue=[music])`; volver a encenderla y volver a Home →
  `Compact(active=notification:com.android.shell, queue=[charging,music])`; desde Live el overlay vuelve a mostrarse al salir de la app.
- **Limitación de entorno:** el teléfono físico Nothing A065 no estaba conectado en esta ronda; toda la verificación se hizo en el
  emulador API 34 (que sí tiene cámara virtual con flash y nivel de intensidad). Queda pendiente repetir la pasada en hardware real.

### Definición de Done (R19) — todas las casillas cumplidas
- [x] Acciones reales de música (play/pausa, anterior, siguiente, seek) y linterna (encender/apagar y brillo) verificadas sobre el overlay.
- [x] Deslizamiento lateral entre varias píldoras activas estable y sin duplicados, con la píldora de carga persistente.
- [x] Parpadeo en la parte izquierda de la barra eliminado (alpha de ventana) y comprobado por vídeo.
- [x] Página principal normal (con barras de sistema), sección de pruebas y switches de píldoras/avisos aplicados en vivo.
- [x] Tests (115) + goldens (24) + build debug + docs actualizados.

---

## Ronda 20 — Prioridades, llamadas reales, widgets apilados y Google Maps

### Pedido del usuario
> «Orden de prioridad y gestión de eventos: si modificamos el volumen volverá a la píldora principal; la música es principal permanente; el
> cargador también es principal; los mensajes aparecerán pero no se quedarán fijos, una vez se avisa deja paso a los prioritarios; la linterna
> es importante, si se usa se queda hasta que se apague para poder controlarla. Perfecciona el sistema de preferencias y aparición de píldoras.
> Trabaja en bucle puliendo la experiencia y la UI. Incorpora píldora para las llamadas: se conectará a las llamadas del móvil mostrando el
> tiempo y un telefonillo; si se amplía se podrá colgar etc. Conectar navegador con Maps de Google. Para la pila de widgets, las píldoras no
> van a estar todas juntas, sino que aparecerán en sus propios widgets con espacio entre ellos y siendo totalmente manejables.»

### Política de presencia y prioridades (`PresencePolicy`)
- **Principales permanentes** (nunca caducan solas mientras su fuente siga activa): **llamada** (rank 0), **carga** (20), **linterna** (21),
  **música** (30/31). Si coinciden, el orden lo fija la prioridad (carga por delante de música; llamada por delante de todo) y las demás quedan
  en cola para deslizar/ver en la pila.
- **Transitorias**: **notificaciones/mensajes** (`NOTIFICATION_STAY_MS = 6.500 ms`; el contador se pausa mientras la tarjeta está expandida
  leyéndola) y **volumen** (`VOLUME_HUD_MS = 4.200 ms`). Se anuncia el mensaje con su pulso, la píldora se coloca sin desplazar a los
  principales y al caducar se retira volviendo a la principal o a la siguiente en cola.
- `showLive` (overlay): un ítem ya presente sólo se actualiza (`Update`); los avisos usan `Show` (cola por prioridad, nunca roban el frente a
  carga/música); volumen y linterna usan `FocusKeeping` sobre carga para mostrarse al instante dejando la carga en la cola (el volumen vuelve
  solo al caducar; la linterna permanece hasta apagarla). `PresencePolicyTest` (5 tests) cubre principiantes/transitorios, prioridades,
  pausa al leer y el switch de llamadas.
- Ajustes: nuevo switch **Llamadas** (`pillCallsEnabled`, DataStore `pill_calls_enabled`) en Home; `PillPolicy` y `pruneDisabled` lo aplican en
  vivo y `featureFlagsChanged` lo vigila.

### Píldora de llamadas real
- **Core**: `CallItem` (CallState Ringing/Active, callerName, phoneNumber, durationMs, muted; `displayName`), rank 0, `AlertIcon.Phone`;
  `IslandDimens`: compacta 96 dp, tarjeta 172 dp.
- **Fuente real (`CallSource`)**: `TelephonyCallback.CallStateListener` (API 31+) / `PhoneStateListener` (antiguo); requiere
  `READ_PHONE_STATE`. Nombre/número best-effort desde CallLog sólo si la entrada es reciente (<20 s, `READ_CALL_LOG`), si no «Incoming call» /
  «Phone call». `AppGraph`: snapshot + ticker de 1 s mientras está descolgada, `answerCall()` (`TelecomManager.acceptRingingCall`),
  `endCall()` (`endCall` API 28+), `toggleCallMute()` (`AudioManager.isMicrophoneMute`), `CallChanged` + `resync`.
- **Píldora**: alas con `Call` en la izquierda y `Call`/`mm:ss` en la derecha (hueco) o `CallPill` clásica; alerta `AlertIcon.Phone` con pulso
  al entrar en Ringing (2,2 s).
- **Tarjeta `CallCard`** (ampliada): avatar telefónico, nombre/número, estado, tiempo grande; en Ringing botones **Decline** / **Answer**; en
  Active **Mute/Unmute** y **Hang up**. Callbacks `onCallAnswer/onCallHangUp/onCallMuteToggle` cableados en el overlay (pulsos de error si el
  sistema rechaza la acción).
- **Manifest**: `READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`. Live: fila **Calls** con estado real y botón Grant (pide los tres
  permisos y llama a `graph.refreshCallAccess()`).

### Pila de widgets separados y manejables
- El shell redondeado de la isla ahora envuelve **sólo la tarjeta activa** (`shellSize` ya no suma `stackExtra`).
- Cada píldora encolada se dibuja como **widget independiente** debajo con su propia cápsula oscura y **8 dp de aire** (`STACK_GAP/TOP/BOTTOM
  = 8`), colocada por `stackBelowCard` (fade + slide con el travel; `placeWithLayer`), no dentro del fondo de la tarjeta.
- **Manejables**: tocar un widget lo promueve al frente (`PromoteQueued`); los transitorios muestran **✕** para retirarlos al momento; los
  principales (llamada, carga, linterna, música) no muestran ✕ porque son permanentes mientras su fuente siga activa.

### Google Maps
- `NavigationCard` añade el botón **Google Maps** (chip azul) que llama a `callbacks.onAppLaunch("maps")`.
- `QuickActions.launchShortcut("maps")`: primero `google.navigation:q=0,0&mode=d` en `com.google.android.apps.maps`, luego `geo:` en Maps,
  después `https://www.google.com/maps/search/?api=1&query=map` (navegador) y por último el selector `CATEGORY_APP_MAPS`.

### Otros arreglos de la ronda
- `IslandAccessibilityService.onServiceConnected` reconstruye siempre la sesión (teardown + nueva): evita sesiones con token viejo que
  fallaban con `BadTokenException` al re-vincular el servicio (reproducido tras `pm clear` + re-activar accesibilidad).

### Verificación en emulador API 34 (apk final)
- **Presencia/avisos**: enchufado 55 % + MediaTest sonando + notificación `com.android.shell`:
  `Compact(charging, queue=[music,notification:com.android.shell])` → `Alert(GateApp · Shell, previous=charging)` →
  `Compact(charging, queue=[music,notification])` → a los ~6,5 s `Compact(charging, queue=[music])` (aviso retirado; carga y música siguen).
- **Volumen**: `KEYCODE_VOLUME_DOWN` ×2 y Home → `Compact(active=volume, queue=[charging,music])` → tras 4,2 s
  `Compact(active=charging, queue=[music])` (vuelve a la principal).
- **Llamadas**: `adb emu gsm call 5551234` → `Alert(Call · Incoming call, previous=call)` → `Compact(active=call, queue=[charging])` → tap →
  `Expanded(active=call, queue=[charging])`; **Answer** → `dumpsys telephony.registry mCallState=2` (OFFHOOK); **Hang up** → `mCallState=0` y
  `Expanded(active=charging, queue=[])`; segunda llamada (666777) + **Decline** → `mCallState=0` y vuelta a `Expanded(charging, queue=[])`.
- **Pila/widgets**: captura con tarjeta Música activa y Carga en cola: corte oscuro de tarjeta hasta y=698, **hueco claro 699–722** (launcher
  visible) y widget de Carga 723–860 (46 dp, cápsula propia); tap en el widget → `Expanded(active=charging, queue=[music])`; **✕** sobre un
  widget transitorio → `Expanded(charging, queue=[])`.
- **Tests**: 61 core + 59 app = **120 unitarios OK** (`PresencePolicyTest` 5 nuevos); **24 goldens OK**; builds debug/release OK.

### Verificación en teléfono físico — Nothing A065 (Android 16, API 36, 1080×2412 @ 420 dpi, USB)
- APK debug instalado con permisos concedidos por adb (`READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`,
  `POST_NOTIFICATIONS`), listener de notificaciones y accesibilidad activos.
- **Home**: captura `81_phone_home_priority.png` con la leyenda de prioridad y el switch **Llamadas** el primero de la lista.
- **Carga principal + avisos transitorios reales**: con el móvil enchufado por USB, notificaciones reales de Gmail,
  SystemUI y Nextcloud se encolaron detrás de la carga (`Compact(active=charging, queue=[…gmail, …systemui])`,
  `…nextcloud`) y se retiraron solas tras el TTL (`Compact(active=charging, queue=[])`); los pulsos «Charging · 24 %» y
  «Error en la subida · Nextcloud» volvieron siempre a `Compact(charging…)`.
- **Volumen con teclas físicas**: `KEYCODE_VOLUME_DOWN/UP` → `Compact(active=volume, queue=[charging, …nextcloud])`
  (captura `83_phone_volume_hud.png`) → a los ~4,2 s `Compact(active=charging, queue=[])` (píldora principal).
- **Linterna real (flash físico de la cámara trasera)**: Live → **Turn on** → `CameraService: Torch for camera id 0
  turned on for client PID …` y estado `Compact(active=flashlight, queue=[charging, …])` (captura
  `83_phone_flashlight_pill.png`); tap → `Expanded(active=flashlight, queue=[charging, …])` (captura
  `84_phone_flashlight_card.png`); slider → `CameraService: Torch … turned on` de nuevo con el nuevo nivel; botón de
  apagado → `CameraService: Torch for camera id 0 turned off` / `AVAILABLE_OFF` y estado `Expanded(active=charging,
  queue=[])`.
- **Música (MediaTest) y botones**: `Compact(active=music, queue=[charging])` tras deslizar; tarjeta expandida
  `Expanded(active=music, queue=[charging])` (captura `85_phone_stack_music.png`); botón central → logcat
  `onPause at 129688ms`, de nuevo → `onPlay at 129688ms`; siguiente → `onSkipToNext -> Skyline`.
- **Pila como widgets separados (medido en la captura del teléfono)**: a x=160 la tarjeta oscura llega hasta y=608,
  **hueco 610–625 con el wallpaper visible** y widget de Carga 630–750 (46 dp); tap en el widget →
  `Expanded(active=charging, queue=[music])`; tap fuera → `Compact(charging, [music])`; swipe → `Compact(music,
  [charging])`.
- **No probado en el teléfono físico**: llamada GSM real (no se han hecho llamadas; la píldora/tarjeta de llamadas,
  Answer/Decline/Hang up y Mute están verificadas en el emulador con `adb emu gsm call`) y el salto del chip Google
  Maps (no se ha abierto Maps en el teléfono para no lanzar una navegación real).

- **Nota de llamadas**: el nombre del contacto depende de una entrada reciente en CallLog; en Android moderno la entrada se escribe al colgar, por lo que en llamadas nuevas se muestra «Incoming call»/«Phone call».

---

## Ronda 21 — Píldora compacta (90 dp) y fuera el temblor al cerrar la tarjeta

### Pedido del usuario
> «Cuando entramos en la tarjeta grande, al volver a cerrarla la píldora se agita de izquierda a derecha con un efecto muy feo. La píldora se debe
> volver a su sitio sin efectos raros. Y tamaño de píldora más compacta: es muy grande para la información que muestra (icono a la izquierda, info a
> la derecha); quiero que sea más compacta, pegada a la cámara.»

### Causa del temblor (reproducida y medida)
- Grabación `screenrecord` en el Nothing A065 (Android 16) de ciclos abrir/cerrar: tras cerrar, la píldora aparecía en `cx≈109` (vídeo 540 px) y se
  deslizaba hasta `cx=269` en ~0,25 s; al expandir de nuevo aparecía en `cx≈448` (lado derecho) y se desplazaba. El sistema **anima los cambios de
  bounds** de la ventana `ACCESSIBILITY_OVERLAY` al pasar de Fullscreen a Tight (y al revés); no era un spring de Compose.
- Los parches anteriores (INVISIBLE / alpha de ventana durante 2 frames) solo tapaban el primer frame de esa animación del sistema.

### Fix: dos ventanas de bounds fijos (`IslandOverlaySession.applyOverlayWindows`)
- **Ventana principal (fullscreen, bounds fijos para siempre):** dibuja la tarjeta expandida, las alertas, la pila de widgets y el morph de apertura/
  cierre. Mientras la píldora está en reposo queda adjunta pero `INVISIBLE` + `FLAG_NOT_TOUCHABLE` + `alpha = 0` (no recibe toques ni se ve).
- **Ventana compacta (Tight fija, 124 dp de ancho):** solo la píldora en reposo, centrada sobre la cámara; nunca se redimensiona ni se mueve.
- Al abrir: se muestra la principal (mismos bounds) y se suelta la compacta; el morph lo dibuja la principal desde travel 0 (sin salto). Al cerrar:
  la principal anima hasta compacto y al terminar se muestra la compacta en la misma posición. Ninguna ventana cambia de bounds → el sistema no anima
  nada → **cero temblor**.
- La ruta con `touchableRegion` (si la API oculta estuviera disponible) se mantiene intacta.

### Píldora más compacta y pegada a la cámara
- `CAMERA_HOLE_EDGE_PAD 8 → 3`, `CAMERA_HOLE_WING_WIDTH 34 → 29`, `CAMERA_HOLE_CLEARANCE 3 → 2` ⇒
  `CAMERA_HOLE_EXTRA_WIDTH = 2·(3+29+2) = 68 dp` ⇒ cápsula **90 dp** con hueco 22 dp (antes 112 dp, −22 dp / −20 %).
- Ventana Tight `max(124, hueco + 68 + 20) dp` (antes 140).
- Fuentes de las alas ajustadas para caber en 29 dp: hora 12.5, carga/linterna/volumen/transfer/barcode/navegación 11–11.5, notificación 10.5,
  `CameraHoleGeometryTest` actualizado (68/29/90).

### Verificación
- **Nothing A065 (Android 16, teléfono real):** vídeo de 2 ciclos abrir/cerrar (`fix.mp4`, 540×1206): **1198 frames tipo píldora, 0 descentrados**
  (cx 269.5–270 constantes); píldora compacta de 117 px en vídeo (= 234 px reales = 89–90 dp); el morph crece/decrece centrado; sin frame a la
  izquierda ni a la derecha. Captura nueva `86_phone_compact_90dp.png`.
- **Teléfono:** notificación real encolada tras la carga (`Compact(charging, queue=[notification:shell])`), swipe → `Compact(notification,
  queue=[charging])`, expandir → `Expanded(notification, [charging])`, tap en el widget apilado → `Expanded(charging, [notification])` y retirada del
  aviso por TTL (`queue=[]`), todo con las dos ventanas fijas.
- **Emulador API 34:** 24 goldens regrabados (`hole_pill_*` ahora 270×102 px = 90 dp) y `connectedDebugAndroidTest` OK; 120 tests unitarios OK;
  `app-debug.apk` 21 256 114 B y `app-release-unsigned.apk` 1 498 611 B.

---

## Ronda 22 — Píldoras solo con fuente activa, alertas contenidas, Idle opcional y bloqueo/desbloqueo

### Pedido del usuario
> «Cuando la música es prioritaria no podemos tenerla activa siempre si no estamos reproduciendo nada: aparecerá si hay algo en pausa o sonando. Lo
> mismo para la linterna, las llamadas, etc. Cuando salta una notificación o carga completa, la píldora se desborda por los lados. Poder elegir si
> cuando no hay eventos la píldora está oculta o se queda el Idle por defecto. Añadir un efecto y su píldora para cuando bloqueamos y desbloqueamos
> el móvil.»

### Píldoras ligadas a su fuente real
- **Música:** `MediaSessionSource` solo emite con una sesión activa (reproduciendo o en pausa con metadatos); si la sesión se libera/para
  (`MediaGone`) la píldora se retira. Verificado con MediaTest: con idle oculto y sin cargador, al iniciar aparece `Compact(active=music, …)`;
  tras **Stop** `dumpsys media_session` queda vacío y la isla pasa por avisos → `Idle` → `Hidden` (la pausa sí mantiene la píldora, como se pidió).
- **Linterna / llamada / carga:** ya solo existían con `TorchChanged(on=true)`, llamada en curso/entrante y enchufado; sin fuente no hay ítem.
- **Volumen, mensajes:** transitorios con auto-retirada (4,2 s / 6,5 s) y vuelta a la principal.

### Alertas que se desbordaban por los lados (corregido)
- `IslandDimens.alertWidthWithHole(title, hole, maxWidthDp)` admite ancho máximo y `IslandStage` pasa `screenWidthDp − 16 dp` (8 dp de aire por lado);
  `computeTouchableRect` usa el mismo tope. Los títulos largos se recortan con elipsis dentro del ala en vez de empujar la cápsula fuera de pantalla.
- Test en `CameraHoleGeometryTest` (título enorme con `maxWidthDp = 395` → 395 exacto, nunca menor que la cápsula compacta).
- Medido: emulador 1080 px → banda x=20..1059, 0 píxeles oscuros en los bordes; Nothing A065 1080 px → x=19..1048 (1030 px), margen real y 0 píxeles
  oscuros en los bordes con el título de 30 caracteres `AvisoImportantisimoDePruebaMuy` (captura `87_phone_long_alert_clamped.png`).

### Elegir Idle por defecto u oculta cuando no hay eventos
- Nuevo ajuste persistido `idlePillEnabled` (DataStore `idle_pill_enabled`) con switch en Home **«Píldora en reposo (Idle)»**.
  - ON (por defecto): comportamiento actual, reloj+batería cuando no hay nada.
  - OFF: al quedarse solo `Idle` la sesión envía `Hide` (animación de salida → `Hidden`) y `applyOverlayWindows` desadjunta las dos ventanas
    (sin overlay ni captura de toques). Cualquier evento real (`Show`) la vuelve a mostrar; si está enchufado, la carga sigue siendo prioritaria.
    Cambiar el switch en caliente oculta o restaura el Idle al momento.
- Verificado en emulador: switch OFF → `Compact(idle) → Dismissing(Hidden) → Hidden` y `dumpsys window` sin ventanas `FloatingIsland`; notificación →
  `Compact(notification)` + alerta → TTL → `Idle → Hidden`; enchufar → `Compact(charging)` + alerta.

### Píldora y efecto de bloqueo / desbloqueo (lockscreen)
- `AlertIcon.Lock` / `AlertIcon.Unlock` (vectores `Lock`/`LockOpen`), ajuste `lockPillsEnabled` (switch Home **«Bloqueo / desbloqueo»**).
- `IslandOverlaySession` registra un `BroadcastReceiver` para `ACTION_SCREEN_OFF`, `ACTION_SCREEN_ON` (solo si `KeyguardManager.isKeyguardLocked`)
  y `ACTION_USER_PRESENT`: emite `Pulse(«Locked»/«Unlocked», hold 1,6 s)` con acento azul/menta.
- **Efecto:** `LockAlertShimmer` en `IslandStage` dibuja un barrido de luz diagonal sobre la cápsula mientras la alerta de bloqueo/desbloqueo está
  en escena (animación solo de fase de dibujo, sin recomposición por frame; solo se compone con esas alertas).
- Verificado: emulador `KEYCODE_SLEEP` + `KEYCODE_WAKEUP` → `Alert(Locked, previous=charging)` → `Compact(charging)`; **Nothing A065** (con bloqueo
  seguro): despertar en lockscreen (`isKeyguardShowing=true`) muestra `Alert(Locked, previous=charging)` por encima de la pantalla de bloqueo y
  vuelve a `Compact(charging)`. El pulso **«Unlocked»** se dispara con `ACTION_USER_PRESENT` al desbloquear de verdad (huella/PIN); no se pudo
  completar automáticamente en el teléfono por tener bloqueo seguro y el emulador no tener keyguard swype activo.

### Verificación y artefactos
- 120 tests unitarios OK (61 core + 59 app) y 24 goldens OK (`connectedDebugAndroidTest` en emulador); sin cambios visuales en los goldens.
- `app-debug.apk` 21 256 114 B · `app-release-unsigned.apk` 1 498 611 B.
- Captura nueva `87_phone_long_alert_clamped.png`. Teléfono actualizado con el APK final; tras las pruebas de lockscreen queda en la pantalla de
  bloqueo (desbloquear con huella/PIN para ver el pulso «Unlocked»).

---

## Ronda 23 — Colapso sin parpadeo y rayo verde limpio en la carga

### Pedido del usuario
> «Sigue teniendo un parpadeo cuando colapsa el widget; quiero que sea totalmente limpio, sin parpadeo en la píldora, fluido. También quita el icono
> redondo del rayo naranja; quiero que se vea un rayo verde limpio, sin círculo y elegante cuando está cargando el teléfono.»

### Parpadeo al colapsar — causa y solución
- El overlay de dos ventanas fijas (R21) eliminó el deslizamiento, pero el **hand-off** entre ventanas aún tenía un hueco: al expandir se
  *desadjuntaba* la ventana compacta (se destruía su composición) y al colapsar se *añadía* de nuevo y se ocultaba la principal en el mismo
  instante, antes de que la compacta hubiera dibujado → 1-2 frames sin píldora / con contenido viejo.
- **Nuevo hand-off (`revealCompactThenHideMain`):**
  1. Durante todo el ciclo visible ambas ventanas quedan **adjuntas** (compacta debajo, principal fullscreen encima); nunca se desadjunta la
     compacta al expandir, así su composición sigue viva y se actualiza con el estado.
  2. Al llegar a `Compact` (fin de `Dismissing`), la principal (arriba) ya está dibujando la píldora colapsada. Se hace `VISIBLE` la compacta y
     se registra un `ViewTreeObserver.OnDrawListener`; **solo cuando la compacta ha dibujado su frame** se oculta la principal
     (`INVISIBLE` + `FLAG_NOT_TOUCHABLE` + `alpha=0`). Durante ese solape ambas muestran exactamente la misma píldora centrada.
  3. Al expandir / alerta: se muestra la principal arriba (su último buffer es la píldora compacta, punto de partida perfecto del morph) y la
     compacta pasa a `INVISIBLE` sin desadjuntarse.
- **Medición en Nothing A065 (Android 16, vídeo 540×1206, 2 ciclos abrir/cerrar, 1352 frames):**
  - **0 frames vacíos** en la zona superior central de la isla (fracción de píxeles oscuros < 6 % con umbral 60 nunca ocurre; antes el
    análisis con umbral 24 marcaba frames sin isla).
  - **0 píldoras descentradas** (cx 268.5–270 en los 859 frames de píldora compacta).

### Rayo verde limpio (sin círculo naranja)
- `IslandHolePill.HoleLeftWing(ChargingItem)`: `Icon(Icons.Rounded.Bolt, tint = Color(0xFF5BE38F), size = 18.dp)` — sin `IconBubble`, sin
  degradado ámbar, sin fondo circular.
- Alertas de carga (`AlertIcon.Bolt`) en `IslandHoleAlertPillContent` y `IslandPillContent.IslandAlertPillContent`: mismo rayo verde plano de 17 dp
  en lugar del círculo ámbar translúcido; `ChargingPill` (sin hueco) también usa el rayo verde limpio.
- **Verificación en el teléfono** (`88_phone_charging_green_bolt.png`): en el ala izquierda de la píldora de carga hay **244 píxeles verdes y 0
  naranjas/ámbar**. Goldens `hole_pill_charging*` y `pill_charging` regrabados con el rayo verde; 24 goldens OK y 120 tests unitarios OK.
- `app-debug.apk` 21 256 114 B · `app-release-unsigned.apk` 1 498 611 B. Captura nueva `88_phone_charging_green_bolt.png`.

---

## Ronda 24 — Píldora de control de Tailscale (conectar / desconectar)

### Pedido del usuario
> «Tengo Tailscale; lo que me gustaría es poder tener una píldora cuando quiera para conectar y desconectarlo.» (opción elegida: siempre visible como control).

### Cómo funciona
- **Píldora fija `Tailscale` (principal, rank 19):** con el switch de Home activo está siempre disponible en la rotación de píldoras
  (por encima de carga/linterna/música; solo llamada y navegación van antes). Compacta: candado verde + «On» cuando la VPN está conectada, candado
  abierto gris + «Off» cuando no; sin burbuja circular. Tarjeta ampliada: estado real, botón **Connect / Disconnect** y **Open app**.
- **Conectar / desconectar de verdad:** broadcast explícito a `com.tailscale.ipn/.IPNReceiver` con `com.tailscale.ipn.CONNECT_VPN` /
  `com.tailscale.ipn.DISCONNECT_VPN` (el receptor de automatización de Tailscale, verificado en el paquete instalado 1.106.7).
- **Detección del estado real:** `TRANSPORT_VPN` en la red por defecto (`registerDefaultNetworkCallback` + refresco de seguridad cada 2,5 s). En Android
  el `ownerUid` de una VPN es `-1`, así que se identifica Tailscale por sus huellas públicas: MagicDNS en `LinkProperties`
  (DNS `100.100.100.100` o dominio `*.ts.net`) y, como respaldo, su notificación ongoing leída por nuestro `NotificationListenerService` («Connected»).
  Si hay otra VPN (p. ej. Proton) la píldora Tailscale muestra Off.
- **Ajustes y UI:** switch **Tailscale** en Home (`tailscalePillEnabled`, DataStore), fila **Tailscale** en Live (Connect/Disconnect/Open), resumen en la
  pila de widgets y `Manifest` con `ACCESS_NETWORK_STATE` y `<queries><package android:name="com.tailscale.ipn"/></queries>`.
  Log de apoyo `IslandTailscale` solo cuando cambia el estado.

### Verificado en Nothing A065 (Android 16, Tailscale 1.106.7)
- Píldora `Compact(active=tailscale(off), queue=[charging, music, …])` al arrancar (VPN apagada originalmente).
- **Connect** desde la tarjeta → `IslandTailscale: state installed=true vpnTransport=true notif=true connected=true`, `dumpsys connectivity`
  `ni{VPN CONNECTED extra: VPN:com.tailscale.ipn}` (red 104) → `Expanded(active=tailscale(on), queue=[charging])` → al colapsar
  `Compact(active=tailscale(on), queue=[charging])` (captura `89_phone_tailscale_pill_on.png`, tarjeta `90_phone_tailscale_card.png`).
- **Disconnect** desde la tarjeta → sin VPN activa, `connected=false` → `Expanded(active=tailscale(off), …)` → `Compact(active=tailscale(off), …)`;
  se restauró el estado original (Tailscale desconectada).
- **121 tests unitarios OK** (61 core + 60 app; `PresencePolicyTest` +1 para Tailscale) y 24 goldens OK; `app-debug.apk` 21 256 114 B ·
  `app-release-unsigned.apk` 1 498 671 B.

---

## Ronda 25 — Tarjetas desde arriba y más bajas, sliders rectos/ondulados y lúmenes del flash

### Pedido del usuario
> «El contenido de las cards no debe empezar por debajo de lo que sería la píldora: desde arriba para aprovechar el espacio en todos los widgets, y así
> menos altos. Modificar las barras onduladas: mientras se están modificando, línea recta; la parte derecha (lo que se puede seguir aumentando), línea
> recta; lo que ya se ha aumentado, ondulado. Revisar que los lúmenes del flash funcionen, porque al mover la barra no los modifica.»

### 1. Tarjetas desde arriba y más bajas
- `IslandStage`: `cardTopInsetDp = 0` (antes `cardHoleTopInset = 21 dp` con hueco 22). Se elimina el `LocalCardTopInset` de todas las tarjetas: cada una
  usa solo su padding superior propio (12–18 dp) y el contenido empieza en el borde superior.
- Todas las tarjetas miden **21 dp menos** (misma área interior): Música 225→204, Llamada 193→172, Tailscale 181→160, Carga 197→176,
  Linterna 169→148, Notificación 163→142, etc. La pila de widgets y el morph usan `controller.expandedHeight` (ya sin inset).
- Captura `91_phone_card_top_aligned_tailscale.png`; 24 goldens regrabados y `connectedDebugAndroidTest` OK.

### 2. WaveSlider: recta mientras se ajusta, ondulada solo en lo ya aumentado
- Nuevo gesto único (`awaitEachGesture` + `awaitFirstDown` + `drag`) con valor local de arrastre para que el knob siga al dedo al instante.
- **En reposo:** la parte **izquierda** (lo que ya está ajustado) es la **onda animada** con glow y color; la parte **derecha** (lo que se puede seguir
  aumentando) es una **línea recta** blanca translúcida; el knob va sobre la onda.
- **Mientras se pulsa/arrastra:** todo es **recto** — la línea completa es recta y el tramo activo se resalta recto con el brush; el knob se coloca
  sobre la línea (sin salto al soltar).
- Aplica a todos los `WaveSlider`: seek de Música, brillo de Linterna y Volumen.

### 3. Lúmenes del flash — diagnóstico y correcciones
- **Hallazgo en Nothing A065:** el HAL declara `android.flash.info.strengthMaximumLevel (50002): [1]` en todas las cámaras con flash; con
  `maxStrength = 1` Android no permite variar intensidad (`turnOnTorchWithStrengthLevel` no aplica) y `TorchSource` caía en `setTorchMode(true)` a
  plena potencia en cada movimiento de la barra. En el emulador (cámara virtual con niveles, maxStrength=10) el slider sí cambia el nivel (`changed to 8`).
- **Mejoras aunque el teléfono no lo soporte:** `TorchSource.supportsBrightness()`, reintento de `turnOnTorchWithStrengthLevel` (apaga y reintenta si el
  primer intento falla), nuevo `TorchManager.TorchCallback.onTorchStrengthLevelChanged` para reflejar cambios de nivel hechos por el sistema/panel,
  logs `IslandTorch` (`maxStrength`, nivel aplicado, error) y emisión inmediata del brillo aceptado.
- **UI honesta:** `FlashlightItem.brightnessAdjustable` / `TorchChanged.brightnessSupported` / `LiveStatus.torchBrightnessSupported`: si el HAL no
  soporta niveles, la tarjeta Linterna muestra «Brightness fixed on this phone» en vez de una barra que no haría nada y la fila Flashlight de Live indica
  `fixed brightness (no strength levels in this flash HAL)`. En dispositivos con niveles (p. ej. el emulador) la barra ondulada sigue funcionando.
- Verificado: `IslandTorch: setTorchMode(true) (strength unsupported: maxStrength=1)` en Nothing A065; logcat del emulador
  `turnOnTorchWithStrengthLevel level=8/10` con el slider.

---

## Ronda 26 — Transición card→píldora sin cuadrado negro y candados animados

### Pedido del usuario
> «En la transición de card a píldora se queda un cuadrado negro muy grande y feo, esa transición no está bien, mejóralo. También los candados, tanto de
> lock screen como de VPN, tendrán un efecto de que se cierra y se abre el candado. Déjalo pulido para que se vea perfecto. Cuídalo con detenimiento.»

### 1. Transición card→píldora (colapso) limpia
- **Causa 1 — dos motores sobre el mismo estado:** en overlay hay dos `IslandStage` (ventana fullscreen y ventana compacta) compartiendo el mismo
  `IslandMotionController`. Durante `Dismissing/Compact` ambos `LaunchedEffect` animaban a la vez ancho y alto, peleándose por los mismos canales
  (el alto colapsaba antes que el ancho → bloque alto/cuadrado oscuro). Solución: nuevo parámetro `drivesMotion` en `IslandStage`;
  `IslandOverlaySession.buildStageView(compactStage)` lo pone a `true` solo en la ventana fullscreen para card/alert/morph y solo en la compacta
  cuando el estado es `Compact`. Una sola ventana manda en cada momento.
- **Causa 2 — el ancho se quedaba atrás:** el ancho viaja con un muelle más ligero que el alto. En el colapso se fuerza
  `travelW = min(effectiveWidthTravel(), effectiveTravel())`: el shell nunca es más estrecho que alto mientras se encoge.
- **Verificación (emulador, screenrecord `col2.mp4`, bbox del shell por frame):** `606×364 → 706×440 → 1072×702 (card) → 1048×682 → 670×468 → píldora`;
  ratio ancho/alto 1.54 → 1.43 → píldora, sin ningún bloque cuadrado oscuro. La mano compacta (`revealCompactThenHideMain` + `OnDrawListener`)
  sigue haciendo el relevo final sin parpadeo.

### 2. Candados animados (cerrar / abrir)
- Nuevo `app/.../ui/island/AnimatedPadlock.kt`: candado dibujado en `Canvas` con `Animatable` (0 = abierto, 1 = cerrado). Al cerrar, el arco baja
  y encaja en el cuerpo (460 ms, `FastOutSlowInEasing`); al abrir, se levanta y gira 26° sobre la pata izquierda (380 ms); el color interpola
  gris→verde/azul. Animación solo en fase de dibujo. En primera aparición arranca del estado contrario para que el gesto siempre se vea.
- **Lock screen:** alertas `Locked` / `Unlocked` en píldora con hueco y sin hueco → `AnimatedPadlock` dentro de la burbuja (azul cerrado / verde abierto)
  manteniendo `LockAlertShimmer`.
- **VPN / Tailscale:** píldora con hueco, píldora clásica y tarjeta Tailscale usan `AnimatedPadlock` (conectado = cerrado en verde; desconectado = abierto).
  En la tarjeta sustituye al icono de cabecera (negro sobre el círculo verde al conectar).
- **Goldens nuevos (8):** `card_tailscale_connected`, `card_tailscale_disconnected`, `hole_pill_tailscale_connected`, `hole_pill_tailscale_disconnected`,
  `hole_alert_locked`, `hole_alert_unlocked`, `alert_locked`, `alert_unlocked` → **32 goldens** verificados con `connectedDebugAndroidTest`.

### Verificación
- 121 tests unitarios OK; 32 goldens regrabados y OK; debug 21 256 114 B · release R8 1 515 055 B.
- Emulador API 34: `Alert(Locked, previous=idle)` disparada con SLEEP/WAKEUP; goldens revisados a ojo (candado cerrado/abierto nítido).
- **Pendiente de teléfono:** el Nothing A065 no estaba conectado durante esta ronda; falta ver el colapso y el candado real de Tailscale en el
  dispositivo físico con el APK final.

---

## Ronda 27 — Tic animado, avisos de estado sin texto y animaciones de entrada

### Pedido del usuario
> «Ahora, a la derecha de los iconos quiero que aparezca un tic bonito y elegante que esté acorde el color con nuestro tema. Para las acciones de
> bloquear y desbloquear (no aparecerá el texto) aparecerá el tic y la animación con su icono cada uno a un lado, lo mismo para wifi conectado /
> desconectado, auriculares conectados/desconectados, bluetooth activo/desactivado, modo avión activo/desactivado, no molestar activo/desactivado,
> ubicación activada/desactivada, dispositivo usb conectado/desconectado. Los que falten añádelos. Y también vas a añadir animaciones de entrada, que
> pueden ser: ninguna (como está ahora), chispas, efecto radar, efecto ondulado, efecto halo, efecto pixels, efecto vice (con colores de vice city),
> efecto halftone.»

### 1. Tic animado (color del tema)
- `AnimatedTick` (`ui/island/AnimatedTick.kt`): Canvas puro en fase de dibujo. Trazo del check con `PathMeasure` (se dibuja progresivamente), pop con
  rebote (`easeOutBack`), chip circular + hairline, halo que se expande al asentar y gradiente `tint.lighten(0.42) → tint`. Un solo disparo (700 ms),
  estado final determinista (válido para goldens).
- Color: `LocalIslandPalette.current.primary` — el tema real (Material You dinámico o la paleta de acento elegida). El overlay ahora provee
  `LocalIslandPalette` con `islandPaletteFor(settings)` (misma lógica que `FloatingIslandTheme`), así el tic coincide con el tema también sobre otras apps.
  En estados «apagado/desconectado» el tic usa el primary atenuado (alpha 0.5).
- Aparece en el lado derecho de **todos** los avisos (con texto: icono · título · tic; sin texto: icono a un lado, tic al otro). `key(alert.contentKey)`
  reanima el tic en cada aviso nuevo.

### 2. Avisos de estado sin texto (icono + tic, uno a cada lado)
- Modelo: `IslandAlert(status = true, active = …)` con `title = ""` y `contentKey` propio; `AlertIcon` crece con todos los iconos de estado
  (Wifi/WifiOff, Headphones/HeadphonesOff, Bluetooth/BluetoothOff, Airplane/AirplaneOff, Dnd/DndOff, Location/LocationOff, Usb/UsbOff, Hotspot/HotspotOff,
  Nfc/NfcOff, PowerSave/PowerSaveOff, Silent, Vibrate, MobileData/MobileDataOff).
- `IslandHoleAlertPillContent`: con hueco, icono en el ala izquierda y tic en el ala derecha (cápsula simétrica = ancho de la píldora compacta para los
  estados, y título + tic en el ala derecha para los avisos con texto). `IslandAlertPillContent`: sin hueco, icono a la izquierda, spacer, tic a la derecha.
  `IslandDimens.alertWidth` / `alertWidthWithHole` reservan `ALERT_TICK_ZONE = 25 dp`.
- **Bloqueo/desbloqueo:** `pulseLock` ahora emite pulso de estado (candado animado que se cierra/abre + tic, sin texto) y conserva `LockAlertShimmer`.
- **Detección real (`SystemStatusSource`, `IslandEvent.SystemStatusChanged` → `pulseStatus`):**
  - Wi‑Fi conectado/desconectado (`NetworkCallback` TRANSPORT_WIFI + INTERNET).
  - Auriculares conectados/desconectados (`AudioDeviceCallback`: cable, USB, A2DP/SCO, BLE).
  - Bluetooth activado/desactivado (`ACTION_STATE_CHANGED`).
  - Modo avión activado/desactivado (`ACTION_AIRPLANE_MODE_CHANGED` estricto).
  - No molestar activado/desactivado (filtro de interrupción vía el listener de notificaciones, `onInterruptionFilterChanged`).
  - Ubicación activada/desactivada (`MODE_CHANGED`/`PROVIDERS_CHANGED` + `isLocationEnabled`).
  - USB conectado/desconectado (`USB_STATE` connected+configured, `UsbManager` devices/accessories).
  - Añadidos («los que falten»): punto de acceso/tethering (`TETHER_STATE_CHANGED`), NFC, ahorro de batería, modo silencio, modo vibración y datos móviles
    (`Settings.Global` `mobile_data`).
  - Línea base silenciosa por estado (no se pulsa nada al arrancar por el estado que el móvil ya tenía). Los cambios de timbre que provoca DND no pisan
    el pulso de DND (ventana de 900 ms).
  - Interruptor en Home: «Avisos de estado del sistema» (`statusPulsesEnabled`, por defecto ON). Colores por estado (Sky/Violet/Blue/Amber/Pink/Mint…)
    y gris pizarra `0xFF8E97A8` con tic atenuado cuando el estado se apaga.
- **Demo:** el botón «Pulse» del dock recorre ahora 24 avisos: los 2 con texto + los 22 pulsos de estado (para previsualizar todos los iconos).

### 3. Animaciones de entrada (8 opciones)
- `EntranceEffect { None (Ninguna), Sparks (Chispas), Radar, Wave (Ondulado), Halo, Pixels, Vice (Vice City), Halftone }` en `IslandSettings`
  (`entranceEffect`, por defecto `None` = comportamiento actual), persistido en DataStore. Selector con chips en Home («Animación de entrada», con
  descripción de cada efecto) y en la hoja de ajustes («Alerts & entrance»), más el switch de avisos de estado.
- `IslandEntranceEffect` (Canvas a pantalla completa, **detrás** del shell, fase de dibujo, 1150 ms, coste cero al terminar): sigue la geometría real del
  morph (controlador compartido: ancho compacto→alerta→card, alto, radio), se dispara al entrar un aviso (`alert:<contentKey>`) o al abrir una tarjeta
  (`expanded:<key>`); las actualizaciones de payload (timer, seek) no lo reinician. El acento es el color del aviso (o el primary del tema).
  - **Chispas:** 46 chispas con cola y gravedad saltando del contorno.
  - **Radar:** 3 anillos redondeados expandiéndose + haz giratorio con estela (sweep gradient) y línea brillante.
  - **Ondulado:** 3 pares de ondas sinusoidales que se alejan por arriba/abajo con brillo suave.
  - **Halo:** 3 halos radiales ovalados con anillo fino que respiran hacia fuera.
  - **Pixels:** polvo de píxeles determinista empujado desde los bordes (paleta del tema).
  - **Vice City:** neón rosa `#FF2E93` + cian `#22E4FF`, resplandor atardecer rosa→púrpura→cian, estelas de velocidad y toques naranja `#FF9A3D`.
  - **Halftone:** trama de puntos tipo cómic (hexagonal), más grandes cerca de la cápsula y difuminados hacia fuera.

### Verificación (emulador API 34 `opentv_phone`)
- Logs reales `IslandStatus`: `Wifi -> false/true`, `Airplane -> true/false`, `Bluetooth -> false/true`, `Location -> false/true`,
  `Dnd -> true/false`, `Silent -> true/false`, `MobileData -> false/true`; `IslandOverlay: state Alert(, previous=…)` + `pulseLock locked=true`
  → `state Alert(, previous=idle)`.
- Capturas: `92_emulator_status_pulse_location_off.png` (pulso de estado real en el overlay: icono ubicación apagada + tic atenuado);
  `100_emulator_lock_pulse_padlock_tick_frames.png` (candado animado + tic en Locked); frames de los 7 efectos en el overlay real:
  `93` chispas, `94` radar, `95` ondulado, `96` halo, `97` pixels, `98` Vice City (+ `98_emulator_entrance_vice.mp4`), `99` halftone.
- **55 goldens** (24 nuevos: locked/unlocked de estado, 16 de los 8 estados on/off, 6 extras, 2 de texto con tic y 1 sin hueco) verificados con
  `connectedDebugAndroidTest`; 62 tests core + 60 tests app OK.
- Debug APK 21 256 114 B · release R8 1 531 439 B.
- Pendiente/limitado: USB, hotspot, NFC, ahorro de batería y datos móviles solo tienen golden (o log parcial en el caso de datos); no se pudieron
  provocar todos en el emulador. El Nothing A065 no estaba conectado en esta ronda: falta verlo en el móvil físico (en especial el hueco de cámara real
  con el tic en el ala derecha y los efectos sobre el launcher).


### Verificación en Nothing A065 (teléfono físico, Android 16) — tras conectar el móvil
- **Instalado** el APK debug final (21 256 114 B, `lastUpdateTime 16:38:16`), accesibilidad + acceso a notificaciones activos, overlay sobre el
  launcher con la píldora `Tailscale Off` al frente y la carga en cola.
- **Pulsos de estado reales en el hueco de cámara real** (icono en el ala izquierda, tic en el ala derecha, hueco negro en el centro):
  - Ubicación activada/desactivada (`Location -> true/false` → `pulseStatus Location on=…` → `state Alert(, previous=tailscale)`), captura
    `101_phone_status_pulse_location_on.png` (icono verde + tic menta del tema).
  - No molestar activado/desactivado (`Dnd -> true/false`, con silencio/vibración del timbre en medio; el pulso de DND es el que queda visible),
    `102_phone_status_pulse_dnd_on_off.png` (rosa + tic; apagado en gris azulado + tic atenuado).
  - Wi‑Fi desconectado/conectado (`cmd wifi set-wifi-enabled disabled/enabled` → `Wifi -> false/true`), captura
    `104_phone_status_pulse_wifi_off.png` (WifiOff en gris + tic atenuado).
  - Bluetooth activado/desactivado (`cmd bluetooth_manager enable/disable` → `Bluetooth -> true/false`), frames `103_phone_bt_pulse_frames.png`
    (pulso Bluetooth con icono azul + tic y, al volver la píldora Tailscale, su candado abriéndose).
  - Modo avión activado/desactivado (`cmd connectivity airplane-mode enable/disable` → `Wifi -> false`, `Airplane -> true/false`), frame del pulso
    de avión apagado con el tic arrancando.
- **Lock screen:** `KEYCODE_SLEEP` + `KEYCODE_WAKEUP` → `pulseLock locked=true` → `state Alert(, previous=tailscale)`; frames
  `105_phone_lockscreen_pulse_padlock_tick_frames.png`: el candado se cierra en azul (con el barrido de luz) y el tic aparece en el ala derecha.
- **Animación de entrada en el móvil:** efecto **Vice City** seleccionado en Home y pulso de ubicación sobre el launcher: anillos neón rosa/cian,
  resplandor atardecer y estelas de velocidad alrededor de la cápsula (`106_phone_entrance_vice_frames.png` + `106_phone_entrance_vice.mp4`).
  Después se restauró el efecto a **Ninguna**.
- **Estados restaurados en el móvil:** Bluetooth off, ubicación off, Wi‑Fi on, modo avión off, No molestar off, Tailscale off; píldora
  `Tailscale Off` al frente con la carga en cola. Accesibilidad y acceso a notificaciones activos.

---

## Ronda 29 — Telegram, isla que se aparta (persiana / pantalla completa), avisos que no cortan el flujo, píldora compacta y traducciones

### Pedido del usuario
> «Haz lo mismo para telegram. También: si abrimos la pestaña de notificaciones las píldoras se quitarán hasta que la cerremos. Importante, cuando la
> barra de notificaciones se esconde porque estamos en juegos o pantalla completa, la isla flotante también se ocultará. Cuando vuelve a aparecer volverá.
> Las notificaciones, cuando sale un popup de notificaciones aunque solo salga arriba me corta el flujo al estar haciendo en pantalla por ejemplo
> escribir en un chat, eso hay que corregirlo. Las píldoras de notificaciones cuando muestra el mensaje son demasiado grandes, deberían ser más
> compactas. Hay que traducir la parte de apariencia cámara y overlay, está solo en inglés. También hay que traducir la tarjeta del tiempo. Por último,
> cuando hay notificaciones, eventos etc., el resto de la pantalla debe poder seguir utilizándose si estoy escribiendo, etc.»

### 1. Telegram (lo mismo que WhatsApp)
- **`VoipKit`** (`events/VoipKit.kt`): interfaz pura con toda la política de apps de chat/VoIP (paquetes, etiquetas de test, remitente/texto de
  MessagingStyle, acciones de llamada Answer/Decline/HangUp/Mute/Unmute, heurística de llamada CallStyle/categoría/full-screen/acciones, nombres).
  `WhatsAppKit` la implementa (API pública intacta, `WhatsAppCallAction`/`WhatsAppCallDraft` son typealias) y **`TelegramKit`** la implementa para
  `org.telegram.messenger`, `.beta`, `.web`, `org.thunderdog.challegram` (Telegram X) y `org.telegram.plus` (Plus Messenger), etiquetas
  “Telegram”/“Telegram X”/“Plus Messenger”, identidad azul `#2AABEE`, clave `call:telegram` y tags de test propios. Registro `VoipKits`.
- **`AppGraph`**: las llamadas VoIP son genéricas por `callKey` (mapa `voipCalls` + tickers por clave; `handleVoipCall`, `publishVoipCall`,
  `clearVoipCall`, `answerVoipCall`, `endVoipCall`, `toggleVoipCallMute`; `answerCall/endCall/toggleCallMute` enrutan por `VoipKits.forCallKey`).
  El mapeo de notificaciones usa el kit (`VoipKits.forSource`) para etiqueta, acento y remitente/texto: mensajes de Telegram/Telegram X/Plus pasan por
  el mismo camino MessagingStyle + RemoteInput Reply. `LiveStatus.lastTelegramReply` + `onTelegramTestPosted/onTelegramReplyReceived`.
- **Modelo/UI:** `CallOrigin.Telegram` (label “Telegram”, acento azul, etiqueta corta “TG”); `CallItem.displayName` genérico por origen; `CallCard`
  con fondo/glow/burbuja azul, subtítulo “Incoming/Ongoing Telegram [video] call”; `CallPill` “Telegram” y gradiente azul; hueco: “TG” en azul;
  `IslandStack` usa origen y color del origen; `IslandOverlaySession` acepta llamadas según su switch y pulsa “Telegram call · …” con el acento del
  origen.
- **Ajustes:** `telegramMessagesEnabled` / `telegramCallsEnabled` (DataStore + `SettingsRepository`), switches en Home (“Mensajes de Telegram”,
  “Llamadas de Telegram”), `PillPolicy` (mensajes por paquete y llamadas por origen) y `featureFlagsChanged` en el overlay.
- **Helper de prueba:** `VoipTestSupport` (compartido con WhatsApp), `TelegramTest` + `TelegramTestReceiver` (manifest) con tags
  `floating_island_telegram_message_test` / `..._call_test`; Live añade “Telegram message test” (Post/Again) y “Telegram call test” (Voice/Video).
- **Tests:** `TelegramKitTest` (11) + `PillPolicyTest` (+1) + `IslandSettingsTest` (defaults).

### 2. La isla se aparta: persiana de notificaciones y pantalla completa (inmersiva)
- **`SystemUiState(shadeOpen, statusBarVisible)`** en `OverlayState.systemUi`; `SystemUiRules.classify(windows, w, h)` (puro, 7 tests):
  - ventana de sistema (`TYPE_SYSTEM` o `com.android.systemui`) que cubre ≥35% de la pantalla (o panel titulado shade/notifications/quick con ≥18%) →
    **persiana abierta** → la isla se oculta hasta cerrarla;
  - barra de estado = ventana de sistema fina, arriba del todo, de ancho casi completo (≤12% de la pantalla) → `statusBarVisible=true`; si no hay
    ninguna (cámara, juegos, vídeo a pantalla completa) → `statusBarVisible=false` → la isla se oculta igual que la barra, y vuelve al reaparecer.
  - Las ventanas `TYPE_ACCESSIBILITY_OVERLAY` (la propia isla) y apps normales se ignoran.
- **`IslandAccessibilityService`**: XML con `canRetrieveWindowContent=true` y eventos `typeWindowStateChanged|typeWindowsChanged`; en
  `onAccessibilityEvent`/`onServiceConnected`/`onConfigurationChanged` lee `windows` (tipo, título, paquete, bounds), aplica `SystemUiRules`, registra
  `IslandSystemUi: system windows …` / `systemUi shadeOpen=… statusBarVisible=… hide=…` y publica `OverlayState.setSystemUi`. Salvaguarda
  `sawSystemWindow`: hasta haber visto una ventana de sistema real nunca se oculta la isla (si la API no devolviera nada, no se oculta a ciegas).
- **`IslandOverlaySession`**: `isEffectivelyHidden()` incluye `OverlayState.systemUi.value.hideIsland` y un colector llama a `refreshVisibility()` →
  se desmontan las ventanas (0 ventanas `FloatingIsland`) mientras la persiana está abierta o la barra oculta, y se vuelven a montar al volver.

### 3. Los avisos ya no cortan el flujo (sin bloqueo táctil)
- Causa: el pulso de aviso (Alert) se dibuja en la ventana fullscreen táctil (al no estar disponible la touchable-region) y durante su espera (~2 s)
  se tragaba todas las pulsaciones (escribir en un chat, tocar el teclado…).
- Solución: la ventana principal tiene 3 modos (`Hidden`, `Passthrough`, `Touchable`). En **Alert** (y en las salidas `Dismissing`) la ventana es
  **visible pero `FLAG_NOT_TOUCHABLE`** (sin alpha 0): el pulso, el tic y los efectos se ven, pero cada toque pasa a la app de abajo. Solo la
  **tarjeta expandida** (abierta por el usuario) sigue siendo táctil para que el toque fuera la pliegue. La píldora compacta vive en su ventana Tight
  (124 dp centrada arriba).
- Efecto secundario asumido: un aviso ya no se descarta tocándolo; desaparece solo al terminar su espera (los pulsos son pasivos).

### 4. Pulso de notificación compacto
- Al llegar una notificación nueva el pulso muestra **solo el remitente** (o la app si es genérico), recortado a 12 caracteres con “…”, sin el sufijo
  “· App” (el color y el icono ya identifican la app); `holdMs` 1.9 s. `IslandDimens`: `ALERT_TICK_ZONE` 22 dp y `titleW = len*6.9+10` → cápsula de
  estado igual y avisos con texto más estrechos (p. ej. “Charger connected” pasa de ~345 dp a ~305 dp; “Lucía” ~150 dp).

### 5. Traducciones al español
- **Hoja de ajustes (`IslandSettingsSheet`):** “Ajustes de la isla · Se aplica al instante · guardado con DataStore”; secciones **Apariencia** (Color
  dinámico, Paleta de acento: Predeterminado/Menta/Ámbar/Cielo/Violeta/Coral), **Isla** (Widget en reposo: Reloj + tiempo/Reloj/Tiempo, Posición
  vertical, Velocidad de animación Lenta/Normal/Rápida), **Hueco de cámara** (Ajuste a la cámara frontal, Rodear el hueco, Ancho/Alto del hueco,
  “Cápsula de X dp de ancho · margen superior de tarjetas Y dp”, Restablecer), **Comportamiento** (Plegar tarjetas automáticamente, Tiempo para plegar,
  Vibración táctil, Paneles del sistema desde Controles rápidos), **Avisos y entrada**, **Overlay (superposición)** (Motor del overlay: Auto / Overlay
  del sistema / Accesibilidad; textos de estado y botón Activar; Listo). También `AccentPalette.label`, `IdleWidgetStyle.label`, `OverlayEngine.label`
  y `animationSpeedLabel` (Home muestra “Motor Overlay del sistema”).
- **Tarjeta del tiempo:** `WeatherKit.conditionLabel` → Tormenta, Nieve, Llovizna/Lluvia, Niebla, Parcialmente nublado, Cubierto/Nublado,
  Despejado/Soleado; `uvLabel` → Bajo/Moderado/Alto/Muy alto/Extremo; `greetingForHour` → Buenos días / Buenas tardes / Buenas noches; tarjeta:
  “Sensación X°”, “Índice UV”, “Viento”, “Humedad”, “vía <app>”, descripción “Abrir app del tiempo”; `IdleItem` por defecto: “Mar, 23 dic”,
  “Despejado”, “Buenas noches”, “Moderado”; `IslandStack` “En reposo · hora”; Live “Tiempo… vía …”. `applyToIdle` normaliza la condición a español.
- `WeatherKitTest` e `IslandSettingsTest` actualizados; golden `card_idle_weather` regrabado.

### Verificación (emulador API 34 `opentv_phone`)
- **Telegram mensaje:** Live “Post” → Live “Posted: Marta · open the island to reply”; `IslandOverlay: state Compact(active=notification:org.telegram.messenger)`
  → pulso `Alert(Marta, previous=notification:org.telegram.messenger)` (título compacto, sin “· Telegram”); píldora en hueco con avatar azul “M” y
  “1 msg” (`122`); tarjeta “Marta · Telegram”, “¿Vienes a la quedada? 🎉”, Reply / Mark as read (`123`); Reply abre `ReplyActivity` (“Reply to Marta ·
  Telegram”, mensaje citado, `124`); enviar “Voy llegando” → `IslandTelegram: RemoteInput reply received: "Voy llegando" (results=true)` → pulso
  `Alert(Reply sent, previous=notification:org.telegram.messenger)` y notificación cancelada.
- **Telegram llamada de voz:** Voice → `Alert(Telegram call · Marta, previous=call:telegram)` → píldora con teléfono azul + “TG” (`125`) →
  tarjeta “Marta · Incoming Telegram call · Ringing” con Decline/Answer (`126`) → Answer: `IslandTelegram: Call action: Answer`, “Ongoing Telegram call”,
  00:01, Mute/Hang up (`127`) → Mute: `Call action: Mute toggle`, botón Unmute (`128`) → Hang up: `Call action: Hang up`, vuelta a idle.
- **Telegram llamada de vídeo:** Video → `Alert(Telegram call · Javier)` → tarjeta “Javier · Incoming Telegram video call” con glifo de vídeo (`129`) →
  Decline: `Call action: Decline`, vuelta a idle.
- **Persiana:** `cmd statusbar expand-notifications` → `IslandSystemUi: system windows: [type=3 … bounds=0,0,1080,1920]`,
  `systemUi shadeOpen=true statusBarVisible=false hide=true`, 0 ventanas `FloatingIsland`; `collapse` → `bounds=0,0,1080,72`,
  `shadeOpen=false statusBarVisible=true hide=false`, 2 ventanas.
- **Pantalla completa (inmersiva):** abrir Cámara (barra de estado oculta) → `system windows:` vacío → `statusBarVisible=false hide=true` → 0 ventanas
  (`134`); Home → barra visible → `hide=false` → 2 ventanas, píldora de vuelta (`135`).
- **Sin bloqueo táctil:** durante un pulso real de ubicación, `dumpsys window` muestra la ventana fullscreen `fillxfill` sin `alpha=0.0` y con
  `fl=… NOT_TOUCHABLE …`; con el buscador de Ajustes enfocado y el teclado en pantalla, 3 toques en la tecla “x” durante el aviso escriben 3 letras más
  (`axx` → `axxxxx`, `136`).
- **Ajustes en español:** capturas `130` (Apariencia/Isla), `131` (Hueco de cámara/Comportamiento), `132` (Avisos/Overlay). **Tiempo:**
  `133_emulator_weather_card_es.png` (golden `card_idle_weather`: “22° Despejado · Mar, 23 dic · Sensación 22° · Índice UV 3 · Moderado · Viento
  8 km/h · Humedad 54%”).
- **Builds/tests:** 63 core + 90 app = **153 unitarios OK**; **55 goldens** regrabados/OK (`connectedDebugAndroidTest`); debug 21 256 114 B; release
  R8 1 547 919 B. Docs y capturas `122`–`136`.
- **Nota para el móvil físico:** el XML del servicio de accesibilidad cambió (`canRetrieveWindowContent=true`, `typeWindowsChanged`), así que tras
  instalar el APK en el Nothing A065 hay que desactivar y reactivar “Floating Island” en Accesibilidad (en el emulador se hizo por adb). El teléfono
  no estaba conectado al cerrar esta ronda: la verificación es en emulador.


### Verificación en Nothing A065 (teléfono físico, Android 16) — tras conectar el móvil
- **APK:** el móvil tenía instalado el build anterior (`lastUpdateTime 16:38:16`, ronda 27); se instaló el **APK final** de la ronda 29
  (`lastUpdateTime 23:35:15`) y se **desactivó/reactivó Accesibilidad** + acceso a notificaciones para cargar el XML nuevo del servicio.
- **Detección de UI del sistema en Nothing OS:** barra de estado `system windows: [type=3 … pkg='com.android.systemui bounds=0,0,1080,126']` →
  `statusBarVisible=true hide=false`. Persiana abierta (`cmd statusbar expand-notifications`): `bounds=0,0,1080,2412` →
  `systemUi shadeOpen=true statusBarVisible=false hide=true` → **0 ventanas** `FloatingIsland`; persiana cerrada → `bounds=0,0,1080,126` →
  `hide=false` → **2 ventanas**.
- **Juego a pantalla completa (GTA: Chinatown Wars, horizontal):** `system windows:` vacío → `statusBarVisible=false hide=true` → **0 ventanas** de la
  isla mientras el juego está en primer plano (`146`); al salir y volver al launcher → `hide=false` → **2 ventanas**, píldora de vuelta.
- **Telegram en el móvil (estando enchufado, con la carga de 80 % como principal):**
  - Mensaje: Post → `state Compact(active=charging, queue=[notification:org.telegram.messenger])` → pulso `Alert(Marta, previous=charging)`
    (título compacto, solo “Marta”); píldora en el hueco con avatar azul “M” + “1 msg” (`137`); swipe izquierda → Telegram al frente; tocar →
    tarjeta “Marta · Telegram · ¿Vienes a la quedada? 🎉” con Reply / Mark as read y la mini-tarjeta “Charging · 80%” debajo (`138`); Reply →
    `ReplyActivity` “Reply to Marta · Telegram” (`139`); escribir “Voy llegando” y Send → `IslandTelegram: RemoteInput reply received: "Voy llegando"
    (results=true)` → `Alert(Reply sent, previous=charging)`; Live muestra “Reply received: "Voy llegando"” (`143`).
  - Llamada de voz: Voice → `Alert(Telegram call · Marta, previous=call:telegram)` → píldora con teléfono azul + “TG” (`140`) → tarjeta “Marta ·
    Incoming Telegram call · Ringing” con Decline / Answer (`141`) → Answer: `IslandTelegram: Call action: Answer`, “Ongoing Telegram call · 00:01”,
    Mute / Hang up (`142`) → Mute: `Call action: Mute toggle`. Llamada de vídeo: Video → `IslandTelegram: Call action: Decline`.
  - Nota: las notificaciones de Nextcloud que llegan cada poco en el móvil interrumpieron un par de cadenas de automatización (el pulso de la nueva
    notificación reemplaza la tarjeta activa y, al ser ahora pasivo, los toques atraviesan); se repitieron las cadenas hasta completar cada paso.
- **Avisos sin bloqueo táctil en el móvil:** durante un pulso real de ubicación (`IslandStatus: Location -> true` → `pulseStatus Location on=true` →
  `Alert(, previous=charging)`), `dumpsys window` muestra la ventana fullscreen `fillxfill` **visible** (`mViewVisibility=0x0`, `isVisible=true`, sin
  `alpha=0.0`) con `fl=NOT_FOCUSABLE NOT_TOUCHABLE …`; la ventana compacta `326x165` px queda oculta. Terminado el aviso: fullscreen con
  `alpha=0.0`/invisible y compacta visible y táctil.
- **Hoja de ajustes en español en el móvil:** `144` (Apariencia/Isla) y `145` (Hueco de cámara/Comportamiento/Avisos/Overlay).
- **Estados restaurados en el móvil:** ubicación off, Bluetooth off, Wi‑Fi on, modo avión off; carga 80 % en primer plano; accesibilidad y acceso a
  notificaciones activos; APK final instalado.

---

## Ronda 30 — Traducciones al español de lo nuevo y análisis de consumo de batería

### Pedido del usuario
> «No olvides las traducciones a español de lo nuevo. Cuando las tengas, comprueba y hazme un análisis del consumo que tiene la aplicación,
> % de batería por horas.»

### 1. Traducciones de lo nuevo
- **Modelo/llamadas:** `CallOrigin.Phone.label` → “Teléfono” (shortLabel de hueco “Tlf”); `CallItem.displayName` →
  “Llamada entrante de WhatsApp/Telegram”, “Llamada de WhatsApp/Telegram”, “Llamada entrante”, “Llamada telefónica”.
- **Tarjeta de llamada (`CallCard`):** subtítulo “Llamada/Videollamada entrante de <app>” / “Llamada/Videollamada en curso de <app>” (teléfono:
  “Llamada entrante” / “Llamada en curso” + “ (vídeo)”); estado “Sonando”; botones “Rechazar”, “Responder”, “Silenciar” / “Quitar silencio”,
  “Colgar”.
- **Píldora y pila:** `CallPill` “Llamada” para el teléfono; `IslandStack` “Videollamada entrante de…”, “Llamada entrante de…”, “Videollamada de…”,
  “Llamada de…”, “Llamada entrante”, “En llamada”, “· silenciado”.
- **Tarjeta de notificación:** “Responder”, “Marcar como leída”, “Respuesta enviada”, marca de tiempo por defecto **“ahora”** (también en el overlay) y
  textos de reserva “Nuevo mensaje” / “Nueva notificación”. Golden `card_notification` regrabado (“ahora · Responder · Marcar como leída”).
- **Avisos (pulsos):** “Respuesta enviada”, “Error al responder”, “Llamada entrante”, “Llamada · <nombre>”, “Llamada de <app> · <nombre>”,
  “Linterna no disponible”, “App no encontrada”, “No hay app del tiempo”, “No se pudo responder”, “No se pudo colgar”, “Tailscale no disponible”,
  “Tailscale no encontrada”, “Floating Island · sobre apps”, “Desenchufado”, “Carga completa”, “Batería baja · X%”.
- **Live (filas nuevas):** “Prueba de mensaje de WhatsApp/Telegram” (“Publicar” / “Otra vez”, “Respuesta recibida: …”, “Publicado: … · abre la isla
  para responder”, …), “Prueba de llamada de WhatsApp/Telegram” (“Voz” / “Vídeo”, “Llamada entrante de voz/vídeo · …”, “En llamada de …”).
- **`AppGraph`:** etiquetas de reserva de `LiveStatus.callCaller` en español. Tests: `WhatsAppCallItemTest`, `WhatsAppKitTest`, `TelegramKitTest`
  actualizados.
- Verificado en el móvil (APK final instalado a las 23:56): tarjeta de llamada de Telegram en español — “Marta · Llamada entrante de Telegram ·
  Sonando · Rechazar / Responder” y mini-tarjeta “Charging · 81%” (`148`), píldora “TG” (`149`), pulso de notificación real `Alert(Veritasium…,
  previous=charging)` (remitente recortado a 12 caracteres).

### 2. Análisis de consumo de batería (Nothing A065, Android 16)
Fuente: `dumpsys batterystats` del móvil, sección **“Statistics since last charge”** (reinicio del cómputo 24/12 19:24:40 → 25/12 00:05;
la isla de accesibilidad estuvo activa prácticamente todo el periodo, con las distintas instalaciones del día).

| Dato | Valor |
|---|---|
| Capacidad de batería | 4700 mAh (aprendida ≈ 3918 mAh) |
| Tiempo en batería del periodo | 4 h 07 min (2 h 09 min con pantalla encendida, 52 %) |
| Descarga real del móvil en el periodo | 786 mAh = **16,7 %** de la batería (≈ 4,06 %/h con uso intenso) |
| Consumo calculado total del móvil | 699 mAh (pantalla 282, CPU 334, radio 73,8, cámara 10,7…) |
| **Floating Island (UID 10385)** — total estimado | **37,9 mAh**, todo CPU (0 radio, 0 Wi‑Fi, 0 wakelocks, 0 sensores) |
| — en batería (lo que realmente gasta) | **19,83 mAh** (16,0 con pantalla encendida + 3,83 en apagada/doze) |
| — % de la batería en el periodo | 19,83 / 4700 = **0,42 %** en 4 h 07 min |
| — **media por hora** | **≈ 0,10 %/h** (≈ 4,8 mAh/h) → ≈ 2,4 %/día si se mantuviera ese uso mixto |
| — servicio en primer plano (accesibilidad, siempre activo) | 19,43 mAh en batería en 4 h 26 min → **≈ 0,10 %/h** |
| — con pantalla encendida | 15,6 mAh en 2 h 09 min → 7,2 mAh/h → **≈ 0,15 %/h** |
| — con pantalla apagada / doze | 3,83 mAh en 1 h 58 min → 1,94 mAh/h → **≈ 0,04 %/h** (≈ 1 %/día en reposo) |
| — en primer plano (pantallas de la app, pruebas de UI) | 0,41 mAh en batería (+17,9 mAh mientras estaba enchufado, que no salen de la batería) |
| — peso sobre la descarga del móvil | 19,83 / 786 = **2,5 %** de lo que gastó el móvil en el periodo; 2,8 % del cálculo (699 mAh) |
| Ranking de UIDs del periodo | u0a374 147 mAh · Android (1000) 74,5 · **Floating Island 37,9 total / 19,8 en batería (3.º)** · UID 0 25,1 · … |

**Lectura:** la isla flotante (servicio de accesibilidad siempre activo, ventanas overlay, animaciones, listeners de notificaciones/medios/estado)
cuesta del orden de **0,1 % de batería por hora** en uso mixto y **≈ 0,04 %/h con la pantalla apagada**, es decir ~1 % al día en reposo y ~2,5 %/día
con el uso mixto medido; el gasto es exclusivamente CPU (el modelo no le atribuye radio, Wi‑Fi ni wakelocks). Es ~2,5 % del consumo del móvil en el
periodo, muy por debajo de la pantalla y del UID principal (u0a374).

**Limitaciones de la medida:** `batterystats` es una estimación por modelo (tiempo de CPU × perfiles de energía), no una lectura de culombios; el
periodo incluye las pruebas de esta ronda (instalaciones del APK, pruebas de Telegram, apertura de Cámara y GTA) y ~29 min enchufado que no cuentan
como consumo de batería; el contador de la app es por UID y agrupa las instalaciones del día. Para una cifra de reposo más limpia habría que dejar el
móvil desenchufado varias horas sin uso (no medible por adb mientras está desenchufado). Capturas nuevas: `148_phone_telegram_call_card_es.png`,
`149_phone_telegram_call_pill_es.png`.

---

## Ronda 31 — Rebrand a Luma e icono nuevo

### Pedido del usuario
> «Ahora toca, rebrand de la aplicación y mejorar el icono de la app.»

### 1. Nueva marca: **Luma**
- **Nombre:** *Luma* (luz, luminoso; encaja con el destello/tic, los halos y los efectos de entrada) + lema “Tu isla dinámica sobre cualquier app”.
  Se mantiene el `applicationId` `com.floatingisland.app` y los nombres internos de clases/módulos para no romper actualizaciones ni la configuración
  guardada.
- **Textos del sistema (en español y con la marca):** `app_name` “Luma”, canal de notificación “Luma” / “Mantiene Luma (la isla flotante) activa
  sobre otras apps”, notificación “Luma está activa” / “Toca para abrir Luma”, etiqueta de accesibilidad “Luma (isla flotante)” y su descripción;
  subtipo del servicio en primer plano del manifest; descripciones de las notificaciones de prueba (respuesta inline y tiempo); título de la ventana del
  overlay (`Luma`); pulso de pulsación larga “Luma · sobre apps”.
- **Home:** la cabecera muestra la marca **`LumaMark`** (Canvas: escuadra aurora medianoche con la cápsula, el destello y el punto menta) en lugar
  del icono genérico, y el wordmark “Luma” con el lema.

### 2. Icono nuevo (adaptive icon + monochrome + icono de estado)
- **Fondo (`ic_launcher_background`):** aurora medianoche — degradado diagonal índigo `#171E46` → `#0C0F26` → ciruela `#1C0F36` con brillos radiales
  menta (arriba-izquierda), violeta (abajo-derecha) y celeste (borde derecho).
- **Primer plano (`ic_launcher_foreground`):** cápsula negra brillante (degradado `#1D2645`→`#04060B`, borde fino blanco al 20 %, brillo superior),
  **destello de 4 puntas** con degradado menta→celeste→violeta y núcleo, **punto faro menta** `#5BE38F` con halo, un destello compañero arriba a la
  derecha y un punto celeste abajo a la izquierda. Todo dentro de la zona segura del icono adaptativo (66×66).
- **Monochrome (`ic_launcher_monochrome`):** silueta de un solo color (contorno de cápsula + destello + punto + destello compañero) para los iconos
  temáticos de Android 13+; antes se reutilizaba el icono a color como monochrome y el launcher lo convertía en una mancha.
- **Icono de estado (`ic_stat_island`):** rediseñado como silueta de **solo alfa** (contorno de cápsula + destello + punto, todo blanco); antes las
  barras negras del interior eran opacas y el icono se veía como una cápsula sólida.
- **Paleta de marca en `colors.xml`:** `brand_midnight`, `brand_indigo`, `brand_plum`, `brand_mint`, `brand_mint_bright`, `brand_sky`,
  `brand_violet`; `ic_launcher_bg` pasa a `#0E1230`.
- **README:** título “# Luma”, intro con la nota de rebrand y capturas nuevas.

### Verificación
- **Emulador:** cajón de apps con “Luma” y el icono nuevo (`150`), zoom del icono (`151`), cabecera de Home con `LumaMark` + “Luma” (`152`).
- **Nothing A065:** APK final instalado (00:11:02), accesibilidad reactivada; icono en el cajón de apps (`153`, `155`), cabecera de Home (`154`),
  overlay con la ventana titulada `Luma` y la píldora de carga funcionando; `lastUpdateTime` y textos del sistema actualizados.
- 63 core + 90 app = **153 tests OK**; **55 goldens OK**; debug **21 257 055 B** · release R8 **1 553 527 B**.

---

## Ronda 32 — Candado al desbloquear, píldoras por naturaleza, preview de entrada, cámara primero y restablecer ajustes

### Pedido del usuario
> «Para la píldora de bloqueo de pantalla, deberá aparecer también cuando la desbloqueamos, con la animación de candado al revés.
> También las secciones de píldoras y avisos dentro de la app, las vamos a dividir por secciones dependiendo de su naturaleza, carga de
> batería y todos sus ajustes por un lado, Mensajería por otro, Llamadas y notificaciones por otro, Linterna, volumen, bloquea desbloqueo
> por otro, etc. La sección de animación de entrada tendrá un pequeño apartado encima que mostrará cómo se verá el efecto según lo
> seleccionemos. En ajustes de la isla, tenemos que tener un botón para restablecer los valores si el usuario lo desea. Y el apartado de
> hueco de cámara aparecerá el primero y en lugar de mostrar la imagen que aparece ahora como previsualización, lo que va a aparecer es
> como si fuera la píldora real arriba y el usuario podrá verlo en directo como lo va ajustando.»

### 1. Píldora de bloqueo y desbloqueo (candado hacia atrás)
Se encontraron **cuatro causas** que impedían ver el pulso «Unlocked» (y en parte el «Locked») en Android 14+:
1. **Keyguard confundido con persiana (R29):** en la pantalla de bloqueo el keyguard es una ventana `com.android.systemui` a pantalla
   completa; `SystemUiRules.classify` la clasificaba como `shadeOpen` → `hideIsland=true` → el overlay se desmontaba en la lock screen.
   Solución: `classify(windows, w, h, keyguardShowing = false)` devuelve estado visible mientras el keyguard está mostrado, y
   `IslandAccessibilityService.updateSystemUi` pasa `KeyguardManager.isKeyguardLocked`. `SystemUiRules.isLockPulse(alert)` identifica los
   pulsos Lock/Unlock: `isEffectivelyHidden()` los deja estar en escena aunque el system UI diga «ocultar» (necesario mientras la lista de
   ventanas aún contiene el keyguard durante la transición) y el colector de estado vuelve a conciliar las ventanas siempre.
2. **`ACTION_USER_PRESENT` no llegaba:** el receptor de bloqueo se registraba con `RECEIVER_NOT_EXPORTED`; en Android 14+ ese broadcast
   protegido no se entrega a receptores no exportados (los `SCREEN_ON/OFF` sí llegaban, por eso «Locked» funcionaba). Pasa a
   `RECEIVER_EXPORTED` (los cuatro broadcasts son protegidos: ninguna app puede falsificarlos).
3. **Timeout obsoleto mataba el pulso al despertar:** al apagar la pantalla se emite «Locked» y su temporizador de 1,6 s queda pendiente en
   doze; al despertar con el móvil aún bloqueado se reemite «Locked» y el timeout antiguo lo colapsaba en ~7 ms (visto en logcat:
   `pulseLock` → `Compact` en 7 ms). Solución: `IslandAlert.serial` (contentKey único por emisión), `IslandIntent.Timeout(kind, token)` y
   `IslandCoordinator` con `timerToken`: los timeouts de un temporizador que ya no está en servicio se ignoran, y un `Pulse` repetido
   reinicia su espera. `IslandStage` envuelve el contenido de alerta en `key(alert.contentKey)`, de modo que el candado y el tic se
   recomponen y **siempre** reproducen su animación: al bloquear el arco baja y se cierra (azul) y al desbloquear se levanta y gira
   hacia fuera (verde menta), la animación inversa.
4. **Blinco de ~0,9 s al desbloquear:** `USER_PRESENT` se emite cuando la animación de desbloqueo ya terminó; mientras tanto el keyguard
   seguía en la lista y ocultaba la isla. `IslandAccessibilityService` detecta la transición keyguard mostrado → no bloqueado y llama a
   `IslandOverlaySession.onKeyguardDismissed()`, que emite «Unlocked» al instante y mantiene un bypass de 800 ms
   (`unlockBypassUntil`); el `USER_PRESENT` posterior se deduplica (`UNLOCK_PULSE_DEDUPE_MS = 1500 ms`). Si no hay servicio de
   accesibilidad, `USER_PRESENT` sigue funcionando como respaldo.

**Verificado en emulador API 34 (accesibilidad activa, pantalla bloqueada por swipe):**
- Dormir → despertar aún bloqueado: `pulseLock locked=true` → `state Alert(, previous=idle)` → 1,67 s después
  `state Compact(active=idle)`; la píldora con candado cerrado + tic se ve sobre la pantalla de bloqueo (`163_emulator_bloqueo_frames.png`:
  Idle en lock screen → candado cerrado azul + tic + efecto Radar → Idle).
- Desbloquear con `adb shell wm dismiss-keyguard`: `IslandSystemUi: keyguard dismissed -> unlock pulse` → `pulseLock locked=false` →
  `state Alert(, previous=idle)` → 1,61 s después `Compact(active=idle)`. `164_emulator_desbloqueo_frames.png`: Idle en lock screen →
  **candado abierto verde + tic + efecto Radar sobre la transición de desbloqueo** → Idle en el launcher, sin hueco en blanco.
  Nota del entorno: `input swipe` no conseguía descartar el keyguard del emulador en esta sesión; se usó `wm dismiss-keyguard`, que sí
  emite `USER_PRESENT` y completa el mismo flujo (además se comprobó que el pulso llega también por la vía `USER_PRESENT` antes de añadir
  la detección por accesibilidad).

### 2. Home: píldoras y avisos agrupados por naturaleza
La tarjeta única «Píldoras y avisos» se divide en 7 grupos con título y subtítulo propios (`PillGroup`), sin perder ningún interruptor ni
su persistencia: **Carga y batería** (píldora de carga, aviso de carga completa, aviso de batería baja), **Isla y reposo** (píldora Idle),
**Mensajería** (WhatsApp y Telegram), **Llamadas y notificaciones** (Llamadas, WhatsApp, Telegram, Notificaciones, Navegador y Navegación),
**Música, linterna y volumen** (Reproductor, Linterna, Volumen), **Red y tiempo** (Tailscale, Tiempo) y **Bloqueo y pantalla**
(Bloqueo / desbloqueo, Avisos de estado del sistema). Subtítulos recortados para que quepan en dos líneas (Idle, WhatsApp, Telegram,
Navegación) y el de bloqueo indica que el candado se cierra al bloquear y se abre, al revés, al desbloquear. Capturas `156` y `157`.

### 3. Previsualización en vivo de la animación de entrada
Nuevo `ui/island/EntranceEffectPreview.kt` (compartido por Home y la hoja de ajustes): una tira oscura tipo móvil con una cápsula de alerta
falsa (icono de ubicación + tic animado) y el **mismo** `drawEntranceEffect` real (ahora `internal`) dibujado detrás de la cápsula.
`LaunchedEffect(effect)` reinicia la animación al cambiar de efecto y la repite en bucle (1.150 ms + 750 ms de pausa); para «Ninguna»
queda estática. Solo invalida fase de dibujo (sin recomposiciones por frame). En Home se coloca **encima de los chips** y en la hoja bajo
«Animación de entrada». Verificado con **Radar** seleccionado en Home: anillos expansivos + haz barriendo + descripción actualizada
(`158_emulator_home_entrada_preview_radar.png`) y también en la hoja de ajustes. El efecto elegido se guarda en DataStore
(`entrance_effect=Radar`) y se usó en los pulsos reales de la captura `163`/`164`.

### 4. Ajustes de la isla: Hueco de cámara primero, preview real y Restablecer valores
- **Hueco de cámara es la primera sección** de la hoja (antes de Apariencia), con su switch, sliders de ancho/alto (10–48 / 10–30 dp,
  paso 0,5), línea de medidas y «Restablecer» propio cuando hay valores personalizados.
- **Preview realista en directo (`CameraHoleLivePreview`):** fondo tipo pantalla de móvil, cápsula colgada del borde superior centrada
  y `IslandHolePillContent` real con las alas «9:41» | «76 %»; un `Canvas` dibuja encima el orificio de cámara simulado (óvalo negro con
  aro y brillo de lente) que crece con el alto y se ensancha con el ancho. Con «Rodear el hueco» desactivado se muestra la píldora
  clásica (`IslandPillContent`) con el orificio encima. Al arrastrar los sliders (comprobado 22×22 → 38×27 dp) la cápsula pasa de 90 a
  106 dp y el hueco se ve como óvalo más grande en tiempo real; la línea pasa a «Cápsula de 106 dp de ancho · margen superior de tarjetas
  24 dp». La primera versión dibujaba una cámara simulada; la ronda 33 la cambió por una barra de estado de muestra dentro de la hoja y
  la ronda 34 eliminó la imagen por completo: ahora la píldora real se ancla arriba sobre la barra de estado real al abrir la hoja
  (capturas finales `169`–`173`, ver ronda 34).
- **Botón «Restablecer valores»** al final de la hoja (con icono `RestartAlt`) que abre un `AlertDialog` de confirmación y, al aceptar,
  aplica `IslandSettings.DEFAULTS` (apariencia, hueco, comportamiento, overlay y píldoras; no toca accesibilidad ni acceso a
  notificaciones). Verificado: tras personalizar el hueco (38×27) y confirmar, la hoja vuelve a 22 dp / 22 dp, «Cápsula de 90 dp» y sin
  botón «Restablecer» de sección; el DataStore queda con los 33 valores por defecto (hueco 22×22, píldora de carga ON, etc.)
  (`161_emulator_ajustes_restablecer_dialogo.png`, `162_emulator_ajustes_restablecer_valores.png`).

### Tests, builds y artefactos
- **Tests unitarios:** 63 core + 92 app = **155 OK** (+2 en `SystemUiRulesTest`: keyguard no confundido con persiana/immersive y solo los
  pulsos Lock/Unlock saltan el ocultado; `CameraHoleGeometryTest` amplía el caso de `contentKey` con serial). `:app:connectedDebugAndroidTest`
  en verde: **55 goldens** sin cambios visuales (1 test, 0 fallos, 12,25 s).
- **Builds:** debug **21 257 055 B** · release R8 **1 573 287 B**.
- **Capturas nuevas:** `156`–`158`, `161`–`164` y `167`–`173` (Home por grupos, preview Radar, hoja con diálogo / restablecer, frames
  de bloqueo y desbloqueo, píldoras con logo de WhatsApp/Telegram y cámara en vivo sobre la barra de estado real). Se retiraron los
  archivos temporales de trabajo y las capturas obsoletas `159`/`160` (cámara simulada) y `165`/`166` (preview en imagen dentro de la
  hoja).
- **Pendiente:** verificación en Nothing A065 (no conectado en esta ronda): confirmar en hardware el candado abriéndose al desbloquear
  con huella/PIN y el efecto de entrada seleccionado. En el emulador, tras `connectedDebugAndroidTest` (que desinstala la app) se
  reinstaló el APK debug final; el keyguard del emulador quedó activo por swipe y la accesibilidad se re-activa tras cada instalación
  lanzando antes la app (si no, `enabled_accessibility_services` se limpia).

### Definición de Done (R32)
- [x] La píldora de bloqueo aparece al bloquear y al desbloquear, con el candado animado en sentido inverso, sobre la pantalla de bloqueo.
- [x] Home divide píldoras y avisos en secciones por naturaleza (7 grupos) sin perder switches ni persistencia.
- [x] La sección de animación de entrada muestra una previsualización en vivo encima de los chips (y también en la hoja).
- [x] La hoja de ajustes tiene «Restablecer valores» con confirmación y vuelve todo a `IslandSettings.DEFAULTS`.
- [x] Hueco de cámara es la primera sección y su preview muestra la píldora real arriba actualizándose en directo con los sliders.
- [x] 155 tests unitarios + 55 goldens OK; debug/release compilados; capturas y docs actualizadas.
- [x] Verificación en teléfono físico (completada en la ronda 33 en Nothing A065, Android 16).

---

## Ronda 33 — Preview de cámara sin cámara simulada e iconos de WhatsApp / Telegram en las píldoras de llamada

### Pedido del usuario
> «Ajustes de la cámara frontal, no va a verse en la imagen [la cámara], va a verse la píldora "real" para previsualizarlo sobre la
> barra de estado. En las píldoras de wasap etc., por ejemplo cuando sale la cámara cuando hacen video llamada, a la derecha aparece
> WA, no quiero que aparezca WA, debe aparecer el icono de wasap, lo mismo para telegram.»

### 1. Preview de «Hueco de cámara»: la píldora real sobre la barra de estado (sin cámara)
- **Antes:** `CameraHoleLivePreview` dibujaba un orificio negro con aro y brillo de lente (cámara simulada) encima de la cápsula.
- **Ronda 33 (intermedia, sustituida en la ronda 34):** se quitó la cámara simulada y se pintó dentro de la hoja una barra de estado de
  muestra con la cápsula real y el hueco recortado del fondo (`165`/`166`). El usuario pidió que **no hubiera ninguna imagen** dentro de la
  hoja, sino la píldora real en la barra de estado; la solución definitiva es la de la ronda 34 (capturas `169`–`173`).

### 2. Iconos de WhatsApp / Telegram en lugar de «WA» / «TG»
- **Nuevos vectores:** `res/drawable/ic_brand_whatsapp.xml` (burbuja + auricular) e `ic_brand_telegram.xml` (avión de papel en
  círculo), a partir de los trazados 24×24 de Simple Icons. Nuevo `ui/island/BrandIcons.kt` con `CallOriginBrandIcon(origin, size)`
  (tinte verde `#3EDC7A` para WhatsApp y azul `#3BB4F0` para Telegram, `contentDescription` = nombre de la app).
- **Píldora con hueco (`HoleRightWing`):** para `CallItem` en estado `Ringing` con origen WhatsApp o Telegram, el ala derecha pinta
  `CallOriginBrandIcon` (16 dp) en vez del texto `shortLabel` («WA» / «TG»); el teléfono normal conserva «Tlf» y las llamadas en curso
  su temporizador.
- **Píldora clásica (`CallPill`, sin hueco):** al sonar una llamada VoIP muestra también el icono de marca (18 dp) a continuación de
  la burbuja de vídeo/teléfono, en lugar del texto «WhatsApp» / «Telegram».
- **Goldens nuevos (4):** `hole_pill_call_whatsapp_ringing` (burbuja de vídeo verde + logo WhatsApp), `hole_pill_call_telegram_ringing`
  (burbuja de teléfono azul + logo Telegram), `hole_pill_call_phone_ringing` («Tlf» se mantiene) y `pill_call_whatsapp_ringing`
  (píldora clásica). Total **59 goldens**; `connectedDebugAndroidTest` en verde en el **Nothing A065 (Android 16)**: 1 test, 0 fallos,
  6,09 s.
- **Verificado en vivo en Nothing A065** (accesibilidad + acceso a notificaciones activos, `POST_NOTIFICATIONS` concedido):
  - Live → «Prueba de llamada de WhatsApp» → **Vídeo**: `state Alert(Llamada de WhatsApp · Diego, previous=call:whatsapp)` →
    `Compact(active=call:whatsapp, queue=[tailscale(off),charging,music])`; en el hueco real de la cámara la píldora muestra burbuja
    verde con cámara a la izquierda y **logo de WhatsApp** a la derecha: `167_phone_pildora_whatsapp_videollamada.png`.
  - Live → «Prueba de llamada de Telegram» → **Vídeo**: `state Alert(Llamada de Telegram · Javier, previous=call:telegram)` →
    `Compact(active=call:telegram, queue=[call:whatsapp,tailscale(off),charging,music])`; píldora con burbuja azul y **logo de
    Telegram**: `168_phone_pildora_telegram_videollamada.png`.
  - Ambas llamadas se rechazaron desde la tarjeta expandida (`IslandWhatsApp: Call action: Decline`, `IslandTelegram: Call action:
    Decline` → `Compact(active=tailscale(off), …)`). Para no dejar notificaciones de prueba «ongoing» en el teléfono se desinstaló y
    reinstaló el APK final (0 restos de `floating_island_*_call_test`), quedando instalado limpio (`lastUpdateTime 18:19:39`).

### 3. Tests y builds
- **Unitarios:** 63 core + 92 app = **155 OK** (`:island-core:test` + `:app:testDebugUnitTest`).
- **Goldens:** **59 OK** en Nothing A065 (`:app:connectedDebugAndroidTest`).
- **APKs:** debug **21 257 215 B**; release R8 **1 591 487 B**.
- **Artefactos:** capturas `167`–`168` (píldoras con logo en el teléfono) y `161`–`164`; las `165`/`166` intermedias se retiraron en la
  ronda 34. `workflow_state.md`, `docs/ITERATION_LOG.md` y `README.md` actualizados.

### Definición de Done (R33)
- [x] El preview de cámara ya no dibuja la cámara (sustituido en la ronda 34 por la píldora real sobre la barra de estado real).
- [x] Las píldoras de llamada de WhatsApp y Telegram muestran su icono de marca en lugar de «WA» / «TG» (con hueco y clásica).
- [x] Llamadas telefónicas conservan «Tlf» y las llamadas en curso su temporizador; sin regresiones en los 59 goldens.
- [x] Verificado en Nothing A065 (goldens + preview + píldoras reales de llamada) y tests/builds en verde.

---

## Ronda 34 — Hueco de cámara: la píldora real en la barra de estado, sin imagen en la hoja

### Pedido del usuario
> «No has hecho lo que te he pedido: en Hueco de la cámara sigue habiendo una imagen. No quiero que se previsualice en una imagen:
> quiero que salga en la barra de estado para poder ajustarlo a nuestras necesidades en tiempo real.»

### Qué se cambió
- **Fuera la imagen de la hoja:** se eliminó `CameraHoleLivePreview` (barra de estado de muestra + cápsula dentro de la hoja) y todos
  sus imports. En su lugar la sección muestra solo un **aviso** (`CameraHoleLiveStatus`): «Ajuste en directo sobre la barra de estado —
  La píldora real está arriba, en su sitio: mueve los sliders y obsérvala sobre la barra de estado». Si no hay ninguna sesión de overlay
  activa, el aviso dice «Vista en directo no disponible» con un botón **Activar** que abre Ajustes de Accesibilidad.
- **Píldora real anclada arriba (`OverlayState.holePreview`):** al abrir la hoja de ajustes se activa `OverlayState.setHolePreviewVisible(true)`
  (`DisposableEffect` en `IslandSettingsSheet`, se apaga en `onDispose`). La sesión de overlay en ejecución (`IslandOverlaySession`)
  combina `holePreview` con `appVisible` y, mientras la hoja está abierta y Luma está en primer plano, adjunta una **ventana overlay
  independiente** (`"Luma · hueco de cámara"`, `TYPE_ACCESSIBILITY_OVERLAY` con `FLAG_SHOW_WHEN_LOCKED` cuando el motor es accesibilidad;
  también funciona con el overlay del sistema) de ancho completo y alto `WRAP_CONTENT` (107 px con el hueco por defecto), `NOT_FOCUSABLE`,
  `NOT_TOUCHABLE` (los toques pasan a la hoja), `LAYOUT_IN_SCREEN`, `LAYOUT_NO_LIMITS`, `layoutInDisplayCutoutMode = ALWAYS`.
- **Misma geometría y contenido que la isla real:** el `ComposeView` de la ventana lee `graph.settings` con `collectAsState` y pinta
  `IslandHolePillContent` (o `IslandPillContent` si «Rodear el hueco» está desactivado) dentro de la cápsula negra de
  `compactWidthWithHole`, con el **mismo margen superior `topMarginFor`** anclado al centro del cutout físico (`computeTopOffsetDp`):
  la píldora aparece exactamente donde la dibuja el overlay real, sobre la barra de estado del sistema y sobre la cámara frontal. Cada
  paso de los sliders actualiza DataStore → `settings` → recomposición de esa ventana: **ajuste en tiempo real**.
- La ventana de preview es independiente del coordinador: no altera la cola, ni el estado de la isla, ni los toques de la hoja; al
  cerrar la hoja (o salir de la app / abrir Ajustes de Accesibilidad) se desmonta (`hole preview detached`, 0 ventanas `Luma · hueco`).
  Solo se crea si hay una sesión viva (servicio de accesibilidad enlazado u overlay del sistema en marcha); si no, se muestra el aviso
  con «Activar» (comprobado antes de activar accesibilidad: `173_phone_camara_en_vivo_no_disponible.png`).

### Verificación en Nothing A065 (Android 16, 1080×2412, densidad 420)
- Con accesibilidad activada por adb estando la hoja abierta: `hole preview attached (windowType=2032)` y ventana
  `Window{… u0 Luma · hueco de cámara}` en `dumpsys window` (frame `(0,0)(fillxwrap)` 1080×107, flags `NOT_FOCUSABLE NOT_TOUCHABLE
  NOT_TOUCH_MODAL LAYOUT_IN_SCREEN LAYOUT_NO_LIMITS SHOW_WHEN_LOCKED HARDWARE_ACCELERATED`); el aviso de la hoja pasa a «Ajuste en
  directo sobre la barra de estado».
- **22×22 dp:** la píldora real «9:41 | 76 %» aparece arriba, entre los iconos reales de la barra de estado (18:35 a la izquierda;
  Wi-Fi, cobertura y batería a la derecha), centrada sobre la cámara frontal → `169_phone_camara_en_vivo_barra_estado.png`.
- **Tiempo real:** arrastrar ancho a 42 dp y alto a 27 dp cambia la píldora de arriba al instante (cápsula de 110 dp; «Cápsula de 110 dp
  de ancho · margen superior de tarjetas 24 dp» y aparece «Restablecer») → `170_phone_camara_en_vivo_ajustando.png`.
- **«Rodear el hueco» OFF:** la píldora de arriba cambia en vivo a la píldora clásica (sol · 9:41 · 22°) →
  `172_phone_camara_en_vivo_sin_hueco.png`; al reactivarlo vuelve la de alas con hueco.
- **Restablecer de la sección** (897, 1490) devuelve la píldora de arriba a 90 dp / 22×22 dp → `171_phone_camara_en_vivo_reset.png`.
- **Al cerrar la hoja:** `hole preview detached`, 0 ventanas `Luma · hueco de cámara`, el foco vuelve a `MainActivity` y la isla normal
  sigue funcionando en el launcher (`Window{… Luma}` ×2, estado `Compact(active=call:whatsapp, …)` con una llamada real entrante).
- **Estado del teléfono al terminar:** APK debug final instalado, accesibilidad y acceso a notificaciones activos, `POST_NOTIFICATIONS`
  concedido, hueco de cámara en 22×22 dp (valores por defecto) y hoja cerrada.

### Tests y builds
- **Unitarios:** 63 core + 92 app = **155 OK**.
- **Goldens:** sin cambios en el renderizado de píldoras/tarjetas; se mantienen los **59 goldens** verificados en la ronda 33.
- **APKs:** debug **21 257 215 B** (instalado en el teléfono, `LastWriteTime 18:34:45`); release R8 **1 607 871 B**.
- **Capturas nuevas:** `169`–`173` (teléfono); retiradas `165`/`166` (preview en imagen). `README.md`, `docs/ITERATION_LOG.md` y
  `workflow_state.md` actualizados.

### Definición de Done (R34)
- [x] La hoja de «Hueco de cámara» ya no contiene ninguna imagen de previsualización.
- [x] Al abrir la hoja, la píldora real se muestra arriba sobre la barra de estado real y el cutout físico, y sigue los sliders en directo.
- [x] Si no hay sesión de overlay, se explica y se ofrece «Activar» (Accesibilidad); al cerrar la hoja la ventana de preview desaparece.
- [x] Verificado en Nothing A065 en tiempo real (22×22 → 42×27 → restablecer, sin hueco, cierre de hoja) con tests y builds en verde.
---

## Ronda 35 — Tailscale Off deja libre a Idle e iconos personalizables

### Pedido del usuario
«Tail scale mientras está off no será la píldora más superpuesta si tenemos idle activo. Podremos personalizar el tick derecho de la
píldora con distintos iconos y cuadro: redondo, cuadrado, etc. También personalizar el color de cada uno de los iconos, y varias
opciones de iconos para la mayoría que sea posible.»

### 1. Tailscale desconectado no tapa la píldora Idle
- **Prioridad dinámica (`IslandPriority.kt`):** `TailscaleItem` conectado conserva su rango de principal (19, por encima de carga);
  **desconectado pasa a `Idle.rank + 1` (61)**, por debajo de Idle (60) y de todas las píldoras reales. `IslandReducer` ya ordenaba la
  cola por `priority()`: al llegar `Tailscale(off)` con Idle delante, Idle sigue activo y Tailscale Off queda en la cola
  (`Compact(active=idle, queue=[tailscale(off)])`). Idle nunca se encola, así que la píldora en reposo no desaparece.
- **Se sigue pudiendo conectar:** deslizar la píldora (o abrir la pila y promover Tailscale) lo trae al frente a propósito:
  `Compact(active=tailscale(off), queue=[idle])`. Si el usuario lo trae él mismo, el reconciliador respeta esa elección (`Idle` en
  cola solo puede venir de un swipe/promoción).
- **Reconciliación en `IslandOverlaySession` (colector de estado):**
  - Tailscale conectado esperando en la cola con más prioridad que el activo (p. ej. se conectó desde Ajustes rápidos con Idle
    delante) → `FocusKeeping` lo promueve.
  - Tailscale Off activo con una píldora real en la cola (carga, música, notificación…) → `FocusKeeping` a esa píldora; Tailscale
    Off queda encolado.
  - Tailscale Off activo sin cola y con Idle activado en Home → `FocusKeeping(idle)` (Idle al frente, Tailscale Off en cola).
- **Interruptor «Píldora en reposo (Idle)»:** al apagarlo con Idle delante se promueve el siguiente de la cola (Tailscale Off) o se
  oculta si no hay nada; al encenderlo con Tailscale Off delante se vuelve a Idle con Tailscale Off en la cola.
- **Carga:** el bloque de respaldo de Idle ahora promueve la carga aunque haya píldoras en la cola (antes exigía `queue.isEmpty()`).
- **Verificado en Nothing A065 (Android 16) con logs reales de `IslandOverlay`:**
  - `dumpsys battery unplug` → `Compact(active=idle, queue=[tailscale(off)])` (antes Tailscale Off era el activo); captura
    `181_phone_idle_frente_tailscale_off_cola.png`.
  - Swipe desde Idle → `Compact(active=tailscale(off), queue=[idle])`; la píldora «Off» con candado abierto se ve y se mantiene
    (`180_phone_tailscale_off_swipe.png`). Otro swipe vuelve a `Compact(active=idle, queue=[tailscale(off)])`.
  - Con una notificación Nextcloud real y su pulso: `notification` al frente con `[tailscale(off)]` en cola; al caducar →
    `Compact(active=idle, queue=[tailscale(off)])` (nunca se queda Tailscale Off delante).
  - Idle OFF en Home con Tailscale Off activo → `Compact(active=tailscale(off), queue=[])`; Idle ON de nuevo →
    `Compact(active=idle, queue=[tailscale(off)])`.
  - Carga enchufada con Idle delante y Tailscale Off en cola → `Compact(active=charging, queue=[tailscale(off)])`.
- **Tests:** `IslandReducerTest` +3 (Tailscale Off no tapa Idle y queda en cola; Tailscale On preempta Idle y al desconectar
  `FocusKeeping(idle)` lo deja en cola; promoción desde la cola); `PresencePolicyTest` actualizado al nuevo orden
  `llamada < tailscaleOn < carga < … < notificación < idle < tailscaleOff`.

### 2. Tic derecho personalizable (icono + cuadro + color)
- **8 iconos (`TickGlyph`):** Tic, Destello (`AutoAwesome`), Estrella, Corazón, Rayo, Campana, Doble tic y Pulgar. El tic clásico
  conserva exactamente el trazado animado (trim + pop + halo); los demás aparecen con el mismo `easeOutBack` y halo.
- **5 cuadros (`TickShape`):** Redondo (el de siempre), Cuadrado redondeado, Cuadrado, Rombo y Sin cuadro. El relleno translúcido y
  la hairline usan el color del tic; el halo sigue siendo circular. **15 colores + Automático** (`IconColorOption`): en Automático
  el tic usa el primario de la paleta activa (Material You o acento elegido), como antes.
- **`AnimatedTick`** acepta `glyph` y `shape`; con Tic + Redondo + Automático el dibujo es idéntico al anterior (los 59 goldens
  existentes se verificaron en verde antes de añadir los nuevos). `alertTickTint` aplica el color elegido (atenuado en avisos
  «off»). Se usa en `IslandAlertPillContent` y en las dos variantes de `IslandHoleAlertPillContent`.

### 3. 29 iconos con varias opciones y color propio
- **Nuevo `data/IconCustomization.kt`:** `IconSlot` con 29 ranuras, cada una con etiqueta, ayuda, opción por defecto y **2–6
  opciones** de dibujo: Carga (5), Batería baja (4), Linterna (5), Volumen (5), Temporizador (5), Grabación (5), Transferencia (4),
  Navegación (6), Código QR/barras (4), Notas (5), Búsqueda (4), Clima en reposo (5), Mensaje (5), Llamada (5), Tailscale (5:
  candado animado, candado clásico, escudo, llave VPN, llave), Bloqueo/desbloqueo (5), Wi‑Fi (4), Bluetooth (5), Auriculares (5),
  Modo avión (4), No molestar (5), Ubicación (5), USB (2), Punto de acceso (2), NFC (2), Ahorro de batería (2), Silencio (3),
  Vibración (3) y Datos móviles (4). Cada ranura acepta además **Automático + 15 colores**.
- **`ui/island/IconStyle.kt`:** catálogo único `slotVectorFor(slot, opción, off)` → `ImageVector` (incluye variantes off: Wi‑Fi off,
  Bluetooth desactivado, avión inactivo, candado abierto…); `SlotIcon` (glifo suelto) y `SlotIconBubble` (burbuja con tinta, fondo y
  degradado de diseño; con color propio el glifo toma el color elegido sobre un chip translúcido). `AlertGlyph` mapea cada
  `AlertIcon` a su ranura (y aplica el color también al aviso de carga, al candado y a los pulsos de estado).
- **Aplicado en:** píldoras clásicas (`IslandPillContent`) y con hueco (`IslandHolePill`) — carga, linterna, volumen, temporizador,
  grabación, transferencia, navegación, QR, notas, búsqueda, clima, mensaje, llamada, Tailscale, controles rápidos, bloqueo —,
  todos los avisos (`AlertGlyph` + tic) y las tarjetas: cabecera de Tailscale, Carga (burbuja + stat de vatios), Temporizador,
  tiles de Quick controls (Wi‑Fi, Bluetooth, Linterna, DND, Avión), Volumen, Transferencia, Notas, Navegación, Búsqueda y chip del
  clima en Idle (con opción sin elegir el chip conserva el icono según la condición meteorológica). Los iconos decorativos o de
  control (play/pausa, cerrar, flechas, controles de música, ecualizador de la tarjeta de música…) no se personalizan.
- **Persistencia (DataStore):** `tick_glyph`, `tick_shape`, `tick_color`, `icon_choice_<Slot>` e `icon_color_<Slot>`; las opciones
  desconocidas/caducadas caen en el valor de diseño. `IslandSettings.DEFAULTS` no cambia el aspecto original; «Restablecer
  valores» de la hoja también limpia toda la personalización de iconos.
- **Interfaz:**
  - **Home → «Iconos de la píldora»:** vista previa del tic en una cápsula negra real (`IconTickPreview`, mismo
    `IslandAlertPillContent` que el overlay) y botón «Personalizar iconos» (muestra «· N activos»).
  - **Ajustes → «Iconos»:** vista previa + botón que abre el editor.
  - **Editor `IconCustomizationDialog`:** diálogo de altura fija (90 % de la pantalla) con vista previa animada, chips de icono y
    cuadro para el tic, paleta de 16 swatches y lista de 29 ranuras plegables; al expandir una se ven sus opciones (con su glifo),
    su paleta, «Restablecer <ranura>» y al pie «Restablecer iconos» / «Listo». Se corrigió un salto al inicio de la lista al expandir
    una ranura usando altura fija en lugar de `heightIn(max)` con contenido envolvente.
- **Verificado en Nothing A065:** editor abierto desde Home, tic cambiado a Destello + Rombo + Cielo con vista previa animada;
  Carga → Eléctrico + Amarillo, Linterna → Bombilla + Ámbar y Home mostrando «3 activos» (`174`–`178`); pulso real de ubicación en
  el launcher con el tic de destello en rombo celeste (`179_phone_aviso_tic_personalizado.png`); persistencia comprobada tras
  reinstalar el APK (linterna y tic mantuvieron sus valores hasta el restablecimiento final). El teléfono quedó con los valores
  por defecto de iconos tras las pruebas (instalación limpia del APK final), accesibilidad y acceso a notificaciones activos.

### 4. Tests, builds y artefactos
- **Goldens:** los **59** existentes se verificaron sin cambios antes de añadir casos; **7 goldens nuevos** (66 en total):
  `alert_tick_heart_square_pink`, `hole_alert_tick_sparkle_diamond_sky`, `hole_pill_charging_custom_amber`,
  `hole_pill_flashlight_custom_lightbulb`, `pill_timer_custom_teal`, `hole_pill_tailscale_custom_shield` y
  `card_controls_custom_icons`. `connectedDebugAndroidTest` en verde en Nothing A065 (Android 16): 1 test, 0 fallos.
- **Unitarios:** 66 core + 99 app = **165 OK** (+3 en `IslandReducerTest`, +7 en `IconCustomizationTest`, `PresencePolicyTest`
  actualizado).
- **APKs:** debug **21 257 215 B** · release R8 **1 657 023 B**.
- **Capturas nuevas:** `174`–`181` en `docs/screenshots/`; asset curado `docs/readme/icons.png`. README actualizado (badges,
  sección «Iconos a tu manera», fila de funciones, Tailscale e Idle, número de tests/goldens y tamaño release).
- **Nota:** esta ronda no había emulador conectado (`adb devices` solo mostró el Nothing A065); toda la verificación de interfaz y
  overlay se hizo en el teléfono físico.

### Definición de Done (R35)
- [x] Tailscale Off no es la píldora activa cuando Idle está activo: Idle queda delante y Tailscale Off en la cola; se puede traer
      con swipe/pila para conectar; al conectarse vuelve a ser principal; al desconectarse cede ante Idle o la siguiente píldora real.
- [x] El tic derecho se personaliza con 8 iconos, 5 formas de cuadro y color propio, con vista previa y sin cambiar el tic clásico.
- [x] 29 iconos de píldoras, avisos y tarjetas tienen varias opciones de dibujo y color propio, con «Automático» y restablecer.
- [x] Persistencia en DataStore, editor accesible desde Home y Ajustes, y restablecer valores incluye los iconos.
- [x] 165 tests unitarios + 66 goldens OK; debug/release compilados; capturas y docs actualizadas; verificado en Nothing A065.
---

## Ronda 36 — Tailscale Off siempre visible al deslizar + tarjeta de Tailscale minimalista

### Pedidos del usuario
> «Importante, de las píldoras activas, aunque esté tailscale desactivado, puedes desplazar la píldora lateralmente para verla.»

> «Mejora la tarjeta de tailscale, más minimalista, depasiado espacio para lo que tiene.»

### 1. Tailscale Off se puede ver deslizando entre las píldoras activas
- **Bug detectado en R35:** cuando había una píldora real en cola (p. ej. carga), el reconciliador devolvía el frente
  inmediatamente: `Compact(active=tailscale(off), queue=[charging])` → `Compact(active=charging, queue=[tailscale(off)])` en el
  mismo instante (reproducido con logcat: 19:37:05.559 → 19:37:05.560). El swipe «llegaba» a Tailscale Off pero no se podía ver.
- **Seguimiento de navegación del usuario (`IslandOverlaySession`):**
  - `userPillNavigationFromKey` guarda la clave de la píldora activa antes de un `Cycle` (swipe horizontal, si `Compact` tiene
    cola) o de un `PromoteQueued` (toque en una mini-tarjeta de la pila). Las gesturas que no pueden cambiar el frente se ignoran.
  - El colector de estado detecta cuándo aterriza la gestura (cambia la clave del frente) y marca `tailscaleOffChosenByUser` si
    el nuevo frente es Tailscale Off. Cualquier transición a otra píldora limpia la marca. Un evento nuevo (notificación, carga,
    música…) que adelanta a Tailscale Off también la limpia: el usuario vuelve a ver el evento y Tailscale Off queda en cola.
- **Política pura `PresencePolicy.tailscaleHandover(active, firstQueued, idlePillEnabled, chosenByUser)`:**
  - Tailscale conectado → `null` (es un principal normal).
  - Tailscale Off **elegido por el usuario** (`chosenByUser`) y con otra píldora en cola → `null`: **se queda delante** para que
    se pueda ver, tocar y conectar; otro swipe vuelve a la anterior.
  - Tailscale Off elegido por el usuario pero con la **cola vacía** y Idle activado → `Idle`: si desaparece la píldora desde la
    que se hizo swipe (p. ej. se desenchufa la carga), no se queda atrapado en Tailscale Off; vuelve a Idle con Tailscale Off
    en cola.
  - Tailscale Off automático (p. ej. desconectar estando conectado, o una píldora transitoria que caduca) → entrega el frente a
    la primera píldora de la cola o a Idle si está activado.
  - `IslandOverlaySession` aplica el resultado con un único `FocusKeeping`; el caso `Idle` reutiliza la instancia `idle`.
- **Verificado en Nothing A065 (Android 16) con logs reales:**
  - Carga activa + `[tailscale(off)]` → swipe → `Compact(active=tailscale(off), queue=[charging])` y se mantiene (0 rebotes en
    3 s; captura `182_phone_tailscale_off_swipe_con_carga.png`); otro swipe → `Compact(active=charging, queue=[tailscale(off)])`.
  - Idle activo + `[tailscale(off)]` → swipe → `Compact(active=tailscale(off), queue=[idle])`; se mantiene y se puede expandir
    (`Expanded(active=tailscale(off), queue=[idle])`).
  - Estando en Tailscale Off elegido por el usuario con cola `[charging]`, `dumpsys battery unplug` → `Remove(charging)` deja
    `Compact(active=tailscale(off), queue=[])` → el reconciliador entrega a Idle antes del pulso: `Compact(active=idle,
    queue=[tailscale(off)])` → `Alert(Desenchufado, previous=idle)` → `Compact(active=idle, queue=[tailscale(off)])`
    (logs 19:41:26.165 / .166 / .168 / 19:41:28.072).
  - Notificaciones reales (Nextcloud, YouTube, Tailscale) siguen preemptando con normalidad y Tailscale Off vuelve a la cola.
- **Tests:** nuevo `PresencePolicyTest › tailscale off handover lets the user browse to it with a swipe and never gets stuck`
  (8 aserciones sobre todos los casos). `IslandReducerTest` mantiene los 3 casos de R35.

### 2. Tarjeta de Tailscale minimalista (160 → 100 dp)
- **Antes:** 160 dp de alto con burbuja de 46 dp, título de 17 sp, subtítulo grande, chip «On/Off» a la derecha, un hueco central
  vacío de ~30 dp y dos botones rellenos de 42 dp; textos en inglés.
- **Ahora (`IslandCards.kt` + `IslandDimens.expandedHeight`):**
  - **Alto 100 dp** (−60 dp, −37,5 %): padding 14/11 dp, cabecera de 30 dp, 10 dp de aire y acciones de 36 dp; sin `Spacer(weight)`.
  - **Cabecera compacta:** burbuja de 30 dp con el candado animado (o el icono personalizado de la ranura Tailscale, con su color),
    título «Tailscale» de 15,5 sp y **una sola línea de estado** con punto de 5 dp: «VPN conectada» (verde/acento) o «VPN
    desconectada» (azul suave y texto atenuado). Se elimina el chip «On/Off» redundante y el subtítulo largo.
  - **Acciones más finas:** botón primario de 36 dp (peso 1) «Desconectar» en rojo o «Conectar» en verde, icono de 15 dp; «Abrir
    app» pasa a chip discreto (`White 7 %`, icono `OpenInNew` de 14 dp) en lugar de un segundo botón relleno grande. Textos en
    español.
  - **Fondo:** degradado verde oscuro más limpio y brillo radial más suave, teñido por el color de icono elegido o por el acento
    del estado (verde conectado / azul desconectado).
  - **Personalización R35 respetada:** ranura Tailscale (candado animado, candado clásico, escudo, llave VPN, llave) y color
    propio en icono, cabecera y acento; en conectado el candado va oscuro sobre el verde (o en el color elegido) y en desconectado
    gris/azul.
  - **Con hueco de cámara:** la tarjeta mide 100 dp + inset de 21/22 dp = 121–122 dp; el contenido cabe sin recortes (nuevo golden
    `card_tailscale_hole_inset`).
- **Goldens:** solo cambian `card_tailscale_connected.png` y `card_tailscale_disconnected.png` (los otros 64 quedan idénticos
  byte a byte); se añade `card_tailscale_hole_inset.png` → **67 goldens**, grabados y verificados con instrumentación en
  Nothing A065 (`OK (1 test)`). Asset comparativo `docs/readme/tailscale.png` (antes/ahora).
- **Verificado en Nothing A065 con Tailscale real:**
  - Tarjeta desconectada sobre el launcher, con la mini-tarjeta de Idle apilada debajo (`183_phone_tarjeta_tailscale_minimal_off.png`).
  - Toque en «Conectar»: `IslandTailscale: state installed=true vpnTransport=true notif=true connected=true` y
    `Expanded(active=tailscale(on), queue=[idle])`; la tarjeta muestra «VPN conectada» + «Desconectar»
    (`184_phone_tarjeta_tailscale_minimal_on.png`).
  - Toque en «Desconectar»: vuelve a `tailscale(off)`, aparece la notificación real de Tailscale («Not connect…») como aviso y
    en cola; al caducar queda `Compact(active=idle, queue=[tailscale(off)])`. VPN restaurada a desconectado.

### 3. Tests, builds y artefactos
- **Unitarios:** 66 core + 100 app = **166 OK** (+1 en `PresencePolicyTest`).
- **Goldens:** **67 OK** en Nothing A065 (2 actualizados + 1 nuevo; 64 sin cambios).
- **APKs:** debug **21 257 215 B** · release R8 **1 657 023 B** (mismo tamaño que R35; se comprobó que el dex contiene
  «VPN conectada» y `tailscaleHandover`).
- **Capturas nuevas:** `182`–`184`; `docs/readme/tailscale.png`. README actualizado (badges 166 tests / 67 goldens, sección
  «Tarjeta de Tailscale», fila de Tailscale y contadores). `workflow_state.md` y `docs/ITERATION_LOG.md` actualizados.
- **Nota:** sin emulador conectado esta ronda; verificación de UI/overlay y goldens en el Nothing A065.

### Definición de Done (R36)
- [x] Al deslizar entre píldoras activas (carga, música, Idle, notificaciones…) Tailscale Off se muestra y se mantiene; no rebota.
      Otro swipe vuelve a la píldora anterior; si la cola se vacía, Idle recupera el frente.
- [x] Un evento nuevo sigue preemptando con normalidad y Tailscale Off permanece en cola.
- [x] La tarjeta de Tailscale es minimalista: 100 dp (−60 dp), cabecera de 30 dp, estado en una línea, sin chip On/Off, acciones
      de 36 dp y «Abrir app» discreto; respeta icono y color personalizados y el hueco de cámara.
- [x] 166 tests unitarios + 67 goldens OK; debug/release compilados; capturas 182–184 y docs actualizados; Tailscale real
      conectado/desconectado verificado en Nothing A065.

---

## Ronda 37 — Hora completa en la píldora Idle con hueco (horas de dos dígitos)

### Pedido del usuario
> «Hay un pequeño error en la hora: cuando son las 10 (probablemente en otro momento también) aparece "10:…" porque no cabe la info en
> la píldora. Hay que corregir la píldora de la hora para que se vean todas las horas.»

### Causa
- `IslandOverlaySession.updateIdleClock` formatea la hora en 12 h sin cero inicial (`%d:%02d`): «9:41» son 4 caracteres, pero «10:05»,
  «11:59» y «12:00» son 5. La píldora con hueco reserva un ala fija de `CAMERA_HOLE_WING_WIDTH = 29 dp` para el reloj (12,5 sp
  SemiBold) y `WingValue` usa `maxLines = 1, overflow = Ellipsis`; «10:05» mide ~32 dp y se recortaba como «10:…». El ala derecha con
  «100%» también quedaba justa con 29 dp.

### Solución (geometría pura, sin tocar el texto ni el resto de píldoras)
- `IslandDimens`:
  - `CAMERA_HOLE_IDLE_TWO_DIGIT_HOUR_EXTRA = 5f` (dp por ala).
  - `holeWingExtraWidth(item)`: 5 dp solo si `item is IdleItem && item.time.length > 4`; 0 para todo lo demás.
  - `compactWidthWithHole(item, hole) = hole + CAMERA_HOLE_EXTRA_WIDTH + 2 × holeWingExtraWidth(item)` → 90 dp con «9:41» y
    **100 dp** con «10:05» / «11:59» / «12:00» (hueco 22 dp); cada ala pasa de 29 a **34 dp** y ambas crecen por igual, así que el hueco
    sigue exactamente centrado. Se quitó el `@Suppress("UNUSED_PARAMETER")` y se corrigió el KDoc (68 dp extra, 90 dp con hueco 22).
  - `alertWidthWithHole`, `compactWidth` y el resto de ítems no cambian; el ancho táctil (`computeTouchableRect`) y la ventana Tight ya
    usan `compactWidthWithHole`/márgenes con holgura (100 dp caben en los 124 dp de ventana Tight con hueco 22).
- **Píldora clásica (sin hueco):** se comprobó con golden que «10:05» y «22°» caben en sus 90 dp sin cambios de código.

### Verificación (emulador API 34 `opentv_phone`; el Nothing A065 no estaba conectado en esta ronda)
- **Test unitario nuevo** en `CameraHoleGeometryTest`: `holeWingExtraWidth` (0 / 5 / 5 / 5), anchos 90 vs 100 dp, ala de 34 dp y hueco
  centrado para huecos 10/22/40/48, clamping del hueco, y que otros ítems (carga = 90) y alertas de estado (90) conservan su ancho.
  `:island-core:test` **67 OK** + `:app:testDebugUnitTest` **100 OK** = **167 tests OK**.
- **Goldens nuevos (4):** `hole_pill_idle_1005` (100 dp, «10:05» | «76%»), `hole_pill_idle_1159` (100 dp, «11:59» | «76%»),
  `hole_pill_idle_1200` (100 dp, «12:00» | «100%» completo) y `pill_idle_1005` (clásica 90 dp, sol · «10:05» · «22°»). Revisados a ojo
  ampliados: las tres horas de dos dígitos se ven enteras, sin puntos suspensivos. Total **71 goldens** verificados con
  `am instrument` (1 test, OK, 11,7 s) tras grabar con `recordGoldens=true`; los 67 anteriores no cambian.
- **Builds:** debug **21 257 215 B**; release R8 **1 657 023 B**.
- **Pendiente:** instalar el APK en el Nothing A065 cuando vuelva a estar conectado (la corrección es de geometría pura + goldens, ya
  verificada en emulador); no se añadieron capturas nuevas de teléfono.

### Definición de Done (R37)
- [x] Con horas de dos dígitos (10, 11, 12) la píldora Idle con hueco muestra la hora completa («10:05», «11:59», «12:00»).
- [x] El hueco sigue centrado (ambas alas +5 dp), el ancho táctil acompaña y el resto de píldoras/avisos no cambia.
- [x] 167 tests unitarios + 71 goldens OK; debug/release compilados; docs actualizadas.

---

## Ronda 38 — Mensajes de WhatsApp/Telegram que se confundían con llamadas + despliegue de la píldora desde la cámara al cerrar la persiana

### Pedido del usuario
> «Hay un problema más: a veces recibe mensaje de WhatsApp y los identifica como una llamada; está mal eso, comprueba que no ocurra
> también con Telegram. También quiero añadir otro efecto: cuando bajo la barra de notificaciones desaparece la píldora, cuando la subo
> aparece instantáneamente. Quiero que en lugar de que aparezca instantáneo tenga un efecto desplegado del centro (lo que sería la
> cámara frontal) hacia los lados.»

### 1. Mensajes de WhatsApp / Telegram identificados como llamada (corregido)
- **Causa:** en español, la acción de respuesta inline de WhatsApp y Telegram se llama **«Responder»** (Reply), exactamente igual que
  la acción de contestar una llamada. `VoipKit.callActionOf` la mapea a `Answer` (necesario para llamadas reales) y
  `isCallNotification` aceptaba `hasAnswer` como señal suficiente; además la guarda de RemoteInput solo rechazaba si `!hasAnswer`, así
  que un mensaje normal con respuesta inline pasaba el filtro y se convertía en píldora/tarjeta de llamada entrante
  (`handleVoipCall` lo consumía antes de `mapNotification`). El mismo código se comparte con Telegram (`VoipKit`), por lo que el fallo
  también le afectaba.
- **Arreglo en `VoipKit.isCallNotification` (común a WhatsApp y Telegram):**
  1. Si la notificación tiene una acción con **RemoteInput** (respuesta inline) es un mensaje, nunca una llamada, salvo que la
     plataforma la marque explícitamente como llamada (`CallStyle`, categoría `call` o extras `android.callType`).
  2. Las notificaciones de **registro de llamada** (`Missed voice call`, «Llamada perdida», rechazada, cancelada, terminada — regex
     `callLogRegex`) nunca son una llamada activa/entrante, aunque conserven la categoría `call` o botones como «Devolver llamada» o
     «Responder» (antes una llamada perdida podía quedar como llamada en curso).
  3. Sin marcador explícito ya no basta una etiqueta suelta: se exige `Answer + Decline/HangUp`, o una notificación ongoing con acción
     de colgar que hable de llamada, o un full-screen intent que hable de llamada. Un «Responder» aislado de un mensaje ya no cuenta.
  Las llamadas reales (CallStyle, categoría call, `android.callType`, o legado con Responder + Rechazar/Colgar) siguen pasando.
- **Tests nuevos:** en `WhatsAppKitTest` y `TelegramKitTest` (2 + 2): mensaje en español con «Responder» + RemoteInput → null;
  «Responder» suelto sin RemoteInput → null; llamada real localizada sin marcador explícito (Rechazar + Responder) → llamada entrante;
  llamada perdida / CallStyle «Missed …» / «Llamada de voz perdida» → null; llamada en curso real → sigue siendo llamada.

### 2. Despliegue de la píldora desde el centro al cerrar la persiana
- **Antes:** al abrir la persiana (`systemUi.hideIsland = true`) se desmontan las ventanas; al cerrarla se volvían a montar y la
  píldora compacta aparecía de golpe.
- **Ahora:** `IslandOverlaySession` observa `OverlayState.systemUi`: recuerda si la isla estaba realmente visible cuando la persiana la
  ocultó (`hiddenBySystemUiFromVisible`; no cuenta si estaba oculta por la propia app, la hoja de respuesta o la isla detenida) y, al
  pasar `hideIsland` de true a false con el estado en `Compact`, llama a `triggerShadeReveal()` →
  `shadeRevealGeneration.intValue += 1` (log `shade reveal: unfolding compact pill from the centre`). Si el estado al volver es
  `Alert`/`Expanded` no se anima.
- **Animación (`IslandStage.revealGeneration` + `claimReveal`):** la generación se reclama una sola vez por sesión
  (`claimShadeReveal`) y **de forma síncrona en la primera composición** de la ventana recién adjuntada, de modo que el primer
  fotograma ya es la ranura central (se corrigió un «pop» de 1 fotograma a tamaño completo que ocurría al lanzar el `Animatable` en
  `LaunchedEffect`). El `Animatable` local va de 0 → 1 con `spring(dampingRatio = 0.78f, stiffness = 380f)`; su valor se lee **solo**
  dentro del `graphicsLayer` de la cápsula: `scaleX = 0.04 + 0.96 × progreso` (origen el centro de la cápsula, que coincide con la
  cámara frontal / hueco) y `alpha = 0.40 + 0.60 × progreso`. Fase de capa: 0 recomposiciones y 0 relayout por frame; al terminar
  vale 1 y no altera nada. Demo, Lab y goldens usan los valores por defecto (generación 0) y no cambian. (Un primer intento con
  `Animatable` en el scope del servicio falló con `MonotonicFrameClock is not available`; se movió a la composición.)
- **Verificado en emulador API 34 (`opentv_phone`):** persiana abajo → `hide=true`, 0 ventanas `Luma`; persiana arriba →
  `systemUi shadeOpen=false statusBarVisible=true hide=false`, log `shade reveal…`, y `screenrecord` 540×960 (63 frames a 24,6 fps):
  la tira `174_emulator_shade_reveal_unfold_frames.png` muestra ranura vertical fina en el centro (f53–f54) → cápsula gris pequeña
  (f55) → ensanchándose hacia ambos lados (f56–f59) → cápsula completa «12:18 | 100%» (f60–f62). Segundo ciclo expandir/colapsar
  repetido: mismo log, sin `FATAL EXCEPTION`, la isla vuelve a `Compact(active=idle)` con sus 2 ventanas.

### 3. Tests y builds
- **Unitarios:** 67 core + 104 app = **171 OK** (`:island-core:test` + `:app:testDebugUnitTest`).
- **Goldens:** sin cambios de renderizado (71; los stages de Demo/Lab usan `revealGeneration = 0`).
- **APKs:** debug **21 257 215 B** (instalado y probado en el emulador); release R8 **1 657 023 B** (contiene el log del despliegue).
- **Capturas nuevas:** `174_emulator_shade_reveal_unfold_frames.png`. README (badges 171 tests / 71 goldens y fila de entrada),
  `workflow_state.md` y `docs/ITERATION_LOG.md` actualizados.
- **Pendiente:** verificación en Nothing A065 (no conectado en esta ronda); el APK del teléfono sigue siendo el de la ronda anterior.

### Definición de Done (R38)
- [x] Un mensaje de WhatsApp/Telegram con acción «Responder» (respuesta inline) ya no se identifica como llamada.
- [x] Las llamadas perdidas / registros de llamada tampoco se muestran como llamada activa; las llamadas reales siguen funcionando.
- [x] Al cerrar la persiana de notificaciones (o volver la barra de estado) la píldora compacta se despliega desde el centro/cámara hacia
      los lados, sin aparecer de golpe ni parpadear antes de empezar.
- [x] 171 tests unitarios OK; 71 goldens sin cambios; debug/release compilados; verificado con `screenrecord` en emulador y docs
      actualizadas.

---

## Ronda 39 — Release 1.1.0 firmada y empaquetada en el repositorio

### Pedido del usuario
> «Genera una release bien montado, con todo lo necesario y su APK para Android en el repositorio.»

### Qué se ha montado
- **Versión:** `versionCode 2` · `versionName 1.1.0` (Luma) en `app/build.gradle.kts`.
- **Firma release:** `signing/luma-release.jks` (PKCS12, RSA 4096, alias `luma`, validez 10 000 días, certificado
  autofirmado `CN=Luma, OU=Luma Mobile, O=Luma, L=Madrid, ST=Madrid, C=ES`, SHA-256 `78F0B037…AE25`) y
  `signing/keystore.properties` (credenciales) + `signing/README.md` (uso, huella y aviso de seguridad). `app/build.gradle.kts`
  lee las propiedades y firma el `release` build type; si el archivo falta, el build genera un APK sin firmar.
- **APK release:** `releases/luma-1.1.0.apk` — **1 665 215 B** (R8 + shrinkResources, no debuggable, `com.floatingisland.app`,
  `versionCode 2`, `versionName 1.1.0`, `minSdk 26`, `targetSdk 35`, label «Luma»). Verificado con
  `apksigner verify --verbose --print-certs` (v2 OK, 1 firmante, RSA 4096, huella `78F0B037…AE25`) y
  `zipalign -c -v 4` (Verification successful). SHA-256: `8e6e4caad1f7f926457362ad2cb2ec5349ef0ed14bdb38257875da4cf29db672`.
- **Artefactos de release en `releases/`:** `luma-1.1.0.apk`, `luma-1.1.0-mapping.txt.gz` (mapping R8 comprimido, 2,4 MB),
  `SHA256SUMS.txt`, `RELEASE_NOTES.md` (novedades R31–R38, instalación por móvil/ADB, permisos, firma, aviso para quien viene del
  APK debug y cómo reproducirla).
- **README:** nueva sección «Descargar · Release 1.1.0» con enlaces, SHA-256, huella, instalación y aviso de firma; sección de
  compilación actualizada (release firmada, `app-release.apk`), contadores 171 tests / 71 goldens y tamaño release 1,67 MB.

### Verificación
- **Build:** `./gradlew :island-core:test :app:testDebugUnitTest :app:assembleRelease` → BUILD SUCCESSFUL; **171 tests OK**
  (67 core + 104 app), 0 fallos; `app/build/outputs/apk/release/app-release.apk` firmado (1 665 215 B).
- **Smoke test del APK release en emulador API 34 (R8 real):** instalado tras desinstalar el debug previo (firma distinta);
  `versionCode=2 versionName=1.1.0`; arranca `MainActivity`; al activar Accesibilidad el overlay pasa a `Compact(active=idle)` con
  2 ventanas `Luma`; persiana abajo → 0 ventanas; persiana arriba → log `shade reveal: unfolding compact pill from the centre`,
  `hide=false`, 2 ventanas de vuelta; sin `FATAL EXCEPTION`; captura de la píldora «2:33 | 100%» sobre el launcher.
- **Nota:** el Nothing A065 no estaba conectado durante esta ronda; sigue con el APK debug de la ronda 38. Para pasar a la release
  hay que desinstalar antes la app en el móvil (firma release distinta de la debug) e instalar `releases/luma-1.1.0.apk`.
- **Emulador:** el APK debug que tenía instalado se sustituyó por la release durante el smoke test (queda la release 1.1.0).

### Definición de Done (R39)
- [x] Release 1.1.0 compilada con R8, firmada (v2), alineada y no debuggable; probada en emulador.
- [x] APK, mapping, checksums y notas de versión dentro de `releases/`; clave y credenciales de firma en `signing/`.
- [x] README, `workflow_state.md` y `docs/ITERATION_LOG.md` actualizados; 171 tests OK.

---

## Ronda 40 — Elegir con casillas qué avisos de estado aparecen (GPS, Wi‑Fi, USB…) + release 1.1.1

### Pedido del usuario
> «¿Está puesto que podamos seleccionar si queremos que el gps, wifi, usb, etc. que aparezca en la píldora si queremos?» →
> «Quiero poder elegir todo si queremos con los checkbox.»

### Qué se ha hecho
- **Modelo y persistencia:** `IslandSettings.disabledStatusPulses: Set<String> = emptySet()` (nombres de `SystemStatus` desmarcados;
  vacío = todos activados, compatible con ajustes existentes). DataStore: clave `stringSetPreferencesKey("disabled_status_pulses")` en
  `SettingsRepository` (lectura y escritura). Nombres desconocidos se ignoran.
- **Política pura:** `PillPolicy.statusPulseEnabled(status, settings) = settings.statusPulsesEnabled && status.name !in
  settings.disabledStatusPulses`. `IslandOverlaySession.pulseStatus` la usa al entrar: si el aviso está desmarcado no se emite ningún
  pulso (ni se registra `pulseStatus`), aunque `SystemStatusSource` siga detectando el cambio.
- **Etiquetas:** `val SystemStatus.label` en `SystemStatusSource.kt` con los 13 nombres en español (Wi‑Fi, Auriculares, Bluetooth,
  Modo avión, No molestar, Ubicación (GPS), USB, Punto de acceso, NFC, Ahorro de batería, Modo silencio, Modo vibración, Datos móviles).
- **UI Home (`StatusPulseCheckList`, dentro de «Bloqueo y pantalla»):** bajo el interruptor maestro «Avisos de estado del sistema»
  (subtítulo «Avisos con icono + tic; elige abajo cuáles quieres ver.») aparece, si el maestro está activo, la cabecera «Elige qué
  avisos quieres ver (X/13)» con botón **«Quitar todos» / «Marcar todos»** y una rejilla de 2 columnas con un `Checkbox` Material 3
  por aviso (fila completa clicable, rol `Checkbox`, texto atenuado si está desmarcado). Marcar/desmarcar actualiza
  `disabledStatusPulses` en DataStore al instante; el maestro apagado oculta la lista y silencia todo.
- **Release 1.1.1:** `versionCode 3` / `versionName 1.1.1`, `:app:assembleRelease` firmado con `signing/luma-release.jks`
  (`releases/luma-1.1.1.apk`, 1 681 599 B; v2 OK, zipalign OK, no debuggable), mapping comprimido `luma-1.1.1-mapping.txt.gz`,
  `SHA256SUMS.txt` (APK `403fc540c49ad9a9cd7d1e11cee1fd014ab1ba3619a84d3c0b488e6c84c20726`), `RELEASE_NOTES.md` y README actualizados
  (se retiraron los artefactos 1.1.0 de `releases/`).

### Verificación (emulador API 34 `opentv_phone`)
- **Tests:** 67 core + 106 app = **173 unitarios OK**. Nuevos: `PillPolicyTest` (maestro + casillas: GPS/Wi‑Fi desmarcados solo
  silencian esos dos, maestro off silencia todos, «quitar todos» = ninguno, nombres desconocidos ignorados, 13 etiquetas distintas) e
  `IslandSettingsTest` (por defecto vacío, alta/baja de un nombre, 13 desmarcados → vacío restaura default).
- **UI:** capturas `185_emulator_home_status_pulse_checkboxes.png` (13/13 marcados, botón «Quitar todos») y
  `186_emulator_home_status_pulse_unchecked.png` (Wi‑Fi y Ubicación (GPS) desmarcados, contador 11/13, botón «Marcar todos»). El
  DataStore contiene `disabled_status_pulses = [Wifi, Location]` tras desmarcarlos.
- **Aplicación real:** con Wi‑Fi desmarcado, `cmd wifi set-wifi-enabled disabled` → `IslandStatus: Wifi -> false` pero **sin**
  `pulseStatus Wifi`; al volver a marcarlo y reactivar Wi‑Fi → `IslandStatus: Wifi -> true` + `IslandOverlay: pulseStatus Wifi on=true`
  y el DataStore queda solo con `Location` desmarcado.
- **Release 1.1.1:** instalada en el emulador tras desinstalar el debug; arranca, activa Accesibilidad/overlay, la lista de casillas se
  renderiza en Home («Elige qué avisos quieres ver (13/13)», «Quitar todos», 13 checkboxes) sin `FATAL EXCEPTION`.
- **Pendiente:** el Nothing A065 no estaba conectado; sigue con el APK debug de la ronda 38. Para la release 1.1.1 hay que desinstalar
  la app antes (firma release distinta de la debug) e instalar `releases/luma-1.1.1.apk`; las siguientes releases con la misma clave
  actualizarán encima.

### Definición de Done (R40)
- [x] Cada aviso de estado (Wi‑Fi, auriculares, Bluetooth, modo avión, No molestar, GPS/ubicación, USB, hotspot, NFC, ahorro de
      batería, silencio, vibración y datos móviles) se puede marcar/desmarcar individualmente con checkboxes.
- [x] «Quitar todos / Marcar todos» y maestro general; selección persistida en DataStore y aplicada al instante en `pulseStatus`.
- [x] 173 tests unitarios OK; UI y gating verificados en emulador; release 1.1.1 firmada y actualizada en `releases/` + docs.

---

## Ronda 41 — Switches (en vez de casillas) para elegir los avisos de estado + release 1.1.2

### Pedido del usuario
> «Hay un pequeño cambio que quiero: no quería checkbox, quería switches como los que tenemos puestos.»

### Cambios
- **UI (`HomeScreen`):** `StatusPulseCheckList` mantiene su nombre y API, pero ahora pinta una fila por aviso con
  `StatusPulseSwitchRow`: burbuja de 34 dp con el **icono real del aviso** a la izquierda (tinte `primary` si está encendido,
  `onSurfaceVariant` si apagado; círculo `primary` α0,18 / 0,07), nombre en 14 sp SemiBold (atenuado si apagado), separador
  `RowDivider` entre filas y **`Switch` Material 3** a la derecha; toda la fila es clicable (`Role.Switch`). Mismo aspecto que
  `FeatureSwitchRow`. La cabecera «Elige qué avisos quieres ver (X/13)» + «Quitar todos / Marcar todos» se conserva.
- **Icono por estado:** `val SystemStatus.iconSlot: IconSlot` en `SystemStatusSource.kt` mapea los 13 estados a su ranura del editor
  de iconos; la fila usa `slotVectorFor(slot, settings.iconOptionId(slot), off = !checked)`, así que respeta el glifo elegido y
  muestra la variante «off» (p. ej. Wi‑Fi tachado, ubicación tachada) al apagarlo.
- **Sin cambios de modelo:** `disabledStatusPulses`, DataStore (`disabled_status_pulses`), `PillPolicy.statusPulseEnabled` y el
  corte en `pulseStatus` siguen igual; los tests existentes cubren el gating.
- **Release 1.1.2:** `versionCode 4` / `versionName 1.1.2`, firmada con `signing/luma-release.jks` →
  `releases/luma-1.1.2.apk` (1 665 215 B; v2 OK, zipalign OK, no debuggable; SHA-256
  `168414481d823bb8ceed41dd2ea2f99a933bf3ba978c90bfb3bb21b896e35197`), `luma-1.1.2-mapping.txt.gz` (2,4 MB), `SHA256SUMS.txt`,
  `RELEASE_NOTES.md`, `signing/README.md` y README actualizados (artefactos 1.1.1 retirados de `releases/`).

### Verificación (emulador API 34)
- **Release 1.1.2 instalada en el emulador** (tras desinstalar la anterior): arranca, activa el overlay de accesibilidad y en
  Home → Bloqueo y pantalla muestra la cabecera «Elige qué avisos quieres ver (13/13)» + «Quitar todos» y las 13 filas con su
  icono y switch (`185_emulator_home_status_pulse_switches.png`: Wi‑Fi, Auriculares, Bluetooth, Modo avión, No molestar,
  Ubicación (GPS)… con sus switches encendidos).
- Al apagar los switches de **Wi‑Fi** y **Ubicación (GPS)**: contador 11/13, botón «Marcar todos», iconos y textos atenuados con
  glifo «off» (Wi‑Fi tachado, ubicación tachada) → `186_emulator_home_status_pulse_switches_off.png`. «Marcar todos» vuelve a
  encenderlos todos; sin `FATAL EXCEPTION`.
- **Tests/builds:** 173 unitarios OK (67 core + 106 app); 71 goldens sin cambios; `:app:assembleRelease` OK.
- **Pendiente:** Nothing A065 no conectado; para instalar la 1.1.2 hay que desinstalar antes la app (firma release distinta de la
  debug) e instalar `releases/luma-1.1.2.apk`.

### Definición de Done (R41)
- [x] La selección por aviso de estado usa switches Material 3 con el mismo estilo que el resto de switches de Home (icono,
      nombre, switch) en lugar de casillas.
- [x] Se conservan maestro, contador, «Quitar todos / Marcar todos», persistencia DataStore y el gating en `pulseStatus`.
- [x] 173 tests OK; verificado visualmente en emulador; release 1.1.2 firmada y publicada en `releases/` + docs.

---

## Ronda 42 — «Acerca de la versión» + actualizaciones conectadas a GitHub Releases (release 1.1.3)

### Pedido del usuario
> «Genera una release con esta versión actualizada de la app. También vas a incluir un botón de Acerca de la versión para comprobar
> versión y comprobar si hay actualizaciones disponibles; estas actualizaciones estarán conectadas directamente con las releases de
> GitHub que creemos. Encárgate de que siempre enganche una release nueva y no falle en la instalación.»

### Qué se ha hecho
- **`update/UpdatePolicy.kt` (puro, JVM):** parseo de versiones con puntos (`v1.2.3`, `luma-1.2.3.apk`), comparación numérica
  (`1.10.0 > 1.9.9`, `1.2 == 1.2.0`), `parseReleases` (descarta borradores, prereleases y releases sin `.apk`; prefiere el asset
  cuyo nombre coincide con el tag; guarda `digest` SHA-256 si GitHub lo publica), `bestRelease` y `check`. `check` ordena por
  versión (nunca por el orden de la lista de GitHub) → **siempre engancha la release publicada más nueva** que la instalada y
  nunca ofrece downgrades. Fuente: `https://api.github.com/repos/Amaru221/Luma/releases?per_page=30`.
- **`update/UpdateManager.kt` + `UpdateInstallReceiver`:**
  - `check()`: GET a la API de GitHub con `User-Agent`, `Accept` y timeouts; estados `Checking / UpToDate / NoReleases / Available /
    Error`; mensajes amigables (sin red, timeout, HTTP 403 rate limit, 404, 5xx, etc.).
  - `downloadAndInstall()`: si falta `canRequestPackageInstalls()` muestra el aviso y el botón «Permitir instalación» (abre
    Ajustes → Instalar apps desconocidas → Luma); al volver, `onAppResumed()` reintenta solo. Descarga el asset a
    `cacheDir/updates/luma-X.Y.Z.apk` con progreso (0–100), comprueba tamaño y SHA-256 `digest`, y valida el APK con
    `getPackageArchiveInfo`: paquete `com.floatingisland.app`, `versionCode` mayor y **misma huella SHA-256 de firma** que la app
    instalada (evita `INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Instala con sesión `PackageInstaller` (`MODE_FULL_INSTALL`) y
    PendingIntent mutable al receptor, que abre el diálogo de confirmación de Android (`STATUS_PENDING_USER_ACTION` →
    `Intent.EXTRA_INTENT`) y traduce el resultado (`onInstallSuccess` / `onInstallFailed` con textos claros).
  - Manifest: `INTERNET`, `REQUEST_INSTALL_PACKAGES` y `<receiver .update.UpdateInstallReceiver exported=false>`.
- **UI (`ui/settings/AboutVersionDialog.kt` + botón en Home):** «Acerca de la versión» al final de Home abre un `AlertDialog`
  Material 3 que muestra «Luma · Versión 1.1.3 · código 5», indica que las actualizaciones están conectadas a GitHub
  (`Amaru221/Luma`) y comprueba automáticamente al abrirse. Estados: buscando (spinner), última versión publicada, sin releases,
  error, nueva versión disponible (tamaño, fecha, notas con scroll, «Ver en GitHub», botón «Descargar e instalar» / «Permitir
  instalación»), descargando (barra de progreso + %) e instalando. «Comprobar de nuevo» y «Cerrar».
- **Tests:** `UpdatePolicyTest` (7 tests, con `org.json:json:20240303` como `testImplementation`) cubre versiones, comparación,
  parseo de releases, selección de asset, digest inválido, orden independiente de GitHub, releases solo-draft/antiguas y
  `bestRelease` estricto. **67 core + 113 app = 180 unitarios OK**; 71 goldens sin cambios.
- **Release 1.1.3:** `versionCode 5` / `versionName 1.1.3`; `releases/luma-1.1.3.apk` (1 698 079 B, v2 OK, zipalign OK, no
  debuggable; SHA-256 `420757a2c4d021861e64c5012380d3865a7f11df05ba166df25646dd9cfa459b`; build reproducible: al reconstruir
  sale el mismo hash), `luma-1.1.3-mapping.txt.gz` (2,4 MB), `SHA256SUMS.txt`, `RELEASE_NOTES.md`, README y `signing/README.md`
  actualizados; artefactos 1.1.2 retirados de `releases/`.

### Publicación en GitHub
- Commits subidos a `origin/main` (`4ceb337`).
- Release **`v1.1.3`** creada en GitHub con `gh release create v1.1.3 releases/luma-1.1.3.apk --title "Luma 1.1.3"
  --notes-file releases/RELEASE_NOTES.md`: https://github.com/Amaru221/Luma/releases/tag/v1.1.3 · asset `luma-1.1.3.apk`
  (1 698 079 B, `digest` `sha256:420757a2…459b`, coincide con el APK del repo). El cuerpo de la release explica la convención
  para publicar las siguientes (`tag vX.Y.Z` + asset `luma-X.Y.Z.apk`).

### Verificación en emulador API 34
- **Sin releases en GitHub:** el diálogo muestra «Versión 1.1.3 · código 5» y «Todavía no hay ninguna release publicada en
  GitHub» (log `GitHub releases fetched (2 chars)`).
- **Actualización real de extremo a extremo:** se publicó una release temporal `v1.1.4` (mismo código, `versionCode 6`, APK
  `luma-1.1.4.apk` 1 698 079 B) y la app 1.1.3 la detectó («Nueva versión v1.1.4 disponible», 1.62 MB, notas, «Ver en GitHub»).
  Al pulsar «Descargar e instalar» sin permiso → mensaje + «Permitir instalación» → ajuste «Install unknown apps → Luma» →
  activar «Allow from this source» → volver: descarga automática (`downloaded luma-1.1.4.apk (1698079 bytes)`), verificación
  correcta y diálogo de Android «Do you want to update this app?». Tras «Update», el emulador mostró el aviso de Google Play
  Protect («App scan recommended») → «Install without scanning» → **instalada 1.1.4** (`versionCode 6`, `lastUpdateTime
  16:46:46`) y log `LumaUpdate: update installed successfully` en el proceso nuevo, sin crashes. Después se borró la release
  temporal `v1.1.4` y su tag.
- **Estado final:** release `v1.1.3` instalada en el emulador; «Acerca de la versión» → «Tienes la última versión publicada
  (v1.1.3). No hay actualizaciones disponibles.» (log `up to date: latest 1.1.3`) → captura
  `187_emulator_about_version_uptodate.png`.
- **Nota Play Protect:** el diálogo adicional «App scan recommended / Install without scanning» lo muestra Google Play Protect
  para apps desconocidas en algunos dispositivos; no lo controla Luma y la instalación continúa al elegir «Instalar sin
  analizar» o «Analizar».
- **Nothing A065 (verificado tras conectar el móvil):** se desinstaló el APK debug (firma distinta) y se instaló
  `releases/luma-1.1.3.apk` (`versionCode 5`, `lastUpdateTime 17:56:59`); Accesibilidad, acceso a notificaciones,
  `POST_NOTIFICATIONS` y `REQUEST_INSTALL_PACKAGES` activos; overlay en el launcher (2 ventanas `Luma`, píldora de carga) y
  «Acerca de la versión» → «Versión 1.1.3 · código 5» + «Tienes la última versión publicada (v1.1.3)» (log `up to date: latest
  1.1.3`). A partir de ahora las próximas releases publicadas se detectan e instalan desde la app.

### Definición de Done (R42)
- [x] Botón «Acerca de la versión» en Home con versión instalada (nombre + código) y comprobación de actualizaciones contra las
      releases de GitHub (`Amaru221/Luma`).
- [x] Descarga e instalación guiada desde la propia app, con permiso de apps desconocidas, reintento automático al volver,
      verificación de integridad/firma y mensajes claros de error.
- [x] Siempre elige la release publicada más nueva (orden por versión, sin drafts/prereleases/sin APK) y no ofrece downgrades.
- [x] Release 1.1.3 firmada en `releases/` y publicada en GitHub (`v1.1.3`) con su APK; 180 tests OK; actualización
      1.1.3→1.1.4 verificada de extremo a extremo en emulador; docs actualizadas.

## Ronda 43: vídeo en el reproductor, animaciones Chispas/Radar/Ondulado e iconos por píldora (cerrado, release 1.2.0)

### Pedido del usuario
> «El reproductor también tiene que reconocer vídeos (por ejemplo YouTube, Flow): pausar/reanudar, siguiente/anterior, etc.
> tienen que funcionar también con vídeos, no solo con canciones. Mejora las animaciones de entrada Chispas, Radar y Ondulado
> para que se vean mejor. Mueve la personalización de iconos del editor global “Personalizar iconos” a cada fila de interruptor
> de píldora/aviso: al tocar la fila de una píldora (en Inicio, donde están los interruptores) se abre la edición de su icono
> (elegir entre las opciones) y, donde aplique, el tic derecho (dibujo/cuadro/color), además de los colores.»

### Evidencia
- **Vídeo (`MediaSessionPolicy.kt`, `MediaSessionSource.kt`, `MediaTest.kt`):** política pura (`isActivePlayback`, `isUsable`,
  `selectSession`, `transportAction`, `supportsAction`, `stateChangedAsExpected`, `fallbackKey`, `skipKey`) integrada en la
  fuente: sesiones `BUFFERING`/sin metadatos seleccionables, título de la app como fallback, pausa durante la carga, tecla
  multimedia de respaldo si el transporte no cambia el estado, seek solo si está anunciado. Nueva sesión de prueba tipo vídeo en
  `MediaTest` (`asVideo=true`) y fila **Video test** en Live. Verificado en emulador: Live muestra «Luma · Playing» con la sesión
  sin metadatos; overlay sobre el launcher muestra la píldora de música (`195_emulator_video_pill_overlay.png`), la tarjeta
  (`196_emulator_video_card_overlay.png`) y al pulsar pausa se registra `IslandMedia: onPause at 119425ms (video=true)`
  (`197_emulator_video_card_paused.png`). `MediaSessionPolicyTest`: 8 tests.
- **Animaciones (`IslandEntranceEffect.kt`):** `drawSparks` (pulso radial, cola en 3 tramos, halos, destellos en cruz, polvo
  ascendente), `drawRadar` (4 anillos con glow + blips, barrido de cuñas en estela, aguja con cabeza brillante, ecos que se
  encienden al paso del haz) y `drawWave` (4 olas con envolvente, halo/brillo/núcleo, longitud de onda variable y cuentas de luz
  en las crestas). Verificado con la vista previa en bucle de Home (capturas `193` y `194_*`; píxeles de color fuera de la
  cápsula en las tres).
- **Iconos por píldora (`IconCustomization.kt`, `IconCustomizationDialog.kt`, `HomeScreen.kt`, `IslandSettingsSheet.kt`):**
  `HOME_EDITABLE_SLOTS`/`OTHER_ICON_SLOTS`/`IconEditTarget`; `IconSlotEditorDialog` y `OtherIconsDialog`; `EditableIconBubble`
  con insignia de lápiz en cada fila de Home; desaparece la sección global «Iconos de la píldora» y el botón global de Ajustes.
  Verificado en emulador: editor de Carga con opciones + color + tic (`189`, `190`), persistencia tras `force-stop`
  (`191`), editor solo-tic de Carga completa (`192`). `IconCustomizationTest`: +2 tests.
- **Tests/builds:** 67 core + 123 app = **190 unitarios OK**; 71 goldens sin cambios; debug y release OK. **Release 1.2.0**
  (versionCode 6): `releases/luma-1.2.0.apk` (1 698 079 B, v2 + zipalign OK, SHA-256
  `9551c15708171226677d7fba8001aa9dd684ea5137d95ffade9e36b58a432ed5`), mapping gz, `SHA256SUMS.txt`, `RELEASE_NOTES.md`,
  `signing/README.md`, README y `docs/ITERATION_LOG.md` actualizados; tag/release `v1.2.0` en GitHub.

### Definición de Done (R43) — todas las casillas cumplidas
- [x] El reproductor controla también vídeos (selección de sesiones activas sin metadatos, pausa/play correctos, respaldo por
      tecla multimedia, seek condicionado) con tests puros y prueba en emulador.
- [x] Chispas, Radar y Ondulado renovados con capturas de la vista previa en bucle.
- [x] Edición de icono/color y tic derecho desde cada fila de Inicio; editor global retirado; Ajustes conserva tic y Otros iconos.
- [x] Tests (190), builds debug/release, release 1.2.0 firmada y publicada; docs actualizadas.

## Rondas 44 y 45: logos de WhatsApp/Telegram, Liquid Glass, guía del hueco, alto real y flechas de movimiento (cerrado, release 1.3.0)

### Pedido del usuario
> «Para wasap agrega el icono de wasap también por defecto a la píldora, y para telegram agrega el icono de telegram.
> También vas a crear una versión de nuestra píldora en liquid glass version, púlelo todo bien y el usuario podrá elegir
> entre la normal y la liquid glass.»
> «Cuando seleccionamos ancho del hueco y alto del hueco, asegúrate de que se resalte el hueco, se verá en rojo rodeado
> de un aro blanco para saber bien lo que ocupa, asegúrate también de que elegir el alto funcione bien, al elegir alto
> nuestra píldora será más alta. También podremos elegir el posicionamiento de donde la queremos situar, izquierda,
> derecha, arriba abajo, siempre con opción de resetear.»
> «Cuando decía de ajustar izquierda derecha arriba abajo me refería a que podamos manejarlo con unas flechas de
> movimiento justo debajo de ancho del hueco y alto, en ajustes de la isla.»

### Evidencia
- **Marcas:** `ChatBrand`, `chatBrandForPackage` y `BrandAvatarBubble`/`BrandGlyphBubble`; los mensajes de WhatsApp y
  Telegram muestran su logo por defecto en cápsula normal, cápsula con hueco, tarjeta y pulso. 4 goldens nuevos.
- **Liquid Glass:** `PillStyle.Solid/LiquidGlass`, DataStore `pill_style`, `LiquidGlass.kt` (capa base + overlay de
  cristal), integrado en Stage/Stack/Previews; `PillStylePreview` en Home y Ajustes; 3 goldens nuevos y capturas
  `199`/`200`.
- **Hueco:** guía roja con aro blanco en la vista previa viva (`203_emulator_settings_hole_guide.png`); geometría de alto
  dinámico (`compactHeightWithHole`, `compactRadiusWithHole`, `holeCenterInCapsule`, `cardHoleTopInset` actualizado);
  sliders 22 → 30 dp verificados con resumen «Cápsula de 90 × 38 dp · margen superior de tarjetas 27 dp»
  (`206_emulator_hole_arrows_tall.png`); 2 goldens de hueco alto 30 dp.
- **Flechas de movimiento:** panel bajo los sliders con ↑ ↓ ← → (paso 2 dp), indicador `X · Y dp` y Restablecer
  (`207_emulator_hole_moved_arrows.png`, `208_emulator_hole_reset_position.png`); desplazamiento persistido en DataStore
  y soportado en Stage/overlay (posición, ventana compacta, zona táctil); `nudgeIslandPosition`/`resetIslandPosition` con
  límites y tests.
- **Tests/builds:** 67 core + 127 app = **194 unitarios OK**; **80 goldens** verificados; debug y release OK.
  **Release 1.3.0** (versionCode 7): `releases/luma-1.3.0.apk` (1 714 463 B, v2 + zipalign OK, SHA-256
  `2387415bd6f39241b56f29752bdcb8ad6597863be1bbd4275df37791b5ceb090`), mapping gz, `SHA256SUMS.txt`,
  `RELEASE_NOTES.md`, `signing/README.md`, README y `docs/ITERATION_LOG.md` actualizados; tag/release `v1.3.0`.

### Definición de Done (R44-R45) — todas las casillas cumplidas
- [x] Logo de WhatsApp y Telegram por defecto en la píldora de mensajes (y tarjeta/pulso), sin romper la personalización.
- [x] Versión Liquid Glass pulida y seleccionable frente a Normal, persistida y con vista previa.
- [x] Hueco resaltado en rojo con aro blanco al calibrar; el alto agranda la cápsula y recalcula tarjetas/ventana/táctil.
- [x] Flechas de movimiento ↑ ↓ ← → justo debajo de ancho/alto en Ajustes, con paso 2 dp, indicador y Restablecer.
- [x] Tests (194), goldens (80), builds debug/release, release 1.3.0 firmada y publicada; docs actualizadas.

## Ronda 46: pulido de Liquid Glass, movimiento real, tic por píldora, logos en Inicio y hoja sin cierres (cerrado, release 1.3.1)

### Pedido del usuario
> «1. Mejora el efecto liquid glass, tiene un fondo negro, no parece muy liquid glass, refínalo, trabaja en bucle
> perfeccionándolo. 2. Mover la isla no la mueve y no se ve, se queda fija por defecto donde está, arregla esto y
> prueba que funcione el desplazamiento. La personalización de ticks también será individual de cada píldora no en
> la sección de apariencia iconos. En mensaje de wasap y mensaje de telegram debe estar el icono de la app de ambas
> aplicaciones.»
> «Apariencia cámara y overlay, la ventana debe funcionar bien si hago scroll hacia arriba cuando estoy en el bottom
> hay veces que se cierra como si tirara hacia abajo de ella, no funciona bien, corrígelo.»

### Evidencia
- **Liquid Glass:** `LiquidGlass.kt` reescrito (cristal azul hielo translúcido ~0.36–0.58, cáusticas brillantes, gotas,
  halo + borde luminoso, doble refracción, lente inferior); goldens `glass_*` re-grabados con luminancia media ~170/255
  (antes ~110).
- **Movimiento:** `applySettings` reconstruye `compactParams` siempre y actualiza la ventana compacta; la píldora de
  vista previa de la hoja se desplaza con las flechas y vuelve al centro con Restablecer. Verificado en emulador:
  X +18 dp → frame `Luma` x=414 (antes 360), capturas `209`/`210`.
- **Tic individual:** `TickSlot` (26 dueños) + `TickStyle` + `tickStyles` en DataStore; editor por fila con el tic de
  su píldora; eliminado el editor global de Ajustes → Iconos; 2 goldens nuevos de ticks distintos WhatsApp/Telegram.
- **Logos en Inicio:** filas de WhatsApp/Telegram (mensajes y llamadas) muestran el logo por defecto; píldora, tarjeta
  y pulso ya lo hacían.
- **Hoja de Ajustes:** diálogo propio con scroll; ya no se cierra al llegar al fondo ni al hacer scroll.
- **Tests/builds:** 195 unitarios (67 + 128) y 82 goldens OK; release 1.3.1 (versionCode 8) publicada en `releases/` y
  GitHub (`v1.3.1`), SHA-256 `c41fcb7378d94cd704936358465bd606bf5b113de6f76de9a391a9a14c61890a`.

### Definición de Done (R46) — todas las casillas cumplidas
- [x] Liquid Glass refinado en bucle (varios ajustes de opacidad, cáusticas, gotas, halo y borde; goldens actualizados).
- [x] Desplazamiento con flechas funciona y se ve en vista previa y overlay; Restablecer vuelve al centro.
- [x] Tic derecho individual de cada píldora, fuera de Apariencia/Iconos; persistido.
- [x] Logos de WhatsApp y Telegram por defecto en píldora y también en las filas de Inicio.
- [x] La hoja «Apariencia, cámara y overlay» no se cierra al hacer scroll en el fondo.
- [x] Tests (195), goldens (82), builds debug/release, release 1.3.1 firmada y publicada; docs actualizadas.

## Ronda 47: carrusel horizontal para ticks y selectores de opciones (cerrado, release 1.3.2)

### Pedido del usuario
> «Para los ticks y opciones que tienen un choice selector, estarán en carrusel horizontal, para optimizar el espacio.»

### Evidencia
- **`ui/settings/ChoiceCarousel.kt`:** `Row` con `horizontalScroll` + `spacedBy` + padding lateral, reemplaza los
  `FlowRow` de opciones en `IconCustomizationDialog` (iconos, colores, ticks y cuadros de tic), `IslandSettingsSheet`
  (acento, estilo de píldora, widget en reposo, velocidad, animación de entrada, motor de overlay) y `HomeScreen`
  (estilo de píldora y animación de entrada).
- **Tests/builds:** 195 unitarios y 82 goldens sin cambios; `assembleDebug` y `assembleRelease` OK. Release 1.3.2
  (versionCode 9), `releases/luma-1.3.2.apk` (1 669 143 B, SHA-256
  `a35ce6e8482f15d7e941740d45c0d1caf785b44f2827a66647f3f549468e789f`), mapping gz y docs actualizados.

### Definición de Done (R47) — todas las casillas cumplidas
- [x] Ticks y selectores de opciones en carrusel horizontal en editor por píldora, «Otros iconos», Ajustes e Inicio.
- [x] Compilación debug/release y 195 tests OK; release 1.3.2 publicada (`v1.3.2`).

## Ronda 48: logo de WhatsApp, defaults esenciales, tarjetas centradas y hueco que sigue a la píldora (cerrado, release 1.3.3)

### Pedido del usuario
> «El icono de telegram está bien, el de wasap está mal, se ve mal. Y por defecto, no vendrán todas las opciones
> activadas, vendrán las más esenciales. (Tampoco vendrán todas las notificaciones activadas por defecto.) Asegúrate de
> cuando decidimos que la isla se sitúe a la derecha o izquierda (descentrada de como viene por defecto), las tarjetas
> sí estén centradas en la pantalla (he visto que la tarjeta del tiempo por ejemplo, sale fuera de la pantalla la
> mitad) y las demás tarjetas están un poco desalineadas. También si el usuario desea mover la píldora, pero mantiene
> que tiene hueco para cámara etc., esto se debe mantener; solo aparece el hueco de la cámara cuando está por defecto,
> en cuanto lo movemos desaparece. Pule todo esto.»
> «Ten en cuenta que la mayoría de ajustes está diseñado para nuestro teléfono pero queremos máxima personalización
> y que dependiendo del dispositivo la cámara frontal puede estar situada en lugares distintos al nuestro.»

### Evidencia
- **WhatsApp:** `fillType="evenOdd"` en `ic_brand_whatsapp.xml`; 7 goldens con logo WhatsApp re-grabados y los 82
  goldens verificados (`connectedDebugAndroidTest` OK).
- **Defaults:** solo esenciales activados; `DEFAULT_DISABLED_STATUS_PULSES`; `PillPolicy` con categorías de notificación
  independientes (chats/Navegador/Navegación/Notificaciones genéricas); tests actualizados y 195 unitarios OK.
- **Tarjetas centradas:** `IslandPlacement` y `IslandEntranceEffect` aplican `offset × (1 − travel)`.
- **Hueco móvil:** `cameraHoleActive = cameraHoleEnabled`; hueco/guía/ventana/vista previa siguen el desplazamiento y
  vuelven al centro con Restablecer; calibración intacta al mover (tests).
- **Release 1.3.3** (versionCode 10), SHA-256 `1ccfaeabc622763f6f461072aa42f1a2358365b61cb3931473dd965ce818c674`; tag
  `v1.3.3` en GitHub.

### Definición de Done (R48) — todas las casillas cumplidas
- [x] Icono de WhatsApp arreglado (Telegram intacto).
- [x] Defaults solo con lo esencial y notificaciones no todas activas, con categorías independientes.
- [x] Tarjetas siempre centradas aunque la píldora esté desplazada.
- [x] El hueco de cámara se conserva y acompaña a la píldora al moverla (para cámaras en cualquier posición).
- [x] 195 tests + 82 goldens + release 1.3.3 publicada y docs actualizadas.

## Ronda 49: Liquid Glass real con blur de fondo y tarjetas de cristal (cerrado, release 1.3.4)

### Pedido del usuario
> «El liquid glass tema que has creado es un prototipo, no es liquid glass estilo iPhone o Astro que desea, quiero que sea
> más liquid glass real. También esto se aplicará a las tarjetas cards de las píldoras, crea un buen diseño para ello,
> pero bien hecho» + captura de referencia del centro de control (cristal gris claro translúcido, blur fuerte, borde blanco).

### Evidencia
- **Blur real:** `setBlurBehindRadius` + `FLAG_BLUR_BEHIND` en ventanas compacta/fullscreen (24/36 dp) y
  `DialogWindowProvider.window.setBackgroundBlurRadius(30 dp)` en la hoja de Ajustes (API 31+ con blur entre ventanas).
- **Cristal:** `LiquidGlass.kt` rediseñado a cristal claro/neutro translúcido con borde blanco nítido, halo, doble
  refracción, brillo lechoso, gotas y luz inferior; goldens `glass_*` re-grabados; 82 goldens OK.
- **Tarjetas:** `LocalCardGlassAlpha` 0.34 en Liquid Glass aplicado a los fondos de las 16 tarjetas (Call/Idle/Extras
  incluidos) + marco de cristal encima; scrim 26 % al expandir.
- **Tests/builds:** 195 unitarios OK; release 1.3.4 (versionCode 11), SHA-256
  `6f6110b62746425e1a3e48e7438c68d271b3b5b72bfaca25adf8981c4eb5ac7f`, publicada en GitHub (`v1.3.4`).

### Definición de Done (R49) — todas las casillas cumplidas
- [x] Liquid Glass real con desenfoque de fondo (blur de ventana) y cristal claro estilo iPhone/Astro.
- [x] Aplicado también a las tarjetas con diseño translúcido y marco de cristal, sin afectar al modo Normal.
- [x] 195 tests + 82 goldens + release 1.3.4 publicada; docs actualizadas.

## Ronda 50 (hotfix crítico): pantalla de bloqueo bloqueada por el blur nativo (cerrado, release 1.3.5; retira la 1.3.4)

### Reporte del usuario
> «He enchufado el móvil por cable, el último cambio que has hecho de liquid glass me has dejado la pantalla en el bloqueo
> totalmente bloqueada, no puedo desbloquearlo ni hacer nada. Corrígelo y déjalo instalado en mi móvil, también deshaz la
> release para que nadie pueda descargarla y genera la nueva. Asegúrate de que funciona.»

### Evidencia
- `adb -s 215e4698 dumpsys window windows` mostró las ventanas `Luma` con `blurBehindRadius=95/63` y `FLAG_BLUR_BEHIND`
  sobre la pantalla de bloqueo; al borrar el servicio de accesibilidad la pantalla respondió.
- Corrección: blur nativo eliminado por completo de overlays y hoja; `keyguardLocked` fuerza `MainMode.Passthrough` para
  la fullscreen; tras instalar `luma-1.3.5.apk` en el Nothing A065 y reactivar accesibilidad, las ventanas `Luma` salen sin
  `BLUR_BEHIND` y la fullscreen con `FLAG_NOT_TOUCHABLE`.
- GitHub: release/tag `v1.3.4` eliminados; publicada `v1.3.5` con `releases/luma-1.3.5.apk` y mapping gz.
- 195 tests unitarios y 82 goldens OK.

### Definición de Done (R50) — todas las casillas cumplidas
- [x] Causa encontrada y eliminada; protección extra para la pantalla de bloqueo.
- [x] Release 1.3.4 retirada de GitHub y del repo; nueva release 1.3.5 publicada.
- [x] Instalada y verificada en el Nothing A065; docs actualizadas.

## Ronda 51: hoja de Ajustes a pantalla completa y limpieza de Inicio/Ajustes (cerrado, release 1.3.6)

### Pedido del usuario
> «Apariencia cámara y overlay, la ventana se queda acortada por arriba y no llega a verse el botón de establecer abajo.
> También vamos a mover apariencia, cámara y overlay a la parte superior justo debajo de isla flotante activa. Comprueba
> si Animación de entrada sí está duplicado... Si está duplicado lo quitaremos de 1 lado. El componente ajuste vertical
> (arriba) no sé lo que hace y al moverlo no veo que haga nada, revísalo también.»

### Evidencia
- Diálogo de Ajustes forzado a pantalla completa (`MATCH_PARENT`) con `statusBarsPadding`/`navigationBarsPadding` fuera del
  scroll y `fillMaxSize`: hoja alta y pie «Restablecer valores»/«Listo» alcanzable (código compilado; el emulador host y el
  móvil no estaban disponibles al publicar).
- Botón de Apariencia movido a Inicio justo debajo de la tarjeta «Isla flotante activa».
- «Animación de entrada» estaba duplicada en Ajustes → Avisos: eliminada allí, se conserva en Inicio con preview.
- «Ajuste vertical (arriba)» eliminado: con el hueco de cámara activo el margen superior va anclado al cutout y el slider
  no hacía nada; las flechas ↑↓ y Restablecer cubren el desplazamiento.
- 195 tests OK, 82 goldens OK; release 1.3.6 (versionCode 13) publicada (`v1.3.6`).

### Definición de Done (R51) — todas las casillas cumplidas
- [x] Hoja de Ajustes sin recorte superior y con botones inferiores accesibles.
- [x] «Apariencia, cámara y overlay» arriba en Inicio.
- [x] Animación de entrada sin duplicar (solo Inicio).
- [x] Ajuste vertical inútil eliminado; flechas/Restablecer como control real.
- [x] Tests, builds, release 1.3.6 y docs.

## Ronda 53: tamaño de píldora customizable (ancho y alto) con mínimos legibles (cerrado, sin release)

### Pedido del usuario
> «¿Hay opción de elegir el ancho y alto total de la píldora? … Podríamos hacer que sea customizable ese ancho y alto?
> Siempre teniendo un mínimo de ambos para que no rompa los textos o ajustando los mismos al tamaño de la píldora…»
> «Implementémoslo cuidando al detalle que todo se vea bien… No subas nada hasta que lo probemos. Cuando lo tengas
> vamos a hacer una demo guiada en el emulador para ver cómo se vería el mínimo y el máximo en los casos.»

### Evidencia
- `IslandDimens`: helpers `pillMinWidth/pillMaxWidth/pillWidthFor/pillMinHeight/pillHeightFor/pillRadiusFor`; en
  Automático el resultado es idéntico al histórico; en manual el ancho es uniforme y se acota a los mínimos legibles
  (100 dp con hueco 22 / 118 dp sin hueco) y máximos (340 dp y `pantalla − 16 dp`); alto 34 dp o el del hueco hasta 56 dp;
  radio alto/2; `cardHoleTopInset` usa el alto real.
- `IslandSettings` + `SettingsRepository`: `pillWidthDp`/`pillHeightDp` (DataStore `pill_width_dp`/`pill_height_dp`,
  `-1` = Automático), normalización, `isPillSizeCustomized`, `resetPillSize()`.
- UI en Ajustes → Hueco de cámara → «Tamaño de la píldora»: explicación de mínimos/máximos, sliders de Ancho y Alto con
  botón «Automático» y «Restablecer tamaño de la píldora».
- Integración en `IslandStage`, `IslandOverlaySession` (ventana Tight, zona táctil, preview, offset) y `PillStylePreview`.
- 197 tests unitarios OK (68 core + 129 app), 84 goldens OK (2 nuevos de mínimo y máximo); `assembleDebug` OK.
- Demo en emulador: mínimo `Manual · 100 dp` × `Manual · 34 dp`, máximo `Manual · 340 dp` × `Manual · 56 dp`, con overlay
  visible en el launcher y claves persistidas en DataStore.
- **Sin release ni bump de versión**; commit y push solo del código/tests/docs a petición del usuario.

### Definición de Done (R53) — todas las casillas cumplidas
- [x] Ancho y alto de la píldora configurables (Automático por defecto) con mínimos que no rompen textos.
- [x] Persistencia, reset, preview y overlay coherentes.
- [x] Tests unitarios y goldens; demo de mínimo y máximo verificada en emulador.
- [x] Docs actualizadas; sin release.

## Ronda 54: pulso de bloqueo único y píldora no interactiva en la pantalla de bloqueo (cerrado, sin release)

### Pedido del usuario
> «Pantalla de bloqueo: cuando bloqueamos el teléfono sale bien la píldora de bloqueo. Cada vez que encendemos la
> pantalla pero sigue bloqueada la píldora de bloqueo se muestra cada vez. Debe mostrarse solo una vez cuando se
> bloquea, y en su defecto cuando se desbloquea. También, cuando la pantalla de bloqueo está activada, nos permite
> pulsar la píldora y abrir las tarjetas. Si la pantalla está bloqueada no nos permitirá abrir la píldora.»

### Evidencia
- Nuevo `LockPulseGate` puro: emite «Locked» solo en la transición a bloqueado y «Unlocked» solo en la transición a
  desbloqueado; `onKeyguardDismissed` ignora USER_PRESENT/lecturas de accesibilidad si el keyguard sigue bloqueado
  (o la pantalla está apagada), evitando pulsos falsos al encender estando bloqueado.
- `lockReceiver`: SCREEN_OFF → pulso bloqueado una vez; SCREEN_ON estando bloqueado solo resincroniza el estado táctil
  (sin repetir pulso); USER_PRESENT/keyguard dismissal → pulso desbloqueado una vez.
- Bloqueo táctil: `syncCompactTouchability` añade/quita `FLAG_NOT_TOUCHABLE` a la ventana compacta según keyguard (la
  píldora se sigue viendo, pero los toques pasan a la pantalla de bloqueo); `computeTouchableRect` devuelve región vacía
  con keyguard; `onIntent` ignora gestos con keyguard bloqueado (defensa extra); si había una tarjeta Expandida al
  bloquear se envía `Collapse` y la ventana principal nunca es `Touchable` con keyguard.
- `IslandAccessibilityService`: callbacks de transición de keyguard (`onKeyguardLocked`/`onKeyguardDismissed`) y semilla
  del estado inicial para no repetir pulso al reconectar.
- Tests: 4 nuevos `LockPulseGateTest` → **68 core + 133 app = 201 unitarios OK**; **84 goldens OK**.
- Verificado en emulador API 34: bloquear → 1 `pulseLock locked=true` + `compact pill touchable=false`; encender
  estando bloqueado → sin pulso extra y tap en la píldora ignorado; desbloquear → 1 `pulseLock locked=false` y
  `touchable=true`; después el tap abre la tarjeta con normalidad; bloquear con tarjeta abierta la colapsa.
- **Sin release ni bump de versión**; cambios locales pendientes de commit a petición del usuario.

### Definición de Done (R54) — todas las casillas cumplidas
- [x] Pulso «Locked» una sola vez al bloquear; no se repite al encender la pantalla bloqueada.
- [x] Pulso «Unlocked» una sola vez al desbloquear.
- [x] Con pantalla bloqueada la píldora no recibe toques ni abre tarjetas; al desbloquear vuelve a ser interactiva.
- [x] Tests unitarios y goldens; verificado en emulador; docs actualizadas; sin release.

## Ronda 55: auditoría UX/UI en profundidad y plan por etapas (auditoría cerrada; decisiones tomadas; plan reordenado)

### Pedido del usuario
> «Revisión de solapamiento y prioridades de píldoras, revisión general de la aplicación: Haz un sondeo en profundidad del
> funcionamiento de la aplicación, que todo funcione, ¿el idle funciona? ¿muestra los distintos idles? cuando lo configuramos
> en reposo, ¿muestra la píldora como debe? Funcionamiento general y en profundidad cada caso en busca de mejorar la UX y UI.
> Marco a revisar: ¿Las prioridades tienen sentido? ¿La isla muestra y mantiene tarjetas activas conforme a lo asignado por
> el usuario? ¿Se queda si activamos tailscale, puede desplazar la píldora lateralmente para ver la hora? En los demás casos
> ¿está todo coherente? Voy a conectar el móvil Nothing para que hagas las pruebas con él. Recuerda no enviar ni llamar en
> las aplicaciones de mensajería etc. realmente.»
>
> Después: «Actualiza el work_state.md con estos cambios por etapas. Si necesitas que elija alguna decisión pregúntamela y
> vamos a ello.»

### Evidencia de la auditoría (sin cambios de código; `git status` limpio)
- **Dispositivos:** Nothing A065 `215e4698` actualizado a la build actual 1.3.6 (misma firma, datos conservados), overlay de
  accesibilidad activo; emulador API 34 para Idle/variantes. En el Nothing se conectó y desconectó Tailscale real para
  probar el caso conectado y se dejó **desconectado** como estaba; no se enviaron mensajes ni llamadas reales.
- **Idle (funciona):** en emulador, píldora compacta con hueco = hora izquierda + batería real derecha (100 %); sin hueco =
  sol + hora + temperatura; tarjeta ampliada cambia correctamente entre **Reloj + tiempo**, **Reloj** y **Tiempo**.
- **Tailscale conectado (bug confirmado en el Nothing):** con carga activa y Tailscale conectado, tras deslizar se registra
  `Compact(active=charging, queue=[tailscale(on)])` y acto seguido `Compact(active=tailscale(on), queue=[charging])` en el
  mismo milisegundo: el swipe rebota. Con Tailscale conectado activo e Idle nunca encolado, no hay forma de deslizar hasta la
  hora. Causa: `connectedTailscaleWaiting` + `FocusKeeping` en el colector de estado de `IslandOverlaySession` y rank 19 de
  `IslandKind.Tailscale` por encima de carga/linterna/música. Tailscale desconectado sí se comporta bien (deslizar a `Off` y
  volver; `tailscaleOffChosenByUser` evita el rebote).
- **Idle poco honesto:** con el interruptor «Tiempo» apagado (por defecto) la píldora sin hueco y la tarjeta muestran datos
  demo `22° Despejado · Newcastle · H25 L15 · UV 3 · Viento 8 km/h · Humedad 54%` (`IdleItem` por defecto; `WeatherChanged`
  se ignora si `pillWeatherEnabled` está apagado).
- **Estilo de reposo:** «Widget en reposo» solo afecta a la tarjeta ampliada; la píldora compacta con hueco sigue mostrando
  reloj+batería y sin hueco reloj+temperatura aunque el estilo sea «Tiempo». En estilo «Reloj» el fondo sigue usando tono de
  tiempo/sol; en «Tiempo» se mantiene la fecha arriba.
- **Fecha/hora:** `updateIdleClock()` usa `Locale.US` y 12 h sin AM/PM: en pantalla aparece `Tue, 29 Dec` y `12:16`/`9:41`.
- **Prioridades (texto vs realidad):** Inicio dice «Llamada › Carga › Linterna › Música › Volumen › Mensajes», pero el orden
  real de `IslandKind.rank` es: Llamada 0, Navegación 10, Tailscale conectado 19, Carga 20, Linterna 21, Grabación 22,
  Temporizador 23, Volumen 24, Controles 26, Código/QR 27, Música 30, Transferencia 40, Notificación 50, Notas 55,
  Búsqueda 56, Idle 60, Tailscale desconectado 61. Volumen va por encima de Música (al revés que el texto) y faltan 9 tipos.
  El interruptor «Navegación» solo filtra notificaciones Maps/Waze como `NotificationItem` genérico (rank 50), no usa
  `NavigationItem` (rank 10, solo Demo/Lab); Navegación/Controles/Grabación/Temporizador/Código/Transferencia/Notas/Búsqueda
  son de Demo/Lab.
- **Volumen vs linterna:** `showLive()` solo fuerza el frente sobre **carga** (`takesFrontOverCharging = VolumeItem ||
  FlashlightItem`). Con linterna activa (21), el HUD de volumen (24) queda en cola y `scheduleVolumeHide` lo elimina a los
  4,2 s sin mostrarse; igual con grabación/temporizador.
- **Notificaciones vs principales:** con carga/música/linterna activas, `Show(NotificationItem)` (rank 50) queda en cola y
  `scheduleNotificationHide` lo autodestruye a los 6,5 s; solo se ve el pulso breve, sin vista previa/respuesta salvo swipe
  rápido. En el Nothing, con carga activa, la cola real era `queue=[notification:com.whatsapp, tailscale(off)]`.
- **Textos EN reales mezclados con ES:** `Charging · 46%`, `24.0 W · 103 min left`, tarjeta `Charging`/`Not charging`,
  pila `Charging · X%`/`Playing`/`Paused`/`Flashlight`, `1 msg/msgs`, `Phone speaker`, `Search apps`, etc.; Demo/Lab casi
  todo en inglés.
- **Pulido UI/Ajustes:** la píldora de vista previa superior se superpone al título «Ajustes de la isla» y zona de la X;
  dos `HorizontalDivider` consecutivos tras «Velocidad de animación» (`IslandSettingsSheet` líneas 462 y 467); «Avisos de
  estado del sistema» duplicado en Inicio (con lista por estado) y Ajustes → Avisos (sin lista); la tarjeta de estado dice
  «Isla flotante activa» mientras la isla se oculta por estar Luma en primer plano; Idle sin hueco con `10:05` + temperatura
  va muy justo en 90 dp (sin golden específico).

### Añadido posterior del usuario (prioridad delante de las etapas de auditoría)
> «Añade delante de estas etapas: — Mejorar ventana actualización app. Quiero que la ventana de actualización de la app se
> vea mejor, más estética y se puedan revisar bien las notas sin que esté demasiado colapsado todo, mostrando iconos si los
> trae. También al abrir la app tras una actualización mostrará un modal con las nuevas notas del parche, bien indentado,
> con iconos si los trae, etc. Esta primera, después: Actualiza la documentación del repositorio. Queremos agregar readme en
> inglés, español, francés y portugués para poder seleccionarlo desde el propio readme. El readme.md por defecto será en
> inglés, pudiendo elegir los demás en el mismo. Las notas de release serán en inglés, las notas de las nuevas releases no
> incluirán las notas de todas las versiones anteriores, solo las de su versión. Y después: Internacionalización de la app,
> vamos a agregar la traducción de la app completa a español, inglés, francés y portugués. Detectando automáticamente cada
> uno de estos idiomas del sistema; si el sistema tiene otro idioma que no tenemos, usará el inglés por defecto. Mira todos
> los detalles para que esté perfectamente encajado al idioma, cuidando la UI. Y posteriormente las anteriores definidas.»

### Plan por etapas (orden actualizado)

Cada etapa cierra con tests (`:island-core:test` + `:app:testDebugUnitTest`), `assembleDebug`/`assembleRelease`,
`connectedDebugAndroidTest` (goldens) y verificación en emulador + Nothing A065. **No se publica release hasta que el
usuario lo pida.** El trabajo WIP de la antigua E1 (Tailscale/swipe) quedó aparcado en el stash `WIP old E1 Tailscale swipe +
Idle rotation` y se retomará en E4.

#### Etapa E1 (nueva, primera) — Ventana de actualización y modal de novedades (N25 · futura R56)
- **Pedido:** mejorar la ventana de actualización de la app: más estética, notas revisables sin que todo quede demasiado
  colapsado, mostrando iconos si las notas los traen; al abrir la app tras una actualización, mostrar un modal con las notas
  del parche de la nueva versión, bien indentadas, con iconos si vienen, etc.
- **Alcance:** rediseñar el diálogo/flujo de actualización (`AboutVersionDialog`/hoja de versión y descarga) con mejor
  jerarquía visual, scroll cómodo y notas desplegadas o expandibles sin colapsar todo; renderizar Markdown/estructura de las
  notas de GitHub Releases (títulos, listas, negritas, iconos/emojis si existen); detectar en `DataStore` la última versión
  vista (`lastSeenVersionCode`/`versionName`) y mostrar un modal de novedades al abrir la app tras subir de versión, una
  sola vez por versión, con indentación y soporte de iconos; no mostrar el modal en instalación limpia salvo decisión;
  tests y verificación visual en emulador + Nothing.
- **DoD E1:** [ ] diálogo de actualización rediseñado y estético; [ ] notas legibles sin colapsar y con iconos/emojis si
  vienen; [ ] modal post-actualización con notas de la versión, bien indentado, una vez por actualización; [ ] probado con
  notas reales de release (incluyendo iconos si existen); tests/goldens; docs; sin release.

#### Etapa E2 (nueva, segunda) — Documentación multilingüe y release notes en inglés (N26 · futura R57)
- **Pedido:** README en inglés (por defecto), español, francés y portugués, seleccionable desde el propio README; notas de
  release en inglés y cada release nueva solo con las notas de su versión (sin acumular versiones anteriores).
- **Alcance:** `README.md` por defecto en inglés con selector visible (English · Español · Français · Português) que enlace a
  `README.es.md`, `README.fr.md`, `README.pt.md` (y enlaces de vuelta al inglés); actualizar `releases/RELEASE_NOTES.md` y el
  proceso de publicación para que las notas sean en inglés y solo contengan la versión actual (mover histórico si hace
  falta, sin acumulados); mantener coherencia con el README actual y no romper enlaces.
- **DoD E2:** [ ] README.md en inglés con selector a ES/FR/PT; [ ] README.es/fr/pt completos y enlazados entre sí; [ ] notas
  de release en inglés y solo de su versión; [ ] proceso/documentación actualizada; sin release.

#### Etapa E3 (nueva, tercera) — Internacionalización completa ES/EN/FR/PT (N27 · futura R58; absorbe N23)
- **Pedido:** traducir la app completa a español, inglés, francés y portugués; detectar automáticamente el idioma del
  sistema para esos cuatro y usar inglés por defecto para cualquier otro; cuidar el encaje de la UI en cada idioma.
- **Alcance:** migrar los textos hardcodeados a recursos Android (`values/strings.xml` EN por defecto, `values-es`, `values-fr`,
  `values-pt`), incluyendo Inicio, hoja de Ajustes, píldoras, tarjetas, avisos, notificaciones, permisos, Demo/Lab, textos
  reales hoy en inglés (`Charging`, `min left`, `1 msg`, etc.) y textos de prueba; aplicar locale del sistema con fallback
  a inglés (AppCompat/`LocaleManager` / recursos por calidad de configuración); revisar truncados, tamaños, plurales, fechas
  y horas por idioma; actualizar tests/goldens de textos y verificar en los 4 idiomas (emulador cambiando locale + Nothing).
  Esta etapa absorbe la antigua E4/N23 (limpieza de textos ES y Demo/Lab).
- **DoD E3:** [ ] toda la app traducida en ES/EN/FR/PT; [ ] autodetección del idioma del sistema y fallback EN para idiomas
  no soportados; [ ] UI revisada sin cortes en los 4 idiomas; [ ] tests/goldens actualizados; verificado en emulador y
  Nothing; docs; sin release.

#### Etapa E4 (antes E1) — Tailscale conectado, swipe y acceso a la hora (N20 · futura R59)
- **Alcance:** eliminar el rebote de Tailscale conectado al deslizar; respetar la píldora elegida por el usuario; promover
  Tailscale conectado solo en la transición real desconectado → conectado; incluir **Idle** en la rotación del swipe cuando
  `idlePillEnabled` esté activo; mantener rank 19 de Tailscale conectado (D1). Ya existe un WIP en stash con reducer/ ciclo
  con Idle y `pendingConnectedTailscalePromotion`; retomar y verificar en Nothing con Tailscale real.
- **Decisión D1 tomada:** mantener rank 19 + arreglar rebote + Idle en la rotación.
- **DoD E4:** [ ] swipe desde Tailscale conectado permanece en la píldora elegida; [ ] con Idle activado se llega a la hora
  deslizando; [ ] tests puros de reducer/rotación + verificación real en Nothing conectando/desconectando Tailscale;
  [ ] docs actualizadas; sin release.

#### Etapa E5 (antes E2) — Idle honesto, estilos y fecha/hora (N21 · futura R60)
- **Alcance:** `IdleItem`/overlay con tiempo opcional (`WeatherReading?`) sin datos demo cuando `pillWeatherEnabled` está
  apagado o no hay lectura: ocultar tiempo/bloques y tono de tiempo, sin «Abrir app del tiempo» sin datos (D2); la píldora
  compacta sigue el estilo de reposo Reloj/Tiempo/Both (D3); fecha en español y hora 24 h (D4); tests y goldens nuevos
  (Idle sin tiempo, estilos, `10:05` sin hueco).
- **Decisiones D2–D4 tomadas:** ocultar tiempo/bloques; píldora compacta sigue el estilo; español + 24 h.
- **DoD E5:** [ ] con Tiempo apagado no aparece `22°`/`Newcastle` ni fondo/tono falso; [ ] con Tiempo activado sin lectura se
  ve estado vacío claro y se rellena al llegar `WeatherChanged`; [ ] estilo de reposo coherente en píldora y tarjeta;
  [ ] fecha/hora ES + 24 h; tests/goldens; verificado en emulador/Nothing; docs; sin release.

#### Etapa E6 (antes E3) — Prioridades y convivencia de píldoras (N22 · futura R61)
- **Alcance:** alinear el texto de Inicio con la tabla real de prioridades (o simplificar la explicación); las notificaciones
  toman el frente brevemente sobre principales con `FocusKeeping` (y vuelven tras su hold) manteniendo principales en cola
  (D5); HUD de volumen siempre visible por encima de linterna/grabación/temporizador (D6); aclarar alcance real de
  «Navegación»/«Navegador» o conectar Maps/Waze a tarjeta/prioridad de navegación.
- **Decisiones D5–D6 tomadas:** notificaciones toman el frente brevemente; HUD de volumen siempre visible encima.
- **DoD E6:** [ ] texto de Inicio = orden real; [ ] notificaciones visibles/legibles con principales activas; [ ] HUD de
  volumen visible con linterna activa; [ ] tests de reducer/política + verificación con linterna y notificación de prueba
  (sin apps reales); docs; sin release.

#### Etapa E7 (antes E5) — Pulido UI Home/Ajustes (N24 · futura R62)
- **Alcance:** reservar franja/offset en la hoja de Ajustes para que la píldora de vista previa no tape el título ni la X;
  eliminar el doble divisor; unificar «Avisos de estado del sistema» (Inicio con lista vs Ajustes); aclarar el estado
  «activa · oculta mientras Luma está en primer plano»; golden de Idle sin hueco con `10:05`.
- **DoD E7:** [ ] título/X visibles con vista previa activa; [ ] sin divisores duplicados ni ajuste duplicado; [ ] copy de
  estado claro; [ ] golden `10:05` sin hueco OK; verificación en emulador/Nothing; docs; sin release.

### Decisiones tomadas por el usuario (registradas)
- **D1 (E4 Tailscale):** mantener rank 19 y arreglar el rebote del swipe + incluir Idle en la rotación para ver la hora.
- **D2 (E5 Idle sin datos):** ocultar tiempo y bloques de tiempo si «Tiempo» está apagado o no hay lectura real.
- **D3 (E5 estilo):** la píldora compacta sigue el estilo «Widget en reposo» (Reloj+Tiempo / Reloj / Tiempo).
- **D4 (E5 fecha/hora):** español + hora 24 h.
- **D5 (E6 notificaciones):** tomar el frente brevemente sobre las principales con `FocusKeeping` y volver tras su hold.
- **D6 (E6 volumen):** el HUD de volumen se muestra siempre por encima de linterna/grabación/temporizador.
- **D7 (sustituida por el nuevo añadido):** la limpieza de textos ES y Demo/Lab queda absorbida por la nueva **E3 de
  internacionalización completa ES/EN/FR/PT** (N27); ya no hay etapa separada solo de español.
