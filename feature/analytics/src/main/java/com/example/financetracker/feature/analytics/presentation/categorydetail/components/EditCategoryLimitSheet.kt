package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.button.AppDangerButton
import com.example.financetracker.core.uikit.components.input.AmountInputField
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.components.sheet.LocalAppFormSheetDismiss
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.toMoneyOrNull
import com.example.financetracker.feature.analytics.R

/**
 * Модальная шторка установки, редактирования и удаления месячного лимита категории.
 *
 * Построена поверх [AppFormBottomSheet]: автоматически переводит фокус в поле ввода суммы
 * после завершения анимации открытия, защищает от случайного закрытия при несохранённых
 * изменениях и валидирует введённую сумму перед сохранением.
 *
 * @param categoryName Название категории для отображения в заголовке шторки.
 * @param currentLimit Текущий месячный лимит категории или `null`, если лимит ещё не задан.
 * @param onSave Колбэк сохранения валидного положительного лимита.
 * @param onRemove Колбэк удаления текущего лимита (доступен, когда [currentLimit] != `null`).
 * @param onDismiss Колбэк закрытия шторки.
 * @param modifier Внешний [Modifier] для корневой шторки.
 */
@Composable
fun EditCategoryLimitSheet(
    categoryName: String,
    currentLimit: Money?,
    onSave: (Money) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var amountText by rememberSaveable(currentLimit) {
        mutableStateOf(currentLimit?.let(AmountFormatter::formatForInput).orEmpty())
    }
    var showInvalidError by rememberSaveable(currentLimit) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val hasUnsavedChanges = if (currentLimit == null) {
        amountText.isNotBlank()
    } else {
        amountText.toMoneyOrNull() != currentLimit
    }

    AppFormBottomSheet(
        title = stringResource(R.string.analytics_detail_limit_sheet_title, categoryName),
        onDismiss = onDismiss,
        modifier = modifier,
        primaryButtonText = stringResource(R.string.analytics_detail_limit_sheet_save),
        onPrimaryClick = {
            val parsed = amountText.toMoneyOrNull()
            if (parsed != null && parsed.isPositive) {
                onSave(parsed)
                true
            } else {
                showInvalidError = true
                false
            }
        },
        onSheetOpened = { focusRequester.requestFocus() },
        hasUnsavedChanges = hasUnsavedChanges,
    ) {
        Text(
            text = stringResource(R.string.analytics_detail_limit_sheet_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AmountInputField(
            value = amountText,
            onValueChange = { updated ->
                amountText = updated
                if (showInvalidError) {
                    showInvalidError = false
                }
            },
            label = stringResource(R.string.analytics_detail_limit_sheet_hint),
            focusRequester = focusRequester,
            isError = showInvalidError,
            errorMessage = if (showInvalidError) {
                stringResource(R.string.analytics_detail_limit_sheet_error_invalid)
            } else {
                null
            },
        )

        if (currentLimit != null) {
            val dismissSheet = LocalAppFormSheetDismiss.current
            AppDangerButton(
                text = stringResource(R.string.analytics_detail_limit_sheet_remove),
                isFilled = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onRemove()
                    dismissSheet()
                },
            )
        }
    }
}

/**
 * Превью шторки редактирования существующего лимита в светлой теме (с кнопкой удаления).
 */
@Preview(
    name = "Light — edit existing limit",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun EditCategoryLimitSheetEditLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            EditCategoryLimitSheet(
                categoryName = "Продукты",
                currentLimit = Money.parseOrNull("18000"),
                onSave = {},
                onRemove = {},
                onDismiss = {},
            )
        }
    }
}

/**
 * Превью шторки первичной установки лимита в тёмной теме (без кнопки удаления).
 */
@Preview(
    name = "Dark — set new limit",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun EditCategoryLimitSheetNewDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            EditCategoryLimitSheet(
                categoryName = "Кафе и рестораны",
                currentLimit = null,
                onSave = {},
                onRemove = {},
                onDismiss = {},
            )
        }
    }
}