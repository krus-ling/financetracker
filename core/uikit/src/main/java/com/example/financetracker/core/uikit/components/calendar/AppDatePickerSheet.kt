package com.example.financetracker.core.uikit.components.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val RuLocale: Locale = Locale.forLanguageTag("ru")
private const val CalendarRows = 6
private const val DaysInWeek = 7
private val CalendarBodyHeight = 308.dp
private val DefaultMinMonth: YearMonth = YearMonth.of(1970, 1)
private val DefaultMaxMonth: YearMonth = YearMonth.of(2100, 12)

/**
 * Нижний плавающий календарь выбора одной даты в стиле Samsung One UI 9.
 *
 * Тап по доступному дню сразу применяет выбор и закрывает календарь.
 * Тап по заголовку месяца/года переключает компактный выбор месяца и года.
 */
@Composable
fun AppDatePickerSheet(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = LocalDate.now(),
    today: LocalDate = LocalDate.now(),
) {
    var displayedMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    var isPickingYearMonth by remember { mutableStateOf(false) }

    CalendarSheetDialog(
        onDismiss = onDismiss,
        modifier = modifier,
    ) {
        CalendarSheetContent(
            displayedMonth = displayedMonth,
            onMonthChange = { displayedMonth = it },
            isPickingYearMonth = isPickingYearMonth,
            onToggleYearMonth = { isPickingYearMonth = !isPickingYearMonth },
            selectedDate = selectedDate,
            rangeStart = null,
            rangeEnd = null,
            minDate = minDate,
            maxDate = maxDate,
            today = today,
            onDayClick = { date ->
                onDateSelected(date)
                onDismiss()
            },
            headerCaption = null,
            footer = {
                QuickDateChipsRow(
                    selectedDate = selectedDate,
                    today = today,
                    minDate = minDate,
                    maxDate = maxDate,
                    onDateClick = { date ->
                        onDateSelected(date)
                        onDismiss()
                    },
                )
            },
        )
    }
}

/**
 * Нижний плавающий календарь выбора диапазона дат в стиле Samsung One UI 9.
 *
 * Первый тап задаёт дату начала, второй — дату окончания (с автоматической нормализацией порядка).
 */
