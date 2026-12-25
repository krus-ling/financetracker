package com.example.financetracker.feature.analytics.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.state.AppEmptyStateCard
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsBudgetLimitsSection
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsCategoryBreakdownCard
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsDonutChartCard
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsDynamicsPlaceholderCard
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsEmptyPeriodCard
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsPeriodCard
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsSummaryCard
import com.example.financetracker.feature.analytics.presentation.components.AnalyticsTabSelector
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab
import com.example.financetracker.feature.analytics.presentation.model.BalanceTone
import com.example.financetracker.feature.analytics.presentation.model.BudgetLimitStatus
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Stateful-экран аналитики, подключающий [AnalyticsViewModel] из Koin.
 *
 * Отвечает за подписку на [AnalyticsUiState] с учётом жизненного цикла и делегирует
 * отрисовку stateless-компоненту [AnalyticsScreenContent].
 *
 * @param modifier Модификатор контейнера экрана.
 * @param contentPadding Отступы содержимого (например, с учётом системных баров или `BottomBar`).
 * @param isBalanceHidden Флаг скрытия денежных сумм в интерфейсе.
 * @param onOpenMonthlyLimits Открывает экран «Месячные лимиты».
 * @param onOpenCategoryDetail Вызывается при переходе к деталям категории с передачей
 *   `categoryId`, типа периода и границ интервала (`startDate`, `endDate`).
 * @param viewModel Экземпляр [AnalyticsViewModel], предоставляемый Koin.
 */
@Composable
fun AnalyticsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    isBalanceHidden: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    onOpenMonthlyLimits: () -> Unit = {},
    onOpenCategoryDetail: (
        categoryId: String,
        periodType: AnalyticsPeriodType,
        startDate: LocalDate,
        endDate: LocalDate,
    ) -> Unit = { _, _, _, _ -> },
    viewModel: AnalyticsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnalyticsScreenContent(
        uiState = uiState,
        modifier = modifier,
        isBalanceHidden = isBalanceHidden,
        contentPadding = contentPadding,
        listState = listState,
        onPeriodSelected = viewModel::selectPeriodType,
        onPreviousPeriod = viewModel::navigatePreviousPeriod,
        onNextPeriod = viewModel::navigateNextPeriod,
        onCustomRangeSelected = viewModel::selectCustomRange,
        onTabSelected = viewModel::selectTab,
        onSegmentClick = viewModel::selectSegment,
        onOpenMonthlyLimits = onOpenMonthlyLimits,
        onOpenCategoryDetail = onOpenCategoryDetail,
    )
}

/**
 * Stateless-контент экрана аналитики.
 *
 * Отображает селектор периода, переключатель вкладок, сводку доходов/расходов,
 * интерактивную кольцевую диаграмму, список категорий, секцию месячных лимитов
 * и модальный календарь выбора произвольного интервала дат.
 *
 * @param uiState Текущее состояние аналитики.
 * @param modifier Модификатор контейнера списка.
 * @param isBalanceHidden Признак маскировки денежных сумм.
 * @param contentPadding Внутренние отступы прокручиваемой ленты.
 * @param onPeriodSelected Вызывается при смене типа периода (Неделя, Месяц, Год, Произвольный).
 * @param onPreviousPeriod Вызывается при сдвиге периода назад.
 * @param onNextPeriod Вызывается при сдвиге периода вперёд.
 * @param onCustomRangeSelected Вызывается при подтверждении пользовательского диапазона дат из диалога.
 * @param onTabSelected Вызывается при переключении вкладки (`Расходы` / `Доходы` / `Динамика`).
 * @param onSegmentClick Вызывается при выборе или снятии выделения сектора диаграммы.
 * @param onOpenMonthlyLimits Открывает экран «Месячные лимиты».
 * @param onOpenCategoryDetail Вызывается при переходе к деталям категории с передачей ID категории, типа периода и границ дат.
 */
