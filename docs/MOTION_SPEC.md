# Motion & State Spec

Fuente de verdad en código: `island-core/.../machine/IslandReducer.kt`,
`island-core/.../motion/IslandMotionTokens.kt` e `IslandDimens.kt`.
Este documento es la especificación legible para diseñadores e implementadores.

---

## 1. Estados

```kotlin
sealed interface IslandState {
    data object Hidden
    data class Compact(active: IslandItem, queue: List<IslandItem>)
    data class Expanded(active: IslandItem, queue: List<IslandItem>)
    data class Alert(alert: IslandAlert, previous: IslandItem?, queue: List<IslandItem>)
    data class Dismissing(active: IslandItem?, queue: List<IslandItem>, target: Hidden|Compact, nextActive: IslandItem?)
}
```

- `Hidden`: no se dibuja nada. `appear = 0`.
- `Compact`: pill de 34 dp; `travel = 0`.
- `Expanded`: tarjeta; `travel = 1`.
- `Alert`: pulso temporal de tamaño compacto, siempre a `travel = 0`; `previous` es el contenido al que se
  vuelve tras `holdMs`.
- `Dismissing`: animación de salida en curso; `active` es el contenido de la tarjeta que se va, `nextActive`
  es el contenido del pill que entra. Al terminar la animación el coordinador envía `TransitionFinished`.

`Dismissing` es **reversible**: si llega `Tap` (hacia `Compact`) o `Show`/`Focus` durante la salida, la
máquina vuelve al estado destino y la capa de movimiento continúa desde los valores actuales de los
`Animatable` (sin snap).

## 2. Prioridades (`IslandItem.priority()`)

| Rank | Tipo | Nota |
|---|---|---|
| 0 | Call | el único que preempta `Expanded` |
| 10 | Navigation | |
| 20 | Charging (cargando) / 21 si no carga | |
| 21 | Flashlight on / 22 off | |
| 22 | Recording / 23 pausada | |
| 23 | Timer running / 24 pausado | |
| 24 | Volume | |
| 26 | Quick controls | |
| 27 | Barcode | |
| 30 | Music playing / 31 pausada | |
| 40 | Transfer / 41 si pausada o completada | |
| 50 | Notification | empate: la más nueva gana |
| 55 | Notes (checklist) | |
| 56 | App search | |
| 60 | Idle | fallback, nunca se encola |

## 3. Transiciones permitidas

| Desde | Intención | Guarda | Hacia |
|---|---|---|---|
| Hidden | Show(item) | — | Compact(item) |
| Compact | Tap | — | Expanded(active, queue) |
| Compact | Cycle(Next/Prev) | queue.size ≥ 1 | Compact(rotada) |
| Compact | Show(item) | misma key | Compact(item actualizado) |
| Compact | Show(item) | prioridad ≤ activo | Compact(item, cola + activo anterior si no es Idle) |
| Compact | Show(item) | prioridad > activo | Compact(activo, cola + item) |
| Compact | Show(Idle) | activo ≠ Idle | sin cambios |
| Compact | Pulse(alert) | — | Alert(alert, previous = activo, queue) |
| Compact | Hide | — | Dismissing(activo, queue, Hidden, null) |
| Compact | DismissActive | cola no vacía | Compact(primero de cola, resto) |
| Compact | DismissActive | sin cola | Compact(Idle) (o Dismissing→Hidden si ya era Idle) |
| Expanded | Tap / Collapse / SwipeUpDismiss | — | Dismissing(activo, queue, Compact, activo) |
| Expanded | Show(rank 0) | activo ≠ rank 0 | Expanded(nuevo, cola + activo anterior) |
| Expanded | Show(otro) | — | Expanded(activo, cola + item) |
| Expanded | Update(item) | — | actualiza activo/cola en sitio |
| Expanded | DismissActive | activo ≠ Idle | Dismissing(activo, resto, Compact, siguiente o Idle) |
| Expanded | DismissActive | activo = Idle | Dismissing(activo, [], Hidden, null) |
| Expanded | Pulse(alert) | — | Alert(alert, previous = activo, queue) |
| Expanded | Timeout(AutoCollapse) | auto-colapso activado | Dismissing(activo, queue, Compact, activo) |
| Alert | Timeout(AlertHold) | — | Compact(previous ?: primero de cola ?: Idle) |
| Alert | Tap / Collapse | — | Compact(previous ?: primero de cola ?: Idle) |
| Alert | Pulse(nuevo) | — | Alert(nuevo, mismo previous/queue) |
| Dismissing(Compact) | Tap | nextActive ≠ null | Expanded(nextActive, queue) |
| Dismissing(Compact/Hidden) | Show(item) | — | Compact(item, queue sin item) |
| Dismissing(Compact) | Hide | — | Dismissing(…, Hidden, null) |
| Dismissing(Compact) | TransitionFinished | — | Compact(nextActive ?: activo ?: Idle, queue) |
| Dismissing(Hidden) | TransitionFinished | — | Hidden |
| Cualquiera | Remove(key) | — | quita activo/cola y promueve al siguiente (ver reducer) |
| Cualquiera | Focus(item) | — | fuerza `item` como activo (Compact o Expanded según estado; sale de Alert/Dismissing a Compact) |

`LongPress` no cambia estado en el reducer: es una acción de UI (en la demo alterna play/pause; en el overlay
muestra un pulso informativo).

## 4. Temporizadores

| Estado | Timer | Valor |
|---|---|---|
| Alert | `AlertHold` → Timeout | `alert.holdMs` (demo: 2 200–2 800 ms; overlay: 2 300 ms) |
| Expanded + auto-collapse ON | `AutoCollapse` → Timeout | Música 8 000 · Carga 6 500 · Linterna 6 000 · Notificación 7 000 · Grabación/Timer/Idle 0 (no auto-colapsan) |

## 5. Geometría (dp)

| Elemento | Valor |
|---|---|
| `COMPACT_HEIGHT` | 34 |
| `COMPACT_RADIUS` | 17 (= height/2) |
| `compactWidth(Music / Charging / Flashlight / Notification / Recording / Timer / Volume / Controls / Barcode / Transfer / Notes / Navigation / AppSearch / Idle)` | 100 / 90 / 92 / 118 / 104 / 92 / 96 / 92 / 98 / 104 / 92 / 100 / 96 / 90 |
| `alertWidth(title)` | `(62 + 6.9 × len).coerceIn(118, 236)` |
| `expandedWidth(screenW)` | `min(screenW − 16, 408)`, mínimo 260 |
| `EXPANDED_RADIUS` | 36 |
| `expandedHeight(Music / Charging / Flashlight / Notification / Recording / Timer / Volume / Controls / Barcode / Transfer / Notes / Navigation / AppSearch / Idle)` | 204 / 176 / 148 / 142 / 144 / 144 / 156 / 196 / 164 / 148 / 212 / 152 / 176 / 232 |
| `TOP_MARGIN` | 8 (en la demo 12 para alinear con la status bar simulada) |
| `CARD_PADDING` | 18 (16 en notificación/grabación/timer) |

Mapeo del shell animado:

```
width  = lerp(compactWidth, expandedWidth, widthTravel)
height = lerp(34,           expandedHeight, heightTravel)
radius = lerp(17,           36,             radiusTravel)
```

En modo **scrub** los tres travels se sustituyen por `scrubProgress` (0..1). Durante el **drag vertical**
se sustituyen por `dragTravel = 1 − pull / (0.9 × cardHeight)`.

## 6. Springs (semántica Compose `spring(stiffness, dampingRatio)`)

| Token | Stiffness | ζ | Overshoot |
|---|---|---|---|
| `Expand` | 380 | 0.80 | 1.5 % |
| `CollapseWidth` | 300 | 0.72 | 3.8 % |
| `CollapseHeight` | 300 | 1.00 | 0 % |
| `ContentSwap` | 420 | 0.82 | 1.1 % |
| `Appear` | 500 | 0.75 | 1.1 % |
| `Disappear` | 420 | 1.00 | 0 % |
| `AlertPulse` | 600 | 0.55 | 12.6 % |
| `DragDismiss` | 260 | 0.90 | 0 % |
| `DragCancel` | 420 | 0.70 | 4.6 % |

`overshoot = exp(−πζ / √(1−ζ²))`. Con `stiffness` 380 y ζ 0.80, ωn = 19.5 rad/s y el asentamiento visible
(≈0.5 %) llega en ~330–450 ms. Modo slow-mo: `speed = 0.35` escala `stiffness / speed²` manteniendo ζ
(misma forma, ~3× más lento).

## 7. Ventanas de contenido

Con `p = effectiveTravel()`:

```
pillAlpha  = 1 − ramp(p, 0.06, 0.40)
pillScale  = 1 − 0.14 × ramp(p, 0, 0.40)        // × alertScale en Alert
cardAlpha  = ramp(p, 0.14, 0.68)
cardScale  = lerp(0.92, 1, ramp(p, 0.14, 1))    // origen arriba-centro
appear     : alpha 0..1 · escala 0.86..1 (origen arriba-centro)
```

- Expandir: el pill se desvanece primero (p 0.06→0.40) y la tarjeta aparece solapada (0.14→0.68).
- Colapsar: el mismo camino al revés; la tarjeta se va durante la primera mitad y el pill reaparece al final.
- `Alert`: rebote `alertScale` 0.80 → 1 con `AlertPulse`; si viene de `Expanded`, colapsa con `DragDismiss`
  (~260 ms) antes del rebote.

## 8. Gestos

| Gesto | Implementación | Resultado |
|---|---|---|
| Tap en pill | `awaitPillGesture` (slop 8 dp, long-press 500 ms) | `Tap` → expandir |
| Long-press en pill | timeout de long-press con háptica | `callbacks.onLongPress` |
| Swipe horizontal en pill | delta > 30 dp | `Cycle(Next/Prev)` |
| Swipe arriba en pill | delta y < −28 dp | `Tap` (expandir) |
| Tap fuera de la tarjeta | scrim transparente fullscreen | `Collapse` |
| Drag vertical arriba sobre la tarjeta | `detectVerticalDragGestures`; `pull = min(0.86, −dy / (0.9 × h))`; travel = 1 − pull | al soltar: ≥ 0.30 → `SwipeUpDismiss`; si no, spring `DragCancel` de vuelta a 1 |
| WaveSlider | tap/drag horizontal → fracción 0..1 | música: seek; linterna: brillo (5 %..100 %) |
| Botones de tarjeta | pressScale 0.88–0.94 + háptica/click | acciones de `IslandCallbacks` |

El scrim solo existe en `Expanded` y `Dismissing(→Compact)`; en `Compact` la ventana del overlay es pequeña y
no intercepta toques fuera del pill.

## 9. Overlay (WindowManager)

| Estado | Ventana | Tamaño | Flags |
|---|---|---|---|
| `Compact` | **Tight** | 140 dp × (topOffset + 34 + 22) dp, `Gravity.TOP or CENTER_HORIZONTAL` | `TYPE_APPLICATION_OVERLAY`, `NOT_FOCUSABLE`, `NOT_TOUCH_MODAL`, `LAYOUT_IN_SCREEN`, `LAYOUT_NO_LIMITS`, `HARDWARE_ACCELERATED` |
| `Expanded` · `Alert` · `Dismissing` | **Fullscreen** | `MATCH_PARENT × MATCH_PARENT` | las mismas + scrim interno en el stage |

- `layoutInDisplayCutoutMode`: `ALWAYS` (API 30+) / `SHORT_EDGES` (API 28–29).
- `topOffset`: centro vertical del cutout superior si existe; si no, 8 dp.
- La ventana nunca se recoloca por frame; solo cambia entre Tight y Fullscreen en fronteras de estado.
- Cuando la `MainActivity` está en primer plano el servicio retira la ventana (`OverlayState.appVisible`);
  al salir (Home) la vuelve a añadir en el modo que corresponda al estado actual.
- Datos reales conectados: `ACTION_BATTERY_CHANGED` sticky (porcentaje, plugged, temperatura) y reloj/fecha
  para el pill Idle (actualizado cada 15 s).

## 10. Colores y tipografía

| Rol | Valor |
|---|---|
| Shell cápsula | `#050609` + sheen vertical blanco 8.5 %→0 + hairline blanco 11 % |
| Texto principal / secundario / terciario | `#F7F8FA` · blanco 72 % · blanco 45 % |
| Menta (primario UI) | `#A9E8C6` · bright `#CBF8E0` · deep `#56C596` · ink `#06251A` |
| Ámbar (carga/linterna) | `#FFC26B` · deep `#FF9A45` · ink `#2B1602` |
| Coral / rojo (grabación, power) | `#FF8E86` / `#FF5A66` / `#FF4D5E` |
| Azul / violeta / cielo | `#8FC7FF` · `#C7B8FF` · `#7FE3F0` |
| Música | gradiente `#21141A → #0A090C` + glows radiales de `accentSecondary` (55 %) y `accent` (24 %) |
| Carga | `#0C1B13 → #07120C` + colinas verdes en capas (3 ridges animados 14 s) + glows lima/ámbar |
| Linterna | `#16120C → #070605` + glow ámbar 20 % |
| Notificación | `#101512 → #070908` + glow del accent 18 % |
| Grabación | `#1B0E11 → #090607` + glow rojo 22 % |
| Timer | `#0E1426 → #070A14` + glows azul/menta |
| Idle | `#1B2566 → #3A3185 → #7C4A80 → #D27A6D` + sol `#FFF1D6` + ridges oscuros |
| Tipografía | títulos 14.5–17 sp SemiBold · timer 29–38 sp Bold/ExtraBold tabular (`tnum`) · reloj idle 62 sp Light · labels 10–12.5 sp Medium |

## 11. Tarjetas P2.1 (Quick controls · Volume · Transfer)

