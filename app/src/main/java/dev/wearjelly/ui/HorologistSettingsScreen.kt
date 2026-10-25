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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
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
 * 设置页（统一风格改造 t13，契约 docs/unified-style-contract.md §4.2-14）：
 * - 骨架 UnifiedScaffold（黑底）+ 标题 UnifiedSectionHeader（titleSmall/Accent）；
 * - 账号区：标签 labelSmall TextTertiary、用户名 bodyMedium TextOnBackground、
 *   服务器 labelSmall TextSecondary（Ellipsis）；
 * - 音质项 = UnifiedPillRow 52dp：选中 = Accent 面 + "✓ " 前缀（字 AccentDeep）；
 *   未选中 = SurfacePill 面（字 TextPrimary）；
 * - 提示行 bodyExtraSmall TextTertiary；切换服务器 = SurfacePill 胶囊；
 *   退出登录 = DangerSurface 胶囊（废弃 0xFF6B1B1B）；
 * - 动效：全列表 unifiedStaggeredEntrance 依次入场；胶囊按压 unifiedPressable（UnifiedPillRow 内置）。
 * - 设置项零丢失，业务动作仍走 AppViewModel（setAudioBitrate/requestConfirmation），不动 playback/。
 */
@Composable
internal fun HorologistSettingsScreen(viewModel: AppViewModel, account: AccountUi?) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val currentBitrate by viewModel.bitrate.collectAsState()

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
                text = "设置",
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(
                        TextDefaults.minimumTopListContentPadding,
                        TextDefaults.minimumBottomListContentPadding
                    )
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(0),
            )
        }

        if (account != null) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedStaggeredEntrance(1)
                ) {
                    Text("当前用户", style = MaterialTheme.typography.labelSmall, color = UnifiedColors.TextTertiary)
                    Text(account.userName, style = MaterialTheme.typography.bodyMedium, color = UnifiedColors.TextOnBackground)
                    Spacer(Modifier.height(UnifiedDim.SpaceXs))
                    Text("服务器", style = MaterialTheme.typography.labelSmall, color = UnifiedColors.TextTertiary)
                    Text(
                        account.serverUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = UnifiedColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Text(
                text = "在线播放音质",
                style = MaterialTheme.typography.labelSmall,
                color = UnifiedColors.TextTertiary,
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(2)
            )
        }

        val baseIndex = 3
        items(dev.wearjelly.data.AudioBitrate.entries) { bitrate ->
            val selected = currentBitrate == bitrate
            UnifiedPillRow(
                text = if (selected) "✓ ${bitrate.displayName}" else bitrate.displayName,
                onClick = { viewModel.setAudioBitrate(bitrate) },
                container = if (selected) UnifiedColors.Accent else UnifiedColors.SurfacePill,
                contentColor = if (selected) UnifiedColors.AccentDeep else UnifiedColors.TextPrimary,
                textStyle = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(baseIndex + dev.wearjelly.data.AudioBitrate.entries.indexOf(bitrate)),
            )
        }

        item {
            Text(
                text = "转码仅影响新开始的在线播放",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = UnifiedColors.TextTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(6)
            )
        }

        item {
            UnifiedPillRow(
                text = "切换服务器",
                onClick = { viewModel.requestConfirmation(ConfirmAction.SWITCH_SERVER) },
                container = UnifiedColors.SurfacePill,
                contentColor = UnifiedColors.TextPrimary,
                textStyle = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(7),
            )
        }

        item {
            UnifiedPillRow(
                text = "退出登录",
                onClick = { viewModel.requestConfirmation(ConfirmAction.LOGOUT) },
                container = UnifiedColors.DangerSurface,
                contentColor = UnifiedColors.TextOnBackground,
                textStyle = MaterialTheme.typography.labelSmall,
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
