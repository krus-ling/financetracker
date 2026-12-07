package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Универсальная карточка пустого состояния (для периода без операций или отсутствующих лимитов)
 * stateless-компонент; первым опциональным параметром идёт modifier: Modifier = Modifier
 */
@Composable
fun AnalyticsEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    // карточка Surface (RoundedCornerShape(22.dp), surface, отступы 24.dp),
    // центрированная Column(horizontalAlignment = Alignment.CenterHorizontally)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // круглая иконка через AppCircleIcon из :core:uikit
            // (size = 52.dp, backgroundColor = primaryContainer, iconTint = primary)
            AppCircleIcon(
                icon = icon,
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                size = 52.dp
            )

            // заголовок title (titleMedium, SemiBold, TextAlign.Center)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            // описание description (bodyMedium, onSurfaceVariant, TextAlign.Center)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // если actionLabel != null && onActionClick != null — показать AppSecondaryButton
            if (actionLabel != null && onActionClick != null) {
                AppSecondaryButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

// сценарий 1 (светлая тема) — "За этот период нет операций" без кнопки
@Preview(name = "1. Пустое состояние — Нет операций (Светлая)", showBackground = true)
@Composable
private fun AnalyticsEmptyStateNoOperationsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsEmptyStateCard(
                icon = Icons.Outlined.PieChartOutline,
                title = "За этот период нет операций",
                description = "Выберите другой интервал дат или добавьте первую операцию, чтобы увидеть аналитику",
                actionLabel = null,
                onActionClick = null,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

// сценарий 2 (тёмная тема) — "Лимиты бюджета не заданы" с кнопкой "Настроить лимиты"
@Preview(name = "2. Пустое состояние — Нет лимитов (Тёмная)", showBackground = true)
@Composable
private fun AnalyticsEmptyStateNoLimitsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsEmptyStateCard(
                icon = Icons.Outlined.Savings,
                title = "Лимиты бюджета не заданы",
                description = "Установите месячные лимиты по категориям, чтобы отслеживать перерасход и остаток средств",
                actionLabel = "Настроить лимиты",
                onActionClick = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}