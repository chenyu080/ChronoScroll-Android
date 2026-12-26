# 时间卷轴（ChronoScroll）

一款原生、离线优先的 Android 长期倒计时与正计时应用，基于 Kotlin 与 Jetpack Compose 构建。

## 视觉与设计理念

灵感源自瑞士网格排版与日式文具纸感，采用克制的 2D 扁平设计与三色体系：

- **暖白纸面（默认浅色画布）：** `#FAF9F6`
- **深墨蓝（主要文字与结构线）：** `#152033`
- **朱砂红（唯一强调色与时间节点）：** `#F24423`

全应用使用等宽数字（`fontFeatureSettings = "tnum"`）、一致的 `16.dp` 圆角与 `1.dp` 极细边框，无厚重阴影与霓虹渐变。支持浅色 / 深色 / 跟随系统，并可选开启 Material You 动态取色。

## 核心功能

### 1. 无状态、时区安全的时间引擎
- **纯动态计算：** 数据库仅保存基准日期/时间戳，不在后台累加天数；每次展示基于设备当前系统时钟实时计算。
- **时区安全存储：**
  - 仅日期事件（默认）：以 ISO `LocalDate`（`YYYY-MM-DD`）保存，跨时区旅行不会导致纪念日或目标日偏移 ±1 天。
  - 时分精度事件：以 UTC 毫秒时间戳（`Instant`）精确倒数。
- **精确日历数学：** 多单位拆分（`X年X个月X天`）使用 `java.time.Period.between(...)`，总天数/总周数使用 `ChronoUnit`，进度百分比保留 1 位小数。
- **联动语义文案：** 正计时支持「包含起始日」开关（默认关闭显示「已过去」，开启后显示「第 X 天」）。
- **离线农历（1900–2100）：** 纯 Kotlin 实现，支持闰月与农历生日/传统节日自动顺延。

### 2. 首页与四层智能排序
- **三标签滑动分页：** 「全部」「倒计时」「正计时」（`HorizontalPager`），全局背景固定不动，卡片层平滑滑动。
- **智能默认四层排序：** 置顶优先 → 活跃倒计时（最近优先） → 活跃正计时（最久优先） → 已归零未归档倒计时（置底淡化）。同时支持手动拖拽排序与按创建时间排序。
- **紧凑列表 / 宽松卡片切换**、分类筛选与自定义分类、原地点击数字切换单位（`年-月-天` → `总天数` → `总周数`）、到期自动转正计时。

### 3. 详情页与 4 大可插拔积木
采用按需渲染与软隐藏保护（关闭积木不会删除已有数据）：
1. **区间进度条：** 1 位小数百分比与标尺进度，支持随时调整起始日。
2. **阶段里程碑：** 在主计时下拆解可勾选的子目标时间线。
3. **节点笔记：** 纯文字时间胶囊，新增笔记时自动盖章当前进度标签（如 `第 100 天` / `还剩 45 天`）。
4. **周期循环与农历：** 支持单次、按月、按年、自定义天数循环及农历自动顺延。

### 4. 双层背景与三层照片层级
- 支持**全局背景**与**单条独立覆盖**（预设色板 + HSV 色轮/HEX 输入 + 系统照片选择器）。
- **交互式自由裁切框：** 导入照片后可自由缩放、拖拽选区，本地下采样持久化至应用私有目录，自动清理孤立文件。
- **WCAG 自动对比度：** 根据纯色或照片采样亮度自动切换深墨蓝 / 纯白前景文字。
- 当全局背景为照片时，默认跟随卡片呈半透明纸感（透明度可调），独立覆盖卡片为 100% 不透明并带隔离边框；设置中提供「首页显示单条独立背景」开关。

### 5. 4 种可重配桌面小组件（Jetpack Glance）
- `2x1` 极简长条、`2x2` 单事件聚焦、`4x1` 时间标尺、`4x2` 多事件看板。
- 支持长按重新配置与「设置 → 桌面小组件管理」集中管理。
- 实时预览（浅色 / 深色 / 网格模拟壁纸切换）、4 套一键预设与 4 组高级自定义（支持保存自定义样式模板跨组件复用）。
- 采用预渲染静态位图缓存策略与严格 `< 500 KB` 内存预算，保障 RemoteViews 渲染稳定流畅。

### 6. 四重自动翻日、提醒、归档与备份
- 前台 `ON_RESUME` / `ACTION_DATE_CHANGED` 即时刷新、每日 `00:00:01` `AlarmManager` 精准触发、`BOOT_COMPLETED` / `TIME_SET` / `TIMEZONE_CHANGED` / `MY_PACKAGE_REPLACED` 重建调度、`WorkManager` 周期兜底。
- 支持当日提醒、多阶段提前提醒（1 / 3 / 7 / 30 天）与正计时整百天/整周年提醒。
- 独立「历史归档」页（恢复 / 彻底删除）与基于 Android SAF 的离线 JSON 导出/导入（自动去重合并；自定义照片仅保存在本地，不包含在 v1 JSON 备份中）。

## 技术栈与环境要求

- **语言与最低版本：** Kotlin `2.0.21`、JDK `17`、Android `minSdk 26` / `targetSdk 35` / `compileSdk 35`
- **构建工具：** Gradle `8.11.1`、AGP `8.7.3`、KSP `2.0.21-1.0.28`
- **核心依赖：** Jetpack Compose（BOM `2024.12.01`、Material 3）、Navigation Compose `2.8.5`、Room `2.6.1`、DataStore Preferences `1.1.1`、Coil `2.7.0`、WorkManager `2.10.0`、Jetpack Glance `1.1.1`、`kotlinx-serialization-json 1.7.3`

## 本地构建与测试

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 构建 Debug APK
./gradlew assembleDebug

# 构建签名 Release APK（先复制并填写 keystore.properties）
cp keystore.properties.example keystore.properties
./gradlew assembleRelease
```

Windows PowerShell 下请使用 `.\gradlew.bat`。

> 提示：若未提供 `keystore.properties`，`assembleRelease` 仍可完成代码编译与 R8 打包，但不会自动签名。请勿将真实的签名私钥与密码提交到代码仓库。

## 目录结构

```text
app/
├── schemas/                     # Room 数据库迁移快照
├── proguard-rules.pro           # R8 / ProGuard 规则
└── src/
    ├── main/java/com/chronoscroll/app/
    │   ├── data/                # Room DB、Entity、DAO、Repository、DataStore、备份与存储
    │   ├── domain/              # 模型、时间计算引擎、离线农历、排序与自动流转
    │   ├── ui/                  # 主题、首页、编辑、详情、归档、设置、背景与通用组件
    │   └── widget/              # Jetpack Glance 小组件、配置页、预渲染器与广播接收器
    └── test/                    # JUnit4 单元测试
```

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
