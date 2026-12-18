# 在 Windows / WSL 上构建 DSHGO-AVF

本文沉淀 v1.7.0-avf.6 / avf.7 在 Windows + WSL2 上构建的完整流程与已踩的坑（issue #45）。Linux 原生构建机不需要本文的大部分内容——行尾、代理、字体问题都是 Windows 特有的。

适用产物：AVF（noproot）arm64 release APK。PRoot 标准版流程相同，另需 `runtime/build-runtime.sh` 的完整产物。

## 1. 环境准备

### 1.1 Windows 侧

| 工具 | 版本（实测） | 安装 |
|---|---|---|
| Git for Windows | 任意近期版 | 含 Git Bash（`C:\Program Files\Git\bin\bash.exe`） |
| Flutter SDK | 3.50.x stable | `git clone --depth 1 -b stable https://gitee.com/mirrors/Flutter.git C:\flutter`（GitHub 直连被重置时用 Gitee 镜像） |
| Java JDK | 17（Temurin） | `winget install EclipseAdoptium.Temurin.17.JDK` |
| Android SDK | platforms 34/35/36 + build-tools + NDK r28c | Android Studio 或 `sdkmanager`；NDK 由 Gradle 自动下载 |
| Python | 3.12 | `winget install Python.Python.3.12`；**禁用 WindowsApps 的 python 占位别名**，并在 `C:\Users\<you>\bin\python3` 放一个转发到真实 python 的 sh 脚本（Git Bash 里 `python3` 才能用） |
| adb | Platform Tools | `winget install Google.PlatformTools` |

环境变量（用户级永久）：`JAVA_HOME`、`ANDROID_SDK_ROOT`/`ANDROID_HOME`、`FLUTTER_GIT_URL=https://gitee.com/mirrors/Flutter.git`（Gitee 镜像克隆时消除 flutter doctor 警告），PATH 加 `C:\flutter\bin`、JDK bin、platform-tools、Python 目录。

### 1.2 WSL2 + Ubuntu 24.04

VM 镜像（`runtime/build-vm-image.sh`）只能在 Linux x86_64 上构建（fakeroot + mkfs.ext4 + aarch64 交叉编译）。不想在本地装 WSL 时，用 VM image 工作流（`gh workflow run vm-image.yml`，产物 `vm-image-arm64-v8a`）拿同一次提交的镜像，解到 `runtime/out-vm/`。

```powershell
# 提权启用功能（需要重启一次）
dism /online /enable-feature /featurename:Microsoft-Windows-Subsystem-Linux /all /norestart
dism /online /enable-feature /featurename:VirtualMachinePlatform /all /norestart
# 重启后：WSL  store 包从 GitHub 下载会被墙，用代理下载 msixbundle 后手动装
curl.exe -L -o Microsoft.WSL.msixbundle "https://gh-proxy.com/https://github.com/microsoft/WSL/releases/download/3.0.5/Microsoft.WSL_3.0.5.0_x64_ARM64.msixbundle"
Add-AppxPackage .\Microsoft.WSL.msixbundle   # 提权
# Ubuntu 24.04 走 winget（微软 CDN，国内可达）
winget install Canonical.Ubuntu.2404
ubuntu2404.exe install --root
```

WSL 内依赖：

```bash
sudo apt-get update
sudo apt-get install -y fakeroot e2fsprogs gcc-aarch64-linux-gnu python3 zstd unzip dos2unix
# Node 24（Ubuntu 自带的 18 太旧，DSH 需要 24）
curl -fsSL https://deb.nodesource.com/setup_24.x | sudo -E bash -
sudo apt-get install -y nodejs
# NDK r28c Linux 版（dl.google.com 国内可达，~10MB/s）
curl -fSL -o /tmp/ndk.zip https://dl.google.com/android/repository/android-ndk-r28c-linux.zip
sudo unzip -q /tmp/ndk.zip -d /opt/ && sudo mv /opt/android-ndk-r28c /opt/android-ndk
```

> **坑**：`zstd` 缺失时 rtbuild.py 解 .deb 报 `PermissionError: zstd`；`unzip` 缺失时 NDK 解压失败。两个都不在 Ubuntu 默认安装里。

## 2. 仓库与行尾（最大的坑）

