# work_state_optimization.md

> **Plan de trabajo: rendimiento, FPS, batería y revisión funcional (ronda 83).**
>
> Documento complementario de `workflow_state.md` para planificar y seguir las tareas de optimización
> (incluye N18 y el análisis de batería). Se actualiza al cerrar cada fase: ninguna casilla se marca
> como hecha sin tests, builds y verificación en emulador/dispositivo (captura, log o medición).

## Estado del plan

| Fase | Descripción | Estado |
|---|---|---|
| 0 | Instrumentación y línea base | Parcial (instrumentación y protocolo listos + medición emulador; falta dispositivo físico) |
| 1 | Demo y wallpaper (N18) | Implementado y verificado en goldens/emulador; falta medir en Nothing A065 |
| 2 | Overlay real y animaciones de tarjetas | Implementado y verificado en goldens/emulador; falta Perfetto y medición en Nothing A065 |
| 3 | Batería, segundo plano y ciclo de vida | Implementado y verificado en tests/emulador; falta medición comparativa en dispositivo físico |
| 4 | Revisión funcional y regresión | Parcial (tests, goldens, builds y arranque en emulador; falta matriz manual completa y Nothing) |
| 5 | Cierre, docs y decisión 120 Hz | Parcial (docs y Baseline Profile actualizados; decisión 120 Hz a falta de datos físicos) |

## Punto de partida (mediciones actuales)

Datos de `docs/measurements/macrobenchmark_phone.md`, `perf_phone.md` y `perf_emulator.md`:

- **Nothing A065 (Android 16, panel 60/90/120 Hz):** refresco activo de la app **90 Hz**
  (`mActiveRenderFrameRate=90.0`).
- **Expandir/colapsar con taps `adb`:** 1 153 frames, 0,35 % janky, 0 vsync perdidos, pero
  `render_thread` P50 **15,17 ms** (presupuesto 11,11 ms a 90 Hz; 8,33 ms a 120 Hz).
- **Macrobenchmark oficial con UiAutomator + Perfetto:** `frameDurationCpuMs` P50 **13,69 ms** y
  `frameOverrunMs` positivo en todos los frames. Incluye sobrecoste de la instrumentación; confirma
  que 120 Hz no se sostiene hoy y que 90 Hz va justo.
- **Emulador API 34 (software):** solo válido como comparación relativa; 60 Hz y ~120-170 ms por frame.
- **Arranque en frío (Nothing A065):** 273,7 ms con Baseline Profile de clases (311,2 ms sin él).
- **Batería:** no había línea base de 1.7.0/1.8.0 con el código actual; en ronda 83 se creó el
  protocolo `tools/battery_suite.py` y se midió en emulador (`docs/measurements/battery_emulator_after.md`).

Presupuesto por frame: **16,67 ms a 60 Hz**, **11,11 ms a 90 Hz**, **8,33 ms a 120 Hz**.

## Objetivos y criterios de éxito

### Rendimiento / FPS
- En Nothing A065 (o dispositivo equivalente) a 90 Hz: **0 % de frames janky** en expandir/colapsar y
  en Demo en reposo.
- Bajar el coste de render de forma medible: objetivo orientativo `render_thread` P50 **= 9-10 ms** y
  mejora de **30-40 %** en `frameDurationCpuMs` del Macrobenchmark.
- Overlay Idle sin animación: **0 redraws periódicos**.
- No empeorar el arranque en frío actual (273,7 ms con Baseline Profile).
- 120 Hz: solo se valora tras optimizar y con datos; no se fuerza si no hay margen o si perjudica la
  batería.

### Batería
- Eliminar los sondeos continuos innecesarios en segundo plano (especialmente los de 500 ms y 15 s).
- Reducir de forma medible despertares/CPU y consumo `%/h` frente a la línea base de la Fase 0.
- Sin trabajo periódico evitable cuando la pantalla esté apagada y no haya reproducción/llamada activa.
- Ninguna fuga de corrutinas al reconectar o detener servicios.

### Funcionalidad
- Sin regresiones en Demo, overlay real, ajustes, notificaciones, N2/N3/N16 ni goldens.
- Las animaciones interactivas (morphing, expansión, gestos, efectos de entrada) mantienen refresco
  completo; solo se limita el refresco de animaciones decorativas lentas.

---

## Fase 0 - Instrumentación y línea base

**Objetivo:** medir antes de optimizar y poder comparar cada cambio.

