#!/usr/bin/env python3
"""
Generates app/src/main/baseline-prof.txt (class-level baseline profile rules) from the Kotlin sources
of :app and :island-core. AGP packages this file as assets/dexopt/baseline.prof when the
androidx.profileinstaller dependency is present.

Class-level rules are valid ART profile rules (`Lcom/example/Foo;`). Method-level profiles require a
rooted/userdebug device or a Gradle Managed Device with an AOSP image to run BaselineProfileRule; the
Play Store emulator used here is a user build, so this script provides a reproducible baseline profile
that covers every source class (see docs/ITERATION_LOG.md, round 13).

Usage:
    python tools/generate_baseline_profile.py
"""
from __future__ import annotations

import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = [
    ROOT / "app" / "src" / "main" / "java",
    ROOT / "island-core" / "src" / "main" / "kotlin",
]
OUTPUT = ROOT / "app" / "src" / "main" / "baseline-prof.txt"

PACKAGE_RE = re.compile(r"^\s*package\s+([\w.]+)")
TYPE_RE = re.compile(r"\b(class|object|interface)\s+([A-Za-z_]\w*)")


def collect_rules(source_root: Path) -> set[str]:
    rules: set[str] = set()
    if not source_root.exists():
        return rules
    for path in source_root.rglob("*.kt"):
        text = path.read_text(encoding="utf-8")
        package = ""
        m = PACKAGE_RE.match(text)
        if not m:
            continue
        package = m.group(1)
        package_path = package.replace(".", "/")
        stack: list[tuple[int, str]] = []
        in_block_comment = False
        for raw in text.splitlines():
            line = raw
            if in_block_comment:
                if "*/" in line:
                    in_block_comment = False
                    line = line.split("*/", 1)[1]
                else:
                    continue
            if "/*" in line:
                if "*/" in line:
                    line = line.replace(line[line.index("/*"): line.index("*/") + 2], "")
                else:
                    line = line[: line.index("/*")]
                    in_block_comment = True
            if line.lstrip().startswith("//"):
                continue
            stripped = line.strip()
            if not stripped:
                continue
            indent = len(line) - len(line.lstrip(" \t"))
            if "companion object" in stripped:
                continue
            for match in TYPE_RE.finditer(stripped):
                # Only type declarations change the nesting stack; continuation lines of multi-line
                # constructors (") {") must not pop the enclosing class.
                while stack and stack[-1][0] >= indent:
                    stack.pop()
                name = match.group(2)
                # Skip local/anonymous objects and generic helper words.
                if name in {"val", "var", "fun", "by", "return"}:
                    continue
                prefix = "".join(f"{outer}$" for _, outer in stack)
                full = f"L{package_path}/{prefix}{name};"
                rules.add(full)
                stack.append((indent, name))
    return rules


def main() -> int:
    all_rules: set[str] = set()
    for source in SOURCES:
        found = collect_rules(source)
        print(f"{source.relative_to(ROOT)}: {len(found)} class rules")
        all_rules |= found
    ordered = sorted(all_rules)
    OUTPUT.write_text("\n".join(ordered) + "\n", encoding="utf-8")
    print(f"wrote {OUTPUT.relative_to(ROOT)} ({len(ordered)} rules)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
