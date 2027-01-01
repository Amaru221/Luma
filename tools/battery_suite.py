#!/usr/bin/env python3
"""
Battery / background protocol for Floating Island (optimization plan Fase 0 + Fase 3).

Runs a fixed set of scenarios against an installed app build and records `dumpsys batterystats`
metrics per scenario so before/after optimization runs can be compared. The protocol only uses
adb; it works on a physical device or emulator (emulator numbers are useful only as a relative
comparison). The app package must already be installed; extra permissions/setup can be applied
with `--pre-command` (e.g. granting notification access before measuring).

Scenarios:
  demo_foreground   App on screen (Demo tab, wallpaper + ticker active).
  launcher_idle     App in background (launcher visible, screen on).
  screen_off_idle   Launcher then screen off (no wakeups expected when idle).
  charging          Screen on / background with AC charging simulated via `dumpsys battery`.
  music_screen_off  Screen off with the media test session playing (if started externally).

Usage:
  python tools/battery_suite.py --label after --duration 60
  python tools/battery_suite.py --label after --scenarios demo_foreground,launcher_idle,screen_off_idle
  python tools/battery_suite.py --label after --apk app/build/outputs/apk/release/app-release.apk

Outputs:
  docs/measurements/battery_<label>.json and battery_<label>.md, plus the raw batterystats
  dump per scenario in docs/measurements/battery_<label>_<scenario>.txt.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACKAGE = "com.floatingisland.app"
ACTIVITY = ".MainActivity"
ALL_SCENARIOS = [
    "demo_foreground",
    "launcher_idle",
    "screen_off_idle",
    "charging",
    "music_screen_off",
]


class Adb:
    def __init__(self, path: str, serial: str | None = None, verbose: bool = True):
        self.path = path
        self.serial = serial
        self.verbose = verbose

    def run(self, *args: str, timeout: float = 120.0) -> str:
        cmd = [self.path] + (["-s", self.serial] if self.serial else []) + list(args)
        if self.verbose:
            print("  $ adb " + " ".join(args)[:150])
        proc = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8",
                              errors="replace", timeout=timeout)
        return (proc.stdout or "") + (proc.stderr or "")

    def shell(self, command: str, timeout: float = 120.0) -> str:
        return self.run("shell", command, timeout=timeout)


def resolve_uid(adb: Adb, package: str) -> int | None:
    out = adb.shell("cmd package list packages -U")
    match = re.search(rf"package:{re.escape(package)}\s+uid:(\d+)", out)
    return int(match.group(1)) if match else None


def parse_batterystats(raw: str, uid: int | None) -> dict:
    """Extracts the app UID CPU time, foreground time, wakeups and estimated power."""
    result: dict = {}
    if uid is None:
        return result
    uid_tag = f"u0a{uid - 10000}" if uid >= 10000 else str(uid)
    # Per-UID power estimate line: "UID u0a253: 0.00000003 bg: ... ( cpu=... )".
    power = re.search(rf"UID\s+{re.escape(uid_tag)}:\s*([\d.eE+-]+)", raw)
    if power:
        result["estimated_power_mah"] = float(power.group(1))
    # Dedicated section "  u0a253:" with CPU totals and optional Wakeups. The CPU line format
    # depends on the process state ("CPU: Xms usr + Yms krn" when running/foreground,
    # "Total cpu time: u=... s=..." when cached).
    idx = raw.find(f"\n  {uid_tag}:\n")
    section = raw[idx:idx + 3000] if idx >= 0 else ""
    if "(nothing executed)" in section:
        result["cpu_user_s"] = 0.0
        result["cpu_kernel_s"] = 0.0
        result["cpu_total_s"] = 0.0
        result["foreground_s"] = 0.0
        result.setdefault("estimated_power_mah", 0.0)
        return result
    cpu = re.search(r"CPU:\s*([\d.]+)ms usr\s*\+\s*([\d.]+)ms krn", section)
    user_ms = kernel_ms = None
    if cpu:
        user_ms, kernel_ms = float(cpu.group(1)), float(cpu.group(2))
    else:
        total = re.search(
            r"Total cpu time:\s*u=([\d.]+)(ms|s)\s+s=([\d.]+)(ms|s)",
            section,
        )
        if total:
            user_ms = float(total.group(1)) * (1.0 if total.group(2) == "ms" else 1000.0)
            kernel_ms = float(total.group(3)) * (1.0 if total.group(4) == "ms" else 1000.0)
    if user_ms is not None and kernel_ms is not None:
        result["cpu_user_s"] = round(user_ms / 1000.0, 3)
        result["cpu_kernel_s"] = round(kernel_ms / 1000.0, 3)
        result["cpu_total_s"] = round((user_ms + kernel_ms) / 1000.0, 3)
    fg = re.search(r"Foreground activities:\s*([\d.]+)(ms|s)", section)
    if fg:
        value = float(fg.group(1))
        result["foreground_s"] = round(value / 1000.0 if fg.group(2) == "ms" else value, 3)
    wakeups = re.search(r"Wakeups:\s*(\d+)", section)
    if wakeups:
        result["wakeups"] = int(wakeups.group(1))
    return result


def setup_screen(adb: Adb, stay_on: bool) -> None:
    if stay_on:
        adb.shell("svc power stayon true")
    else:
        adb.shell("svc power stayon false")
    adb.shell("input keyevent KEYCODE_WAKEUP")
    adb.shell("wm dismiss-keyguard")


def prepare_scenario(adb: Adb, scenario: str) -> None:
    adb.shell(f"am force-stop {PACKAGE}")
    if scenario == "demo_foreground":
        setup_screen(adb, stay_on=True)
        adb.shell(f"am start -n {PACKAGE}/{ACTIVITY}")
        time.sleep(4.0)
    elif scenario == "launcher_idle":
        setup_screen(adb, stay_on=True)
        adb.shell(f"am start -n {PACKAGE}/{ACTIVITY}")
        time.sleep(3.0)
        adb.shell("input keyevent KEYCODE_HOME")
        time.sleep(1.0)
    elif scenario == "screen_off_idle":
        setup_screen(adb, stay_on=False)
        adb.shell("input keyevent KEYCODE_HOME")
        time.sleep(1.0)
        adb.shell("input keyevent KEYCODE_SLEEP")
        time.sleep(1.0)
    elif scenario == "charging":
        setup_screen(adb, stay_on=True)
        adb.shell("dumpsys battery set ac 1")
        adb.shell("dumpsys battery set status 2")
        adb.shell(f"am start -n {PACKAGE}/{ACTIVITY}")
        time.sleep(3.0)
        adb.shell("input keyevent KEYCODE_HOME")
        time.sleep(1.0)
    elif scenario == "music_screen_off":
        setup_screen(adb, stay_on=False)
        adb.shell(f"am start -n {PACKAGE}/{ACTIVITY}")
        time.sleep(3.0)
        adb.shell("input keyevent KEYCODE_HOME")
        time.sleep(1.0)
        adb.shell("input keyevent KEYCODE_SLEEP")
        time.sleep(1.0)
    else:
        raise ValueError(f"Unknown scenario: {scenario}")


def cleanup_scenario(adb: Adb, scenario: str) -> None:
    if scenario in ("screen_off_idle", "music_screen_off"):
        adb.shell("input keyevent KEYCODE_WAKEUP")
    adb.shell("svc power stayon false")
    adb.shell(f"am force-stop {PACKAGE}")


def build_markdown(data: dict) -> str:
    lines = [
        f"# Batería y segundo plano - `{data['label']}`",
        "",
        f"Generado por `tools/battery_suite.py` el {data['generated_at']}. "
        f"Paquete `{data['package']}`, escenario de {data['duration_s']} s por prueba.",
        "",
        "| Escenario | CPU usuario (s) | CPU kernel (s) | CPU total (s) | Foreground (s) | Power est. (mAh) | Wakeups |",
        "|---|---|---|---|---|---|---|",
    ]
    for scenario in data["scenarios"]:
        r = data["results"][scenario]
        lines.append(
            f"| `{scenario}` | {r.get('cpu_user_s', '-')} | {r.get('cpu_kernel_s', '-')} "
            f"| {r.get('cpu_total_s', '-')} | {r.get('foreground_s', '-')} "
            f"| {r.get('estimated_power_mah', '-')} | {r.get('wakeups', '-')} |"
        )
    lines += [
        "",
        "## Lectura",
        "",
        "- `demo_foreground` muestra el coste continuo del Demo (wallpaper + ticker).",
        "- `launcher_idle` y `screen_off_idle` deben acercarse a 0 wakeups cuando no hay overlay ni "
        "reproducción activa; `screen_off_idle` es el objetivo clave de la Fase 3.",
        "- `charging` repite el patrón con carga simulada; `music_screen_off` requiere que la sesión "
        "de prueba de música esté activa (`Live -> Media test -> Start`) antes de apagar la pantalla.",
        "- Los volcados crudos por escenario están en "
        + ", ".join(f"`{name}`" for name in data["raw_files"]) + ".",
        "- En emulador las cifras son solo relativas; la validación final de batería requiere "
        "dispositivo físico (Nothing A065 o equivalente).",
        "",
        "## Reproducir",
        "",
        "```powershell",
        "python tools\\battery_suite.py --label after --duration 60",
        "```",
        "",
    ]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", default=None)
    parser.add_argument("--package", default=PACKAGE)
    parser.add_argument("--label", default="after")
    parser.add_argument("--duration", type=int, default=60)
    parser.add_argument("--scenarios", default=",".join(ALL_SCENARIOS))
    parser.add_argument("--pre-command", action="append", default=[],
                        help="adb shell command run once before the scenarios (repeatable)")
    parser.add_argument("--out-dir", default=str(ROOT / "docs" / "measurements"))
    parser.add_argument("--quiet", action="store_true")
    args = parser.parse_args()

    adb = Adb(args.adb, args.serial, verbose=not args.quiet)
    out_dir = Path(args.out_dir).resolve()
    out_dir.mkdir(parents=True, exist_ok=True)
    scenarios = [s.strip() for s in args.scenarios.split(",") if s.strip()]
    for scenario in scenarios:
        if scenario not in ALL_SCENARIOS:
            sys.exit(f"Unknown scenario '{scenario}'. Valid: {', '.join(ALL_SCENARIOS)}")

    is_emulator = adb.shell("getprop ro.boot.qemu").strip() == "1"
    if is_emulator:
        # Emulators boot "plugged in": batterystats only accumulates discharge while on battery.
        adb.shell("dumpsys battery unplug")
        adb.shell("dumpsys battery set level 80")

    for command in args.pre_command:
        adb.shell(command)

    uid = resolve_uid(adb, args.package)
    results: dict = {}
    raw_files: list[str] = []
    for scenario in scenarios:
        print(f"[battery] {scenario} ({args.duration}s)")
        prepare_scenario(adb, scenario)
        adb.shell("dumpsys batterystats --reset")
        time.sleep(1.0)
        time.sleep(float(args.duration))
        raw = adb.shell(f"dumpsys batterystats {args.package}", timeout=120)
        raw_name = f"battery_{args.label}_{scenario}.txt"
        (out_dir / raw_name).write_text(raw, encoding="utf-8")
        raw_files.append(raw_name)
        results[scenario] = parse_batterystats(raw, uid)
        cleanup_scenario(adb, scenario)
        if scenario == "charging":
            if is_emulator:
                adb.shell("dumpsys battery unplug")
            else:
                adb.shell("dumpsys battery reset")
        time.sleep(1.0)

    if is_emulator:
        adb.shell("dumpsys battery reset")

    data = {
        "label": args.label,
        "generated_at": dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
        "package": args.package,
        "uid": uid,
        "duration_s": args.duration,
        "scenarios": scenarios,
        "results": results,
        "raw_files": raw_files,
    }
    json_path = out_dir / f"battery_{args.label}.json"
    md_path = out_dir / f"battery_{args.label}.md"
    json_path.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    md_path.write_text(build_markdown(data), encoding="utf-8")
    print(f"Wrote {md_path} and {json_path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
