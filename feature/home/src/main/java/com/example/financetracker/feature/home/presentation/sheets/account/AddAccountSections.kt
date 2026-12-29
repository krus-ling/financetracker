package com.example.financetracker.feature.home.presentation.sheets.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.financetracker.core.uikit.R as UiKitR
import com.example.financetracker.core.uikit.components.icon.AppIcons
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.components.account.AccountDetailBalanceCard
import com.example.financetracker.core.uikit.components.account.AccountIcon
import com.example.financetracker.core.uikit.components.account.AccountIconPickerSection
import com.example.financetracker.core.uikit.components.account.AccountStyle
import com.example.financetracker.core.uikit.components.account.AccountStyleRegistry
import com.example.financetracker.core.uikit.components.account.AccountTypeSelector
import com.example.financetracker.core.uikit.components.account.DefaultAccountSwitchRow
import com.example.financetracker.core.uikit.components.account.DeletedAccountBanner
import com.example.financetracker.core.uikit.components.input.AmountInputField
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.components.transaction.TransactionListRow
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.presentation.components.TransactionDayGroupView
import com.example.financetracker.feature.home.util.groupTransactionByDay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.collections.get

/** Количество последних операций в карточке предпросмотра счёта из корзины */
internal const val RecentDeletedTransactionsLimit = 5

/** Потокобезопасный форматтер даты удаления счёта */
internal val DeletedAccountDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

// =========================================================================
// ВСПОМОГАТЕЛЬНЫЕ ПОДКОМПОНЕНТЫ (SUB-COMPOSABLES)
// =========================================================================

/**
 * Экран полной истории операций удалённого счёта внутри шторки (режим «Все операции»).
 *
 * @param account Удалённый счёт, чьи операции просматриваются.
 * @param transactions Список операций по этому счёту.
 * @param categoriesMap Карта категорий по `id`.
 * @param accountsMap Карта всех счетов для разрешения отправителей и получателей переводов.
 */
