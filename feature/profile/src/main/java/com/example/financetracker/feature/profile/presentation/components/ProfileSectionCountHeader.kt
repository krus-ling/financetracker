package com.example.financetracker.feature.profile.presentation.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Заголовок секции с пилюлей-счётчиком справа в стиле One UI 9
 * (по образцу `OperationsSectionHeader` в детальной аналитике категории).
 *
 * @param title Заголовок секции.
 * @param countLabel Текст пилюли со склонённым количеством (например, «10 счетов»).
 * @param modifier Внешний модификатор строки.
 * @param muted Приглушённый цвет заголовка (например, для секции «Скрытые»).
 * @param trailingIconRes Опциональная иконка справа от пилюли (например, шеврон раскрытия).
 * @param onClick Если задан, вся строка работает как кнопка (для сворачиваемых секций).
 */
@Composable
internal fun ProfileSectionCountHeader(
    title: String,
    countLabel: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    @DrawableRes trailingIconRes: Int? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (muted) colors.onSurfaceVariant else colors.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceVariant,
            ) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (trailingIconRes != null) {
                Icon(
                    painter = painterResource(trailingIconRes),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Preview(name = "1. Заголовок секции — Светлая тема", showBackground = true)
@Composable
private fun ProfileSectionCountHeaderLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ProfileSectionCountHeader(
                    title = "Счета",
                    countLabel = "4 счёта",
                )
                ProfileSectionCountHeader(
                    title = "Скрытые категории",
                    countLabel = "2 категории",
                    muted = true,
                    trailingIconRes = AppIcons.ChevronDown,
                    onClick = {},
                )
            }
        }
    }
}

@Preview(
    name = "2. Заголовок секции — Тёмная тема",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProfileSectionCountHeaderDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ProfileSectionCountHeader(
                    title = "Счета",
                    countLabel = "4 счёта",
                )
                ProfileSectionCountHeader(
                    title = "Скрытые категории",
                    countLabel = "2 категории",
                    muted = true,
                    trailingIconRes = AppIcons.ChevronDown,
                    onClick = {},
                )
            }
        }
    }
}
