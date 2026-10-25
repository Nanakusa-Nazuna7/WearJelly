# 统一风格契约 Unified Style Contract

- 版本：v1.0（t11 产出，attempt 284323cb-410d-4da6-92fc-eba1f2496343）
- 基线：D:\wearmusic Horologist 分支 @ 54bc4ae（阶段1迁移成果）
- 适用：阶段2 全部屏幕统一改造（t12 组件层、t13/t15/t16/t17 四路屏幕改造、t18 验收、t19 评审）
- 本文档是 t12–t17 的**唯一**视觉/动效/交互依据；实现不得自行引入本文未定义的颜色、尺寸、时长。

---

## 0. 视觉基准与总则（锚定四张参考图）

参考图视觉语言 → 五条硬规则，全应用无条件执行：

1. **黑底**：所有屏幕背景统一 `#0E0E12`（UnifiedColors.Background），无纯白/浅色面板。
2. **大胶囊**：所有可点击行与动作按钮 = 全圆胶囊（`RoundedCornerShape(percent = 50)`），标准高 52dp，面 `#242228`。
3. **紫色强调**：`#CBB4FF`（Accent）为唯一强调色；紫面上的前景色恒为 `#35105F`（AccentDeep）。选中态、当前播放行、进度、激活态一律用紫。
4. **音量页**：中央设备胶囊 + 左右弧形音量指示（双侧弧）。
5. **播放页**：顶部曲名/艺人，中部 上一首/播放暂停/下一首，底部 进度条 + 音量/收藏/队列三圆钮。

**禁止事项（与保留约束一致）**：
- 禁止引入 M2 API：`androidx.wear.compose.material.*`（非 material3）一律不可 import；仅允许 `androidx.wear.compose.material3` / `androidx.wear.compose.foundation.*`。
- 禁止改动 `app/src/main/java/dev/wearjelly/playback/` 与 `app/src/main/java/dev/wearjelly/data/`；Media3/ViewModel/Service 播放逻辑零改动。
- 禁止使用无显式 containerColor 的 `ButtonDefaults.buttonColors()`（避免旧蓝色 primary 泄漏到界面）。
- 禁止无动画硬切（直接 visible/invisible 切换元素），一切出现/消失走 §2 规定的 animate* 规格。
- 设备无表冠：不新增 rotary 专项交互；TransformingLazyColumn 原生触摸滚动即可。

---

## 一、Design Tokens

t12 落地为 `app/src/main/java/dev/wearjelly/ui/theme/Unified.kt`，全部 `internal` 可见性。屏幕代码只允许从该文件取值（黑底等也不得本地硬编码）。

### 1.1 颜色 — `object UnifiedColors`

| Compose 常量名 | 值 | 用途 |
|---|---|---|
| `Background` | `Color(0xFF0E0E12)` | 全局屏幕底色 |
| `SurfacePill` | `Color(0xFF242228)` | 大胶囊面（列表行/入口/菜单按钮） |
| `SurfacePillPressed` | `Color(0xFF322E3B)` | 胶囊按压加深态 |
| `SurfaceDim` | `Color(0xFF39363F)` | 播放页次级圆钮面（音量/收藏/队列/上一首）、进度缓冲可用 |
| `CardBg` | `Color(0xFF1E1B26)` | 信息卡/迷你播放器卡/缓存队列卡 |
| `OverlayScrim` | `Color(0xCC1E1B26)` | 半透明胶囊底（歌词时刻条、多选栏底） |
| `Accent` | `Color(0xFFCBB4FF)` | 紫色强调（唯一强调色） |
| `AccentDeep` | `Color(0xFF35105F)` | 紫面上的前景（图标/文字）、选中行内容色 |
| `AccentDim` | `Color(0xFF8F76C9)` | 辅助紫（进度缓冲段等次级紫元素） |
| `RowCurrent` | `Color(0xFF2A2440)` | 当前播放行底色（替代旧蓝 #123B63） |
| `TextPrimary` | `Color(0xFFE8E4EC)` | 胶囊/按钮内文字与图标 |
| `TextOnBackground` | `Color(0xFFFFFFFF)` | 屏标题/曲名等亮主文字 |
| `TextSecondary` | `Color(0xFF8A93A5)` | 副文本（行副行、艺人名） |
| `TextTertiary` | `Color(0xFF6E7480)` | 三级提示（空态、说明） |
| `TextOnSurfaceVariant` | `Color(0xFFC6CAD6)` | 亮次文本（设置值、时间戳可用） |
| `ProgressTrack` | `Color(0xFF2A2830)` | 进度条/环形进度轨道 |
| `ProgressBuffer` | `Color(0xFF4A4655)` | 进度条缓冲段 |
| `DangerSurface` | `Color(0xFF4A1B1B)` | 破坏性动作胶囊面（清空队列/删缓存/退出登录） |
| `StatusGreen` | `Color(0xFF7BD88F)` | 业务成功（已缓存角标），沿用 |
| `Failure` | `Color(0xFFE05A5A)` | 业务失败/error |

