package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import kotlin.math.roundToInt

/**
 * Семантический тон бейджа динамики расходов за выбранный месяц.
 */
enum class ChartDeltaTone {
    POSITIVE,
    NEGATIVE,
    NEUTRAL,
}

/**
 * Иммутабельная UI-модель одного столбца графика расходов категории за месяц.
 *
 * @property shortLabel Краткая подпись месяца под столбцом (например, `"дек"`, `"янв"`).
 * @property fullLabel Полное название месяца и года для шапки карточки (например, `"Май 2026"`).
 * @property amountMinorUnits Сумма расходов за месяц в минорных единицах (копейках) для расчёта высоты столбца.
 * @property amountText Отформатированная сумма расходов для отображения в шапке (например, `"20 900 ₽"`).
 * @property isOverLimit Признак превышения месячного лимита категории.
 * @property badgeText Текст бейджа динамики или статуса (например, `"+15% к фев"`, `"Превышен лимит"`).
 * @property badgeTone Семантический тон бейджа, определяющий его цветовую схему.
 */
@Immutable
data class SixMonthBarUi(
    val shortLabel: String,       // "дек", "янв", ...
    val fullLabel: String,        // "Май 2026"
    val amountMinorUnits: Long,   // для расчёта пропорциональной высоты столбца
    val amountText: String,       // "20 900 ₽"
    val isOverLimit: Boolean,
    val badgeText: String,        // "+15% к фев" / "Превышен лимит" / "Базовый месяц"
    val badgeTone: ChartDeltaTone,
)

private val CardCornerRadius = 22.dp
private val BarColumnCornerRadius = 10.dp
private val BarAreaHeight = 116.dp
private val LabelAreaHeight = 24.dp
private val EmptyBarHeight = 4.dp
private val EmptyBarCornerRadius = 4.dp
private val LimitLineStrokeWidth = 1.5.dp
private val LimitDashLength = 4.dp
private val LimitDashGap = 3.dp
private val LimitTagVerticalGap = 3.dp

private const val CardBorderAlpha = 0.5f
private const val BadgeBackgroundAlpha = 0.14f
private const val MinBarHeightFraction = 0.08f
private const val MaxBarHeightFraction = 1f
private const val MinLimitFraction = 0.05f
private const val MaxLimitFraction = 0.98f

private val BarShape = RoundedCornerShape(
    topStart = 8.dp,
    topEnd = 8.dp,
    bottomStart = 4.dp,
    bottomEnd = 4.dp,
)

/**
 * Stateless-карточка столбчатого графика расходов категории за последние 6 месяцев.
 *
 * Отображает заголовок секции, карточку с деталями выбранного месяца, интерактивные столбцы
 * и опциональную пунктирную линию лимита поверх области столбцов.
 *
 * @param bars Список данных по месяцам для отрисовки столбцов.
 * @param selectedIndex Индекс активного (выбранного) месяца в [bars].
 * @param onBarClick Колбэк выбора месяца, передающий индекс нажатого столбца.
 * @param modifier Внешний [Modifier] для всей секции (заголовок + карточка).
 * @param limitMinorUnits Лимит категории в минорных единицах для расчёта положения пунктирной линии.
 * @param limitText Отформатированный текст лимита для подписи рядом с пунктирной линией.
 */
