#!/usr/bin/env python3
"""Translation parity, format-string, plural and escaping checker.

Base locale: app/src/main/res/values/strings.xml (translatable strings,
plurals and string-arrays). Every values-<locale> directory is checked,
and the five shipped locales must exist.

Severity policy
---------------
* Missing/format/plural/escaping problems are errors, except:
* Bengali (values-bn) *missing keys* start as warnings so a translation
  backlog cannot break CI before it is cleared. Every missing Bengali key
  is still listed. Promote them to errors with --strict-bn (or --strict)
  once the backlog reaches zero, then drop the flag from CI.
* Locale-only (extra) keys are warnings: they may be deliberate.

Usage: python3 scripts/check_translations.py [--strict-bn] [--strict]
"""

import argparse
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES_DIR = ROOT / "app" / "src" / "main" / "res"
REQUIRED_LOCALES = ["values-hi", "values-mr", "values-gu", "values-ta", "values-bn"]
WARNING_MISSING = {"values-bn"}  # see severity policy above
QUANTITIES = {"zero", "one", "two", "few", "many", "other"}
FORMAT_RE = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])")
RAW_STRING_RE = re.compile(r'<string\b[^>]*\bname="([^"]+)"[^>]*>(.*?)</string>', re.S)
RAW_ITEM_RE = re.compile(r"<item\b[^>]*>(.*?)</item>", re.S)

errors: list[str] = []
warnings: list[str] = []


def error(msg: str) -> None:
    errors.append(msg)
    print(f"::error::{msg}")


def warn(msg: str) -> None:
    warnings.append(msg)
    print(f"::warning::{msg}")


def placeholders(text: str) -> dict[int, str]:
    """Map argument index -> conversion letter; unnumbered args are sequential."""
    result: dict[int, str] = {}
    sequential = 0
    for match in FORMAT_RE.finditer(text):
        conversion = match.group(2)
        if conversion == "%":
            continue
        if match.group(1):
            index = int(match.group(1))
        else:
            sequential += 1
            index = sequential
        result[index] = conversion.lower()
    return result


def check_escaping(label: str, raw: str) -> None:
    """Android requires an escaped apostrophe or wrapping in double quotes."""
    text = raw.strip()
    if len(text) >= 2 and text.startswith('"') and text.endswith('"'):
        return
    for match in re.finditer(r"'", text):
        if match.start() == 0 or text[match.start() - 1] != "\\":
            error(f"{label}: unescaped apostrophe; escape it or wrap in double quotes")
            return


class Resources:
    def __init__(self) -> None:
        self.strings: dict[str, str] = {}
        self.formatted: dict[str, bool] = {}
        self.plurals: dict[str, dict[str, str]] = {}
        self.arrays: dict[str, list[str]] = {}


def parse(path: Path, label: str) -> Resources:
    res = Resources()
    if not path.is_file():
        error(f"{label}: missing file {path.relative_to(ROOT)}")
        return res
    raw = path.read_text(encoding="utf-8")
    for name, body in RAW_STRING_RE.findall(raw):
        check_escaping(f"{label} string '{name}'", body)
    for body in RAW_ITEM_RE.findall(raw):
        check_escaping(f"{label} plural/array item", body)
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError as exc:
        error(f"{label}: XML parse error in {path.name}: {exc}")
        return res
    for child in root:
        name = child.attrib.get("name")
        if not name or child.attrib.get("translatable") == "false":
            continue
        if child.tag == "string":
            if name in res.strings:
                error(f"{label}: duplicate string '{name}'")
            res.strings[name] = "".join(child.itertext())
            res.formatted[name] = child.attrib.get("formatted") != "false"
        elif child.tag == "plurals":
            if name in res.plurals:
                error(f"{label}: duplicate plurals '{name}'")
            items: dict[str, str] = {}
            for item in child.findall("item"):
                qty = item.attrib.get("quantity", "")
                if qty not in QUANTITIES:
                    error(f"{label} plurals '{name}': invalid quantity '{qty}'")
                if qty in items:
                    error(f"{label} plurals '{name}': duplicate quantity '{qty}'")
                items[qty] = "".join(item.itertext())
            if "other" not in items:
                error(f"{label} plurals '{name}': missing required 'other' quantity")
            res.plurals[name] = items
        elif child.tag == "string-array":
            if name in res.arrays:
                error(f"{label}: duplicate string-array '{name}'")
            res.arrays[name] = ["".join(i.itertext()) for i in child.findall("item")]
    return res


