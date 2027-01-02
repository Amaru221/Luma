# Iteration Log — bucle de refinado visual

Cada ronda = compilar → instalar en `opentv_phone` (1080×1920 @ 480 dpi = 360×640 dp) → capturar con
`adb screencap` / `screenrecord` → revisar la captura con ojo crítico → ajustar tokens o piezas concretas →
repetir. Las capturas citadas están en `docs/screenshots/` y `docs/measurements/`.

## Ronda 0 — Referencias y tokens iniciales

- **Material Capsules (Google Play):** cápsula negra sobre el cutout, fondos pastel, iconos en burbujas
  tonales, tarjetas de esquinas muy redondeadas, sliders ondulados, botones pill, notificaciones con reply
  inline, widgets, gestos, tracking de descargas, linterna, barcode, búsqueda de apps, Material You.
- **Vídeo (Sam Beckman, 68 s, 30 fps, 360×640):** es una demo de **SmartIsland**, no de Material Capsules.
  Se extrajeron contact sheets cada 1 s (`docs/measurements/reference_smartisland_*.jpg`) y se midieron:
  pill 69×22 px ≈ 100×32 dp; tarjeta de música ≈ 280×138 px ≈ 395×197 dp; linterna ≈ 266×98 px ≈ 390×144 dp;
  carga a ancho completo ≈ 150 dp de alto; pila de tarjetas al 84 % del ancho.
- **SmartIsland (repo):** se estudiaron `IslandPriority`, `IslandTimings`, `ExpandMotion`, `CollapseMotion`,
  `OverlayTouchableRegion` y `MotionMath`. De ahí salen: colapso con `stiffness = 300`, ancho ζ 0,72 y
  alto/radio ζ 1,0; ventanas de fade de contenido por progreso; cola con TTL; overlay por `AccessibilityService`
  y región táctil por `OnComputeInternalInsets`.

## Ronda 1 — Núcleo puro y primer scaffold

- Reducer + tokens + 39 tests JVM. Fallos iniciales de tests: expectativas cruzadas en prioridad de música
  pausada (21 < 31 → la linterna gana y la música pausada va a la cola), `Focus` conserva la cola sin el
  elemento enfocado y `DismissActive` en compacto promueve el primero de la cola. Corregidos los tests y un
  `if` redundante en `compactAfterAlert`.
- Primer APK instalado: la isla aparece y el morph básico funciona.

## Ronda 2 — Primera revisión visual

Hallazgos en las primeras capturas:
1. **Wallpaper plano y lavado.** Solo gradientes radiales grandes → se añadieron líneas de órbita finas
   (1,4 px, blanco 10–24 %), un arco cruzan el cielo, grano de 150 motas deterministas y viñeta inferior.
   Resultado en `01_home.png`: fondo editorial, la cápsula negra destaca y el dock descansa sobre índigo.
2. **Fila de chips cortada sin aviso.** "Message" se cortaba a hueso en el borde del dock → se añadió un
   degradado lateral de 24 dp que solo aparece cuando `scrollState.canScrollForward` (animado 220 ms).
3. **Botón Hide en rojo** competía con Expand/Pulse → se cambió a estilo neutro.
4. **Padding del dock** ligeramente alto → se mantuvo 12 dp tras comprobar que en 360×640 dp caben Demo y Lab
   sin tapar la tarjeta de 232 dp.

## Ronda 3 — Tarjetas

- **Música (`02_music.png`):** arte vinyl generado por código, título 17 sp, wave seek con degradado coral→
  blanco, tiempos tabulares, 5 controles con botón play/pausa blanco de 46 dp. Se validó drag de seek
  (captura `p2_seek`: 2:54 / −1:01) y pausa (icono cambia, wave se congela, equalizer del pill se detiene).
- **Carga (`04_charging.png`):** 3 ridges verdes animados (14 s), glows lima/ámbar, 95 %→99 % en vivo con
  vatios/voltios/temperatura/minutos actualizándose. Se detectó que al llegar al 100 % el ticker lanzaba un
  pulso "Fully charged" **cada 3 s** (el estado Alert quedaba casi permanente y bloqueaba el cambio de
  tarjeta). Fix: flag `fullPulseSent`, tick de carga cada 6 s y parada al 100 %.
- **Linterna (`03_torch.png`):** se redujo la altura de 156 → 148 dp (quedaba aire de más). Drag de brillo a
  51 % verificado (`x2_torch_dim`). En apagado el slider seguía a pleno color → `sliderAlpha` 0.62 animado y
  botón de poder neutro (`x3_torch_off`).
- **Notificación (`05_notification.png`):** reply inline con `AnimatedContent` → pill "Reply sent" y colapso
  automático a los 900 ms (`n1_reply_sent.png` → `n2_after_reply.png`). Botones pill menta/ghost.
- **Grabación (`06_recording.png`):** waveform roja animada (36 barras, 1,2 s loop) y botones pausa / stop
  blanco / cerrar. El pill compacto pulsa el punto rojo.
- **Timer (`07_timer.png`):** el título "Timer · Focus session" se truncaba a "Focus sessi…" → ahora
  "Focus session" / "Paused", icono dentro del anillo, botones pausa/reiniciar/cerrar. Reset verificado
  (`y3_timer_reset.png`: 05:00, 0 % elapsed).
- **Idle (`08_idle.png`):** el sol tapaba la fecha "Tue, 23 Dec" → fecha en chip translúcido y sol bajado a
  (0.83 w, 0.34 h). Queda un degradado índigo→melocotón con ridges oscuros y tres tiles de estadísticas.

## Ronda 4 — Morphing y Lab

- En scrub a 0.39 (`v2_scrub_mid.png`) había un **hueco muerto**: pill α ≈ 0.10 y card α ≈ 0.09, la cápsula se
  veía vacía. Se solaparon las ventanas: pill `1 − ramp(0.06, 0.40)`, card `ramp(0.14, 0.68)`, escala 0.92→1.
  Captura final `10_lab_scrub_hud.png` a 0.54 con card α 0.75 y HUD mostrando 227,8×141,4 dp.
- **Etiquetas del Lab:** "Damping · overshoot 1.5%" partía el valor "0.80" en dos líneas → etiqueta
  "Damping" a la izquierda y "0.80 · 1.5% over" a la derecha, `maxLines = 1`, `softWrap = false`.
- **HUD:** se ancló con `onSizeChanged` del dock (24 dp + 10 dp por encima) para no pisarlo en ninguna pestaña.

## Ronda 5 — Gestos

- Tap, tap fuera y swipe arriba sobre la tarjeta funcionaban; **el swipe horizontal en compacto no ciclaba**.
  Causa: `detectTapGestures` y `detectDragGestures` en dos `pointerInput` competían por el DOWN. Se sustituyó
  por un único reconocedor en bucle `awaitPillGesture` (slop 8 dp, long-press 500 ms, umbral horizontal 42 dp,
  vertical −28 dp). Verificado con "Queue demo": 76 % → música → … (`r1`…`r4`).
- Los chips seleccionados podían quedar debajo del degradado lateral → `BringIntoViewRequester` con 24 dp de
  reserva cuando el chip está seleccionado; la fila se desplaza sola al elemento activo.

## Ronda 6 — Overlay real

- `TYPE_APPLICATION_OVERLAY` + `ComposeView` con `OverlayViewOwner` (lifecycle/savedstate/viewmodel). Ventana
  Tight de 140×72 dp en compacto y Fullscreen en expandido/alerta/dismissing; solo se llama a
  `updateViewLayout` en fronteras de estado.
- Verificado sobre el launcher: pill de carga (`11_overlay_home.png`), expansión a tarjeta completa
  (`12_overlay_expanded.png`), tap fuera → vuelve a compacto, `dumpsys battery unplug` → pulso "Unplugged"
  (`13_overlay_unplugged.png`) → pill Idle con hora real (`14_overlay_idle.png`).
- **Doble isla:** al volver a la app con el overlay activo se veían la isla demo y la del overlay superpuestas.
  Fix: `OverlayState.appVisible` (MainActivity onResume/onPause); el servicio retira la ventana mientras la
  app está delante y la readmite al salir. El dock muestra "Island live over apps · tap to stop".
- Fecha del pill Idle: `%ta` (día corto) en lugar de `%tA`; tamaño 90 dp verificado en `14_overlay_idle.png`.

## Ronda 7 — Verificación numérica del bucle

- `tools/analyze_transition.py` sobre `screenrecord` de la expansión (`expand_measurements.csv`): en el
  emulador con SwiftShader el grabador solo produce ~19 fps y captura 2–3 frames de la transición; aun así
  el bounding box salta de **150×51 px** (100×34 dp) a **516×306 px** (344×204 dp) — coincide exactamente
  con `IslandDimens` (escala 1,5 px/dp en la grabación de 540×960).
- En dispositivo físico o emulador con GPU real, el mismo script da la curva completa para afinar ζ/stiffness.
- `assembleRelease` con R8 + shrink de recursos: **953 556 bytes** (~0,95 MB).

## Ronda 8 — P1: fuentes reales (notificaciones, media, torch)

- `FloatingIslandApp` + `AppGraph` (bus `SharedFlow`, `status` `StateFlow`, `NotificationGrouper`,
  `MediaChangeDetector`, `IslandArtworkStore`/`ArtworkPalette`).
- `IslandNotificationListenerService`: filtra propias/ongoing/foreground/group-summary/transporte/media,
  agrupa por paquete, prefiere `EXTRA_BIG_TEXT`, acciones directas (sin `RemoteInput`) o `Dismiss` real vía
  `cancelNotification`. `NotificationListenerService` habilitado con `cmd notification allow_listener` y
  verificado con `cmd notification post` (pulso “Cat · Shell” → tarjeta “Cat Shell · 2 / Hello where is my
  food” → Dismiss → `dumpsys notification` sin records de `com.android.shell`; capturas 15, 16, 16b).
- `MediaSessionSource` (poll 500 ms, `MediaChangeDetector` limita a 1 tick/s, artwork LRU + paleta de 12×12,
  `MediaSnapshot → MusicItem`), `TorchSource` (`registerTorchCallback`, sin permiso de cámara).
- Overlay: colección de `AppGraph.events`, mapeo a `Show/Update/Remove/Pulse`; la carga pasa a ser
  **transitoria** (~4,2 s: pulso → tarjeta → `Remove`) para que notificaciones/música en cola surjan solas.
  Bugs del bucle: el primer `clearChargingIfDue` llegaba 350 ms antes del vencimiento y no se reprogramaba →
  se alineó `pulseDelay + alertHold + 350` con `delay(alertHold + 500)`; el Idle caía a la hora demo `9:41`
  tras Dismiss → `updateIdleClock()` al entrar en `Compact(Idle)`; `EXTRA_BIG_TEXT` preferido si es más largo.
- `Live` tab (3ª pestaña, `SegmentedTabs` pasa a 3): Notification access (Granted · listener connected +
  botón Enable → `ACTION_NOTIFICATION_LISTENER_SETTINGS`), Media session, Flashlight, Notifications seen.
- Tests nuevos de app: `NotificationGrouperTest` (9) y `MediaChangeDetectorTest` (6) → 54 tests.

## Ronda 9 — P2.1: Quick controls, Volume y Transfer

- Core: nuevos `QuickControlsItem` (rank 26), `VolumeItem` (24), `TransferItem` (40/41); tokens de
  geometría (compactos 92/96/104 dp, alturas 196/156/148 dp); `NewCardsTest` (5) → 44 tests core.
- Pills: 3 mini burbujas de estado (Controls), burbuja + % / “Muted” (Volume), burbuja + % / Paused / Done +
  micro-barra de progreso (Transfer).
- Tarjetas: grid 3×2 con tiles de 42 dp + badge de activos (Quick controls); cabecera + mute 38 dp +
  `WaveSlider` con amplitud ligada al nivel (Volume); cabecera + pausa/cerrar + % grande + speed·ETA + barra
  degradada con spring (Transfer). Callbacks nuevos en `IslandCallbacks` y wiring en `DemoState`/`DemoScreen`
  (ticker de transfer: +0,6 %/s, ETA, pulso al completar; en la verificación se pausó al 82 % y se canceló
  con × → Idle).
- Capturas nuevas: `17_quick_controls.png` (Torch activado: “3 active”), `18_volume.png`,
  `18b_volume_muted.png` (cabecera ámbar “Muted”, onda gris), `19_transfer.png`,
  `19b_transfer_paused.png`. Sin regresiones visuales en Demo/Lab/Live/overlay.

## Ronda 10 — P2.2: pila de tarjetas + Barcode, Notes, Navigation, App search

- Core: `PromoteQueued(index)` + reducer (la activa antigua pasa al frente de la cola; Idle no se encola;
  índices inválidos/no-Expanded no-op); nuevos `BarcodeItem` (rank 27), `NotesItem`/`NoteEntry` (55),
  `NavigationItem` (10), `AppShortcut`/`AppSearchItem` (56); dimens (98/164, 92/212, 100/152, 96/176) y
  `stackExtraHeight(n) = 6 + 46n + 6(n−1) + 6`; `P22Test` (8) → 52 tests core.
- App: `IslandStack.kt` (mini-tarjeta 46 dp con icono circular 28 dp, título/sub y chevron; summary por
  tipo), `IslandCardsExtra.kt` (barcode vectorial, checklist en panel menta, navegación, app search),
  pills nuevas, `IslandStageController.stackExtra` + `animateStackExtra`/`animateExpandedHeight`,
  `IslandStage` incluye la cola en `visualKey`, pinta la pila bajo la tarjeta y suma `stackExtra` a la
  altura del shell y al drag; callbacks `onNoteToggle`/`onAppLaunch`; Lab con 3 botones Replay/Queue/Stack;
  chips Barcode/Notes/Nav/Search.
- **Bucle:** la pila inicial (mini 56 dp, gap 8) solapaba el dock de Lab ~11 dp → mini 46 dp, gaps 6 dp y
  se quitó la fila de labels del slider del Lab (ahora la pila de 3 tarjetas deja ~33 dp libres). Tests
  iniciales de `shortCode`/`doneCount`/`stackExtraHeight` mal calculados → corregidos.
- Capturas: `20_stack.png`, `20b_stack_promoted.png`, `21_barcode.png`, `22_notes.png`,
  `22b_notes_toggled.png` (3/4), `23_navigation.png`, `24_app_search.png`, `24b_search_launch.png`.
  Verificado por adb: Stack en Lab, tap en mini-tarjeta Music → promovida, swipe arriba → pill compacto,
  toggle Butter → 3/4, cerrar Nav → Idle, tap Music en App search → pulso “Opening Music…”.

## Ronda 11 — P3: Ajustes (Material 3 + DataStore) y Quick controls reales

- `data/IslandSettings.kt` (modelo puro con defaults, clamping y etiquetas) + `data/SettingsRepository.kt`
  (DataStore Preferences `island_settings`, StateFlow optimista, `update {}` persistiendo en IO).
- `FloatingIslandTheme` lee `AppGraph.settings`: `dynamicDarkColorScheme` en API ≥ 31 si dynamic color está
  activo; si no, esquema oscuro derivado de la paleta; provee `LocalIslandPalette` (consumido por
  `DockButton`, `GlassSwitch`, `ToggleChip`) y `LocalIslandSettings`.
- `DemoDock`: fila de cabecera con pestañas + botón engranaje → `IslandSettingsSheet` (ModalBottomSheet
  Material 3 con Switch, Slider, FilterChip, Button). `DemoScreen` aplica offset, velocidad (× slow-mo),
  auto-colapso con duración, hápticos y `LocalIslandSettings` para `IdleCard` (estilos Both/Clock/Weather).
- Quick controls reales: `handleSystemQuickAction` → `Settings.Panel.ACTION_INTERNET_CONNECTIVITY` para
  Wi‑Fi/Avión, ajustes de Bluetooth/DND, y `AppGraph.toggleTorch()` → `CameraManager.setTorchMode`.
  Verificado: panel “Internet” real del sistema abierto desde el tile Wi‑Fi (captura
  `28_quick_controls_panel.png`); logcat `CameraService: Torch for camera id 1 turned on for client PID` y
  Live tab “Flashlight On · detected by the camera service” (captura `28b_quick_controls_torch.png`).
- Persistencia: tras cambiar a Violet + Weather + offset 16 dp + auto-colapso ON, `force-stop` y relanzar,
  el sheet muestra los mismos valores (captura `27_settings_persisted.png`);
  `run-as … ls files/datastore` → `island_settings.preferences_pb` (235 B).
- Auto-colapso observado en vivo: al volver del panel del sistema la tarjeta Controls ya estaba colapsada
  al pill (7 s). El pill compacto de Controls muestra las 3 mini-burbujas Wi‑Fi/Bluetooth/DND.
- Tests nuevos `IslandSettingsTest` (5) → app 20 + core 52 = **72 tests**.
- Capturas nuevas: `25_settings_sheet.png`, `25b_settings_behaviour.png`, `26_settings_applied.png`,
  `27_settings_persisted.png`, `28_quick_controls_panel.png`, `28b_quick_controls_torch.png`.

## Ronda 12 — P4: overlay por accesibilidad, lock screen, rotación

- Refactor: `IslandOverlaySession` extraído de `IslandOverlayService` (que queda como envoltorio fino).
  `IslandAccessibilityService` usa la misma sesión con `TYPE_ACCESSIBILITY_OVERLAY` +
  `FLAG_SHOW_WHEN_LOCKED`, XML de servicio de accesibilidad y `OverlayState` ampliado
  (`accessibilityRunning`, `accessibilityOverlayEnabled`, `isAccessibilityEnabled`, `useAccessibility`).
- **Región táctil**: proxy de `ViewTreeObserver$OnComputeInternalInsetsListener` por reflexión
  (`TOUCHABLE_INSETS_REGION`). En API 34 con targetSdk 35 el campo `touchableRegion` es hidden API
  `max-target-r` → **denied**; el código registra `internal insets reflection unavailable, using window
  resize fallback` y `touchable region installed=false (windowType=2032)`, y usa el fallback
  Tight/Fullscreen. Documentado como N17.
- Ajustes: `OverlayEngine` (Auto/System/Accessibility) en DataStore + sección OVERLAY del sheet con estado
  “Accessibility overlay detected · in use” y botón Enable (`ACTION_ACCESSIBILITY_SETTINGS`).
- Verificación: servicio habilitado por adb; overlay Idle sobre launcher (30); tap en Chrome del launcher
  abre Chrome (`mCurrentFocus=…Chrome…FirstRunActivity`) con la isla encima (31); tarjeta Idle Weather
  expandida sobre Chrome (31b); PIN temporal → isla visible sobre keyguard (`mDreamingLockscreen=true`, 32);
  `user_rotation=1` → isla recolocada en landscape (33); ajustes (29); botón activo del dock (34), stop →
  Home sin isla, start → isla de vuelta; regresión del motor System sin accesibilidad (34b).
- Bug del bucle: `OverlayState.stop()` desactivaba siempre `accessibilityOverlayEnabled` → ahora solo si la
  accesibilidad es el backend en uso (un stop del motor System dejaba oculto el overlay de accesibilidad).
- Capturas nuevas: `29_accessibility_settings.png`, `30_accessibility_overlay_home.png`,
  `31_accessibility_passthrough.png`, `31b_accessibility_expanded_chrome.png`,
  `32_accessibility_lockscreen.png`, `33_accessibility_landscape.png`, `34_app_overlay_active.png`,
  `34b_system_overlay_regression.png`.

## Ronda 13 — P5.1: Baseline Profile, goldens instrumentados y medición en emulador

- **Build `benchmark`**: `initWith(release)`, `signingConfig = debug`, `isDebuggable = false`,
  `matchingFallbacks += release` → `app-benchmark.apk` **1 629 808 B**.
- **Baseline Profile**: `tools/generate_baseline_profile.py` extrae las clases Kotlin de `:app` y
  `:island-core` → `app/src/main/baseline-prof.txt` con **93 reglas** (43 + 50; clases internas incluidas,
  primeras versiones del script generaban nombres erróneos como `Keys`/`OverlayConfig` por no distinguir
  líneas de continuación → corregido). `androidx.profileinstaller:profileinstaller:1.4.0` añadido; AGP
  empaqueta `assets/dexopt/baseline.prof` (3 546 B release · 3 548 B benchmark) y `baseline.profm` (462 B).
- **Goldens**: `app/src/androidTest/.../golden/GoldenScreenshotTest.kt` con Compose `ui-test-junit4`
  (añadido `androidTestImplementation` de `ui-test-junit4`, `androidx.test.ext:junit` y `runner`):
  14 casos estáticos a `Density(3f)` (4 pills + 10 tarjetas), escritos a `files/goldens` en modo
  `recordGoldens=true`. Bug del bucle: `goldens/*.png` dentro del KDoc abría un comentario anidado en
  Kotlin (`Unclosed comment`) → texto cambiado. AGP desinstala la app al terminar
  `connectedDebugAndroidTest`, así que el regrabado fiable es `am instrument -e recordGoldens true` +
  `adb pull` + rebuild del APK de test; el flujo quedó documentado en el KDoc y en README.
  Verificación: **14/14 con `meanAbsDiff=0.000`** (umbral 2,5/255) y `:app:connectedDebugAndroidTest` en
  verde.
- **Medición** (`tools/perf_suite.py` + `tools/frame_stats.py` → `docs/measurements/perf_emulator.md/.json`):
  entorno `sdk_gphone64_x86_64` API 34 user/release-keys, 1080×1920 @ 480 dpi, QEMU `ranchu`,
  `ro.hardware.egl=emulation` (GPU por software), refresco 60 Hz.
  - Arranque en frío (`am start -W`, 3 runs tras warm-up): 1405 / 1352 / 1354 ms → **mediana 1354 ms**
    (WaitTime 1358 ms).
  - Frames (6 ciclos expandir/colapsar con el botón Demo, ~0,95 s entre toggles): 291 frames, 273 janky
    (93,81 %), p50/p90/p95/p99 = 89 / 113 / 117 / 650 ms, 269 vsync perdidos; `framestats` (119 válidos de
    un buffer circular de 120): total p50 124,4 / p99 163,0 ms, UI p50 34,8 ms, render p50 89,8 ms.
    `frame_stats.py` detecta por rango el intervalo de frame porque Android 14 intercambia
    `FrameInterval`/`FrameStartTime` entre header y datos.
  - `screenrecord` 540×960 + `analyze_transition.py`: 181 frames a **20,04 fps** (límite del emulador),
    181/181 con cápsula detectada, pico 516×306 px (= 344×204 dp, coincide con tokens), caja final
    [195, 18, 150, 51].
- **Lectura**: línea base reproducible del emulador; no valida 60/120 fps en hardware. P5.2 (Macrobenchmark
  oficial con `BaselineProfileRule` method-level + dispositivo físico/CI) queda pendiente.
- **Artefactos nuevos**: `app/src/androidTest/assets/goldens/*.png` (14), `docs/measurements/perf_emulator.md`,
  `perf_emulator.json`, `perf_gfxinfo_raw.txt`, `transition_benchmark.csv/.log/_sheet.jpg`.

## Ronda 14 — P5.2: Macrobenchmark y medición en teléfono físico (Nothing A065, Android 16)

- **Dispositivo:** Nothing `A065` (`Pong`), Android 16 API 36, `user`/release-keys, sin root,
  1080×2412 @ 420 dpi, 8 núcleos (2 995 MHz), 11.8 GB, Adreno. Panel 60/90/120 Hz; con la app en
  primer plano `dumpsys display` → `mActiveRenderFrameRate=90.0` (launcher sí 120).
- **Módulo `:benchmark`** (`com.android.test`, `targetProjectPath=":app"`, build `benchmark` debuggable
  propio) + `<profileable android:shell="true"/>` en `:app`; `benchmark-macro-junit4:1.5.0` +
  `uiautomator:2.3.0`. Con 1.3.3 los 3 tests fallaban en API 36 (`Unable to confirm activity launch
  completion … gfxinfo framestats`); 1.5.0 los pasa (3/3, 3m 04s, `ANDROID_SERIAL=215e4698`).
- **StartupBenchmark** (`StartupTimingMetric`, COLD, 5 iter., mediana): `None` **311,2 ms** vs
  `Partial(UseIfAvailable, warmup=3)` **273,7 ms** → baseline profile **−37,6 ms (−12,1 %)**.
- **IslandAnimationBenchmark** (`FrameTimingMetric`, WARM, 5×3 ciclos Expand/Collapse con UiAutomator):
  `frameDurationCpuMs` P50/P90/P95/P99 = 13,69 / 15,68 / 16,57 / 18,97 ms; `frameOverrunMs` =
  +6,88 / +7,37 / +7,58 / +9,79 ms; `frameCount` mediana 680. Todos los frames con overrun positivo →
  con UiAutomator+Perfetto no sostiene 120 fps.
- **`perf_suite.py` en el teléfono** (ampliado con `--serial`, `--expand-button`, `--name`,
  `--skip-rotation-lock`, `--record-size auto` = mitad de pantalla, y `svc power stayon false` al
  final): arranque en frío 173/171/165 ms → **mediana 171 ms**; `gfxinfo` 6 ciclos → 1 153 frames,
  **4 janky (0,35 %)**, 0 missed vsync, refresco **89,8 Hz**; `framestats` (118 válidos): total p50
  17,74 ms, UI p50 2,75 ms, render p50 15,17 ms; `screenrecord` 540×1206 → 806 frames a **89,8 fps**,
  806/806 detectados, pico 524×270 px (= 395×204 dp), caja final [205, 16, 131, 44].
- **Lectura:** uso real (taps `adb`) = 90 fps casi perfectos; 120 Hz no se alcanza por política del
  sistema; coste continuo del Demo = `ApricotDuskWallpaper` + `LiveWaveform`/equalizer → **N18**.
  `BaselineProfileRule` method-level bloqueado en build `user` → **N19**. Plegables sin hardware.
- **Artefactos:** `docs/measurements/macrobenchmark_phone.md/.json`, `docs/measurements/perf_phone.md/.json`,
  `perf_phone_gfxinfo_raw.txt`, `transition_perf_phone.csv/.log/_sheet.jpg`,
  `docs/screenshots/35_phone_demo.png`.

## Ronda 15 — P6: ajuste de la "bolita" de la cámara frontal (cápsula con hueco y alas)

- **Petición directa:** ajuste de ancho × alto de la "bolita" (cutout de cámara frontal) para encajar el
  marco real y mostrar la info a los lados sin tapar la cámara (batería, mensajes…).
- **Ajustes/DataStore:** `IslandSettings(cameraHoleEnabled = true, cameraHoleWidthDp = 22, cameraHoleHeightDp = 22)`
  con rangos 10–48 / 10–30 dp y normalización; claves `camera_hole_enabled`, `camera_hole_width_dp`,
  `camera_hole_height_dp`.
- **Geometría (`IslandDimens`):** `CAMERA_HOLE_TOP 17`, `EDGE_PAD 9`, `WING_WIDTH 42`,
  `CLEARANCE 4`, `EXTRA_WIDTH 110`, `CARD_GAP 6`; `compactWidthWithHole` (132 dp con 22), `alertWidthWithHole`
  (alas simétricas), `holeLeftInCapsule`, `cardHoleCrown` (34 dp con 22), `expandedHeightWithHole`,
  `clampHoleWidth/Height`.
- **Renderer nuevo `IslandHolePill.kt`:** `IslandHolePillContent` (ala izquierda glifo | hueco | ala
  derecha valor), `IslandHoleAlertPillContent` (icono izquierda, título derecha), `CameraHoleLens`
  (lente simulada con óptica concéntrica y guías opcionales). Alas por tarjeta implementadas para los
  14 tipos; Notificación muestra `1 msg`/`N msgs` (se descartó el nombre de app porque se truncaba a
  "Messa…").
- **`IslandStage`:** lee `LocalIslandSettings`; `compactWidthFor`/`alertWidthFor`/`expandedHeightFor`;
  en compacto pinta `IslandHolePillContent` (o alerta con hueco); la tarjeta expandida se desplaza
  `cardHoleCrown` bajo una corona negra con esquinas superiores de 26 dp; stack desplazado; el
  `LaunchedEffect` incluye `holeEnabled/holeWidthDp/holeHeightDp` para re-animar al calibrar. Con
  `cameraHoleEnabled=false` el renderer queda idéntico al anterior (14 goldens base sin cambios).
- **Idle + batería:** `IdleItem.batteryPercent: Int? = null`; overlay `handleBattery` copia el nivel
  real a `idle`; Demo usa 76 %. Ala derecha del Idle = icono de batería + `76%` (verde/ámbar si ≤20 %).
- **Demo/preview:** `CameraHoleLens` en `topOffset + 17 − alto/2` encima de todo; en el sheet, preview
  vivo con `IdleItem("9:41", batteryPercent = 76)` y guías + dos sliders (paso 0,5 dp) + Reset.
- **Overlay:** `topMarginFor` (ancla al cutout, ignora offset vertical con hueco), `computeTouchableRect`
  con anchos con hueco, ventana Tight `max(140, holeW + 134) dp`, `applyWindowMode(force)` al cambiar
  ajustes.
- **Tests:** `CameraHoleGeometryTest` (4) → core **56**; `IslandSettingsTest` +1 → app **21** (**77
  unitarios**); goldens nuevos `hole_pill_music/charging/notification/idle/controls/transfer_paused` →
  **20** capturas, verificadas con `connectedDebugAndroidTest` en emulador API 34 y en el teléfono
  Nothing A065 API 36 (diff 0.000).
- **Verificación en emulador:** default 22×22 → `40_camera_hole_compact_default.png` (portada+ecualizador
  | lente | 2:05) y `41_camera_hole_expanded_default.png`; calibrado 36×28 con los sliders →
  `36_camera_hole_settings.png` (cápsula 146 dp, corona 37 dp, Reset), `37_camera_hole_compact_calibrated.png`,
  `38_camera_hole_expanded_calibrated.png`; alerta `Charger connected` →
  `39_camera_hole_alert.png`; Carga 97 % → `42_camera_hole_charging.png`; persistencia tras
  `force-stop` + relanzar (cápsula 146 dp y hueco oval 36×28; `island_settings.preferences_pb` 349 B).
- **Teléfono:** Nothing A065 (Android 16) con la cápsula alrededor del hueco (22×22) →
  `43_phone_camera_hole.png`, sin crashes.
- **Capturas nuevas:** `36_camera_hole_settings.png`, `37_camera_hole_compact_calibrated.png`,
  `38_camera_hole_expanded_calibrated.png`, `39_camera_hole_alert.png`,
  `40_camera_hole_compact_default.png`, `41_camera_hole_expanded_default.png`,
  `42_camera_hole_charging.png`, `43_phone_camera_hole.png`.

## Ronda 16 — P6.1: anillo verde de carga alrededor de la píldora

- **Petición directa:** línea verde animada alrededor de la píldora mientras carga, completa al 100 %,
  visible sólo mientras exista la píldora de carga.
