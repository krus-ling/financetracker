package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.transaction.AppSegmentedControl
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab

@Composable
fun AnalyticsTabSelector(
    selectedTab: AnalyticsTab,
    onTabSelected: (AnalyticsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppSegmentedControl(
        items = remember { AnalyticsTab.entries },
        selectedItem = selectedTab,
        onItemSelected = onTabSelected,
        label = { it.label },
        modifier = modifier,
    )
}

@Preview(name = "Расходы — светлая", widthDp = 360)
@Composable
private fun AnalyticsTabSelectorLightPreview() {
    AnalyticsTabSelectorPreview(darkTheme = false, tab = AnalyticsTab.EXPENSE)
}

@Preview(name = "Динамика — тёмная", widthDp = 360)
@Composable
private fun AnalyticsTabSelectorDarkPreview() {
    AnalyticsTabSelectorPreview(darkTheme = true, tab = AnalyticsTab.DYNAMICS)
}

@Composable
private fun AnalyticsTabSelectorPreview(darkTheme: Boolean, tab: AnalyticsTab) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsTabSelector(
                selectedTab = tab,
                onTabSelected = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
