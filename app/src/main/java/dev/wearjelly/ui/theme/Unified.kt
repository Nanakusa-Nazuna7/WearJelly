package dev.wearjelly.ui.theme

/*
 * 统一风格组件层（t12）。
 *
 * 唯一依据：docs/unified-style-contract.md（t11 契约 v1.0）§1 tokens / §2 动效 / §5 API 契约。
 * 屏幕代码只允许从本文件取颜色、尺寸、时长、缓动与共享组件；不得在屏幕内新增字面量。
 *
 * 约束：仅使用 androidx.wear.compose.material3 / androidx.wear.compose.foundation（禁 M2）；
 * 不触碰 playback/ 与 data/。
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.Typography
import kotlin.math.abs

// ---------------------------------------------------------------------------
// §1.1 颜色 UnifiedColors
// ---------------------------------------------------------------------------

internal object UnifiedColors {
    val Background = Color(0xFF0E0E12)          // 全局屏幕底色（黑）
    val SurfacePill = Color(0xFF242228)         // 大胶囊面
    val SurfacePillPressed = Color(0xFF322E3B)  // 胶囊按压加深态
    val SurfaceDim = Color(0xFF39363F)          // 播放页次级圆钮面 / 图标弱底
    val CardBg = Color(0xFF1E1B26)              // 信息卡 / 迷你播放器卡 / 缓存队列卡
    val OverlayScrim = Color(0xCC1E1B26)        // 半透明胶囊底（时刻条、多选栏）
    val Accent = Color(0xFFCBB4FF)              // 紫色强调（唯一强调色）
    val AccentDeep = Color(0xFF35105F)          // 紫面上的前景 / 选中行内容色
    val AccentDim = Color(0xFF8F76C9)           // 辅助紫（进度缓冲段等）
    val RowCurrent = Color(0xFF2A2440)          // 当前播放行底色
    val TextPrimary = Color(0xFFE8E4EC)         // 胶囊/按钮内文字与图标
    val TextOnBackground = Color(0xFFFFFFFF)    // 屏标题/曲名等亮主文字
    val TextSecondary = Color(0xFF8A93A5)       // 副文本（副行、艺人名）
    val TextTertiary = Color(0xFF6E7480)        // 三级提示（空态、说明）
    val TextOnSurfaceVariant = Color(0xFFC6CAD6)// 亮次文本（设置值、时间戳）
    val ProgressTrack = Color(0xFF2A2830)       // 进度轨道
    val ProgressBuffer = Color(0xFF4A4655)      // 进度缓冲段
    val DangerSurface = Color(0xFF4A1B1B)       // 破坏性动作胶囊面
    val StatusGreen = Color(0xFF7BD88F)         // 业务成功（已缓存角标）
    val Failure = Color(0xFFE05A5A)             // 业务失败 / error
}

/** §1.1 ColorScheme 映射：导航壳应用 MaterialTheme(colorScheme = UnifiedColorScheme)。 */
internal val UnifiedColorScheme = ColorScheme(
    primary = UnifiedColors.Accent,
    primaryDim = UnifiedColors.AccentDim,
    secondary = UnifiedColors.Accent,
    background = UnifiedColors.Background,
    surfaceContainer = UnifiedColors.SurfacePill,
    onPrimary = UnifiedColors.AccentDeep,
    onSecondary = UnifiedColors.AccentDeep,
    onBackground = UnifiedColors.TextOnBackground,
    onSurface = UnifiedColors.TextPrimary,
    onSurfaceVariant = UnifiedColors.TextOnSurfaceVariant,
    outline = UnifiedColors.TextTertiary,
    outlineVariant = UnifiedColors.TextSecondary,
    onError = Color.White,
    error = UnifiedColors.Failure,
)

// ---------------------------------------------------------------------------
// §1.2 字号 UnifiedTypography（数值沿用阶段1基线，token 化收口）
// ---------------------------------------------------------------------------

internal val UnifiedTypography = Typography(
    titleSmall = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 19.sp,
        letterSpacing = 0.38.sp
    ),
    labelMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        letterSpacing = 0.18.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    bodyExtraSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 14.sp,
        letterSpacing = 0.1.sp
    ),
)

