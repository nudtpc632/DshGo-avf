"""Exercise actual DEX class-definition tables; no SDK, APK build or network."""

from pathlib import Path
import struct
import tempfile
import unittest
import zipfile

from check_apk_jni import (ApkJniError, REQUIRED_CLASSES, VSOCK_CLASS_MANGLED,
                           check_apk_jni, dex_classes, vsock_required_symbols)


def dex_fixture(defined, referenced=()):
    """Minimal DEX index-table fixture; references alone must never satisfy a definition."""
    names = sorted(set(defined) | set(referenced))
    string_ids = 112
    type_ids = string_ids + 4 * len(names)
    class_defs = type_ids + 4 * len(names)
    data = bytearray(class_defs + 32 * len(defined))
    data[:8] = b"dex\n039\x00"
    struct.pack_into("<II", data, 36, 112, 0x12345678)
    struct.pack_into("<II", data, 56, len(names), string_ids)
    struct.pack_into("<II", data, 64, len(names), type_ids)
    struct.pack_into("<II", data, 96, len(defined), class_defs)
    for i, name in enumerate(names):
        struct.pack_into("<I", data, string_ids + i * 4, len(data))
        struct.pack_into("<I", data, type_ids + i * 4, i)
        data.extend(bytes([len(name)]) + name.encode("ascii") + b"\x00")
    for i, name in enumerate(sorted(defined)):
        struct.pack_into("<I", data, class_defs + i * 32, names.index(name))
    struct.pack_into("<I", data, 32, len(data))
    return bytes(data)


class ApkJniTest(unittest.TestCase):
    def check(self, entries):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "app.apk"
            with zipfile.ZipFile(path, "w") as apk:
                for name, data in entries.items():
                    apk.writestr(name, data)
            check_apk_jni(path)

    def test_required_class_definitions_pass(self):
        self.check({"classes.dex": dex_fixture(REQUIRED_CLASSES)})

    def test_descriptor_strings_and_type_references_do_not_count_as_definitions(self):
        with self.assertRaisesRegex(ApkJniError, "OrtException"):
            self.check({"classes.dex": dex_fixture(set(), REQUIRED_CLASSES)})

    def test_renamed_exception_class_fails(self):
        defined = REQUIRED_CLASSES - {"Lai/onnxruntime/OrtException;"} | {"La/b;"}
        with self.assertRaisesRegex(ApkJniError, "OrtException"):
            self.check({"classes.dex": dex_fixture(defined)})

    def test_jni_plugin_without_flutter_registrant_fails(self):
        registrant = "Lio/flutter/plugins/GeneratedPluginRegistrant;"
        defined = REQUIRED_CLASSES - {registrant} | {"Lcom/github/dart_lang/jni/JniPlugin;"}
        with self.assertRaisesRegex(ApkJniError, "GeneratedPluginRegistrant"):
            self.check({"classes.dex": dex_fixture(defined, {registrant})})

    def test_class_definitions_across_secondary_dex_files_pass(self):
        for name in ("classes2.dex", "classes10.dex"):
            with self.subTest(name=name):
                self.check({"classes.dex": dex_fixture(set()), name: dex_fixture(REQUIRED_CLASSES)})

    def test_no_dex_and_invalid_dex_fail_instead_of_skipping(self):
        for entries in ({}, {"classes.dex": b"not a DEX"}):
            with self.subTest(entries=entries), self.assertRaises(ApkJniError):
                self.check(entries)

    def test_out_of_bounds_tables_and_class_indices_fail(self):
        original = dex_fixture(REQUIRED_CLASSES)
        for offset, value in ((100, len(original)), (struct.unpack_from("<I", original, 100)[0], 0xFFFFFFFF)):
            data = bytearray(original)
            struct.pack_into("<I", data, offset, value)
            with self.subTest(offset=offset), self.assertRaises(ApkJniError):
                dex_classes(bytes(data))


class VsockSymbolTest(unittest.TestCase):
    """The vsock gate derives its symbol list from Vsock.kt, not a hand-kept copy."""

    def test_required_symbols_match_the_kotlin_declarations(self):
        symbols = vsock_required_symbols()
        # shutdownNative is the symbol the stale v1.7.0-avf.4 library lacked (issue #37).
        self.assertIn(VSOCK_CLASS_MANGLED + "shutdownNative", symbols)
        self.assertEqual(symbols, {VSOCK_CLASS_MANGLED + name for name in
                                   ("connectNative", "listenNative", "acceptNative",
                                    "shutdownNative", "read", "write", "close")})

    def so_fixture(self, symbols):
        # A .dynstr-like blob: each exported name NUL-terminated, as in a real ELF.
        return b"\x00" + b"\x00".join(s.encode("ascii") for s in symbols) + b"\x00"

    def check_with_so(self, symbols):
        self.check({"classes.dex": dex_fixture(REQUIRED_CLASSES),
                    "lib/arm64-v8a/libvsock_client.so": self.so_fixture(symbols)})

    def check(self, entries):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "app.apk"
            with zipfile.ZipFile(path, "w") as apk:
                for name, data in entries.items():
                    apk.writestr(name, data)
            check_apk_jni(path)

    def test_complete_library_passes(self):
        self.check_with_so(vsock_required_symbols())

    def test_stale_library_missing_shutdown_native_fails(self):
        stale = vsock_required_symbols() - {VSOCK_CLASS_MANGLED + "shutdownNative"}
        with self.assertRaisesRegex(ApkJniError, "shutdownNative"):
            self.check_with_so(stale)

    def test_no_vsock_library_is_not_an_error(self):
        # AVF not bundled (e.g. x64): the class gate still applies, vsock is skipped.
        self.check({"classes.dex": dex_fixture(REQUIRED_CLASSES)})

    def test_every_bundled_abi_is_checked(self):
        complete = self.so_fixture(vsock_required_symbols())
        stale = self.so_fixture(vsock_required_symbols() - {VSOCK_CLASS_MANGLED + "shutdownNative"})
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "app.apk"
            with zipfile.ZipFile(path, "w") as apk:
                apk.writestr("classes.dex", dex_fixture(REQUIRED_CLASSES))
                apk.writestr("lib/arm64-v8a/libvsock_client.so", complete)
                apk.writestr("lib/x86_64/libvsock_client.so", stale)
            with self.assertRaisesRegex(ApkJniError, "x86_64"):
                check_apk_jni(path)


if __name__ == "__main__":
    unittest.main()