**ColorScheme 映射**（t12 导出 `val UnifiedColorScheme: ColorScheme`，导航壳 WearJellyApp.kt 应替换现 WearThemeColors，见 §6 缺口）：

| ColorScheme 角色 | 取值 |
|---|---|
| `primary` / `secondary` | `Accent` |
| `onPrimary` / `onSecondary` | `AccentDeep` |
| `primaryDim` | `AccentDim` |
| `background` | `Background`；`onBackground` = `TextOnBackground` |
| `surfaceContainer` | `SurfacePill`；`onSurface` = `TextPrimary` |
| `onSurfaceVariant` | `TextOnSurfaceVariant` |
| `outlineVariant` | `TextSecondary`；`outline` = `TextTertiary` |
| `error` | `Failure`；`onError` = 白 |

### 1.2 字号 — Typography（沿用现 WearThemeTypography 数值，t12 导出 `val UnifiedTypography: Typography`）

| MaterialTheme 角色 | 数值 | 契约用途 |
|---|---|---|
| `titleSmall` | 16sp/20 Medium | 屏标题、播放页曲名 |
| `labelLarge` | 15sp/19 Bold | 大胶囊主文案（强调行） |
| `labelMedium` | 14sp/18 Medium | 列表行主文字（调用处加 Bold） |
| `labelSmall` | 12sp/16 Medium | 副信息、小按钮文字、时间戳、队列序号 |
| `bodyLarge` | 16sp/20 Normal | 歌词当前行（调用处加 Bold） |
| `bodyMedium` | 14sp/18 Normal | 确认页正文 |
| `bodyExtraSmall` | 10sp/14 Normal | 列表副行、元数据、百分比 |

规则：屏内一律 `MaterialTheme.typography.*`，不新增字面量 sp；字号缩放仅存在于歌词页（LyricsFontSize 机制不变）。

### 1.3 间距 — `object UnifiedDim`

| 常量名 | 值 | 用途 |
|---|---|---|
| `SpaceXs` / `SpaceS` / `SpaceM` / `SpaceL` | 4 / 8 / 12 / 16 dp | 通用间距档 |
| `ScreenHPadding` | 16 dp | 列表类屏水平边距（TLC padding(horizontal)） |
| `PlayerPaddingH` / `PlayerPaddingV` | 28 / 14 dp | 播放页水平/垂直边距 |
| `ListGap` | 8 dp | TransformingLazyColumn 纵向 item 间距 |
| `PillIconRowPadding` | 16 dp | 带图标胶囊行内边距（列表行） |
| `PillCenterPadding` | 28 dp | 居中入口胶囊内边距（首页入口/设置行） |
| `IndexStripWidth` | 26 dp | 字母索引条宽（保留 WV-002 约束） |
| `ListEndPadding` | 26 dp | 列表右缘内边距（必须 ≥ IndexStripWidth） |

### 1.4 胶囊尺寸与圆角 — `UnifiedDim` / 顶层 shape

| 常量名 | 值 | 用途 |
|---|---|---|
| `PillShape` | `RoundedCornerShape(percent = 50)` | 全部胶囊（唯一胶囊形状） |
| `PillHeight` | 52 dp | 标准胶囊高（列表行/首页入口/菜单动作/设置项/字号选项/设备胶囊） |
| `PillMiniHeight` | 30 dp | 多选栏内迷你按钮 |
| `CircleL` | 52 dp | 播放页播放暂停钮 + 底部三功能圆钮直径 |
| `CircleS` | 28 dp（视觉） | 播放页上一首/下一首视觉直径（命中区按 §1.5 扩到 36dp） |
| `ConfirmCircle` | 44 dp | 确认页 是/否 圆钮（保留全屏语义，不换 Dialog） |
| `CornerCard` | 12 dp | 信息卡/迷你播放器卡/缓存队列卡圆角 |
| `CornerThumb` | 8 dp | 封面缩略图圆角 |
| `CornerInput` | 10 dp | 登录页输入框圆角 |
| `ProgressBarHeight` | 10 dp | 播放页进度条高（圆角 = 高/2） |

