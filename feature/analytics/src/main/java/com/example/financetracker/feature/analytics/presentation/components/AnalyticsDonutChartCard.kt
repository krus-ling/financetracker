package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.CategoryPalette
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.model.DonutSegmentUi
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

private const val FullCircleDegrees = 360.0
private const val TopAngleDegrees = -90f

/**
 * Карточка с круговой диаграммой (пончиком) для отображения разбивки по категориям
 * (или другим сгруппированным данным).
 * 
 * Компонент рисует сегменты диаграммы с учетом доли каждого сектора, позволяет выбирать
 * сегмент по тапу, отображает сводную информацию в центре кольца и, опционально, кнопку
 * перехода к деталям по выбранной категории. 
 *
 * @param segments Список моделей сегментов для отрисовки дуг. Если список пуст, рисуется серое пустое кольцо.
 * @param centerTitle Заголовок в центре кольца (например, "Расходы за период"). Отображается, когда не выбран конкретный сегмент.
 * @param totalAmountText Суммарное значение всех сегментов, отображаемое в центре, когда не выбран конкретный сегмент.
 * @param subtitleText Подзаголовок в центре кольца (например, "7 категорий"), когда не выбран конкретный сегмент.
 * @param selectedSegmentId Идентификатор выбранного сектора, либо null, если ничего не выбрано.
 * @param onSegmentClick Колбэк при тапе по сектору. Возвращает `id` выбранного сектора или `null`, если клик снял выделение.
 * @param modifier Модификатор контейнера.
 * @param onCategoryDetailClick Колбэк при нажатии на кнопку-пилюлю перехода к деталям выбранной категории под диаграммой.
 */
