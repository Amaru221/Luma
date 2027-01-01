# work_state_optimization.md

> **Plan de trabajo: rendimiento, FPS, batería y revisión funcional.**
>
> Documento complementario de `workflow_state.md` para planificar y seguir las tareas de optimización
> (incluye N18 y el análisis de batería). Se actualiza al cerrar cada fase: ninguna casilla se marca
> como hecha sin tests, builds y verificación en emulador/dispositivo (captura, log o medición).

## Estado del plan

| Fase | Descripción | Estado |
|---|---|---|
| 0 | Instrumentación y línea base | Pendiente |
| 1 | Demo y wallpaper (N18) | Pendiente |
| 2 | Overlay real y animaciones de tarjetas | Pendiente |
| 3 | Batería, segundo plano y ciclo de vida | Pendiente |
| 4 | Revisión funcional y regresión | Pendiente |
| 5 | Cierre, docs y decisión 120 Hz | Pendiente |

## Punto de partida (mediciones actuales)

Datos de `docs/measurements/macrobenchmark_phone.md`, `perf_phone.md` y `perf_emulator.md`:

- **Nothing A065 (Android 16, panel 60/90/120 Hz):** refresco activo de la app **90 Hz**
  (`mActiveRenderFrameRate=90.0`).
- **Expandir/colapsar con taps `adb`:** 1 153 frames, 0,35 % janky, 0 vsync perdidos, pero
  `render_thread` P50 **15,17 ms** (presupuesto 11,11 ms a 90 Hz; 8,33 ms a 120 Hz).
- **Macrobenchmark oficial con UiAutomator + Perfetto:** `frameDurationCpuMs` P50 **13,69 ms** y
  `frameOverrunMs` positivo en todos los frames. Incluye sobrecoste de la instrumentación; confirma
  que 120 Hz no se sostiene hoy y que 90 Hz va justo.
- **Emulador API 34 (software):** solo válido como comparación relativa; 60 Hz y ~126 ms por frame.
- **Arranque en frío (Nothing A065):** 273,7 ms con Baseline Profile de clases (311,2 ms sin él).
- **Batería:** no hay línea base actual de la versión 1.7.0; las cifras antiguas (~0,10 %/h) no
  incluyen los cambios recientes. La Fase 0 debe generarla.

Presupuesto por frame: **16,67 ms a 60 Hz**, **11,11 ms a 90 Hz**, **8,33 ms a 120 Hz**.

## Objetivos y criterios de éxito

### Rendimiento / FPS
- En Nothing A065 (o dispositivo equivalente) a 90 Hz: **0 % de frames janky** en expandir/colapsar y
  en Demo en reposo.
- Bajar el coste de render de forma medible: objetivo orientativo `render_thread` P50 **≤ 9–10 ms** y
  mejora de **30–40 %** en `frameDurationCpuMs` del Macrobenchmark.
- Overlay Idle sin animación: **0 redraws periódicos**.
- No empeorar el arranque en frío actual (273,7 ms con Baseline Profile).
- 120 Hz: solo se valora tras optimizar y con datos; no se fuerza si no hay margen o si perjudica la
  batería.

### Batería
- Eliminar los sondeos continuos innecesarios en segundo plano (especialmente los de 500 ms y 15 s).
- Reducir de forma medible despertares/CPU y consumo `%/h` frente a la línea base de la Fase 0.
- Sin trabajo periódico evitable cuando la pantalla está apagada y no hay reproducción/llamada activa.
- Ninguna fuga de corrutinas al reconectar o detener servicios.

### Funcionalidad
- Sin regresiones en Demo, overlay real, ajustes, notificaciones, N2/N3/N16 ni goldens.
- Las animaciones interactivas (morphing, expansión, gestos, efectos de entrada) mantienen refresco
  completo; solo se limita el refresco de animaciones decorativas lentas.

---

## Fase 0 — Instrumentación y línea base

**Objetivo:** medir antes de optimizar y poder comparar cada cambio.

### Tareas
- [ ] Ampliar `:benchmark` (`benchmark/src/main/java/com/floatingisland/benchmark/`):
  - [ ] Mantener `IslandAnimationBenchmark.expandCollapseFrameTiming`.
  - [ ] Añadir escenario **Demo en reposo** (wallpaper + dock sin tocar, 5–10 s).
  - [ ] Añadir escenario **tarjetas animadas** (Carga, Grabación, Música).
  - [ ] Valorar escenario de **Home** (desplazamiento/entrada) si aporta.
