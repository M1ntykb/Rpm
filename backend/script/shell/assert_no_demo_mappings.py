#!/usr/bin/env python3
"""Fail if production modules expose /demo mappings or org.dromara.demo packages."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MAPPING = re.compile(
    r"@(?:RequestMapping|GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping)"
    r'\s*\(\s*(?:value\s*=\s*)?"/demo'
)
PACKAGE = re.compile(r"^package\s+org\.dromara\.demo\b", re.M)


def main() -> int:
    violations: list[str] = []
    for path in ROOT.rglob("*.java"):
        parts = path.parts
        if "ruoyi-demo" in parts or "target" in parts:
            continue
        if "src" not in parts or "main" not in parts:
            continue
        text = path.read_text(encoding="utf-8")
        if MAPPING.search(text) or PACKAGE.search(text):
            violations.append(str(path.relative_to(ROOT)).replace("\\", "/"))
    if violations:
        print("Production modules must not expose /demo or org.dromara.demo:")
        print("\n".join(violations))
        return 1
    print("OK: no demo mappings outside ruoyi-demo")
    return 0


if __name__ == "__main__":
    sys.exit(main())
