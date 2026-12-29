package com.example.financetracker.feature.profile.presentation.monthlylimits

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import kotlinx.coroutines.launch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import org.koin.androidx.compose.koinViewModel
import java.time.YearMonth

/**
 * Экран месячных лимитов по категориям расходов.
 *
 * Получает актуальное состояние из [MonthlyLimitsViewModel]
 * и передаёт пользовательские действия для обработки во ViewModel.
 *
 * @param modifier Модификатор корневого контейнера экрана.
 * @param contentPadding Отступы от системных панелей и нижней навигации.
 * @param listState Состояние прокрутки списка лимитов.
 * @param isBalanceHidden Признак скрытия денежных сумм на экране.
 * @param viewModel Источник состояния и обработчик изменения лимитов.
 */
@Composable
fun MonthlyLimitsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    listState: LazyListState = rememberLazyListState(),
    isBalanceHidden: Boolean = false,
    viewModel: MonthlyLimitsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MonthlyLimitsScreenContent(
        uiState = uiState,
        modifier = modifier,
        contentPadding = contentPadding,
        listState = listState,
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
 * @param onUpdateBudgetLimit Сохраняет новый лимит категории или удаляет его,
 * если передано значение null.
 * @param onLimitUpdateErrorShown Уведомляет об обработке ошибки изменения лимита.
 * @param modifier Модификатор корневого контейнера экрана.
 * @param contentPadding Отступы от системных панелей и нижней навигации.
 * @param listState Состояние прокрутки списка лимитов.
 * @param isBalanceHidden Признак скрытия денежных сумм на экране.
 */
@Composable
internal fun MonthlyLimitsScreenContent(
    uiState: MonthlyLimitsUiState,
    onUpdateBudgetLimit: (String, Money?) -> Unit,
    onLimitUpdateErrorShown: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    listState: LazyListState = rememberLazyListState(),
    isBalanceHidden: Boolean = false,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val limitSavedMessage = stringResource(R.string.monthly_limit_saved)
    val limitRemovedMessage = stringResource(R.string.monthly_limit_removed)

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

    Box(modifier = modifier.fillMaxSize()) {
        val error = uiState.error

        when {
            uiState.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            error != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(error.toMessage()))
            }

            else -> MonthlyLimitsList(
                uiState = uiState,
                listState = listState,
                isBalanceHidden = isBalanceHidden,
                contentPadding = contentPadding,
                onCategoryClick = { categoryId ->
                    selectedCategoryId = categoryId
                },
            )
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + 12.dp),
        )
    }

    selectedEntry?.let { entry ->
        EditCategoryLimitSheet(
            categoryName = entry.category.name,
            currentLimit = entry.limit,
            onSave = { newLimit ->
                onUpdateBudgetLimit(entry.category.id, newLimit)
                snackbarScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        if (newLimit != null) limitSavedMessage else limitRemovedMessage
                    )
                }
            },
            onRemove = {
                onUpdateBudgetLimit(entry.category.id, null)
                snackbarScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(limitRemovedMessage)
                }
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
        Surface(color = MaterialTheme.colorScheme.background) {
            MonthlyLimitsScreenContent(
                uiState = sampleMonthlyLimitsUiState,
                onUpdateBudgetLimit = { _, _ -> },
                onLimitUpdateErrorShown = {},
            )
        }
    }
}

@Preview(name = "Месячные лимиты — Тёмная", showBackground = true)
@Composable
private fun MonthlyLimitsScreenDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MonthlyLimitsScreenContent(
                uiState = sampleMonthlyLimitsUiState,
                isBalanceHidden = true,
                onUpdateBudgetLimit = { _, _ -> },
                onLimitUpdateErrorShown = {},
            )
        }
    }
}

@Preview(name = "Месячные лимиты пустое состояние — Тёмная", showBackground = true)
@Composable
private fun MonthlyLimitsScreenEmptyDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MonthlyLimitsScreenContent(
                uiState = sampleMonthlyLimitsUiState.copy(
                    withLimit = emptyList(),
                    totalSpent = Money.ZERO,
                    totalLimit = Money.ZERO,
                    exceededCount = 0,
                ),
                onUpdateBudgetLimit = { _, _ -> },
                onLimitUpdateErrorShown = {},
            )
        }
    }
}