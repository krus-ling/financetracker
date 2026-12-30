package com.example.financetracker.feature.analytics.presentation.dynamics

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.DynamicsChartBucket
import com.example.financetracker.feature.analytics.domain.DynamicsChartMode
import com.example.financetracker.feature.analytics.domain.DynamicsChartWindow
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.chartGestures
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.rememberChartDragMotion
import com.example.financetracker.feature.analytics.presentation.categorydetail.formatAxisLabel
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import java.time.LocalDate
import kotlin.math.roundToInt

private val DynamicsPlotHeight = 168.dp
private val DynamicsAxisWidth = 48.dp
private val DynamicsTickHeight = 28.dp
private const val DynamicsAxisIntervals = 4
private val PairedBarShape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
private val NetPosBarShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
private val NetNegBarShape = RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 6.dp, bottomEnd = 6.dp)

/**
 * Карточка интерактивного графика вкладки «Динамика».
 *
 * Поддерживает два режима без вертикального скачка высоты:
 * - [DynamicsChartMode.PAIRED]: парные столбцы «Доходы» и «Расходы».
 * - [DynamicsChartMode.NET]: двунаправленные столбцы разницы относительно нулевой линии.
 *
 * Масштаб переключается компактным выпадающим чипом или щипком двумя пальцами
 * (с переиспользованием [rememberChartDragMotion] и [Modifier.chartGestures]).
 */
@Composable
fun AnalyticsDynamicsChartCard(
    window: DynamicsChartWindow,
    highlightedBucketKey: Long?,
    hasTemporaryFocus: Boolean,
    maxDate: LocalDate,
    isBalanceHidden: Boolean,
    onModeSelected: (DynamicsChartMode) -> Unit,
    onScaleSelected: (CategoryChartScale) -> Unit,
    onZoom: (targetScale: CategoryChartScale, anchorFraction: Float) -> Unit,
    onPan: (stepDelta: Int) -> Unit,
    onBucketClick: (bucketKey: Long) -> Unit,
    onClearFocus: () -> Unit,
    onWindowTitleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val hiddenAmount = stringResource(R.string.analytics_hidden_amount)
    val yearFormat = stringResource(R.string.analytics_detail_year_format)
    val highlightedBucket = window.buckets.firstOrNull { it.key == highlightedBucketKey }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DynamicsControlsRow(
                mode = window.mode,
                scale = window.scale,
                onModeSelected = onModeSelected,
                onScaleSelected = onScaleSelected,
            )

            DynamicsWindowHeader(
                window = window,
                focusedBucket = highlightedBucket.takeIf { hasTemporaryFocus },
                maxDate = maxDate,
                yearFormat = yearFormat,
                isBalanceHidden = isBalanceHidden,
                hiddenAmount = hiddenAmount,
                onPan = onPan,
                onTitleClick = if (hasTemporaryFocus) onClearFocus else onWindowTitleClick,
            )

            DynamicsLegendRow(mode = window.mode)

            Row(modifier = Modifier.fillMaxWidth()) {
                DynamicsPlot(
                    window = window,
                    highlightedBucketKey = highlightedBucketKey,
                    maxDate = maxDate,
                    yearFormat = yearFormat,
                    isBalanceHidden = isBalanceHidden,
                    hiddenAmount = hiddenAmount,
                    onPan = onPan,
                    onZoom = onZoom,
                    onBucketClick = onBucketClick,
                    modifier = Modifier.weight(1f),
                )
                DynamicsYAxis(
                    window = window,
                    isBalanceHidden = isBalanceHidden,
                    hiddenAmount = hiddenAmount,
                )
            }
        }
    }
}

/** Верхняя строка управления фиксированной высоты: режим графика и выпадающий чип масштаба. */
@Composable
private fun DynamicsControlsRow(
    mode: DynamicsChartMode,
    scale: CategoryChartScale,
    onModeSelected: (DynamicsChartMode) -> Unit,
    onScaleSelected: (CategoryChartScale) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DynamicsModeToggle(
            mode = mode,
            onModeSelected = onModeSelected,
            modifier = Modifier.weight(1f),
        )
        DynamicsScaleDropdownChip(
            scale = scale,
            onScaleSelected = onScaleSelected,
        )
    }
}

