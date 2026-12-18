# gymlog

一个记录健身训练和动作库的 Android 应用，使用 Kotlin、Jetpack Compose 与 Room 构建。

## 当前进度

- 包名：`com.example.gymlog`
- 版本：`0.46.0`（versionCode 59），launcher 图标为上传的猫咪举铁图（含 mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi 各密度 PNG 与自适应图标）
- 底部导航：**主页**、**日历**、**统计** 三个 Tab，使用 `HorizontalPager` 支持主页面左右滑动切换且与底部选中状态双向同步；设置从主页右上角齿轮进入独立全屏页面（带返回）；动作库页面保留，可从设置「动作库管理」或添加/更换动作选择器底部「动作库管理」进入
- 二级页面（设置、用户信息、AI 对话/兜底工具、饮食、动作库、训练计划导入、今日详情、日历某天详情等）由 `SwipeBackContainer` 支持横向滑动/边缘滑动调用同一返回回调，并在容器内注册 `BackHandler` 使系统返回手势/返回键也走同一个 `onBack`（页面内部更具体的 `BackHandler` 优先）；主 Tab 内横滑只切 Tab，不使用返回手势容器；根 Tab 页面注册根 `BackHandler`：非首页返回首页、首页忽略（不 `finish()` Activity、不退出 App），避免边缘右滑或系统返回手势误杀任务栈；代码中没有误调用 `Activity.finish()`
- **主页**（默认首页）：
  - 顶部「今日训练项目」与「今日饮食分析」统一为圆角紧凑磁贴（`HomeTileCard`，圆角 20dp、统一内边距、水波纹点击反馈）；训练磁贴显示训练主题/当天标题（无标题时显示中文动作名）、**总时长**、**已完成组数/总组数**、**进度百分比**与进度条；点击仍进入今天训练详情页
  - 今日进度由 `ObserveTodayWorkoutSummaryUseCase` 组合 `workout_sets` 与 `workout_session` 两条 Flow 实时计算：进度=完成组/总组×100%；新增独立 `workout_session` 表记录当天首次活动与最近活动时间，总时长=最近活动-首次活动，打勾/取消打勾/编辑组均实时刷新
  - 主页新增「今日饮食分析」入口卡片，进入全屏饮食页（带返回）
  - 主页下方新增「体重」卡片：显示当前最新体重、最新称重日期与近 30 天每日平均体重曲线（复用通用 `CurveChart`）；「+ 记录」弹出体重表单快速记录今天（日期/体重/备注可编辑并校验）；「全部称重记录」进入历史页可新增、编辑、删除并二次确认；数据通过 `WeightViewModel`→`WeightRepository`→Room `weight_record` 持久化，重启保留
  - 今天没有记录时卡片显示「今日暂无训练」，并有「开始今日训练」按钮：一键进入今日详情并自动打开添加动作选择器
  - 今日详情页复用 CalendarScreen 的当天动作卡片、按组录入、齿轮/三点菜单、打勾休息倒计时逻辑，只隐藏月份日历网格并带返回按钮
  - 下半部分图片展示区默认显示上传的猫咪举铁图；「更换图片」调用系统 Photo Picker，选中的图片复制到 `filesDir/home_media/`，路径保存到 SharedPreferences，重启后保留，不申请存储权限
- **日历**：
  - 日历主视图只保留 7 列月历网格，不再在下方常驻显示当天动作列表；顶部保留月份左右切换，并新增统计/报表与设置入口图标
  - 日历主视图顶部新增「训练 / 饮食」分段切换（默认训练，训练视图原有容量标签、训练摘要、计划「计」标记与休息日标签全部保留）；饮食视图下格子显示当天总卡路里（有记录但为 0/未填时显示「饮食」标记），不显示训练容量；点某天打开现有全屏饮食页并定位到该日期，复用四餐分区、添加/编辑/删除食物弹窗；返回后仍保留日历饮食视图
  - 有记录的日期格显示当日**正式容量**绿色标签（默认组，重量 × 次数）和训练主题/动作摘要（优先当天标题，否则去重动作名，最多两行、超出省略）；摘要由 `CalendarViewModel.summarizeCalendarDays` 计算
  - 有计划安排的日期格右上角显示蓝色「计」标记，不遮挡/不替换实际容量；休息日日期格底部显示带自定义颜色的休息理由短标签
  - **日期底部计划操作栏**：训练视图点击有计划的日期不再直接跳转，而是在底部显示四项操作：编辑数据（调用现有 `onOpenDayDetail` 进入原 `DayWorkoutDetailScreen`，复用完整计划/动作编辑保存页面）、复制到今天（来源就是今天时禁用）、复制到（复用 `AiDatePickerDialog` 自选目标日期）、删除（AlertDialog 确认）；没有计划的日期不显示操作栏，仍按原逻辑进入空状态详情
  - **复制/删除计划（仅计划表）**：`TrainingPlanRepository.copyDayPlan` 在一个事务中读取来源日期全部 `plan_entries` 与 `plan_days`，目标日期原有计划整组替换为新 id/新日期的副本，完整保留动作名、计划归属、目标组数/次数/次数上限/重量文本/重量kg/时长/距离/原始目标/备注、动作库 id、排序等字段；`deleteDayPlan` 删除该日期全部计划条目与计划日信息；两者都不读写 `workout_sets`，已有实际训练记录不受影响；日期选择/复制/删除业务在 `CalendarViewModel` 与 `TrainingPlanRepository`，UI 仅读 UiState 并发送事件
  - 无安排日期的详情页显示空状态：「今天还没有安排哦，快去安排吧~」、插图、三个按钮（启动力量训练 / 启动有氧训练 / 添加休息日）以及底部 `YYYY-MM-DD 无安排`；日历主视图不再显示这些内容
  - 详情页顶部显示可编辑当天标题、正式容量、动作数、总组数及正式/热身/递减分类；整体使用 MaterialTheme 深色/浅色配色
  - 计划动作填成实际训练时：本地动作库没有的动作名会自动创建自定义动作；同一天同一动作已有实际记录会跳过，避免重复；重量文本只在是纯数字/kg 时转成数值，区间/文字/自重保留在目标中
  - 点击日期：顶部显示可编辑的当天标题、正式容量、动作数、总组数（完成/计划）及正式/热身/递减分类
  - 动作以卡片展示，默认收起；展开后显示每组：组标记（默认序号 / 热 / 减）、重量输入框、次数输入框、对号完成按钮、三点菜单
  - 卡片底部圆点显示每组完成状态（蓝色完成、灰色未完成）；点卡片展开/收起
  - 点「加动作」从本地动作库搜索选择，加入后默认生成 3 组空行（0kg × 0 次）
  - 动作卡片右侧齿轮菜单：动作详情（动作库肌群/器械/目标肌群 + 历史总组数/最大重量/预估 1RM）、设置该动作专属组间休息、设置记录类型（重量+次数 / 仅次数 / 自重次数）、上移/下移排序、替换动作（保留全部已填组数据）、批量填充、删除动作
  - 每组右侧三点菜单：手动开始休息计时（优先用该动作专属休息秒数）、复制本组、设为热身组、设为递减组、输入组备注、设置 RPE（0-10，可空）、删除本组（只删当前组，删除后重排剩余组 orderIndex 并立即刷新容量）
  - 组完成态：打勾后该组整行（组号/类型、重量输入框、次数输入框、单位、对号按钮、更多按钮）浅绿背景高亮，输入框绿色系浅底、文字图标保持高对比可读；取消打勾整行恢复默认；不影响同卡片其他未完成组，也不整块动作卡变绿；所有输入/菜单仍可点击编辑
  - 动作完成状态只由各组的 `done` 自动推导：每组对号是唯一完成操作，不再提供「标记完成」按钮；实际动作卡显示只读的「完成 x/y 组」或全部完成时的「已完成」，仅计划未填实际显示「未开始」；AI 分析报告中的计划状态/计划动作完成率同样按日期+动作匹配实际组并检查 `done` 推导（不依赖旧 `plan_entries.completed` 手动值）
  - 展开后「添加一组」复制上一组重量和次数；组备注与 RPE 在组行下方展示；热身/递减组不计入正式容量
  - 打勾完成某组后自动进入休息倒计时；取消打勾不启动倒计时。业务规则在 CalendarViewModel（通过 RestTimerStarter 读取统一时长/铃声/震动设置），倒计时状态由 RestTimerService/Controller 持有，UI 仅观察 RestTimerViewModel.uiState
  - 动作专属休息秒数、记录类型和当天卡片排序保存在 `exercise_day_settings`；旧记录升级后默认使用全局休息、重量+次数模式和原顺序