### 1.5 最小触摸目标

| 常量名 | 值 | 规则 |
|---|---|---|
| `MinTouchTarget` | 36 dp | 全部可点元素命中区 ≥ 36×36dp |

执行细则：`CircleS`（上一首/下一首）视觉 28dp，实现为 **36dp 外层 Box 承担点击 + 28dp 内层视觉圆**；胶囊行 52dp 天然满足；多选栏迷你按钮 30dp 视觉、行高撑足 36dp 命中。

---

## 二、动效规范

### 2.1 令牌 — `object UnifiedMotion`

| 常量名 | 值 |
|---|---|
| `DurationEnter` | 300 ms |
| `DurationExit` | 180 ms |
| `DurationPress` | 120 ms |
| `DurationFade` | 150 ms |
| `DurationItemEntrance` | 240 ms |
| `StaggerStepMs` | 24 ms |
| `StaggerMaxItems` | 8（stagger 封顶项数） |
| `DurationVolumeArc` | 200 ms |
| `EaseStandard` | `FastOutSlowInEasing` |
| `EaseEmphasized` | `CubicBezierEasing(0.2f, 0f, 0f, 1f)` |

### 2.2 页面转场（导航壳 AnimatedContent，规格由壳统一实现）

方向判定：比较 initialState / targetState 在 backStack 中的深度（深度增 = push，减 = pop）。

| 方向 | 进入（target） | 退出（initial） |
|---|---|---|
| push | `slideInHorizontally { it }` + `fadeIn(tween(300, EaseEmphasized))` | `slideOutHorizontally { -it / 3 }` + `fadeOut(tween(300, EaseEmphasized))` |
| pop | `slideInHorizontally { -it / 3 }` + `fadeIn(tween(300, EaseEmphasized))` | `slideOutHorizontally { it }` + `fadeOut(tween(300, EaseEmphasized))` |

- Player→Lyrics 恒为 push、Lyrics→Player 恒为 pop（保留现有特判，数值与本表一致）。
- **退级方案**：若壳暂未接入方向信号，非 Player↔Lyrics 对维持 `fadeIn(tween(300, FastOutSlowInEasing)) togetherWith fadeOut(tween(180))`（现状），但最终态以方向转场为准（见 §6 缺口，归导航壳任务）。
- 音量面板与多选栏不是页面转场，用 §2.3 控件动画。

### 2.3 控件动效

| 场景 | 规格（全部数值化，禁止硬切） |
|---|---|
| 按压反馈 `Modifier.unifiedPressable()` | scale 1→0.94，`tween(120)`，按下/释放对称；应用于全部胶囊、圆钮、菜单按钮、确认钮 |
| 列表/内容入场 `Modifier.unifiedStaggeredEntrance(index)` | `fadeIn(tween(240, EaseStandard))` + `slideInVertically { it / 16 }`，delay = `min(index, 8) × 24ms`；屏内首个元素 index=0 |
| 单元素入场 `Modifier.unifiedFadeIn()` | `fadeIn(tween(240, EaseStandard))`（无位移，用于非列表内容块） |
| 多选栏出现/消失 | `AnimatedVisibility`：`slideInVertically { it }` + `fadeIn(tween(200))` / `slideOutVertically { it }` + `fadeOut(tween(160))` |
| 音量弧指示 | 音量百分比变化 `animateFloatAsState(tween(200, EaseStandard))` |
| 音柱 EqualizerBars | 保留现状：`tween(320 + i×110)`、`RepeatMode.Reverse`，暂停静止 |
| 进度条 | 播放位置逐秒更新不额外动画；拖动即时跟随；缓冲段切换不动画 |
| 顶部 notice toast | 出现 `fadeIn(tween(150))`；消失由 ViewModel 清除，无退场动画要求 |
| 歌词自动跟随 | `listState.animateScrollToItem()` 原生（TLC 默认），保留 3s 手动滚动抑制窗 |

---

## 三、交互规范

### 3.1 长按多选

