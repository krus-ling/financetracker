package ru.krusling.limito.core.uikit.components.icon

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.krusling.limito.core.uikit.R
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme

/**
 * Единый реестр системных UI-иконок Finance Tracker (Lucide, `24dp`, `strokeWidth="2"`, `round`).
 *
 * Рекомендуемые размеры:
 * - `24.dp` — верхняя панель и нижняя навигация;
 * - `20.dp` — карточки, строки меню и кнопки действий;
 * - `18.dp` — чипы, поиск и компактные бейджи.
 */
object AppIcons {
    // Навигация (9)
    @DrawableRes val Home: Int = R.drawable.ic_ui_home
    @DrawableRes val Analytics: Int = R.drawable.ic_ui_analytics
    @DrawableRes val Profile: Int = R.drawable.ic_ui_profile
    @DrawableRes val ArrowLeft: Int = R.drawable.ic_ui_arrow_left
    @DrawableRes val ArrowRight: Int = R.drawable.ic_ui_arrow_right
    @DrawableRes val ChevronRight: Int = R.drawable.ic_ui_chevron_right
    @DrawableRes val ChevronLeft: Int = R.drawable.ic_ui_chevron_left
    @DrawableRes val ChevronDown: Int = R.drawable.ic_ui_chevron_down
    @DrawableRes val ChevronUp: Int = R.drawable.ic_ui_chevron_up

    // Действия (14 + залитая звезда)
    @DrawableRes val Add: Int = R.drawable.ic_ui_add
    @DrawableRes val Close: Int = R.drawable.ic_ui_close
    @DrawableRes val Check: Int = R.drawable.ic_ui_check
    @DrawableRes val Search: Int = R.drawable.ic_ui_search
    @DrawableRes val Edit: Int = R.drawable.ic_ui_edit
    @DrawableRes val Delete: Int = R.drawable.ic_ui_delete
    @DrawableRes val Restore: Int = R.drawable.ic_ui_restore
    @DrawableRes val Reset: Int = R.drawable.ic_ui_reset
    @DrawableRes val Refresh: Int = R.drawable.ic_ui_refresh
    @DrawableRes val Download: Int = R.drawable.ic_ui_download
    @DrawableRes val Eye: Int = R.drawable.ic_ui_eye
    @DrawableRes val EyeOff: Int = R.drawable.ic_ui_eye_off
    @DrawableRes val Star: Int = R.drawable.ic_ui_star
    @DrawableRes val StarFilled: Int = R.drawable.ic_ui_star_filled
    @DrawableRes val Backspace: Int = R.drawable.ic_ui_backspace
    @DrawableRes val Settings: Int = R.drawable.ic_ui_settings

    // Финансы (11)
    @DrawableRes val Wallet: Int = R.drawable.ic_ui_wallet
    @DrawableRes val Transfer: Int = R.drawable.ic_ui_transfer
    @DrawableRes val ArrowDown: Int = R.drawable.ic_ui_arrow_down
    @DrawableRes val ArrowUp: Int = R.drawable.ic_ui_arrow_up
    @DrawableRes val Categories: Int = R.drawable.ic_ui_categories
    @DrawableRes val Savings: Int = R.drawable.ic_ui_savings
    @DrawableRes val Payments: Int = R.drawable.ic_ui_payments
    @DrawableRes val Receipt: Int = R.drawable.ic_ui_receipt
    @DrawableRes val TrendingUp: Int = R.drawable.ic_ui_trending_up
    @DrawableRes val TrendingDown: Int = R.drawable.ic_ui_trending_down
    @DrawableRes val TrendingFlat: Int = R.drawable.ic_ui_trending_flat

    // Формы и профиль (11)
    @DrawableRes val Calendar: Int = R.drawable.ic_ui_calendar
    @DrawableRes val Notes: Int = R.drawable.ic_ui_notes
    @DrawableRes val Mic: Int = R.drawable.ic_ui_mic
    @DrawableRes val Camera: Int = R.drawable.ic_ui_camera
    @DrawableRes val Palette: Int = R.drawable.ic_ui_palette
    @DrawableRes val Lock: Int = R.drawable.ic_ui_lock
    @DrawableRes val Bell: Int = R.drawable.ic_ui_bell
    @DrawableRes val Smartphone: Int = R.drawable.ic_ui_smartphone
    @DrawableRes val Document: Int = R.drawable.ic_ui_document
    @DrawableRes val Licenses: Int = R.drawable.ic_ui_licenses
    @DrawableRes val ShieldCheck: Int = R.drawable.ic_ui_shield_check