- [ ] Ampliar `tools/perf_suite.py` o crear protocolo de batería repetible:
  - [ ] `dumpsys gfxinfo` + `framestats` en Demo, tarjetas y overlay real.
  - [ ] `dumpsys batterystats` antes/después en escenarios fijos:
    - pantalla apagada con overlay Idle;
    - pantalla encendida en launcher con Idle;
    - Carga enchufada;
    - Demo en primer plano;
    - música sonando con pantalla apagada.
  - [ ] Contar frames dibujados en reposo (esperado ~0 si no hay animación).
- [ ] Ejecutar y guardar línea base en `docs/measurements/` (APK `benchmark` + informe).

### Archivos previstos
- `benchmark/src/main/java/com/floatingisland/benchmark/IslandAnimationBenchmark.kt` (o nuevos tests)
- `tools/perf_suite.py` / nuevo script de batería
- `docs/measurements/`

### Criterios de done
- [ ] Escenarios nuevos ejecutables y documentados.
- [ ] Línea base numérica de FPS, jank, render thread, CPU/despertares y batería guardada.
- [ ] Comando de reproducción documentado.

---

## Fase 1 — Demo y wallpaper (N18)

**Objetivo:** reducir el coste continuo del Demo, principal causa del consumo por frame.

### Hallazgos de partida
- `ApricotDuskWallpaper` (`ui/demo/AuroraWallpaper.kt`) redibuja en cada frame, durante 30 s en bucle:
  degradado vertical, 5 degradados radiales grandes, órbitas, arco, **150 círculos de grano estático**
  y viñeta. No se pausa al pasar a segundo plano.
- `ChargingCard` (`ui/island/IslandCards.kt`): ciclo infinito de 14 s que reconstruye 3 `Path` y
  degradados en cada frame.
- `RecordingCard` / `LiveWaveform`, `WaveSlider`, `EqualizerBars`, puntos de grabación y
  `pillContentAnimation`: animaciones infinitas que mantienen activo el render aunque el cambio sea
  lento.
- `DemoState.onTick` actualiza cada segundo todos los elementos, aunque no estén en escena, y el
  `LaunchedEffect` no está atado al ciclo de vida.

### Tareas
- [ ] **Wallpaper:**
  - [ ] Separar capas estáticas (fondo, grano, órbitas, viñeta) de las capas móviles para no redibujar
    lo estático en cada frame.
  - [ ] Animar solo los brillos móviles con refresco reducido (p. ej. 20–30 fps) manteniendo la
    apariencia visual.
  - [ ] Pausar la animación cuando la actividad no esté en primer plano o la pantalla esté apagada.
- [ ] **Animaciones de tarjetas Demo:**
  - [ ] Evitar crear `Brush`, listas de colores y `Path` nuevos en cada frame; reutilizar/cachear.
  - [ ] Limitar el refresco de animaciones decorativas lentas (montañas de carga, pulso de grabación,
    onda del slider, ecualizador, waveform) sin tocar transiciones interactivas.
  - [ ] Pausar animaciones de tarjetas no visibles o con pantalla apagada.
- [ ] **DemoState:**
  - [ ] Tick solo con la app visible (lifecycle).
  - [ ] Evitar enviar `Update` de elementos que no están en escena.
- [ ] Verificar goldens y apariencia; actualizar solo si el cambio visual es intencional.

### Archivos previstos
- `app/src/main/java/com/floatingisland/app/ui/demo/AuroraWallpaper.kt`
- `app/src/main/java/com/floatingisland/app/ui/demo/DemoScreen.kt`
- `app/src/main/java/com/floatingisland/app/demo/DemoState.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandCards.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandComponents.kt`

### Criterios de done
- [ ] Demo en reposo y expandir/colapsar medidos antes/después con mejora clara y 0 % jank a 90 Hz.
- [ ] Sin cambios visuales no intencionados; goldens OK.
- [ ] Animación pausada correctamente en segundo plano/pantalla apagada.
- [ ] Tests unitarios/compilación debug/release OK.

---

## Fase 2 — Overlay real y animaciones de tarjetas

**Objetivo:** reducir el coste continuo del overlay real sin romper el morphing ni la estética.

