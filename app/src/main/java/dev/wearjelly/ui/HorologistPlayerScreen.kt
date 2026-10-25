package dev.wearjelly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.google.android.horologist.media.ui.components.controls.SeekButtonIncrement
import com.google.android.horologist.media.ui.state.PlayerUiState
import com.google.android.horologist.media.ui.state.model.MediaUiModel
import com.google.android.horologist.media.ui.state.model.TrackPositionUiModel
import dev.wearjelly.playback.PlaybackState
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedIconAction
import dev.wearjelly.ui.theme.unifiedFadeIn
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

/**
 * 播放主页（统一风格 v1.0，docs/unified-style-contract.md §4.2-5 三段布局）。
 *
 * 顶区：缓冲行（22dp spinner + labelSmall Accent）/错误行（Failure）位于标题上方；
 * 标题 titleSmall TextOnBackground、艺人 labelSmall TextSecondary、已缓存 12dp StatusGreen 角标。
 * 中部控制行（68dp，间距 5dp）：上一首 28dp 视觉/36dp 命中 SurfaceDim 白图标；
 * 播放/暂停 52dp Accent 面 + AccentDeep 图标（播放结束 → Refresh 重播：seekTo(0)+toggle）；
 * 下一首 28dp 视觉/36dp 命中 Accent 面 + AccentDeep 图标。
 * 底区：SeekableProgressBar（10dp，拖动逻辑不动）+ 双侧时间戳 bodyExtraSmall TextSecondary；
 * 音量/收藏(favorite→tint Accent)/队列 三个 52dp SurfaceDim 圆钮，间距 12dp。
 * 全部按钮统一 unifiedPressable 按压反馈与禁用态 alpha 0.45（UnifiedIconAction 内置）；
 * 页面级左滑 → 歌词页（[leftSwipeGesture]，只回调不 navigate）。
 *
 * 播放内核零改动：Media3/ViewModel/Service 与 [PlaybackState.toPlayerUiState] 映射保持原样；
 * 进度条仍为自研 SeekableProgressBar（颜色令牌化归 t22）。
 */
@Composable
internal fun HorologistPlayerScreen(
    viewModel: AppViewModel,
    onShowQueue: () -> Unit,
    onShowLyrics: () -> Unit,
    onVolumeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pbState by viewModel.playbackState.collectAsState()
    val cachedIds by viewModel.cachedTrackIds.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val uiState = pbState.toPlayerUiState()
    val item = pbState.current
    val durationMs = pbState.effectiveDurationMs
    // 播放结束：按钮变重播（Media3 play() 在 STATE_ENDED 从头播放）——判定表达式逐字保留
    val ended = durationMs > 0 && !pbState.isPlaying && !pbState.buffering &&
        pbState.positionMs >= durationMs - 300

    UnifiedPlayerLayout(
        pbState = pbState,
        uiState = uiState,
        ended = ended,
        favoriteIds = favoriteIds,
        cachedIds = cachedIds,
        viewModel = viewModel,
        onShowQueue = onShowQueue,
        onShowLyrics = onShowLyrics,
        onVolumeClick = onVolumeClick,
        modifier = modifier,
    )
}

/**
 * 统一播放布局（契约 §4.2-5）：黑底 #0E0E12（UnifiedColors.Background）+ 28/14dp 边距，
 * Column SpaceBetween 三段。各控件触摸区互不重叠：中部行间距 5dp（命中盒 36+52+36dp），
 * 底部圆钮间距 12dp（52dp 盒），进度条独占横向拖动手势（左滑手势在其下层让位）。
 */
