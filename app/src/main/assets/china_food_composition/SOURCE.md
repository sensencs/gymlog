# 中国食物成分表本地食物库

- 上游仓库：https://github.com/Sanotsu/china-food-composition-data
- 拉取的 commit：d15675c27582748307023b7ee7aca2a63fc52756
- 上游目录：`json_data_v3_20260825_qwen38max_kimi_k3_fixed_en`
- 文件：该目录下的 61 个 `merged_*.json` 分类文件，原样保存（1677 条原始记录）。
- 使用字段：`foodCode`、`foodName`、`energyKCal`（kcal）、`protein`（g）、`fat`（g）、`CHO`（g）；均按每 100g 可食部计。
- 转换规则：`Tr` 按痕量 `0` 处理；带 `*` 的能量值按数字解析；`—`、空值、`un` 等非数值视为缺失，该条不入自动估算库，避免把缺失误当作 0。
- 应用只读取上述字段并解析为 `FoodNutritionEntry`（每 100g）；不联网。