| Tarjeta | Compacto | Expandido |
|---|---|---|
| **Quick controls** (`key="controls"`, rank 26) | 3 mini burbujas de 22 dp (Wi-Fi menta, Bluetooth azul, DND coral) activas = color sólido + icono oscuro; inactivas = blanco 12 % | `#11131B → #06070B` + glows menta/violeta; cabecera + badge “N active”; grid 3×2 de tiles (círculo 42 dp + label 10.5 sp), activo = degradado del acento + icono oscuro + borde blanco 26 %. Ids: `wifi, bluetooth, flashlight, dnd, airplane, dark`. `onQuickAction(id)` |
| **Volume** (`key="volume"`, rank 24) | burbuja VolumeUp/VolumeOff (degradado cielo→violeta si suena) + “65 %” o “Muted” (ámbar) | `#111324 → #07070F` + glows cielo/violeta; cabecera “Volume · {outputLabel} · Media” + porcentaje 24 sp (o “Muted” 18 sp ámbar); botón mute 38 dp + `WaveSlider` 34 dp (amplitud 2.2 + 3·nivel dp, longitud 28 dp, degradado cielo→violeta) + labels Silent/Loud. `onVolumeChange`, `onVolumeMuteToggle` |
| **Transfer** (`key="transfer"`, rank 40/41) | burbuja Download/Check degradado menta + “68 %” (o Paused ámbar / Done) + micro-barra vertical 3×12 dp | `#0C1714 → #060B09` + glows menta/cielo; icono 38 dp, título Downloading/Paused/Download complete, `appLabel · fileName`, botones pausa/play 38 dp y cerrar 34 dp; porcentaje 26 sp + “speed · eta” 11.5 sp; barra de 8 dp con degradado menta→cielo→violeta y `spring(180, 0.9)` (alpha 0.55 en pausa). Ticker demo: +0.6 %/s, velocidad 3.2 ± 0.4 MB/s, ETA en segundos, `Pulse("Download complete")` al 100 %. `onTransferTogglePause`, `onTransferCancel` |

## 12. Tarjetas P2.2 y pila de tarjetas

| Elemento | Compacto | Expandido |
|---|---|---|
| **Stack** (cualquier `Expanded` con cola) | — | Todas las mini-tarjetas de la cola (sin tope) de **46 dp** (radio 22, inset lateral 8, gap 6, top 6, bottom 6) bajo la tarjeta activa: `stackExtra(n) = 6 + 46n + 6(n−1) + 6` dp, animado con `Expand`; alpha de la pila `ramp(p, 0.60, 0.95)`; tap en la mini-tarjeta `i` → `PromoteQueued(i)`; el shell total mide `expandedHeight + stackExtra` y el drag-up usa esa altura. |
| **Barcode** (`key="barcode"`, rank 27) | 98 dp · burbuja QrCode2 blanca-menta + últimos 4 alfanuméricos | 164 dp · `#101218 → #07080B` + glow menta; título/subtítulo + badge “Gate B12”; tira clara `#F6F2E8` (radio 18, 82 dp) con barras vectoriales deterministas (`seed = ch·1103515245 + 12345`, barra 1–3 u, gap 1–3 u, guardas 104/105) y código en monoespaciada 11 sp con tracking 1.4 sp |
| **Notes** (`key="notes"`, rank 55) | 92 dp · burbuja Checklist menta + `hechos/total` | 212 dp · fondo verde oscuro + panel interior `#E4F7E8 → #CFEDD6` (radio 26, padding 12/14); cabecera con icono, título y contador; hasta 4 filas tocables (círculo 19 dp, check 13 dp, texto 13.5 sp tachado/atenuado al estar hecho); `onNoteToggle(index)` |
| **Navigation** (`key="navigation"`, rank 10) | 100 dp · burbuja TurnRight cielo→azul + distancia | 152 dp · `#0C1D2E → #060D15` + glows cielo/menta; icono 44 dp, distancia 21 sp bold + maniobra 11.5 sp, carretera 13.5 sp, ETA 15 sp menta + minutos, cerrar 32 dp; barra 6 dp cielo→menta→violeta `spring(160, 0.9)`; pie “x.x km left” / “N min · ETA hh:mm”; ticker +0.004/s |
| **App search** (`key="search"`, rank 56) | 96 dp · burbuja Search cielo→violeta + “Search” | 176 dp · `#11121C → #07070C` + glows violeta/cielo; campo pill 44 dp con lupa, query 15 sp, cursor 2×18 dp menta parpadeando (520 ms reverse) y “Search apps”; label “Suggested”; 5 chips de app (círculo 44 dp con degradado tonal + icono oscuro: Music/Maps/Photos/Notes/Browser) con `pressScale` 0.93; tap → `onAppLaunch(id)` |

## 13. Ajustes (P3)

Persistidos con DataStore Preferences (`island_settings.preferences_pb`) mediante `SettingsRepository`
(StateFlow optimista + escritura asíncrona). Valores por defecto y efecto:

| Ajuste | Default | Rango / valores | Efecto |
|---|---|---|---|
| `dynamicColor` | `true` | on/off (solo API ≥ 31) | `dynamicDarkColorScheme(context)`; `LocalIslandPalette` se deriva del esquema dinámico |
| `accentPalette` | `Default` | Default, Mint, Amber, Sky, Violet, Coral | esquema oscuro + `LocalIslandPalette` (primary/onPrimary/secondary/secondaryBase/tertiary) usado por `DockButton`, `GlassSwitch`, `ToggleChip` y `MaterialTheme`; elegir paleta pone `dynamicColor=false` |
| `idleWidget` | `Both` | Both, Clock, Weather | `IdleCard` lee `LocalIslandSettings`: Both = pill clima + reloj 62 sp + subtítulo + 3 stats; Clock = solo reloj + subtítulo; Weather = hero `22°` 64 sp + condición + “Newcastle · Feels like 22°” + 3 stats |
| `islandTopOffsetDp` | `12f` | 8..32 dp | margen superior de `IslandStage` en la demo; en overlay se suma `max(0, offset − 12)` al offset de cutout |
| `animationSpeed` | `1f` | 0.75 / 1.0 / 1.25 | multiplica `controller.motionSpeed` (combinado con slow-mo 0.35 del Lab); `spec()` usa `stiffness / speed²` con clamp 0.2..2.0 |
| `autoCollapseEnabled` / `autoCollapseSeconds` | `false` / `7` | 3..12 s | `IslandCoordinator.autoCollapseEnabled` + `autoCollapseMsOverride = seconds × 1000` (sustituye la duración por tipo) |
| `hapticsEnabled` | `true` | on/off | gate de `performHapticFeedback(LongPress)` en `IslandStage` (demo y overlay) |
| `systemPanelsEnabled` | `true` | on/off | Quick controls: `wifi`/`airplane` → `Settings.Panel.ACTION_INTERNET_CONNECTIVITY`; `bluetooth` → `ACTION_BLUETOOTH_SETTINGS`; `dnd` → `ACTION_ZEN_MODE_PRIORITY_SETTINGS`; `flashlight` → `CameraManager.setTorchMode` real (`AppGraph.toggleTorch()`); `dark` solo demo |

La UI es `ModalBottomSheet` Material 3 (`Switch`, `Slider`, `FilterChip`, `Button`, `HorizontalDivider`)
abierta desde el botón de engranaje de la cabecera del dock. El overlay aplica `animationSpeed`,
`autoCollapse*`, `hapticsEnabled` e `idleWidget` (vía `LocalIslandSettings`) y reacciona a los cambios en
caliente (`AppGraph.settings` StateFlow).

## 14. Overlay: motores y paridad de sistema (P4)

Ambos backends comparten `IslandOverlaySession` (coordinador + controlador + `ComposeView` + batería/reloj +
`AppGraph.events` + ajustes). Solo cambian tipo de ventana, flags y estrategia táctil:

| Motor | Servicio | Tipo de ventana | Flags extra | Táctil |
|---|---|---|---|---|
| System overlay | `IslandOverlayService` (foreground service, notificación low) | `TYPE_APPLICATION_OVERLAY` | — | Ventana **Tight** 140 dp × (top + 34 + 22) dp en `Compact`; **Fullscreen** en `Expanded`/`Alert`/`Dismissing` (scrim). `updateViewLayout` solo en fronteras de estado |
| Accessibility | `IslandAccessibilityService` (system-bound, `BIND_ACCESSIBILITY_SERVICE`, `canRetrieveWindowContent=false`) | `TYPE_ACCESSIBILITY_OVERLAY` | `FLAG_SHOW_WHEN_LOCKED` | Intenta `OnComputeInternalInsets` (región = rect del pill + 14 dp en `Compact`/`Alert`, pantalla completa en `Expanded`/`Dismissing`, vacía en `Hidden`/oculto); en API 34 + targetSdk 35 el campo `touchableRegion` está denegado por hidden API (`max-target-r`) → **fallback Tight/Fullscreen** como el motor System |

Común a ambos:
- `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS |
  FLAG_HARDWARE_ACCELERATED`, `layoutInDisplayCutoutMode = ALWAYS` (API 30+) / `SHORT_EDGES` (28–29),
  `gravity = TOP | CENTER_HORIZONTAL`, `PixelFormat.TRANSLUCENT`.
- `topOffset = cutoutCentreY − 17 dp` si hay cutout superior; si no, 8 dp; más `max(0, islandTopOffsetDp − 12)`.
- Ocultación: cuando `OverlayState.appVisible` (demo en primer plano) o `accessibilityOverlayEnabled=false`
  (toggle de stop en accesibilidad). En System se retira la ventana; en Accessibility con región táctil se
  mantiene adjunta con `visibility=GONE` y región vacía; en fallback se retira la ventana.
- Rotación / configuración: `onConfigurationChanged` → `IslandOverlaySession.onConfigurationChanged()`
  recalcula `screenWidthDp`, topOffset y re-aplica layout/región.
- Selección de motor (`IslandSettings.overlayEngine`): `Auto` (accesibilidad si está habilitada; si no,
  System), `System`, `Accessibility`. `OverlayState.start/stop` decide backend y activa/suspende el flag de
  accesibilidad; si `Accessibility` no está habilitado, la UI abre `Settings.ACTION_ACCESSIBILITY_SETTINGS`.

## 15. Calidad: Baseline Profile, goldens y medición (P5.1)

| Pieza | Implementación |
|---|---|
| Baseline Profile | `tools/generate_baseline_profile.py` → `app/src/main/baseline-prof.txt` con **93 reglas de clase** (43 de `:app` + 50 de `:island-core`, incluidas clases internas `Outer$Inner`). AGP lo empaqueta como `assets/dexopt/baseline.prof` (+ `.profm`) en release/benchmark; `androidx.profileinstaller:profileinstaller:1.4.0` lo instala al arrancar. |
| Build `benchmark` | `initWith(release)` + `signingConfig = debug` + `isDebuggable = false` + `matchingFallbacks += release` → `app-benchmark.apk` (R8 + shrink, ~1,63 MB), instalable para medir arranque/frames sin penalización de debug. |
| Golden screenshots | `app/src/androidTest/.../golden/GoldenScreenshotTest.kt` (Compose `ui-test-junit4`): **24 casos estáticos deterministas** a `Density(3f)` con `LocalIslandSettings` fijo y `IslandPalette.Default`: 14 casos base (pills Música pausada/Carga/Notificación/Idle; tarjetas Música pausada, Linterna off, Notificación, Timer, Quick controls, Transfer pausado, Barcode, Notes, Navigation, Idle Weather, con `IslandPillContent`/`IslandCardContent`) + 6 `hole_pill_*` de P6 (Música, Carga, Notificación, Idle con batería 76 %, Quick controls, Transfer pausado con `IslandHolePillContent` a 22 dp, fondo negro plano sin lente) + 2 `hole_pill_charging_ring_*` de P6.1 (anillo de carga al 76 % y al 100 % con fase fija) + 2 `card_*_hole_inset` de P6.2 (tarjeta full-bleed con contenido inset 21 dp sin lente).. `recordGoldens=true` escribe PNG en `files/goldens`; el modo normal compara contra `app/src/androidTest/assets/goldens/*.png` con diferencia media absoluta ≤ **2,5/255**. |
| Medición | `tools/perf_suite.py` (instala `app-benchmark.apk`, warm-up, 3 arranques en frío `am start -W`, 6 ciclos expandir/colapsar + `dumpsys gfxinfo framestats`, `screenrecord` 540×960 + `analyze_transition.py`) y `tools/frame_stats.py` (percentiles total/UI/render, % > 16,7 ms y > 33,3 ms, refresco). Salida en `docs/measurements/perf_emulator.md/.json` + `perf_gfxinfo_raw.txt` + `transition_benchmark.csv/.log/_sheet.jpg`. |

Resultado de la última ejecución en `opentv_phone` (API 34, 1080×1920 @ 480 dpi, QEMU/GPU software, 60 Hz):

| Métrica | Valor |
|---|---|
| Arranque en frío (TotalTime, 3 ejecuciones) | 1405 / 1352 / 1354 ms → mediana **1354 ms** |
| Frames en 6 ciclos (291 frames) | janky 273 (93,81 %); p50/p90/p95/p99 = 89 / 113 / 117 / 650 ms |
| `framestats` (buffer circular de 120; 119 válidos) | total p50 124,4 · p99 163,0 ms · UI p50 34,8 ms · render p50 89,8 ms |
| `screenrecord` + analizador | 20,04 fps · 181/181 frames detectados · pico 516×306 px (= 344×204 dp, coincide con los tokens) |

Notas de implementación: el header de `framestats` de Android 14 intercambia las columnas
`FrameInterval`/`FrameStartTime` respecto a los datos, así que `frame_stats.py` elige el valor que cae en el
rango de intervalo de frame (4–40 ms). El `PROFILEDATA` es un buffer circular de 120 frames, por lo que los
percentiles por frame usan 119 muestras mientras el resumen de `gfxinfo` cuenta los 291 frames.

