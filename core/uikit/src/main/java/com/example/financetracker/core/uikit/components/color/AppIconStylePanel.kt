package com.example.financetracker.core.uikit.components.color

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.category.CategoryColorPreset
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.InkPrimary
import com.example.financetracker.core.uikit.theme.appColors

private val SwatchSize = 30.dp
private val SwatchSpacing = 8.dp

private val RainbowRingColors = listOf(
    Color(0xFFEF4444),
    Color(0xFFF59E0B),
    Color(0xFF22C55E),
    Color(0xFF06B6D4),
    Color(0xFF3B82F6),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFFEF4444)
)

/**
 * Раскрывающаяся карточка выбора цвета фона кружка и цвета контура иконки.
 *
 * Выбор пресета фона автоматически подбирает парный оттенок иконки, после чего
 * пользователь может изменить цвет самой иконки или открыть полную палитру кнопкой «Ещё».
 *
 * @param backgroundColor Текущий выбранный цвет фона.
 * @param iconColor Текущий выбранный цвет иконки.
 * @param onBackgroundPresetClick Колбэк выбора готового пресета фона (с парным цветом иконки).
 * @param onIconPresetClick Колбэк выбора готового цвета для штриха иконки.
 * @param onOpenCustomPicker Колбэк открытия расширенного HSV-пикера для фона или иконки.
 * @param modifier Внешний модификатор контейнера панели.
 */
@Composable
fun AppIconStylePanel(
    backgroundColor: Color,
    iconColor: Color,
    onBackgroundPresetClick: (CategoryColorPreset) -> Unit,
    onIconPresetClick: (Color) -> Unit,
    onOpenCustomPicker: (ColorPickerTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgPresets = CategoryStyleRegistry.BackgroundPresets
    val fgPresets = CategoryStyleRegistry.IconColorPresets
    val isCustomBg = remember(backgroundColor) {
        bgPresets.none { it.backgroundColor.toArgb() == backgroundColor.toArgb() }
    }
    val isCustomFg = remember(iconColor) {
        fgPresets.none { it.toArgb() == iconColor.toArgb() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ColorSwatchRow(
            title = stringResource(R.string.icon_style_bg_color),
            customColor = backgroundColor,
            isCustomActive = isCustomBg,
            onOpenCustomPicker = { onOpenCustomPicker(ColorPickerTarget.BACKGROUND) }
        ) {
            bgPresets.forEach { preset ->
                ColorSwatchCircle(
                    color = preset.backgroundColor,
                    checkColor = preset.defaultIconColor,
                    isSelected = preset.backgroundColor.toArgb() == backgroundColor.toArgb(),
                    onClick = { onBackgroundPresetClick(preset) }
                )
            }
        }

        ColorSwatchRow(
            title = stringResource(R.string.icon_style_fg_color),
            customColor = iconColor,
            isCustomActive = isCustomFg,
            onOpenCustomPicker = { onOpenCustomPicker(ColorPickerTarget.ICON) }
        ) {
            fgPresets.forEach { color ->
                val checkTint = if (color.luminance() > 0.6f) InkPrimary else Color.White
                ColorSwatchCircle(
                    color = color,
                    checkColor = checkTint,
                    isSelected = color.toArgb() == iconColor.toArgb(),
                    onClick = { onIconPresetClick(color) }
                )
            }
        }
    }
}

/**
 * Строка выбора цвета внутри [AppIconStylePanel]: заголовок, горизонтальная лента
 * пресетов и завершающая кнопка «Ещё» для произвольного цвета.
 *
 * @param title Подпись группы цветов.
 * @param customColor Текущий активный цвет (отображается в индикаторе кнопки «Ещё», если выбран нестандартный оттенок).
 * @param isCustomActive Выбран ли цвет не из базовых пресетов.
 * @param onOpenCustomPicker Колбэк открытия расширенного HSV-пикера.
 * @param swatches Набор кружков [ColorSwatchCircle], передаваемых в ленту.
 */
@Composable
private fun ColorSwatchRow(
    title: String,
    customColor: Color,
    isCustomActive: Boolean,
    onOpenCustomPicker: () -> Unit,
    swatches: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SwatchSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches()
            MoreColorButton(
                customColor = customColor,
                isCustomActive = isCustomActive,
                onClick = onOpenCustomPicker
            )
        }
    }
}

/**
 * Кружок цветового пресета с галочкой при активном выборе.
 *
 * @param color Цвет заливки кружка.
 * @param checkColor Цвет галочки внутри кружка.
 * @param isSelected Выбран ли данный цвет.
 * @param onClick Колбэк выбора цвета.
 */
@Composable
private fun ColorSwatchCircle(
    color: Color,
    checkColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(SwatchSize)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.appColors.primaryAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                painter = painterResource(AppIcons.Check),
                contentDescription = null,
                tint = checkColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Кнопка «Ещё» в конце палитры пресетов, открывающая расширенный выбор цвета.
 *
 * @param customColor Кастомный цвет, показываемый вместо радужного кружка при [isCustomActive].
 * @param isCustomActive Признак того, что активен цвет вне списка базовых пресетов.
 * @param onClick Колбэк открытия [AppColorPickerDialog].
 */
@Composable
private fun MoreColorButton(
    customColor: Color,
    isCustomActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(SwatchSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (isCustomActive) 2.dp else 1.dp,
                color = if (isCustomActive) MaterialTheme.appColors.primaryAccent else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
        ) {
            if (isCustomActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(customColor)
                        .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            } else {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(brush = Brush.sweepGradient(RainbowRingColors))
                }
            }
        }
        Text(
            text = stringResource(R.string.icon_style_more_color),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview(name = "Светлая (пресеты)", showBackground = true)
@Composable
private fun AppIconStylePanelLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                AppIconStylePanel(
                    backgroundColor = Color(0xFFD3E7E0),
                    iconColor = Color(0xFF0F5C4A),
                    onBackgroundPresetClick = {},
                    onIconPresetClick = {},
                    onOpenCustomPicker = {}
                )
            }
        }
    }
}

@Preview(name = "Тёмная (свой цвет «Ещё»)", showBackground = true)
@Composable
private fun AppIconStylePanelDarkCustomPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                AppIconStylePanel(
                    backgroundColor = Color(0xFF2B4C7E),
                    iconColor = Color(0xFFFFD166),
                    onBackgroundPresetClick = {},
                    onIconPresetClick = {},
                    onOpenCustomPicker = {}
                )
            }
        }
    }
}