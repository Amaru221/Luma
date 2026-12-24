#!/usr/bin/env python3
"""
Parses the output of `adb shell dumpsys gfxinfo <package> framestats` and summarises frame timing.

Usage:
    python tools/frame_stats.py gfxinfo.txt [--json out.json]

It reports:
  - the summary block produced by gfxinfo (Total frames, Janky frames, percentiles, missed vsync);
  - per-frame percentiles computed from the `---PROFILEDATA---` CSV:
      total = FrameCompleted - IntendedVsync (UI + render + GPU/present)
      ui    = SyncQueued - IntendedVsync
      render= FrameCompleted - SyncQueued
    plus the share of frames above 16.7 ms (60 Hz) and 33.3 ms, and the display frame interval.
    Note: Android keeps a circular buffer of the last 120 frames in PROFILEDATA, so the per-frame
    sample is capped at 120 even when gfxinfo's summary counts more frames.

The parser is column-name based, so it works across Android releases that add columns.
"""
from __future__ import annotations

import argparse
import json
import re
import statistics
import sys
from pathlib import Path

SUMMARY_PATTERNS = {
    "total_frames": r"Total frames rendered:\s*(\d+)",
    "janky_frames": r"Janky frames:\s*(\d+)\s*\(([\d.]+)%\)",
    "janky_legacy": r"Janky frames \(legacy\):\s*(\d+)\s*\(([\d.]+)%\)",
    "p50_ms": r"50th percentile:\s*(\d+)ms",
    "p90_ms": r"90th percentile:\s*(\d+)ms",
    "p95_ms": r"95th percentile:\s*(\d+)ms",
    "p99_ms": r"99th percentile:\s*(\d+)ms",
    "missed_vsync": r"Number Missed Vsync:\s*(\d+)",
    "slow_ui_thread": r"Number Slow UI thread:\s*(\d+)",
    "slow_draw_commands": r"Number Slow issue draw commands:\s*(\d+)",
    "frame_deadline_missed": r"Number Frame deadline missed:\s*(\d+)",
}


def parse_summary(text: str) -> dict:
    summary: dict = {}
    for key, pattern in SUMMARY_PATTERNS.items():
        match = re.search(pattern, text)
        if not match:
            continue
        if key in {"janky_frames", "janky_legacy"}:
            summary[key] = int(match.group(1))
            summary[key + "_pct"] = float(match.group(2))
        else:
            summary[key] = int(match.group(1))
    return summary


def parse_frames(text: str) -> list[dict]:
    lines = text.splitlines()
    start = None
    end = None
    for i, line in enumerate(lines):
        if line.strip() == "---PROFILEDATA---":
            if start is None:
                start = i + 1
            else:
                end = i
                break
    if start is None:
        return []
    if end is None:
        end = len(lines)
    header = None
    rows: list[dict] = []
    for line in lines[start:end]:
        line = line.strip()
        if not line:
            continue
        if header is None:
            header = [c.strip() for c in line.split(",") if c.strip()]
            continue
        if line.startswith("Flags"):
            continue
        values = [c for c in line.split(",")]
        if len(values) < len(header):
            continue
        record = {}
        try:
            for name, value in zip(header, values):
                record[name] = int(value) if value else 0
        except ValueError:
            continue
        rows.append(record)
    return rows


def percentile(sorted_values: list[float], q: float) -> float:
    if not sorted_values:
        return 0.0
    if len(sorted_values) == 1:
        return float(sorted_values[0])
    pos = (len(sorted_values) - 1) * q
    lo = int(pos)
    hi = min(lo + 1, len(sorted_values) - 1)
    frac = pos - lo
    return sorted_values[lo] * (1 - frac) + sorted_values[hi] * frac


