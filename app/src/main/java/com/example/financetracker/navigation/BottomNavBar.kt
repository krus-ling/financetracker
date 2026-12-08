package com.example.financetracker.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

@Composable
fun BottomNavBar(
    currentTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        NavigationBar(
            modifier = Modifier,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            NavTab.entries.forEach { tab ->
                val selected = tab == currentTab

                NavigationBarItem(
                    selected = selected,
                    onClick = { onTabSelected(tab) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 4.dp
                            )
                        )
                    },
                    label = { Text(tab.title) },
                    colors = NavigationBarItemDefaults.colors(
                        // Активное состояние
                        selectedIconColor = MaterialTheme.appColors.primaryAccent,
                        selectedTextColor = MaterialTheme.appColors.primaryAccent,
                        indicatorColor = MaterialTheme.appColors.primaryTint,

                        // Неактивное состояние (приглушённый серый цвет)
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                )
            }
        }
    }

}

@Preview(showBackground = true)
@Composable
private fun BottomNavBarPreview() {
    FinancetrackerTheme {
        BottomNavBar(
            currentTab = NavTab.HOME,
            onTabSelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomNavBarDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        BottomNavBar(
            currentTab = NavTab.HOME,
            onTabSelected = {}
        )
    }
}
