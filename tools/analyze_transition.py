#!/usr/bin/env python3
"""
Visual correction loop helper for Floating Island.

Takes a screen recording of the island (e.g. `adb shell screenrecord ...`) and measures, frame by frame,
the bounding box of the dark capsule inside the top region of the screen. It prints a compact timeline and
writes:
  - <prefix>.csv        raw per-frame measurements (time_ms, x, y, width, height)
  - <prefix>_sheet.jpg  contact sheet with sampled frames

Usage:
    python tools/analyze_transition.py recording.mp4 --prefix build/transition \
        --top-fraction 0.22 --samples 12

The same numbers are what the Lab HUD shows live (travel, width, height, radius), so the spring tokens in
IslandMotionTokens.kt can be tuned against recorded reference or against the emulator capture.
"""
from __future__ import annotations

import argparse
import csv
import os
import sys

try:
    import cv2
    import numpy as np
    from PIL import Image, ImageDraw
except ImportError as exc:  # pragma: no cover
    sys.exit(f"Missing dependency: {exc}. Install with: pip install opencv-python pillow numpy")


def detect_capsule(frame_bgr: np.ndarray, top_fraction: float, threshold: int, min_area_ratio: float):
    """Return (x, y, w, h) of the biggest near-black connected component that crosses the screen centre."""
    h, w = frame_bgr.shape[:2]
    region_h = max(1, int(h * top_fraction))
    gray = cv2.cvtColor(frame_bgr[:region_h], cv2.COLOR_BGR2GRAY)
    mask = (gray < threshold).astype(np.uint8) * 255

    num, labels, stats, _ = cv2.connectedComponentsWithStats(mask, connectivity=8)
    min_area = int(w * region_h * min_area_ratio)
    best = None
    for i in range(1, num):
        x, y, bw, bh, area = stats[i]
        if area < min_area:
            continue
        # The capsule is centred horizontally; ignore status-bar clusters sitting at the screen edges.
        cx = x + bw / 2.0
        if not (0.30 * w <= cx <= 0.70 * w):
            continue
        if best is None or area > best[4]:
            best = (int(x), int(y), int(bw), int(bh), int(area))
    if best is None:
        return None
    return best[:4]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("video", help="Path to the screen recording (mp4)")
    parser.add_argument("--prefix", default="build/transition", help="Output prefix (without extension)")
    parser.add_argument("--top-fraction", type=float, default=0.42, help="Top part of the frame analysed (default 0.42)")
    parser.add_argument("--threshold", type=int, default=72, help="Luma threshold for the dark capsule/card (default 72)")
    parser.add_argument("--min-area-ratio", type=float, default=0.004, help="Min component area / top region area")
    parser.add_argument("--samples", type=int, default=12, help="Frames sampled into the contact sheet")
    args = parser.parse_args()

    cap = cv2.VideoCapture(args.video)
    if not cap.isOpened():
        sys.exit(f"Cannot open video: {args.video}")

    fps = cap.get(cv2.CAP_PROP_FPS) or 30.0
    total = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))
    width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
    height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
    print(f"video={os.path.basename(args.video)} fps={fps:.2f} frames={total} size={width}x{height}")

    rows = []
    frames_rgb = []
    idx = 0
    while True:
        ok, frame = cap.read()
        if not ok:
            break
        box = detect_capsule(frame, args.top_fraction, args.threshold, args.min_area_ratio)
        t_ms = idx * 1000.0 / fps
        if box is None:
            rows.append((idx, round(t_ms, 1), -1, -1, -1, -1))
        else:
            x, y, w, h = box
            rows.append((idx, round(t_ms, 1), x, y, w, h))
        frames_rgb.append(cv2.cvtColor(frame, cv2.COLOR_BGR2RGB))
        idx += 1
    cap.release()

    if not rows:
        sys.exit("No frames decoded")

    os.makedirs(os.path.dirname(args.prefix) or ".", exist_ok=True)
    csv_path = args.prefix + ".csv"
    with open(csv_path, "w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow(["frame", "time_ms", "x", "y", "width", "height"])
        writer.writerows(rows)

    valid = [r for r in rows if r[2] >= 0]
    if not valid:
        print("No capsule detected in any frame. Try a larger --top-fraction or higher --threshold.")
        return 1

    last = valid[-1]
    widths = [r[4] for r in valid]
    heights = [r[5] for r in valid]
    peak_w = max(widths)
    peak_h = max(heights)
    print(f"detected in {len(valid)}/{len(rows)} frames; final box x={last[2]} y={last[3]} w={last[4]} h={last[5]}")
    print(f"peak width={peak_w}px ({100.0 * (peak_w - last[4]) / max(last[4], 1):+.1f}% vs final), "
          f"peak height={peak_h}px ({100.0 * (peak_h - last[5]) / max(last[5], 1):+.1f}% vs final)")

    # Timeline printout: only frames where the box changes (rounded to 1 px) plus every 6th frame while moving.
    print("frame  time_ms   x    y    w    h")
    prev = None
    for r in rows:
        frame_idx, t_ms, x, y, w, h = r
        key = (x, y, w, h)
        if prev is None or key != prev or frame_idx % 6 == 0:
            print(f"{frame_idx:5d} {t_ms:8.1f} {x:4d} {y:4d} {w:4d} {h:4d}")
        prev = key

    # Contact sheet
    n = min(args.samples, len(frames_rgb))
    if n > 0:
        picks = [int(round(i * (len(frames_rgb) - 1) / max(n - 1, 1))) for i in range(n)]
        cell_w = 216
        scale = cell_w / frames_rgb[0].shape[1]
        cell_h = int(frames_rgb[0].shape[0] * scale)
        cols = min(6, n)
        rows_n = (n + cols - 1) // cols
        sheet = Image.new("RGB", (cols * cell_w, rows_n * (cell_h + 18)), (16, 16, 22))
        draw = ImageDraw.Draw(sheet)
        for j, p in enumerate(picks):
            im = Image.fromarray(frames_rgb[p]).resize((cell_w, cell_h), Image.LANCZOS)
            cx, cy = (j % cols) * cell_w, (j // cols) * (cell_h + 18)
            sheet.paste(im, (cx, cy))
            draw.text((cx + 6, cy + cell_h + 3), f"f{p} · {rows[p][1]:.0f} ms", fill=(230, 230, 240))
        sheet_path = args.prefix + "_sheet.jpg"
        sheet.save(sheet_path, quality=88)
        print(f"wrote {csv_path} and {sheet_path}")
    else:
        print(f"wrote {csv_path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
