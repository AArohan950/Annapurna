#!/usr/bin/env python3
"""Release Changelog & Release Notes Synthesizer for Annapurna."""

import subprocess
import sys

def main() -> int:
    try:
        log_out = subprocess.check_output(
            ["git", "log", "--oneline", "-n", "15"],
            text=True
        )
        print("Recent Annapurna Commit History:")
        print("=" * 50)
        print(log_out.strip())
        print("=" * 50)
    except Exception as exc:
        print(f"Error fetching git log: {exc}")
    return 0

if __name__ == "__main__":
    sys.exit(main())


def changelog_target() -> str:
    """Parse versionCode from Gradle; target the en-US changelogs directory."""
    import pathlib
    import re

    gradle = pathlib.Path("app/build.gradle.kts").read_text(encoding="utf-8")
    match = re.search(r"versionCode\s*=\s*(\d+)", gradle)
    version_code = match.group(1) if match else "unknown"
    return f"fastlane/metadata/android/en-US/changelogs/{version_code}.txt"