- **歌曲行**（Library/Downloads/History/Queue 四列表页）：普通模式长按行 → 进入多选并选中该行（anchor = 该行）。多选中：单击 = 切换选中；行左滑 = `anchor..target` 范围选；选中归零自动退出（SelectionLogic 纯逻辑不动）。
- **Home 六入口**（艺人/专辑/所有歌曲/播放列表/已缓存音乐/播放历史）长按 → `ListActions` 对应根菜单；**艺人/专辑/播放列表行**长按 → `ListActions(Entity)`。入口长按不进入多选。
- **歌词页**长按 → LyricsSettings（保留）。
- 除上述外不新增长按语义。多选底部操作栏 = UnifiedMultiSelectBar（退出 / 已选 N 首 / 更多→BatchActions）。

### 3.2 左滑退出（三层分发，内层优先消费）

1. **行级左滑**（`leftSwipeGesture`，保留现实现）：阈值 `max(2×touchSlop, 20dp)`，dx<0 且 |dx| ≥ 2|dy| 时触发——普通模式 = 进入多选并选中该行；多选模式 = 范围选到该行；触发后消费本手势全部后续事件；纵向意图交还列表滚动；右滑放行；深层组件已消费则让位。
2. **播放页页面级左滑** → 进歌词页（页面内容上的手势，优先于 SwipeToDismissBox 消费）。
3. **SwipeToDismissBox 页面左滑**：非根页 → `goBack()`；**列表页多选模式时 `userSwipeEnabled = false`**（退多选走返回键或栏内按钮，不退页）；音量面板开启时 `userSwipeEnabled = false`（面板自身带 Swipe 关闭）。

### 3.3 屏上音量

- 播放页音量钮（52dp `SurfaceDim` 面 + MusicNote 白图标）→ 打开 `VolumeOverlay` 全屏面板。
- 面板内核保留 Horologist `VolumeScreen`：Stepper 上下拖动/上下半屏点击 ±1%（`viewModel.adjustVolume(±1)`，百分比伪刻度）；`showVolumeIndicator = true` 左右双侧弧形音量指示（紫 Accent，轨道 ProgressTrack）。
- 中央内容：`音量 N%`（labelMedium）+ **设备胶囊**（52dp Accent 面、图标18dp + 设备名 labelSmall、前景 AccentDeep；点击 → 系统输出设置）。
- 关闭：返回手势 / 系统返回（保留 BackHandler + SwipeToDismissBox，**不新增关闭按钮**）。
- 硬件音量键照常走系统，不拦截。

### 3.4 返回行为（优先级从高到低，全应用统一）

| 优先级 | 条件 | 行为 |
|---|---|---|
| 1 | VolumeOverlay 打开 | 关闭音量面板 |
| 2 | 列表页处于多选模式 | 退出多选（不退页） |
| 3 | 非根页 | `goBack()`（含 Lyrics→Player） |
| 4 | 根页（未登录=Login，已登录=Home） | 交还系统返回 |

---

## 四、组件映射表与逐屏改造点

### 4.0 共享组件（t12 在 ui/theme/Unified.kt 落地，签名见 §5）

`UnifiedScaffold`（屏幕骨架）、`UnifiedPillRow`（大胶囊行）、`UnifiedIconAction`（图标圆钮）、`UnifiedListRow`（列表胶囊行，替代 LibraryItemRow 视觉）、`UnifiedSectionHeader`（屏标题）、`UnifiedMultiSelectBar`（多选栏）、`UnifiedDevicePill`（音量页设备胶囊）、修饰符 `unifiedPressable / unifiedFadeIn / unifiedStaggeredEntrance`。

### 4.1 逐屏清单（16 屏）