@Composable
fun AppDateRangePickerSheet(
    initialStartDate: LocalDate,
    initialEndDate: LocalDate,
    onConfirm: (start: LocalDate, end: LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = LocalDate.now(),
    today: LocalDate = LocalDate.now(),
) {
    var rangeStart by remember(initialStartDate, initialEndDate) { mutableStateOf<LocalDate?>(initialStartDate) }
    var rangeEnd by remember(initialStartDate, initialEndDate) { mutableStateOf<LocalDate?>(initialEndDate) }
    var displayedMonth by remember(initialEndDate) { mutableStateOf(YearMonth.from(initialEndDate)) }
    var isPickingYearMonth by remember { mutableStateOf(false) }

    val rangeCaption = when {
        rangeStart == null -> stringResource(R.string.calendar_range_select_start)
        rangeEnd == null -> "${formatShortDay(rangeStart!!)} — ${stringResource(R.string.calendar_range_select_end)}"
        rangeStart == rangeEnd -> formatShortDay(rangeStart!!)
        else -> "${formatShortDay(rangeStart!!)} — ${formatShortDay(rangeEnd!!)}"
    }

    CalendarSheetDialog(
        onDismiss = onDismiss,
        modifier = modifier,
    ) {
        CalendarSheetContent(
            displayedMonth = displayedMonth,
            onMonthChange = { displayedMonth = it },
            isPickingYearMonth = isPickingYearMonth,
            onToggleYearMonth = { isPickingYearMonth = !isPickingYearMonth },
            selectedDate = null,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            minDate = minDate,
            maxDate = maxDate,
            today = today,
            onDayClick = { date ->
                val start = rangeStart
                if (start == null || rangeEnd != null) {
                    rangeStart = date
                    rangeEnd = null
                } else if (date.isBefore(start)) {
                    rangeStart = date
                    rangeEnd = start
                } else {
                    rangeEnd = date
                }
            },
            headerCaption = rangeCaption,
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppSecondaryButton(
                        text = stringResource(R.string.calendar_cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    AppPrimaryButton(
                        text = stringResource(R.string.calendar_apply),
                        onClick = {
                            val start = rangeStart ?: return@AppPrimaryButton
                            val end = rangeEnd ?: start
                            onConfirm(start, end)
                        },
                        enabled = rangeStart != null,
                        modifier = Modifier.weight(1.3f),
                    )
                }
            },
        )
    }
}

@Composable
private fun CalendarSheetDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(28.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f)),
                shadowElevation = 12.dp,
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CalendarSheetContent(
    displayedMonth: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    isPickingYearMonth: Boolean,
    onToggleYearMonth: () -> Unit,
    selectedDate: LocalDate?,
    rangeStart: LocalDate?,
    rangeEnd: LocalDate?,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit,
    headerCaption: String?,
    footer: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val coroutineScope = rememberCoroutineScope()

    val minMonth = remember(minDate) { minDate?.let(YearMonth::from) ?: DefaultMinMonth }
    val maxMonth = remember(maxDate) {
        val candidate = maxDate?.let(YearMonth::from) ?: DefaultMaxMonth
        if (candidate.isBefore(minMonth)) minMonth else candidate
    }
    val totalMonths = remember(minMonth, maxMonth) {
        (ChronoUnit.MONTHS.between(minMonth, maxMonth).toInt() + 1).coerceAtLeast(1)
    }

    fun monthToPage(month: YearMonth): Int =
        ChronoUnit.MONTHS.between(minMonth, month).toInt().coerceIn(0, totalMonths - 1)

    fun pageToMonth(page: Int): YearMonth =
        minMonth.plusMonths(page.coerceIn(0, totalMonths - 1).toLong())

    val clampedDisplayedMonth = displayedMonth.coerceIn(minMonth, maxMonth)
    val currentDisplayedMonth by rememberUpdatedState(displayedMonth)
    val pagerState = key(isPickingYearMonth, minMonth, maxMonth) {
        rememberPagerState(
            initialPage = monthToPage(clampedDisplayedMonth),
            pageCount = { totalMonths },
        )
    }

    val activePagerMonth by remember(pagerState, minMonth, totalMonths) {
        derivedStateOf { pageToMonth(pagerState.currentPage) }
    }
    val headerMonth = if (isPickingYearMonth) clampedDisplayedMonth else activePagerMonth

    LaunchedEffect(pagerState, minMonth, maxMonth) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val pageMonth = pageToMonth(page)
                if (pageMonth != currentDisplayedMonth) {
                    onMonthChange(pageMonth)
                }
            }
    }

    LaunchedEffect(displayedMonth, isPickingYearMonth, minMonth, maxMonth) {
        val targetPage = monthToPage(displayedMonth.coerceIn(minMonth, maxMonth))
        if (!pagerState.isScrollInProgress && pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
    }

    val canGoPrev by remember(pagerState) {
        derivedStateOf { pagerState.targetPage > 0 }
    }
    val canGoNext by remember(pagerState, totalMonths) {
        derivedStateOf { pagerState.targetPage < totalMonths - 1 }
    }
    val canGoPrevYear = minDate == null || clampedDisplayedMonth.minusYears(1).atEndOfMonth() >= minDate
    val canGoNextYear = maxDate == null || clampedDisplayedMonth.plusYears(1).atDay(1) <= maxDate
    val prevEnabled = if (isPickingYearMonth) canGoPrevYear else canGoPrev
    val nextEnabled = if (isPickingYearMonth) canGoNextYear else canGoNext

    Column(modifier = Modifier.fillMaxWidth()) {
        if (headerCaption != null) {
            Text(
                text = headerCaption,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = appColors.primaryAccent,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Шапка месяца: стрелка назад | «декабрь 2026 г.» | стрелка вперёд
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = {
                    if (isPickingYearMonth) {
                        onMonthChange(clampedDisplayedMonth.minusYears(1).coerceIn(minMonth, maxMonth))
                    } else {
                        val targetPage = (pagerState.targetPage - 1).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                    }
                },
                enabled = prevEnabled,
            ) {
                Icon(
                    painter = painterResource(AppIcons.ChevronLeft),
                    contentDescription = stringResource(R.string.calendar_prev_month_cd),
                    tint = colors.onSurface.copy(alpha = if (prevEnabled) 1f else 0.28f),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            if (!isPickingYearMonth) {
                                val targetMonth = pageToMonth(pagerState.targetPage)
                                if (targetMonth != displayedMonth) {
                                    onMonthChange(targetMonth)
                                }
                            }
                            onToggleYearMonth()
                        },
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isPickingYearMonth) {
                        stringResource(R.string.calendar_year_suffix, headerMonth.year)
                    } else {
                        stringResource(
                            R.string.calendar_month_year_format,
                            headerMonth.month.getDisplayName(TextStyle.FULL_STANDALONE, RuLocale)
                                .lowercase(RuLocale),
                            headerMonth.year,
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = {
                    if (isPickingYearMonth) {
                        onMonthChange(clampedDisplayedMonth.plusYears(1).coerceIn(minMonth, maxMonth))
                    } else {
                        val targetPage = (pagerState.targetPage + 1).coerceAtMost(totalMonths - 1)
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                    }
                },
                enabled = nextEnabled,
            ) {
                Icon(
                    painter = painterResource(AppIcons.ChevronRight),
                    contentDescription = stringResource(R.string.calendar_next_month_cd),
                    tint = colors.onSurface.copy(alpha = if (nextEnabled) 1f else 0.28f),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CalendarBodyHeight),
        ) {
            AnimatedContent(
                targetState = isPickingYearMonth,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 75)) togetherWith
                        fadeOut(animationSpec = tween(durationMillis = 75)))
                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                },
                modifier = Modifier.fillMaxSize(),
                label = "calendarModeSwitch",
            ) { pickingMonth ->
                if (pickingMonth) {
                    MonthPickerGrid(
                        displayedMonth = clampedDisplayedMonth,
                        minDate = minDate,
                        maxDate = maxDate,
                        onMonthSelected = { month ->
                            onMonthChange(YearMonth.of(clampedDisplayedMonth.year, month).coerceIn(minMonth, maxMonth))
                            onToggleYearMonth()
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        WeekdayHeaderRow()
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                            beyondViewportPageCount = 1,
                            pageSpacing = 20.dp,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = pagerState,
                                snapPositionalThreshold = 0.25f,
                            ),
                            key = { page -> page },
                        ) { page ->
                            MonthDaysGrid(
                                displayedMonth = pageToMonth(page),
                                selectedDate = selectedDate,
                                rangeStart = rangeStart,
                                rangeEnd = rangeEnd,
                                minDate = minDate,
                                maxDate = maxDate,
                                today = today,
                                onDayClick = onDayClick,
                            )
                        }
                    }
                }
            }
        }

        footer()
    }
}

