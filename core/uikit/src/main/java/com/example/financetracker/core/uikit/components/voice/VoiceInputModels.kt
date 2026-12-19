package com.example.financetracker.core.uikit.components.voice

import androidx.compose.runtime.Immutable
import com.example.financetracker.core.model.AccountType

/** Определяет, какое поле операции отображает чип в оверлее голосового ввода. */
enum class VoiceChipKind {
    /** Тип операции. */
    TYPE,

    /** Отформатированная сумма с обозначением валюты. */
    AMOUNT,

    /** Название категории операции. */
    CATEGORY,

    /** Название счёта или направление перевода между счетами. */
    ACCOUNT,

    /** Дата операции в кратком формате или относительно текущего дня. */
    DATE,

    /** Распознанный текст заметки. */
    NOTE,
}

/** Источник иконки для чипа предпросмотра голосового ввода. */
@Immutable
sealed interface VoiceChipIcon {
    /** Системная иконка по умолчанию для [VoiceChipKind]. */
    data object Default : VoiceChipIcon

    /** Круглая иконка категории по сохранённому ключу [iconRes]. */
    data class Category(val iconRes: String?) : VoiceChipIcon

    /** Круглая иконка счёта или логотип банка по [iconRes] и [accountType]. */
    data class Account(
        val iconRes: String?,
        val accountType: AccountType = AccountType.CARD,
    ) : VoiceChipIcon
}

/**
 * Чип предпросмотра поля, извлечённого из голосовой фразы.
 *
 * @property kind Поле операции, по которому выбирается оформление чипа.
 * @property label Текст, готовый к отображению.
 * @property icon Иконка перед текстом чипа.
 * @property trailingIcon Необязательная иконка после текста чипа (например, счёт зачисления при переводе).
 */
@Immutable
data class VoiceParsedChip(
    val kind: VoiceChipKind,
    val label: String,
    val icon: VoiceChipIcon = VoiceChipIcon.Default,
    val trailingIcon: VoiceChipIcon? = null,
)

/** Состояние оверлея голосового ввода. */
@Immutable
sealed interface VoiceInputUiState {
    /** Оверлей скрыт. */
    data object Hidden : VoiceInputUiState

    /**
     * Оверлей показывает текущую расшифровку и уровень сигнала.
     *
     * @property partialText Последний промежуточный текст. До первого результата пуст.
     * @property rmsLevel Уровень сигнала от 0 до 1 для анимации.
     * @property parsedChips Чипы полей, извлечённых из голосовой фразы.
     */
    data class Listening(
        val partialText: String = "",
        val rmsLevel: Float = 0f,
        val parsedChips: List<VoiceParsedChip> = emptyList(),
    ) : VoiceInputUiState

    /** Оверлей сообщает об отсутствии разрешения на запись звука. */
    data object PermissionDenied : VoiceInputUiState

    /** Оверлей сообщает, что распознавание сейчас недоступно. */
    data object Unavailable : VoiceInputUiState
}