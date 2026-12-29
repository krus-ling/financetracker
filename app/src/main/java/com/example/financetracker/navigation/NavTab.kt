package com.example.financetracker.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.financetracker.R
import com.example.financetracker.core.uikit.components.icon.AppIcons

enum class NavTab(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
) {
    HOME(R.string.nav_tab_home, AppIcons.Home),
    LIMITS(R.string.nav_tab_limits, AppIcons.Speed),
    ANALYTICS(R.string.nav_tab_analytics, AppIcons.Analytics),
    PROFILE(R.string.nav_tab_profile, AppIcons.Profile),
}
