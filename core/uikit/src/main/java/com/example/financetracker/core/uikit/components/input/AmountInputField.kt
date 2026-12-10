package com.example.financetracker.core.uikit.components.input

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Однострочное поле ввода денежных сумм с форматированием разделения тысяч
 * и нормализацией ведущих нулей/десятичных знаков.
 *
 * @param value Текущее отформатированное строковое значение суммы.
 * @param onValueChange Вызывается при изменении суммы пользователем.
 * @param modifier Модификатор контейнера поля.
 * @param label Текст надпись над полем ввода.
 * @param placeholder Текст заполнителя (по умолчанию "0").
 * @param isError Флаг визуального состояния ошибки.
 * @param errorMessage Текст сообщения об ошибке под полем.
 * @param focusRequester Запрос фокусировки для поля.
 * @param onDone Колбэк нажатия кнопки Готово на виртуальной клавиатуре.
 * @param readOnly Флаг только для чтения.
 * @param enabled Флаг активности взаимодействия с полем.
 * @param trailingIcon Опциональная иконка в правом конце поля.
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
    trailingIcon: (@Composable () -> Unit)? = null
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

    OutlinedTextField(
        value = currentValue,
        onValueChange = { input ->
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
        trailingIcon = trailingIcon,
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
        suffix = {
            Text(
                text = "₽",
                style = TextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        },
        textStyle = TextStyle(
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        ),
        visualTransformation = ThousandsSeparatorVisualTransformation(),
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
        isError = isError,
        supportingText = if (isError && !errorMessage.isNullOrBlank()) {
            { Text(errorMessage) }
        } else null,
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
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
    )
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