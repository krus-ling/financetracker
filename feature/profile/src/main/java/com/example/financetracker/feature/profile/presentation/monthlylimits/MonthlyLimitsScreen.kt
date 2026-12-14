package com.example.financetracker.feature.profile.presentation.monthlylimits

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.category.EditCategoryLimitSheet
import com.example.financetracker.core.uikit.error.toMessage
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.monthlylimits.components.MonthlyLimitsList
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBarScrollConnection
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberCollapsibleTopBarState
import org.koin.androidx.compose.koinViewModel
import java.time.YearMonth

/** Доля доступной высоты экрана, занимаемая раскрытым заголовком. */
private const val HEADER_EXPANSION_RATIO = 0.215f

/** Расстояние прокрутки до полного перехода в плавающую кнопку. */
private val HeaderCollapseDistance = 18.dp

/**
 * Экран месячных лимитов по категориям расходов.
 *
 * Получает актуальное состояние из [MonthlyLimitsViewModel]
 * и передаёт пользовательские действия для обработки во ViewModel.
 *
 * @param onBack Возвращает на предыдущий экран.
 * @param modifier Модификатор корневого контейнера экрана.
 * @param viewModel Источник состояния и обработчик изменения лимитов.
 * @param isBalanceHidden Признак скрытия денежных сумм на экране.
 */
@Composable
fun MonthlyLimitsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    viewModel: MonthlyLimitsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MonthlyLimitsScreenContent(
        uiState = uiState,
        onBack = onBack,
        modifier = modifier,
        onUpdateBudgetLimit = viewModel::updateBudgetLimit,
        onLimitUpdateErrorShown = viewModel::onLimitUpdateErrorShown,
        isBalanceHidden = isBalanceHidden,
    )
}

/**
 * Отображает состояние экрана месячных лимитов и управляет шторкой
 * установки, редактирования и удаления лимита выбранной категории.
 *
 * При ошибке изменения лимита показывает Snackbar,
 * сохраняя доступ к содержимому экрана.
 *
 * @param uiState Актуальное состояние экрана.
 * @param onBack Обработчик возврата на предыдущий экран.
 * @param onUpdateBudgetLimit Сохраняет новый лимит категории или удаляет его,
 * если передано значение null.
 * @param onLimitUpdateErrorShown Уведомляет об обработке ошибки изменения лимита.
 * @param modifier Модификатор корневого контейнера экрана.
 * @param isBalanceHidden Признак скрытия денежных сумм на экране.
 */
