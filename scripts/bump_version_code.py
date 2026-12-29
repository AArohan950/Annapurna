#!/usr/bin/env python3
"""Audits app/build.gradle.kts versionCode and versionName sync against CITATION.cff."""

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
GRADLE_PATH = ROOT / "app" / "build.gradle.kts"
CITATION_PATH = ROOT / "CITATION.cff"


def main() -> int:
    if not GRADLE_PATH.is_file() or not CITATION_PATH.is_file():
        print("Error: build.gradle.kts or CITATION.cff missing.")
        return 1

    g_text = GRADLE_PATH.read_text(encoding="utf-8")
    c_text = CITATION_PATH.read_text(encoding="utf-8")

    code_match = re.search(r'versionCode\s*=\s*(\d+)', g_text)
    name_match = re.search(r'versionName\s*=\s*"([^"]+)"', g_text)
    citation_match = re.search(r'^version:\s*"([^"]+)"', c_text, re.M)

    code = int(code_match.group(1)) if code_match else 0
    name = name_match.group(1) if name_match else ""
    citation = citation_match.group(1) if citation_match else ""

    print("Annapurna Release Version Configuration:")
    print(f"  * versionCode: {code}")
    print(f"  * versionName: {name}")
    print(f"  * CITATION:    {citation}")

    if name and name == citation and code > 0:
        print("Release Version Audit PASSED: Version code and citation version are in sync.")
        return 0
    print("Release Version Audit FAILED: Version mismatch detected.")
    return 1


if __name__ == "__main__":
    sys.exit(main())
