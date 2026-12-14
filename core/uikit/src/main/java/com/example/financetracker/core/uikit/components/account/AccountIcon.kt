package com.example.financetracker.core.uikit.components.account

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Рисует круглую иконку счёта по [style].
 * Банковский логотип сохраняет фирменные цвета и получает тонкую обводку.
 *
 * @param modifier Модификатор внешнего контейнера иконки.
 * @param size Диаметр иконки.
 */
@Composable
fun AccountIcon(
    style: AccountStyle,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    if (style.isBrandBadge) {
        Image(
            painter = painterResource(style.iconResId),
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = CircleShape,
                ),
            contentScale = ContentScale.Crop,
        )
    } else {
        AppCircleIcon(
            iconRes = style.iconResId,
            backgroundColor = style.backgroundColor,
            iconTint = style.iconColor,
            modifier = modifier,
            size = size,
        )
    }
}

/**
 * Рисует иконку по сохранённому [iconRes].
 * Для пустого или неизвестного ключа выбирает иконку по [accountType].
 */
@Composable
fun AccountIcon(
    iconRes: String?,
    modifier: Modifier = Modifier,
    accountType: AccountType = AccountType.CARD,
    size: Dp = 44.dp,
) {
    AccountIcon(
        style = AccountStyleRegistry.getStyle(iconRes, accountType),
        modifier = modifier,
        size = size,
    )
}

@Preview(name = "Светлая тема", widthDp = 260, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AccountIconLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AccountIconPreviewContent()
    }
}

@Preview(name = "Тёмная тема", widthDp = 260, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AccountIconDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AccountIconPreviewContent()
    }
}

@Composable
private fun AccountIconPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccountIcon(style = AccountStyleRegistry.getStyle("ic_bank_gazprombank"))
                AccountIcon(iconRes = "ic_bank_rsb")
                AccountIcon(iconRes = "ic_bank_sinara")
                AccountIcon(iconRes = "ic_bank_tbank")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccountIcon(iconRes = "ic_account_wallet|FAEEE1|A75010")
                AccountIcon(iconRes = "ic_account_gem|F1EBF8|6C39A4")
                AccountIcon(iconRes = null, accountType = AccountType.CASH)
            }
        }
    }
}
