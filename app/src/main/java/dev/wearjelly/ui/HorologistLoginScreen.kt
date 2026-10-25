package dev.wearjelly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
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
import dev.wearjelly.ui.theme.UnifiedColors
import dev.wearjelly.ui.theme.UnifiedDim
import dev.wearjelly.ui.theme.UnifiedPillRow
import dev.wearjelly.ui.theme.UnifiedScaffold
import dev.wearjelly.ui.theme.UnifiedSectionHeader
import dev.wearjelly.ui.theme.unifiedFadeIn
import dev.wearjelly.ui.theme.unifiedStaggeredEntrance

/**
 * 登录页（统一风格改造 t13，契约 docs/unified-style-contract.md §4.2-1）：
 * - 骨架 UnifiedScaffold（黑底）+ 标题 UnifiedSectionHeader（titleSmall/Accent）；
 * - 输入框：圆角 CornerInput(10dp)、底 CardBg、未聚焦边框 1dp SurfaceDim、聚焦 1.5dp Accent；
 * - 登录按钮 = UnifiedPillRow（52dp、Accent 面、labelLarge、前景 AccentDeep）；
 *   提交中内容换 22dp CircularProgressIndicator 且 alpha 0.45 禁点；
 * - 动效：错误文案 unifiedFadeIn，三输入框+按钮 unifiedStaggeredEntrance 依次入场，
 *   胶囊按压 unifiedPressable（UnifiedPillRow 内置）。
 * - 登录流程零丢失：Uri/Next、Next、Password/Done 三输入框 + clearFocus 后 viewModel.login()。
 */
@Composable
internal fun HorologistLoginScreen(viewModel: AppViewModel, loginUi: LoginUi) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val focusManager = LocalFocusManager.current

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
                text = "登录 Jellyfin",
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

        if (loginUi.error != null) {
            item {
                Text(
                    text = loginUi.error,
                    color = UnifiedColors.Failure,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                        .transformedHeight(this, transformationSpec)
                        .unifiedFadeIn()
                )
            }
        }

        item {
            LoginTextField(
                value = loginUi.server,
                onValueChange = { viewModel.changeServer(it) },
                label = "服务器地址",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(1)
            )
        }

        item {
            LoginTextField(
                value = loginUi.username,
                onValueChange = { viewModel.changeUsername(it) },
                label = "用户名",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(2)
            )
        }

        item {
            LoginTextField(
                value = loginUi.password,
                onValueChange = { viewModel.changePassword(it) },
                label = "密码",
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .minimumVerticalContentPadding(TextDefaults.minimumTopListContentPadding, TextDefaults.minimumBottomListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(3)
            )
        }

        item {
            UnifiedPillRow(
                text = if (loginUi.submitting) "" else "登录",
                onClick = {
                    if (!loginUi.submitting) {
                        focusManager.clearFocus()
                        viewModel.login()
                    }
                },
                container = UnifiedColors.Accent,
                contentColor = UnifiedColors.AccentDeep,
                trailing = if (loginUi.submitting) {
                    {
                        // 契约 §4.2-1：提交中 22dp 进度环、strokeWidth 2dp
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                    .transformedHeight(this, transformationSpec)
                    .unifiedStaggeredEntrance(4)
                    .alpha(if (loginUi.submitting) 0.45f else 1f),
            )
        }
    }
    }
}

/**
 * 登录表单输入框（契约 §4.2-1 统一规格）：圆角 CornerInput(10dp)、底 CardBg、
 * 未聚焦边框 1dp SurfaceDim、聚焦边框 1.5dp Accent；输入文字 TextOnBackground、
 * 光标 Accent、空值标签 TextTertiary。Wear Material3 无 OutlinedTextField，
 * 维持 foundation BasicTextField + 自绘装饰盒。
 */
@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = UnifiedColors.TextOnBackground),
        cursorBrush = SolidColor(UnifiedColors.Accent),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UnifiedColors.CardBg, RoundedCornerShape(UnifiedDim.CornerInput))
                    .border(
                        width = if (focused) 1.5.dp else 1.dp,
                        color = if (focused) UnifiedColors.Accent else UnifiedColors.SurfaceDim,
                        shape = RoundedCornerShape(UnifiedDim.CornerInput)
                    )
                    .padding(horizontal = UnifiedDim.SpaceM, vertical = UnifiedDim.SpaceS)
            ) {
                if (value.isEmpty()) {
                    Text(label, style = MaterialTheme.typography.bodyExtraSmall, color = UnifiedColors.TextTertiary)
                }
                innerTextField()
            }
        }
    )
}