### Tareas
- [x] Ampliar `:benchmark` (`benchmark/src/main/java/com/floatingisland/benchmark/`):
  - [x] Mantener `IslandAnimationBenchmark.expandCollapseFrameTiming`.
  - [x] Añadir escenario **Demo en reposo** (`DemoPerformanceBenchmark.demoIdleFrameTiming`).
  - [x] Añadir escenario **tarjetas animadas** (`DemoPerformanceBenchmark.animatedCardFrameTiming`).
  - [x] Valorar escenario de **Home** (no añadido: Home no tiene animación continua en reposo).
- [x] Ampliar `tools/perf_suite.py` o crear protocolo de batería repetible:
  - [x] `dumpsys gfxinfo` + `framestats` en Demo, tarjetas y overlay real (Demo/tarjetas vía
    `perf_suite.py` y Macrobenchmark; overlay real pendiente de dispositivo).
  - [x] `dumpsys batterystats` antes/después en escenarios fijos (`tools/battery_suite.py`):
    - pantalla apagada con overlay Idle / sin overlay (`screen_off_idle`);
    - pantalla encendida en launcher con Idle (`launcher_idle`);
    - Carga enchufada (`charging`);
    - Demo en primer plano (`demo_foreground`);
    - música sonando con pantalla apagada (`music_screen_off`, requiere sesión de prueba activa).
  - [x] Contar frames dibujados en reposo (cubierto por `DemoPerformanceBenchmark` + `battery_suite`).
  - [x] El `perf_suite.py` ahora salta el onboarding, abre la pantalla de pruebas y localiza el botón
    Expand por UI para funcionar con el flujo actual (Home -> Demo).
- [x] Ejecutar y guardar medición en emulador: `docs/measurements/perf_emulator_after.md`,
  `battery_emulator_after.md` (+ JSON y volcados crudos).
- [ ] Ejecutar línea base y comparación final en **Nothing A065** (no conectado en esta ronda):
  `perf_suite.py --name perf_phone` y `battery_suite.py --label phone_after`.

### Criterios de done
- [x] Escenarios nuevos ejecutables y documentados.
- [x] Línea base de emulador (relativa) guardada; **línea base física pendiente**.
- [x] Comando de reproducción documentado en los informes.

---

## Fase 1 - Demo y wallpaper (N18)

**Objetivo:** reducir el coste continuo del Demo, principal causa del consumo por frame.

### Tareas
- [x] **Wallpaper (`AuroraWallpaper.kt`):**
  - [x] Capas estáticas separadas: fondo en degradado, grano y viñeta quedan en Canvas que no leen
    la fase animada (no se redibujan por frame); los brillos y las órbitas viven en la capa animada.
  - [x] Fase animada con `rememberThrottledPhase(durationMs = 30_000, fps = 30)` y lectura en draw.
  - [x] Pausa con lifecycle: `DemoScreen` pasa `animated = resumed`; el ticker de `DemoState` solo
    corre en `ON_RESUME` y se cancela en `ON_PAUSE/ON_STOP`.
- [x] **Animaciones de tarjetas Demo (`IslandCards.kt`, `IslandComponents.kt`, ...):**
  - [x] `ChargingCard`: `drawWithCache` cachea los 3 `Path` (reutilizados con `reset()`) y todos los
    `Brush`/radios/colores; fase a 20 fps.
  - [x] Refresco reducido (20-30 fps) en animaciones decorativas lentas: montañas de carga, pulso de
    grabación (tarjeta y píldoras), `LiveWaveform`, `WaveSlider`, `EqualizerBars`, cursor de búsqueda,
    `LockAlertShimmer` y `PillContentAnimation` Pulso/Brillo.
  - [x] Sin tocar transiciones interactivas (morphing/gestos/efectos de entrada siguen a refresco
    completo).
  - [x] Animaciones de tarjetas dependen del propio composable (se componen solo con la tarjeta
    visible) y dejan de invalidar cuando la pantalla/ventana no produce frames.
- [x] **DemoState:** tick atado al ciclo de vida y `Update` solo para elementos presentes en escena o
  cola (`presentKeys` + `publishIfInScene`); los datos locales siguen avanzando para no perder estado.
- [x] Goldens verificados (102 OK) y apariencia sin cambios no intencionados.

### Criterios de done
- [x] Sin cambios visuales no intencionados; goldens OK.
- [x] Animación pausada correctamente en segundo plano/pantalla apagada.
- [x] Tests unitarios/compilación debug/release OK.
- [ ] Medición antes/después en **Nothing A065** (0 % jank a 90 Hz y mejora de render thread).

