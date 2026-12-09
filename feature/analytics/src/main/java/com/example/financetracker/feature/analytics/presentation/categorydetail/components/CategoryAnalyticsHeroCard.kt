package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R

/**
 * Карточка сводной статистики по категории на детальном экране аналитики.
 *
 * Отображает иконку категории, итоговую сумму за период, а также 3 колонки:
 * долю в доходах/расходах (в %), количество операций и средний чек.
 *
 * @param iconRes Ключ иконки категории.
 * @param periodTitle Отображаемый заголовок периода (например, «Май 2026»).
 * @param totalAmountText Отформатированная общая сумма трат/поступлений за период.
 * @param sharePercent Процентная доля категории от общего бюджета за период (`0..100`).
 * @param transactionCount Количество операций категории.
 * @param averageCheckText Отформатированная сумма среднего чека.
 * @param isIncome `true`, если категория доходная (для подстановки соответствующего заголовка доли).
 * @param modifier Модификатор контейнера карточки.
 */
@Composable
fun CategoryAnalyticsHeroCard(
    iconRes: String?,
    periodTitle: String,
    totalAmountText: String,
    sharePercent: Int,
    transactionCount: Int,
    averageCheckText: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val dividerColor = colors.outline.copy(alpha = 0.45f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Верхняя часть: иконка + заголовок периода и общая сумма
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CategoryIcon(
                    iconRes = iconRes,
                    size = 52.dp,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = periodTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = totalAmountText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = dividerColor)

            // Нижняя часть: 3 колонки показателей с разделителями
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroStatColumn(
                    title = stringResource(
                        if (isIncome) R.string.analytics_detail_share_incomes
                        else R.string.analytics_detail_share_expenses
                    ),
                    value = "$sharePercent%",
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(modifier = Modifier.height(28.dp), thickness = 1.dp, color = dividerColor)
                HeroStatColumn(
                    title = stringResource(R.string.analytics_detail_operations_count),
                    value = transactionCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(modifier = Modifier.height(28.dp), thickness = 1.dp, color = dividerColor)
                HeroStatColumn(
                    title = stringResource(R.string.analytics_detail_average_check),
                    value = averageCheckText,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Вспомогательная колонка для отображения одной метрики сводки (заголовок + значение).
 *
 * @param title Описание показателя (например, «Доля в расходах»).
 * @param value Отформатированное значение показателя (например, «46%»).
 * @param modifier Модификатор контейнера колонки.
 */
@Composable
private fun HeroStatColumn(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Светлая тема", widthDp = 360)
@Composable
private fun CategoryAnalyticsHeroCardLightPreview() {
    CategoryAnalyticsHeroCardPreview(darkTheme = false)
}

@Preview(name = "Тёмная тема", widthDp = 360)
@Composable
private fun CategoryAnalyticsHeroCardDarkPreview() {
    CategoryAnalyticsHeroCardPreview(darkTheme = true)
}

@Composable
private fun CategoryAnalyticsHeroCardPreview(darkTheme: Boolean) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CategoryAnalyticsHeroCard(
                iconRes = "ic_category_groceries",
                periodTitle = "Май 2026",
                totalAmountText = "32 450 ₽",
                sharePercent = 46,
                transactionCount = 18,
                averageCheckText = "1 802 ₽",
                isIncome = false,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}