# GymCat 完整开发协作流程

## 统一流程
1. 新需求先发给外部 AI：附 AI_HANDOFF.md + OUR_CHAT_SUMMARY.md，让外部 AI 拆成单步提示词。
2. 单步提示词发给 Harness：先读仓库文档和 git log，按 AGENTS.md 改代码、跑测试、本地 commit。
3. 真机装 APK 验收（不自动装包/截图）；通过继续下一步，不通过把现象发给 Harness 修；默认只本地 commit，一批完成后按用户明确指示再 push。

## 外部 AI 开场提示词
这是当前项目的 AI_HANDOFF.md 和 OUR_CHAT_SUMMARY.md：
<粘贴两个文档内容>
本次需求：<写新需求或问题>
请判断模块和迁移风险，拆成适合 Harness 的分步提示词，带工程约束、改动范围和真机验收标准；默认本地 commit 不 push，避免屎山代码。

## Harness 开场提示词
先读仓库根目录：README.md、ARCHITECTURE.md、DATABASE.md、CHANGELOG.md、AGENTS.md、AI_HANDOFF.md、OUR_CHAT_SUMMARY.md、WORKFLOW.md，再看最近 git log 和工作区状态。
严格按 AGENTS.md 执行：先列改动文件与职责；保持分层和复用；Room 必须 Migration；不联网乱找素材；跑 assembleDebug 和 testDebugUnitTest；默认本地 commit 不 push；完成后更新 CHANGELOG.md，涉及表结构更新 DATABASE.md；汇报文件清单、测试结果和 APK 路径。
本次需求：<贴外部 AI 拆好的单步提示词>

## 文档与提交维护（与 AGENTS.md 第 7 节同步）

每完成一个功能步骤并本地 commit 后，自动追加 `CHANGELOG.md`：

1. 用短条目：日期、类型（`feat`/`fix`/`refactor`/`docs`）、标题、涉及模块、改动摘要、是否涉及 Room Migration、测试结果、commit hash。
2. 不要写过程流水账，只写结果和影响；小修复可合并成一条。
3. 如涉及表结构/字段/迁移，必须同步更新 `DATABASE.md`。
4. 如涉及架构、业务红线、模块边界变化，再更新 `AI_HANDOFF.md`；否则不动。
5. 默认只本地 commit，不自动 push。