| # | 屏 | 文件（app/src/main/java/dev/wearjelly/ui/） | 共享组件 |
|---|---|---|---|
| 1 | 登录 | HorologistLoginScreen.kt | UnifiedScaffold, UnifiedPillRow |
| 2 | 首页 | HorologistHomeScreen.kt | UnifiedScaffold, UnifiedPillRow, UnifiedFadeIn |
| 3 | 资料库（歌曲/艺人/专辑/播放列表 4 变体） | HorologistLibraryScreen.kt | UnifiedScaffold, UnifiedListRow, UnifiedMultiSelectBar, UnifiedSectionHeader |
| 4 | 歌曲详情 | HorologistTrackDetailScreen.kt | UnifiedScaffold, UnifiedPillRow |
| 5 | 播放页 | HorologistPlayerScreen.kt | UnifiedIconAction, unifiedPressable |
| 6 | 队列 | HorologistQueueScreen.kt | UnifiedListRow, UnifiedMultiSelectBar |
| 7 | 歌词 | LyricsPage.kt | unifiedFadeIn |
| 8 | 歌词设置 | LyricsPage.kt（LyricsSettingsScreen） | UnifiedScaffold, UnifiedPillRow |
| 9 | 已缓存音乐 | HorologistDownloadsScreen.kt | UnifiedScaffold, UnifiedListRow, UnifiedMultiSelectBar |
| 10 | 播放历史 | HorologistHistoryScreen.kt | UnifiedScaffold, UnifiedListRow, UnifiedMultiSelectBar |
| 11 | 批量操作 | HorologistBatchActionsScreen.kt | UnifiedScaffold, UnifiedPillRow |
| 12 | 列表菜单 | HorologistListActionsScreen.kt | UnifiedScaffold, UnifiedPillRow |
| 13 | 歌曲信息 | HorologistSongInfoScreen.kt | UnifiedScaffold |
| 14 | 设置 | HorologistSettingsScreen.kt | UnifiedScaffold, UnifiedPillRow |
| 15 | 确认 | HorologistConfirmScreen.kt | UnifiedIconAction |
| 16 | 音量面板 | AudioVolumeControls.kt（VolumeOverlay/VolumePanel） | UnifiedDevicePill |

### 4.2 逐屏改造点（可直接执行，无需二次决策）

**1. 登录 HorologistLoginScreen.kt（t13）**
- 输入框统一：圆角 `CornerInput`(10dp)、底 `CardBg`、边框 1dp `SurfaceDim`，聚焦边框 1.5dp `Accent`（LoginTextField 改造，替换现 4dp 圆角）。
- 登录按钮 → `UnifiedPillRow`：52dp、Accent 面、文案"登录" labelLarge、前景 AccentDeep。
- 提交中：按钮内容换 `CircularProgressIndicator(22dp, strokeWidth 2dp)` 且 alpha 0.45 禁用；错误文案 `Failure` 色 labelSmall 居中。
- 入场：表单块 `unifiedFadeIn()`，三输入框+按钮按 `unifiedStaggeredEntrance(index)` 依次进入。

**2. 首页 HorologistHomeScreen.kt（t13）**
- 标题 "WearJelly" → `UnifiedSectionHeader`（titleSmall、Accent）。
- 六入口 + 设置行：`HomeListButton` 改用 `UnifiedPillRow`（52dp、`SurfacePill` 面、icon 20dp + label titleSmall、内容色 `TextPrimary`、`PillCenterPadding` 内边距、居中）；保留 `combinedClickable` 长按 → ListActions。
- MiniPlayerCard：底色 `0xFF14202F` → `CardBg`，圆角 `CornerCard`(12dp)；内封面 `CornerThumb`；播放/队列小钮 34dp 圆、面 `SurfaceDim`、白图标。
- 全部可点元素加 `unifiedPressable()`；页面块入场 stagger（标题0/欢迎1/迷你卡2/入口3-8/设置9）。

**3. 资料库 HorologistLibraryScreen.kt（t16，含 4 列表变体）**
- 标题 → `UnifiedSectionHeader`（titleSmall、Accent）。
- `LibraryItemRow` 视觉切换为 `UnifiedListRow` 规格：52dp 胶囊（现 56→52）、`SurfacePill` 面、icon 24dp（普通 tint Accent / 选中 tint AccentDeep）、行主字 labelMedium Bold `TextOnBackground`、副行 bodyExtraSmall `TextSecondary`；选中行面 = Accent；当前行面 = `RowCurrent` + EqualizerBars（Accent）；离线不可用 alpha 0.45；角标（StatusGreen 勾 / 11dp 进度环）与删除尾钮保留。
- AlphabetListScaffold 字母环保留：`IndexStripWidth`/`ListEndPadding` = 26dp（WV-002 不动）；环上字母色：中心 `TextOnBackground`、其余 `TextSecondary`。
- 加载/错误/重试：错误文案 `Failure` labelSmall；"重试" = `UnifiedPillRow` 52dp Accent。
- `MultiSelectBar` → `UnifiedMultiSelectBar`（§5 样式）；底部 56dp 避让 spacer 保留。
- 列表行 `unifiedStaggeredEntrance(index)`；按压 `unifiedPressable()`。

