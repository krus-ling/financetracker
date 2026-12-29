package com.example.financetracker.feature.profile.presentation.profile.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.uikit.components.avatar.UserAvatar
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R

/**
 * Показывает локальный профиль и сводку по данным на устройстве.
 *
 * @param accountsCount Количество активных счетов.
 * @param categoriesCount Общее количество категорий расходов и доходов.
 * @param transactionsCount Количество операций вне корзины.
 * @param modifier Модификатор карточки.
 * @param userName Имя пользователя. Если оно пустое, карточка показывает «Гость».
 * @param userAvatarPath Путь к локальному файлу аватара.
 * @param onClick Открывает редактирование профиля.
 */
@Composable
internal fun ProfileHeroCard(
    accountsCount: Int,
    categoriesCount: Int,
    transactionsCount: Int,
    modifier: Modifier = Modifier,
    userName: String = "",
    userAvatarPath: String? = null,
    onClick: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
        color = colors.surface,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(
                avatarModel = userAvatarPath,
                userName = userName,
                size = 54.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ProfileHeroHeader(userName = userName)
                Text(
                    text = stringResource(
                        R.string.profile_summary,
                        pluralStringResource(R.plurals.profile_accounts_plural, accountsCount, accountsCount),
                        pluralStringResource(R.plurals.profile_categories_plural, categoriesCount, categoriesCount),
                        pluralStringResource(R.plurals.profile_transactions_plural, transactionsCount, transactionsCount),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(AppIcons.ChevronRight),
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Переносит плашку локального профиля под имя, когда им не хватает места в одной строке. */
@Composable
private fun ProfileHeroHeader(userName: String) {
    val appColors = MaterialTheme.appColors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = userName.ifBlank { stringResource(R.string.profile_guest) },
            style = MaterialTheme.typography.titleMedium,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier
                .background(appColors.primaryTint, CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(AppIcons.Smartphone),
                contentDescription = null,
                tint = appColors.primaryAccent,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = stringResource(R.string.profile_subtitle),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = appColors.primaryAccent,
            )
        }
    }
}

@Preview(name = "Light", widthDp = 360, locale = "ru")
@Preview(name = "Dark", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large font", widthDp = 360, locale = "ru", fontScale = 1.3f)
@Composable
private fun ProfileHeroCardPreview() {
    FinancetrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProfileHeroCard(
                    accountsCount = 4,
                    categoriesCount = 24,
                    transactionsCount = 767,
                    userName = "",
                    userAvatarPath = null,
                    onClick = {},
                )
                ProfileHeroCard(
                    accountsCount = 4,
                    categoriesCount = 24,
                    transactionsCount = 767,
                    userName = "Егор",
                    userAvatarPath = null,
                    onClick = {},
                )
            }
        }
    }
}

