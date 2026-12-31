#!/usr/bin/env python3
"""Room schema export guard.

Complements scripts/check_migration_continuity.py (which verifies the
migration chain): this script verifies the exported schema snapshots
themselves cannot drift from the code.

Checks
------
* AppDatabase.java has @Database(version = N, exportSchema != false).
* app/schemas/<database class>/ contains N.json and a contiguous run of
  snapshots from the earliest exported version up to N (no gaps, no
  snapshot newer than the code).
* Every snapshot is valid JSON whose database.version matches its file
  name, with a non-empty identityHash and entities that each carry a
  tableName and createSql.
* The latest snapshot's entity count matches the @Database entities list,
  so adding an entity without regenerating the schema fails here.
* README Room/schema version statements equal N.

Usage: python3 scripts/check_room_schema.py [--strict]
"""

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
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


def database_annotation() -> tuple[int, int, str]:
    """Return (version, entity count, package) from AppDatabase.java."""
    candidates = sorted((ROOT / "app" / "src" / "main" / "java").rglob("AppDatabase.java"))
    if not candidates:
        error("AppDatabase.java not found under app/src/main/java")
        return 0, 0, ""
    path = candidates[0]
    text = path.read_text(encoding="utf-8")
    package = re.search(r"(?m)^package\s+([\w.]+);", text)
    annotation = re.search(r"@Database\((.*?)\)\s*(?:public\s+)?(?:abstract\s+)?class", text, re.S)
    if not annotation:
        error(f"{path.relative_to(ROOT)}: @Database annotation not found")
        return 0, 0, package.group(1) if package else ""
    body = annotation.group(1)
    version = re.search(r"version\s*=\s*(\d+)", body)
    if not version:
        error("@Database: version = N not found")
        return 0, 0, package.group(1) if package else ""
    if re.search(r"exportSchema\s*=\s*false", body):
        error("@Database: exportSchema = false; schema snapshots would stop updating")
    entities = re.search(r"entities\s*=\s*\{(.*?)\}", body, re.S)
    count = len(re.findall(r"\.class\b", entities.group(1))) if entities else 0
    if not count:
        warn("@Database: could not count entities list; skipping entity-count check")
    return int(version.group(1)), count, package.group(1) if package else ""


def check_snapshots(version: int, entity_count: int, package: str) -> None:
    schema_root = ROOT / "app" / "schemas"
    dirs = [schema_root / f"{package}.AppDatabase"] if package else []
    dirs += [p for p in sorted(schema_root.glob("*AppDatabase")) if p not in dirs]
    schema_dir = next((p for p in dirs if p.is_dir()), None)
    if schema_dir is None:
        error(f"schema directory not found under {schema_root.relative_to(ROOT)} "
              f"(looked for {[p.name for p in dirs]})")
        return
    snapshots = {int(p.stem): p for p in schema_dir.glob("*.json") if p.stem.isdigit()}
    if not snapshots:
        error(f"{schema_dir.relative_to(ROOT)}: no numeric schema snapshots")
        return
    versions = sorted(snapshots)
    print(f"Schemas: {schema_dir.relative_to(ROOT)} versions {versions}, "
          f"@Database version {version}")
    if version and version not in snapshots:
        error(f"missing schema snapshot {version}.json for @Database version {version}; "
              "build the app to export it and commit the file")
    future = [v for v in versions if version and v > version]
    if future:
        error(f"schema snapshot(s) {future} are newer than @Database version {version}")
    gaps = [v for v in range(versions[0], max(versions) + 1) if v not in snapshots]
    if gaps:
        error(f"schema snapshot gap(s): missing {gaps}.json in "
              f"{schema_dir.relative_to(ROOT)}")
    for snap_version, path in sorted(snapshots.items()):
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as exc:
            error(f"{path.name}: invalid JSON: {exc}")
            continue
        database = data.get("database", {}) if isinstance(data, dict) else {}
        if database.get("version") != snap_version:
            error(f"{path.name}: database.version is {database.get('version')!r}, "
                  f"expected {snap_version}")
        if not str(database.get("identityHash", "")).strip():
            error(f"{path.name}: missing database.identityHash")
        entities = database.get("entities")
        if not isinstance(entities, list) or not entities:
            error(f"{path.name}: database.entities is missing or empty")
            continue
        for entity in entities:
            if not entity.get("tableName") or not entity.get("createSql"):
                error(f"{path.name}: entity without tableName/createSql: {entity!r}")
        if snap_version == version and entity_count and len(entities) != entity_count:
            error(f"{path.name}: {len(entities)} entities in snapshot, "
                  f"@Database lists {entity_count}; regenerate the schema")
        setup = " ".join(str(q) for q in database.get("setupQueries", []))
        identity = str(database.get("identityHash", ""))
        if identity and setup and identity not in setup:
            warn(f"{path.name}: identityHash not present in setupQueries")


def check_readme(version: int) -> None:
    readme_path = ROOT / "README.md"
    if not readme_path.is_file():
        warn("README.md missing; skipping README schema-version check")
        return
    readme = readme_path.read_text(encoding="utf-8")
    stated: set[int] = set()
    for pattern in SCHEMA_PATTERNS:
        stated.update(int(v) for v in pattern.findall(readme))
    for value in sorted(stated):
        if version and value != version:
            error(f"README.md: states Room schema v{value}, @Database is v{version}")
    if stated:
        print(f"README.md: schema version(s) stated: {sorted(stated)}")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--strict", action="store_true",
                        help="treat warnings as errors")
    args = parser.parse_args()
    version, entity_count, package = database_annotation()
    print(f"@Database version={version}, entities={entity_count}, package={package}")
    if version:
        check_snapshots(version, entity_count, package)
        check_readme(version)
    print(f"Room schema check: {len(errors)} error(s), {len(warnings)} warning(s)")
    if errors or (args.strict and warnings):
        return 1
    print("Room schema snapshots in sync with @Database.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