// ---------------------------------------------------------------------------
// §1.3/1.4/1.5 尺寸 UnifiedDim + 胶囊形状
// ---------------------------------------------------------------------------

internal object UnifiedDim {
    // 间距档
    val SpaceXs = 4.dp
    val SpaceS = 8.dp
    val SpaceM = 12.dp
    val SpaceL = 16.dp

    // 页面/列表
    val ScreenHPadding = 16.dp      // 列表类屏 TLC 水平边距
    val PlayerPaddingH = 28.dp      // 播放页水平边距
    val PlayerPaddingV = 14.dp      // 播放页垂直边距
    val ListGap = 8.dp              // TLC 纵向 item 间距
    val IndexStripWidth = 26.dp     // 字母索引条宽（WV-002 约束）
    val ListEndPadding = 26.dp      // 列表右缘内边距（≥ IndexStripWidth）

    // 胶囊
    val PillHeight = 52.dp          // 标准大胶囊高
    val PillMiniHeight = 30.dp      // 多选栏迷你按钮
    val PillIconRowPadding = 16.dp  // 带图标胶囊行内边距
    val PillCenterPadding = 28.dp   // 居中入口胶囊内边距

    // 圆钮/圆角
    val CircleL = 52.dp             // 播放暂停钮 + 底部三功能圆钮
    val CircleS = 28.dp             // 上一首/下一首视觉直径（命中区扩 36dp）
    val ConfirmCircle = 44.dp       // 确认页 是/否 圆钮
    val CornerCard = 12.dp          // 信息卡圆角
    val CornerThumb = 8.dp          // 封面缩略图圆角
    val CornerInput = 10.dp         // 登录输入框圆角
    val ProgressBarHeight = 10.dp   // 播放页进度条高

    // 触摸目标
    val MinTouchTarget = 36.dp      // 全部可点元素命中区下限
}

/** §1.4：唯一胶囊形状。 */
internal val UnifiedPillShape = RoundedCornerShape(percent = 50)

// ---------------------------------------------------------------------------
// §2.1 动效令牌 UnifiedMotion
// ---------------------------------------------------------------------------

internal object UnifiedMotion {
    val DurationEnter = 300               // 页面进入
    val DurationExit = 180                // 页面退出 / 短淡出
    val DurationPress = 120               // 按压反馈
    val DurationFade = 150                // notice 淡入
    val DurationItemEntrance = 240        // 元素/列表入场
    val StaggerStepMs = 24                // stagger 步进
    const val StaggerMaxItems = 8         // stagger 封顶项数
    val DurationVolumeArc = 200           // 音量弧指示
    val EaseStandard = FastOutSlowInEasing
    val EaseEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

// ---------------------------------------------------------------------------
// §5 共享组件
// ---------------------------------------------------------------------------

/**
 * §5 屏幕骨架：ScreenScaffold + 黑底。timeText 已由导航壳 AppScaffold(timeText = {}) 承担，
 * 此处仅保证屏幕内容底色统一为 UnifiedColors.Background。
 */
@Composable
internal fun UnifiedScaffold(
    scrollState: TransformingLazyColumnState,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    ScreenScaffold(
        scrollState = scrollState,
        modifier = modifier.background(UnifiedColors.Background),
    ) { contentPadding ->
        content(contentPadding)
    }
}

/**
 * §5 大胶囊行：全圆胶囊 + 居中内容（图标 20dp + 12dp 间距 + 文案）+ 按压缩放。
 * 用法：首页入口/菜单动作/设置项/音质项/登录按钮（面与内容色由参数决定，见契约 §4.2 逐屏表）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UnifiedPillRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = UnifiedDim.PillHeight,
    container: Color = UnifiedColors.SurfacePill,
    contentColor: Color = UnifiedColors.TextPrimary,
    leadingIcon: ImageVector? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .unifiedPressable()
            .clip(UnifiedPillShape)
            .background(container)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick ?: {})
            .padding(horizontal = UnifiedDim.PillCenterPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceM),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            }
            Text(
                text = text,
                style = textStyle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            trailing?.invoke()
        }
    }
}

/**
 * §5 图标圆钮：圆形视觉 + 可扩命中区。
 * CircleS 场景（上一首/下一首）：size = 28dp、hitSize = 36dp（§1.5）。
 */
@Composable
internal fun UnifiedIconAction(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = UnifiedDim.CircleL,
    container: Color = UnifiedColors.SurfaceDim,
    contentColor: Color = Color.White,
    contentDescription: String? = null,
    hitSize: Dp = size,
) {
    Box(
        modifier = modifier
            .size(hitSize)
            .unifiedPressable()
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val contentAlpha = if (enabled) 1f else 0.45f
        Box(
            modifier = Modifier
                .size(size)
                .alpha(contentAlpha)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(size * 0.65f),
            )
        }
    }
}

