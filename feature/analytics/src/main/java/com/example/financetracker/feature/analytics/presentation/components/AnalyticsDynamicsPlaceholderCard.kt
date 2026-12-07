package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

@Composable
fun AnalyticsDynamicsPlaceholderCard(
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Keep the chart rising to the right in every layout direction.
    @Suppress("DEPRECATION")
    val chartIcon = Icons.Outlined.ShowChart

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppCircleIcon(
                icon = chartIcon,
                backgroundColor = colors.primaryContainer,
                iconTint = colors.primary,
                size = 56.dp,
            )
            Text(
                text = "Раздел «Динамика» в разработке",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Скоро здесь появится интерактивный график расходов и доходов по дням и месяцам с масштабированием.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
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
