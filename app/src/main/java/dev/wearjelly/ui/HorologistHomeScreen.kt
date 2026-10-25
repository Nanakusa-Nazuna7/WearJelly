package dev.wearjelly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import coil.compose.AsyncImage
import dev.wearjelly.data.JellyfinItem
import dev.wearjelly.data.LibraryKind
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedPressable
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance

/**
 * 主页（统一风格改造 t13，契约 docs/unified-style-contract.md §4.2-2）：
 * - 骨架 UnifiedScaffold（黑底）；标题 "WearJelly" = UnifiedSectionHeader（titleSmall/Accent）；
 * - 六入口 + 设置行 = UnifiedPillRow（52dp、SurfacePill 面、icon 20dp + titleSmall、
 *   内容色 TextPrimary、PillCenterPadding、居中）；保留 combinedClickable 长按 → ListActions；
 * - MiniPlayerCard：底 CardBg、圆角 CornerCard(12dp)、封面 CornerThumb(8dp)、
 *   播放/队列小钮 34dp 圆、面 SurfaceDim、白图标；
 * - 动效：页面块 stagger（标题0/欢迎1/迷你卡2/入口3-8/设置9）；全部可点元素 unifiedPressable()
 *   （UnifiedPillRow 内置；MiniPlayerCard 播放/队列钮手动叠加）。
 * - 导航仍只经回调（onNavigate/onOpenLibrary/onOpenDownloads/onOpenListMenu），播放动作走 AppViewModel。
 */
@Composable
internal fun HorologistHomeScreen(
    viewModel: AppViewModel,
    account: AccountUi?,
    onNavigate: (AppScreen) -> Unit,
    onOpenLibrary: (LibraryKind) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenListMenu: (ListMenu, String) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val homeScrollState = rememberScrollState()
    val pbState by viewModel.playbackState.collectAsState()
    val last by viewModel.lastPlayback.collectAsState()
    val cachedIds by viewModel.cachedTrackIds.collectAsState()

    // Mini Player 三态：正在播放 > 上次播放（暂停态） > 隐藏（D4 决策）
    val current = pbState.current
    val lastSnapshot = last
    val miniItem = current
        ?: lastSnapshot?.let { it.queue.getOrNull(it.queueIndex) ?: it.queue.firstOrNull() }

    UnifiedScaffold(scrollState = listState) { contentPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = UnifiedDim.ScreenHPadding)
            .verticalScroll(homeScrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UnifiedDim.ListGap)
    ) {
        UnifiedSectionHeader(
            text = "WearJelly",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = UnifiedDim.SpaceL)
                .unifiedStaggeredEntrance(0),
        )

        if (account != null) {
            Text(
                text = "欢迎, ${account.userName}",
                style = MaterialTheme.typography.labelSmall,
                color = UnifiedColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .unifiedStaggeredEntrance(1),
            )
        }

        if (miniItem != null) {
            MiniPlayerCard(
                item = miniItem,
                artworkUrl = viewModel.artworkUrl(miniItem),
                isCurrent = current != null,
                isPlaying = pbState.isPlaying,
                cached = miniItem.id in cachedIds,
                positionMs = pbState.positionMs,
                durationMs = pbState.effectiveDurationMs,
                onClick = { onNavigate(AppScreen.Player) },
                onTogglePlay = {
                    if (current != null) viewModel.togglePlayPause() else viewModel.resumeLastPlayback()
                },
                onQueue = { onNavigate(AppScreen.Queue) },
                modifier = Modifier
                    .fillMaxWidth()
                    .unifiedStaggeredEntrance(2),
            )
        }

        // 主页 6 个列表入口（t2：长按打开列表级菜单，单击仍进列表；设置非列表不参与）
        HomeListButton(
            icon = Icons.Default.Person,
            label = "艺人",
            onClick = { onOpenLibrary(LibraryKind.ARTISTS) },
            onLongClick = { onOpenListMenu(ListMenu.RootArtists, "艺人") },
            staggerIndex = 3,
        )
        HomeListButton(
            icon = Icons.Default.Album,
            label = "专辑",
            onClick = { onOpenLibrary(LibraryKind.ALBUMS) },
            onLongClick = { onOpenListMenu(ListMenu.RootAlbums, "专辑") },
            staggerIndex = 4,
        )
        HomeListButton(
            icon = Icons.Default.MusicNote,
            label = "所有歌曲",
            onClick = { onOpenLibrary(LibraryKind.SONGS) },
            onLongClick = { onOpenListMenu(ListMenu.RootSongs, "所有歌曲") },
            staggerIndex = 5,
        )
        HomeListButton(
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            label = "播放列表",
            onClick = { onOpenLibrary(LibraryKind.PLAYLISTS) },
            onLongClick = { onOpenListMenu(ListMenu.RootPlaylists, "播放列表") },
            staggerIndex = 6,
        )
        HomeListButton(
            icon = Icons.Default.Download,
            label = "已缓存音乐",
            onClick = { onOpenDownloads() },
            onLongClick = { onOpenListMenu(ListMenu.RootDownloads, "已缓存音乐") },
            staggerIndex = 7,
        )
        HomeListButton(
            icon = Icons.Default.History,
            label = "播放历史",
            onClick = { onNavigate(AppScreen.History) },
            onLongClick = { onOpenListMenu(ListMenu.RootHistory, "播放历史") },
            staggerIndex = 8,
        )

        UnifiedPillRow(
            text = "设置",
            onClick = { onNavigate(AppScreen.Settings) },
            leadingIcon = Icons.Default.Settings,
            textStyle = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .fillMaxWidth()
                .unifiedStaggeredEntrance(9),
        )
    }
    }
}

