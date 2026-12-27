package com.example.financetracker.core.uikit.components.input

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountExpressionEvaluator
import com.example.financetracker.core.uikit.util.AmountExpressionResult
import com.example.financetracker.core.uikit.util.ExpressionError
import kotlinx.coroutines.awaitCancellation

/** Подпись и тип чипа результата или ошибки в поле суммы. */
private data class CalculatorInlineBadge(
    val text: String,
    val isError: Boolean
)

/**
 * Однострочное поле ввода денежной суммы с группировкой тысяч
 * и поддержкой встроенной клавиатуры-калькулятора.
 *
 * В обычном режиме нормализует ввод и ограничивает дробную часть
 * двумя знаками.
 *
 * В режиме калькулятора форматирует выражение и показывает справа чип
 * с результатом вычисления или ошибкой. У одиночной суммы знак валюты
 * отображается сразу после числа.
 * Системная клавиатура подавляется с сохранением фокуса и курсора.
 * Изменением выражения управляет вызывающий компонент.
 *
 * @param value Исходная строка суммы или арифметического выражения.
 * @param onValueChange Вызывается при изменении суммы пользователем.
 * @param modifier Модификатор контейнера поля.
 * @param label Текст надпись над полем ввода.
 * @param placeholder Текст заполнителя (по умолчанию "0").
 * @param isError Флаг визуального состояния ошибки.
 * @param errorMessage Текст ошибки под полем в обычном режиме ввода.
 * @param focusRequester Запрос фокусировки для поля.
 * @param onDone Колбэк нажатия кнопки Готово на виртуальной клавиатуре.
 * @param readOnly Флаг только для чтения.
 * @param enabled Флаг активности взаимодействия с полем.
 * @param trailingIcon Содержимое справа от суммы в обычном режиме ввода.
 * @param enableCalculator Включает режим встроенного калькулятора.
 * @param allowNegative Разрешает ведущий минус и отрицательные суммы в режиме калькулятора.
 * @param onCalculatorFocusChanged Уведомляет об изменении фокуса
 *   для управления видимостью [AmountCalculatorKeyboard].
 */
