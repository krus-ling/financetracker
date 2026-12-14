package com.example.financetracker.core.uikit.components.state

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Карточка пустого состояния с иконкой, заголовком, описанием и опциональным действием.
 *
 * Кнопка отображается, только если заданы [actionLabel] и [onActionClick].
 *
 * @param icon Векторная иконка в круглом контейнере.
 * @param title Заголовок пустого состояния.
 * @param description Пояснение, почему данных нет или что можно сделать дальше.
 * @param modifier Модификатор внешнего контейнера карточки.
 * @param actionLabel Текст кнопки действия.
 * @param onActionClick Обработчик нажатия кнопки действия.
 * @param iconSize Диаметр круглого контейнера иконки.
 * @param showBorder Показывать ли обводку карточки.
 */
@Composable
fun AppEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    iconSize: Dp = 52.dp,
    showBorder: Boolean = true
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = if (showBorder) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        } else null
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
                size = iconSize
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

@Preview(name = "Светлая тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AppEmptyStateCardLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AppEmptyStateCard(
                icon = Icons.Default.ArrowDownward,
                title = "Нет операций",
                description = "Операции за выбранный период появятся здесь.",
                modifier = Modifier.padding(16.dp),
                actionLabel = "Добавить операцию",
                onActionClick = {},
            )
        }
    }
}

@Preview(name = "Тёмная тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppEmptyStateCardDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AppEmptyStateCard(
                icon = Icons.Default.Add,
                title = "Нет лимитов",
                description = "Настройте месячный лимит для категории расходов.",
                modifier = Modifier.padding(16.dp),
                iconSize = 64.dp,
                showBorder = false,
            )
        }
    }
}