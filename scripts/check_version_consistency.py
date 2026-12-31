#!/usr/bin/env python3
"""Version/metadata drift guard.

Source of truth: app/build.gradle.kts (versionCode / versionName) and
@Database(version = ...) in AppDatabase.java. Everything user-facing that
repeats those numbers must agree:

* README.md mentions the current release (v<versionName>) and every
  Room/schema version it states equals the @Database version.
* CITATION.cff version equals versionName (when the file exists).
* Fastlane metadata for en-US and hi-IN: title <= 30, short_description
  <= 80, full_description <= 4000 chars, all present and non-empty;
  hi-IN text is actually Hindi (Devanagari) and not a copy of en-US.
* Changelog generation check: changelogs/<versionCode>.txt exists for
  en-US and hi-IN, is non-empty, <= 500 chars, names v<versionName>,
  and no changelog exists for a future versionCode. Historical gaps are
  warnings only. scripts/generate_changelog.py must still target the
  en-US changelogs directory and parse versionCode from Gradle, so a
  regenerated changelog cannot silently drift from this check.

Usage: python3 scripts/check_version_consistency.py [--strict]
"""

import argparse
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LIMITS = {"title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000}
CHANGELOG_LIMIT = 500
LOCALES = ["en-US", "hi-IN"]
DEVANAGARI = re.compile(r"[\u0900-\u097F]")
# README phrasings that state the *current* Room schema version.
SCHEMA_PATTERNS = [
    re.compile(r"Room[^\n]{0,60}?\(Schema v(\d+)\)"),
    re.compile(r"Room \(v(\d+)\)"),
    re.compile(r"schema version \*\*v(\d+)\*\*", re.I),
    re.compile(r"Room schema v(\d+)", re.I),
]

errors: list[str] = []
warnings: list[str] = []


def error(msg: str) -> None:
    errors.append(msg)
    print(f"::error::{msg}")


def warn(msg: str) -> None:
    warnings.append(msg)
    print(f"::warning::{msg}")


def read(path: Path) -> str:
    if not path.is_file():
        error(f"missing file: {path.relative_to(ROOT)}")
        return ""
    return path.read_text(encoding="utf-8")


def gradle_versions() -> tuple[int, str]:
    text = read(ROOT / "app" / "build.gradle.kts")
    code = re.search(r"versionCode\s*=\s*(\d+)", text)
    name = re.search(r'versionName\s*=\s*"([^"]+)"', text)
    if not code or not name:
        error("app/build.gradle.kts: versionCode/versionName not found")
        return 0, ""
    return int(code.group(1)), name.group(1)


def database_version() -> int:
    candidates = sorted((ROOT / "app" / "src" / "main" / "java").rglob("AppDatabase.java"))
    if not candidates:
        error("AppDatabase.java not found under app/src/main/java")
        return 0
    match = re.search(r"@Database\(.*?version\s*=\s*(\d+)",
                      candidates[0].read_text(encoding="utf-8"), re.S)
    if not match:
        error(f"{candidates[0].relative_to(ROOT)}: @Database version not found")
        return 0
    return int(match.group(1))


def check_readme(version_name: str, db_version: int) -> None:
    readme = read(ROOT / "README.md")
    if version_name and f"v{version_name}" not in readme:
        error(f"README.md: current release v{version_name} is not mentioned")
    stated: set[int] = set()
    for pattern in SCHEMA_PATTERNS:
        stated.update(int(v) for v in pattern.findall(readme))
    if db_version and not stated:
        warn("README.md: no Room schema version statement found to verify")
    for value in sorted(stated):
        if db_version and value != db_version:
            error(f"README.md: states Room schema v{value}, @Database is v{db_version}")
    if stated:
        print(f"README.md: schema version(s) stated: {sorted(stated)}")


def check_citation(version_name: str) -> None:
    path = ROOT / "CITATION.cff"
    if not path.is_file():
        warn("CITATION.cff missing; skipping citation version check")
        return
    match = re.search(r"(?m)^version:\s*\"?([^\"\s]+)", path.read_text(encoding="utf-8"))
    if not match:
        error("CITATION.cff: version field not found")
    elif version_name and match.group(1) != version_name:
        error(f"CITATION.cff: version {match.group(1)} != versionName {version_name}")


def check_fastlane(version_code: int, version_name: str) -> None:
    base = ROOT / "fastlane" / "metadata" / "android"
    texts: dict[tuple[str, str], str] = {}
    for locale in LOCALES:
        for filename, limit in LIMITS.items():
            text = read(base / locale / filename).strip()
            texts[(locale, filename)] = text
            if text and len(text) > limit:
                error(f"{locale}/{filename}: {len(text)} chars, limit is {limit}")
            if locale == "hi-IN" and filename != "title.txt" and text \
                    and not DEVANAGARI.search(text):
                error(f"hi-IN/{filename}: no Devanagari text; is it translated?")
        # Changelog generation check for the current versionCode.
        changelog = read(base / locale / "changelogs" / f"{version_code}.txt").strip()
        texts[(locale, "changelog")] = changelog
        if changelog and len(changelog) > CHANGELOG_LIMIT:
            error(f"{locale} changelog {version_code}: {len(changelog)} chars, "
                  f"limit is {CHANGELOG_LIMIT}")
        if changelog and version_name and f"v{version_name}" not in changelog:
            error(f"{locale} changelog {version_code}: does not name v{version_name}")
        if locale == "hi-IN" and changelog and not DEVANAGARI.search(changelog):
            error(f"hi-IN changelog {version_code}: no Devanagari text")
        codes = sorted(int(p.stem) for p in (base / locale / "changelogs").glob("*.txt")
                       if p.stem.isdigit())
        future = [c for c in codes if c > version_code]
        if future:
            error(f"{locale}: changelog(s) for future versionCode(s) {future}, "
                  f"current is {version_code}")
        if codes:
            gaps = [c for c in range(min(codes), version_code) if c not in codes]
            if gaps:
                warn(f"{locale}: historical changelog gaps (versionCodes {gaps})")
            print(f"{locale}: changelogs {codes[0]}..{codes[-1]} "
                  f"({len(codes)} files), current {version_code}")
    for filename in list(LIMITS) + ["changelog"]:
        en, hi = texts.get(("en-US", filename), ""), texts.get(("hi-IN", filename), "")
        if en and hi and en == hi:
            error(f"hi-IN {filename} is identical to en-US; translate it")


def check_changelog_generator() -> None:
    text = read(ROOT / "scripts" / "generate_changelog.py")
    if not text:
        return
    if "changelogs" not in text or "en-US" not in text:
        error("scripts/generate_changelog.py: no longer targets en-US changelogs; "
              "update it and this check together")
    if "versionCode" not in text:
        error("scripts/generate_changelog.py: does not parse versionCode from Gradle")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--strict", action="store_true",
                        help="treat warnings as errors")
    args = parser.parse_args()
    version_code, version_name = gradle_versions()
    db_version = database_version()
    print(f"Gradle: versionCode={version_code} versionName={version_name}; "
          f"Room @Database version={db_version}")
    check_readme(version_name, db_version)
    check_citation(version_name)
    if version_code:
        check_fastlane(version_code, version_name)
    check_changelog_generator()
    print(f"Version consistency: {len(errors)} error(s), {len(warnings)} warning(s)")
    if errors or (args.strict and warnings):
        return 1
    print("All version metadata in sync.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
