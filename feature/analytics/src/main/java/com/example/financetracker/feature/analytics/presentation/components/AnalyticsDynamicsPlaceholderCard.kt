package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.state.AppEmptyStateCard
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.R

/**
 * Карточка-заглушка для вкладки "Динамика" на экране аналитики.
 *
 * Сообщает пользователю о том, что функционал линейных графиков и истории по месяцам/годам
 * находится в разработке. Оборачивает базовый [AppEmptyStateCard].
 *
 * @param modifier Модификатор контейнера карточки.
 */
@Composable
fun AnalyticsDynamicsPlaceholderCard(
    modifier: Modifier = Modifier,
) {
    AppEmptyStateCard(
        icon = Icons.AutoMirrored.Outlined.ShowChart,
        title = stringResource(R.string.analytics_dynamics_title),
        description = stringResource(R.string.analytics_dynamics_description),
        modifier = modifier,
    )
}

@Preview(name = "Динамика — светлая", widthDp = 360)
@Composable
private fun AnalyticsDynamicsLightPreview() {
    AnalyticsDynamicsPreview(darkTheme = false)
}

@Preview(name = "Динамика — тёмная", widthDp = 360)
@Composable
private fun AnalyticsDynamicsDarkPreview() {
    AnalyticsDynamicsPreview(darkTheme = true)
}

@Composable
private fun AnalyticsDynamicsPreview(darkTheme: Boolean) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsDynamicsPlaceholderCard(modifier = Modifier.padding(16.dp))
        }
    }
}