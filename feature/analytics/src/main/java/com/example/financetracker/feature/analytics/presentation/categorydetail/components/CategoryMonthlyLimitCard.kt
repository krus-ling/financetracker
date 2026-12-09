package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitItemUi
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus

/**
 * Карточка месячного лимита бюджета по категории на детальном экране аналитики.
 *
 * Отображается только для расходных категорий (`canManageLimit == true`).
 * Поддерживает два состояния:
 * 1. Лимит задан ([limitItem] != `null`): заголовок периода, процент выполнения цветом светофора,
 *    прогресс-бар 6.dp, строки потрачено/из лимита и статус, пояснение при перерасходе/предупреждении,
 *    кнопка «Изменить лимит» во всю ширину.
 * 2. Лимит не задан ([limitItem] == `null`): заголовок, описание и кнопка «Задать лимит».
 *
 * @param monthLabel Название месяца (например, «Май 2026»).
 * @param limitItem Данные о лимите [BudgetLimitItemUi] или `null`, если лимит не установлен.
 * @param onEditLimitClick Вызывается при нажатии кнопки настройки/изменения лимита.
 * @param modifier Модификатор контейнера карточки.
 */
@Composable
fun CategoryMonthlyLimitCard(
    monthLabel: String,
    limitItem: BudgetLimitItemUi?,
    onEditLimitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        when {
            limitItem != null -> {
                val statusColor = when (limitItem.status) {
                    BudgetLimitStatus.OK -> MaterialTheme.appColors.income
                    BudgetLimitStatus.WARNING -> MaterialTheme.appColors.warn
                    BudgetLimitStatus.EXCEEDED -> colors.error
                }
                val safeProgress = if (limitItem.progress.isFinite()) {
                    limitItem.progress.coerceIn(0f, 1f)
                } else 0f

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_detail_limit_title, monthLabel),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${limitItem.percent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(safeProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                    }

                    val isAttentionStatus = limitItem.status != BudgetLimitStatus.OK
                    val statusTextColor = if (isAttentionStatus) statusColor else colors.onSurfaceVariant
                    val statusTextWeight = if (isAttentionStatus) FontWeight.SemiBold else FontWeight.Normal

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.analytics_limits_spent_of,
                                limitItem.spentText,
                                limitItem.limitText
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = limitItem.statusText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = statusTextWeight,
                            color = statusTextColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    val noteText = when (limitItem.status) {
                        BudgetLimitStatus.WARNING -> stringResource(R.string.analytics_detail_limit_warning_note)
                        BudgetLimitStatus.EXCEEDED -> stringResource(R.string.analytics_detail_limit_exceeded_note)
                        BudgetLimitStatus.OK -> null
                    }
                    if (noteText != null) {
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                        )
                    }

                    AppSecondaryButton(
                        text = stringResource(R.string.analytics_detail_limit_edit_action),
                        onClick = onEditLimitClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_detail_limit_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.analytics_detail_limit_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    AppSecondaryButton(
                        text = stringResource(R.string.analytics_detail_limit_set_action),
                        onClick = onEditLimitClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Preview(name = "Внимание — светлая", widthDp = 360)
@Composable
private fun CategoryMonthlyLimitCardWarningLightPreview() {
    CategoryMonthlyLimitCardPreview(
        darkTheme = false,
        limitItem = BudgetLimitItemUi(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spentText = "19 180 ₽",
            limitText = "20 000 ₽",
            percent = 96,
            progress = 0.96f,
            status = BudgetLimitStatus.WARNING,
            statusText = "Осталось 820 ₽",
        )
    )
}

@Preview(name = "Превышен — тёмная", widthDp = 360)
@Composable
private fun CategoryMonthlyLimitCardExceededDarkPreview() {
    CategoryMonthlyLimitCardPreview(
        darkTheme = true,
        limitItem = BudgetLimitItemUi(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spentText = "32 450 ₽",
            limitText = "30 000 ₽",
            percent = 108,
            progress = 1.08f,
            status = BudgetLimitStatus.EXCEEDED,
            statusText = "Превышен на 2 450 ₽",
        )
    )
}

@Preview(name = "Лимит не задан — светлая", widthDp = 360)
@Composable
private fun CategoryMonthlyLimitCardEmptyLightPreview() {
    CategoryMonthlyLimitCardPreview(darkTheme = false, limitItem = null)
}

@Composable
private fun CategoryMonthlyLimitCardPreview(
    darkTheme: Boolean,
    limitItem: BudgetLimitItemUi?,
) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategoryMonthlyLimitCard(
                monthLabel = "Май 2026",
                limitItem = limitItem,
                onEditLimitClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}