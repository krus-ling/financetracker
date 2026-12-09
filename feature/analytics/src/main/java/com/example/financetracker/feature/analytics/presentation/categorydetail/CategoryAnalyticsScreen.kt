package com.example.financetracker.feature.analytics.presentation.categorydetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.text.DateHeader
import com.example.financetracker.core.uikit.components.transaction.TransactionListRow
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.error.toMessage
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryAnalyticsHeroCard
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryMonthlyLimitCard
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategorySixMonthsBarChartCard
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.EditCategoryLimitSheet
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsEmptyStateCard
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import com.example.financetracker.feature.analytics.presentation.formatPeriodTitle
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import com.example.financetracker.feature.analytics.presentation.toBudgetLimitItemUi
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Stateful-экран детальной аналитики категории, подключающий [CategoryAnalyticsViewModel] из Koin.
 *
 * @param categoryId Идентификатор анализируемой категории.
 * @param periodType Тип выбранного периода.
 * @param periodStartDate Начальная дата периода (включительно).
 * @param periodEndDate Конечная дата периода (включительно).
 * @param onBack Колбэк возврата на предыдущий экран.
 * @param modifier Внешний [Modifier] экрана.
 * @param isBalanceHidden Признак скрытия денежных сумм маской.
 * @param onTransactionClick Колбэк нажатия на операцию в списке.
 * @param viewModel Экземпляр [CategoryAnalyticsViewModel], предоставляемый Koin с ключом по параметрам.
 */