**4. 歌曲详情 HorologistTrackDetailScreen.kt（t17）**
- 信息区包 CardBg + `CornerCard` 卡：每行 标签 bodyExtraSmall `TextSecondary` / 值 labelMedium `TextOnBackground`。
- 动作按钮 42dp M3 Button → `UnifiedPillRow` 52dp：播放 = Accent 面（字 AccentDeep）；添加队列/缓存全部 = `SurfacePill` 面（字 `TextPrimary`）；删除缓存 = `DangerSurface` 面（字 `TextOnBackground`）。
- 下载进度条：高 5dp，轨道 `ProgressTrack`、已缓 `Accent`。
- 入场 stagger（信息卡0、动作钮依次）。

**5. 播放页 HorologistPlayerScreen.kt（t15，以现 ReferencePlayerLayout 为基准）**
- **删除顶部 "WearJelly" 文本行**（参考图顶部仅曲名/艺人）。
- 顶区：曲名 titleSmall `TextOnBackground`（maxLines=1 Ellipsis）+ 艺人 labelSmall `TextSecondary`；缓冲行（22dp 环 + "正在缓冲音乐..." labelSmall Accent）与错误行（`Failure` labelSmall）置于曲名上方，保留现有判定；已缓存角标 12dp StatusGreen 置艺人下。
- 中部控制行（高 68dp、间距 5dp、水平居中）：上一首 = 36dp 命中 Box 内 28dp 视觉圆、面 `SurfaceDim`、白图标；播放/暂停 = `CircleL`(52dp) Accent 面、图标 34dp `AccentDeep`、播放结束态换 Refresh 图标（点击 seekTo(0)+toggle，判定保留）；下一首 = 同上一首结构但面 `Accent`、图标 `AccentDeep`。
- 底部：`SeekableProgressBar` 高 `ProgressBarHeight`(10dp)、轨道 `ProgressTrack`、缓冲 `ProgressBuffer`、已播 `Accent`、拖动逻辑不动；时间戳 bodyExtraSmall `TextSecondary`。其下三圆钮 `CircleL`、面 `SurfaceDim`、白图标、间距 12dp：音量(MusicNote→开面板)/收藏(Favorite，已收藏 tint Accent)/队列(QueueMusic)。
- 交互保留：页面左滑 → 歌词；全部钮 `unifiedPressable()`；禁用态 alpha 0.45。
- `M3PlayerScreen` 死代码（`return` 之后）在同任务内清理删除。

**6. 队列 HorologistQueueScreen.kt（归属见 §6 缺口）**
- 标题 "播放队列" → `UnifiedSectionHeader`；清空队列钮 → 40dp→`PillMiniHeight` 迷你胶囊、`DangerSurface` 面、宽 fillMaxWidth(0.8f) 保留。
- 行 = `UnifiedListRow`（序号 labelSmall：当前行 Accent、其余 `TextTertiary`，宽 24dp + 行主体）；当前行面 `RowCurrent`；删除尾钮保留。
- `MultiSelectBar` → `UnifiedMultiSelectBar`；多选避让 56dp spacer 保留；空态 "队列为空" `TextTertiary`。

**7. 歌词 LyricsPage.kt（t17）**
- 环形进度：3dp 描边、inset 2dp、轨道 `ProgressTrack`、已播 `Accent`（Canvas 颜色替换 `0xFF1B2A40`）。
- 顶部时刻胶囊：圆角 `CornerCard`、底 `OverlayScrim`、时刻 labelSmall Bold（预览态白/常态 Accent）。
- 当前行 bodyLarge Bold `Accent`；非当前行 bodyMedium `TextSecondary`；预览 2s 确认机制与长按 → LyricsSettings 保留。
- 歌词行入场不逐行动画（滚动性能优先），仅状态块（加载/无词/错误）`unifiedFadeIn()`。

**8. 歌词设置 LyricsSettingsScreen（t17）**
- 字号选项（0.8×–1.2×）：34dp → `UnifiedPillRow` 52dp；选中 = Accent 面（字 `AccentDeep`、文案加 "✓ "）；未选中 = `SurfacePill` 面（字 `TextPrimary`）。
- 底部 重置/返回：36dp → 44dp `UnifiedPillRow`（`SurfacePill` 面、`TextPrimary` 字）。
- 标题 → `UnifiedSectionHeader`。