### Hallazgos de partida
- `ChargingRing` (`ui/island/IslandChargingRing.kt`): animación infinita mientras el móvil está
  enchufado, recreando `Path`, `PathMeasure` y degradados por frame.
- `ChargingCard` (montañas), `WaveSlider`, `EqualizerBars`, `LiveWaveform`, puntos de grabación,
  `LockAlertShimmer` y `pillContentAnimation` (Pulso/Shimmer) mantienen animaciones decorativas.
- `IslandStage` ya evita recomposiciones por frame (lectura en layout/draw/graphicsLayer) y usa dos
  ventanas fijas; debe conservarse esa arquitectura.
- Antes de tocar sombras/glass hay que perfilar con Perfetto para localizar el coste real del morph
  (`shadowElevation`, gradientes de Liquid Glass, etc.).

### Tareas
- [ ] Perfilar el morphing y las tarjetas con Perfetto/simpleperf para priorizar por coste real.
- [ ] **ChargingRing:**
  - [ ] Cachear geometría/medidas y reducir creación de `Path` por frame.
  - [ ] Valorar refresco reducido del brillo decorativo o pararlo cuando no aporte (p. ej. al 100 %).
- [ ] **Animaciones decorativas del overlay:**
  - [ ] Ecualizador, punto de grabación, `WaveSlider`, `LockAlertShimmer` y efectos Pulso/Shimmer:
    refresco decorativo limitado y pausa con pantalla apagada/ventana oculta.
  - [ ] Evitar asignaciones por frame en draw (paths, brushes, listas de colores).
- [ ] Optimizar solo lo que confirme el perfilado (p. ej. sombras/glass) sin alterar el diseño.
- [ ] Comprobar que overlay Idle sin animación no dibuja frames periódicos.

### Archivos previstos
- `app/src/main/java/com/floatingisland/app/ui/island/IslandChargingRing.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandCards.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandComponents.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandPillContent.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandHolePill.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/PillCustomizationRender.kt`
- `app/src/main/java/com/floatingisland/app/ui/island/IslandStage.kt` (solo si el perfil lo justifica)

### Criterios de done
- [ ] Mediciones antes/después de overlay real (Carga, Música, Grabación, Reposo).
- [ ] Sin regresiones en morphing, gestos, stack ni efectos de entrada.
- [ ] Goldens OK; tests y builds debug/release OK.

---

## Fase 3 — Batería, segundo plano y ciclo de vida

**Objetivo:** eliminar trabajo periódico evitable y fugas, manteniendo la funcionalidad en vivo.

### Hallazgos de partida
- `MediaSessionSource` consulta sesiones cada **500 ms** durante toda la vida del proceso (AppGraph
  se inicia en `FloatingIslandApp.onCreate`), incluso en segundo plano/pantalla apagada.
- Tailscale hace sondeo de seguridad cada **2,5 s** si está instalado, aunque la píldora esté apagada.
- Open-Meteo se refresca cada **5/30 min** aunque “Tiempo” esté apagado o el overlay no se use.
- `IslandOverlaySession` actualiza el reloj de Idle cada **15 s** aunque esté oculto.
- `IslandOverlaySession.stop()` no cancela las corrutinas lanzadas con el `scope` de la sesión; al
  reconectar accesibilidad se crea una sesión nueva y las antiguas pueden seguir vivas.
- `IslandAccessibilityService.updateSystemUi()` se ejecuta en cada evento de ventana y construye
  volcados de diagnóstico.

### Tareas
- [ ] **Ciclo de vida de la sesión:**
  - [ ] Asignar un ámbito/lista de jobs propia a `IslandOverlaySession` y cancelarlos en `stop()`.
  - [ ] Añadir test/verificación de reconexión sin corrutinas duplicadas.
- [ ] **Media:**
  - [ ] Sustituir el sondeo de 500 ms por callbacks de sesión/estado cuando sea posible.
  - [ ] Mantener tick de 1 s solo con reproducción activa y consumidor visible; parar con pantalla
    apagada o sin sesión.
  - [ ] Conservar fallbacks de controles (teclas multimedia, vídeo/BUFFERING).
- [ ] **Reloj de Idle:** programar al siguiente minuto, actualizar al mostrar Idle y omitir si está
  oculto/pantalla apagada.