@Composable
fun AnalyticsDonutChartCard(
    segments: List<DonutSegmentUi>,
    centerTitle: String,
    totalAmountText: String,
    subtitleText: String,
    selectedSegmentId: String?,
    onSegmentClick: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onCategoryDetailClick: ((String) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val arcs = remember(segments) { calculateDonutArcs(segments) }
    val selectedSegment = arcs.firstOrNull { it.segment.id == selectedSegmentId }?.segment
    val currentOnSegmentClick by rememberUpdatedState(onSegmentClick)

    val donutContentDescription = if (selectedSegment != null) {
        stringResource(
            R.string.analytics_donut_cd_selected,
            selectedSegment.name,
            selectedSegment.amountText,
            selectedSegment.percent,
        )
    } else {
        stringResource(R.string.analytics_donut_cd_summary, centerTitle, totalAmountText, subtitleText)
    }
    val clearSelectionLabel = stringResource(R.string.analytics_donut_action_clear)
    val segmentActionLabels = arcs.map { arc ->
        stringResource(
            R.string.analytics_donut_action_select,
            arc.segment.name,
            arc.segment.amountText,
            arc.segment.percent,
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 204.dp)
                    .aspectRatio(1f)
                    .semantics(mergeDescendants = true) {
                        contentDescription = donutContentDescription
                        if (arcs.isNotEmpty()) {
                            val actions = buildList {
                                arcs.forEachIndexed { index, arc ->
                                    val seg = arc.segment
                                    add(
                                        CustomAccessibilityAction(label = segmentActionLabels[index]) {
                                            currentOnSegmentClick(if (seg.id == selectedSegment?.id) null else seg.id)
                                            true
                                        },
                                    )
                                }
                                if (selectedSegment != null) {
                                    add(
                                        CustomAccessibilityAction(label = clearSelectionLabel) {
                                            currentOnSegmentClick(null)
                                            true
                                        },
                                    )
                                }
                            }
                            customActions = actions
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(segments, selectedSegmentId) {
                            detectTapGestures { point ->
                                if (arcs.isEmpty()) return@detectTapGestures

                                val diameter = minOf(size.width, size.height).toFloat()
                                val ring = DonutRing(diameter, 22.dp.toPx(), 28.dp.toPx())
                                val dx = point.x - size.width / 2f
                                val dy = point.y - size.height / 2f
                                val distance = hypot(dx, dy)
                                val touchSlop = minOf(4.dp.toPx(), diameter / 24f)

                                if (distance < ring.radius - ring.selectedStroke / 2f - touchSlop) {
                                    if (selectedSegment != null) currentOnSegmentClick(null)
                                    return@detectTapGestures
                                }

                                val angle = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) +
                                    90.0 + FullCircleDegrees) % FullCircleDegrees
                                val arc = arcs.firstOrNull { it.contains(angle) }
                                    ?: return@detectTapGestures
                                val isSelected = arc.segment.id == selectedSegment?.id
                                val radialTolerance = ring.strokeWidth(isSelected) / 2f + touchSlop

                                if (distance in (ring.radius - radialTolerance)..(ring.radius + radialTolerance)) {
                                    currentOnSegmentClick(if (isSelected) null else arc.segment.id)
                                }
                            }
                        },
                ) {
                    if (size.minDimension <= 0f) return@Canvas

                    val ring = DonutRing(size.minDimension, 22.dp.toPx(), 28.dp.toPx())
                    if (arcs.isEmpty()) {
                        drawCircle(
                            color = colors.surfaceVariant,
                            radius = ring.radius,
                            style = Stroke(width = ring.regularStroke),
                        )
                    } else {
                        val radius = ring.radius
                        val bounds = Size(radius * 2f, radius * 2f)
                        val topLeft = Offset(center.x - radius, center.y - radius)
                        arcs.forEach { arc ->
                            val isSelected = arc.segment.id == selectedSegment?.id
                            val segmentColor = arc.segment.color
                            val arcColor = if (selectedSegment == null || isSelected) {
                                segmentColor
                            } else {
                                segmentColor.copy(alpha = segmentColor.alpha * 0.35f)
                            }
                            drawArc(
                                color = arcColor,
                                startAngle = TopAngleDegrees + arc.startDegrees.toFloat(),
                                sweepAngle = arc.sweepDegrees.toFloat(),
                                useCenter = false,
                                topLeft = topLeft,
                                size = bounds,
                                style = Stroke(width = ring.strokeWidth(isSelected)),
                            )
                        }
                    }
                }
                DonutCenter(
                    title = selectedSegment?.name ?: centerTitle,
                    amount = selectedSegment?.amountText ?: totalAmountText,
                    subtitle = selectedSegment?.let {
                        stringResource(R.string.analytics_donut_percent_of_total, it.percent)
                    } ?: subtitleText,
                    modifier = Modifier.matchParentSize(),
                )
            }

            if (arcs.isNotEmpty()) {
                if (selectedSegment != null && onCategoryDetailClick != null) {
                    Surface(
                        onClick = { onCategoryDetailClick(selectedSegment.id) },
                        shape = CircleShape,
                        color = colors.primaryContainer.copy(alpha = 0.45f),
                        contentColor = colors.onPrimaryContainer,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.analytics_donut_detail_action, selectedSegment.name),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                painter = painterResource(AppIcons.ChevronRight),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.analytics_donut_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutCenter(title: String, amount: String, subtitle: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = typography.labelSmall.copy(
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    val amountStyle = typography.titleLarge.copy(
        color = colors.onSurface,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    val lines = listOf(title to labelStyle, amount to amountStyle, subtitle to labelStyle)

    SubcomposeLayout(modifier) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val ring = DonutRing(minOf(width, height).toFloat(), 22.dp.toPx(), 28.dp.toPx())
        val innerRadius = ring.radius - ring.selectedStroke / 2f - 3.dp.toPx()
        if (innerRadius <= 0f) return@SubcomposeLayout layout(width, height) {}
        val gap = 2.dp.roundToPx()

        fun measureRows(scale: Float): List<DonutTextRow> {
            val layouts = lines.map { (text, style) ->
                textMeasurer.measure(
                    text = text,
                    style = style.copy(
                        fontSize = style.fontSize * scale,
                        lineHeight = style.lineHeight * scale,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    density = this,
                    layoutDirection = layoutDirection,
                )
            }
            val stackHeight = layouts.sumOf { it.size.height } + gap * (layouts.size - 1)
            var top = (height - stackHeight) / 2
            return layouts.map { result ->
                val distance = maxOf(abs(top - height / 2f), abs(top + result.size.height - height / 2f))
                val row = DonutTextRow(
                    style = result.layoutInput.style,
                    top = top,
                    height = result.size.height,
                    maxWidth = donutChordWidth(innerRadius, distance),
                    textWidth = result.size.width,
                )
                top += result.size.height + gap
                row
            }
        }

        // Заголовок может сокращаться с многоточием. Сохраняем сумму и подзаголовок целиком при масштабировании.
        fun List<DonutTextRow>.fits(): Boolean =
            all { it.maxWidth > 0 } && drop(1).all { it.textWidth <= it.maxWidth }

        var rows = measureRows(scale = 1f)
        if (!rows.fits()) {
            var lower = 0.25f
            var upper = 1f
            rows = measureRows(lower)
            repeat(8) {
                val scale = (lower + upper) / 2f
                val candidate = measureRows(scale)
                if (candidate.fits()) {
                    lower = scale
                    rows = candidate
                } else {
                    upper = scale
                }
            }
        }

        val text = subcompose(Unit) {
            lines.forEachIndexed { index, (label, _) ->
                Text(
                    text = label,
                    style = rows[index].style,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val placeables = text.zip(rows).map { (measurable, row) ->
            measurable.measure(Constraints.fixed(width = row.maxWidth, height = row.height))
        }
        layout(width, height) {
            placeables.zip(rows).forEach { (placeable, row) ->
                placeable.placeRelative(x = (width - placeable.width) / 2, y = row.top)
            }
        }
    }
}

private data class DonutTextRow(
    val style: TextStyle,
    val top: Int,
    val height: Int,
    val maxWidth: Int,
    val textWidth: Int,
)

private fun donutChordWidth(radius: Float, distanceFromCenter: Float): Int =
    (2f * sqrt((radius * radius - distanceFromCenter * distanceFromCenter).coerceAtLeast(0f))).toInt()

private class DonutRing(diameter: Float, regularStrokePx: Float, selectedStrokePx: Float) {
    val radius = diameter * 0.375f
    private val strokeScale = minOf(1f, diameter / (4f * selectedStrokePx))
    val regularStroke = regularStrokePx * strokeScale
    val selectedStroke = selectedStrokePx * strokeScale

    fun strokeWidth(isSelected: Boolean): Float = if (isSelected) selectedStroke else regularStroke
}

private data class DonutArc(
    val segment: DonutSegmentUi,
    val startDegrees: Double,
    val sweepDegrees: Double,
) {
    fun contains(angle: Double): Boolean =
        angle >= startDegrees && angle < startDegrees + sweepDegrees
}

private fun calculateDonutArcs(segments: List<DonutSegmentUi>): List<DonutArc> {
    val visible = segments.filter { it.fraction.isFinite() && it.fraction > 0f }
    if (visible.isEmpty()) return emptyList()
    if (visible.size == 1) return listOf(DonutArc(visible.single(), 0.0, FullCircleDegrees))

    val total = visible.sumOf { it.fraction.toDouble() }
    // Резервируем небольшую дугу для очень тонких сегментов, затем вписываем все в один оборот.
    val minimumSpan = minOf(1.0, FullCircleDegrees / (4.0 * visible.size))
    val spans = visible.map { maxOf(minimumSpan, it.fraction / total * FullCircleDegrees) }
    val scale = FullCircleDegrees / spans.sum()
    var start = 0.0
    return visible.mapIndexed { index, segment ->
        val span = spans[index] * scale
        val gap = minOf(3.0, span / 4.0)
        DonutArc(segment, start, span - gap).also { start += span }
    }
}

@Preview(name = "Семь категорий — светлая", widthDp = 360)
@Composable
private fun AnalyticsDonutLightPreview() {
    AnalyticsDonutPreview(darkTheme = false, segments = previewDonutSegments())
}

@Preview(name = "Выбранный сектор — тёмная, интерактивный", widthDp = 360)
@Preview(name = "Длинная категория — крупный шрифт", widthDp = 250, fontScale = 1.5f)
@Composable
private fun AnalyticsDonutSelectedPreview() {
    AnalyticsDonutPreview(darkTheme = true, segments = previewDonutSegments(), selectedId = "cafe")
}

@Preview(name = "Длинное название и большая сумма", widthDp = 250, fontScale = 2f)
@Composable
private fun AnalyticsDonutLargeAmountPreview() {
    val segment = DonutSegmentUi(
        id = "travel",
        name = "Путешествия и междугородние поездки",
        amountText = "1 250 000 ₽",
        percent = 100,
        fraction = 1f,
        color = CategoryPalette[2],
    )
    AnalyticsDonutPreview(
        darkTheme = false,
        segments = listOf(segment),
        selectedId = segment.id,
        totalAmountText = segment.amountText,
        subtitleText = "1 категория",
    )
}

@Preview(name = "Пустое кольцо", widthDp = 360)
@Composable
private fun AnalyticsDonutEmptyPreview() {
    AnalyticsDonutPreview(darkTheme = false, segments = emptyList())
}

@Composable
private fun AnalyticsDonutPreview(
    darkTheme: Boolean,
    segments: List<DonutSegmentUi>,
    selectedId: String? = null,
    totalAmountText: String = if (segments.isEmpty()) "0 ₽" else "69 830 ₽",
    subtitleText: String = if (segments.isEmpty()) "Нет категорий" else "7 категорий",
) {
    var selected by remember(selectedId) { mutableStateOf(selectedId) }
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsDonutChartCard(
                segments = segments,
                centerTitle = "Расходы за период",
                totalAmountText = totalAmountText,
                subtitleText = subtitleText,
                selectedSegmentId = selected,
                onSegmentClick = { selected = it },
                modifier = Modifier.padding(16.dp),
                onCategoryDetailClick = {},
            )
        }
    }
}

private fun previewDonutSegments(): List<DonutSegmentUi> = listOf(
    DonutSegmentUi("housing", "Жильё", "32 000 ₽", 46, 0.46f, CategoryPalette[3]),
    DonutSegmentUi("groceries", "Продукты", "20 900 ₽", 30, 0.30f, CategoryPalette[0]),
    DonutSegmentUi("cafe", "Кафе и рестораны", "8 450 ₽", 12, 0.12f, CategoryPalette[1]),
    DonutSegmentUi("fun", "Развлечения", "3 600 ₽", 5, 0.05f, CategoryPalette[7]),
    DonutSegmentUi("transport", "Транспорт", "2 340 ₽", 3, 0.03f, CategoryPalette[2]),
    DonutSegmentUi("health", "Здоровье", "1 890 ₽", 3, 0.03f, CategoryPalette[4]),
    DonutSegmentUi("comms", "Связь и интернет", "650 ₽", 1, 0.01f, CategoryPalette[5]),
)
