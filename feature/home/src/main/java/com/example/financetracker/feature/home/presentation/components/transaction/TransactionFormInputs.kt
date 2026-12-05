package com.example.financetracker.feature.home.presentation.components.transaction

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppMiniActionButton
import com.example.financetracker.core.uikit.components.input.AmountInputField
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.components.input.DateTimePickerRow
import java.util.Calendar
import java.util.TimeZone

internal const val TransactionMaxNoteLength = 100

/**
 * Диалог выбора календарной даты операции с корректным преобразованием UTC <-> локальной даты
 * и сохранением текущего времени.
 *
 * @param currentDateTime Текущая выбранная дата и время операции (мс).
 * @param onDateSelected Возвращает обновлённый timestamp с новой датой.
 * @param onDismiss Закрытие диалога без сохранения.
 */
@Composable
internal fun TransactionDatePickerDialog(
    currentDateTime: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val initialUtcDateMillis = remember(currentDateTime) {
        val localCal = Calendar.getInstance().apply { timeInMillis = currentDateTime }
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcDateMillis
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { utcPickerMillis ->
                        val utcPicked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = utcPickerMillis
                        }
                        val currentCalendar = Calendar.getInstance().apply {
                            timeInMillis = currentDateTime
                        }
                        currentCalendar.set(
                            utcPicked.get(Calendar.YEAR),
                            utcPicked.get(Calendar.MONTH),
                            utcPicked.get(Calendar.DAY_OF_MONTH)
                        )
                        onDateSelected(currentCalendar.timeInMillis)
                    }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

/**
 * Строка выбора даты и ввода заметки. При фокусе на заметку кнопка даты плавно скрывается,
 * освобождая всё доступное пространство под текст.
 *
 * @param selectedDateTime Текущая дата и время операции (мс).
 * @param note Текущий текст заметки.
 * @param dateWidth Ширина блока выбора даты в свёрнутом состоянии заметки.
 * @param onDateClick Открытие диалога выбора даты.
 * @param onNoteChange Изменение текста заметки.
 * @param onDone Действие по кнопке «Готово» на клавиатуре.
 * @param modifier Модификатор контейнера строки.
 */
@Composable
internal fun TransactionDateAndNoteRow(
    selectedDateTime: Long,
    note: String,
    dateWidth: Dp,
    onDateClick: () -> Unit,
    onNoteChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isNoteFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (!isNoteFocused) TransactionAccountCardSpacing else 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = !isNoteFocused,
            enter = expandHorizontally(animationSpec = tween(200)) +
                    fadeIn(animationSpec = tween(200)),
            exit = shrinkHorizontally(animationSpec = tween(200)) +
                    fadeOut(animationSpec = tween(50))
        ) {
            DateTimePickerRow(
                dateTime = selectedDateTime,
                onClick = onDateClick,
                modifier = Modifier
                    .width(dateWidth)
                    .padding(top = 8.dp)
            )
        }

        AppTextField(
            value = note,
            onValueChange = onNoteChange,
            label = "Заметка",
            placeholder = "Необязательно",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isNoteFocused = it.isFocused }
        )
    }
}

/**
 * Поле ввода суммы операции с анимированной кнопкой быстрого сохранения справа.
 * Вынесено отдельно, чтобы ввод каждой цифры не рекомпозировал всю шторку целиком.
 *
 * @param amountText Текущая строка суммы.
 * @param isAmountError Флаг отображения ошибки валидации.
 * @param isAmountValid Валидна ли сумма для быстрого сохранения.
 * @param focusRequester Контроллер фокуса для автофокуса при открытии шторки.
 * @param onAmountChange Вызывается при изменении текста суммы.
 * @param onDone Действие по кнопке «Готово» на клавиатуре.
 * @param onQuickSubmit Мгновенное сохранение и закрытие шторки по мини-кнопке.
 * @param modifier Модификатор контейнера поля.
 */
@Composable
internal fun TransactionAmountField(
    amountText: String,
    isAmountError: Boolean,
    isAmountValid: Boolean,
    focusRequester: FocusRequester,
    onAmountChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickSubmit: (() -> Unit)? = null,
) {
    AmountInputField(
        value = amountText,
        onValueChange = onAmountChange,
        isError = isAmountError,
        errorMessage = "Введите сумму больше нуля",
        focusRequester = focusRequester,
        onDone = onDone,
        modifier = modifier,
        trailingIcon = onQuickSubmit?.let { submit ->
            {
                AnimatedVisibility(
                    visible = isAmountValid,
                    enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                    exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End)
                ) {
                    AppMiniActionButton(
                        onClick = submit,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    )
}