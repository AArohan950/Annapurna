#!/usr/bin/env python3
"""Audits compiled release APK sizes and enforces a 40 MB max size ceiling for per-ABI splits."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
RELEASE_DIR = ROOT / "release-assets"
BUILD_DIR = ROOT / "app" / "build" / "outputs" / "apk" / "release"
ABI_TOKENS = ("arm64-v8a", "armeabi-v7a", "x86_64", "x86")


def is_universal_apk(filename: str) -> bool:
    lower = filename.lower()
    if "universal" in lower:
        return True
    return not any(token in lower for token in ABI_TOKENS)


def main() -> int:
    search_dir = RELEASE_DIR if RELEASE_DIR.is_dir() else BUILD_DIR
    if not search_dir.is_dir():
        print("Note: No release APK directory found. Run ./gradlew assembleRelease first.")
        return 0

    apks = list(search_dir.glob("*.apk"))
    if not apks:
        print(f"Note: No APK files found in {search_dir}.")
        return 0

    print(f"Auditing release APK sizes in {search_dir.name}:")
    max_split_mb = 40.0
    over_limit = False

    for apk in sorted(apks):
        size_mb = apk.stat().st_size / (1024.0 * 1024.0)
        is_universal = is_universal_apk(apk.name)
        type_str = " (Universal)" if is_universal else " (ABI Split)"
        print(f"  * {apk.name}{type_str}: {size_mb:.2f} MB")

        if not is_universal and size_mb > max_split_mb:
            print(f"    ERROR: {apk.name} exceeds {max_split_mb} MB limit.")
            over_limit = True

    if over_limit:
        print("APK Size Audit FAILED: Split APK exceeds 40 MB ceiling.")
        return 1
    print("APK Size Audit PASSED: All per-ABI split APKs are within the 40 MB size limit.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