- **Nuevo `ui/island/IslandChargingRing.kt`:** `ChargingRing(progress, radiusTravel, phaseOverride)`
  con `Canvas` superpuesto; `drawChargingRing` construye un `Path` de rectángulo redondeado (inset
  1,6 dp, radio = shell animado − inset) horario desde el centro inferior y dibuja segmentos simétricos
  `[0, len]` + `[P−len, P]` con `PathMeasure.getSegment` (`len = P/2 × progreso`): a 100 % se unen
  arriba y forman el anillo completo. 3 capas (glow 9,5 dp α0,10 + glow 5,5 dp α0,24 + núcleo verde
  2,2 dp `#66F2A2`, `StrokeCap.Round`) y brillo viajante `#EBFFF4` (2,35 dp, ventana 16 dp, 1.700 ms
  lineal) que sube por ambos lados. Progreso suavizado con `animateFloatAsState` 650 ms.
- **`IslandStage`:** `chargingRingProgress` sólo con `ChargingItem.isCharging` en
  Compact/Expanded/Alert(previous)/Dismissing(≠Hidden); en otro caso `null` y no se compone el canvas
  (cero animación fuera de carga). Fase, progreso y `radiusTravel` se leen en el lambda de dibujo → 0
  recomposiciones por frame; el anillo sigue el morphing (pill 17 dp ↔ tarjeta 36 dp) y rodea también
  la corona.
- **Verificación en emulador:** Demo Charging 76 % → anillo parcial con hueco arriba alrededor de la
  lente (`44_charging_ring_pill_76.png`); expandido 82 % → anillo contorneando corona + tarjeta
  (`45_charging_ring_card_82.png`); overlay con `dumpsys battery set ac 1` + `set level 100` → alerta
  «Charging · 100%» con **anillo completo** (`46_charging_ring_full_100.png`); tras `battery reset`,
  overlay Idle «11:52 | Full» sin anillo (`47_overlay_camera_hole_idle.png`).
- **Goldens:** `hole_pill_charging_ring_76` y `hole_pill_charging_ring_100` (fase fija con
  `phaseOverride`, progreso estático) → **22 goldens**, grabados y verificados (`OK (1 test)`).
- **Capturas nuevas:** `44_charging_ring_pill_76.png`, `45_charging_ring_card_82.png`,
  `46_charging_ring_full_100.png`, `47_overlay_camera_hole_idle.png`.

## Ronda 17 — P6.2: overlay sobre la barra de estado, deslizamiento, pila completa, anillo y tarjeta sin franja

- **Overlay sobre la barra de estado.** Reproducido en Nothing A065 (Android 16): el motor System
  (`TYPE_APPLICATION_OVERLAY`) queda debajo de la barra de estado (iconos de la barra sobre la píldora);
  `TYPE_ACCESSIBILITY_OVERLAY` (2032) queda por encima (verificado con captura en teléfono y emulador).
  Flujo Auto en `DemoScreen`: si accesibilidad no está activa, el botón abre
  `Settings.ACTION_ACCESSIBILITY_SETTINGS` (verificado: foco en
  `com.android.settings/.Settings$AccessibilitySettingsActivity`, sin arrancar FGS) y al volver
  arranca solo. System queda opt-in con textos que avisan de que va debajo de la barra; textos del
  sheet actualizados. Captura: `50_overlay_above_status_bar.png`.
- **Deslizamiento lateral.** `awaitPillGesture` con `onDrag`; la cápsula sigue al dedo ±18 dp
  (`pillDragTarget` → `animateFloatAsState` spring 1200/0.82, leído en `graphicsLayer.translationX`,
  sin recomposición) y vuelve al soltar; superar 42 dp emite `Cycle(Next/Previous)`. Verificado en Demo
  con cola: Charging 82 % → swipe izq. → Music → swipe der. → Notification.
- **Pila completa.** Eliminado `STACK_MAX_VISIBLE` (tope 2); `stackExtraHeight(n)` crece con toda la
  cola y `IslandStage` pinta todas las mini-tarjetas; `stackDemo` añade `timer` (charging activo;
  timer + music + notification en cola). Verificado en teléfono: `49_stack_all_pills.png`
  (3 mini-tarjetas bajo la tarjeta de carga al 95 %). Tests: `P22Test` y
  `CameraHoleGeometryTest` (+1, `stack shows every queued item…`).
- **Anillo de carga (nuevo sentido).** Un único arco `[P/2, P/2 + len]` con `addArc` (wrap): empieza
  en el **centro superior** y avanza horario hacia la **derecha** → abajo → izquierda → cierra en el
  centro superior desde la izquierda al 100 %. El brillo viajante recorre el arco desde el inicio.
  Verificado a 77 % (`42_camera_hole_charging.png`, `44_charging_ring_pill_76.png`), 78 % en tarjeta
  (`45_charging_ring_card.png`) y 100 % (`46`). Goldens `ring_76/100` regenerados.
- **Tarjeta full-bleed sin franja.** Eliminada la corona (`cardHoleCrown`, `offset`, clip 26 dp):
  la tarjeta llena todo el shell desde arriba y sólo su contenido se desplaza con
  `LocalCardTopInset` (CompositionLocal `0.dp` por defecto; los 14 cards suman el inset a su padding
  superior). `IslandDimens.cardHoleTopInset(h) = 17 + h/2 + 6 − 13` → 21 dp con 22 dp, 24 dp con 28;
  alto = `expandedHeight(item) + inset`; pila desplazada por `expandedHeight + inset`. Sheet: línea
  «Capsule X dp wide · card content inset Y dp». Goldens nuevos `card_music_hole_inset`,
  `card_charging_hole_inset` → **24 goldens**. Captura `41_camera_hole_expanded_default.png` y
  `new_45_ring_card` actualizadas; retiradas `38_camera_hole_expanded_calibrated.png` y
  `45_charging_ring_card_82.png`.
- **Tests/builds:** core **57** + app **21** = **78 unitarios**; `:app:connectedDebugAndroidTest` OK
  (24 goldens, diff 0.000); debug 21 256 055 B; release **1 292 535 B**.
- **Capturas nuevas/actualizadas:** `36_camera_hole_settings.png`, `41_camera_hole_expanded_default.png`,
  `42_camera_hole_charging.png`, `44_charging_ring_pill_76.png`, `45_charging_ring_card.png`,
  `49_stack_all_pills.png`, `50_overlay_above_status_bar.png`.
- **Teléfono:** probado overlay de accesibilidad sobre la barra; tras la prueba se restauró
  accesibilidad desactivada (como estaba) y la app abierta en la Demo (el botón guía a Ajustes de
  accesibilidad cuando se pulsa por primera vez).

## Ronda 18 — N1: reply inline real con RemoteInput

- **`events/ReplyKit.kt` (puro):** `ReplySpec`, `ActionCandidate`, `PlannedAction`, `planActions`
  (Reply primero + directas en orden, máx. 2; fallback Dismiss; reply-only → Reply + Dismiss),
  `replyId/directId/isReplyId/displayLabel`, `sanitizeReply` (trim + 2000), `buildResults`.
- **`AppGraph`:** `mapNotification` extrae `RemoteInput` de cada acción (result key, label como hint,
  choices, allowFreeFormInput), guarda `repliesByKey`/`pendingReplies` (`RemoteInput` + `PendingIntent` +
  spec) actualizados en posted/removed/reconnect; excepción de paquete propio solo para el tag
  `floating_island_reply_test`; `replySpec(pkg, id)`; `sendReply(pkg, id, text)` →
  `RemoteInput.addResultsToIntent` + `actionIntent.send` → emite `IslandEvent.ReplyFinished(pkg, ok)`.
  `IslandEvent.ReplyFinished`; `LiveStatus.lastReply`; `onTestReplyPosted/Received`.
- **UI:** `NotificationCard` enruta acciones `isReply` a `IslandCallbacks.onNotificationReplyAction(id)`
  (botón primario); overlay → `ReplySurface.open`. Nuevo `ui/reply/ReplyActivity` (translúcida,
  `Theme.FloatingIsland.Reply`, `taskAffinity=""`, `NEW_TASK|MULTIPLE_TASK`): scrim, hoja «Reply to Cat»
  con avatar, app, mensaje, chips de choices, `OutlinedTextField` autofoco + IME (`imePadding`),
  Cancel/Send/Back; `OverlayState.replySurface` oculta el overlay mientras está visible (`isEffectivelyHidden`
  + colector en la sesión). `IslandOverlaySession` maneja `ReplyFinished` → pulso «Reply sent» /
  «Reply failed».
- **Prueba y Live:** `events/ReplyTest.kt` publica la notificación «Cat · Hello, where is my food?» con
  acción Reply (`RemoteInput reply_text`, PendingIntent broadcast `FLAG_MUTABLE` a `ReplyTestReceiver`);
  el receptor lee `RemoteInput.getResultsFromIntent`, log `IslandReply`, guarda `lastReply` y cancela la
  notificación. Live: fila «Inline reply test» Post/Again (pide `POST_NOTIFICATIONS` en API 33+).
- **Verificación en emulador (API 34, overlay de accesibilidad):** Live → Post → Home: píldora «C \|
  1 msg»; tap → tarjeta con **Reply** y **Dismiss** (`51_reply_notification_card.png`); tap Reply →
  `START … ReplyActivity (BAL_ALLOW_VISIBLE_WINDOW)`, overlay oculto, hoja con campo + IME y «On my way»
  (`52_reply_sheet.png`); Send → `IslandReply: RemoteInput reply received: "On my way" (results=true)`,
  notificación eliminada, foco de vuelta en el launcher, overlay con pulso «Reply sent»
  (`53_reply_sent.png`) y Live «Reply received: "On my way"» (`54_live_reply_received.png`).
- **Bug del bucle:** lanzar `ReplyActivity` en la misma tarea resumía MainActivity al terminar
  (`appVisible=true`, sin pulso) → `taskAffinity=""` + `MULTIPLE_TASK` corrigen el retorno a la pantalla
  anterior.
- **Tests/builds:** `ReplyKitTest` (7) → core **57** + app **28** = **85 unitarios**; 24 goldens OK
  (`connectedDebugAndroidTest`, emulador); debug 21 256 055 B; release R8 **1 448 731 B**.
- **Capturas nuevas:** `51_reply_notification_card.png`, `52_reply_sheet.png`, `53_reply_sent.png`,
  `54_live_reply_received.png`.

## Ronda 19 — N12: volumen real del sistema con AudioManager

- **`events/VolumeKit.kt` (puro):** `levelFromIndex` / `indexFromLevel` (round half-up, clamp),
  `isMuted(index, systemMute)`, `toggleMute(current, lastAudible, max)` (guarda al silenciar, restaura
  al reactivar, fallback `max/2`), `percentLabel` y `VolumeEchoGuard` (ventana 250 ms).
- **`events/VolumeSource.kt`:** AudioManager `STREAM_MUSIC` (índice, máximo, `isStreamMute`, etiqueta de
  salida por `getDevices`), receiver `VOLUME_CHANGED_ACTION` / `STREAM_MUTE_CHANGED_ACTION` (constantes
  ocultas → literales, `RECEIVER_EXPORTED`) + `ContentObserver` sobre `Settings.System` (`volume_music*`);
  solo stream de medios; `refreshFromSystem(external)` con dedupe + guard anti-eco; `setLevel(level)`
  (ADJUST_UNMUTE si hace falta + `setStreamVolume`), `toggleMute()` y relectura real.
- **`AppGraph`:** `volume: StateFlow<VolumeItem>`, `setVolumeLevel`, `toggleVolumeMute`,
  `IslandEvent.VolumeChanged(item)` externo, refresco silencioso en `resync()`; manifest
  `MODIFY_AUDIO_SETTINGS`.
- **Overlay:** `VolumeChanged` → `Show(VolumeItem)` + `scheduleVolumeHide(4.200 ms)` (supera los ~3 s del
  panel del sistema); tarjeta expandida cancela el auto-ocultado y permanece abierta; al colapsar se
  reprograma; `scheduleVolumeHide` solo borra en `Compact(VolumeItem)`. Callbacks del card →
  `graph.setVolumeLevel/toggleVolumeMute` + `Update`. HUD compacto con alas: icono | «60%».
- **Demo/Live:** chip Volume y tarjeta usan `graph.volume` (`DemoState.syncVolume`); callbacks reales.
  Live: fila «Media volume» (33% · Phone speaker / Muted).
- **Verificación en emulador (API 34):** Live 33% = índice real 5/15 (`55_live_volume.png`); slider
  33%→80% → 12/15; mute → 0 y tarjeta «Muted», unmute → 5; 2× `KEYCODE_VOLUME_DOWN` con la app delante
  → 12→10 y tarjeta Demo actualizada a 67% (`58b_volume_keys_demo.png`); overlay: cambio externo
  (9/15 = 60%) + Home → HUD «60%» (`56_volume_hud_overlay.png`), tap → tarjeta expandida
  (`57_volume_card_overlay.png`), mute → 0 «Muted» (`59_volume_card_muted_overlay.png`), unmute → 9,
  colapsar y auto-ocultar → Idle «hora | Full». Nota: en Home del emulador las teclas de volumen se
  enrutan por `MediaSessionService` al launcher y no cambian el stream; el cambio externo se provocó
  con la app delante + Home.
- **Tests/builds:** `VolumeKitTest` (5) → core **57** + app **33** = **90 unitarios**; 24 goldens OK;
  debug 21 256 055 B; release R8 **1 448 771 B**.
- **Capturas nuevas:** `55_live_volume.png`, `56_volume_hud_overlay.png`, `57_volume_card_overlay.png`,
  `58_volume_card_demo.png`, `58b_volume_keys_demo.png`, `59_volume_card_muted_overlay.png`.

## Ronda 20 — Ajuste visual de píldoras compactas (pedido directo)

- **Geometría más compacta (`IslandDimens`):** `CAMERA_HOLE_EDGE_PAD 9→8`, `CAMERA_HOLE_WING_WIDTH
  42→34`, `CAMERA_HOLE_CLEARANCE 4→3`, `CAMERA_HOLE_EXTRA_WIDTH = 2×(8+34+3) = 90` (antes 110);
  `compactWidthWithHole(item, hole) = clamp(hole) + 90` uniforme para los 14 ítems → **112 dp** con
  hueco 22 (antes 132–158 dp). `CameraHoleGeometryTest` actualizado (EXTRA 90, alas 34, 112 dp).
- **Píldora normal (Idle):** ala derecha sólo porcentaje real (`"$battery%"`), sin icono `BatteryFull`
  y sin «Full»; caben «100%» y la hora en 34 dp (`61_pill_idle_overlay.png`, «1:09 | 100%»).
- **Música:** ala izquierda `ArtworkThumb` 24 dp, ala derecha `EqualizerBars` 3 barras; fuera el tiempo.
  `MusicPill` sin hueco: portada izquierda + ecualizador derecha.
- **Fondo negro plano:** `IslandColors.CapsulePill = #000000`; `IslandStage` dibuja el shell compacto con
  `lerp(CapsulePill, Capsule, effectiveTravel())` y multiplica el sheen (0.085) y el borde (0.11) por
  `effectiveRadiusTravel()` → sin reflejo en píldora, se conservan al expandir la tarjeta.
- **Sin punto de cámara:** eliminado `CameraHoleLens` de `IslandHolePill.kt`, `DemoScreen`,
  `IslandSettingsSheet` y `GoldenScreenshotTest`; preview y Demo muestran el hueco libre.
- **Goldens:** 24 regenerados (`recordGoldens=true`) y verificados (`connectedDebugAndroidTest` OK);
  `hole_pill_*` a 112 dp sobre `Color.Black` sin lente, `pill_music_paused` con eq a la derecha.
- **Tests/builds:** 90 unitarios OK (57 + 33); 24 goldens OK; debug 21 256 055 B; release R8
  **1 448 771 B**.
- **Verificación en emulador (API 34):** `60_pill_music_compact.png` (Demo Music 112 dp portada |
  ecualizador), `61_pill_idle_overlay.png` (overlay Idle sin icono ni punto), `62_settings_hole_preview.png`
  (preview ajustes 112 dp sin lente). Teléfono físico no conectado en esta ronda.

## Ronda 21 — Tarjeta del tiempo real y primer menú con opciones on/off

- **Tiempo con la app del teléfono:** `WeatherKit.kt` (puro: detección de fuentes —paquetes conocidos
  Google/Pixel Weather, Nothing, Samsung, Xiaomi, OnePlus/OPPO, Huawei/Honor, vivo, Motorola, LG,
  Weather Channel, AccuWeather, shell de pruebas— o paquete/etiqueta con weather/tiempo/meteo/clima;
  parseo de temperatura °C/°F, condición multilingüe → tono + etiqueta inglesa, H/L, sensación, humedad,
  viento km/h-mph-m/s, UV + etiqueta y ubicación; `applyToIdle`; `greetingForHour`; 9 tests
  `WeatherKitTest`), `WeatherSource.kt` (`WeatherSource` con dedupe y `openWeatherApp` por paquete fuente,
  paquetes conocidos o escaneo de actividades launcher; `<queries>` en manifest), `AppGraph.weather` +
  `feedWeather` en `onNotificationPosted` y sobre notificaciones activas al conectar (incluye ongoing) +
  `WeatherChanged` + `LiveStatus.weather*`; overlay aplica a `idle` y actualiza saludo con la hora real;
  Demo sincroniza con `syncWeather`. Log `IslandWeather`.
- **Tarjeta del tiempo (`IdleCard`):** rediseño con `WeatherTone` (paletas y glifos propios: sol/halo,
  nubes, lluvia, copos, niebla, tormenta), chip de tiempo clicable con icono + «temp condición» +
  `OpenInNew` que abre la app del tiempo (o pulso «No weather app found»), píldoras oscuras con borde,
  rango H/L a la derecha, saludo dinámico + ubicación, estadísticas reales UV/Wind/Humidity y estilo
  Weather con «Feels like» + «via app». `IdleItem` amplía campos con defaults.
- **Primer menú (`DemoControls`):** FlowRow de 14 `ToggleChip` (estilo Lab, 30 dp, 4 filas) con estado
  activo/cola desde `presentOptionKeys()`; `DemoState.toggleOption` hace `Show`/`Remove` por opción
  (multiactivo con prioridades/cola), Idle limpia y enfoca Idle o `Hide`; se conservan Expand/Pulse/Hide
  y Launch. `LiveControls` con `heightIn(260.dp)` + scroll vertical y nuevas filas **Weather** (real +
  Open) y **Weather test** (`WeatherTest`: Madrid 24° Partly cloudy / London 14° Rain / Reykjavík 2° Snow).
- **Verificación en emulador (API 34):**
  - Menú inicial con toggles y Music activo `63_demo_menu_options.png`; multiactivo Charging+Torch con
    Music desactivado `64_demo_multi_toggle.png`; Idle exclusivo y tarjeta expandida.
  - `adb shell cmd notification post -S bigtext -t Madrid … '18° Clear · Madrid …'` y `'24° Partly
    cloudy · Madrid …'` desde `com.android.shell` → logcat `IslandWeather: Weather updated from
    com.android.shell: …`; Demo actualiza la tarjeta Idle en vivo (24°, H27 L15, siente 25°, UV 5
    Moderate, viento 11 km/h, humedad 48 %) → `65_demo_idle_weather.png`; overlay Home + tap en píldora
    Idle muestra 18° Clear · Madrid, H21 L10, UV 3 Moderate, viento 7 km/h, humedad 52 % →
    `66_idle_weather_overlay.png`; tap en el chip abrió `com.google.android.googlequicksearchbox/
    .SearchActivity` (app del tiempo del emulador); probado también el preset Rain (14° Rain · London,
    H16 L9, UV 2 Low, viento 18, humedad 82 %) y Live con Weather/Weather test
    → `67_live_weather.png`.
- **Tests/builds:** core **57** + app **42** (**99 unitarios**, +9 WeatherKitTest); 24 goldens
  regenerados y verificados (`connectedDebugAndroidTest` OK); debug 21 256 055 B; release R8
  **1 465 603 B** (~1,47 MB, +16,8 KB). Teléfono físico no conectado en esta ronda.
- **Capturas nuevas:** `63_demo_menu_options.png`, `64_demo_multi_toggle.png`,
  `65_demo_idle_weather.png`, `66_idle_weather_overlay.png`, `67_live_weather.png`.

## Ronda 22 — Píldora de carga persistente mientras el móvil está enchufado

- **Reporte:** «Estoy cargando el móvil y no aparece la píldora de cargando». Causa: el overlay
  borraba la píldora de Carga ~3 s después del pulso (`clearChargingIfDue`/`chargingStageUntil`) y
  volvía a Idle aunque siguiera enchufado.
- **Fix (`IslandOverlaySession`):** eliminado el borrado temporizado; tras la alerta «Charging · X%»
  el reducer vuelve a `previous = ChargingItem` y la píldora de Carga permanece con el anillo verde
  creciendo según %. `showLive(item)` usa `Focus(item)` cuando Carga está activa en Compact/Expanded
  (media/notificación/torch/volumen no quedan encolados detrás del rank 20); el colector restaura
  `Show(charging)` al caer a `Compact(Idle)` con cola vacía (vuelve tras descartar el evento o el HUD;
  no tras Hide manual ni al desenchufar). Porcentaje de Carga a 12 sp Bold para que «100%» quepa
  (antes «10…»).
- **Verificación:** emulador API 34 con batería simulada (usb 0 → Idle; usb 1 → pulso y a los 4,3 s
  Carga persistente «100%» con anillo → `68_charging_persistent.png`; notificación encima y vuelta a
  Carga al desaparecer el listener). Teléfono Nothing A065 `215e4698` (USB, 56 %): píldora de Carga
  persistente «⚡ 56%» con arco verde parcial visible sobre la pantalla de bloqueo.
- **Tests/builds:** 99 tests OK (57 + 42); 24 goldens regenerados y verificados
  (`connectedDebugAndroidTest` OK; `hole_pill_charging_ring_100.png` con «100%»); debug
  21 256 055 B; release R8 **1 465 603 B**; captura `68_charging_persistent.png`.

## Ronda 23 — Acciones reales, deslizamiento, anti-parpadeo y nueva página principal

- **Acciones reales de música:** `MediaSessionSource` guarda el `MediaController` activo y expone
  `togglePlayPause`, `skipNext`, `skipPrevious`, `seekTo`, `toggleShuffle`, `cycleRepeat` (estado
  local de shuffle/repeat 0/1/2 en `MediaSnapshot`/`MusicItem`; play/pausa, prev/next y seek son
  llamadas reales al transporte). `MusicCard` conecta Shuffle/Prev/Play/Next/Repeat + slider;
  `MediaChangeDetector` compara shuffle/repeat. Nuevo `MediaTest` (MediaSession real con 3 pistas y
  logs `IslandMedia`) + fila Live **Media test**.
- **Linterna real:** `TorchSource.setTorch(on, brightness)` usa
  `turnOnTorchWithStrengthLevel` en API 33+ con `TorchKit` y `setTorchMode` como base; `AppGraph`
  añade `setTorchBrightness`, `LiveStatus.torchBrightness` y `TorchChanged(on,brightness)`; overlay
  conecta `onPowerToggle`/`onBrightness`.
- **Resto de botones:** `QuickActions.handle` (panel Internet, Bluetooth, DND, torch) y
  `QuickActions.launchShortcut` (navegador, mapas, música, galería, notas reales; `<queries>`);
  overlay conecta recording, timer, transfer, notes, notificaciones, volumen, tiempo y dismiss.
  Auditoría de `ui/island`: sin `onClick = {}`.
- **Deslizamiento:** `COMPACT_SWIPE_DP 42 → 30 dp`; verificado en Demo (Charging→Torch) y en overlay
  con notificaciones reales (`GateApp · Shell` ↔ `Cat · 1 msg`).
- **Anti-parpadeo:** reproducido con screenrecord (el buffer Tight se dibujaba un frame en (0,0) sobre
  la parte izquierda de la barra al cambiar a Fullscreen). `applyWindowMode` oculta la vista durante
  el frame de relayout y la muestra en `view.post`; vídeo de 10 ciclos (318 frames) sin frame de
  píldora a la izquierda.
- **Página principal:** nueva `HomeScreen` (página Material normal) como entrada de `MainActivity`
  con estado del overlay, botón activar/detener, accesos a Accesibilidad/Notificaciones, 10 switches
  persistidos (carga, aviso carga completa, aviso batería baja, música, linterna, notificaciones,
  volumen, tiempo, navegador, navegación), tarjeta **Pruebas** → `DemoScreen(onBack)` con flecha en el
  dock y `BackHandler`, y acceso a ajustes de apariencia/cámara. `PillPolicy` + `pruneDisabled` +
  `graph.resync` aplican los switches en vivo; `BatteryAlertTracker` dispara «Fully charged» (100 %)
  y «Low battery · X%» (≤15 % sin enchufar) con re-armado.
- **Tests/builds:** core **57** + app **54** = **111 unitarios** (`PillPolicyTest` 4,
  `BatteryAlertKitTest` 5, `TorchKitTest` 2, `MediaChangeDetectorTest` +1, defaults en
  `IslandSettingsTest`); 24 goldens OK; debug **21 256 114 B**; release R8 **1 482 139 B**.
- **Verificación en emulador (API 34):** Home y switches (`69`,`70`), Demo con volver (`71`),
  MediaTest real con logcat `IslandMedia` (`onPause`, `onSkipToNext -> Skyline`, `onSkipToPrevious ->
  Midnight Drive`, `onSeekTo 140649 ms`, `onPlay`) y tarjetas (`72`,`73`), swipe overlay (`74`,`75`),
  alertas Full/Low (`76`,`77`), gating de carga/notificaciones y persistencia de switches; vídeo de
  10 ciclos sin parpadeo izquierdo. Teléfono físico no conectado y emulador sin flash físico.
- **Capturas nuevas:** `69_home_main.png`, `70_home_features.png`, `71_demo_from_home.png`,
  `72_media_card_overlay.png`, `73_media_controls_active.png`, `74_pill_swipe_a.png`,
  `75_pill_swipe_b.png`, `76_full_charge_alert.png`, `77_low_battery_alert.png`.

## Estado final (tras ronda 23)

- `:island-core:test` → 57 tests OK · `:app:testDebugUnitTest` → 54 tests OK (**111 unitarios**) ·
  `:app:connectedDebugAndroidTest` OK (1 test, **24 goldens** con diff 0.000) ·
  `:benchmark:connectedBenchmarkAndroidTest` OK en el teléfono (P5.2, ronda 9).
- `:app:assembleDebug` (21 256 114 B) y `:app:assembleRelease` (**1 482 139 B**) OK.
- Capturas finales 01–47 y 49–77 en `docs/screenshots/` + 24 goldens en `app/src/androidTest/assets/goldens/`.

## Ronda 24 - Ronda 19: correcciones reales del overlay (acciones, swipe, anti-parpadeo, Home normal y linterna)

Tras el reporte del usuario («las acciones del widget no funcionan… la linterna… no puedo deslizar entre píldoras… parpadeo en la
parte izquierda… la ventana principal debe ser una página normal… elegir qué píldoras usar… deben funcionar todos los botones»),
se reprodujeron y corrigieron bugs reales que la ronda 18 no cubría:

- **Temporizadores (`IslandCoordinator.scheduleTimers`):** el timer se reiniciaba en cada cambio de payload; con música sonando
  (snapshot cada 1 s) los pulsos `Alert` y el auto-colapso no caducaban nunca. Ahora el timer tiene clave (`alert:…` / `collapse:key:ms`)
  y los refrescos del mismo ítem no lo reinician.
- **Carga persistente (`showLive` + `IslandIntent.FocusKeeping`):** durante un `Alert` se hacía `Remove(charging)`; el tick de música lo
  borraba y no volvía. Nuevo intent `FocusKeeping` (reducer + 3 tests): el ítem nuevo pasa al frente y el anterior queda en la cola.
  `showLive` nunca elimina la carga.
- **Foco estable (`showLive`):** si el ítem ya está en escena (activo/previous/cola/Dismissing) se envía `Update`; el tick de música ya no
  devuelve la píldora a música tras deslizar.
- **Reducer `Show`:** al promover un ítem que estaba en la cola se elimina su copia antigua (sin duplicados) + test.
- **Anti-parpadeo (`applyWindowMode`):** `View.INVISIBLE`+`post` sustituido por `WindowManager.LayoutParams.alpha = 0` en el relayout y
  restauración tras dos frames; log estructural `IslandOverlay: state …` para verificación por logcat.
- **`MainActivity`:** Home recupera las barras de sistema (página normal); sólo Demo/tests es inmersivo.
- **Linterna:** Live gana botón real `Turn on/Turn off`; tarjeta del overlay con power/brightness reales (pulso «Flashlight unavailable» si
  no hay flash).

**Verificación (emulador API 34, apk final):** 115 tests unitarios OK (core 61 + app 54) + 24 goldens OK (`connectedDebugAndroidTest`);
alertas («Fully charged», «Charging · 55%», «GateApp · Shell») caducan a ~2,2-2,8 s con música sonando; `Compact(charging,[notification])`
→ MediaTest → `Compact(music,[charging,notification])`; pulso de carga → `Compact(charging,[music,notification])`; swipes
charging↔notification↔music estables 3-4 s; logcat `IslandMedia`: `onPause at 129867ms`, `onPlay`, `onSkipToNext -> Skyline`,
`onSkipToPrevious -> Midnight Drive`, `onSeekTo 111428 ms`; ventana Tight 420×192 al colapsar; linterna: `CameraService … AVAILABLE_ON /
strength 10`, `Compact(active=flashlight, queue=[charging,music,notification])`, power de la tarjeta → `Torch … turned off`,
slider 76 % → `turnOnTorchWithStrengthLevel … changed to 8`; `screenrecord` de 5 ciclos (240 frames @14 fps): 0 frames con oscuro a la
izquierda y centro vacío; switches en vivo (Notificaciones off/on) reflejados en la cola del overlay. Captura nueva
`78_home_normal_bars.png` (Home con barra de estado visible). Teléfono físico no conectado: pendiente pasada en hardware.

## Estado final (tras ronda 24)

- `:island-core:test` 61 tests OK + `:app:testDebugUnitTest` 54 tests OK (**115 unitarios**) + `:app:connectedDebugAndroidTest` OK
  (1 test, **24 goldens**).
- `:app:assembleDebug` OK (21 256 114 B; con `FocusKeeping`/`lastVisualState` en el dex).
- Logs estructurales del overlay: `adb logcat -s IslandOverlay` muestra `state Compact/Expanded/Alert/Dismissing`.

## Ronda 25 - Ronda 20: prioridades, llamadas reales, pila de widgets separados y Google Maps

- **PresencePolicy** (nueva, pura + 5 tests): principales permanentes = llamada, carga, linterna y música; transitorios = notificaciones
  (6,5 s, pausa al leer la tarjeta) y volumen (4,2 s). `scheduleNotificationHide` retira el aviso al caducar devolviendo el turno a los
  principales; `showLive` ya no deja que un aviso desplace a carga/música (pulso + cola) y sólo volumen/linterna toman el frente con
  `FocusKeeping` (la carga queda en la cola y el volumen vuelve solo).