@Composable
private fun UnifiedPlayerLayout(
    pbState: PlaybackState,
    uiState: PlayerUiState,
    ended: Boolean,
    favoriteIds: Set<String>,
    cachedIds: Set<String>,
    viewModel: AppViewModel,
    onShowQueue: () -> Unit,
    onShowLyrics: () -> Unit,
    onVolumeClick: () -> Unit,
    modifier: Modifier,
) {
    val currentId = pbState.current?.id
    val isFavorite = currentId != null && currentId in favoriteIds
    val media = uiState.media as? MediaUiModel.Ready
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UnifiedColors.Background)
            .leftSwipeGesture(onSwipeLeft = onShowLyrics)
            .padding(
                horizontal = UnifiedDim.PlayerPaddingH,
                vertical = UnifiedDim.PlayerPaddingV,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().unifiedFadeIn(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // ---- 顶区：缓冲/错误状态行在标题上方（§4.2-5），标题/艺人/缓存角标 ----
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (pbState.buffering) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp), // §4.2-5 缓冲 spinner 22dp
                            colors = ProgressIndicatorDefaults.colors(
                                indicatorColor = UnifiedColors.Accent,
                            ),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(UnifiedDim.SpaceS))
                        Text(
                            text = "正在缓冲音乐...",
                            style = MaterialTheme.typography.labelSmall,
                            color = UnifiedColors.Accent,
                            maxLines = 1,
                        )
                    }
                }
                if (pbState.error != null) {
                    Text(
                        text = pbState.error,
                        style = MaterialTheme.typography.labelSmall,
                        color = UnifiedColors.Failure,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = media?.title ?: "未播放",
                    style = MaterialTheme.typography.titleSmall,
                    color = UnifiedColors.TextOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = media?.subtitle ?: "Jellyfin",
                    style = MaterialTheme.typography.labelSmall,
                    color = UnifiedColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (currentId != null && currentId in cachedIds) {
                    Box(
                        modifier = Modifier
                            .size(12.dp) // §4.2-5 已缓存角标 12dp StatusGreen
                            .background(UnifiedColors.StatusGreen, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        CachedTick()
                    }
                }
            }
            // ---- 中部控制行（68dp，间距 5dp，居中；§4.2-5）----
            Row(
                modifier = Modifier.fillMaxWidth().height(68.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UnifiedIconAction(
                    icon = Icons.Default.SkipPrevious,
                    onClick = { viewModel.previous() },
                    enabled = uiState.seekToPreviousEnabled,
                    size = UnifiedDim.CircleS,
                    hitSize = UnifiedDim.MinTouchTarget,
                    container = UnifiedColors.SurfaceDim,
                    contentColor = Color.White,
                    contentDescription = "上一首",
                )
                UnifiedIconAction(
                    icon = if (ended) {
                        Icons.Default.Refresh
                    } else if (pbState.isPlaying) {
                        Icons.Default.Pause
                    } else {
                        Icons.Default.PlayArrow
                    },
                    onClick = {
                        if (ended) viewModel.seekTo(0L)
                        viewModel.togglePlayPause()
                    },
                    enabled = uiState.playPauseEnabled,
                    size = UnifiedDim.CircleL,
                    container = UnifiedColors.Accent,
                    contentColor = UnifiedColors.AccentDeep,
                    contentDescription = if (ended) {
                        "重播"
                    } else if (pbState.isPlaying) {
                        "暂停"
                    } else {
                        "播放"
                    },
                )
                UnifiedIconAction(
                    icon = Icons.Default.SkipNext,
                    onClick = { viewModel.next() },
                    enabled = uiState.seekToNextEnabled,
                    size = UnifiedDim.CircleS,
                    hitSize = UnifiedDim.MinTouchTarget,
                    container = UnifiedColors.Accent,
                    contentColor = UnifiedColors.AccentDeep,
                    contentDescription = "下一首",
                )
            }
            // ---- 底区：进度条（时间戳由 SeekableProgressBar 内置行渲染）+ 音量/收藏/队列三圆钮 ----
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // 组件内部自带 18dp 气泡行 + 40dp 独占水平拖动手势区 + 时间戳行，
                // 不可外加高度约束（ProgressBarHeight 仅约束视觉条，颜色令牌化归 t22）。
                SeekableProgressBar(
                    positionMs = pbState.positionMs,
                    durationMs = pbState.effectiveDurationMs,
                    bufferedPositionMs = pbState.bufferedPositionMs,
                    buffering = pbState.buffering,
                    onSeek = viewModel::seekTo,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceM),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UnifiedIconAction(
                        icon = Icons.Default.MusicNote,
                        onClick = onVolumeClick,
                        contentDescription = "音量",
                    )
                    UnifiedIconAction(
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        onClick = { currentId?.let(viewModel::toggleFavorite) },
                        enabled = currentId != null,
                        contentColor = if (isFavorite) UnifiedColors.Accent else Color.White,
                        contentDescription = if (isFavorite) "取消收藏" else "加入收藏",
                    )
                    UnifiedIconAction(
                        icon = Icons.Default.QueueMusic,
                        onClick = onShowQueue,
                        contentDescription = "队列",
                    )
                }
            }
        }
    }
}

