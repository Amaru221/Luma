# Rendimiento en emulador — P5.1

Generado por `tools/perf_suite.py` el 2026-12-24 00:10:23. Todos los valores son medidos con `adb`
sobre el build `benchmark` (R8, no debuggable, firmado con la clave de debug).

## Entorno

| Campo | Valor |
|---|---|
| Dispositivo | sdk_gphone64_x86_64 (`emu64xa`) |
| Android | 14 (API 34) |
| Build | user / release-keys |
| Hardware | ranchu · emulador QEMU (GPU por software) |
| Pantalla | 1080x1920 |
| Densidad | 480 |
| GPU del host | emulation |

## Build medido

| Campo | Valor |
|---|---|
| APK | `app-benchmark.apk` |
| Tamaño APK | 1 629 808 B (1.63 MB) |
| `assets/dexopt/baseline.prof` | 3 548 B |
| Clases en `baseline-prof.txt` | 93 |
| `profileinstaller` | 1.4.0 |

## Arranque en frío (`am start -W`)

| Ejecución | Status | LaunchState | TotalTime (ms) | WaitTime (ms) |
|---|---|---|---|---|
| 1 | ok | COLD | 1405 | 1408 |
| 2 | ok | COLD | 1352 | 1356 |
| 3 | ok | COLD | 1354 | 1358 |
| **Mediana** | | | **1354** | **1358** |

## Frames durante la animación (expandir / colapsar)

- 6 ciclos (12 toggles) con el botón
  `Expand / Collapse` de la pestaña Demo, ~0.95 s entre toggles, tras 6 s de asentamiento.
- Frames observados: **291** · refresco del display:
  **~60.0 Hz** (intervalo de vsync en `FrameInterval`).
- `framestats` es un buffer circular: expone los últimos **120** frames con
  timestamps (`--cycles` mayor no aumenta la muestra por frame, sí el resumen de `gfxinfo`).

**Resumen de `dumpsys gfxinfo`**

| Métrica | Valor |
|---|---|
| Total frames rendered | 291 |
| Janky frames | 273 |
| Janky frames (%) | 93.81 |
| 50th percentile (ms) | 89 |
| 90th percentile (ms) | 113 |
| 95th percentile (ms) | 117 |
| 99th percentile (ms) | 650 |
| Missed Vsync | 269 |
| Slow UI thread | 194 |
| Slow issue draw commands | 273 |
| Frame deadline missed | 273 |

**Percentiles calculados desde `framestats`** (`total = FrameCompleted − IntendedVsync`,
`ui = SyncQueued − IntendedVsync`, `render = FrameCompleted − SyncQueued`)

| Serie | n | Media (ms) | p50 | p90 | p95 | p99 | Máx | > 16,7 ms | > 33,3 ms |
|---|---|---|---|---|---|---|---|---|---|
| total | 119 | 126.51 | 124.39 | 151.4 | 155.8 | 163.0 | 163.1 | 100.0 % | 100.0 % |
| ui thread | 119 | 35.83 | 34.79 | 46.3 | 47.2 | 55.8 | 61.8 | 100.0 % | 55.5 % |
| render thread | 119 | 90.68 | 89.83 | 110.5 | 114.8 | 118.8 | 121.5 | 100.0 % | 100.0 % |

## Transición grabada con `screenrecord`

| Métrica | Valor |
|---|---|
| Resolución de grabación | 540x960 |
| FPS reportados por el contenedor | 20.04 |
| Frames decodificados | 181 |
| Duración | 9.03 s |
| Frames con cápsula detectada | 181 / 181 |
| Bounding box final (x, y, w, h) | [195, 18, 150, 51] |
| Pico ancho / alto | 516 px / 306 px |

Artefactos: `docs/measurements/transition_benchmark.csv` (medidas por frame),
`transition_benchmark_sheet.jpg` (hoja de contacto) y `transition_benchmark.log`.

## Lectura y limitaciones

- El emulador `opentv_phone` no tiene aceleración GPU por hardware (render por software del host) y
  corre a 60 Hz: durante las animaciones el frame total medio es de **126.5 ms** (p50 124.4 ms, p99 163.0 ms) con el 100.0 % de frames por encima
  de 16,7 ms. Son cifras del emulador, útiles como **línea base comparable** entre rondas, no como
  validación de 60/120 fps en hardware.
- El coste se reparte entre hilo de UI y render thread; `total` incluye la espera de buffer/GPU del
  host, por lo que en un dispositivo físico con GPU los percentiles serán mucho menores.
- El Baseline Profile empaquetado (`assets/dexopt/baseline.prof`, 3548 B) contiene reglas a nivel de clase para las 93
  clases Kotlin de `:app` y `:island-core` (generado por `tools/generate_baseline_profile.py`);
  `profileinstaller` lo instala al arrancar. La compilación ART real depende del dispositivo (en
  emulador con imagen Play Store el efecto es limitado).
- **P5.2 (pendiente):** Macrobenchmark oficial (`androidx.benchmark.macro` con `StartupTimingMetric`/
  `FrameTimingMetric` + `BaselineProfileRule`), medición de 60/120 fps y plegables en dispositivo
  físico. En este emulador user-build no se puede generar un perfil a nivel de método con
  `BaselineProfileRule` (requiere imagen AOSP/root o un dispositivo físico).

## Reproducir

```powershell
.\gradlew.bat :app:assembleBenchmark
python tools\generate_baseline_profile.py   # solo si cambian fuentes
python tools\perf_suite.py                 # instala app-benchmark.apk y regenera este informe
python tools\frame_stats.py docs\measurements\perf_gfxinfo_raw.txt
```
