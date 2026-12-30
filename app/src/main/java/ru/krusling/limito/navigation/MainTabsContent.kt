package ru.krusling.limito.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import ru.krusling.limito.core.model.Account
import ru.krusling.limito.core.model.AccountType
import ru.krusling.limito.core.model.AppUpdateState
import ru.krusling.limito.core.model.Money
import ru.krusling.limito.core.model.QuickAddDefaultMode
import ru.krusling.limito.core.model.Transaction
import ru.krusling.limito.core.uikit.components.scroll.BottomEdgeFade
import ru.krusling.limito.core.uikit.components.scroll.TopEdgeFade
import ru.krusling.limito.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import ru.krusling.limito.core.uikit.components.scroll.rememberTopEdgeFadeAlpha
import ru.krusling.limito.feature.home.presentation.home.HomeHistoryFilterActions
import ru.krusling.limito.feature.home.presentation.home.HomeScreenContent
import ru.krusling.limito.feature.home.presentation.home.HomeUiState
import ru.krusling.limito.feature.profile.presentation.profile.ProfileScreen
import kotlinx.coroutines.launch

private const val TAB_SCROLL_DURATION_MS = 320
private val TabScrollSpec = tween<Float>(
    durationMillis = TAB_SCROLL_DURATION_MS,
    easing = NavigationTransitions.OneUiEasing
)

/**
 * Контент контейнера главных вкладок приложения с горизонтальным пейджером ([HorizontalPager])
 * и парящей нижней панелью навигации ([BottomNavBar]).
 *
 * Управляет плавной анимацией прокрутки страниц на основе [NavigationTransitions.OneUiEasing],
 * динамическими градиентами краёв ([TopEdgeFade], [BottomEdgeFade]) и обработкой системной
 * кнопки «Назад» для возврата на первую вкладку (Главную).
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
    quickAddDefaultMode: QuickAddDefaultMode,
    quickAddLongPressVoice: Boolean,
    onAddTransactionClick: (QuickAddDefaultMode) -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onToggleBalanceVisibility: () -> Unit,
    limitsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        listState: LazyListState,
    ) -> Unit,
    analyticsContent: @Composable (
        contentPadding: PaddingValues,
        isBalanceHidden: Boolean,
        isAnalyticsBackEnabled: Boolean,
        listState: LazyListState,
        onOpenMonthlyLimits: () -> Unit,
        onOpenCategoryDetail: OnOpenCategoryDetail,
    ) -> Unit,
    historyFilterActions: HomeHistoryFilterActions = HomeHistoryFilterActions(),
    onOpenAccounts: () -> Unit,
    onOpenAbout: () -> Unit = {},
    updateState: AppUpdateState = AppUpdateState.Hidden,
    onStartUpdate: () -> Unit = {},
    onCompleteUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
) {
    // Пейджер для горизонтального свайпа между четырьмя вкладками
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { NavTab.entries.size }
    )
    val coroutineScope = rememberCoroutineScope()

    val homeListState = rememberLazyListState()
    val limitsListState = rememberLazyListState()
    val analyticsListState = rememberLazyListState()
    val profileListState = rememberLazyListState()

    val topFades = listOf(
        rememberTopEdgeFadeAlpha(homeListState),
        rememberTopEdgeFadeAlpha(limitsListState),
        rememberTopEdgeFadeAlpha(analyticsListState),
        rememberTopEdgeFadeAlpha(profileListState),
    )
    val bottomFades = listOf(
        rememberBottomEdgeFadeAlpha(homeListState),
        rememberBottomEdgeFadeAlpha(limitsListState),
        rememberBottomEdgeFadeAlpha(analyticsListState),
        rememberBottomEdgeFadeAlpha(profileListState),
    )

    // Активная вкладка синхронизирована с целевой страницей свайпа
    val currentTabIndex by remember(pagerState) { derivedStateOf { pagerState.targetPage } }
    val currentTab = NavTab.entries[currentTabIndex]
    val isPagerDragged by pagerState.interactionSource.collectIsDraggedAsState()

    val selectTab: (Int) -> Unit = { targetPage ->
        coroutineScope.launch {
            pagerState.animateScrollToPage(targetPage, animationSpec = TabScrollSpec)
        }
    }

    // Нажатие Назад на Лимитах, Аналитике или Профиле возвращает на Главную
    BackHandler(enabled = isBackHandlerEnabled && currentTabIndex != 0) {
        selectTab(0)
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(
                currentTab = currentTab,
                onTabSelected = { tab -> selectTab(tab.ordinal) },
                quickAddDefaultMode = quickAddDefaultMode,
                onAddClick = { onAddTransactionClick(quickAddDefaultMode) },
                onAddLongClick = if (quickAddLongPressVoice && quickAddDefaultMode != QuickAddDefaultMode.VOICE) {
                    { onAddTransactionClick(QuickAddDefaultMode.VOICE) }
                } else {
                    null
                },
                pagerPosition = {
                    (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (NavTab.entries.size - 1).toFloat())
                },
                isPagerDragged = isPagerDragged,
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val statusBarTop = innerPadding.calculateTopPadding()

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
                        listState = homeListState,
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
                        updateState = updateState,
                        onStartUpdate = onStartUpdate,
                        onCompleteUpdate = onCompleteUpdate,
                        onDismissUpdate = onDismissUpdate,
                    )

                    1 -> limitsContent(
                        innerPadding,
                        homeUiState.isBalanceHidden,
                        limitsListState,
                    )

                    2 -> analyticsContent(
                        innerPadding,
                        homeUiState.isBalanceHidden,
                        isBackHandlerEnabled && currentTab == NavTab.ANALYTICS,
                        analyticsListState,
                        { selectTab(NavTab.LIMITS.ordinal) },
                        onOpenCategoryDetail,
                    )

                    3 -> ProfileScreen(
                        contentPadding = innerPadding,
                        listState = profileListState,
                        onOpenCategories = onOpenCategories,
                        onOpenTrash = onOpenTrash,
                        onOpenMonthlyLimits = { selectTab(NavTab.LIMITS.ordinal) },
                        isBalanceHidden = homeUiState.isBalanceHidden,
                        onOpenAccounts = onOpenAccounts,
                        onOpenAbout = onOpenAbout,
                    )
                }
            }

            TopEdgeFade(
                alpha = { interpolatePagerAlpha(pagerState, topFades) },
                height = statusBarTop + 72.dp,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            BottomEdgeFade(
                alpha = { interpolatePagerAlpha(pagerState, bottomFades) },
                height = innerPadding.calculateBottomPadding() + 64.dp,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

private fun interpolatePagerAlpha(
    pagerState: PagerState,
    alphas: List<State<Float>>,
): Float {
    val page = pagerState.currentPage.coerceIn(0, alphas.lastIndex)
    val offset = pagerState.currentPageOffsetFraction
    val current = alphas[page].value
    if (offset == 0f) return current

    val targetPage = if (offset > 0f) {
        (page + 1).coerceAtMost(alphas.lastIndex)
    } else {
        (page - 1).coerceAtLeast(0)
    }
    return lerp(current, alphas[targetPage].value, kotlin.math.abs(offset).coerceIn(0f, 1f))
}