@Composable
internal fun DeletedAccountTransactionsContent(
    account: Account,
    transactions: List<Transaction>,
    categoriesMap: Map<String, Category>,
    accountsMap: Map<String, Account>,
    isBalanceHidden: Boolean = false
) {
    val deletedSubtitle = remember(account.deletedAt) {
        account.deletedAt?.let { millis ->
            val date = Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            "Удалён: ${date.format(DeletedAccountDateFormatter)}"
        }
    }
    // Карточка баланса удалённого счёта
    AccountDetailBalanceCard(
        title = "Текущий баланс · ${account.type.title}",
        balance = account.balance,
        subtitle = deletedSubtitle,
        trailingContent = {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "В корзине",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        },
        isHidden = isBalanceHidden,
        accountStyle = AccountStyleRegistry.getStyle(account.iconRes, account.type)
    )
    // Информационный баннер корзины
    DeletedAccountBanner()
    // Заголовок ленты операций
    Text(
        text = "Операции",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
    val groupedDays = remember(transactions) {
        groupTransactionByDay(transactions)
    }
    if (transactions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "По этому счёту пока нет операций",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    } else {
        groupedDays.forEach { dayGroup ->
            // Передаём account = null, чтобы оба участника перевода разрешались из accountsMap
            TransactionDayGroupView(
                dayGroup = dayGroup,
                categoriesMap = categoriesMap,
                account = null,
                accountsMap = accountsMap,
                headerHorizontalPadding = 0.dp,
                trailingMode = TransactionTrailingMode.TIME,
                isAmountHidden = isBalanceHidden,
            )
        }
    }
}

/**
 * Секция восстановления найденного в корзине счёта с карточкой последних операций.
 *
 * @param account Найденный в корзине счёт.
 * @param transactions Загруженные операции по счёту.
 * @param isLoadingTransactions Флаг текущей загрузки операций из БД.
 * @param categoriesMap Карта категорий по `id`.
 * @param accountsMap Карта всех счетов по `id`.
 * @param onViewAllTransactions Переход к полному списку операций счёта.
 */
@Composable
internal fun DeletedAccountRestoreSection(
    account: Account,
    transactions: List<Transaction>,
    isLoadingTransactions: Boolean,
    categoriesMap: Map<String, Category>,
    accountsMap: Map<String, Account>,
    onViewAllTransactions: () -> Unit,
    isBalanceHidden: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val recentTransactions = remember(transactions) {
        transactions.take(RecentDeletedTransactionsLimit)
    }
    val deletedDateText = remember(account.deletedAt) {
        account.deletedAt?.let { millis ->
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(DeletedAccountDateFormatter)
        }
    }
    val summarySubtitle = if (deletedDateText != null) {
        stringResource(R.string.account_deleted_subtitle_with_date, account.type.title, deletedDateText)
    } else {
        account.type.title
    }

    // Сводная карточка найденного в корзине счёта
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccountIcon(
                iconRes = account.iconRes,
                accountType = account.type,
                size = 46.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summarySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AmountText(
                amount = account.balance,
                type = null,
                isHidden = isBalanceHidden,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
            )
        }
    }

    when {
        isLoadingTransactions -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = colors.primary
                )
            }
        }
        transactions.isEmpty() -> {
            Text(
                text = stringResource(R.string.account_recent_transactions_empty),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
            )
        }
        else -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.account_recent_transactions_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
                ) {
                    Column {
                        recentTransactions.forEachIndexed { index, tx ->
                            key(tx.id) {
                                TransactionListRow(
                                    transaction = tx,
                                    category = categoriesMap[tx.categoryId],
                                    account = accountsMap[tx.accountId] ?: account,
                                    targetAccount = accountsMap[tx.targetAccountId],
                                    trailingMode = TransactionTrailingMode.DATE,
                                    onClick = null,
                                    isAmountHidden = isBalanceHidden,
                                )
                                if (index < recentTransactions.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = colors.outlineVariant.copy(alpha = 0.35f),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClick = onViewAllTransactions)
                                .padding(vertical = 13.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.account_all_transactions_button, transactions.size),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = appColors.primaryAccent,
                            )
                            Icon(
                                painter = painterResource(AppIcons.ChevronRight),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = appColors.primaryAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Форма ввода параметров нового счёта.
 *
 * @param accountName Введённое название счёта.
 * @param isNameError Показывать ли ошибку пустого названия.
 * @param selectedType Выбранный тип счёта.
 * @param balanceText Введённая строка начального баланса.
 * @param isBalanceError Показывать ли ошибку некорректного баланса.
 * @param isDefault Назначить ли счёт счётом по умолчанию.
 * @param nameFocusRequester Контроллер фокуса для поля названия.
 * @param replacingDeletedAccountName Имя счёта из корзины, который будет удалён при перезаписи, или `null`.
 * @param selectedIconRes Сохранённый ключ иконки с цветами или `null` для стиля по типу.
 * @param onIconResChange Обновление сохранённого ключа при выборе иконки или цветов.
 * @param onNameChange Изменение названия счёта.
 * @param onTypeSelected Выбор типа счёта.
 * @param onBalanceChange Изменение текста баланса.
 * @param onDefaultChange Переключение флага «по умолчанию».
 * @param onBalanceCalculatorFocusChanged Уведомляет об изменении
 *   фокуса поля начального баланса для управления видимостью калькулятора.
 * @param onDone Действие по кнопке «Готово» на клавиатуре.
 */
@Composable
internal fun NewAccountFormSection(
    accountName: String,
    isNameError: Boolean,
    selectedType: AccountType,
    balanceText: String,
    isBalanceError: Boolean,
    isDefault: Boolean,
    nameFocusRequester: FocusRequester,
    replacingDeletedAccountName: String?,
    selectedIconRes: String?,
    onIconResChange: (String?) -> Unit,
    onNameChange: (String) -> Unit,
    onTypeSelected: (AccountType) -> Unit,
    onBalanceChange: (String) -> Unit,
    onDefaultChange: (Boolean) -> Unit,
    onBalanceCalculatorFocusChanged: ((Boolean) -> Unit)? = null,
    onDone: () -> Unit
) {
    val currentStyle = remember(selectedIconRes, selectedType) {
        AccountStyleRegistry.getStyle(selectedIconRes, selectedType)
    }
    val selectedIconKey = remember(selectedIconRes, selectedType) {
        AccountStyleRegistry.extractBaseKey(selectedIconRes)
            .ifBlank { AccountStyleRegistry.defaultIconKey(selectedType) }
    }

    var isStylePanelVisible by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        AccountIconPreviewBadge(
            style = currentStyle,
            onClick = {
                onDone()
                isStylePanelVisible = !isStylePanelVisible
            },
            modifier = Modifier.padding(top = 9.dp),
        )
        AppTextField(
            value = accountName,
            onValueChange = onNameChange,
            label = "Название счёта",
            placeholder = "Например, Наличные",
            modifier = Modifier.weight(1f),
            isError = isNameError,
            supportingText = {
                if (isNameError) {
                    Text("Введите название счёта")
                } else {
                    Text("${accountName.length}/$MaxAccountNameLength")
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            focusRequester = nameFocusRequester,
        )
    }
    AccountTypeSelector(
        selectedType = selectedType,
        onTypeSelected = onTypeSelected,
    )
    AccountFormIconPicker(
        selectedIconKey = selectedIconKey,
        currentStyle = currentStyle,
        onIconResChange = onIconResChange,
        onClearFocus = onDone,
        isStylePanelVisible = isStylePanelVisible,
        onStylePanelVisibleChange = { isStylePanelVisible = it }
    )
    AmountInputField(
        value = balanceText,
        onValueChange = onBalanceChange,
        label = "Начальный баланс",
        isError = isBalanceError,
        errorMessage = "Укажите баланс, например 0",
        enableCalculator = true,
        allowNegative = true,
        onCalculatorFocusChanged = onBalanceCalculatorFocusChanged,
        onDone = onDone
    )
    DefaultAccountSwitchRow(
        isDefault = isDefault,
        onCheckedChange = onDefaultChange
    )
    if (!replacingDeletedAccountName.isNullOrBlank()) {
        PurgeDeletedAccountWarningBanner(accountName = replacingDeletedAccountName)
    }
}

/**
 * Передаёт выбранную иконку и цвета в форму счёта в формате [AccountStyleRegistry].
 * При выборе банковского логотипа закрывает панель настройки цветов.
 */
@Composable
internal fun AccountFormIconPicker(
    selectedIconKey: String,
    currentStyle: AccountStyle,
    onIconResChange: (String) -> Unit,
    onClearFocus: () -> Unit,
    isStylePanelVisible: Boolean,
    onStylePanelVisibleChange: (Boolean) -> Unit,
) {

    AccountIconPickerSection(
        selectedIconKey = selectedIconKey,
        selectedIconResId = currentStyle.iconResId,
        backgroundColor = currentStyle.backgroundColor,
        iconColor = currentStyle.iconColor,
        isStylePanelVisible = isStylePanelVisible,
        onIconClick = { option ->
            if (option.isBank) {
                onStylePanelVisibleChange(false)
                onIconResChange(option.key)
            } else {
                val style = if (currentStyle.isBrandBadge) option.defaultStyle else currentStyle
                onIconResChange(
                    AccountStyleRegistry.encodeIconRes(option.key, style.backgroundColor, style.iconColor)
                )
            }
        },
        onToggleStylePanel = { onStylePanelVisibleChange(!isStylePanelVisible) },
        onBackgroundPresetClick = { preset ->
            onIconResChange(
                AccountStyleRegistry.encodeIconRes(
                    selectedIconKey,
                    preset.backgroundColor,
                    preset.defaultIconColor,
                )
            )
        },
        onIconPresetClick = { color ->
            onIconResChange(
                AccountStyleRegistry.encodeIconRes(selectedIconKey, currentStyle.backgroundColor, color)
            )
        },
        onCustomColorsApplied = { background, foreground ->
            onIconResChange(AccountStyleRegistry.encodeIconRes(selectedIconKey, background, foreground))
        },
        onClearFocus = onClearFocus,
    )
}

/** Показывает иконку счёта. Для обычной иконки бейдж палитры открывает настройки цвета. */
@Composable
internal fun AccountIconPreviewBadge(
    style: AccountStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditable = !style.isBrandBadge
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(54.dp)
            .then(
                if (isEditable) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        AccountIcon(
            style = style,
            size = 50.dp,
            modifier = if (isEditable) {
                Modifier
                    .clip(CircleShape)
                    .indication(interactionSource, ripple())
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        shape = CircleShape,
                    )
            } else {
                Modifier
            },
        )

        if (isEditable) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(AppIcons.Palette),
                    contentDescription = stringResource(UiKitR.string.account_icon_show_colors),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

/**
 * Предупреждающий баннер о безвозвратном удалении счёта из корзины при создании счёта с тем же именем.
 */
@Composable
private fun PurgeDeletedAccountWarningBanner(accountName: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(AppIcons.Delete),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.account_purge_warning, accountName),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}