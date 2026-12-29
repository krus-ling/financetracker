package com.example.financetracker.feature.home.presentation.sheets.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.account.AccountStyleRegistry
import com.example.financetracker.core.uikit.components.account.AccountTypeSelector
import com.example.financetracker.core.uikit.components.account.DefaultAccountSwitchRow
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.input.AmountInputField
import com.example.financetracker.core.uikit.components.input.AnimatedAmountCalculatorKeyboard
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.core.uikit.util.evaluateToMoneyOrNull

/** Отображаемые названия поддерживаемых валют */
private val CurrencyDisplayTitles = mapOf(
    "RUB" to "RUB · Российский рубль",
    "USD" to "USD · Доллар США",
    "EUR" to "EUR · Евро",
)

// =========================================================================
// 1. ОСНОВНЫЕ КОМПОНЕНТЫ ЭКРАНА (ENTRY POINTS)
// =========================================================================

/**
 * Модальная шторка редактирования существующего счёта.
 *
 * Позволяет изменить название (до 30 символов), тип и иконку счёта, текущий баланс (включая отрицательный)
 * и статус «по умолчанию». Валюта счёта заблокирована для редактирования.
 * Кнопка сохранения активна только при валидных полях и наличии изменений.
 *
 * @param account Текущая модель редактируемого счёта.
 * @param onDismiss Закрытие шторки без сохранения.
 * @param onSave Сохранение обновлённой модели счёта.
 */
@Composable
fun EditAccountBottomSheet(
    account: Account,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit
) {
    EditAccountBottomSheetContent(
        account = account,
        onDismiss = onDismiss,
        onSave = onSave
    )
}

/**
 * Внутренняя презентационная реализация шторки редактирования счёта (используется и в Preview).
 */
