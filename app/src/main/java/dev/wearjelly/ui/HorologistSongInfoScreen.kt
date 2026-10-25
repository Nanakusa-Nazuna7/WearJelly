package dev.wearjelly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextDefaults
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import dev.wearjelly.data.JellyfinItem
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedFadeIn

/**
 * 歌曲信息页（统一风格改造 t13，契约 docs/unified-style-contract.md §4.2-13）：
 * - 骨架 UnifiedScaffold（黑底）+ 标题 UnifiedSectionHeader（titleSmall/Accent）；
 * - 信息区包 CardBg 底 + CornerCard(12dp) 卡；行 = 标签 bodyExtraSmall TextSecondary /
 *   值 labelMedium TextOnBackground（最多两行省略）；入场 unifiedFadeIn()。
 * - 详情字段功能零丢失：名称/艺人/专辑（空则"未知"）/时长（formatTime）/格式（空则"未知"）/ID；
 *   本屏无导航动作（返回由外壳 SwipeToDismissBox 承担），无回调参数。
 */
@Composable
internal fun HorologistSongInfoScreen(item: JellyfinItem) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    UnifiedScaffold(scrollState = listState) { contentPadding ->
    TransformingLazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().padding(horizontal = UnifiedDim.ScreenHPadding),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UnifiedDim.SpaceM)
    ) {
        item {
            UnifiedSectionHeader(
                text = Copy.SONG_INFO,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(
                        TextDefaults.minimumTopListContentPadding,
                        TextDefaults.minimumBottomListContentPadding
                    )
                    .transformedHeight(this, transformationSpec),
            )
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UnifiedDim.CornerCard))
                    .background(UnifiedColors.CardBg)
                    .padding(horizontal = UnifiedDim.SpaceM, vertical = UnifiedDim.SpaceM)
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedFadeIn()
            ) {
                SongInfoRow("名称", item.name)
                SongInfoRow("艺人", item.artistText)
                SongInfoRow("专辑", item.album ?: "未知")
                SongInfoRow("时长", formatTime(item.durationMs))
                SongInfoRow("格式", item.container ?: "未知")
                SongInfoRow("ID", item.id)
            }
        }
    }
    }
}

/** 信息行（契约 §4.2-13）：标签 bodyExtraSmall TextSecondary / 值 labelMedium TextOnBackground。 */
@Composable
private fun SongInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = UnifiedDim.SpaceXs)) {
        Text(text = label, style = MaterialTheme.typography.bodyExtraSmall, color = UnifiedColors.TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = UnifiedColors.TextOnBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
