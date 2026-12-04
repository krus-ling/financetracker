package com.example.financetracker.core.uikit.components.transaction

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.account.AccountLabel
import com.example.financetracker.core.uikit.components.account.TransferRouteTitle
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Интерактивный элемент строки операции в ленте.
 */
@Composable
fun TransactionRowItem(
    // чтобы строка операции была универсальной, принимает данные извне
    categoryName: String, // текст названия
    amount: Double, // сумма
    type: TransactionType, // тип транзакции
    onClick: () -> Unit, // функцию обратного вызова при клике
    modifier: Modifier = Modifier,
    categoryDetails: String? = null, // второстепенный текст
    iconRes: String? = null,
    categoryIcon: ImageVector? = null,
    iconBackgroundColor: Color? = null,
    iconTint: Color? = null,
    titleContent: (@Composable () -> Unit)? = null,
    trailingSubtitle: (@Composable () -> Unit)? = null,
) {

    Row( // выстаивает все компоненты по горизонтали
        modifier = modifier
            .fillMaxWidth() // растягивает строку на всю ширину экрана
            .clickable(onClick = onClick) // Клик с ripple-эффектом
            .padding(horizontal = 16.dp, vertical = 12.dp), // Внутренние отступы
        verticalAlignment = Alignment.CenterVertically, // выравнивает все внутренние блоки по вертикальной середине
        horizontalArrangement = Arrangement.SpaceBetween // разнести левую часть и правую колонку по краям
    ) {
        // Слева: иконка категории
        if (iconRes != null) {
            CategoryIcon(
                iconRes = iconRes,
                backgroundColor = iconBackgroundColor,
                iconTint = iconTint,
                size = 44.dp
            )
        } else {
            AppCircleIcon(
                icon = categoryIcon ?: Icons.Default.SwapHoriz,
                backgroundColor = iconBackgroundColor ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                iconTint = iconTint ?: MaterialTheme.colorScheme.primary,
                size = 44.dp
            )
        }

        // В центре: название и детали
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = if (!categoryDetails.isNullOrBlank()) {
                Arrangement.spacedBy(2.dp)
            } else {
                Arrangement.Center
            }
        ) {
            if (titleContent != null) {
                titleContent()
            } else {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!categoryDetails.isNullOrBlank()) {
                Text(
                    text = categoryDetails,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Справа: сумма операции
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AmountText(
                amount = amount,
                type = type,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (trailingSubtitle != null) {
                Box(
                    modifier = Modifier.widthIn(max = 136.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    trailingSubtitle()
                }
            }
        }

    }
}

@Composable
private fun TransactionPreviewList() {
    val activeAcc = remember { Account(id = "1", name = "Тинькофф Black", balance = 15000.0) }
    val trashAcc = remember { Account(id = "2", name = "Альфа-Банк", balance = 3000.0, isDeleted = true) }
    val targetAcc = remember { Account(id = "3", name = "ВТБ", balance = 5000.0) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Расход с активным счётом и заметкой
        TransactionRowItem(
            categoryName = "Продукты",
            categoryDetails = "Перекрёсток на Ленина",
            amount = 2450.00,
            type = TransactionType.EXPENSE,
            iconRes = "ic_category_groceries",
            trailingSubtitle = { AccountLabel(account = activeAcc) },
            onClick = {}
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 2. Расход со счётом в корзине
        TransactionRowItem(
            categoryName = "Кафе и рестораны",
            categoryDetails = null,
            amount = 890.00,
            type = TransactionType.EXPENSE,
            iconRes = "ic_category_cafe",
            trailingSubtitle = { AccountLabel(account = trashAcc) },
            onClick = {}
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 3. Перевод между активными счетами с заметкой
        TransactionRowItem(
            categoryName = "",
            categoryDetails = "На подарок к дню рождения",
            amount = 15000.00,
            type = TransactionType.TRANSFER,
            categoryIcon = Icons.Default.SwapHoriz,
            titleContent = {
                TransferRouteTitle(
                    sourceAccount = activeAcc,
                    sourceNameSnapshot = null,
                    targetAccount = targetAcc,
                    targetNameSnapshot = null
                )
            },
            onClick = {}
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 4. Перевод с удалённого счёта
        TransactionRowItem(
            categoryName = "",
            categoryDetails = null,
            amount = 5000.00,
            type = TransactionType.TRANSFER,
            categoryIcon = Icons.Default.SwapHoriz,
            titleContent = {
                TransferRouteTitle(
                    sourceAccount = null,
                    sourceNameSnapshot = "Сбербанк",
                    targetAccount = targetAcc,
                    targetNameSnapshot = null
                )
            },
            onClick = {}
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        // 5. Доход со счётом, удалённым навсегда
        TransactionRowItem(
            categoryName = "Зарплата",
            categoryDetails = null,
            amount = 55000.00,
            type = TransactionType.INCOME,
            iconRes = "ic_category_salary",
            trailingSubtitle = { AccountLabel(account = null, nameSnapshot = "Райффайзен") },
            onClick = {}
        )
    }
}

@Preview(name = "Лента операций — Светлая тема", showBackground = true)
@Composable
private fun TransactionRowAllLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TransactionPreviewList()
        }
    }
}

@Preview(name = "Лента операций — Тёмная тема", showBackground = true)
@Composable
private fun TransactionRowAllDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TransactionPreviewList()
        }
    }
}

@Preview(name = "Отдельные варианты — Светлая тема", showBackground = true)
@Composable
private fun TransactionRowSingleItemLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                TransactionRowItem(
                    categoryName = "Транспорт",
                    categoryDetails = "Метро · Такси",
                    amount = 120.00,
                    type = TransactionType.EXPENSE,
                    iconRes = "ic_category_transport",
                    onClick = {}
                )
                TransactionRowItem(
                    categoryName = "Фриланс",
                    categoryDetails = null,
                    amount = 12000.00,
                    type = TransactionType.INCOME,
                    iconRes = "ic_category_freelance",
                    onClick = {}
                )
            }
        }
    }
}

@Preview(name = "Отдельные варианты — Тёмная тема", showBackground = true)
@Composable
private fun TransactionRowSingleItemDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                TransactionRowItem(
                    categoryName = "Транспорт",
                    categoryDetails = "Метро · Такси",
                    amount = 120.00,
                    type = TransactionType.EXPENSE,
                    iconRes = "ic_category_transport",
                    onClick = {}
                )
                TransactionRowItem(
                    categoryName = "Фриланс",
                    categoryDetails = null,
                    amount = 12000.00,
                    type = TransactionType.INCOME,
                    iconRes = "ic_category_freelance",
                    onClick = {}
                )
            }
        }
    }
}