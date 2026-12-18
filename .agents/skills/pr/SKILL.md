---
name: pr
description: Open or update an internal pull request in ccch1mneyyy/dsh-Go, including writing or rewriting its description. Use for every PR the maintainer creates or edits here, and for /pr. External pull requests are not accepted (see AGENTS.md).
---

Ship the current change as an internal pull request a reviewer can understand from the description alone: why it exists, the shape of the implementation, and what was actually verified. 外部 PR 一律不接受，本技能只用于维护者自己的分支。

1. 一个 PR 一个主题。确认改动有明确目标；不要因为某个 issue 存在就自动把实现包装成 PR。关联 issue（如有）。
2. 提交并推送分支，分支 upstream 是它自己，绝不推 `main`。提交信息用 `type(scope): summary`（conventional commits，中文或英文与周边一致）。只暂存明确路径。
3. 读完整 diff 与相关代码，确认能解释所有权与行为；收集实际跑过的验证。
4. 用仓库内的 [PR 模板](../../../.github/PULL_REQUEST_TEMPLATE.md) 写正文：
   - **Why the change**：一句话。
   - **Special things to note**：1–3 条 reviewer 提醒；未运行的检查也写这里。
   - **Change outline**：最少的图（文件树/调用链/关键形状），每图一句说明，不写逐文件流水账。
   - **Verification**：实际执行的命令与结果；真机/桌面区分写清。
   正文用中文，一个人对另一个人说话。
5. 用 `gh pr create --body-file` / `gh pr edit --body-file` 发布，再 `gh pr view` 确认渲染结果；报告 PR URL、关联 issue 和 CI 状态。
6. 双推与跨平台对齐（本仓库同时推 GitHub 与 Gitee）：
   - 分支推送后确认两个远端都有该分支（`git push origin <branch>` 已配双推；GitHub 直连被重置时用 gh-proxy.com 代理或稍后重试）。
   - **合并后立即同步 Gitee issue 状态**：GitHub 的 `Closes #N` 只关 GitHub，不跨平台。逐个把 Gitee 对应 issue 补关闭并附一句合并提交说明（Gitee API：`PATCH /repos/openkylin/issues/{number}`，body 带 `repo=dsh-go-avf`、`state=closed`）。
   - **Gitee 已关闭 issue 禁止评论**（「当前issue已关闭评论功能」），且企业工作流可能禁止 closed→open 流转。补同步内容（如报告人确认）时改用 `PATCH` 编辑 issue **正文**追加（正文编辑不受状态限制），注明同步来源与时间。
   - 外部用户（非维护者）在 GitHub 的评论必须同步到 Gitee（正文追加或评论）；维护者自己的进度评论可按需合并摘要。
   - Gitee 不允许对已合入 main 的内容创建 PR（「目标分支和源分支不存在差异」）；PR 记录以 GitHub 为准，在 Gitee 台账 issue（IKZWLT）补记映射表即可，不要为造 PR 记录而重建分支。
   - 合并后清理两个远端与本地的工作分支，main 双推对齐，报告最终提交。
