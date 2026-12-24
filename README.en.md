<p align="center">
  <a href="README.md">简体中文</a> · <b>English</b>
</p>

> ## 📱 DSHGO-AVF (this repository's release)
>
> **Naming boundary**: **DSH Go** is the upstream project's and app's original name ([upstream repository](https://github.com/ccch1mneyyy/dsh-Go)); **DSHGO-AVF** is this repository and its AVF release line, based on upstream DSH Go. After installation, the app still displays the name and branding "DSH Go".
>
> DSHGO-AVF provides an Android Virtualization Framework (AVF) backend, isolated from the phone OS. The noproot build uses AVF only; the standard build offers both AVF and a PRoot-compatible launch. The version, downloads, and AVF instructions in this section apply only to DSHGO-AVF, not to upstream DSH Go.
>
> ### 🧭 Three release lines — which one to pick
>
> | Line | Current version | Backend | Guest memory | Who it's for |
> |---|---|---|---|---|
> | **Mainline** (recommended, Latest) | [v2.3.3-avf.1](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1) | AVF, kernel from the device virt APEX (microdroid) | **3G** + 2G workspace | Most devices: newest features, most memory; in-app update checks follow this line |
> | **xkernel variant** (prerelease) | [v2.3.3-avf.1-xkernel](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1-xkernel) | AVF, kernel **bundled in the APK** (X-Kernel) | **2G** + 1.5G workspace | Compatibility choice when the device APEX lacks a usable guest kernel; same features as mainline 2.3.3, less memory; updates are manual downloads |
> | **Standard** (legacy, no longer updated) | [v1.6.1-avf.4](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.6.1-avf.4) | **PRoot ↔ AVF switchable** | phone storage (PRoot) / 2G (AVF) | Devices needing the PRoot-compatible launch; features frozen at 1.6.1, no new upstream syncs |
>
> All three lines share **one fixed release key** (since v1.7.0-avf.6): install over each other to switch, data kept. Upgrading from avf.4/avf.5 or an upstream build needs one uninstall first. Mainline and the xkernel variant share an engine and patch chain and differ only in kernel source and guest memory; mainline is at 2.3.3 and the xkernel variant now matches it at [v2.3.3-avf.1-xkernel](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1-xkernel), both lines on one version.
>
> **Latest DSHGO-AVF release: [v2.3.3-avf.1](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1)** (upstream v2.3.3 sync, two fixes: **stable prompt-cache prefixes** for official OpenAI sign-in, so one conversation no longer rebuilds its cache because the prefix drifted, which improves input billing and time-to-first-token on long chats, with gateway cache read / write accounting corrected so `/cost` no longer over-reports; and the **Skydive handshake and 403 hint**, which no longer pins a client version header and identifies the app version and platform via `User-Agent`, with a 403 now saying the server refused the connection and may relate to app version, account permissions or region instead of always blaming the plan, plus live sessions defaulting to voice on and an optional task. Everything from 2.3.0 / 2.3.1 / 2.3.2 is unchanged: the **Skydive Lab** on `main` (live screen sharing, voice, on-screen annotation and remote control with background / main-screen / accessibility control modes), Hive integration with WebDSH and the official DSH Desktop, multiple instances of one backend with per-seat model / reasoning effort / workspace, the Companion Room becoming the Hive Super Agent console, Bubble / plain-text group-chat layouts, Qwen / Zhipu / MiniMax / xAI media channels, the Skydive background-screen UID 2000 fix and upstream 2.3.1's launch-crash fix; AVF 2 vCPUs 3GB + 2GB workspace, DSH engine 0.3.0-rc.2. Still no macOS / Windows / Linux desktop app and no Japanese/Russian/Spanish/Korean)
>
> | Download | Description |
> |---|---|
> | [dsh-go-2.3.3-avf.1-arm64.apk](https://github.com/nudtpc632/DshGo-avf/releases/download/v2.3.3-avf.1/dsh-go-2.3.3-avf.1-arm64.apk) | **Recommended**: AVF-only, no PRoot, ~1.45 GB |
> | [dsh-go-2.3.3-avf.1-xkernel-arm64.apk](https://github.com/nudtpc632/DshGo-avf/releases/download/v2.3.3-avf.1-xkernel/dsh-go-2.3.3-avf.1-xkernel-arm64.apk) | Optional variant (prerelease): bundled X-Kernel, no device APEX kernel needed; same 2.3.3 as the mainline, guest memory 2G (mainline 3G), workspace 1.5G, ~1.45 GB. See [v2.3.3-avf.1-xkernel](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1-xkernel) |
> | [Gitee mirror](https://gitee.com/openkylin/dsh-go-avf/releases/tag/v2.3.3-avf.1) | Reachable from CN networks: release notes and `SHA256SUMS`; the APK exceeds Gitee attachment cap, so it stays on the GitHub link above or the `gh-proxy.com` mirror |
>
> This release ships only the noproot (AVF-only) APK; for the standard build with the PRoot compatible launch use [v1.6.1-avf.4](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.6.1-avf.4). ⚠️ From v1.7.0-avf.6 a fixed release key is used, different from avf.4/avf.5: **uninstall first**. avf.6 and later formal releases share this key and install in place with in-app updates.
>
> **AVF prerequisites**: the device must support system VMs (`/apex/com.android.virt`), and after every install grant the permissions:
> ```
> adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.MANAGE_VIRTUAL_MACHINE
> adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.USE_CUSTOM_VIRTUAL_MACHINE
> ```
> The noproot build uses AVF automatically once granted. The standard build also needs the "Virtual machine backend (AVF)" switch under Settings › Diagnostics › Developer options (stop the engine first).
>
> ⚠️ v1.4.1-avf.1 / v1.4.0-avf.1 had cold-start "installation incomplete" and permanent error-page defects ([issue #3](https://github.com/nudtpc632/DshGo-avf/issues/3)); their assets were removed. Use the latest release; fixed older lines: [v1.4.1-avf.2](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.4.1-avf.2) / [v1.4.0-avf.2](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.4.0-avf.2).
>
> 🔀 From v1.6.1-avf.2, the standard build switches PRoot ↔ AVF anytime under Settings › Local engine › Run mode, with an optional one-way copy of engine data (source kept).
>
> 🛠 v1.6.1-avf.3 fixes two defects that made the phone-control self-check always report "system denied the operation" under root-mode Shizuku ([issue #24](https://github.com/nudtpc632/DshGo-avf/issues/24)); the input probe now passes on-device.
>
> 📦 v1.6.1-avf.4 enlarges the workspace: AVF guest memory 512MB→2GB, `/root/workspace` gets a writable 1.5GB tmpfs (session-scoped, cleared on restart); the PRoot workspace follows phone storage (hundreds of GB).
>
> 🆕 v1.7.0-avf.1 syncs upstream v1.7.0: phone-control fast lane and scripted skill replay, background/lock-screen voice calls, the redesigned companion room, in-place message version switching, inline image-read and rich file previews, and the expanded Theme Studio; the AVF guest image was rebuilt with the 1.7.0 patch chain.
>
> 🛠 v1.7.0-avf.2 fixes the AVF build's Terminal page always reporting "couldn't start the terminal" ([issue #31](https://github.com/nudtpc632/DshGo-avf/issues/31)): the guest now mounts devpts/ptmx; terminals verified on-device.
>
> ⚡ v1.7.0-avf.3 gives the AVF guest **2 vCPUs and 2GB** ([issue #33](https://github.com/nudtpc632/DshGo-avf/issues/33)) and enlarges the read-only root's headroom (df 90%→74%, no more false disk-pressure reports).
>
> 📦 v1.7.0-avf.4 grows the workspace **1.5G→2G** with guest memory **2G→3G** ([issue #35](https://github.com/nudtpc632/DshGo-avf/issues/35)); the workspace stays session-scoped (cleared on restart) while providers and conversations persist.
>
> 🛠 v1.7.0-avf.5 / v1.7.0-avf.6 fix the AVF engine stop/restart crash ([issue #37](https://github.com/nudtpc632/DshGo-avf/issues/37)): avf.4 shipped a stale `libvsock_client.so` missing `shutdownNative`. avf.6 is the formal full-build-chain release: the vsock JNI is rebuilt on every build and APK symbols are gated ([PR #38](https://github.com/nudtpc632/DshGo-avf/pull/38)), with a fixed release key.
>
> 🆕 v1.8.1-avf.1: the noproot build goes straight to AVF on first run, no PRoot/AVF backend question ([issue #42](https://github.com/nudtpc632/DshGo-avf/issues/42)); same key as avf.6, installs in place with data kept.
>
> 🐝 v2.1.0-avf.1 syncs upstream 2.1.0's **Agent Hive / swarm** and **multi-agent model channels**: agents from different engines (DSH / Claude Code / Codex / ACP) sit as peers, can question each other and form rooms across a phone and several computers (**Split work** and **Think independently** modes), set permissions per seat, and funnel approvals into **Waiting for you**; the channels screen builds your own model mappings and reaches computer agents through the loopback gateway. The single-agent room path (open a room, approve command by command, allow for the room, board and conclusion) ran end to end on a GreatWall pd2508 device; multi-agent collaboration is pending a second installed agent. This release does **not** include the Windows desktop app, Japanese/Russian/Spanish/Korean, or native plugin slots (see the [changelog](docs/changelog.md)).
>
> 🐝 v2.1.0-avf.1-xkernel brings 2.1.0 to the xkernel variant: Agent Hive / swarm, per-seat permissions with centralized approvals, cross-device swarm relay, and multi-agent model channels with the loopback gateway all match the mainline; the guest kernel is still the **X-Kernel bundled in the APK** (`openkylin/x-kernel` `4ae603f`, 9.0 MB, SHA-256 checked at install), with 2G guest memory and a 1.5G workspace. CI gained a Rust toolchain step so `runtime/xkernel/build.sh` builds the kernel from source on the runner, from the same commit as the image. The single-agent room path ran end to end on a GreatWall pd2508 device (kernel `git_commit=4ae603f`, `cid=2050`); multi-agent collaboration is pending a second installed agent, as on the mainline. It also **excludes** the Windows desktop app, Japanese/Russian/Spanish/Korean, and native plugin slots.
>
> 🐝 v2.2.0-avf.1-xkernel brings 2.2.0 to the xkernel variant, both lines on one version: the encrypted blind relay with WebRTC P2P, public-key unified routing and multi-source Hives, per-seat models, NA v1.5 full-seam plugins and multi-backend MCP sharing all match the mainline; the guest kernel is still the **X-Kernel bundled in the APK** (`openkylin/x-kernel` `4ae603f`, 9.0 MB, SHA-256 checked at install), with 2G guest memory and a 1.5G workspace. `vm-image.yml` passed first time on the variant branch and the image now carries `dsh-go-bridge` 0.5.0, so the mainline 2.2.0 note that "a multi-seat room always fails with `text and agents are required`" no longer holds on this image. Device evidence (GreatWall pd2508) from a cold start after force-stop: `CID 2051`, kernel `git_commit=4ae603f`, `smp=2`, `uname` reporting `Linux 10.0.0 … aarch64`, `nproc` 2, `/root/workspace` a 1.5G tmpfs, and the tool-call approval gate working. Multi-seat rooms were not re-run this round. It likewise **excludes** the Windows / Linux desktop app, Japanese/Russian/Spanish/Korean, and native plugin slots.
>
> 🔗 v2.2.0-avf.1 syncs upstream 2.2.0's **cross-network collaboration** and **plugin freedom**: a zero-dependency encrypted blind relay (`services/gateway-relay`, deployable on Node 22 / Docker or Cloudflare Workers Durable Objects) with in-band WebRTC P2P upgrades, pairing links that carry the relay address (`&r=`), and public-key routing that merges LAN and cross-network hosts with automatic `LAN → self-hosted relay / P2P → DSH Remote` fallback. Plugins move to **NA v1.5**: settings groups, chat headers, empty-state starters, quick panels, drawers, terminal toolbars, overview cards and file / artifact / diff contexts are all mountable, external agents (Claude Code / Codex / ACP) reach full UI parity in their chats, and declarative theme packs (WCAG 4.5:1 contrast guard) plus offline sandboxed canvases are new. The phone-control MCP in `dsh-go-bridge` now shares with plugin MCP servers across every external backend, and Android Root ships only as **plugin-gated infrastructure** — the app bundles nothing and enables nothing by default. Still **no** Windows / Linux desktop app, no Japanese/Russian/Spanish/Korean, no desktop self-update path (see the [changelog](docs/changelog.md)).
>
> 🔗 v2.3.0-avf.1 syncs upstream 2.3.0's **Skydive Lab** and **Hive ecosystem**: on Android you can share a chosen screen live with a Skydive-capable ChatGPT account and let it watch, talk, draw on screen and operate your phone for you (background display / main screen via Shizuku / main screen via accessibility, live voice with captions, unlimited annotations, smooth-first or speed-first pointer, the center-expanding floating island and sensitive-screen guardrails, sharing only after you tap Start); Hive now interoperates with **WebDSH and the official DSH Desktop** (native sessions and plugins reused, session invites, member picking, ACP history backfill), supports **multiple instances of one backend** with **per-seat model / reasoning effort / workspace**, and its group chat switches between Bubble (quoted message embedded) and plain text with explicit sender and recipient; the **Companion Room becomes the Hive Super Agent console** with card-based tools and Hives and reasoning/tool traces hidden by default; media generation gained **Qwen / Zhipu / MiniMax / xAI** channels; and cross-host question / takeover / withdrawal receipts and delivery ordering were hardened. This fork also fixes the Hive activity timeline pushing future events out of view when the guest clock runs fast ([issue #80](https://github.com/nudtpc632/DshGo-avf/issues/80)). Still **no macOS / Windows / Linux desktop app** and no Japanese/Russian/Spanish/Korean (see the [changelog](docs/changelog.md)).
> ✨ v2.3.2-avf.1 carries upstream 2.3.1 + 2.3.2: the first fixes Skydive **Background screen** on devices connected over Shizuku or wireless ADB, which failed to start after the first instruction because the shell read system settings and tripped the calling-package / UID 2000 check (#4273; existing ADB pairings stay valid); the second is upstream's emergency fix for the 2.3.1 release build missing the Flutter plugin registrant (`GeneratedPluginRegistrant`), which crashed at launch (#4285). Our builds always shipped that class, re-verified with upstream's tightened `check_apk_jni.py`, so this release is named 2.3.2-avf.1 and skips a launch-crashing 2.3.2-avf.1.
> ✨ v2.3.3-avf.1 carries upstream 2.3.3's two fixes: #4300 makes the official OpenAI sign-in prompt-cache prefix consist only of stable conversation content, so a conversation no longer rebuilds its cache on every turn as the prefix drifts, which improves input billing and time-to-first-token on long conversations, and the gateway cache read / write accounting is corrected so `/cost` is no longer inflated; #4305 stops the Skydive handshake from pinning a client version header (it identifies the app version and Android platform through `User-Agent` instead) and changes the 403 message from "check whether your plan and region support Skydive" to "may relate to the client version, account permissions or region", with live-session voice defaulting to on and the task allowed to stay empty. Upstream only shipped fixes this round with no version bump, so this fork releases 2.3.3-avf.1 per the `-avf.N` convention.
>
> 🐝 v2.3.2-avf.1-xkernel brings 2.3.2 to the xkernel variant, both lines on one version: the Skydive Background screen UID 2000 fix and the plugin registrant re-verification match the mainline; the guest kernel is still the **X-Kernel bundled in the APK** (`openkylin/x-kernel` `4ae603f`, 9.0 MB, SHA-256 checked at install), with 2G guest memory and a 1.5G workspace. `vm-image.yml` passed first time on the variant branch (run `51264420230`); the image reports `image.version` `…vm01d1feb9801f`, kernel sha `8be4ff6f…` and `dsh-go-bridge` 0.5.0. Device evidence (GreatWall pd2508) from a cold start after force-stop: `COLD 559 ms`, first frame 505 ms, `git_commit=4ae603f`, `smp=2`, the `vm-ctl: tcp:13081` bridge up, and the on-device `kernel.bin` / `rootfs.ext4` SHA-256 matching the CI manifest byte for byte. It likewise **excludes** the Windows / Linux desktop app, Japanese/Russian/Spanish/Korean, and native plugin slots.
>
> 🐝 v2.3.3-avf.1-xkernel brings 2.3.3 to the xkernel variant, both lines on one version: #4300's stable prompt-cache prefix with the gateway cache accounting fix and #4305's Skydive handshake and 403 message all match the mainline; the guest kernel is still the **X-Kernel bundled in the APK** (`openkylin/x-kernel` `4ae603f`, 9.0 MB, SHA-256 checked at install), with 2G guest memory and a 1.5G workspace. This release **had to rebuild the image**: 2.3.3 changed `gateway.js` / `gateway-translate.js` under `runtime/bridge/dsh-go-bridge`, and `runtime/build-vm-image.sh` hashes all of `runtime/bridge/**` into `inputs_sha` and bakes it into the rootfs, so reusing the 2.3.2 artifact would silently run the old gateway. `vm-image.yml` was re-run cleanly (runs `51498285610` / `51498118159`); the new `image.version` is `…vm5ca075291f44`, rootfs sha `ebe77a6e…`, kernel sha `dcea5ea0…` (the Rust side is not bit-reproducible, so the manifest is authoritative), and a binary probe of the rootfs confirms `gatewayCacheKey` is now inside it (0 → 2). Device evidence (GreatWall pd2508) from a cold start after force-stop: `COLD 589 ms`, first frame 482 ms, `cid: 2050`, `--mem 2048`, `git_commit=4ae603f`, `smp=2`, the `vm-ctl: tcp:13081` bridge up, and the on-device `kernel.bin` / `rootfs.ext4` SHA-256 matching the CI manifest byte for byte. It likewise **excludes** the Windows / Linux desktop app, Japanese/Russian/Spanish/Korean, and native plugin slots.
>
> 🔔 From v1.5.0-avf.1, in-app update checks read this repository's releases only and can upgrade in place ([issue #5](https://github.com/nudtpc632/DshGo-avf/issues/5)); upgrading from 1.4.x or an upstream build needs one manual install (different signature: uninstall first).
>
<hr>

<h2>Upstream DSH Go overview (not DSHGO-AVF release information)</h2>

<p>The following content is retained from the upstream DSH Go README for its project overview and general feature documentation. "DSH Go" here refers to the upstream project/app name; upstream Releases, source, community, and issue links below belong to that project, not to DSHGO-AVF. Use the section above for DSHGO-AVF versions and downloads.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-en-dark.webp">
    <img src="docs/assets/hero-en-light.webp" alt="DSH Go: DeepSeek Harness, in your pocket" width="100%">
  </picture>
</p>

<p align="center">
  A mobile client for DeepSeek Harness across <b>Android · iOS · HarmonyOS</b> (<a href="docs/guide/README.md">user guide</a> · <a href="docs/architecture.md">architecture</a>).
</p>

<p align="center">
  <a href="https://github.com/ccch1mneyyy/dsh-go/releases/latest"><img alt="Android 8+" src="https://img.shields.io/badge/Android-8%2B-4B67B4?style=flat-square&logo=android&logoColor=white&labelColor=2B3245"></a>
  <a href="app/ios/README.md"><img alt="iOS 15+" src="https://img.shields.io/badge/iOS-15%2B-4B67B4?style=flat-square&logo=apple&logoColor=white&labelColor=2B3245"></a>
  <a href="app/ohos/README.md"><img alt="HarmonyOS 7+" src="https://img.shields.io/badge/HarmonyOS-7%2B-4B67B4?style=flat-square&labelColor=2B3245"></a>
  <a href="LICENSE"><img alt="License AGPL-3.0" src="https://img.shields.io/badge/license-AGPL--3.0-4B67B4?style=flat-square&labelColor=2B3245"></a>
  <a href="https://forum.chimneys.ai"><img alt="Forum" src="https://img.shields.io/badge/forum-forum.chimneys.ai-4B67B4?style=flat-square&labelColor=2B3245"></a>
  <a href="https://qm.qq.com/q/OEy2RqZnqY"><img alt="QQ group 1132118290" src="https://img.shields.io/badge/QQ%20group-1132118290-4B67B4?style=flat-square&logo=tencentqq&logoColor=white&labelColor=2B3245"></a>
</p>

<p align="center">
  <a href="https://trendshift.io/repositories/319451"><img src="https://trendshift.io/api/badge/trendshift/repositories/319451/daily" alt="DSH Go: #1 on Trendshift's all-language daily ranking (2026-10-30)" width="250" height="55"></a><br>
  <sub>#1 on Trendshift's all-language daily ranking · 2026-10-30</sub>
</p>

<br>

<h3 align="center">Deepy and Whale girl keep you company</h3>

<p align="center">They code, flip, wave and nap along with DSH, and can follow you to the home screen.</p>

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-typing-en-dark.gif"><img src="docs/assets/pet-deepy-typing-en-light.gif" width="168" alt="Deepy coding"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-happy-en-dark.gif"><img src="docs/assets/pet-deepy-happy-en-light.gif" width="168" alt="Deepy done"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-notification-en-dark.gif"><img src="docs/assets/pet-deepy-notification-en-light.gif" width="168" alt="Deepy needs you"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-sleeping-en-dark.gif"><img src="docs/assets/pet-deepy-sleeping-en-light.gif" width="168" alt="Deepy asleep"></picture>
</p>

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-typing-en-dark.gif"><img src="docs/assets/pet-girl-typing-en-light.gif" width="168" alt="Whale girl coding"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-happy-en-dark.gif"><img src="docs/assets/pet-girl-happy-en-light.gif" width="168" alt="Whale girl done"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-notification-en-dark.gif"><img src="docs/assets/pet-girl-notification-en-light.gif" width="168" alt="Whale girl needs you"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-sleeping-en-dark.gif"><img src="docs/assets/pet-girl-sleeping-en-light.gif" width="168" alt="Whale girl asleep"></picture>
  <br><sub>Animations: <a href="https://github.com/wp3171216237">淡定吃糖</a></sub>
</p>

<br>

<a id="download"></a>
<h3 align="center">Download DSHGO-AVF</h3>

<p align="center">Download the DSHGO-AVF build maintained by this repository (currently v2.3.3-avf.1, arm64 noproot; the installed app still displays the name DSH Go). For the PRoot compatible launch use the v1.6.1-avf.4 standard build.</p>

<p align="center">
  <a href="https://github.com/nudtpc632/DshGo-avf/releases/latest"><img alt="Download AVF edition from GitHub Releases" src="https://img.shields.io/badge/GitHub%20Releases-Download%20AVF%20APK-4B67B4?style=for-the-badge&logo=github&logoColor=white&labelColor=2B3245"></a>&emsp;<a href="https://github.com/ccch1mneyyy/dsh-go/releases/latest"><img alt="Upstream original download" src="https://img.shields.io/badge/Upstream%20original-dsh--Go-4B67B4?style=for-the-badge&labelColor=2B3245"></a>
</p>

<p align="center">
  <a href="https://github.com/ccch1mneyyy/dsh-go/releases/latest"><img alt="Download from GitHub Releases" src="https://img.shields.io/badge/GitHub%20Releases-Download-4B67B4?style=for-the-badge&logo=github&logoColor=white&labelColor=2B3245"></a>&emsp;<a href="https://go.chimneys.ai/download"><img alt="Download from go.chimneys.ai" src="https://img.shields.io/badge/go.chimneys.ai-Download%20page-4B67B4?style=for-the-badge&labelColor=2B3245"></a>
</p>

<p align="center">
  <a href="https://github.com/ccch1mneyyy/dsh-go/stargazers"><img alt="GitHub stars" src="https://img.shields.io/github/stars/ccch1mneyyy/dsh-go?style=flat-square&logo=github&label=Star&color=4B67B4&labelColor=2B3245"></a>
</p>

<p align="center">
  <sub>Android ships an arm64 APK with in-app updates; iOS (unsigned IPA) and HarmonyOS (unsigned HAP) are available on GitHub Releases for self-signing.</sub><br>
  <sub>New here? Start with the <a href="docs/guide/README.md">user guide</a> (<a href="docs/guide/harmony/README.md">HarmonyOS guide</a>), or join the <a href="#community">forum and QQ group</a>.</sub>
</p>

<br>

<h3 align="center">Runs on your phone. Drives your computer.</h3>

<p align="center">Built-in local engine, no root and no Termux. Switch to the DSH on your computer in one tap.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-remote-en-dark.webp">
    <img src="docs/assets/f-remote-en-light.webp" width="100%" alt="A chat on the phone, the host switcher, a chat on the computer">
  </picture>
</p>

<br>

<h3 align="center">Chime in, interrupt, stay tidy</h3>

<p align="center">Send a message while DSH is replying, and tap "Send now" whenever you like. Finished steps fold into one line.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-steer-en-dark.webp">
    <img src="docs/assets/f-steer-en-light.webp" width="100%" alt="A queued message during a reply; the folded process after it">
  </picture>
</p>

<br>

<h3 align="center">Native, with the web interface one tap away</h3>

<p align="center">Switch between the native app and the official web interface on the same chat. It reopens in whichever you used last.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-web-en-dark.webp">
    <img src="docs/assets/f-web-en-light.webp" width="100%" alt="The same chat in the native and the web interface">
  </picture>
</p>

<br>

<h3 align="center">Share cards, replays and links</h3>

<p align="center">Turn a reply into a share card. Share a whole chat as a link that replays in any browser, end-to-end encrypted.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-share-en-dark.webp">
    <img src="docs/assets/f-share-en-light.webp" width="100%" alt="A share card, a chat replay and the list of shared links">
  </picture>
</p>

<br>

<h3 align="center">Landscape and tablets</h3>

<p align="center">New layouts for landscape phones and tablets: the sidebar stays, content stays centered, the keyboard never crowds.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-adaptive-en-dark.webp">
    <img src="docs/assets/f-adaptive-en-light.webp" width="100%" alt="A tablet and a phone on its side">
  </picture>
</p>

<br>

<h3 align="center">Colors and home screen icons</h3>

<p align="center">Six accent colors, your wallpaper's, or your own. Four home screen icons and three icon styles.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-theme-en-dark.webp">
    <img src="docs/assets/f-theme-en-light.webp" width="100%" alt="Theme settings and two accent colors">
  </picture>
</p>

<br>

<h3 align="center">English and 中文</h3>

<p align="center">The whole app speaks both. It follows your system, or pick one in Settings.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-lang-dark.webp">
    <img src="docs/assets/f-lang-light.webp" width="100%" alt="The same chat in Chinese and in English">
  </picture>
</p>

<br>

<h3 align="center">Phone control</h3>

<p align="center">DSH reads the screen and taps for you, with three confirmation modes and sensitive actions kept with you by default.</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-phone-en-dark.webp">
    <img src="docs/assets/f-phone-en-light.webp" width="100%" alt="Phone control and its confirmation modes">
  </picture>
</p>

<br>

## Features

DSH Go is an unofficial community mobile client built on [DeepSeek Harness](https://github.com/deepseek-ai/deepseek-harness) for **Android, iOS, and HarmonyOS** (bundling DSH `0.3.0-rc.2`; model requests go to the provider you configure).

- **On-device runtime & remote hosts:** built-in local engine on all three platforms (Ubuntu on Android; optional Linux on iOS and HarmonyOS), plus one-tap switching to computers or servers over SSH or [DSHarness Remote](https://github.com/liguobao/ds-harness-remote) by Li Guobao (liguobao).
- **Chat, interactive cards & voice:** switch models and custom providers, use voice dictation or live voice calls, steer multi-step runs from the Timeline, render live interactive cards and HTML mini-apps, and toggle between native UI and the web interface.
- **Plugins, connectors & MCP:** built-in Plugin Market and native plugin UI, plus in-app management for custom MCP servers and official connectors (Feishu, WeCom, DingTalk, Notion, etc.); SDK and examples are included in this repo.
- **Phone control & system actions:** after you grant permissions, let the local engine assist on-device (Accessibility + Shizuku/ADB on Android, CoreDevice/XCTest on iOS, System actions on HarmonyOS) and stop it anytime.
- **Companion room, Tavern & Workshop:** status pets, Live2D Companion room with cross-phone Porch visits, character-card Tavern, and a Creative Workshop; hide anything you don't need in **Simple mode**.
- **Sharing & appearance:** share cards, end-to-end encrypted replay links, custom themes, icons, wallpapers, and full Chinese/English UI.

See the [user guide](docs/guide/README.md) ([HarmonyOS guide](docs/guide/harmony/README.md)) for full details and per-platform notes.

## Install

- **Android** (8.0 / API 26+): download the `arm64` APK from [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) or the [download page](https://go.chimneys.ai/download). Supports in-app updates (distributed via APK sideloading, not Google Play).
- **iOS** (15.0+): download `*-ios-unsigned.ipa` from [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) and sign it with your own team/certificate, or build on a Mac via [app/ios/README.md](app/ios/README.md).
- **HarmonyOS** (7.0 / API 26+): download `*-ohos-unsigned.hap` from [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) and sideload with a signing profile; see the [first-device guide](docs/design/harmonyos/first-device.md) and [app/ohos/README.md](app/ohos/README.md).

On first launch, choose **This phone**, **Remote host**, or **Tavern only**:

1. Download the arm64 APK from [this repository's GitHub Releases](https://github.com/nudtpc632/DshGo-avf/releases/latest) (noproot build recommended), and follow Android's prompt to allow that installation source. AVF requires a device with system VM support; after every install, grant the VM permissions with the `pm grant` commands in the banner at the top.
2. On first launch, choose an on-device runtime or a remote host.
3. Configure a model and its credentials for the selected host, then start a conversation. Some remote providers must be configured on the host itself.

A remote-only setup does not need a local runtime on the phone. Phone control works with the local engine outside safe mode and requires permissions such as Accessibility, as explained in the app. Non-disruptive mode additionally requires Android 14 or later and Shizuku or self-ADB. Follow the [user guide](docs/guide/README.md) for setup.

The local engine uses compatible PRoot startup by default. Direct startup is off by default in Developer options; see [Troubleshooting](docs/guide/en/11-faq.md) for compatibility and fallback behavior. The current Android build targets APK sideloading, not Google Play distribution.

## Data and permissions

Model requests go to the provider you configure. During phone-control tasks, relevant screen text may be sent to the model, and vision-capable models may receive screenshots. Read the app's permission disclosure before enabling the feature.

“Send anonymous usage statistics” is on by default. You can turn it off during onboarding or in Settings → Privacy and sharing. See [Troubleshooting](docs/guide/en/11-faq.md) for the fields collected and what happens when it is disabled. Review content before sharing it; recipients can save a copy of a shared link or file's contents.

## Risks and disclaimer

DSH Go is an unofficial community project. It is not affiliated with, endorsed by, or a representative of DeepSeek. Before using it, please understand:

- **AI is fallible:** answers, code and actions may be wrong, and malicious instructions in web pages, messages or files may mislead it. Verify important results; do not rely solely on AI output for high-stakes medical, legal or investment decisions.
- **Tools have real effects:** commands and file changes on local or remote hosts, as well as phone control, may cause data loss, privacy breaches, or harm to accounts, funds or devices. Skipping confirmations, relaxing app rules or lifting limits reduces safeguards; confirmation and blocking mechanisms cannot eliminate all risks. Keep default protections, grant only necessary permissions, and avoid lifting limits on devices holding payment or banking details. See the [phone-control guide](docs/guide/en/04-phone-control.md).
- **Third-party services and costs:** models, remote hosts and plugins operate under their own terms. Data handling, availability and charges depend on the services and configuration you choose. Running locally does not mean the model is offline or that data never leaves the device.
- **Take precautions:** back up important data, connect only to trusted hosts, install only trusted plugins, and monitor model usage and costs. Do not leave AI unattended on irreversible or high-risk tasks.
- **No warranty and limits of liability:** to the extent permitted by applicable law, the software is provided “as is,” without guarantees of accuracy, continuous availability or fitness for a particular purpose. See sections 15–17 of [LICENSE](LICENSE) for warranty disclaimers and liability limits. This notice does not exclude or limit liability that cannot legally be excluded or limited, or reduce your statutory rights.

## FAQ

<details>
<summary><b>Is this an official DeepSeek app? Does it cost money?</b></summary>
<br>

No. DSH Go is a free, open-source community client built on [DeepSeek Harness](https://github.com/deepseek-ai/deepseek-harness). The app itself is free; model requests go to the provider you configure (DeepSeek or a third-party OpenAI-compatible provider), require an internet connection, and are billed on your provider account.

</details>

<details>
<summary><b>Which platforms are supported and what are the device requirements?</b></summary>
<br>

- **Android:** Android 8.0 (API 26) or later; standard 64-bit phones use the `arm64` APK (no 32-bit ARM build).
- **iOS:** iOS 15 or later (iPhone and iPad).
- **HarmonyOS:** HarmonyOS 7.0 (API 26) or later.
- **Storage:** keep roughly 1 GB free for the on-device runtime (the iOS/HarmonyOS base engine is lighter at a few hundred MB, with optional Linux installed separately). Connecting only to a remote host or using only Tavern requires no local runtime.

</details>

<details>
<summary><b>How do Android, iOS, and HarmonyOS differ?</b></summary>
<br>

All three share the same Flutter UI, DSH `0.3.0-rc.2` local engine, SSH / DSH Remote connections, plugins/MCP/connectors, Companion room & Porch, Tavern, and encrypted sharing. Key OS-level differences:

- **Android:** full built-in Ubuntu runtime, Accessibility + Shizuku/ADB phone control (plus non-disruptive mode on Android 14+), floating home-screen pets, and in-app APK updates.
- **iOS:** in-process NodeMobile + optional Alpine Linux (iSH), CoreDevice / optional XCTest phone control with built-in browser and system tools, Picture-in-Picture (PiP) pets, home-screen widgets, Live Activities, and Siri Shortcuts.
- **HarmonyOS:** in-process Node + optional Linux environment (`Settings › Linux environment`), System actions (apps/settings/reminders, without cross-app screen reading or floating pets), and a Companion home-screen card. See the [HarmonyOS guide](docs/guide/harmony/README.md).

</details>

<details>
<summary><b>How do I install and update on iOS and HarmonyOS? What if Android rejects an update?</b></summary>
<br>

- **iOS:** download `*-ios-unsigned.ipa` from [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) and sign it with your Apple ID or developer certificate (or build in Xcode via [app/ios/README.md](app/ios/README.md)). Re-signing with the same Bundle ID and certificate updates in place and keeps your data.
- **HarmonyOS:** download `*-ohos-unsigned.hap` from [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest), sign with a Huawei debug certificate, and sideload via `hdc` (see the [first-device guide](docs/design/harmonyos/first-device.md)). Re-sign with the same certificate to update in place.
- **Android signing mismatch:** builds signed with a different key (early test builds or local debug builds) cannot update over an official APK. Export important chats first, then uninstall and reinstall (uninstalling erases local chats and runtime data).

</details>

<details>
<summary><b>Do I have to install the local engine? How do I connect to DSH on my computer?</b></summary>
<br>

No. You can pick **Remote host** during onboarding and switch between your phone and remote hosts anytime from the bottom of the drawer:

- **SSH:** enable SSH and install `@deepseek-ai/dsh` on the host; DSH Go can manage startup automatically or connect to an existing instance.
- **DSH Remote:** end-to-end encrypted with no port forwarding needed; sign in or pair via QR code.

See [Engine and remote hosts](docs/guide/en/03-engine-hosts.md).

</details>

<details>
<summary><b>Will the system kill it in the background or block notifications?</b></summary>
<br>

- **Android:** follow `Settings › Background running` to disable battery optimization, keep the persistent notification, and lock the app in Recents (direct shortcuts included for Xiaomi, vivo, OPPO, Huawei, and Honor). Optional silent-audio and background-location protections (never storing or sending coordinates) are available for heavier tasks; remote sessions run in a dedicated service.
- **iOS / HarmonyOS:** OS background limits are stricter. iOS 26+ supports continued tasks alongside optional PiP/audio/location helpers; HarmonyOS offers eligible long-running task or remote silent-audio toggles under `Settings › Background running`. For long jobs, keep the app in the foreground or run them on a remote host.

</details>

<details>
<summary><b>What if messages won't send, replies stall, or the local engine fails to start?</b></summary>
<br>

- Check host status at the bottom of the drawer: open the local engine page for **Logs**, or follow the remote page's reconnect/re-login action; configure an API key or provider under **Choose model** if missing.
- After repeated startup failures, the app enters **Safe mode** automatically (skipping plugins), and the failure card offers one-tap **Disable third-party plugins and restart** or restoring the last working configuration. You rarely need Reset or Uninstall (both erase local data).
- When filing a bug, export a redacted diagnostics bundle under `Settings › Diagnostics` or tap **Let the AI read diagnostics**. See [Troubleshooting](docs/guide/en/11-faq.md).

</details>

<details>
<summary><b>How do Phone control and System actions work? Are they safe?</b></summary>
<br>

- Phone control works with the local engine outside Safe mode: Android needs Accessibility (sideloaded APKs must allow restricted settings first; non-disruptive mode also requires Android 14+ and Shizuku/self-ADB); iOS requires a desktop-generated pairing file; HarmonyOS offers System actions without cross-app screen reading.
- Sensitive operations (passwords, payments, system settings) are blocked and handed back to you by default; relaxing app rules or lifting limits reduces protection. The local web UI only responds to the app itself, and shared links are end-to-end encrypted (the key lives only in the link). See the [phone-control guide](docs/guide/en/04-phone-control.md) and [Privacy and risks](#privacy-and-risks).

</details>

<details>
<summary><b>Can I use non-DeepSeek models, custom MCP servers, or plugins?</b></summary>
<br>

Yes. DSH Go supports DeepSeek accounts/API keys and any OpenAI-compatible third-party provider, and both Tavern and Companion room can reuse configured third-party models. Use the built-in **Plugin Market** and **Connectors & MCP** screen to install plugins, sign into official connectors (Feishu, DingTalk, Notion, etc.), and manage custom MCP servers (including importing from Codex / Claude Code). See [Models and providers](docs/guide/en/02-models.md) and [Plugins](docs/guide/en/08-plugins.md).

</details>

<details>
<summary><b>Can I hide modules I don't use (Companion room, Tavern, Pets, etc.)?</b></summary>
<br>

Yes. During onboarding or anytime under **Settings › Interface › Simple mode**, you can hide Companion room, Tavern, Pet, the Whale Island card, or Community. Hidden modules keep all data and memories intact and can be re-enabled anytime.

</details>

<details>
<summary><b>What data does the app send? How do I turn off usage statistics?</b></summary>
<br>

Model requests go only to the provider you configure. "Send anonymous usage stats" is on by default on Android and iOS and can be turned off during onboarding or under **Settings › Privacy and sharing** (on HarmonyOS it stays off and sends nothing). Telemetry contains only app/device metadata and aggregate feature counts—never accounts, API keys, chats, prompts, or files. See [What the app sends](docs/guide/en/11-faq.md#what-the-app-sends).

</details>

<details>
<summary><b>Is it open source? Can I fork or redistribute it?</b></summary>
<br>

Yes. The core code is licensed under [AGPL-3.0](LICENSE), and `sdk/` and `examples/` are MIT. The DSH Go name, logo, and mascots (Deepy and Whale girl) are not covered by the open-source license; see [ASSETS.md](ASSETS.md) and [License and acknowledgments](#license-and-acknowledgments).

</details>

## Build from source

- **Android** (Linux x86_64; installs JDK 17, Flutter 3.47.7, and Android SDK/NDK for the DSH `0.3.0-rc.2` runtime — see [CONTRIBUTING.en.md](CONTRIBUTING.en.md) for prerequisites):

```bash
git clone https://github.com/ccch1mneyyy/dsh-go.git && cd dsh-go
bash tooling/setup-toolchain.sh && source tooling/env.sh
bash runtime/build-runtime.sh arm64-v8a
bash tooling/build-apk.sh -f arm64 --no-companion
```

Output: `app/build/app/outputs/flutter-apk/app-arm64-release.apk` (uses debug signing without `app/android/key.properties`; replace `arm64-v8a`/`arm64` with `x86_64`/`x64` for emulators).

- **iOS** (macOS + Xcode): run `tooling/ios/prepare-engine.sh`, then build and sign under `app/` — see [app/ios/README.md](app/ios/README.md).
- **HarmonyOS**: see [app/ohos/README.md](app/ohos/README.md) and the [first-device guide](docs/design/harmonyos/first-device.md) for ArkTS checks, HAP packaging, and signing.

## Repository layout

| Path | Contents |
| --- | --- |
| `app/` | Flutter UI, plus Android (Kotlin), iOS (Swift/WidgetKit), and HarmonyOS (ArkTS) hosts |
| `packages/` | Pure-Dart packages: `dsh_client`, `dsh_remote`, `dsh_tavern`, `dartssh2` (patched) |
| `runtime/` | Multi-platform runtime assembly, engine patches, app bridge, and media plugin (`runtime/media/`) |
| `sdk/plugin-kit/`, `examples/plugins/` | Native plugin authoring kit (used in-repo) and examples |
| `market/` | Plugin market catalog and static compatibility scanner |
| `docs/` | User guides (`guide/`), architecture map ([architecture.md](docs/architecture.md)), plugin/pet/Live2D docs, and page assets |
| `tooling/` | Multi-platform toolchain, build, gate, and diagnostic scripts |
| `services/`, `site/`, `infra/` | Sharing/Workshop Worker, website, and deployment materials |

## Privacy and risks

DSH Go is an unofficial community project and is not affiliated with or endorsed by DeepSeek. Before using it:

- **AI is fallible:** answers, code, and actions may be wrong or misled by untrusted web pages or files. Verify important results and do not rely solely on AI for medical, legal, or financial decisions.
- **Tools have real effects:** local/remote commands, file changes, and phone control can cause data loss or account/financial harm. Keep default protections and avoid lifting limits on devices with payment or banking access (see the [phone-control guide](docs/guide/en/04-phone-control.md)).
- **Data flow and sharing:** running locally does not mean the model is offline—model requests and relevant phone-control screen content go to your configured provider. Review previews before sharing; anyone with a shared link or file can save its contents. See [Troubleshooting](docs/guide/en/11-faq.md) for anonymous usage stats details.
- **Third-party services and no warranty:** back up important data, connect only to trusted hosts, and monitor provider charges. Provided "as is" under sections 15–17 of [LICENSE](LICENSE) (without limiting your statutory rights).

## Contribute

External pull requests are currently closed; bug reports and feature suggestions are welcome in [Issues](https://github.com/ccch1mneyyy/dsh-go/issues) (see [CONTRIBUTING.en.md](CONTRIBUTING.en.md)). Plugin authors can start with the [plugin guides](docs/plugins/en/README.md) and [SDK](sdk/plugin-kit/README.en.md). Report security vulnerabilities privately via [SECURITY.en.md](SECURITY.en.md).

<a id="community"></a>

## Community

- **Forum**: [forum.chimneys.ai](https://forum.chimneys.ai)
- **QQ group**: `1132118290` ([join](https://qm.qq.com/q/OEy2RqZnqY))
- **WeChat group**: scan the code below (refreshed weekly; if expired, join the QQ group)
<!-- Telegram: link to come, add a line here -->

<p align="center">
  <a href="https://qm.qq.com/q/OEy2RqZnqY"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/qr-qq-en-dark.webp"><img src="docs/assets/qr-qq-en-light.webp" width="300" alt="QQ group DSH-Go!!, number 1132118290"></picture></a>&emsp;&emsp;<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/qr-wechat-en-dark.webp"><img src="docs/assets/qr-wechat-en-light.webp" width="300" alt="WeChat group DSHGo 2群"></picture>
</p>

## Friends' Links

- **[DSH-TUI](https://tui.chimneys.ai/)**: the interactive terminal UI for DeepSeek Harness by the same author — DSH Go on your phone, DSH-TUI on your computer ([GitHub](https://github.com/ccch1mneyyy/dsh-TUI)).

## License and acknowledgments

- **Code license:** licensed under [AGPL-3.0](LICENSE); `sdk/` and `examples/` are **MIT**. Third-party components and assets (including Phase-derived code used under MIT with permission, and [ds-harness-remote](https://github.com/liguobao/ds-harness-remote) protocol compatibility) are detailed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- **Brand and assets:** the DSH Go name, logo, and mascots (Deepy and Whale girl) are not covered by AGPL-3.0 and may not be used in unauthorized commercial reskins or paid distributions. Ship modified builds under your own name and assets; see [ASSETS.md](ASSETS.md).
- **Redistribution & collaboration requests:** forking to study, self-host, or build on is welcome. Before publishing a modified or derivative product, please contact the original author [ccch1mneyyy](https://github.com/ccch1mneyyy) via [Issues](https://github.com/ccch1mneyyy/dsh-go/issues) or the [community](#community), credit <https://github.com/ccch1mneyyy/dsh-go> and the original author in the README, in-app About screen, and release page, and preserve required copyright and license notices (these are collaboration requests, not additional restrictions on AGPL-3.0).
- **Acknowledgments:** [DeepSeek Harness](https://github.com/deepseek-ai/deepseek-harness) (underlying agent) and [DSH-TUI](https://github.com/ccch1mneyyy/dsh-TUI) (home of the mascots).

<br>

<p align="center"><sub>DSH Go is an unofficial client made by the community. It is not affiliated with or endorsed by DeepSeek. DeepSeek names and marks belong to their owners.</sub></p>
