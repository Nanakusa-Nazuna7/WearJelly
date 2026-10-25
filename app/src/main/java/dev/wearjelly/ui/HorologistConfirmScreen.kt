package dev.wearjelly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.unifiedFadeIn
import dev.wearjelly.ui.theme.unifiedPressable

/**
 * 确认页（统一风格改造 t13，契约 docs/unified-style-contract.md §4.2-15）：
 * - 保持全屏 Column 语义（不换 ConfirmationDialog）；文案 bodyMedium 居中；
 * - 否 = ConfirmCircle(44dp) 圆钮、面 SurfacePill、字 TextPrimary；
 *   是 = 44dp、面 Accent、字 AccentDeep；两钮 unifiedPressable()；整块 unifiedFadeIn()。
 * - 确认流程零丢失：否 = onGoBack()；是 = viewModel.confirm（内部自行 goBack + 执行动作）。
 */
@Composable
internal fun HorologistConfirmScreen(
    viewModel: AppViewModel,
    action: ConfirmAction,
    query: LibraryQuery? = null,
    menu: ListMenu? = null,
    onGoBack: () -> Unit,
) {
    val title = when (action) {
        ConfirmAction.CLEAR_QUEUE -> "确定清空播放队列？"
        ConfirmAction.SWITCH_SERVER -> "确定切换服务器？\n将清除当前登录"
        ConfirmAction.LOGOUT -> "确定退出登录？"
        ConfirmAction.DELETE_LIST_CACHES -> "确定删除当前列表全部缓存？"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UnifiedColors.Background)
            .padding(UnifiedDim.SpaceL)
            .unifiedFadeIn(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = UnifiedColors.TextOnBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(UnifiedDim.SpaceL))
        Row(
            horizontalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceM)
        ) {
            ConfirmCircleButton(
                text = "否",
                container = UnifiedColors.SurfacePill,
                contentColor = UnifiedColors.TextPrimary,
                onClick = { onGoBack() },
            )
            ConfirmCircleButton(
                text = "是",
                container = UnifiedColors.Accent,
                contentColor = UnifiedColors.AccentDeep,
                onClick = { viewModel.confirm(action, query, menu) },
            )
        }
    }
}

/** 确认页是/否圆钮：ConfirmCircle(44dp) 全圆、unifiedPressable 按压缩放。 */
@Composable
private fun ConfirmCircleButton(
    text: String,
    container: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(UnifiedDim.ConfirmCircle)
            .unifiedPressable()
            .clip(CircleShape)
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = contentColor)
    }
}
