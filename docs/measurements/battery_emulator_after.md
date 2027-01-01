# Batería y segundo plano - `emulator_after`

Generado por `tools/battery_suite.py` el 2027-01-01 14:38:11. Paquete `com.floatingisland.app`, escenario de 15 s por prueba.

| Escenario | CPU usuario (s) | CPU kernel (s) | CPU total (s) | Foreground (s) | Power est. (mAh) | Wakeups |
|---|---|---|---|---|---|---|
| `demo_foreground` | 0.634 | 2.0 | 2.634 | 16.0 | 1.1e-07 | - |
| `launcher_idle` | 0.592 | 1.0 | 1.592 | - | 8e-08 | - |
| `screen_off_idle` | 0.0 | 0.0 | 0.0 | 0.0 | 0.0 | - |
| `charging` | 0.0 | 0.0 | 0.0 | 0.0 | 0.0 | - |
| `music_screen_off` | 0.001 | 0.0 | 0.001 | - | - | - |

## Lectura

- `demo_foreground` muestra el coste continuo del Demo (wallpaper + ticker).
- `launcher_idle` y `screen_off_idle` deben acercarse a 0 wakeups cuando no hay overlay ni reproducción activa; `screen_off_idle` es el objetivo clave de la Fase 3.
- `charging` repite el patrón con carga simulada; `music_screen_off` requiere que la sesión de prueba de música esté activa (`Live -> Media test -> Start`) antes de apagar la pantalla.
- Los volcados crudos por escenario están en `battery_emulator_after_demo_foreground.txt`, `battery_emulator_after_launcher_idle.txt`, `battery_emulator_after_screen_off_idle.txt`, `battery_emulator_after_charging.txt`, `battery_emulator_after_music_screen_off.txt`.
- En emulador las cifras son solo relativas; la validación final de batería requiere dispositivo físico (Nothing A065 o equivalente).

## Reproducir

```powershell
python tools\battery_suite.py --label after --duration 60
```
