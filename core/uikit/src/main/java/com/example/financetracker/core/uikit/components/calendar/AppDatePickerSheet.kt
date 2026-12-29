package com.example.financetracker.core.uikit.components.calendar

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.util.Locale

private val RuLocale: Locale = Locale.forLanguageTag("ru")
private const val CalendarRows = 6
private const val DaysInWeek = 7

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
    maxDate: LocalDate? = null,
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
                val isTodayAllowed = isDateInBounds(today, minDate, maxDate)
                if (isTodayAllowed && (displayedMonth != YearMonth.from(today) || isPickingYearMonth)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(
                            onClick = {
                                onDateSelected(today)
                                onDismiss()
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.calendar_today_action),
                                color = MaterialTheme.appColors.primaryAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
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
    val canGoPrev = minDate == null || displayedMonth.minusMonths(1).atEndOfMonth() >= minDate
    val canGoNext = maxDate == null || displayedMonth.plusMonths(1).atDay(1) <= maxDate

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
                        onMonthChange(displayedMonth.minusYears(1))
                    } else {
                        onMonthChange(displayedMonth.minusMonths(1))
                    }
                },
                enabled = if (isPickingYearMonth) {
                    minDate == null || displayedMonth.minusYears(1).atEndOfMonth() >= minDate
                } else {
                    canGoPrev
                },
            ) {
                Icon(
                    painter = painterResource(AppIcons.ChevronLeft),
                    contentDescription = stringResource(R.string.calendar_prev_month_cd),
                    tint = colors.onSurface.copy(alpha = if (canGoPrev || isPickingYearMonth) 1f else 0.28f),
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleYearMonth)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isPickingYearMonth) {
                        stringResource(R.string.calendar_year_suffix, displayedMonth.year)
                    } else {
                        stringResource(
                            R.string.calendar_month_year_format,
                            displayedMonth.month.getDisplayName(TextStyle.FULL_STANDALONE, RuLocale)
                                .lowercase(RuLocale),
                            displayedMonth.year,
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }

            IconButton(
                onClick = {
                    if (isPickingYearMonth) {
                        onMonthChange(displayedMonth.plusYears(1))
                    } else {
                        onMonthChange(displayedMonth.plusMonths(1))
                    }
                },
                enabled = if (isPickingYearMonth) {
                    maxDate == null || displayedMonth.plusYears(1).atDay(1) <= maxDate
                } else {
                    canGoNext
                },
            ) {
                Icon(
                    painter = painterResource(AppIcons.ChevronRight),
                    contentDescription = stringResource(R.string.calendar_next_month_cd),
                    tint = colors.onSurface.copy(alpha = if (canGoNext || isPickingYearMonth) 1f else 0.28f),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedContent(
            targetState = isPickingYearMonth,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "calendarModeSwitch",
        ) { pickingMonth ->
            if (pickingMonth) {
                MonthPickerGrid(
                    displayedMonth = displayedMonth,
                    minDate = minDate,
                    maxDate = maxDate,
                    onMonthSelected = { month ->
                        onMonthChange(YearMonth.of(displayedMonth.year, month))
                        onToggleYearMonth()
                    },
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    WeekdayHeaderRow()
                    Spacer(modifier = Modifier.height(4.dp))
                    MonthDaysGrid(
                        displayedMonth = displayedMonth,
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
    val firstOfMonth = displayedMonth.atDay(1)
    val leadingDays = firstOfMonth.dayOfWeek.value - 1
    val gridStart = firstOfMonth.minusDays(leadingDays.toLong())

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(CalendarRows) { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(DaysInWeek) { col ->
                    val date = gridStart.plusDays((row * DaysInWeek + col).toLong())
                    val isCurrentMonth = YearMonth.from(date) == displayedMonth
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
private fun MonthPickerGrid(
    displayedMonth: YearMonth,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    onMonthSelected: (Month) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val months = Month.entries.chunked(3)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        footer = {},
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
