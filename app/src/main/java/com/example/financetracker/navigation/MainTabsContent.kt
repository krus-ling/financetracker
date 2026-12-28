package com.example.financetracker.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.financetracker.R
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.Transaction
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.home.presentation.home.HomeHistoryFilterActions
import com.example.financetracker.feature.home.presentation.home.HomeScreenContent
import com.example.financetracker.feature.home.presentation.home.HomeUiState
import com.example.financetracker.feature.profile.presentation.profile.ProfileScreen
import kotlinx.coroutines.launch

private const val TAB_SCROLL_DURATION_MS = 320
private val TabScrollSpec = tween<Float>(
    durationMillis = TAB_SCROLL_DURATION_MS,
    easing = NavigationTransitions.OneUiEasing
)

/**
 * Контент контейнера главных вкладок приложения с горизонтальным пейджером ([HorizontalPager])
 * и нижней панелью навигации ([BottomNavBar]).
 *
 * Управляет плавной анимацией прокрутки страниц на основе [NavigationTransitions.OneUiEasing]
 * и обработкой системной кнопки «Назад» для возврата на первую вкладку (Главную).
 *
 * @param homeUiState Состояние UI для экрана «Главная».
 * @param isBackHandlerEnabled Флаг активности перехвата кнопки «Назад» (отключается во время открытых деталей).
 * @param onCreateAccount Колбэк создания нового счёта.
 * @param onAccountClick Колбэк клика по счёту.
 * @param onCheckDeletedAccount Поиск удалённого счёта по имени.
 * @param onRestoreAccount Восстановление счёта из корзины.
 * @param onPurgeAccount Окончательное удаление счёта.
 * @param onGetAccountTransactions Подгрузка операций счёта.
 * @param onLoadMore Подгрузка следующей страницы операций.
 * @param onClearError Сброс состояния ошибки.
 * @param onOpenCategories Переход к экрану категорий.
 * @param onOpenTrash Переход в корзину.
 * @param onOpenCategoryDetail Переход в аналитику конкретной категории.
 * @param onAddTransactionClick Открытие шторки быстрого добавления транзакции.
 * @param onTransactionClick Клике по строке транзакции.
 * @param onToggleBalanceVisibility Переключение скрытия баланса.
 * @param analyticsContent Composable-контент вкладки «Аналитика».
 * @param onOpenMonthlyLimits Вызывается при переходе на экран «Месячные лимиты».
 */
@Composable
internal fun MainTabsContent(
    homeUiState: HomeUiState,
    isBackHandlerEnabled: Boolean,
    onCreateAccount: (String, Money, Boolean, AccountType, String?) -> Unit,
    onAccountClick: (String) -> Unit,
    onCheckDeletedAccount: suspend (String) -> Account?,
    onRestoreAccount: (String) -> Unit,
    onPurgeAccount: (String) -> Unit,
    onGetAccountTransactions: suspend (String, Int) -> List<Transaction>,
    onLoadMore: () -> Unit,
    onClearError: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenCategoryDetail: OnOpenCategoryDetail,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onToggleBalanceVisibility: () -> Unit,
    analyticsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        isAnalyticsBackEnabled: Boolean,
        onOpenMonthlyLimits: () -> Unit,
        onOpenCategoryDetail: OnOpenCategoryDetail,
    ) -> Unit,
    onOpenMonthlyLimits: () -> Unit,
    historyFilterActions: HomeHistoryFilterActions = HomeHistoryFilterActions(),
    onOpenAccounts: () -> Unit,
    onOpenAbout: () -> Unit = {},
) {
    // Пейджер для горизонтального свайпа между тремя вкладками
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { NavTab.entries.size }
    )
    val coroutineScope = rememberCoroutineScope()

    // Активная вкладка синхронизирована с целевой страницей свайпа
    val currentTabIndex by remember(pagerState) { derivedStateOf { pagerState.targetPage } }
    val currentTab = NavTab.entries[currentTabIndex]

    val selectTab: (Int) -> Unit = { targetPage ->
        coroutineScope.launch {
            pagerState.animateScrollToPage(targetPage, animationSpec = TabScrollSpec)
        }
    }

    // Нажатие Назад на Аналитике или Профиле возвращает на Главную
    BackHandler(enabled = isBackHandlerEnabled && currentTabIndex != 0) {
        selectTab(0)
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(
                currentTab = currentTab,
                onTabSelected = { tab -> selectTab(tab.ordinal) }
            )
        },
        floatingActionButton = {
            // Кнопка + плавно появляется только на Главной странице
            AnimatedVisibility(
                visible = currentTabIndex == 0,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                FloatingActionButton(
                    onClick = onAddTransactionClick,
                    containerColor = MaterialTheme.appColors.brand,
                    contentColor = MaterialTheme.appColors.onBrand
                ) {
                    Icon(
                        painter = painterResource(AppIcons.Add),
                        contentDescription = stringResource(R.string.add_transaction_cd),
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val statusBarTop = innerPadding.calculateTopPadding()
        val backgroundColor = MaterialTheme.colorScheme.background

        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                // Предварительная загрузка соседних вкладок для 120 fps
                beyondViewportPageCount = 1
            ) { page ->
                when (page) {
                    0 -> HomeScreenContent(
                        uiState = homeUiState,
                        contentPadding = innerPadding,
                        onAddAccount = onCreateAccount,
                        onAccountClick = onAccountClick,
                        onCheckDeletedAccount = onCheckDeletedAccount,
                        onRestoreDeletedAccount = onRestoreAccount,
                        onPurgeDeletedAccount = onPurgeAccount,
                        onGetAccountTransactions = { id -> onGetAccountTransactions(id, 100) },
                        onLoadMore = onLoadMore,
                        onClearError = onClearError,
                        onTransactionsClick = onTransactionClick,
                        onToggleBalanceVisibility = onToggleBalanceVisibility,
                        onProfileClick = { selectTab(NavTab.PROFILE.ordinal) },
                        historyFilterActions = historyFilterActions,
                        onOpenAccounts = onOpenAccounts,
                    )

                    1 -> analyticsContent(
                        innerPadding,
                        homeUiState.isBalanceHidden,
                        isBackHandlerEnabled && currentTab == NavTab.ANALYTICS,
                        onOpenMonthlyLimits,
                        onOpenCategoryDetail,
                    )

                    2 -> ProfileScreen(
                        contentPadding = innerPadding,
                        onOpenCategories = onOpenCategories,
                        onOpenTrash = onOpenTrash,
                        onOpenMonthlyLimits = onOpenMonthlyLimits,
                        isBalanceHidden = homeUiState.isBalanceHidden,
                        onOpenAccounts = onOpenAccounts,
                        onOpenAbout = onOpenAbout,
                    )
                }
            }

            if (statusBarTop > 0.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(statusBarTop + 8.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                0f to backgroundColor,
                                0.78f to backgroundColor.copy(alpha = 0.94f),
                                1f to Color.Transparent,
                            )
                        )
                )
            }
        }
    }
}