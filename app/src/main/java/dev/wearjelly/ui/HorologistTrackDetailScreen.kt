package dev.wearjelly.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextDefaults
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import dev.wearjelly.data.JellyfinItem
import dev.wearjelly.data.LibraryKind
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance

/**
 * 歌曲详情（统一风格契约 §4.2-4）：
 * - 骨架 UnifiedScaffold（黑底 #0E0E12）+ TransformingLazyColumn（ScreenHPadding/ListGap）；
 * - 信息区 = CardBg + CornerCard(12dp) 卡片，标题/艺人/专辑/时长分层：
 *   歌名 titleMedium TextPrimary，艺人 labelMedium Accent，元信息行 bodyExtraSmall TextSecondary；
 * - 动作钮 42dp M3 Button → UnifiedPillRow 52dp：播放 = Accent 面（字 AccentDeep，PlayArrow 前缀），
 *   常规动作 = SurfacePill（字 TextPrimary），删除缓存/从列表移除 = DangerSurface（字 TextOnBackground）；
 * - 下载中两态：fraction!=null → 5dp 进度条（轨道 ProgressTrack，已缓 Accent）+百分比；
 *   否则 18dp CircularProgressIndicator + 已缓字节；显示在胶囊行内；
 * - 动效：unifiedStaggeredEntrance 依次入场（信息卡 0，动作钮依次）；按压 scale 0.94（UnifiedPillRow 内置）；
 * - 详情字段/操作入口功能零丢失：9 个操作入口（播放、下一首播放、加入待播队列、
 *   [SONGS]以此开始播放全部、[在线]缓存这首（进度条/转圈两态）、[已缓存]删除这首的缓存、
 *   查看信息、分享、[SONGS]从当前列表移除）；
 * - 导航类动作只经回调发出（onNavigate/onGoBack），业务动作仍走 [AppViewModel]。
 */
@Composable
internal fun HorologistTrackDetailScreen(
    viewModel: AppViewModel,
    item: JellyfinItem,
    source: LibraryQuery,
    onNavigate: (AppScreen) -> Unit,
    onGoBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val downloadingIds by viewModel.downloadingIds.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val isDownloading = item.id in downloadingIds
    val progress = downloadProgress[item.id]
    val cachedIds by viewModel.cachedTrackIds.collectAsState()
    val isDownloaded = item.id in cachedIds
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    UnifiedScaffold(scrollState = listState) { contentPadding ->
    TransformingLazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().padding(horizontal = UnifiedDim.ScreenHPadding),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UnifiedDim.ListGap)
    ) {
        // 信息卡：标题/艺人/专辑/时长（契约 §4.2-4，参考图层级）
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UnifiedDim.CornerCard))
                    .background(UnifiedColors.CardBg)
                    .padding(horizontal = UnifiedDim.SpaceM, vertical = UnifiedDim.SpaceM)
                    .minimumVerticalContentPadding(
                        TextDefaults.minimumTopListContentPadding,
                        TextDefaults.minimumBottomListContentPadding
                    )
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(0)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = UnifiedColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(UnifiedDim.SpaceXs))
                Text(
                    text = item.artistText,
                    style = MaterialTheme.typography.labelMedium,
                    color = UnifiedColors.Accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val albumText = item.album?.takeIf { it.isNotBlank() } ?: "未知专辑"
                val runtimeText = formatTime(item.durationMs)
                Text(
                    text = "$albumText · $runtimeText",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = UnifiedColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item {
            UnifiedPillRow(
                text = Copy.PLAY,
                onClick = { viewModel.playTrack(item) },
                container = UnifiedColors.Accent,
                contentColor = UnifiedColors.AccentDeep,
                leadingIcon = Icons.Default.PlayArrow,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(1),
            )
        }

        item {
            UnifiedPillRow(
                text = Copy.PLAY_NEXT,
                onClick = { viewModel.playItemsNext(listOf(item)); onGoBack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(2),
            )
        }

        item {
            UnifiedPillRow(
                text = Copy.ADD_TO_QUEUE,
                onClick = { viewModel.enqueue(item); onGoBack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(3),
            )
        }

        if (source.kind == LibraryKind.SONGS) {
            item {
                UnifiedPillRow(
                    text = Copy.PLAY_ALL_FROM_HERE,
                    onClick = { viewModel.playLoaded(source, item.id) },
                    leadingIcon = Icons.AutoMirrored.Filled.QueueMusic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(4),
                )
            }
        }

        // 离线模式无法联网下载：剔除"缓存这首歌"
        if (!viewModel.isOfflineMode) {
        item {
            if (isDownloading) {
                // 下载中：胶囊行内进度（5dp 轨道 ProgressTrack / 已缓 Accent）或转圈两态
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(0.45f)
                        .clip(RoundedCornerShape(UnifiedDim.CornerCard))
                        .background(UnifiedColors.CardBg)
                        .padding(horizontal = UnifiedDim.SpaceM, vertical = UnifiedDim.SpaceM)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(4),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val fraction = progress?.fraction
                    if (fraction != null) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                                .clip(RoundedCornerShape(3.dp)).background(UnifiedColors.ProgressTrack)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(fraction).height(5.dp)
                                    .background(UnifiedColors.Accent)
                            )
                        }
                        Spacer(Modifier.height(UnifiedDim.SpaceXs))
                        val prefix = if (progress.estimated) "约 " else ""
                        val quality = progress.qualityLabel.takeIf { it.isNotBlank() }?.let { "$it · " } ?: ""
                        Text(
                            text = "${quality}${prefix}${(fraction * 100).toInt()}% · ${formatBytes(progress.downloadedBytes)}" + (if (progress.totalBytes > 0) " / ${formatBytes(progress.totalBytes)}" else ""),
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = UnifiedColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(UnifiedDim.SpaceS))
                            val quality = progress?.qualityLabel?.takeIf { it.isNotBlank() }?.let { "$it · " } ?: ""
                            Text(
                                text = "${quality}已缓存 ${formatBytes(progress?.downloadedBytes ?: 0L)}",
                                style = MaterialTheme.typography.bodyExtraSmall,
                                color = UnifiedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                UnifiedPillRow(
                    text = Copy.CACHE_THIS,
                    onClick = { viewModel.downloadTrack(item); onGoBack() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isDownloaded) 0.45f else 1f)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(4),
                )
            }
        }
        }

        if (isDownloaded) {
            item {
                UnifiedPillRow(
                    text = Copy.DELETE_THIS_CACHE,
                    onClick = { viewModel.deleteDownloadedTrack(item.id) },
                    container = UnifiedColors.DangerSurface,
                    contentColor = UnifiedColors.TextOnBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(5),
                )
            }
        }

        item {
            UnifiedPillRow(
                text = Copy.SONG_INFO,
                onClick = { onNavigate(AppScreen.SongInfo(item)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(6),
            )
        }

        item {
            UnifiedPillRow(
                text = Copy.SHARE,
                onClick = { shareItems(context, uiState.account?.serverUrl, listOf(item)); onGoBack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(7),
            )
        }

        if (source.kind == LibraryKind.SONGS) {
            item {
                UnifiedPillRow(
                    text = Copy.REMOVE_FROM_LIST,
                    onClick = {
                        viewModel.removeFromLibraryView(source, setOf(item.id))
                        onGoBack()
                    },
                    container = UnifiedColors.DangerSurface,
                    contentColor = UnifiedColors.TextOnBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(8),
                )
            }
        }
    }
    }
}
