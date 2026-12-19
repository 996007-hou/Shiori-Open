"""Prepare hash-pinned upstream inputs for the Shiori Android ARM64 developer build."""
import argparse
import hashlib
import shutil
import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.request import Request, urlopen
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ABI = "arm64-v8a"
NCNN = "ncnn-20240410-android-vulkan"
CLOUDSTREAM = "cloudstream3-library-jvm-1.0.1.jar"
FROSTWIRE = "https://github.com/frostwire/frostwire-jlibtorrent/releases/download/release/2.0.12.9"
INPUTS = {
    CLOUDSTREAM: (
        "https://api.github.com/repos/Kototoro-app/Kototoro/contents/app/libs/"
        + CLOUDSTREAM + "?ref=031a395127000d4c14bc391e63eb831e2648368c",
        "0a281a34bc4335f024b9bf0ac55ba341d7ae99f5b8918c692c669d7d0bed600e",
    ),
    "jlibtorrent-2.0.12.9.jar": (
        FROSTWIRE + "/jlibtorrent-2.0.12.9.jar",
        "c96316e640397249ecfbbe56c355afef472190b8d47d51a94a03e47eb60c219a",
    ),
    "jlibtorrent-android-arm64-2.0.12.9.jar": (
        FROSTWIRE + "/jlibtorrent-android-arm64-2.0.12.9.jar",
        "8e48600b74a9f497ce2c7e1e6a025ce550f039658baef986ad634298758d5b9d",
    ),
    "jlibtorrent-android-arm-2.0.12.9.jar": (
        FROSTWIRE + "/jlibtorrent-android-arm-2.0.12.9.jar",
        "b0e30228219255a21a7c358045424f2ae50a7624f3729918223e27bc5389679c",
    ),
    "jlibtorrent-android-x86-2.0.12.9.jar": (
        FROSTWIRE + "/jlibtorrent-android-x86-2.0.12.9.jar",
        "6246a6fde32660c859b32b8511e06a4d6448db4a1992c22139f65d02cdaf8b89",
    ),
    "jlibtorrent-android-x86_64-2.0.12.9.jar": (
        FROSTWIRE + "/jlibtorrent-android-x86_64-2.0.12.9.jar",
        "79e933f021f3cf94953d7b33cd37fe212412367b4d87780a601483530e7b1680",
    ),
    NCNN + ".zip": (
        "https://github.com/Tencent/ncnn/releases/download/20240410/" + NCNN + ".zip",
        "352f7f6b11e862c72b72de4b8133e0b237b43d030c079aa8ed653f3c8e944580",
    ),
}


def checked_download(cache, name):
    url, expected = INPUTS[name]
    cached = cache / name
    if not cached.exists():
        request = Request(url, headers={
            "User-Agent": "Shiori-build-inputs",
            "Accept": "application/vnd.github.raw+json" if name == CLOUDSTREAM else "*/*",
        })
        with TemporaryDirectory(dir=cache) as tmp:
            staged = Path(tmp) / name
            with urlopen(request, timeout=120) as response, staged.open("wb") as out:
                shutil.copyfileobj(response, out)
            if digest(staged) != expected:
                raise ValueError(f"Downloaded {name} failed SHA-256 verification")
            staged.replace(cached)
    if digest(cached) != expected:
        raise ValueError(f"Cached {name} failed SHA-256 verification")
    return cached


def digest(path):
    with path.open("rb") as data:
        return hashlib.file_digest(data, "sha256").hexdigest()


def place(target, data):
    if target.exists():
        if target.read_bytes() != data:
            raise ValueError(f"Refusing to replace different contents: {target}")
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    with target.open("xb") as out:
        out.write(data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ndk", required=True, type=Path, help="Unpacked official NDK r28")
    parser.add_argument("--cache", default=ROOT / ".shiori-build-inputs", type=Path)
    parser.add_argument("--djl-native-dir", type=Path, help="Optional directory containing previously downloaded official DJL libraries")
    args = parser.parse_args()
    args.cache.mkdir(parents=True, exist_ok=True)
    for name in INPUTS:
        if name.endswith(".jar"):
            place(ROOT / "app/libs" / name, checked_download(args.cache, name).read_bytes())
    prefix = f"{NCNN}/{ABI}/lib/"
    allow = {
        "libGenericCodeGen.a", "libMachineIndependent.a", "libOGLCompiler.a",
        "libOSDependent.a", "libSPIRV.a", "libglslang-default-resource-limits.a",
        "libglslang.a", "libncnn.a",
    }
    with ZipFile(checked_download(args.cache, NCNN + ".zip")) as ncnn:
        for name in sorted(allow):
            place(ROOT / "app/src/main/cpp/ncnn" / (prefix + name), ncnn.read(prefix + name))
    native = ROOT / "app/src/main/jniLibs"
    subprocess.run([sys.executable, str(ROOT / "scripts/prepare_ndk_libcxx.py"),
                    "--ndk", str(args.ndk), "--output", str(native), "--abi", ABI], check=True)
    tokenizer = ROOT / "app/libs/tokenizer-native-0.38.0.aar"
    with TemporaryDirectory(dir=args.cache) as tmp:
        generated = Path(tmp) / tokenizer.name
        command = [sys.executable, str(ROOT / "scripts/rebuild_tokenizer_native_aar.py"),
                   "--output", str(generated)]
        if args.djl_native_dir:
            command.extend(["--native-dir", str(args.djl_native_dir)])
        subprocess.run(command, check=True)
        if tokenizer.exists():
            with ZipFile(tokenizer) as old, ZipFile(generated) as new:
                if set(old.namelist()) != set(new.namelist()) or any(
                    old.read(name) != new.read(name) for name in new.namelist()
                ):
                    raise ValueError(f"Existing tokenizer AAR differs: {tokenizer}")
        else:
            place(tokenizer, generated.read_bytes())
    print("Prepared the ARM64 developer build inputs.")


if __name__ == "__main__":
    main()
