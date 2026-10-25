package dev.wearjelly.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance

/**
 * 列表级长按菜单（统一风格契约 §4.2-12）：
 * - 骨架 UnifiedScaffold（黑底）+ TransformingLazyColumn（ScreenHPadding/ListGap）；
 * - ListHeader 标题 → UnifiedSectionHeader（titleSmall Accent 居中）；
 * - 菜单项 40dp M3 Button → UnifiedPillRow 52dp：播放全部 = Accent 面（字 AccentDeep），
 *   随机播放 = SurfacePill + Shuffle 图标，加入队列/缓存全部 = SurfacePill（字 TextPrimary），
 *   删除缓存 = DangerSurface（字 TextOnBackground），取消 = SurfacePill（字 TextSecondary）；
 * - 菜单项集合与顺序仍由 [ListMenu.items] 按类型决定，功能零丢失；
 * - 动作统一走 [AppViewModel.onListMenuAction]；取消 = onGoBack()；
 * - 动效：unifiedStaggeredEntrance 依次入场；按压 scale 0.94（UnifiedPillRow 内置）。
 */
@Composable
internal fun HorologistListActionsScreen(
    viewModel: AppViewModel,
    screen: AppScreen.ListActions,
    onGoBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    UnifiedScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize().padding(horizontal = UnifiedDim.ScreenHPadding),
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UnifiedDim.ListGap),
        ) {
            item {
                UnifiedSectionHeader(
                    text = screen.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(
                            androidx.wear.compose.material3.TextDefaults.minimumTopListContentPadding,
                            androidx.wear.compose.material3.TextDefaults.minimumBottomListContentPadding,
                        )
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(0),
                )
            }
            items(
                screen.menu.items(offline = viewModel.isOfflineMode),
            ) { entry ->
                val accent = entry.action == ListMenuAction.PLAY_ALL
                val danger = entry.action == ListMenuAction.DELETE_CACHES
                UnifiedPillRow(
                    text = entry.label,
                    onClick = { viewModel.onListMenuAction(screen.menu, entry.action) },
                    container = when {
                        accent -> UnifiedColors.Accent
                        danger -> UnifiedColors.DangerSurface
                        else -> UnifiedColors.SurfacePill
                    },
                    contentColor = when {
                        accent -> UnifiedColors.AccentDeep
                        danger -> UnifiedColors.TextOnBackground
                        else -> UnifiedColors.TextPrimary
                    },
                    leadingIcon = if (entry.action == ListMenuAction.SHUFFLE_ALL) Icons.Default.Shuffle else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(1),
                )
            }
            item {
                UnifiedPillRow(
                    text = "取消",
                    onClick = onGoBack,
                    container = UnifiedColors.SurfacePill,
                    contentColor = UnifiedColors.TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(2),
                )
            }
        }
    }
}