/** Переключатель режимов `Доходы / Расходы` | `Разница` в одну фиксированную строку. */
@Composable
private fun DynamicsModeToggle(
    mode: DynamicsChartMode,
    onModeSelected: (DynamicsChartMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(36.dp)
            .background(colors.surfaceVariant, CircleShape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        DynamicsModePill(
            text = stringResource(R.string.analytics_dynamics_mode_paired),
            selected = mode == DynamicsChartMode.PAIRED,
            onClick = { onModeSelected(DynamicsChartMode.PAIRED) },
            modifier = Modifier.weight(1.35f),
        )
        DynamicsModePill(
            text = stringResource(R.string.analytics_dynamics_mode_net),
            selected = mode == DynamicsChartMode.NET,
            onClick = { onModeSelected(DynamicsChartMode.NET) },
            modifier = Modifier.weight(0.85f),
        )
    }
}

@Composable
private fun DynamicsModePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
    )
    val autoSize = remember(style.fontSize) {
        TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
    }
    val capsule = if (selected) {
        Modifier
            .shadow(1.dp, CircleShape)
            .background(colors.surface, CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(capsule)
            .clip(CircleShape)
            .minimumInteractiveComponentSize()
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = autoSize,
        )
    }
}

/** Компактный чип выбора масштаба с выпадающим меню (`По дням / По неделям / По месяцам / По годам`). */
@Composable
private fun DynamicsScaleDropdownChip(
    scale: CategoryChartScale,
    onScaleSelected: (CategoryChartScale) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            shape = CircleShape,
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(36.dp)
                .semantics {
                    // Краткое описание для скринридеров
                },
        ) {
            Row(
                modifier = Modifier.padding(start = 11.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(scaleLabelRes(scale)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(
                    painter = painterResource(AppIcons.ChevronDown),
                    contentDescription = stringResource(R.string.analytics_dynamics_scale_select_cd),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            CategoryChartScale.entries.forEach { entry ->
                val selected = entry == scale
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(scaleLabelRes(entry)),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.primary else colors.onSurface,
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                painter = painterResource(AppIcons.Check),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onScaleSelected(entry)
                    },
                )
            }
        }
    }
}

private fun scaleLabelRes(scale: CategoryChartScale): Int = when (scale) {
    CategoryChartScale.DAYS -> R.string.analytics_dynamics_scale_days
    CategoryChartScale.WEEKS -> R.string.analytics_dynamics_scale_weeks
    CategoryChartScale.MONTHS -> R.string.analytics_dynamics_scale_months
    CategoryChartScale.YEARS -> R.string.analytics_dynamics_scale_years
}

/** Шапка окна с кнопками прокрутки, заголовком окна или чипом временного фокуса. */
@Composable
private fun DynamicsWindowHeader(
    window: DynamicsChartWindow,
    focusedBucket: DynamicsChartBucket?,
    maxDate: LocalDate,
    yearFormat: String,
    isBalanceHidden: Boolean,
    hiddenAmount: String,
    onPan: (Int) -> Unit,
    onTitleClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { onPan(-window.scale.visibleCount) },
            enabled = window.canPanPrev,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                painter = painterResource(AppIcons.ChevronLeft),
                contentDescription = stringResource(R.string.analytics_detail_chart_previous_cd),
                tint = if (window.canPanPrev) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f),
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onTitleClick)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = if (focusedBucket == null) {
                formatDynamicsWindowTitle(window, maxDate, yearFormat)
            } else {
                formatDynamicsScopeTitle(
                    start = focusedBucket.startDate,
                    end = focusedBucket.endDate,
                    kind = when (window.scale) {
                        CategoryChartScale.DAYS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.DAY
                        CategoryChartScale.WEEKS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.WEEK
                        CategoryChartScale.MONTHS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.MONTH
                        CategoryChartScale.YEARS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.YEAR
                    },
                    maxDate = maxDate,
                    yearFormat = yearFormat,
                )
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (focusedBucket != null) {
                val net = focusedBucket.net
                Text(
                    text = formatDynamicsSignedMoney(net, isBalanceHidden, hiddenAmount),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        net.isPositive -> appColors.income
                        net.isNegative -> colors.error
                        else -> colors.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(
                    painter = painterResource(AppIcons.Close),
                    contentDescription = stringResource(R.string.analytics_dynamics_clear_focus_cd),
                    modifier = Modifier.size(16.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
        }

        IconButton(
            onClick = { onPan(window.scale.visibleCount) },
            enabled = window.canPanNext,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                painter = painterResource(AppIcons.ChevronRight),
                contentDescription = stringResource(R.string.analytics_detail_chart_next_cd),
                tint = if (window.canPanNext) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f),
            )
        }
    }
}