@Composable
private fun EditAccountBottomSheetContent(
    account: Account,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
    initialName: String = account.name,
    initialBalance: String = if (account.balance.isZero) "" else
        AmountFormatter.formatForInput(account.balance),
) {
    // Поля формы (сохраняются при повороте экрана)
    var name by rememberSaveable(account.id) { mutableStateOf(initialName) }
    var type by rememberSaveable(account.id) { mutableStateOf(account.type) }
    var balance by rememberSaveable(account.id) { mutableStateOf(initialBalance) }
    var isDefault by rememberSaveable(account.id) { mutableStateOf(account.isDefault) }
    var isSubmitting by remember { mutableStateOf(false) }
    var iconRes by rememberSaveable(account.id) { mutableStateOf(account.iconRes) }
    var isStylePanelVisible by remember { mutableStateOf(false) }
    var isCalculatorVisible by remember { mutableStateOf(false) }
    val currentStyle = remember(iconRes, type) {
        AccountStyleRegistry.getStyle(iconRes, type)
    }
    val selectedIconKey = remember(iconRes, type) {
        AccountStyleRegistry.extractBaseKey(iconRes)
            .ifBlank { AccountStyleRegistry.defaultIconKey(type) }
    }

    // Валидация и вычисляемые значения
    val validBalance = remember(balance) {
        if (balance.isBlank()) {
            Money.ZERO
        } else {
            balance.evaluateToMoneyOrNull(allowNegative = true)
        }
    }
    val trimmedName = name.trim()
    val isNameValid = trimmedName.isNotEmpty()
    val isBalanceValid = validBalance != null
    val hasChanges = trimmedName != account.name.trim() ||
            type != account.type ||
            validBalance != account.balance ||
            iconRes != account.iconRes ||
            isDefault != account.isDefault
    val hasUnsavedChanges = hasChanges || name != account.name || balance != initialBalance
    val canSave = isNameValid && isBalanceValid && hasChanges && !isSubmitting

    val currencyDisplay = remember(account.currency) {
        getCurrencyDisplayTitle(account.currency)
    }

    AppFormBottomSheet(
        title = "Редактирование счёта",
        hasUnsavedChanges = hasUnsavedChanges,
        primaryButtonText = "Сохранить",
        isPrimaryEnabled = canSave,
        onPrimaryClick = {
            if (!canSave) {
                false
            } else {
                isSubmitting = true
                onSave(
                    account.copy(
                        name = trimmedName,
                        type = type,
                        balance = validBalance,
                        isDefault = isDefault,
                        iconRes = iconRes
                    )
                )
                true
            }
        },
        isBottomKeyboardVisible = isCalculatorVisible,
        bottomKeyboardContent = { clearFocus ->
            AnimatedAmountCalculatorKeyboard(
                visible = isCalculatorVisible,
                expression = balance,
                onExpressionChange = { balance = it },
                onDone = clearFocus,
                allowNegative = true,
            )
        },
        onDismiss = onDismiss,
    ) { clearFocus ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            AccountIconPreviewBadge(
                style = currentStyle,
                onClick = {
                    clearFocus()
                    isStylePanelVisible = !isStylePanelVisible
                },
                modifier = Modifier.padding(top = 9.dp),
            )
            AppTextField(
                value = name,
                onValueChange = { if (it.length <= MaxAccountNameLength) name = it },
                label = "Название",
                placeholder = "Например, Основная карта",
                modifier = Modifier.weight(1f),
                isError = !isNameValid,
                supportingText = {
                    if (!isNameValid) {
                        Text("Название не может быть пустым")
                    } else {
                        Text("${name.length}/${MaxAccountNameLength}")
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }

        AccountTypeSelector(
            selectedType = type,
            onTypeSelected = { type = it },
        )

        AccountFormIconPicker(
            selectedIconKey = selectedIconKey,
            currentStyle = currentStyle,
            onIconResChange = { iconRes = it },
            onClearFocus = clearFocus,
            isStylePanelVisible = isStylePanelVisible,
            onStylePanelVisibleChange = { isStylePanelVisible = it }
        )

        // Валюта (заблокирована для редактирования)
        AppTextField(
            value = currencyDisplay,
            onValueChange = {},
            label = "Валюта",
            readOnly = true,
            enabled = false,
            trailingIcon = {
                Icon(
                    painter = painterResource(AppIcons.Lock),
                    contentDescription = "Валюта заблокирована"
                )
            },
            supportingText = { Text("Валюту нельзя изменить: по счёту есть операции") }
        )

        // Текущий баланс
        AmountInputField(
            value = balance,
            onValueChange = { balance = it },
            label = "Текущий баланс",
            isError = !isBalanceValid,
            errorMessage = "Укажите баланс, например 0",
            enableCalculator = true,
            allowNegative = true,
            onCalculatorFocusChanged = { isCalculatorVisible = it },
            onDone = clearFocus,
            modifier = Modifier.fillMaxWidth()
        )

        // Статус "по умолчанию"
        DefaultAccountSwitchRow(
            isDefault = isDefault,
            onCheckedChange = { isDefault = it }
        )
    }
}

/**
 * Возвращает локализованное отображаемое название валюты по её ISO-коду.
 */
private fun getCurrencyDisplayTitle(currency: String): String {
    val normalized = currency.uppercase()
    return CurrencyDisplayTitles[normalized] ?: "$normalized · Валюта"
}

// =========================================================================
// 2. PREVIEWS & ТЕСТОВЫЕ ДАННЫЕ
// =========================================================================

private val previewEditAccount = Account(
    id = "1",
    name = "Основная карта",
    balance = Money(125_000_00L),
    currency = "RUB",
    type = AccountType.CARD,
    isDefault = true
)
/** Редактирование счёта без внесённых изменений в светлой теме. */
@Preview(name = "1. Без изменений - Светлая", showBackground = true)
@Composable
private fun EditAccountBottomSheetPreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditAccountBottomSheetContent(
            account = previewEditAccount,
            onDismiss = {},
            onSave = {}
        )
    }
}
/** Редактирование счёта без внесённых изменений в тёмной теме. */
@Preview(name = "2. Без изменений - Тёмная", showBackground = true)
@Composable
private fun EditAccountBottomSheetDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        EditAccountBottomSheetContent(
            account = previewEditAccount.copy(isDefault = false, iconRes = "ic_bank_tbank"),
            onDismiss = {},
            onSave = {}
        )
    }
}
/** Ошибки валидации имени и баланса в форме счёта. */
@Preview(name = "3. Ошибки валидации", showBackground = true)
@Composable
private fun EditAccountValidationErrorsPreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditAccountBottomSheetContent(
            account = previewEditAccount,
            initialName = "",
            initialBalance = ".",
            onDismiss = {},
            onSave = {}
        )
    }
}
/** Редактирование счёта с исходной валютой USD и изменёнными полями. */
@Preview(name = "4. Изменён счёт (USD) - Светлая", showBackground = true)
@Composable
private fun EditAccountModifiedUsdPreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditAccountBottomSheetContent(
            account = previewEditAccount.copy(
                name = "Валютный",
                currency = "USD",
                type = AccountType.SAVINGS,
                isDefault = false
            ),
            initialName = "Долларовая копилка",
            initialBalance = "1500",
            onDismiss = {},
            onSave = {}
        )
    }
}
/** Редактирование счёта с отрицательным балансом. */
@Preview(name = "5. Отрицательный баланс - Светлая", showBackground = true)
@Composable
private fun EditAccountNegativeBalancePreview() {
    FinancetrackerTheme(darkTheme = false) {
        EditAccountBottomSheetContent(
            account = previewEditAccount.copy(balance = Money(-530_00L)),
            initialName = "Кредитная карта",
            onDismiss = {},
            onSave = {}
        )
    }
}