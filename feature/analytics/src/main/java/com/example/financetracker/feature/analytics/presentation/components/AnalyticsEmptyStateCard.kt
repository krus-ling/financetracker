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
 * Универсальная карточка-заглушка "Пустое состояние" (Empty State).
 *
 * Используется на экране аналитики (и в других местах) для отображения ситуаций, 
 * когда нет данных: например, нет операций за выбранный период или не заданы лимиты бюджета.
 * Может опционально отображать кнопку действия для исправления ситуации.
 *
 * @param icon Векторная иконка, которая будет отображаться в центре круглого фона.
 * @param title Главный заголовок заглушки (например, "Нет операций").
 * @param description Подробное описание причины пустого состояния.
 * @param modifier Модификатор контейнера карточки.
 * @param actionLabel Текст опциональной кнопки действия.
 * @param onActionClick Колбэк нажатия на опциональную кнопку действия. Если `actionLabel` или этот колбэк равны `null`, кнопка не отображается.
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
            AppCircleIcon(
                icon = icon,
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                size = 52.dp
            )

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if ((actionLabel != null) && (onActionClick != null)) {
                AppSecondaryButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Preview(name = "1. Пустое состояние — Нет лимитов (Светлая)", showBackground = true)
@Composable
private fun AnalyticsEmptyStateNoOperationsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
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