/** §5 列表胶囊行状态：Library/Downloads/History/Queue 共用。 */
internal data class UnifiedListRowState(
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null,
    val selected: Boolean = false,
    val selectionMode: Boolean = false,
    val isCurrent: Boolean = false,
    val isPlaying: Boolean = false,          // isCurrent && isPlaying → 动态音柱替代图标
    val cached: Boolean = false,
    val offline: Boolean = false,
    val unavailableOffline: Boolean = false, // 离线不可用 → 整行 alpha 0.45 且不可点
    val downloadProgressFraction: Float? = null,
    val showBadge: Boolean = false,          // SONGS/DOWNLOADS 显示缓存角标
    val trailingAction: (() -> Unit)? = null,
)

/**
 * §5 统一列表行：52dp 全圆胶囊。视觉规则内置（契约 §4.2-3）：
 * 面 = 选中 Accent / 当前行 RowCurrent / 其余 SurfacePill；图标 tint = 选中 AccentDeep 否则 Accent；
 * 主字 labelMedium Bold TextOnBackground；副行 bodyExtraSmall TextSecondary；
 * 长按/单击/左滑语义与 WearJellyApp.LibraryItemRow 完全一致（leftSwipeGesture 同语义复制）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UnifiedListRow(
    state: UnifiedListRowState,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowBg = when {
        state.selected -> UnifiedColors.Accent
        state.isCurrent -> UnifiedColors.RowCurrent
        else -> UnifiedColors.SurfacePill
    }
    val rowAlpha = if (state.unavailableOffline) 0.45f else 1f
    val interactive = !state.unavailableOffline
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(UnifiedDim.PillHeight)
            .alpha(rowAlpha)
            .unifiedPressable()
            .clip(UnifiedPillShape)
            .background(rowBg)
            .combinedClickable(
                onClick = if (interactive) onClick else ({}),
                onLongClick = if (interactive) onLongClick else ({}),
            )
            .unifiedRowSwipeLeft(if (interactive) onSwipeLeft else ({}))
            .padding(horizontal = UnifiedDim.PillIconRowPadding),
    ) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (state.isCurrent && state.isPlaying) {
                UnifiedEqualizerBars(playing = true, color = UnifiedColors.Accent)
            } else {
                Box(modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = state.icon,
                        contentDescription = null,
                        tint = if (state.selected) UnifiedColors.AccentDeep else UnifiedColors.Accent,
                        modifier = Modifier.size(24.dp),
                    )
                    if (state.showBadge) {
                        UnifiedCacheBadge(
                            cached = state.cached,
                            progressFraction = state.downloadProgressFraction,
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (state.selectionMode) {
                Text(
                    if (state.selected) "✓" else "○",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.selected) UnifiedColors.AccentDeep else UnifiedColors.TextOnSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                UnifiedFadingEdgeText(
                    text = state.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = UnifiedColors.TextOnBackground,
                    fadeColor = rowBg,
                )
                if (state.subtitle != null) {
                    UnifiedFadingEdgeText(
                        text = state.subtitle,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = UnifiedColors.TextSecondary,
                        fadeColor = rowBg,
                    )
                }
            }
            if (!state.selectionMode && state.trailingAction != null) {
                val action = state.trailingAction
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "移除",
                    tint = UnifiedColors.TextTertiary,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(onClick = action),
                )
            }
        }
    }
}

/** §5 屏标题：titleSmall + Accent + 居中。 */
@Composable
internal fun UnifiedSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = UnifiedColors.Accent,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * §5 多选底部操作栏：退出 / 已选 N 首 / 更多。
 * fillMaxWidth(0.74f) + PillShape + OverlayScrim；出现/消失走 §2.3 AnimatedVisibility。
 */