- [ ] **Tailscale:** priorizar `NetworkCallback`; reducir o condicionar el sondeo de seguridad.
- [ ] **Open-Meteo:** refrescar solo si la función está activa y con intervalos/backoff adecuados;
  cancelar al desactivar.
- [ ] **Accesibilidad:** debounce de cambios de ventana y reducir logs de diagnóstico frecuentes.
- [ ] **Arranque:** evitar trabajo innecesario en `Application.onCreate` si el overlay no está activo.
- [ ] Repetir escenarios de batería de la Fase 0 y comparar.

### Archivos previstos
- `app/src/main/java/com/floatingisland/app/events/AppGraph.kt`
- `app/src/main/java/com/floatingisland/app/events/MediaSessionSource.kt`
- `app/src/main/java/com/floatingisland/app/events/WeatherSource.kt`
- `app/src/main/java/com/floatingisland/app/overlay/IslandOverlaySession.kt`
- `app/src/main/java/com/floatingisland/app/overlay/IslandAccessibilityService.kt`
- `tools/perf_suite.py` / script de batería

### Criterios de done
- [ ] Eliminados los sondeos continuos de 500 ms y 15 s en reposo.
- [ ] Sin corrutinas supervivientes tras `stop()` o reconexión del servicio.
- [ ] Reducción medible de CPU/despertares y batería frente a la línea base.
- [ ] Live, notificaciones, llamadas, media, Tailscale, clima y recuperación N3 siguen funcionando.

---

## Fase 4 — Revisión funcional y regresión

**Objetivo:** demostrar que la optimización no rompe nada.

### Tareas
- [ ] **Demo/Lab:** 14 opciones, cola, pila, expandir/colapsar, pulsos, efectos de entrada, hoja de
  ajustes y vista previa.
- [ ] **Overlay real:**
  - [ ] Idle y widgets simultáneos; orden libre N16.
  - [ ] Carga y anillo; Música/ecualizador; Grabación; Volumen; Linterna; Tailscale.
  - [ ] Notificaciones + TTL, cooldown y DND (N2/N8).
  - [ ] Llamadas, bloqueo/desbloqueo, persiana e inmersivo.
  - [ ] Recuperación N3 (reconexión y `am force-stop`), sin duplicados.
- [ ] **Batería:** repetir escenarios fijos y comparar con la línea base.
- [ ] **Tests:** unitarios + goldens; valorar tests nuevos de planificación/gating y ciclo de vida.
- [ ] **Builds:** debug y release firmada.

### Criterios de done
- [ ] Matriz funcional revisada sin regresiones.
- [ ] Tests y goldens OK; builds OK.
- [ ] Informe de comparación antes/después completado.

---

## Fase 5 — Cierre, documentación y decisión 120 Hz

### Tareas
- [ ] Regenerar Baseline Profile de clases si aparecen clases nuevas
  (`python tools/generate_baseline_profile.py`).
- [ ] Actualizar `docs/measurements/` con los resultados finales.
- [ ] Actualizar `docs/MOTION_SPEC.md`, `docs/ITERATION_LOG.md` y `workflow_state.md`.
- [ ] Evaluar 120 Hz con datos: decidir si se mantiene el refresco del sistema (90 Hz) o si se
  solicita 120 Hz solo durante animaciones, con impacto en batería medido.
- [ ] Documentar decisiones y limitaciones (p. ej. si falta dispositivo físico para validar).

### Criterios de done
- [ ] Documentación actualizada con cifras finales y decisiones.
- [ ] Release/debug finales compilados y verificados.

---

## Riesgos y decisiones pendientes

- **Refresco reducido:** aplicarlo solo a animaciones decorativas lentas; transiciones interactivas y
  morphing a refresco completo. Verificar que no cambie la apariencia ni rompa goldens.
- **Media por callbacks:** probar sesiones de vídeo/sin metadatos y fallbacks de controles.
- **Batería real:** las cifras finales requieren dispositivo físico (Nothing A065 o equivalente); en
  emulador solo se puede comparar de forma relativa.
- **120 Hz:** decisión de producto separada tras medir; no forzar si no hay margen o aumenta mucho el
  consumo.
- **N19 (BaselineProfile method-level):** sigue aparte porque depende de entorno userdebug/rooteado;
  aquí solo se mantiene actualizado el perfil de clases.
