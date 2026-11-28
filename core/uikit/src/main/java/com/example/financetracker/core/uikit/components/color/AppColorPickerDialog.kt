package com.example.financetracker.core.uikit.components.color

import android.graphics.Color as AndroidColor
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.financetracker.core.uikit.R
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.components.transaction.AppSegmentedControl
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import java.util.Locale

/**
 * Целевая часть иконки, редактируемая в палитре [AppColorPickerDialog].
 */
enum class ColorPickerTarget(val title: String) {
    BACKGROUND("Цвет фона"),
    ICON("Цвет иконки")
}

private val HueSpectrumColors = listOf(
    Color.Red,
    Color.Yellow,
    Color.Green,
    Color.Cyan,
    Color.Blue,
    Color.Magenta,
    Color.Red
)

/**
 * Диалог расширение выбора цвета для фона и контура категории.
 */
@Composable
fun AppColorPickerDialog(
    @DrawableRes iconResId: Int,
    initialBackgroundColor: Color,
    initialIconColor: Color,
    initialTarget: ColorPickerTarget = ColorPickerTarget.BACKGROUND,
    onDismiss: () -> Unit,
    onApply: (backgroundColor: Color, iconColor: Color) -> Unit
) {
    val focusManager = LocalFocusManager.current

    var target by remember { mutableStateOf(initialTarget) }
    var draftBackground by remember { mutableStateOf(initialBackgroundColor) }
    var draftIconColor by remember { mutableStateOf(initialIconColor) }

    val initialColor = if (initialTarget == ColorPickerTarget.BACKGROUND) {
        initialBackgroundColor
    } else {
        initialIconColor
    }
    val initialHsv = remember { colorToHsv(initialColor) }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2]) }

    val activeColor = if (target == ColorPickerTarget.BACKGROUND) draftBackground else draftIconColor
    var hexText by remember { mutableStateOf(colorToHex(activeColor)) }

    val updateTargetColor = { newColor: Color ->
        if (target == ColorPickerTarget.BACKGROUND) {
            draftBackground = newColor
        } else {
            draftIconColor = newColor
        }
        hexText = colorToHex(newColor)
    }

    // Синхронизуем ползунки и hex-строку при переключении между фоном и штрихом
    LaunchedEffect(target) {
        val color = if (target == ColorPickerTarget.BACKGROUND) draftBackground else draftIconColor
        val hsv = colorToHsv(color)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        hexText = colorToHex(color)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Шапка с крупным превью выбранной связки цветов
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppCircleIcon(
                        iconRes = iconResId,
                        backgroundColor = draftBackground,
                        iconTint = draftIconColor,
                        size = 54.dp,
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                    )

                    Column {
                        Text(
                            text = "Свой цвет",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Фон: #${colorToHex(draftBackground)} · Иконка: #${colorToHex(draftIconColor)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Переключатель цели: Фон / Иконка
                AppSegmentedControl(
                    items = remember { ColorPickerTarget.entries.toList() },
                    selectedItem = target,
                    onItemSelected = { newTarget ->
                        focusManager.clearFocus()
                        target = newTarget
                    },
                    label = { it.title }
                )

                // 2D-панель насыщенности и яркости
                SaturationBrightnessPanel(
                    hue = hue,
                    saturation = saturation,
                    brightness = brightness,
                    selectedColor = activeColor,
                    onChanged = { newSat, newVal ->
                        focusManager.clearFocus()
                        saturation = newSat
                        brightness = newVal
                        updateTargetColor(Color.hsv(hue, saturation, brightness))
                    }
                )

                // Шкала оттенка (Hue)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Оттенок",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${hue.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HueSliderBar(
                        hue = hue,
                        onHueChanged = { newHue ->
                            focusManager.clearFocus()
                            hue = newHue
                            updateTargetColor(Color.hsv(hue, saturation, brightness))
                        }
                    )
                }

                // Поле HEX-кода с цветной меткой
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                    )
                    AppTextField(
                        value = hexText,
                        onValueChange = { input ->
                            val filtered = input
                                .removePrefix("#")
                                .filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
                                .take(6)
                                .uppercase(Locale.US)
                            hexText = filtered
                            if (filtered.length == 6) {
                                parseHexColor(filtered)?.let { parsed ->
                                    if (target == ColorPickerTarget.BACKGROUND) {
                                        draftBackground = parsed
                                    } else {
                                        draftIconColor = parsed
                                    }
                                    val hsv = colorToHsv(parsed)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    brightness = hsv[2]
                                }
                            }
                        },
                        label = "HEX-код",
                        placeholder = "D3E7E0",
                        leadingIcon = {
                            Text(
                                text = "#",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Помощник: строит мягкий пастельный фон и контрастный штрих из текущего Hue
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        val pastelBg = Color.hsv(hue = hue, saturation = 0.14f, value = 0.94f)
                        val deepIcon = Color.hsv(hue = hue, saturation = 0.78f, value = 0.55f)
                        draftBackground = pastelBg
                        draftIconColor = deepIcon
                        if (target == ColorPickerTarget.BACKGROUND) {
                            saturation = 0.14f
                            brightness = 0.94f
                            hexText = colorToHex(pastelBg)
                        } else {
                            saturation = 0.78f
                            brightness = 0.55f
                            hexText = colorToHex(deepIcon)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(
                        text = "Подобрать оттенок",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Кнопки действия
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppSecondaryButton(
                        text = "Отмена",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    AppPrimaryButton(
                        text = "Применить",
                        onClick = { onApply(draftBackground, draftIconColor) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SaturationBrightnessPanel(
    hue: Float,
    saturation: Float,
    brightness: Float,
    selectedColor: Color,
    onChanged: (saturation: Float, brightness: Float) -> Unit
) {
    val currentOnChanged by rememberUpdatedState(onChanged)
    val borderColor = MaterialTheme.colorScheme.outline
    val panelShape = RoundedCornerShape(16.dp)
    val pureHueColor = Color.hsv(hue, 1f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(panelShape)
            .border(1.dp, borderColor, panelShape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val s = (offset.x / size.width).coerceIn(0f, 1f)
                        val v = (1f - offset.y / size.height).coerceIn(0f, 1f)
                        currentOnChanged(s, v)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val s = (change.position.x / size.width).coerceIn(0f, 1f)
                        val v = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                        currentOnChanged(s, v)
                    }
                }
        ) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, pureHueColor)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )
            val center = Offset(
                x = (saturation * size.width).coerceIn(0f, size.width),
                y = ((1f - brightness) * size.height).coerceIn(0f, size.height)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = 11.dp.toPx(),
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 9.5.dp.toPx(),
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                color = selectedColor,
                radius = 7.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
private fun HueSliderBar(
    hue: Float,
    onHueChanged: (Float) -> Unit
) {
    val currentOnHueChanged by rememberUpdatedState(onHueChanged)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val thumbRadiusPx = 10.dp.toPx()
                    val usable = (size.width - thumbRadiusPx * 2).coerceAtLeast(1f)
                    val fraction = ((offset.x - thumbRadiusPx) / usable).coerceIn(0f, 1f)
                    currentOnHueChanged(fraction * 360f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val thumbRadiusPx = 10.dp.toPx()
                    val usable = (size.width - thumbRadiusPx * 2).coerceAtLeast(1f)
                    val fraction = ((change.position.x - thumbRadiusPx) / usable).coerceIn(0f, 1f)
                    currentOnHueChanged(fraction * 360f)
                }
            }
    ) {
        val thumbRadius = 10.dp.toPx()
        val trackHeight = 14.dp.toPx()
        val trackTop = (size.height - trackHeight) / 2f
        val usableWidth = (size.width - thumbRadius * 2).coerceAtLeast(1f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = HueSpectrumColors,
                startX = thumbRadius,
                endX = size.width - thumbRadius
            ),
            topLeft = Offset(thumbRadius, trackTop),
            size = Size(usableWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        )
        val thumbX = thumbRadius + (hue / 360f).coerceIn(0f, 1f) * usableWidth
        val center = Offset(thumbX, size.height / 2f)
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = thumbRadius + 1.5.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = center
        )
        drawCircle(
            color = Color.hsv(hue, 1f, 1f),
            radius = thumbRadius - 3.dp.toPx(),
            center = center
        )
    }
}

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(color.toArgb(), hsv)
    return hsv
}
private fun colorToHex(color: Color): String {
    return String.format(Locale.US, "%06X", color.toArgb() and 0xFFFFFF)
}
private fun parseHexColor(hex6: String): Color? {
    val rgb = hex6.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or rgb)
}

@Preview(name = "Светлая тема", showBackground = true)
@Composable
private fun AppColorPickerDialogLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppColorPickerDialog(
            iconResId = R.drawable.ic_category_sport,
            initialBackgroundColor = Color(0xFFD3E7E0),
            initialIconColor = Color(0xFF0F5C4A),
            onDismiss = {},
            onApply = { _, _ -> }
        )
    }
}
@Preview(name = "Тёмная тема", showBackground = true)
@Composable
private fun AppColorPickerDialogDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AppColorPickerDialog(
            iconResId = R.drawable.ic_category_sport,
            initialBackgroundColor = Color(0xFF0F5C4A),
            initialIconColor = Color.White,
            initialTarget = ColorPickerTarget.ICON,
            onDismiss = {},
            onApply = { _, _ -> }
        )
    }
}