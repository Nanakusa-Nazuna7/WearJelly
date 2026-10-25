package dev.wearjelly.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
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
import dev.wearjelly.ui.theme.UnifiedListRow
import dev.wearjelly.ui.theme.UnifiedListRowState
import dev.wearjelly.ui.theme.UnifiedMultiSelectBar
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedFadeIn
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance
import java.lang.Math.cos
import java.lang.Math.sin
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * t8 媒体库（docs/horologist-migration.md §6 映射 #3，M3+自研）：
 * - 结构保持 TransformingLazyColumn + AlphabetListScaffold（WearOS 6 字母环）；
 * - 状态、加载/错误/分页/多选/离线/缓存进度全部语义与原 LibraryScreen 一致（功能零丢失）；
 *   t30 修复：可多选行（歌曲/艺人/专辑）长按 = 进入/切换多选，播放列表行保留原菜单；
 * - 导航类动作只经回调发出（onNavigate/onOpenItem/onOpenTrack/onOpenListMenu），由外壳接线；
 *   播放/多选/分页/重试等非导航动作仍走 [AppViewModel]。
 *
 * t16 统一风格改造（docs/unified-style-contract.md §4.2-3）：
 * - ScreenScaffold → UnifiedScaffold（黑底 UnifiedColors.Background）；
 * - 标题 → UnifiedSectionHeader（titleSmall + Accent）；
 * - LibraryItemRow → UnifiedListRow（52dp 大胶囊 / SurfacePill 面 / 图标 tint Accent、
 *   选中 AccentDeep / 当前行 RowCurrent + 播放中 EqualizerBars / 离线不可用 alpha 0.45）；
 * - MultiSelectBar 私有副本 → UnifiedMultiSelectBar（OverlayScrim 底 + §2.3 动效）；
 * - 错误文案 Failure 色 labelSmall；重试 = UnifiedPillRow（52dp Accent 面）；
 * - 字母环字母色 TextOnBackground/TextSecondary（去 0xFF9DB8E8 本地色值）；
 * - 行入场 unifiedStaggeredEntrance(index)；间距/边距引用 UnifiedDim。
 */
