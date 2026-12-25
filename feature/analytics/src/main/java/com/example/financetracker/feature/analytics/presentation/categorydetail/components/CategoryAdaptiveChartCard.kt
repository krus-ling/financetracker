package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.ChartBucket
import com.example.financetracker.feature.analytics.domain.ChartWindowData
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatAxisLabel
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatBucketTick
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatBucketTitle
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatChartWindowTitle
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import java.time.LocalDate
import kotlin.math.roundToInt

private val PlotHeight = 168.dp
private val AxisWidth = 48.dp
private val TickHeight = 28.dp
private const val AxisIntervals = 4

/**
 * Показывает окно графика категории с выбором масштаба, прокруткой и фокусом на столбце.
 *
 * @param window Текущее окно вместе с осью Y и буферными столбцами.
 * @param focusedBucketKey Ключ выбранного видимого столбца или `null`.
 * @param periodEnd Правая календарная граница графика.
 * @param isBalanceHidden Маскирует денежные значения в подписях и описаниях для TalkBack.
 * @param onSelectScale Меняет масштаб по нажатию на переключатель.
 * @param onZoom Меняет масштаб щипком с якорем от 0 до 1 по ширине графика.
 * @param onPan Сдвигает окно на указанное число столбцов.
 * @param onToggleBarFocus Выбирает столбец или снимает фокус при повторном нажатии.
 * @param onClearFocus Сбрасывает фокус из шапки.
 * @param onWindowTitleClick Открывает сведения о текущем окне без фокуса.
 * @param modifier Модификатор карточки.
 * @param limitMinorUnits Положение линии месячного лимита в копейках.
 * @param limitText Отформатированная подпись месячного лимита.
 */
@Composable
fun CategoryAdaptiveChartCard(
    window: ChartWindowData,
    focusedBucketKey: Long?,
    periodEnd: LocalDate,
    isBalanceHidden: Boolean,
    onSelectScale: (CategoryChartScale) -> Unit,
    onZoom: (targetScale: CategoryChartScale, anchorFraction: Float) -> Unit,
    onPan: (stepDelta: Int) -> Unit,
    onToggleBarFocus: (bucketKey: Long) -> Unit,
    onClearFocus: () -> Unit,
    onWindowTitleClick: () -> Unit,
    modifier: Modifier = Modifier,
    limitMinorUnits: Long? = null,
    limitText: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val focused = window.buckets.firstOrNull { it.isInVisibleWindow && it.key == focusedBucketKey }
    val limit = limitMinorUnits?.takeIf { window.showLimitLine && limitText != null }
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val yearFormat = stringResource(R.string.analytics_detail_year_format)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChartScaleSelector(window.scale, onSelectScale)
            ChartWindowHeader(
                window = window,
                focused = focused,
                periodEnd = periodEnd,
                yearFormat = yearFormat,
                isBalanceHidden = isBalanceHidden,
                hiddenAmount = hiddenAmount,
                onPan = onPan,
                onTitleClick = if (focused == null) onWindowTitleClick else onClearFocus,
            )
            Row(Modifier.fillMaxWidth()) {
                ChartPlot(
                    window = window,
                    focused = focused,
                    periodEnd = periodEnd,
                    yearFormat = yearFormat,
                    limit = limit,
                    limitLabelText = if (limit != null && limitText != null) {
                        if (isBalanceHidden) hiddenAmount else limitText
                    } else {
                        null
                    },
                    isBalanceHidden = isBalanceHidden,
                    hiddenAmount = hiddenAmount,
                    onPan = onPan,
                    onZoom = onZoom,
                    onToggleBarFocus = onToggleBarFocus,
                    modifier = Modifier.weight(1f),
                )
                ChartYAxis(window.yAxisTop, isBalanceHidden, hiddenAmount)
            }
        }
    }
}

/** Перемещает индикатор по четырём равным вкладкам масштаба. */
@Composable
private fun ChartScaleSelector(scale: CategoryChartScale, onSelectScale: (CategoryChartScale) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val indicator = animateFloatAsState(scale.ordinal.toFloat(), label = "Chart scale")
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1

    Surface(shape = CircleShape, color = colors.surfaceVariant) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(3.dp)) {
            val indicatorWidth = maxWidth / CategoryChartScale.entries.size
            Box(
                Modifier.matchParentSize(),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .width(indicatorWidth)
                        .fillMaxSize()
                        .graphicsLayer { translationX = indicator.value * indicatorWidth.toPx() * direction }
                        .background(colors.primaryContainer, CircleShape),
                )
            }
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                for (entry in CategoryChartScale.entries) {
                    val selected = entry == scale
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .selectable(selected, role = Role.Tab, onClick = { onSelectScale(entry) })
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                when (entry) {
                                    CategoryChartScale.DAYS -> R.string.analytics_detail_scale_days
                                    CategoryChartScale.WEEKS -> R.string.analytics_detail_scale_weeks
                                    CategoryChartScale.MONTHS -> R.string.analytics_detail_scale_months
                                    CategoryChartScale.YEARS -> R.string.analytics_detail_scale_years
                                },
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Показывает диапазон окна или сумму выбранного столбца между кнопками прокрутки. */
@Composable
private fun ChartWindowHeader(
    window: ChartWindowData,
    focused: ChartBucket?,
    periodEnd: LocalDate,
    yearFormat: String,
    isBalanceHidden: Boolean,
    hiddenAmount: String,
    onPan: (Int) -> Unit,
    onTitleClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onPan(-window.scale.visibleCount) }, enabled = window.canPanPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.analytics_detail_chart_previous_cd))
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onTitleClick)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = if (focused == null) {
                formatChartWindowTitle(window, periodEnd, yearFormat)
            } else {
                formatBucketTitle(focused, window.scale, periodEnd, yearFormat)
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (focused != null) {
                Text(
                    text = formatMoneyText(focused.amount, isBalanceHidden, hiddenAmount),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (focused.isOverLimit) colors.error else colors.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.analytics_detail_chart_clear_focus_cd),
                    modifier = Modifier.size(14.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { onPan(window.scale.visibleCount) }, enabled = window.canPanNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.analytics_detail_chart_next_cd))
        }
    }
}

