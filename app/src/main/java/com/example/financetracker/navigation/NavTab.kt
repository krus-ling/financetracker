package com.example.financetracker.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.financetracker.R

enum class NavTab(
    @StringRes val titleRes: Int,
    val icon: ImageVector
) {
    HOME(R.string.nav_tab_home, Icons.Filled.Home),
    ANALYTICS(R.string.nav_tab_analytics, Icons.Filled.Analytics),
    PROFILE(R.string.nav_tab_profile, Icons.Filled.Person)
}
