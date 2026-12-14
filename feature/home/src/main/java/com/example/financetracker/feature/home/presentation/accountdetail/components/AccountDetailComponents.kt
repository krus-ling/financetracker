package com.example.financetracker.feature.home.presentation.accountdetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.MonthlySummary
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.account.AccountActionButton
import com.example.financetracker.core.uikit.components.account.AccountDetailBalanceCard
import com.example.financetracker.core.uikit.components.account.AccountStyleRegistry
import com.example.financetracker.core.uikit.theme.appColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Потокобезопасный форматтер даты удаления счёта в корзине */
private val DeletedAccountDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

/** Горизонтальный отступ контента от краёв экрана */
internal val AccountDetailHorizontalPadding = 20.dp

// =========================================================================
// ВСПОМОГАТЕЛЬНЫЕ ПОДКОМПОНЕНТЫ (SUB-COMPOSABLES)
// =========================================================================

/**
 * Верхняя панель экрана деталей счёта.
 *
 * @param accountName Отображаемое название счёта.
 * @param isDeleted Если `true`, действия редактирования и удаления скрываются.
 * @param onBack Вызывается при нажатии кнопки «Назад».
 * @param onEditClick Вызывается при нажатии кнопки редактирования счёта.
 * @param onDeleteClick Вызывается при нажатии кнопки перемещения счёта в корзину.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountDetailTopBar(
    accountName: String,
    isDeleted: Boolean,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = accountName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад"
                )
            }
        },
        actions = {
            if (!isDeleted) {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Редактировать"
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить"
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

/**
 * Секция карточки баланса с датой удаления (для корзины), статусом и месячной сводкой.
 *
 * @param account Модель отображаемого счёта.
 * @param monthName Название месяца для подписей доходов и расходов.
 * @param monthlySummary Суммарные доходы и расходы по счёту за текущий месяц.
 * @param onToggleDefault Вызывается при нажатии на звёздочку статуса «по умолчанию».
 * @param modifier Модификатор контейнера карточки.
 */
@Composable
internal fun AccountBalanceSection(
    account: Account,
    monthName: String,
    monthlySummary: MonthlySummary,
    onToggleDefault: () -> Unit,
    modifier: Modifier = Modifier,
    isBalanceHidden: Boolean = false,
    onToggleBalanceVisibility: () -> Unit,
) {
    val accountStyle = remember(account.iconRes, account.type) {
        AccountStyleRegistry.getStyle(account.iconRes, account.type)
    }
    val deletedSubtitle = remember(account.isDeleted, account.deletedAt) {
        if (account.isDeleted) {
            account.deletedAt?.let { millis ->
                val localDate = Instant.ofEpochMilli(millis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                "Удалён: ${localDate.format(DeletedAccountDateFormatter)}"
            }
        } else {
            null
        }
    }
    val resolvedMonth = monthName.ifEmpty { "месяц" }
    AccountDetailBalanceCard(
        title = account.name,
        balance = account.balance,
        modifier = modifier.padding(horizontal = AccountDetailHorizontalPadding),
        subtitle = deletedSubtitle ?: account.type.title,
        accountStyle = accountStyle,
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (account.isDeleted) {
                    DeletedAccountBadge()
                } else {
                    DefaultAccountStarButton(
                        isDefault = account.isDefault,
                        onClick = onToggleDefault
                    )
                }

                IconButton(
                    onClick = onToggleBalanceVisibility,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (isBalanceHidden) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = if (isBalanceHidden) "Показать баланс" else "Скрыть баланс",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        isHidden = isBalanceHidden,
        incomeTitle = if (!account.isDeleted) "Доходы за $resolvedMonth" else null,
        incomeAmount = if (!account.isDeleted) monthlySummary.income else null,
        expenseTitle = if (!account.isDeleted) "Расходы за $resolvedMonth" else null,
        expenseAmount = if (!account.isDeleted) monthlySummary.expense else null
    )
}

/**
 * Бейдж «В корзине» в правом верхнем углу карточки баланса удалённого счёта.
 */
@Composable
private fun DeletedAccountBadge() {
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
}

/**
 * Кнопка-звёздочка для переключения статуса счёта по умолчанию.
 *
 * @param isDefault Текущий статус счёта по умолчанию.
 * @param onClick Вызывается при нажатии на иконку.
 */
@Composable
private fun DefaultAccountStarButton(
    isDefault: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp)
    ) {
        Icon(
            painter = painterResource(
                if (isDefault) R.drawable.ic_star_filled else R.drawable.ic_star_outline
            ),
            contentDescription = if (isDefault) {
                "Снять статус по умолчанию"
            } else {
                "Сделать счётом по умолчанию"
            },
            tint = if (isDefault) {
                MaterialTheme.appColors.star
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(30.dp)
        )
    }
}

/**
 * Ряд кнопок быстрого создания операции по выбранному счёту («Расход», «Доход», «Перевод»).
 *
 * @param onActionClick Вызывается с выбранным [TransactionType].
 * @param modifier Модификатор контейнера строки.
 */
@Composable
internal fun AccountQuickActionsRow(
    onActionClick: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccountActionButton(
            title = "Расход",
            icon = Icons.Default.ArrowDownward,
            onClick = { onActionClick(TransactionType.EXPENSE) },
            modifier = Modifier.weight(1f)
        )
        AccountActionButton(
            title = "Доход",
            icon = Icons.Default.ArrowUpward,
            onClick = { onActionClick(TransactionType.INCOME) },
            modifier = Modifier.weight(1f)
        )
        AccountActionButton(
            title = "Перевод",
            icon = Icons.Default.SwapHoriz,
            onClick = { onActionClick(TransactionType.TRANSFER) },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Заглушка пустого состояния, отображаемая при отсутствии операций по счёту.
 *
 * @param modifier Модификатор контейнера заглушки.
 */
@Composable
internal fun AccountTransactionsEmptyState(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = AccountDetailHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "По этому счёту пока нет операций",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Компактный индикатор загрузки/пагинации в ленте операций счёта.
 *
 * @param modifier Модификатор контейнера индикатора.
 */
@Composable
internal fun AccountPaginationLoader(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}