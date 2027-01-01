# Rendimiento en emulador — P5.1

Generado por `tools/perf_suite.py` el 2027-01-01 14:33:01. Todos los valores son medidos con `adb`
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
| Tamaño APK | 2 286 932 B (2.29 MB) |
| `assets/dexopt/baseline.prof` | 4 329 B |
| Clases en `baseline-prof.txt` | 93 |
| `profileinstaller` | 1.4.0 |

## Arranque en frío (`am start -W`)

| Ejecución | Status | LaunchState | TotalTime (ms) | WaitTime (ms) |
|---|---|---|---|---|
| 1 | ok | COLD | 1529 | 1534 |
| 2 | ok | COLD | 1520 | 1522 |
| 3 | ok | COLD | 1528 | 1532 |
| **Mediana** | | | **1528** | **1532** |

## Frames durante la animación (expandir / colapsar)

- 6 ciclos (12 toggles) con el botón
  `Expand / Collapse` de la pestaña Demo, ~0.95 s entre toggles, tras 6 s de asentamiento.
- Frames observados: **234** · refresco del display:
  **~60.0 Hz** (intervalo de vsync en `FrameInterval`).
- `framestats` es un buffer circular: expone los últimos **120** frames con
  timestamps (`--cycles` mayor no aumenta la muestra por frame, sí el resumen de `gfxinfo`).

**Resumen de `dumpsys gfxinfo`**

| Métrica | Valor |
|---|---|
| Total frames rendered | 234 |
| Janky frames | 222 |
| Janky frames (%) | 94.87 |
| 50th percentile (ms) | 105 |
| 90th percentile (ms) | 133 |
| 95th percentile (ms) | 150 |
| 99th percentile (ms) | 400 |
| Missed Vsync | 157 |
| Slow UI thread | 103 |
| Slow issue draw commands | 222 |
| Frame deadline missed | 222 |

**Percentiles calculados desde `framestats`** (`total = FrameCompleted − IntendedVsync`,
`ui = SyncQueued − IntendedVsync`, `render = FrameCompleted − SyncQueued`)

| Serie | n | Media (ms) | p50 | p90 | p95 | p99 | Máx | > 16,7 ms | > 33,3 ms |
|---|---|---|---|---|---|---|---|---|---|
| total | 119 | 134.71 | 167.28 | 186.0 | 199.6 | 201.6 | 202.5 | 100.0 % | 100.0 % |
| ui thread | 119 | 36.21 | 46.20 | 58.3 | 60.6 | 65.3 | 72.7 | 73.9 % | 62.2 % |
| render thread | 119 | 98.50 | 118.42 | 132.9 | 139.8 | 147.2 | 150.5 | 100.0 % | 97.5 % |

## Transición grabada con `screenrecord`

| Métrica | Valor |
|---|---|
| Resolución de grabación | 540x960 |
| FPS reportados por el contenedor | 17.94 |
| Frames decodificados | 161 |
| Duración | 8.97 s |
| Frames con cápsula detectada | 161 / 161 |
| Bounding box final (x, y, w, h) | [203, 18, 134, 51] |
| Pico ancho / alto | 516 px / 337 px |

Artefactos: `docs/measurements/transition_perf_emulator_after.csv` (medidas por frame),
`transition_perf_emulator_after_sheet.jpg` (hoja de contacto) y `transition_perf_emulator_after.log`.

## Lectura y limitaciones

- El emulador `opentv_phone` no tiene aceleración GPU por hardware (render por software del host) y
  corre a 60 Hz: durante las animaciones el frame total medio es de **134.7 ms** (p50 167.3 ms, p99 201.6 ms) con el 100.0 % de frames por encima
  de 16,7 ms. Son cifras del emulador, útiles como **línea base comparable** entre rondas, no como
  validación de 60/120 fps en hardware.
- El coste se reparte entre hilo de UI y render thread; `total` incluye la espera de buffer/GPU del
  host, por lo que en un dispositivo físico con GPU los percentiles serán mucho menores.
- **P5.2 (pendiente):** Macrobenchmark oficial (`androidx.benchmark.macro` con `StartupTimingMetric`/
  `FrameTimingMetric` + `BaselineProfileRule`), medición de 60/120 fps y plegables en dispositivo
  físico. En este emulador user-build no se puede generar un perfil a nivel de método con
  `BaselineProfileRule` (requiere imagen AOSP/root o un dispositivo físico).
- El Baseline Profile empaquetado (`assets/dexopt/baseline.prof`, 4329 B) contiene reglas a nivel de clase para las 93
  clases Kotlin de `:app` y `:island-core` (generado por `tools/generate_baseline_profile.py`);
  `profileinstaller` lo instala al arrancar.

## Reproducir

```powershell
.\gradlew.bat :app:assembleBenchmark
python tools\generate_baseline_profile.py   # solo si cambian fuentes
python tools\perf_suite.py                 # instala app-benchmark.apk y regenera este informe
python tools\frame_stats.py docs\measurements\perf_gfxinfo_raw.txt
```
