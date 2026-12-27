package com.example.financetracker.feature.profile.presentation.profile.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Универсальный элемент списка в настройках и профиле пользователя.
 *
 * @param title Заголовок пункта настройки.
 * @param subtitle Описание или текущий статус настройки.
 * @param painter Векторная иконка для отображения в круглой подложке.
 * @param onClick Обработчик нажатия на элемент.
 * @param modifier Модификатор контейнера элемента.
 * @param badgeText Текст бейджа перед стрелкой. При null бейдж скрыт.
 * @param badgeContainerColor Цвет фона бейджа.
 * @param badgeContentColor Цвет текста бейджа.
 * @param iconTint Цвет иконки.
 * @param iconBackgroundColor Цвет круглой подложки иконки.
 * @param showDivider Флаг отрисовки тонкого горизонтального разделителя под элементом.
 */
@Composable
fun ProfileItemCard(
    title: String,
    painter: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    iconTint: Color = MaterialTheme.appColors.primaryAccent,
    iconBackgroundColor: Color = MaterialTheme.appColors.primaryTint,
    showDivider: Boolean = false,
    badgeContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppCircleIcon(
                painter = painter,
                backgroundColor = iconBackgroundColor,
                iconTint = iconTint,
                size = 42.dp
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (badgeText != null) {
                Surface(
                    shape = CircleShape,
                    color = badgeContainerColor,
                    contentColor = badgeContentColor,
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp)
            )
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }
}

/**
 * Перегрузка для системных векторных иконок [ImageVector] (Icons.Default / Icons.Filled).
 */
@Composable
fun ProfileItemCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.appColors.primaryAccent,
    iconBackgroundColor: Color = MaterialTheme.appColors.primaryTint,
    showDivider: Boolean = false,
    badgeText: String? = null,
    badgeContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
) {
    ProfileItemCard(
        title = title,
        subtitle = subtitle,
        painter = rememberVectorPainter(image = icon),
        onClick = onClick,
        modifier = modifier,
        iconTint = iconTint,
        iconBackgroundColor = iconBackgroundColor,
        showDivider = showDivider,
        badgeText = badgeText,
        badgeContainerColor = badgeContainerColor,
        badgeContentColor = badgeContentColor,
    )
}

/**
 * Перегрузка для XML-векторов и картинок из ресурсов (@DrawableRes).
 */
@Composable
fun ProfileItemCard(
    title: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.appColors.primaryAccent,
    iconBackgroundColor: Color = MaterialTheme.appColors.primaryTint,
    showDivider: Boolean = false,
    badgeText: String? = null,
    badgeContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
) {
    ProfileItemCard(
        title = title,
        subtitle = subtitle,
        painter = painterResource(id = iconRes),
        onClick = onClick,
        modifier = modifier,
        iconTint = iconTint,
        iconBackgroundColor = iconBackgroundColor,
        showDivider = showDivider,
        badgeText = badgeText,
        badgeContainerColor = badgeContainerColor,
        badgeContentColor = badgeContentColor,
    )
}

@Preview(name = "1. Категории (Светлая)", showBackground = true)
@Composable
private fun ProfileItemCategoriesPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ProfileItemCard(
                title = "Категории",
                subtitle = "Расходы и доходы",
                icon = Icons.Filled.Category,
                onClick = {}
            )
        }
    }
}

@Preview(name = "2. Корзина (Акцент удаления)", showBackground = true)
@Composable
private fun ProfileItemTrashPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ProfileItemCard(
                title = "Корзина",
                subtitle = "Счетов: 1 · Операций: 2",
                badgeText = "3",
                icon = Icons.Filled.DeleteOutline,
                iconTint = MaterialTheme.colorScheme.error,
                iconBackgroundColor = MaterialTheme.colorScheme.errorContainer,
                onClick = {}
            )
        }
    }
}

@Preview(
    name = "3. Уведомления (Тёмная тема)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ProfileItemDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ProfileItemCard(
                title = "Уведомления",
                subtitle = "Бюджеты, синхронизация, напоминания",
                icon = Icons.Filled.Notifications,
                onClick = {}
            )
        }
    }
}

@Preview(name = "4. Группа в карточке (Как в макете)", showBackground = true)
@Composable
private fun ProfileItemGroupPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                ProfileItemCard(
                    title = "Счета",
                    subtitle = "4 счёта",
                    icon = Icons.Filled.AccountBalanceWallet,
                    onClick = {},
                    showDivider = true
                )
                ProfileItemCard(
                    title = "Категории и бюджеты",
                    subtitle = "Расходы и доходы",
                    icon = Icons.Filled.Category,
                    onClick = {},
                    showDivider = true
                )
                ProfileItemCard(
                    title = "Экспорт данных",
                    subtitle = "CSV или JSON",
                    icon = Icons.Filled.Download,
                    onClick = {},
                    showDivider = false
                )
            }
        }
    }
}