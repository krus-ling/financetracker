package com.example.financetracker.core.uikit.components.account

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.category.CategoryColorPreset
import com.example.financetracker.core.uikit.components.color.AppColorPickerDialog
import com.example.financetracker.core.uikit.components.color.AppIconStylePanel
import com.example.financetracker.core.uikit.components.color.ColorPickerTarget
import com.example.financetracker.core.uikit.components.indicator.AppPagerIndicator
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

enum class AccountIconTab { BANKS, GENERAL }

private const val AccountGridColumns = 5
private const val AccountGridRows = 2
private const val AccountPageSize = AccountGridColumns * AccountGridRows
private val AccountCellHeight = 48.dp
private val AccountGridSpacing = 8.dp
private val AccountCellShape = RoundedCornerShape(12.dp)

/**
 * Выбор иконки счёта в двух вкладках с постраничной сеткой.
 * Панель пресетов и диалог произвольных цветов доступны на вкладке обычных иконок.
 *
 * @param selectedIconKey Ключ выбранной иконки. Допускается суффикс цветов.
 * @param selectedIconResId Ресурс иконки для предпросмотра в диалоге выбора цвета.
 * @param backgroundColor Текущий цвет подложки иконки.
 * @param iconColor Текущий цвет иконки.
 * @param isStylePanelVisible Раскрыта ли панель настройки цветов.
 * @param onIconClick Вызывается при выборе иконки.
 * @param onToggleStylePanel Переключает видимость панели настройки цветов.
 * @param onBackgroundPresetClick Применяет выбранный пресет подложки.
 * @param onIconPresetClick Применяет выбранный пресет цвета иконки.
 * @param onCustomColorsApplied Передаёт цвета, подтверждённые в диалоге.
 * @param onClearFocus Снимает фокус при переключении вкладки, выборе иконки или открытии диалога.
 * @param modifier Модификатор контейнера секции.
 */