@Composable
fun CategoryAnalyticsScreen(
    categoryId: String,
    periodType: AnalyticsPeriodType,
    periodStartDate: LocalDate,
    periodEndDate: LocalDate,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onTransactionClick: (Transaction) -> Unit = {},
    viewModel: CategoryAnalyticsViewModel = koinViewModel(
        key = "$categoryId:$periodType:$periodStartDate:$periodEndDate",
        parameters = { parametersOf(categoryId, periodType, periodStartDate, periodEndDate) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CategoryAnalyticsScreenContent(
        uiState = uiState,
        onBack = onBack,
        modifier = modifier,
        isBalanceHidden = isBalanceHidden,
        onBarClick = viewModel::selectBar,
        onUpdateBudgetLimit = viewModel::updateBudgetLimit,
        onClearError = viewModel::clearError,
        onTransactionClick = onTransactionClick,
    )
}

/**
 * Stateless-контент экрана детальной аналитики категории.
 *
 * @param uiState Текущее UI-состояние экрана категории.
 * @param onBack Колбэк возврата назад.
 * @param modifier Внешний [Modifier] для [Scaffold].
 * @param isBalanceHidden Признак скрытия денежных сумм.
 * @param onBarClick Колбэк выбора столбца 6-месячного графика.
 * @param onUpdateBudgetLimit Колбэк сохранения или удаления (`null`) месячного лимита.
 * @param onClearError Колбэк сброса показанной ошибки.
 * @param onTransactionClick Колбэк нажатия на операцию.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryAnalyticsScreenContent(
    uiState: CategoryAnalyticsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onBarClick: (Int) -> Unit = {},
    onUpdateBudgetLimit: (Money?) -> Unit = {},
    onClearError: () -> Unit = {},
    onTransactionClick: (Transaction) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val layoutDirection = LocalLayoutDirection.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showLimitSheet by rememberSaveable { mutableStateOf(false) }

    val currentOnClearError by rememberUpdatedState(onClearError)
    val errorMessage = uiState.error?.let { stringResource(it.toMessage()) }
    LaunchedEffect(uiState.error, errorMessage) {
        if (uiState.error != null && errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            currentOnClearError()
        }
    }

    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val yearText = stringResource(R.string.analytics_period_year_format, uiState.periodStartDate.year)
    val periodTitle = remember(uiState.periodType, uiState.periodStartDate, uiState.periodEndDate, yearText) {
        formatPeriodTitle(
            type = uiState.periodType,
            startDate = uiState.periodStartDate,
            endDate = uiState.periodEndDate,
            yearText = yearText,
        )
    }
    val limitMonthLabel = remember(uiState.limitMonth) { formatMonthLabel(uiState.limitMonth) }
    val today = remember { LocalDate.now() }
    val todayLabel = stringResource(R.string.analytics_detail_today)
    val yesterdayLabel = stringResource(R.string.analytics_detail_yesterday)

    val limitProgress = uiState.limitProgress
    val limitItem = limitProgress?.toBudgetLimitItemUi(isBalanceHidden)
    val sixMonthBars = uiState.toSixMonthBarsUi(isBalanceHidden)
    val chartLimitMinorUnits = if (uiState.canManageLimit && limitProgress != null) {
        limitProgress.limit.minorUnits
    } else null
    val chartLimitText = if (uiState.canManageLimit && limitProgress != null) {
        formatMoneyText(limitProgress.limit, isBalanceHidden, hiddenPlaceholder)
    } else null

    val topBarTitle = when {
        uiState.category != null -> uiState.category.name
        uiState.isLoading -> ""
        else -> stringResource(R.string.analytics_detail_category_not_found)
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topBarTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.analytics_detail_back_cd),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    scrolledContainerColor = colors.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "hero") {
                CategoryAnalyticsHeroCard(
                    iconRes = uiState.category?.iconRes,
                    periodTitle = periodTitle,
                    totalAmountText = formatMoneyText(uiState.periodTotal, isBalanceHidden, hiddenPlaceholder),
                    sharePercent = uiState.sharePercent,
                    transactionCount = uiState.transactionCount,
                    averageCheckText = formatMoneyText(uiState.averageCheck, isBalanceHidden, hiddenPlaceholder),
                    isIncome = uiState.category?.type == CategoryType.INCOME,
                )
            }

            if (uiState.canManageLimit) {
                item(key = "limit") {
                    CategoryMonthlyLimitCard(
                        monthLabel = limitMonthLabel,
                        limitItem = limitItem,
                        onEditLimitClick = { showLimitSheet = true },
                    )
                }
            }

            item(key = "six_months") {
                CategorySixMonthsBarChartCard(
                    bars = sixMonthBars,
                    selectedIndex = uiState.selectedBarIndex,
                    onBarClick = onBarClick,
                    limitMinorUnits = chartLimitMinorUnits,
                    limitText = chartLimitText,
                )
            }

            item(key = "ops_header") {
                OperationsSectionHeader(transactionCount = uiState.transactionCount)
            }

            if (!uiState.isLoading && uiState.dayGroups.isEmpty()) {
                item(key = "ops_empty") {
                    AnalyticsEmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = stringResource(R.string.analytics_detail_operations_empty_title),
                        description = stringResource(R.string.analytics_detail_operations_empty_desc),
                    )
                }
            } else {
                items(
                    items = uiState.dayGroups,
                    key = { it.date.toEpochDay() },
                ) { group ->
                    CategoryDayGroupSection(
                        group = group,
                        title = formatDayGroupTitle(group.date, today, todayLabel, yesterdayLabel),
                        category = uiState.category,
                        accountsById = uiState.accountsById,
                        isBalanceHidden = isBalanceHidden,
                        onTransactionClick = onTransactionClick,
                    )
                }
            }
        }
    }

    val category = uiState.category
    if (showLimitSheet && category != null) {
        EditCategoryLimitSheet(
            categoryName = category.name,
            currentLimit = category.budgetLimit,
            onSave = onUpdateBudgetLimit,
            onRemove = { onUpdateBudgetLimit(null) },
            onDismiss = { showLimitSheet = false },
        )
    }
}

/**
 * Заголовок секции операций категории со счётчиком количества операций справа.
 *
 * @param transactionCount Количество операций за период.
 * @param modifier Внешний [Modifier] для строки заголовка.
 */
@Composable
private fun OperationsSectionHeader(
    transactionCount: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.analytics_detail_operations_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        Surface(
            shape = CircleShape,
            color = colors.surfaceVariant,
        ) {
            Text(
                text = stringResource(R.string.analytics_detail_operations_badge, transactionCount),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Дневная секция операций: заголовок [DateHeader] и карточка со строками [TransactionListRow].
 *
 * @param group Модель группы операций за один день.
 * @param title Отформатированный заголовок дня.
 * @param category Текущая категория экрана.
 * @param accountsById Словарь счетов по `id` (включая удалённые).
 * @param isBalanceHidden Признак скрытия денежных сумм.
 * @param onTransactionClick Колбэк нажатия на строку операции.
 * @param modifier Внешний [Modifier] секции.
 */
@Composable
private fun CategoryDayGroupSection(
    group: CategoryDayGroup,
    title: String,
    category: Category?,
    accountsById: Map<String, Account>,
    isBalanceHidden: Boolean,
    onTransactionClick: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DateHeader(
            title = title,
            dailyTotal = group.dailyTotal,
            horizontalPadding = 4.dp,
            isAmountHidden = isBalanceHidden,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                group.transactions.forEachIndexed { index, tx ->
                    TransactionListRow(
                        transaction = tx,
                        category = category,
                        account = tx.accountId?.let(accountsById::get),
                        trailingMode = TransactionTrailingMode.TIME,
                        onClick = { onTransactionClick(tx) },
                        isAmountHidden = isBalanceHidden,
                    )
                    if (index < group.transactions.lastIndex) {
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Детали категории — светлая", widthDp = 360, heightDp = 1200, locale = "ru")
@Composable
private fun CategoryAnalyticsScreenLightPreview() {
    CategoryAnalyticsScreenPreview(darkTheme = false)
}

@Preview(name = "Детали категории — тёмная", widthDp = 360, heightDp = 1200, locale = "ru")
@Composable
private fun CategoryAnalyticsScreenDarkPreview() {
    CategoryAnalyticsScreenPreview(darkTheme = true)
}

@Composable
private fun CategoryAnalyticsScreenPreview(darkTheme: Boolean) {
    val zone = ZoneId.systemDefault()
    val day = LocalDate.of(2026, 5, 15)
    val account = Account(id = "acc_1", name = "Тинькофф Black", balance = Money.ofMajor(45_000L))
    val category = Category(
        id = "groceries",
        name = "Продукты",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_groceries",
        budgetLimit = Money.ofMajor(20_000L),
    )
    val txs = listOf(
        Transaction(
            id = "tx_1",
            amount = Money.ofMajor(2_450L),
            type = TransactionType.EXPENSE,
            categoryId = "groceries",
            accountId = "acc_1",
            dateTime = day.atTime(18, 30).atZone(zone).toInstant().toEpochMilli(),
            note = "Перекрёсток на Ленина",
        ),
        Transaction(
            id = "tx_2",
            amount = Money.ofMajor(890L),
            type = TransactionType.EXPENSE,
            categoryId = "groceries",
            accountId = "acc_1",
            dateTime = day.atTime(12, 15).atZone(zone).toInstant().toEpochMilli(),
            note = "ВкусВилл",
        ),
    )
    val state = CategoryAnalyticsUiState(
        category = category,
        periodType = AnalyticsPeriodType.MONTH,
        periodStartDate = LocalDate.of(2026, 5, 1),
        periodEndDate = LocalDate.of(2026, 5, 31),
        limitMonth = YearMonth.of(2026, 5),
        periodTotal = Money.ofMajor(20_900L),
        sharePercent = 42,
        transactionCount = 14,
        averageCheck = Money.ofMajor(1_492L),
        limitProgress = BudgetLimitProgress(
            categoryId = "groceries",
            name = "Продукты",
            iconRes = "ic_category_groceries",
            spent = Money.ofMajor(20_900L),
            limit = Money.ofMajor(20_000L),
            remaining = Money.ofMajor(-900L),
            percent = 105,
            progress = 1.045f,
            status = BudgetLimitStatus.EXCEEDED,
        ),
        canManageLimit = true,
        monthlyBars = listOf(
            CategoryMonthBar(YearMonth.of(2025, 12), Money.ofMajor(14_200L), false, null),
            CategoryMonthBar(YearMonth.of(2026, 1), Money.ZERO, false, null),
            CategoryMonthBar(YearMonth.of(2026, 2), Money.ofMajor(11_500L), false, null),
            CategoryMonthBar(YearMonth.of(2026, 3), Money.ofMajor(16_800L), false, 46),
            CategoryMonthBar(YearMonth.of(2026, 4), Money.ofMajor(15_400L), false, -8),
            CategoryMonthBar(YearMonth.of(2026, 5), Money.ofMajor(20_900L), true, 36),
        ),
        selectedBarIndex = 5,
        dayGroups = listOf(CategoryDayGroup(day, Money.ofMajor(-3_340L), txs)),
        accountsById = mapOf(account.id to account),
        isLoading = false,
    )

    FinancetrackerTheme(darkTheme = darkTheme) {
        CategoryAnalyticsScreenContent(uiState = state, onBack = {})
    }
}