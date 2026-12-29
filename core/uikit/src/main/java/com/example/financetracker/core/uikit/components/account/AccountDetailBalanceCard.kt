package com.example.financetracker.core.uikit.components.account

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.text.AmountText
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

private val CardShape = RoundedCornerShape(24.dp)

/**
 * Показывает баланс счёта и, если переданы суммы, сводку доходов и расходов за месяц.
 * Акцент из [accountStyle] окрашивает внутреннее свечение и внешнюю тень карточки.
 *
 * @param title Название счёта.
 * @param balance Текущий баланс счёта.
 * @param accountStyle Стиль иконки и цветовой акцент счёта.
 * @param modifier Модификатор внешнего контейнера карточки.
 * @param subtitle Дополнительная строка под названием. Показывается, если содержит текст.
 * @param isHidden Маскирует баланс и суммы сводки.
 * @param trailingContent Содержимое в конце строки заголовка, например звезда счёта по умолчанию.
 * @param incomeTitle Подпись доходов. По умолчанию «Доходы».
 * @param incomeAmount Сумма доходов за месяц. При `null` столбец доходов скрыт.
 * @param expenseTitle Подпись расходов. По умолчанию «Расходы».
 * @param expenseAmount Сумма расходов за месяц. При `null` столбец расходов скрыт.
 */
@Composable
fun AccountDetailBalanceCard(
    title: String,
    balance: Money,
    accountStyle: AccountStyle,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isHidden: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    incomeTitle: String? = null,
    incomeAmount: Money? = null,
    expenseTitle: String? = null,
    expenseAmount: Money? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glowColor = accountStyle.accentColor

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = CardShape,
                ambientColor = glowColor.copy(alpha = if (isDark) 0.40f else 0.28f),
                spotColor = glowColor.copy(alpha = if (isDark) 0.45f else 0.32f),
            ),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                Color.Transparent,
                            ),
                            center = Offset(x = 42.dp.toPx(), y = 38.dp.toPx()),
                            radius = size.maxDimension * 0.65f,
                        )
                    )
                }
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountIcon(
                    style = accountStyle,
                    size = 44.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                trailingContent?.invoke()
            }

            Spacer(Modifier.height(16.dp))

            AmountText(
                amount = balance,
                type = null,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                isHidden = isHidden,
            )

            val showStats = incomeAmount != null || expenseAmount != null
            if (showStats) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    thickness = 1.dp,
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (incomeAmount != null) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = incomeTitle ?: stringResource(R.string.account_summary_income),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.height(2.dp))
                            AmountText(
                                amount = incomeAmount,
                                type = TransactionType.INCOME,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.appColors.income,
                                isHidden = isHidden,
                            )
                        }
                    }
                    if (expenseAmount != null) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = expenseTitle ?: stringResource(R.string.account_summary_expense),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.height(2.dp))
                            AmountText(
                                amount = expenseAmount,
                                type = TransactionType.EXPENSE,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                                isHidden = isHidden,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Т-Банк — светлая тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AccountDetailBalanceCardTBankPreview() {
    AccountDetailBalanceCardPreviewFrame(darkTheme = false) {
        AccountDetailBalanceCard(
            title = "Т-Банк",
            subtitle = "Основная карта",
            balance = Money.ofMajor(84_250),
            accountStyle = AccountStyleRegistry.getStyle("ic_bank_tbank"),
            incomeTitle = "Доходы за май",
            incomeAmount = Money.ofMajor(76_625),
            expenseTitle = "Расходы за май",
            expenseAmount = Money.ofMajor(69_830),
            trailingContent = {
                Icon(
                    painter = painterResource(AppIcons.StarFilled),
                    contentDescription = "Счёт по умолчанию",
                    tint = MaterialTheme.appColors.star,
                    modifier = Modifier.size(20.dp),
                )
            },
        )
    }
}

@Preview(name = "Сбер — тёмная тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AccountDetailBalanceCardSberPreview() {
    AccountDetailBalanceCardPreviewFrame(darkTheme = true) {
        AccountDetailBalanceCard(
            title = "Сбер",
            subtitle = "Накопительный счёт",
            balance = Money.ofMajor(126_500),
            accountStyle = AccountStyleRegistry.getStyle("ic_bank_sber"),
        )
    }
}

@Preview(name = "Кошелёк — светлая тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AccountDetailBalanceCardWalletPreview() {
    AccountDetailBalanceCardPreviewFrame(darkTheme = false) {
        AccountDetailBalanceCard(
            title = "Кошелёк",
            subtitle = "Наличные",
            balance = Money.ofMajor(12_300),
            accountStyle = AccountStyleRegistry.getStyle("ic_account_wallet|0F5C4A|FFFFFF"),
        )
    }
}

@Composable
private fun AccountDetailBalanceCardPreviewFrame(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(20.dp)) {
                content()
            }
        }
    }
}