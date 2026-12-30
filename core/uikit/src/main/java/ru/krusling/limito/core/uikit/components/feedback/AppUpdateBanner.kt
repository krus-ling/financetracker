package ru.krusling.limito.core.uikit.components.feedback

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.krusling.limito.core.model.AppUpdateState
import ru.krusling.limito.core.uikit.R
import ru.krusling.limito.core.uikit.components.icon.AppCircleIcon
import ru.krusling.limito.core.uikit.components.icon.AppIcons
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme
import ru.krusling.limito.core.uikit.theme.appColors

private val BannerShape = RoundedCornerShape(22.dp)
private val BannerIconSize = 38.dp
private val BannerIconSpacing = 11.dp
private val BannerLargeFontActionIndent = BannerIconSize + BannerIconSpacing

/**
 * Компактный баннер обновления приложения в стиле Samsung One UI 9.
 *
 * - В состоянии [AppUpdateState.Available] показывает заголовок, кнопку «Обновить» и крестик.
 * - В состоянии [AppUpdateState.Downloading] с известным процентом плавно заливает фон карточки
 *   слева направо без нижней полоски; без процента оставляет чистый фон и показывает тонкую
 *   индикаторную полосу по нижнему краю.
 * - В состоянии [AppUpdateState.ReadyToInstall] предлагает завершить установку.
 *
 * @param state Текущее состояние обновления из магазина.
 * @param onStartUpdate Вызывается при нажатии «Обновить».
 * @param onCompleteUpdate Вызывается при нажатии «Установить».
 * @param onDismiss Вызывается при нажатии крестика для скрытия текущей версии.
 * @param modifier Модификатор корневого контейнера.
 */
@Composable
fun AppUpdateBanner(
    state: AppUpdateState,
    onStartUpdate: () -> Unit,
    onCompleteUpdate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state is AppUpdateState.Hidden) return

    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val isDark = colors.background.luminance() < 0.5f

    val targetProgress = when (state) {
        is AppUpdateState.Downloading -> state.progressPercent?.coerceIn(0, 100)?.div(100f) ?: 0f
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 220),
        label = "update_banner_progress",
    )
    val progressFillColor = colors.primary.copy(alpha = if (isDark) 0.18f else 0.11f)
    val showDeterminateFill = state is AppUpdateState.Downloading && state.progressPercent != null
    val showIndeterminateLine = state is AppUpdateState.Downloading && state.progressPercent == null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = BannerShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (showDeterminateFill && animatedProgress > 0f) {
                        drawRect(
                            color = progressFillColor,
                            size = Size(width = size.width * animatedProgress, height = size.height),
                        )
                    }
                },
        ) {
            AnimatedContent(
                targetState = state,
                contentKey = { s ->
                    when (s) {
                        is AppUpdateState.Available -> "available"
                        is AppUpdateState.Downloading -> if (s.progressPercent != null) "dl_det" else "dl_indet"
                        is AppUpdateState.ReadyToInstall -> "ready"
                        is AppUpdateState.Hidden -> "hidden"
                    }
                },
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "update_banner_content",
            ) { current ->
                when (current) {
                    is AppUpdateState.Available -> AvailableBannerContent(
                        onStartUpdate = onStartUpdate,
                        onDismiss = onDismiss,
                    )

                    is AppUpdateState.Downloading -> DownloadingBannerContent(
                        progressPercent = current.progressPercent,
                    )

                    is AppUpdateState.ReadyToInstall -> ReadyBannerContent(
                        onCompleteUpdate = onCompleteUpdate,
                    )

                    is AppUpdateState.Hidden -> Unit
                }
            }

            if (showIndeterminateLine) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = appColors.primaryAccent,
                    trackColor = Color.Transparent,
                )
            }
        }
    }
}