/** Рисует сетку, буферные столбцы и линию лимита внутри области прокрутки. */
@Composable
private fun ChartPlot(
    window: ChartWindowData,
    focused: ChartBucket?,
    periodEnd: LocalDate,
    yearFormat: String,
    limit: Long?,
    limitLabelText: String?,
    isBalanceHidden: Boolean,
    hiddenAmount: String,
    onPan: (Int) -> Unit,
    onZoom: (CategoryChartScale, Float) -> Unit,
    onToggleBarFocus: (Long) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val grid = colors.outlineVariant.copy(alpha = 0.55f)
    val limitColor = MaterialTheme.appColors.warn
    val motion = rememberChartDragMotion(window)
    val top = window.yAxisTop.minorUnits.coerceAtLeast(1L)

    Box(
        modifier
            .height(PlotHeight + TickHeight)
            .clipToBounds()
            .chartGestures(window, motion, onPan, onZoom),
    ) {
        Canvas(Modifier.fillMaxWidth().height(PlotHeight)) {
            for (tick in 0..AxisIntervals) {
                val y = size.height * tick / AxisIntervals
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
        }
        Layout(
            modifier = Modifier.fillMaxSize().selectableGroup(),
            content = {
                for (bucket in window.buckets) {
                    key(bucket.key) {
                        val accessibility = if (bucket.isInVisibleWindow) {
                            val label = stringResource(
                                R.string.analytics_detail_chart_selected_bucket_cd,
                                formatBucketTitle(bucket, window.scale, periodEnd, yearFormat),
                                formatMoneyText(bucket.amount, isBalanceHidden, hiddenAmount),
                            )
                            if (bucket.isOverLimit) {
                                stringResource(
                                    R.string.analytics_detail_chart_over_limit_bucket_cd,
                                    label,
                                )
                            } else {
                                label
                            }
                        } else {
                            null
                        }
                        ChartBar(
                            bucket = bucket,
                            scale = window.scale,
                            fraction = (bucket.amount.minorUnits.toDouble() / top).coerceIn(0.0, 1.0).toFloat(),
                            selected = focused?.key == bucket.key,
                            contextHasFocus = focused != null,
                            accessibility = accessibility,
                            onClick = { onToggleBarFocus(bucket.key) },
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val slotWidth = constraints.maxWidth.toFloat() / window.scale.visibleCount
            val placeables = measurables.map { it.measure(Constraints.fixed(slotWidth.roundToInt(), constraints.maxHeight)) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                val drag = motion.slotsFor(window) * slotWidth
                placeables.forEachIndexed { index, placeable ->
                    val slot = window.buckets[index].key - window.windowStartKey
                    placeable.place((slot * slotWidth + drag).roundToInt(), 0)
                }
            }
        }
        if (limit != null && limitLabelText != null) {
            val fraction = (limit.toDouble() / top).coerceIn(0.0, 1.0).toFloat()
            val labelGapPx = with(LocalDensity.current) { 3.dp.roundToPx() }
            val tagText = stringResource(R.string.analytics_detail_chart_limit_tag, limitLabelText)
            Box(Modifier.fillMaxWidth().height(PlotHeight)) {
                Canvas(Modifier.fillMaxSize()) {
                    val y = size.height * (1f - fraction)
                    drawLine(
                        color = limitColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                    )
                }
                Layout(
                    modifier = Modifier.fillMaxSize(),
                    content = {
                        Text(
                            text = tagText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = limitColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .background(
                                    color = colors.surface.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(4.dp),
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    },
                ) { measurables, constraints ->
                    val tagPlaceable = measurables.first().measure(
                        constraints.copy(minWidth = 0, minHeight = 0),
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val lineY = (constraints.maxHeight * (1f - fraction)).roundToInt()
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
    }
}

/** Отрисовывает столбец и раскрывает выбор и полную подпись только для видимых дат. */
@Composable
private fun ChartBar(
    bucket: ChartBucket,
    scale: CategoryChartScale,
    fraction: Float,
    selected: Boolean,
    contextHasFocus: Boolean,
    accessibility: String?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fill = when {
        bucket.amount.isZero -> colors.surfaceVariant
        bucket.isOverLimit -> if (contextHasFocus && !selected) colors.errorContainer else colors.error
        contextHasFocus && !selected -> colors.primaryContainer
        else -> colors.primary
    }
    val selection = if (accessibility == null) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = accessibility }
    }

    Column(selection.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.fillMaxWidth().height(PlotHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val barHeight = if (bucket.amount.isZero) 4.dp else (PlotHeight * fraction).coerceAtLeast(1.dp)
            Box(
                Modifier
                    .fillMaxWidth(0.58f)
                    .height(barHeight)
                    .background(fill, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)),
            )
        }
        Box(Modifier.fillMaxWidth().height(TickHeight), contentAlignment = Alignment.Center) {
            val highlight = if (selected) {
                Modifier.background(
                    if (bucket.isOverLimit) colors.errorContainer else colors.primaryContainer,
                    CircleShape,
                )
            } else {
                Modifier
            }
            Text(
                text = formatBucketTick(bucket, scale),
                modifier = highlight.padding(horizontal = 4.dp, vertical = 2.dp).clearAndSetSemantics {},
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    !selected -> colors.onSurfaceVariant
                    bucket.isOverLimit -> colors.onErrorContainer
                    else -> colors.onPrimaryContainer
                },
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Выравнивает центр каждой подписи по уровню соответствующей линии сетки. */
@Composable
private fun ChartYAxis(top: Money, isBalanceHidden: Boolean, hiddenAmount: String) {
    val thousand = stringResource(R.string.analytics_detail_axis_thousand)
    val million = stringResource(R.string.analytics_detail_axis_million)
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val autoSize = remember(style.fontSize) {
        TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
    }
    val axisWidth = AxisWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Layout(
        modifier = Modifier.width(axisWidth).height(PlotHeight),
        content = {
            for (tick in AxisIntervals downTo 0) {
                val amount = Money((top.minorUnits / AxisIntervals) * tick)
                BasicText(
                    text = if (isBalanceHidden) hiddenAmount else formatAxisLabel(amount, thousand, million),
                    style = style,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = autoSize,
                )
            }
        },
    ) { measurables, constraints ->
        val padding = 3.dp.roundToPx()
        val placeables = measurables.map { it.measure(Constraints(maxWidth = (constraints.maxWidth - padding).coerceAtLeast(0))) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, placeable ->
                val y = (index * constraints.maxHeight.toFloat() / AxisIntervals).roundToInt()
                placeable.place(padding, y - placeable.height / 2)
            }
        }
    }
}

@Preview(name = "Месяцы с лимитом — светлая", widthDp = 360)
@Preview(name = "Месяцы с лимитом — тёмная", widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CategoryAdaptiveChartMonthsPreview() {
    CategoryAdaptiveChartPreview(CategoryChartScale.MONTHS)
}

@Preview(name = "Дни без лимита — светлая", widthDp = 360)
@Preview(
    name = "Дни без лимита — тёмная",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CategoryAdaptiveChartDaysPreview() {
    CategoryAdaptiveChartPreview(CategoryChartScale.DAYS)
}

@Composable
private fun CategoryAdaptiveChartPreview(scale: CategoryChartScale) {
    val end = LocalDate.of(2026, 12, 21)
    val newest = CategoryChartEngine.bucketKey(end, scale)
    val first = newest - scale.visibleCount + 1
    val monthly = scale == CategoryChartScale.MONTHS
    val samples = if (monthly) listOf(14_500L, 0, 24_000, 32_000, 21_500, 35_800)
    else listOf(0L, 350, 700, 250, 1_500, 500, 1_100)
    val window = ChartWindowData(
        scale = scale,
        windowStartKey = first,
        windowEndKey = newest,
        oldestEndKey = newest - scale.visibleCount,
        newestEndKey = newest,
        buckets = ((first - scale.visibleCount)..newest).map { key ->
            val amount = Money.ofMajor(samples.getOrNull((key - first).toInt()) ?: 800)
            ChartBucket(
                key = key,
                startDate = CategoryChartEngine.bucketStart(key, scale),
                endDate = CategoryChartEngine.bucketEnd(key, scale, end),
                amount = amount,
                isOverLimit = monthly && amount > Money.ofMajor(25_000),
                isInVisibleWindow = key >= first,
            )
        },
        yAxisTop = Money.ofMajor(if (monthly) 40_000L else 1_600L),
        showLimitLine = monthly,
    )

    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategoryAdaptiveChartCard(
                window = window,
                focusedBucketKey = (newest - 2).takeIf { monthly },
                periodEnd = end,
                isBalanceHidden = false,
                onSelectScale = {},
                onZoom = { _, _ -> },
                onPan = {},
                onToggleBarFocus = {},
                onClearFocus = {},
                onWindowTitleClick = {},
                modifier = Modifier.padding(16.dp),
                limitMinorUnits = 2_500_000L.takeIf { monthly },
                limitText = "25 000 ₽".takeIf { monthly },
            )
        }
    }
}