@Composable
fun AccountIconPickerSection(
    selectedIconKey: String,
    selectedIconResId: Int,
    backgroundColor: Color,
    iconColor: Color,
    isStylePanelVisible: Boolean,
    onIconClick: (AccountIconOption) -> Unit,
    onToggleStylePanel: () -> Unit,
    onBackgroundPresetClick: (CategoryColorPreset) -> Unit,
    onIconPresetClick: (Color) -> Unit,
    onCustomColorsApplied: (backgroundColor: Color, iconColor: Color) -> Unit,
    onClearFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember {
        mutableStateOf(
            if (AccountStyleRegistry.isBankKey(selectedIconKey)) {
                AccountIconTab.BANKS
            } else {
                AccountIconTab.GENERAL
            }
        )
    }

    var colorPickerTarget by remember { mutableStateOf<ColorPickerTarget?>(null) }

    val banksLabel = stringResource(R.string.account_icon_tab_banks)
    val generalLabel = stringResource(R.string.account_icon_tab_general)
    val options = when (activeTab) {
        AccountIconTab.BANKS -> AccountStyleRegistry.BankOptions
        AccountIconTab.GENERAL -> AccountStyleRegistry.GeneralOptions
    }

    val canCustomizeColors = activeTab == AccountIconTab.GENERAL &&
            !AccountStyleRegistry.isBankKey(selectedIconKey)

    LaunchedEffect(isStylePanelVisible) {
        if (isStylePanelVisible && !AccountStyleRegistry.isBankKey(selectedIconKey)) {
            activeTab = AccountIconTab.GENERAL
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.account_icon_section_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (canCustomizeColors) {
                    Text(
                        text = stringResource(
                            if (isStylePanelVisible) R.string.account_icon_hide_colors
                            else R.string.account_icon_show_colors
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.appColors.primaryAccent,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleStylePanel)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            AppSegmentedControl(
                items = AccountIconTab.entries,
                selectedItem = activeTab,
                onItemSelected = { tab ->
                    onClearFocus()
                    activeTab = tab
                    if (tab == AccountIconTab.BANKS && isStylePanelVisible) {
                        onToggleStylePanel()
                    }
                },
                label = { tab ->
                    when (tab) {
                        AccountIconTab.BANKS -> banksLabel
                        AccountIconTab.GENERAL -> generalLabel
                    }
                },
            )

            key(activeTab) {
                AccountIconGridPager(
                    options = options,
                    selectedIconKey = selectedIconKey,
                    onIconClick = { option ->
                        onClearFocus()
                        onIconClick(option)
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = canCustomizeColors && isStylePanelVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            AppIconStylePanel(
                backgroundColor = backgroundColor,
                iconColor = iconColor,
                onBackgroundPresetClick = onBackgroundPresetClick,
                onIconPresetClick = onIconPresetClick,
                onOpenCustomPicker = { target ->
                    onClearFocus()
                    colorPickerTarget = target
                },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }

    colorPickerTarget?.let { target ->
        AppColorPickerDialog(
            iconResId = selectedIconResId,
            initialBackgroundColor = backgroundColor,
            initialIconColor = iconColor,
            initialTarget = target,
            onDismiss = { colorPickerTarget = null },
            onApply = { newBg, newFg ->
                colorPickerTarget = null
                onCustomColorsApplied(newBg, newFg)
            },
        )
    }
}

@Composable
private fun AccountIconGridPager(
    options: List<AccountIconOption>,
    selectedIconKey: String,
    onIconClick: (AccountIconOption) -> Unit,
) {
    val pages = remember(options) {
        options.chunked(AccountPageSize).map { it.chunked(AccountGridColumns) }
    }
    if (pages.isEmpty()) return

    val selectedKey = AccountStyleRegistry.extractBaseKey(selectedIconKey)
    val selectedIndex = remember(options, selectedKey) {
        options.indexOfFirst { it.key == selectedKey }
    }
    val selectedPageIndex = selectedIndex.coerceAtLeast(0) / AccountPageSize
    val pagerState = rememberPagerState(initialPage = selectedPageIndex) { pages.size }

    LaunchedEffect(options, selectedKey) {
        if (selectedIndex >= 0 && pagerState.currentPage != selectedPageIndex) {
            pagerState.animateScrollToPage(selectedPageIndex)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(AccountGridSpacing)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) { pageIndex ->
            Column(verticalArrangement = Arrangement.spacedBy(AccountGridSpacing)) {
                repeat(AccountGridRows) { rowIndex ->
                    val rowOptions = pages[pageIndex].getOrNull(rowIndex).orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AccountGridSpacing),
                    ) {
                        rowOptions.forEach { option ->
                            AccountIconGridCell(
                                option = option,
                                isSelected = option.key == selectedKey,
                                onClick = { onIconClick(option) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(AccountGridColumns - rowOptions.size) {
                            Spacer(Modifier.weight(1f).height(AccountCellHeight))
                        }
                    }
                }
            }
        }

        if (pages.size > 1) {
            AppPagerIndicator(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
            )
        }
    }
}

@Composable
private fun AccountIconGridCell(
    option: AccountIconOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = MaterialTheme.appColors.primaryAccent
    val selection = if (isSelected) {
        Modifier
            .background(MaterialTheme.appColors.primaryTint)
            .border(1.5.dp, accentColor, AccountCellShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .height(AccountCellHeight)
            .clip(AccountCellShape)
            .then(selection)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (option.isBank) {
            AccountIcon(style = option.defaultStyle, size = 34.dp)
        } else {
            Icon(
                painter = painterResource(option.iconResId),
                contentDescription = null,
                tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Preview(name = "Банки — светлая тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AccountIconPickerBanksPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AccountIconPickerPreviewContent(
            selectedIconKey = "ic_bank_tbank",
            isStylePanelVisible = false,
        )
    }
}

@Preview(name = "Иконки и цвета — тёмная тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AccountIconPickerGeneralPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AccountIconPickerPreviewContent(
            selectedIconKey = "ic_account_gem|0F5C4A|FFFFFF",
            isStylePanelVisible = true,
        )
    }
}

@Composable
private fun AccountIconPickerPreviewContent(
    selectedIconKey: String,
    isStylePanelVisible: Boolean,
) {
    val style = AccountStyleRegistry.getStyle(selectedIconKey)
    Surface(color = MaterialTheme.colorScheme.background) {
        AccountIconPickerSection(
            selectedIconKey = selectedIconKey,
            selectedIconResId = style.iconResId,
            backgroundColor = style.backgroundColor,
            iconColor = style.iconColor,
            isStylePanelVisible = isStylePanelVisible,
            onIconClick = {},
            onToggleStylePanel = {},
            onBackgroundPresetClick = {},
            onIconPresetClick = {},
            onCustomColorsApplied = { _, _ -> },
            onClearFocus = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}