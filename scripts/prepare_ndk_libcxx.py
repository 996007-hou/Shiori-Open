"""Supply pinned Android NDK r28 libc++ files for a local Shiori build."""
import argparse
import hashlib
from pathlib import Path

LIBRARIES = {
    "arm64-v8a": ("aarch64-linux-android", "ee66b768f37c9fc5e8b9a0f926e57400101307c8bdcbc59ff4c07b55f93590e7"),
    "armeabi-v7a": ("arm-linux-androideabi", "835c589f8199a35f135c960fa36b05ee2682382a6b4218f1a7a354713665135c"),
    "x86": ("i686-linux-android", "9a8ce7e9b7339d782e807b7d203271791dd21d8be6028f3861122b412af7905b"),
    "x86_64": ("x86_64-linux-android", "69d9c9695dd3bc15440c1e348abb4be2ecb67497095940e5c0f1ce0cfe7b10c6"),
}


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--ndk", required=True, type=Path, help="An unpacked official Android NDK r28")
    cli.add_argument("--output", required=True, type=Path, help="Destination such as app/src/main/jniLibs")
    cli.add_argument("--abi", action="append", choices=LIBRARIES)
    args = cli.parse_args()
    ndk_libs = args.ndk / "toolchains/llvm/prebuilt"
    pending = []
    for abi in args.abi or LIBRARIES:
        triple, expected = LIBRARIES[abi]
        matches = list(ndk_libs.glob(f"*/sysroot/usr/lib/{triple}/libc++_shared.so"))
        if len(matches) != 1:
            cli.error(f"Expected one NDK libc++_shared.so for {abi}")
        data = matches[0].read_bytes()
        if hashlib.sha256(data).hexdigest() != expected:
            cli.error(f"Official r28 checksum mismatch for {abi}")
        dest = args.output / abi / "libc++_shared.so"
        if dest.exists() and dest.read_bytes() != data:
            cli.error(f"Refusing to overwrite a different file: {dest}")
        pending.append((dest, data))
    for dest, data in pending:
        dest.parent.mkdir(parents=True, exist_ok=True)
        if not dest.exists():
            with dest.open("xb") as f:
                f.write(data)
        print(dest)


if __name__ == "__main__":
    main()