---

## Fase 2 - Overlay real y animaciones de tarjetas

**Objetivo:** reducir el coste continuo del overlay real sin romper el morphing ni la estética.

### Tareas
- [ ] Perfilar el morphing y las tarjetas con Perfetto/simpleperf en dispositivo físico para
  priorizar por coste real (pendiente de Nothing A065).
- [x] **ChargingRing (`IslandChargingRing.kt`):**
  - [x] Geometría (contorno redondeado + `PathMeasure`) cacheada en `drawWithCache` y solo se
    reconstruye si cambia tamaño/radio (p. ej. morph); en reposo no crea `Path`/`PathMeasure` por frame.
  - [x] Segmento y brillo reutilizan dos `Path` con `reset()`; shimmer decorativo a 30 fps;
    `phaseOverride` de goldens intacto.
- [x] **Animaciones decorativas del overlay:** ecualizador, puntos de grabación, `WaveSlider`,
  `LockAlertShimmer`, `LiveWaveform` y efectos Pulso/Shimmer con refresco limitado (20-30 fps) y
  lectura en draw/`graphicsLayer`.
- [x] Sin asignaciones por frame evitables en `ChargingCard`/`ChargingRing`/wallpaper (brushes, paths,
  listas de colores y radios cacheados).
- [x] Overlay Idle sin animación: sin bucles de animación periódicos (el reloj se actualiza al cambiar
  el minuto, no por frame).
- [x] Sin cambios en `IslandStage`, morphing, stack, gestos ni goldens.

### Criterios de done
- [x] Goldens OK; tests y builds debug/release OK.
- [x] Sin regresiones en morphing, gestos, stack ni efectos de entrada (goldens + emulador).
- [ ] Mediciones Perfetto/antes-después de overlay real en Nothing A065.

---

## Fase 3 - Batería, segundo plano y ciclo de vida

**Objetivo:** eliminar trabajo periódico evitable y fugas, manteniendo la funcionalidad en vivo.

### Tareas
- [x] **Ciclo de vida de la sesión (`IslandOverlaySession.kt`):**
  - [x] `sessionScope` hijo propio con `SupervisorJob` + `Main.immediate`; todos los `launch`, el
    coordinador y los jobs de notificación se lanzan en él y `stop()` lo cancela (`cancel()`).
  - [x] `IslandAccessibilityService`: `overlayToggleJob` se cancela al reconectar/teardown (sin
    colectores duplicados).
- [x] **Media (`MediaSessionSource.kt`):**
  - [x] Sondeo de 500 ms eliminado: `OnActiveSessionsChangedListener` + `MediaController.Callback`
    por controlador (playback/metadata/destroy), refresh coalescido con corrutinas puntuales.
  - [x] Ticker de 1 s solo mientras `isPlaying && PowerManager.isInteractive`; receiver de
    `ACTION_SCREEN_ON`/`ACTION_USER_PRESENT` reanuda al encender; en pausa/pantalla apagada no hay
    ticks.
  - [x] Se conservan fallbacks de controles (teclas multimedia, vídeo/BUFFERING) y `emitGone`/reset de
    listener al desconectar el acceso.
- [x] **Reloj de Idle:** alineado al siguiente minuto (`60_000 - now % 60_000`), omitido si el estado
  es `Hidden` o la pantalla está bloqueada.
- [x] **Tailscale:** el `NetworkCallback` sigue siendo la vía principal; el sondeo de seguridad pasó
  de 2,5 s a **15 s** y solo corre si Tailscale está instalado.
- [x] **Open-Meteo:** solo refresca si `pillWeatherEnabled`; intervalo relajado a **60 min** (10 min
  si hay error) y `refreshWeatherOnline()` sigue forzando al activar/actualizar.
- [x] **Accesibilidad:** debounce de 120 ms para eventos `TYPE_WINDOW_STATE_CHANGED`/`WINDOWS_CHANGED`
  (un análisis por ráfaga) y logs solo cuando cambian las ventanas/estado.
- [ ] **Arranque:** revisar trabajo de `Application.onCreate` en dispositivo físico (AppGraph sigue
  creando fuentes; media/tailscale ya no hacen polling continuo).
- [x] Protocolo de batería repetido en emulador (`battery_emulator_after`): `screen_off_idle` y
  `charging` con **0 s de CPU del UID y "(nothing executed)"**. En `demo_foreground` y
  `launcher_idle` el emulador registra CPU de app/actualizaciones de UI; solo es comparación relativa.
