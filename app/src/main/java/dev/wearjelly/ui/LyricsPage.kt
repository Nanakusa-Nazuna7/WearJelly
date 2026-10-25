package dev.wearjelly.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextDefaults
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import dev.wearjelly.data.LyricsFontSize
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedFadeIn
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance
import kotlinx.coroutines.delay

/**
 * 歌词页（REQ-LYRICS-PAGE-002）—— t17 统一风格改造（docs/unified-style-contract.md §4.2-7）：
 * - 视觉全部走 ui/theme/Unified.kt 令牌：黑底 UnifiedColors.Background、
 *   贴边环形进度轨道 ProgressTrack / 已播 Accent、顶部时刻胶囊 OverlayScrim + CornerCard、
 *   当前行 bodyLarge Bold Accent、非当前行 TextSecondary；零硬编码背景色。
 * - 交互零丢失：点击行预览（2 秒内再点确认 seek）、自动跟随（手动滚动 3s 抑制、预览中暂停）、
 *   长按空白进歌词设置（字号三档 / 每歌偏移）、已缓存绿点角标。
 * - 动效规范 §2：歌词行不逐行动画，仅状态块（加载/无词/错误）unifiedFadeIn()；
 *   预览时间戳保留方向感知的纵向滑动切换。
 */
@Composable
internal fun LyricsPage(viewModel: AppViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val pbState by viewModel.playbackState.collectAsState()
    val cachedIds by viewModel.cachedTrackIds.collectAsState()
    val offsets by viewModel.lyricsOffsets.collectAsState()
    val fontSize by viewModel.lyricsFontSize.collectAsState()
    val lyricsUi = uiState.lyrics
    val lyrics = lyricsUi.lyrics
    val item = pbState.current
    val offsetMs = offsets[item?.id] ?: 0L

    // 预览确认（D1-B）：首次点行仅预览，2 秒内再点确认 seek，超时取消；切歌时清除
    var preview by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    LaunchedEffect(preview) {
        if (preview != null) {
            delay(2_000)
            preview = null
        }
    }
    LaunchedEffect(item?.id) {
        preview = null
    }

    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val startMsList = lyrics?.lines?.map { it.startMs } ?: emptyList()
    val playingIdx = LyricsLogic.currentIndex(startMsList, pbState.positionMs, offsetMs)
    // 顶部时刻/环形进度：预览时显示目标时刻，否则显示播放位置
    val displayMs = preview?.second ?: pbState.positionMs
    val durationMs = pbState.effectiveDurationMs
    val ringFraction = if (durationMs > 0) (displayMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    var lastUserScrollMs by remember { mutableStateOf(0L) }
    val stateItemCount = when {
        lyricsUi.loading -> 1
        lyricsUi.notFound -> 1
        lyricsUi.error != null -> 1
        lyrics == null || lyrics.lines.isEmpty() -> 1
        else -> 0
    }
    // 自动跟随：当前行变化时滚过去；用户手动滚动后 3s 内、预览中不跟随。
    // followTarget 在组合期与列表内容同一份状态一起计算，避免跨组合竞态导致下标越界
    val followTarget = if (playingIdx in (lyrics?.lines?.indices ?: IntRange.EMPTY)) {
        1 + stateItemCount + playingIdx
    } else {
        null
    }
    LaunchedEffect(followTarget, preview) {
        if (preview != null || followTarget == null) return@LaunchedEffect
        if (System.currentTimeMillis() - lastUserScrollMs < 3_000) return@LaunchedEffect
        listState.animateScrollToItem(followTarget)
    }

    fun onLineTap(index: Int, timeMs: Long?) {
        if (timeMs == null) return
        val current = preview
        if (current != null && current.first == index) {
            viewModel.seekTo(timeMs)
            preview = null
        } else {
            preview = index to timeMs
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UnifiedColors.Background)
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { viewModel.navigate(AppScreen.LyricsSettings) })
            }
    ) {
        // 叠加层 1：贴边环形进度（细环、不可拖；轨道 ProgressTrack、已播 Accent）
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val inset = 2.dp.toPx() + stroke / 2f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = UnifiedColors.ProgressTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (ringFraction > 0f) {
                drawArc(
                    color = UnifiedColors.Accent,
                    startAngle = -90f,
                    sweepAngle = 360f * ringFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }

        // 叠加层 2：顶部中央时刻胶囊（预览时白字，常态 Accent；OverlayScrim 底 + CornerCard 圆角）
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(UnifiedDim.CornerCard))
                .background(UnifiedColors.OverlayScrim)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = formatTime(displayMs),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (preview != null) UnifiedColors.TextPrimary else UnifiedColors.Accent
            )
            if (preview != null) {
                Text(
                    "预览中 · 再点确认跳转",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = UnifiedColors.TextTertiary
                )
            }
        }

        // 叠加层 3：右缘预览时间戳（字母条同款：粗体白字 + 纵向滑动切换 + 渐隐）
        if (preview != null) {
            AnimatedContent(
                targetState = preview?.second,
                transitionSpec = {
                    val down = (targetState ?: 0L) > (initialState ?: 0L)
                    (slideInVertically { h -> if (down) h / 2 else -h / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { h -> if (down) -h / 2 else h / 2 } + fadeOut())
                },
                label = "previewTime",
                modifier = Modifier.align(Alignment.CenterEnd)
            ) { timeMs ->
                if (timeMs != null) {
                    Text(
                        text = formatTime(timeMs),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = UnifiedColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 3.dp, height = 22.dp)
                    .background(UnifiedColors.Accent, CircleShape)
            )
        }

        // ===== 全量歌词行列表（歌词行不逐行动画；状态块 unifiedFadeIn）=====
        ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
                // 用户触屏即暂停自动跟随（手指离开再计时 3s）
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        lastUserScrollMs = System.currentTimeMillis()
                        while (true) {
                            val event = awaitPointerEvent()
                            lastUserScrollMs = System.currentTimeMillis()
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                },
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UnifiedDim.ListGap)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 12.dp)
                        .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                        .transformedHeight(this, transformationSpec)
                ) {
                    Text(
                        text = "歌词",
                        style = MaterialTheme.typography.titleSmall,
                        color = UnifiedColors.Accent
                    )
                    if (item != null && item.id in cachedIds) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(StatusGreen, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { CachedTick() }
                    }
                }
            }

            if (lyricsUi.loading) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(16.dp)
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                            .unifiedFadeIn()
                    )
                }
            } else if (lyricsUi.notFound) {
                item {
                    Text(
                        "纯音乐，请欣赏",
                        color = UnifiedColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                            .unifiedFadeIn()
                    )
                }
            } else if (lyricsUi.error != null) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                            .unifiedFadeIn()
                    ) {
                        Text("歌词加载失败", color = UnifiedColors.Failure, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(UnifiedDim.SpaceS))
                        UnifiedPillRow(
                            text = "重试",
                            onClick = { viewModel.loadLyrics(force = true) },
                            height = 44.dp,
                            textStyle = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            } else if (lyrics == null || lyrics.lines.isEmpty()) {
                item {
                    Text(
                        "纯音乐，请欣赏",
                        color = UnifiedColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                            .unifiedFadeIn()
                    )
                }
            } else {
                itemsIndexed(lyrics.lines) { index, line ->
                    val isCurrent = index == playingIdx
                    val isPreview = preview?.first == index
                    val base = if (isCurrent) {
                        MaterialTheme.typography.bodyLarge
                    } else {
                        MaterialTheme.typography.labelMedium
                    }
                    val style = if (fontSize.scale == 1f) {
                        base
                    } else {
                        base.copy(fontSize = base.fontSize * fontSize.scale)
                    }
                    Text(
                        text = line.text,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        style = style.copy(
                            fontWeight = if (isCurrent || isPreview) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                isPreview -> UnifiedColors.TextPrimary
                                isCurrent -> UnifiedColors.Accent
                                else -> UnifiedColors.TextSecondary
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (line.startMs != null) {
                                    Modifier.clickable { onLineTap(index, line.startMs) }
                                } else {
                                    Modifier
                                }
                            )
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                    )
                }
            }
        }
        }
    }
}

