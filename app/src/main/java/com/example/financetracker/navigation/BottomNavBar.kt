package com.example.financetracker.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.financetracker.R
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.uikit.components.icon.AppIconSize
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import android.content.res.Configuration
import com.example.financetracker.feature.home.R as HomeR
import androidx.compose.material3.Surface
import kotlin.math.ceil
import kotlin.math.floor

private val BarOuterHorizontalPadding = 14.dp
private val BarHeight = 60.dp
private val BarInnerPadding = 4.dp
private val TabItemGap = 2.dp
private val AddButtonSize = 56.dp
private val AddButtonLift = 10.dp
private val AddButtonGap = 72.dp
private const val AddButtonVisibilityThreshold = 0.2f
private const val AddButtonMinScale = 0.45f

@Composable
fun BottomNavBar(
    currentTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    pagerPosition: (() -> Float)? = null,
    isPagerDragged: Boolean = false,
    quickAddDefaultMode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
    onAddLongClick: (() -> Unit)? = null,
) {
    val maxIndex = (NavTab.entries.size - 1).toFloat()
    val indicatorPosition = remember { Animatable(currentTab.ordinal.toFloat()) }

    LaunchedEffect(isPagerDragged, pagerPosition) {
        if (isPagerDragged && pagerPosition != null) {
            snapshotFlow { pagerPosition().coerceIn(0f, maxIndex) }
                .collect { position -> indicatorPosition.snapTo(position) }
        }
    }

    LaunchedEffect(currentTab, isPagerDragged) {
        if (!isPagerDragged) {
            indicatorPosition.animateTo(
                targetValue = currentTab.ordinal.toFloat(),
                animationSpec = tween(
                    durationMillis = 320,
                    easing = NavigationTransitions.OneUiEasing,
                ),
            )
        }
    }

    val splitProgress = remember(indicatorPosition) {
        derivedStateOf { (1f - indicatorPosition.value).coerceIn(0f, 1f) }
    }

    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val isDark = colors.background.luminance() < 0.5f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = BarOuterHorizontalPadding)
            .padding(top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .bottomNavBackground(
                    progress = { splitProgress.value },
                    indicatorPosition = { indicatorPosition.value },
                    containerColor = colors.surface,
                    indicatorColor = appColors.primaryTint,
                    borderColor = colors.outline.copy(alpha = 0.7f),
                    shadowColor = colors.scrim.copy(alpha = if (isDark) 0.50f else 0.16f),
                )
                .padding(BarInnerPadding)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavTab.entries.forEach { tab ->
                if (tab == NavTab.LIMITS || tab == NavTab.PROFILE) {
                    Spacer(modifier = Modifier.width(TabItemGap))
                }

                if (tab == NavTab.ANALYTICS) {
                    Layout(content = {}) { _, constraints ->
                        val t = splitProgress.value.coerceIn(0f, 1f)
                        val gapWidth = lerp(
                            start = TabItemGap,
                            stop = AddButtonGap + BarInnerPadding * 2,
                            fraction = t,
                        ).roundToPx()

                        layout(
                            width = constraints.constrainWidth(gapWidth),
                            height = 0,
                        ) {}
                    }
                }

                val selected = tab == currentTab

                BottomNavTabItem(
                    tab = tab,
                    selected = selected,
                    onClick = {
                        if (!selected) onTabSelected(tab)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        BottomNavAddButton(
            progress = splitProgress,
            voiceMode = quickAddDefaultMode == QuickAddDefaultMode.VOICE,
            onClick = onAddClick,
            onLongClick = onAddLongClick,
        )
    }
}

/**
 * Вкладка нижней панели навигации с акцентной
 * индикацией выбранного раздела.
 */
@Composable
private fun BottomNavTabItem(
    tab: NavTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors

    val contentColor by animateColorAsState(
        targetValue = if (selected) appColors.primaryAccent else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "bottomNavTabContent",
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = 2.dp,
            alignment = Alignment.CenterVertically,
        ),
    ) {
        Icon(
            painter = painterResource(tab.iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(AppIconSize.CardAction),
        )

        Text(
            text = stringResource(tab.titleRes),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            fontWeight = if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.SemiBold
            },
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Центральная кнопка добавления операции. В режиме [voiceMode] показывает микрофон.
 * Если [onLongClick] отсутствует, удержание не запускает отдельное действие.
 *
 * Синхронизирует появление, масштаб и вертикальное смещение
 * с анимацией разделения нижней панели навигации.
 */
@Composable
private fun BottomNavAddButton(
    progress: State<Float>,
    voiceMode: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val appColors = MaterialTheme.appColors

    val isVisible by remember(progress) {
        derivedStateOf {
            progress.value > AddButtonVisibilityThreshold
        }
    }

    if (!isVisible) return

    val brandColor = appColors.brand
    val haptic = LocalHapticFeedback.current
    val voiceLabel = stringResource(HomeR.string.fast_input_voice_cd)

    Box(
        modifier = modifier
            .size(AddButtonSize)
            .graphicsLayer {
                val t = progress.value.coerceIn(0f, 1f)

                val visibilityProgress = (
                        (t - AddButtonVisibilityThreshold) /
                                (1f - AddButtonVisibilityThreshold)
                        ).coerceIn(0f, 1f)

                val scale = AddButtonMinScale +
                        (1f - AddButtonMinScale) * visibilityProgress

                translationY = -AddButtonLift.toPx() * t
                scaleX = scale
                scaleY = scale
                alpha = visibilityProgress
                shadowElevation = 8.dp.toPx() * visibilityProgress
                shape = CircleShape
                clip = true
                ambientShadowColor = brandColor
                spotShadowColor = brandColor
            }
            .background(brandColor)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClickLabel = if (onLongClick != null) voiceLabel else null,
                hapticFeedbackEnabled = false,
                onLongClick = onLongClick?.let { launchVoice ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        launchVoice()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (voiceMode) AppIcons.Mic else AppIcons.Add),
            contentDescription = if (voiceMode) voiceLabel else stringResource(R.string.add_transaction_cd),
            tint = appColors.onBrand,
            modifier = Modifier.size(if (voiceMode) 24.dp else 28.dp),
        )
    }
}

/**
 * Рисует фон нижней панели с плавным разделением на два островка
 * и перетекающей концентрической плашкой активной вкладки.
 */
private fun Modifier.bottomNavBackground(
    progress: () -> Float,
    indicatorPosition: () -> Float,
    containerColor: Color,
    indicatorColor: Color,
    borderColor: Color,
    shadowColor: Color,
): Modifier = drawWithCache {
    val radius = 30.dp.toPx()
    val maxGap = AddButtonGap.toPx()
    val pad = BarInnerPadding.toPx()
    val tabGap = TabItemGap.toPx()
    val maxIndex = NavTab.entries.size - 1
    val path = Path()

    val paint = Paint().apply {
        color = containerColor
        isAntiAlias = true
        nativePaint.setShadowLayer(
            12.dp.toPx(),
            0f,
            4.dp.toPx(),
            shadowColor.toArgb()
        )
    }

    val borderPaint = Paint().apply {
        color = borderColor
        style = PaintingStyle.Stroke
        strokeWidth = 1.dp.toPx()
        isAntiAlias = true
    }

    onDrawBehind {
        val t = progress().coerceIn(0f, 1f)
        val gap = maxGap * t
        val centerX = size.width / 2f
        val outerRadius = CornerRadius(radius)
        val innerRadius = CornerRadius(radius * t)

        path.reset()

        if (t <= 0.01f) {
            path.addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    topLeftCornerRadius = outerRadius,
                    topRightCornerRadius = outerRadius,
                    bottomRightCornerRadius = outerRadius,
                    bottomLeftCornerRadius = outerRadius,
                )
            )
        } else {
            val halfGap = gap / 2f

            // Левая половина
            path.addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = centerX - halfGap,
                    bottom = size.height,
                    topLeftCornerRadius = outerRadius,
                    topRightCornerRadius = innerRadius,
                    bottomRightCornerRadius = innerRadius,
                    bottomLeftCornerRadius = outerRadius,
                )
            )

            // Правая половина
            path.addRoundRect(
                RoundRect(
                    left = centerX + halfGap,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    topLeftCornerRadius = innerRadius,
                    topRightCornerRadius = outerRadius,
                    bottomRightCornerRadius = outerRadius,
                    bottomLeftCornerRadius = innerRadius,
                )
            )
        }

        drawIntoCanvas { canvas ->
            canvas.drawPath(path, paint)
            canvas.drawPath(path, borderPaint)
        }

        // Скользящая плашка активной вкладки с равномерными зазорами BarInnerPadding
        val centerSpacer = lerp(tabGap, maxGap + pad * 2f, t)
        val tabWidth = ((size.width - pad * 2f - tabGap * 2f - centerSpacer) / 4f)
            .coerceAtLeast(0f)
        val indicatorHeight = (size.height - pad * 2f).coerceAtLeast(0f)

        fun tabLeft(index: Int): Float {
            val ltrLeft = when (index) {
                0 -> pad
                1 -> pad + tabWidth + tabGap
                2 -> pad + tabWidth * 2f + tabGap + centerSpacer
                else -> pad + tabWidth * 3f + tabGap * 2f + centerSpacer
            }
            return if (layoutDirection == LayoutDirection.Rtl) {
                size.width - ltrLeft - tabWidth
            } else {
                ltrLeft
            }
        }

        val p = indicatorPosition().coerceIn(0f, maxIndex.toFloat())
        val low = floor(p).toInt().coerceIn(0, maxIndex)
        val high = ceil(p).toInt().coerceIn(0, maxIndex)
        val indicatorLeft = lerp(tabLeft(low), tabLeft(high), p - low)

        drawRoundRect(
            color = indicatorColor,
            topLeft = Offset(x = indicatorLeft, y = pad),
            size = Size(width = tabWidth, height = indicatorHeight),
            cornerRadius = CornerRadius(indicatorHeight / 2f),
        )
    }
}

@Preview(
    name = "Light",
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Preview(
    name = "Dark",
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(
    name = "Large font",
    widthDp = 360,
    fontScale = 1.3f,
)
private annotation class BottomNavBarPreviews

@Composable
private fun BottomNavBarPreviewContent(
    currentTab: NavTab,
    mode: QuickAddDefaultMode = QuickAddDefaultMode.MANUAL,
) {
    FinancetrackerTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
        ) {
            BottomNavBar(
                currentTab = currentTab,
                onTabSelected = {},
                onAddClick = {},
                quickAddDefaultMode = mode,
            )
        }
    }
}

@BottomNavBarPreviews
@Composable
private fun BottomNavBarHomePreview() {
    BottomNavBarPreviewContent(
        currentTab = NavTab.HOME,
    )
}

@Preview(name = "Voice", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BottomNavBarVoicePreview() {
    BottomNavBarPreviewContent(NavTab.HOME, QuickAddDefaultMode.VOICE)
}

@BottomNavBarPreviews
@Composable
private fun BottomNavBarAnalyticsPreview() {
    BottomNavBarPreviewContent(
        currentTab = NavTab.ANALYTICS,
    )
}