- **Llamadas reales**: `CallItem` rank 0 (`CallState`, `AlertIcon.Phone`), `CallSource` (TelephonyCallback/PhoneStateListener + CallLog
  reciente), `AppGraph` (snapshot, ticker 1 s, answer/end/mute), `CallCard` (Answer/Decline, Mute/Hang up, tiempo), píldora con telefonillo y
  tiempo, switch Llamadas en Home, fila Calls con Grant en Live, permisos READ_PHONE_STATE/ANSWER_PHONE_CALLS/READ_CALL_LOG.
- **Pila de widgets**: el shell envuelve sólo la tarjeta activa; cada píldora encolada es un widget aparte con 8 dp de aire (`stackBelowCard`),
  tap para promover y ✕ para retirar transitorios (los principales no se descartan). `IslandStackCard(item, onClick, onDismiss?)`.
- **Google Maps**: chip «Google Maps» en la tarjeta Navegación → `launchShortcut("maps")` con `google.navigation:`/geo en Maps y fallback web.
- **Fix BadToken**: `IslandAccessibilityService.onServiceConnected` reinicia la sesión con el token fresco en cada conexión.
- **Nothing A065 (Android 16)** — pruebas reales: linterna física encendida/apagada y slider (CameraService torch cam 0),
  volumen con teclas → `Compact(volume,[charging,…])` → `Compact(charging,[])`, MediaTest en tarjeta real (`onPause`, `onPlay`,
  `onSkipToNext`), notificaciones reales Gmail/SystemUI/Nextcloud encoladas y retiradas por TTL, pila separada medida
  (tarjeta ≤608, hueco 610–625, widget 630–750) y promoción `Expanded(charging,[music])`. Capturas 81–85. Pendiente en
  teléfono: llamada GSM real y chip Google Maps.
- **Verificación emulador API 34** (apk final): aviso shell retirado a ~6,5 s con `Compact(charging,[music,notification])` →
  `Compact(charging,[music])`; volumen `Compact(volume,[charging,music])` → `Compact(charging,[music])`; llamada `adb emu gsm call 5551234` →
  `Alert(Call · Incoming call)` → `Compact(active=call, queue=[charging])`, Answer → `mCallState=2`, Hang up → `mCallState=0` y
  `Expanded(charging,[])`, segunda llamada + Decline → `mCallState=0`; pila visual: tarjeta hasta 698, hueco 699–722, widget 723–860, tap
  promueve `Expanded(charging,[music])`; 120 tests unitarios (61 + 59) y 24 goldens OK.

## Ronda 26 - Ronda 21: píldora de 90 dp y adiós al temblor al cerrar la tarjeta

- **Temblor:** en Android 16 el sistema anima el cambio de bounds de la ventana de overlay (Fullscreen↔Tight): vídeo del Nothing A065 mostró la
  píldora deslizándose de cx≈109→269 tras cerrar y apareciendo en cx≈448 al expandir. Solución: **dos ventanas de bounds fijos**
  (`applyOverlayWindows`): principal fullscreen fija (tarjeta/alertas/pila/morph; oculta con `INVISIBLE` + `FLAG_NOT_TOUCHABLE` + `alpha=0` en reposo)
  y compacta Tight fija (124 dp) con la píldora. Ninguna ventana se redimensiona ni mueve.
- **Píldora compacta:** `EDGE_PAD 3`, `WING 29`, `CLEARANCE 2` → extra 68 dp → cápsula **90 dp** con hueco 22 (antes 112); ventana Tight 124 dp;
  fuentes de alas reducidas; `CameraHoleGeometryTest` actualizado.
- **Verificación:** vídeo de 2 ciclos en el teléfono: 1198 frames tipo píldora, **0 descentrados**; 24 goldens regrabados (`hole_pill_*` 270 px = 90 dp) y
  `connectedDebugAndroidTest` OK; 120 tests unitarios OK; pila/aviso/swipe/TTL verificados en el teléfono con el nuevo overlay de dos ventanas.
  Captura `86_phone_compact_90dp.png`.

## Ronda 27 - Ronda 22: píldoras solo con fuente activa, alertas contenidas, Idle opcional y lockscreen

- **Fuentes activas:** música solo con sesión de medios activa (suena o pausa); al liberar la sesión (`MediaGone`) desaparece (MediaTest Stop verificado).
- **Alertas:** `alertWidthWithHole(title, hole, maxWidthDp)` con tope `screenWidthDp − 16 dp` (también en `computeTouchableRect`) y test de clamp; en el
  Nothing A065 una alerta de 30 caracteres mide 1030 px en pantalla de 1080 (margen real, sin recorte lateral). Captura `87_phone_long_alert_clamped.png`.
- **Idle opcional:** ajuste `idlePillEnabled` + switch «Píldora en reposo (Idle)»; OFF → `Hide` y ambas ventanas desadjuntas en `Hidden`; los eventos
  reales la vuelven a mostrar y la carga enchufada sigue teniendo prioridad. Verificado en emulador (notificación → TTL → Hidden; enchufar → charging).
- **Lockscreen:** `AlertIcon.Lock/Unlock`, receptor `SCREEN_OFF`/`SCREEN_ON`(keyguard)/`USER_PRESENT` → `Pulse(Locked/Unlocked, 1,6 s)`, efecto
  `LockAlertShimmer` (barrido de luz en fase de dibujo) y switch «Bloqueo / desbloqueo». Verificado `Alert(Locked)` en emulador y sobre la pantalla de
  bloqueo real del Nothing A065 (`isKeyguardShowing=true`); «Unlocked» queda ligado a `USER_PRESENT` al desbloquear con huella/PIN.
- 120 tests unitarios + 24 goldens OK; debug 21 256 114 B / release 1 498 611 B.

## Ronda 28 - Ronda 23: colapso sin parpadeo y rayo verde limpio en la carga

- **Hand-off sin parpadeo (`revealCompactThenHideMain`):** ambas ventanas siguen adjuntas durante el ciclo visible; al colapsar se revela la compacta
  debajo y solo se oculta la principal cuando la compacta ha disparado su `OnDrawListener` (misma píldora centrada en ambas); al expandir se muestra la
  principal (último buffer = píldora) y la compacta solo pasa a `INVISIBLE`. Vídeo real Nothing A065 (1352 frames, 2 ciclos): 0 frames vacíos en la
  zona de la isla y 0 píldoras descentradas.
- **Rayo verde limpio:** `Icon(Icons.Rounded.Bolt)` plano `#5BE38F` (17-18 dp) sin `IconBubble`/círculo ámbar en la píldora de carga (con y sin hueco),
  en `ChargingPill` y en las alertas con `AlertIcon.Bolt`. Captura `88_phone_charging_green_bolt.png` (244 px verdes, 0 ámbar en el ala izquierda).
- 24 goldens regrabados (`hole_pill_charging*`, `pill_charging`) y `connectedDebugAndroidTest` OK; 120 tests unitarios OK; debug 21 256 114 B /
  release 1 498 611 B.

## Ronda 29 - Ronda 24: píldora fija de control de Tailscale

- `TailscaleItem` (rank 19, principal fijado) + `tailscalePillEnabled` (switch Home) + píldora candado verde/gris On/Off y tarjeta con
  Connect/Disconnect/Open app; fila en Live.
- `AppGraph`: detección real con `TRANSPORT_VPN` + MagicDNS (`100.100.100.100` / `*.ts.net`) o notificación «Connected» de Tailscale (el ownerUid
  de VPN es -1); acciones por broadcast a `com.tailscale.ipn/.IPNReceiver` (`CONNECT_VPN` / `DISCONNECT_VPN`).
- Verificado en Nothing A065: Connect → `VPN CONNECTED extra: VPN:com.tailscale.ipn` (red 104) y `tailscale(on)`; Disconnect → sin VPN y
  `tailscale(off)`; estado original restaurado. Capturas 89 y 90. 121 tests unitarios + 24 goldens OK; release 1 498 671 B.

## Ronda 30 - Ronda 25: tarjetas desde arriba, sliders rectos/ondulados y flash

- **Cards:** `cardTopInsetDp = 0` en `IslandStage` → contenido desde el borde superior con el padding propio de cada tarjeta y todas las cards 21 dp más
  bajas (Music 204, Call 172, Tailscale 160, Charging 176, Flashlight 148, Notification 142…).
- **WaveSlider:** en reposo la parte izquierda (ya ajustada) es onda animada y la derecha (lo que falta) es línea recta; mientras se pulsa/arrastra todo
  es recto (nuevo gesto unificado con valor local de arrastre). Music seek, Flashlight y Volume.
- **Flash:** Nothing A065 declara `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL = 1` (sin control de lúmenes por API pública; el slider antes llamaba a
  `setTorchMode(true)`); en emulador (maxStrength=10) el slider sí cambia el nivel. Se añade reintento de fuerza tras apagar, callback
  `onTorchStrengthLevelChanged`, `supportsBrightness()`, logs `IslandTorch` y UI honesta (`Brightness fixed on this phone` + nota en Live) cuando el HAL no
  soporta niveles. 121 tests + 24 goldens regrabados OK; captura 91.

## Ronda 31 - Ronda 26: transición card→píldora y candados animados

- **Transición:** `IslandStage(drivesMotion=…)` + `buildStageView(compactStage)` → una sola ventana anima el controlador compartido en cada momento
  (fullscreen para card/alert/morph, compacta solo con estado `Compact`); clamp `travelW = min(effectiveWidthTravel, effectiveTravel)` para que el
  ancho no se quede atrás del alto. Grabación en emulador: 606×364 → 706×440 → 1072×702 → 1048×682 → 670×468 → píldora, sin bloque cuadrado.
- **Candados:** `AnimatedPadlock` (Canvas + Animatable, arco que se levanta/gira al abrir y encaja al cerrar, color interpolado) en alertas
  `Locked`/`Unlocked` (con y sin hueco), píldora Tailscale (con y sin hueco) y tarjeta Tailscale. 8 goldens nuevos (32 en total) OK; 121 tests OK;
  release R8 1 515 055 B. Pendiente: verificación en Nothing A065 (no conectado en esta ronda).

## Ronda 32 - Ronda 27: tic animado, avisos de estado sin texto y animaciones de entrada

- **Tic:** `AnimatedTick` (trazo progresivo + pop con rebote + chip + halo, color `LocalIslandPalette.primary`; el overlay provee la paleta real con
  `islandPaletteFor`). A la derecha de todos los avisos; `key(alert.contentKey)` lo reanima en cada aviso.
- **Avisos de estado (icono + tic, sin texto):** `IslandAlert(status, active, contentKey)`, nuevas anchuras con `ALERT_TICK_ZONE`, `pulseLock` como
  pulso de estado, `SystemStatusSource` + `IslandEvent.SystemStatusChanged` → `pulseStatus` para Wi‑Fi, auriculares, Bluetooth, modo avión, No molestar,
  ubicación, USB y extras (hotspot, NFC, ahorro de batería, silencio, vibración, datos móviles). Switch `statusPulsesEnabled` (ON por defecto). Demo
  «Pulse» recorre 24 avisos.
- **Animaciones de entrada:** `EntranceEffect` (Ninguna por defecto, Chispas, Radar, Ondulado, Halo, Pixels, Vice City, Halftone) persistido en
  DataStore, chips en Home y en la hoja de ajustes; `IslandEntranceEffect` en Canvas detrás del shell (fase de dibujo, 1150 ms) al entrar un aviso o
  abrir una tarjeta.
- Verificado en emulador API 34: pulsos reales de Wi‑Fi, modo avión, Bluetooth, ubicación, DND, silencio y datos móviles; Locked/Unlocked con candado
  animado + tic; frames de los 7 efectos en el overlay real (93–100). 55 goldens (24 nuevos), 62 tests core + 60 app OK; debug 21 256 114 B · release R8
  1 531 439 B. Pendiente: Nothing A065 (no conectado) y prueba real de USB/hotspot/NFC/ahorro.

### Añadido — verificación en Nothing A065 (teléfono físico)
Instalado el APK final y probado en el móvil (Android 16): pulsos reales de ubicación, No molestar (on/off), Wi‑Fi (off/on), Bluetooth (on/off) y modo
avión sobre el launcher con el hueco de cámara real (icono a la izquierda, tic del tema a la derecha); pulso `Locked` en la pantalla de bloqueo con el
candado cerrándose y el tic; y efecto de entrada **Vice City** sobre el launcher (`101`–`106`, vídeo `106_phone_entrance_vice.mp4`). Efecto restaurado a
«Ninguna» y estados del teléfono restaurados (BT off, ubicación off, Wi‑Fi on, avión off, DND off, Tailscale off).

## Ronda 33 - Ronda 28: Mensajes de WhatsApp y llamadas VoIP

### Pedido del usuario
> «Agregar mensajes WhatsApp, y sus llamadas»

### 1. WhatsApp: mensajes con identidad propia y reply inline
- **`WhatsAppKit` (puro, 10 tests):** reconoce `com.whatsapp` y `com.whatsapp.w4b` y las etiquetas de
  prueba de la app (`floating_island_whatsapp_message_test` / `..._call_test`, virtualizadas a
  `com.whatsapp` para recorrer el mismo camino); etiquetas de app y preview; clasificador de llamadas y
  acciones (Answer/Contestar, Decline/Rechazar, Hang up/Colgar, Mute/Silenciar, Unmute/Quitar silencio);
  `mutedHint`; `parseCall` extrae timbre/activa, llamada de voz o vídeo y nombre del llamante (Person,
  texto «X is calling» / «de X», título no genérico).
- **`AppGraph.mapNotification`:** lee `android.conversationTitle` y `android.messages`
  (`sender_person`/`sender`/`text`) de los extras de Mensajería; `displayTitle` / `displayText` con
  `WhatsAppKit`, acento `#25D366`, `appLabel` "WhatsApp"/"WhatsApp Business", agrupación por paquete y
  acciones por `ReplyKit` (la acción Reply con RemoteInput sigue abriendo `ReplyActivity` y entregando el
  texto por PendingIntent). El test de mensaje usa además una acción directa "Mark as read".
