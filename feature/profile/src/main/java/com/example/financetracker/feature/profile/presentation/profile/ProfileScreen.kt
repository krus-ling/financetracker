package com.example.financetracker.feature.profile.presentation.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.profile.components.ProfileItemCard

/**
 * Главный экран профиля пользователя.
 *
 * Отображает информацию о пользователе и сгруппированный блок финансовых настроек:
 * управление категориями, месячными лимитами и доступ к корзине удалённых объектов.
 *
 * @param modifier Модификатор корневого контейнера экрана.
 * @param onOpenCategories Колбэк перехода к управлению категориями.
 * @param onOpenTrash Колбэк перехода в корзину.
 * @param onOpenMonthlyLimits Колбэк перехода к настройке месячных лимитов.
 */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onOpenCategories: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenMonthlyLimits: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = null,
            tint = MaterialTheme.appColors.primaryAccent,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = stringResource(R.string.profile_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
        )

        // Раздел «Финансы»
        Text(
            text = stringResource(R.string.profile_section_finance),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.appColors.primaryAccent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        // Сгруппированный блок настроек «Финансы»
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            ProfileItemCard(
                title = stringResource(R.string.profile_categories_title),
                subtitle = stringResource(R.string.profile_categories_subtitle),
                icon = Icons.Filled.Category,
                onClick = onOpenCategories,
                showDivider = true
            )
            ProfileItemCard(
                title = stringResource(R.string.monthly_limits_title),
                subtitle = stringResource(R.string.monthly_limits_subtitle),
                icon = Icons.Outlined.Savings,
                onClick = onOpenMonthlyLimits,
                showDivider = true
            )
            ProfileItemCard(
                title = stringResource(R.string.profile_trash_title),
                subtitle = stringResource(R.string.profile_trash_subtitle),
                icon = Icons.Filled.DeleteOutline,
                iconTint = MaterialTheme.colorScheme.error,
                iconBackgroundColor = MaterialTheme.colorScheme.errorContainer,
                onClick = onOpenTrash,
                showDivider = false
            )
        }
    }
}

@Preview(name = "ProfileScreen - Light", showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    FinancetrackerTheme {
        ProfileScreen()
    }
}

@Preview(name = "ProfileScreen - Dark", showBackground = true)
@Composable
private fun ProfileScreenDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        ProfileScreen()
    }
}