- **组间休息倒计时**：
- 打勾后不跳全屏，而是在当前训练页上方显示居中浮层卡片（背景变暗、训练内容仍可见）；`startRestTimerState` 强制重置 `minimized=false` 并恢复前台标志，卡片是否显示只取决于 `active && !minimized`，不再被旧的 `appInForeground=false` 抑制；只有点遮罩/空白或「最小化」才置 `minimized=true` 进入悬浮窗/通知栏
  - 卡片包含圆形进度环、大号剩余 mm:ss、当前设定秒数、-10s / +10s / 完成、左上角「手机震动」快捷开关、右上角「最小化」按钮
  - 点击卡片外遮罩/空白区域等同最小化（不关闭计时、不重置时长）；有悬浮窗权限显示可拖动胶囊，无权限继续前台服务通知；点胶囊或通知回到卡片
  - 点击倒计时时间或下方设定秒数打开时间选择器，可分别设置分钟和秒并立即重置当前倒计时
  - 卡片底部提供独立的「铃声提醒」「震动提醒」开关；设置页同样可配置（默认均开启，铃声为系统默认提示音）
  - 默认休息时长（设置默认 180 秒）在设置页配置；倒计时中临时 ±10s 同步更新总时长
  - 前台服务 `RestTimerService` 保持计时，通知栏持续显示「休息中 mm:ss」
  - 最小化或 App 退到后台时，如已授予 `SYSTEM_ALERT_WINDOW`，显示可拖动的黑色胶囊悬浮窗；点击胶囊/通知返回 App 倒计时卡片；倒计时结束自动移除并按开关响铃/震动
  - 未授权悬浮窗时仅用通知栏，不崩溃
- **统计**：
  - 顶部统计标题 + 设置齿轮；力量训练 / 自重训练 / 饮食 / 体重分段切换（自重先显示空态）；时间范围：周 / 月 / 季 / 年 / 最近（滚动 30 天）/ 自定义起止日期，可左右切换周期并显示当前日期范围
  - `PeriodAggregate` 扩展：总训练容量/正式组/完成组数、训练天数、训练时长（`WorkoutSession`，按范围内有记录训练日汇总）、每日正式容量、日均容量（容量/周期自然日数）、动作表现与最佳组、主要肌群与辅助肌群；新增 `StatsInsightBuilder` 自动生成当期训练评价标题（如「训练节奏比上期更密集，容量在持续积累」）
  - 顶部力量/自重为下划线标签切换；周期为统一分段条 + 居中周期标题（年份/年月/季度/周）与 `yyyy-MM-dd — yyyy-MM-dd` 日期范围；评价卡按截图改为上下堆叠：当前日均大字绿色进度条 + 对比周期大号灰色进度条、各自日期区间与「日均变化 +x%」
  - 四个指标卡：带主题绿色图标，训练容量、训练次数·天数（`X 次 · Y 天`）、训练时长（分钟）、完成组数，均带较上一周期变化百分比；`PeriodAggregate.trainingSessions` 补充训练次数
  - 容量趋势卡：顶部当前周期绿色总值 / 对比周期灰色总值 + 日期范围 + Compose Canvas 自绘双折线（绿色当前、灰色对比，含数据点），展示两周期总容量与变化百分比，无第三方图表库
  - 肌群训练分布卡：主要训练 / 辅助参与切换；使用开源 MuscleMap（MIT）SVG 素材 `app/src/main/assets/muscle_front.svg` / `muscle_back.svg`，每个肌群为独立 `<g id="...">` 分组（CHEST、LATS、GLUTES、QUADS 等 13/14 个语义组）；Compose 端 `DocumentBuilder` 解析 SVG 分组、`PathParser` 解析 path 并绘制；**正面、背面同时左右并排显示**，两个人体图都按训练量着色（主要肌群 primary 强度、辅助肌群 tertiary 次色、未训练灰色，日/夜间主题自适应）；点击任一肌肉区域用 Compose `PathHitTester` 按具体 SVG path 做命中测试并高亮选中区域，再次点击或点击空白取消；下方显示选中肌群名称、该周期训练组数、容量与相关动作列表（来自已有 `MuscleGroupCount` 聚合扩展的 volumeKg/exerciseNames，不重复查库/统计原始组；未标注动作归入「未分类」）；支持大肌群 / 小肌群进度条与图例
  - 动作表现卡：1RM 预估 / 最大重量切换；关注动作默认预置深蹲（杠铃深蹲）、硬拉（杠铃硬拉）、卧推（杠铃卧推）三个；动作采用双列紧凑卡片，显示缩略图、名称、大号 1RM/最大重量、最佳组 × 次数与日期、同期对比（有上一周期数据时显示）；「添加关注」可从动作库搜索多关键词选择、卡片删除按钮移除；关注列表保存到 Room `stats_focus_exercise` 表（DB v14，重启保留），用户删除全部后不会重新灌入默认
  - 所有卡片、文字、图表与进度条使用 `MaterialTheme.colorScheme`，自动适配日间/夜间/跟随系统主题