@Composable
internal fun UnifiedMultiSelectBar(
    selectedCount: Int,
    onExit: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(tween(200)),
        exit = slideOutVertically { it } + fadeOut(tween(160)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.74f)
                .clip(UnifiedPillShape)
                .background(UnifiedColors.OverlayScrim)
                .padding(horizontal = UnifiedDim.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UnifiedMiniIcon(Icons.Default.Close, "退出多选", onExit, container = UnifiedColors.SurfaceDim)
            Text(
                text = "已选 $selectedCount 首",
                style = MaterialTheme.typography.labelSmall,
                color = UnifiedColors.TextPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            UnifiedMiniIcon(Icons.Default.MoreHoriz, "更多操作", onMore, container = UnifiedColors.SurfaceDim)
        }
    }
}

/** 多选栏迷你圆钮（30dp 视觉，行高撑足 36dp 命中）。 */
@Composable
private fun UnifiedMiniIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    container: Color,
) {
    Box(
        modifier = Modifier
            .height(UnifiedDim.MinTouchTarget)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(UnifiedDim.PillMiniHeight)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = UnifiedColors.TextPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** §5 音量页中央设备胶囊：52dp Accent 面 + 图标 18dp + 设备名，前景 AccentDeep。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UnifiedDevicePill(
    deviceName: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(UnifiedDim.PillHeight)
            .unifiedPressable()
            .clip(UnifiedPillShape)
            .background(UnifiedColors.Accent)
            .combinedClickable(onClick = onClick)
            .padding(horizontal = UnifiedDim.PillCenterPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceS),
        ) {
            Icon(icon, contentDescription = null, tint = UnifiedColors.AccentDeep, modifier = Modifier.size(18.dp))
            Text(
                text = deviceName,
                style = MaterialTheme.typography.labelSmall,
                color = UnifiedColors.AccentDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// §2.3 动效修饰符
// ---------------------------------------------------------------------------

/**
 * §2.3 按压反馈：scale 1 → [pressedScale]（默认 0.94），tween(120)，按下/释放对称。
 * 直接监听指针按下（不依赖 interactionSource），可与任意 clickable 叠加。
 */
internal fun Modifier.unifiedPressable(pressedScale: Float = 0.94f): Modifier =
    composed {
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(
            targetValue = if (pressed) pressedScale else 1f,
            animationSpec = tween(UnifiedMotion.DurationPress),
            label = "unifiedPress",
        )
        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(pressedScale) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                    }
                    pressed = false
                }
            }
    }

/** §2.3 单元素入场：fadeIn(tween(240, EaseStandard))，无位移。 */
internal fun Modifier.unifiedFadeIn(durationMs: Int = UnifiedMotion.DurationItemEntrance): Modifier =
    composed {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val alpha by animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(durationMs, easing = UnifiedMotion.EaseStandard),
            label = "unifiedFadeIn",
        )
        this.graphicsLayer { this.alpha = alpha }
    }

/** §2.3 列表入场：fade + 上滑 1/16 高度，delay = min(index, 8) × 24ms。 */
internal fun Modifier.unifiedStaggeredEntrance(index: Int): Modifier =
    composed {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val delayMs = minOf(index, UnifiedMotion.StaggerMaxItems) * UnifiedMotion.StaggerStepMs
        val progress by animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(
                durationMillis = UnifiedMotion.DurationItemEntrance,
                delayMillis = delayMs,
                easing = UnifiedMotion.EaseStandard,
            ),
            label = "unifiedStagger",
        )
        this.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * size.height / 16f
        }
    }