/**
 * PlaybackState → Horologist PlayerUiState 纯函数映射（docs/horologist-migration.md §4 表）。
 * 不引入 PlayerViewModel/PlayerRepository：播放内核仍是本项目的 PlaybackState/PlaybackConnection。
 */
internal fun PlaybackState.toPlayerUiState(): PlayerUiState {
    val hasMedia = current != null
    val duration = effectiveDurationMs
    return PlayerUiState(
        playEnabled = connected && hasMedia,
        pauseEnabled = connected && hasMedia,
        seekBackEnabled = connected && duration > 0,
        seekForwardEnabled = connected && duration > 0,
        seekInCurrentMediaItemEnabled = connected && duration > 0,
        seekToPreviousEnabled = connected && queue.isNotEmpty(),
        seekToNextEnabled = connected && queue.isNotEmpty(),
        shuffleEnabled = connected,
        shuffleOn = shuffleEnabled,
        playPauseEnabled = connected && hasMedia,
        playing = isPlaying,
        media = current?.let {
            MediaUiModel.Ready(
                id = it.id,
                title = it.name,
                subtitle = it.artistText,
            )
        },
        trackPositionUiModel = when {
            buffering && positionMs <= 0 -> TrackPositionUiModel.Loading(showProgress = true)
            duration > 0 -> TrackPositionUiModel.Actual(
                percent = (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                duration = duration.milliseconds,
                position = positionMs.milliseconds,
            )
            else -> TrackPositionUiModel.Hidden
        },
        seekBackButtonIncrement = SeekButtonIncrement.Unknown,
        seekForwardButtonIncrement = SeekButtonIncrement.Unknown,
        connected = connected,
    )
}

/**
 * 页面级左滑手势（WearJellyApp.kt:1558 私有实现的等价副本——该文件本任务不可改）：
 * - 横向左滑越过阈值（≥2×touchSlop 且 ≥20dp，且 |dx|≥2|dy|）触发 [onSwipeLeft]；
 * - 纵向意图（|dy|>|dx|）不消费任何事件，交还列表滚动；右滑放行给系统返回；
 * - 短于阈值的横向拖拽在抬起时消费事件，避免被误判为单击播放。
 */
// t27/F6：pointerInput 键改 Unit + rememberUpdatedState——onSwipeLeft 每次重组都是新实例
// （外壳分发处重建 lambda、500ms 进度 tick 都会触发），旧实现键在 lambda 上会反复重启手势
// 协程，拖动中途被取消导致左滑歌词失灵；改为持有最新回调引用，手势协程不再重启。
@Composable
private fun Modifier.leftSwipeGesture(onSwipeLeft: () -> Unit): Modifier {
    val latestOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    return pointerInput(Unit) {
        val swipeThreshold = maxOf(2f * viewConfiguration.touchSlop, 20.dp.toPx())
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var triggered = false
            var dragIntent = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: break
                // 更深层的组件已接管该手势（如进度条拖动、点按控件）——页面滑动让位
                if (!triggered && change.isConsumed) break
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                val slop = viewConfiguration.touchSlop
                if (!triggered) {
                    if (!dragIntent && (abs(dx) > slop || abs(dy) > slop)) {
                        if (abs(dy) > abs(dx)) break // 纵向：交还列表滚动
                        dragIntent = true
                    }
                    if (dx < 0 && abs(dx) >= swipeThreshold && abs(dx) >= 2f * abs(dy)) {
                        triggered = true
                        change.consume()
                        latestOnSwipeLeft()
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
}