**9. 已缓存音乐 HorologistDownloadsScreen.kt（t16）**
- 标题 → `UnifiedSectionHeader`；"缓存队列 (N) ▲/▼" 折叠头 labelSmall `TextSecondary`、箭头随折叠态翻转。
- 缓存队列卡：圆角 10dp→`CornerCard`(12dp)、底 `0xFF14202F`→`CardBg`；状态符：RUNNING=12dp 环、DONE="✓" StatusGreen、FAILED="✗" `Failure`、WAITING="…" `TextSecondary`；进度条高 4dp（轨道 `ProgressTrack`、已下 `Accent`）；元数据行 bodyExtraSmall `TextSecondary`。
- 列表行/多选/空态/避让同资料库屏（`UnifiedListRow` + `UnifiedMultiSelectBar` + stagger）。

**10. 播放历史 HorologistHistoryScreen.kt（t16）**
- 标题 → `UnifiedSectionHeader`；行/多选/空态/避让同资料库屏；AlphabetListScaffold(showIndex=false) 结构保留。

**11. 批量操作 HorologistBatchActionsScreen.kt（t17）**
- 动作钮 40dp → `UnifiedPillRow` 52dp：全部播放 = Accent 面；随机播放/加入队列/缓存全部 = `SurfacePill` 面（随机行保留 Shuffle 16dp 图标前缀）；删除所选缓存 = `DangerSurface` 面。
- "已选 N 首" 计数 labelSmall `TextSecondary` 居中；取消钮 36dp → 44dp `SurfacePill` 胶囊。
- 入场 stagger。

**12. 列表菜单 HorologistListActionsScreen.kt（t17）**
- 菜单项 → `UnifiedPillRow` 52dp：播放全部 = Accent 面（字 `AccentDeep`）；随机播放 = `SurfacePill` 面 + Shuffle 图标；加入队列/缓存全部 = `SurfacePill` 面；删除缓存 = `DangerSurface` 面；取消 = `SurfacePill` 面（字 `TextSecondary`）。
- 标题 → `UnifiedSectionHeader`；动作仍统一走 `viewModel.onListMenuAction`，取消 = onGoBack；入场 stagger。

**13. 歌曲信息 HorologistSongInfoScreen.kt（t13，范围确认见 §6）**
- 标题 → `UnifiedSectionHeader`；信息区包 `CardBg` + `CornerCard` 卡；行 = 标签 bodyExtraSmall `TextSecondary` / 值 labelMedium `TextOnBackground`；入场 `unifiedFadeIn()`。

**14. 设置 HorologistSettingsScreen.kt（t13）**
- 账号区：标签 labelSmall `TextTertiary`、用户名 bodyMedium `TextOnBackground`、服务器 labelSmall `TextSecondary`（Ellipsis）。
- 音质项 40dp → `UnifiedPillRow` 52dp：选中 = Accent 面 + "✓ " 前缀（字 `AccentDeep`）；未选中 = `SurfacePill` 面。
- 提示行 bodyExtraSmall `TextTertiary`；切换服务器 = `SurfacePill` 胶囊；退出登录 = `DangerSurface` 胶囊（`0xFF6B1B1B` 废弃）。
- 入场 stagger。

**15. 确认 HorologistConfirmScreen.kt（t13）**
- 保持全屏 Column 语义（不换 ConfirmationDialog）；文案 bodyMedium 居中。
- 否 = `ConfirmCircle`(44dp) 圆钮、面 `SurfacePill`、字 `TextPrimary`；是 = 44dp、面 Accent、字 `AccentDeep`；两钮 `unifiedPressable()`；整块 `unifiedFadeIn()`。

**16. 音量面板 AudioVolumeControls.kt（t15）**
- VolumeScreen 内核保留（Stepper ±1%、双侧弧 showVolumeIndicator=true）；弧色：指示 `Accent`、轨道 `ProgressTrack`。
- 中央内容："音量 N%" labelMedium `TextOnBackground` + `UnifiedDevicePill`（52dp Accent 胶囊：设备图标 18dp + 设备名 labelSmall、前景 `AccentDeep`、点击 → 系统输出设置）。
- 关闭：保留 BackHandler + SwipeToDismissBox（不新增关闭按钮）；`VolumeStepControls`（36dp ±钮对）从播放域界面移除（播放页不内嵌音量±，参考图无此元素；组件本体可留作非屏用途或删除，由 t15 决定，不再被任何屏引用）。

---

## 五、t12 组件 API 契约（ui/theme/Unified.kt 必须落地）