@Composable
fun AmountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Сумма",
    placeholder: String = "0",
    isError: Boolean = false,
    errorMessage: String? = null,
    focusRequester: FocusRequester? = null,
    onDone: (() -> Unit)? = null,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null,
    enableCalculator: Boolean = false,
    allowNegative: Boolean = false,
    onCalculatorFocusChanged: ((Boolean) -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var fieldValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // Если value изменили снаружи (парсер быстрого ввода, сброс формы) — берём его, курсор в конец.
    // Вычисляем без записи в state во время композиции.
    val currentValue = if (fieldValue.text == value) {
        fieldValue
    } else {
        TextFieldValue(value, TextRange(value.length))
    }

    // Когда enableCalculator == true, вычисли результат выражения
    val expressionResult = remember(value, enableCalculator, allowNegative) {
        if (enableCalculator) {
            AmountExpressionEvaluator.evaluate(value, allowNegative = allowNegative)
        } else {
            null
        }
    }
    val displayValue = remember(value, enableCalculator, allowNegative) {
        if (enableCalculator) {
            val formatted = AmountExpressionEvaluator.formatForDisplay(value, allowNegative = allowNegative)
            TextFieldValue(text = formatted, selection = TextRange(formatted.length))
        } else {
            null
        }
    }

    val resolvedIsError = isError || expressionResult is AmountExpressionResult.Error

    val resolvedErrorMessage = when (expressionResult) {
        is AmountExpressionResult.Error -> stringResource(
            when (expressionResult.reason) {
                ExpressionError.DIVISION_BY_ZERO -> R.string.calculator_error_div_zero
                ExpressionError.NEGATIVE_RESULT -> R.string.calculator_error_negative
                ExpressionError.OVERFLOW -> R.string.calculator_error_overflow
                ExpressionError.INVALID -> R.string.calculator_error_invalid
            }
        )
        else -> errorMessage
    }

    val badge = when {
        !enableCalculator -> null
        expressionResult is AmountExpressionResult.Error && resolvedErrorMessage != null ->
            CalculatorInlineBadge(
                text = resolvedErrorMessage,
                isError = true
            )
        isError -> CalculatorInlineBadge(
            text = stringResource(
                when {
                    value.isBlank() -> R.string.calculator_error_empty
                    allowNegative -> R.string.calculator_error_invalid
                    else -> R.string.calculator_error_must_be_positive
                }
            ),
            isError = true,
        )
        expressionResult is AmountExpressionResult.Success && expressionResult.hasOperator ->
            CalculatorInlineBadge(
                text = stringResource(R.string.calculator_preview_result, expressionResult.formatted),
                isError = false,
            )
        else -> null
    }

    val hasOperator = remember(value, enableCalculator, allowNegative) {
        enableCalculator && AmountExpressionEvaluator.hasOperator(value, allowNegative = allowNegative)
    }
    val suffixColor = MaterialTheme.colorScheme.onSurfaceVariant
    val currencyTransformation = remember(suffixColor) {
        CurrencySuffixVisualTransformation(suffixColor)
    }


    CalculatorInputInterceptor(enabled = enableCalculator) {
        OutlinedTextField(
            value = displayValue ?: currentValue,
            onValueChange = { input ->
                if (enableCalculator) return@OutlinedTextField
                val normalized = normalizeAmountInput(input.text, previous = value) ?: return@OutlinedTextField
                fieldValue = if (normalized == input.text) {
                    input
                } else {
                    TextFieldValue(text = normalized, selection = TextRange(normalized.length))
                }
                onValueChange(normalized)
            },
            readOnly = readOnly,
            enabled = enabled,
            trailingIcon = if (enableCalculator) {
                { CalculatorInlineBadgeSlot(badge) }
            } else {
                trailingIcon
            },
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            placeholder = {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                )
            },
            suffix = if (enableCalculator) {
                null
            } else {
                {
                    Text(
                        text = "₽",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            textStyle = TextStyle(
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            visualTransformation = when {
                !enableCalculator -> ThousandsSeparatorVisualTransformation()
                !hasOperator -> currencyTransformation
                else -> VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onDone?.invoke()
                }
            ),
            isError = resolvedIsError,
            supportingText = if (!enableCalculator && isError && !errorMessage.isNullOrBlank()) {
                { Text(errorMessage) }
            } else {
                null
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (focusRequester != null) {
                        Modifier.focusRequester(focusRequester)
                    } else {
                        Modifier
                    }
                )
                .onFocusChanged { focusState ->
                    if (enableCalculator) {
                        if (focusState.isFocused) {
                            keyboardController?.hide()
                        }
                        onCalculatorFocusChanged?.invoke(focusState.isFocused)
                    }
                }
        )
    }
}

/**
 * Подавляет системную клавиатуру при использовании встроенного
 * калькулятора, сохраняя фокус и курсор текстового поля.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CalculatorInputInterceptor(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    if (enabled) {
        InterceptPlatformTextInput(
            interceptor = { _, _ -> awaitCancellation() },
            content = content
        )
    } else {
        content()
    }
}

/** Показывает результат или ошибку справа от суммы. */
@Composable
private fun CalculatorInlineBadgeSlot(badge: CalculatorInlineBadge?) {
    var lastBadge by remember { mutableStateOf<CalculatorInlineBadge?>(null) }
    SideEffect { if (badge != null) lastBadge = badge }

    AnimatedVisibility(
        visible = badge != null,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
    ) {
        val shownBadge = badge ?: lastBadge ?: return@AnimatedVisibility
        val colors = MaterialTheme.colorScheme
        val appColors = MaterialTheme.appColors
        Surface(
            modifier = Modifier.padding(end = 10.dp),
            shape = RoundedCornerShape(10.dp),
            color = if (shownBadge.isError) colors.errorContainer else appColors.primaryTint,
            contentColor = if (shownBadge.isError) colors.onErrorContainer else appColors.primaryAccent,
        ) {
            Text(
                text = shownBadge.text,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Добавляет знак валюты к отображаемой сумме. Смещения внутри суффикса
 * соответствуют концу исходного текста, поэтому курсор остаётся в пределах числа.
 */
private class CurrencySuffixVisualTransformation(
    private val suffixColor: Color,
    private val suffix: String = " ₽",
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val out = buildAnnotatedString {
            append(text)
            withStyle(SpanStyle(color = suffixColor)) { append(suffix) }
        }
        val length = text.length
        return TransformedText(
            text = out,
            offsetMapping = object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = offset.coerceIn(0, length)
                override fun transformedToOriginal(offset: Int): Int = offset.coerceIn(0, length)
            }
        )
    }
}

/**
 * Нормализует ввод суммы: фильтрует нецифровые символы, ограничивает число разделителей (<=1)
 * и дробную часть (<=2 знаков), обрезает переполнение при вставке и убирает ведущие нули.
 *
 * @param input Введённая пользователем строка.
 * @param previous Предыдущее значение строки для отслеживания вставок (paste).
 * @return Нормализованная строка или `null`, если ввод отклоняется.
 */
private fun normalizeAmountInput(input: String, previous: String): String? {
    val filtered = input.filter { it.isDigit() || it == '.' || it == ',' }
    val separatorCount = filtered.count { it == '.' || it == ',' }
    if (separatorCount > 1) return null

    val separatorIndex = filtered.indexOfFirst { it == '.' || it == ',' }
    val decimalLength = if (separatorIndex != -1) filtered.length - separatorIndex - 1 else 0

    val rawResult = when {
        decimalLength <= 2 -> filtered
        input.length - previous.length > 1 -> filtered.substring(0, separatorIndex + 3)
        else -> return null
    }

    return normalizeLeadingZeros(rawResult)
}

/**
 * Нормализует ведущие нули:
 * - `"05"` -> `"5"`, `"0500"` -> `"500"`
 * - `"0"`, `"0,5"`, `"0."` -> оставляются без изменений.
 */
private fun normalizeLeadingZeros(str: String): String {
    if (str.isEmpty()) return str
    val trimmed = str.trimStart('0')
    return when {
        trimmed.isEmpty() -> "0"
        trimmed.startsWith('.') || trimmed.startsWith(',') -> "0$trimmed"
        else -> trimmed
    }
}

/** Обычное поле суммы и ошибка под ним в светлой теме. */
@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun AmountInputFieldLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AmountInputField(
                    value = "1500",
                    onValueChange = {}
                )
                AmountInputField(
                    value = "",
                    onValueChange = {},
                    isError = true,
                    errorMessage = "Укажите сумму"
                )
            }
        }
    }
}
/** Обычное поле суммы и ошибка под ним в тёмной теме. */
@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun AmountInputFieldDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AmountInputField(
                    value = "1500",
                    onValueChange = {}
                )
                AmountInputField(
                    value = "",
                    onValueChange = {},
                    isError = true,
                    errorMessage = "Укажите сумму"
                )
            }
        }
    }
}
/** Результат выражения и ошибка деления на ноль в обеих темах. */
@Preview(name = "Calculator · Light", uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Calculator · Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AmountInputFieldCalculatorPreview() {
    FinancetrackerTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                for (expression in listOf("350+180×2", "1500÷0")) {
                    AmountInputField(
                        value = expression,
                        onValueChange = {},
                        enableCalculator = true,
                    )
                }
            }
        }
    }
}