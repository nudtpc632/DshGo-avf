<p align="center">
  <b>简体中文</b> · <a href="README.en.md">English</a>
</p>

> ## 📱 DSHGO-AVF（本仓库发行版）
>
> **名称边界**：**DSH Go** 是上游项目及应用的原名（[上游仓库](https://github.com/ccch1mneyyy/dsh-Go)）；**DSHGO-AVF** 是本仓库及其 AVF 发行版，基于上游 DSH Go 开发。安装后，应用桌面名称和界面品牌仍显示为「DSH Go」。
>
> DSHGO-AVF 为 Android 提供系统虚拟机（Android Virtualization Framework，AVF）运行后端，与手机系统隔离。noproot 版仅使用 AVF；标准版同时提供 AVF 与 PRoot 兼容启动。此处的版本号、下载链接和 AVF 使用说明仅适用于 DSHGO-AVF，不代表上游 DSH Go 的版本或安装包。
>
> ### 🧭 三条发行线，怎么选
>
> | 发行线 | 当前版本 | 运行后端 | guest 内存 | 适合谁 |
> |---|---|---|---|---|
> | **主线**（推荐，Latest） | [v2.3.3-avf.1](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1) | AVF，内核来自设备 virt APEX（microdroid） | **3G** + 2G 工作空间 | 绝大多数设备：功能最新、内存最大，App 内「检查更新」跟随此线 |
> | **xkernel 变体**（prerelease） | [v2.3.3-avf.1-xkernel](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1-xkernel) | AVF，内核**随 APK 内置**（X-Kernel） | **2G** + 1.5G 工作空间 | 设备 APEX 缺少可用 guest 内核时的兼容选择；功能与主线同为 2.3.3，内存较小；更新需手动下载 |
> | **标准版**（旧线，维护停止） | [v1.6.1-avf.4](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.6.1-avf.4) | **PRoot ↔ AVF 可切换** | 随手机存储（PRoot）/ 2G（AVF） | 需要 PRoot 兼容启动的设备；功能停在 1.6.1，不再同步上游新功能 |
>
> 三条线**同一固定发布密钥**（v1.7.0-avf.6 起），可互相覆盖安装切换、数据保留；从 avf.4/avf.5 或上游原版升上来需先卸载一次。主线与 xkernel 变体同引擎、同补丁链，差异只在内核来源与 guest 内存；主线已到 2.3.3，xkernel 变体同步到 [v2.3.3-avf.1-xkernel](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1-xkernel)，两条线同版本。
>
> **DSHGO-AVF 最新发行版：[v2.3.3-avf.1](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1)**（同步上游 v2.3.3 的两个修复：**OpenAI 官方登录的提示缓存前缀稳定化**（同一段对话不再因前缀漂移而反复重建缓存，长对话的输入计费与首字延迟随之改善，网关侧 cache read / cache write 统计同步修正，`/cost` 不再虚高）、**Skydive 握手与 403 提示**（不再写死客户端版本头，改用 `User-Agent` 标明版本与平台；403 提示改为「可能与客户端版本、账号权限或所在地区有关」，不再一律说成套餐问题；实时会话默认开启语音，任务可留空直接开始）；此前的 2.3.0 / 2.3.1 / 2.3.2 内容不变：**Skydive 实验室进主线**（实时看屏 / 语音对话 / 画屏批注 / 控屏执行，后台屏·主屏·无障碍三种操控）、蜂巢接入 WebDSH 与官方 DSH Desktop、同后端多实例成员与逐席位模型 / 思考深度 / 工作区、伙伴小屋升为蜂巢 Super Agent 总控台、群聊气泡 / 纯文字双排版、千问 / 智谱 / MiniMax / xAI 媒体渠道，以及 Skydive 后台屏 UID 2000 校验失败与上游 2.3.1 启动闪退两个修复；AVF 2 核 3G + 2G 工作空间，DSH 引擎 0.3.0-rc.2。本版仍不含 macOS / Windows / Linux 桌面端与日俄西韩四语）
>
> | 下载 | 说明 |
> |---|---|
> | [dsh-go-2.3.3-avf.1-arm64.apk](https://github.com/nudtpc632/DshGo-avf/releases/download/v2.3.3-avf.1/dsh-go-2.3.3-avf.1-arm64.apk) | **推荐**：AVF-only，无 PRoot，约 1.45 GB |
> | [dsh-go-2.3.3-avf.1-xkernel-arm64.apk](https://github.com/nudtpc632/DshGo-avf/releases/download/v2.3.3-avf.1-xkernel/dsh-go-2.3.3-avf.1-xkernel-arm64.apk) | 可选变体（prerelease）：内置 X-Kernel，不依赖设备 APEX 内核；与主线同为 2.3.3，guest 内存 2G（主线 3G）、工作空间 1.5G，约 1.45 GB。见 [v2.3.3-avf.1-xkernel](https://github.com/nudtpc632/DshGo-avf/releases/tag/v2.3.3-avf.1-xkernel) |
> | [Gitee 镜像](https://gitee.com/openkylin/dsh-go-avf/releases/tag/v2.3.3-avf.1) | 国内直连可达：版本说明与 `SHA256SUMS`；APK 体积超过 Gitee 附件上限，仍走上方 GitHub 直链或 `gh-proxy.com` 镜像 |
>
> 本版只发布 noproot（AVF-only）安装包；需要 PRoot 兼容启动的标准版请使用 [v1.6.1-avf.4](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.6.1-avf.4)。⚠️ v1.7.0-avf.6 起启用固定发布密钥，与 avf.4/avf.5 签名不同，**需卸载后安装**；avf.6 及之后的正式版同签名，支持覆盖升级与 App 内自更新。
>
> **AVF 使用前提**：设备支持系统虚拟机（`/apex/com.android.virt`），且每次安装后需授予权限：
> ```
> adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.MANAGE_VIRTUAL_MACHINE
> adb shell pm grant io.github.ccch1mneyyy.dsh_app android.permission.USE_CUSTOM_VIRTUAL_MACHINE
> ```
> noproot 版授权后自动走 AVF；标准版还需在「设置 › 诊断 › 开发者选项」停止引擎后打开「虚拟机后端（AVF）」。
>
> ⚠️ v1.4.1-avf.1 / v1.4.0-avf.1 存在冷启动「安装未完成」与「出错了」缺陷（[issue #3](https://github.com/nudtpc632/DshGo-avf/issues/3)），安装包已下架。请使用最新版；旧版修复版：[v1.4.1-avf.2](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.4.1-avf.2) / [v1.4.0-avf.2](https://github.com/nudtpc632/DshGo-avf/releases/tag/v1.4.0-avf.2)。
>
> 🔀 自 v1.6.1-avf.2 起，标准版可在「设置 › 本机引擎 › 运行方式」随时切换 PRoot ↔ AVF，切换时可选复制引擎数据（单向、原数据保留）。
>
> 🛠 v1.6.1-avf.3 修复「检查手机操控」在 root Shizuku 下恒报「系统拒绝了操作」的两处缺陷（[issue #24](https://github.com/nudtpc632/DshGo-avf/issues/24)），自检输入探针真机全 pass。
>
> 📦 v1.6.1-avf.4 扩大工作空间：AVF 虚拟机内存 512MB→2GB，`/root/workspace` 挂 1.5GB 可写内存盘（会话级，重启清空）；PRoot 工作空间随手机存储（数百 GB）。
>
> 🆕 v1.7.0-avf.1 同步上游 v1.7.0：手机操控快车道与技能脚本回放、语音通话后台/锁屏保持、伙伴小屋重塑、消息原地切换版本、内联读图与富文件预览、主题工作室升级；AVF 虚拟机镜像已按 1.7.0 补丁链重建。
>
> 🛠 v1.7.0-avf.2 修复 AVF 版「终端」页恒报「没能启动终端」（[issue #31](https://github.com/nudtpc632/DshGo-avf/issues/31)）：guest 补挂 devpts/ptmx，终端真机实测可用。
>
> ⚡ v1.7.0-avf.3 AVF 虚拟机升为 **2 核 2G**（[issue #33](https://github.com/nudtpc632/DshGo-avf/issues/33)），只读根分区余量加大（df 90%→74%，不再误报磁盘紧张）。
>
> 📦 v1.7.0-avf.4 工作空间 **1.5G→2G**、虚拟机内存 **2G→3G**（[issue #35](https://github.com/nudtpc632/DshGo-avf/issues/35)）；工作空间仍会话级（重启清空），模型配置与对话持久保留。
>
> 🛠 v1.7.0-avf.5 / v1.7.0-avf.6 修复 AVF 模式下「停止/重启引擎」闪退（[issue #37](https://github.com/nudtpc632/DshGo-avf/issues/37)）：avf.4 打包了过时的 `libvsock_client.so`（缺 `shutdownNative`）。avf.6 为完整构建链正式版：每次构建强制重建 vsock JNI 并校验 APK 符号（[PR #38](https://github.com/nudtpc632/DshGo-avf/pull/38)），启用固定发布密钥。
>
> 🆕 v1.8.1-avf.1 noproot 版首启直走 AVF，不再询问 PRoot/AVF 后端（[issue #42](https://github.com/nudtpc632/DshGo-avf/issues/42)）；与 avf.6 同签名，覆盖安装数据保留。
>
> 🐝 v2.1.0-avf.1 同步上游 2.1.0 的**蜂巢 / 蜂群**与**多 Agent 模型渠道**：不同引擎的 Agent（DSH / Claude Code / Codex / ACP）地位平等，可跨手机与多台电脑互相提问、拉群协同（「分工做」与「各想各的」两种模式）、按席位设权限并把审批汇总到「等你决定」；渠道页可自建模型映射，走回环网关与电脑端 Agent 互通。单 Agent 房间链路（建房间 / 逐条审批 / 房间放行 / 看板与结论）已在长城 pd2508 真机跑通，多 Agent 协同待装第二个 Agent 后验证。本版**不含** Windows 桌面端、日俄西韩四语与原生插件插槽（见[更新日志](docs/changelog.md)）。
>
> 🐝 v2.1.0-avf.1-xkernel 把 2.1.0 同步到 xkernel 变体：蜂巢 / 蜂群、分席位权限与集中审批、跨设备蜂群互通、多 Agent 模型渠道与回环网关全部与主线一致；guest 内核仍是**随 APK 内置的 X-Kernel**（`openkylin/x-kernel` `4ae603f`，9.0 MB，安装时校验 SHA-256），guest 内存 2G + 1.5G 工作空间。CI 新增 Rust 工具链步骤，内核由 `runtime/xkernel/build.sh` 在 Runner 上从源码构建，产物与镜像同一提交。单 Agent 房间链路已在长城 pd2508 真机跑通（内核 `git_commit=4ae603f`，`cid=2050`）；多 Agent 协同与主线一样待装第二个 Agent。同样**不含** Windows 桌面端、日俄西韩四语与原生插件插槽。
>
> 🐝 v2.2.0-avf.1-xkernel 把 2.2.0 同步到 xkernel 变体，两条线同版本：跨网盲中继与 WebRTC P2P、同公钥统一路由与多源蜂巢、多席位模型、NA v1.5 插件全接缝、多后端 MCP 共享全部与主线一致；guest 内核仍是**随 APK 内置的 X-Kernel**（`openkylin/x-kernel` `4ae603f`，9.0 MB，安装时校验 SHA-256），guest 内存 2G + 1.5G 工作空间。`vm-image.yml` 在变体分支上一次跑通，镜像里的 `dsh-go-bridge` 已到 0.5.0，主线 2.2.0 记的「多座位房间必报 `text and agents are required`」在这份镜像上不再成立。真机（长城 pd2508）强杀冷启动取证：`CID 2051`、内核 `git_commit=4ae603f`、`smp=2`、`uname` 报 `Linux 10.0.0 … aarch64`、`nproc` 为 2、`/root/workspace` 是 1.5G tmpfs，工具调用权限门正常；多座位房间本轮未重跑。同样**不含** Windows / Linux 桌面端、日俄西韩四语与原生插件插槽。
>
> 🔗 v2.2.0-avf.1 同步上游 2.2.0 的**跨网协同**与**插件自由度**：新增零依赖加密盲中继（`services/gateway-relay`，Node 22 / Docker 与 Cloudflare Workers 两种部署）与 WebRTC P2P 直连升级，配对链接可携带中继地址（`&r=`）；手机按主机公钥统一合并局域网与跨网主机，按「局域网 → 自建中继 / P2P → DSH Remote」回退。插件侧升到 **NA v1.5**：设置分组、对话顶栏、空态起始卡、快捷面板、抽屉、终端工具条、概览卡与文件 / 产物 / Diff 上下文全部可挂载，外部 Agent（Claude Code / Codex / ACP）对话页与原生 Agent 平权，新增声明式主题包（WCAG 4.5:1 对比度兜底）与离线轻沙箱画布。此外 `dsh-go-bridge` 的手机操控 MCP 与插件 MCP 打通，外部后端均可调用；Android Root 只做**插件门控基建**，App 不自带、不默认开启。本版仍**不含** Windows / Linux 桌面端、日俄西韩四语与桌面自更新链路（见[更新日志](docs/changelog.md)）。
>
> ✨ v2.3.0-avf.1 同步上游 2.3.0 的**Skydive 实验室**与**蜂巢生态**：Android 端可把所选屏幕实时共享给支持 Skydive 的 ChatGPT 账号，边看边说边让它落笔圈画并替你操控手机（后台屏 / 主屏 · Shizuku / 主屏 · 无障碍三种操控，实时语音与字幕、无限画屏批注、丝滑 / 速度两种光标手感、居中展开悬浮岛与敏感页安全护栏，须手动点「开始」才共享）；蜂巢接入 **WebDSH 与官方 DSH Desktop**（复用原生会话与插件、会话邀请、群成员选择、ACP 历史补全），支持**同后端多实例成员**与**逐席位模型 / 思考深度 / 工作区**，群聊可选「气泡（顶嵌被回复原话）」或「纯文字」并写清谁问谁；**伙伴小屋升为蜂巢 Super Agent 总控台**，工具与蜂巢改卡片呈现、思考与工具过程可默认隐藏；媒体生图新增**千问 / 智谱 / MiniMax / xAI** 渠道；跨主机 Agent 提问 / 接手 / 撤回回执与投递顺序加固。本仓库另修掉蜂巢活动时间轴把 guest 时钟偏快的未来事件挤出视野的问题（[issue #80](https://github.com/nudtpc632/DshGo-avf/issues/80)）。本版仍**不含** macOS / Windows / Linux 桌面端与日俄西韩四语（见[更新日志](docs/changelog.md)）。
> ✨ v2.3.2-avf.1 承接上游 2.3.1 + 2.3.2：前者修 Skydive「后台屏」在部分设备用 Shizuku 或无线 ADB 连接时，发第一条指令后因 Shell 读系统设置触发调用包名与 UID 2000 校验失败而启动不了（#4273，已配对设备无需重新配对）；后者是上游 2.3.1 正式包漏掉 Flutter 插件注册代码（`GeneratedPluginRegistrant`）导致的启动闪退紧急修复（#4285）。本仓库的包一直带这个注册类，用上游收紧后的 `check_apk_jni.py` 复验通过，因此本版直接取名 2.3.2-avf.1，跳过一个存在闪退风险的 2.3.2-avf.1。
>
> ✨ v2.3.3-avf.1 承接上游 2.3.3 的两个修复：#4300 让 OpenAI 官方登录的提示缓存前缀只由会话稳定内容构成，同一段对话不再因前缀漂移反复重建缓存，长对话的输入计费与首字延迟随之改善，网关侧 cache read / cache write 统计同步修正、`/cost` 不再虚高；#4305 让 Skydive 握手不再写死客户端版本头（改用 `User-Agent` 标明应用版本与 Android 平台），403 提示从「请检查套餐和地区」改成「可能与客户端版本、账号权限或所在地区有关」，实时会话默认开启语音、任务可留空直接开始。上游本轮只发修复，没有版本号 bump，本仓库按 `-avf.N` 惯例取名 2.3.3-avf.1。
>
> 🐝 v2.3.2-avf.1-xkernel 把 2.3.2 同步到 xkernel 变体，两条线同版本：Skydive 后台屏 UID 2000 修复与插件注册类复验全部与主线一致；guest 内核仍是**随 APK 内置的 X-Kernel**（`openkylin/x-kernel` `4ae603f`，9.0 MB，安装时校验 SHA-256），guest 内存 2G + 1.5G 工作空间。`vm-image.yml` 在变体分支一次跑通（run `51264420230`），镜像 `image.version` 为 `…vm01d1feb9801f`、内核 sha `8be4ff6f…`、`dsh-go-bridge` 0.5.0。真机（长城 pd2508）强杀冷启动取证：`COLD 559 ms`、首帧 505 ms、`git_commit=4ae603f`、`smp=2`、`vm-ctl: tcp:13081` 桥接正常，设备上 `kernel.bin` / `rootfs.ext4` 的 SHA-256 与 CI manifest 逐字节一致。同上**不含** Windows / Linux 桌面端、日俄西韩四语与原生插件插槽。
>
> 🐝 v2.3.3-avf.1-xkernel 把 2.3.3 同步到 xkernel 变体，两条线同版本：#4300 的提示缓存前缀稳定化与网关 cache 统计修正、#4305 的 Skydive 握手与 403 提示全部与主线一致；guest 内核仍是**随 APK 内置的 X-Kernel**（`openkylin/x-kernel` `4ae603f`，9.0 MB，安装时校验 SHA-256），guest 内存 2G + 1.5G 工作空间。本版**必须重编镜像**：2.3.3 改了 `runtime/bridge/dsh-go-bridge` 的 `gateway.js` / `gateway-translate.js`，而 `runtime/build-vm-image.sh` 把 `runtime/bridge/**` 算进 `inputs_sha` 、固化进 rootfs，复用 2.3.2 的 artifact 会静默跑旧网关。`vm-image.yml` 重跑通过（run `51498285610` / `51498118159`），新 `image.version` 为 `…vm5ca075291f44`、rootfs sha `ebe77a6e…`、内核 sha `dcea5ea0…`（Rust 产物不可重现，以 manifest 为准），rootfs 二进制探针确认 `gatewayCacheKey` 已入镜像（0 → 2）。真机（长城 pd2508）强杀冷启动取证：`COLD 589 ms`、首帧 482 ms、`cid: 2050`、`--mem 2048`、`git_commit=4ae603f`、`smp=2`、`vm-ctl: tcp:13081` 桥接正常，设备上 `kernel.bin` / `rootfs.ext4` 的 SHA-256 与 CI manifest 逐字节一致。同上**不含** Windows / Linux 桌面端、日俄西韩四语与原生插件插槽。

> 🔔 自 v1.5.0-avf.1 起，App 内「检查更新」只认本仓库 Releases，可直接在 App 内升级（[issue #5](https://github.com/nudtpc632/DshGo-avf/issues/5)）；从 1.4.x 或上游原版升上来需手动安装一次（签名不同需先卸载）。
>
<hr>

<h2>上游 DSH Go 通用项目介绍（以下不是 DSHGO-AVF 发行信息）</h2>

<p>以下内容保留自上游 DSH Go README，用于介绍上游项目及通用功能。文中「DSH Go」指上游项目/应用原名；其中上游 Releases、源码、社区和问题反馈链接均属于上游，不是 DSHGO-AVF 的下载或支持入口。DSHGO-AVF 的版本和安装包请以上方专属区域为准。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-zh-dark.webp">
    <img src="docs/assets/hero-zh-light.webp" alt="DSH Go：把 DeepSeek Harness 装进口袋" width="100%">
  </picture>
</p>

<p align="center">
  DeepSeek Harness 的移动客户端，支持 <b>Android · iOS · 鸿蒙（HarmonyOS）</b>（<a href="docs/guide/README.md">使用指南</a> · <a href="docs/architecture.md">架构</a>）。
</p>

<p align="center">
  <a href="https://github.com/ccch1mneyyy/dsh-go/releases/latest"><img alt="Android 8+" src="https://img.shields.io/badge/Android-8%2B-4B67B4?style=flat-square&logo=android&logoColor=white&labelColor=2B3245"></a>
  <a href="app/ios/README.md"><img alt="iOS 15+" src="https://img.shields.io/badge/iOS-15%2B-4B67B4?style=flat-square&logo=apple&logoColor=white&labelColor=2B3245"></a>
  <a href="app/ohos/README.md"><img alt="HarmonyOS 7+" src="https://img.shields.io/badge/HarmonyOS-7%2B-4B67B4?style=flat-square&labelColor=2B3245"></a>
  <a href="LICENSE"><img alt="许可证 AGPL-3.0" src="https://img.shields.io/badge/%E8%AE%B8%E5%8F%AF%E8%AF%81-AGPL--3.0-4B67B4?style=flat-square&labelColor=2B3245"></a>
  <a href="https://forum.chimneys.ai"><img alt="论坛" src="https://img.shields.io/badge/%E8%AE%BA%E5%9D%9B-forum.chimneys.ai-4B67B4?style=flat-square&labelColor=2B3245"></a>
  <a href="https://qm.qq.com/q/OEy2RqZnqY"><img alt="QQ 群 1132118290" src="https://img.shields.io/badge/QQ%20%E7%BE%A4-1132118290-4B67B4?style=flat-square&logo=tencentqq&logoColor=white&labelColor=2B3245"></a>
</p>

<p align="center">
  <a href="https://trendshift.io/repositories/319451"><img src="https://trendshift.io/api/badge/trendshift/repositories/319451/daily" alt="DSH Go：Trendshift 全语言日榜第一（2026-10-30）" width="250" height="55"></a><br>
  <sub>Trendshift 全语言日榜 #1 · 2026-10-30</sub>
</p>

<br>

<h3 align="center">Deepy 和鲸娘，陪你干活</h3>

<p align="center">干活时敲代码，做完来个空翻，等你确认会举手。打开「App 外显示」，它们还会跟你到桌面。</p>

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-typing-zh-dark.gif"><img src="docs/assets/pet-deepy-typing-zh-light.gif" width="168" alt="Deepy 敲代码"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-happy-zh-dark.gif"><img src="docs/assets/pet-deepy-happy-zh-light.gif" width="168" alt="Deepy 完成"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-notification-zh-dark.gif"><img src="docs/assets/pet-deepy-notification-zh-light.gif" width="168" alt="Deepy 等你确认"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-deepy-sleeping-zh-dark.gif"><img src="docs/assets/pet-deepy-sleeping-zh-light.gif" width="168" alt="Deepy 睡觉"></picture>
</p>

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-typing-zh-dark.gif"><img src="docs/assets/pet-girl-typing-zh-light.gif" width="168" alt="鲸娘 敲代码"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-happy-zh-dark.gif"><img src="docs/assets/pet-girl-happy-zh-light.gif" width="168" alt="鲸娘 完成"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-notification-zh-dark.gif"><img src="docs/assets/pet-girl-notification-zh-light.gif" width="168" alt="鲸娘 等你确认"></picture> <picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/pet-girl-sleeping-zh-dark.gif"><img src="docs/assets/pet-girl-sleeping-zh-light.gif" width="168" alt="鲸娘 睡觉"></picture>
  <br><sub>互动动画：<a href="https://github.com/wp3171216237">淡定吃糖</a></sub>
</p>

<br>

<a id="download"></a>
<h3 align="center">下载 DSHGO-AVF</h3>

<p align="center">下载本仓库维护的 DSHGO-AVF 安装包（当前 v2.3.3-avf.1，arm64 noproot 版；安装后仍显示应用名 DSH Go）。需要 PRoot 兼容启动请使用 v1.6.1-avf.4 标准版。</p>

<p align="center">
  <a href="https://github.com/nudtpc632/DshGo-avf/releases/latest"><img alt="从 GitHub Releases 下载 AVF 版" src="https://img.shields.io/badge/GitHub%20Releases-%E4%B8%8B%E8%BD%BD%20AVF%20APK-4B67B4?style=for-the-badge&logo=github&logoColor=white&labelColor=2B3245"></a>&emsp;<a href="https://github.com/ccch1mneyyy/dsh-go/releases/latest"><img alt="上游原版下载" src="https://img.shields.io/badge/%E4%B8%8A%E6%B8%B8%E5%8E%9F%E7%89%88-dsh--Go-4B67B4?style=for-the-badge&labelColor=2B3245"></a>
</p>

<p align="center">
  <a href="https://github.com/ccch1mneyyy/dsh-go/releases/latest"><img alt="从 GitHub Releases 下载" src="https://img.shields.io/badge/GitHub%20Releases-%E4%B8%8B%E8%BD%BD%E5%AE%89%E8%A3%85%E5%8C%85-4B67B4?style=for-the-badge&logo=github&logoColor=white&labelColor=2B3245"></a>&emsp;<a href="https://go.chimneys.ai/download"><img alt="从官网下载页下载" src="https://img.shields.io/badge/go.chimneys.ai-%E5%AE%98%E7%BD%91%E4%B8%8B%E8%BD%BD-4B67B4?style=for-the-badge&labelColor=2B3245"></a>
</p>

<p align="center">
  <a href="https://github.com/ccch1mneyyy/dsh-go/stargazers"><img alt="GitHub Star 数" src="https://img.shields.io/github/stars/ccch1mneyyy/dsh-go?style=flat-square&logo=github&label=Star&color=4B67B4&labelColor=2B3245"></a>
</p>

<p align="center">
  <sub>Android 提供 arm64 APK（支持应用内更新）；iOS（未签名 IPA）与鸿蒙（未签名 HAP）从 Releases 下载后自签安装。</sub><br>
  <sub>第一次用请看<a href="docs/guide/README.md">使用指南</a>（<a href="docs/guide/harmony/README.md">鸿蒙版</a>），有问题欢迎来<a href="#community">论坛和 QQ 群</a>。</sub>
</p>

<br>

<h3 align="center">本机运行，也能遥控电脑</h3>

<p align="center">内置本机引擎，免 Root、免折腾。电脑上的 DSH，也能一键切过去接着用。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-remote-zh-dark.webp">
    <img src="docs/assets/f-remote-zh-light.webp" width="100%" alt="本机对话、切换主机、电脑上的对话">
  </picture>
</p>

<br>

<h3 align="center">插话、打断，过程自动收好</h3>

<p align="center">回复中途也能插话，排队的消息随时「立即发送」。做完的过程折叠成一行。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-steer-zh-dark.webp">
    <img src="docs/assets/f-steer-zh-light.webp" width="100%" alt="生成中排队一条消息；完成后过程折叠">
  </picture>
</p>

<br>

<h3 align="center">原生界面，也有网页版</h3>

<p align="center">和官方网页版一键切换，停在同一段对话，下次打开还是你上次用的那个。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-web-zh-dark.webp">
    <img src="docs/assets/f-web-zh-light.webp" width="100%" alt="同一段对话的原生界面与网页版">
  </picture>
</p>

<br>

<h3 align="center">分享卡、对话回放和链接</h3>

<p align="center">回复一键做成分享卡。整段对话生成链接，对方在浏览器里回放，链接端到端加密。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-share-zh-dark.webp">
    <img src="docs/assets/f-share-zh-light.webp" width="100%" alt="分享卡、对话回放、我的分享链接">
  </picture>
</p>

<br>

<h3 align="center">横屏与平板</h3>

<p align="center">横屏手机和平板重新排版：侧栏常驻，内容居中，弹出键盘也不挤。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-adaptive-zh-dark.webp">
    <img src="docs/assets/f-adaptive-zh-light.webp" width="100%" alt="平板与横屏手机">
  </picture>
</p>

<br>

<h3 align="center">主题配色与桌面图标</h3>

<p align="center">六套主题色，也能跟随壁纸或自选颜色。四款桌面图标，三种功能图标风格。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-theme-zh-dark.webp">
    <img src="docs/assets/f-theme-zh-light.webp" width="100%" alt="主题设置与两种主题色">
  </picture>
</p>

<br>

<h3 align="center">中文，也说 English</h3>

<p align="center">全部界面支持英文，在设置里切换，默认跟随系统。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-lang-dark.webp">
    <img src="docs/assets/f-lang-light.webp" width="100%" alt="同一段对话的中文与英文界面">
  </picture>
</p>

<br>

<h3 align="center">手机操控</h3>

<p align="center">看屏幕、帮你点，三档确认随你选，密码和支付等敏感操作默认交还给你。</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/f-phone-zh-dark.webp">
    <img src="docs/assets/f-phone-zh-light.webp" width="100%" alt="手机操控与确认方式">
  </picture>
</p>

<br>

## 可以做什么

DSH Go 是基于 [DeepSeek Harness](https://github.com/deepseek-ai/deepseek-harness) 构建的社区非官方移动客户端，完整支持 **Android、iOS 与鸿蒙**（内置 DSH `0.3.0-rc.2` 引擎；模型请求由你配置的提供方处理）。

- **本机运行与远程遥控**：三端均内置本机引擎（Android 含 Ubuntu 环境，iOS / 鸿蒙支持可选 Linux），也可通过 SSH 或李国宝老师开发的 [DSHarness Remote](https://github.com/liguobao/ds-harness-remote) 随时切到电脑、服务器上的 DSH。
- **聊天、交互卡片与语音**：支持多模型与第三方渠道、语音输入与语音通话、时间线任务干预、流式交互卡片（计算器/图表/表单/HTML 小应用），原生界面与网页版一键切换。
- **插件、连接器与 MCP**：内置插件市场与原生界面，直接在 App 内管理自定义 MCP 服务器与飞书、企业微信、钉钉、Notion 等官方连接器；仓库附带 SDK 与示例。
- **手机操控与系统操作**：开启权限后由本机引擎辅助读屏、点按或执行系统操作（Android 无障碍 + Shizuku/ADB、iOS CoreDevice/XCTest、鸿蒙系统操作），随时可停。
- **伙伴小屋、酒馆与创意工坊**：支持桌宠、Live2D 伙伴小屋与跨手机门廊串门、角色卡酒馆与主题工坊；用不上的模块可在**精简模式**中一键收起。
- **分享与外观**：支持分享卡、端到端加密对话回放链接，以及自定义主题、图标、壁纸与中英双语。

更多功能与跨平台差异见[使用指南](docs/guide/README.md)（鸿蒙版见[鸿蒙指南](docs/guide/harmony/README.md)）。

## 安装

- **Android**（8.0 / API 26+）：从 [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) 或[官网下载页](https://go.chimneys.ai/download)下载 `arm64` APK 安装，支持应用内更新（不通过 Google Play 分发）。
- **iOS**（15.0+）：从 [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) 下载 `*-ios-unsigned.ipa` 自签安装，或在 Mac 上按 [app/ios/README.md](app/ios/README.md) 编译签名。
- **鸿蒙 / HarmonyOS**（7.0 / API 26+）：从 [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) 下载 `*-ohos-unsigned.hap` 签名旁加载，步骤见[首次上机指南](docs/design/harmonyos/first-device.md)（工程见 [app/ohos/README.md](app/ohos/README.md)）。

首次启动可按需选择**本机运行**、**连接远程主机**或**仅使用酒馆**：

1. 从[本仓库 GitHub Releases](https://github.com/nudtpc632/DshGo-avf/releases/latest)下载 arm64 APK（推荐 noproot 版），并按系统提示允许该安装来源。AVF 需设备支持系统虚拟机，且每次安装后按顶部横幅的 `pm grant` 命令授予虚拟机权限。
2. 首次启动时，选择在本机安装运行环境，或连接远程主机。
3. 为所选主机配置模型和所需凭据，再开始对话；部分远程渠道需要在主机侧配置。

仅连接远程主机时，不必在手机上安装本机运行环境。手机操控只对正常模式下的本机引擎开放，需要按界面说明开启无障碍等权限；不打扰模式另外要求 Android 14 及以上，以及 Shizuku 或自连 ADB。首次使用可按[使用指南](docs/guide/README.md)逐项配置。

本地引擎默认使用 PRoot 兼容启动。开发者选项中的直接启动默认关闭，开启后的兼容性和回退方式见[常见问题](docs/guide/zh/11-faq.md)。当前 Android 构建以 APK 侧载为目标，不是 Google Play 发布配置。

## 数据与权限

模型请求会发送给你配置的提供方。开启手机操控后，任务需要的屏幕文字可能发送给模型，支持看图的模型也可能收到截图；请先阅读 App 的权限说明。

“发送匿名使用统计”默认开启，可在首次引导或“设置 → 隐私与分享”关闭。采集范围和关闭后的处理见[常见问题](docs/guide/zh/11-faq.md)。分享内容前，请检查预览；收到链接或文件的人可以保存其中的内容。

## 风险提示与免责声明

DSH Go 是社区开发的非官方项目，与 DeepSeek 无关联，也不代表 DeepSeek。使用前请了解：

- **AI 并非万无一失**：回答、代码和操作可能出错，也可能被网页、消息或文件中的恶意指令误导。请核验重要结果；医疗、法律、投资等高风险决策不应仅依赖 AI 输出。
- **工具会产生真实影响**：本机或远程主机上的命令、文件修改及手机操控可能导致数据丢失、隐私泄露、账号、资金或设备损失。免确认、放宽应用规则或解除限制会减少保护；确认与拦截机制不能保证消除所有风险。建议保留默认保护，只授予必要权限，不在存有支付或银行信息的设备上解除限制。详见[手机操控指南](docs/guide/zh/04-phone-control.md)。
- **第三方服务与费用**：模型、远程主机和插件等按各自条款运行；相关数据处理、服务可用性和费用取决于你选择的服务与配置。本机运行不等于模型离线，也不代表数据不会离开设备。
- **使用前做好防护**：备份重要数据，只连接可信主机、安装可信插件，留意模型用量与费用；不要让 AI 无人值守地处理不可逆或高风险任务。
- **无担保与责任范围**：在适用法律允许的范围内，本软件按“现状”提供，不保证准确性、持续可用性或满足特定用途；相关无担保及责任限制见 [LICENSE](LICENSE) 第 15–17 条。本声明不排除或限制依法不得排除或限制的责任，也不减损你依法享有的权利。

## 常见问题

<details>
<summary><b>和 DeepSeek 官方是什么关系？收费吗？</b></summary>
<br>

没有关系。DSH Go 是免费开源的社区非官方客户端，基于 [DeepSeek Harness](https://github.com/deepseek-ai/deepseek-harness) 构建。App 本身不收费；模型请求发给你配置的模型提供方（DeepSeek 官方或第三方兼容渠道），需要联网并按你在提供方的账户计费。

</details>

<details>
<summary><b>支持哪些平台？对设备有什么要求？</b></summary>
<br>

- **Android**：8.0（API 26）及以上，常见 64 位手机选 `arm64` APK（无 32 位 ARM 构建）。
- **iOS**：iOS 15 及以上（支持 iPhone / iPad）。
- **鸿蒙（HarmonyOS）**：HarmonyOS 7.0（API 26）及以上。
- **存储空间**：安装本机环境建议预留约 1 GB 空间（iOS / 鸿蒙基础引擎约数百 MB，Linux 环境按需另装）；只连电脑或服务器上的 DSH、或只用酒馆时无需安装本机环境。

</details>

<details>
<summary><b>Android、iOS、鸿蒙三端功能有什么区别？</b></summary>
<br>

三端共用同一套 Flutter 界面、DSH `0.3.0-rc.2` 本机引擎、SSH / DSH Remote 远程连接、插件/MCP 与连接器、伙伴小屋与门廊、酒馆和分享回放。主要系统差异：

- **Android**：内置完整 Ubuntu 环境；支持无障碍 + Shizuku/ADB 手机操控（Android 14+ 支持不打扰模式）、App 外悬浮桌宠与应用内 APK 自更新。
- **iOS**：同进程 NodeMobile + 可选 Alpine Linux（iSH）；支持 CoreDevice / 可选 XCTest 手机操控与内置浏览器/系统工具、画中画（PiP）宠物、桌面小组件、灵动岛实时活动与 Siri 快捷指令。
- **鸿蒙**：同进程 Node + 可选 Linux 环境（`设置 › Linux 环境`）；提供系统操作（应用/系统页/提醒等，无跨 App 读屏与 App 外悬浮宠）及伙伴桌面卡片。详见[鸿蒙指南](docs/guide/harmony/README.md)。

</details>

<details>
<summary><b>iOS 和鸿蒙怎么安装与更新？Android 覆盖安装失败怎么办？</b></summary>
<br>

- **iOS**：在 [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) 下载 `*-ios-unsigned.ipa`，使用自签工具或 Xcode 用自己的 Apple ID / 开发者证书签名安装；后续使用同一 Bundle ID 与证书重签覆盖即可保留数据。
- **鸿蒙**：在 [GitHub Releases](https://github.com/ccch1mneyyy/dsh-go/releases/latest) 下载 `*-ohos-unsigned.hap`，按[首次上机指南](docs/design/harmonyos/first-device.md)用华为调试证书签名并旁加载，更新时同证书覆盖安装。
- **Android 签名冲突**：装过签名不同的早期测试包或自行编译的 debug 包时无法直接覆盖官方版；请先导出重要对话，再卸载旧版重装（卸载会清空本机对话与环境）。

</details>

<details>
<summary><b>必须安装本机引擎吗？怎么遥控电脑或服务器上的 DSH？</b></summary>
<br>

不需要。首次引导即可选**远程主机**，后续也能在对话列表底部一键切换本机与远程主机：

- **SSH**：目标主机开启 SSH 并安装 `@deepseek-ai/dsh`，支持 App 托管启动或直连已有实例。
- **DSH Remote**：无需折腾端口转发，端到端加密，支持账号登录或扫码配对电脑。

详见[本机引擎与远程主机](docs/guide/zh/03-engine-hosts.md)。

</details>

<details>
<summary><b>切到后台会被系统杀掉或收不到通知吗？</b></summary>
<br>

- **Android**：按「设置 › 后台运行」指引关闭电池优化、保留常驻通知并在最近任务中锁定 App（支持小米、vivo、OPPO、华为、荣耀等直达跳转）；需要更强保活时可按需开启可选的静音音频或后台定位保护（不存不发坐标）。远程连接由独立服务维持。
- **iOS / 鸿蒙**：系统后台限制更严。iOS 26+ 支持持续任务，也可选宠物画中画/音频/定位保活；鸿蒙可在「设置 › 后台运行」按设备资格开启长时任务或远程静音保护。长时间任务建议留在前台或交由远程主机。

</details>

<details>
<summary><b>发不出消息、一直没回复，或本机引擎启动失败怎么办？</b></summary>
<br>

- 先看侧栏底部主机状态：本机打开引擎页看**日志**，远程主机按提示重连/重新登录；未配模型时在**选择模型**填入 API Key 或添加第三方渠道。
- 引擎连续启动失败会自动进入**安全模式**（跳过插件），失败卡片也支持一键**停用第三方插件并重启**或恢复上次可用配置；排查时**不必先重置或卸载**（两者都会清空数据）。
- 反馈问题请在「设置 › 诊断」导出脱敏诊断包，或点**让 AI 看诊断**自动定位。详见[完整故障排查](docs/guide/zh/11-faq.md)。

</details>

<details>
<summary><b>手机操控 / 系统操作怎么开启？安全吗？</b></summary>
<br>

- 手机操控仅对正常模式下的本机引擎开放：Android 需开启无障碍权限（侧载包先在系统应用信息里允许「受限制的设置」；不打扰模式另需 Android 14+ 与 Shizuku / 自连 ADB）；iOS 需导入电脑生成的配对文件；鸿蒙提供系统操作（不跨 App 读屏）。
- 默认保留密码、支付、系统设置等敏感操作拦截并交还用户，放宽应用规则或开启「解除限制」会降低防护。本机网页版只响应 App 自身访问，分享链接端到端加密（密钥仅在链接中）。详见[手机操控指南](docs/guide/zh/04-phone-control.md)与[隐私与风险提示](#隐私与风险提示)。

</details>

<details>
<summary><b>可以用 DeepSeek 以外的模型、自定义 MCP 或插件吗？</b></summary>
<br>

可以。支持 DeepSeek 官方账号 / API Key 及任意 OpenAI 兼容第三方渠道，酒馆和伙伴小屋也能直接复用本机已配好的第三方模型。内置**插件市场**与**连接器与 MCP** 页面，可直接在 App 内安装插件、登录飞书/钉钉/Notion 等官方连接器，以及添加/编辑自定义 MCP 服务器（支持从 Codex / Claude Code 导入）。见[模型与渠道](docs/guide/zh/02-models.md)与[插件指南](docs/guide/zh/08-plugins.md)。

</details>

<details>
<summary><b>伙伴小屋、酒馆、桌宠等用不上，可以关掉吗？</b></summary>
<br>

可以。在首次引导或 **设置 › 界面 › 精简模式** 中，可按项收起伙伴小屋、酒馆、桌宠、鲸屿卡片或社区入口。收起后数据与记忆完好保留，随时可再打开。

</details>

<details>
<summary><b>App 会收集哪些数据？怎么关闭匿名统计？</b></summary>
<br>

模型请求只发给你配置的模型提供方。「发送匿名使用统计」在 Android / iOS 默认开启，可在首次引导或 **设置 › 隐私与分享** 随时关闭（鸿蒙版默认关闭且不上报）；统计仅含版本、机型与功能聚合计数，绝不含账号、API Key、对话、提示词或文件。详见[隐私数据说明](docs/guide/zh/11-faq.md#app-会发送哪些数据)。

</details>

<details>
<summary><b>开源吗？可以二次开发或分发吗？</b></summary>
<br>

开源。主体代码以 [AGPL-3.0](LICENSE) 发布，`sdk/` 与 `examples/` 为 MIT；DSH Go 名称、标识及 Deepy / 鲸娘等素材不在开源授权范围内（见 [ASSETS.md](ASSETS.md)）。二次开发与再发布说明见[授权与致谢](#授权与致谢)。

</details>

## 从源码构建

- **Android**（Linux x86_64，默认安装 JDK 17、Flutter 3.47.7 与 Android SDK/NDK，构建 DSH `0.3.0-rc.2` 运行时；环境与依赖细则见 [CONTRIBUTING.md](CONTRIBUTING.md)）：

```bash
git clone https://github.com/ccch1mneyyy/dsh-go.git && cd dsh-go
bash tooling/setup-toolchain.sh && source tooling/env.sh
bash runtime/build-runtime.sh arm64-v8a
bash tooling/build-apk.sh -f arm64 --no-companion
```

产物为 `app/build/app/outputs/flutter-apk/app-arm64-release.apk`（未配 `app/android/key.properties` 时使用 debug 签名；构建模拟器 `x86_64` 包请将 `arm64-v8a` / `arm64` 替换为 `x86_64` / `x64`）。

- **iOS**（macOS + Xcode）：先运行 `tooling/ios/prepare-engine.sh`，再在 `app/` 下签名编译，详见 [app/ios/README.md](app/ios/README.md)。
- **鸿蒙 / HarmonyOS**：ArkTS 检查、HAP 打包与签名流程见 [app/ohos/README.md](app/ohos/README.md) 与[首次上机指南](docs/design/harmonyos/first-device.md)。

## 目录

| 路径 | 内容 |
| --- | --- |
| `app/` | Flutter 界面，以及 Android（Kotlin）、iOS（Swift/WidgetKit）、HarmonyOS（ArkTS）宿主 |
| `packages/` | 纯 Dart 包：`dsh_client`、`dsh_remote`、`dsh_tavern`、`dartssh2`（补丁） |
| `runtime/` | 三端运行时组装、引擎补丁、App 桥接与媒体插件（`runtime/media/`） |
| `sdk/plugin-kit/`、`examples/plugins/` | 原生插件开发工具包（仓库内使用）与示例 |
| `market/` | 插件市场目录与静态扫描工具 |
| `docs/` | 用户指南（`guide/`）、架构地图（[architecture.md](docs/architecture.md)）、插件/宠物/Live2D 文档与本页素材 |
| `tooling/` | 三端工具链、构建、门禁与诊断脚本 |
| `services/`、`site/`、`infra/` | 分享与工坊 Worker、官网与部署材料 |

## 隐私与风险提示

DSH Go 是社区开发的非官方项目，与 DeepSeek 无关联，也不代表 DeepSeek。使用前请了解：

- **AI 并非万无一失**：回答、代码与操作可能出错，也可能被外部网页或文件中的恶意指令误导；重要结果请人工核验，勿单靠 AI 做医疗、法律或资金决策。
- **工具与操控会产生真实影响**：本机/远程命令、文件修改及手机操控可能导致数据丢失或账号/资金损失；建议保留默认保护，勿在含支付或银行信息的设备上解除限制（见[手机操控指南](docs/guide/zh/04-phone-control.md)）。
- **数据流向与分享**：本机运行不等于模型离线——模型请求及开启手机操控时的必要屏幕内容会发给你配置的提供方；分享前请核对预览，持有链接或文件的人可保存内容。匿名使用统计说明见[常见问题](docs/guide/zh/11-faq.md)。
- **第三方服务与无担保**：请自行备份重要数据、只连可信主机并留意模型费用。本软件按“现状”提供，无担保与责任限制见 [LICENSE](LICENSE) 第 15–17 条（不减损你依法享有的权利）。

## 参与贡献

目前暂不接受外部 PR，欢迎在 [Issues](https://github.com/ccch1mneyyy/dsh-go/issues) 反馈问题和建议，详情见 [CONTRIBUTING.md](CONTRIBUTING.md)。插件开发可从[插件教程](docs/plugins/README.md)与 [SDK](sdk/plugin-kit/README.md) 起步；安全漏洞请按 [SECURITY.md](SECURITY.md) 私密报告。

<a id="community"></a>

## 社区

- **论坛**：[forum.chimneys.ai](https://forum.chimneys.ai)
- **QQ 群**：`1132118290`（[点此加群](https://qm.qq.com/q/OEy2RqZnqY)）
- **微信群**：扫下方二维码（每周更新，过期请加 QQ 群）

<p align="center">
  <a href="https://qm.qq.com/q/OEy2RqZnqY"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/qr-qq-zh-dark.webp"><img src="docs/assets/qr-qq-zh-light.webp" width="300" alt="QQ 群 DSH-Go！！，群号 1132118290"></picture></a>&emsp;&emsp;<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/qr-wechat-zh-dark.webp"><img src="docs/assets/qr-wechat-zh-light.webp" width="300" alt="微信群 DSHGo 2群"></picture>
</p>

## 友情链接

- **[DSH-TUI](https://tui.chimneys.ai/)**：同一作者的 DeepSeek Harness 交互式终端界面——手机上用 DSH Go，电脑上用它（[GitHub](https://github.com/ccch1mneyyy/dsh-TUI)）。

## 授权与致谢

- **代码许可**：主体采用 [AGPL-3.0](LICENSE)，`sdk/` 和 `examples/` 采用 **MIT**。第三方组件与素材（含经作者授权按 MIT 使用的 Phase 代码，以及兼容的 [ds-harness-remote](https://github.com/liguobao/ds-harness-remote) 协议）详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- **品牌与素材另有限制**：DSH Go 名称、标识及 Deepy、鲸娘等形象不在 AGPL 授权范围内，不得未经授权用于商业化套皮或收费分发；以修改版身份发布时请更换自有名称和素材，见 [ASSETS.md](ASSETS.md)。
- **再发布与协作请求**：欢迎 fork 学习、自用与二次开发。如需改造或发布衍生产品，请提前通过 [Issues](https://github.com/ccch1mneyyy/dsh-go/issues) 或[社区](#community)联系原作者 [ccch1mneyyy](https://github.com/ccch1mneyyy)，并在 README、「关于」页与发布页标注主仓库 <https://github.com/ccch1mneyyy/dsh-go> 与原作者，保留应有的版权与许可声明（此为作者的协作请求，不对 AGPL-3.0 追加额外限制）。
- **致谢**：[DeepSeek Harness](https://github.com/deepseek-ai/deepseek-harness)（底层引擎）、[DSH-TUI](https://github.com/ccch1mneyyy/dsh-TUI)（吉祥物来源）。

<br>

<p align="center"><sub>DSH Go 是社区开发的非官方客户端，与 DeepSeek 没有关联，也不代表 DeepSeek。DeepSeek 名称与标识归其所有者所有。</sub></p>
