package com.example.financetracker.core.uikit.components.input

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val PickerRuLocale: Locale = Locale.forLanguageTag("ru")
private val PickerDateSameYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM", PickerRuLocale)
private val PickerDateWithYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", PickerRuLocale)

/**
 * Универсальный компонент строки для выбора даты.
 * Отображает иконку календаря, подпись, текущее значение и стрелочку перехода.
 */
@Composable
fun DateTimePickerRow(
    dateTime: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Дата"
) {
    val todayLabel = stringResource(R.string.calendar_today_action)
    val yesterdayLabel = stringResource(R.string.calendar_yesterday_action)
    val dayBeforeYesterdayLabel = stringResource(R.string.calendar_day_before_yesterday_action)
    val dateText = remember(dateTime, todayLabel, yesterdayLabel, dayBeforeYesterdayLabel) {
        formatDateTime(
            timestamp = dateTime,
            todayLabel = todayLabel,
            yesterdayLabel = yesterdayLabel,
            dayBeforeYesterdayLabel = dayBeforeYesterdayLabel,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)

            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppCircleIcon(
                iconRes = AppIcons.Calendar,
                backgroundColor = MaterialTheme.appColors.primaryTint,
                iconTint = MaterialTheme.appColors.primaryAccent,
                size = 36.dp
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Icon(
            painter = painterResource(AppIcons.ChevronRight),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Преобразует миллисекунды в понятную строку: «Сегодня», «Вчера», «Позавчера» или дату.
 */
private fun formatDateTime(
    timestamp: Long,
    todayLabel: String,
    yesterdayLabel: String,
    dayBeforeYesterdayLabel: String,
): String {
    val zoneId = ZoneId.systemDefault()
    val today = LocalDate.now(zoneId)
    val targetDate = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
    val daysDiff = ChronoUnit.DAYS.between(targetDate, today)
    return when {
        daysDiff == 0L -> todayLabel
        daysDiff == 1L -> yesterdayLabel
        daysDiff == 2L -> dayBeforeYesterdayLabel
        targetDate.year == today.year -> targetDate.format(PickerDateSameYearFormatter)
        else -> targetDate.format(PickerDateWithYearFormatter)
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun DateTimePickerRowLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        DateTimePickerRow(
            dateTime = System.currentTimeMillis(),
            onClick = {}
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun DateTimePickerRowDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            DateTimePickerRow(
                dateTime = System.currentTimeMillis(),
                onClick = {}
            )
        }
    }
}