/** Однострочная легенда фиксированной высоты (0dp скачка при смене режима графика). */
@Composable
private fun DynamicsLegendRow(mode: DynamicsChartMode) {
    val appColors = MaterialTheme.appColors
    val errorColor = MaterialTheme.colorScheme.error
    val (firstLabel, secondLabel) = if (mode == DynamicsChartMode.PAIRED) {
        R.string.analytics_dynamics_legend_income to R.string.analytics_dynamics_legend_expense
    } else {
        R.string.analytics_dynamics_legend_surplus to R.string.analytics_dynamics_legend_deficit
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendDotItem(color = appColors.income, label = stringResource(firstLabel))
        LegendDotItem(color = errorColor, label = stringResource(secondLabel))
    }
}

@Composable
private fun LegendDotItem(
    color: androidx.compose.ui.graphics.Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Область построения сетки, буферных столбцов и обработки жестов pan/pinch. */
@Composable
private fun DynamicsPlot(
    window: DynamicsChartWindow,
    highlightedBucketKey: Long?,
    maxDate: LocalDate,
    yearFormat: String,
    isBalanceHidden: Boolean,
    hiddenAmount: String,
    onPan: (Int) -> Unit,
    onZoom: (CategoryChartScale, Float) -> Unit,
    onBucketClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val gridColor = colors.outlineVariant.copy(alpha = 0.55f)
    val zeroLineColor = colors.onSurfaceVariant.copy(alpha = 0.5f)
    val motion = rememberChartDragMotion(window)
    val hasHighlight = highlightedBucketKey != null
    val blockHorizontalPagerScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = Offset(available.x, 0f)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity = Velocity(available.x, 0f)
        }
    }

    Box(
        modifier = modifier
            .height(DynamicsPlotHeight + DynamicsTickHeight)
            .clipToBounds()
            .nestedScroll(blockHorizontalPagerScroll)
            .chartGestures(window, motion, onPan, onZoom),
    ) {
        Canvas(Modifier.fillMaxWidth().height(DynamicsPlotHeight)) {
            for (tick in 0..DynamicsAxisIntervals) {
                val y = size.height * tick / DynamicsAxisIntervals
                val isZeroLine = window.mode == DynamicsChartMode.NET && tick == DynamicsAxisIntervals / 2
                drawLine(
                    color = if (isZeroLine) zeroLineColor else gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = (if (isZeroLine) 1.5.dp else 1.dp).toPx(),
                )
            }
        }

        Layout(
            modifier = Modifier.fillMaxSize().selectableGroup(),
            content = {
                for (bucket in window.buckets) {
                    key(bucket.key) {
                        val isHighlighted = bucket.key == highlightedBucketKey
                        val accessibility = if (bucket.isInVisibleWindow) {
                            val title = formatDynamicsScopeTitle(
                                start = bucket.startDate,
                                end = bucket.endDate,
                                kind = when (window.scale) {
                                    CategoryChartScale.DAYS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.DAY
                                    CategoryChartScale.WEEKS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.WEEK
                                    CategoryChartScale.MONTHS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.MONTH
                                    CategoryChartScale.YEARS -> com.example.financetracker.feature.analytics.domain.InsightScopeKind.YEAR
                                },
                                maxDate = maxDate,
                                yearFormat = yearFormat,
                            )
                            stringResource(
                                R.string.analytics_dynamics_bucket_cd,
                                title,
                                formatMoneyText(bucket.income, isBalanceHidden, hiddenAmount),
                                formatMoneyText(bucket.expense, isBalanceHidden, hiddenAmount),
                                formatDynamicsSignedMoney(bucket.net, isBalanceHidden, hiddenAmount),
                            )
                        } else {
                            null
                        }

                        DynamicsBucketColumn(
                            bucket = bucket,
                            mode = window.mode,
                            scale = window.scale,
                            yAxisTop = window.yAxisTop,
                            yAxisHalfRange = window.yAxisHalfRange,
                            selected = isHighlighted,
                            dimmed = hasHighlight && !isHighlighted,
                            accessibility = accessibility,
                            onClick = { onBucketClick(bucket.key) },
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val slotWidth = constraints.maxWidth.toFloat() / window.scale.visibleCount
            val placeables = measurables.map {
                it.measure(Constraints.fixed(slotWidth.roundToInt(), constraints.maxHeight))
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                val drag = motion.slotsFor(window) * slotWidth
                placeables.forEachIndexed { index, placeable ->
                    val slot = window.buckets[index].key - window.windowStartKey
                    placeable.place((slot * slotWidth + drag).roundToInt(), 0)
                }
            }
        }
    }
}

@Composable
private fun DynamicsBucketColumn(
    bucket: DynamicsChartBucket,
    mode: DynamicsChartMode,
    scale: CategoryChartScale,
    yAxisTop: Money,
    yAxisHalfRange: Money,
    selected: Boolean,
    dimmed: Boolean,
    accessibility: String?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val alphaState = animateFloatAsState(targetValue = if (dimmed) 0.30f else 1f, label = "DynamicsBarAlpha")
    val isNegFocus = mode == DynamicsChartMode.NET && bucket.net.isNegative

    val selection = if (accessibility == null) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = accessibility }
    }

    Column(
        modifier = selection.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (mode == DynamicsChartMode.PAIRED) {
            val top = yAxisTop.minorUnits.coerceAtLeast(1L)
            val incomeFraction = (bucket.income.minorUnits.toFloat() / top.toFloat()).coerceIn(0f, 1f)
            val expenseFraction = (bucket.expense.minorUnits.toFloat() / top.toFloat()).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DynamicsPlotHeight)
                    .graphicsLayer { alpha = alphaState.value },
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Bottom,
            ) {
                val incHeight = if (bucket.income.isPositive) (DynamicsPlotHeight * incomeFraction).coerceAtLeast(3.dp) else 0.dp
                val expHeight = if (bucket.expense.isPositive) (DynamicsPlotHeight * expenseFraction).coerceAtLeast(3.dp) else 0.dp
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(incHeight)
                        .background(appColors.income, PairedBarShape),
                )
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(expHeight)
                        .background(colors.error, PairedBarShape),
                )
            }
        } else {
            val halfHeight = DynamicsPlotHeight / 2
            val halfRange = yAxisHalfRange.minorUnits.coerceAtLeast(1L)
            val net = bucket.net
            val fraction = (net.abs().minorUnits.toFloat() / halfRange.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DynamicsPlotHeight)
                    .graphicsLayer { alpha = alphaState.value },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(halfHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (net.isPositive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.50f)
                                .height((halfHeight * fraction).coerceAtLeast(3.dp))
                                .background(appColors.income, NetPosBarShape),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(halfHeight),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (net.isNegative) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.50f)
                                .height((halfHeight * fraction).coerceAtLeast(3.dp))
                                .background(colors.error, NetNegBarShape),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DynamicsTickHeight),
            contentAlignment = Alignment.Center,
        ) {
            val highlightModifier = if (selected) {
                Modifier.background(
                    color = if (isNegFocus) colors.errorContainer else colors.primaryContainer,
                    shape = CircleShape,
                )
            } else {
                Modifier
            }
            Text(
                text = formatDynamicsBucketTick(bucket, scale),
                modifier = highlightModifier
                    .padding(horizontal = 5.dp, vertical = 2.dp)
                    .clearAndSetSemantics {},
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    !selected -> colors.onSurfaceVariant
                    isNegFocus -> colors.onErrorContainer
                    else -> colors.onPrimaryContainer
                },
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Правая вертикальная ось Y, выровненная строго по 5 линиям сетки. */
@Composable
private fun DynamicsYAxis(
    window: DynamicsChartWindow,
    isBalanceHidden: Boolean,
    hiddenAmount: String,
) {
    val thousand = stringResource(R.string.analytics_detail_axis_thousand)
    val million = stringResource(R.string.analytics_detail_axis_million)
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val autoSize = remember(style.fontSize) {
        TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
    }
    val axisWidth = DynamicsAxisWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)

    val labels = remember(window.mode, window.yAxisTop, window.yAxisHalfRange, isBalanceHidden, hiddenAmount, thousand, million) {
        if (window.mode == DynamicsChartMode.PAIRED) {
            (DynamicsAxisIntervals downTo 0).map { tick ->
                val amount = Money((window.yAxisTop.minorUnits / DynamicsAxisIntervals) * tick)
                if (isBalanceHidden) hiddenAmount else formatAxisLabel(amount, thousand, million)
            }
        } else {
            val half = window.yAxisHalfRange.minorUnits
            listOf(half, half / 2, 0L, -half / 2, -half).map { minor ->
                if (isBalanceHidden) hiddenAmount else formatSignedAxisLabel(Money(minor), thousand, million)
            }
        }
    }

    Spacer(Modifier.width(4.dp))
    Layout(
        modifier = Modifier.width(axisWidth).height(DynamicsPlotHeight),
        content = {
            labels.forEach { text ->
                BasicText(
                    text = text,
                    style = style,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = autoSize,
                )
            }
        },
    ) { measurables, constraints ->
        val padding = 2.dp.roundToPx()
        val placeables = measurables.map {
            it.measure(Constraints(maxWidth = (constraints.maxWidth - padding).coerceAtLeast(0)))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, placeable ->
                val y = (index * constraints.maxHeight.toFloat() / DynamicsAxisIntervals).roundToInt()
                placeable.place(padding, y - placeable.height / 2)
            }
        }
    }
}

