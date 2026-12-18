package com.example.financetracker.core.uikit.components.input

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountExpressionEvaluator
import com.example.financetracker.core.uikit.util.CalculatorKey
import com.example.financetracker.core.uikit.util.CalculatorOperator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlin.time.Duration.Companion.milliseconds

/**
 * Встроенная клавиатура-калькулятор для ввода денежных сумм.
 *
 * Поддерживает арифметические операции, десятичный разделитель
 * и очистку выражения долгим нажатием на клавишу удаления.
 * Поглощает нажатия между клавишами для сохранения фокуса поля.
 *
 * @param hasOperator Определяет отображение клавиши вычисления
 *   или подтверждения ввода.
 * @param onKeyPress Обработчик нажатия клавиши [CalculatorKey].
 * @param onDone Обработчик подтверждения ввода.
 * @param modifier Модификатор контейнера клавиатуры.
 */
@Composable
fun AmountCalculatorKeyboard(
    hasOperator: Boolean,
    onKeyPress: (CalculatorKey) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val clearDescription = stringResource(R.string.calculator_clear_cd)
    val clearKeyColor = colors.errorContainer.compositeOver(appColors.keyboardBackground)
    val operatorKeyColor = appColors.primaryTint.compositeOver(appColors.keyboardBackground)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(appColors.keyboardBackground)
            .pointerInput(Unit) {
                detectTapGestures(onTap = {})
            },
    ) {
        HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val keyModifier = Modifier.weight(1f).height(48.dp)

                // 1 строка:
                // Кнопка очистить
                CalculatorKeyButton(
                    modifier = keyModifier.semantics { contentDescription = clearDescription },
                    containerColor = clearKeyColor,
                    onClick = { onKeyPress(CalculatorKey.Clear) },
                    borderColor = null
                ) {
                    Text(
                        text = "C",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onErrorContainer,
                    )
                }

                // Умножение и деление
                for (operator in listOf(CalculatorOperator.DIVIDE, CalculatorOperator.MULTIPLY)) {
                    CalculatorKeyButton(
                        modifier = keyModifier,
                        containerColor = operatorKeyColor,
                        onClick = { onKeyPress(CalculatorKey.Operator(operator)) },
                        borderColor = null,
                    ) {
                        Text(
                            text = operator.symbol.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Medium,
                            color = appColors.primaryAccent,
                        )
                    }
                }

                // Бекспейс
                CalculatorKeyButton(
                    modifier = keyModifier,
                    containerColor = appColors.keyboardKey,
                    onClick = { onKeyPress(CalculatorKey.Backspace) },
                    onLongClick = { onKeyPress(CalculatorKey.Clear) }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = stringResource(R.string.calculator_backspace_cd),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }

            // 2 и 3 строка (4 5 6 + и 7 8 9 -)
            val digitRows = listOf(
                (7..9) to CalculatorOperator.SUBTRACT,
                (4..6) to CalculatorOperator.ADD
            )

            for ((digits, operator) in digitRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val keyModifier = Modifier.weight(1f).height(48.dp)

                    for (digit in digits) {
                        CalculatorKeyButton(
                            modifier = keyModifier,
                            containerColor = appColors.keyboardKey,
                            onClick = { onKeyPress(CalculatorKey.Digit(digit)) }
                        ) {
                            Text(
                                text = digit.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                            )
                        }
                    }

                    CalculatorKeyButton(
                        modifier = keyModifier,
                        containerColor = operatorKeyColor,
                        onClick = { onKeyPress(CalculatorKey.Operator(operator)) },
                        borderColor = null
                    ) {
                        Text(
                            text = operator.symbol.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Medium,
                            color = appColors.primaryAccent,
                        )
                    }
                }
            }

            // 4 строка:
            val bottomColumns = listOf(
                listOf("1" to CalculatorKey.Digit(1), "00" to CalculatorKey.DoubleZero),
                listOf("2" to CalculatorKey.Digit(2), "0" to CalculatorKey.Digit(0)),
                listOf("3" to CalculatorKey.Digit(3), "," to CalculatorKey.Decimal),
            )

            val actionDescription = stringResource(
                if (hasOperator) R.string.calculator_equals_cd else R.string.calculator_done_cd
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {

                // 1 2 3
                for (keys in bottomColumns) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for ((label, key) in keys) {
                            CalculatorKeyButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                containerColor = appColors.keyboardKey,
                                onClick = { onKeyPress(key) },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                            }
                        }
                    }
                }

                // = и ✔️
                CalculatorKeyButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .semantics { contentDescription = actionDescription },
                    containerColor = appColors.brand,
                    onClick = { if (hasOperator) onKeyPress(CalculatorKey.Equals) else onDone() },
                    shadowElevation = 6.dp,
                    shadowColor = appColors.brand,
                    borderColor = null
                ) {
                    if (hasOperator) {
                        Text(
                            text = "=",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = appColors.onBrand,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = appColors.onBrand,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Показывает и скрывает [AmountCalculatorKeyboard] с анимацией от нижнего края.
 *
 * Нажатия обрабатывает [AmountExpressionEvaluator]. Вызывающий компонент хранит
 * выражение и управляет видимостью клавиатуры.
 *
 * @param visible Показывать ли клавиатуру.
 * @param expression Текущее выражение без визуального форматирования.
 * @param onExpressionChange Получает выражение после обработки нажатой клавиши.
 * @param onDone Вызывается при нажатии галочки, когда в выражении нет операторов.
 * @param modifier Модификатор анимированного контейнера.
 */
@Composable
fun AnimatedAmountCalculatorKeyboard(
    visible: Boolean,
    expression: String,
    onExpressionChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
    ) {
        AmountCalculatorKeyboard(
            hasOperator = AmountExpressionEvaluator.hasOperator(expression),
            onKeyPress = { key ->
                onExpressionChange(AmountExpressionEvaluator.applyKey(expression, key))
            },
            onDone = onDone,
        )
    }
}

/**
 * Отображает клавишу с тенью, анимацией и тактильным откликом.
 * После отпускания кратко сохраняет сжатие, чтобы эффект был заметен при быстром тапе.
 */
@Composable
private fun CalculatorKeyButton(
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shadowElevation: Dp = 2.dp,
    shadowColor: Color = MaterialTheme.colorScheme.scrim,
    borderColor: Color? = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.medium

    LaunchedEffect(interactionSource) {
        interactionSource.interactions
            .filterIsInstance<PressInteraction>()
            .collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> isPressed = true
                    is PressInteraction.Release -> {
                        delay(80L.milliseconds)
                        isPressed = false
                    }
                    is PressInteraction.Cancel -> isPressed = false
                }
            }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "calcKeyScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (isPressed) 0.dp else shadowElevation,
        animationSpec = tween(durationMillis = 80),
        label = "calcKeyElevation"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.shadowElevation = elevation.toPx()
                this.shape = shape
                clip = true
                ambientShadowColor = shadowColor
                spotShadowColor = shadowColor
            }
            .background(containerColor)
            .then(
                if (borderColor != null) {
                    Modifier.border(width = 0.5.dp, color = borderColor, shape = shape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                hapticFeedbackEnabled = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = onLongClick?.let { action ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Клавиатура со знаком «=» для введённого выражения в светлой теме. */
@Preview(name = "Light · Equals", uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AmountCalculatorKeyboardLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AnimatedAmountCalculatorKeyboard(
            visible = true,
            expression = "350+180×2",
            onExpressionChange = {},
            onDone = {},
        )
    }
}

/** Клавиатура с галочкой завершения ввода в тёмной теме. */
@Preview(name = "Dark · Done", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AmountCalculatorKeyboardDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AnimatedAmountCalculatorKeyboard(
            visible = true,
            expression = "710",
            onExpressionChange = {},
            onDone = {},
        )
    }
}