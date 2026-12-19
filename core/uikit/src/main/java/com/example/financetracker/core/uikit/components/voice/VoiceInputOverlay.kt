package com.example.financetracker.core.uikit.components.voice

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Показывает промежуточную расшифровку и панель управления голосовым вводом.
 * Для анимации исчезновения передайте [VoiceInputUiState.Hidden] и оставьте
 * компонент в композиции до завершения анимации.
 *
 * @param state Текст, чипы, громкость или причина недоступности голосового ввода.
 * @param onCancel Отменяет ввод или закрывает сообщение об ошибке.
 * @param onStop Завершает прослушивание и запрашивает итоговую фразу.
 * @param onOpenSettings Открывает настройки приложения для выдачи разрешения.
 * @param modifier Задаёт положение оверлея в родительском контейнере.
 */
@Composable
fun VoiceInputOverlay(
    state: VoiceInputUiState,
    onCancel: () -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVisible = state != VoiceInputUiState.Hidden
    val colors = MaterialTheme.colorScheme
    val currentOnCancel by rememberUpdatedState(onCancel)
    val blockDragState = rememberDraggableState {}

    Box(modifier = modifier.fillMaxSize()) {

        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.scrim.copy(alpha = 0.32f),
                                colors.scrim.copy(alpha = 0.54f),
                            )
                        )
                    )
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = blockDragState,
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { currentOnCancel() })
                    }
            )
        }

        AnimatedVisibility(
            visible = isVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
        ) {
            val visibleState = rememberUntilExit(state.takeUnless { it == VoiceInputUiState.Hidden })
                ?: return@AnimatedVisibility
            val listeningState = visibleState as? VoiceInputUiState.Listening

            val smoothedRms = animateFloatAsState(
                targetValue = listeningState?.rmsLevel ?: 0f,
                animationSpec = tween(durationMillis = 90),
                label = "voiceRms",
            )

            val appColors = MaterialTheme.appColors
            val isError = visibleState == VoiceInputUiState.PermissionDenied ||
                    visibleState == VoiceInputUiState.Unavailable

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val glowColor = if (isError) {
                            colors.error.copy(alpha = 0.26f)
                        } else {
                            appColors.primaryAccent.copy(
                                alpha = 0.14f + smoothedRms.value * 0.16f
                            )
                        }

                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = Offset(size.width / 2f, size.height),
                                radius = size.width * 0.55f,
                            )
                        )
                    }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = blockDragState,
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {})
                    }
                    .navigationBarsPadding()
                    .padding(horizontal = 13.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Сначала измеряется панель управления, остаток высоты доступен расшифровке.
                val transcript = listeningState?.takeIf { it.partialText.isNotBlank() }
                AnimatedVisibility(
                    visible = transcript != null,
                    modifier = Modifier.weight(1f, fill = false),
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut() + slideOutVertically { it / 3 },
                ) {
                    rememberUntilExit(transcript)?.let { shown ->
                        VoiceTranscriptBubble(text = shown.partialText, chips = shown.parsedChips)
                    }
                }

                VoiceControlPill(
                    state = visibleState,
                    rmsProvider = { smoothedRms.value },
                    onCancel = onCancel,
                    onStop = onStop,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

/** Хранит последнее содержимое только до удаления соответствующего AnimatedVisibility. */
@Composable
private fun <T : Any> rememberUntilExit(current: T?): T? {
    var last by remember { mutableStateOf(current) }
    SideEffect {
        if (current != null) last = current
    }
    return current ?: last
}

@Preview(name = "Тёмная · Речь с чипами", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceListeningPreview() {
    VoiceOverlayPreview(
        VoiceInputUiState.Listening(
            partialText = "Такси 450 рублей со Сбера сегодня домой",
            rmsLevel = 0.8f,
            parsedChips = listOf(
                VoiceParsedChip(VoiceChipKind.AMOUNT, "450 ₽"),
                VoiceParsedChip(
                    kind = VoiceChipKind.CATEGORY,
                    label = "Транспорт",
                    icon = VoiceChipIcon.Category("ic_category_transport"),
                ),
                VoiceParsedChip(
                    kind = VoiceChipKind.ACCOUNT,
                    label = "Сбер",
                    icon = VoiceChipIcon.Account("ic_bank_sber", AccountType.CARD),
                ),
                VoiceParsedChip(VoiceChipKind.DATE, "Сегодня"),
                VoiceParsedChip(VoiceChipKind.NOTE, "Домой"),
            ),
        )
    )
}

@Preview(name = "Светлая · Тишина", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun VoiceSilencePreview() {
    VoiceOverlayPreview(VoiceInputUiState.Listening())
}

@Preview(name = "Тёмная · Нет доступа", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoicePermissionPreview() {
    VoiceOverlayPreview(VoiceInputUiState.PermissionDenied)
}

@Preview(name = "Светлая · Сервис недоступен", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun VoiceUnavailablePreview() {
    VoiceOverlayPreview(VoiceInputUiState.Unavailable)
}

@Preview(name = "Длинная фраза · Мало места", widthDp = 320, heightDp = 180, fontScale = 1.3f)
@Composable
private fun VoiceLongTranscriptPreview() {
    VoiceOverlayPreview(
        state = VoiceInputUiState.Listening(
            partialText = "Сегодня после работы потратил на такси от офиса до дома " +
                "четыреста пятьдесят рублей со счёта Сбер",
            rmsLevel = 0.6f,
            parsedChips = listOf(
                VoiceParsedChip(VoiceChipKind.AMOUNT, "450 ₽"),
                VoiceParsedChip(
                    kind = VoiceChipKind.CATEGORY,
                    label = "Транспорт",
                    icon = VoiceChipIcon.Category("ic_category_transport"),
                ),
            ),
        ),
        height = 180.dp,
    )
}

/** Показывает панель на фоне формы в теме выбранного превью. */
@Composable
private fun VoiceOverlayPreview(
    state: VoiceInputUiState,
    height: Dp = 260.dp,
) {
    FinancetrackerTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(top = 12.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            VoiceInputOverlay(state = state, onCancel = {}, onStop = {}, onOpenSettings = {})
        }
    }
}
