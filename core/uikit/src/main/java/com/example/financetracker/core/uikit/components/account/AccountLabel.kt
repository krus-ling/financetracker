package com.example.financetracker.core.uikit.components.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.TransferBlue
import com.example.financetracker.core.uikit.theme.Warn
import com.example.financetracker.core.uikit.theme.WarnSoft

private val AccountStatusChipShape = RoundedCornerShape(6.dp)

/**
 * Отображает имя счета операции:
 * - активный счет - спокойный текст подложки;
 * - счет в корзине (`isDeleted = true`) - компактный янтарный чип с мини-иконкой корзины;
 * - удаленный навсегда счет (`account = null`) - пунктирный чип с зачеркнутым сохраненным именем.
 *
 * @param account Модель счета или `null`, если счет удален навсегда.
 * @param nameSnapshot Сохраненное имя счета (используется при `account == null`).
 * @param modifier Модификатор контейнера.
 * @param textStyle Стиль текста для активного счёта (для чипов статуса применяется компактный `labelSmall`).
 * @param activeColor Цвет текста для активного счёта.
 */
@Composable
fun AccountLabel(
    account: Account?,
    modifier: Modifier = Modifier,
    nameSnapshot: String? = null,
    textStyle: TextStyle = MaterialTheme.typography.labelSmall,
    activeColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    when {
        // 1. Активный счет - чистый текст
        account != null && !account.isDeleted -> {
            Text(
                text = account.name,
                style = textStyle,
                color = activeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier
            )
        }

        // 2. Счет в корзине - янтарный мини-чип с иконкой корзины
        account != null && account.isDeleted -> {
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val chipBg = if (isDark) Warn.copy(alpha = 0.16f) else WarnSoft

            Row(
                modifier = modifier
                    .clip(AccountStatusChipShape)
                    .background(chipBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Счет в корзине",
                    tint = Warn,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = Warn,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 3. Счет удален навсегда - пунктирная рамка и зачеркнутое имя
        else -> {
            val displayName = nameSnapshot?.takeIf { it.isNotBlank() } ?: "Удаленный счет"
            val borderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            val textColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

            Box(
                modifier = modifier
                    .drawBehind {
                        drawRoundRect(
                            color = borderColor,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect)
                        )
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        textDecoration = TextDecoration.LineThrough
                    ),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Заголовок маршрута перевода `Откуда → Куда` с векторной стрелкой и поддержкой статусов счетов.
 */
@Composable
fun TransferRouteTitle(
    sourceAccount: Account?,
    sourceNameSnapshot: String?,
    targetAccount: Account?,
    targetNameSnapshot: String?,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
    activeColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        AccountLabel(
            account = sourceAccount,
            nameSnapshot = sourceNameSnapshot,
            textStyle = textStyle,
            activeColor = activeColor,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = "в",
            tint = TransferBlue,
            modifier = Modifier.size(14.dp)
        )
        AccountLabel(
            account = targetAccount,
            nameSnapshot = targetNameSnapshot,
            textStyle = textStyle,
            activeColor = activeColor,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Preview(name = "1. Светлая", showBackground = true)
@Composable
private fun AccountLabelLightPreview() {
    val activeAcc = remember { Account(id = "1", name = "Тинькофф Black", balance = 15000.0) }
    val trashAcc = remember { Account(id = "2", name = "Альфа-Банк", balance = 3000.0, isDeleted = true) }
    val targetAcc = remember { Account(id = "3", name = "ВТБ", balance = 5000.0) }

    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountLabel(account = activeAcc)
                AccountLabel(account = trashAcc)
                AccountLabel(account = null, nameSnapshot = "Сбербанк")

                TransferRouteTitle(
                    sourceAccount = activeAcc,
                    sourceNameSnapshot = null,
                    targetAccount = targetAcc,
                    targetNameSnapshot = null
                )
                TransferRouteTitle(
                    sourceAccount = null,
                    sourceNameSnapshot = "Сбербанк",
                    targetAccount = targetAcc,
                    targetNameSnapshot = null
                )
            }
        }
    }
}

@Preview(name = "2. Тёмная", showBackground = true)
@Composable
private fun AccountLabelDarkPreview() {
    val activeAcc = remember { Account(id = "1", name = "Тинькофф Black", balance = 15000.0) }
    val trashAcc = remember { Account(id = "2", name = "Альфа-Банк", balance = 3000.0, isDeleted = true) }
    val targetAcc = remember { Account(id = "3", name = "ВТБ", balance = 5000.0) }

    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountLabel(account = activeAcc)
                AccountLabel(account = trashAcc)
                AccountLabel(account = null, nameSnapshot = "Сбербанк")

                TransferRouteTitle(
                    sourceAccount = activeAcc,
                    sourceNameSnapshot = null,
                    targetAccount = targetAcc,
                    targetNameSnapshot = null
                )
                TransferRouteTitle(
                    sourceAccount = null,
                    sourceNameSnapshot = "Сбербанк",
                    targetAccount = targetAcc,
                    targetNameSnapshot = null
                )
            }
        }
    }
}