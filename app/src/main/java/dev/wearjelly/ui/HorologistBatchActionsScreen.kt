package dev.wearjelly.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextDefaults
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance

/**
 * 批量操作页（统一风格契约 §4.2-11）：
 * - 骨架 UnifiedScaffold（黑底 #0E0E12）+ TransformingLazyColumn（ScreenHPadding/ListGap）；
 * - 标题 → UnifiedSectionHeader（Accent 居中），"已选 N 首" 计数 labelSmall TextSecondary 居中；
 * - 动作钮 40dp M3 Button → UnifiedPillRow 52dp 统一胶囊：
 *   常规动作（加入待播队列/缓存所选/下一首播放/分享/全选/取消全选/反选）= SurfacePill（字 TextPrimary）；
 *   破坏性动作（删除所选缓存/从队列移除/从当前列表移除）= DangerSurface（字 TextOnBackground）；
 *   返回 = 44dp SurfacePill 胶囊（字 TextSecondary）；
 * - 条件结构与顺序逐项保留：[!ARTISTS] 加入待播队列、[!ARTISTS && !在线] 缓存所选/
 *   下一首播放/删除所选缓存、[QUEUE] 从队列移除、[LIBRARY] 从当前列表移除、
 *   分享、全选、清空选择、反选、返回；反选后为 0 自动退出多选并离开本页的分支保留；
 * - 动效：unifiedStaggeredEntrance 依次入场；按压 scale 0.94（UnifiedPillRow 内置）；
 * - 导航只经回调（onGoBack），批量动作/分享仍走 [AppViewModel] 与 [shareItems]，不动 playback/。
 */
@Composable
internal fun HorologistBatchActionsScreen(
    viewModel: AppViewModel,
    screen: AppScreen.BatchActions,
    onGoBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val downloaded by viewModel.downloadedSongs.collectAsState()
    val history by viewModel.history.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val items = when (screen.source) {
        BatchSource.LIBRARY -> uiState.libraries[screen.query]?.items.orEmpty()
        BatchSource.DOWNLOADS -> dev.wearjelly.data.PinyinSort.downloadedBatchItems(downloaded.map { it.item })
        BatchSource.HISTORY -> history.map { it.item }
        BatchSource.QUEUE -> playbackState.queue.map { it.item }
        BatchSource.ARTISTS -> uiState.libraries[screen.query]?.items.orEmpty()
    }
    val selectedItems = items.filter { it.id in uiState.selectedSongIds }
    val context = LocalContext.current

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
            Column(
                modifier = Modifier.fillMaxWidth()
                    .minimumVerticalContentPadding(
                        TextDefaults.minimumTopListContentPadding,
                        TextDefaults.minimumBottomListContentPadding
                    )
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(0),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                UnifiedSectionHeader(text = screen.title)
                Text(
                    text = Copy.selectedCount(uiState.selectedSongIds.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = UnifiedColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (screen.source != BatchSource.ARTISTS) {
            item {
                UnifiedPillRow(
                    text = Copy.ADD_TO_QUEUE,
                    onClick = {
                        viewModel.batchSelectedSongsToQueue(items)
                        onGoBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(1),
                )
            }
        }
        if (screen.source != BatchSource.ARTISTS && !viewModel.isOfflineMode) {
            item {
                UnifiedPillRow(
                    text = Copy.cacheSelected(uiState.selectedSongIds.size),
                    onClick = {
                        viewModel.batchSelectedSongsToCache(items)
                        onGoBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(2),
                )
            }
            item {
                UnifiedPillRow(
                    text = Copy.PLAY_NEXT,
                    onClick = {
                        viewModel.playItemsNext(selectedItems)
                        onGoBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(3),
                )
            }
            item {
                UnifiedPillRow(
                    text = Copy.DELETE_SELECTED_CACHES,
                    onClick = {
                        viewModel.deleteCachedTracks(uiState.selectedSongIds)
                        viewModel.exitSelectionMode()
                        onGoBack()
                    },
                    container = UnifiedColors.DangerSurface,
                    contentColor = UnifiedColors.TextOnBackground,
                    modifier = Modifier.fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(4),
                )
            }
        }
        if (screen.source == BatchSource.QUEUE) {
            item {
                UnifiedPillRow(
                    text = "从队列移除",
                    onClick = {
                        viewModel.removeSelectedFromQueue(items)
                        onGoBack()
                    },
                    container = UnifiedColors.DangerSurface,
                    contentColor = UnifiedColors.TextOnBackground,
                    modifier = Modifier.fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(5),
                )
            }
        }
        if (screen.source == BatchSource.LIBRARY) {
            item {
                UnifiedPillRow(
                    text = Copy.REMOVE_FROM_LIST,
                    onClick = {
                        viewModel.removeFromLibraryView(screen.query, uiState.selectedSongIds)
                        viewModel.exitSelectionMode()
                        onGoBack()
                    },
                    container = UnifiedColors.DangerSurface,
                    contentColor = UnifiedColors.TextOnBackground,
                    modifier = Modifier.fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(6),
                )
            }
        }
        item {
            UnifiedPillRow(
                text = Copy.SHARE,
                onClick = { shareItems(context, uiState.account?.serverUrl, selectedItems) },
                modifier = Modifier.fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(7),
            )
        }
        item {
            UnifiedPillRow(
                text = Copy.SELECT_ALL,
                onClick = { viewModel.selectAllItems(items) },
                modifier = Modifier.fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(8),
            )
        }
        item {
            UnifiedPillRow(
                text = Copy.SELECT_NONE,
                onClick = {
                    viewModel.exitSelectionMode()
                    onGoBack()
                },
                modifier = Modifier.fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(9),
            )
        }
        item {
            UnifiedPillRow(
                text = Copy.INVERT_SELECTION,
                onClick = {
                    viewModel.invertSelectionItems(items)
                    // 反选后为 0：自动退出多选并离开本页
                    if (!viewModel.uiState.value.selection.active) onGoBack()
                },
                modifier = Modifier.fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(10),
            )
        }
        item {
            UnifiedPillRow(
                text = "返回",
                onClick = { onGoBack() },
                height = 44.dp,
                contentColor = UnifiedColors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(11),
            )
        }
    }
    }
}