**Limitaciones (P5.2):** el emulador Play Store (user build) no permite `BaselineProfileRule` ni perfiles a
nivel de método, y su GPU por software no valida 60/120 fps. El Macrobenchmark oficial
(`androidx.benchmark.macro`, `StartupTimingMetric`/`FrameTimingMetric`) y la medición en hardware real
(120 Hz, plegables) quedan como P5.2.

## 16. Calidad en hardware real: Macrobenchmark y medición en teléfono (P5.2)

Módulo **`:benchmark`** (`com.android.test`, `targetProjectPath = ":app"`, build type `benchmark`
debuggable propio) + `<profileable android:shell="true"/>` en `:app`; dependencias
`androidx.benchmark:benchmark-macro-junit4:1.5.0` y `androidx.test.uiautomator:uiautomator:2.3.0`.
Con 1.3.3 el arranque fallaba en Android 16 (`Unable to confirm activity launch completion … gfxinfo
framestats`); 1.5.0 lo resuelve sin tocar los tests.

| Benchmark (`:benchmark:connectedBenchmarkAndroidTest`) | Configuración | Resultado en Nothing A065 (Android 16, API 36) |
|---|---|---|
| `StartupBenchmark.coldStartupNoCompilation` | `StartupTimingMetric`, `COLD`, `CompilationMode.None()`, 5 iter. | mediana **311,2 ms** `timeToInitialDisplayMs` (304,3–316,7) |
| `StartupBenchmark.coldStartupBaselineProfile` | `Partial(BaselineProfileMode.UseIfAvailable, warmup=3)`, 5 iter. | mediana **273,7 ms** (271,6–305,9) → **−37,6 ms / −12,1 %** |
| `IslandAnimationBenchmark.expandCollapseFrameTiming` | `FrameTimingMetric`, `WARM`, 5 iter. × 3 ciclos Expand/Collapse (UiAutomator), `setupBlock` lanza la app | `frameDurationCpuMs` P50/P90/P95/P99 = 13,69 / 15,68 / 16,57 / 18,97 ms · `frameOverrunMs` = +6,88 / +7,37 / +7,58 / +9,79 ms · `frameCount` mediana 680 |

Medición cruzada con `tools/perf_suite.py --serial 215e4698 --expand-button 251,2119
--skip-rotation-lock --name perf_phone` (build `benchmark`, toques `adb` reales, sin UiAutomator):

| Métrica | Valor |
|---|---|
| Arranque en frío `am start -W` (3 runs) | 173 / 171 / 165 ms → mediana **171 ms** |
| Refresco activo de la app (`dumpsys display`, `framestats`) | **90 Hz** (`mActiveRenderFrameRate=90.0`, 89,8 Hz medido); el panel soporta 60/90/120 y el launcher usa 120 |
| `gfxinfo` (6 ciclos, 1 153 frames) | **4 janky (0,35 %)** · 0 missed vsync · 1 slow UI · 3 slow draw |
| `framestats` (118 válidos de 120) | total p50 17,74 ms · UI p50 2,75 ms · render p50 15,17 ms |
| `screenrecord` 540×1206 + analizador | 806 frames a **89,8 fps** · 806/806 detectados · pico 524×270 px (= 395×204 dp: `min(screenW−16, 408)` en 411 dp) |

Interpretación: con toques reales (sin accesibilidad) el Demo mantiene el refresco activo de 90 Hz casi
sin jank; el escenario Macrobenchmark con UiAutomator + Perfetto reporta overrun positivo en todos los
frames (presupuesto 8,33 ms a 120 Hz frente a 13,69 ms de CPU p50), por lo que no se valida 120 fps.
El coste continuo del Demo es el wallpaper a pantalla completa (`ApricotDuskWallpaper`, degradados
radiales + 150 círculos por frame) y el waveform/equalizer (`LiveWaveform`, equalizer del pill). Se
anota como **N18**; `BaselineProfileRule` (perfil a nivel de método) no puede ejecutarse en builds
`user` sin root (N19).

## 17. Camera hole fit: la "bolita" de la cámara frontal (P6)

Ajuste **Island settings → CAMERA HOLE**: el usuario calibra el hueco de la cámara frontal (ancho × alto)
y la isla se construye alrededor para mostrar información a ambos lados sin dibujar nada detrás de la
cámara.

| Pieza | Regla / valor |
|---|---|
| Calibración | `cameraHoleEnabled` (default on) · `cameraHoleWidthDp` 10–48 dp · `cameraHoleHeightDp` 10–30 dp (default 22 × 22, paso 0,5 dp, normalizados en `IslandSettings`) · persistido en DataStore (`camera_hole_enabled/width_dp/height_dp`) |
| Centro del hueco | `CAMERA_HOLE_TOP = 17 dp` desde el borde superior de la cápsula (= centro del pill de 34 dp); el hueco es una cápsula/óvalo con radio `min(w,h)/2` |
| Cápsula compacta | `compactWidthWithHole(item, holeW) = clamp(holeW) + 90 dp` (uniforme para todos los ítems; ronda 15); `EXTRA_WIDTH = 2 × (EDGE_PAD 8 + WING 34 + CLEARANCE 3)` → **112 dp** con 22 dp, 100 dp con 10 o 138 dp con 48 |
| Alas | izquierda (glifo) y derecha (valor) de 34 dp útiles; hueco + 2×3 dp (`CLEARANCE`) reservados en el centro; `IslandHolePillContent` en `IslandHolePill.kt`; fondo del shell compacto **negro puro `#000000` sin sheen ni borde** (ronda 15) |
| Tarjeta full-bleed (P6.2) | sin corona ni franja negra: la tarjeta ocupa todo el shell desde arriba (fondo a sangre) y sólo su contenido se desplaza con `LocalCardTopInset`; `cardHoleTopInset(h) = 17 + h/2 + 6 − 13` (base 13 dp) → **21 dp** con hueco 22 y 24 dp con 28; alto del shell = `expandedHeight(item) + inset`; el stack de mini-tarjetas arranca tras `expandedHeight + inset` |
| Alerta | `alertWidthWithHole(title, holeW) = holeW + 2 × (3 + max(29, titleW + 22) + 2)` con `titleW = len×6,9 + 10` (para títulos de porcentaje como «100%» o «15%»: `max(len×10,5 + 10, 52)`): alas simétricas, icono en la izquierda del hueco y título a la derecha (`IslandHoleAlertPillContent`). El aviso de batería baja usa «15%» con batería baja + tic de alerta (`TickGlyph.Alert` por defecto en `TickSlot.LowBattery`, exclamación `PriorityHigh` opcional) personalizable en la app. Los avisos de estado del sistema apagados/desconectados muestran una X (`TickGlyph.Cross`) en el tic derecho con el acento gris del estado, personalizable como el resto |
| Sin hueco | `cameraHoleEnabled = false` → renderer original exacto (`IslandPillContent`/`IslandAlertPillContent`/`IslandCardContent`), goldens base intactos |

Contenido de las alas (izquierda | derecha): **Música** portada 24 | ecualizador 3 barras (sin tiempo) ·
**Carga** burbuja rayo | `%` · **Linterna** bombilla | `%`/Off · **Notificación** avatar | `1 msg` /
`N msgs` · **Grabación** punto rojo pulsante | tiempo · **Timer** icono | tiempo · **Volumen** icono |
`%`/Muted · **Quick controls** Wi‑Fi + Bluetooth (19 dp) | `N on`/Off · **Transfer** icono | `%`/Paused/
Done · **Barcode** QR | shortCode · **Notes** checklist | `2/4` · **Navegación** flecha | distancia ·
**App search** lupa | Search · **Idle** hora | batería `%` sin icono (si `batteryPercent == null`, sol +
temperatura).

Integraciones:
- **Overlay** (`IslandOverlaySession`): con hueco activo `topMarginFor` mantiene la cápsula centrada en
  el cutout (ignora el offset vertical del usuario), `computeTouchableRect()` usa los anchos con hueco y
  la ventana Tight mide `max(140, holeW + 114) dp`; `applyWindowMode(force = true)` la reconstruye solo
  al cambiar ajustes. `handleBattery` actualiza `IdleItem.batteryPercent` con el nivel real.
- **Demo**: `IdleItem(batteryPercent = 76)`; sin lente simulada (eliminada en ronda 15): el hueco queda
  libre entre las dos alas.
- **Sheet**: preview vivo (cápsula negra plana 112 dp + `9:41` | `76%`, sin lente), switch, sliders
  Hole width/Hole height, línea `Capsule X dp wide · card content inset Y dp` y Reset.
- **Tests**: `CameraHoleGeometryTest` (5) + `IslandSettingsTest` (+1) + goldens de hueco (6 pills + 2
  full-bleed); `connectedDebugAndroidTest` verde en emulador API 34 y Nothing A065 API 36.

## 18. Anillo verde de carga (P6.1, sentido final de P6.2)

Contorno luminoso que aparece **sólo mientras hay contenido en carga** (`ChargingItem` con
`isCharging = true` como activo en `Compact`/`Expanded`, `previous` en `Alert` o `nextActive ?: active`
en `Dismissing` mientras el destino no sea `Hidden`). En cualquier otro estado `chargingRingProgress`
es `null` y no se compone el canvas (cero animación en Música, Idle, overlays en reposo, etc.).

| Pieza | Regla / valor |
|---|---|
| Trazado | rectángulo redondeado con inset 1,6 dp y radio `radioShell(travel) − inset` (17 dp pill ↔ 36 dp tarjeta); `Path` horario desde el centro inferior (el **centro superior** queda a `P/2`) |
| Progreso | **empieza en el centro superior y barre hacia la derecha** (sentido horario): arriba-derecha → derecha → abajo → izquierda → arriba-izquierda; `len = P × percent/100` (animado con `animateFloatAsState` 650 ms). Un único arco `[P/2, P/2 + len]` (con wrap) mediante `PathMeasure.getSegment` + `addArc`. A **100 %** el arco se cierra en el centro superior desde la izquierda: **anillo completo** |
| Capas | glow 9,5 dp α0,10 · glow 5,5 dp α0,24 · núcleo verde **2,2 dp `#66F2A2`**; todo `StrokeCap.Round` |
| Brillo viajante | segmento `#EBFFF4` de 2,35 dp (ventana de 16 dp) que recorre el arco desde el inicio (arriba-centro) hacia la cabeza del progreso en bucle de 1.700 ms lineal; alfa proporcional a la longitud del arco |
| Coste | la fase infinita (`rememberInfiniteTransition`), el progreso animado y `radiusTravel` se leen dentro del `Canvas` → sólo invalidación de dibujo, **0 recomposiciones por frame**; el `ChargingRing` va dentro del shell (`Modifier.matchParentSize()`), por encima del contenido, y rodea el shell completo (pill, alerta o tarjeta full-bleed + pila) |
| Goldens | `hole_pill_charging_ring_76.png` y `hole_pill_charging_ring_100.png` con `phaseOverride` y progreso estático |

## 19. Interacción de la píldora y overlay sobre la barra de estado (P6.2)

- **Overlay por encima de la barra de estado.** `TYPE_APPLICATION_OVERLAY` (motor *System*) es dibujado
  por Android **debajo** de la barra de estado; sólo `TYPE_ACCESSIBILITY_OVERLAY` (2032) queda por
  encima (verificado en Nothing A065 con Android 16). Por eso, con el motor **Auto**, el botón
  “Launch floating island over apps” usa accesibilidad y, si el servicio no está habilitado, abre
  `Settings.ACTION_ACCESSIBILITY_SETTINGS` (`awaitingAccessibilityEnable`): al volver, si
  `OverlayState.isAccessibilityEnabled(context)` es true, `OverlayState.start(context)` activa
  `accessibilityOverlayEnabled`. El motor **System** queda como opción explícita en ajustes con el aviso
  de que va debajo de la barra de estado. `OverlayState.start/stop` no cambian.
- **Deslizar la píldora.** `awaitPillGesture` añade `onDrag(total)`; en compacto `pillDragTarget` sigue
  al dedo (`total.x × 0.55`, tope ±18 dp) y `animateFloatAsState` (spring 1200 / ζ 0.82) mueve la
  cápsula con `translationX` leído en `graphicsLayer` (sin recomposiciones). Al soltar: si
  `abs(total.x) > COMPACT_SWIPE_DP (30 dp)` → `IslandIntent.Cycle(Next si < 0, Previous si > 0)`
  (reduce `Compact(all[1], all.drop(2) + all[0])` / `Compact(all.last(), all.dropLast(1))`); siempre
  vuelve a `0`.
- **Todas las píldoras activas hacia abajo.** `STACK_MAX_VISIBLE` se eliminó:
  `stackExtraHeight(n) = STACK_TOP_GAP 6 + n×46 + (n−1)×6 + STACK_BOTTOM_PAD 6` y `IslandStage` pinta
  toda la cola como mini-tarjetas bajo la tarjeta activa, cada una tocable con `PromoteQueued(index)`.
  `stackDemo` encola timer + music + notification (3 mini-tarjetas comprobadas en teléfono).

## 20. Inline reply real con RemoteInput (N1)