Windows git 默认 `autocrlf=true`，checkout 会把 `.sh`/`.py` 转成 CRLF。bash 解析 `set -euo pipefail\r` 报 `pipefail: invalid option name`。

```bash
# WSL 内，构建前转换（无扩展名的 runtime/vm/init 最容易漏！）
cd /mnt/c/<path>/DshGo-avf
dos2unix runtime/build-vm-image.sh runtime/build-runtime.sh runtime/vm/build-vsock-jni.sh \
         runtime/vm/init runtime/lib/*.py
```

- **`runtime/vm/init` 没有扩展名**，按 `*.sh`/`*.py` 批量转换会漏掉它。CRLF 的 init 进 ext4 后内核 shebang 解析带 `\r` → `Requested init /init failed (error -2)` → guest 反复 panic（issue #41）。
- 自 avf.6 起 `build-vm-image.sh` 在镜像组装时对 init/vm-ctl/phone 文本统一 `tr -d '\r'` 兜底，但**脚本本身**仍需 LF 才能被 bash 执行。
- init 的 shebang 是 `#!/usr/bin/sh`（→ dash）。**不要改回 `#!/usr/bin/busybox sh`**：Ubuntu 24.04 的 busybox-static 编译时不含 sh applet，会 `sh: applet not found`。
- 构建后 `git checkout -- runtime/ tooling/` 可还原行尾噪音（git 会按 autocrlf 重新规范化，内容无实际 diff）。

## 3. 构建命令

```bash
# WSL 内：VM 镜像（~20 分钟，产物 runtime/out-vm/）
export NDK_DIR=/opt/android-ndk
bash runtime/build-vm-image.sh arm64-v8a

# PRoot JNI 四件套 + manifest（noproot 也需要 manifest 与 jniLibs；rootfs 归档可删）
bash runtime/build-runtime.sh arm64-v8a
# noproot：从 manifest.json 删 rootfs/rootfsBytes/rootfsSha256/rootfsFormat/tarSha256/tarBytes，
# 并删除 assets/runtime/rootfs-arm64-v8a.tar.xz（check_runtime_bundle.py 接受无 rootfs 的 schema-1）
```

```powershell
# Windows 侧：APK（Git Bash；~15-20 分钟）
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
$env:PATH = "C:\flutter\bin;$env:JAVA_HOME\bin;C:\Users\kylin\AppData\Local\Android\Sdk\platform-tools;C:\Users\kylin\AppData\Local\Programs\Python\Python312;C:\Users\kylin\bin;$env:PATH"
$env:ANDROID_SDK_ROOT = "C:\Users\kylin\AppData\Local\Android\Sdk"; $env:ANDROID_HOME = $env:ANDROID_SDK_ROOT
$env:FLUTTER_GIT_URL = "https://gitee.com/mirrors/Flutter.git"
& "C:\Program Files\Git\bin\bash.exe" -c "tooling/build-apk.sh --build-name <x.y.z-avf.N> --no-companion --no-star -- --android-skip-build-dependency-validation"
```

- `--android-skip-build-dependency-validation`：Flutter 3.50 要求 AGP ≥ 9.1.1，项目钉 9.1.0（上游版本，等上游升级后去掉）。
- `--no-companion --no-star`：本机无授权伙伴包、非公开 star 构建时使用；正式公开发版按 docs/release.md。
- 发布密钥：`app/android/key.properties`（gitignored）指向仓库外的 keystore。无 key.properties 时回落 debug key——**正式发布必须配置**。
- 门禁自动执行：runtime 预检（check_runtime_bundle.py）→ vsock JNI 重建（build-vsock-jni.sh，每次构建）→ APK JNI 符号校验（check_apk_jni.py，含 vsock 符号门禁）。

## 4. 测试环境（Windows 桌面）

```powershell
$env:DSH_TEST_FONT_DIR = "C:\Users\kylin\test-fonts"   # Noto CJK 字体目录
flutter test test/onboarding/avf_only_choice_test.dart  # 例
```

