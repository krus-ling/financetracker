package com.example.financetracker.feature.profile.presentation.accounts

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.state.AppEmptyStateCard
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.accounts.components.AccountsBalanceCard
import com.example.financetracker.feature.profile.presentation.accounts.components.AccountsListCard
import com.example.financetracker.feature.profile.presentation.accounts.components.DeletedAccountsCard
import org.koin.compose.viewmodel.koinViewModel

/**
 * Подключает состояние экрана счетов и передаёт действия владельцу навигации.
 *
 * @param onBack Возвращает на предыдущий экран.
 * @param onAccountClick Открывает детали по идентификатору счёта.
 * @param onAddAccountClick Открывает создание счёта.
 * @param onOpenTrash Открывает корзину со счетами.
 * @param isBalanceHidden Скрывает денежные суммы.
 * @param onToggleBalanceVisibility Переключает видимость сумм в текущей сессии.
 * @param modifier Модификатор экрана.
 * @param viewModel Поставляет состояние списка, баланса и корзины.
 */
@Composable
fun AccountsScreen(
    onBack: () -> Unit,
    onAccountClick: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenTrash: () -> Unit,
    isBalanceHidden: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AccountsScreenContent(
        uiState = uiState,
        onBack = onBack,
        onAccountClick = onAccountClick,
        onAddAccountClick = onAddAccountClick,
        onOpenTrash = onOpenTrash,
        isBalanceHidden = isBalanceHidden,
        onToggleBalanceVisibility = onToggleBalanceVisibility,
        modifier = modifier,
    )
}

/** Показывает баланс, активные счета и действия со счетами без зависимости от ViewModel. */
@Composable
internal fun AccountsScreenContent(
    uiState: AccountsUiState,
    onBack: () -> Unit,
    onAccountClick: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenTrash: () -> Unit,
    isBalanceHidden: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val collapseFraction = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val layoutDirection = LocalLayoutDirection.current
    val addAccountLabel = stringResource(R.string.accounts_add_account)

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
    ) { innerPadding ->
        val topAndSideInsets = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(topAndSideInsets)
                .consumeWindowInsets(topAndSideInsets),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = CompactTopBarHeight + 8.dp,
                    end = 16.dp,
                    bottom = 92.dp + innerPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "total_balance") {
                    AccountsBalanceCard(
                        totalBalance = uiState.totalBalance,
                        distribution = uiState.distribution,
                        isBalanceHidden = isBalanceHidden,
                        onToggleBalanceVisibility = onToggleBalanceVisibility,
                    )
                }
                when {
                    uiState.accounts.isNotEmpty() -> item(key = "accounts_list") {
                        AccountsListCard(
                            accounts = uiState.accounts,
                            isBalanceHidden = isBalanceHidden,
                            onAccountClick = onAccountClick,
                        )
                    }
                    uiState.isLoading -> item(key = "accounts_loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                    else -> item(key = "accounts_empty") {
                        AppEmptyStateCard(
                            iconRes = AppIcons.Wallet,
                            title = stringResource(R.string.accounts_empty_title),
                            description = stringResource(R.string.accounts_empty_description),
                        )
                    }
                }
                if (uiState.deletedAccountsCount > 0) {
                    item(key = "deleted_accounts") {
                        DeletedAccountsCard(
                            count = uiState.deletedAccountsCount,
                            onClick = onOpenTrash,
                        )
                    }
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + 24.dp + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            AddAccountFooter(
                label = addAccountLabel,
                onClick = onAddAccountClick,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = stringResource(R.string.profile_accounts_title),
                backContentDescription = stringResource(R.string.accounts_back_cd),
                onBack = onBack,
                collapseFraction = { collapseFraction.value },
                actions = {
                    IconButton(onClick = onAddAccountClick) {
                        Icon(painter = painterResource(AppIcons.Add), contentDescription = addAccountLabel)
                    }
                },
            )
        }
    }
}

/** Закрепляет кнопку добавления над системной панелью навигации. */
@Composable
private fun AddAccountFooter(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to colors.background.copy(alpha = 0f),
                    0.3f to colors.background,
                ),
            )
            .navigationBarsPadding()
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 20.dp),
    ) {
        FilledTonalButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            ),
        ) {
            Icon(
                painter = painterResource(AppIcons.Add),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = label,
                modifier = Modifier.padding(start = 8.dp),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Preview(name = "Light", widthDp = 360, heightDp = 780, locale = "ru")
@Preview(
    name = "Dark",
    widthDp = 360,
    heightDp = 780,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Large font", widthDp = 360, heightDp = 780, locale = "ru", fontScale = 1.3f)
@Composable
private fun AccountsScreenPreview() {
    val darkTheme = isSystemInDarkTheme()
    AccountsPreviewContent(
        uiState = AccountsUiState(
            isLoading = false,
            accounts = previewAccounts,
            totalBalance = Money.ofMajor(5_359_805),
            distribution = listOf(
                AccountTypeShare(AccountType.CARD, Money.ofMajor(3_967_305), 0.74f, 74),
                AccountTypeShare(AccountType.SAVINGS, Money.ofMajor(1_350_000), 0.25f, 25),
                AccountTypeShare(AccountType.CASH, Money.ofMajor(42_500), 0.01f, 1),
            ),
            deletedAccountsCount = 1,
        ),
        darkTheme = darkTheme,
        isBalanceHidden = darkTheme,
    )
}

@Preview(name = "Empty", widthDp = 360, heightDp = 780, locale = "ru")
@Composable
private fun AccountsEmptyScreenPreview() {
    AccountsPreviewContent(
        uiState = AccountsUiState(isLoading = false),
        darkTheme = false,
        isBalanceHidden = false,
    )
}

@Composable
private fun AccountsPreviewContent(
    uiState: AccountsUiState,
    darkTheme: Boolean,
    isBalanceHidden: Boolean,
) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        AccountsScreenContent(
            uiState = uiState,
            onBack = {},
            onAccountClick = {},
            onAddAccountClick = {},
            onOpenTrash = {},
            isBalanceHidden = isBalanceHidden,
            onToggleBalanceVisibility = {},
        )
    }
}

private val previewAccounts = listOf(
    Account(
        id = "1",
        name = "Тинькофф Black",
        balance = Money.ofMajor(3_865_056),
        isDefault = true,
        iconRes = "ic_bank_tbank",
    ),
    Account(
        id = "2",
        name = "СберКарта",
        balance = Money.ofMajor(102_249),
        iconRes = "ic_bank_sber",
    ),
    Account(id = "3", name = "Наличные", balance = Money.ofMajor(42_500), type = AccountType.CASH),
    Account(id = "4", name = "Накопительный", balance = Money.ofMajor(1_350_000), type = AccountType.SAVINGS),
)
