# Macrobenchmark en dispositivo físico (P5.2)

Medición oficial con **`androidx.benchmark:benchmark-macro-junit4:1.5.0`** sobre el build
`benchmark` de `:app` (R8, no debuggable, `profileable`, firmado con clave debug: `app-benchmark.apk`
1 629 852 B). Módulo `:benchmark` (`com.android.test`, `targetProjectPath = ":app"`).

Datos crudos: [`macrobenchmark_phone.json`](macrobenchmark_phone.json) (salida estándar de
Macrobenchmark, incluidas todas las muestras por frame) y reporte de tests en
`benchmark/build/outputs/androidTest-results/connected/benchmark/`.

## Entorno

| Campo | Valor |
|---|---|
| Dispositivo | Nothing `A065` (`Pong`) — Nothing Phone de hardware real |
| Android | 16 (API 36) · `BQ2A.250721.001-BP2A.250605.031.A3` · build `user` / `release-keys` |
| CPU / RAM | 8 núcleos · máx. 2 995 MHz · 11.8 GB |
| Pantalla | 1080×2412 @ 420 dpi · panel 60/90/120 Hz; refresco activo observado con la app: **90 Hz** (`mActiveRenderFrameRate=90.0`) |
| GPU | Qualcomm Adreno (`ro.hardware.egl=adreno`) |
| Fecha | 2026-12-24 (hora del dispositivo) |

Comando: `$env:ANDROID_SERIAL="215e4698"; .\gradlew.bat :benchmark:connectedBenchmarkAndroidTest`
→ **3 tests, 3 OK** (`Finished 3 tests on A065 - 16`, 3m 04s).

> Nota del bucle: con `benchmark-macro-junit4:1.3.3` los tres tests fallaban en Android 16 con
> `IllegalStateException: Unable to confirm activity launch completion … gfxinfo framestats`. Se
> resolvió subiendo a **1.5.0** (soporte API 36) sin cambiar los tests.

## 1. Arranque en frío — `StartupTimingMetric` (`StartupBenchmark`)

`StartupMode.COLD`, 5 iteraciones, `timeToInitialDisplayMs`:

| Test | Compilación | Mediana | Mín | Máx | Muestras (ms) |
|---|---|---|---|---|---|
| `coldStartupNoCompilation` | `CompilationMode.None()` (solo JIT) | **311.2 ms** | 304.3 | 316.7 | 316.7 · 311.2 · 304.3 · 313.2 · 306.7 |
| `coldStartupBaselineProfile` | `CompilationMode.Partial(BaselineProfileMode.UseIfAvailable, warmup=3)` | **273.7 ms** | 271.6 | 305.9 | 271.7 · 305.9 · 273.7 · 281.6 · 271.6 |

**Diferencia:** el Baseline Profile empaquetado reduce el arranque en frío **−37.6 ms (−12.1 %)** en
la mediana (273.7 vs 311.2 ms). Es la primera medición que demuestra el efecto real del perfil en
hardware (en el emulador el efecto es limitado).

## 2. Animación expandir/colapsar — `FrameTimingMetric` (`IslandAnimationBenchmark`)

`CompilationMode.Partial(BaselineProfileMode.UseIfAvailable, warmup=0)`, `StartupMode.WARM`, 5
iteraciones; en cada una: `setupBlock` lanza la app y espera el botón `Expand`; el bloque medido hace
3 ciclos `Expand` → 650 ms → `Collapse` → 650 ms con taps de UiAutomator sobre el botón localizado por
texto (`By.text("Expand"/"Collapse")`).

| Métrica (agregada de 5 iteraciones, 3 708 frames) | P50 | P90 | P95 | P99 |
|---|---|---|---|---|
| `frameDurationCpuMs` (trabajo CPU por frame) | 13.69 ms | 15.68 ms | 16.57 ms | 18.97 ms |
| `frameOverrunMs` (retraso respecto al deadline) | +6.88 ms | +7.37 ms | +7.58 ms | +9.79 ms |
| `frameCount` (frames por iteración) | 680 | — | — | — (mín 643 · máx 894) |

**Lectura:** con el instrumentado (UiAutomator + trazas de Perfetto), todos los frames superan su
deadline (overrun positivo): a 120 Hz el presupuesto es 8,33 ms y el coste CPU mediano es 13,7 ms →
el escenario medido **no sostiene 120 fps**. En cambio, la medición cruzada con taps `adb input`
(`perf_phone.md`) muestra la app a **90 Hz** con **4 frames janky de 1 153 (0,35 %)** y 0 vsync
perdidos: el sistema operativo mantiene la app en modo 90 Hz y ahí sí se sostiene el refresco.
La diferencia entre ambas mediciones (sobrecoste de UiAutomator/accesibilidad y trazas, y política de
refresco) queda anotada como punto abierto **N18**; el trabajo pesado continuo del Demo es el
wallpaper animado a pantalla completa + waveform/equalizer (`ApricotDuskWallpaper`,
`LiveWaveform`).

## 3. Pendiente / limitación de entorno

- **`BaselineProfileRule` (perfil a nivel de método):** no ejecutable en este teléfono (`user`,
  `release-keys`, sin root: `adb root` → `adbd cannot run as root in production builds`) ni en el
  emulador Play Store. Requiere dispositivo rooteado/userdebug o Gradle Managed Device con imagen
  AOSP. El baseline profile actual es a nivel de clase (`app/src/main/baseline-prof.txt`, 93 reglas).
- **120 Hz:** el panel soporta 120 Hz y el launcher lo usa, pero con la app en primer plano
  `dumpsys display` reporta `mDisplayModeSpecs … render: (0.0 90.0)` / `mActiveRenderFrameRate=90.0`.
  No se fuerza el modo del sistema desde la app.
- **Plegables:** sin dispositivo plegable disponible; pendiente en N17.

## Reproducir

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_SERIAL = "215e4698"   # teléfono físico; omitir o usar emulator-5554 para el emulador
.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
# salida: benchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/A065 - 16/
#   com.floatingisland.benchmark-benchmarkData.json  (+ perfetto-traces por iteración)
```
