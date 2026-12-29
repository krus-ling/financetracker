package com.example.financetracker.core.uikit.components.voice

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.appColors
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Панель управления голосовым вводом. Кнопка отмены доступна во всех видимых
 * состояниях, а настройки открываются только при отказе в доступе к микрофону.
 *
 * @param state Состояние, которое панель показывает до конца анимации скрытия.
 * @param rmsProvider Возвращает сглаженную громкость для отрисовки волны и ореола.
 * @param onCancel Отменяет ввод без применения фразы.
 * @param onStop Завершает прослушивание с обработкой результата.
 * @param onOpenSettings Открывает настройки приложения.
 * @param modifier Модификатор панели.
 */
@Composable
internal fun VoiceControlPill(
    state: VoiceInputUiState,
    rmsProvider: () -> Float,
    onCancel: () -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = colors.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            1.dp,
            colors.outline.copy(alpha = 0.35f),
        ),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onCancel,
            ) {
                Icon(
                    painter = painterResource(AppIcons.Close),
                    contentDescription = stringResource(R.string.voice_input_cancel_cd),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(40.dp)
                        .background(colors.surfaceVariant, CircleShape)
                        .padding(10.dp),
                )
            }

            when (state) {
                is VoiceInputUiState.Listening -> {
                    VoiceWaveformCanvas(
                        rmsProvider = rmsProvider,
                        modifier = Modifier.weight(1f),
                    )

                    VoiceMicrophoneButton(
                        rmsProvider = rmsProvider,
                        onStop = onStop,
                    )
                }

                VoiceInputUiState.PermissionDenied -> {
                    VoiceErrorMessage(
                        title = stringResource(R.string.voice_input_permission_title),
                        subtitle = stringResource(R.string.voice_input_permission_subtitle),
                        modifier = Modifier.weight(1f),
                    )

                    VoiceSettingsButton(onClick = onOpenSettings)
                }

                VoiceInputUiState.Unavailable -> {
                    VoiceErrorMessage(
                        title = stringResource(R.string.voice_input_unavailable_title),
                        subtitle = stringResource(R.string.voice_input_unavailable_subtitle),
                        modifier = Modifier.weight(1f),
                    )
                }

                VoiceInputUiState.Hidden -> Unit
            }
        }
    }
}

/**
 * Рисует 11 полосок с плавным переходом от медленной волны к голосовой.
 * Фаза и [rmsProvider] читаются в Canvas, чтобы обновлять только отрисовку.
 */
@Composable
private fun VoiceWaveformCanvas(
    rmsProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.appColors.primaryAccent
    val brand = MaterialTheme.appColors.brand

    val transition = rememberInfiniteTransition(label = "voiceWave")

    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2620,
                easing = LinearEasing,
            ),
        ),
        label = "voiceWavePhase",
    )

    Spacer(
        modifier = modifier
            .height(34.dp)
            .drawWithCache {
                if (size.width <= 0f || size.height < 8.dp.toPx()) {
                    return@drawWithCache onDrawBehind {}
                }

                val barBrush = Brush.verticalGradient(
                    colors = listOf(accent, brand),
                    startY = 0f,
                    endY = size.height,
                )
                val barCount = 11
                val barWidth = minOf(3.5.dp.toPx(), size.width / (2 * barCount - 1))
                val gap = ((size.width - barCount * barWidth) / (barCount + 1))
                    .coerceIn(0f, 8.dp.toPx())
                val totalWidth = barCount * barWidth + (barCount - 1) * gap
                val startX = (size.width - totalWidth) / 2f
                val midY = size.height / 2f
                val halfIndex = (barCount - 1) / 2f
                val minBarHeight = 4.dp.toPx()
                val maxBarHeight = size.height - minBarHeight
                val maxAmplitudeHeight = size.height - 6.dp.toPx()
                val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

                onDrawBehind {
                    val rms = rmsProvider().coerceIn(0f, 1f)
                    val phase = phaseState.value
                    val speechWeight = ((rms - 0.1f) / 0.25f).coerceIn(0f, 1f)

                    for (i in 0 until barCount) {
                        val dist = abs(i - halfIndex) / halfIndex
                        val envelope = (1f - dist * 0.78f).pow(1.35f)

                        val idleWave = 0.5f + 0.5f * sin(phase - i * 0.6f)
                        val speechWave = 0.5f + 0.5f * sin(phase * 3f - i * 0.72f)

                        val idleAmplitude = 0.08f + 0.14f * idleWave
                        val speechAmplitude = (0.20f + 0.80f * speechWave) * rms

                        val amplitude = (idleAmplitude + (speechAmplitude - idleAmplitude) * speechWeight) * envelope

                        val barHeight = (minBarHeight + amplitude * maxAmplitudeHeight)
                            .coerceIn(minBarHeight, maxBarHeight)

                        val x = startX + i * (barWidth + gap)
                        val y = midY - barHeight / 2f

                        val idleAlpha = 0.38f + 0.25f * envelope
                        val speechAlpha = 0.55f + 0.45f * envelope

                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barHeight),
                            cornerRadius = cornerRadius,
                            alpha = idleAlpha * (1f - speechWeight) + speechAlpha * speechWeight,
                        )
                    }
                }
            },
    )
}

/**
 * Завершает прослушивание по нажатию. Два ореола реагируют на [rmsProvider]
 * при отрисовке и не меняют размер области нажатия.
 */
@Composable
private fun VoiceMicrophoneButton(
    rmsProvider: () -> Float,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = MaterialTheme.appColors
    val buttonBrush = remember(appColors.primaryAccent, appColors.brand) {
        Brush.linearGradient(listOf(appColors.primaryAccent, appColors.brand))
    }

    IconButton(
        onClick = onStop,
        modifier = modifier
            .size(48.dp)
            .drawBehind {
                val rms = rmsProvider().coerceIn(0f, 1f)
                val radius = 23.dp.toPx()
                val accent = appColors.primaryAccent

                // Внешний ореол
                drawCircle(
                    color = accent.copy(alpha = 0.04f + rms * 0.08f),
                    radius = radius * (1.11f + rms * 0.19f),
                )

                // Внутренний ореол
                drawCircle(
                    color = accent.copy(alpha = 0.10f + rms * 0.16f),
                    radius = radius * (1.04f + rms * 0.19f),
                )
            }
            .padding(1.dp)
            .background(
                brush = buttonBrush,
                shape = CircleShape,
            ),
    ) {
        Icon(
            painter = painterResource(AppIcons.Mic),
            contentDescription = stringResource(R.string.voice_input_stop_cd),
            tint = appColors.onBrand,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Отображает причину недоступности голосового ввода
 * и подсказку для пользователя.
 */
@Composable
private fun VoiceErrorMessage(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onErrorContainer,
        )

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Открывает настройки приложения для выдачи доступа к микрофону. */
@Composable
private fun VoiceSettingsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(AppIcons.Settings),
            contentDescription = stringResource(
                R.string.voice_input_settings_cd
            ),
            tint = colors.onSurface,
            modifier = Modifier
                .size(44.dp)
                .background(colors.surfaceVariant, CircleShape)
                .border(
                    width = 1.dp,
                    color = colors.outline.copy(alpha = 0.3f),
                    shape = CircleShape,
                )
                .padding(11.dp),
        )
    }
}