| Pieza | Regla / valor |
|---|---|
| Plan de acciones (`events/ReplyKit.kt`) | `planActions(candidates, maxVisible = 2)`: la 1.ª acción con `RemoteInput` pasa a botón primario `reply:<i>` (label del action o «Reply»); después las acciones directas `action:<i>` con intent y label no vacío; sin acciones útiles → `__dismiss`; solo-reply → `reply:<i>` + `__dismiss`. `ReplySpec(resultKey, hint = label, choices, allowFreeFormInput)`; `sanitizeReply` = trim + máx. 2000 chars; `buildResults` = `{resultKey: texto}` o null si queda vacío. |
| Extracción (`AppGraph.mapNotification`) | Por cada `Notification.Action`: `remoteInputs.firstOrNull { resultKey != null }` → `ReplySpec`; se guardan `repliesByKey`/`pendingReplies` (`RemoteInput` + `PendingIntent` + spec) y se actualizan en posted/removed/reconnect/resync. El filtro de paquete propio deja pasar solo la notificación de prueba con tag `floating_island_reply_test`. |
| Envío (`AppGraph.sendReply`) | `Bundle` con `resultKey → texto`; `RemoteInput.addResultsToIntent(arrayOf(remoteInput), resultIntent, bundle)`; `resultIntent` se entrega con `actionIntent.send(context, 0, resultIntent)`; se emite `IslandEvent.ReplyFinished(pkg, ok)`. |
| Tarjeta | `NotificationCard` pinta hasta 2 acciones: `isReply` → `onNotificationReplyAction(id)` (botón primario mint); directas/`Dismiss` → `onNotificationAction(id)`. La notificación demo sin acciones conserva el flujo simulado (goldens intactos). |
| Superficie (`ui/reply/ReplyActivity`) | Translúcida (`Theme.FloatingIsland.Reply`), `taskAffinity=""` + `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_MULTIPLE_TASK` → **tarea propia**: al cerrar se vuelve a la pantalla anterior en lugar de resumir MainActivity. Scrim 62 %, hoja inferior con avatar, «Reply to &lt;sender&gt;», app, mensaje, chips `choices`, `OutlinedTextField` con autofoco + IME (`imePadding`), Send deshabilitado si está vacío o es solo-choices, Cancel/Back. |
| Overlay | Mientras vive `ReplyActivity`: `OverlayState.setReplySurfaceVisible(true)`; `isEffectivelyHidden()` incluye `OverlayState.replySurface` (se oculta la ventana) y la sesión lo colecciona para volver a mostrarla. Al enviar, `ReplyFinished` → pulso **«Reply sent»** (Check `#A9E8C6`, 1800 ms) o «Reply failed» (Info `#FF8E86`). |
| Prueba / Live | `ReplyTest.post` (canal `island_reply_test`, tag `floating_island_reply_test`, id 2001, RemoteInput `reply_text`, PendingIntent broadcast `FLAG_MUTABLE`) + `ReplyTestReceiver` (`getResultsFromIntent`, log `IslandReply`, `LiveStatus.lastReply`, cancela la notificación). Live: fila «Inline reply test» Post/Again (permiso `POST_NOTIFICATIONS` con `RequestPermission` en API 33+). |
| Tests | `ReplyKitTest` (7 tests) → 85 unitarios (57 + 28); 24 goldens sin cambios. |

## 21. Volumen real del sistema con AudioManager (N12)

| Pieza | Regla / valor |
|---|---|
| Mapeo (`events/VolumeKit.kt`) | `levelFromIndex(index, max) = index / max` (0 si `max ≤ 0`); `indexFromLevel(level, max) = round(level × max)` con clamp 0..max; `isMuted(index, systemMute) = systemMute || index <= 0`; `toggleMute(current, lastAudible, max)`: audible → `(0, current)`; 0 → restaurar `lastAudible` (fallback `max/2`); `percentLabel` |
| Anti-eco (`VolumeEchoGuard`, ventana 250 ms) | `noteProgrammaticSet(index, now)` al escribir nosotros; `shouldApplyExternal(index, now)` devuelve `false` para el eco con el mismo índice dentro de la ventana, `true` para otro índice (tecla física inmediata) o tras expirar; `reset()` |
| Lectura (`events/VolumeSource.kt`) | `AudioManager.STREAM_MUSIC`: índice, máximo, `isStreamMute`, etiqueta de salida (`getDevices(GET_DEVICES_OUTPUTS)`: Phone speaker / Wired headphones / USB audio / Bluetooth). Escucha `android.media.VOLUME_CHANGED_ACTION` y `STREAM_MUTE_CHANGED_ACTION` (constantes ocultas del SDK → literales) con `ContextCompat.registerReceiver(RECEIVER_EXPORTED)` + `ContentObserver` sobre `Settings.System` (`volume_music*`). Solo el stream de medios pasa el filtro; `refreshFromSystem(external)` deduplica por ítem, aplica el guard y emite `onExternalChange` solo para cambios ajenos |
| Escritura | `setLevel(level)`: índice destino; si estaba muted y el destino > 0 → `ADJUST_UNMUTE`; `setStreamVolume(STREAM_MUSIC, índice, 0)`; guard + relee el estado real. `toggleMute()`: `VolumeKit.toggleMute` → `setStreamVolume` → guard + relee |
| `AppGraph` | `volume: StateFlow<VolumeItem>`, `setVolumeLevel`, `toggleVolumeMute`, `IslandEvent.VolumeChanged(item)` en cambios externos, refresco silencioso en `resync()`. Manifest: `MODIFY_AUDIO_SETTINGS` |
| Overlay (`IslandOverlaySession`) | `VolumeChanged` → `IslandIntent.Show(item)` + `scheduleVolumeHide(4.200 ms)` (el panel de volumen de Android tarda ~3 s en cerrarse y se dibuja por encima del overlay: el hold lo sobrepasa). Tarjeta expandida → se cancela el auto-ocultado (permanece abierta); al colapsar a píldora se reprograma; `scheduleVolumeHide` solo borra si el estado es `Compact(VolumeItem)`. Callbacks `onVolumeChange`/`onVolumeMuteToggle` → `graph.setVolumeLevel`/`toggleVolumeMute` + `Update(graph.volume.value)` |
| Demo / Live | Demo: `graph.volume` → `DemoState.syncVolume(item)` (actualiza `volume` y envía `Update`); callbacks del chip Volume → `graph.setVolumeLevel` / `toggleVolumeMute`. Live: fila «Media volume» con `%`/`Muted` + etiqueta de salida |
| Tests | `VolumeKitTest` (5 tests) → 90 unitarios (57 + 33); 24 goldens sin cambios. |

## 22. Ajuste visual de píldoras compactas (ronda 15)

| Pieza | Regla / valor |
|---|---|
| Geometría (`IslandDimens`) | `CAMERA_HOLE_EDGE_PAD = 8`, `CAMERA_HOLE_WING_WIDTH = 34`, `CAMERA_HOLE_CLEARANCE = 3`; `CAMERA_HOLE_EXTRA_WIDTH = 2 × (8 + 34 + 3) = 90`; `compactWidthWithHole(item, hole) = clamp(hole) + 90` (sin `max` con el ancho base → 112 dp con 22 para todos los ítems). Alerta: `wing = max(34, len×6,9 + 14)` |
| Fondo | `IslandColors.CapsulePill = #000000`; shell `drawBehind`: `lerp(CapsulePill, Capsule #050609, effectiveTravel())`; `drawWithContent`: sheen vertical blanco 0.085 y borde blanco 0.11 multiplicados por `effectiveRadiusTravel()` → invisibles en `Compact` y en alerta, presentes al expandir |
| Idle | `HoleRightWing` batería: `WingValue("$battery%", 12 sp, SemiBold, ámbar si ≤ 20)`; sin `BatteryFull` y sin «Full»; variante sin batería conserva sol + temperatura |
| Música | `HoleLeftWing` = `ArtworkThumb` 24 dp; `HoleRightWing` = `EqualizerBars` (3 barras, blanco/menta, 12 dp alto, activo = `isPlaying`); fuera `formatMinSec`. `MusicPill` sin hueco: portada + `Spacer(weight 1f)` + `EqualizerBars` 4 barras |
| Lente simulada | eliminado `CameraHoleLens` de `IslandHolePill.kt`, `DemoScreen`, `IslandSettingsSheet` y `GoldenScreenshotTest`; el hueco queda vacío sobre el fondo plano |
| Tests / goldens | `CameraHoleGeometryTest` actualizado (EXTRA 90, alas 34, 112 dp uniforme); 24 goldens re-grabados (hole pills 112 dp, fondo `Color.Black`, sin lente; `pill_music_paused` con eq a la derecha) → 90 unitarios + 24 goldens OK |
| Verificación | Emulador API 34: `60_pill_music_compact.png`, `61_pill_idle_overlay.png` («1:09 \| 100%»), `62_settings_hole_preview.png` |

## 23. Tarjeta del tiempo real y menú de opciones (ronda 16)

| Pieza | Regla / valor |
|---|---|
| `IdleItem` | Nuevos campos con default: `greeting = "Good evening"`, `feelsLikeC = 22`, `highC = 25`, `lowC = 15`, `humidityPercent = 54`, `windKmh = 8`, `uvIndex = 3`, `uvLabel = "Moderate"`, `weatherSource: String? = null` |
| `WeatherKit.isWeatherSource` | Acepta tag `floating_island_weather_test`; paquetes conocidos (Google/Pixel Weather, Google app, Nothing, Samsung, Xiaomi, OnePlus/OPPO, Huawei/Honor, vivo, Motorola, LG, Weather Channel, AccuWeather, `com.android.shell` de pruebas) o paquete/etiqueta con `weather/tiempo/meteo/météo/wetter/clima/forecast/pronóstico` |
| `WeatherKit.parse` | Requiere fuente de tiempo + temperatura (`(-?\d{1,3})°([CF]?)`; ignora la previa a etiquetas H/L/feels/UV; °F→°C; clamp −90..60); condición → `WeatherTone` (Storm > Snow > Rain > Fog > PartlyCloudy > Cloudy > Sunny) y etiqueta inglesa canónica; `highC`/`lowC` (`High/Low/H:/L:/Máx/Mín` o rango `N°/M°`), `feelsLikeC`, humedad `%`, viento (`wind/viento N km/h|mph|m/s`, también invertido; mph×1.60934, m/s×3.6), UV (`uv/índice uv N`) + `uvLabel`; ubicación por `in/en <lugar>`, título plausible o segmento sin dígitos/condición; `applyToIdle` conserva ubicación previa si llega vacía y usa `feelsLike = temp` si falta |
| `WeatherSource` / `AppGraph` | `feedWeather` en cada `onNotificationPosted` y sobre todas las activas al conectar el listener (incluye ongoing/resumen que el grouper descarta); deduplica por firma; `weather: StateFlow`, `IslandEvent.WeatherChanged`, `LiveStatus.weather*`; `openWeatherApp()` prueba el paquete fuente, luego conocidos y luego actividades launcher con paquete/etiqueta de tiempo (`<queries>` en manifest); log `IslandWeather` |
| Overlay / Demo | `WeatherChanged` → `WeatherKit.applyToIdle` + `IslandIntent.Update(idle)`; `updateIdleClock` fija `greeting` según la hora real. Demo escucha `graph.weather` (`DemoState.syncWeather`). Chip de tiempo → `IslandCallbacks.onOpenWeather` (abre app del tiempo; si no hay → pulso «No weather app found»). Live: fila **Weather** (lectura real + Open) y **Weather test** (`WeatherTest`, 3 presets) |
| `IdleCard` | Paletas/glifos por `WeatherTone`: Sunny (halo + sol), PartlyCloudy/Cloudy/Rain/Storm/Snow/Fog (glow, nubes, lluvia, copos, bandas de niebla); chip clicable con icono + «temp condición» + `OpenInNew`; píldoras con fondo `#0B1020` α0.28 y borde blanco 0.10; fila principal reloj + rango H/L a la derecha (o estilo Weather: temp grande + condición + «Feels like»), subtítulo saludo · ubicación (Weather: ubicación · via app); 3 estadísticas UV/Wind/Humidity reales (`—` si faltan); sin animaciones |
| Primer menú (`DemoControls`) | `FlowRow` de 14 `ToggleChip` (30 dp, icono 12, texto 11 sp; 4 filas en 360 dp) con estado desde `IslandState.presentOptionKeys()` (activo + cola; `Hidden`/`Dismissing→Hidden` vacío); `DemoState.toggleOption`: `Show`/`Remove` por opción, Idle elimina las demás y enfoca Idle (o `Hide` si ya activo); se conservan Expand/Pulse/Hide + Launch. `LiveControls` en `heightIn(max = 260.dp)` + `verticalScroll` |
| Tests | `WeatherKitTest` (9) → core **57** + app **42** = **99 unitarios**; 24 goldens regenerados/OK (`card_idle_weather` con nueva tarjeta) |
| Verificación | Emulador API 34: toggles multiactivos (`63`, `64`); notificación externa `com.android.shell` 18° Clear / 24° Partly cloudy Madrid → logcat `IslandWeather` y tarjetas Demo/overlay (`65`, `66`); chip abre `com.google.android.googlequicksearchbox/.SearchActivity`; Live Weather/Weather test con presets (`67`); release 1 465 603 B |

## 24. Píldora de carga persistente mientras el móvil está enchufado (ronda 17)

| Pieza | Regla / valor |
|---|---|
| Persistencia (`IslandOverlaySession`) | Al enchufar: `Show(charging)` + pulso «Charging · X%»; al acabar la alerta el reducer vuelve a `previous = ChargingItem` y **no se borra**: `chargingStageUntil`/`clearChargingIfDue` eliminados. El anillo usa `percent / 100` y crece con cada actualización de batería hasta cerrar al 100 %. Al desenchufar: `Remove(charging)` + pulso «Unplugged» → Idle |
| Convivencia | `showLive(item)` (media, notificación, torch, volumen) si hay Carga activa en `Compact`/`Expanded` envía `Focus(item)` para no encolar el evento detrás de Carga (rank 20); en `Alert`/`Dismissing` quita el snapshot de carga y envía `Show(item)`. El colector de estado, si `charging.isCharging && state is Compact && active is IdleItem && queue.isEmpty()`, restaura `Show(charging)` (vuelve la píldora de Carga tras descartar el evento o el HUD; nunca tras un `Hide` manual) |
| Texto | Porcentaje del ala derecha de Carga: `12 sp Bold` (antes 14 sp recortaba «100%» a «10…»); golden `hole_pill_charging_ring_100` muestra «100%» completo |
| Verificación | Emulador API 34: `usb 0` → Idle; `usb 1` → alerta y a los 4,3 s Carga persistente con anillo «100%» (`68_charging_persistent.png`); notificación encima y vuelta a Carga al desaparecer. Teléfono Nothing A065 `215e4698` enchufado al 56 %: píldora Carga persistente «⚡ 56%» con arco parcial sobre pantalla de bloqueo |

