package com.example.financetracker.feature.profile.presentation.categories.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.components.input.AmountInputField
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.toMoneyOrNull

private val QuickBudgetLimits = listOf(
    Money.ofMajor(5_000), Money.ofMajor(10_000), Money.ofMajor(25_000), Money.ofMajor(50_000)
)

/**
 * Слот ввода опционального месячного лимита для категории расходов.
 *
 * Резервирует высоту поля с помощью невидимой подложки с учетом масштаба шрифта,
 * чтобы при переключении «Расход / Доход» форма и нижние кнопки не смещались по вертикали.
 *
 * @param isVisible Показывать ли поле ввода (активно только для типа [CategoryType.EXPENSE]).
 * @param limitText Текущее строковое значение лимита.
 * @param isLimitError Признак ошибки валидации введённой суммы.
 * @param onLimitChange Колбэк изменения текста лимита.
 * @param onDone Колбэк завершения ввода с клавиатуры.
 * @param reserveSpaceWhenHidden Сохранять ли вертикальный отступ, когда поле скрыто
 * (используется в шторке создания категории при переключении «Расход / Доход»).
 */
@Composable
fun CategoryBudgetLimitSlot(
    isVisible: Boolean,
    limitText: String,
    isLimitError: Boolean,
    onLimitChange: (String) -> Unit,
    onDone: () -> Unit,
    reserveSpaceWhenHidden: Boolean = true,
) {
    if (!reserveSpaceWhenHidden && !isVisible) return

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopStart
    ) {
        if (reserveSpaceWhenHidden) {
            CategoryBudgetLimitContent(
                limitText = "",
                isLimitError = false,
                enabled = false,
                readOnly = true,
                onLimitChange = {},
                onDone = {},
                modifier = Modifier
                    .alpha(0f)
                    .clearAndSetSemantics {}
            )

            AnimatedVisibility(
                visible = !isVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                IncomeLimitNotNeededCard()
            }
        }

        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CategoryBudgetLimitContent(
                limitText = limitText,
                isLimitError = isLimitError,
                enabled = true,
                readOnly = false,
                onLimitChange = onLimitChange,
                onDone = onDone
            )
        }
    }
}

/**
 * Внутреннее содержимое слота лимита: поле ввода суммы с кнопкой очистки
 * и горизонтальная лента быстрых чипов популярных значений.
 *
 * @param limitText Текущее строковое значение лимита.
 * @param isLimitError Признак ошибки валидации введённой суммы.
 * @param enabled Доступность поля и чипов для взаимодействия.
 * @param readOnly Режим только для чтения (включён у невидимой подложки).
 * @param onLimitChange Колбэк изменения текста лимита.
 * @param onDone Колбэк завершения ввода с клавиатуры.
 * @param modifier Внешний модификатор контейнера.
 */
@Composable
private fun CategoryBudgetLimitContent(
    limitText: String,
    isLimitError: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    onLimitChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsedLimit = remember(limitText) { limitText.toMoneyOrNull() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AmountInputField(
            value = limitText,
            onValueChange = onLimitChange,
            label = "Лимит на месяц",
            placeholder = "0",
            enabled = enabled,
            readOnly = readOnly,
            isError = isLimitError,
            errorMessage = "Введите корректную сумму лимита",
            trailingIcon = {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (enabled && limitText.isNotEmpty()) {
                        IconButton(onClick = { onLimitChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Очистить лимит",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            onDone = onDone
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickBudgetLimits.forEach { presetAmount ->
                val isSelected = parsedLimit == presetAmount
                FilterChip(
                    selected = isSelected,
                    enabled = enabled,
                    onClick = {
                        onLimitChange(
                            if (isSelected) "" else AmountFormatter.formatForInput(presetAmount)
                        )
                    },
                    label = { Text("${presetAmount.majorPart / 1000} тыс ₽") },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = enabled,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        selectedBorderWidth = 1.5.dp
                    )
                )
            }
        }
    }
}

/**
 * Информационная плашка на месте поля лимита при выборе категории дохода.
 *
 * Заполняет зарезервированное пространство слота, объясняя, почему лимит расходов скрыт.
 *
 * @param modifier Внешний модификатор контейнера.
 */
@Composable
private fun IncomeLimitNotNeededCard(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Лимит для доходов не задаётся",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Для этой категории достаточно указать название, иконку и цвет",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Светлая (выбран чип)", showBackground = true)
@Composable
private fun CategoryBudgetLimitSlotLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CategoryBudgetLimitSlot(
                    isVisible = true,
                    limitText = "25000",
                    isLimitError = false,
                    onLimitChange = {},
                    onDone = {}
                )
                CategoryBudgetLimitSlot(
                    isVisible = true,
                    limitText = ".",
                    isLimitError = true,
                    onLimitChange = {},
                    onDone = {}
                )
            }
        }
    }
}

@Preview(name = "Тёмная (пустое поле)", showBackground = true)
@Composable
private fun CategoryBudgetLimitSlotDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryBudgetLimitSlot(
                    isVisible = true,
                    limitText = "",
                    isLimitError = false,
                    onLimitChange = {},
                    onDone = {}
                )
            }
        }
    }
}

@Preview(name = "Доходы (плашка без лимита)", showBackground = true)
@Composable
private fun CategoryBudgetLimitSlotIncomePreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryBudgetLimitSlot(
                    isVisible = false,
                    limitText = "",
                    isLimitError = false,
                    onLimitChange = {},
                    onDone = {},
                    reserveSpaceWhenHidden = true
                )
            }
        }
    }
}