def compare_format(label: str, key: str, base_text: str, text: str) -> None:
    base_ph, ph = placeholders(base_text), placeholders(text)
    if base_ph != ph:
        error(f"{label} '{key}': format placeholders {ph} do not match base {base_ph} "
              f"(base={base_text!r}, translation={text!r})")


def report_missing(locale: str, kind: str, missing: list[str], strict_bn: bool) -> None:
    if not missing:
        return
    as_warning = locale in WARNING_MISSING and not strict_bn
    emit = warn if as_warning else error
    emit(f"{locale}: {len(missing)} missing {kind} key(s) vs values/strings.xml")
    for key in missing:  # full per-locale list, never truncated
        emit(f"{locale}: missing {kind} '{key}'")
    if as_warning:
        warn(f"{locale}: missing keys are warnings for now; use --strict-bn to enforce")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--strict-bn", action="store_true",
                        help="treat missing Bengali keys as errors")
    parser.add_argument("--strict", action="store_true",
                        help="treat warnings (incl. Bengali backlog) as errors")
    args = parser.parse_args()
    strict_bn = args.strict_bn or args.strict
    base = parse(RES_DIR / "values" / "strings.xml", "values")
    print(f"Base: {len(base.strings)} strings, {len(base.plurals)} plurals, "
          f"{len(base.arrays)} string-arrays")
    locales = sorted(p.name for p in RES_DIR.glob("values-*") if p.is_dir() and p.name != "values-night")
    for required in REQUIRED_LOCALES:
        if required not in locales:
            error(f"required locale directory missing: {required}")
    for locale in locales:
        loc = parse(RES_DIR / locale / "strings.xml", locale)
        missing = sorted(set(base.strings) - set(loc.strings))
        report_missing(locale, "string", missing, strict_bn)
        for key in sorted(set(loc.strings) - set(base.strings)):
            warn(f"{locale}: extra string '{key}' not in base (locale-only?)")
        for key in sorted(set(base.strings) & set(loc.strings)):
            if not loc.strings[key].strip() and base.strings[key].strip():
                error(f"{locale} '{key}': empty translation")
            if base.formatted.get(key, True):
                compare_format(locale, key, base.strings[key], loc.strings[key])
        report_missing(locale, "plurals", sorted(set(base.plurals) - set(loc.plurals)), strict_bn)
        for key in sorted(set(base.plurals) & set(loc.plurals)):
            # Quantity sets legitimately differ per CLDR rules; 'other' is
            # required (checked in parse) and each quantity present must keep
            # the base placeholders for that quantity (or 'other').
            for qty, text in sorted(loc.plurals[key].items()):
                base_text = base.plurals[key].get(qty, base.plurals[key].get("other", ""))
                compare_format(locale, f"{key}[{qty}]", base_text, text)
        report_missing(locale, "string-array", sorted(set(base.arrays) - set(loc.arrays)), strict_bn)
        for key in sorted(set(base.arrays) & set(loc.arrays)):
            if len(loc.arrays[key]) != len(base.arrays[key]):
                error(f"{locale} string-array '{key}': {len(loc.arrays[key])} items, "
                      f"base has {len(base.arrays[key])}")
            for i, (b, t) in enumerate(zip(base.arrays[key], loc.arrays[key])):
                compare_format(locale, f"{key}[{i}]", b, t)
        print(f"{locale}: {len(loc.strings)} strings, {len(loc.plurals)} plurals, "
              f"{len(loc.arrays)} string-arrays, {len(missing)} missing strings")
    print(f"Translation check: {len(errors)} error(s), {len(warnings)} warning(s)")
    if errors or (args.strict and warnings):
        return 1
    print("All locales in sync (warnings above do not fail the check).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
