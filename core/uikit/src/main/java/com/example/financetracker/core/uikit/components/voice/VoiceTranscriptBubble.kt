package com.example.financetracker.core.uikit.components.voice

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.account.AccountIcon
import com.example.financetracker.core.uikit.components.category.CategoryIcon
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Облачко с промежуточной расшифровкой речи
 * и распознанными полями операции. Длинная фраза прокручивается от конца,
 * чтобы новые слова оставались видны, пока пользователь не прокрутил текст вверх.
 *
 * @param text Промежуточная расшифровка речи. Последнее слово выделяется цветом.
 * @param chips Распознанные поля операции в порядке отображения. Пустой список скрывает чипы.
 * @param modifier Модификатор внешнего контейнера облачка.
 */
@Composable
internal fun VoiceTranscriptBubble(
    text: String,
    chips: List<VoiceParsedChip>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val accent = MaterialTheme.appColors.primaryAccent

    Surface(
        modifier = modifier.fillMaxWidth().heightIn(max = 150.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            1.dp,
            accent.copy(alpha = 0.28f),
        ),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val edgeHeight = 1.5.dp.toPx()

                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                accent.copy(alpha = 0.65f),
                                Color.Transparent,
                            )
                        ),
                        topLeft = Offset(0f, size.height - edgeHeight),
                        size = Size(size.width, edgeHeight),
                    )
                }
                .verticalScroll(rememberScrollState(), reverseScrolling = true)
                .padding(horizontal = 15.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VoiceTranscriptText(text = text)

            if (chips.isNotEmpty()) {
                VoiceParsedChips(chips = chips)
            }
        }
    }
}

/**
 * Отображает расшифровку речи с акцентом на последнем слове.
 */
@Composable
private fun VoiceTranscriptText(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val accent = MaterialTheme.appColors.primaryAccent

    val annotatedText = remember(text, accent) {
        val trimmed = text.trim()
        val lastWordStart = trimmed.indexOfLast { it.isWhitespace() } + 1

        buildAnnotatedString {
            append(trimmed.substring(0, lastWordStart))

            withStyle(
                SpanStyle(
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
            ) {
                append(trimmed.substring(lastWordStart))
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "voiceCursor")

    val cursorPhase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1000,
                easing = LinearEasing,
            ),
        ),
        label = "voiceCursorPhase",
    )

    var cursorRect by remember {
        mutableStateOf<Rect?>(null)
    }

    Text(
        text = annotatedText,
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onSurface,
        onTextLayout = { result ->
            cursorRect = result.getCursorRect(annotatedText.length)
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 4.dp)
            .drawBehind {
                val rect = cursorRect ?: return@drawBehind

                if (cursorPhase.value < 0.5f) {
                    val x = rect.left + 2.dp.toPx()

                    drawLine(
                        color = accent,
                        start = Offset(x, rect.top),
                        end = Offset(x, rect.bottom),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            },
    )
}

/** Отображает распознанные поля операции с переносом по ширине. */
@Composable
private fun VoiceParsedChips(
    chips: List<VoiceParsedChip>,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (chip in chips) {
            VoiceParsedChipItem(chip = chip)
        }
    }
}

/** Компактный чип распознанного поля операции. */
@Composable
private fun VoiceParsedChipItem(
    chip: VoiceParsedChip,
    modifier: Modifier = Modifier,
) {
    val appColors = MaterialTheme.appColors
    val hasStartBadge = chip.icon !is VoiceChipIcon.Default
    val hasEndBadge = chip.trailingIcon != null && chip.trailingIcon !is VoiceChipIcon.Default

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = appColors.primaryTint,
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (hasStartBadge) 5.dp else 9.dp,
                end = if (hasEndBadge) 5.dp else 9.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VoiceChipIconBadge(icon = chip.icon, kind = chip.kind)

            Text(
                text = chip.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = appColors.primaryAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            chip.trailingIcon?.let { trailing ->
                VoiceChipIconBadge(icon = trailing, kind = chip.kind)
            }
        }
    }
}

/** Рисует реальную иконку категории/счёта или системную иконку по умолчанию. */
@Composable
private fun VoiceChipIconBadge(
    icon: VoiceChipIcon,
    kind: VoiceChipKind,
) {
    when (icon) {
        VoiceChipIcon.Default -> Icon(
            imageVector = kind.icon(),
            contentDescription = null,
            tint = MaterialTheme.appColors.primaryAccent,
            modifier = Modifier.size(14.dp),
        )

        is VoiceChipIcon.Category -> CategoryIcon(
            iconRes = icon.iconRes,
            size = 18.dp,
        )

        is VoiceChipIcon.Account -> AccountIcon(
            iconRes = icon.iconRes,
            accountType = icon.accountType,
            size = 18.dp,
        )
    }
}

/** Определяет иконку по типу распознанного поля. */
private fun VoiceChipKind.icon(): ImageVector = when (this) {
    VoiceChipKind.TYPE -> Icons.Rounded.SwapHoriz
    VoiceChipKind.AMOUNT -> Icons.Rounded.Payments
    VoiceChipKind.CATEGORY -> Icons.Rounded.Category
    VoiceChipKind.ACCOUNT -> Icons.Rounded.AccountBalanceWallet
    VoiceChipKind.DATE -> Icons.Rounded.CalendarToday
    VoiceChipKind.NOTE -> Icons.AutoMirrored.Rounded.Notes
}