- **统计页饮食视图（0.36.0 布局简化）**：复用周/月/季/年/最近/自定义周期选择与左右切换；`GetDietMacroSummaryUseCase`/`ObserveDietNutritionTrendUseCase` 生成当前周期总卡路里/蛋白质/脂肪/碳水与真实日均。第一张《饮食总览》只保留每日总卡路里(kcal)曲线 + 2×2 汇总/日均摘要；第二张《总曲线图》去掉卡路里，只显示蛋白质(g)、脂肪(g)、碳水(g)三条曲线，统一使用左侧 g 轴、图例、点击分类名/曲线高亮联动、tooltip、双指缩放/拖动、双击或「重置缩放」按钮；原第三张《分类营养趋势》及切换状态/卡片/文案/样式映射无用代码全部删除，两个趋势沿用同一 `StatsUiState.diet` 与周期，空数据安全显示「暂无饮食记录」
- **饮食曲线单位与 tooltip**：`CurveChart` 通用组件支持可选左/右轴（`CurveAxis(label, unit, includeZero, tickCount)`）；卡路里图使用左轴 kcal，总曲线图统一左轴 g，刻度带单位；图例与标签明确带单位，点击分类名或曲线时曲线加粗/其余变淡且轴标题/刻度高亮；两个图表均支持点击或长按数据点显示日期 + 带单位数值 tooltip（统一由 `CurveChart` 绘制与命中）
- **饮食空数据与真实日均**：`DietDailyTotal.hasRecords` 标记由 `fillMissingDietDays` 补齐的无记录天；`StatsViewModel` 过滤无记录天后再交给 `StatsDietUiState.trend`，不再把 0 与后续点连线；`calculateDietDailyAverages` 按有记录天数计算卡路里/蛋白质/脂肪/碳水日均（无记录为 0）；两个趋势图都只使用有记录天，空数据不绘制贴底 0 线
- **饮食曲线双指缩放与拖动**：通用 `CurveChart` 增加 `zoomEnabled` 与内部 `CurveViewport`（`CurveChartViewport.kt`）：双指捏合缩放 X 轴时间范围（最小显示跨度限制、最大为全范围），放大后单指水平拖动 pan 并限制边界不越界留白；缩放/pan 只消费图表区域横向手势与双指手势，单指纵向拖动仍交给外层 LazyColumn 滚动；双击图表或缩放后出现的「重置缩放」按钮恢复全范围；缩放后重新计算可见区间的 Y 轴 bounds/刻度/单位（卡路里图左 kcal，总曲线图统一左 g），图例、分类/曲线高亮、点击/长按 tooltip 均使用当前 viewport 映射；空数据、单点或仅 2 点安全禁用缩放；饮食总览与总曲线启用缩放，其他页面默认不启用
- **饮食本地中文食物库（0.37.0）**：从 GitHub `Sanotsu/china-food-composition-data` 的固定 commit `d15675c27582748307023b7ee7aca2a63fc52756` 拉取推荐版 `json_data_v3_20260825_qwen38max_kimi_k3_fixed_en` 下 61 个原始分类 JSON（1677 条，约 1.32MB），原样存入 `app/src/main/assets/china_food_composition/` 并附 `SOURCE.md`；`LocalFoodNutritionRepository` 用 `AssetManager` 本地解析 `foodCode/foodName/energyKCal/protein/fat/CHO`（每 100g；`Tr` 按痕量 0，`—`/空值/`un` 等缺失条目不进入自动估算库，不强行补 0），额外支持 `englishName` 检索；`SearchFoodCompositionUseCase` 在领域层做中文名/基础名/前缀/包含/子序列/错字相似度排序（如“鸡胸肉”召回“鸡胸脯肉（代表值）”、“西蓝花”召回“西兰花”）；`CalculateFoodPortionUseCase` 按克或份自动换算（1 份 = 100g，界面明确提示）；添加弹窗输入名称后展示候选，选中只需填份量并自动计算四项营养值，可逐项手动修正、保留修正并恢复自动计算；未找到/无合适候选提示“未找到，可手动输入营养值”，不自动生成 0；旧饮食记录表结构不变（DB v20），编辑旧记录仍以手动模式完整保留原字段；移除旧内置 `food_nutrition.json` 与旧 `EstimateFoodNutritionUseCase`
- **饮水记录（0.38.0 / DB v21）**：新增 `water_record` 表（id、date、amountMl、可空 timestamp）与 `MIGRATION_20_21`（只建新表与日期索引，不动旧表）；`WaterRecord`/`WaterRepository`/`RoomWaterRepository`/`WaterRecordDao` 按单次插入、按日期观察累计、区间汇总（总量 + 有记录天数）；`AddWaterUseCase` 校验单次 1–5000ml 并写入当前时间戳；饮食页（跟随日期切换）新增饮水卡片：今日/当日已喝与目标进度、`+200ml`/`+300ml`/`+500ml` 快捷按钮、手动输入并记录，手动校验错误提示、不生成 0；目标默认 1700ml，可通过「修改目标」在 500–10000ml 之间修改并持久化到 `GymLogSettings` SharedPreferences；统计页饮食视图新增「饮水汇总」卡片，显示区间总量、有记录天数和按有记录天数计算的日均；所有颜色使用 MaterialTheme colorScheme，适配日/夜间
- **饮水减少/编辑、汇总文案与饮水曲线（0.39.0 / DB v22）**：`water_record` 改为按 date 唯一（每天一条累计记录），`MIGRATION_21_22` 按 date 求和合并旧多条记录并保留最近时间戳；`WaterRecordDao` 原子 `adjustDayTotal`/`setDayTotal` 并保证不低于 0；`WaterRepository` 增加 `observeDailyTotals`/`adjustDayTotal`/`setDayTotal`；`WaterAdjustment` 统一 50ml 步长/单日上限 50000ml 与滑块取整；`AddWaterUseCase` 支持正负增量，`SetWaterTotalUseCase` 用于滑块/直接编辑，`ObserveWaterTrendUseCase` 将区间无记录天填 null；饮食页饮水卡片保留快捷 +200/+300/+500 与手动输入（支持负数减少），新增 50ml 步进滑块、点击饮水数字直接编辑并保存，写入串行化避免快速拖动乱序，修改后立即刷新并持久化；早中晚加餐/全天/单条食物汇总统一为「蛋白质 xg · 脂肪 yg · 碳水 zg」（最多 1 位小数，空值 0g，无单字/破折号/长小数）；统计页饮食视图最下方改为「饮水」卡片，保留总量/记录日日均并在下方用通用 `CurveChart` 绘制每日饮水曲线（左 Y 轴 ml 刻度、X 日期、无记录天 null 断线不画 0、tooltip、缩放/拖动/重置、空数据安全）
- **饮水水杯控件（0.40.0）**：遵循“只改饮水功能”，移除饮水卡片原 Material3 滑条与“手动增减（ml，负数为减少）+记录”输入区及其状态/文案/负增量死代码；新增 `WaterGlassCup.kt`：水杯轮廓使用 Atlas Icons Water Glass SVG（MIT，可商用免署名，来源 https://proicons.com/icons/88765/water-glass/）转换的 `res/drawable/ic_water_glass.xml` 经 `painterResource` 绘制；水位填充不使用 Lottie/额外依赖，由 Compose Canvas 在水杯内部裁剪区绘制两层正弦波并随水位上下移动、用 `rememberInfiniteTransition` 做轻微波动；夜间模式使用主题 tertiary 柔和蓝半透明（back/front alpha 更低），日间同色系略清晰；水位高度由 `WaterAdjustment.fillFraction(total/goal)` 在领域层算好写入 `WaterUiState.fillFraction`，从杯底向上填充；上下拖动水杯将杯内位置映射为 0..1 比例，ViewModel 按 50ml 取整并最低 0ml 经 `SetWaterTotalUseCase` 持久化，同时保留点击饮水数字直接编辑保存、+200/+300/+500 快捷按钮、修改目标（默认 1700ml）及既有饮水统计曲线
- **成就与本月挑战数据定义 + Room 持久化（0.41.0 / DB v23，第一步不改 UI）**：`AchievementMetric.kt` 定义成就与本月挑战共用的统计指标；`AchievementDefinition.kt`/`AchievementCatalog.kt` 集中预置 32 个成就（STREAK 5、VOLUME 1、STRENGTH 9、HABIT 8、FUN 3、PERSONAL_RECORD 6），字段 id/title/category/description/ruleType/levels/unit/emoji/analogy/metric，支持 FIXED_THRESHOLD 多等级与 PERSONAL_RECORD 动态最佳；累计吨位只引用正式组容量指标（1/5/10/20/30/50/100/500/1000 吨及对应小汽车/大象/双层巴士/装甲车/主战坦克/重型坦克/蓝鲸/小型货轮/巡洋舰类比）；`MonthlyChallenge.kt`/`MonthlyChallengeCatalog.kt` 定义 5 个月度模板（12 次训练、50 吨正式容量、饮水达标 15 天、饮食记录 20 天、3 次含热身+递减训练），与成就共用 `AchievementMetric`/`AchievementRuleType`；`SelectMonthlyChallengeTemplateUseCase` 按 yyyy-MM 月份序号取模稳定选模板；`EnsureMonthlyChallengeUseCase` 每月首次检查并 `INSERT OR IGNORE` 写入缺失挑战；`RecordAchievementProgressUseCase` 按定义计算等级/个人记录并调用 Repository；Room 新增 `unlocked_achievement`（`achievementId` 唯一、首次 IGNORE 保留 unlockedAt，多等级升级或同等级个人纪录提升时更新 level/snapshotValue）与 `monthly_challenge`（`monthKey` 唯一、模板快照字段/完成字段），`MIGRATION_22_23` 只建表/索引保留全部旧数据；`GymLogRepositories` 暴露两个 Repository；本次未改 UI 或统计聚合
- **成就统一统计、评估引擎与 Flow 事件（0.42.0 / DB v24）**：`AchievementStats` 统一模型覆盖训练总量/当前与最长连续天数/正式容量与组数/单日最大/热身与递减/三大项/1RM/周达标、饮水与饮食累计/连续、体重/AI同步/CSV导出/自定义/全勤日、夜猫与晨铁、当月训练/容量/饮水达标天数/饮食天数/含热身+递减次数；`BuildAchievementStatsUseCase` 只复用现有 Repository 的 Flow/方法（WorkoutRepository、WorkoutSessionRepository、DietRepository、WaterRepository、WeightRepository、ExerciseRepository、AerobicTypeRepository、AchievementEventRepository），不改/不复制 DAO 查询；`AchievementStatsCalculator` 纯计算，正式容量仅 DEFAULT 组，热身/递减不计容量但触发对应计数，连续天数按日期去重，饮水按每日总量对比目标 mL；`AchievementEvaluator` 对 FIXED_THRESHOLD 取最高达标等级并给下一级 target/progress（已持久化等级不回退），PERSONAL_RECORD 首次正有效值解锁、以上次最佳快照为 target 仅更高才刷新；`MonthlyChallengeEvaluator` 按模板 metric 读取当月值；`SyncAchievementProgressUseCase` 只把新解锁/升级/个人纪录写入 Room 并经 `AchievementEventBus` 的 SharedFlow 发布事件；`EvaluateMonthlyChallengeUseCase` 首次生成稳定当月挑战、达标仅写一次 completed/completedAt 并发布一次完成事件；Room v24 新增 `achievement_event_counter`（AI 同步/CSV 导出计数），`MIGRATION_23_24` 只建新表；AI 计划同步成功与 CSV 复制/分享/保存成功后最小埋点递增计数；删除旧占位 `RecordAchievementProgressUseCase`（由评估引擎+同步 UseCase 取代）；单测覆盖连续断档、正式容量/吨位、三大项与阈值、热身/递减、饮水连续、周达标/当月模板稳定与进度、等级升级、PR 刷新、Flow 事件一次；未改 UI
- **成就系统与主页本月挑战 UI（0.43.0，不改业务规则/DB）**：新增共享 `AchievementViewModel`（主页与成就墙唯一 UiState，合并监听训练组/训练会话/饮食/饮水/体重/自定义动作/有氧/事件计数 Repository Flow，经 `BuildAchievementStatsUseCase`→`SyncAchievementProgressUseCase`→`EvaluateMonthlyChallengeUseCase` 刷新，不写阈值判断）；主页 `HomeTileCard` 新增“本月挑战”磁贴（年月、Emoji、标题、当前/目标带单位、进度条、剩余天数；已完成显示已完成+完成日期）与“成就摘要”磁贴（已解锁/总数、最近 1–2 个六边形勋章+名称）；新增独立二级页 `AchievementWallScreen`（不新增底部 tab）：顶部分类 `全部/坚持/吨位/表现/习惯/趣味/个人纪录/本月挑战` 横滑 `FilterChip`（选中项自动滚入视野）、`LazyColumn` 稳定 key、统一 `AchievementMedal` 六边形主题渐变勋章（已解锁高亮/未解锁灰暗、多等级角标）、卡片展示条件/类比/等级进度或个人最佳/解锁状态与日期，未解锁灰暗但保留进度；主页本月挑战点击进入并选中本月挑战分类，摘要点击进入全部；二级页使用 `SwipeBackContainer` 支持返回键与右滑返回，主页保持 HorizontalPager 右滑只切 tab/忽略且返回键不退出；根级 `AchievementNotificationHost` 订阅 `AchievementEventBus` 的 SharedFlow 经 UiState 队列显示轻量 Snackbar（解锁/升级/个人纪录刷新/挑战完成），重复项合并、连续项排队，训练/饮水/饮食/体重/AI 同步页面操作都能看到；`AchievementUiMapper` 纯映射并新增单测；无图片下载/第三方成就 SDK/新图标资源；真机验证主页进度刷新、训练解锁 Snackbar、饮水解锁 Snackbar、挑战进度 2→3 和成就墙分类/返回/右滑
- **主页磁贴拖拽排序与有氧日历摘要修复（0.44.0 / DB v25）**：主页 6 个磁贴（今日训练、本月挑战、成就摘要、今日饮食分析、有氧运动、体重）由 `HomeScreen` 的统一 tile host + `HomeTileReorderState` 支持长按拖动，卡片跟随手指、目标位置高亮、长按触感反馈、边缘自动滚动；松手经 `HomeViewModel.moveHomeTile`→`HomeTileOrderRepository`→Room `home_tile_order` 配置表持久化，`MIGRATION_24_25` 仅新增配置表保留旧数据；`HomeTile.kt` 集中定义默认顺序及去重/补全/移动规则，拖拽后短暂点击抑制保证长按不触发跳转；主页图片区固定在底部不参与排序；有氧日历修复：`CalendarViewModel` 注入 `AerobicRepository.observeAll()` 加入日历聚合，`summarizeAerobicForMonth` 按日汇总类型/时长，新增 `CalendarUiState.dayAerobicSummaries` 与 `selectedAerobicRecords`；月历格显示“有氧”角标与有氧摘要，力量+有氧并存互不覆盖；当天详情页新增独立 `AerobicDayRecordsSection` 展示类型/时长/卡路里/距离/备注并复用现有有氧管理弹窗；新增 `HomeTileOrderTest` / `CalendarAerobicSummaryTest`；真机验证拖动排序重启保持、长按不触发卡片跳转、有氧记录保存后日历格标记与当天详情展示
- **动作库标准肌肉分类与自定义动作补齐（0.45.0 / DB v26）**：保留现有 1324 动作库、不下载新资源；`ExerciseMuscleGroup.kt` 固定中文标准分类 胸/背/腿/臀/肩/手臂/核心/有氧/全身/其他，集中纯映射 `resolveExerciseMuscleGroup(bodyPart,target)`（upper legs+glutes→臀，其余腿→腿；兼容旧中文自定义分类与 target 兜底）；`ExerciseEntity` 新增可空 `muscleGroup` 枚举名字段，`MIGRATION_25_26` 只 ADD COLUMN 并用同一映射 UPDATE 回填全部旧动作/自定义动作，保留动作与训练记录；种子导入同样写入分类；`ExerciseRepository` 提供 `observeByMuscleGroup` / `observeMuscleGroupCounts` / `searchByMuscleGroupAndKeyword`，`ExerciseCatalogQueryUseCase` 复用现有 token/中文别名搜索实现分类+关键词查询与全 10 类计数（含 0）；`ExerciseSearch` 加入标准分类中文名；动作库 UI 搜索框下新增“全部+10 分类”横滑 `FilterChip` 并显示每类数量、空状态/元信息同步标准分类；自定义动作编辑器改为必选标准肌肉分类的 `FilterChip`、名称标注中文必填并保留器械/目标肌群可选与既有相册图片/GIF→私有目录复制；新增/编辑/删除继续走 Repository 且删除不动训练记录快照，选择器复用同一动作库流并显示标准分类；现有 1324 映射覆盖：1322/1324 归入明确分类（胸163、背203、腿142、臀144、肩143、手臂329、核心169、有氧29、全身0），其余2条颈部归“其他”；新增 `ExerciseMuscleGroupTest` / `ExerciseCatalogQueryUseCaseTest`，真机验证迁移覆盖、分类筛选计数、自定义动作在动作库与训练选择器中的搜索/展示；计划导入选择器复用同一动作表数据源，旧数据保留
- **动作库与动作选择器分类筛选 UI（0.46.0，不改数据库）**：新增 `ExerciseCategoryFilter`（全部、胸、背、腿、臀、肩、手臂、核心、有氧、全身、其他、自定义）及纯筛选/计数规则，标准分类包含对应自定义动作，“自定义”只看 `isCustom`；`ExerciseCatalogQueryUseCase` 增加分类+关键词查询与 12 类计数；新增共享 `ExerciseCategoryChips` 横滑 `FilterChip`（含数量）同时用于动作库和所有添加/替换/计划替换选择器；动作库与选择器状态统一走 `ExerciseViewModel` / 新增 `ExercisePickerViewModel`（复用同一 `ExerciseRepository.exercises` Flow、中文/英文/标准分类搜索规则，UI 不写分类判断）；`ExercisePickerDialog` 保留搜索框并新增分类栏，列表继续显示缩略图/看动图、中文名回退英文、标准分类标签；动作库右下角改为显眼 Extended FAB“+ 自定义动作”，表单继续必选标准分类、中文名称必填、器械/目标可选、相册图片/GIF 私有复制；新增立即出现在“自定义”分类与搜索结果，编辑/删除带确认且删除不动训练记录快照；自定义无动图时复用 `GifStaticFallback` 占位与“暂无动图”文案不崩溃；新增分类筛选/自定义&计数单测；真机验证分类筛选、搜索、自定义中文动作+选图+重启保留、用于训练添加动作及删除后历史记录保留
- **主题背景修复（0.35.0）**：`GymLogTheme` 改为根级 `Surface(color = colorScheme.background)`，同步用 `ColorDrawable(colorScheme.background)` 设置窗口背景并修正状态栏/导航栏明暗图标；根 `GymLogApp` Box、Scaffold、NavigationBar、`SwipeBackContainer` 与设置页根容器显式使用 `colorScheme.background/surface`；`SettingSectionSurface` 使用 `surface` + `onSurface`，分割线用 `outlineVariant`，避免设置页夜间露出系统浅色窗口；夜间 `DarkColors.background=#0F1210`、`surface=#1A201C`（卡片略亮一档），日间保持浅色；新增 `values-night` 窗口背景与主题资源防止冷启动/切换闪白；审计其余页面硬编码白底（仅在深色悬浮窗/用户自选色块上保留必要的对比色）
- **统计分类统一管理**：`StatsTrainingMode` 与 `StatsCategorySetting` 归入 domain；`stats_category_setting` 表（DB v20）保存分类排序和显示隐藏，`RoomStatsCategoryRepository` 统一归并/持久化；统计页顶部 `StatsCategoryTabs` 点击切换，**长按约 3 秒**进入排序模式并横向拖动重排（松手持久化），排序模式可点 × 仅隐藏分类入口；设置页新增「统计数据」入口 → `StatsCategorySettingsScreen`，列出全部统计分类及显示/隐藏开关；隐藏/删除仅影响统计页入口，不删除任何训练、饮食、体重、有氧数据
  - **统计页体重视图**：复用相同周期/日期范围选择；`ObserveWeightCurveUseCase` 提供区间每日平均体重，`ObserveLatestWeightUseCase` 提供当前最新体重；卡片显示当前体重、最新日期、区间起始、区间变化（末值-首值 kg）与 `CurveChart` 体重曲线，单点/无数据安全显示
