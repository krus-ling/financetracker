package com.example.financetracker.feature.home.presentation.sheets.transaction.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.MainThread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Действие интерфейса при завершении распознавания с ошибкой. */
internal enum class SpeechErrorAction {
    /** Закрыть оверлей без сообщения. */
    SILENT_DISMISS,

    /** Сообщить об отсутствии разрешения на запись звука. */
    PERMISSION_DENIED,

    /** Сообщить о недоступности распознавания. */
    UNAVAILABLE,
}

/** Состояние сессии, которое контроллер передаёт интерфейсу. */
internal sealed interface VoiceSpeechSessionState {
    /** Активной записи и сообщения об ошибке нет. */
    data object Idle : VoiceSpeechSessionState

    /**
     * Распознавание запущено и может продолжать обработку после остановки записи.
     *
     * @property partialText Последняя промежуточная расшифровка фразы.
     * @property rmsLevel Уровень звукового сигнала от 0 до 1.
     */
    data class Listening(
        val partialText: String = "",
        val rmsLevel: Float = 0f,
    ) : VoiceSpeechSessionState

    /** Запуск или продолжение распознавания требует разрешения на запись звука. */
    data object PermissionDenied : VoiceSpeechSessionState

    /** Распознавание недоступно или не запустилось. */
    data object Unavailable : VoiceSpeechSessionState
}

/**
 * Линейно переводит уровень сигнала из диапазона от −2 до 10 дБ в диапазон от 0 до 1.
 *
 * @param rmsdB Уровень сигнала из [RecognitionListener.onRmsChanged].
 * @return Нормализованное значение. Уровни за пределами исходного диапазона
 * прижимаются к ближайшей границе.
 */
internal fun normalizeSpeechRms(rmsdB: Float): Float = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)

/**
 * Выбирает реакцию интерфейса на ошибку распознавания.
 *
 * @param errorCode Код ошибки из [RecognitionListener.onError].
 * @return Действие для отображаемой ошибки или закрытие оверлея без сообщения.
 */
internal fun mapSpeechError(errorCode: Int): SpeechErrorAction = when (errorCode) {
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechErrorAction.PERMISSION_DENIED
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
    SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT -> SpeechErrorAction.UNAVAILABLE
    else -> SpeechErrorAction.SILENT_DISMISS
}

/** Склеивает завершённые сегменты фразы и текущий промежуточный текст через пробел. */
internal fun combineSpeechSegments(
    accumulated: List<String>,
    current: String,
): String = buildList {
    accumulated.forEach { segment ->
        val trimmed = segment.trim()
        if (trimmed.isNotEmpty()) add(trimmed)
    }
    val trimmedCurrent = current.trim()
    if (trimmedCurrent.isNotEmpty()) add(trimmedCurrent)
}.joinToString(" ")

/**
 * Управляет сессией голосового ввода через системный [SpeechRecognizer].
 *
 * Публикует промежуточную расшифровку и уровень громкости через [state].
 * Удерживает буфер паузы и склеивает последовательные сегменты речи, чтобы
 * пользователь мог продолжить фразу после короткой заминки.
 * При ручной остановке сохраняет последний распознанный текст,
 * если движок завершил распознавание с ошибкой.
 *
 * Все методы вызываются в главном потоке.
 * При уничтожении владельца необходимо вызвать [release].
 *
 * @param context Контекст для получения [Context.getApplicationContext].
 * @property onFinalResult Получает непустую итоговую фразу после перехода в [VoiceSpeechSessionState.Idle].
 */