@Preview(name = "Динамика (парный) — светлая", widthDp = 360, locale = "ru")
@Preview(name = "Динамика (парный) — тёмная", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AnalyticsDynamicsChartPairedPreview() {
    DynamicsChartPreview(mode = DynamicsChartMode.PAIRED, hasTempFocus = false)
}

@Preview(name = "Динамика (разница) — светлая", widthDp = 360, locale = "ru")
@Preview(
    name = "Динамика (разница) — тёмная, 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AnalyticsDynamicsChartNetPreview() {
    DynamicsChartPreview(mode = DynamicsChartMode.NET, hasTempFocus = true)
}

@Composable
private fun DynamicsChartPreview(mode: DynamicsChartMode, hasTempFocus: Boolean) {
    val end = LocalDate.of(2026, 12, 25)
    val scale = CategoryChartScale.MONTHS
    val newest = CategoryChartEngine.bucketKey(end, scale)
    val first = newest - scale.visibleCount + 1
    val pairs = listOf(
        180_000L to 120_000L,
        195_000L to 145_000L,
        160_000L to 185_000L,
        210_000L to 110_000L,
        202_000L to 134_000L,
        95_000L to 114_200L,
    )
    val window = DynamicsChartWindow(
        scale = scale,
        mode = mode,
        windowStartKey = first,
        windowEndKey = newest,
        oldestEndKey = newest - 3,
        newestEndKey = newest,
        buckets = (first..newest).mapIndexed { idx, key ->
            val (inc, exp) = pairs[idx]
            DynamicsChartBucket(
                key = key,
                startDate = CategoryChartEngine.bucketStart(key, scale),
                endDate = CategoryChartEngine.bucketEnd(key, scale, end),
                income = Money.ofMajor(inc),
                expense = Money.ofMajor(exp),
                isInVisibleWindow = true,
            )
        },
        yAxisTop = Money.ofMajor(240_000L),
        yAxisHalfRange = Money.ofMajor(120_000L),
    )
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsDynamicsChartCard(
                window = window,
                highlightedBucketKey = newest,
                hasTemporaryFocus = hasTempFocus,
                maxDate = end,
                isBalanceHidden = false,
                onModeSelected = {},
                onScaleSelected = {},
                onZoom = { _, _ -> },
                onPan = {},
                onBucketClick = {},
                onClearFocus = {},
                onWindowTitleClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