- **动作库**：Room 本地存储，首次启动从资产 JSON 预置 1,324 个动作；已从 [中文翻译版 exercises-dataset](https://gitee.com/will-eventually-become-a-cat/exercises-dataset)（提交 `9345ecb…`，2026-07-25 翻译）补全 1324 个预置动作的中文翻译名，全部进入 `exercise_alias`（1318 个唯一中文名 key，重复译名保留首个映射），UI 显示优先中文，无中文别名回退英文
  - 顶部搜索：匹配动作中英文名、中文别名、肌群（含中文标签）、器械，支持多关键词；搜索使用 Repository enrich 后的 `displayName/searchAliases`
  - 训记标准中文名：`Foveluy/Xunji-movements` 提交 `6106423…` 的 1213 个名称全部导入 `exercise_alias`（source=`XUNJI_STANDARD`），其中 **245 个高置信匹配**到 1324 动作库（`xunji_alias_map.json`，按装备/动作/姿态概念与中文名相似度筛选）；其余 968 个保留 `exerciseId=null` 待匹配，不丢词表
  - 动作库与日历的动作选择列表中，每个动作左侧显示来自数据集的静态缩略图，右侧有「看动图」小按钮
  - 点击缩略图或「看动图」才弹出 GIF 预览（Coil + coil-gif，循环播放、带关闭按钮）；列表不自动播放 GIF
  - GIF/静态图使用数据集媒体地址（cdn.jsdmirror.com 国内镜像优先，gh-proxy.com、GitHub raw 与 jsDelivr 作为备用），由 Coil 做内存与磁盘缓存，第二次可快速打开；加载失败回退静态图，全部失败时显示占位图并提示「暂无动图」，不崩溃
  - 网络可达性修复：`GymLogApplication` 显式实现 `ImageLoaderFactory` 并注册 `coil.decode.GifDecoder`（coil-gif 2.7.0），磁盘缓存固定使用 `cacheDir/image_cache`（保留已有缓存）；媒体地址顺序为 `cdn.jsdmirror.com`（jsDelivr 国内镜像，真机网络实测可达）→ `gh-proxy.com` 代理镜像 → GitHub raw → jsDelivr，静态图与 GIF 都逐个尝试候选地址，全部失败时回退占位图/静态图
  - GIF 预览弹窗内可「更换动图」从相册选一张本地图片（复制到私有 `filesDir/exercise_media`，不申请存储权限），可「恢复默认动图」；有替换入口的地方同时提供「更换动作」
  - 计划动作列表与日历当天训练卡片都显示动作库静态缩略图，点击缩略图/看动图才播放一个 GIF；动作详情弹窗自动播放一个 GIF；加载失败回退静态图
  - 新增自定义动作：中文名必填，分类（部位）、器械、肌群可选，可从相册选择图片/GIF（复制到私有 `filesDir/exercise_media`，不申请存储权限）
  - 编辑/删除仅对 `isCustom=true` 的自定义动作开放，Repository 二次校验；系统预置 1324 动作不可编辑/删除，删除自定义动作会清理其本地图片/GIF，跨重启保留
- **设置**：
- 仅通过主页齿轮进入；全屏 Settings 页面保留底部导航栏/状态栏安全边距和返回按钮
- **折叠式设置页**：用户信息、AI 对话/分析、AI 接口配置、主题模式、主页图片、动作库、倒计时与提醒、训练计划、数据导入导出等 9 个模块每次进入设置页都默认全部收起（`expandedKey` 使用普通 `remember`，初始 null，不恢复上次展开状态），仅显示标题 + 简短摘要；用户信息摘要显示「未填写 / 已填写」，点击标题在模块内展开名字/年龄/身高/体重输入框和保存按钮（仍保留「打开完整用户信息编辑页」入口），保存成功后自动收起并刷新摘要；其他模块点击标题展开、再次点击收起（同一时间最多展开一个模块），原有按钮/输入框/开关/导入导出功能全部保留；不改变或影响任何已保存数据
- **主题模式**：设置页「主题模式」模块三选一：日间模式 / 夜间模式 / 跟随系统（默认跟随系统）；`ThemeViewModel` 状态驱动 `GymLogTheme(themeMode)`，切换立即全局生效并写入 SharedPreferences，重启保留；跟随系统使用 `isSystemInDarkTheme()` 自动切换；`GymLogTheme` 同步设置系统状态栏/导航栏图标明暗；所有页面、卡片、文字、按钮与高亮统一使用 `MaterialTheme.colorScheme`（日历绿色容量标签/对勾/圆点使用 primary/onPrimary，计划标记使用 tertiary/onTertiary，提示遮罩使用 scrim/surface），主题相关高亮/标记/遮罩不再硬编码固定颜色
- **用户信息**：设置页顶部入口，显示摘要（未填显示「点击填写」）；点击进入全屏编辑页，可编辑名字、年龄、身高 cm、体重 kg（身高体重支持小数）；输入校验在 `UserProfileValidator`，非法值显示字段级错误不保存不崩溃；数据保存到 Room `user_profile` 单行表，重启保留
- **AI 对话 / 分析（选日期 → 发送时内部读取数据）**：设置页 AI 入口进入聊天页，包含用户/AI 消息气泡、底部输入框与发送按钮、日期范围选择；点起止日期弹出 DatePicker 后立即生效，不再需要「应用日期范围」或手动「载入训练数据」；非法范围（起止颠倒或超出 2000–2100）由 `AiDateRangeValidator` 提示并阻止发送
  - 只有用户点击「发送」时 `AiChatViewModel.sendMessage()` 才在发送任务内部调用 `BuildAiChatContextUseCase`：复用 `BuildAiAnalysisReportUseCase` 生成用户信息/训练计划/实际训练/完成率/容量，复用 `GetDietMacroSummaryUseCase` + `ObserveDietNutritionTrendUseCase` 生成饮食汇总与每日趋势，复用 `ObserveWeightCurveUseCase` + `ObserveLatestWeightUseCase` 生成体重统计，复用 `ObserveAerobicStatsUseCase` 生成有氧统计；所有读取走既有 Repository/统计聚合，无重复查询、不直接访问 DAO；上下文由纯格式化器 `AiChatContextFormatter` 拼装
  - 设置页「AI 接口配置（OpenAI 兼容）」配置 Base URL、API Key、模型，保存到 Room `ai_config` 单行表（DB v13，`MIGRATION_12_13` 只新建该表）；API Key 输入框掩码显示，仅保存在本机
  - 上下文构建完成后复用 `SendAiChatUseCase` → `OpenAiCompatibleChatRepository`，以 POST JSON 请求 `Base URL + /chat/completions`（`Authorization: Bearer` 若配置 API Key）；没有后台自动请求；请求期间显示正在读取/等待回复并可点击「取消」，取消会 disconnect 当前连接；数据读取失败或请求失败显示友好错误不崩溃
  - AI 回复到达后本地调用 `AiPlanResponseExtractor` 检测可解析计划：消息下方显示「同步到日历」按钮；点击弹出预览弹窗，展示新增/修改/删除的日期、动作、重量、组数，选择「追加」或「覆盖该时间段计划」，确认后由 `ApplyAiPlanUseCase` 只写入 `plan_entries`，日历通过 Room Flow 自动刷新；不会删除实际训练记录；解析失败显示友好提示
  - AI 回复的检测/预览/确认仍使用现有 `AiPlanResponseExtractor`、`ExtractAiPlanResponseUseCase`、`ApplyAiPlanUseCase` 与计划预览弹窗，继续沿用 `date,week,weekday,exercise,sets,reps,weight_kg,notes` 计划调整数据约定；每条 AI 回复记录发送时日期范围，预览/应用按该范围执行，避免改日期后同步错位
  - 旧复制/粘贴兜底入口（聊天页右上角按钮）已隐藏，`AiAnalysisScreen`/旧报告、提示词和剪贴板逻辑保留，不改动、不清理已有数据
- 以下为旧复制/粘贴兜底工具（入口已隐藏，代码保留）：
- `BuildAiAnalysisReportUseCase` 读取用户信息、时间段内计划条目/计划日程、实际训练记录，生成 Markdown 风格结构化文本：实际记录含日期、动作、组序号、组类型、重量×次数、完成状态、RPE、备注；另含计划/实际完成率与正式组容量统计、按动作容量；支持一键复制分析文本
- **发送给 AI 分析（纯手动）**：`BuildAiSendPromptUseCase` 在报告后附加系统提示词，明确要求 AI 在建议末尾附上“计划调整数据”代码块（优先 CSV：`date,week,weekday,exercise,sets,reps,weight_kg,notes`，日期优先，无法确定日期时用相对分析范围起点的周数/星期；支持管道行/键值行兜底，并说明无需调整时不要输出虚假数据）；点击按钮只复制完整提示词到剪贴板，App 不会自动发起任何 AI/网络请求；原「复制分析文本」保留
- **AI 返回内容同步**：页面提供「粘贴 AI 返回内容」输入框和「同步 AI 计划到日历」按钮；`AiPlanResponseExtractor` 优先提取 fenced code block、Markdown 表格、CSV 段，找不到再用带标签/日期/周数/宽自然语言行兜底，支持个别坏行跳过、周数/星期换算成日期；解析后仍先预览新增/修改/删除，选择「追加」或「覆盖该时间段计划」并确认后才通过 `ApplyAiPlanUseCase` 写入计划表，不删除实际训练记录；失败给友好提示；原「兜底：直接粘贴调整后的计划」入口完整保留
  - 粘贴区支持 CSV 表头（date,exercise,sets,reps,weight,notes 及常见别名）、无表头管道行（2026-12-18 | 杠铃卧推 | 4组x8次 | 60kg | 备注）和键值行；`AiPlanTextParser` 解析并校验日期范围/数值，错误给出行号友好提示不崩溃
  - `PreviewAiPlanTextUseCase` + `mergeAiPlanDrafts` 对比时间段内已有计划，预览新增/修改/删除（日期、动作、组数、次数、重量前后值）；可选「追加」或「覆盖该时间段计划」
  - `ApplyAiPlanUseCase` 确认后仅同步到 `plan_entries`（修改命中条目、新增条目、覆盖模式删除范围内未命中的计划条目），绝不删除 `workout_sets` 实际训练记录；不涉及新表/新迁移（沿用 DB v12 计划表）
- 主页图片入口「更换主页图片」（与其他主页图片入口相同，复制到私有目录）
  - 默认组间休息时长（分/秒）、倒计时结束「铃声提醒」和「震动提醒」开关
  - 「显示在其他应用上层」悬浮窗权限引导入口与当前授权状态
  - 训练计划导入入口只保留在设置页「训练计划」模块；主页、日历无安排空状态与训练详情页均不再显示「导入训练计划」按钮
  - **复制 CSV 到剪贴板**：把全部训练历史记录生成 CSV 文本写入系统剪贴板（可直接粘给 AI 分析）
  - **保存 CSV 到本地**：SAF `CreateDocument` 让用户选保存位置和文件名，默认 `gymlog_backup_yyyyMMdd.csv`，UTF-8 带 BOM 防 Excel 乱码
  - **分享 CSV**：写入 `cacheDir/exports/gymlog_backup_*.csv`（UTF-8 BOM），通过 FileProvider 生成 `content://` URI，再调用系统分享面板
  - **导入历史记录 (CSV)**：SAF `OpenDocument` 选择 `.csv`，校验固定表头及 date/set_type/weight_kg/reps/done/rpe 格式，失败给出列名/行号提示；预览记录条数、日期范围与前 5 条；可选「追加导入」或「覆盖导入」；追加按日期+动作+组类型+重量+次数+done 多重集去重避免完全重复记录；覆盖只清空 `workout_sets` 后导入，不删除动作库、训练计划、休息日、当天标题；导入后 Room Flow 自动刷新日历容量、统计页与动作历史
  - CSV 表头：`date,exercise,set_type,weight_kg,reps,done,rpe,note`，每行一条组记录，`set_type` 为 `default` / `warmup` / `drop`，`done` 为 `1` 或 `0`，`rpe` 为空或数字
  - 按日期、动作 id、组 orderIndex、id 排序；字段按 RFC 4180 规则转义；`date` 为 yyyy-MM-dd
- **通用训练计划导入**（仅保留设置页入口；主页、日历空状态、训练详情页不提供入口；系统文件选择器支持 `.xlsx` 与 `.csv`）：
  - 通用解析器：自动扫描并识别明细表头（日期 / 星期 / 周数 / 动作 / 组数×次数或分开的组数、次数列 / 重量或起始重量 / 备注、执行要点）；有日期按日期导入，有周数+星期按开始日期所在自然周排期并跳过早于开始日期的日期，无周数时按进阶表的最大周数重复排期（默认 1 周）
  - 多工作表 XLSX 读取：ZIP+XmlPullParser 读取 workbook/rels/sharedStrings/styles/worksheets，支持共享字符串、内联字符串、日期样式；CSV 支持 UTF-8 BOM、GB18030 回退、逗号/分号/Tab/竖线分隔与带引号/换行字段
  - 目标文本解析：`4×4`、`4×6–10`、`3×30米`、`3×30秒`、`3×30分钟`、`3组 10次` 等拆出组数/次数区间/时长/距离，同时保留原始文本；重量 `45–55kg`、`60kg起`、`10–12kg/手`、`自重`、`适中`、`按主计划` 等原文保留不崩溃
  - 针对上传的《8周力量增肌训练计划-2.xlsx》：识别「训练总览」每天训练重点/备注、「三大项8周进阶」各周深蹲/卧推/硬拉的重量与组×次、「每日训练明细」的星期/动作/目标/起始重量/执行要点、「体能与执行规则」作为计划规则；主项明细中的“按8周主计划/按主计划”会被替换成对应周的重量与组×次
  - 导入流程：选文件 → 解析预览（识别到的表头 + 前几行 + 排期摘要）→ 选择开始日期（默认今天）→ 按星期批量或逐日勾选跳过（有实际记录的日期默认勾选）→ 选择追加或覆盖未来计划（覆盖只删除开始日期起的计划条目，不删任何 `workout_sets` 实际记录）→ 确认导入；失败/损坏/未识别表头给出清晰提示
  - 导入页是全屏页面（Activity 根内容，不是 Dialog/BottomSheet）并使用 Scaffold：顶部栏处理状态栏，底部固定确认栏单独 `navigationBarsPadding() + imePadding()` 再额外留 16dp 底部安全边距，按钮至少 56dp 高、完整位于手势条上方，Scroll 内容区可滚到底；底部确认按钮文案带汇总「确认导入（30个训练日 / 218个动作目标）」，右上角同时提供「确认导入」文字按钮作为兜底，旁边「重选」可换文件
  - 动作库自动匹配：按“手动记住的别名映射 → 原名精确 → 忽略大小写/空格/标点标准化 → 内置中英文常见动作别名”匹配本地 1324 动作库；匹配到的 `plan_entries.exerciseId` 关联动作库动作，导入预览与日历当天计划显示缩略图/看动图/已匹配名称；未匹配显示“未匹配”，任何条目都可点“更换动作”从动作库搜索替换
  - 手动更换计划动作会写入 `exercise_alias_mappings` 并同步同名计划条目，之后再次导入同类动作名自动沿用；不修改任何已生成的 `workout_sets` 实际记录；旧版本已导入的计划条目在打开日历时自动补做匹配
  - 已匹配的计划条目填入实际训练时优先使用动作库动作 id/名称（无匹配时回退自定义动作），且同一天已有同名/同 id 实际组时跳过避免重复
- **动作替换与同步**：替换计划动作或当天训练动作（含计划+实际合并卡片）时先弹出确认预览；确认后实际组迁移到新动作并移除旧动作（保留重量、次数、组类型、完成状态与备注），计划条目同步当前日期（含其他计划同日同动作旧条目，确保旧动作从当日计划消失）及同一计划未来同动作名/同动作 id/同 weekday+itemOrder 模板位置的条目，只改动作名/动作库 id，保留组数、次数、重量、备注等计划字段；保存旧动作名→新动作映射供后续导入优先匹配；其他实际训练记录不受影响
- **长按浮动拖拽排序**：长按当天动作卡片进入全屏排序模式，所有卡片轻微放大并抬升阴影，可按住上下拖动，松手落位并保存 `day_action_order` 统一顺序（计划条目与未入计划实际动作共享），重启保留；不再弹出上移/下移菜单，不影响点击展开、打勾、编辑与容量/统计
- **左滑删除**：动作卡片左滑（EndToStart）出现红色删除操作，确认后删除当天计划条目及/或该动作实际组（未来计划不受影响）；每个训练组行左滑只删除该组（确认后删除并重排组序号、刷新容量）；右滑禁用避免与返回手势冲突，误滑只弹确认不直接删除，与长按浮动拖拽排序/打勾/点击编辑互不冲突；动作与组共用 `SwipeToDeleteBox`
- **训练计时与结束流程**：从主页「今日训练项目」进入训练页时自动创建/恢复当天计时会话（Idle/Running/Paused/Finished，startTime、elapsedSeconds、date），Running 从 00:00 起计时；右上角「结束」三选项：完成并保存（停止计时、保留训练记录、写入 session 用时与 Finished 状态并返回）/ 放弃训练（按进入时快照恢复当天训练组、动作设置、标题、拖拽顺序与原 workout_session，并返回）/ 取消（继续计时）；退出页面或 App 切后台自动暂停，回来自动继续；所有状态迁移由 TrainingSessionUseCase + 纯状态机执行，ViewModel 仅用 Mutex 串行调度，Composable 只读 UiState 并发送事件
- **有氧运动记录与统计**：新增实际有氧表 `aerobic_record`（id、date、type、durationMinutes、calories 可选、distanceKm 可选、note 可选）；主页「有氧运动」磁贴/日历训练视图「记录有氧」/当天训练页标题旁「记录有氧」共用 `AerobicRecordViewModel` + `AerobicRecordDialog`，支持按日期新增、编辑、删除（删除确认），复用 `AiDatePickerDialog` 选择有氧日期，校验时长 1–1440 分钟、卡路里/距离可选且非负；统计页新增「有氧」分段，复用周/月/季/年/最近/自定义周期与 `CurveChart`，展示总时长、次数、总卡路里（仅当有记录填写时显示）、平均时长、有记录天数、连续每日时长/次数趋势切换以及按类型汇总；聚合由 `ObserveAerobicStatsUseCase` 完成，UI 只读 `StatsUiState.aerobic`
- **自定义有氧类型**：内置跑步/骑行/游泳/快走；新增 `aerobic_type` 表（DB v19，id/name/createdAt，唯一名称索引）保存用户自定义类型；有氧记录表单的类型选择列表统一为内置+自定义；「管理类型」弹窗支持新增、编辑和确认删除自定义名称，校验空/长度/重名；记录仍只保存类型名称快照，编辑或删除自定义类型不会修改历史有氧记录
- **休息日**：
  - 新增/编辑休息日全屏页面（参考上传图）：左上取消、右上保存；预置理由「休息日、有事、月经、姨妈了、生病、受伤、没心情、没动力、压力大、天气不好、加班、出差」
  - 自定义理由最多 10 条，显示「自定义」后缀，可新增和管理删除；保存在 SharedPreferences
  - 日期默认当前选中日期可修改；色板 + 更多颜色 + 输入十六进制色值（如 #51782B）
  - 保存后日历格子显示带颜色的休息标签；点该天显示休息理由、可编辑/删除休息日（带确认），不再显示无安排
- **今日饮食分析**（主页入口卡片）：
  - 基于 `diet_record` 表，按日期显示早餐、午餐、晚餐、加餐四个分区；每餐可添加食物名、份量、卡路里、蛋白质、脂肪、碳水、备注，可删除单条食物；点击条目可编辑并手动修正各宏量字段
  - 本地常见食物营养表 `assets/food_nutrition.json`（49 种常见食物，每 100g 卡路里/蛋白质/脂肪/碳水与份量克重），不联网；`LocalFoodNutritionRepository` 按食物名/别名匹配，`EstimateFoodNutritionUseCase` 按份量自动估算卡路里/蛋白质/脂肪/碳水（支持 g/kg/ml/毫升、碗/杯/个/片/份等，范围均值与半/一/两等中文数字），找不到时保留手填
  - 添加表单输入食物名/份量时由 `DietViewModel` 调 UseCase 自动填入卡路里和三大宏量，用户仍可手动改写；估算值与本地匹配食物名来自 UiState
  - `ObserveDietDayUseCase` 计算每餐小计与全天卡路里/蛋白质/脂肪/碳水（另含预留纤维/钠）汇总；`DietViewModel.uiState` 只暴露 `selectedDate/meals/totalCalories/totalProteinGrams/totalFatGrams/totalCarbsGrams/foodForm/formError/error`，Composable 只渲染与发起事件
  - 日期可前一天/后一天切换并「回到今天」；Room 本地持久化，重启保留
  - DAO/Repository 额外支持按日期区间查询、按天聚合卡路里、单餐/全天/区间总卡路里，供后续周/月饮食统计使用
  - **宏量数据层**：`diet_record` 有可空 `fatG`/`carbsG`（并预留 `fiberG`/`sodiumMg`）；本地营养表 49 条均有 `fatPer100g`/`carbsPer100g`，`FoodNutritionEstimate` 返回脂肪/碳水，用户手填走可空字段；`DietDaySummary`/`DietMealSection` 支持卡路里、蛋白质、脂肪、碳水（含纤维/钠）汇总，`DietDailyTotal` 支持每日宏量趋势；`GetDietMacroSummaryUseCase` 提供单日/区间宏量汇总，`ObserveDietNutritionTrendUseCase` 提供补齐零值的每日营养趋势；`DietRepository` 增加脂肪/碳水与宏量汇总查询
  - **体重数据层与 UI**：新表 `weight_record`（id 自增、date 为 `yyyy-MM-dd` TEXT、weightKg、可选 note、date 索引）；`WeightRecordDao`/`RoomWeightRepository` 支持增删改查、日期范围 Flow/挂起查询、最新一条、按天 AVG/条数聚合；`ObserveWeightCurveUseCase`/`ObserveLatestWeightUseCase`/`SaveWeightRecordUseCase`/`DeleteWeightRecordUseCase` 封装读取、校验与写入；已接入主页体重卡片、称重历史页与统计页体重视图
  - **通用曲线组件**：`ui/components/CurveChart.kt` 提供 `CurveDataPoint(label,value)`、`CurveSeries(name,color,points,dashed)`、`CurveMetric(label,unit,includeZero)`；单曲线 `CurveChart(points,color,metric)` 与多曲线 `CurveChart(series,metric)` 统一 Compose Canvas 网格/折线/断点/点/图例绘制；统计页饮食营养趋势、主页体重卡片与统计页体重视图均已复用单曲线入口
- **Room 数据库 v15**：保留 v14 全部表；`MIGRATION_14_15` 为 `diet_record` 追加可空 `fatG`/`carbsG`/`fiberG`/`sodiumMg` 列（旧记录新列为 NULL），并新建 `weight_record` 表与日期索引；此前 v14 新增 `stats_focus_exercise`、v13 新增 `ai_config`、v12 新增 `user_profile`、v11 为 `diet_record` 新增 `proteinGrams`；迁移链 1→2→…→14→15；架构约定、Repository 接口与文件职责见 `docs/ARCHITECTURE.md`
- **Room 数据库 v16**：保留 v15 全部表；`MIGRATION_15_16` 仅新增 `day_action_order` 表（date、actionKey、sortOrder，主键 date+actionKey）保存动作卡片统一拖拽顺序，不改旧数据；迁移链 1→2→…→15→16
- **Room 数据库 v17**：保留 v16 全部表；`MIGRATION_16_17` 新增 `training_session` 表（date 主键、state、startTime、elapsedSeconds、runningSince、snapshotJson）保存当天计时状态与放弃训练回滚快照，不修改既有训练记录；迁移链 1→2→…→16→17
- **Room 数据库 v18**：保留 v17 全部表；`MIGRATION_17_18` 仅新增 `aerobic_record` 表与 date 索引，保留全部旧数据；迁移链 1→2→…→17→18
- **Room 数据库 v19**：新增 `aerobic_type` 表（id、name、createdAt）及 name 唯一索引，保留全部旧数据
- **Room 数据库 v20**：新增 `stats_category_setting` 表（mode 主键、sortOrder、isVisible）并在迁移中写入默认统计分类顺序；不修改旧表数据；迁移链 1→2→…→18→19→20
- 技术栈：Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Room 2.7.2 + KSP、Coil 2.7.0（coil-compose + coil-gif）、AGP 8.7.3、Gradle 8.11.1
- **第三方素材署名**：人体肌肉路径来自 [@musclemap/assets](https://www.npmjs.com/package/@musclemap/assets) 1.1.0（[MuscleMap](https://github.com/Jsplice/MuscleMap)，MIT License，Copyright (c) 2026 Jsplice / MuscleMap contributors）；本仓库仅将其 male-front / male-back path 数据重新组织为带独立 `<g id>` 的 SVG（忽略原 fill/stroke，主题色由 Compose 绘制时应用），完整许可保存在 `app/src/main/assets/MuscleMap_LICENSE.txt`，未引入任何第三方 Android 肌肉图库

## 环境

- JDK 17+
- Android SDK：`compileSdk 35`，最低支持 Android 8.0（API 26）
- Gradle Wrapper（见 `gradle/wrapper/gradle-wrapper.properties`）

在 Android Studio 中打开项目，或配置好 `ANDROID_HOME` / `JAVA_HOME` 后执行：

```powershell
.\gradlew.bat assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

## 目录结构

```text
app/src/main/java/com/example/gymlog/
├── MainActivity.kt
├── data/
│   ├── ExerciseLabels.kt     # 英文分类 -> 中文展示标签
│   ├── ExerciseMediaRepository.kt # 数据集图片/GIF 地址映射
│   ├── ExerciseRepository.kt # 资产 JSON 解析与 Room 读写
│   ├── HomeImageStore.kt      # 图库选图复制到私有目录
│   ├── TrainingPlanRepository.kt # 计划导入/填充/休息日数据操作
│   ├── plan/                  # 通用 xlsx/csv 解析、表头识别、进阶解析与排期
│   └── local/                # Room 数据库、DAO、实体
├── ui/
│   ├── GymLogApp.kt          # Scaffold + 底部导航
│   ├── home/                 # 主页、今日训练卡片、今日训练详情
│   ├── plan/                 # 导入计划弹窗与预览/排期/跳过/导入 ViewModel
│   ├── calendar/             # 月历、训练记录、动作选择器、ViewModel
│   ├── exercises/            # 动作库页面 + ViewModel
│   ├── components/           # 搜索列表缩略图与 GIF 预览弹窗
│   ├── stats/                # 统计页、时间段计算、Canvas 图表
│   ├── settings/             # 设置页 + CSV 导出 ViewModel
│   ├── timer/                # 倒计时界面
│   └── theme/                # Compose 主题
├── timer/                    # RestTimerController / 前台服务 / 状态
```

## 动作库数据

预置数据来自开源项目 [hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset)
的 `data/exercises.json`（主分支 commit `7455efae41b330c265e7cd4b78dfa848e7ce5ebd`，2026-12-17 下载），
原样保存在 `app/src/main/assets/exercises.json`。应用只读取其中的
`name`、`body_part`、`equipment`、`target` 四个字段用于动作库；另从同一数据生成
`app/src/main/assets/exercise_media.json`，保存各动作静态图/GIF 的相对路径，运行时再拼成远程媒体直链。

该数据集的数据部分采用 MIT 许可；图片和视频媒体仅以远程直链形式按需加载预览，不打包进 APK。
许可与 NOTICE 原文见 `docs/datasets/`。