internal class VoiceSpeechController(
    context: Context,
    private val onFinalResult: (String) -> Unit
) {
    /** Контекст приложения для создания распознавателя. */
    private val appContext = context.applicationContext ?: context

    /** Изменяемое состояние распознавания внутри контроллера. */
    private val _state = MutableStateFlow<VoiceSpeechSessionState>(VoiceSpeechSessionState.Idle)

    /** Текущее состояние и последующие обновления распознавания для интерфейса. */
    val state: StateFlow<VoiceSpeechSessionState> = _state.asStateFlow()

    /** Распознаватель, чьи события контроллер может принимать. */
    private var speechRecognizer: SpeechRecognizer? = null

    /** Блокирует события распознавателя при отмене или освобождении ресурсов. */
    private var isCancelled: Boolean = false

    /** Отмечает ручную остановку записи, пока контроллер ждёт результата. */
    private var isStoppingManually: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val accumulatedSegments = mutableListOf<String>()
    private var currentSegmentPartial: String = ""
    private var isRestartScheduled: Boolean = false
    private var pauseTimeoutRunnable: Runnable? = null
    private var restartRunnable: Runnable? = null

    /**
     * Запускает распознавание русской речи и запрашивает промежуточные результаты.
     * Повторный запуск во время активной сессии пропускается.
     */
    @MainThread
    fun startListening() {
        if (_state.value is VoiceSpeechSessionState.Listening) return

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = VoiceSpeechSessionState.Unavailable
            return
        }

        isCancelled = false
        isStoppingManually = false
        cancelPendingTimers()
        accumulatedSegments.clear()
        currentSegmentPartial = ""

        val intent = createRecognitionIntent()

        try {
            val recognizer = speechRecognizer
                ?: SpeechRecognizer.createSpeechRecognizer(appContext).also {
                    it.setRecognitionListener(SessionListener(it))
                    speechRecognizer = it
                }

            _state.value = VoiceSpeechSessionState.Listening()
            recognizer.startListening(intent)
        } catch (_: SecurityException) {
            _state.value = VoiceSpeechSessionState.PermissionDenied
        } catch (_: RuntimeException) {
            _state.value = VoiceSpeechSessionState.Unavailable
        }
    }

    private fun createRecognitionIntent(): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3_500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3_000L)
        }

    /**
     * Останавливает запись и ждёт итоговой расшифровки от распознавателя.
     * При ошибке передаёт последнюю непустую промежуточную фразу, если она есть.
     */
    @MainThread
    fun stopAndFinish() {
        if (_state.value !is VoiceSpeechSessionState.Listening) return
        if (isStoppingManually) return

        isStoppingManually = true
        val currentFullText = combineSpeechSegments(accumulatedSegments, currentSegmentPartial)
        if (isRestartScheduled && currentFullText.isNotBlank()) {
            finishSession(currentFullText)
            return
        }
        pauseTimeoutRunnable?.let(mainHandler::removeCallbacks)
        pauseTimeoutRunnable = null
        speechRecognizer?.stopListening()
    }

    /** Отменяет запись и освобождает распознаватель без передачи текста. */
    @MainThread
    fun cancel() {
        isCancelled = true
        try {
            speechRecognizer?.cancel()
        } finally {
            release()
        }
    }

    /** Публикует состояние отказа после запроса разрешения на запись звука. */
    fun showPermissionDenied() {
        _state.value = VoiceSpeechSessionState.PermissionDenied
    }

    /** Сбрасывает состояние после закрытия сообщения об ошибке. */
    fun dismiss() {
        _state.value = VoiceSpeechSessionState.Idle
    }

    /** Освобождает системный распознаватель и очищает состояние сессии. */
    @MainThread
    fun release() {
        cancelPendingTimers()
        accumulatedSegments.clear()
        currentSegmentPartial = ""
        isCancelled = true
        isStoppingManually = false
        speechRecognizer?.destroy()
        speechRecognizer = null
        _state.value = VoiceSpeechSessionState.Idle
    }

    private fun cancelPendingTimers() {
        pauseTimeoutRunnable?.let(mainHandler::removeCallbacks)
        pauseTimeoutRunnable = null
        restartRunnable?.let(mainHandler::removeCallbacks)
        restartRunnable = null
        isRestartScheduled = false
    }

    private fun finishSession(text: String) {
        cancelPendingTimers()
        isCancelled = true
        try {
            speechRecognizer?.cancel()
        } catch (_: RuntimeException) {
            // Игнорируем ошибку, если служба уже отвязалась
        }
        accumulatedSegments.clear()
        currentSegmentPartial = ""
        isStoppingManually = false
        _state.value = VoiceSpeechSessionState.Idle
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            onFinalResult(trimmed)
        }
    }

    private fun schedulePauseContinuation() {
        cancelPendingTimers()

        val timeout = Runnable {
            if (isCancelled || _state.value !is VoiceSpeechSessionState.Listening) return@Runnable
            val fullText = combineSpeechSegments(accumulatedSegments, currentSegmentPartial)
            finishSession(fullText)
        }
        pauseTimeoutRunnable = timeout
        mainHandler.postDelayed(timeout, PAUSE_FINISH_DELAY_MS)

        isRestartScheduled = true
        val restart = Runnable {
            isRestartScheduled = false
            if (isCancelled || _state.value !is VoiceSpeechSessionState.Listening) return@Runnable
            try {
                speechRecognizer?.startListening(createRecognitionIntent())
            } catch (_: RuntimeException) {
                val fullText = combineSpeechSegments(accumulatedSegments, currentSegmentPartial)
                finishSession(fullText)
            }
        }
        restartRunnable = restart
        mainHandler.postDelayed(restart, SEGMENT_RESTART_DELAY_MS)
    }

    /**
     * Обрабатывает события конкретного экземпляра распознавателя.
     *
     * @property owner Экземпляр, для которого зарегистрирован слушатель.
     */
    private inner class SessionListener(
        private val owner: SpeechRecognizer
    ) : RecognitionListener {

        /** Проверяет, что событие пришло от текущего распознавателя во время активной сессии. */
        private fun isActive(): Boolean = !isCancelled && speechRecognizer === owner &&
                _state.value is VoiceSpeechSessionState.Listening

        /** Отменяет таймер паузы при возобновлении речи. */
        override fun onBeginningOfSpeech() = Unit

        /** Аудиобуфер не нужен для предпросмотра, который использует текст и уровень сигнала. */
        override fun onBufferReceived(p0: ByteArray?) = Unit

        /** После окончания речи сохраняет состояние записи до результата или ошибки. */
        override fun onEndOfSpeech() = Unit

        /** Завершает сессию сохранённой фразой после ручной остановки/паузы или публикует состояние ошибки. */
        override fun onError(error: Int) {
            if (!isActive()) return

            val fullText = combineSpeechSegments(accumulatedSegments, currentSegmentPartial)
            val shouldFinishWithText = isStoppingManually ||
                error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY

            if (fullText.isNotBlank() && shouldFinishWithText) {
                finishSession(fullText)
                return
            }

            cancelPendingTimers()
            accumulatedSegments.clear()
            currentSegmentPartial = ""
            _state.value = when (mapSpeechError(error)) {
                SpeechErrorAction.PERMISSION_DENIED ->
                    VoiceSpeechSessionState.PermissionDenied

                SpeechErrorAction.UNAVAILABLE ->
                    VoiceSpeechSessionState.Unavailable

                SpeechErrorAction.SILENT_DISMISS ->
                    VoiceSpeechSessionState.Idle
            }
        }

        /** Дополнительные события службы не влияют на состояние сессии. */
        override fun onEvent(p0: Int, p1: Bundle?) = Unit

        /** Публикует и запоминает первую непустую промежуточную расшифровку. */
        override fun onPartialResults(partialResults: Bundle?) {
            if (!isActive()) return

            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull { it.isNotBlank() }
                ?.trim()
                ?: return

            pauseTimeoutRunnable?.let(mainHandler::removeCallbacks)
            pauseTimeoutRunnable = null
            currentSegmentPartial = text
            val fullText = combineSpeechSegments(accumulatedSegments, currentSegmentPartial)

            _state.update { current ->
                if (current is VoiceSpeechSessionState.Listening) {
                    current.copy(partialText = fullText)
                } else {
                    current
                }
            }
        }

        /** Сигнал готовности микрофона не меняет уже показанное состояние записи. */
        override fun onReadyForSpeech(p0: Bundle?) = Unit

        /** Накапливает сегмент фразы и запускает буфер паузы перед завершением. */
        override fun onResults(results: Bundle?) {
            if (!isActive()) return

            val segment = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull { it.isNotBlank() }
                ?.trim()
                ?: currentSegmentPartial

            if (segment.isNotBlank()) {
                accumulatedSegments += segment
            }
            currentSegmentPartial = ""
            val fullText = combineSpeechSegments(accumulatedSegments, "")

            if (isStoppingManually || fullText.isBlank()) {
                finishSession(fullText)
                return
            }

            _state.update { current ->
                if (current is VoiceSpeechSessionState.Listening) {
                    current.copy(partialText = fullText, rmsLevel = 0f)
                } else {
                    current
                }
            }
            schedulePauseContinuation()
        }

        /** Публикует нормализованный уровень сигнала для активной сессии. */
        override fun onRmsChanged(rmsdB: Float) {
            if (!isActive()) return

            _state.update { current ->
                if (current is VoiceSpeechSessionState.Listening) {
                    current.copy(rmsLevel = normalizeSpeechRms(rmsdB))
                } else {
                    current
                }
            }
        }

    }

    private companion object {
        const val PAUSE_FINISH_DELAY_MS = 3_000L
        const val SEGMENT_RESTART_DELAY_MS = 120L
    }
}