/**
 * 主页列表入口按钮（统一风格）：UnifiedPillRow 52dp 大胶囊（SurfacePill 面、icon 20dp、
 * titleSmall 文案、TextPrimary 内容色、PillCenterPadding、居中），长按 → ListActions。
 */
@Composable
private fun HomeListButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    staggerIndex: Int,
) {
    UnifiedPillRow(
        text = label,
        onClick = onClick,
        onLongClick = onLongClick,
        leadingIcon = icon,
        textStyle = MaterialTheme.typography.titleSmall,
        modifier = Modifier
            .fillMaxWidth()
            .unifiedStaggeredEntrance(staggerIndex),
    )
}

/**
 * 主页 Mini Player（统一风格改造）：CardBg 底 + CornerCard(12dp) 圆角 + unifiedPressable；
 * 封面 CornerThumb(8dp)；播放/队列小钮 34dp 圆、面 SurfaceDim、白图标。
 * 导航仍只经回调（进 Player / 进队列），卡片自身不导航。
 */
@Composable
private fun MiniPlayerCard(
    item: JellyfinItem,
    artworkUrl: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    cached: Boolean,
    positionMs: Long,
    durationMs: Long,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .unifiedPressable()
            .clip(RoundedCornerShape(UnifiedDim.CornerCard))
            .background(UnifiedColors.CardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = UnifiedDim.SpaceS, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(34.dp)) {
                if (artworkUrl != null) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(UnifiedDim.CornerThumb))
                    )
                } else {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = UnifiedColors.Accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                MiniCacheBadge(cached = cached, modifier = Modifier.align(Alignment.BottomEnd))
            }
            Spacer(modifier = Modifier.width(UnifiedDim.SpaceS))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = UnifiedColors.TextOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.artistText,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = UnifiedColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // 播放/暂停小圆钮：34dp、SurfaceDim 面、白图标（契约 §4.2-2）
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .unifiedPressable()
                    .clip(CircleShape)
                    .background(UnifiedColors.SurfaceDim)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    tint = UnifiedColors.TextOnBackground,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(UnifiedDim.SpaceS))
            // 队列小圆钮：34dp、SurfaceDim 面、白图标（契约 §4.2-2）
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .unifiedPressable()
                    .clip(CircleShape)
                    .background(UnifiedColors.SurfaceDim)
                    .clickable(onClick = onQueue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = Copy.MORE + "队列",
                    tint = UnifiedColors.TextOnBackground,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (isCurrent && durationMs > 0) {
            Spacer(modifier = Modifier.height(UnifiedDim.SpaceXs))
            // 发丝级进度条（2dp）：轨道 ProgressTrack、已播 Accent；M3 LinearProgressIndicator
            // 最小描边 8dp 压不进紧凑行高，保留细线自绘。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(UnifiedColors.ProgressTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(
                            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        )
                        .height(2.dp)
                        .background(UnifiedColors.Accent)
                )
            }
        }
    }
}

/**
 * 缓存角标（REQ-CACHE-BADGE-201，token 化）：已缓存=StatusGreen 对勾圆标；
 * 缓存中=进度环（仅歌曲列表传入 progressFraction，见 D5 决策）。
 */
@Composable
private fun MiniCacheBadge(
    cached: Boolean,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null,
) {
    when {
        progressFraction != null -> CircularProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = modifier.size(11.dp),
            strokeWidth = 1.5.dp
        )
        cached -> Box(
            modifier = modifier
                .size(10.dp)
                .background(UnifiedColors.StatusGreen, CircleShape),
            contentAlignment = Alignment.Center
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