- **Verificado (build final, emulador API 34):** Post en Live → `state Compact/Alert(Lucía · WhatsApp)`;
  píldora `111`, tarjeta verde con Reply / Mark as read `112`, hoja `ReplyActivity` "Reply to Lucía ·
  WhatsApp" `113`; al enviar: log `IslandWhatsApp: RemoteInput reply received: "On the way"
  (results=true)`, notificación cancelada, pulso `Reply sent`, y Live muestra
  `Reply received: "On the way"` + botón Again (`121`).

### 2. Llamadas VoIP de WhatsApp (voz y vídeo)
- **Detección (`AppGraph.handleWhatsAppCall`):** corre antes de los filtros genéricos (ongoing incluido)
  y reconoce `Notification.CallStyle`, `android.callType` (1 entrante / 2 en curso),
  `android.callPerson`, `android.callIsVideo`, categoría call, fullScreenIntent o acciones de llamada;
  una notificación de mensaje con RemoteInput Reply nunca se toma por llamada. Guarda estado propio con
  clave `call:whatsapp`, PendingIntents de Answer/Decline/HangUp/Mute/Unmute, reloj de 1 s y transición
  timbre→activa conservando el inicio; se limpia al desaparecer la notificación o el listener.
- **Acciones reales:** `CallItem` añade `origin`, `isVideo`, `canMute`; `CallChanged` lleva `key`; el
  overlay conserva `call` (teléfono) y `call:whatsapp` por separado; `answerCall/endCall/toggleCallMute`
  enrutan por clave (TelecomManager para GSM; PendingIntent de la notificación para WhatsApp, con estado
  optimista). `LiveStatus` prefiere GSM si coexisten. La UI pinta tarjeta verde WhatsApp con glifo de
  vídeo, subtítulo "Incoming/Ongoing WhatsApp [video] call", oculta Mute si `canMute=false`; píldora con
  glifo de vídeo y "WhatsApp" al sonar ("WA" en el ala del hueco); resumen en la pila.
- **Switches:** Home añade "Mensajes de WhatsApp" y "Llamadas de WhatsApp" (`whatsappMessagesEnabled`,
  `whatsappCallsEnabled`, DataStore); `PillPolicy` y `IslandOverlaySession` los aplican y re-sincronizan.
- **Helper (`WhatsAppTest` + `WhatsAppTestReceiver`):** `postMessage` (MessagingStyle + RemoteInput +
  Mark as read) y `postCall(video)` (CallStyle entrante con Answer/Decline; al responder publica ongoing
  con Hang up/Mute y alterna Mute↔Unmute; Decline/Hang up cancela). `CallStyle` exige FGS/job/
  `fullScreenIntent`: se declara `USE_FULL_SCREEN_INTENT` y, si el sistema rechaza CallStyle (permiso de
  pantalla completa no concedido), cae a notificación categoría call con las mismas acciones; log
  `IslandWhatsApp`. Live añade filas **WhatsApp message test** y **WhatsApp call test** (Voice/Video).
- **Verificado (emulador API 34, build final):** Voice → extras `CallStyle`, `callType=1`,
  `callIsVideo=false`; `Alert(WhatsApp call · Lucía, previous=call:whatsapp)` → `Compact(call:whatsapp)`
  → `Expanded(call:whatsapp)` (`114`, `115`); Answer → `Call action: Answer`, notificación `callType=2`,
  tarjeta activa con tiempo `116`; Mute/Unmute → 2× `Call action: Mute toggle` (`117`); Hang up →
  `Call action: Hang up`, notificación eliminada y `Compact(active=idle)`. Video →
  `callIsVideo=true`, `Alert(WhatsApp call · Diego)` (`118`), tarjeta de vídeo (`119`), Decline →
  `Call action: Decline` y vuelta a idle.

### 3. Tests, builds y artefactos
- `WhatsAppKitTest` (10) + `PillPolicyTest` (+1) + `IslandSettingsTest` (defaults) +
  `WhatsAppCallItemTest` (core, 1) → **63 core + 71 app = 134 unitarios OK**.
- **55 goldens OK** (`:app:connectedDebugAndroidTest`, emulador API 34).
- Debug **21 256 114 B**; release R8 **1 547 891 B**.
- Capturas nuevas: `110_emulator_home_whatsapp_switches.png` (switches Home),
  `111`-`113` (píldora, tarjeta y hoja de respuesta de mensaje), `114`-`117` (píldora, tarjeta entrante,
  activa y silenciada de llamada de voz), `118`-`119` (llamada de vídeo), `120` (filas Live) y `121`
  (Live con respuesta recibida).
- **Limitación/pendiente:** el emulador no tiene WhatsApp instalado; el camino se ejercita con
  notificaciones de prueba etiquetadas (mismo parser y PendingIntents) más los tests puros. Queda
  probar mensajes y llamada reales de WhatsApp en el Nothing A065 cuando esté conectado.

## Ronda 34 - Ronda 29: Telegram, persiana/inmersiva, avisos que no cortan el flujo, píldora compacta y traducciones

- **Telegram:** `VoipKit` (interfaz pura compartida) + `TelegramKit` (oficial/beta/web, Telegram X, Plus Messenger; azul #2AABEE; `call:telegram`),
  `VoipKits`; `AppGraph` con llamadas VoIP genéricas por clave y mapeo de mensajes por kit; switches `telegramMessagesEnabled/telegramCallsEnabled`
  (DataStore, Home, PillPolicy, overlay); `CallOrigin.Telegram` y UI de llamada por origen (tarjeta/píldora/pila); `VoipTestSupport` + `TelegramTest` +
  `TelegramTestReceiver`; Live “Telegram message test” / “Telegram call test”; 11 tests `TelegramKitTest` + PillPolicy. Verificado en emulador:
  mensaje (pulso “Marta”, píldora azul, tarjeta, ReplyActivity, `IslandTelegram: RemoteInput reply received: "Voy llegando" (results=true)`),
  llamada de voz (Answer/tiempo/Mute/Hang up) y vídeo (Decline).
- **Persiana e inmersiva:** `SystemUiState` + `SystemUiRules` (7 tests) + `IslandAccessibilityService` (XML con `canRetrieveWindowContent=true` y
  `typeWindowsChanged`, salvaguarda `sawSystemWindow`); persiana abierta → 0 ventanas, cerrada → 2; Cámara (inmersiva) → `hide=true`/0 ventanas, Home → 2.
- **Sin bloqueo táctil:** ventana principal en 3 modos (`Hidden/Passthrough/Touchable`): Alert y Dismissing visibles con `FLAG_NOT_TOUCHABLE`; solo la
  tarjeta expandida es táctil. Verificado: `fl=… NOT_TOUCHABLE` durante el aviso y 3 letras escritas con el teclado en pantalla durante el pulso.
- **Pulso de notificación compacto:** solo remitente (máx. 12 chars, sin “· App”); `ALERT_TICK_ZONE` 22 dp y `titleW = len*6.9+10`.
- **Traducciones:** hoja de ajustes completa en español (Apariencia, Isla, Hueco de cámara, Comportamiento, Avisos y entrada, Overlay) y etiquetas;
  tarjeta del tiempo y `WeatherKit` en español (condiciones, Sensación/Índice UV/Viento/Humedad, saludos, UV, “vía”), defaults de `IdleItem`.
- 63 core + 90 app = 153 tests OK; 55 goldens regrabados/OK; release R8 1 547 919 B; capturas 122–136. Verificado también en el Nothing A065 (ver «Añadido» al final).

### Añadido — verificación en Nothing A065 (teléfono físico, Android 16, ronda 29)
El móvil tenía el build de la ronda 27 (`lastUpdateTime 16:38`); se instaló el APK final (`23:35`) y se reactivó Accesibilidad. Verificado en el
físico: barra de estado `bounds=0,0,1080,126` → isla visible; persiana abierta (`bounds=0,0,1080,2412`) → `hide=true` y 0 ventanas, cerrada → 2
ventanas; GTA a pantalla completa (horizontal, `system windows:` vacío) → `hide=true`/0 ventanas y vuelve al salir; Telegram mensaje (pulso “Marta”,
píldora azul “M” + “1 msg”, tarjeta, ReplyActivity, `IslandTelegram: RemoteInput reply received: "Voy llegando" (results=true)`, pulso Reply sent),
llamada de voz (Answer → Ongoing 00:01, Mute) y vídeo (Decline); durante un pulso real la ventana fullscreen está visible con `NOT_TOUCHABLE`
(compacta oculta) y tras el aviso vuelve la compacta; hoja de ajustes en español. Capturas `137`–`147`. Estados restaurados (ubicación off, BT off,
Wi‑Fi on, avión off).

## Ronda 35 - Ronda 30: traducciones de lo nuevo y consumo de batería

- **Traducciones:** UI de llamadas/VoIP (Llamada/Videollamada entrante/en curso de <app>, Sonando, Rechazar, Responder, Silenciar/Quitar silencio,
  Colgar, “Llamada” en la píldora, pila “En llamada/silenciado”), tarjeta de notificación (Responder, Marcar como leída, Respuesta enviada, “ahora”,
  Nuevo mensaje/Nueva notificación), avisos (Respuesta enviada/Error al responder, Llamada entrante/Llamada · X/Llamada de <app> · X, Linterna no
  disponible, App no encontrada, No hay app del tiempo, No se pudo responder/colgar, Tailscale no disponible/encontrada, Floating Island · sobre
  apps, Desenchufado, Carga completa, Batería baja · X%), filas Live de WhatsApp/Telegram (Prueba de mensaje/llamada, Publicar/Otra vez/Voz/Vídeo) y
  etiquetas de reserva de `LiveStatus`. Tests y golden `card_notification` actualizados; verificado en el móvil (tarjeta de llamada de Telegram en
  español, captura `148`).
- **Consumo (Nothing A065, `dumpsys batterystats`, 4 h 07 min en batería, 2 h 09 min pantalla encendida, 4700 mAh, descarga 786 mAh = 16,7 %):**
  Floating Island (u0a385) 37,9 mAh totales, **19,83 mAh en batería** = 0,42 % de la batería → **≈ 0,10 %/h** (4,8 mAh/h; ≈ 2,4 %/día); servicio en
  primer plano ≈ 0,10 %/h; pantalla encendida ≈ 0,15 %/h; pantalla apagada/doze ≈ 0,04 %/h (≈ 1 %/día en reposo); 2,5 % de la descarga del móvil
  (3.º UID del periodo). Todo CPU (sin radio/Wi‑Fi/wakelocks). Estimación por modelo, con las pruebas de la ronda dentro del periodo.

## Ronda 36 - Ronda 31: rebrand a Luma e icono nuevo

- **Marca:** “Luma” + lema “Tu isla dinámica sobre cualquier app”; textos del sistema en español y con la marca (app_name, canal/notificación del
  overlay, accesibilidad, subtipo FGS, descripciones de pruebas, título de ventana `Luma`, pulso “Luma · sobre apps”); `LumaMark` en la cabecera de Home.
  Se mantiene el `applicationId` y los nombres internos.
- **Icono:** adaptive icon nuevo — fondo aurora medianoche (`ic_launcher_background`), primer plano con cápsula negra + destello de 4 puntas
  menta→celeste→violeta + punto faro menta + destellos compañeros (`ic_launcher_foreground`), capa monochrome propia (`ic_launcher_monochrome`) e
  icono de estado `ic_stat_island` de solo alfa (contorno de cápsula + destello + punto); paleta de marca en `colors.xml`.
- Verificado en emulador y Nothing A065 (icono en el cajón de apps, Home con Luma, overlay `Luma`); 153 tests OK, 55 goldens OK; debug 21 257 055 B,
  release R8 1 553 527 B; capturas 150–155.

## Ronda 37 - Ronda 32: candado al desbloquear, píldoras por naturaleza, preview de entrada y cámara primero

- **Bloqueo/desbloqueo fiable:** el keyguard a pantalla completa se confundía con la persiana (`SystemUiRules.classify` con
  `keyguardShowing`); `ACTION_USER_PRESENT` no se entregaba con `RECEIVER_NOT_EXPORTED` (pasa a `EXPORTED`); un timeout pendiente de
  doze mataba el «Locked» al despertar (`IslandAlert.serial`, `Timeout(kind, token)` y `timerToken` en `IslandCoordinator`); y el pulso
  «Unlocked» se adelanta a la transición con `onKeyguardDismissed()` (accesibilidad) + bypass de 800 ms y dedupe de 1500 ms con
  `USER_PRESENT`. `key(alert.contentKey)` en `IslandStage` reinicia el candado y el tic en cada pulso: el candado se cierra al bloquear y
  se abre (animación inversa) al desbloquear. Verificado en emulador con logcat (`pulseLock locked=true/false` → `Alert` → `Compact`
  ~1,6 s) y frames `163`/`164`.
- **Home por naturaleza:** 7 grupos con título y subtítulo (`Carga y batería`, `Isla y reposo`, `Mensajería`, `Llamadas y notificaciones`,
  `Música, linterna y volumen`, `Red y tiempo`, `Bloqueo y pantalla`), mismos switches y persistencia; subtítulos ajustados a dos líneas.
- **Preview de animación de entrada:** `EntranceEffectPreview` reutiliza `drawEntranceEffect` real bajo una cápsula falsa, en bucle y
  reiniciándose al cambiar de chip; encima de los chips en Home y bajo «Animación de entrada» en la hoja. Verificado con Radar (`158`).
- **Hoja de ajustes:** `Hueco de cámara` pasa a ser la primera sección (primero con un preview dentro de la hoja, sustituido en las
  rondas 38/39 por la píldora real anclada arriba sobre la barra de estado; ver `169`–`173`) y botón `Restablecer valores`
  con diálogo de confirmación que aplica `IslandSettings.DEFAULTS` (comprobado en DataStore; `161`/`162`).
- **Tests/builds:** 63 core + 92 app = 155 tests OK; 55 goldens OK; debug 21 257 055 B; release R8 1 573 287 B. Capturas 156–158, 161–164,
  167–173. Verificación física completada en las rondas 38/39 (Nothing A065).

## Ronda 38 - Ronda 33: preview de cámara sin cámara simulada e iconos de WhatsApp / Telegram

- **Preview «Hueco de cámara» (intermedio, sustituido en la ronda 39):** se quitó la cámara simulada (óvalo + aro + brillo) y se pintó
  dentro de la hoja una barra de estado de muestra con la cápsula real y el hueco recortado del fondo. El usuario pidió que no hubiera
  ninguna imagen en la hoja sino la píldora real en la barra de estado; la solución definitiva está en la ronda 39 (`169`–`173`).
- **Iconos de marca en llamadas VoIP:** `ic_brand_whatsapp.xml` / `ic_brand_telegram.xml` (Simple Icons 24×24) + `BrandIcons.kt`
  (`CallOriginBrandIcon`). En `HoleRightWing` las llamadas entrantes de WhatsApp/Telegram muestran su logo en el ala derecha en lugar de
  «WA»/«TG»; la píldora clásica (`CallPill`) también usa el logo; el teléfono conserva «Tlf» y las llamadas activas el temporizador.
  Goldens nuevos: `hole_pill_call_whatsapp_ringing`, `hole_pill_call_telegram_ringing`, `hole_pill_call_phone_ringing`,
  `pill_call_whatsapp_ringing` → **59 goldens OK** en Nothing A065.
- **En vivo en Nothing A065:** Live → llamada de WhatsApp Vídeo (`Alert(Llamada de WhatsApp · Diego)` → `Compact(active=call:whatsapp)`,
  píldora con burbuja verde + logo WhatsApp, `167`) y llamada de Telegram Vídeo (`Alert(Llamada de Telegram · Javier)` →
  `Compact(active=call:telegram)`, burbuja azul + logo Telegram, `168`); ambas rechazadas desde la tarjeta. APK final reinstalado limpio.
- **Tests/builds:** 155 unitarios OK; 59 goldens OK; debug 21 257 215 B; release R8 1 591 487 B. Capturas 167–168 (y 161–164);
  retiradas 159/160; las 165/166 intermedias se retiraron en la ronda 39.

## Ronda 39 - Ronda 34: la píldora real en la barra de estado, sin imagen en «Hueco de cámara»

- **Sin imagen en la hoja:** se elimina `CameraHoleLivePreview`; la sección muestra solo un aviso (`CameraHoleLiveStatus`): «Ajuste en
  directo sobre la barra de estado…» o, si no hay sesión de overlay, «Vista en directo no disponible» + botón `Activar` (abre
  Accesibilidad).
- **Píldora real anclada arriba:** `OverlayState.holePreview` se activa con la hoja abierta (`DisposableEffect` en `IslandSettingsSheet`)
  y la sesión (`IslandOverlaySession`) adjunta una ventana overlay independiente `Luma · hueco de cámara` (`TYPE_ACCESSIBILITY_OVERLAY`,
  `NOT_FOCUSABLE | NOT_TOUCHABLE`, ancho completo, `WRAP_CONTENT`, `layoutInDisplayCutoutMode=ALWAYS`) cuando `holePreview && appVisible`.
  La ventana lee `graph.settings` con `collectAsState`, pinta `IslandHolePillContent` (o `IslandPillContent` sin hueco) dentro de la
  cápsula negra y usa el mismo `topMarginFor` anclado al cutout: es la píldora real, en su posición real sobre la barra de estado, y
  sigue los sliders en directo. Al cerrar la hoja o salir de la app se desmonta (`hole preview detached`, 0 ventanas `Luma · hueco`).
- **Verificado en Nothing A065 (Android 16):** con la hoja abierta y accesibilidad activa, ventana `Luma · hueco de cámara`
  (1080×107, flags `NOT_FOCUSABLE NOT_TOUCHABLE … SHOW_WHEN_LOCKED`) y píldora real entre los iconos reales de la barra de estado
  (`169`); arrastrar ancho → 42 dp y alto → 27 dp cambia la píldora de arriba al instante a cápsula de 110 dp (`170`); «Rodear el
  hueco» OFF muestra la píldora clásica en vivo (`172`); «Restablecer» de la sección la devuelve a 90 dp / 22×22 (`171`); sin sesión se
  ve el aviso con `Activar` (`173`); al cerrar la hoja desaparece la ventana de preview y la isla normal sigue en el launcher.
- **Estado del teléfono:** APK debug final instalado, accesibilidad + acceso a notificaciones activos, `POST_NOTIFICATIONS` concedido,
  hueco 22×22 por defecto.
- **Tests/builds:** 155 unitarios OK; 59 goldens de la ronda 38 sin cambios de renderizado; debug 21 257 215 B; release R8 1 607 871 B.
  Capturas 169–173; retiradas 165/166.
## Ronda 40 - Ronda 35: Tailscale Off no tapa a Idle + tic e iconos personalizables

- **Tailscale vs Idle:** `priority()` pasa a `TailscaleItem conectado = 19`, `desconectado = Idle + 1 (61)`. Con Idle activo,
  `Show(Tailscale off)` lo deja en cola (`Compact(active=idle, queue=[tailscale(off)])`); el reconciliador del overlay promueve un
  Tailscale conectado que esté en cola, cede el frente de un Tailscale Off activo a la primera píldora real o a Idle (si está
  activado) y respeta a Tailscale Off cuando el usuario lo trae con swipe (Idle en cola). El interruptor Idle OFF/ON promueve o
  devuelve la píldora correctamente y la carga ya se promueve aunque haya cola. Verificado en Nothing A065 con logs reales
  (`unplug` → Idle + `[tailscale(off)]`; swipe → `tailscale(off)` + `[idle]`; Idle OFF → `tailscale(off)`; Idle ON → Idle +
  `[tailscale(off)]`); capturas 180–181.
- **Tic derecho:** 8 iconos (Tic, Destello, Estrella, Corazón, Rayo, Campana, Doble tic, Pulgar), 5 cuadros (Redondo, Cuadrado
  redondeado, Cuadrado, Rombo, Sin cuadro) y 15 colores + Automático en `AnimatedTick`; el tic clásico mantiene su trazado exacto.
- **Iconos y colores:** nuevo catálogo `IconSlot` con 29 ranuras y 2–6 opciones cada una + color propio (`IconColorOption`);
  `IconStyle.kt` resuelve glifos y burbujas; aplicado a avisos (`AlertGlyph`), píldoras clásicas y con hueco, y tarjetas (Tailscale,
  Carga, Temporizador, Quick controls, Volumen, Transferencia, Notas, Navegación, Búsqueda, clima en Idle). Editor
  `IconCustomizationDialog` (vista previa animada, listas plegables, restablecer por ranura o todo) accesible desde la sección
  «Iconos de la píldora» de Home y desde «Iconos» en Ajustes; persistido en DataStore (`tick_*`, `icon_choice_*`, `icon_color_*`).
  Verificado en Nothing A065: Destello + Rombo + Cielo en un pulso real de ubicación sobre el launcher, Carga Eléctrico + Amarillo,
  Linterna Bombilla + Ámbar, «3 activos» en Home; capturas 174–179 y asset `docs/readme/icons.png`.
- **Tests/builds:** 66 core + 99 app = 165 unitarios OK (+3 `IslandReducerTest`, +7 `IconCustomizationTest`); 59 goldens existentes
  verificados sin cambios y 7 nuevos grabados (66 en total) con `connectedDebugAndroidTest` en verde en Nothing A065; debug
  **21 257 215 B**, release R8 **1 657 023 B**.
## Ronda 41 - Ronda 36: Tailscale Off visible al deslizar + tarjeta de Tailscale minimalista

- **Swipe entre píldoras activas:** en R35 el reconciliador rebotaba Tailscale Off cuando había una píldora real en cola.
  `IslandOverlaySession` registra ahora la clave de origen de `Cycle`/`PromoteQueued` y marca `tailscaleOffChosenByUser` cuando la
  gestura aterriza en Tailscale Off; la política pura `PresencePolicy.tailscaleHandover` mantiene a Tailscale Off delante mientras
  haya otra píldora en cola, lo entrega a la cola/ Idle en las transiciones automáticas y cae a Idle si la cola se vacía (p. ej.
  al desenchufar). Verificado en Nothing A065: carga+`[tailscale(off)]` → swipe → `tailscale(off)`+`[charging]` estable 3 s; Idle+
  `[tailscale(off)]` → swipe → `tailscale(off)`+`[idle]`; desenchufar estando en Tailscale Off devuelve Idle+`[tailscale(off)]`.
- **Tarjeta de Tailscale:** 160 → **100 dp**; burbuja 46 → 30 dp, título 15,5 sp, estado en una línea con punto («VPN conectada» /
  «VPN desconectada»), sin chip On/Off; botones 42 → 36 dp, primario «Conectar»/«Desconectar» y «Abrir app» como chip discreto;
  textos en español; icono/color personalizables de la ranura Tailscale respetados; inset de cámara cabe (golden nuevo).
  Verificado en Nothing A065 con Tailscale real (conectar → VPN conectada/Desconectar; desconectar → estado Off y notificación real;
  tras caducar, Idle+`[tailscale(off)]`); capturas 182–184 y `docs/readme/tailscale.png`.
- **Tests/builds:** 66 core + 100 app = 166 unitarios OK (+1 `PresencePolicyTest`); 67 goldens OK (solo cambiaron los 2 de la
  tarjeta Tailscale + 1 nuevo); debug 21 257 215 B; release R8 1 657 023 B.

## Ronda 42 - Ronda 37: hora completa en la píldora Idle con hueco (10:05, 11:59, 12:00)

- **Causa:** la hora en 12 h sin cero inicial pasa de 4 a 5 caracteres a las 10, 11 y 12 («10:05»); el ala fija de 29 dp a 12,5 sp
  SemiBold con `Ellipsis` la recortaba como «10:…» (y «100%» en el ala derecha quedaba justo).
- **Solución:** en `IslandDimens`, `CAMERA_HOLE_IDLE_TWO_DIGIT_HOUR_EXTRA = 5f`, `holeWingExtraWidth(item)` (5 dp por ala solo para
  `IdleItem` con `time.length > 4`) y `compactWidthWithHole = hole + 68 + 2 × extra`: 90 → **100 dp** (hueco 22), alas 29 → 34 dp,
  hueco centrado. Alertas, `compactWidth` y demás ítems no cambian; `computeTouchableRect` ya usa `compactWidthWithHole`. La píldora
  clásica (90 dp) también muestra «10:05» completa (golden).
- **Tests:** nuevo caso en `CameraHoleGeometryTest`; 67 core + 100 app = **167 unitarios OK**. **4 goldens nuevos** (71 en total):
  `hole_pill_idle_1005`, `hole_pill_idle_1159`, `hole_pill_idle_1200` y `pill_idle_1005`; grabados y verificados en emulador API 34 con
  `am instrument` (OK, 11,7 s); los 67 anteriores sin cambios.
- **Builds:** debug 21 257 215 B; release R8 1 657 023 B. Pendiente: instalar en Nothing A065 (no conectado). README (badges 167 tests /
  71 goldens), `workflow_state.md` y este log actualizados.

## Ronda 43 - Ronda 38: mensajes de WhatsApp/Telegram que parecían llamadas + despliegue de la píldora desde la cámara al cerrar la persiana

- **Falso positivo mensaje → llamada (WhatsApp y Telegram):** `VoipKit.isCallNotification` leía la etiqueta «Responder» de la acción de
  respuesta inline (RemoteInput) como `Answer` (la misma palabra que usa la acción de contestar una llamada en español), así que
  mensajes normales con respuesta inline se mostraban como llamada entrante. Ahora: (1) si la notificación tiene RemoteInput es un
  mensaje salvo que la plataforma la marque explícitamente como llamada (CallStyle, categoría `call`, extras `android.callType`);
  (2) las notificaciones de registro de llamada («Missed voice call», «Llamada perdida», rechazada, cancelada, terminada) nunca son
  una llamada activa/entrante aunque conserven la categoría `call` o botones como «Devolver llamada»/«Responder»; (3) sin marcador
  explícito hacen falta dos señales (Answer + Decline/HangUp, o notificación ongoing/full-screen que hable de llamada), nunca un
  «Responder» suelto. Tests nuevos en `WhatsAppKitTest` y `TelegramKitTest` (2 + 2).
- **Despliegue desde el centro al cerrar la persiana:** `IslandOverlaySession` detecta la transición `hideIsland` true → false
  (`OverlayState.systemUi`) y, si la isla estaba realmente visible antes de que la persiana la ocultara y ahora está en `Compact`,
  incrementa `shadeRevealGeneration`. `IslandStage` reclama esa generación una sola vez (síncrono en la primera composición para que
  la ventana recién adjuntada ya nazca como ranura central, sin fotograma previo a tamaño completo), anima un `Animatable` local
  `0 → 1` con muelle (damping 0,78 / stiffness 380) y lo lee **solo** dentro del `graphicsLayer` de la cápsula: `scaleX` de 0,04 → 1
  alrededor del centro y alpha 0,40 → 1. El eje del despliegue coincide con la cámara frontal y el hueco; sin recomposición ni
  relayout por frame; al terminar el valor es 1 (sin efecto). Si la isla no está en `Compact` al volver, no hay animación. La primera
  implementación usaba un `Animatable` en el scope del servicio y falló (`MonotonicFrameClock is not available`); se movió a la
  composición de `IslandStage`.
- **Verificado en emulador API 34 (`opentv_phone`):** persiana abajo (`cmd statusbar expand-notifications`) → `hide=true`, 0 ventanas
  `Luma`; persiana arriba (`cmd statusbar collapse`) → `systemUi shadeOpen=false … hide=false` → log
  `shade reveal: unfolding compact pill from the centre`; `screenrecord` 540×960 (24,6 fps, 63 frames) y tira de fotogramas
  `174_emulator_shade_reveal_unfold_frames.png`: ranura vertical fina en el centro (f53–f54) → cápsula gris pequeña (f55) → crece
  desde el centro hacia los lados (f56–f59) → cápsula completa (f60–f62), sin «pop» previo; segundo ciclo repetido sin errores ni
  `FATAL EXCEPTION`; tras la animación la isla vuelve a `Compact(active=idle)` con sus 2 ventanas.
- **Tests/builds:** 67 core + 104 app = **171 unitarios OK**; goldens sin cambios (71, `revealGeneration = 0` por defecto);
  debug 21 257 215 B; release R8 1 657 023 B (contiene `shade reveal: unfolding compact pill…`). Docs y README (badges 171 tests /
  71 goldens) actualizados. Pendiente: verificación en Nothing A065 (no conectado en esta ronda).

## Ronda 44 - Ronda 39: release 1.1.0 firmada y empaquetada en el repositorio

- **Versión y firma:** `versionCode 2` / `versionName 1.1.0`; `signing/luma-release.jks` (PKCS12, RSA 4096, alias `luma`, validez
  10 000 días, SHA-256 `78F0B037…AE25`) + `signing/keystore.properties`; `app/build.gradle.kts` lee las propiedades y firma el
  `release` build type (si faltan, cae a APK sin firmar). `signing/README.md` documenta uso y seguridad.
- **Artefactos en `releases/`:** `luma-1.1.0.apk` (1 665 215 B; `apksigner verify` v2 OK, 1 firmante; `zipalign -c` OK; no
  debuggable; `com.floatingisland.app` 1.1.0, minSdk 26, targetSdk 35, label Luma; SHA-256
  `8e6e4caad1f7f926457362ad2cb2ec5349ef0ed14bdb38257875da4cf29db672`), `luma-1.1.0-mapping.txt.gz` (2,4 MB),
  `SHA256SUMS.txt` y `RELEASE_NOTES.md` (novedades R31–R38, instalación, permisos, firma, aviso para quien viene de debug).
- **Smoke test del release R8 en emulador API 34:** instalado tras desinstalar el debug (firma distinta), arranca, overlay
  `Compact(active=idle)` con 2 ventanas, persiana abajo → 0 ventanas, persiana arriba → `shade reveal: unfolding compact pill from
  the centre` + `hide=false` + 2 ventanas; sin crashes; píldora «2:33 | 100%» visible sobre el launcher.
- **Tests/builds:** 171 unitarios OK; `:app:assembleRelease` OK (1 min 19 s). README con sección «Descargar · Release 1.1.0»,
  contadores 171 tests / 71 goldens y tamaño release 1,67 MB. Nothing A065 no conectado: para instalar la release hay que
  desinstalar antes el APK debug (firma distinta).

## Ronda 45 - Ronda 40: casillas para elegir cada aviso de estado (GPS, Wi‑Fi, USB…) + release 1.1.1

- **Ajustes:** `IslandSettings.disabledStatusPulses: Set<String>` (vacío por defecto = todos); DataStore
  `stringSetPreferencesKey("disabled_status_pulses")`; `PillPolicy.statusPulseEnabled(status, settings) =
  statusPulsesEnabled && status.name !in disabledStatusPulses`; `IslandOverlaySession.pulseStatus` sale por esa función antes de
  emitir/loguear. `SystemStatus.label` con los 13 nombres en español.
- **Home:** `StatusPulseCheckList` bajo «Avisos de estado del sistema»: cabecera «Elige qué avisos quieres ver (X/13)» + botón
  «Quitar todos / Marcar todos» + rejilla de 2 columnas con `Checkbox` por aviso (Wi‑Fi, Auriculares, Bluetooth, Modo avión, No
  molestar, Ubicación (GPS), USB, Punto de acceso, NFC, Ahorro de batería, Modo silencio, Modo vibración, Datos móviles). El maestro
  apagado oculta la lista. Subtítulo del maestro acortado para que quepa en dos líneas.
- **Verificado en emulador API 34:** capturas `185_emulator_home_status_pulse_checkboxes.png` (13/13) y
  `186_emulator_home_status_pulse_unchecked.png` (Wi‑Fi + GPS desmarcados, 11/13). DataStore `disabled_status_pulses=[Wifi, Location]`.
  Con Wi‑Fi desmarcado: `IslandStatus: Wifi -> false` sin `pulseStatus Wifi`; al marcarlo de nuevo: `pulseStatus Wifi on=true`.
- **Tests/builds:** 67 core + 106 app = **173 unitarios OK** (+1 `PillPolicyTest`, +1 `IslandSettingsTest`); 71 goldens sin cambios.
- **Release 1.1.1:** `versionCode 3` / `versionName 1.1.1`, firmada con la misma clave; `releases/luma-1.1.1.apk` (1 681 599 B, v2 OK,
  zipalign OK, no debuggable; SHA-256 `403fc540c49ad9a9cd7d1e11cee1fd014ab1ba3619a84d3c0b488e6c84c20726`),
  `luma-1.1.1-mapping.txt.gz` (2,4 MB), `SHA256SUMS.txt`, `RELEASE_NOTES.md` (novedades 1.1.1 + 1.1.0) y README (1.1.1, 173 tests,
  1,68 MB; artefactos 1.1.0 retirados de `releases/`). Release instalada y probada en el emulador (arranque, overlay y lista de
  casillas visibles sin errores). Nothing A065 no conectado.

## Ronda 46 - Ronda 41: switches en lugar de casillas para los avisos de estado + release 1.1.2

- **UI:** `StatusPulseCheckList` pasa de casillas a **13 switches** con el mismo estilo que el resto de switches de Home
  (`StatusPulseSwitchRow`: burbuja de 34 dp con el icono real del aviso, nombre 14 sp SemiBold, `RowDivider` entre filas y
  `Switch` Material 3 a la derecha; fila completa clicable con `Role.Switch`; atenuado y glifo «off» al apagar). Se mantiene la
  cabecera «Elige qué avisos quieres ver (X/13)» + «Quitar todos / Marcar todos».
- **Iconos:** `SystemStatus.iconSlot: IconSlot` (13 estados → ranura del editor) + `slotVectorFor(slot, settings.iconOptionId(slot),
  off = !checked)`: cada fila muestra el icono elegido por el usuario y su variante apagada (Wi‑Fi tachado, ubicación tachada…).
  `disabledStatusPulses`, DataStore y `PillPolicy.statusPulseEnabled` no cambian.
- **Verificado en emulador API 34 con la release 1.1.2:** 13/13 encendidos (`185_emulator_home_status_pulse_switches.png`); al
  apagar Wi‑Fi y Ubicación (GPS) → 11/13, «Marcar todos», iconos atenuados en variante off
  (`186_emulator_home_status_pulse_switches_off.png`); «Marcar todos» los reactiva; sin crashes. Capturas 185/186 antiguas de
  casillas retiradas y sustituidas por las de switches.
- **Release 1.1.2:** `versionCode 4` / `versionName 1.1.2`; `releases/luma-1.1.2.apk` (1 665 215 B, v2 OK, zipalign OK, no
  debuggable; SHA-256 `168414481d823bb8ceed41dd2ea2f99a933bf3ba978c90bfb3bb21b896e35197`), `luma-1.1.2-mapping.txt.gz` (2,4 MB),
  `SHA256SUMS.txt`, `RELEASE_NOTES.md` (novedades 1.1.2 + 1.1.1 + 1.1.0), `signing/README.md` y README (1.1.2, 1,67 MB);
  artefactos 1.1.1 retirados de `releases/`. 173 tests unitarios OK; 71 goldens sin cambios; `:app:assembleRelease` OK.
  Nothing A065 no conectado.

## Ronda 47 - Ronda 42: «Acerca de la versión» + actualizaciones desde GitHub Releases (release 1.1.3)

- **Nuevo `update/UpdatePolicy.kt` (puro, `org.json`):** `parseVersion`, `compareVersions` (numérica: 1.10.0 > 1.9.9), `parseReleases`
  (descarta draft/prerelease/sin APK; elige el asset cuyo nombre coincide con el tag), `bestRelease`, `check` (elige la versión más
  alta publicada, no el orden de GitHub). Fuente: `https://api.github.com/repos/Amaru221/Luma/releases?per_page=30`.
- **Nuevo `update/UpdateManager.kt` + `UpdateInstallReceiver`:** `check()` (API con User-Agent y timeouts, errores amigables: sin
  red, rate limit 403, 404, 5xx); `downloadAndInstall()`: comprueba `canRequestPackageInstalls` y, si falta, pide el ajuste
  «Permitir desde esta fuente» y reintenta en `onAppResumed()`; descarga a `cacheDir/updates/luma-X.Y.Z.apk` con progreso; verifica
  tamaño, SHA-256 `digest` de GitHub, `getPackageArchiveInfo` (paquete Luma, `versionCode` mayor) y **misma huella de firma** que la
  app instalada (evita `INSTALL_FAILED_UPDATE_INCOMPATIBLE`); instala con sesión `PackageInstaller` + PendingIntent mutable al
  receptor, que lanza el diálogo del sistema (`STATUS_PENDING_USER_ACTION` → `Intent.EXTRA_INTENT`) y traduce éxito/fallo
  (`onInstallSuccess` / `onInstallFailed` con mensajes claros).
- **UI:** `AboutVersionDialog` (Material 3) con versión instalada (`versionName` + `versionCode`), comprobación automática al abrir,
  «Comprobar de nuevo», estados Última versión / Sin releases / Error / Nueva versión (tamaño, fecha, notas con scroll, «Ver en
  GitHub») / Descargando (progreso) / Instalando; botón «Descargar e instalar» o «Permitir instalación». Botón «Acerca de la
  versión» al final de Home. Manifest: `INTERNET`, `REQUEST_INSTALL_PACKAGES` y receptor `UpdateInstallReceiver` (exported=false).
- **Tests:** `UpdatePolicyTest` (7 tests con `org.json:json:20240303` de testImplementation): parseo de versiones, comparación
  numérica, parseo de releases (drafts/prereleases/sin APK fuera, asset que coincide con el tag, digest inválido), elección de la
  más nueva independiente del orden, sin releases / JSON inválido / versiones más antiguas, `bestRelease` estricto. Total
  **67 core + 113 app = 180 unitarios OK**; 71 goldens sin cambios.
- **Release 1.1.3:** `versionCode 5` / `versionName 1.1.3`; `releases/luma-1.1.3.apk` (1 698 079 B, v2 OK, zipalign OK, no
  debuggable; SHA-256 `420757a2c4d021861e64c5012380d3865a7f11df05ba166df25646dd9cfa459b`), build reproducible (mismo hash al
  reconstruir), `luma-1.1.3-mapping.txt.gz` (2,4 MB), `SHA256SUMS.txt`, `RELEASE_NOTES.md` (novedades 1.1.3 + historial),
  `signing/README.md` y README actualizados. Artefactos 1.1.2 retirados de `releases/`.
- **Publicación en GitHub:** commits subidos a `origin/main` (`4ceb337`) y release **`v1.1.3`** creada con `gh release create`
  (`https://github.com/Amaru221/Luma/releases/tag/v1.1.3`, asset `luma-1.1.3.apk` con `digest` SHA-256 coincidente).
- **Verificación en emulador API 34 (extremo a extremo):**
  - Con GitHub sin releases: el diálogo muestra «Versión 1.1.3 · código 5» y «Todavía no hay ninguna release publicada en GitHub»
    (log `GitHub releases fetched (2 chars)`).
  - Para probar la actualización real se creó una release temporal `v1.1.4` (mismo código con `versionCode 6`) con su APK; la app
    1.1.3 la detectó (`update available: v1.1.4`), mostró «Nueva versión v1.1.4 disponible», 1.62 MB, fecha, notas y botón
    «Descargar e instalar». Sin permiso: mensaje + botón «Permitir instalación» → ajuste «Install unknown apps → Luma» → activar
    «Allow from this source» → volver: `onAppResumed()` descargó solo (`downloaded luma-1.1.4.apk (1698079 bytes)`), verificó y
    abrió el diálogo de Android «Do you want to update this app?»; tras «Update» apareció el diálogo de Google Play Protect del
    emulador («App scan recommended») → «Install without scanning» → **instalada 1.1.4 (`versionCode 6`, 16:46:46)** y log
    `LumaUpdate: update installed successfully` en el proceso nuevo, sin crashes. La release temporal `v1.1.4` y su tag se
    borraron después.
  - Estado final: release `v1.1.3` instalada en el emulador; «Acerca de la versión» → «Tienes la última versión publicada
    (v1.1.3). No hay actualizaciones disponibles.» (log `up to date: latest 1.1.3`), captura
    `187_emulator_about_version_uptodate.png`.
  - Nota: el diálogo extra de Play Protect («App scan recommended» / «Install without scanning») lo muestra Google Play Protect
    para apps desconocidas en algunos dispositivos; no lo controla Luma y la instalación continúa al elegir «Instalar sin
    analizar» o «Analizar».
- **Nothing A065 (verificado tras conectar el móvil):** se desinstaló el APK debug previo (firma distinta) y se instaló
  `releases/luma-1.1.3.apk` (`versionCode 5`, `lastUpdateTime 17:56:59`); se activaron Accesibilidad, acceso a notificaciones,
  `POST_NOTIFICATIONS` y `REQUEST_INSTALL_PACKAGES`; overlay funcionando en el launcher (2 ventanas `Luma`, píldora de carga) y
  «Acerca de la versión» → «Versión 1.1.3 · código 5» + «Tienes la última versión publicada (v1.1.3). No hay actualizaciones
  disponibles.» (log `LumaUpdate: GitHub releases fetched (16309 chars)` → `up to date: latest 1.1.3`). El móvil queda listo para
  recibir las próximas releases desde la propia app.

## Ronda 48 - Ronda 43: vídeo en el reproductor, Chispas/Radar/Ondulado renovados e iconos por píldora (release 1.2.0)

- **Reproductor con vídeos (YouTube, Flow…):** nuevo `events/MediaSessionPolicy.kt` puro con las reglas de selección y control:
  `isActivePlayback` (PLAYING, BUFFERING y FAST_FORWARDING cuentan como activas), `isUsable` (una sesión en reproducción/carga
  sin metadatos es válida; una pausada solo si tiene metadatos), `selectSession` (primero activa aunque no tenga título/carátula;
  si no, pausada con metadatos), `transportAction` (pausa mientras carga/reproduce), `supportsAction` (máscara 0 → intentar
  transporte igualmente), `stateChangedAsExpected`, `fallbackKey`/`skipKey`. `MediaSessionSource.readCurrent` usa el policy:
  título de la app si no hay metadatos, `isPlaying` = activo (posición solo extrapola en PLAYING). `togglePlayPause` y
  `skipNext/skipPrevious` verificado el estado tras el transporte y, si la app lo ignora, envían la tecla multimedia de respaldo
  (`AudioManager.dispatchMediaKeyEvent`). `seekTo` solo si la acción está anunciada. `MediaTest.start(context, asVideo=true)`
  publica una sesión tipo vídeo (sin metadata, `BUFFERING` 1,4 s → `PLAYING`, sin acciones de salto) y Live gana la fila
  **Video test**. Home: switch renombrado a «Reproductor (música y vídeo)».
- **Animaciones de entrada:** `IslandEntranceEffect.kt` reescribe `drawSparks` (pulso radial, 58 chispas con cola de 3 tramos,
  halo + núcleo, destellos en cruz cada 7, 20 motas de polvo con parpadeo), `drawRadar` (glow radial, 4 anillos con doble trazo
  glow+núcleo y blip, barrido de 16 cuñas en estela que giran con la aguja, aguja con cabeza blanca y 5 ecos exteriores que se
  encienden al pasar el haz) y `drawWave` (4 olas con envolvente sin→0 en extremos, halo+brillo+núcleo, longitud de onda
  variable, fase opuesta arriba/abajo y cuentas de luz en las crestas). Descripciones de Home actualizadas.
- **Iconos y tic por píldora:** `IconCustomization.kt` añade `HOME_EDITABLE_SLOTS` (23 ranuras con fila real en Home),
  `OTHER_ICON_SLOTS` (Timer, Recording, Transfer, Barcode, Notes, Search → «Otros iconos (Demo/Lab)» en Ajustes) e
  `IconEditTarget(slot, includeTick)`. `IconCustomizationDialog.kt` se rehace como `IconSlotEditorDialog` (editor de UNA ranura:
  vista previa, chips de dibujos, colores y, si procede, sección del tic derecho con vista previa animada, cuadro y color;
  restablecer) + `OtherIconsDialog`. En Home cada `FeatureSwitchRow`/`StatusPulseSwitchRow` usa `EditableIconBubble` (burbuja con
  insignia de lápiz, glifo y color personalizados, atenuado en off): tocar la burbuja abre el editor de esa fila; el resto de la
  fila sigue conmutando el switch. Filas con aviso pero sin ranura (carga completa, maestro de avisos de estado) abren el editor
  del tic. Eliminada la sección global «Iconos de la píldora» de Home y el botón «Personalizar iconos» de Ajustes (quedan «Editar
  tic derecho» y «Otros iconos (Demo/Lab)»). Sin cambios de claves DataStore.
- **Tests:** nuevo `MediaSessionPolicyTest` (8) y +2 en `IconCustomizationTest` (cobertura de ranuras Home/Otros y reset por
  objetivo) → **67 core + 123 app = 190 unitarios OK**; 71 goldens sin cambios.
- **Verificación en emulador API 34 (debug, `emulator-5554`):**
  - Home muestra la burbuja con lápiz en cada fila y desaparece la sección global (`188_emulator_home_inline_icons.png`).
  - Tocar la burbuja de «Píldora de carga» abre su editor con Rayo/Eléctrico/Destello/Batería cargando/Estación de carga,
    colores y tic derecho (`189_emulator_inline_icon_editor.png`); elegir «Batería cargando» + «Turquesa» actualiza la vista
    previa (`190_emulator_inline_icon_editor_custom.png`); tras `force-stop`+relanzar persiste en DataStore y en la fila
    (`191_emulator_home_custom_icon_persisted.png`). La burbuja de «Aviso de carga completa» abre el editor solo-tic
    (`192_emulator_tick_editor.png`).
  - Animación de entrada en Home: chips Chispas/Radar/Ondulado con capturas de la vista previa en bucle
    (`193_emulator_entrance_section.png`, `194_emulator_entrance_{sparks,radar,wave}_{a,b,c}.png`); análisis de píxeles
    confirma píxeles de color fuera de la cápsula (Chispas hasta x 286–814, Radar 292–786, Ondulado 424–660).
  - Vídeo: Live → «Video test» → log `IslandMedia: Started test video session`; la fila «Media session» muestra título **Luma**
    (sin metadatos) y **Playing**; overlay de accesibilidad iniciado desde Home: píldora compacta de música sobre el launcher
    (`195_emulator_video_pill_overlay.png`), toque → tarjeta («Luma», sin duración) (`196_emulator_video_card_overlay.png`),
    toque en pausa → log `IslandMedia: onPause at 119425ms (video=true)` y la tarjeta se repliega (`197_emulator_video_card_paused.png`).
    Al ser una sesión sin metadatos, en pausa deja de ser «usable» y vuelve Idle (YouTube real sí publica metadatos y permanece).
- **Release 1.2.0:** `versionCode 6` / `versionName 1.2.0`; `releases/luma-1.2.0.apk` (1 698 079 B, v2 OK, zipalign OK, no
  debuggable; SHA-256 `9551c15708171226677d7fba8001aa9dd684ea5137d95ffade9e36b58a432ed5`), `luma-1.2.0-mapping.txt.gz`
  (2 480 184 B; SHA-256 `934437aba66e8a785b35872764bdf9bb0fb6fb089130c62ed679d9d1fc7b8ccd`), `SHA256SUMS.txt`,
  `RELEASE_NOTES.md` (novedades 1.2.0 + historial), `signing/README.md` y README (1.2.0, 190 tests, 71 goldens). Artefactos
  1.1.3 retirados de `releases/`. Publicada en GitHub como tag `v1.2.0` con el APK y el mapping como assets.

## Ronda 49 - Rondas 44 y 45: logos de WhatsApp/Telegram, Liquid Glass, guía del hueco, alto real y flechas de movimiento (release 1.3.0)

- **Logos de WhatsApp y Telegram por defecto (R44):** `ChatBrand { WhatsApp, Telegram }` en `island-core`
  (`NotificationItem.brand` e `IslandAlert.brand`), helper puro `events/ChatBrandKit.kt`
  (`chatBrandForPackage`: paquetes de WhatsApp / Business y Telegram / X / Plus → marca) conectado en
  `IslandOverlaySession` (item de notificación y pulso compacto). Nuevo `BrandAvatarBubble`/`BrandGlyphBubble`
  en `BrandIcons.kt`: la cápsula normal, la cápsula con hueco, la tarjeta de notificación y el pulso de
  mensaje muestran el logo de la app por defecto en lugar de la inicial (si el usuario cambia el dibujo
  del icono «Mensaje» manda su elección; el color personalizado tiñe el logo). `ChatBrandKitTest` (3).
