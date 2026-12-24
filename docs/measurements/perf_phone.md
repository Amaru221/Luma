# Rendimiento en dispositivo físico — P5.2

Generado por `tools/perf_suite.py` el 2026-12-24 00:25:16. Todos los valores son medidos con `adb`
sobre el build `benchmark` (R8, no debuggable, firmado con la clave de debug).

## Entorno

| Campo | Valor |
|---|---|
| Dispositivo | A065 (`Pong`) |
| Android | 16 (API 36) |
| Build | user / release-keys |
| Hardware | qcom |
| Pantalla | 1080x2412 |
| Densidad | 420 |
| GPU del host | adreno |

## Build medido

| Campo | Valor |
|---|---|
| APK | `app-benchmark.apk` |
| Tamaño APK | 1 629 852 B (1.63 MB) |
| `assets/dexopt/baseline.prof` | 3 548 B |
| Clases en `baseline-prof.txt` | 93 |
| `profileinstaller` | 1.4.0 |

## Arranque en frío (`am start -W`)

| Ejecución | Status | LaunchState | TotalTime (ms) | WaitTime (ms) |
|---|---|---|---|---|
| 1 | ok | COLD | 173 | 175 |
| 2 | ok | COLD | 171 | 173 |
| 3 | ok | COLD | 165 | 167 |
| **Mediana** | | | **171** | **173** |

## Frames durante la animación (expandir / colapsar)

- 6 ciclos (12 toggles) con el botón
  `Expand / Collapse` de la pestaña Demo, ~0.95 s entre toggles, tras 6 s de asentamiento.
- Frames observados: **1153** · refresco del display:
  **~89.8 Hz** (intervalo de vsync en `FrameInterval`).
- `framestats` es un buffer circular: expone los últimos **120** frames con
  timestamps (`--cycles` mayor no aumenta la muestra por frame, sí el resumen de `gfxinfo`).

**Resumen de `dumpsys gfxinfo`**

| Métrica | Valor |
|---|---|
| Total frames rendered | 1153 |
| Janky frames | 4 |
| Janky frames (%) | 0.35 |
| 50th percentile (ms) | 18 |
| 90th percentile (ms) | 20 |
| 95th percentile (ms) | 21 |
| 99th percentile (ms) | 25 |
| Missed Vsync | 0 |
| Slow UI thread | 1 |
| Slow issue draw commands | 3 |
| Frame deadline missed | 4 |

**Percentiles calculados desde `framestats`** (`total = FrameCompleted − IntendedVsync`,
`ui = SyncQueued − IntendedVsync`, `render = FrameCompleted − SyncQueued`)

| Serie | n | Media (ms) | p50 | p90 | p95 | p99 | Máx | > 16,7 ms | > 33,3 ms |
|---|---|---|---|---|---|---|---|---|---|
| total | 118 | 18.39 | 17.74 | 21.1 | 21.5 | 22.3 | 23.8 | 87.3 % | 0.0 % |
| ui thread | 118 | 3.08 | 2.75 | 3.9 | 4.1 | 10.2 | 10.6 | 0.0 % | 0.0 % |
| render thread | 118 | 15.31 | 15.17 | 17.3 | 18.4 | 20.7 | 21.2 | 27.1 % | 0.0 % |

## Transición grabada con `screenrecord`

| Métrica | Valor |
|---|---|
| Resolución de grabación | 540x1206 |
| FPS reportados por el contenedor | 89.8 |
| Frames decodificados | 806 |
| Duración | 8.98 s |
| Frames con cápsula detectada | 806 / 806 |
| Bounding box final (x, y, w, h) | [205, 16, 131, 44] |
| Pico ancho / alto | 524 px / 270 px |

Artefactos: `docs/measurements/transition_perf_phone.csv` (medidas por frame),
`transition_perf_phone_sheet.jpg` (hoja de contacto) y `transition_perf_phone.log`.

## Lectura y limitaciones

- Dispositivo físico con GPU real; intervalo de frame observado en `framestats`: ~89.8 Hz (11.14 ms). Durante las animaciones el frame total medio es **18.4 ms** (p50 17.7 ms, p99 22.3 ms, máx 23.8 ms) con el 87.3 % por encima de 16,7 ms y el 0.0 % por encima de 33,3 ms.
- El coste se reparte entre hilo de UI (p50 2.75 ms) y render thread (p50 15.17 ms). `total` incluye la espera de buffer/GPU; el presupuesto por frame es 16,67 ms a 60 Hz, 11,11 ms a 90 Hz y 8,33 ms a 120 Hz (ver el refresco activo arriba).
- La medición oficial con Macrobenchmark (`StartupTimingMetric` + `FrameTimingMetric`, `androidx.benchmark:benchmark-macro-junit4:1.5.0`) está en `docs/measurements/macrobenchmark_phone.md`; `BaselineProfileRule` (perfil a nivel de método) sigue pendiente porque requiere un dispositivo rooteado/AOSP (este teléfono es `user`/release-keys).
- El Baseline Profile empaquetado (`assets/dexopt/baseline.prof`, 3548 B) contiene reglas a nivel de clase para las 93
  clases Kotlin de `:app` y `:island-core` (generado por `tools/generate_baseline_profile.py`);
  `profileinstaller` lo instala al arrancar.

## Reproducir

```powershell
.\gradlew.bat :app:assembleBenchmark
python tools\generate_baseline_profile.py   # solo si cambian fuentes
python tools\perf_suite.py                 # instala app-benchmark.apk y regenera este informe
python tools\frame_stats.py docs\measurements\perf_gfxinfo_raw.txt
```
