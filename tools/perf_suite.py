#!/usr/bin/env python3
"""
P5.1 performance suite for Floating Island (emulator-friendly).

Measures the release-like `benchmark` build (R8, non-debuggable, debug-signed) through adb:
  1. Cold start (`am start -W`, N runs, median TotalTime/WaitTime).
  2. Frame timing (`dumpsys gfxinfo <pkg> framestats`) while toggling the island expand/collapse
     animation through the Demo tab `Expand / Collapse` button (default cycles=6).
  3. Screen recording of one expand/collapse transition (`screenrecord`) analysed with
     tools/analyze_transition.py (bounding box per frame + contact sheet).

Writes docs/measurements/perf_emulator.json, perf_emulator.md, transition_benchmark.csv,
transition_benchmark.log and transition_benchmark_sheet.jpg. See docs/ITERATION_LOG.md round 13.

Usage:
    python tools/perf_suite.py
    python tools/perf_suite.py --cycles 6 --cold-runs 3
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import statistics
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TOOLS = Path(__file__).resolve().parent
sys.path.insert(0, str(TOOLS))
import frame_stats  # noqa: E402

PACKAGE = "com.floatingisland.app"
ACTIVITY = ".MainActivity"
# Demo tab dock button centre on the 1080x1920 emulator (see docs/screenshots/01_demo_ready.png).
EXPAND_BUTTON = (223, 1609)


class Adb:
    def __init__(self, path: str, serial: str | None = None, verbose: bool = True):
        self.path = path
        self.serial = serial
        self.verbose = verbose

    def run(self, *args: str, timeout: float = 90.0, check: bool = False) -> str:
        cmd = [self.path] + (["-s", self.serial] if self.serial else []) + list(args)
        if self.verbose:
            shown = " ".join(args)
            print(f"  $ adb {shown[:150]}")
        proc = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
        output = (proc.stdout or "") + (proc.stderr or "")
        if check and proc.returncode != 0:
            raise RuntimeError(f"adb {' '.join(args)} failed ({proc.returncode}): {output.strip()}")
        return output

    def shell(self, command: str, timeout: float = 90.0) -> str:
        return self.run("shell", command, timeout=timeout)

    def tap(self, point: tuple[int, int]) -> None:
        self.shell(f"input tap {point[0]} {point[1]}")

    def tap_async(self, point: tuple[int, int]) -> subprocess.Popen:
        cmd = [self.path] + (["-s", self.serial] if self.serial else []) + [
            "shell", "input", "tap", str(point[0]), str(point[1]),
        ]
        return subprocess.Popen(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def parse_cold_start(output: str) -> dict:
    result: dict = {}
    for key in ("Status", "LaunchState", "Activity"):
        match = re.search(rf"^{key}:\s*(.+)$", output, re.MULTILINE)
        if match:
            result[key.lower()] = match.group(1).strip()
    for key in ("TotalTime", "WaitTime"):
        match = re.search(rf"^{key}:\s*(\d+)", output, re.MULTILINE)
        if match:
            result[key.lower() + "_ms"] = int(match.group(1))
    return result


def _ui_xml(adb: Adb):
    adb.shell("uiautomator dump /sdcard/luma_ui.xml")
    raw = adb.shell("cat /sdcard/luma_ui.xml")
    try:
        return ET.fromstring(raw)
    except ET.ParseError:
        return None


def _find_center(root, texts: list[str]):
    if root is None:
        return None
    for node in root.iter("node"):
        if node.attrib.get("text") in texts:
            match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
            if match:
                x1, y1, x2, y2 = (int(v) for v in match.groups())
                return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def dismiss_onboarding(adb: Adb, timeout_s: float = 12.0) -> None:
    deadline = time.time() + timeout_s
    while time.time() < deadline:
        root = _ui_xml(adb)
        center = _find_center(root, ["Skip", "Omitir", "Passer", "Pular"])
        if center:
            adb.tap(center)
            time.sleep(1.2)
            return
        time.sleep(0.4)


def open_demo(adb: Adb, timeout_s: float = 90.0) -> tuple[int, int]:
    """Opens the Demo screen from Home (scrolls to the entry card) and returns the Expand button."""
    deadline = time.time() + timeout_s
    check = True
    while time.time() < deadline:
        if check:
            root = _ui_xml(adb)
            expand = _find_center(root, ["Expand", "Show"])
            if expand and _find_center(root, ["Pulse"]):
                return expand
            entry = _find_center(root, [
                "Abrir pantalla de pruebas",
                "Open testing screen",
                "Ouvrir l'écran de test",
                "Abrir tela de testes",
            ])
            if entry:
                adb.tap(entry)
                time.sleep(1.6)
                check = True
                continue
        # Slow long drag (no fling momentum) across the long Home page; dump every few drags
        # because uiautomator dump is slower than the scroll itself.
        adb.shell("input swipe 540 1500 540 600 700")
        time.sleep(0.25)
        check = not check
    root = _ui_xml(adb)
    expand = _find_center(root, ["Expand", "Show"])
    if expand:
        return expand
    raise RuntimeError("Could not open the Demo screen (entry card not found)")


def parse_transition_log(log: str) -> dict:
    info: dict = {}
    match = re.search(r"fps=([\d.]+)\s+frames=(\d+)\s+size=(\d+)x(\d+)", log)
    if match:
        info["reported_fps"] = float(match.group(1))
        info["frames"] = int(match.group(2))
        info["size"] = f"{match.group(3)}x{match.group(4)}"
    match = re.search(r"detected in (\d+)/(\d+) frames; final box x=(-?\d+) y=(-?\d+) w=(-?\d+) h=(-?\d+)", log)
    if match:
        info["detected_frames"] = int(match.group(1))
        info["total_frames"] = int(match.group(2))
        info["final_box"] = [int(match.group(i)) for i in range(3, 7)]
    match = re.search(r"peak width=(\d+)px .*?peak height=(\d+)px", log)
    if match:
        info["peak_width_px"] = int(match.group(1))
        info["peak_height_px"] = int(match.group(2))
    if "reported_fps" in info and info["reported_fps"] > 0:
        info["duration_s"] = round(info.get("frames", 0) / info["reported_fps"], 2)
    return info


def fmt(value, digits: int = 2) -> str:
    if value is None:
        return "—"
    if isinstance(value, float):
        return f"{value:.{digits}f}"
    return str(value)


def build_markdown(data: dict) -> str:
    env = data["environment"]
    build = data["build"]
    cold = data["cold_start"]
    frames = data["frames"]
    trans = data["transition"]
    total = frames["frames"].get("total", {})
    ui = frames["frames"].get("ui_thread", {})
    render = frames["frames"].get("render_thread", {})
    summary = frames["summary"]

    lines: list[str] = []
    add = lines.append
    title = "# Rendimiento en emulador — P5.1" if "emulador" in env.get("Hardware", "") \
        else "# Rendimiento en dispositivo físico — P5.2"
    add(title)
    add("")
    add(f"Generado por `tools/perf_suite.py` el {data['generated_at']}. Todos los valores son medidos con `adb`")
    add("sobre el build `benchmark` (R8, no debuggable, firmado con la clave de debug).")
    add("")
    add("## Entorno")
    add("")
    add("| Campo | Valor |")
    add("|---|---|")
    for label, value in env.items():
        add(f"| {label} | {value} |")
    add("")
    add("## Build medido")
    add("")
    add("| Campo | Valor |")
    add("|---|---|")
    add(f"| APK | `{build['apk']}` |")
    add(f"| Tamaño APK | {build['apk_size_bytes']:,} B ({build['apk_size_bytes'] / 1_000_000:.2f} MB) |".replace(",", " "))
    add(f"| `assets/dexopt/baseline.prof` | {build['baseline_prof_bytes']:,} B |".replace(",", " "))
    add(f"| Clases en `baseline-prof.txt` | {build['baseline_profile_rules']} |")
    add(f"| `profileinstaller` | {build['profileinstaller']} |")
    add("")
    add("## Arranque en frío (`am start -W`)")
    add("")
    add("| Ejecución | Status | LaunchState | TotalTime (ms) | WaitTime (ms) |")
    add("|---|---|---|---|---|")
    for i, run in enumerate(cold["runs"], start=1):
        add(
            f"| {i} | {run.get('status', '—')} | {run.get('launchstate', '—')} | "
            f"{run.get('totaltime_ms', '—')} | {run.get('waittime_ms', '—')} |"
        )
    add(f"| **Mediana** | | | **{cold['median_total_ms']}** | **{cold['median_wait_ms']}** |")
    add("")
    add("## Frames durante la animación (expandir / colapsar)")
    add("")
    add(f"- {data['config']['cycles']} ciclos ({data['config']['cycles'] * 2} toggles) con el botón")
    add("  `Expand / Collapse` de la pestaña Demo, ~0.95 s entre toggles, tras 6 s de asentamiento.")
    add(f"- Frames observados: **{summary.get('total_frames', frames['frames']['rows'])}** · refresco del display:")
    add(f"  **~{frames['frames'].get('refresh_hz', '—')} Hz** (intervalo de vsync en `FrameInterval`).")
    add(f"- `framestats` es un buffer circular: expone los últimos **{frames['frames']['rows']}** frames con")
    add("  timestamps (`--cycles` mayor no aumenta la muestra por frame, sí el resumen de `gfxinfo`).")
    add("")
    add("**Resumen de `dumpsys gfxinfo`**")
    add("")
    add("| Métrica | Valor |")
    add("|---|---|")
    for label, key in (
        ("Total frames rendered", "total_frames"),
        ("Janky frames", "janky_frames"),
        ("Janky frames (%)", "janky_frames_pct"),
        ("50th percentile (ms)", "p50_ms"),
        ("90th percentile (ms)", "p90_ms"),
        ("95th percentile (ms)", "p95_ms"),
        ("99th percentile (ms)", "p99_ms"),
        ("Missed Vsync", "missed_vsync"),
        ("Slow UI thread", "slow_ui_thread"),
        ("Slow issue draw commands", "slow_draw_commands"),
        ("Frame deadline missed", "frame_deadline_missed"),
    ):
        if key in summary:
            add(f"| {label} | {summary[key]} |")
    add("")
    add("**Percentiles calculados desde `framestats`** (`total = FrameCompleted − IntendedVsync`,")
    add("`ui = SyncQueued − IntendedVsync`, `render = FrameCompleted − SyncQueued`)")
    add("")
    add("| Serie | n | Media (ms) | p50 | p90 | p95 | p99 | Máx | > 16,7 ms | > 33,3 ms |")
    add("|---|---|---|---|---|---|---|---|---|---|")
    for label, stats in (("total", total), ("ui thread", ui), ("render thread", render)):
        if stats.get("count"):
            add(
                f"| {label} | {stats['count']} | {fmt(stats['mean_ms'])} | {fmt(stats['p50_ms'])} | "
                f"{fmt(stats['p90_ms'], 1)} | {fmt(stats['p95_ms'], 1)} | {fmt(stats['p99_ms'], 1)} | "
                f"{fmt(stats['max_ms'], 1)} | {fmt(stats['over_16_7_pct'], 1)} % | {fmt(stats['over_33_3_pct'], 1)} % |"
            )
    add("")
    add("## Transición grabada con `screenrecord`")
    add("")
    if trans.get("ok"):
        add("| Métrica | Valor |")
        add("|---|---|")
        add(f"| Resolución de grabación | {trans.get('size', '—')} |")
        add(f"| FPS reportados por el contenedor | {trans.get('reported_fps', '—')} |")
        add(f"| Frames decodificados | {trans.get('frames', '—')} |")
        add(f"| Duración | {trans.get('duration_s', '—')} s |")
        add(f"| Frames con cápsula detectada | {trans.get('detected_frames', '—')} / {trans.get('total_frames', '—')} |")
        add(f"| Bounding box final (x, y, w, h) | {trans.get('final_box', '—')} |")
        add(f"| Pico ancho / alto | {trans.get('peak_width_px', '—')} px / {trans.get('peak_height_px', '—')} px |")
        add("")
        add(f"Artefactos: `docs/measurements/{data['artifacts']['transition_prefix']}.csv` (medidas por frame),")
        add(f"`{data['artifacts']['transition_prefix']}_sheet.jpg` (hoja de contacto) y `{data['artifacts']['transition_prefix']}.log`.")
    else:
        add(f"Grabación/analisis no disponible: {trans.get('error', 'error desconocido')}")
    add("")
    add("## Lectura y limitaciones")
    add("")
    is_emulator = "emulador" in env.get("Hardware", "")
    if is_emulator:
        add("- El emulador `opentv_phone` no tiene aceleración GPU por hardware (render por software del host) y")
        add("  corre a 60 Hz: durante las animaciones el frame total medio es de "
            f"**{fmt(total.get('mean_ms'), 1)} ms** (p50 {fmt(total.get('p50_ms'), 1)} ms, p99 "
            f"{fmt(total.get('p99_ms'), 1)} ms) con el {fmt(total.get('over_16_7_pct'), 1)} % de frames por encima")
        add("  de 16,7 ms. Son cifras del emulador, útiles como **línea base comparable** entre rondas, no como")
        add("  validación de 60/120 fps en hardware.")
        add("- El coste se reparte entre hilo de UI y render thread; `total` incluye la espera de buffer/GPU del")
        add("  host, por lo que en un dispositivo físico con GPU los percentiles serán mucho menores.")
        add("- **P5.2 (pendiente):** Macrobenchmark oficial (`androidx.benchmark.macro` con `StartupTimingMetric`/")
        add("  `FrameTimingMetric` + `BaselineProfileRule`), medición de 60/120 fps y plegables en dispositivo")
        add("  físico. En este emulador user-build no se puede generar un perfil a nivel de método con")
        add("  `BaselineProfileRule` (requiere imagen AOSP/root o un dispositivo físico).")
    else:
        refresh = frames["frames"].get("refresh_hz", "—")
        interval_ms = round(1000.0 / refresh, 2) if isinstance(refresh, (int, float)) and refresh else "—"
        add(f"- Dispositivo físico con GPU real; intervalo de frame observado en `framestats`: ~{refresh} Hz "
            f"({interval_ms} ms). Durante las animaciones el frame total medio es **{fmt(total.get('mean_ms'), 1)} ms** "
            f"(p50 {fmt(total.get('p50_ms'), 1)} ms, p99 {fmt(total.get('p99_ms'), 1)} ms, máx {fmt(total.get('max_ms'), 1)} ms) "
            f"con el {fmt(total.get('over_16_7_pct'), 1)} % por encima de 16,7 ms y el "
            f"{fmt(total.get('over_33_3_pct'), 1)} % por encima de 33,3 ms.")
        add("- El coste se reparte entre hilo de UI (p50 "
            f"{fmt(ui.get('p50_ms'), 2)} ms) y render thread (p50 {fmt(render.get('p50_ms'), 2)} ms). "
            "`total` incluye la espera de buffer/GPU; el presupuesto por frame es 16,67 ms a 60 Hz, "
            "11,11 ms a 90 Hz y 8,33 ms a 120 Hz (ver el refresco activo arriba).")
        add("- La medición oficial con Macrobenchmark (`StartupTimingMetric` + `FrameTimingMetric`, "
            "`androidx.benchmark:benchmark-macro-junit4:1.5.0`) está en "
            "`docs/measurements/macrobenchmark_phone.md`; `BaselineProfileRule` (perfil a nivel de método) sigue "
            "pendiente porque requiere un dispositivo rooteado/AOSP (este teléfono es `user`/release-keys).")
    add("- El Baseline Profile empaquetado (`assets/dexopt/baseline.prof`, "
        f"{build['baseline_prof_bytes']} B) contiene reglas a nivel de clase para las {build['baseline_profile_rules']}")
    add("  clases Kotlin de `:app` y `:island-core` (generado por `tools/generate_baseline_profile.py`);")
    add("  `profileinstaller` lo instala al arrancar.")
    add("")
    add("## Reproducir")
    add("")
    add("```powershell")
    add(".\\gradlew.bat :app:assembleBenchmark")
    add("python tools\\generate_baseline_profile.py   # solo si cambian fuentes")
    add("python tools\\perf_suite.py                 # instala app-benchmark.apk y regenera este informe")
    add("python tools\\frame_stats.py docs\\measurements\\perf_gfxinfo_raw.txt")
    add("```")
    add("")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--adb", default="adb", help="Path to adb (default: adb in PATH)")
    parser.add_argument("--serial", default=None, help="adb serial (optional)")
    parser.add_argument("--apk", default=str(ROOT / "app" / "build" / "outputs" / "apk" / "benchmark" / "app-benchmark.apk"))
    parser.add_argument("--out-dir", default=str(ROOT / "docs" / "measurements"))
    parser.add_argument("--cycles", type=int, default=6)
    parser.add_argument("--cold-runs", type=int, default=3)
    parser.add_argument("--expand-button", default="223,1609",
                        help="x,y of the Demo Expand/Collapse button (default: 1080x1920 emulator = 223,1609)")
    parser.add_argument("--name", default="perf_emulator",
                        help="Report base name (default: perf_emulator -> perf_emulator.md/.json)")
    parser.add_argument("--skip-rotation-lock", action="store_true",
                        help="Do not touch accelerometer_rotation/user_rotation (use on a personal phone)")
    parser.add_argument("--record-size", default="auto",
                        help="screenrecord size WxH (default: auto = half of the physical display)")
    parser.add_argument("--skip-screenrecord", action="store_true")
    parser.add_argument("--quiet", action="store_true")
    args = parser.parse_args()

    adb = Adb(args.adb, args.serial, verbose=not args.quiet)
    expand_button = tuple(int(v) for v in args.expand_button.split(","))  # type: ignore[assignment]
    apk = Path(args.apk).resolve()
    out_dir = Path(args.out_dir).resolve()
    out_dir.mkdir(parents=True, exist_ok=True)
    if not apk.exists():
        sys.exit(f"APK not found: {apk} (run :app:assembleBenchmark first)")

    print("[1/6] Instalando build benchmark")
    adb.run("uninstall", PACKAGE)
    install_out = adb.run("install", str(apk), timeout=180)
    if "Success" not in install_out:
        sys.exit(f"adb install failed: {install_out.strip()}")
    adb.shell("svc power stayon true")
    adb.shell("input keyevent KEYCODE_WAKEUP")
    adb.shell("wm dismiss-keyguard")
    if not args.skip_rotation_lock:
        adb.shell("settings put system accelerometer_rotation 0")
        adb.shell("settings put system user_rotation 0")
    wm_size_out = adb.shell("wm size")
    size_match = re.search(r"Physical size:\s*(\d+)x(\d+)", wm_size_out)
    if args.record_size == "auto":
        if size_match:
            rec_w = (int(size_match.group(1)) // 2) // 2 * 2
            rec_h = (int(size_match.group(2)) // 2) // 2 * 2
            record_size = f"{rec_w}x{rec_h}"
        else:
            record_size = "540x960"
    else:
        record_size = args.record_size
    time.sleep(1.0)

    def start_app(wait: float = 6.0) -> None:
        adb.shell(f"am start -n {PACKAGE}/{ACTIVITY}")
        time.sleep(wait)

    print("[2/6] Warm-up (instala baseline profile y asienta el proceso)")
    start_app(9.0)
    dismiss_onboarding(adb)
    adb.shell(f"am force-stop {PACKAGE}")
    time.sleep(2.0)

    print(f"[3/6] Arranques en frío x{args.cold_runs}")
    cold_runs = []
    for i in range(args.cold_runs):
        adb.shell(f"am force-stop {PACKAGE}")
        time.sleep(1.5)
        output = adb.shell(f"am start -W -n {PACKAGE}/{ACTIVITY}", timeout=60)
        parsed = parse_cold_start(output)
        if "totaltime_ms" not in parsed:
            print(output)
            sys.exit("Could not parse am start -W output")
        cold_runs.append(parsed)
        print(f"  run {i + 1}: TotalTime={parsed['totaltime_ms']} ms WaitTime={parsed.get('waittime_ms')} ms ({parsed.get('launchstate')})")
        time.sleep(2.5)
    cold = {
        "runs": cold_runs,
        "median_total_ms": int(statistics.median([r["totaltime_ms"] for r in cold_runs])),
        "median_wait_ms": int(statistics.median([r.get("waittime_ms", 0) for r in cold_runs])),
    }

    print(f"[4/6] Frames: {args.cycles} ciclos expandir/colapsar")
    start_app(6.0)
    dismiss_onboarding(adb)
    expand_button = open_demo(adb)
    time.sleep(2.0)
    adb.shell(f"dumpsys gfxinfo {PACKAGE} reset")
    for cycle in range(args.cycles):
        adb.tap(expand_button)
        time.sleep(0.95)
        adb.tap(expand_button)
        time.sleep(0.95)
    raw = adb.shell(f"dumpsys gfxinfo {PACKAGE} framestats", timeout=60)
    raw_name = "perf_gfxinfo_raw.txt" if args.name == "perf_emulator" else f"{args.name}_gfxinfo_raw.txt"
    raw_path = out_dir / raw_name
    raw_path.write_text(raw, encoding="utf-8")
    frames = frame_stats.parse(raw)
    print(
        f"  frames={frames['summary'].get('total_frames')} janky={frames['summary'].get('janky_frames')} "
        f"true_p50={frames['frames'].get('total', {}).get('p50_ms')} ms "
        f"refresh={frames['frames'].get('refresh_hz')} Hz"
    )

    print("[5/6] Transición con screenrecord")
    transition: dict = {"ok": False}
    if not args.skip_screenrecord:
        try:
            adb.shell(f"am force-stop {PACKAGE}")
            time.sleep(1.5)
            start_app(6.0)
            dismiss_onboarding(adb)
            expand_button = open_demo(adb)
            time.sleep(2.0)
            device_rec = "/sdcard/island_p5_transition.mp4"
            adb.shell(f"rm -f {device_rec}")
            rec_cmd = [
                adb.path, *(["-s", adb.serial] if adb.serial else []),
                "shell", "screenrecord", "--time-limit", "9", "--size", record_size,
                "--bit-rate", "2000000", device_rec,
            ]
            rec = subprocess.Popen(rec_cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            time.sleep(1.4)
            adb.tap(expand_button)
            time.sleep(2.7)
            adb.tap(expand_button)
            rec.wait(timeout=30)
            work = Path(tempfile.mkdtemp(prefix="island_perf_"))
            local_mp4 = work / "transition.mp4"
            adb.run("pull", device_rec, str(local_mp4), timeout=60)
            transition_prefix = out_dir / (
                "transition_benchmark" if args.name == "perf_emulator" else f"transition_{args.name}"
            )
            prefix = transition_prefix
            analyzer = subprocess.run(
                [
                    sys.executable, str(TOOLS / "analyze_transition.py"), str(local_mp4),
                    "--prefix", str(prefix), "--top-fraction", "0.42", "--samples", "12",
                ],
                capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=120,
            )
            log = (analyzer.stdout or "") + (analyzer.stderr or "")
            (out_dir / f"{transition_prefix.name}.log").write_text(log, encoding="utf-8")
            transition = parse_transition_log(log)
            transition["ok"] = analyzer.returncode == 0 and "reported_fps" in transition
            if not transition["ok"]:
                transition["error"] = log.strip().splitlines()[-1] if log.strip() else "analyzer failed"
            else:
                print(
                    f"  screenrecord: {transition.get('reported_fps')} fps, {transition.get('frames')} frames, "
                    f"detected {transition.get('detected_frames')}, final={transition.get('final_box')}"
                )
        except Exception as exc:  # pragma: no cover - best effort evidence
            transition = {"ok": False, "error": f"{type(exc).__name__}: {exc}"}
            print(f"  transition failed: {transition['error']}")
    else:
        transition = {"ok": False, "error": "skipped"}

    print("[6/6] Escribiendo informe")
    adb.shell(f"am force-stop {PACKAGE}")
    adb.shell("svc power stayon false")

    props = {}
    for key in (
        "ro.product.model", "ro.product.device", "ro.build.version.release", "ro.build.version.sdk",
        "ro.hardware", "ro.kernel.qemu", "ro.boot.qemu", "ro.build.type", "ro.build.tags",
    ):
        value = adb.shell(f"getprop {key}").strip()
        if value:
            props[key] = value
    wm_size = adb.shell("wm size").strip().splitlines()[-1] if adb.shell("wm size").strip() else "—"
    wm_density = adb.shell("wm density").strip().splitlines()[-1] if adb.shell("wm density").strip() else "—"
    gpu = props.get("ro.hardware", "—")
    environment = {
        "Dispositivo": props.get("ro.product.model", "—") + f" (`{props.get('ro.product.device', '—')}`)",
        "Android": f"{props.get('ro.build.version.release', '—')} (API {props.get('ro.build.version.sdk', '—')})",
        "Build": f"{props.get('ro.build.type', '—')} / {props.get('ro.build.tags', '—')}",
        "Hardware": gpu + (" · emulador QEMU (GPU por software)" if "qemu" in props.get("ro.boot.qemu", "") or "goldfish" in gpu or "ranchu" in gpu else ""),
        "Pantalla": f"{wm_size.replace('Physical size: ', '')}",
        "Densidad": wm_density.replace("Physical density: ", ""),
        "GPU del host": adb.shell("getprop ro.hardware.egl").strip() or "—",
    }

    with zipfile.ZipFile(apk) as zf:
        prof = zf.getinfo("assets/dexopt/baseline.prof")
        baseline_prof_bytes = prof.file_size
    rules_path = ROOT / "app" / "src" / "main" / "baseline-prof.txt"
    rules_count = len([l for l in rules_path.read_text(encoding="utf-8").splitlines() if l.strip()]) if rules_path.exists() else 0
    build = {
        "apk": apk.name,
        "apk_size_bytes": apk.stat().st_size,
        "baseline_prof_bytes": baseline_prof_bytes,
        "baseline_profile_rules": rules_count,
        "profileinstaller": "1.4.0",
    }

    transition_prefix_name = "transition_benchmark" if args.name == "perf_emulator" else f"transition_{args.name}"
    artifacts = {"raw": raw_name, "transition_prefix": transition_prefix_name}
    data = {
        "generated_at": dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
        "config": {"cycles": args.cycles, "cold_runs": args.cold_runs},
        "artifacts": artifacts,
        "environment": environment,
        "build": build,
        "cold_start": cold,
        "frames": frames,
        "transition": transition,
    }
    (out_dir / f"{args.name}.json").write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    (out_dir / f"{args.name}.md").write_text(build_markdown(data), encoding="utf-8")
    print(f"Wrote {out_dir / (args.name + '.md')} and {args.name}.json")
    print(
        f"Summary: cold median={cold['median_total_ms']} ms; animation total p50="
        f"{frames['frames'].get('total', {}).get('p50_ms')} ms p99={frames['frames'].get('total', {}).get('p99_ms')} ms; "
        f"janky={frames['summary'].get('janky_frames_pct')}%"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
