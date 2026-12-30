"""Validate public GitHub release metadata without downloading or installing APKs."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import urllib.request


def check(apk, releases):
    match = re.fullmatch(r"Shiori-(\d+\.\d+\.\d+(?:-(?:alpha|beta|rc)\d+)?)-(perf|debug|release)-(arm64|arm64-v8a|armeabi-v7a|x86|x86_64|universal)\.apk", apk.name)
    if not match:
        raise SystemExit("Unexpected APK filename")
    tag = "v" + match[1]
    release = next((r for r in releases if r["tag_name"] == tag and not r.get("draft")), None)
    if not release:
        raise SystemExit(f"Missing tag {tag} in the latest ten published releases")
    asset = next((a for a in release["assets"] if a["name"] == apk.name), None)
    if not asset:
        raise SystemExit(f"Missing {apk.name}")
    url = f"https://github.com/996007-hou/Shiori-Open/releases/download/{tag}/{apk.name}"
    if asset["browser_download_url"] != url or asset["size"] != apk.stat().st_size:
        raise SystemExit("URL or size mismatch")
    with apk.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    if asset.get("digest") != "sha256:" + digest:
        raise SystemExit("SHA-256 mismatch or missing digest")
    print(tag, apk.name, digest, "preview" if release.get("prerelease") else "stable")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--fixture", type=Path, help="Local releases JSON for offline checks")
    args = parser.parse_args()
    if args.fixture:
        releases = json.loads(args.fixture.read_text(encoding="utf-8"))
    else:
        with urllib.request.urlopen("https://api.github.com/repos/996007-hou/Shiori-Open/releases?per_page=10", timeout=15) as response:
            releases = json.load(response)
    check(args.apk, releases)