```kotlin
internal object UnifiedColors { /* §1.1 全部常量 */ }
internal object UnifiedDim { /* §1.3/1.4/1.5 全部常量 */ }
internal object UnifiedMotion { /* §2.1 全部常量 */ }
internal val UnifiedPillShape = RoundedCornerShape(percent = 50)
internal val UnifiedColorScheme: ColorScheme   // §1.1 映射表
internal val UnifiedTypography: Typography     // §1.2 数值

@Composable internal fun UnifiedScaffold(
    scrollState: TransformingLazyColumnState,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) // = ScreenScaffold(scrollState) + Background 底 + timeText = {}

@Composable internal fun UnifiedPillRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = UnifiedDim.PillHeight,
    container: Color = UnifiedColors.SurfacePill,
    contentColor: Color = UnifiedColors.TextPrimary,
    leadingIcon: ImageVector? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) // 全圆胶囊 + labelLarge/titleSmall 文案 + unifiedPressable + leftSwipe 可由调用方叠加

@Composable internal fun UnifiedIconAction(
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = UnifiedDim.CircleL,
    container: Color = UnifiedColors.SurfaceDim,
    contentColor: Color = Color.White,
    contentDescription: String? = null,
    hitSize: Dp = size, // CircleS 场景传 36dp，内层视觉圆 size=28dp
    modifier: Modifier = Modifier,
)

@Composable internal fun UnifiedListRow(
    state: UnifiedListRowState,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier,
)
internal data class UnifiedListRowState(
    val icon: ImageVector,
    val title: String,
    val subtitle: String?,
    val selected: Boolean = false,
    val selectionMode: Boolean = false,
    val isCurrent: Boolean = false,
    val isPlaying: Boolean = false,
    val cached: Boolean = false,
    val offline: Boolean = false,
    val unavailableOffline: Boolean = false,
    val downloadProgressFraction: Float? = null,
    val showBadge: Boolean = false,
    val trailingAction: (() -> Unit)? = null,
) // §4.2-3 全部视觉规则内置；leftSwipeGesture 语义原样内置

@Composable internal fun UnifiedSectionHeader(text: String, modifier: Modifier = Modifier)
@Composable internal fun UnifiedMultiSelectBar(
    selectedCount: Int, onExit: () -> Unit, onMore: () -> Unit, modifier: Modifier = Modifier,
) // fillMaxWidth(0.74f)、OverlayScrim 底、PillShape、AnimatedVisibility §2.3、迷你钮 PillMiniHeight
@Composable internal fun UnifiedDevicePill(
    deviceName: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier,
)

internal fun Modifier.unifiedPressable(pressedScale: Float = 0.94f): Modifier
internal fun Modifier.unifiedFadeIn(durationMs: Int = UnifiedMotion.DurationItemEntrance): Modifier
internal fun Modifier.unifiedStaggeredEntrance(index: Int): Modifier
```

---

## 六、保留约束与范围缺口（captain 需知）

**保留约束（契约已遵守）**：不改 `playback/`、`data/`；不引入 wear.compose.material(M2)；SelectionLogic / ListMenu / 锚点恢复（resolveSongListAnchor / rememberSongListAnchor）/ WV-002（26/26）等纯逻辑与约束不动；AlphabetListScaffold 字母环保留；音量面板关闭方式不新增按钮。

**范围缺口（无人 inScope，需 captain 补派，否则 t18 九屏验收不齐）**：
1. **WearJellyApp.kt（导航壳）**：WearThemeColors → UnifiedColorScheme、WearThemeTypography → UnifiedTypography；AnimatedContent 方向转场（§2.2）；notice 胶囊改 OverlayScrim/CornerCard；LibraryItemRow 视觉收敛到 UnifiedListRow 规格（多屏共用）；多选模式下列表页 `SwipeToDismissBox.userSwipeEnabled = !(selectionMode)`（§3.2-3）。建议并入 t12 或单独壳任务。
2. **HorologistQueueScreen.kt**：t13/t15/t16/t17 的 inScope 均未包含（t16 描述"歌单列表屏"疑似指它）。建议归 t16。
3. **HorologistLoginScreen.kt / HorologistSongInfoScreen.kt**：t13 objective 提到五屏但 inScope 只列三屏，请 captain 确认归 t13。
4. **SeekableProgressBar.kt**：仅颜色令牌化（§4.2-5 数值），逻辑不动；被播放/详情/首页共用，建议归 t15（播放域）或 t12。
