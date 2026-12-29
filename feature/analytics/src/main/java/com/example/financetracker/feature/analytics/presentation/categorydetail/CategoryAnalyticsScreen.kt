package com.example.financetracker.feature.analytics.presentation.categorydetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.card.GroupedCardRow
import com.example.financetracker.core.uikit.components.card.groupedCardRowPosition
import com.example.financetracker.core.uikit.components.category.EditCategoryLimitSheet
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.state.AppEmptyStateCard
import com.example.financetracker.core.uikit.components.text.DateHeader
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarCollapseDistance
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.components.transaction.TransactionListRow
import com.example.financetracker.core.uikit.components.transaction.TransactionTrailingMode
import com.example.financetracker.core.uikit.error.toMessage
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.domain.CategoryBottomInsight
import com.example.financetracker.feature.analytics.domain.CategoryChartEngine
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.InsightScopeKind
import com.example.financetracker.feature.analytics.presentation.BudgetLimitProgress
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryAdaptiveChartCard
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryAnalyticsHeroCard
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryAverageDetailsSheet
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryBudgetDetailsSheet
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryChartHelpSheet
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryChartWindowSheet
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryComparisonDetailsSheet
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryInsightsSection
import com.example.financetracker.feature.analytics.presentation.categorydetail.components.CategoryPeriodPickerSheet
import com.example.financetracker.feature.analytics.presentation.formatMoneyText
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import com.example.financetracker.feature.analytics.presentation.toBudgetLimitItemUi
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

/** Активная шторка детального экрана категории. */
private enum class ActiveDetailSheet { PERIOD, BUDGET, EDIT_LIMIT, COMPARISON, AVERAGE, CHART_WINDOW, HELP }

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
    onRegisterBackHandler: ((() -> Unit)?) -> Unit = {},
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
        onSelectPeriodPreset = viewModel::selectPeriodPreset,
        onSelectCustomPeriod = viewModel::selectCustomPeriod,
        onSelectScale = viewModel::selectChartScale,
        onZoom = viewModel::zoomChart,
        onPan = viewModel::panChart,
        onToggleBarFocus = viewModel::toggleBarFocus,
        onClearFocus = viewModel::clearBarFocus,
        onJumpToPeak = viewModel::jumpToPeak,
        onJumpToPeriodEnd = viewModel::jumpToPeriodEnd,
        onUpdateBudgetLimit = viewModel::updateBudgetLimit,
        onClearError = viewModel::clearError,
        onTransactionClick = onTransactionClick,
        onRegisterBackHandler = onRegisterBackHandler,
    )
}

/**
 * Stateless-контент экрана детальной аналитики категории.
 *
 * @param uiState Текущее UI-состояние экрана категории.
 * @param onBack Колбэк возврата назад.
 * @param modifier Внешний [Modifier] для [Scaffold].
 * @param isBalanceHidden Признак скрытия денежных сумм.
 * @param onSelectPeriodPreset Выбирает базовый период через пресет.
 * @param onSelectCustomPeriod Выбирает диапазон дат из календаря.
 * @param onSelectScale Переключает масштаб графика.
 * @param onZoom Переключает масштаб щипком с горизонтальным якорем.
 * @param onPan Сдвигает окно на указанное число столбцов.
 * @param onToggleBarFocus Выбирает столбец или снимает фокус при повторном нажатии.
 * @param onClearFocus Возвращает сводку к базовому периоду.
 * @param onJumpToPeak Переводит график к дате или месяцу максимума.
 * @param onJumpToPeriodEnd Возвращает окно к концу базового периода.
 * @param today Текущая локальная дата для выбора и подписей периодов.
 * @param onUpdateBudgetLimit Колбэк сохранения или удаления (`null`) месячного лимита.
 * @param onClearError Колбэк сброса показанной ошибки.
 * @param onTransactionClick Колбэк нажатия на операцию.
 */