    // Подсказки (7)
    @DrawableRes val Info: Int = R.drawable.ic_ui_info
    @DrawableRes val Help: Int = R.drawable.ic_ui_help
    @DrawableRes val Warning: Int = R.drawable.ic_ui_warning
    @DrawableRes val Speed: Int = R.drawable.ic_ui_speed
    @DrawableRes val Sparkle: Int = R.drawable.ic_ui_sparkle
    @DrawableRes val Touch: Int = R.drawable.ic_ui_touch
    @DrawableRes val Zoom: Int = R.drawable.ic_ui_zoom
}

/** Рекомендуемая сетка размеров для иконок [AppIcons]. */
object AppIconSize {
    val TopBar = 24.dp
    val NavBar = 24.dp
    val CardAction = 20.dp
    val Inline = 18.dp
}

private val PreviewAllIcons = listOf(
    "Home" to AppIcons.Home,
    "Analytics" to AppIcons.Analytics,
    "Profile" to AppIcons.Profile,
    "ArrowLeft" to AppIcons.ArrowLeft,
    "ArrowRight" to AppIcons.ArrowRight,
    "ChevronRight" to AppIcons.ChevronRight,
    "ChevronLeft" to AppIcons.ChevronLeft,
    "ChevronDown" to AppIcons.ChevronDown,
    "ChevronUp" to AppIcons.ChevronUp,
    "Add" to AppIcons.Add,
    "Close" to AppIcons.Close,
    "Check" to AppIcons.Check,
    "Search" to AppIcons.Search,
    "Edit" to AppIcons.Edit,
    "Delete" to AppIcons.Delete,
    "Restore" to AppIcons.Restore,
    "Reset" to AppIcons.Reset,
    "Refresh" to AppIcons.Refresh,
    "Download" to AppIcons.Download,
    "Eye" to AppIcons.Eye,
    "EyeOff" to AppIcons.EyeOff,
    "Star" to AppIcons.Star,
    "StarFilled" to AppIcons.StarFilled,
    "Backspace" to AppIcons.Backspace,
    "Settings" to AppIcons.Settings,
    "Wallet" to AppIcons.Wallet,
    "Transfer" to AppIcons.Transfer,
    "ArrowDown" to AppIcons.ArrowDown,
    "ArrowUp" to AppIcons.ArrowUp,
    "Categories" to AppIcons.Categories,
    "Savings" to AppIcons.Savings,
    "Payments" to AppIcons.Payments,
    "Receipt" to AppIcons.Receipt,
    "TrendingUp" to AppIcons.TrendingUp,
    "TrendingDown" to AppIcons.TrendingDown,
    "TrendingFlat" to AppIcons.TrendingFlat,
    "Calendar" to AppIcons.Calendar,
    "Notes" to AppIcons.Notes,
    "Mic" to AppIcons.Mic,
    "Camera" to AppIcons.Camera,
    "Palette" to AppIcons.Palette,
    "Lock" to AppIcons.Lock,
    "Bell" to AppIcons.Bell,
    "Smartphone" to AppIcons.Smartphone,
    "Document" to AppIcons.Document,
    "Licenses" to AppIcons.Licenses,
    "ShieldCheck" to AppIcons.ShieldCheck,
    "Info" to AppIcons.Info,
    "Help" to AppIcons.Help,
    "Warning" to AppIcons.Warning,
    "Speed" to AppIcons.Speed,
    "Sparkle" to AppIcons.Sparkle,
    "Touch" to AppIcons.Touch,
    "Zoom" to AppIcons.Zoom,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppIconsGalleryPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.background) {
        FlowRow(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PreviewAllIcons.forEach { (name, resId) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(resId),
                        contentDescription = name,
                        modifier = Modifier.size(AppIconSize.TopBar),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "AppIcons — Светлая", widthDp = 420, showBackground = true)
@Composable
private fun AppIconsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppIconsGalleryPreviewContent()
    }
}

@Preview(
    name = "AppIcons — Тёмная",
    widthDp = 420,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AppIconsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AppIconsGalleryPreviewContent()
    }
}
