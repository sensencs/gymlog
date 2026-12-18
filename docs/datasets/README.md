# 动作库数据集来源

- **项目**：[hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset)
- **文件**：`data/exercises.json`
- **分支与提交**：`main` @ `7455efae41b330c265e7cd4b78dfa848e7ce5ebd`
- **下载日期**：2026-12-17
- **本地位置**：`app/src/main/assets/exercises.json`
- **SHA-256**：`656634224B8977B99A6D765470EE123260D4979715EAA4E7C0B7C8BB0D79F93D`

数据集共有 1,324 条动作记录。数据部分（动作名称、分类、器械、目标肌群、说明文字等）
按 MIT License 授权，完整原文见 `exercises-dataset.LICENSE.txt`。

仓库中的图片、GIF 等媒体文件由 Gym visual 拥有，适用单独的许可条款，
**不在本项目的使用和分发范围内**，相关说明见 `exercises-dataset.NOTICE.md`。

gymlog 只读取并存储 `name`、`body_part`、`equipment`、`target` 四个字段。
应用不打包原始数据集引用的媒体文件；`exercise_media.json` 只保存相对路径，
运行时由 `ExerciseMediaRepository` 拼成上游/镜像的远程静态图与 GIF 直链并按需加载。
媒体版权、署名与使用限制以 `exercises-dataset.NOTICE.md` 及权利方条款为准，
公开分发前请复核授权；不使用媒体时应用回退本地占位。