def stats_from_frames(rows: list[dict]) -> dict:
    totals: list[float] = []
    uis: list[float] = []
    renders: list[float] = []
    intervals: list[float] = []
    flags_seen: dict[int, int] = {}
    for row in rows:
        flags = row.get("Flags", 0)
        flags_seen[str(flags)] = flags_seen.get(str(flags), 0) + 1
        start = row.get("IntendedVsync")
        end = row.get("FrameCompleted")
        if not start or not end or end <= start:
            continue
        total_ms = (end - start) / 1e6
        if total_ms <= 0 or total_ms > 3000:
            continue
        totals.append(total_ms)
        queued = row.get("SyncQueued")
        if queued and queued >= start:
            uis.append((queued - start) / 1e6)
            if end >= queued:
                renders.append((end - queued) / 1e6)
        # Android 14 emitters label the frame-start timestamp / frame interval columns inconsistently
        # (header order does not always match the data order), so pick whichever value falls in the
        # plausible frame-interval range (4–40 ms).
        for candidate in (row.get("FrameStartTime"), row.get("FrameInterval")):
            if candidate and 4_000_000 <= candidate <= 40_000_000:
                intervals.append(candidate / 1e6)
                break

    def describe(values: list[float]) -> dict:
        ordered = sorted(values)
        if not ordered:
            return {"count": 0}
        return {
            "count": len(ordered),
            "mean_ms": round(statistics.fmean(ordered), 2),
            "p50_ms": round(percentile(ordered, 0.50), 2),
            "p90_ms": round(percentile(ordered, 0.90), 2),
            "p95_ms": round(percentile(ordered, 0.95), 2),
            "p99_ms": round(percentile(ordered, 0.99), 2),
            "max_ms": round(ordered[-1], 2),
            "over_16_7_pct": round(100.0 * sum(1 for v in ordered if v > 16.667) / len(ordered), 1),
            "over_33_3_pct": round(100.0 * sum(1 for v in ordered if v > 33.333) / len(ordered), 1),
        }

    result = {
        "rows": len(rows),
        "flags": flags_seen,
        "total": describe(totals),
        "ui_thread": describe(uis),
        "render_thread": describe(renders),
    }
    if intervals:
        result["refresh_hz"] = round(1000.0 / statistics.median(intervals), 1)
    return result


def parse(text: str) -> dict:
    frames = parse_frames(text)
    return {
        "summary": parse_summary(text),
        "frames": stats_from_frames(frames),
    }


def read_text_auto(path: Path) -> str:
    data = path.read_bytes()
    if data.startswith((b"\xff\xfe", b"\xfe\xff")):
        return data.decode("utf-16", errors="replace")
    return data.decode("utf-8-sig", errors="replace")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("input", help="Text file with `dumpsys gfxinfo <pkg> framestats` output ('-' for stdin)")
    parser.add_argument("--json", help="Write parsed result as JSON")
    args = parser.parse_args()

    text = sys.stdin.read() if args.input == "-" else read_text_auto(Path(args.input))
    parsed = parse(text)
    if args.json:
        Path(args.json).write_text(json.dumps(parsed, indent=2), encoding="utf-8")

    summary = parsed["summary"]
    print("gfxinfo summary:")
    for key in (
        "total_frames", "janky_frames", "janky_frames_pct", "p50_ms", "p90_ms", "p95_ms", "p99_ms",
        "missed_vsync", "slow_ui_thread", "slow_draw_commands", "frame_deadline_missed",
    ):
        if key in summary:
            print(f"  {key}: {summary[key]}")
    frames = parsed["frames"]
    print(f"framestats rows: {frames['rows']} flags={frames['flags']}")
    for label, key in (("total", "total"), ("ui", "ui_thread"), ("render", "render_thread")):
        stats = frames.get(key, {})
        if stats.get("count"):
            print(
                f"  {label:6s} n={stats['count']} mean={stats['mean_ms']}ms p50={stats['p50_ms']}ms "
                f"p90={stats['p90_ms']}ms p95={stats['p95_ms']}ms p99={stats['p99_ms']}ms max={stats['max_ms']}ms "
                f">16.7ms={stats['over_16_7_pct']}% >33.3ms={stats['over_33_3_pct']}%"
            )
    if "refresh_hz" in frames:
        print(f"  refresh interval: ~{frames['refresh_hz']} Hz")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
