# Building DSHGO-AVF on Windows / WSL

This guide distills the full workflow and the pitfalls hit while building v1.7.0-avf.6 / avf.7 on Windows + WSL2 (issue #45). A native Linux build machine needs none of the line-ending, proxy, or font workarounds — those are Windows-specific.

Target artifact: the AVF (noproot) arm64 release APK. The standard PRoot build follows the same flow plus the full `runtime/build-runtime.sh` outputs.

## 1. Environment

### 1.1 Windows side

| Tool | Version (tested) | Install |
|---|---|---|
| Git for Windows | any recent | includes Git Bash (`C:\Program Files\Git\bin\bash.exe`) |
| Flutter SDK | 3.50.x stable | `git clone --depth 1 -b stable https://gitee.com/mirrors/Flutter.git C:\flutter` (Gitee mirror when GitHub direct is reset) |
| Java JDK | 17 (Temurin) | `winget install EclipseAdoptium.Temurin.17.JDK` |
| Android SDK | platforms 34/35/36 + build-tools + NDK r28c | Android Studio or `sdkmanager`; Gradle auto-downloads the NDK |
| Python | 3.12 | `winget install Python.Python.3.12`; **disable the WindowsApps python stub aliases** and put a `python3` sh wrapper forwarding to the real python in `C:\Users\<you>\bin` (so Git Bash finds `python3`) |
| adb | Platform Tools | `winget install Google.PlatformTools` |

Permanent user environment: `JAVA_HOME`, `ANDROID_SDK_ROOT`/`ANDROID_HOME`, `FLUTTER_GIT_URL=https://gitee.com/mirrors/Flutter.git` (silences the flutter doctor warning for mirror clones); PATH gets `C:\flutter\bin`, JDK bin, platform-tools, the Python dir.

### 1.2 WSL2 + Ubuntu 24.04

The VM image (`runtime/build-vm-image.sh`) builds only on Linux x86_64 (fakeroot + mkfs.ext4 + aarch64 cross-compilation). If you would rather not install WSL locally, run the VM image workflow (`gh workflow run vm-image.yml`) and unpack the `vm-image-arm64-v8a` artifact into `runtime/out-vm/`.

```powershell
# Elevated feature enable (one reboot required)
dism /online /enable-feature /featurename:Microsoft-Windows-Subsystem-Linux /all /norestart
dism /online /enable-feature /featurename:VirtualMachinePlatform /all /norestart
# After reboot: the WSL store package downloads from GitHub (blocked in CN);
# fetch the msixbundle via a proxy and install manually
curl.exe -L -o Microsoft.WSL.msixbundle "https://gh-proxy.com/https://github.com/microsoft/WSL/releases/download/3.0.5/Microsoft.WSL_3.0.5.0_x64_ARM64.msixbundle"
Add-AppxPackage .\Microsoft.WSL.msixbundle   # elevated
# Ubuntu 24.04 via winget (Microsoft CDN, reachable in CN)
winget install Canonical.Ubuntu.2404
ubuntu2404.exe install --root
```

Inside WSL:

```bash
sudo apt-get update
sudo apt-get install -y fakeroot e2fsprogs gcc-aarch64-linux-gnu python3 zstd unzip dos2unix
# Node 24 (Ubuntu's 18 is too old; DSH needs 24)
curl -fsSL https://deb.nodesource.com/setup_24.x | sudo -E bash -
sudo apt-get install -y nodejs
# NDK r28c Linux build (dl.google.com reachable in CN, ~10MB/s)
curl -fSL -o /tmp/ndk.zip https://dl.google.com/android/repository/android-ndk-r28c-linux.zip
sudo unzip -q /tmp/ndk.zip -d /opt/ && sudo mv /opt/android-ndk-r28c /opt/android-ndk
```

> **Pitfall**: without `zstd`, rtbuild.py fails unpacking .deb files with `PermissionError: zstd`; without `unzip`, the NDK extraction fails. Neither is in Ubuntu's default install.

## 2. Repository and line endings (the biggest pitfall)

Windows git defaults to `autocrlf=true`; checkout converts `.sh`/`.py` to CRLF. bash parses `set -euo pipefail\r` and reports `pipefail: invalid option name`.

```bash
# Inside WSL, before building (the extension-less runtime/vm/init is the easiest to miss!)
cd /mnt/c/<path>/DshGo-avf
dos2unix runtime/build-vm-image.sh runtime/build-runtime.sh runtime/vm/build-vsock-jni.sh \
         runtime/vm/init runtime/lib/*.py
```

- **`runtime/vm/init` has no extension**; a `*.sh`/`*.py` batch conversion misses it. A CRLF init inside the ext4 makes the kernel shebang parser include `\r` → `Requested init /init failed (error -2)` → the guest panics in a loop (issue #41).
- Since avf.6, `build-vm-image.sh` strips CR from init/vm-ctl/phone text files at image assembly as a safety net, but **the scripts themselves** still need LF for bash to run them.
- The init shebang is `#!/usr/bin/sh` (→ dash). **Do not revert to `#!/usr/bin/busybox sh`**: Ubuntu 24.04's busybox-static is compiled without the sh applet and dies with `sh: applet not found`.
- After building, `git checkout -- runtime/ tooling/` restores the line-ending noise (git re-normalizes per autocrlf; no real content diff).

## 3. Build commands

```bash
# Inside WSL: VM image (~20 min, outputs runtime/out-vm/)
export NDK_DIR=/opt/android-ndk
bash runtime/build-vm-image.sh arm64-v8a

# PRoot JNI quartet + manifest (noproot still needs the manifest and jniLibs; the rootfs archive can go)
bash runtime/build-runtime.sh arm64-v8a
# noproot: delete rootfs/rootfsBytes/rootfsSha256/rootfsFormat/tarSha256/tarBytes from manifest.json
# and remove assets/runtime/rootfs-arm64-v8a.tar.xz (check_runtime_bundle.py accepts no-rootfs schema-1)
```

```powershell
# Windows side: APK (Git Bash; ~15-20 min)
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
$env:PATH = "C:\flutter\bin;$env:JAVA_HOME\bin;C:\Users\kylin\AppData\Local\Android\Sdk\platform-tools;C:\Users\kylin\AppData\Local\Programs\Python\Python312;C:\Users\kylin\bin;$env:PATH"
$env:ANDROID_SDK_ROOT = "C:\Users\kylin\AppData\Local\Android\Sdk"; $env:ANDROID_HOME = $env:ANDROID_SDK_ROOT
$env:FLUTTER_GIT_URL = "https://gitee.com/mirrors/Flutter.git"
& "C:\Program Files\Git\bin\bash.exe" -c "tooling/build-apk.sh --build-name <x.y.z-avf.N> --no-companion --no-star -- --android-skip-build-dependency-validation"
```

- `--android-skip-build-dependency-validation`: Flutter 3.50 wants AGP ≥ 9.1.1; the project pins 9.1.0 (upstream's version — drop the flag once upstream upgrades).
- `--no-companion --no-star`: for machines without the licensed companion pack and non-public builds; public releases follow docs/release.md.
- Release key: `app/android/key.properties` (gitignored) points at a keystore outside the repo. Without it the build falls back to the debug key — **a formal release must configure it**.
- Gates run automatically: runtime preflight (check_runtime_bundle.py) → vsock JNI rebuild (build-vsock-jni.sh, every build) → APK JNI symbol check (check_apk_jni.py, including the vsock symbol gate).

## 4. Test environment (Windows desktop)

```powershell
$env:DSH_TEST_FONT_DIR = "C:\Users\kylin\test-fonts"   # Noto CJK font directory
flutter test test/onboarding/avf_only_choice_test.dart  # example
```

- **Fonts**: widget tests strictly require Noto CJK (`test/support/test_fonts.dart`). WSL's `apt install fonts-noto-cjk` provides Regular/Bold; **Light is not in the package** — download it separately from the noto-cjk repository (reachable via gh-proxy). Put all three files in one directory and point `DSH_TEST_FONT_DIR` at it.
- **sqlite3 native hook**: `flutter test`/`build` triggers the sqlite3 package downloading prebuilt libraries from GitHub releases. When blocked, download manually and cache by the first 8 hex chars of the SHA256:
  ```
  .dart_tool/hooks_runner/shared/sqlite3/build/download-<hash8>/libsqlite3.so   (android arm64)
  .dart_tool/hooks_runner/shared/sqlite3/build/download-<hash8>/sqlite3.dll     (windows x64)
  ```
  Hashes live in the pub cache at `sqlite3-<ver>/lib/src/hook/asset_hashes.dart`; download via `https://gh-proxy.com/https://github.com/simolus3/sqlite3.dart/releases/download/sqlite3-<ver>/<file>`.
- `test_build_apk_runtime.py` has 2 pre-existing environmental failures on Windows (POSIX path-separator assertion, missing pgrep); Linux CI is unaffected.

## 5. Network and proxies

| Target | Direct in CN | Workaround |
|---|---|---|
| github.com (git/HTTPS) | often reset | `https://gh-proxy.com/https://github.com/...` for fetch/push; push via `https://x-access-token:<token>@gh-proxy.com/https://github.com/<owner>/<repo>.git` |
| api.github.com | intermittent | same proxy; credentials in Windows Credential Manager (`git credential approve`), never plaintext |
| dl.google.com / nodesource / Microsoft CDN | reachable | direct |
| gitee.com | reachable | dual-push remote, direct git push |
| pub.dev | reachable | direct flutter pub get |

gh-proxy throttles different files very differently (same file: 30KB/s by day, 7MB/s at night). Retry large downloads at a different hour; `curl -C -` resumes.

## 6. Failure quick reference

| Symptom | Root cause | Fix |
|---|---|---|
| `set: pipefail: invalid option name` | CRLF scripts | dos2unix (§2) |
| guest `sh: applet not found` → panic | busybox lacks the sh applet | init shebang `#!/usr/bin/sh` (fixed; do not revert) |
| `Requested init /init failed (error -2)` | CRLF init or missing interpreter | §2; verify `/usr/bin/sh → dash` exists in the ext4 (`debugfs -R 'stat /usr/bin/sh' <img>`) |
| `PermissionError: zstd` | WSL missing zstd | apt install zstd |
| crosvm reset loop (attempt 100+) | guest init cannot start | read the panic in `files/runtime-avf/vm-console.log` |
| `Test font missing: NotoSansCJK-Light.ttc` | test fonts missing | §4 fonts |
| sqlite3 `Building native assets failed` | GitHub download blocked | §4 cache |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | different signing key | uninstall first (avf.6+ share one key and install in place) |
| adb cannot connect | device changed network/IP | confirm the device's current IP; `adb connect <ip>:5555` |
| input tap misses on a dual-display device | tap lands on the other display | `am start` to focus the app first, tap the live bounds from uiautomator dump |

## 7. On-device verification (Great Wall pd2508 reference)

```powershell
adb connect <device-ip>:5555
adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.MANAGE_VIRTUAL_MACHINE
adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.USE_CUSTOM_VIRTUAL_MACHINE
adb install -r <apk>     # avf.6+ same-key in-place; across keys uninstall first
```

Minimal regression set (the issue #37 path): AVF cold start → Settings → Local engine → Restart → Stop (with the confirm dialog) → Start again → force-stop cold start. Throughout: no `FATAL EXCEPTION`/`UnsatisfiedLinkError` in logcat; `ps -A | grep crosvm` shows no residue after stop.

VM image standalone verification (no APK install): `adb push runtime/out-vm/rootfs-vm-arm64-v8a.ext4 /data/local/tmp/` plus vm-config.json, then `vm run --name dsh-go-test -m 3072 --debug full --console ... vm-config.json`; `[vm-init] starting dsh web` in the console means init runs.