- **字体**：widget 测试严格要求 Noto CJK（`test/support/test_fonts.dart`）。WSL `apt install fonts-noto-cjk` 提供 Regular/Bold；**Light 不在包里**，从 noto-cjk 仓库单独下载（gh-proxy 可达）。三个文件放同一目录，`DSH_TEST_FONT_DIR` 指过去。
- **sqlite3 native hook**：`flutter test`/`build` 触发 sqlite3 包从 GitHub releases 下载预编译库，被墙时手动下载并按 SHA256 前 8 位缓存：
  ```
  .dart_tool/hooks_runner/shared/sqlite3/build/download-<hash8>/libsqlite3.so   (android arm64)
  .dart_tool/hooks_runner/shared/sqlite3/build/download-<hash8>/sqlite3.dll     (windows x64)
  ```
  hash 在 pub cache 的 `sqlite3-<ver>/lib/src/hook/asset_hashes.dart`；下载走 `https://gh-proxy.com/https://github.com/simolus3/sqlite3.dart/releases/download/sqlite3-<ver>/<file>`。
- `test_build_apk_runtime.py` 在 Windows 有 2 个既有环境性失败（POSIX 路径分隔符断言、pgrep 缺失），Linux CI 不受影响。

## 5. 网络与代理

| 目标 | 国内直连 | 对策 |
|---|---|---|
| github.com（git/HTTPS） | 常被重置 | `https://gh-proxy.com/https://github.com/...` 做 fetch/push 代理；push 用 `https://x-access-token:<token>@gh-proxy.com/https://github.com/<owner>/<repo>.git` |
| api.github.com | 间歇 | 同上代理；凭据放 Windows 凭据管理器（`git credential approve`），不写明文 |
| dl.google.com / nodesource / 微软 CDN | 可达 | 直连 |
| gitee.com | 可达 | 双推远端，git push 直连 |
| pub.dev | 可达 | flutter pub get 直连 |

gh-proxy 对不同文件限速差异大（实测同一文件白天 30KB/s、晚间 7MB/s），大文件下载失败就换时段重试，`curl -C -` 断点续传。

## 6. 常见失败速查

| 现象 | 根因 | 解法 |
|---|---|---|
| `set: pipefail: invalid option name` | 脚本 CRLF | dos2unix（§2） |
| guest `sh: applet not found` → panic | busybox 无 sh applet | init shebang 用 `#!/usr/bin/sh`（已修，勿回退） |
| `Requested init /init failed (error -2)` | init CRLF 或解释器缺失 | §2；确认 ext4 内 `/usr/bin/sh → dash` 存在（`debugfs -R 'stat /usr/bin/sh' <img>`） |
| `PermissionError: zstd` | WSL 缺 zstd | apt install zstd |
| crosvm 反复 reset（attempt 100+） | guest init 起不来 | 看 `files/runtime-avf/vm-console.log` 的 panic 原因 |
| `Test font missing: NotoSansCJK-Light.ttc` | 测试字体缺失 | §4 字体 |
| sqlite3 `Building native assets failed` | GitHub 下载被墙 | §4 缓存 |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 签名不同 | 卸载重装（avf.6 起同签名可覆盖） |
| adb 连不上 | 设备换网/IP 变了 | 确认设备当前 IP；`adb connect <ip>:5555` |
| 双显示器设备 input tap 点不中 | tap 落在另一显示器 | 先 `am start` 把 App 带到焦点，按 uiautomator dump 的实时 bounds 点击 |

## 7. 真机验证（长城 pd2508 参考）

```powershell
adb connect <设备IP>:5555
adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.MANAGE_VIRTUAL_MACHINE
adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.USE_CUSTOM_VIRTUAL_MACHINE
adb install -r <apk>     # avf.6+ 同签名覆盖；跨密钥需先卸载
```

回归最小集（issue #37 路径）：AVF 冷启动 → 设置→本机引擎→重启 → 停止（含确认弹窗）→ 再启动 → 强杀冷启动。全程 logcat 无 `FATAL EXCEPTION`/`UnsatisfiedLinkError`，`ps -A | grep crosvm` 停止后无残留。

VM 镜像单独验证（不装 APK）：`adb push runtime/out-vm/rootfs-vm-arm64-v8a.ext4 /data/local/tmp/` + vm-config.json，`vm run --name dsh-go-test -m 3072 --debug full --console ... vm-config.json`，console 出现 `[vm-init] starting dsh web` 即 init 正常。