@Composable
private fun AvailableBannerContent(
    onStartUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val wrapActions = LocalDensity.current.fontScale >= 1.2f
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors

    if (wrapActions) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
            ) {
                AppCircleIcon(
                    iconRes = AppIcons.Refresh,
                    backgroundColor = appColors.primaryTint,
                    iconTint = appColors.primaryAccent,
                    size = BannerIconSize,
                    iconScale = 0.52f,
                )
                Text(
                    text = stringResource(R.string.update_banner_available_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = BannerLargeFontActionIndent),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UpdateCapsuleButton(
                    label = stringResource(R.string.update_banner_action_update),
                    onClick = onStartUpdate,
                )
                DismissUpdateButton(onClick = onDismiss)
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
        ) {
            AppCircleIcon(
                iconRes = AppIcons.Refresh,
                backgroundColor = appColors.primaryTint,
                iconTint = appColors.primaryAccent,
                size = BannerIconSize,
                iconScale = 0.52f,
            )
            Text(
                text = stringResource(R.string.update_banner_available_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                UpdateCapsuleButton(
                    label = stringResource(R.string.update_banner_action_update),
                    onClick = onStartUpdate,
                )
                DismissUpdateButton(onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun DownloadingBannerContent(progressPercent: Int?) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val subtitleRes = if (progressPercent != null) {
        R.string.update_banner_downloading_subtitle
    } else {
        R.string.update_banner_preparing_subtitle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
    ) {
        AppCircleIcon(
            iconRes = AppIcons.Refresh,
            backgroundColor = appColors.primaryTint,
            iconTint = appColors.primaryAccent,
            size = BannerIconSize,
            iconScale = 0.52f,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.update_banner_downloading_title),
                style = MaterialTheme.typography.titleSmall,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (progressPercent != null) {
            Surface(
                shape = CircleShape,
                color = appColors.primaryTint,
            ) {
                Text(
                    text = stringResource(R.string.update_banner_progress_percent, progressPercent.coerceIn(0, 100)),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = appColors.primaryAccent,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun ReadyBannerContent(onCompleteUpdate: () -> Unit) {
    val wrapActions = LocalDensity.current.fontScale >= 1.2f
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors

    if (wrapActions) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
            ) {
                AppCircleIcon(
                    iconRes = AppIcons.Check,
                    backgroundColor = appColors.primaryTint,
                    iconTint = appColors.primaryAccent,
                    size = BannerIconSize,
                    iconScale = 0.52f,
                )
                Text(
                    text = stringResource(R.string.update_banner_ready_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
            }
            Box(modifier = Modifier.padding(start = BannerLargeFontActionIndent)) {
                UpdateCapsuleButton(
                    label = stringResource(R.string.update_banner_action_install),
                    onClick = onCompleteUpdate,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
        ) {
            AppCircleIcon(
                iconRes = AppIcons.Check,
                backgroundColor = appColors.primaryTint,
                iconTint = appColors.primaryAccent,
                size = BannerIconSize,
                iconScale = 0.52f,
            )
            Text(
                text = stringResource(R.string.update_banner_ready_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            UpdateCapsuleButton(
                label = stringResource(R.string.update_banner_action_install),
                onClick = onCompleteUpdate,
            )
        }
    }
}

@Composable
private fun UpdateCapsuleButton(
    label: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    TextButton(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun DismissUpdateButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(36.dp),
    ) {
        Icon(
            painter = painterResource(AppIcons.Close),
            contentDescription = stringResource(R.string.update_banner_dismiss_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun AppUpdateBannerStatesPreview() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppUpdateBanner(
                state = AppUpdateState.Available(availableVersionCode = 3L),
                onStartUpdate = {},
                onCompleteUpdate = {},
                onDismiss = {},
            )
            AppUpdateBanner(
                state = AppUpdateState.Downloading(progressPercent = 64),
                onStartUpdate = {},
                onCompleteUpdate = {},
                onDismiss = {},
            )
            AppUpdateBanner(
                state = AppUpdateState.Downloading(progressPercent = null),
                onStartUpdate = {},
                onCompleteUpdate = {},
                onDismiss = {},
            )
            AppUpdateBanner(
                state = AppUpdateState.ReadyToInstall,
                onStartUpdate = {},
                onCompleteUpdate = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(name = "UpdateBanner · Light", widthDp = 360, showBackground = true)
@Composable
private fun AppUpdateBannerLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppUpdateBannerStatesPreview()
    }
}

@Preview(
    name = "UpdateBanner · Dark",
    widthDp = 360,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AppUpdateBannerDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AppUpdateBannerStatesPreview()
    }
}

@Preview(name = "UpdateBanner · Large font", widthDp = 360, fontScale = 1.3f, showBackground = true)
@Composable
private fun AppUpdateBannerLargeFontPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppUpdateBannerStatesPreview()
    }
}