@Composable
fun AnalyticsScreenContent(
    uiState: AnalyticsUiState,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    onPeriodSelected: (AnalyticsPeriodType) -> Unit = {},
    onPreviousPeriod: () -> Unit = {},
    onNextPeriod: () -> Unit = {},
    onCustomRangeSelected: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onTabSelected: (AnalyticsTab) -> Unit = {},
    onSegmentClick: (String?) -> Unit = {},
    onOpenMonthlyLimits: () -> Unit = {},
    onOpenCategoryDetail: (
        categoryId: String,
        periodType: AnalyticsPeriodType,
        startDate: LocalDate,
        endDate: LocalDate,
    ) -> Unit = { _, _, _, _ -> },
) {
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }

    val yearText = stringResource(R.string.analytics_period_year_format, uiState.periodStartDate.year)
    val periodTitle = remember(uiState.periodType, uiState.periodStartDate, uiState.periodEndDate, yearText) {
        formatPeriodTitle(
            type = uiState.periodType,
            startDate = uiState.periodStartDate,
            endDate = uiState.periodEndDate,
            yearText = yearText,
        )
    }
    val summaryUi = uiState.toSummaryUi(isBalanceHidden)
    val donutSegments = uiState.toDonutSegments(isBalanceHidden)
    val categoryItems = uiState.toCategoryBreakdownItems(isBalanceHidden)
    val budgetLimitItems = uiState.toBudgetLimitItems(isBalanceHidden)
    val exceededAlertText = uiState.toExceededAlertText(isBalanceHidden)
    val hiddenPlaceholder = stringResource(R.string.analytics_hidden_amount)
    val activeTotalText = formatMoneyText(uiState.activeTabTotal, isBalanceHidden, hiddenPlaceholder)
    val donutCenterTitle = stringResource(
        if (uiState.selectedTab == AnalyticsTab.INCOME) {
            R.string.analytics_donut_incomes_title
        } else {
            R.string.analytics_donut_expenses_title
        }
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.analytics_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = stringResource(uiState.periodType.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        item(key = "period", contentType = "period_selector") {
            AnalyticsPeriodCard(
                selectedPeriod = uiState.periodType,
                periodTitle = periodTitle,
                onPeriodSelected = { type ->
                    onPeriodSelected(type)
                    if (type == AnalyticsPeriodType.CUSTOM) showDateRangePicker = true
                },
                onPreviousClick = onPreviousPeriod,
                onNextClick = onNextPeriod,
                canNavigateForward = uiState.canNavigateForward,
                onCustomRangeClick = { showDateRangePicker = true },
            )
        }

        item(key = "tabs", contentType = "tabs") {
            AnalyticsTabSelector(
                selectedTab = uiState.selectedTab,
                onTabSelected = onTabSelected
            )
        }

        when (uiState.selectedTab) {

            AnalyticsTab.DYNAMICS -> {
                item(key = "dynamics", contentType = "dynamics") {
                    AnalyticsDynamicsPlaceholderCard()
                }
            }

            AnalyticsTab.EXPENSE, AnalyticsTab.INCOME -> {
                item(key = "summary", contentType = "summary") {
                    AnalyticsSummaryCard(
                        summary = summaryUi
                    )
                }

                val openDetailIfValid: (String) -> Unit = { categoryId ->
                    if (categoryId != AnalyticsViewModel.UNCATEGORIZED_ID) {
                        onOpenCategoryDetail(
                            categoryId,
                            uiState.periodType,
                            uiState.periodStartDate,
                            uiState.periodEndDate,
                        )
                    }
                }

                if (!uiState.isLoading && categoryItems.isEmpty()) {
                    item(key = "empty_operations", contentType = "empty_operations") {
                        AnalyticsEmptyPeriodCard(
                            isIncome = uiState.selectedTab == AnalyticsTab.INCOME,
                            onChoosePeriod = { showDateRangePicker = true },
                        )
                    }
                } else {
                    item(key = "donut", contentType = "donut") {
                        AnalyticsDonutChartCard(
                            segments = donutSegments,
                            centerTitle = donutCenterTitle,
                            totalAmountText = activeTotalText,
                            subtitleText = pluralStringResource(
                                R.plurals.analytics_categories_count,
                                donutSegments.size,
                                donutSegments.size,
                            ),
                            selectedSegmentId = uiState.selectedSegmentId,
                            onSegmentClick = onSegmentClick,
                            onCategoryDetailClick = openDetailIfValid,
                        )
                    }
                    item(key = "categories", contentType = "categories") {
                        AnalyticsCategoryBreakdownCard(
                            items = categoryItems,
                            selectedCategoryId = uiState.selectedSegmentId,
                            onCategoryClick = openDetailIfValid,
                        )
                    }
                }

                if (uiState.showBudgetLimitsSection) {
                    if (budgetLimitItems.isNotEmpty()) {
                        item(key = "limits", contentType = "limits") {
                            AnalyticsBudgetLimitsSection(
                                items = budgetLimitItems,
                                onLimitClick = openDetailIfValid,
                                onOpenAllLimitsClick = onOpenMonthlyLimits,
                                exceededAlertText = exceededAlertText,
                            )
                        }
                    } else if (!uiState.isLoading) {
                        item(key = "empty_limits", contentType = "empty_limits") {
                            AppEmptyStateCard(
                                icon = Icons.Outlined.Savings,
                                title = stringResource(R.string.analytics_empty_limits_title),
                                description = stringResource(R.string.analytics_empty_limits_description),
                                actionLabel = stringResource(R.string.analytics_empty_limits_action),
                                onActionClick = onOpenMonthlyLimits,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDateRangePicker) {
        AnalyticsDateRangeDialog(
            initialStartDate = uiState.periodStartDate,
            initialEndDate = uiState.periodEndDate,
            onConfirm = { start, end ->
                onCustomRangeSelected(start, end)
                showDateRangePicker = false
            },
            onDismiss = { showDateRangePicker = false },
        )
    }
}

/**
 * Модальный диалог выбора произвольного диапазона дат на базе Material 3 [DateRangePicker].
 *
 * Ограничивает выбор будущих дат (после сегодняшнего дня) и работает строго в UTC-миллисекундах
 * для предотвращения смещения дат на ±1 день в различных часовых поясах.
 *
 * @param initialStartDate Начальная дата периода по умолчанию.
 * @param initialEndDate Конечная дата периода по умолчанию.
 * @param onConfirm Вызывается при нажатии кнопки применения с выбранными датами `[start, end]`.
 * @param onDismiss Вызывается при закрытии или отмене диалога.
 * @param today Последняя доступная дата.
 */
@Composable
internal fun AnalyticsDateRangeDialog(
    initialStartDate: LocalDate,
    initialEndDate: LocalDate,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val startDate = minOf(initialStartDate, initialEndDate, today)
    val endDate = minOf(maxOf(initialStartDate, initialEndDate), today)
    val maxUtcMillis = remember(today) {
        today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = startDate
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        initialSelectedEndDateMillis = endDate
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = remember(maxUtcMillis, today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= maxUtcMillis

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        },
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val startMillis = pickerState.selectedStartDateMillis ?: return@TextButton
                    val endMillis = pickerState.selectedEndDateMillis ?: startMillis
                    val start = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    val end = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    onConfirm(start, end)
                },
                enabled = pickerState.selectedStartDateMillis != null,
            ) {
                Text(stringResource(R.string.analytics_date_range_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.analytics_date_range_cancel))
            }
        },
    ) {
        DateRangePicker(
            state = pickerState,
            showModeToggle = false,
            title = {
                Text(
                    text = stringResource(R.string.analytics_date_range_title),
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
        )
    }
}

@Preview(name = "Аналитика — светлая", widthDp = 360, heightDp = 1350, locale = "ru")
@Composable
private fun AnalyticsScreenLightPreview() {
    AnalyticsScreenPreview(darkTheme = false)
}

@Preview(name = "Аналитика — тёмная", widthDp = 360, heightDp = 1350, locale = "ru")
@Composable
private fun AnalyticsScreenDarkPreview() {
    AnalyticsScreenPreview(darkTheme = true)
}

@Composable
private fun AnalyticsScreenPreview(darkTheme: Boolean) {
    val sampleState = AnalyticsUiState(
        periodType = AnalyticsPeriodType.MONTH,
        periodStartDate = LocalDate.of(2026, 5, 1),
        periodEndDate = LocalDate.of(2026, 5, 31),
        selectedTab = AnalyticsTab.EXPENSE,
        selectedSegmentId = null,
        incomeTotal = Money.ofMajor(76625L),
        expenseTotal = Money.ofMajor(69830L),
        balanceTotal = Money.ofMajor(6795L),
        balanceTone = BalanceTone.POSITIVE,
        activeTabTotal = Money.ofMajor(69830L),
        categorySlices = listOf(
            CategoryAnalyticsSlice(
                categoryId = "groceries",
                name = "Продукты",
                iconRes = "ic_category_groceries",
                amount = Money.ofMajor(32450L),
                percent = 46,
                fraction = 0.46f,
            ),
            CategoryAnalyticsSlice(
                categoryId = "transport",
                name = "Транспорт",
                iconRes = "ic_category_transport",
                amount = Money.ofMajor(18200L),
                percent = 26,
                fraction = 0.26f,
            ),
            CategoryAnalyticsSlice(
                categoryId = "cafe",
                name = "Кафе и рестораны",
                iconRes = "ic_category_cafe",
                amount = Money.ofMajor(19180L),
                percent = 28,
                fraction = 0.28f,
            ),
        ),
        budgetLimits = listOf(
            BudgetLimitProgress(
                categoryId = "groceries",
                name = "Продукты",
                iconRes = "ic_category_groceries",
                spent = Money.ofMajor(32450L),
                limit = Money.ofMajor(30000L),
                remaining = Money.ofMajor(-2450L),
                percent = 108,
                progress = 1.08f,
                status = BudgetLimitStatus.EXCEEDED,
            ),
            BudgetLimitProgress(
                categoryId = "cafe",
                name = "Кафе и рестораны",
                iconRes = "ic_category_cafe",
                spent = Money.ofMajor(19180L),
                limit = Money.ofMajor(20000L),
                remaining = Money.ofMajor(820L),
                percent = 96,
                progress = 0.96f,
                status = BudgetLimitStatus.WARNING,
            ),
            BudgetLimitProgress(
                categoryId = "transport",
                name = "Транспорт",
                iconRes = "ic_category_transport",
                spent = Money.ofMajor(18200L),
                limit = Money.ofMajor(25000L),
                remaining = Money.ofMajor(6800L),
                percent = 73,
                progress = 0.73f,
                status = BudgetLimitStatus.OK,
            ),
        ),
        showBudgetLimitsSection = true,
        isLoading = false,
        canNavigateForward = false,
    )

    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsScreenContent(
                uiState = sampleState,
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}