## 25. Acciones reales, deslizamiento, anti-parpadeo y página principal (ronda 18)

| Pieza | Regla / valor |
|---|---|
| Música real (`MediaSessionSource`) | `@Volatile activeController` del `MediaController` activo; `togglePlayPause` (pause/play según `PlaybackState`), `skipNext`, `skipPrevious`, `seekTo(posMs)`, `toggleShuffle`, `cycleRepeat` (0→1→2; el framework no expone setters de shuffle/repeat: estado local en `MediaSnapshot`/`MusicItem` con tinte activo y `RepeatOne`), `refreshSoon()` relanza un tick. `AppGraph`: `mediaTogglePlayPause/mediaSkipNext/mediaSkipPrevious/mediaSeekTo/mediaToggleShuffle/mediaCycleRepeat`; `MediaChangeDetector` compara `isShuffled`/`repeatMode`. `MusicCard`: 5 botones + slider `onSeek` con callbacks reales. `MediaTest` (MediaSession propia con 3 pistas, logs `IslandMedia`) y fila Live **Media test** |
| Linterna real | `TorchSource.setTorch(on, brightness)` → `turnOnTorchWithStrengthLevel` (API 33+ con `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL`) o `setTorchMode`; devuelve brillo real en `TorchCallback`. `TorchKit.strengthLevel(brightness,max)` / `brightnessFor(level,max)`; `AppGraph.toggleTorch/setTorchBrightness` + `LiveStatus.torchBrightness` + `TorchChanged(on,brightness)`; overlay `onPowerToggle`/`onBrightness` |
| Resto de botones | `QuickActions.handle` (Internet panel, Bluetooth, DND, torch real) compartido Demo/overlay; `QuickActions.launchShortcut` (browser, maps, music, gallery, notes) con `<queries>`; overlay cablea recording/timer/transfer/notes/notificaciones/volumen/tiempo/dismiss; Demo conserva skip ±30/15 s, shuffle/repeat y aperturas reales |
| Deslizamiento | `COMPACT_SWIPE_DP = 30 dp`; `Cycle(Next/Previous)` rota activo+cola; verificado en Demo (Charging→Torch) y overlay real (`GateApp · Shell` ↔ `Cat · 1 msg`) |
| Anti-parpadeo (`applyWindowMode`) | Al cambiar Tight↔Fullscreen (fallback sin touchable region), la vista se pone `INVISIBLE` antes de `updateViewLayout` y se vuelve `VISIBLE` en `view.post` tras el relayout: evita que el buffer Tight antiguo se dibuje un frame en el origen (0,0) sobre la zona izquierda de la barra de estado. Vídeo de 10 ciclos (318 frames) sin frames de píldora desplazada a la izquierda |
| Página principal (`HomeScreen` + `AppRoot`) | Entrada normal Material: cabecera, tarjeta de estado del overlay (botón activar/detener + accesos Accesibilidad/Notificaciones), 10 `Switch` persistidos (`pillChargingEnabled`, `alertFullChargeEnabled`, `alertLowBatteryEnabled`, `pillMediaEnabled`, `pillFlashlightEnabled`, `pillNotificationsEnabled`, `pillVolumeEnabled`, `pillWeatherEnabled`, `pillBrowserEnabled`, `pillNavigationEnabled`), tarjeta **Pruebas** → `DemoScreen(onBack)` con flecha en el dock y `BackHandler`, botón de ajustes de apariencia/cámara |
| Gating (`PillPolicy`) | `categoryOf(pkg)`: listas + sufijos browser/chrome/firefox/opera/brave/vivaldi/duckduckgo/sbrowser/emmx/ecosia → Browser; maps/waze/navigator/tomtom/sygic/navitel/gearhead → Navigation; `notificationAllowed(pkg, settings)` según `pillBrowserEnabled`/`pillNavigationEnabled`; `isItemEnabled(item, settings)` por tipo. Overlay `pruneDisabled` retira ítems al apagar switches, `applySettings` re-emite con `graph.resync()`, `handleRealEvent` filtra fuentes |
| Avisos batería (`BatteryAlertTracker`) | `onBattery(percent, plugged, fullEnabled, lowEnabled) → Full/Low/null`: Full una vez al 100 % (re-armado si <100 o desenchufa); Low una vez al cruzar ≤15 % sin enchufar (también al desenchufar estando ≤15, re-armado >20 % o enchufar). Overlay pulsa «Fully charged» (Check, 2,8 s) y «Low battery · X%» (2,6 s); si al enchufar ya está al 100 % el pulso Full sustituye al de «Charging» |
| Tests / builds | `PillPolicyTest` (4), `BatteryAlertKitTest` (5), `TorchKitTest` (2), `MediaChangeDetectorTest` (+1), `IslandSettingsTest` defaults → **111 unitarios** (57 + 54); 24 goldens OK; debug 21 256 114 B; release 1 482 139 B; capturas `69_home_main.png` … `77_low_battery_alert.png` |

## 26. WhatsApp: mensajes y llamadas VoIP (ronda 28)

| Pieza | Regla / valor |
|---|---|
| Paquetes e identidad (`WhatsAppKit`) | Reconoce `com.whatsapp` (WhatsApp) y `com.whatsapp.w4b` (WhatsApp Business). Las notificaciones de prueba etiquetadas `floating_island_whatsapp_message_test` / `..._call_test` se tratan como `com.whatsapp` para recorrer el mismo camino. Acento verde `#25D366`, etiquetas "WhatsApp"/"WhatsApp Business". |
| Clasificador de acciones | `Answer` (`answer/accept/contestar/responder/atender`), `Decline` (`decline/reject/rechaz/declinar`), `HangUp` (`hang up/hangup/end call/end/colgar/finalizar`), `Mute` (`mute/silenc`), `Unmute` (`unmute/quitar silencio/activar micro`, evaluado antes que Mute). `mutedHint`: ofrece Unmute -> `true`, sólo Mute -> `false`. |
| Detección de llamada (`parseCall`) | `isCallNotification`: fuente WhatsApp; señales explícitas = estilo `CallStyle`, categoría `call`, `android.callType`; si hay RemoteInput Reply y no hay señal explícita ni Answer no es llamada. Acepta también acciones Answer o (ongoing + fin + palabra call/llamada) o fullScreenIntent + palabra call. `ringing`: Answer o `callType` entrante; `callType` en curso / ongoing con fin -> activa; `isVideo` por `android.callIsVideo` o texto; llamante = `callPerson` > "from/de X" / "X is calling" > título no genérico. |
| Mensajes (`AppGraph.mapNotification`) | Lee `Notification.EXTRA_CONVERSATION_TITLE` y `Notification.EXTRA_MESSAGES` (`text`, `sender_person`/`sender`) directamente de extras (sin API oculta). `messageSender` prefiere título de conversación, luego título, luego último remitente; ignora genéricos ("WhatsApp", "WhatsApp call".). `messageText` prefiere último mensaje, bigText, texto corto y líneas. Resultado: `GroupedNotification(packageName=com.whatsapp, appLabel, title, text, accent, actions)`; `ReplyKit` conserva Reply RemoteInput (botón primario -> `ReplyActivity`) y acciones directas. |
| Llamadas (`AppGraph`) | `handleWhatsAppCall` corre antes de los filtros genéricos (incluye ongoing/foreground/CallStyle). Estado `WhatsAppCallState(notificationKey, callerName, isVideo, ringing, activeSince, muted, canMute, intents)` con clave `call:whatsapp`; transición timbre->activa conserva `activeSince`; ticker 1 s publica duración; al desaparecer la notificación del mismo key o desconectar el listener se limpia. `CallSnapshot(origin=WhatsApp, isVideo, key="call:whatsapp", canMute)`; `CallChanged(snapshot|null, key)`. `LiveStatus` prefiere llamada GSM si coexisten. |
| Acciones reales | Overlay callbacks pasan la key del CallItem activo. `answerCall(key)`: GSM -> `TelecomManager.acceptRingingCall`, WhatsApp -> PendingIntent Answer + estado optimista activo. `endCall(key)`: WhatsApp -> HangUp o Decline PendingIntent + limpieza inmediata. `toggleCallMute(key)`: WhatsApp -> Mute/Unmute PendingIntent + alterna estado local. |
| UI | `CallItem(origin, isVideo, canMute)` y `CallOrigin`. `CallCard`: tarjeta verde WhatsApp, glifo Videocam si vídeo, subtítulo "Incoming/Ongoing WhatsApp [video] call" + número si hay, Mute sólo si `canMute`; botones Answer/Decline para timbre y Mute/Hang up para activa. `CallPill`: burbuja verde WhatsApp + glifo de vídeo, texto "WhatsApp" al sonar (10 sp, padding 7, spacer 4) o tiempo; con hueco icono en ala izquierda y "WA" en la derecha. `IslandStack`: resumen por origen/estado. |
| Switches y gating | `whatsappMessagesEnabled` y `whatsappCallsEnabled` (defaults ON, DataStore). `PillPolicy.notificationAllowed` niega paquetes WhatsApp si el switch de mensajes está off; `isItemEnabled` niega llamadas WhatsApp si `whatsappCallsEnabled` o `pillCallsEnabled` off. El overlay poda y re-sincroniza al cambiar; `featureFlagsChanged` incluye ambos. Home añade filas "Mensajes de WhatsApp" y "Llamadas de WhatsApp". |
| Helper de prueba | `WhatsAppTest.postMessage`: notificación MessagingStyle (tag test, id 2011) con RemoteInput Reply y acción directa Mark as read; `WhatsAppTestReceiver` captura el resultado, actualiza `LiveStatus.lastWhatsAppReply` y cancela. `postCall(video)`: CallStyle entrante (id 2012) con Answer/Decline + fullScreenIntent; Answer publica ongoing con Hang up/Mute; Mute alterna Mute↔Unmute; Decline/Hang up cancela. Si CallStyle es rechazado se publica el fallback categoría call con las mismas acciones. Live: filas "WhatsApp message test" (Post/Again) y "WhatsApp call test" (Voice/Video). |
| Tests y verificación | `WhatsAppKitTest` (10), `WhatsAppCallItemTest` (1), `PillPolicyTest` (+1): 63 core + 71 app = **134 unitarios**; 55 goldens OK. Emulador API 34: mensaje + reply inline (`"On the way"` en log `IslandWhatsApp`, Live "Reply received"), llamada de voz entrante->Answer->Mute/Unmute->Hang up, llamada de vídeo entrante->Decline; capturas `110`-`121`. Debug 21 256 114 B; release R8 1 547 891 B. |

## 27. Onboarding guiado de permisos (N6, ronda 76)

| Pieza | Regla / valor |
|---|---|
| Modelo puro (`onboarding/PermissionChecklist.kt`) | `PermissionStep`: Overlay -> NotificationAccess -> Notifications. `PermissionStatus(overlayGranted, notificationAccessGranted, notificationsGranted, notificationsRequired)`. `evaluate` devuelve items (done/required), `doneCount`, `requiredCount`, `nextStep` (primer requerido pendiente) y `completed`; con `notificationsRequired=false` (Android < 13) el paso de notificaciones queda done/opcional y no bloquea. `OnboardingPolicy.looksLikeExistingInstall(first, last, threshold=5000ms)`. |
| Persistencia (`OnboardingStore`) | SharedPreferences `luma_onboarding` con booleano `completed`; no vive en DataStore, así Restablecer valores no reabre el onboarding. Si la clave no existe y los timestamps indican actualización (instalación existente), se marca completado; una instalación limpia lo muestra. |
| Acceso Android (`PermissionAccess`) | `hasAccessibilityOverlay` = `OverlayState.isAccessibilityEnabled`; `hasNotificationAccess` = paquete en `NotificationManagerCompat.getEnabledListenerPackages`; `notificationsRequired()` = API 33+ y `hasNotificationPermission` = `POST_NOTIFICATIONS` concedido (o API < 33). Abre `ACTION_ACCESSIBILITY_SETTINGS`, `ACTION_NOTIFICATION_LISTENER_SETTINGS` y `ACTION_APP_NOTIFICATION_SETTINGS` con `EXTRA_APP_PACKAGE`. |
| Controlador (`rememberPermissionChecklist`) | Estado real + `request(step)` + `refresh()`; `DisposableEffect` ON_RESUME (y `LaunchedEffect` inicial) refresca al volver de Ajustes y tras el diálogo de permiso; escucha `OverlayState.accessibilityRunning/accessibilityOverlayEnabled`. Para POST_NOTIFICATIONS lanza `RequestPermission`; si ya hubo una petición y no hay rationale (denegado permanente), abre los ajustes de notificaciones de Luma. |
| Onboarding (`ui/onboarding/OnboardingDialog.kt`) | `Dialog(usePlatformDefaultWidth=false)` + `Surface` redondeado 30 dp, alto máximo 640 dp con scroll. Paso 1 bienvenida (LumaMark, explicación, iconos de los 3 pasos, Comenzar/Omitir). Paso 2 checklist con pill de progreso `{0} de {1} listos`, filas de 36 dp icono + título + subtítulo + botón compacto (34 dp) o pill Listo con check; al completar: mensaje "Todo listo..." + botón "Activar isla flotante sobre apps" y "Más tarde". `onDismissRequest` = omitir (persiste completado). |
| Inicio y Live | Inicio: TextButton "Revisar permisos · x de y" abre OnboardingDialog (mismo estado); `finishOnboarding(true)` arranca/asegura el overlay real y marca completado. Live: cabecera "Permisos de Luma" + `x de y listos`, tres `LiveSourceRow` con icono/título/subtítulo y botón DockButton (Activar/Habilitar/Permitir) o LivePill Listo/N/A; botón inferior de overlay en estilo Primary cuando el checklist está completo. |
| i18n | 22 claves nuevas (ES/EN/FR/PT) en `assets/i18n/*.json`: bienvenida, permisos, subtítulos de estado pendiente/listo/opcional, acciones y textos de progreso. |
| Verificación | Emulador API 34: flujo completo instalación limpia con permisos revocados 0/3 -> 1/3 -> 2/3 -> 3/3 -> Launch overlay -> píldora sobre la barra de estado; segunda instalación limpia con Skip y Live 0/3 con botones directos; force-stop + relanzar conserva completado. 5 tests nuevos -> **247 unitarios**; **102 goldens**; debug 19 431 760 B; release firmada 1 878 715 B; capturas `211`-`221`. |