@Composable
fun CategorySixMonthsBarChartCard(
    bars: List<SixMonthBarUi>,
    selectedIndex: Int,
    onBarClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    limitMinorUnits: Long? = null,
    limitText: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val activeBar = bars.getOrNull(selectedIndex)
    val maxValue = remember(bars, limitMinorUnits) {
        maxOf(
            bars.maxOfOrNull { it.amountMinorUnits } ?: 0L,
            limitMinorUnits ?: 0L,
            1L,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeader(
            title = stringResource(R.string.analytics_detail_six_months_title),
            subtitle = stringResource(R.string.analytics_detail_six_months_subtitle),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(CardCornerRadius),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = CardBorderAlpha)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (activeBar != null) {
                    ActiveMonthHeader(bar = activeBar)
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        bars.forEachIndexed { index, bar ->
                            MonthBarColumn(
                                bar = bar,
                                isSelected = index == selectedIndex,
                                maxValue = maxValue,
                                onClick = { onBarClick(index) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (
                        bars.isNotEmpty() &&
                        limitMinorUnits != null &&
                        limitMinorUnits > 0L &&
                        limitText != null
                    ) {
                        val limitFraction = (limitMinorUnits.toFloat() / maxValue.toFloat())
                            .coerceIn(MinLimitFraction, MaxLimitFraction)
                        LimitLineOverlay(
                            limitFraction = limitFraction,
                            limitTagText = stringResource(
                                R.string.analytics_detail_chart_limit_tag,
                                limitText,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(BarAreaHeight),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Заголовок секции над карточкой графика с основным названием слева и пояснением справа.
 *
 * @param title Основной заголовок секции.
 * @param subtitle Дополнительная подпись справа.
 * @param modifier Внешний [Modifier] для строки заголовка.
 */
@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Шапка карточки с деталями выбранного месяца: полное название, сумма и цветовой бейдж динамики.
 *
 * @param bar UI-модель активного месяца.
 * @param modifier Внешний [Modifier] для контейнера шапки.
 */
@Composable
private fun ActiveMonthHeader(
    bar: SixMonthBarUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors

    val (badgeBackground, badgeContentColor) = when (bar.badgeTone) {
        ChartDeltaTone.POSITIVE -> appColors.income.copy(alpha = BadgeBackgroundAlpha) to appColors.income
        ChartDeltaTone.NEGATIVE -> colors.error.copy(alpha = BadgeBackgroundAlpha) to colors.error
        ChartDeltaTone.NEUTRAL -> colors.surfaceVariant to colors.onSurfaceVariant
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = bar.fullLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bar.amountText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (bar.badgeText.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = badgeBackground,
            ) {
                Text(
                    text = bar.badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Интерактивная колонка одного месяца со столбцом пропорциональной высоты и краткой подписью снизу.
 *
 * Чтение анимируемых высоты и цвета отложено в фазы Layout и Draw, чтобы переключение месяцев
 * не вызывало лишних рекомпозиций на каждом кадре анимации.
 *
 * @param bar UI-модель данных месяца.
 * @param isSelected Признак того, что данный месяц выбран активным.
 * @param maxValue Максимальное опорное значение шкалы в минорных единицах (гарантированно >= 1).
 * @param onClick Колбэк выбора данного месяца.
 * @param modifier Внешний [Modifier] для колонки.
 */
@Composable
private fun MonthBarColumn(
    bar: SixMonthBarUi,
    isSelected: Boolean,
    maxValue: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isEmptyBar = bar.amountMinorUnits <= 0L

    val targetColor = when {
        isEmptyBar -> colors.surfaceVariant
        isSelected && bar.isOverLimit -> colors.error
        !isSelected && bar.isOverLimit -> colors.errorContainer
        isSelected -> colors.primary
        else -> colors.primaryContainer
    }
    val barColorState = animateColorAsState(
        targetValue = targetColor,
        label = "barColor",
    )

    val targetFraction = if (isEmptyBar) {
        0f
    } else {
        (bar.amountMinorUnits.toFloat() / maxValue.toFloat())
            .coerceIn(MinBarHeightFraction, MaxBarHeightFraction)
    }
    val animatedFractionState = animateFloatAsState(
        targetValue = targetFraction,
        label = "barFraction",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(BarColumnCornerRadius))
            .semantics(mergeDescendants = true) {
                contentDescription = "${bar.fullLabel}, ${bar.amountText}"
            }
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarAreaHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (isEmptyBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                        .height(EmptyBarHeight)
                        .clip(RoundedCornerShape(EmptyBarCornerRadius))
                        .drawBehind { drawRect(barColorState.value) },
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                        .layout { measurable, constraints ->
                            val targetHeight = (constraints.maxHeight * animatedFractionState.value)
                                .roundToInt()
                                .coerceIn(0, constraints.maxHeight)
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = targetHeight, maxHeight = targetHeight),
                            )
                            layout(placeable.width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .clip(BarShape)
                        .drawBehind { drawRect(barColorState.value) },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(LabelAreaHeight),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = bar.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Оверлей горизонтальной пунктирной линии лимита и её текстового тега поверх области столбцов.
 *
 * Подпись размещается справа над линией, а при нехватке вертикального пространства сверху
 * автоматически переносится под линию, чтобы не перекрывать пунктир.
 *
 * @param limitFraction Относительная высота линии лимита от нижней границы графика в диапазоне `(0f, 1f)`.
 * @param limitTagText Локализованный текст подписи лимита.
 * @param modifier Внешний [Modifier], задающий размеры области отрисовки.
 */
@Composable
private fun LimitLineOverlay(
    limitFraction: Float,
    limitTagText: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val warnColor = MaterialTheme.appColors.warn
    val density = LocalDensity.current
    val labelGapPx = with(density) { LimitTagVerticalGap.roundToPx() }
    val dashEffect = remember(density) {
        with(density) {
            PathEffect.dashPathEffect(
                intervals = floatArrayOf(LimitDashLength.toPx(), LimitDashGap.toPx()),
                phase = 0f,
            )
        }
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineY = size.height * (1f - limitFraction)
            drawLine(
                color = warnColor,
                start = Offset(0f, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = LimitLineStrokeWidth.toPx(),
                pathEffect = dashEffect,
            )
        }

        Layout(
            content = {
                Text(
                    text = limitTagText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = warnColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .background(
                            color = colors.surface,
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val tagPlaceable = measurables.first().measure(
                constraints.copy(minWidth = 0, minHeight = 0),
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                val lineY = (constraints.maxHeight * (1f - limitFraction)).roundToInt()
                val tagX = (constraints.maxWidth - tagPlaceable.width).coerceAtLeast(0)
                val aboveY = lineY - tagPlaceable.height - labelGapPx
                val tagY = if (aboveY >= 0) {
                    aboveY
                } else {
                    (lineY + labelGapPx).coerceAtMost(
                        (constraints.maxHeight - tagPlaceable.height).coerceAtLeast(0),
                    )
                }
                tagPlaceable.placeRelative(x = tagX, y = tagY)
            }
        }
    }
}

/**
 * Превью карточки графика в светлой теме с лимитом, превышением и нулевым месяцем.
 */
@Preview(
    name = "Light — with limit, over limit & zero bar",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun CategorySixMonthsBarChartCardLightPreview() {
    val sampleBars = listOf(
        SixMonthBarUi("дек", "Декабрь 2025", 14_200_00L, "14 200 ₽", false, "Базовый месяц", ChartDeltaTone.NEUTRAL),
        SixMonthBarUi("янв", "Январь 2026", 0L, "0 ₽", false, "Нет трат", ChartDeltaTone.NEUTRAL),
        SixMonthBarUi("фев", "Февраль 2026", 11_500_00L, "11 500 ₽", false, "-19% к дек", ChartDeltaTone.POSITIVE),
        SixMonthBarUi("мар", "Март 2026", 16_800_00L, "16 800 ₽", false, "+46% к фев", ChartDeltaTone.NEGATIVE),
        SixMonthBarUi("апр", "Апрель 2026", 15_400_00L, "15 400 ₽", false, "-8% к мар", ChartDeltaTone.POSITIVE),
        SixMonthBarUi("май", "Май 2026", 20_900_00L, "20 900 ₽", true, "Превышен лимит", ChartDeltaTone.NEGATIVE),
    )

    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategorySixMonthsBarChartCard(
                bars = sampleBars,
                selectedIndex = 5,
                onBarClick = {},
                limitMinorUnits = 18_000_00L,
                limitText = "18 000 ₽",
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

/**
 * Превью карточки графика в тёмной теме без установленного лимита.
 */
@Preview(
    name = "Dark — without limit",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CategorySixMonthsBarChartCardDarkPreview() {
    val sampleBars = listOf(
        SixMonthBarUi("дек", "Декабрь 2025", 8_900_00L, "8 900 ₽", false, "Базовый месяц", ChartDeltaTone.NEUTRAL),
        SixMonthBarUi("янв", "Январь 2026", 12_400_00L, "12 400 ₽", false, "+39% к дек", ChartDeltaTone.NEGATIVE),
        SixMonthBarUi("фев", "Февраль 2026", 10_100_00L, "10 100 ₽", false, "-19% к янв", ChartDeltaTone.POSITIVE),
        SixMonthBarUi("мар", "Март 2026", 13_600_00L, "13 600 ₽", false, "+35% к фев", ChartDeltaTone.NEGATIVE),
        SixMonthBarUi("апр", "Апрель 2026", 11_900_00L, "11 900 ₽", false, "-12% к мар", ChartDeltaTone.POSITIVE),
        SixMonthBarUi("май", "Май 2026", 9_450_00L, "9 450 ₽", false, "-21% к апр", ChartDeltaTone.POSITIVE),
    )

    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategorySixMonthsBarChartCard(
                bars = sampleBars,
                selectedIndex = 4,
                onBarClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}