@Composable
fun CategoryAnalyticsScreenContent(
    uiState: CategoryAnalyticsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onSelectPeriodPreset: (CategoryPeriodPreset) -> Unit = {},
    onSelectCustomPeriod: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onSelectScale: (CategoryChartScale) -> Unit = {},
    onZoom: (CategoryChartScale, Float) -> Unit = { _, _ -> },
    onPan: (Int) -> Unit = {},
    onToggleBarFocus: (Long) -> Unit = {},
    onClearFocus: () -> Unit = {},
    onJumpToPeak: () -> Unit = {},
    onJumpToPeriodEnd: () -> Unit = {},
    today: LocalDate = LocalDate.now(),
    onUpdateBudgetLimit: (Money?) -> Unit = {},
    onClearError: () -> Unit = {},
    onTransactionClick: (Transaction) -> Unit = {},
    onRegisterBackHandler: ((() -> Unit)?) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val layoutDirection = LocalLayoutDirection.current
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSheet by rememberSaveable { mutableStateOf<ActiveDetailSheet?>(null) }
    val density = LocalDensity.current
    val collapseDistancePx = with(density) { CompactTopBarCollapseDistance.toPx() }

    val listState = rememberLazyListState()
    val collapseFractionState = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(listState.isScrollInProgress, collapseDistancePx) {
        if (!listState.isScrollInProgress) {
            val offset = listState.firstVisibleItemScrollOffset
            if (listState.firstVisibleItemIndex == 0 && offset in 1 until collapseDistancePx.toInt()) {
                listState.animateScrollToItem(0)
            }
        }
    }

    val currentOnClearError by rememberUpdatedState(onClearError)
    val currentOnClearFocus by rememberUpdatedState(onClearFocus)
    val currentOnRegisterBackHandler by rememberUpdatedState(onRegisterBackHandler)
    val hasChartFocus = uiState.activeScope.isFromChartFocus
    DisposableEffect(hasChartFocus) {
        currentOnRegisterBackHandler(if (hasChartFocus) ({ currentOnClearFocus() }) else null)
        onDispose { currentOnRegisterBackHandler(null) }
    }
    val errorMessage = uiState.error?.let { stringResource(it.toMessage()) }
    LaunchedEffect(uiState.error, errorMessage) {
        if (uiState.error != null && errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            currentOnClearError()
        }
    }

    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val yearFormat = stringResource(R.string.analytics_detail_year_format)
    val chartPeriodEnd = minOf(uiState.basePeriodEndDate, today)
        .coerceAtLeast(uiState.basePeriodStartDate)
    val periodTitle = formatScopeChipLabel(uiState.activeScope, chartPeriodEnd, yearFormat)
    val limitMonthName = formatMonthNameLowercase(uiState.limitMonth)
    val todayLabel = stringResource(R.string.analytics_detail_today)
    val yesterdayLabel = stringResource(R.string.analytics_detail_yesterday)
    val isIncome = uiState.category?.type == CategoryType.INCOME
    val limitProgress = uiState.limitProgress
    val limitItem = limitProgress?.toBudgetLimitItemUi(isBalanceHidden)
    val chartLimitText = limitProgress?.let {
        formatMoneyText(it.limit, isBalanceHidden, hiddenPlaceholder)
    }

    val topBarTitle = when {
        uiState.category != null -> uiState.category.name
        uiState.isLoading -> ""
        else -> stringResource(R.string.analytics_detail_category_not_found)
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                    top = CompactTopBarHeight + 4.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                ),
            ) {
                item(key = "hero", contentType = "hero") {
                    CategoryAnalyticsHeroCard(
                        iconRes = uiState.category?.iconRes,
                        periodTitle = periodTitle,
                        totalAmountText = formatMoneyText(
                            uiState.periodTotal,
                            isBalanceHidden,
                            hiddenPlaceholder
                        ),
                        sharePercent = uiState.sharePercent,
                        transactionCount = uiState.transactionCount,
                        averageCheckText = formatMoneyText(
                            uiState.averageCheck,
                            isBalanceHidden,
                            hiddenPlaceholder
                        ),
                        isIncome = isIncome,
                        isPeriodFocused = uiState.activeScope.isFromChartFocus,
                        onPeriodClick = { activeSheet = ActiveDetailSheet.PERIOD },
                        onClearFocus = onClearFocus,
                        canManageLimit = uiState.canManageLimit,
                        limitMonthName = limitMonthName,
                        limitItem = limitItem,
                        onLimitClick = {
                            activeSheet =
                                if (limitItem != null) ActiveDetailSheet.BUDGET else ActiveDetailSheet.EDIT_LIMIT
                        },
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }

                uiState.chartWindow?.let { window ->
                    item(key = "chart", contentType = "chart") {
                        CategoryAdaptiveChartCard(
                            window = window,
                            focusedBucketKey = uiState.focusedBucketKey,
                            periodEnd = chartPeriodEnd,
                            isBalanceHidden = isBalanceHidden,
                            onSelectScale = onSelectScale,
                            onZoom = onZoom,
                            onPan = onPan,
                            onToggleBarFocus = onToggleBarFocus,
                            onClearFocus = onClearFocus,
                            onWindowTitleClick = { activeSheet = ActiveDetailSheet.CHART_WINDOW },
                            limitMinorUnits = limitProgress?.limit?.minorUnits,
                            limitText = chartLimitText,
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                    }
                }

                uiState.insights?.let { insights ->
                    item(key = "insights", contentType = "insights") {
                        CategoryInsightsSection(
                            insights = insights,
                            scopeLabel = periodTitle,
                            limitMonthName = limitMonthName,
                            today = today,
                            isIncome = isIncome,
                            isBalanceHidden = isBalanceHidden,
                            onClearFocus = onClearFocus,
                            onAverageClick = { activeSheet = ActiveDetailSheet.AVERAGE },
                            onPeakClick = {
                                onJumpToPeak()
                                if (uiState.chartWindow != null) {
                                    coroutineScope.launch { listState.animateScrollToItem(index = 1) }
                                }
                            },
                            onBudgetClick = { activeSheet = ActiveDetailSheet.BUDGET },
                            onComparisonClick = { activeSheet = ActiveDetailSheet.COMPARISON },
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                    }
                }

                item(key = "ops_header", contentType = "ops_header") {
                    OperationsSectionHeader(
                        transactionCount = uiState.transactionCount,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }

                if (!uiState.isLoading && uiState.dayGroups.isEmpty()) {
                    item(key = "ops_empty", contentType = "ops_empty") {
                        AppEmptyStateCard(
                            iconRes = AppIcons.Receipt,
                            title = stringResource(R.string.analytics_detail_operations_empty_title),
                            description = stringResource(R.string.analytics_detail_operations_empty_desc),
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                    }
                } else {
                    uiState.dayGroups.forEach { group ->
                        val epochDay = group.date.toEpochDay()
                        item(
                            key = "day_header_$epochDay",
                            contentType = "day_header",
                        ) {
                            DateHeader(
                                title = formatDayGroupTitle(
                                    group.date,
                                    today,
                                    todayLabel,
                                    yesterdayLabel,
                                ),
                                dailyTotal = group.dailyTotal,
                                horizontalPadding = 4.dp,
                                isAmountHidden = isBalanceHidden,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }

                        if (group.transactions.isNotEmpty()) {
                            val lastIndex = group.transactions.lastIndex
                            itemsIndexed(
                                items = group.transactions,
                                key = { _, tx -> tx.id },
                                contentType = { _, _ -> "transaction_row" },
                            ) { index, tx ->
                                GroupedCardRow(
                                    position = groupedCardRowPosition(index, lastIndex),
                                ) {
                                    TransactionListRow(
                                        transaction = tx,
                                        category = uiState.category,
                                        account = tx.accountId?.let(uiState.accountsById::get),
                                        trailingMode = TransactionTrailingMode.TIME,
                                        onClick = { onTransactionClick(tx) },
                                        isAmountHidden = isBalanceHidden,
                                    )
                                }
                            }
                        }

                        item(
                            key = "day_spacer_$epochDay",
                            contentType = "day_spacer",
                        ) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = topBarTitle,
                backContentDescription = stringResource(R.string.analytics_detail_back_cd),
                onBack = onBack,
                collapseFraction = { collapseFractionState.value },
                actions = {
                    IconButton(
                        onClick = { activeSheet = ActiveDetailSheet.HELP },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(AppIcons.Help),
                            contentDescription = stringResource(R.string.analytics_detail_help_title),
                            tint = colors.onBackground,
                        )
                    }
                }
            )
        }
    }

    val onDismiss = { activeSheet = null }
    when (activeSheet) {
        ActiveDetailSheet.PERIOD -> CategoryPeriodPickerSheet(
            basePeriodType = uiState.basePeriodType,
            basePeriodStartDate = uiState.basePeriodStartDate,
            basePeriodEndDate = uiState.basePeriodEndDate,
            today = today,
            onPresetSelected = onSelectPeriodPreset,
            onCustomPeriodSelected = onSelectCustomPeriod,
            onDismiss = onDismiss,
        )
        ActiveDetailSheet.BUDGET -> if (limitProgress != null) {
            CategoryBudgetDetailsSheet(
                monthName = limitMonthName,
                limitProgress = limitProgress,
                paceForecast = uiState.insights?.bottomInsight as? CategoryBottomInsight.PaceForecast,
                isBalanceHidden = isBalanceHidden,
                onEditLimitClick = { activeSheet = ActiveDetailSheet.EDIT_LIMIT },
                onDismiss = onDismiss,
            )
        } else Unit
        ActiveDetailSheet.EDIT_LIMIT -> uiState.category?.let { category ->
            val limitSavedMessage = stringResource(R.string.analytics_detail_limit_saved)
            val limitRemovedMessage = stringResource(R.string.analytics_detail_limit_removed)
            EditCategoryLimitSheet(
                categoryName = category.name,
                currentLimit = category.budgetLimit,
                onSave = { newLimit ->
                    onUpdateBudgetLimit(newLimit)
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            if (newLimit != null) limitSavedMessage else limitRemovedMessage
                        )
                    }
                },
                onRemove = {
                    onUpdateBudgetLimit(null)
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(limitRemovedMessage)
                    }
                },
                onDismiss = onDismiss,
            )
        }
        ActiveDetailSheet.COMPARISON ->
            (uiState.insights?.bottomInsight as? CategoryBottomInsight.PeriodComparison)?.let { comparison ->
                CategoryComparisonDetailsSheet(
                    scope = uiState.activeScope,
                    comparison = comparison,
                    today = today,
                    isBalanceHidden = isBalanceHidden,
                    onDismiss = onDismiss,
                )
            }
        ActiveDetailSheet.AVERAGE -> uiState.insights?.let { insights ->
            CategoryAverageDetailsSheet(insights, isIncome, isBalanceHidden, onDismiss)
        }
        ActiveDetailSheet.CHART_WINDOW -> uiState.chartWindow?.let { window ->
            CategoryChartWindowSheet(
                windowTitle = formatChartWindowRange(window, chartPeriodEnd),
                visibleWindowTotal = uiState.visibleWindowTotal,
                basePeriodTotal = uiState.periodTotal,
                isBalanceHidden = isBalanceHidden,
                onJumpToEnd = onJumpToPeriodEnd,
                onDismiss = onDismiss,
            )
        }
        ActiveDetailSheet.HELP -> CategoryChartHelpSheet(onDismiss)
        null -> Unit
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
                text = pluralStringResource(
                    R.plurals.analytics_detail_operations_plural,
                    transactionCount,
                    transactionCount,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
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
    val today = LocalDate.of(2026, 12, 21)
    val start = today.withDayOfMonth(1)
    val month = if (darkTheme) YearMonth.from(start).minusMonths(1) else YearMonth.from(start)
    val day = month.atDay(15)
    val account = Account(id = "acc_1", name = "Тинькофф Black", balance = Money.ofMajor(45_000))
    val limit = Money.ofMajor(20_000)
    val category = Category(
        id = "groceries",
        name = "Продукты",
        type = CategoryType.EXPENSE,
        iconRes = "ic_category_groceries",
        budgetLimit = limit,
    )
    val transactions = listOf(
        Transaction(
            id = "tx_1",
            amount = Money.ofMajor(12_450),
            type = TransactionType.EXPENSE,
            categoryId = category.id,
            accountId = account.id,
            dateTime = day.atTime(18, 30).toInstant(ZoneOffset.UTC).toEpochMilli(),
            note = "Перекрёсток на Ленина",
        ),
        Transaction(
            id = "tx_2",
            amount = Money.ofMajor(5_890),
            type = TransactionType.EXPENSE,
            categoryId = category.id,
            accountId = account.id,
            dateTime = day.atTime(12, 15).toInstant(ZoneOffset.UTC).toEpochMilli(),
            note = "ВкусВилл",
        ),
    )
    val chartHistory = transactions + listOf(5 to 14_200L, 3 to 23_500L, 2 to 16_800L).map { (offset, amount) ->
        Transaction(
            id = "history-$offset",
            amount = Money.ofMajor(amount),
            type = TransactionType.EXPENSE,
            categoryId = category.id,
            dateTime = start.minusMonths(offset.toLong()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
    }
    val scale = CategoryChartScale.MONTHS
    val focusKey = if (darkTheme) CategoryChartEngine.bucketKey(day, scale) else null
    val chart = CategoryChartEngine.buildChartWindow(
        categoryTransactions = chartHistory,
        scale = scale,
        requestedEndKey = CategoryChartEngine.bucketKey(today, scale),
        earliestDate = start.minusMonths(5),
        periodEnd = today,
        zoneId = ZoneOffset.UTC,
        isIncome = false,
        limit = limit,
    )
    val insights = CategoryChartEngine.buildInsights(
        categoryTransactions = chartHistory,
        period = start..today,
        periodKind = InsightScopeKind.MONTH,
        earliestDate = start.minusMonths(5),
        scale = scale,
        today = today,
        zoneId = ZoneOffset.UTC,
        isIncome = false,
        focusedBucketKey = focusKey,
        limit = limit,
    )
    val total = insights.total
    val state = CategoryAnalyticsUiState(
        category = category,
        periodType = AnalyticsPeriodType.MONTH,
        periodStartDate = insights.scope.startDate,
        periodEndDate = insights.scope.endDate,
        basePeriodStartDate = start,
        basePeriodEndDate = today,
        activeScope = insights.scope,
        periodTotal = total,
        sharePercent = 42,
        transactionCount = insights.transactionCount,
        averageCheck = Money(total.minorUnits / insights.transactionCount.coerceAtLeast(1)),
        limitProgress = BudgetLimitProgress(
            categoryId = category.id,
            name = category.name,
            iconRes = category.iconRes,
            spent = total,
            limit = limit,
            remaining = limit - total,
            percent = 92,
            progress = 0.917f,
            status = BudgetLimitStatus.WARNING,
        ),
        canManageLimit = true,
        chartWindow = chart,
        focusedBucketKey = focusKey,
        insights = insights,
        dayGroups = listOf(CategoryDayGroup(day, -total, transactions)),
        accountsById = mapOf(account.id to account),
        isLoading = false,
    )

    FinancetrackerTheme(darkTheme = darkTheme) {
        CategoryAnalyticsScreenContent(uiState = state, onBack = {}, today = today)
    }
}