## 28. Reglas de notificación: DND, cooldown por app, TTL y limpieza al volver (N2/N8, ronda 77)

| Pieza | Regla / valor |
|---|---|
| Política pura (`events/NotificationRules.kt`) | `NotificationRulePolicy.isDndFilter(filter)`: PRIORITY(2)/NONE(3)/ALARMS(4) = DND; ALL(1)/UNKNOWN(0) no. `suppressedByDnd(settings, dndActive) = respectDndEnabled && dndActive`. `notificationAllowed(pkg, settings, dndActive) = PillPolicy.notificationAllowed && !suppressedByDnd`. `COOLDOWN_OPTIONS_SECONDS = [0,15,30,60]`; `TTL_OPTIONS_MS = [3000,5000,6500,10000]`; clamp TTL 2-15 s, cooldown 0-300 s. |
| Cooldown (`NotificationCooldown`) | `tryAnnounce(pkg, now, windowMs)`: ventana <= 0 siempre permite; primera vez o `now - last >= window` permite y registra; dentro de la ventana devuelve false sin actualizar `last`; reloj hacia atrás no bloquea; `clear()` limpia. |
| Ajustes | `respectDndEnabled` (ON), `notificationCooldownSeconds` (0 = off), `notificationTtlMs` (6 500 ms). DataStore `respect_dnd_enabled`, `notification_cooldown_seconds`, `notification_ttl_ms`. Home grupo "Reglas de notificación": switch + carruseles. |
| DND (`AppGraph` + overlay) | Filtro inicial `NotificationManager.currentInterruptionFilter`, al conectar listener `NotificationListenerService.currentInterruptionFilter`, y cambios por `onInterruptionFilterChanged`. `LiveStatus.dndActive`, `IslandEvent.DndChanged(active)`; log `IslandNotify: DND -> …`. El overlay rechaza `NotificationGroupChanged` con `notificationAllowed` (log `DND suppress`), al activarse DND ejecuta `removeAllNotificationItems("dnd")` (log `clear notifications (dnd): N`) y deja intactos llamadas/carga/otros principales. Live fila No molestar (On/Off + texto). |
| Cooldown y TTL en overlay | Para `isNewPost`, `tryAnnounce(pkg, elapsedRealtime, notificationCooldownMs)`: si false -> log `cooldown suppress <pkg> (window=<ms>ms)`; si la clave está en escena envía `Update` con el mismo nonce (payload/contador al día), si no, ignora; no reinicia TTL. `scheduleNotificationHide` arranca con `graph.settings.value.normalizedNotificationTtlMs`. `PresencePolicy.autoReleaseMs(item, notificationStayMs)` acepta el TTL puro. |
| Limpieza al volver (N8) | `OverlayState.appVisible.collect`: `returnedToForeground = visible && !appInForeground` (no en el arranque en primer plano ni al postear desde Live). Al volver: `removeAllNotificationItems("foreground")` recorre activo/cola/alert/dismissing, cancela jobs de TTL, borra nonces y envía `Remove` para claves `notification:*`; log `clear notifications (foreground): N`. |
| Verificación | Emulador API 34: TTL 3 s medido 3,015 s; cooldown 15 s suprime ~9 s y permite >15 s; DND on suprime notificación nueva, retira una visible, y carga/llamada siguen; DND off permite; Live On/Off en vivo; vuelta a Luma limpia notificación visible. 252 tests (5 nuevos); 102 goldens; debug 19 431 990 B; release 1 880 167 B; capturas `222`-`226`. |

## 29. Recuperación tras muerte del proceso (N3, ronda 78)

| Pieza | Regla / valor |
|---|---|
| Snapshot (`IslandRecovery`, core) | `IslandRecoverySnapshot(activeKey, queueKeys)` solo claves. `snapshotOf(state)`: Compact/Expanded -> active + queue; Alert -> previous + queue; Dismissing -> nextActive/active + queue (vacío si target Hidden); filtra `IdleItem`, `NoticeItem`, `VolumeItem`; deduplica; null si no queda nada. `orderKeys = activeKey + queueKeys`. |
| Frescura (`isFresh`) | Válido si `savedAt > 0`, `now >= savedAt` y `now - savedAt <= 24 h`; snapshots viejos o con reloj hacia atrás se descartan. |
| Restore (core) | `IslandIntent.Restore(activeKey, queueKeys)` -> `IslandReducer.restore`: presente = activa/previous/next + cola sin Idle y deduplicada; activa = guardada si está, si no la actual, si no la primera guardada presente; cola = resto ordenado por índice en `[activeKey]+queueKeys` (estables los nuevos al final); mantiene Expanded; Hidden o solo-Idle no-op. |
| Persistencia (`OverlayRecoveryStore`) | SharedPreferences `luma_recovery`: `active_key`, `queue_keys` (separador U+001F, sin duplicados ni la activa), `saved_at_ms`. `OverlayState.stop` limpia; al arrancar se descarta si caducado. |
| Sesión (`IslandOverlaySession`) | Carga el snapshot antes de los colectores; colector de estado persiste solo cuando cambia `snapshotOf(state)` (ticks de payload no escriben); `recoveryPending` bloquea la escritura inicial; tras `graph.resync()` espera `RECOVERY_SETTLE_MS=1200 ms` (y hasta 2500 ms más si el estado sigue Hidden, sondeo 150 ms), envía `Restore`, registra `recovery pending/restore/settled` y persiste el estado actual; `RECOVERY_APPLY_MS=120 ms`. |
| Verificación | Emulador API 34: reconexión de servicio (mismo PID) y muerte real (`am force-stop`, PID 12327 -> 12634): resync `Compact(charging, [notification:com.android.shell])` -> restauración `Compact(notification:com.android.shell, [charging])` -> `Expanded`; snapshot actualizado; sin duplicados. 6 tests nuevos (total 258); 102 goldens; debug 19 891 773 B; release 1 896 551 B; capturas `227` y `228`. |

## 30. Orden libre de píldoras e Idle simultáneo (N16, ronda 79)

| Pieza | Regla / valor |
|---|---|
| Orden libre (`PillOrder`, core) | `kinds: List<IslandKind>` (17 tipos); `DEFAULT_KINDS = IslandKind.entries.sortedBy { rank }` reproduce la prioridad fija original (Call › Navigation › Notice › Tailscale › Charging › Flashlight › Recording › Timer › Volume › Controls › Barcode › Music › Transfer › Notification › Notes › AppSearch › Idle). `rankOf(item)` = índice × 100 + offset de estado (música pausada +1, Carga apagada +1, Grabación pausada +1, Temporizador parado +1, Transferencia pausada/completa +1, Tailscale Off = Idle+1, Idle extra = Idle+2); los offsets quedan dentro de la banda de 100. `normalized(saved)` ignora nombres desconocidos/duplicados y añade los faltantes en orden por defecto; `moved(order, kind, ±1)` con clamp en los extremos. `IslandCoordinator.pillOrder` lo pasa a `IslandReducer.reduce(state, intent, order)` (`Show`, `FocusKeeping`, `enqueue`, `Restore`). |
| Orden libre en overlay | `IslandOverlaySession`: `coordinator.pillOrder = settings.normalizedPillOrder`; al cambiar el orden en vivo `reorderStageForPillOrder` reordena activo/cola con `Restore`; `showLive` usa `rankOf` para la preempción cuando el orden no es por defecto (en default mantiene `PresencePolicy.takesFrontOverPrincipal`); la promoción de Tailscale conectado y la cesión automática Idle→Carga comparan `rankOf` (con orden personalizado Carga solo desplaza a Idle si va por encima); `Restore` conserva el Idle principal delante si el orden lo sitúa por encima de la píldora guardada. |
| Ajustes y persistencia | `IslandSettings.pillOrder: List<String>` (DataStore `pill_order`, coma-separado, vacío = default) con `normalizedPillOrder`/`hasCustomPillOrder`; `idleExtraWidgets: Set<String>` (DataStore `idle_extra_widgets`) con `extraIdleStyles` (solo `Clock`/`Weather`, descarta `Both`/desconocidos) y `normalizedExtraIdleWidgets`. UI: Inicio › "Isla y reposo" chips Reloj/Tiempo; Inicio › "Orden libre de píldoras" (Editar orden / Restablecer orden) y `PillOrderDialog` (filas 1..17 con Mover arriba/abajo, Restablecer y Listo). 12 claves i18n ES/EN/FR/PT. |
| Idle simultáneo | `IdleWidgetStyle` vive en `island-core` (`Both`/`Clock`/`Weather`; typealias en app) e `IdleItem.widgetStyle` sobrescribe el estilo principal por widget. El overlay crea `IdleItem(key="idle:clock"|"idle:weather", widgetStyle=Clock|Weather)` con la misma hora/batería/clima que el Idle principal (`syncIdleExtras`, `pushExtraIdleUpdates`, reloj de 15 s, batería, clima y `applySettings`); solo con `idlePillEnabled`; se retiran con `Remove` al desactivar. Prioridad `Idle+2` (detrás del Idle principal, delante de la siguiente banda si el orden mueve Idle); `promoteFromQueue` nunca promociona un Idle extra por delante del Idle principal al desaparecer una píldora o descartar. `IslandRecovery.snapshotOf` ignora una escena solo formada por Idle y conserva los extras solo junto a píldoras reales. Render: `IdleCard`, `IdlePill`, `IslandHolePill` y `IslandStackCard` usan `item.widgetStyle ?: settings.idleWidget`; pila con títulos "Reloj · hh:mm", "Tiempo · T°", "En reposo · hh:mm". |
| Pruebas / verificación | 9 tests `PillOrderTest` + 1 `IslandRecoveryTest` + 2 `IslandSettingsTest` → **270 unitarios** (86 core + 184 app); **102 goldens OK**; debug 19 892 205 B; release firmada 1 897 823 B. Emulador API 34: `Compact(active=idle, queue=[idle:clock,idle:weather])` → `Compact(active=charging, queue=[idle:clock,idle:weather])`; swipe Next a `idle:clock`, `idle:weather`, `idle` principal; pila con `Charging`/`Reloj · 01:36`/`At rest · 01:36`; subir Idle al primer puesto (captura `237`) mantiene `Compact(active=idle, queue=[idle:clock,idle:weather,charging])` y tras `Restore` `Compact(active=idle, queue=[charging,idle:clock,idle:weather])` (`238`); reset + chips off → `Compact(active=charging, queue=[])`. Capturas `229`-`238`. |

## 31. Notificaciones sociales: X e Instagram (N28, ronda 80)

| Pieza | Regla / valor |
|---|---|
| Fuentes (`SocialKit.kt`) | `XKit`: `com.twitter.android`, `com.twitter.android.lite`, acento #E7E9EA, `ChatBrand.X`, tag `floating_island_x_notification_test`, reply key `floating_island_x_reply`. `InstagramKit`: `com.instagram.android`, `com.instagram.lite`, acento #E1306C, `ChatBrand.Instagram`, tag `floating_island_instagram_notification_test`, reply key `floating_island_instagram_reply`. `SocialKits.forSource` resuelve app real o tag de prueba y virtualiza el paquete para que el grupo de notificaciones use la identidad real. |
| Mapeo (`AppGraph.mapNotification`) | Comparte la rama de marca de los chats (`chatKit != null || socialKit != null`): `appLabel`/`accent` propios, extracción de `EXTRA_CONVERSATION_TITLE`/`EXTRA_MESSAGES`/`Person.icon` para DMs (MessagingStyle) o título/texto social, foto de contacto, acciones directas y `RemoteInput` pasados a `ReplyKit`; `ChatBrandKit` mapea el paquete virtualizado a `ChatBrand.X`/`Instagram`. `featureFlagsChanged` incluye todos los interruptores de chat/redes para resync. |
| Ajustes y UI | `IslandSettings.xNotificationsEnabled`/`instagramNotificationsEnabled` (default ON; DataStore `x_notifications_enabled`/`instagram_notifications_enabled`); grupo “Redes sociales” en Inicio con filas X e Instagram (icono de marca, color, tick y editor); `PillPolicy.notificationAllowed`/`isChatPackage` incluyen ambos paquetes y sus variantes Lite; `TickSlot.XNotifications`/`InstagramNotifications` con etiqueta y estilos propios; panel de personalización añade `brand_x`/`brand_instagram` y previsualizaciones; `BrandIcons`: X en burbuja oscura/glifo claro y Instagram en círculo rosa con cámara (`ic_brand_x.xml`, `ic_brand_instagram.xml`). |
| Pruebas y Live | `XTest`/`InstagramTest` + `XTestReceiver`/`InstagramTestReceiver` (manifest) publican MessagingStyle con Reply + Mark as read; Live muestra “Prueba de notificación de X/Instagram” con estado de respuesta; `SocialKitTest`, `ChatBrandKitTest`, `PillCustomizationTest`, `IslandSettingsTest` → **275 unitarios** (86 core + 189 app); **102 goldens OK**; debug 19 579 430 B; release firmada 1 899 847 B. Emulador API 34: píldora/tarjeta X (`240`,`241`) con respuesta inline `Hola todo bien` (`IslandX: RemoteInput reply received...`) y píldora/tarjeta Instagram (`242`,`243`); ajustes con marcas (`239`). |

## 32. Más redes sociales (N29, ronda 81)

