package com.example.financetracker.core.uikit.components.input

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
    val dateText = remember(dateTime) {
        formatDateTime(dateTime)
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
                icon = Icons.Default.DateRange,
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
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Преобразует миллисекунды в понятную строку: «Сегодня», «Вчера» или «2 ноября».
 */
private fun formatDateTime(timestamp: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
            "Сегодня"
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
            "Вчера"
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) -> {
            val format = SimpleDateFormat("d MMMM", Locale.forLanguageTag("ru"))
            format.format(Date(timestamp))
        }
        else -> {
            val formatedWithYear = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ru"))
            formatedWithYear.format(Date(timestamp))
        }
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