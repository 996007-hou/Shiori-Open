#!/usr/bin/env python3
"""Repackage verified official DJL 0.38.0 Android tokenizer libraries into a native-only AAR."""
import argparse
import hashlib
import io
from pathlib import Path
from urllib.request import urlopen
from zipfile import ZipFile, ZIP_DEFLATED

BASE_URL = "https://publish.djl.ai/tokenizers/0.21.0/jnilib/0.38.0/android"
SHA256 = {
    "arm64-v8a": "babab6627030e358589f6971dab1cdf08b79f7205070b21a98eaaf68f960c2ca",
    "armeabi-v7a": "800e3ad38a09c37bd425f4ba2ce9acd09f0dfeffe78730fa0cad71f455b4dd80",
    "x86": "73d582fd3b691f416227004cd2084ec23aef1545448863037348fa438a739fde",
    "x86_64": "43fc23a5569ead231a408ecd6a0ff964f86fe5cab05b092bda3bacd0c1f4845a",
}
MANIFEST = """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="ai.djl.android.tokenizer_native" >
    <uses-sdk android:minSdkVersion="21" />
</manifest>
"""
AAR_METADATA = """aarFormatVersion=1.0
aarMetadataVersion=1.0
minCompileSdk=1
minCompileSdkExtension=0
minAndroidGradlePluginVersion=1.0.0
coreLibraryDesugaringEnabled=false
"""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--native-dir", type=Path,
                        help="Use ABIs in <directory>/<abi>/libdjl_tokenizer.so instead of downloading.")
    args = parser.parse_args()
    binaries = {}
    for abi, expected in SHA256.items():
        if args.native_dir:
            data = (args.native_dir / abi / "libdjl_tokenizer.so").read_bytes()
        else:
            with urlopen(f"{BASE_URL}/{abi}/libdjl_tokenizer.so", timeout=120) as response:
                data = response.read()
        actual = hashlib.sha256(data).hexdigest()
        if actual != expected:
            raise ValueError(f"Incorrect SHA-256 for {abi}: {actual}")
        binaries[abi] = data

    classes = io.BytesIO()
    with ZipFile(classes, "w"):
        pass
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(args.output, "x", ZIP_DEFLATED) as aar:
        aar.writestr("AndroidManifest.xml", MANIFEST)
        aar.writestr("R.txt", b"")
        aar.writestr("proguard.txt", b"")
        aar.writestr("classes.jar", classes.getvalue())
        aar.writestr("META-INF/com/android/build/gradle/aar-metadata.properties", AAR_METADATA)
        for abi, data in binaries.items():
            aar.writestr(f"jni/{abi}/libdjl_tokenizer.so", data)
    print(f"Verified native-only AAR: {args.output}")


if __name__ == "__main__":
    main()