- [ ] Repetir escenarios de batería en Nothing A065 y comparar con la línea base física.

### Criterios de done
- [x] Eliminados los sondeos continuos de 500 ms y el reloj de 15 s en reposo.
- [x] Sin corrutinas supervivientes tras `stop()` o reconexión del servicio (código revisado +
  canciones de scope; test manual de reconexión pendiente en dispositivo).
- [ ] Reducción medible de batería frente a línea base física (pendiente Nothing A065).
- [x] Live, notificaciones, llamadas, media, Tailscale, clima y recuperación N3 conservan su lógica
  (tests unitarios/goldens OK; falta prueba manual completa en dispositivo).

---

## Fase 4 - Revisión funcional y regresión

**Objetivo:** demostrar que la optimización no rompe nada.

### Tareas
- [ ] **Demo/Lab:** repaso manual completo de 14 opciones, cola, pila, expandir/colapsar, pulsos,
  efectos de entrada, hoja de ajustes y vista previa (parcial: arranque + goldens 102 OK).
- [ ] **Overlay real:** repaso manual de Idle/widgets, Carga/Música/Grabación/Volumen/Linterna/
  Tailscale, notificaciones + TTL/cooldown/DND, llamadas, bloqueo/desbloqueo, persiana/inmersivo y N3
  (pendiente de dispositivo/emulador con permisos activados en ronda).
- [ ] **Batería:** repetir escenarios fijos en dispositivo físico y comparar con línea base física.
- [x] **Tests:** 279 unitarios OK (86 core + 193 app); 102 goldens OK.
- [x] **Builds:** debug y release firmada compilados; APK release instalado y arrancado en emulador
  API 34 (Home visible tras onboarding).

### Criterios de done
- [ ] Matriz funcional revisada sin regresiones.
- [x] Tests y goldens OK; builds OK.
- [ ] Informe de comparación antes/después con cifras de dispositivo físico.

---

## Fase 5 - Cierre, documentación y decisión 120 Hz

### Tareas
- [x] Regenerar Baseline Profile de clases (`python tools/generate_baseline_profile.py`):
  **276 reglas** (antes 93; incorpora las clases de las funcionalidades nuevas).
- [x] Actualizar `docs/measurements/` con los resultados de emulador de esta ronda
  (`perf_emulator_after.*`, `battery_emulator_after.*`).
- [x] Actualizar `docs/MOTION_SPEC.md`, `docs/ITERATION_LOG.md` y `workflow_state.md` (ronda 83).
- [ ] Evaluar 120 Hz con datos en Nothing A065. **Decisión provisional:** mantener el refresco del
  sistema (90 Hz observado) y **no forzar 120 Hz**; el coste actual de render y la falta de medición
  física tras optimizar no justifican pedirlo. Se revisará tras la campaña en Nothing.
- [ ] Documentar resultados finales en dispositivo físico (y limitaciones si no está disponible).

### Criterios de done
- [x] Documentación actualizada con estado y cifras disponibles de esta ronda.
- [x] Builds debug/release finales compilados y verificados (arranque en emulador).
- [ ] Medición final en dispositivo físico y decisión 120 Hz definitiva.

---

## Riesgos y decisiones tomadas en ronda 83

- **Refresco reducido (`rememberThrottledPhase`):** solo animaciones decorativas lentas (wallpaper
  30 fps, montañas 20 fps, pulsos/ondas/ecualizador/cursor/shimmer 30 fps). Morphing, gestos,
  transiciones y efectos de entrada siguen a refresco completo. No cambia apariencia ni goldens.
- **Media por callbacks:** implementado con fallback a teclas multimedia y vídeo/BUFFERING; el ticker
  de posición se detiene con pantalla apagada y se reactiva con `SCREEN_ON`. Probar en dispositivo con
  apps reales (YouTube/Flow, reproductores que ignoran transport controls).
- **Batería real:** las cifras de emulador son solo relativas (`screen_off_idle` 0 CPU es consistente
  con la ausencia de polling, pero la validación final requiere Nothing A065).
- **120 Hz:** no forzado; decisión definitiva tras medir en Nothing A065.
- **N19 (BaselineProfile method-level):** sigue aparte porque depende de entorno userdebug/rooteado;
  aquí solo se mantiene actualizado el perfil de clases (276 reglas).
