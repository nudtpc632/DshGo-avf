#!/usr/bin/env python3
"""Check JNI class definitions in the actual R8 output, not just DEX string references.

Also checks that a bundled libvsock_client.so exports every JNI symbol Vsock.kt
declares: a stale library once shipped without shutdownNative and crashed every
engine stop (issue #37). The expected symbol list is derived from the Kotlin
external declarations, not maintained by hand.
"""

import argparse
from pathlib import Path
import re
import struct
import zipfile


REQUIRED_CLASSES = {
    # A skipped Flutter plugin generation leaves libdartjni.so uninitialized at startup.
    "Lio/flutter/plugins/GeneratedPluginRegistrant;",
    "Lai/onnxruntime/OrtException;",
    "Lai/onnxruntime/OrtSession;",
    "Lai/onnxruntime/OnnxTensor;",
    "Lai/onnxruntime/TensorInfo;",
}

ROOT = Path(__file__).resolve().parent.parent
VSOCK_KOTLIN = ROOT / "app/android/app/src/main/kotlin/io/github/ccch1mneyyy/dsh_app/runtime/avf/Vsock.kt"
VSOCK_LIB = re.compile(r"lib/[^/]+/libvsock_client\.so")
# JNI name mangling: '.' and '_' in the class path become '_1'.
VSOCK_CLASS_MANGLED = "Java_io_github_ccch1mneyyy_dsh_1app_runtime_avf_Vsock_"


class ApkJniError(ValueError):
    pass


def vsock_required_symbols(kotlin_source: Path = VSOCK_KOTLIN) -> set[str]:
    """JNI symbols for every external fun in Vsock.kt (@JvmName wins over the Kotlin name)."""
    text = kotlin_source.read_text(encoding="utf-8")
    symbols = set()
    for line in text.splitlines():
        match = re.search(r"\bexternal\s+fun\s+(\w+)\s*\(", line)
        if not match:
            continue
        jvm_name = re.search(r'@JvmName\("(\w+)"\)', line)
        name = jvm_name.group(1) if jvm_name else match.group(1)
        symbols.add(VSOCK_CLASS_MANGLED + name.replace("_", "_1"))
    if not symbols:
        raise ApkJniError(f"No external fun declarations found in {kotlin_source}")
    return symbols


def check_vsock_symbols(apk: zipfile.ZipFile) -> None:
    """Every bundled libvsock_client.so must export all declared JNI symbols.

    The dynamic string table (.dynstr) holds every exported symbol name; a
    name present there is exported (the library has no hidden local symbols
    with these names). Absent library = AVF not bundled, nothing to check.
    """
    libs = [name for name in apk.namelist() if VSOCK_LIB.fullmatch(name)]
    if not libs:
        return
    required = vsock_required_symbols()
    for name in libs:
        data = apk.read(name)
        missing = {symbol for symbol in required if symbol.encode("ascii") + b"\x00" not in data}
        if missing:
            raise ApkJniError(
                f"{name} is missing JNI symbols (stale libvsock_client.so? rebuild with "
                f"runtime/vm/build-vsock-jni.sh): " + ", ".join(sorted(missing)))


def dex_classes(data: bytes) -> set[str]:
    """Read class_def -> type_id -> string_id for standard little-endian DEX files."""
    if (len(data) < 112 or not re.fullmatch(rb"dex\n[0-9]{3}\x00", data[:8])
            or struct.unpack_from("<III", data, 32) != (len(data), 112, 0x12345678)):
        raise ApkJniError("Invalid or unsupported DEX header")

    def table(offset: int, width: int) -> tuple[int, int]:
        count, start = struct.unpack_from("<II", data, offset)
        if count and (start < 112 or start + count * width > len(data)):
            raise ApkJniError("DEX table extends outside the file")
        return count, start

    strings, string_ids = table(56, 4)
    types, type_ids = table(64, 4)
    classes, class_defs = table(96, 32)
    result = set()
    for i in range(classes):
        type_id = struct.unpack_from("<I", data, class_defs + i * 32)[0]
        if type_id >= types:
            raise ApkJniError("Invalid DEX class type index")
        string_id = struct.unpack_from("<I", data, type_ids + type_id * 4)[0]
        if string_id >= strings:
            raise ApkJniError("Invalid DEX descriptor string index")
        pos = struct.unpack_from("<I", data, string_ids + string_id * 4)[0]
        # A string_data_item starts with its UTF-16 length encoded as ULEB128.
        for _ in range(5):
            if pos >= len(data):
                raise ApkJniError("Truncated DEX descriptor")
            byte = data[pos]
            pos += 1
            if byte < 128:
                break
        else:
            raise ApkJniError("Invalid DEX descriptor length")
        try:
            end = data.index(0, pos)
        except ValueError as error:
            raise ApkJniError("Unterminated DEX descriptor") from error
        # Required JNI names are ASCII; do not need a full MUTF-8 decoder for other classes.
        result.add(data[pos:end].decode("ascii", errors="replace"))
    return result


def check_apk_jni(path: Path) -> None:
    defined = set()
    try:
        with zipfile.ZipFile(path) as apk:
            dex_files = [name for name in apk.namelist() if re.fullmatch(r"classes(?:[2-9]|[1-9][0-9]+)?\.dex", name)]
            if not dex_files:
                raise ApkJniError("APK contains no classes*.dex")
            for name in dex_files:
                defined.update(dex_classes(apk.read(name)))
            check_vsock_symbols(apk)
    except (OSError, zipfile.BadZipFile) as error:
        raise ApkJniError(f"Cannot inspect APK: {error}") from error
    missing = REQUIRED_CLASSES - defined
    if missing:
        raise ApkJniError("APK is missing class definitions (check Flutter plugin generation and R8 keep rules): "
                          + ", ".join(sorted(missing)))


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    try:
        check_apk_jni(args.apk)
    except ApkJniError as error:
        parser.exit(1, f"APK JNI check failed: {error}\n")
    print("APK JNI class definitions preserved")


if __name__ == "__main__":
    main()
