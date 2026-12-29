package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsTab

/**
 * Компонент переключения основных вкладок на экране аналитики.
 *
 * Оборачивает универсальный [AppSegmentedControl], подготавливая переводы вкладок 
 * ([AnalyticsTab.labelRes]) для отображения.
 *
 * @param selectedTab Текущая выбранная вкладка (например, Расходы, Доходы, Динамика).
 * @param onTabSelected Вызывается при нажатии на одну из вкладок с передачей нового значения [AnalyticsTab].
 * @param modifier Модификатор контейнера компонента.
 */
@Composable
fun AnalyticsTabSelector(
    selectedTab: AnalyticsTab,
    onTabSelected: (AnalyticsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = AnalyticsTab.entries.associateWith { stringResource(it.labelRes) }
    AppSegmentedControl(
        items = remember { AnalyticsTab.entries },
        selectedItem = selectedTab,
        onItemSelected = onTabSelected,
        label = { labels[it].orEmpty() },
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
