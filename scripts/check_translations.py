#!/usr/bin/env python3
"""Translation Key, Plural & Placeholder Sync Verification Tool for Annapurna."""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES_DIR = ROOT / "app" / "src" / "main" / "res"
BASE_STRINGS = RES_DIR / "values" / "strings.xml"
TARGET_LOCALES = ["values-hi", "values-mr", "values-gu", "values-ta", "values-bn"]

PLACEHOLDER_RE = re.compile(r"%(?:\d+\$)?[sdif]")


def parse_resources(xml_path: Path) -> tuple[dict[str, str], dict[str, dict[str, str]]]:
    strings: dict[str, str] = {}
    plurals: dict[str, dict[str, str]] = {}
    if not xml_path.is_file():
        return strings, plurals
    tree = ET.parse(xml_path)
    root = tree.getroot()
    for child in root.findall("string"):
        name = child.attrib.get("name")
        if name:
            strings[name] = "".join(child.itertext())
    for child in root.findall("plurals"):
        name = child.attrib.get("name")
        if name:
            items: dict[str, str] = {}
            for item in child.findall("item"):
                qty = item.attrib.get("quantity")
                if qty:
                    items[qty] = "".join(item.itertext())
            plurals[name] = items
    return strings, plurals


def placeholder_set(text: str) -> list[str]:
    return sorted(PLACEHOLDER_RE.findall(text))


def main() -> int:
    base_strings, base_plurals = parse_resources(BASE_STRINGS)
    print(f"Base strings.xml: {len(base_strings)} strings, {len(base_plurals)} plurals")

    failed = False
    for loc in TARGET_LOCALES:
        loc_path = RES_DIR / loc / "strings.xml"
        loc_strings, loc_plurals = parse_resources(loc_path)

        missing_strings = sorted(set(base_strings) - set(loc_strings))
        missing_plurals = sorted(set(base_plurals) - set(loc_plurals))

        placeholder_mismatches = []
        for key, base_val in base_strings.items():
            if key in loc_strings:
                if placeholder_set(base_val) != placeholder_set(loc_strings[key]):
                    placeholder_mismatches.append(key)

        print(
            f"[{loc}] Strings: {len(loc_strings)} (missing {len(missing_strings)}) | "
            f"Plurals: {len(loc_plurals)} (missing {len(missing_plurals)}) | "
            f"Placeholder mismatches: {len(placeholder_mismatches)}"
        )
        if missing_strings:
            failed = True
            print(f"  Missing strings in {loc}: {missing_strings[:10]}")
        if missing_plurals:
            failed = True
            print(f"  Missing plurals in {loc}: {missing_plurals[:10]}")
        if placeholder_mismatches:
            failed = True
            print(f"  Placeholder mismatches in {loc}: {placeholder_mismatches[:10]}")

    if failed:
        print("\nTranslation check FAILED: fix missing keys or placeholder mismatches above.")
        return 1
    print("\nAll translation keys, plurals, and placeholders are 100% in sync!")
    return 0


if __name__ == "__main__":
    sys.exit(main())