@Composable
private fun WeekdayHeaderRow() {
    val colors = MaterialTheme.colorScheme
    val labels = listOf(
        R.string.calendar_weekday_mon,
        R.string.calendar_weekday_tue,
        R.string.calendar_weekday_wed,
        R.string.calendar_weekday_thu,
        R.string.calendar_weekday_fri,
        R.string.calendar_weekday_sat,
        R.string.calendar_weekday_sun,
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, labelRes ->
            Text(
                text = stringResource(labelRes),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (index == 6) colors.error else colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MonthDaysGrid(
    displayedMonth: YearMonth,
    selectedDate: LocalDate?,
    rangeStart: LocalDate?,
    rangeEnd: LocalDate?,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit,
) {
    val monthCells = remember(displayedMonth) {
        val firstOfMonth = displayedMonth.atDay(1)
        val leadingDays = firstOfMonth.dayOfWeek.value - 1
        val gridStart = firstOfMonth.minusDays(leadingDays.toLong())
        List(CalendarRows * DaysInWeek) { index ->
            val date = gridStart.plusDays(index.toLong())
            date to (YearMonth.from(date) == displayedMonth)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(CalendarRows) { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(DaysInWeek) { col ->
                    val (date, isCurrentMonth) = monthCells[row * DaysInWeek + col]
                    val isEnabled = isDateInBounds(date, minDate, maxDate)
                    val isToday = date == today
                    val isSelected = selectedDate == date || rangeStart == date || rangeEnd == date
                    val isInRange = rangeStart != null && rangeEnd != null &&
                        date.isAfter(rangeStart) && date.isBefore(rangeEnd)
                    val isRangeStartEdge = rangeStart != null && rangeEnd != null && rangeStart != rangeEnd && date == rangeStart
                    val isRangeEndEdge = rangeStart != null && rangeEnd != null && rangeStart != rangeEnd && date == rangeEnd

                    DayCell(
                        date = date,
                        isCurrentMonth = isCurrentMonth,
                        isEnabled = isEnabled,
                        isToday = isToday,
                        isSelected = isSelected,
                        isInRange = isInRange,
                        isRangeStartEdge = isRangeStartEdge,
                        isRangeEndEdge = isRangeEndEdge,
                        onClick = { onDayClick(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isCurrentMonth: Boolean,
    isEnabled: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    isInRange: Boolean,
    isRangeStartEdge: Boolean,
    isRangeEndEdge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

    val rangeBandShape = when {
        isRangeStartEdge -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp)
        isRangeEndEdge -> RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp)
        else -> RectangleShape
    }
    val hasRangeBand = isInRange || isRangeStartEdge || isRangeEndEdge

    val textColor = when {
        isSelected -> appColors.onBrand
        !isCurrentMonth || !isEnabled -> if (isSunday) colors.error else colors.onSurface
        isSunday -> colors.error
        else -> colors.onSurface
    }
    val textAlpha = when {
        isSelected -> 1f
        !isCurrentMonth -> 0.30f
        !isEnabled -> 0.28f
        else -> 1f
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .padding(vertical = 2.dp)
            .then(
                if (hasRangeBand) {
                    Modifier.background(appColors.primaryTint, rangeBandShape)
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .then(
                    when {
                        isSelected -> Modifier.background(appColors.brand, CircleShape)
                        isToday && isCurrentMonth -> Modifier.border(1.dp, appColors.primaryAccent, CircleShape)
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                modifier = Modifier.alpha(textAlpha),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
            )
        }
    }
}

@Composable
private fun QuickDateChipsRow(
    selectedDate: LocalDate,
    today: LocalDate,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chips = listOf(
        Triple(stringResource(R.string.calendar_day_before_yesterday_action), today.minusDays(2), 1.2f),
        Triple(stringResource(R.string.calendar_yesterday_action), today.minusDays(1), 0.85f),
        Triple(stringResource(R.string.calendar_today_action), today, 1f),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { (label, date, weight) ->
            QuickDateChip(
                label = label,
                isSelected = selectedDate == date,
                enabled = isDateInBounds(date, minDate, maxDate),
                onClick = { onDateClick(date) },
                modifier = Modifier.weight(weight),
            )
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(40.dp),
        shape = CircleShape,
        color = if (isSelected) appColors.primaryTint else colors.surfaceVariant,
        border = if (isSelected) BorderStroke(1.dp, appColors.primaryAccent.copy(alpha = 0.45f)) else null,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSelected -> appColors.primaryAccent
                    !enabled -> colors.onSurfaceVariant.copy(alpha = 0.35f)
                    else -> colors.onSurface
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MonthPickerGrid(
    displayedMonth: YearMonth,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    onMonthSelected: (Month) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val months = Month.entries.chunked(3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        months.forEach { rowMonths ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowMonths.forEach { month ->
                    val ym = YearMonth.of(displayedMonth.year, month)
                    val isSelected = ym == displayedMonth
                    val isEnabled = (minDate == null || ym.atEndOfMonth() >= minDate) &&
                        (maxDate == null || ym.atDay(1) <= maxDate)
                    Surface(
                        onClick = { onMonthSelected(month) },
                        enabled = isEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = CircleShape,
                        color = if (isSelected) appColors.brand else colors.surfaceVariant,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = month.getDisplayName(TextStyle.FULL_STANDALONE, RuLocale)
                                    .replaceFirstChar { it.titlecase(RuLocale) },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> appColors.onBrand
                                    !isEnabled -> colors.onSurfaceVariant.copy(alpha = 0.35f)
                                    else -> colors.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isDateInBounds(date: LocalDate, minDate: LocalDate?, maxDate: LocalDate?): Boolean {
    if (minDate != null && date.isBefore(minDate)) return false
    if (maxDate != null && date.isAfter(maxDate)) return false
    return true
}

private fun formatShortDay(date: LocalDate): String {
    val month = date.month.getDisplayName(TextStyle.SHORT, RuLocale).trimEnd('.')
    return "${date.dayOfMonth} $month"
}

@Preview(name = "Single Date · Dark", showBackground = true, locale = "ru")
@Composable
private fun AppDatePickerDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
                Box(modifier = Modifier.padding(16.dp)) {
                    CalendarSheetContent(
                        displayedMonth = YearMonth.of(2026, 12),
                        onMonthChange = {},
                        isPickingYearMonth = false,
                        onToggleYearMonth = {},
                        selectedDate = LocalDate.of(2026, 12, 30),
                        rangeStart = null,
                        rangeEnd = null,
                        minDate = null,
                        maxDate = LocalDate.of(2026, 12, 30),
                        today = LocalDate.of(2026, 12, 30),
                        onDayClick = {},
                        headerCaption = null,
                        footer = {
                            QuickDateChipsRow(
                                selectedDate = LocalDate.of(2026, 12, 30),
                                today = LocalDate.of(2026, 12, 30),
                                minDate = null,
                                maxDate = LocalDate.of(2026, 12, 30),
                                onDateClick = {},
                            )
                        },
                    )
                }
            }
        }
    }
}

@Preview(name = "Range · Light", showBackground = true, locale = "ru")
@Composable
private fun AppDateRangePickerLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
                Box(modifier = Modifier.padding(16.dp)) {
                    CalendarSheetContent(
                        displayedMonth = YearMonth.of(2026, 12),
                        onMonthChange = {},
                        isPickingYearMonth = false,
                        onToggleYearMonth = {},
                        selectedDate = null,
                        rangeStart = LocalDate.of(2026, 12, 10),
                        rangeEnd = LocalDate.of(2026, 12, 24),
                        minDate = null,
                        maxDate = LocalDate.of(2026, 12, 30),
                        today = LocalDate.of(2026, 12, 30),
                        onDayClick = {},
                        headerCaption = "10 дек — 24 дек",
                        footer = {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppSecondaryButton(text = "Отмена", onClick = {}, modifier = Modifier.weight(1f))
                                AppPrimaryButton(text = "Применить", onClick = {}, modifier = Modifier.weight(1.3f))
                            }
                        },
                    )
                }
            }
        }
    }
}
