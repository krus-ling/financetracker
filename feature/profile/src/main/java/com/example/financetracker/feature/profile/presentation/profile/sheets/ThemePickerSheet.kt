package com.example.financetracker.feature.profile.presentation.profile.sheets

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R

/**
 * Выбор оформления профиля с немедленным применением темы.
 *
 * @param selectedMode Текущий режим из настроек приложения.
 * @param onThemeSelected Передаёт выбранный режим владельцу состояния.
 * @param onDismiss Закрывает шторку.
 */
@Composable
internal fun ThemePickerSheet(
    selectedMode: AppThemeMode,
    onThemeSelected: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    ProfileSheet(
        title = stringResource(R.string.profile_theme_title),
        onDismiss = onDismiss,
    ) {
        ProfileSheetGroup {
            Column(modifier = Modifier.selectableGroup()) {
                val modes = AppThemeMode.entries
                modes.forEachIndexed { index, mode ->
                    val isSelected = mode == selectedMode
                    ThemeOptionRow(
                        mode = mode,
                        isSelected = isSelected,
                        onClick = { onThemeSelected(mode) },
                    )
                    val nextSelected = modes.getOrNull(index + 1) == selectedMode
                    if (index < modes.lastIndex && !isSelected && !nextSelected) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

/** Показывает режим оформления и отмечает текущий выбор цветом и галочкой. */
@Composable
private fun ThemeOptionRow(
    mode: AppThemeMode,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val descriptionRes = when (mode) {
        AppThemeMode.SYSTEM -> R.string.profile_theme_system_description
        AppThemeMode.LIGHT -> R.string.profile_theme_light_description
        AppThemeMode.DARK -> R.string.profile_theme_dark_description
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isSelected) Modifier.background(appColors.primaryTint) else Modifier)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(mode.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) appColors.primaryAccent else colors.onSurface,
            )
            Text(
                text = stringResource(descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        if (isSelected) {
            Icon(
                painter = painterResource(AppIcons.Check),
                contentDescription = null,
                tint = appColors.primaryAccent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Название режима для списка тем и подписи в профиле. */
@get:StringRes
internal val AppThemeMode.titleRes: Int
    get() = when (this) {
        AppThemeMode.SYSTEM -> R.string.profile_theme_system
        AppThemeMode.LIGHT -> R.string.profile_theme_light
        AppThemeMode.DARK -> R.string.profile_theme_dark
    }

@Preview(name = "System", widthDp = 360, locale = "ru")
@Composable
private fun ThemePickerSystemPreview() {
    FinancetrackerTheme(darkTheme = false) {
        ThemePickerSheet(AppThemeMode.SYSTEM, onThemeSelected = {}, onDismiss = {})
    }
}

@Preview(name = "Light · Large font", widthDp = 360, locale = "ru", fontScale = 1.3f)
@Composable
private fun ThemePickerLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        ThemePickerSheet(AppThemeMode.LIGHT, onThemeSelected = {}, onDismiss = {})
    }
}

@Preview(name = "Dark", widthDp = 360, locale = "ru")
@Composable
private fun ThemePickerDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        ThemePickerSheet(AppThemeMode.DARK, onThemeSelected = {}, onDismiss = {})
    }
}
