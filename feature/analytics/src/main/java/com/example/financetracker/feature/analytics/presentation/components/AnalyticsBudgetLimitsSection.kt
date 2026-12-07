package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitItemUi
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus

/**
 * Секция «Лимиты бюджета» со светофором и опциональным баннером превышения
 * stateless-компонент; первым опциональным параметром идёт modifier: Modifier = Modifier
 */
@Composable
fun AnalyticsBudgetLimitsSection(
    items: List<BudgetLimitItemUi>,
    onLimitClick: (String) -> Unit,
    onOpenAllLimitsClick: () -> Unit,
    modifier: Modifier = Modifier,
    exceededAlertText: String? = null,
    sectionTitle: String = "Лимиты бюджета",
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // заголовок секции — слева sectionTitle (titleMedium, SemiBold),
        // справа кликабельная текстовая кнопка "Все лимиты" (MaterialTheme.colorScheme.primary, onOpenAllLimitsClick)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Все лимиты",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenAllLimitsClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        // alert-баннер превышения отображается только если !exceededAlertText.isNullOrBlank()
        if (!exceededAlertText.isNullOrBlank()) {
            // Surface (RoundedCornerShape(16.dp), фон MaterialTheme.colorScheme.errorContainer,
            // текст/иконка MaterialTheme.colorScheme.onErrorContainer / error)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = exceededAlertText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Если элементов списка нет — не рисуем пустую карточку лимитов
        if (items.isEmpty()) return

        // карточка лимитов — Surface (RoundedCornerShape(22.dp)), строки разделены HorizontalDivider
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    BudgetLimitRow(
                        item = item,
                        onClick = { onLimitClick(item.categoryId) }
                    )
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Одна строка лимита категории со светофором, шкалой прогресса и статусом.
 */
@Composable
private fun BudgetLimitRow(
    item: BudgetLimitItemUi,
    onClick: () -> Unit,
) {
    // определение цвета:
    // OK - MaterialTheme.appColors.income
    // WARNING - MaterialTheme.appColors.warn
    // EXCEEDED - MaterialTheme.colorScheme.error
    val statusColor: Color = when (item.status) {
        BudgetLimitStatus.OK -> MaterialTheme.appColors.income
        BudgetLimitStatus.WARNING -> MaterialTheme.appColors.warn
        BudgetLimitStatus.EXCEEDED -> MaterialTheme.colorScheme.error
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // в каждой строке CategoryIcon(iconRes = item.iconRes, size = 38.dp)
        CategoryIcon(
            iconRes = item.iconRes,
            size = 38.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            // верхняя строка — item.name (maxLines = 1, overflow = TextOverflow.Ellipsis)
            // + справа "${item.percent}%" цветом светофора (FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${item.percent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // средняя строка — полоса прогресса высотой 6.dp (CircleShape),
            // ширина заполнения item.progress.coerceIn(0f, 1f), цвет светофора
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // нижняя строка — слева "${item.spentText} из ${item.limitText}" (onSurfaceVariant),
            // справа item.statusText (при OK цветом onSurfaceVariant, при WARNING/EXCEEDED цветом статуса и FontWeight.SemiBold)
            val isAttentionStatus = item.status == BudgetLimitStatus.WARNING ||
                    item.status == BudgetLimitStatus.EXCEEDED
            val statusTextColor = if (isAttentionStatus) {
                statusColor
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val statusTextWeight = if (isAttentionStatus) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${item.spentText} из ${item.limitText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = item.statusText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = statusTextWeight,
                    color = statusTextColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// @Preview — светлая тема: с alert-баннером и всеми 3 статусами (EXCEEDED 106%, WARNING 84%, OK 47%)
@Preview(name = "1. Лимиты бюджета (Светлая, баннер и все статусы)", showBackground = true)
@Composable
private fun AnalyticsBudgetLimitsLightPreview() {
    val sampleItems = listOf(
        BudgetLimitItemUi(
            categoryId = "cafe",
            name = "Кафе и рестораны",
            iconRes = "ic_category_cafe",
            spentText = "8 450 ₽",
            limitText = "8 000 ₽",
            percent = 106,
            progress = 1.06f,
            status = BudgetLimitStatus.EXCEEDED,
            statusText = "Превышен на 450 ₽"
        ),
        BudgetLimitItemUi(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spentText = "16 800 ₽",
            limitText = "20 000 ₽",
            percent = 84,
            progress = 0.84f,
            status = BudgetLimitStatus.WARNING,
            statusText = "Осталось 3 200 ₽"
        ),
        BudgetLimitItemUi(
            categoryId = "transport",
            name = "Транспорт",
            iconRes = "ic_category_transport",
            spentText = "2 350 ₽",
            limitText = "5 000 ₽",
            percent = 47,
            progress = 0.47f,
            status = BudgetLimitStatus.OK,
            statusText = "Осталось 2 650 ₽"
        )
    )

    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsBudgetLimitsSection(
                items = sampleItems,
                onLimitClick = {},
                onOpenAllLimitsClick = {},
                exceededAlertText = "Кафе и рестораны: лимит превышен на 450 ₽",
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

// ТЗ: обязательный @Preview — тёмная тема: без alert-баннера (exceededAlertText = null, все лимиты в норме)
@Preview(name = "2. Лимиты бюджета (Тёмная, без баннера, всё в норме)", showBackground = true)
@Composable
private fun AnalyticsBudgetLimitsDarkPreview() {
    val sampleItems = listOf(
        BudgetLimitItemUi(
            categoryId = "housing",
            name = "Жильё",
            iconRes = "ic_category_housing",
            spentText = "32 000 ₽",
            limitText = "40 000 ₽",
            percent = 80,
            progress = 0.80f,
            status = BudgetLimitStatus.OK,
            statusText = "Осталось 8 000 ₽"
        ),
        BudgetLimitItemUi(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spentText = "9 400 ₽",
            limitText = "20 000 ₽",
            percent = 47,
            progress = 0.47f,
            status = BudgetLimitStatus.OK,
            statusText = "Осталось 10 600 ₽"
        ),
        BudgetLimitItemUi(
            categoryId = "entertainment",
            name = "Развлечения",
            iconRes = "ic_category_entertainment",
            spentText = "1 500 ₽",
            limitText = "6 000 ₽",
            percent = 25,
            progress = 0.25f,
            status = BudgetLimitStatus.OK,
            statusText = "Осталось 4 500 ₽"
        )
    )

    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsBudgetLimitsSection(
                items = sampleItems,
                onLimitClick = {},
                onOpenAllLimitsClick = {},
                exceededAlertText = null,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}