@Composable
internal fun MonthlyLimitsScreenContent(
    uiState: MonthlyLimitsUiState,
    onBack: () -> Unit,
    onUpdateBudgetLimit: (String, Money?) -> Unit,
    onLimitUpdateErrorShown: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val listState = rememberLazyListState()
    val topBarState = rememberCollapsibleTopBarState()
    val density = LocalDensity.current

    val collapseDistancePx = with(density) {
        HeaderCollapseDistance.toPx()
    }

    val collapseFractionState = remember(listState, collapseDistancePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / collapseDistancePx)
                    .coerceIn(0f, 1f)
            }
        }
    }

    var selectedCategoryId by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    val selectedEntry = selectedCategoryId?.let { id ->
        uiState.withLimit.firstOrNull { it.category.id == id }
            ?: uiState.withoutLimit.firstOrNull { it.category.id == id }
    }

    val updateErrorMessage = stringResource(
        R.string.monthly_limits_update_error
    )

    LaunchedEffect(uiState.isLimitUpdateFailed) {
        if (uiState.isLimitUpdateFailed) {
            snackbarHostState.showSnackbar(updateErrorMessage)
            onLimitUpdateErrorShown()
        }
    }

    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val maxExpansionPx = LocalWindowInfo.current.containerSize.height * HEADER_EXPANSION_RATIO
            val maxExpansionHeight = with(density) { maxExpansionPx.toDp() }

            val scrollConnection = remember(
                topBarState,
                maxExpansionPx,
                listState,
                collapseDistancePx,
                coroutineScope,
            ) {
                CollapsibleTopBarScrollConnection(
                    state = topBarState,
                    maxExpansionPx = maxExpansionPx,
                    settleList = {
                        val offset = listState.firstVisibleItemScrollOffset

                        if (
                            listState.firstVisibleItemIndex == 0 &&
                            offset > 0 &&
                            offset < collapseDistancePx
                        ) {
                            listState.animateScrollToItem(0)
                        }
                    },
                    coroutineScope = coroutineScope,
                )
            }

            val error = uiState.error

            when {

                uiState.isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                error != null -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(error.toMessage()))
                }

                else -> MonthlyLimitsList(
                    uiState = uiState,
                    listState = listState,
                    isBalanceHidden = isBalanceHidden,
                    contentPadding = PaddingValues(top = CompactTopBarHeight),
                    modifier = Modifier
                        .nestedScroll(scrollConnection)
                        .offset { IntOffset(0, (maxExpansionPx * topBarState.expansionFraction).roundToInt()) },
                    onCategoryClick = { categoryId ->
                        selectedCategoryId = categoryId
                    },
                )
            }

            CollapsibleTopBar(
                title = stringResource(R.string.monthly_limits_title),
                backContentDescription = stringResource(R.string.monthly_limits_back),
                state = topBarState,
                maxExpansionHeight = maxExpansionHeight,
                onBack = onBack,
                collapseFraction = { collapseFractionState.value },
            )
        }
    }

    selectedEntry?.let { entry ->
        EditCategoryLimitSheet(
            categoryName = entry.category.name,
            currentLimit = entry.limit,
            onSave = { newLimit ->
                onUpdateBudgetLimit(entry.category.id, newLimit)
            },
            onRemove = {
                onUpdateBudgetLimit(entry.category.id, null)
            },
            onDismiss = {
                selectedCategoryId = null
            },
        )
    }
}

private val sampleMonthlyLimitsUiState = MonthlyLimitsUiState(
    month = YearMonth.of(2025, 3),
    isLoading = false,
    withLimit = listOf(
        MonthlyLimitItem(
            category = Category(
                id = "1",
                name = "Продукты",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_groceries",
                budgetLimit = Money(25_000_00L),
                isSystem = true,
            ),
            spent = Money(18_500_00L),
        ),
        MonthlyLimitItem(
            category = Category(
                id = "2",
                name = "Кафе и рестораны",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_coffee",
                budgetLimit = Money(10_000_00L),
                isSystem = false,
            ),
            spent = Money(11_200_00L),
        ),
    ),
    withoutLimit = listOf(
        MonthlyLimitItem(
            category = Category(
                id = "3",
                name = "Транспорт",
                type = CategoryType.EXPENSE,
                iconRes = "ic_category_transport",
                isSystem = true,
            ),
            spent = Money(3_400_00L),
        ),
    ),
    totalSpent = Money(29_700_00L),
    totalLimit = Money(35_000_00L),
    exceededCount = 1,
)

@Preview(name = "Месячные лимиты — Светлая", showBackground = true)
@Composable
private fun MonthlyLimitsScreenLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        MonthlyLimitsScreenContent(
            uiState = sampleMonthlyLimitsUiState,
            onBack = {},
            onUpdateBudgetLimit = { _, _ -> },
            onLimitUpdateErrorShown = {},
        )
    }
}

@Preview(name = "Месячные лимиты — Тёмная", showBackground = true)
@Composable
private fun MonthlyLimitsScreenDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        MonthlyLimitsScreenContent(
            uiState = sampleMonthlyLimitsUiState,
            isBalanceHidden = true,
            onBack = {},
            onUpdateBudgetLimit = { _, _ -> },
            onLimitUpdateErrorShown = {},
        )
    }
}

@Preview(name = "Месячные лимиты пустое состояние — Тёмная", showBackground = true)
@Composable
private fun MonthlyLimitsScreenEmptyDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        MonthlyLimitsScreenContent(
            uiState = sampleMonthlyLimitsUiState.copy(
                withLimit = emptyList(),
                totalSpent = Money.ZERO,
                totalLimit = Money.ZERO,
                exceededCount = 0,
            ),
            onBack = {},
            onUpdateBudgetLimit = { _, _ -> },
            onLimitUpdateErrorShown = {},
        )
    }
}