#!/usr/bin/env python3
"""Fail CI when OSV Scanner reports unexempted Critical/High findings.

Usage:
  python sca_high_gate.py osv-bom.json [--config osv-scanner.toml]

Exemption source of truth is osv-scanner.toml [[IgnoredVulns]] ids
(and aliases already collapsed by osv-scanner). This script is the
severity gate because osv-scanner itself exits non-zero on Medium/Low too.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path


def load_ignored_ids(config_path: Path) -> set[str]:
    if not config_path.is_file():
        return set()
    text = config_path.read_text(encoding="utf-8")
    return {m.group(1) for m in re.finditer(r'(?m)^\s*id\s*=\s*"([^"]+)"', text)}


def cvss_score(vuln: dict, pkg: dict) -> float:
    for group in pkg.get("groups") or []:
        raw = group.get("max_severity")
        if raw is None or raw == "":
            continue
        try:
            return float(raw)
        except (TypeError, ValueError):
            pass
    label = str((vuln.get("database_specific") or {}).get("severity") or "").upper()
    mapping = {
        "CRITICAL": 9.5,
        "HIGH": 8.0,
        "MODERATE": 5.0,
        "MEDIUM": 5.0,
        "LOW": 2.0,
    }
    if label in mapping:
        return mapping[label]
    best = 0.0
    for item in vuln.get("severity") or []:
        score = item.get("score")
        if isinstance(score, (int, float)):
            best = max(best, float(score))
    return best


def severity_label(score: float) -> str:
    if score >= 9.0:
        return "CRITICAL"
    if score >= 7.0:
        return "HIGH"
    if score >= 4.0:
        return "MEDIUM"
    return "LOW"


def iter_findings(data: dict):
    for result in data.get("results") or []:
        source = ((result.get("source") or {}).get("path")) or ""
        for pkg in result.get("packages") or []:
            package = pkg.get("package") or {}
            name = package.get("name") or ""
            version = package.get("version") or ""
            for vuln in pkg.get("vulnerabilities") or []:
                yield source, name, version, vuln, pkg


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("osv_json")
    parser.add_argument("--config", default="osv-scanner.toml")
    args = parser.parse_args()

    path = Path(args.osv_json)
    if not path.is_file():
        print(f"OSV report not found: {path}", file=sys.stderr)
        return 2

    data = json.loads(path.read_text(encoding="utf-8"))
    ignored = load_ignored_ids(Path(args.config))
    blocking = []
    for source, name, version, vuln, pkg in iter_findings(data):
        vuln_id = vuln.get("id") or ""
        aliases = set(vuln.get("aliases") or [])
        if vuln_id in ignored or aliases.intersection(ignored):
            continue
        score = cvss_score(vuln, pkg)
        label = severity_label(score)
        if label not in {"CRITICAL", "HIGH"}:
            continue
        blocking.append((label, score, vuln_id, name, version, source))

    blocking.sort(key=lambda row: (-row[1], row[2]))
    if blocking:
        print(f"Unexempted Critical/High findings: {len(blocking)}")
        for label, score, vuln_id, name, version, source in blocking:
            print(f"  {label} {score:>4} {vuln_id}  {name}:{version}  {source}")
        print(
            "Add a dated exemption to osv-scanner.toml and "
            "backend/docs/security_exemption_ledger.md, or upgrade the package.",
            file=sys.stderr,
        )
        return 1

    print("OK: no unexempted Critical/High OSV findings")
    return 0


if __name__ == "__main__":
    sys.exit(main())