/**
 * 歌词设置二级菜单（长按歌词页进入）：字号三档 + 每歌偏移。
 * t17 统一风格（§4.2-8）：UnifiedScaffold + UnifiedSectionHeader；字号三档为大胶囊
 * （52dp，选中 Accent 面/AccentDeep 字 + “✓ ” 前缀，未选中 SurfacePill/TextPrimary）；
 * 偏移步进与重置/返回为 44dp 统一胶囊；入场 stagger。
 */
@Composable
internal fun LyricsSettingsScreen(viewModel: AppViewModel) {
    val pbState by viewModel.playbackState.collectAsState()
    val offsets by viewModel.lyricsOffsets.collectAsState()
    val fontSize by viewModel.lyricsFontSize.collectAsState()
    val currentOffset = offsets[pbState.current?.id] ?: 0L

    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    UnifiedScaffold(scrollState = listState) { contentPadding ->
    TransformingLazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().padding(horizontal = UnifiedDim.ScreenHPadding),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UnifiedDim.ListGap)
    ) {
        item {
            UnifiedSectionHeader(
                text = "歌词设置",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(0)
            )
        }

        item {
            Text(
                "字号",
                style = MaterialTheme.typography.labelSmall,
                color = UnifiedColors.TextSecondary,
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(1)
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceS),
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(2)
            ) {
                LyricsFontSize.entries.forEach { size ->
                    val selected = fontSize == size
                    UnifiedPillRow(
                        text = if (selected) "✓ ${size.displayName}" else size.displayName,
                        onClick = { viewModel.setLyricsFontSize(size) },
                        modifier = Modifier.weight(1f),
                        height = UnifiedDim.PillHeight,
                        container = if (selected) UnifiedColors.Accent else UnifiedColors.SurfacePill,
                        contentColor = if (selected) UnifiedColors.AccentDeep else UnifiedColors.TextPrimary,
                        textStyle = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        item {
            Text(
                "歌词偏移（当前歌曲）",
                style = MaterialTheme.typography.labelSmall,
                color = UnifiedColors.TextSecondary,
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(3)
            )
        }
        item {
            val seconds = currentOffset / 1000.0
            Text(
                text = (if (currentOffset > 0) "+" else "") +
                    String.format(java.util.Locale.US, "%.1f", seconds) + "s",
                style = MaterialTheme.typography.labelMedium,
                color = UnifiedColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(4)
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceS),
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(5)
            ) {
                UnifiedPillRow(
                    text = "-0.5s",
                    onClick = { viewModel.adjustLyricsOffset(-500L) },
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    textStyle = MaterialTheme.typography.labelSmall,
                )
                UnifiedPillRow(
                    text = "+0.5s",
                    onClick = { viewModel.adjustLyricsOffset(500L) },
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    textStyle = MaterialTheme.typography.labelSmall,
                )
            }
        }

        item {
            UnifiedPillRow(
                text = "重置",
                onClick = { viewModel.resetLyricsOffset() },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(6),
                height = 44.dp,
                textStyle = MaterialTheme.typography.labelSmall,
            )
        }

        item {
            Text(
                "偏移仅对当前歌曲记忆，重启后仍生效",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = UnifiedColors.TextTertiary,
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(7)
            )
        }
        item {
            UnifiedPillRow(
                text = "返回",
                onClick = { viewModel.goBack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(8),
                height = 44.dp,
                textStyle = MaterialTheme.typography.labelSmall,
            )
        }
    }
    }
}
