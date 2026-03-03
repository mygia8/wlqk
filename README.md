# SweatWorkoutTV（Android TV 30 分钟流汗模式）

这是一个 **Android TV** 电视端 App（Kotlin），功能模仿《舞力全开 运动版》的“流汗模式”，但只实现 **30 分钟运动版**：按固定顺序串联 **11 段本地视频**并播放，同时提供 **全局进度条**（整段训练的时间轴）与遥控器 D-pad 操作。

## 技术选型

- **minSdk**：23（覆盖绝大多数 2019 年左右 Android TV 设备；同时避免更低 API 在存储/媒体栈上出现兼容性边角问题）
- **UI**：Jetpack **Compose for TV**（`androidx.tv:tv-material` / `tv-foundation`）
- **播放器**：Media3 **ExoPlayer**（`androidx.media3`），播放 **本地文件**，不依赖网络
- **持久化**：DataStore Preferences（保存上次选择的过渡舞类型）

## 三个界面与遥控器操作

### 界面 1：类型选取页

- 左右：切换过渡舞类型（BOXING / GYM / LATIN）
- 上下：在“类型区域”和“开始按钮”之间切换焦点
- 确认：在“开始”上按确认进入播放页
- 自动保存上次选择，下次启动默认选中
- 启动时会扫描本地目录；若缺文件会列出缺失项并 **禁用开始**

### 界面 2：播放页

- 顺序固定：`T01 → M1 → T02 → M2 → T03 → M3 → T04 → M4 → T05 → M5 → T06`（共 11 段）
- 确认键：暂停 / 继续
- 左右键：对 **全局进度条** 快退 / 快进（默认步进 30 秒）
  - 只有当 ExoPlayer 获取到全部 11 段的真实时长后才允许全局 seek（避免 TIME_UNSET 导致映射不准）
- 返回键：弹出二次确认退出（继续运动 / 退出到首页）
  - 选择退出后会进入结束页，显示实际完成时长，然后自动回到首页

### 界面 3：结束页

- 展示：计划总时长、实际完成时长与完成比例
- 停留约 4 秒自动回到界面 1

## 本地视频目录规范（你只需要把视频拷进去）

本项目 **默认使用 App 专属外部目录（无需任何存储权限）**，路径形如：

`/storage/emulated/0/Android/data/com.example.sweatworkout/files/Movies/SweatWorkout/`

你可以用电视自带文件管理器、ADB、或 U 盘拷贝工具把视频放进该目录（各电视系统入口不同，但目录结构一致）。

### 目录结构（必须严格匹配）

```
SweatWorkout/
  transitions/
    BOXING/
      T01.mp4
      T02.mp4
      ...
      T06.mp4
    GYM/
      T01.mp4 ... T06.mp4
    LATIN/
      T01.mp4 ... T06.mp4
  mains/
    LOW/
      *.mp4
    MID/
      *.mp4
    HIGH/
      *.mp4
```

### 命名规则

- **过渡舞**：必须是 `T01.mp4` ~ `T06.mp4`（每个类型各 6 段）
- **主舞**：放在对应强度目录下，文件名不限（建议可读，例如 `M_low_01.mp4`）

### 缺失文件时的行为

- 若所选类型的任意过渡舞缺失（例如 `BOXING/T03.mp4`），首页会提示缺失列表并 **禁用开始**
- 若主舞库完全为空（LOW/MID/HIGH 全部没有 mp4），同样 **禁用开始**
- 若主舞库数量不足 5 首：允许重复使用（会在日志 `Planner` 中提示原因）

## 主舞强度曲线策略说明（代码可扩展）

主舞共 5 首（M1..M5），每个位置有不同的强度倾向，策略在：

- `app/src/main/java/com/example/sweatworkout/domain/WorkoutIntensityPlanner.kt`

规则摘要：

- M1：LOW/MID（热身起步）
- M2：优先 MID（无则 LOW/HIGH 兜底）
- M3：MID/HIGH（偏强）
- M4：HIGH/MID（维持强）
- M5：优先 MID/LOW（收尾回落，必要时 HIGH 兜底）
- 尽量 **不重复**，库不足时允许重复并写日志

## 如何运行

1. 用 Android Studio 打开本工程目录（根目录包含 `settings.gradle.kts`）
2. 等待 Gradle 同步依赖（需要联网下载）
3. 连接 Android TV（开启开发者模式 + USB/网络调试），点击 Run
4. 按上面的目录规范把视频拷到电视对应路径
5. 在电视上启动 “30分钟流汗模式”，选择类型并开始

## 日志与调试

关键日志 tag：

- `VideoScanner`：扫描到的根目录、缺失与问题
- `Planner`：主舞库不足/重复等策略告警
- `WorkoutQueue`：11 段队列顺序与文件名
- `GlobalSeek`：全局 seek 的目标时间与映射到的 item+offset

## 已知限制

- 仅支持 `.mp4` 文件
- 全局 seek 需要等到 ExoPlayer 获取到全部媒体时长后才能启用（避免 TIME_UNSET 映射错误）
- 本项目默认目录在 App 专属 external files 下，属于系统管理区域；不同电视文件管理器入口不同，但路径规则一致