| Pieza | Regla / valor |
|---|---|
| Kits (`SocialKit.kt`) | `ThreadsKit` (`com.instagram.barcelona`, #E7E9EA), `FacebookKit` (`com.facebook.katana`, `com.facebook.lite`, #1877F2), `TikTokKit` (`com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, #FE2C55), `LinkedInKit` (`com.linkedin.android`, #0A66C2), `RedditKit` (`com.reddit.frontpage`, #FF4500), `PinterestKit` (`com.pinterest`, #E60023), `BlueskyKit` (`xyz.blueskyweb.app`, #1185FE), `MastodonKit` (`org.joinmastodon.android`, #6364FF); cada uno con tag `floating_island_<id>_notification_test`, reply key `floating_island_<id>_reply`, `ChatBrand` y `TickSlot` propios. `SocialKits.all` reúne 10 fuentes. |
| Marca y personalización | `ChatBrand` y `TickSlot` añaden las 8 redes; `BrandIcons` con tints y drawables originales `ic_brand_{threads,facebook,tiktok,linkedin,reddit,pinterest,bluesky,mastodon}.xml`; `IconCustomization`, `PillCustomization`, `PillCustomizationRender` y `PillCustomizationPanel` con `brand_<id>`, previews, claves de contacto y etiquetas. |
| Ajustes e i18n | 8 interruptores `*NotificationsEnabled` (default ON; DataStore `threads_notifications_enabled`…`mastodon_notifications_enabled`) en `PillPolicy`/`featureFlagsChanged` y filas del grupo “Redes sociales” en Inicio; 33 claves i18n nuevas ES/EN/FR/PT (1356 por idioma). |
| Pruebas y verificación | `ThreadsTest`…`MastodonTest` + receptores en manifest y `SocialTestRow` en Live; `SocialKitTest` (+2), `ChatBrandKitTest` (+1), `PillCustomizationTest` (+1), `IslandSettingsTest` → **279 unitarios** (86 core + 193 app); **102 goldens OK**; debug 19 582 145 B; release firmada 1 923 387 B. Emulador API 34: ajustes (`244`) y logcat reconoce `notification:com.instagram.barcelona`, `com.facebook.katana`, `com.zhiliaoapp.musically`, `com.linkedin.android`, `com.reddit.frontpage`, `com.pinterest`, `xyz.blueskyweb.app` y `org.joinmastodon.android` al publicar las pruebas desde Live. |

## 33. Refresco decorativo limitado y pausa por ciclo de vida (ronda 83)

| Pieza | Regla / valor |
|---|---|
| `rememberThrottledPhase` (`ui/ThrottledPhase.kt`) | Fase 0..1 en bucle con `withInfiniteAnimationFrameNanos` y actualización como máximo a `fps` (20-30); el estado se lee en draw/`graphicsLayer` para invalidar solo dibujo (sin recomposición). `enabled = false` detiene el bucle y deja el valor inicial. Solo para animaciones decorativas lentas; jamás para morphing, gestos ni transiciones interactivas. |
| Wallpaper (`ApricotDuskWallpaper`) | Capas estáticas (fondo, grano, viñeta) en Canvas que no leen la fase; brillos y órbitas en capa animada a 30 fps (30 s). `animated = resumed` en Demo pausa el bucle al salir de primer plano. |
| Demo | Ticker de `DemoState.onTick` solo en `ON_RESUME` (se cancela en pausa); los `Update` de datos simulados solo se emiten para claves activas o en cola. |
| Tarjetas/overlay | `ChargingCard` (montañas) a 20 fps con `drawWithCache` (brushes, colores, radios y 3 `Path` reutilizados con `reset()`); `ChargingRing` cachea contorno y `PathMeasure` en `drawWithCache` y reutiliza dos `Path` de segmento/brillo con shimmer a 30 fps; pulsos de grabación, waveform, `WaveSlider`, ecualizador, cursor, `LockAlertShimmer` y `PillContentAnimation` a 20-30 fps. |
| Segundo plano / batería | `IslandOverlaySession.stop()` cancela su `sessionScope`; `IslandAccessibilityService` cancela el colector de visibilidad al reconectar y debounce 120 ms de eventos de ventana; `MediaSessionSource` es event-driven (listener de sesiones + callback de controlador) con ticker de posición 1 s solo reproduciendo y con pantalla interactiva; reloj Idle al minuto (omitido en Hidden/bloqueo); Tailscale safety poll 15 s; Open-Meteo solo con Tiempo activo (60/10 min). |
| Verificación | 279 unitarios OK; 102 goldens OK (misma apariencia); builds debug/release/benchmark OK; emulador `battery_emulator_after`: `screen_off_idle`/`charging` 0 s CPU; `perf_emulator_after` guardado como referencia relativa. Pendiente: Nothing A065 (FPS/jank a 90 Hz, Perfetto, batería %/h y decisión 120 Hz; no se fuerza 120 Hz por ahora). |

## 34. Transición de carga del widget Tailscale (ronda 84)

| Pieza | Regla / valor |
|---|---|
| Modelo (`TailscaleItem`) | `pending: TailscaleTransition?` (`Connecting`/`Disconnecting`) con `effectiveConnected = connected || pending == Connecting` y `transitioning = pending != null`. `priority()`/`PillOrder.rankOf` usan `effectiveConnected` (conectar conserva la prioridad de Tailscale conectado y no cede a Idle); `PresencePolicy.tailscaleHandover` también. Ancho compacto 96 dp en reposo, 116 dp durante la transición (la píldora con hueco mantiene su ancho); `visualKey` de Compact añade el estado pendiente para animar el ancho. |
| Transición (`TailscaleTransitionPolicy` + `AppGraph`) | Tras enviar el broadcast de conectar/desconectar se fija `pending` y se emite `TailscaleChanged(installed, connected, pending)`; toques repetidos se ignoran. `resolve(pending, connected)` lo mantiene hasta que el VPN real alcanza el objetivo y lo limpia entonces; timeout `15 000 ms` limpia la transición si Tailscale no responde (log `transition start/resolved/timeout`). `resync()` reemite el estado con `pending`. |
| Render | `TailscaleLoadingRing` (arco de 115° sobre pista tenue, giro a 30 fps con `rememberThrottledPhase`, fase fija en goldens con `LocalTailscaleLoadingPhase`). `TailscaleSlotIcon` superpone el anillo al candado/icono y lo anima hacia el estado destino; `TailscaleCard` añade anillo en la burbuja, texto `Conectando…`/`Desconectando…` en estado y botón (deshabilitado mientras dura); la píldora plana muestra anillo + texto y ensancha; la píldora con hueco muestra anillo en el icono izquierdo y en el ala derecha; la pila usa color y subtítulo de transición. Colores: verde `#5BE38F` conectando, azul cielo `#9AD7FF` desconectando; se respeta el color personalizado del icono. |
| i18n | `Conectando…` (ES/PT) = `Connecting…` (EN) = `Connexion…` (FR); `Desconectando…` (ES/PT) = `Disconnecting…` (EN) = `Déconnexion…` (FR); 1358 claves por idioma. |
| Verificación | 289 unitarios (90 core + 199 app) y 108 goldens OK en emulador API 34 (6 nuevos de estados pendientes); builds debug/release/benchmark OK. Pendiente: prueba en vivo en Nothing A065 con Tailscale real (éxito y timeout). |

## 35. Slider de progreso y seek de media (ronda 86)

| Pieza | Regla / valor |
|---|---|
| `WaveSlider` | `onProgressCommit` opcional: si está presente (barra de música/vídeo), el arrastre solo actualiza el knob local (`dragValue`) y se llama una única vez al soltar con la fracción final; `onProgressChange` sigue siendo en vivo cuando no hay commit (brillo, volumen). `rememberUpdatedState` mantiene los callbacks actualizados dentro de `pointerInput`. |
| `MediaChangeDetector` | Emite siempre saltos de posición >= 500 ms, también en pausa y dentro del mismo segundo; el throttling de 1 s solo aplica al avance normal de reproducción. |
| `MediaSessionSource` | `seekTo` llama a `transportControls.seekTo` aunque la máscara de acciones no incluya `ACTION_SEEK_TO`; posición optimista `pendingSeekTargetMs`, seguimiento 0/250/600/1100/1550 ms, resolución al acercarse al objetivo (`MediaSessionPolicy.isSeekSettled`, tolerancia 1,5 s) y timeout 1,4 s; se limpia al cambiar sesión, `emitGone` o cambiar de pista. `MediaSessionPolicy.seekTargetMs(fraction, durationMs)` mapea 0..1 a ms. |
| Overlay | `onSeek` calcula el objetivo, actualiza optimistamente el `MusicItem` activo y llama a `graph.mediaSeekTo(target)`. Las sesiones sin duración en `MediaMetadata` no tienen objetivo posible (limitación de la API MediaSession). |
| Verificación | 292 unitarios OK; `WaveSliderGestureTest` (2 tests) + 108 goldens en 3 tests instrumentados OK; builds debug/release OK. Pendiente app de vídeo real en Nothing A065. |

## 36. Linterna: selección de cámara y niveles de fuerza del flash (ronda 87)

| Pieza | Regla / valor |
|---|---|
| `TorchKit.bestCamera` | Entre las cámaras con `FLASH_INFO_AVAILABLE` elige la de mayor `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL` (empate: trasera; luego orden de `cameraIdList`). `TorchKit` mapea 0..1 <-> nivel 1..max. |
| `TorchSource` | Reintenta detección de capacidades 2 veces cada 1,5 s si el máximo inicial es <= 1 y refresca en `setTorch`; `tryStrength` llama a `turnOnTorchWithStrengthLevel` y verifica con `getTorchStrengthLevel`; si falla o aplica el nivel por defecto reintenta con preactivación `setTorchMode(true)` + fuerza (pulso interno off→on si ya estaba encendida) ocultando callbacks `off` 400 ms; deduplica llamadas si el nivel mapeado no cambió; `currentLevel` se sincroniza con `onTorchModeChanged`/`onTorchStrengthLevelChanged`. |
| Límite de plataforma | Con `strengthMaximumLevel <= 1` la API pública no permite variar lúmenes; la tarjeta muestra "Brightness fixed on this phone". |
| Verificación | 293 unitarios OK (incluye selección de cámara en `TorchKitTest`); builds debug/release OK; emulador API 34 con flash virtual verifica encendido en nivel 10/10 y apagado. Pendiente hardware real. |

## 37. Detección event-driven de sesiones de vídeo (ronda 89)

| Pieza | Regla / valor |
|---|---|
| `MediaSessionSource` | Callbacks `onPlaybackStateChanged` / `onMetadataChanged` / `onSessionDestroyed` registrados en **todas** las sesiones activas (mapa `boundSessions` por `MediaSession.Token`), con desregistro cuando dejan de estar activas o en `emitGone`. Así una sesión que nace activa pero no usable (YouTube con `STATE_NONE`/pausa sin metadatos) y luego pasa a `PLAYING` despierta el refresh sin polling. |
| Selección/controles | `MediaSessionPolicy.selectSession` sigue prefiriendo reproducción activa (PLAYING/BUFFERING/FAST_FORWARDING) aunque no haya metadatos; `setActiveController` identifica la sesión por token para no reiniciar el seek pendiente. |
| Verificación | 293 unitarios OK; builds debug/release OK; pendiente YouTube real en Nothing A065. |

## 38. Cajón de apps al mantener pulsada la píldora (ronda 90)

| Pieza | Regla / valor |
|---|---|
| Modelo (`island-core`) | `AppDrawerItem(key="appdrawer", entries)` con `IslandKind.AppDrawer` (rank 57, después de Búsqueda y antes de Idle) y `visibleEntries` limitado a `AppDrawer.MAX_ENTRIES = 8`; `AppDrawerEntry(id, label, tool, packageName)` con ids `tool:<id>` / `app:<package>`; `AppDrawerTool { Flashlight, Recorder, Stopwatch }`; selección por defecto de las 3 herramientas. `StopwatchItem(key="stopwatch", elapsedMs, isRunning)` usa `IslandKind.Timer`. |
| Geometría responsive (`IslandDimens`) | `appDrawerColumns`: 1-4 accesos -> una fila de 1/2/3/4 columnas; 5-6 -> 3 columnas (2 filas, última centrada); 7-8 -> 4 columnas (2 filas, última centrada). Celdas de 80 dp, cabecera 36 dp y alto `appDrawerHeight(n)` = 12 + 36 + 8 + rejilla + 12 (124 dp vacío, 148 dp una fila, 236 dp dos filas). `compactWidth` 96 dp. |
| Reducer / recuperación | `AppDrawerItem` no es una píldora persistente: `Collapse`, `SwipeUpDismiss` y `Timeout(AutoCollapse)` en `Expanded` delegan en `dismissActive` y devuelven la píldora anterior/cola o Idle mediante `Dismissing(Compact)`. `IslandRecovery.isRestorable` excluye el cajón y el cronómetro; `autoCollapseMs` 0 para ambos. |
| UI Material 3 (`AppDrawerCard`) | Tarjeta con fondo `surfaceContainerHigh -> surfaceContainerLow` (alpha respeta `LocalCardGlassAlpha`) + brillo radial primario; cabecera de 36 dp con icono `Apps` en `primaryContainer`, título "Accesos rápidos", subtítulo "Toca para abrir", contador x/8 y botón de cierre tonal; rejilla `BoxWithConstraints` con ancho de celda `min((ancho - huecos) / columnas, 104 dp)`, filas centradas; celdas `Surface(onClick)` redondeadas 18 dp con `surfaceContainerHighest` + borde `outlineVariant`, icono de 40 dp en contenedor tonal (`tertiaryContainer` linterna, `primaryContainer` grabadora, `secondaryContainer` cronómetro) o icono real de la app (caché `AppIconCache`), etiqueta máx. 2 líneas; estado vacío "Sin accesos". |
| Selección y persistencia | `IslandSettings.appDrawerEntries: List<String>` (DataStore `app_drawer_entries`, coma-separado; default `[tool:flashlight, tool:recorder, tool:stopwatch]`), normalizado por `AppDrawerSelection.normalize` (trim, sin vacíos, únicos, máx. 8). `AppDrawerPickerDialog` (Material 3) con buscador `OutlinedTextField`, contador x/8, filas `Surface` + `Checkbox`, sección Herramientas y Aplicaciones instaladas (query launcher + `Collator`, iconos reales), bloqueo al llegar a 8 con aviso y petición de `RECORD_AUDIO` al activar la grabadora; "Quitar todo"/"Listo". Inicio muestra chips de los accesos y el botón "Elegir apps y herramientas". |
| Overlay / Demo | Mantener pulsada la píldora compacta llama `onLongPress` -> `openAppDrawer`: crea `AppDrawerItem` resolviendo la selección y envía `FocusKeeping` + `Tap` para abrir la tarjeta conservando la píldora en cola. `onDrawerEntry`: app -> `launchApp` (`getLaunchIntentForPackage` + NEW_TASK) y `DismissActive`; linterna -> enciende/abre `FlashlightItem` real (se mantiene visible aunque la píldora de linterna esté apagada); grabadora -> `MediaRecorder` AAC/MP4 privado con pausa/reanudar/parar, `RecordingItem` y ticker de 1 s (permiso `RECORD_AUDIO`); cronómetro -> `StopwatchItem` con ticker, pausa/reinicio. Errores/avisos usan `NoticeItem` tras 450 ms para no perder la cola. Demo replica el cajón y enfoca sus widgets. |
| i18n / pruebas | 30 claves nuevas en ES/EN/FR/PT (1388 por idioma). `AppDrawerTest` (core: límite 8, prioridad, rejilla, cierre del reducer, cronómetro) y `AppDrawerSelectionTest` (app: normalize/toggle/canAdd y defaults); `IslandSettingsTest` con 18 kinds. 301 unitarios OK (95 core + 206 app); debug y release compilados; 108 goldens + 2 WaveSlider OK en emulador API 34 (Demo con 3/4 accesos, cronómetro y selector de apps); overlay real con accesibilidad pendiente en Nothing A065. |

## 39. Píldora de mensajes estilo contador (ronda 92)

| Pieza | Regla / valor |
|---|---|
| Etiqueta localizada (`MessageCounter`) | Claves fuente `1 mensaje` y `{0} mensajes` (plantilla `{0}`): ES `1 mensaje`/`{0} mensajes`, EN y FR `1 message`/`{0} messages`, PT `1 mensagem`/`{0} mensagens`; 1390 claves por catálogo. `MessageCounter.sourceLabel(count)` acota el mínimo a 1. |
| Ancho adaptado (`IslandDimens`) | `NotificationItem.pillShowsCounter` (true por defecto, false en Nombre/Foto) activa `messageCounterWingExtra(count)`: `messageCounterChars` = dígitos + espacio + 8 (singular portugués «mensagem») o 9 (plural «mensagens»); ancho de texto = caracteres × 5,0 dp (9 sp); ancho necesario del ala = texto + 2 × 4 dp de padding + 1 dp de margen; extra = necesario − 29 dp (mínimo 2 dp). Se aplica simétricamente en `compactWidthWithHole`, manteniendo el hueco centrado; `compactWidth` plana sigue en 118 dp (Count) o crece con el nombre (Name). |
| Chip (`IslandHolePill.MessageCounterChip`) | Caja de 20 dp de alto, radio 50, padding horizontal 4 dp, fondo `tint` al 22 % y borde 0,6 dp al 40 % (`tint` = color de marca o color personalizado del lado derecho), texto 9 sp SemiBold blanco (o color del lado), `tnum`, 1 línea sin wrap; respeta `pillVariant` y `pillContentAnimation` del lado derecho. |
| Vista previa y overlay | `PillCustomizationPanel` copia `pillShowsCounter = display == Count` y `pillShowsSenderName = display == Name` en el item de preview y muestra `1 mensaje` localizado como subtítulo de Contador; `IslandOverlaySession.buildItem` fija ambos flags según `MessageContactDisplay`. |
| Verificación | `MessageCounterTest` + `CameraHoleGeometryTest` actualizado -> 302 unitarios OK (95 core + 207 app); 5 goldens re-grabados en ES («1 mensaje» completo); 108 goldens + 2 WaveSlider OK en emulador API 34; builds debug/release OK. |

## 40. Rediseño de Inicio y personalización de tarjetas/widgets (ronda 93)

| Pieza | Regla / valor |
|---|---|
| Inicio (`HomeScreen`) | Cabecera + hero de estado con chips y permisos; botón «Apariencia, cámara y overlay»; secciones con `HomeSectionHeader` (icono tonal, título, subtítulo, contador); fondo con glows primario/terciario y scrim superior de 34 dp sobre el scroll. |
| Píldoras (`PillTile`) | Rejilla 2 columnas × 3 filas (Carga, Reposo, Llamada, Linterna, Volumen, Tailscale), altura 150 dp, radio 24 dp, borde/glow activo; `LumaToggle` 40×23 dp (pulgar 19 dp, 180 ms) y botón «Editar» con `Role.Button`; la edición abre `PillCustomizationPanel` con slot/tic de cada píldora. |
| Mensajería / Sistema (`HomeAccordion`) | `HomeAccordion` con cabecera de 34 dp, icono tonal 11 dp, chevron que rota 180° en 220 ms y `AnimatedVisibility` (expand 220 ms / shrink 180 ms); estado en `rememberSaveable`; resumen de activos en la cabecera. |
| Tarjetas y widgets | 12 `CardKind` (Idle, Charging, Call, Music, Flashlight, Volume, Notification, Navigation, Tailscale, Timer, Recording, Transfer); `CardCustomization(finish, accent)` por tarjeta en DataStore `card_customizations`. `CardFinish.Auto` sigue `pillStyle`; `Solid` = alpha 1; `Glass` = alpha 0.34. `IconColorOption` distinto de Auto pinta luz radial en esquinas + borde redondeado 36 dp (1,2 dp, 55 %) sobre la tarjeta y tiñe el acento de Call/Music/Notification. |
| Panel de tarjeta (`CardCustomizationPanel`) | Vista previa 140 dp con fondo base + velo según acabado y acento; selector de acabado en 3 tiles; fila horizontal de muestras de color (Automático + 15); para Idle: estilo del widget (`IdleWidgetStyle`) y chips de widgets adicionales; pie fijo con «Restablecer tarjeta» y «Listo», cuerpo con scroll y `heightIn(max = 92 % de pantalla)`. |
| Verificación | 306 unitarios OK (95 core + 211 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34 con capturas de Inicio, acordeones, panel de píldora, panel de tarjeta y persistencia. |

## 41. Responder y colgar llamadas VoIP (`CallStyle` extras + BAL) (ronda 94)

| Pieza | Regla / valor |
|---|---|
| Extras `CallStyle` | `AppGraph.handleVoipCall` lee `Notification.EXTRA_ANSWER_INTENT` (`android.answerIntent`), `EXTRA_DECLINE_INTENT` (`android.declineIntent`) y `EXTRA_HANG_UP_INTENT` (`android.hangUpIntent`) con `getParcelable` por API; esos intents tienen prioridad y las acciones con título (`callActionOf`) actúan de respaldo. |
| Parseo (`VoipKit`) | `parseCall` acepta `hasAnswerIntent`/`hasEndIntent` para clasificar ringing/ongoing aunque `notification.actions` no traiga títulos; `callActionOf` amplía etiquetas ES/EN/FR/PT. |
| Envío (`sendCallIntent`) | Android 14+ (API 34): `ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()` + `PendingIntent.send(context, 0, Intent(), null, null, null, options)`; versiones anteriores: `send()`. Aplica a responder, colgar/rechazar y silenciar. |
| Tarjeta de llamada | Botones con claves propias `Responder llamada` / `Colgar llamada` / `Rechazar llamada` (ES/EN/FR/PT) para no colisionar con `Responder` = Reply. |
| Verificación | 310 unitarios OK (95 core + 215 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34: test CallStyle Responder -> `Call action: Answer`, tarjeta activa con temporizador; Colgar -> `Call action: Hang up`. Pendiente WhatsApp/Discord reales en Nothing A065. |


## 42. Cajón de apps: retorno al cajón y diseño limpio (ronda 95)

| Pieza | Regla / valor |
|---|---|
| Retorno (`IslandReducer`) | `FocusKeeping` con `previous is AppDrawerItem` encola el cajón al frente (`[drawer, …rest]`); `Remove`/`Collapse`/`SwipeUpDismiss`/`DismissActive`/`AutoCollapse` sobre una herramienta con cajón en cola devuelven `Expanded(drawer, …)` (conservando la herramienta encolada en cierre suave y eliminándola en cierre explícito); `compactAfterAlert` con `previous is AppDrawerItem` vuelve a `Expanded(drawer, queue)`. |
| Pila (`IslandStage`) | El cajón nunca se pinta como mini-tarjeta; con cajón activo la pila se oculta y `stackExtraHeight` cuenta solo las entradas visibles (índice original conservado para `PromoteQueued`). |
| Geometría (`IslandDimens`) | `APP_DRAWER_TOP = 14`, `APP_DRAWER_BOTTOM = 14`, `CELL = 80`, `GAP = 8`, `EMPTY = 56`; alto 84 dp vacío / 108 dp una fila / 196 dp dos filas; sin cabecera. |
| Diseño (`AppDrawerCard`) | Solo rejilla de apps/herramientas; estilo sólido: fondo `#101119 → #050609`, halo primario 12 % y menta 6 %, contenedores de 44 dp con ámbar (linterna), coral (grabadora) y azul (cronómetro) al 18 % + borde 28 %, etiqueta blanca 10 sp; Liquid Glass mantiene `scheme` × `glassBgAlpha` con tiles al 5,5 % blanco. |
| Verificación | 311 unitarios OK (96 core + 215 app); 108 goldens + 2 WaveSlider OK; builds debug/release OK; emulador API 34 Demo: cajón limpio, linterna on→off vuelve al cajón y grabadora + fuera vuelve al cajón. |

## 43. Liquid Glass de píldora y widgets con la receta CSS (ronda 96)

| Pieza | Regla / valor |
|---|---|
| Tokens (`GlassStyle.kt`) | Tarjeta: relleno diagonal blanco `.16 → .10 → .05`, borde `.28`, inset superior `.65`, reflejo inferior `.15`, labio oscuro `.15`; píldora/tecla: vertical `.22 → .08`, borde `.30`, pulsado relleno `.34`, borde `.55`, escala `.90–.96`, lift 2 dp y resplandor de acento (violeta `#a855f7` en claves neutras); primario: diagonal blanco `.35 →` acento `.35`, borde `.50`, texto blanco; estado: negro `.20` / activo blanco `.12` + borde `.42`. |
| Renderer (`LiquidGlass.kt`) | Cuerpo de la píldora/tarjeta: velo índigo `#0f1021`, relleno diagonal de la referencia, manchas primaria/secundaria/terciaria, gloss superior y sombra inferior (sin puntos de luz); overlay: borde blanco con refracción de tema, línea interior de brillo/reflejo, destellos y lente inferior. La vista previa de estilo usa el fondo vibrante de la referencia dentro de su recuadro. |
| Widgets | Solo con Liquid Glass activo (o acabado Cristal): `CardIconButton` como tecla/botón primario, `CallActionButton`, acciones de Tailscale, `NotificationPillButton`, `QuickControlTile` y chip de estado con punto luminoso, `WeatherChip`, `IdlePill`, `IdleStat`, botón de linterna y aviso de brillo fijo. `AppDrawerCard` con tarjeta/tiles de cristal; `IslandStackCard` sin borde duplicado. |
| Fuera de alcance | Inicio, Ajustes, dock de Demo y tema principal de la app permanecen con el diseño original; los widgets en estilo sólido no cambian. |
| Verificación | 311 unitarios OK (96 core + 215 app); 108 goldens + 2 `WaveSliderGestureTest` OK (3 goldens glass regrabados); builds debug/release OK; emulador API 34: píldora, tarjeta de música, controles rápidos, widget en reposo, mini-tarjeta y cajón de apps. |

## 44. Seek de vídeo fiable y reenganche de sesión (ronda 99)

| Pieza | Regla / valor |
|---|---|
| Resolución de controlador | `MediaSessionSource.freshController()` relee `getActiveSessions(component)`, reutiliza el controlador cacheado si su token sigue activo y usable, o selecciona con `MediaSessionPolicy.selectSession`; actualiza `activeController` por token antes de `seekTo`, `togglePlayPause` y `skip`. |
| Estado pendiente | `seekTo` fija objetivo/token/instante/deadline antes de enviar (`3,5 s`); el objetivo se mantiene en `publish` con posición optimista, se amplía a `1,5 s` por `STATE_BUFFERING` hasta un máximo de `8 s` y se conserva ante un `null` transitorio de la misma sesión; se limpia al asentar, caducar, cambiar de token (no nulo) o perder acceso. |
| Reintentos | `MediaSessionPolicy.shouldRetrySeek`: máx. `3` intentos totales, retardo `450 ms`, solo si no está asentado/caducado, no hay buffering y quedan intentos. El job de seguimiento hace ticks (0/250/550/900/1300/1800/2400/3100/3900/4800/5700/6600/7500/8400 ms) y se detiene en cuanto el seek se confirma. |
| Diagnóstico | Logs `IslandMedia` (`seek attempt=…`, `seek retry…`, `seek settled…`, `seek timeout…`) e `IslandOverlay` (`media seek fraction=… target=…`). |
| Pruebas | 313 unitarios OK (96 core + 217 app); goldens e instrumentados OK; YouTube real en emulador API 34: cierre forzado/reapertura, cierre desde Recientes/reapertura, cambio de píldoras, HUD de volumen, cajón de apps, Siguiente, pausa/reanudar, seek pausado y fin de vídeo con autoplay. Pendiente Nothing A065. |