@Composable
internal fun HorologistLibraryScreen(
    viewModel: AppViewModel,
    screen: AppScreen.Library,
    onNavigate: (AppScreen) -> Unit,
    onOpenItem: (LibraryQuery, JellyfinItem) -> Unit,
    onOpenTrack: (JellyfinItem, LibraryQuery) -> Unit,
    onOpenListMenu: (ListMenu, String) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val uiState by viewModel.uiState.collectAsState()
    val lib = uiState.libraries[screen.query] ?: LibraryUi()
    val selectedIds = uiState.selectedSongIds
    val selectionMode = uiState.selectionMode
    val pbState by viewModel.playbackState.collectAsState()
    val cachedIds by viewModel.cachedTrackIds.collectAsState()
    val offlineCachedEntities by viewModel.offlineCachedEntityIds.collectAsState()
    val downloadingIds by viewModel.downloadingIds.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val isSongsScreen = screen.query.kind == LibraryKind.SONGS
    val isSelectable = isSongsScreen || screen.query.kind == LibraryKind.ARTISTS || screen.query.kind == LibraryKind.ALBUMS
    // 契约 §4.2-3：行图标 / 缓存角标 / 副行显隐由列表类别决定（原 LibraryItemRow 内置逻辑上移）
    val rowIcon = when (screen.query.kind) {
        LibraryKind.ARTISTS -> Icons.Default.Person
        LibraryKind.ALBUMS -> Icons.Default.Album
        LibraryKind.SONGS, LibraryKind.DOWNLOADS -> Icons.Default.MusicNote
        LibraryKind.PLAYLISTS -> Icons.AutoMirrored.Filled.QueueMusic
    }
    val showRowBadge = screen.query.kind == LibraryKind.SONGS || screen.query.kind == LibraryKind.DOWNLOADS
    val showRowSubtitle = screen.query.kind != LibraryKind.ARTISTS
    // t2：详情页顶部"更多"已移除（能力迁移到上一级长按菜单），头项仅剩标题
    val headerItems = 1
    rememberSongListAnchor(listState, lib.items, headerItems)

    UnifiedScaffold(scrollState = listState) { contentPadding ->
    AlphabetListScaffold(
        items = lib.items,
        listState = listState,
        headerItems = headerItems,
        overlay = {
            UnifiedMultiSelectBar(
                selectedCount = selectedIds.size,
                onExit = { viewModel.exitSelectionMode() },
                onMore = {
                    onNavigate(
                        AppScreen.BatchActions(screen.query, screen.title, if (screen.query.kind == LibraryKind.ARTISTS) BatchSource.ARTISTS else BatchSource.LIBRARY)
                    )
                },
                visible = selectionMode && isSelectable,
                modifier = Modifier.padding(bottom = UnifiedDim.SpaceS),
            )
        }
    ) { scaleModifier ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
                modifier = scaleModifier.fillMaxSize().padding(start = UnifiedDim.ScreenHPadding, end = UnifiedDim.ListEndPadding),
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UnifiedDim.ListGap)
        ) {
            item {
                UnifiedSectionHeader(
                    text = screen.title,
                    modifier = Modifier
                        .unifiedStaggeredEntrance(0)
                        .padding(top = UnifiedDim.SpaceM)
                        .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                        .transformedHeight(this, transformationSpec)
                )
            }

            if (lib.loading && lib.items.isEmpty()) {
                item {
                    CircularProgressIndicator(
                        // t16：Wear M3 CircularProgressIndicator 无颜色参数，默认 primary 已是 Accent
                        modifier = Modifier
                            .padding(UnifiedDim.SpaceL)
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                    )
                }
            } else if (lib.error != null && lib.items.isEmpty()) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .unifiedFadeIn()
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec)
                    ) {
                        Text(text = lib.error, color = UnifiedColors.Failure, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(UnifiedDim.SpaceS))
                        UnifiedPillRow(
                            text = "重试",
                            onClick = { viewModel.retryLibrary(screen.query) },
                            container = UnifiedColors.Accent,
                            contentColor = UnifiedColors.AccentDeep,
                        )
                    }
                }
            } else {
                itemsIndexed(lib.items) { index, item ->
                    val rowCached = item.id in cachedIds || item.id in offlineCachedEntities
                    UnifiedListRow(
                        state = UnifiedListRowState(
                            icon = rowIcon,
                            title = item.name,
                            subtitle = if (showRowSubtitle) item.artistText else null,
                            selected = item.id in selectedIds,
                            selectionMode = selectionMode && isSelectable,
                            isCurrent = pbState.current?.id == item.id,
                            isPlaying = pbState.isPlaying,
                            cached = rowCached,
                            offline = viewModel.isOfflineMode,
                            unavailableOffline = viewModel.isOfflineMode && !rowCached,
                            downloadProgressFraction =
                                if (item.id in downloadingIds) downloadProgress[item.id]?.fraction else null,
                            showBadge = showRowBadge,
                        ),
                        onClick = {
                            when {
                                selectionMode && isSelectable -> viewModel.toggleSongSelection(item.id)
                                screen.query.kind == LibraryKind.SONGS ||
                                    screen.query.kind == LibraryKind.DOWNLOADS -> onOpenTrack(item, screen.query)
                                else -> onOpenItem(screen.query, item)
                            }
                        },
                        onLongClick = {
                            if (isSelectable) {
                                // t30：可多选行（歌曲/艺人/专辑）长按 = 进入/切换多选，与左滑入口
                                // 一致且稳定可复现；原长按菜单/单曲详情入口由多选入口取代。
                                if (selectionMode) viewModel.toggleSongSelection(item.id)
                                else viewModel.beginSelectionFromSwipe(item.id)
                            } else {
                                // 不可多选行（播放列表）保留原长按列表级菜单（作用域=行条目）；
                                // 全 kind 分支原样保留，防 isSelectable 口径日后变化时菜单回归丢失
                                when (screen.query.kind) {
                                    LibraryKind.SONGS, LibraryKind.DOWNLOADS ->
                                        onOpenTrack(item, screen.query)
                                    LibraryKind.ARTISTS -> onOpenListMenu(
                                        ListMenu.Entity(
                                            screen.query.copy(kind = LibraryKind.SONGS, artistId = item.id)
                                        ),
                                        item.name,
                                    )
                                    LibraryKind.ALBUMS -> onOpenListMenu(
                                        ListMenu.Entity(
                                            screen.query.copy(kind = LibraryKind.SONGS, parentId = item.id)
                                        ),
                                        item.name,
                                    )
                                    LibraryKind.PLAYLISTS -> onOpenListMenu(
                                        ListMenu.Entity(
                                            screen.query.copy(kind = LibraryKind.SONGS, playlistId = item.id)
                                        ),
                                        item.name,
                                    )
                                }
                            }
                        },
                        onSwipeLeft = {
                            if (selectionMode && isSelectable) {
                                // MT-002：范围选择
                                viewModel.selectRangeFromSwipe(item.id, lib.items.map { it.id })
                            } else if (isSelectable) {
                                viewModel.beginSelectionFromSwipe(item.id)
                            }
                        },
                        modifier = Modifier
                            .unifiedStaggeredEntrance(index + 1)
                            .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                            .transformedHeight(this, transformationSpec),
                    )

                    if (index == lib.items.lastIndex && !lib.endReached && !lib.loading) {
                        viewModel.loadMore(screen.query)
                    }
                }

                if (selectionMode && isSelectable) {
                    // 底部固定操作栏的避让空间（契约 §4.2-3 保留 56dp）
                    item {
                        Spacer(
                            Modifier
                                .height(56.dp)
                                .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                                .transformedHeight(this, transformationSpec)
                        )
                    }
                }

                if (lib.loading) {
                    item {
                        CircularProgressIndicator(
                            // t16：Wear M3 CircularProgressIndicator 无颜色参数，默认 primary 已是 Accent
                            modifier = Modifier
                                .size(24.dp)
                                .padding(UnifiedDim.SpaceXs)
                                .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                                .transformedHeight(this, transformationSpec)
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * M2 ScalingLazyListState 的 centerItemIndex/centerItemScrollOffset 在 TransformingLazyColumnState
 * 上不存在：改从 layoutInfo.visibleItems 计算「离视口中心最近的条目」及其中心线偏移（像素）。
 * 偏移语义与 TransformingLazyColumnState.scrollToItem(index, scrollOffset) 对齐：
 * 条目中心位于视口中心线下方为正（正偏移表示需要把条目向上滚），存取往返一致。
 * （WearJellyApp.kt 中同名扩展为 private，此处为本文件私有副本。）
 */
private fun TransformingLazyColumnState.centerItem(): Pair<Int, Int> {
    val info = layoutInfo
    val viewportCenter = info.viewportSize.height / 2
    val nearest = info.visibleItems.minByOrNull { abs(it.offset + it.transformedHeight / 2 - viewportCenter) }
    return if (nearest == null) {
        anchorItemIndex to anchorItemScrollOffset
    } else {
        nearest.index to (nearest.offset + nearest.transformedHeight / 2 - viewportCenter)
    }
}

@Composable
private fun rememberSongListAnchor(
    listState: TransformingLazyColumnState,
    items: List<JellyfinItem>,
    headerItems: Int,
    initialIndex: Int = 0,
) {
    var anchorId by rememberSaveable { mutableStateOf<String?>(null) }
    var anchorIndex by rememberSaveable { mutableStateOf(0) }
    var anchorOffset by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(listState, items, headerItems, initialIndex) {
        if (items.isEmpty()) return@LaunchedEffect
        val index = resolveSongListAnchorIndex(anchorId, anchorIndex, initialIndex, items)
        listState.scrollToItem(headerItems + index, anchorOffset)
    }
    LaunchedEffect(listState, items, headerItems) {
        snapshotFlow {
            val (centerIndex, centerOffset) = listState.centerItem()
            (centerIndex - headerItems) to centerOffset
        }.collect { (index, offset) ->
            if (index in items.indices) {
                anchorIndex = index
                anchorId = items[index].id
                anchorOffset = offset
            }
        }
    }
}

/**
 * 歌曲列表通用脚手架（WearOS 6 风格字母滚动条）：
 * - 平时右缘只显示 1/4 屏高的细轨道 + 位置指示块（随列表滚动移动），列表完全居中
 * - 手指贴边竖滑/点按时展开固定 A-Z# 弧形字母环（贴边、直立字母），列表缩放下沉
 * - 手势判定：竖向意图(│dy│≥0.8│dx│)进入选择并整段消费；横向意图立即放行给返回
 * - t16：字母色改 UnifiedColors.TextOnBackground / TextSecondary；索引条宽 UnifiedDim.IndexStripWidth
 *   （契约 §4.2-3，WV-002 约束 26dp 数值不变）
 * （WearJellyApp.kt 中同名组件为 private，此处为本文件私有副本，逻辑逐行一致。）
 */
@Composable
private fun AlphabetListScaffold(
    items: List<JellyfinItem>,
    listState: TransformingLazyColumnState,
    headerItems: Int,
    showIndex: Boolean = true,
    overlay: (@Composable () -> Unit)? = null,
    list: @Composable (Modifier) -> Unit
) {
    var activeLetterIdx by remember { mutableStateOf(-1) }
    var scrubbing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isRound = LocalContext.current.resources.configuration.isScreenRound
    val listScale by animateFloatAsState(
        targetValue = if (scrubbing) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f)
    )

    // 字母分组首索引：letter -> items 中第一个该字母条目的下标
    val groupFirst = remember(items) {
        val map = linkedMapOf<String, Int>()
        items.forEachIndexed { index, item ->
            val bucket = dev.wearjelly.data.PinyinSort.letterBucket(item.name)
            if (!map.containsKey(bucket)) map[bucket] = index
        }
        map
    }

    Box(Modifier.fillMaxSize()) {
        list(Modifier.graphicsLayer {
            scaleX = listScale
            scaleY = listScale
        })

        overlay?.let { content ->
            // 固定底部操作栏：不随列表滚动，不参与字母环缩放
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(4f)
            ) {
                content()
            }
        }

        if (showIndex && items.isNotEmpty()) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val cx = widthPx / 2f
                val cy = heightPx / 2f
                val densityPx = with(density) { 1.dp.toPx() }
                val radius = min(widthPx, heightPx) / 2f - 3f * densityPx
                val maxSpanRad = Math.toRadians(112.0)
                val spanRad = min(maxSpanRad, (16f * densityPx * (RING_LETTERS.length - 1)) / radius.coerceAtLeast(1f).toDouble())
                val spanDeg = Math.toDegrees(spanRad).toFloat()

                fun ringY(i: Int): Float {
                    val angle = -spanDeg / 2f + spanDeg * (i.toFloat() / (RING_LETTERS.length - 1))
                    return cy + radius * sin(Math.toRadians(angle.toDouble())).toFloat()
                }

                fun jumpToLetter(letterIdx: Int) {
                    val clamped = letterIdx.coerceIn(0, RING_LETTERS.length - 1)
                    activeLetterIdx = clamped
                    var target = -1
                    // 从该字母开始向后找第一个存在的分组；都不存在则跳到 #
                    for (i in clamped until RING_LETTERS.length) {
                        val first = groupFirst[RING_LETTERS[i].toString()]
                        if (first != null) {
                            target = first
                            break
                        }
                    }
                    if (target < 0) {
                        groupFirst["#"]?.let { target = it }
                    }
                    if (target >= 0) {
                        scope.launch { listState.scrollToItem(headerItems + target) }
                    }
                }

                val centerItemIdx = listState.centerItem().first - headerItems
                val scrollLetterIdx = items.getOrNull(centerItemIdx)?.let {
                    dev.wearjelly.data.PinyinSort.LETTERS.indexOf(
                        dev.wearjelly.data.PinyinSort.letterBucket(it.name)
                    )
                } ?: -1
                val shownLetterIdx = if (scrubbing) activeLetterIdx else scrollLetterIdx
                // Active window shows the selected letter and up to three neighbors on either side.
                val ringSpanF by animateFloatAsState(
                    if (scrubbing) 3f else 1f,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f)
                )
                val ringSpan = ringSpanF.toInt()
                if (shownLetterIdx >= 0) {
                    val stepDeg = if (scrubbing) 10f else 14f
                    for (role in -3..3) {
                        if (abs(role) > ringSpanF.toInt()) continue
                        val letterIdx = shownLetterIdx + role
                        if (letterIdx !in RING_LETTERS.indices) continue
                        val letter = RING_LETTERS[letterIdx].toString()
                        val isCenter = role == 0
                        val targetSize = when {
                            scrubbing && isCenter -> 22f
                            scrubbing && abs(role) == 1 -> 15f
                            scrubbing -> 12f
                            isCenter -> 17f
                            else -> 12f
                        }
                        val fontSize by animateFloatAsState(
                            targetSize,
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f)
                        )
                        val alpha by animateFloatAsState(
                            when {
                                isCenter -> 1f
                                scrubbing && abs(role) == 2 -> 0.45f
                                else -> 0.6f
                            },
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f)
                        )
                        val theta = Math.toRadians((role * stepDeg).toDouble())
                        val arcY = cy + radius * sin(theta).toFloat()
                        val arcX = cx + radius * cos(theta).toFloat()
                        val boxW = 26f * densityPx
                        val boxH = 32f * densityPx
                        // 盒子右缘贴住弧线内侧，保证字形完整显示
                        val anchorX = arcX - boxW - 1f * densityPx
                        val anchorY = arcY - boxH / 2f
                        Box(
                            modifier = Modifier
                                .zIndex(2f)
                                .offset { IntOffset(anchorX.roundToInt(), anchorY.roundToInt()) }
                                .width(with(density) { boxW.toDp() })
                                .height(with(density) { boxH.toDp() }),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = letter,
                                transitionSpec = {
                                    val up = targetState > initialState
                                    (slideInVertically { h -> if (up) h / 2 else -h / 2 } + fadeIn()) togetherWith
                                        (slideOutVertically { h -> if (up) -h / 2 else h / 2 } + fadeOut())
                                },
                                label = "letter$role"
                            ) { l ->
                                Text(
                                    text = l,
                                    fontSize = fontSize.sp,
                                    fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Medium,
                                    // t16 契约 §4.2-3：中心 TextOnBackground、其余 TextSecondary
                                    color = if (isCenter) UnifiedColors.TextOnBackground else UnifiedColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.graphicsLayer { this.alpha = alpha }
                                )
                            }
                        }
                    }
                }

                // 手势层：仅右缘窄条；竖向意图整段消费（允许手指弧线漂移），横向意图立即放行
                val stripWidthDp = UnifiedDim.IndexStripWidth
                val ringTop = ringY(0)
                val ringBottom = ringY(RING_LETTERS.length - 1)
                fun nearestLetterIdx(y: Float): Int {
                    var best = 0
                    var bestDist = Float.MAX_VALUE
                    for (i in RING_LETTERS.indices) {
                        val d = abs(y - ringY(i))
                        if (d < bestDist) { bestDist = d; best = i }
                    }
                    return best
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(stripWidthDp)
                        .zIndex(3f)
                        .pointerInput(items, isRound) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var moved = false
                                var released = false
                                var horizontal = false
                                var movedY = down.position.y
                                val hold = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) {
                                            released = true
                                            return@withTimeoutOrNull false
                                        }
                                        val dx = change.position.x - down.position.x
                                        val dy = change.position.y - down.position.y
                                        if (dx * dx + dy * dy > viewConfiguration.touchSlop * viewConfiguration.touchSlop) {
                                            moved = true
                                            movedY = change.position.y
                                            horizontal = abs(dx) > abs(dy) / 0.8f
                                            return@withTimeoutOrNull false
                                        }
                                    }
                                    false
                                }

                                if (hold == null) {
                                    scrubbing = true
                                    var selected = nearestLetterIdx(down.position.y)
                                    activeLetterIdx = selected
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (change.pressed) {
                                            selected = nearestLetterIdx(change.position.y)
                                            activeLetterIdx = selected
                                            change.consume()
                                        } else {
                                            break
                                        }
                                    }
                                    jumpToLetter(selected)
                                } else if (released && !moved) {
                                    jumpToLetter(nearestLetterIdx(down.position.y))
                                } else if (moved && !horizontal) {
                                    scrubbing = true
                                    var selected = nearestLetterIdx(movedY)
                                    jumpToLetter(selected)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) break
                                        selected = nearestLetterIdx(change.position.y)
                                        change.consume()
                                        jumpToLetter(selected)
                                    }
                                }
                                scrubbing = false
                            }
                        }
                )
            }
        }
    }
}

private const val RING_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#"