/** §2.3 滑动入场（无 stagger）：fade + 上滑 1/16 高度（t12 任务命名的 UnifiedSlide 能力）。 */
internal fun Modifier.unifiedSlide(durationMs: Int = UnifiedMotion.DurationItemEntrance): Modifier =
    composed {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val progress by animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(durationMs, easing = UnifiedMotion.EaseStandard),
            label = "unifiedSlide",
        )
        this.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * size.height / 16f
        }
    }

// ---------------------------------------------------------------------------
// 私有辅助（语义与 WearJellyApp.kt 现实现一致，待导航壳任务收敛后单点化）
// ---------------------------------------------------------------------------

/**
 * 行级左滑手势（MT 管理器式多选入口）——与 WearJellyApp.leftSwipeGesture 语义一致：
 * |dx| ≥ max(2×touchSlop, 20dp)、dx<0 且 |dx| ≥ 2|dy| 触发并消费后续事件；
 * 纵向意图交还列表滚动；右滑放行；更深层组件已消费则让位。
 */
private fun Modifier.unifiedRowSwipeLeft(onSwipeLeft: () -> Unit): Modifier =
    pointerInput(onSwipeLeft) {
        val swipeThreshold = maxOf(2f * viewConfiguration.touchSlop, 20.dp.toPx())
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var triggered = false
            var dragIntent = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: break
                if (!triggered && change.isConsumed) break
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                val slop = viewConfiguration.touchSlop
                if (!triggered) {
                    if (!dragIntent && (abs(dx) > slop || abs(dy) > slop)) {
                        if (abs(dy) > abs(dx)) break
                        dragIntent = true
                    }
                    if (dx < 0 && abs(dx) >= swipeThreshold && abs(dx) >= 2f * abs(dy)) {
                        triggered = true
                        change.consume()
                        onSwipeLeft()
                    }
                } else {
                    change.consume()
                }
                if (event.changes.none { it.pressed }) {
                    if (dragIntent && !triggered) {
                        event.changes.forEach { it.consume() }
                    }
                    break
                }
            }
        }
    }

/** 长文本末尾渐隐（与 WearJellyApp.FadingEdgeText 语义一致）。 */
@Composable
private fun UnifiedFadingEdgeText(
    text: String,
    style: TextStyle,
    color: Color,
    fadeColor: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
) {
    var overflowing by remember(text) { mutableStateOf(false) }
    Box(modifier) {
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            onTextLayout = { overflowing = it.hasVisualOverflow },
            modifier = Modifier.fillMaxWidth(),
        )
        if (overflowing) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(20.dp)
                    .height(style.fontSize.value.dp * 1.4f)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, fadeColor))),
            )
        }
    }
}

/** 动态音柱：播放时跳动，暂停时静止（与 WearJellyApp.EqualizerBars 语义一致，色 = Accent）。 */
@Composable
private fun UnifiedEqualizerBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val bases = listOf(0.4f, 0.75f, 0.55f, 0.9f)
    val transition = rememberInfiniteTransition(label = "unifiedEq")
    val heights = bases.mapIndexed { i, base ->
        if (playing) {
            transition.animateFloat(
                initialValue = base,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(320 + i * 110, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "bar$i",
            ).value
        } else {
            base
        }
    }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        heights.forEach { h ->
            Box(
                Modifier
                    .width(3.dp)
                    .height(12.dp * h)
                    .clip(RoundedCornerShape(1.dp))
                    .background(color),
            )
        }
    }
}

/** 缓存角标：已缓存=绿勾圆标；缓存中=进度环（与 WearJellyApp.CacheBadge 语义一致）。 */
@Composable
private fun UnifiedCacheBadge(
    cached: Boolean,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null,
) {
    when {
        progressFraction != null -> CircularProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = modifier.size(11.dp),
            strokeWidth = 1.5.dp,
        )
        cached -> Box(
            modifier = modifier
                .size(10.dp)
                .background(UnifiedColors.StatusGreen, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(8.dp),
                tint = UnifiedColors.Background,
            )
        }
    }
}
