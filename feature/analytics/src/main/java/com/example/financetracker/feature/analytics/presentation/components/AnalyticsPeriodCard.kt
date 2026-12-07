package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType

@Composable
fun AnalyticsPeriodCard(
    selectedPeriod: AnalyticsPeriodType,
    periodTitle: String,
    onPeriodSelected: (AnalyticsPeriodType) -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    canNavigateForward: Boolean = true,
    onCustomRangeClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant, CircleShape)
                    .padding(3.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                AnalyticsPeriodType.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    val capsule = if (selected) {
                        Modifier.shadow(1.dp, CircleShape).background(colors.surface, CircleShape)
                    } else {
                        Modifier
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(capsule)
                            .clip(CircleShape)
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { onPeriodSelected(period) },
                            )
                            .heightIn(min = 34.dp)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                PeriodArrow(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    description = "Предыдущий период",
                    onClick = onPreviousClick,
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (selectedPeriod == AnalyticsPeriodType.CUSTOM && onCustomRangeClick != null) {
                        Surface(
                            onClick = onCustomRangeClick,
                            shape = CircleShape,
                            color = colors.primaryContainer.copy(alpha = 0.45f),
                            contentColor = colors.onPrimaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DateRange,
                                    contentDescription = "Выбрать диапазон дат",
                                    modifier = Modifier.size(16.dp),
                                )
                                PeriodTitle(periodTitle)
                            }
                        }
                    } else {
                        PeriodTitle(periodTitle)
                    }
                }
                PeriodArrow(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    description = "Следующий период",
                    onClick = onNextClick,
                    enabled = canNavigateForward,
                )
            }
        }
    }
}

@Composable
private fun PeriodTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun PeriodArrow(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = onClick, enabled = enabled) {
        Box(
            modifier = Modifier.size(32.dp).background(colors.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.38f),
            )
        }
    }
}

@Preview(name = "Месяц — светлая", widthDp = 360)
@Composable
private fun AnalyticsPeriodMonthLightPreview() {
    AnalyticsPeriodPreview(darkTheme = false)
}

@Preview(name = "Месяц — тёмная", widthDp = 360)
@Composable
private fun AnalyticsPeriodMonthDarkPreview() {
    AnalyticsPeriodPreview(darkTheme = true)
}

@Preview(name = "Произвольный период", widthDp = 360)
@Preview(name = "Длинный период — крупный шрифт", widthDp = 288, fontScale = 1.5f)
@Composable
private fun AnalyticsPeriodCustomPreview() {
    AnalyticsPeriodPreview(darkTheme = false, period = AnalyticsPeriodType.CUSTOM)
}

@Composable
private fun AnalyticsPeriodPreview(
    darkTheme: Boolean,
    period: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsPeriodCard(
                selectedPeriod = period,
                periodTitle = if (period == AnalyticsPeriodType.CUSTOM) "01.05 — 24.05.2026" else "Май 2026",
                onPeriodSelected = {},
                onPreviousClick = {},
                onNextClick = {},
                modifier = Modifier.padding(16.dp),
                canNavigateForward = false,
                onCustomRangeClick = {},
            )
        }
    }
}