- **Liquid Glass (R44):** `PillStyle { Solid (Normal), LiquidGlass }` en `IslandSettings` (DataStore
  `pill_style`). `ui/island/LiquidGlass.kt`: `drawLiquidGlassBase` (cuerpo esmerilado translúcido, cáusticas
  radiales del tema + acento del aviso, sombra interior, brillo diagonal, óvalos cáusticos) y
  `drawLiquidGlassOverlay` (banda de brillo superior, borde luminoso con gradiente, línea interior de
  refracción, destellos especulares y luz de lente inferior). Integrado en `IslandStage` (drawBehind +
  drawWithContent, radio del morph), `IslandStackCard`, `EntranceEffectPreview` y nuevo `PillStylePreview`
  (cápsula sobre fondo de colores). UI en Home → «Estilo de la píldora» (preview + chips Normal/Liquid
  Glass) y Ajustes → Apariencia. Por defecto Normal (goldens existentes intactos).
- **Hueco de cámara (R45):** la vista previa viva de la hoja (`buildHolePreviewView`) dibuja el hueco
  **relleno en rojo (#FF2438) con aro blanco + halo** sobre la píldora real, siguiendo ancho/alto en
  directo. Geometría: `IslandDimens.compactHeightWithHole` (máx(34, alto + 8): 30 dp → 38 dp),
  `compactRadiusWithHole`, `holeCenterInCapsule`; `cardHoleTopInset` usa el centro de la cápsula
  (22 dp → 21, 30 dp → 27). `IslandStage` usa `compactHeightDp`/`compactRadiusDp` en shell, cristal,
  contenido, `ChargingRing`, `IslandEntranceEffect`, `IslandPlacement`; el overlay recalcula margen
  superior contra el cutout, ventana compacta, altura de tarjetas y zona táctil. `IslandOverlaySession`
  aplica el inset del hueco a las tarjetas (`cardTopInsetDp = cardHoleTopInset`).
- **Flechas de movimiento (R45):** `IslandSettings.islandOffsetXDp/YDp` (+ `nudgeIslandPosition`,
  `resetIslandPosition`, `isDefaultPosition`, `cameraHoleActive` solo con desplazamiento 0), DataStore
  `island_offset_x_dp`/`island_offset_y_dp`. En Ajustes, **justo debajo de los sliders de ancho y alto**,
  panel «Mover la isla» con flechas ↑ ↓ ← → (paso 2 dp), indicador `X · Y dp` y botón **Restablecer**.
  `IslandPlacement` (Stage), `IslandEntranceEffect`, ventana compacta, zona táctil y margen superior
  aplican el desplazamiento; fuera del centro-arriba se usa la cápsula clásica.
- **Tests:** `CameraHoleGeometryTest` actualizado (+alto dinámico 30→38, radio 19, inset 27),
  `IslandSettingsTest` (+desplazamiento/flechas/límites/reset), `ChatBrandKitTest`, `MediaSessionPolicyTest`,
  `IconCustomizationTest` → **67 core + 127 app = 194 unitarios OK**. **80 goldens** (9 nuevos: 4 de marca
  WhatsApp/Telegram, 3 Liquid Glass, 2 de hueco alto 30 dp) grabados y verificados en emulador API 34.
- **Verificación en emulador API 34:** Home con secciones «Estilo de la píldora» y preview Liquid Glass
  (`199`–`200`); hoja de Ajustes con la píldora real arriba y el hueco rojo con aro blanco
  (`203_emulator_settings_hole_guide.png`); slider de alto 22 → 30 dp y resumen «Cápsula de 90 × 38 dp ·
  margen superior de tarjetas 27 dp» (`206_emulator_hole_arrows_tall.png`); flechas mueven a `X +2 dp · Y +2 dp`
  con «cápsula clásica sin hueco» y **Restablecer** vuelve a `X +0 · Y +0` y al resumen con hueco
  (`207`, `208`). El host del emulador sufrió cierres de `qemu-system-x86_64` (APPCRASH) en algunas sesiones
  con la vista previa de cristal; el dibujo de Liquid Glass, los logos y la cápsula alta quedan cubiertos
  por los goldens y los tests puros, y la hoja/flechas se verificaron en una sesión estable.
- **Release 1.3.0:** `versionCode 7` / `versionName 1.3.0`; `releases/luma-1.3.0.apk` (1 714 463 B, v2 OK,
  zipalign OK, no debuggable; SHA-256 `2387415bd6f39241b56f29752bdcb8ad6597863be1bbd4275df37791b5ceb090`),
  `luma-1.3.0-mapping.txt.gz` (2 506 275 B; SHA-256
  `d8e2985d77e85fd999f5b37187d3f991e07e36986fe94a3465939da5fecbe067`), `SHA256SUMS.txt`,
  `RELEASE_NOTES.md` (novedades 1.3.0 + historial), `signing/README.md` y README (1.3.0, 194 tests,
  80 goldens). Artefactos 1.2.0 retirados de `releases/`. Publicada en GitHub como `v1.3.0`.

## Ronda 50 - Ronda 46: Liquid Glass más cristalino, movimiento arreglado, tic individual por píldora, logos en Inicio y hoja sin cierres accidentales (release 1.3.1)

- **Liquid Glass refinado:** `LiquidGlass.kt` reescrito con cristal mucho más translúcido (alfa base ~0,36–0,58,
  escarcha azul hielo → azul profundo), cáusticas del tema/acento más intensas, brillo lechoso diagonal, blobs
  cáusticos, gotas de luz, halo exterior + borde luminoso de 6 paradas, doble línea de refracción, destellos
  especulares más largos y luz de lente inferior de 2 capas con glow; leve tinte central oscuro para legibilidad.
  Luminancia media del cristal en los goldens: ~110 → ~170/255 (glass_pill_idle/music/alert re-grabados).
- **Movimiento de la isla arreglado:** en `IslandOverlaySession.applySettings` los parámetros de la ventana compacta
  ahora se reconstruyen **siempre** (aunque el overlay esté oculto tras la app) y se aplican con `updateViewLayout` si
  está adjunta; antes solo se hacía con el overlay visible/en Compact y al volver se reutilizaban los antiguos.
  La píldora de vista previa de la hoja (`buildHolePreviewView`) también sigue a las flechas: usa
  `cameraHoleActive`, cápsula clásica al moverla, padding superior + offset Y y `offset(x = offsetX)`; al volver a
  0,0 reaparece anclada arriba-centro con la guía roja. Verificado en emulador: X +18 dp → ventana compacta `Luma`
  pasa de frame x 360 a 414 px; Restablecer vuelve a 0,0. Capturas `209` (vista previa movida) y `210` (overlay movido).
- **Tic individual por píldora:** nuevo `TickSlot` en `island-core` (26 dueños: carga, carga completa, batería baja,
  mensajes/llamadas WhatsApp y Telegram, llamadas, notificaciones, navegador, navegación, bloqueo, volumen,
  temporizador y 13 estados), `TickStyle` + `tickStyles: Map<TickSlot, TickStyle>` en `IslandSettings`, helpers
  `tickStyleFor/withTickStyle/resetTick/isTickCustomized(slot)/tickSlotFor(alert)`, persistencia DataStore
  `tick_glyph_/tick_shape_/tick_color_<TickSlot>`. `IslandAlert.tickSlot` explícito en pulsos de notificación, llamada,
  carga completa y batería baja; avisos usan su tick según ranura/marca. `IconSlotEditorDialog` edita el tic de su
  `tickSlot` (no global) y la vista previa usa ese tic. Eliminado «Editar tic derecho» de Ajustes → Iconos; cada fila
  de Inicio abre su editor con su tic propio. Compatibilidad: los campos globales antiguos siguen como valor por
  defecto. Goldens nuevos `hole_alert_whatsapp_custom_tick` y `hole_alert_telegram_custom_tick` (82 en total).
- **Logos de WhatsApp/Telegram también en Inicio:** `FeatureSwitchRow`/`EditableIconBubble` aceptan `brand`; las filas
  de mensajes y llamadas de WhatsApp/Telegram muestran su logo por defecto (respetando dibujo/color personalizados).
- **Hoja Apariencia, cámara y overlay:** `ModalBottomSheet` sustituido por un `Dialog` a pantalla completa con scrim,
  `Surface` al 94 % de altura, clickable neutral para absorber toques y `Column.verticalScroll`: el scroll ya no
  compite con el swipe-to-dismiss; solo cierran X, Listo, scrim o Atrás.
- **Tests/builds:** 67 core + 128 app = **195 unitarios OK**; **82 goldens** verificados; debug y release OK.
  **Release 1.3.1** (versionCode 8): `releases/luma-1.3.1.apk` (1 669 139 B, v2 + zipalign OK, SHA-256
  `c41fcb7378d94cd704936358465bd606bf5b113de6f76de9a391a9a14c61890a`), mapping gz, `SHA256SUMS.txt`,
  `RELEASE_NOTES.md`, `signing/README.md`, README y `docs/ITERATION_LOG.md` actualizados; tag/release `v1.3.1`.

## Ronda 51 - Ronda 47: selectores de opciones en carrusel horizontal (release 1.3.2)

- **Nuevo `ui/settings/ChoiceCarousel.kt`:** fila única con `horizontalScroll` + `spacedBy`, padding lateral y
  alineación centrada; sustituye `FlowRow` en los selectores de opciones para no ocupar varias líneas.
- **Aplicado en:** editor por píldora/aviso (`IconCustomizationDialog`: opciones de icono, colores, iconos de tic, cuadros
  de tic, color del tic), «Otros iconos», hoja de Ajustes (paleta de acento, estilo de píldora, widget en reposo,
  velocidad, animación de entrada, motor de overlay) e Inicio (chips de estilo de píldora y animación de entrada).
- **Tests/builds:** 195 unitarios OK; 82 goldens sin cambios; `assembleDebug`/`assembleRelease` OK. **Release 1.3.2**
  (versionCode 9): `releases/luma-1.3.2.apk` (1 669 143 B, v2 + zipalign OK, SHA-256
  `a35ce6e8482f15d7e941740d45c0d1caf785b44f2827a66647f3f549468e789f`), mapping gz, `SHA256SUMS.txt`,
  `RELEASE_NOTES.md`, `signing/README.md`, README y `docs/ITERATION_LOG.md`; publicada en GitHub como `v1.3.2`.
  Nota: el emulador host volvió a cerrarse por un APPCRASH de qemu durante la comprobación visual; el cambio es solo de
  disposición Compose y queda cubierto por compilación, tests y goldens.

## Ronda 52 - Ronda 48: logo de WhatsApp corregido, defaults esenciales, tarjetas centradas y hueco que sigue a la píldora (release 1.3.3)

- **WhatsApp:** `ic_brand_whatsapp.xml` con `android:fillType="evenOdd"` (globo con teléfono recortado; antes se
  rellenaba como mancha). Goldens de marca WhatsApp re-grabados (pill/hole/call/alert/glass) y los 82 goldens
  verificados en emulador.
- **Defaults esenciales:** `IslandSettings.DEFAULTS` activa solo Carga, Batería baja, Idle, Mensajes WhatsApp/Telegram,
  Llamadas, Reproductor, Linterna, Volumen, Bloqueo y Avisos de estado esenciales (Wi‑Fi, Auriculares, Bluetooth, Avión,
  No molestar); apaga Carga completa, llamadas WhatsApp/Telegram, Notificaciones genéricas, Navegador, Navegación, Tiempo,
  Tailscale y 8 estados no esenciales. `SettingsRepository` usa `DEFAULT_DISABLED_STATUS_PULSES` cuando no hay clave.
  `PillPolicy` desacopla categorías: WhatsApp/Telegram usan su switch, Navegador/Navegación el suyo, y «Notificaciones»
  solo aplica a notificaciones genéricas; overlay ya no exige `pillNotificationsEnabled` para chats. Tests de defaults/
  gating actualizados.
- **Tarjetas centradas:** `IslandPlacement` lee `controller.effectiveTravel()` en layout y multiplica offsetX/offsetY por
  `(1 - travel)`; `IslandEntranceEffect` hace lo mismo en draw. La píldora/avisos se desplazan, las tarjetas expandidas
  quedan centradas (y arriba) sin salirse de pantalla.
- **Hueco móvil:** `cameraHoleActive = cameraHoleEnabled` (se mantiene al mover; antes solo en 0,0). Hueco, guía roja/aro
  blanco, ventana compacta y vista previa siguen la posición; sirve para cámaras frontales en otras posiciones del
  dispositivo. Resumen de la hoja actualizado («movida (+x,+y) dp»).
- **Tests/builds:** 195 unitarios OK; 82 goldens OK; release 1.3.3 (versionCode 10): `releases/luma-1.3.3.apk`
  (1 669 163 B, v2 + zipalign OK, SHA-256 `1ccfaeabc622763f6f461072aa42f1a2358365b61cb3931473dd965ce818c674`), mapping gz,
  notas, README y `workflow_state.md`; tag/release `v1.3.3`.

## Ronda 53 - Ronda 49: Liquid Glass real con desenfoque de fondo y tarjetas de cristal (release 1.3.4)

- **Blur real:** `IslandOverlaySession.buildLayoutParams` añade `setBlurBehindRadius(24dp compacta / 36dp tarjeta)` +
  `FLAG_BLUR_BEHIND` en API 31+ si `isCrossWindowBlurEnabled`; `showMainWindow(force)` refresca la ventana fullscreen al
  cambiar de estilo; el diálogo de Ajustes aplica `window.setBackgroundBlurRadius(30dp)` en Liquid Glass. Scrim del 26 %
  al expandir tarjeta en `IslandStage`.
- **Cristal rediseñado (`LiquidGlass.kt`):** base escarchada clara y neutra (blanco azulado → gris azulado, alfa
  0,28–0,44), reflejos de tema muy suaves, brillo lechoso, velo central, sombra interior, cáusticas blancas y gotas;
  borde blanco nítido de 1,4 dp con halo exterior, doble línea de refracción, destellos y luz inferior casi blanca.
  Goldens `glass_pill_idle/music` y `glass_alert_message_whatsapp` re-grabados y 82 goldens verificados.
- **Tarjetas en cristal:** `LocalCardGlassAlpha` (1 normal, 0,34 en Liquid Glass) en `IslandCardContent`; los 16 fondos
  primarios de tarjeta (`IslandCards.kt` / `IslandCardsExtra.kt`, incluido Call con `backdrop` e Idle con
  `palette.gradient`) multiplican su alfa para dejar ver el cristal/desenfoque de detrás; el marco de cristal se dibuja
  encima del contenido en `IslandStage`. En Normal todo sigue opaco (goldens sin cambios).
- **Nota:** los dos casos golden nuevos de tarjeta de cristal se retiraron porque el host del emulador (qemu) se cerraba
  al renderizarlos; el resto de goldens (82) y los 195 tests unitarios pasan.
- **Release 1.3.4** (versionCode 11): `releases/luma-1.3.4.apk` (1 685 547 B, v2 + zipalign OK, SHA-256
  `6f6110b62746425e1a3e48e7438c68d271b3b5b72bfaca25adf8981c4eb5ac7f`), mapping gz, notas, README y
  `workflow_state.md`; tag/release `v1.3.4`.

## Ronda 54 - Ronda 50 (hotfix crítico): retirado el blur nativo que bloqueaba la pantalla de bloqueo (release 1.3.5, retira la 1.3.4)

- **Incidencia:** la 1.3.4 (blur nativo `FLAG_BLUR_BEHIND` + `setBlurBehindRadius` en overlays y
  `setBackgroundBlurRadius` en la hoja) dejó la pantalla de bloqueo del Nothing A065 (Android 16) sin responder.
  Verificado en el móvil: la ventana compacta `Luma` seguía con `blurBehindRadius=63` y la fullscreen con
  `blurBehindRadius=95`; al desactivar el servicio la pantalla volvió a responder y los overlays desaparecieron.
- **Corrección:** eliminado todo el blur nativo de ventana (`buildLayoutParams`, `applySettings`/`showMainWindow(force)`,
  diálogo de Ajustes). Añadida protección con `KeyguardManager.isKeyguardLocked`: con el móvil bloqueado la ventana
  fullscreen nunca es `Touchable` (siempre `NOT_TOUCHABLE`), evitando capturar gestos/PIN/huella; la compacta mantiene
  solo su región superior. Se conserva el rediseño visual del cristal y las tarjetas translúcidas.
- **Publicación:** release **v1.3.4 eliminada de GitHub** (release + tag) y artefactos retirados de `releases/`.
  Nueva **release 1.3.5** (versionCode 12, `releases/luma-1.3.5.apk`, 1 669 163 B, SHA-256
  `aa439c43cd10c757354c0869e91511ee26e1b230d70498b43409806818d8daa2`, mapping gz `b0fbaa3f…271c7f8`), instalada en
  el Nothing A065 por encima de la 1.3.4 y verificada: overlays sin `BLUR_BEHIND` y fullscreen `NOT_TOUCHABLE`,
  servicio de accesibilidad reactivado. 195 tests unitarios y 82 goldens OK.

## Ronda 55 - Ronda 51: hoja de Ajustes a pantalla completa, acceso arriba en Inicio, sin animación duplicada ni ajuste vertical inútil (release 1.3.6)

- **Hoja de Ajustes:** `DialogWindowProvider.window.setLayout(MATCH_PARENT, MATCH_PARENT)` + `setDimAmount(0)`;
  caja con `statusBarsPadding` y `Surface.fillMaxSize`; `Column` con `fillMaxSize().navigationBarsPadding().verticalScroll()`
  para que no se recorte por arriba y «Restablecer valores»/«Listo» siempre sean accesibles.
- **Inicio:** botón «Apariencia, cámara y overlay» movido justo debajo de la tarjeta de estado «Isla flotante activa»;
  eliminado del pie.
- **Sin duplicado:** «Animación de entrada» eliminada de Ajustes → Avisos (queda solo en Inicio con preview y chips).
- **Ajuste vertical (arriba) eliminado:** no producía efecto con el hueco de cámara activo; las flechas y Restablecer
  cubren el desplazamiento vertical y horizontal.
- **Tests/builds:** 195 unitarios OK; 82 goldens sin cambios; `assembleDebug`/`assembleRelease` OK. **Release 1.3.6**
  (versionCode 13): `releases/luma-1.3.6.apk` (1 669 163 B, v2 + zipalign OK, SHA-256
  `e24ae1a728363cb4759dfd7fd3f52048b671ad64544ef3e402fdf6c8292700e3`), mapping gz `33cc8a4e…8ea777`, notas, README y
  `workflow_state.md`; publicada como `v1.3.6`. El Nothing A065 no estaba conectado al publicar esta ronda (se instalará
  en cuanto vuelva a conectarse).

## Ronda 56 - Ronda 52: icono de WhatsApp circular tipo app (sin publicar release)

- **BrandIcons.kt:** nuevo `BrandGlyph(brand, size, tint)`: WhatsApp pinta un **círculo verde sólido con el glifo
  blanco** de WhatsApp dentro (nítido a 16–40 dp, como el icono real de la app); Telegram se mantiene igual. Usado en
  `BrandAvatarBubble` (píldora/tarjeta/pulso de mensaje), `BrandGlyphBubble` (pulso), `CallOriginBrandIcon` (llamadas) y
  `HomeScreen` (fila Mensajes/Llamadas de WhatsApp con contenedor transparente para no duplicar círculo).
- **Goldens:** 7 goldens de marca WhatsApp re-grabados en emulador (`pill_notification_whatsapp`,
  `hole_pill_notification_whatsapp`, `hole_alert_message_whatsapp`, `hole_alert_whatsapp_custom_tick`,
  `glass_alert_message_whatsapp`, `pill_call_whatsapp_ringing`, `hole_pill_call_whatsapp_ringing`); 82 goldens OK.
- **Verificación visual:** captura `C:\Users\null221\Desktop\luma_whatsapp_icon_final.png` abierta en el PC y aprobada
  por el usuario. 195 tests unitarios OK. **Sin release ni bump de versión** (a petición del usuario hasta nuevo aviso).
- **R52b (icono definitivo):** el vector anterior con `evenOdd` se pintaba deforme en Android; sustituido
  `ic_brand_whatsapp.xml` por un vector simple (burbuja blanca con teléfono, viewport 448×512, sin `evenOdd`) y glifo
  al 80 % dentro del círculo verde. 7 goldens de marca WhatsApp regenerados desde emulador; 82 goldens OK y tarjeta de
  prueba visible en el launcher.

## Ronda 57 - Ronda 53: tamaño de píldora customizable (ancho y alto) con mínimos legibles (sin publicar release)

- **Geometría pura (`IslandDimens`):** nuevas constantes y helpers `PILL_WIDTH_MIN_DP 80`, `PILL_WIDTH_MAX_DP 340`,
  `PILL_HEIGHT_MAX_DP 56`, `pillMinWidth`, `pillMaxWidth(screenWidthDp)`, `pillWidthFor`, `pillMinHeight`,
  `pillHeightFor`, `pillRadiusFor`; `cardHoleTopInset` acepta el alto real de la píldora. En Automático (`null`) el
  resultado es idéntico al cálculo histórico (goldens existentes sin cambios). En manual el ancho es uniforme para
  todas las píldoras compactas y se acota a `max(mínimo, ancho natural del ítem)..min(340, pantalla−16)`; el mínimo con
  hueco activo es `anchoHueco + 68 + 10` (cubre `10:05`; 100 dp con hueco 22) y sin hueco 118 dp (notificación); el alto
  mínimo es 34 dp o el que exija el hueco (38 dp con hueco de 30) y el máximo 56 dp; radio siempre alto/2.
- **Datos:** `IslandSettings.pillWidthDp/pillHeightDp` (null = Automático) + `normalizedPillWidthDp`,
  `normalizedPillHeightDp`, `isPillSizeCustomized`, `resetPillSize()`; DataStore `pill_width_dp`/`pill_height_dp`
  (`-1` = Automático).
- **UI (`IslandSettingsSheet`):** sección «Tamaño de la píldora» en Hueco de cámara con explicación de mínimos/máximos,
  dos sliders (Ancho/Alto) con etiqueta `Automático · X dp` / `Manual · X dp`, botón «Automático» por slider y
  «Restablecer tamaño de la píldora».
- **Integración:** `IslandStage` (alto/radio/ancho, inset de tarjetas, key del `LaunchedEffect`), `IslandOverlaySession`
  (`buildLayoutParams` ventana Tight con sonda `10:05`, `computeTouchableRect`, preview de la hoja, `computeTopOffsetDp`),
  `LiquidGlass` `PillStylePreview` con `BoxWithConstraints` para no salirse del ancho disponible.
- **Tests/goldens:** 68 core + 129 app = **197 unitarios OK** (clamps, mínimos/máximos, ancho uniforme, alto con hueco,
  normalización y reseteo); **84 goldens OK** (nuevos `hole_pill_idle_custom_min` y `hole_pill_music_custom_max`).
- **Demo en emulador API 34:** mínimo `Manual · 100 dp` / `Manual · 34 dp` y máximo `Manual · 340 dp` / `Manual · 56 dp`
  (persistidos en DataStore); overlay en launcher mostrando la píldora Idle a ambos tamaños.
- **Sin release ni bump de versión** (a petición del usuario).

## Ronda 58 - Ronda 54: pulso de bloqueo único y píldora pasiva en la pantalla de bloqueo (sin publicar release)

- **`LockPulseGate` (nuevo, puro):** deduplica los pulsos de estado; `onLocked()` solo devuelve true en la transición a
  bloqueado y `onUnlocked()` solo en la transición a desbloqueado. `IslandOverlaySession.start()` lo reinicia.
- **Pulsos:** SCREEN_OFF → «Locked» una vez; SCREEN_ON estando bloqueado → no repite pulso (solo resincroniza el estado
  táctil); SCREEN_ON desbloqueado → resincroniza; USER_PRESENT/descartar keyguard → «Unlocked» una vez. Guarda en
  `onKeyguardDismissed`: si `isKeyguardLocked` sigue true o la pantalla no es interactiva (accesibilidad), se ignora
  USER_PRESENT/lectura transitoria (evita el pulso de desbloqueo falso al encender estando bloqueado).
- **Pantalla bloqueada no interactiva:** `syncCompactTouchability` añade/quita `FLAG_NOT_TOUCHABLE` a la ventana
  compacta según keyguard (la píldora se ve, pero los toques van a la pantalla de bloqueo); `computeTouchableRect`
  devuelve `Rect()` con keyguard; `onIntent` ignora cualquier gesto con keyguard bloqueado; el colector de estado
  colapsa una tarjeta `Expanded` si el keyguard está bloqueado; `applyOverlayWindows` mantiene la principal en
  `Passthrough`. `IslandAccessibilityService` notifica las transiciones de keyguard y siembra `lastKeyguardShowing` al
  conectar.
- **Tests:** `LockPulseGateTest` (4 tests) → **68 core + 133 app = 201 unitarios OK**; **84 goldens OK**
  (`connectedDebugAndroidTest`).
- **Emulador API 34:** ciclos bloquear → encender estando bloqueado → tap en píldora → desbloquear → tap; se verificó
  1 solo `pulseLock locked=true` por bloqueo, `compact pill touchable=false`, tap ignorado, 1 solo `pulseLock
  locked=false` al desbloquear, `touchable=true` y tarjeta abriéndose de nuevo; bloquear con tarjeta abierta la colapsa.
- **Sin release ni bump de versión**; cambios pendientes de commit.


## Ronda 65 - Panel de personalización por píldora (rama `feature/pill-customization-panel`)

- **Pedido:** panel de personalización por píldora inspirado en las capturas de referencia, con selector izquierda/derecha,
  vista previa de cada píldora y controles de contenido, icono, color, estilo del icono (tono/relleno/simple), forma, efecto,
  variante de contenido, animación, velocidad y botón de evento en vivo.
- **Modelo y persistencia (`data/PillCustomization.kt`):** `PillSide`, `PillContentVariant` (Original/Compacto/Destacado),
  `PillContentAnimation` (Fija/Pulso/Brillo), `PillIconFill`, `PillIconShape`, `PillIconEffect`, `PillSideStyle` y
  `PillCustomization`; clave estable `pillCustomKey(slot, tickSlot)` y resolución por píldora (`IslandItem.pillCustomKey()`).
  DataStore `pill_customizations` con codificación compacta por lados; el decodificador acepta entradas antiguas de 7 campos,
  ignora valores corruptos y limpia entradas completamente por defecto. `resetIconCustomization()` también limpia el panel.
- **Render (`PillCustomizationRender.kt`):** `PillCustomizationProvider` publica el estilo de cada lado; `effectiveSlotLook`
  resuelve glifo, color, relleno, forma, efecto, variante y animación del icono/tic; `effectiveTickLook` fusiona el tic guardado
  con el lado derecho. Integrado en `IslandStage`, `IslandOverlaySession` (calibración), `LiquidGlass`, `AnimatedTick`,
  `IconStyle`, `IslandPillContent` y `IslandHolePill`; los valores por defecto reproducen el look diseñado bit a bit.
- **Panel (`PillCustomizationPanel.kt`):** cabecera con cierre y restablecer todo; héroe de vista previa en vivo sobre cápsula
  negra con botones Izq./Der. a ambos lados, indicador de lado editado, restablecer lado, tira de aviso de ejemplo cuando la fila
  tiene píldora + tic, y botón **Mostrar evento** que reproduce el aviso con la animación del tic. Pestañas:
  - **Contenido:** variante, animación y velocidad (0,5×–2×) con estado deshabilitado en Fija.
  - **Icono:** chips de glifo del slot izquierdo o del tic derecho; avisos informativos si el lado no tiene icono/tic.
  - **Color:** 16 opciones (Automático + 15 colores), tarjeta de color actual y sincronización con `iconColors`/`tickStyles`.
  - **Estilo:** relleno, forma y efecto con muestras visuales; el lado derecho sin tic explica que solo muestra un valor.
  `IconSlotEditorDialog` delega en el panel para que Inicio, estados y ticks abran el mismo editor.
- **i18n:** 76 claves nuevas (incluidas Variante de contenido, animación, velocidad, relleno/forma/efecto, hints y avisos de
  ejemplo) en ES/EN/FR/PT; catálogos con 1196 claves.
- **Tests y goldens:** `PillCustomizationTest` (9 tests: defaults, edición por lado, round-trip, compatibilidad heredada,
  reset, claves de ítems/avisos y preview de todos los destinos de Inicio) → **219 unitarios OK** (70 core + 149 app). 4 goldens
  nuevos (`hole_pill_charging_custom_panel`, `pill_charging_custom_panel`, `hole_alert_charging_custom_panel`,
  `alert_charging_custom_panel`) → **91 goldens OK** en `emulator-5554`; el helper de goldens ahora envuelve las píldoras y avisos
  con `PillCustomizationProvider`.
- **Builds:** `assembleDebug` y `assembleRelease` OK (release R8 1 818 683 B). Sin bump de versión ni release.
- **Verificación:** emulador API 34 en inglés (panel de Carga, cambio a lado derecho, Estilo → Relleno en el tic, Color) y
  Nothing A065 en español (Destacado + Pulso + 1,5× + Mostrar evento; el aviso de ejemplo grande y la tira secundaria se
  ocultan durante el evento para no duplicarse). Sin acciones reales de mensajería/llamadas. Rama local
  `feature/pill-customization-panel`; pendiente de revisión del usuario antes de commit/merge.


## Ronda 66 - Vista previa fiel y botón Listo visible en Nothing (revisión del usuario)

- **Hallazgos:** la vista previa del panel dibujaba un contenido sin hueco dentro de una cápsula fija de 214×40 dp,
  así que no coincidía con la píldora real de la app (con hueco de cámara, 90 dp y anillo de carga); el aviso de ejemplo
  se mostraba estrecho y con el tic pegado al texto en vez de en el ala derecha; el fondo oscuro reducía el contraste.
  En Nothing A065 (gesto, Android 16) el botón «Listo» de Ajustes de isla quedaba cortado por la barra de gestos porque
  `navigationBarsPadding()` dentro del diálogo no reservaba el espacio físico.
- **Vista previa real (`PillCustomizationPanel.kt`):**
  - `previewPillGeometry()` usa las mismas funciones que el overlay: `pillWidthFor`, `pillHeightFor`, `alertWidthWithHole`
    y `alertWidth`, con el hueco/ancho/alto calibrados y el tamaño manual de píldora.
  - `RealPillPreview` dibuja la cápsula a tamaño real (con `IslandHolePillContent`/`IslandHoleAlertPillContent` si el hueco
    está activo), acabado normal o Liquid Glass, `ChargingRing` cuando la píldora es Carga y un corte oscuro central que
    representa la cámara física. Solo se escala si la cápsula real excede el ancho disponible.
  - El aviso de ejemplo tiene tarjeta propia a todo el ancho (el título largo «Cargando · 82%» ocupa ~289 dp con hueco 22)
    y se muestra con la misma alineación que en la app: icono en el ala izquierda, título + tic en el ala derecha.
    En filas solo-aviso el panel ocupa todo el ancho y los botones Izq./Der. quedan justo debajo.
  - Fondo de ambas tarjetas de vista previa: degradado azul claro `#F2F6FD → #C4D3EA` con borde claro; la cápsula negra y
    el hueco contrastan claramente. «Mostrar evento» repliega el pop y reinicia el tic del aviso; Pulso/Brillo se animan
    de verdad (comprobado en Nothing con dos capturas separadas 350 ms: 2 437 píxeles cambiados en icono/tic).
- **Ajustes de isla (`IslandSettingsSheet.kt`):** se quita `navigationBarsPadding()` del scroll y se añade padding inferior
  de contenido `maxOf(64f, 18f + inset físico de navegación/sistemaGestos)` calculado con `WindowManager.currentWindowMetrics`.
  En Nothing A065 el botón «Listo» y su borde redondeado quedan completamente visibles por encima de la píldora de gestos;
  en emulador sigue funcionando.
- **Tests y builds:** nuevo test `live preview uses the exact overlay geometry for hole mode, flat mode and custom sizes`
  → **220 unitarios OK** (70 core + 150 app); **91 goldens OK** en `emulator-5554`; `assembleDebug` y `assembleRelease`
  OK (release R8 1 835 067 B). Sin release ni bump de versión; APK debug actualizado instalado en emulador y Nothing.


## Ronda 67 - Relleno, forma y efecto en todas las píldoras

- **Causa:** varios renderers no pasaban por `SlotIconBubble`/`effectiveSlotLook`: Carga y el clima de Idle usaban `SlotIcon`
  (glifo desnudo, ignoraba relleno/forma/efecto), Mensajes/Notificaciones pintaban siempre logo de marca o avatar, Tailscale
  leía solo el glifo/color heredados y no el estilo del lado izquierdo, y Filled/Simple con color Automático heredaban
  contenedores translúcidos o tints oscuros poco legibles. Los avisos genéricos sin slot (Info/Navegación) tampoco ajustaban
  el relleno.
- **Correcciones:**
  - `PillCustomizationRender.kt`: `effectiveSlotLook` calcula un acento sólido de reserva para Filled/Simple cuando no hay
    color explícito (contenedor opaco diseñado, o tint brillante, o acento indicado por el llamador); Simple usa el color
    legible en vez de un tint oscuro invisible. `leftStyleHasChip`, `leftSlotOverridesBrand`, `leftSlotColorOverride`,
    `leftSlotOptionId` y `TailscaleSlotIcon` centralizan la resolución.
  - `IconStyle.kt`: `SlotIcon` (Carga, clima de Idle) cambia a chip (`IconBubble`, 22/17/16 dp con tamaños de icono propios)
    en cuanto hay Filled/Simple o forma/efecto distintos de círculo/ninguno; con el estilo por defecto sigue siendo el glifo
    desnudo (goldens intactos). `SlotIconBubble` acepta `defaultAccent` (Volume desbloqueado usa Sky).
  - `IslandPillContent.kt` / `IslandHolePill.kt`: Mensajes/Notificaciones usan `SlotIconBubble(Message)` cuando el lado
    izquierdo está personalizado (glifo, color, relleno, forma o efecto) y mantienen logo WhatsApp/Telegram o avatar inicial
    con el estilo por defecto; Tailscale usa `TailscaleSlotIcon` (padlock animado o glifo estático con chip cuando se pide);
    el aviso genérico Info/Navegación aplica color/relleno/forma/efecto/animación; el texto Tailscale On/Off acepta color y
    movimiento del lado derecho.
  - `PillCustomizationPanel.kt`: aviso en Icono/Estilo del clima de Idle cuando el widget está en Reloj o sin Tiempo activo,
    explicando que el icono solo aparece con Tiempo / Reloj + tiempo y lectura real; 2 claves i18n nuevas ES/EN/FR/PT.
- **Pruebas y verificación:** 220 unitarios OK (70 core + 150 app); 91 goldens OK tras regrabar solo
  `hole_pill_charging_custom_panel` y `pill_charging_custom_panel` (el resto, incluidos defaults y estilos heredados,
  siguen pasando sin cambios). Emulador API 34: Carga → Filled muestra chip verde con rayo oscuro en píldora y aviso;
  Rombo + Resplandor se aplican en ambos; Mensajes de WhatsApp → Filled sustituye el logo por el chip de burbuja verde en
  píldora y aviso, y con estilo por defecto vuelve el logo. Release R8 1 835 383 B. Nothing A065 desconectado durante la
  verificación final de esta ronda (se verificó allí la ronda 66).


## Ronda 68 - Respaldo Open-Meteo y avisos IP/GPS (probado en Nothing Phone 2 / A065)

- **Motivo:** en el Nothing Phone 2 la app del tiempo de Nothing (`com.nothing.weather` 3.6.2) no publica una notificación
  con el tiempo actual (solo alertas de cambio/precipitación sin temperatura) y su proveedor de datos está protegido por firma.
  La lectura por notificación de Luma sí funcionó con la notificación de prueba y con una notificación real de Google
  (`com.google.android.googlequicksearchbox`: «10° Parcialmente nublado · Loja»), pero no debe depender de que exista.
- **Respaldo (`events/WeatherOnline.kt`):** Open-Meteo público sin cuenta/clave ni app aparte. Ubicación:
  - **GPS/red** si Luma tiene `ACCESS_FINE_LOCATION` o `ACCESS_COARSE_LOCATION` (última posición reciente o petición actual
    con timeout de 4,5 s; geocodificación inversa para la ciudad).
  - **IP (aprox.)** si no hay permiso o no hay fijación: `ipwho.is` → `ipapi.co` → `ipinfo.io` como alternativas.
  - Previsión: temperatura, sensación, máx/mín, humedad, viento km/h, UV y condición WMO; `sourceApp = "Open-Meteo"`,
    `locationSource = "IP" | "GPS"`.
- **Prioridad y refresco:** `WeatherSource` marca la frescura de la notificación (30 min) y `publishOnline()` no la pisa salvo
  `force = true` (botón Actualizar o concesión de GPS). `AppGraph` expone `weatherOnline`, refresca al arrancar y cada 30 min
  (5 min si falla). La tarjeta de clima muestra «vía Open-Meteo · IP/GPS» mediante `WeatherReading.locationSource` →
  `IslandItem.weatherSource`.
- **Avisos visibles:** `WeatherSourceNotice` en Inicio bajo el interruptor «Tiempo» (solo si está activo): título
  «Tiempo real · Open-Meteo» o «Tiempo · app del teléfono», resumen, insignia **Ubicación por IP (aprox.)** / **Ubicación por GPS**
  / **Notificación del teléfono**, texto explícito de aviso IP (aproximada, puede fallar con VPN/datos compartidos, no usa GPS)
  o GPS (ubicación del dispositivo para Open-Meteo), y botones **Actualizar** / **Permitir GPS** (o Usar GPS). Live muestra
  la fuente/método y una insignia IP/GPS. i18n ES/EN/FR/PT (24 claves nuevas; 1220 claves por catálogo).
- **Verificación en Nothing A065:** instalada la build debug actual (misma firma, datos conservados). Con la app del tiempo
  de Nothing restaurada a su estado original:
  - Respaldo IP: `IslandWeather: Weather updated from Open-Meteo (IP): 12° Despejado · Loja`; la tarjeta de Inicio muestra
    «Tiempo real · Open-Meteo», «12° Despejado · Loja», insignia «Ubicación por IP (aprox.)», «Aviso IP…» y «Permitir GPS».
  - Notificación real: al conectar el listener, Luma leyó la notificación activa de Google (`10° Parcialmente nublado · Loja`)
    y la tarjeta mostró «Tiempo · app del teléfono» + «Notificación del teléfono».
  - GPS: pulsado «Permitir GPS» → diálogo de Android → «Precisa» → «Mientras se usa la aplicación» →
    `IslandWeather: Weather updated from Open-Meteo (GPS): 12° Despejado · Loja`; la tarjeta muestra insignia
    «Ubicación por GPS», «Aviso GPS…» y solo «Actualizar».
  - Permisos concedidos en el teléfono para la prueba: acceso a notificaciones y `POST_NOTIFICATIONS` de Luma, y ubicación
    precisa de Luma. `com.nothing.weather` quedó con su permiso de notificaciones revocado y su interruptor de notificaciones
    desactivado como al inicio.
- **Emulador API 34:** `Open-Meteo (IP): 13° Despejado · Loja` y `Open-Meteo (GPS): 10° Nublado · Mountain View` (geo fix
  -3.5986/37.1773, permiso concedido por adb); tarjeta de Inicio con insignia IP y aviso visibles.
- **Tests/builds:** `WeatherOnlineTest` (6 tests: URL, códigos WMO, parseo de previsión, rechazo de JSON inválido, IP de
  ipwho.is/ipapi.co/ipinfo.io, etiqueta «Open-Meteo · IP/GPS» en la tarjeta) → **226 unitarios OK** (70 core + 156 app);
  **91 goldens OK**; `assembleDebug` y `assembleRelease` OK (release R8 1 837 939 B). Sin release ni bump de versión.


## Ronda 69 - Signal/Discord, iconos de marca y contacto Nombre/Foto

- **Signal y Discord (mensajes + llamadas):** nuevos `SignalKit` (`org.thoughtcrime.securesms`, azul #3A76F0) y
  `DiscordKit` (`com.discord`, blurple #5865F2) sobre el mismo `VoipKit` que WhatsApp/Telegram: detección de paquetes y
  tags de prueba, extracción de remitente/mensaje, llamadas entrantes/en curso (CallStyle, categoría call, acciones
  Answer/Decline/HangUp/Mute), clave propia (`call:signal` / `call:discord`), `CallOrigin.Signal/Discord`, ticks
  `SignalMessages/DiscordMessages/SignalCalls/DiscordCalls`, switches `signalMessages/Calls`, `discordMessages/Calls`
  (mensajes ON, llamadas opt-in por defecto), filas en Inicio y Live, receptores `SignalTestReceiver`/`DiscordTestReceiver`
  y helpers `SignalTest`/`DiscordTest` con `VoipTestSupport`. `PillPolicy` y `ChatBrandKit` reconocen las 4 apps.
- **Iconos propios de la app en personalización:** para filas de mensajes (WhatsApp, Telegram, Signal, Discord) el panel
  muestra como primera opción el icono de marca (`brand_whatsapp`, `brand_telegram`, `brand_signal`, `brand_discord`),
  seleccionado por defecto; los glifos genéricos siguen disponibles y cambiarlos actualiza también la burbuja de Inicio.
  `BrandGlyph`/`BrandAvatarBubble`/`BrandGlyphBubble` usan círculo sólido + glifo blanco para WhatsApp, Signal y Discord;
  `SlotBrandIcon` mantiene el icono de marca al aplicar color/relleno/forma/efecto/animación (en lugar de sustituirlo por
  una burbuja genérica) y los samples de Estilo muestran el icono de marca. Drawables nuevos `ic_brand_signal.xml` e
  `ic_brand_discord.xml`.
- **Contacto Nombre/Foto:** `MessageContactDisplay` (Contador por defecto / Nombre / Foto) en `PillCustomization`,
  serializado como cuarto campo con decodificación compatible con entradas antiguas. En la pestaña Contenido aparece
  «Contacto en la píldora» con las tres tarjetas; según la captura de ejemplo, sustituye el contador del ala derecha por
  el nombre en color de marca (`Emma` en WhatsApp) o una foto circular del contacto. La foto real se extrae de
  `MessagingStyle` `sender_person.icon` o `notification.largeIcon`, se rasteriza a 96 px y se guarda en
  `IslandArtworkStore` (`avatarPhotoId` en `GroupedNotification`/`NotificationItem`); si no hay foto se muestra el avatar
  con la inicial. La vista previa usa un retrato sintético para la opción Foto. `pillShowsSenderName` + geometría:
  `IslandDimens.contactNameWingExtra` crece ambas alas simétricamente (hasta 10 caracteres; el resto se elide) para que
  «Emma» quepa completa; el contador gana 2 dp por ala para no cortarse con fuentes anchas (3 goldens actualizados).
- **Pruebas:** `SignalDiscordKitTest` (5 tests: paquetes/marcas/claves, remitente/mensaje, llamadas Signal voz/vídeo,
  llamadas Discord entrantes/en curso y rechazo de mensajes o call-log, switches independientes);
  `PillCustomizationTest` ampliado (contact display round-trip/compatibilidad, marcas Signal/Discord y previews);
  `CameraHoleGeometryTest` actualizado (ancho de contador/nombre y hueco centrado) → **233 unitarios OK** (70 core + 163
  app). **97 goldens OK** en `emulator-5554`: actualizados `hole_pill_notification`, `..._whatsapp`, `..._telegram`;
  nuevos `hole_pill_notification_signal`, `hole_pill_notification_discord`, `hole_pill_notification_whatsapp_name`,
  `hole_pill_notification_whatsapp_brand_diamond`, `hole_alert_message_signal`, `hole_alert_message_discord`.
- **Verificación en Nothing A065:** panel de WhatsApp → Contador/Nombre («Emma» completo en verde tras ampliar la cápsula)/
  Foto (retrato circular) en la vista previa; pestaña Icono con chip «WhatsApp» (icono de marca) seleccionado y chip
  «Signal» en la fila de Signal; Live publicó «Prueba de mensaje de Discord» y «Prueba de llamada de Signal» y mostró
  «Publicado: Alex» y «Llamada entrante de voz · Emma». También quedaron notificaciones de prueba en la sombra del
  teléfono (se pueden descartar). Release R8 1 857 527 B. Sin release ni bump de versión.


## Ronda 70 - Tarjeta del clima: paisaje nocturno, luna y hora correcta

- **Día/noche fiable:** `WeatherReading` e `IdleItem` llevan `isDay: Boolean?`. Open-Meteo añade `is_day` a `current` y se
  parsea (0/1) en `WeatherOnline.parseForecast`; `WeatherKit.applyToIdle` lo copia a la tarjeta y `WeatherSource` lo
  incluye en la firma para que un cambio día→noche actualice la tarjeta aunque la temperatura no cambie. Las notificaciones
  de la app del tiempo no traen el flag: `WeatherKit.isNight(timeLabel, isDay)` usa el flag del proveedor si existe
  (amanecer/atardecer reales de Open-Meteo) o, si no, la hora 24 h de la píldora: noche de 19:00 a 05:59, día de 6:00 a
  18:59; etiquetas inválidas caen a día sin romper nada.
- **Diseño nocturno (`IslandCards.IdleCard`):** paletas nocturnas propias por condición (azul profundo/índigo, halos de luna
  pálidos, nubes tenues), halo de luna, **luna creciente** (diferencia de dos óvalos), bruma de horizonte, 30 estrellas
  deterministas con algunos destellos en cruz y cordilleras más oscuras. El sendero diurno (sol, halo cálido, nubes, lluvia,
  nieve, niebla, cordilleras y paletas) queda exactamente igual: todos los goldens diurnos siguen pasando sin cambios.
- **Chip de acceso a la app del tiempo:** de noche el icono de condición cambia a **luna** (`DarkMode`) para despejado y
  `NightsStay` (luna + nube) para parcialmente nublado; nublado/lluvia/tormenta/nieve/niebla conservan su glifo con el tinte
  nocturno. Si el usuario eligió un icono personalizado para «Clima en reposo», se respeta.
- **Pruebas:** `IdleDayNightTest` (límites 19:00/05:59/6:00/18:59, prioridad de `is_day`, URL con `is_day`, parseo 0/1,
  `applyToIdle`, lecturas sin flag) → **236 unitarios OK** (70 core + 166 app). **98 goldens OK** en `emulator-5554`:
  `card_idle_weather` (día) sin cambios y nuevo `card_idle_weather_night` con cielo estrellado, luna creciente, chip con
  luna y paisaje oscuro revisado visualmente. Builds debug y release OK (release R8 1 857 527 B). Sin release ni bump.


## Ronda 71 - Release 1.7.0 (merge a main y publicación)

- **Merge:** `feature/pill-customization-panel` (`dafc0e4`) integrada en `main` por fast-forward (la rama ya contenía
  los commits de licencia de `origin/main`) y subida a `origin/main`.
- **Versión:** `versionCode 17` / `versionName 1.7.0` en `app/build.gradle.kts`; 236 tests unitarios OK (70 core + 166
  app), 98 goldens OK, `assembleRelease` firmado y zipaligned (certificado `78:F0:…:AE:25`).
- **Artefactos:** `releases/luma-1.7.0.apk` (1 857 527 B, SHA-256
  `060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353`), `releases/luma-1.7.0-mapping.txt.gz`
  (2 656 913 B, SHA-256 `50d07c928441327d4ef5ad1436aa37a923d684fe1840a8c6b53ea62a3d697942`), `SHA256SUMS.txt` y
  `RELEASE_NOTES.md` en inglés solo con las novedades de 1.7.0 (panel de personalización por píldora y vista previa fiel,
  Signal/Discord mensajes y llamadas, iconos propios de marca, contacto Nombre/Foto, respaldo Open-Meteo con avisos
  IP/GPS, tarjeta de clima nocturna con luna creciente, arreglos de Estilo y hoja de Ajustes, licencia MIT + Commons
  Clause).
- **READMEs:** ES/EN/FR/PT actualizados a 1.7.0 con tamaño 1,86 MB, SHA-256 nuevo, enlaces a `luma-1.7.0.apk` y
  `luma-1.7.0-mapping.txt.gz`, contadores 236 tests / 98 goldens.
- **Publicación:** commit de release en `main`, tag `v1.7.0` y release de GitHub `Luma 1.7.0` con el APK y el mapping
  comprimido como assets (cuerpo = `releases/RELEASE_NOTES.md`).


## Ronda 72 - Capturas reales en Nothing Phone 2 y READMEs actualizados (aviso de Play Protect)

- **Capturas reales en Nothing A065 con Luma 1.7.0 instalada:** panel de personalización por píldora (Contacto Nombre y Foto, pestaña Icono con
  icono de marca), píldora de Signal con «Emma», píldora de Discord con «Alex», píldora y tarjeta de llamada entrante de Signal, tarjeta de
  mensaje de Discord con respuesta inline, píldora de llamada de Discord y tarjeta del clima nocturna real (luna creciente, estrellas, nubes,
  lluvia y cordilleras oscuras) más el aviso de ubicación por IP de Open-Meteo en Inicio. En el teléfono se usaron notificaciones de prueba de
  Luma desde Live, se ajustó temporalmente la posición de la isla para poder tocar las píldoras (la barra de estado interceptaba el toque en
  la parte superior) y se restauró después la posición y el ajuste del hueco de cámara.
- **Assets curados:** `docs/readme/pills.png` (píldoras reales del Nothing), `customization.png` (tres vistas del panel), `messages.png`
  (tarjetas de mensaje/llamada + píldoras de Signal/Discord), `weather.png` (clima nocturno + aviso IP/GPS) y `overlay.jpg` (píldora de Signal
  sobre el launcher).
- **READMEs ES/EN/FR/PT:** secciones de capturas actualizadas (píldoras, mensajes y llamadas, personalización por píldora, clima nocturno y
  Open-Meteo; retirada la sección antigua de iconos con capturas de emulador); tabla de funciones con panel de personalización por píldora,
  chats WhatsApp/Telegram/Signal/Discord, contacto Nombre/Foto, Tailscale/clima con Open-Meteo y avisos IP/GPS, clima día/noche, Home
  localizado ES/EN/FR/PT, Live con Signal/Discord/Open-Meteo y tamaño ~1.9 MB; arquitectura y roadmap de i18n actualizados.
- **Aviso amistoso en los cuatro README:** bloque de ayuda para cuando Play Protect o los ajustes restringidos de Android 13+ bloquean la
  instalación o la Accesibilidad, con pasos concretos para Play Store/Play Protect, «Permitir ajustes restringidos» y verificación del
  SHA-256; se indica que la app está limpia (sin rastreadores, anuncios ni conexiones ocultas) y que puede analizarse con un agente de IA de
  confianza antes de instalar.
- **Alcance:** sin cambios de código de la app ni nueva release; los binarios de 1.7.0 no cambian.


## Ronda 73 - Animaciones de entrada por píldora con color

- **Modelo y persistencia:** `PillCustomization` añade `entranceEffect: EntranceEffect?` (null = hereda el efecto global de Inicio; un
  valor explícito, incluido `None`, lo sobrescribe) y `entranceColor: IconColorOption` (Auto por defecto). Helpers
  `withPillEntranceEffect`, `withPillEntranceColor`, `resetPillEntrance`, `resolvedEntranceEffect` y `resolvedEntranceColor`; al elegir
  Vice City o Ninguna el color se normaliza a Auto. La codificación de DataStore añade dos campos compatibles con entradas antiguas
  (3/4 campos → sin override + Auto).
- **Motor de escena (`IslandStage` + `IslandEntranceEffect`):** el efecto y el tinte se resuelven por la píldora del aviso o la tarjeta
  activa (`alertPillCustomKey` / `item.pillCustomKey()`); las píldoras sin personalizar siguen heredando el ajuste global. Nuevo
  `entranceEffectColors`: con color explícito tiñe toda la animación con variantes tonales (los brillos blancos se mantienen); con Auto
  conserva el acento del aviso y la paleta del tema; Vice City ignora el color y mantiene su paleta fija rosa/cian/naranja.
- **Panel de personalización:** nueva pestaña **Entrada** (icono Celebración) en `PillCustomizationPanel`: informa de que se guarda solo
  para esa píldora, chips Global/Ninguna/7 efectos con descripción compartida, carrusel de color (Automático + 15 colores) compartido con
  la pestaña Color, aviso específico para Vice City y botón Restablecer entrada. La vista previa fiel reproduce `drawEntranceEffect` real
  detrás de la cápsula (misma duración y geometría) en un mini escenario azul oscuro cuando hay animación activa, y se relanza al elegir
  efecto/color, al abrir el panel o al pulsar Mostrar evento. El subtítulo del panel y la descripción de Inicio se actualizaron.
- **i18n y pruebas:** 13 cadenas nuevas traducidas en ES/EN/FR/PT (incluidas plantillas con etiquetas traducidas). `PillCustomizationTest`
  cubre fallback global, override/opt-out, color por píldora, Vice City fijo, reset, round-trip y compatibilidad con entradas antiguas,
  además de la resolución de colores. **238 tests unitarios OK** (70 core + 168 app), **98 goldens OK** sin cambios, debug y release
  compilados; verificado en emulador (pestaña Entrada, Chispas con color Verde en la previsualización).


## Ronda 74 - Fase 1: sin alerta secundaria en mensajes, llamadas y carga

- **Mensajes y notificaciones:** `NotificationGroupChanged` ya no lanza `Pulse(IslandAlert)`; la `NotificationItem` es la única anunciante
  (se muestra con `showLive` y su temporizador `scheduleNotificationHide`). `announceSerial`/`notificationNonces` asignan un `entranceNonce`
  nuevo en cada mensaje nuevo (se conserva en refrescos y resync), de modo que la píldora compacta relanza su animación de entrada aunque ya
  estuviera activa. No interrumpe tarjetas abiertas ni llamadas: se encola según la política existente.
- **Llamadas entrantes:** `CallChanged` ya no lanza alerta; la `CallItem` (prioridad 0) aparece directamente. Nuevo `CallItem.ringingLabel`
  (nombre, número o etiqueta de origen) mostrado en la píldora compacta al sonar con `CallPill`/`IslandHolePill`; el ancho crece de forma
  simétrica con `IslandDimens.callRingingWingExtra`/`holeWingExtraWidth` y en llamada activa se mantiene el tiempo. El icono de llamada/vídeo
  conserva el color de identidad de la app; la marca sigue en la tarjeta.
- **Carga al enchufar:** se eliminó el pulso «Charging · X%»; la `ChargingItem` aparece directamente con su anillo y porcentaje
  (`entranceNonce` al conectar). Las alertas de carga completa, batería baja y desenchufado se mantienen para la fase 2.
- **Animación de entrada en la píldora compacta:** `IslandStage` dispara el efecto/color por píldora también en `IslandState.Compact` usando
  los seriales de anuncio; `itemEntranceAccent` toma el acento de marca/estado (o el primario del tema) con color Automático. Al volver de
  `Alert` o al colapsar `Expanded` sobre la misma píldora no se relanza el efecto (se reconoce el hand-back por la clave del trigger).
- **Panel de personalización:** en filas fase 1 (`isPhase1CompactOnly`) se oculta el «Aviso de ejemplo» y la animación se reproduce sobre la
  vista previa compacta; se ocultan los controles de tic (Icono/Color/Estilo) de esas filas conservando los datos guardados. Filas con solo
  alerta (carga completa, batería baja, estados, etc.) mantienen su aviso de ejemplo hasta la fase 2. i18n ES/EN/FR/PT de los nuevos textos.
- **Pruebas y verificación:** `PillCustomizationTest` cubre filas fase 1 sin tic, etiquetas/anchuras de llamada sonando y acentos de entrada;
  4 goldens de llamada actualizados (nombre/número en lugar de marca/etiqueta) y 98 goldens OK; **241 tests unitarios OK** (70 core + 171 app);
  debug y release (1 860 163 B) compilados; verificado en emulador con logcat: Discord muestra `Compact` directo sin `Alert` y la carga
  muestra `Compact(active=charging)` sin alerta.


## Ronda 75 - Fase 2: píldoras transitorias para el resto de alertas

- **Nuevo `NoticeItem`:** en `island-core`, `IslandKind.Notice(15)` y prioridad propia; reutiliza el payload `IslandAlert` (icono,
  título opcional, acento, tick, estado/activo) y el render de alerta (`IslandAlertPillContent`/`IslandHoleAlertPillContent`) dentro de la
  píldora compacta principal con y sin hueco. Ancho `noticeWidth`/`alertWidthWithHole`; no es expandible (gestos desactivados) y se muestra
  en la ventana fullscreen passthrough para que los títulos quepan aunque superen la ventana Tight.
- **Overlay real sin alertas secundarias:** `emitNotice(alert)` + `scheduleNoticeHide(holdMs)` sustituyen los `IslandIntent.Pulse` de
  carga completa, batería baja, desenchufado, estados del sistema (Wi-Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación, USB,
  hotspot, NFC, ahorro, silencio, vibración, datos móviles), bloqueo/desbloqueo y avisos de error/feedback. Un nuevo aviso actualiza la
  misma clave, relanza tick/animación de entrada y reinicia su auto-cierre. `IslandState.Alert`/`IslandIntent.Pulse` quedan solo para
  Demo/Lab/goldens. El bypass de bloqueo/desbloqueo sobre la pantalla de bloqueo (`isEffectivelyHidden`) reconoce ahora `NoticeItem`.
- **Panel:** `previewSpecFor` devuelve `NoticeItem` para las filas de fase 2 (batería, bloqueo, estados), por lo que su vista previa es la
  píldora compacta real con la animación de entrada y sin «Aviso de ejemplo». Se añaden `NoticeCard` de respaldo, resumen en la pila y
  `PresencePolicy` transient (`autoReleaseMs` = `holdMs`).
- **Pruebas y verificación:** 4 goldens nuevos (`hole_notice_full_charge`, `hole_notice_low_battery`, `hole_notice_wifi_on`,
  `notice_unplugged`) y **102 goldens OK**; test de filas fase 2 y anchuras; **242 tests unitarios OK** (70 core + 172 app); debug y
  release (1 860 163 B) compilados; en emulador el logcat muestra `Compact(active=notice)` sin `Alert` para desenchufado y Wi-Fi off, con
  captura revisada de la píldora «Unplugged» redondeada, icono + título + tic.

## Ronda 76 - N6: Onboarding guiado de permisos

- **Lógica pura (`onboarding/PermissionChecklist.kt`):** `PermissionStep` (Overlay -> NotificationAccess -> Notifications), `PermissionStatus`, `PermissionChecklist.evaluate` (items done/required, `doneCount`, `requiredCount`, `nextStep`, `completed`; en Android < 13 POST_NOTIFICATIONS es opcional y no bloquea) y `OnboardingPolicy.looksLikeExistingInstall` (instalación limpia vs actualización). 5 tests nuevos en `PermissionChecklistTest`.
- **Persistencia y acceso Android:** `OnboardingStore` guarda `completed` en SharedPreferences `luma_onboarding` (separado de DataStore para que Restablecer valores no repita el onboarding); si la app viene de una versión anterior (timestamps de instalación/actualización distintos) se trata como completada. `PermissionAccess` lee el estado real de accesibilidad, listener de notificaciones y POST_NOTIFICATIONS, y abre los ajustes correspondientes (incluidos los ajustes de notificaciones de la app si el permiso quedó denegado sin diálogo).
- **Controlador compartido (`rememberPermissionChecklist`):** estado real + `request(step)`; se recalcula al volver de Ajustes (ON_RESUME) y al responder al permiso; lo usan el onboarding, Inicio y Live.
- **Onboarding de 2 pasos (`ui/onboarding/OnboardingDialog.kt`):** bienvenida con LumaMark y explicación + botón Comenzar/Omitir; checklist con progreso `x de y listos`, tres filas con icono, título, estado y botón directo (Activar/Habilitar/Permitir) o pill Listo; al completar los tres muestra "Todo listo · ya puedes activar la isla flotante" y ofrece **Activar isla flotante sobre apps** (o Más tarde). Skip/back marcan completado. Estilo Material 3 oscuro como WhatsNewDialog.
- **Inicio y Live:** Inicio añade "Revisar permisos · x de y" para reabrir el onboarding; Live sustituye la fila única de acceso a notificaciones por la sección **Permisos de Luma** con progreso, tres filas en vivo, botones directos y CTA de overlay resaltado cuando todo está listo. Se eliminó `onOpenNotificationAccess` redundante. 22 claves i18n nuevas en ES/EN/FR/PT.
- **Verificación en emulador API 34 (build final):** instalación limpia con permisos revocados -> Welcome (`211`), Get started -> 0/3 (`212`), Activate -> Ajustes de accesibilidad -> 1/3 (`213`), Enable -> Ajustes de acceso a notificaciones -> 2/3 (`214`), Allow -> diálogo del sistema (`215`) -> 3/3 con "All set..." y botón Activate floating island (`217`); activar -> Inicio con "Review permissions · 3 of 3" (`218`) y píldora sobre la barra de estado en el launcher (`219`); Live 3/3 (`220`). Segunda instalación limpia -> Skip persistido, Inicio directo y Live 0/3 con botones Activate/Enable/Allow (`221`); desde Live, Enable/Activate abren sus ajustes y el estado sigue 0/3 al volver sin conceder; tras force-stop + relanzar no reaparece el onboarding.
- **Tests/builds:** **247 unitarios OK** (70 core + 177 app); **102 goldens OK**; debug **19 431 760 B**; release firmada **1 878 715 B**. Capturas `211`-`221` en `docs/screenshots/`.
- **Pendiente:** pasada en Nothing A065 (no conectado en esta ronda).

## Ronda 77 - N2/N8: Reglas de notificación (DND, cooldown por app, TTL) y limpieza al volver a primer plano

- **Lógica pura (`events/NotificationRules.kt`):** `NotificationRulePolicy` (`isDndFilter` para PRIORITY/NONE/ALARMS, `suppressedByDnd`, `notificationAllowed(pkg, settings, dndActive)`, opciones de cooldown `[0,15,30,60] s`, TTL `[3,5,6.5,10] s`, normalización 2-15 s / 0-300 s) y `NotificationCooldown` (ventana por app, sin extenderla en intentos suprimidos, paquetes independientes, reset de reloj, clear). 5 tests nuevos en `NotificationRulePolicyTest`.
- **Ajustes:** `IslandSettings` + DataStore (`respect_dnd_enabled` default ON, `notification_cooldown_seconds` default 0, `notification_ttl_ms` default 6 500 ms). Home añade **Reglas de notificación**: switch Respetar No molestar + carruseles Cooldown por app y Tiempo visible de las notificaciones. 19 claves i18n en ES/EN/FR/PT. `PresencePolicy.autoReleaseMs(item, notificationStayMs)` acepta TTL explícito.
- **DND:** `AppGraph` lee `currentInterruptionFilter` al arrancar/conectar listener y en `onInterruptionFilterChanged`, expone `LiveStatus.dndActive` y emite `DndChanged` (log `IslandNotify`). El overlay bloquea/retira píldoras de notificación (log `DND suppress`, `clear notifications (dnd)`), sin afectar llamadas ni carga. Live añade fila No molestar On/Off con texto según la regla.
- **Cooldown y TTL:** en `NotificationGroupChanged` con `isNewPost`, `NotificationCooldown.tryAnnounce` suprime reanuncios dentro de la ventana (si la píldora sigue en escena actualiza payload con `Update`, sin reiniciar TTL; log `cooldown suppress <pkg> (window=...)`). `scheduleNotificationHide` usa `normalizedNotificationTtlMs`.
- **N8 limpieza al volver a primer plano:** `OverlayState.appVisible.collect` detecta la vuelta real desde segundo plano y ejecuta `removeAllNotificationItems("foreground")` (cancela timers/nonces y retira píldoras de notificación de activo/cola/alert; log `clear notifications (foreground): N`). Las notificaciones posteadas con Luma ya en primer plano siguen disponibles para las pruebas Live.
- **Verificado en emulador API 34:** Home grupo visible y configuración 15 s / 3 s persistida (`222`, `223`); TTL 3 s medido 00:59:23.641 → 00:59:26.656 (`224`); cooldown 15 s suprime a los ~9 s y deja pasar pasada la ventana; DND on (`DND -> true (filter=3)`) suprime notificación nueva (`DND suppress com.android.shell`), retira una visible (`clear notifications (dnd): 1`), y carga/llamada siguen (`Compact(active=charging)`, `Compact(active=call)`); DND off (`filter=1`) permite nuevas; Live On/Off en vivo (`225`, `226`); volver a Luma limpia la notificación visible (`clear notifications (foreground): 1`) y al salir al launcher no reaparece.
- **Tests/builds:** **252 unitarios OK** (70 core + 182 app); **102 goldens OK**; debug **19 431 990 B**; release firmada **1 880 167 B**. Capturas `222`-`226` en `docs/screenshots/`. Pendiente: pasada en Nothing A065.

## Ronda 78 - N3: Persistencia y recuperación tras muerte del proceso

- **Core puro:** `IslandRecovery.kt` (`IslandRecoverySnapshot(activeKey, queueKeys)` solo claves; `snapshotOf` filtra Idle/Notice/Volume, usa previous/nextActive en Alert/Dismissing, conserva orden y deduplica; `isFresh` con tope de 24 h) e `IslandIntent.Restore` + `IslandReducer.restore` (activa guardada > activa resincronizada > primera guardada presente; cola por orden guardado con nuevos al final; ignora claves ausentes; sin duplicados; no-op en Hidden/solo-Idle; conserva Expanded). `IslandRecoveryTest` (6) -> **258 tests unitarios** (76 core + 182 app).
- **App:** `OverlayRecoveryStore` (SharedPreferences `luma_recovery`: `active_key`, `queue_keys` U+001F, `saved_at_ms`; `OverlayState.stop` limpia; caducados se descartan). `IslandOverlaySession`: carga snapshot antes de colectores, persiste solo cuando cambia la selección/orden (sin escribir en ticks de payload), bloquea escritura mientras `recoveryPending`, espera el resync (1,2 s + hasta 2,5 s si sigue Hidden), envía `Restore`, logs `recovery pending/restore/settled` y persiste el estado actualizado.
- **Verificación emulador API 34:** reconexión en mismo proceso (PID 10642) y muerte real (`am force-stop`, PID 12327 -> 12634) con carga + notificación `com.android.shell`: resync intermedio `Compact(charging, [notification:com.android.shell])` y restauración `Compact(active=notification:com.android.shell, queue=[charging])`, `Expanded` al pulsar; snapshot actualizado; sin duplicados. Capturas `227_emulator_recovery_restored_pill.png` y `228_emulator_recovery_restored_stack.png`.
- **Builds:** **102 goldens OK**; debug **19 891 773 B**; release firmada **1 896 551 B**. Pendiente: pasada en Nothing A065.

## Ronda 79 - N16: Orden libre de píldoras y múltiples widgets Idle simultáneos

- **Orden libre puro (`PillOrder`, `island-core`):** lista de los 17 `IslandKind` con el orden recomendado actual por defecto (`DEFAULT_KINDS`), `rankOf(item)` en bandas de 100 puntos (los offsets dinámicos existentes quedan dentro de la banda: música pausada +1, Carga apagada +1, Tailscale Off = Idle+1, Idle extra +2), `normalized(saved)` descarta desconocidos/duplicados y añade faltantes al final, `isDefault`, `moved(±1)` con clamp. `IslandReducer.reduce(state, intent, order)` usado por `IslandCoordinator.pillOrder` en `Show`, `FocusKeeping` y `enqueue`; `Restore` mantiene el Idle principal delante si el orden libre lo sitúa por encima de la píldora guardada; `showLive`, la promoción de Tailscale conectado y la cesión automática de Idle a Carga respetan el orden personalizado (`reorderStageForPillOrder` reordena la escena/cola al editar).
- **Widgets Idle simultáneos:** `IdleWidgetStyle` pasa a `island-core` (typealias en app), `IdleItem.widgetStyle` opcional; ajustes `idleExtraWidgets` (solo Clock/Weather) en DataStore `idle_extra_widgets`. `IslandOverlaySession` mantiene `idle:clock` / `idle:weather` con la hora, batería y clima del Idle principal (`syncIdleExtras`, `pushExtraIdleUpdates`); el reducer (`promoteFromQueue`) nunca los promociona por delante del Idle principal; `IslandRecovery` los conserva solo junto a píldoras reales. `IdleCard`/`IdlePill`/`IslandHolePill`/`IslandStack` usan `item.widgetStyle ?: settings.idleWidget` y la pila los distingue como "Reloj · hh:mm" / "Tiempo · T°" / "En reposo · hh:mm".
- **UI e i18n:** Inicio añade chips Reloj/Tiempo en "Isla y reposo", grupo "Orden libre de píldoras" con Editar/Restablecer y `PillOrderDialog` (17 filas numeradas con flechas, restablecer y listo). 12 claves nuevas en ES/EN/FR/PT (1314 por idioma).
- **Tests y emulador:** `PillOrderTest` (9) + `IslandRecoveryTest` (+1) + `IslandSettingsTest` (+2) → **270 unitarios OK** (86 core + 184 app); **102 goldens OK**; debug **19 892 205 B**; release firmada R8 **1 897 823 B**. Emulador API 34: chips y editor (`229`-`231`), `Compact(active=idle, queue=[idle:clock,idle:weather])` → `charging` → swipe a `idle:clock`, `idle:weather`, `idle` (`232`-`235`), pila con `Charging`, `Reloj · 01:36` y `At rest · 01:36` (`236`); con Idle arriba del orden (`237`) se mantiene `Compact(active=idle, queue=[idle:clock,idle:weather,charging])` incluso tras `Restore` (`238`); reset y chips off vuelven a `Compact(active=charging, queue=[])`. Capturas `229`-`238`. Pendiente: pasada en Nothing A065.

## Ronda 80 - N28: Integración de notificaciones con Twitter (X) e Instagram

- **Modelo y detección:** `SocialKit.kt` con `XKit` (`com.twitter.android` + Lite, acento #E7E9EA, tag `floating_island_x_notification_test`) e `InstagramKit` (`com.instagram.android` + Lite, acento #E1306C, tag `floating_island_instagram_notification_test`); `ChatBrand` añade `X`/`Instagram`; `TickSlot` añade `XNotifications`/`InstagramNotifications`; `ChatBrandKit` mapea ambos paquetes.
- **Notificaciones:** `AppGraph.mapNotification` comparte la ruta de marca de chats con las fuentes sociales (remitente/texto de MessagingStyle o título/texto social, foto de contacto, acciones directas y `RemoteInput` inline), con etiqueta y acento propios. `PillPolicy`/`NotificationRulePolicy` usan los interruptores dedicados `xNotificationsEnabled`/`instagramNotificationsEnabled` (default ON) y `featureFlagsChanged` incluye chat/redes para resync.
- **UI e i18n:** grupo "Redes sociales" en Inicio con filas X e Instagram (icono de marca, color, tick y editor propios), ajustes en DataStore (`x_notifications_enabled`, `instagram_notifications_enabled`), panel de personalización (`brand_x`, `brand_instagram`), drawables originales `ic_brand_x.xml`/`ic_brand_instagram.xml`, `BrandIcons` con X en glifo claro e Instagram en círculo rosa con cámara; 10 claves nuevas ES/EN/FR/PT (1324 por idioma).
- **Pruebas helpers:** `XTest`/`InstagramTest` + receptores en manifest y filas en Live con estado de respuesta; `SocialKitTest` (paquetes/marca, extracción, switches), `ChatBrandKitTest`, `PillCustomizationTest` e `IslandSettingsTest` ampliados → **275 unitarios OK** (86 core + 189 app); **102 goldens OK**; debug **19 579 430 B**; release firmada R8 **1 899 847 B**.
- **Emulador API 34:** ajustes con iconos de marca (`239`); X `Compact(active=notification:com.twitter.android, queue=[charging,idle])`, píldora (`240`), tarjeta con Reply/Mark as read (`241`) y reply inline `Hola todo bien` → `IslandX: RemoteInput reply received...`; Instagram `Compact(active=notification:com.instagram.android, queue=[charging])`, píldora (`242`) y tarjeta (`243`). Capturas `239`-`243`. Pendiente: pasada en Nothing A065 con apps reales.

## Ronda 81 - N29: Más redes sociales (Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon oficial)

- **Kits sociales:** `ThreadsKit` (`com.instagram.barcelona`), `FacebookKit` (`com.facebook.katana`, `com.facebook.lite`), `TikTokKit` (`com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`), `LinkedInKit` (`com.linkedin.android`), `RedditKit` (`com.reddit.frontpage`), `PinterestKit` (`com.pinterest`), `BlueskyKit` (`xyz.blueskyweb.app`) y `MastodonKit` (`org.joinmastodon.android`) con tag/reply key propios; `SocialKits.all` pasa a 10 fuentes.
- **Modelo, marca y personalización:** `ChatBrand` y `TickSlot` añaden las 8 redes; `BrandIcons` añade colores y drawables originales (`ic_brand_threads/facebook/tiktok/linkedin/reddit/pinterest/bluesky/mastodon`); `IconCustomization`, `PillCustomization`, `PillCustomizationRender` y `PillCustomizationPanel` incluyen opciones `brand_*`, previews, claves de contacto y etiquetas.
- **Ajustes e i18n:** 8 interruptores `*NotificationsEnabled` (default ON; DataStore `threads_notifications_enabled`…`mastodon_notifications_enabled`) integrados en `PillPolicy`, `featureFlagsChanged` y el grupo “Redes sociales” de Inicio (subtítulo genérico + 8 filas); 33 claves nuevas ES/EN/FR/PT (1356 por idioma).
- **Pruebas y Live:** `ThreadsTest`…`MastodonTest` + receptores en manifest y `SocialTestRow` en Live con Publish/Again y estado de respuesta; tests `SocialKitTest` (+2), `ChatBrandKitTest` (+1), `PillCustomizationTest` (+1) e `IslandSettingsTest` ampliados → **279 unitarios OK** (86 core + 193 app); **102 goldens OK**; debug **19 582 145 B**; release firmada R8 **1 923 387 B**.
- **Emulador API 34:** ajustes con las marcas del grupo social (`244`); publicación de prueba desde Live y logcat reconoce cada paquete: Threads `notification:com.instagram.barcelona`, Facebook `notification:com.facebook.katana`, TikTok `notification:com.zhiliaoapp.musically`, LinkedIn `notification:com.linkedin.android`, Reddit `notification:com.reddit.frontpage`, Pinterest `notification:com.pinterest`, Bluesky `notification:xyz.blueskyweb.app` y Mastodon `notification:org.joinmastodon.android`; las notificaciones se limpian por TTL de N2. Captura `244`. Pendiente: pasada en Nothing A065 con las apps reales.

## Ronda 82 - Release 1.8.0

- **Versión y build:** bump a `versionCode 18` / `versionName 1.8.0`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (279 tests, 102 goldens ya verificados en N29); APK release R8 firmado con `signing/luma-release.jks`.
- **Artefactos:** `releases/luma-1.8.0.apk` (1 923 387 B, SHA-256 `0ade522bdf57e6c1c369dbf5dfd11a9bec840232f4951c6a504b6274d5f90698`, v2 OK y certificado SHA-256 `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`), `releases/luma-1.8.0-mapping.txt.gz` (2 748 840 B, SHA-256 `a8ac79143470d7757c053e770e8296101db0c454fcf3ee1eb18e80afc58d5e39`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.0.
- **Notas de 1.8.0:** onboarding guiado de permisos (N6), reglas de notificación DND/cooldown/TTL/limpieza (N2/N8), recuperación tras muerte del proceso (N3), orden libre de píldoras y widgets Idle simultáneos (N16) y notificaciones sociales para 10 redes: X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky y Mastodon oficial (N28/N29).
- **READMEs:** ES/EN/FR/PT actualizados a 1.8.0 (release 1.8.0, `luma-1.8.0.apk`, mapping, tamaño ~1,92 MB, SHA-256, badges/contadores 279 tests, novedades y viñeta de onboarding/reglas/recuperación/orden/redes).

## Ronda 83 - Optimización de rendimiento, FPS y batería (sin release)

- **Helper de refresco decorativo:** `app/.../ui/ThrottledPhase.kt` con `rememberThrottledPhase(durationMs, fps = 30, enabled, initialValue)` (`withInfiniteAnimationFrameNanos`, estado leído en draw/`graphicsLayer` para no recomponer). Aplicado solo a animaciones decorativas lentas: wallpaper 30 fps, montañas de Carga 20 fps, `ChargingRing` 30 fps, `RecordingCard`/`RecordingPill`/`IslandHolePill`, `LiveWaveform`, `WaveSlider`, `EqualizerBars`, `LockAlertShimmer`, cursor de búsqueda, `PillContentAnimation` Pulso/Brillo. Morphing/gestos/efectos de entrada siguen a refresco completo.
- **Demo/wallpaper:** `ApricotDuskWallpaper` separa fondo, grano y viñeta en capas estáticas que no leen la fase (no se redibujan); los brillos y órbitas viven en la capa animada, con pausa por lifecycle (`animated = resumed`). `DemoScreen` ata el ticker de 1 s a `ON_RESUME`/`ON_PAUSE`. `DemoState.onTick` solo envía `Update` de elementos activos/en cola (`presentKeys`/`publishIfInScene`). `ChargingCard` pasa a `drawWithCache` (brushes, colores y 3 `Path` cacheados/reutilizados con `reset()`).
- **ChargingRing/overlay:** geometría (contorno + `PathMeasure`) cacheada en `drawWithCache` y reconstruida solo al cambiar tamaño/radio; segmento y brillo reutilizan `Path.reset()`. `phaseOverride` de goldens intacto. Sin cambios en `IslandStage` ni en el morphing.
- **Batería y segundo plano:** `IslandOverlaySession` usa `sessionScope` hijo y lo cancela en `stop()`; `IslandAccessibilityService` cancela `overlayToggleJob` al reconectar y hace debounce de 120 ms de eventos de ventana (logs solo al cambiar estado). `MediaSessionSource` pasa de polling de 500 ms a `OnActiveSessionsChangedListener` + `MediaController.Callback`, con ticker de 1 s solo si reproduce y la pantalla está interactiva (`ACTION_SCREEN_ON`/`USER_PRESENT` lo reanuda) y `emitGone` limpia listener/controlador. Reloj de Idle alineado al minuto y omitido en Hidden/bloqueo. Tailscale: sondeo de seguridad 2,5 s -> 15 s (NetworkCallback sigue principal). Open-Meteo: solo con `pillWeatherEnabled`, 60 min (10 min con error).
- **Instrumentación Fase 0:** `benchmark/.../DemoPerformanceBenchmark.kt` con `demoIdleFrameTiming` y `animatedCardFrameTiming` (Macrobenchmark `FrameTimingMetric`, compila con `:benchmark:assembleBenchmark`; no ejecutado en emulador). `tools/perf_suite.py` salta onboarding, abre la pantalla de pruebas por UI y localiza Expand; `tools/battery_suite.py` nuevo protocolo repetible (5 escenarios, `dumpsys batterystats` por UID, desenchufa batería en emulador). Informes: `docs/measurements/perf_emulator_after.*` (cold mediana 1528 ms, 234 frames, p50 167,28 ms en emulador software; cifras ruidosas y no comparables 1:1 con la ronda 13) y `docs/measurements/battery_emulator_after.*` (`screen_off_idle` y `charging` con 0 s CPU / "(nothing executed)"; `demo_foreground` 2,634 s y `launcher_idle` 1,592 s de CPU en 15 s de emulador).
- **Baseline Profile:** regenerado con `tools/generate_baseline_profile.py` a **276 reglas de clase** (antes 93; incorpora las clases recientes de personalización, redes sociales, etc.).
- **Tests/builds:** **279 unitarios OK** (86 core + 193 app); **102 goldens OK**; `:app:assembleDebug`, `:app:assembleRelease` (R8, 1 923 387 B, SHA-256 `b07b4ecc6d2e9ca82a1133ab9dd81c23735ea30334a77dc071bb0887d5f4e4fd` local, sin tocar `releases/luma-1.8.0.apk`), `:benchmark:assembleBenchmark` y `:app:assembleBenchmark` OK. Release instalado/arrancado en emulador API 34 (onboarding visible, `versionName=1.8.0`).
- **Pendiente:** campaña final en Nothing A065 (FPS/jank 90 Hz, Perfetto, batería %, apps reales, border cases de media) y decisión definitiva de 120 Hz; no se fuerza 120 Hz de momento.

## Ronda 84 - Transición de carga en el widget Tailscale (sin release)

- **Modelo (`island-core`):** `TailscaleTransition { Connecting, Disconnecting }`; `TailscaleItem.pending` (default null) con `effectiveConnected` (conectado real o conectando) y `transitioning`. `priority()` y `PillOrder.rankOf` usan `effectiveConnected`, así que conectar mantiene la prioridad de Tailscale conectado y no cede a Idle a mitad de la transición; `PresencePolicy.tailscaleHandover` también. `IslandDimens.compactWidth` crece de 96 a 116 dp solo con la transición activa (el hueco de cámara mantiene su ancho); `IslandStage.visualKey` incluye `pending` en Compact para animar el ancho.
- **Lógica de la transición (`events/TailscaleTransitionPolicy.kt`):** `pendingFor(target)`, `targetConnected(pending)`, `resolve(pending, connected)` y `TIMEOUT_MS = 15 s`. `AppGraph.tailscale` (`TailscaleState`) y `IslandEvent.TailscaleChanged` añaden `pending`; tras enviar el broadcast de Tailscale se activa `Connecting`/`Disconnecting`, se ignoran toques repetidos mientras está pendiente, el estado real lo resuelve al llegar al destino y un timeout de 15 s lo limpia si Tailscale no responde; `resync()` reemite también `pending`.
- **Overlay:** `onTailscaleToggle` ignora pulsaciones mientras hay transición; `TailscaleChanged` actualiza el mismo `TailscaleItem(key="tailscale", connected, pending)` in-place (`Update`), el log usa `tailscale(connecting|disconnecting|on|off)` y la píldora no se entrega a Idle durante la conexión.
- **UI:** `ui/island/TailscaleLoading.kt` con `TailscaleLoadingRing` (arco giratorio a 30 fps con `rememberThrottledPhase` y fase fija `LocalTailscaleLoadingPhase` para goldens), etiquetas `Conectando…`/`Desconectando…`. `TailscaleSlotIcon` recibe `pending` y superpone el anillo al candado/icono animándolo hacia el estado destino; `TailscaleCard` muestra anillo en la burbuja de cabecera, estado y botón principal con texto de transición y `clickable(enabled = !busy)`; la píldora plana muestra el anillo + texto y ensancha a 116 dp; la píldora con hueco muestra anillo en el icono izquierdo y en el ala derecha; el resumen de la pila usa color/label de transición. i18n: `Conectando…` y `Desconectando…` en ES/EN/FR/PT (1358 claves por idioma).
- **Pruebas:** `TailscaleTransitionTest` (4, core) y `TailscaleTransitionPolicyTest` (6, app); 6 goldens nuevos (`pill_tailscale_connecting/disconnecting`, `card_tailscale_connecting/disconnecting`, `hole_pill_tailscale_connecting/disconnecting`) con fase estática del anillo; total **289 unitarios** (90 core + 199 app) y **108 goldens OK** en emulador API 34. Builds debug (19 330 678 B), release local R8 (1 923 459 B, SHA-256 `b90048018c28fe7ccf93bf1da391cdf76945cab3bdc79ae6912f2da2237a7e0f`), benchmark y benchmark-test OK; Baseline Profile regenerado a 278 reglas (antes 276).
- **Pendiente:** probar la transición en vivo en Nothing A065 con la app Tailscale real instalada (conectar/desconectar, éxito y timeout); el emulador no tiene Tailscale para lanzar el broadcast real.

## Ronda 85 - Release 1.8.1

- **Versión y build:** bump a `versionCode 19` / `versionName 1.8.1`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (289 tests, 108 goldens ya verificados en la ronda 84); APK release R8 firmado con `signing/luma-release.jks`; `apksigner` v2 OK y `zipalign` OK.
- **Contenido:** incluye la optimización de rendimiento/batería (ronda 83) y la transición de carga del widget Tailscale (ronda 84), integradas en `main` con el merge `025055d`.
- **Artefactos:** `releases/luma-1.8.1.apk` (1 923 459 B, SHA-256 `17bae34d961880865e521c6513d0953d352a7c324d2ec8fd737079b12320421b`), `releases/luma-1.8.1-mapping.txt.gz` (2 756 101 B, SHA-256 `baaf637a4b114452b30c6bf0b991bdd018accf67b2e77e3709f1e8cf48d857e0`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.1.
- **Validación:** certificado SHA-256 `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`; APK instalado y arrancado en emulador API 34 (`versionName=1.8.1`, `versionCode=19`, "Welcome to Luma" visible con instalación limpia).
- **Documentación:** `README.md`, `README.es.md`, `README.fr.md` y `README.pt.md` actualizados a 1.8.1 (luma-1.8.1.apk, SHA-256, 1 923 459 B / 1,92 MB, badges 289 tests y 108 goldens, Baseline Profile 278 reglas, novedades de optimización y transición Tailscale, N18 actualizado).
- **Pendiente:** validación final de FPS/batería y Tailscale real en Nothing A065.

## Ronda 86 - Corrección de la barra de progreso y seek de media/vídeo (rama `fix/media-seek-slider`)

- **Detección (`MediaChangeDetector`):** los saltos explícitos de posición (>= 500 ms) ahora se emiten también en pausa y aunque caigan dentro del mismo segundo mientras reproduce; antes `paused position changes never emit` descartaba cualquier seek con el vídeo pausado y los saltos grandes en el mismo segundo se perdían.
- **Fuente media (`MediaSessionSource`):** `seekTo` intenta `transportControls.seekTo` aunque la sesión no anuncie `ACTION_SEEK_TO` en su máscara (apps de vídeo que omiten el bit), mantiene un objetivo pendiente (`pendingSeekTargetMs`) con posición optimista inmediata, ticks de seguimiento (0/250/600/1100/1550 ms), resolución cuando el reproductor informa una posición cercana (`isSeekSettled`) y timeout de 1,4 s que revierte a la posición real; se limpia al cambiar de controlador, en `emitGone` y al saltar de pista. `MediaSessionPolicy` añade `seekTargetMs`, `isSeekSettled` y `SEEK_SETTLE_TOLERANCE_MS` (puros y testeados).
- **Slider (`WaveSlider` / `MusicCard`):** nuevo `onProgressCommit` para el seek: el knob sigue el dedo en local durante el arrastre, `onProgressChange` no dispara seeks por cada muestra y solo se envía un seek al soltar (evita el aluvión de `seekTo` en vídeo); brillo y volumen siguen siendo en vivo. `rememberUpdatedState` evita closures obsoletos en `pointerInput`. El overlay actualiza de forma optimista el `MusicItem` activo antes de `graph.mediaSeekTo(target)`.
- **Pruebas:** `MediaChangeDetectorTest` (+1 y caso de seek pausado), `MediaSessionPolicyTest` (+2) -> **292 unitarios OK** (90 core + 202 app); nuevo `WaveSliderGestureTest` (2 tests de gesto: commit único al soltar y modo live) + goldens -> **3 tests instrumentados OK** (102/108 casos golden verificados). Builds debug y release OK.
- **Pendiente / nota:** validar con una app de vídeo real (YouTube/Flow) en Nothing A065; si una sesión no publica `MediaMetadata` con duración (`METADATA_KEY_DURATION`), Android no expone ninguna duración total con la que mapear la barra (no hay seek posible por MediaSession).

## Ronda 87 - Fix linterna: detección y aplicación de niveles de potencia del flash (rama `fix/flashlight-brightness`)

- **Detección robusta (`TorchSource` + `TorchKit.bestCamera`):** enumera todas las cámaras con flash y elige la que anuncia mayor `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL` (desempate cámara trasera, luego orden de plataforma) en lugar de la primera con flash; registra cada candidata en `IslandTorch`; si el máximo es <= 1 en arranque temprano reintenta la detección hasta 2 veces cada 1,5 s y refresca capacidades en `setTorch` (algunos HAL no están listos en `Application.onCreate` o exponen niveles solo en la cámara principal).
- **Aplicación del brillo:** `tryStrength` envía `turnOnTorchWithStrengthLevel` y verifica con `getTorchStrengthLevel`; si el HAL aplica el nivel por defecto (bug conocido al encender desde apagado) o rechaza el cambio estando encendida, reintenta con preactivación (`setTorchMode(true)` + fuerza; si ya estaba encendida pulso interno off→on) ocultando el callback `off` transitorio durante 400 ms para que la píldora no parpadee. Se deduplica el envío al HAL si el nivel mapeado no cambió durante el arrastre del slider y se sincroniza `currentLevel` con `onTorchModeChanged`/`onTorchStrengthLevelChanged`. `maxStrength` incluye también `FLASH_INFO_STRENGTH_DEFAULT_LEVEL` como respaldo.
- **Límite de plataforma:** si el HAL sigue declarando `strengthMaximumLevel = 1` (p. ej. Nothing A065 histórico), la API pública no permite modular lúmenes y la tarjeta mantiene el aviso honesto "Brightness fixed on this phone".
- **Validación:** `TorchKitTest` añade el caso de selección de cámara -> **293 unitarios OK** (90 core + 203 app); builds debug y release OK; emulador API 34 (flash virtual maxStrength=10): Live -> Turn on registra `IslandTorch: turnOnTorchWithStrengthLevel level=10/10 (100%)` y `CameraService: Torch strength ... changed to 10`, Turn off registra `Torch for camera id 1 turned off` y `onTorchStrengthLevelChanged level=10/10 -> 1.0`. Pendiente probar con hardware real (Nothing A065) tras el fix.

## Ronda 88 - Release 1.8.2

- **Versión y build:** bump a `versionCode 20` / `versionName 1.8.2`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (293 tests: 90 core + 203 app); Baseline Profile regenerado a **279 reglas** (añade `TorchKit$CameraCandidate`); APK release R8 firmado con `signing/luma-release.jks`; `apksigner` v2 y `zipalign` OK.
- **Contenido:** incluye los fixes de la ronda 86 (barra de progreso/seek de media y vídeo) y 87 (detección de cámara y niveles de brillo de linterna) sobre 1.8.1.
- **Artefactos:** `releases/luma-1.8.2.apk` (1 923 459 B, SHA-256 `89a209d24eec0abbc9db678bf87dae14225d7d356890e1631520814b8f8e0b3a`), `releases/luma-1.8.2-mapping.txt.gz` (2 759 847 B, SHA-256 `f0330f592906afec5896cedf332c744b08a32d574366c9a29251afb356d22c5c`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.2.
- **Validación:** 293 unitarios OK; **3 tests instrumentados OK** (goldens 108 casos + 2 de `WaveSliderGestureTest`) en emulador API 34; APK firmado verificado con `apksigner` v2 (certificado `78:F0:B0:...:AE:25`) e instalado/arrancado en emulador (`versionName=1.8.2`, `versionCode=20`, onboarding visible).
- **Documentación:** READMEs ES/EN/FR/PT actualizados a 1.8.2 (luma-1.8.2.apk, SHA-256, 293 tests, 108 goldens, 279 reglas de perfil, novedades de seek y linterna); `workflow_state.md` actualizado con la ronda 88.
- **Publicación:** commit de release en `main`, tag `v1.8.2` y GitHub Release con APK + mapping.
- **Pendiente:** validación física en Nothing A065 con app de vídeo real y flash real.

## Ronda 89 - Fix reconocimiento de reproducción de YouTube en la píldora de música (rama `fix/youtube-media-recognition`)

- **Análisis:** tras convertir `MediaSessionSource` en event-driven (ronda 83), solo se registraba `MediaController.Callback` en el controlador **seleccionado**. YouTube (y apps de vídeo similares) pueden marcar su sesión como activa antes de publicar `STATE_PLAYING` (estado inicial `STATE_NONE`/pausado sin metadatos); el listener de sesiones activas no vuelve a dispararse cuando la sesión existente cambia de estado, así que la reproducción nunca se detectaba (el polling de 500 ms anterior lo cubría).
- **Corrección (`MediaSessionSource`):** se mantiene un mapa de callbacks (`boundSessions`, por `MediaSession.Token`) registrado en **todas** las sesiones activas, no solo en la elegida; cualquier `onPlaybackStateChanged` / `onMetadataChanged` / `onSessionDestroyed` de cualquier sesión activa programa un refresh. Al perder acceso o desaparecer sesiones se desregistran los callbacks. `setActiveController` compara por token (no por instancia de `MediaController`) para no limpiar el seek pendiente ni rebotar callbacks entre ticks.
- **Validación:** 293 unitarios OK (90 core + 203 app); builds debug y release OK. Pendiente verificar con YouTube real en Nothing A065 (el emulador no trae la app).

## Ronda 90 - Cajón de apps al mantener pulsada la píldora (rama `feature/long-press-app-drawer`)

- **Modelo (`island-core`):** `AppDrawerItem` (`kind AppDrawer`, rank 57), `AppDrawerEntry` (`tool:` / `app:<package>`) y `AppDrawerTool` (`Flashlight`, `Recorder`, `Stopwatch`), con `AppDrawer.MAX_ENTRIES = 8` y selección por defecto de las 3 herramientas. `StopwatchItem` reutiliza `IslandKind.Timer`. `IslandDimens` calcula el alto de la tarjeta y una rejilla equilibrada según el número de accesos (1-4 en una fila, 5-6 en 3 columnas, 7-8 en 4 columnas). El reducer cierra el cajón volviendo a la píldora anterior (o Idle) en `Collapse`, `SwipeUpDismiss` y auto-colapso, sin dejar una píldora "appdrawer"; `IslandRecovery` no persiste el cajón ni el cronómetro.
- **Overlay real (`IslandOverlaySession`):** `onLongPress` abre el cajón expandido con `FocusKeeping` + `Tap` para conservar la píldora actual en cola. `onDrawerEntry` lanza apps instaladas con `PackageManager` y abre widgets de herramientas: linterna (enciende el flash real y enfoca `FlashlightItem`, con opción de mantenerse visible aunque la píldora de linterna esté desactivada), grabadora (sesión real con `MediaRecorder` AAC/MP4 en almacenamiento privado, pausa/reanudar/parar y ticker de 1 s; pide permiso `RECORD_AUDIO` en el selector y avisa si falta) y cronómetro (`StopwatchItem` con ticker, pausa y reinicio). Nuevas callbacks `IslandCallbacks.onDrawerEntry`, `onToggleStopwatch` y `onResetStopwatch`.
- **Persistencia y Home:** `IslandSettings.appDrawerEntries` (DataStore `app_drawer_entries`, coma-separado, normalizado a 8 ids únicos) con `AppDrawerSelection.normalize/toggle/canAdd`. Sección "Cajón de apps" en Inicio con chips de accesos y botón "Elegir apps y herramientas"; nuevo `AppDrawerPickerDialog` Material 3 con buscador, herramientas, apps instaladas con icono real (caché `AppIconCache`), límite de 8 y aviso de permiso de micrófono. `PillOrderDialog` etiqueta el nuevo kind.
- **UI Material 3 del cajón (`AppDrawerCard`):** tarjeta con cabecera (icono tonal, título, contador x/8 y cierre), fondo `surfaceContainerHigh/Low` con brillo primario y respeto a Liquid Glass, rejilla adaptativa con celdas `Surface` redondeadas, iconos tonales para herramientas e iconos reales para apps, estado vacío y localización ES/EN/FR/PT (30 claves nuevas por idioma, 1388 en total). Demo: el mantener pulsado abre el mismo cajón con apps/herramientas reales y enfoca los widgets de demo.
- **Pruebas:** `AppDrawerTest` (core) y `AppDrawerSelectionTest` (app); `IslandSettingsTest` actualizado al nuevo kind (18 kinds). **301 unitarios OK** (95 core + 206 app). Builds debug/release OK. Verificación en emulador API 34: **108 goldens OK** + 2 tests de `WaveSliderGestureTest` OK; en Demo el mantener pulsado abre el cajón con 3 y con 4 accesos (icono real de Calendar), el cronómetro abre su widget y avanza, y el selector de apps muestra herramientas/apps instaladas con pie "Quitar todo / Listo" y contador 4/8. Pendiente probar el overlay real con accesibilidad en Nothing A065 (grabadora con micrófono físico y lanzado de apps sobre otras apps).

## Ronda 91 - Release 1.8.3

- **Versión y build:** bump a `versionCode 21` / `versionName 1.8.3`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (301 tests: 95 core + 206 app); Baseline Profile regenerado a **290 reglas** de clase; APK release R8 firmado con `signing/luma-release.jks`; `apksigner` v2 y `zipalign` OK.
- **Contenido:** incluye el cajón de apps al mantener pulsada la píldora (ronda 90: hasta 8 apps/herramientas con linterna, grabadora y cronómetro, Material 3 responsive, i18n ES/EN/FR/PT) y el fix de reconocimiento event-driven de reproducción de YouTube/vídeo (ronda 89), sobre todas las correcciones y optimizaciones de 1.8.2/1.8.1/1.8.0.
- **Artefactos:** `releases/luma-1.8.3.apk` (1 991 155 B, SHA-256 `7bf3a4db79e5b255d691ddd2138a0012a219d5f0dc18ffe097c190bf3062ea0f`), `releases/luma-1.8.3-mapping.txt.gz` (2 901 100 B, SHA-256 `cf7ed2c9f17d016924c68dffafe44f74d25d73da28c49c019d57c7e35cdb4abf`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.3.
- **Validación:** 301 unitarios OK; 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; APK instalado/arrancado en emulador (`versionName=1.8.3`, `versionCode=21`); verificado el cajón en Demo (3/4 accesos, cronómetro, selector 4/8 con pie fijo).
- **Documentación:** READMEs ES/EN/FR/PT actualizados a 1.8.3 (luma-1.8.3.apk, SHA-256, 1 991 155 B / 1,99 MB, 301 tests, 108 goldens, 290 reglas de perfil, novedades de cajón de apps y YouTube) y `workflow_state.md`.
- **Pendiente:** validación física en Nothing A065 del overlay real (accesibilidad, grabadora con micrófono físico, lanzar apps desde el cajón y YouTube real).

## Ronda 92 - Píldora de mensajes estilo contador: traducción y rediseño del chip (rama `fix/message-counter-pill`)

- **Problema:** el contador del ala derecha de la píldora con hueco pintaba `Text("1 msg" / "${count} msgs")` traducido por i18n; en español «1 mensaje» se truncaba como «1 me...» porque el ala base mide 29 dp (+2 dp) y no se tenía en cuenta la longitud real de cada idioma. Tampoco era un contador claro visualmente.
- **Formato localizado (`MessageCounter`):** claves fuente `1 mensaje` y `{0} mensajes` traducidas a ES/EN/FR/PT: español `1 mensaje`/`{0} mensajes`, inglés y francés `1 message`/`{0} messages`, portugués `1 mensagem`/`{0} mensagens` (1390 claves por idioma); el panel de personalización usa la misma etiqueta localizada para la opción Contador.
- **Geometría adaptada al idioma (`NotificationItem.pillShowsCounter` + `IslandDimens.messageCounterWingExtra`):** el ancho de ambas alas se calcula con el peor caso de los 4 idiomas (palabra plural portuguesa de 9 letras + dígitos) y un modelo de 5,0 dp/carácter a 9 sp, `4 dp` de padding del chip y `1 dp` de margen; nunca se corta el texto. Nombre y Foto desactivan el ensanchamiento del contador (`pillShowsCounter=false`); el overlay y la vista previa del panel actualizan ambos flags según `MessageContactDisplay`.
- **Diseño (`MessageCounterChip`):** chip tonal redondeado de 20 dp con fondo del color de marca (o color personalizado del lado derecho) al 22 %, borde al 40 %, texto 9 sp SemiBold blanco con cifras tabulares y padding horizontal de 4 dp; respeta variante, animación y color del lado derecho; sustituye el texto plano gris que se truncaba.
- **Pruebas y verificación:** `MessageCounterTest` (source labels) y `CameraHoleGeometryTest` actualizado (ensanchamiento simétrico, Photo compacto, más dígitos más ancho) -> **302 unitarios OK** (95 core + 207 app); **5 goldens de notificación con hueco re-grabados** en ES mostrando «1 mensaje» completo en el chip (`hole_pill_notification`, `_whatsapp`, `_telegram`, `_signal`, `_discord`); **108 goldens + 2 WaveSlider OK** en emulador API 34; builds debug y release OK.
- **Pendiente:** verificación visual en Nothing A065 en los 4 idiomas (el ancho reserva el peor caso para todos).

## Ronda 93 - Rediseño de Inicio y personalización de tarjetas/widgets (rama `feature/home-redesign`)

- **Nueva arquitectura de Inicio:** cabecera compacta; tarjeta hero «Isla flotante» con chips de estado/permisos y botón principal; acceso «Apariencia, cámara y overlay» debajo; secciones editoriales con icono tonal, subtítulo y contador; fondo con gradientes ambientales y scrim superior para el scroll bajo la barra de estado.
- **Píldoras independientes:** rejilla 2×3 de `PillTile` (Carga, Reposo, Llamada, Linterna, Volumen, Tailscale) con interruptor `LumaToggle`, estado visible y botón «Editar» separado que abre `PillCustomizationPanel` con su `IconEditTarget` correcto.
- **Mensajería y Sistema:** Mensajería conserva Chats (WhatsApp/Telegram/Signal/Discord) y Redes sociales (10 apps) en acordeones con contador de activos. Sistema agrupa Avisos extra (carga completa, batería baja, bloqueo/desbloqueo y checklist de estados), Llamadas, Música/linterna/volumen, Red y tiempo (con aviso IP/GPS) y Notificaciones y navegación; cada fila tiene edición independiente cuando aplica.
- **Tarjetas y widgets:** sección separada con rejilla de 12 tarjetas/widgets individuales; `CardCustomizationPanel` ofrece vista previa en vivo, acabado (Automático/Sólida/Cristal), color de acento (Automático + 15 colores) y, en el widget en reposo, estilo Reloj/Tiempo/Reloj + tiempo y widgets adicionales. `CardCustomization.kt` persiste `card_customizations` en DataStore; `IslandCardContent` aplica opacidad por tarjeta, tinte de acento en llamada/música/notificación y luz/borde de acento en todas las tarjetas.
- **Isla:** acordeones para Orden libre de píldoras, Cajón de apps, Reglas de notificación, Estilo de la píldora y Animación de entrada (con vistas previas), más Pruebas y Acerca de.
- **i18n:** 76 claves nuevas en ES/EN/FR/PT (1466 claves por idioma, paridad exacta) y ajustes de traducciones existentes (Carga/Llamada/Tiempo).
- **Validación:** 306 unitarios OK (95 core + 211 app; nuevo `CardCustomizationTest`); 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; builds debug/release OK; verificado en emulador: Inicio en PT, panel de píldora, panel de tarjeta con cambios en vivo y persistencia tras reinicio (Llamada Cristal + Amarillo, 1/12), panel del widget en reposo con pie fijo y scroll. Pendiente revisar ES/EN/FR y validar en Nothing A065.

## Ronda 94 - Fix de responder/colgar llamadas VoIP (WhatsApp, Telegram, Signal y Discord)

- **Causa raíz:** las notificaciones `Notification.CallStyle` guardan los `PendingIntent` reales de Answer / Decline / Hang up en extras (`android.answerIntent`, `android.declineIntent`, `android.hangUpIntent`) y SystemUI dibuja los botones; el mapa de intents solo leía `action.title`, por lo que en llamadas reales podía quedar vacío o no coincidir con etiquetas localizadas. Además, en Android 14+ `PendingIntent.send()` desde segundo plano bloqueaba la apertura de la pantalla de llamada del mensajero.
- **Corrección (`AppGraph`):** se leen primero los extras de `CallStyle` y se combinan con las acciones etiquetadas como respaldo; `parseCall` recibe `hasAnswerIntent`/`hasEndIntent` para detectar llamadas entrantes/activas sin títulos de acción. Todos los envíos de llamada usan `ActivityOptions.setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED)` en Android 14+ y se registra diagnóstico `IslandVoip`.
- **Etiquetas (`VoipKit`):** `callActionOf` reconoce etiquetas en francés y portugués (Atender/Aceitar/Répondre, Recusar/Refuser, Encerrar/Desligar/Raccrocher, Desmutar/Ativar microfone, etc.). La tarjeta de llamada usa claves propias para los botones (Responder llamada / Colgar llamada / Rechazar llamada) en lugar de Reply / Hang.
- **Pruebas y verificación:** `WhatsAppKitTest`, `TelegramKitTest` y `SignalDiscordKitTest` ampliados para `CallStyle` sin títulos de acción (extras) y etiquetas FR/PT -> **310 unitarios OK** (95 core + 215 app); **108 goldens + 2 `WaveSliderGestureTest` OK** en emulador API 34; builds debug/release OK. En emulador, con notificación CallStyle de prueba: Responder registra `Call action: Answer` y la tarjeta pasa a llamada en curso con temporizador; Colgar registra `Call action: Hang up` y retira la píldora. Pendiente WhatsApp/Discord reales en Nothing A065.


## Ronda 95 - Cajón de apps: vuelta al cajón al cerrar herramientas y diseño limpio (rama `fix/app-drawer-return-and-design`)

- **Vuelta al cajón (`IslandReducer`):** `FocusKeeping` coloca el `AppDrawerItem` al frente de la cola al abrir una herramienta; al apagarla (`Remove`), cerrar la tarjeta (`Collapse`/`SwipeUpDismiss`/`DismissActive`/`AutoCollapse`) o terminar una alerta (`AlertHold`) el estado vuelve a `Expanded(drawer, …)`; en cierre con tarjeta viva la herramienta queda encolada detrás. Cerrar el propio cajón sigue devolviendo la píldora anterior (o Idle).
- **Overlay y Demo:** `openAppDrawer` conserva la tarjeta previa también desde otra tarjeta expandida; linterna, grabadora y cronómetro usan `FocusKeeping`; Demo replica el flujo (apagar linterna desde el cajón vuelve al cajón).
- **Diseño (`AppDrawerCard`):** sin cabecera, título, contador ni botón cerrar; solo rejilla de apps/herramientas (1-4 en una fila, 5-6 en 3×2, 7-8 en 4×2), etiquetas de una línea y alto 84/108/196 dp. Fondo negro profundo (`#101119 → #050609`) con acentos por herramienta (ámbar/coral/azul) en estilo sólido y translúcido en Liquid Glass. `IslandStage` oculta el cajón de la pila y no reserva su altura.
- **Verificación:** `AppDrawerTest` actualizado y ampliado -> **311 unitarios OK** (96 core + 215 app); **108 goldens + 2 `WaveSliderGestureTest` OK**; builds debug/release OK; en emulador API 34 (Demo) cajón limpio negro, linterna on→off devuelve el cajón, grabadora + toque fuera devuelve el cajón. Pendiente Nothing A065 y Liquid Glass real.

## Ronda 96 - Liquid Glass de la píldora y sus widgets con la receta CSS (rama `feature/liquid-glass-theme`)

- **Alcance:** solo la píldora flotante y sus widgets/tarjetas cuando el estilo de píldora es Liquid Glass (o una tarjeta usa acabado Cristal). El tema principal de la app, Inicio, Ajustes y el dock de Demo quedan intactos.
- **Lenguaje de cristal (`GlassStyle.kt`):** tokens y helpers traducidos de la receta CSS: tarjeta con relleno diagonal blanco `.16 → .10 → .05`, borde blanco `.28`, brillo interior superior `.65`, reflejo inferior `.15` y labio oscuro; teclas/píldoras con degradado vertical `.22 → .08`, borde `.30`, estado pulsado (escala `.90–.96`, desplazamiento 2 dp y resplandor de acento/violeta); botón primario diagonal blanco `.35 →` acento `.35` con borde `.50` y texto blanco; estado negro `.20` / activo blanco `.12` + borde `.42` y punto luminoso; tarjeta de widget con tinte activo.
- **Píldora (`LiquidGlass.kt`):** nuevo cuerpo con velo índigo `#0f1021`, relleno diagonal de la referencia, manchas de primaria/secundaria/terciaria del tema, gloss contenido y sombra inferior (sin puntos de luz superpuestos); overlay con borde blanco y refracción de tema, doble línea interior (brillo superior + reflejo inferior), destellos y lente inferior. Se actualiza también el fondo de la vista previa del estilo (solo dentro de su recuadro) para que el cristal se lea sobre la paleta vibrante de la referencia.
- **Widgets/tarjetas:** con Liquid Glass activo, los controles de las tarjetas usan claves/botones de cristal: `CardIconButton` (claves neutras, primarias blancas→acento y colores activos), `CallActionButton`, botones de Tailscale, `NotificationPillButton`, `QuickControlTile` (tarjetas de cristal con icono y chip de estado con punto luminoso), `WeatherChip`, `IdlePill`, `IdleStat` y el botón de linterna; `AppDrawerCard` y sus tiles usan tarjeta/tiles de cristal; `IslandStackCard` deja de duplicar el borde del renderer. Los estilos sólidos y el resto de la app no cambian.
- **Verificación:** **311 unitarios OK** (96 core + 215 app); **108 goldens + 2 `WaveSliderGestureTest` OK** (regrabados `glass_pill_idle`, `glass_pill_music` y `glass_alert_message_whatsapp`); builds debug/release OK; en emulador API 34: píldora compacta glass, tarjeta de música glass con controles tipo tecla, widgets de controles rápidos, widget en reposo con chips/estadísticas glass, mini-tarjeta apilada y cajón de apps translúcido; Inicio y Ajustes siguen con el tema original. Pendiente validar en Nothing A065.

## Ronda 97 - Release 1.8.4

- **Versión y build:** bump a `versionCode 22` / `versionName 1.8.4`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (311 tests: 96 core + 215 app); APK release R8 firmado con `signing/luma-release.jks`; `apksigner` v2 y `zipalign` OK.
- **Contenido:** Liquid Glass de la píldora y sus widgets con la receta CSS (ronda 96): cristal claro con velo índigo, brillo diagonal, borde blanco, brillo/reflejo interior, manchas de tema, controles de widgets como teclas/botones de cristal, tiles de controles rápidos y sin puntos de luz; Inicio, Ajustes, dock de Demo y estilo sólido sin cambios. Incluye todo 1.8.3 (cajón de apps al mantener pulsado con hasta 8 apps y herramientas, reconocimiento YouTube/vídeo, llamadas VoIP, clima, etc.).
- **Artefactos:** `releases/luma-1.8.4.apk` (2 046 099 B, SHA-256 `e2af625517a093c59f59c63a8674205b51db707e6ec5de40b40690530c991b83`), `releases/luma-1.8.4-mapping.txt.gz` (2 982 687 B, SHA-256 `d1aa2058f61feb5a58c5933729d1d40355947b9af88fcc99a67266b5c55ef7f1`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.4.
- **Validación:** 311 unitarios OK; 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; APK instalado/arrancado en emulador (`versionName=1.8.4`, `versionCode=22`).
- **Documentación:** READMEs ES/EN/FR/PT actualizados a 1.8.4 (luma-1.8.4.apk, SHA-256, 2 046 099 B / 2,05 MB, 311 tests, 108 goldens, descripción actualizada de Liquid Glass) y `workflow_state.md`.
- **Pendiente:** validación física en Nothing A065 del overlay real, grabadora con micrófono físico, lanzar apps desde el cajón y YouTube real.

## Ronda 98 - Fix del pie en el selector de apps del cajón

- **Problema:** en pantallas con barras del sistema o teclado, el pie del diálogo «Apps y herramientas» («Quitar todo» / «Listo») quedaba fuera de la pantalla.
- **Corrección (`AppDrawerPickerDialog`):** el diálogo se dibuja edge-to-edge con `decorFitsSystemWindows = false` y aplica `windowInsetsPadding(WindowInsets.safeDrawing)` (barras del sistema, cutout y teclado); la superficie se limita a la altura disponible (máx. 640 dp) y la lista `LazyColumn` usa `weight(1f, fill = true)`, de modo que la fila inferior queda siempre dentro de la tarjeta y visible.
- **Verificación:** `:island-core:test :app:testDebugUnitTest :app:assembleDebug` OK; en emulador API 34 (360×640 dp) el pie «Quitar todo / Listo» queda visible y dentro de la pantalla.

## Ronda 99 - Fix fiable de seek de vídeo (YouTube: cierre/reapertura, cambio de píldoras y otras acciones)

- **Análisis:** el seek se enviaba una sola vez a un `MediaController` cacheado; si YouTube/otra app cambiaba de sesión o proceso (cerrar/abrir app), o el primer `seekTo` llegaba mientras el reproductor aún se estaba reenganchando, se perdía sin reintento. Además el timeout optimista de 1,4 s revertía la barra antes de que un vídeo en buffering terminase el seek, y la selección no se refrescaba al accionar controles.
- **Corrección (`MediaSessionSource`):** `controller()`/`freshController()` resuelven el `MediaController` vivo desde `getActiveSessions` antes de cada acción (seek/pausa/skip), actualizan el controlador activo por token y evitan controlar sesiones obsoletas tras cerrar/abrir YouTube. `seekTo` marca el objetivo pendiente antes de enviarlo, guarda token/tiempo/intentos, hace seguimiento con ticks (hasta 3,5 s, ampliable a 8 s mientras `STATE_BUFFERING`) y **reintenta el seek hasta 3 veces** (cada 450 ms) si la posición real no se acerca al objetivo; registra en logcat (`IslandMedia` e `IslandOverlay`) cada intento, asentamiento, reintento o timeout. El objetivo pendiente sobrevive a un `null` transitorio de la misma sesión (p. ej. YouTube cambiando de vídeo) y solo se descarta al caducar o al cambiar de sesión; `rawPositionMs()` unifica el cálculo de posición con interpolación.
- **Política (`MediaSessionPolicy`):** nuevas reglas puras `shouldRetrySeek` (solo sin asentar, sin caducar, sin buffering, con intentos disponibles y pasado el retardo), `extendedSeekDeadline` (extiende por buffering con tope duro de 8 s) y constantes `SEEK_RETRY_AFTER_MS`, `SEEK_MAX_ATTEMPTS`, `SEEK_BUFFER_EXTENSION_MS`, `SEEK_MAX_DURATION_MS`.
- **Pruebas:** nuevos tests de `MediaSessionPolicyTest` (reintentos y extensión de deadline por buffering) -> **313 unitarios OK** (96 core + 217 app); 108 goldens + 2 `WaveSliderGestureTest` OK; builds debug/release OK. Pruebas extensas en emulador API 34 con **YouTube real** (Big Buck Bunny, Pikmin, Me at the zoo / autoplay): seek inicial, seek en pausa, seek reproduciendo, cambio de píldora (Música → Inactivo → Música) y seek, HUD de volumen y vuelta, cajón de apps y vuelta, botón Siguiente/otro vídeo, fin de vídeo con autoplay, cierre forzado de YouTube y reapertura con nuevo seek, cierre desde Recientes y reapertura; todos asentaron en la posición indicada (`seek settled` en logcat y `position` de `dumpsys media_session` coincidente). Pendiente validar en Nothing A065 con su versión de YouTube.

## Ronda 100 - Aviso de carga completa minimalista (`100%`)

- **Problema:** el aviso de carga completa («Carga completa», icono de check) se recortaba en la píldora con hueco y no comunicaba de forma directa que la batería llegó al 100 %.
- **Rediseño (`AlertIcon.BatteryFull`, `IslandOverlaySession`/`DemoState`/`PillCustomizationPanel`):** el aviso emite `IslandAlert("100%", AlertIcon.BatteryFull, 0xFFA9E8C6, 2_800L, tickSlot = TickSlot.FullCharge)`; icono de batería llena (`Icons.Rounded.BatteryFull`) en la burbuja izquierda, texto «100%» en negrita 15 sp con cifras tabulares y centrado en el ala derecha, y tic animado de carga completa. Se conserva la personalización de `TickSlot.FullCharge` (también inferida por `AlertIcon.BatteryFull` cuando no viene explícita) y el mismo tratamiento en la vista previa del editor de iconos (`IconTickPreview`) y en Demo.
- **Ancho (`IslandDimens.alertWidthWithHole`):** los títulos terminados en `%` reservan 10,5 dp/carácter (+10 dp) para que «100%» a 15 sp negrita nunca se elipsice en el ala derecha, incluso con fuentes del sistema grandes (~1,3×) (180 dp con hueco de 22, 540 px); el resto de títulos mantienen la fórmula anterior y sus goldens.
- **Pruebas y verificación:** `CameraHoleGeometryTest` ampliado y `PillCustomizationTest` actualizado -> **313 unitarios OK** (96 core + 217 app); golden `hole_notice_full_charge` regrabado (540×102, «100%» completo y centrado) y **108 goldens + 2 `WaveSliderGestureTest` OK** en emulador API 34; builds debug/release OK; en el emulador el demo de carga llega al 100 % y muestra el aviso «100%» con batería y tic sin cortes.

## Ronda 101 - Aviso de batería baja minimalista con tic de alerta/exclamación personalizable

- **Problema:** el aviso de batería baja («Batería baja · 15%») era largo, podía recortarse y usaba el tic de check genérico, poco adecuado para una alerta.
- **Píldora simple (`IslandOverlaySession`/`DemoState`/`PillCustomizationPanel`):** el aviso emite `IslandAlert("15%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, tickSlot = TickSlot.LowBattery)`; icono de batería baja en la burbuja izquierda, «15%» en negrita 15 sp con cifras tabulares centrado en el ala derecha y símbolo de alerta a la derecha. En la píldora con hueco mide 180 dp (540 px) y comparte el ancho reservado para porcentajes con «100%».
- **Tic de alerta/exclamación (`TickGlyph.Alert`/`TickGlyph.Exclamation`):** dos glifos nuevos (triángulo de alerta `ReportProblem` y exclamación `PriorityHigh`) disponibles en todos los selectores de tic derecho; `TickSlot.LowBattery` usa `Alert` por defecto (`TickSlot.defaultTickGlyph`/`defaultTickStyle`) y en Automático el tic toma el color coral del aviso. Se puede cambiar a exclamación u otro glifo, cuadro y color desde el editor de la píldora/aviso en Inicio o Ajustes; resetear vuelve a `Alert`. El repositorio respeta el valor por defecto de cada ranura y mantiene el estilo global heredado si el usuario lo personalizó; la clave `tick_defaults_v2` migra las instalaciones existentes que habían guardado Check/Redondo/Automático para todas las ranuras, de modo que ven `Alert` sin perder personalizaciones reales.
- **Vista previa e i18n:** `IconTickPreview` muestra el aviso de batería baja cuando se edita su tic y el de carga completa para el resto; etiquetas «Alerta»/«Exclamación» traducidas en ES/EN/FR/PT (1471 claves por idioma).
- **Pruebas y verificación:** `IconCustomizationTest`, `CameraHoleGeometryTest` y `PillCustomizationTest` ampliados -> **314 unitarios OK** (96 core + 218 app); golden `hole_notice_low_battery` regrabado (540×102) y **108 goldens + 2 `WaveSliderGestureTest` OK** en emulador API 34; builds debug/release OK.

## Ronda 102 - Avisos de sistema: X a la derecha al desconectar o apagar

- **Comportamiento:** en los avisos de estado del sistema (Wi-Fi, auriculares, Bluetooth, modo avión, No molestar, ubicación/GPS, USB, punto de acceso, NFC, ahorro de batería, datos móviles…), las conexiones o estados activos mantienen su icono y el tic de check; al desconectar o apagar, la píldora conserva el icono tachado a la izquierda y muestra ahora una **X** en el tic derecho, con el mismo tono gris pizarra del estado apagado (`alertTickGlyph`).
- **Personalizable:** nuevo `TickGlyph.Cross` («Cruz»: `Icons.Rounded.Close`) disponible en todos los selectores de tic derecho; el tic sigue siendo personalizable por ranura (glifo, cuadro y color) como antes. Si el usuario elige otro glifo se respeta también en apagado; si solo cambia cuadro o color, el estado apagado conserva la X con ese estilo. El pulso de bloqueo/desbloqueo (`Unlock` activo) mantiene el check.
- **i18n:** «Cruz» traducida en ES/EN/FR/PT (1472 claves por idioma).
- **Pruebas y verificación:** `PillCustomizationTest` ampliado -> **315 unitarios OK** (96 core + 219 app); 7 goldens de estados apagados regrabados (`hole_alert_wifi_off`, `hole_alert_headphones_off`, `hole_alert_bluetooth_off`, `hole_alert_airplane_off`, `hole_alert_dnd_off`, `hole_alert_location_off`, `hole_alert_usb_off`) y **108 goldens + 2 `WaveSliderGestureTest` OK** en emulador API 34; builds debug/release OK.

## Ronda 103 - Cajón de aplicaciones sin nombres bajo los iconos

- **Cambio (`AppDrawerCard`):** las fichas del cajón muestran solo el icono (app instalada o herramienta), centrado en su celda, sin el texto del nombre debajo; se mantienen la cuadrícula 1-4 / 3×2 / 4×2, las alturas de tarjeta y los estilos sólido y Liquid Glass. El nombre se conserva como descripción de accesibilidad de la ficha (`contentDescription = entry.label`) para TalkBack.
- **Verificación:** builds debug y release OK; 315 unitarios OK (96 core + 219 app); 108 goldens + 2 `WaveSliderGestureTest` OK; en emulador API 34 (Demo, pulsación larga en la píldora) el cajón muestra las herramientas (linterna, grabadora, cronómetro) solo con iconos, sin etiquetas.

## Ronda 104 - Release 1.8.5

- **Versión y build:** bump a `versionCode 23` / `versionName 1.8.5`; `:island-core:test :app:testDebugUnitTest :app:assembleRelease` OK (315 tests: 96 core + 219 app); APK release R8 firmado con `signing/luma-release.jks`; `apksigner` v2 y `zipalign` OK.
- **Contenido:** avisos de batería minimalistas (carga completa «100%» con batería llena y check; batería baja «15%» con tic de alerta/exclamación personalizable), X en el tic derecho de los avisos de sistema desconectados/apagados con nueva «Cruz» personalizable, cajón de apps solo con iconos sin nombres y fixes de fiabilidad del seek de vídeo/YouTube y del pie del selector de apps. Incluye todo 1.8.4 (Liquid Glass de píldora y widgets, cajón de apps, herramientas, llamadas VoIP, clima, etc.).
- **Artefactos:** `releases/luma-1.8.5.apk` (2 046 191 B, SHA-256 `64bc7a2f52b7b43c4fdc893c18da147f21a7a6528800fe5cbb57c5cb0cf87135`), `releases/luma-1.8.5-mapping.txt.gz` (2 985 876 B, SHA-256 `f7d7e09bd2ac6a31d51863e5a084e9da95bb711baf0f6fa51dc672fec3627840`), `releases/SHA256SUMS.txt` y `releases/RELEASE_NOTES.md` en inglés solo de 1.8.5.
- **Validación:** 315 unitarios OK; 108 goldens + 2 `WaveSliderGestureTest` OK en emulador API 34; APK release instalado y arrancado en emulador (`versionName=1.8.5`, `versionCode=23`).
- **Documentación:** READMEs ES/EN/FR/PT actualizados a 1.8.5 (luma-1.8.5.apk, SHA-256, tamaño, 315 tests, 108 goldens, descripción de novedades, 11 iconos de tic) y `workflow_state.md`.
- **Publicación:** commit de release en `main`, tag `v1.8.5` y GitHub Release publicada con APK + mapping: https://github.com/Amaru221/Luma/releases/tag/v1.8.5
- **Pendiente:** validación física en Nothing A065 del overlay real, grabadora con micrófono físico, lanzar apps desde el cajón y YouTube real.
