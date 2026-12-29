package com.example.financetracker.feature.profile.presentation.profile.sheets

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Настраивает нажатие и удержание кнопки добавления операции.
 *
 * @param selectedMode Способ ввода при коротком нажатии.
 * @param longPressVoice Сохранённый выбор для удержания. При выборе голоса по нажатию
 *   переключатель временно недоступен, а значение настройки сохраняется.
 * @param onModeSelected Сохраняет новый режим без закрытия шторки.
 * @param onLongPressVoiceChange Сохраняет настройку удержания.
 * @param onDismiss Закрывает шторку.
 */
@Composable
internal fun QuickAddSettingsSheet(
    selectedMode: QuickAddDefaultMode,
    longPressVoice: Boolean,
    onModeSelected: (QuickAddDefaultMode) -> Unit,
    onLongPressVoiceChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val holdAvailable = selectedMode != QuickAddDefaultMode.VOICE
    val holdActive = holdAvailable && longPressVoice

    ProfileSheet(
        title = stringResource(R.string.profile_quick_add_title),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.profile_quick_add_press),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            ProfileSheetGroup {
                Column(Modifier.selectableGroup()) {
                    val modes = QuickAddDefaultMode.entries
                    modes.forEachIndexed { index, mode ->
                        val selected = mode == selectedMode
                        QuickAddModeRow(mode, selected) {
                            if (!selected) onModeSelected(mode)
                        }
                        if (index < modes.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.profile_quick_add_hold),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            ProfileSheetGroup {
                LongPressVoiceRow(holdActive, holdAvailable, onLongPressVoiceChange)
            }
        }
        QuickAddButtonPreview(selectedMode, holdActive)
    }
}

/** Краткое описание обоих жестов для строки настроек профиля. */
@Composable
internal fun quickAddSubtitle(mode: QuickAddDefaultMode, longPressVoice: Boolean): String {
    val title = stringResource(mode.titleRes)
    return if (mode != QuickAddDefaultMode.VOICE && longPressVoice) {
        stringResource(R.string.profile_quick_add_with_voice, title)
    } else {
        title
    }
}

@get:StringRes
private val QuickAddDefaultMode.titleRes: Int
    get() = when (this) {
        QuickAddDefaultMode.MANUAL -> R.string.profile_quick_add_manual
        QuickAddDefaultMode.FAST_TEXT -> R.string.profile_quick_add_text
        QuickAddDefaultMode.VOICE -> R.string.profile_quick_add_voice
    }

private enum class PreviewGesture { TAP, HOLD }

/** Подсвечивает результат пробного жеста без записи звука и изменения настроек. */
@Composable
private fun QuickAddButtonPreview(mode: QuickAddDefaultMode, holdActive: Boolean) {
    val appColors = MaterialTheme.appColors
    var gesture by remember(mode, holdActive) { mutableStateOf<PreviewGesture?>(null) }
    LaunchedEffect(gesture) {
        if (gesture != null) {
            delay(1.seconds)
            gesture = null
        }
    }

    val tapAction = when (mode) {
        QuickAddDefaultMode.MANUAL -> R.string.profile_quick_add_preview_manual
        QuickAddDefaultMode.FAST_TEXT -> R.string.profile_quick_add_preview_text
        QuickAddDefaultMode.VOICE -> R.string.profile_quick_add_preview_voice
    }
    val holdAction = when {
        mode == QuickAddDefaultMode.VOICE -> R.string.profile_quick_add_preview_hold_unused
        holdActive -> R.string.profile_quick_add_preview_hold_voice
        else -> R.string.profile_quick_add_preview_hold_off
    }
    val showMic = mode == QuickAddDefaultMode.VOICE || (holdActive && gesture == PreviewGesture.HOLD)
    val buttonDescription = stringResource(R.string.profile_quick_add_preview_cd)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .semantics { contentDescription = buttonDescription }
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.profile_quick_add_preview_press_cd),
                    onLongClickLabel = stringResource(R.string.profile_quick_add_preview_hold_cd),
                    onClick = { gesture = PreviewGesture.TAP },
                    onLongClick = { gesture = PreviewGesture.HOLD },
                ),
        ) {
            Crossfade(targetState = showMic, label = "quickAddPreviewIcon") { mic ->
                AppCircleIcon(
                    iconRes = if (mic) AppIcons.Mic else AppIcons.Add,
                    backgroundColor = appColors.brand,
                    iconTint = appColors.onBrand,
                    size = 56.dp,
                    iconScale = if (mic) 0.4f else 0.5f,
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GestureSummary(R.string.profile_quick_add_preview_press, tapAction, gesture == PreviewGesture.TAP)
            GestureSummary(R.string.profile_quick_add_preview_hold, holdAction, gesture == PreviewGesture.HOLD)
        }
    }
}

/** Выделяет действие в момент нажатия или удержания кнопки в примере. */
@Composable
private fun GestureSummary(@StringRes label: Int, @StringRes action: Int, highlighted: Boolean) {
    val color by animateColorAsState(
        targetValue = if (highlighted) MaterialTheme.appColors.primaryAccent else MaterialTheme.colorScheme.onSurface,
        label = "quickAddGestureColor",
    )
    val labelText = stringResource(label)
    val actionText = stringResource(action)
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(labelText) }
            append(" ")
            append(actionText)
        },
        style = MaterialTheme.typography.bodySmall,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = color,
    )
}

/** Вся строка представляет один вариант выбора для касаний и TalkBack. */
@Composable
private fun QuickAddModeRow(mode: QuickAddDefaultMode, selected: Boolean, onClick: () -> Unit) {
    val description = when (mode) {
        QuickAddDefaultMode.MANUAL -> R.string.profile_quick_add_manual_description
        QuickAddDefaultMode.FAST_TEXT -> R.string.profile_quick_add_text_description
        QuickAddDefaultMode.VOICE -> R.string.profile_quick_add_voice_description
    }
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(mode.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(description),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LongPressVoiceRow(checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.profile_quick_add_hold_voice),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    if (enabled) R.string.profile_quick_add_hold_description
                    else R.string.profile_quick_add_hold_unavailable
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.8f),
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.appColors.brand,
                checkedThumbColor = MaterialTheme.appColors.onBrand,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

@Preview(name = "Manual", widthDp = 360, locale = "ru")
@Composable
private fun QuickAddManualPreview() {
    QuickAddSheetPreview(QuickAddDefaultMode.MANUAL, darkTheme = false)
}

@Preview(name = "Voice · Dark", widthDp = 400, locale = "ru")
@Composable
private fun QuickAddVoicePreview() {
    QuickAddSheetPreview(QuickAddDefaultMode.VOICE, darkTheme = true)
}

@Preview(name = "Text · Dark", widthDp = 400, locale = "ru")
@Composable
private fun QuickAddTextDarkPreview() {
    QuickAddSheetPreview(QuickAddDefaultMode.FAST_TEXT, darkTheme = true)
}

@Preview(name = "Text · Large font", widthDp = 360, locale = "ru", fontScale = 1.3f)
@Composable
private fun QuickAddTextPreview() {
    QuickAddSheetPreview(QuickAddDefaultMode.FAST_TEXT, darkTheme = false, initialHold = false)
}

/** Позволяет менять режим и проверять жесты в интерактивном превью Android Studio. */
@Composable
private fun QuickAddSheetPreview(initialMode: QuickAddDefaultMode, darkTheme: Boolean, initialHold: Boolean = true) {
    var mode by remember { mutableStateOf(initialMode) }
    var hold by remember { mutableStateOf(initialHold) }
    FinancetrackerTheme(darkTheme = darkTheme) {
        QuickAddSettingsSheet(
            selectedMode = mode,
            longPressVoice = hold,
            onModeSelected = { mode = it },
            onLongPressVoiceChange = { hold = it },
            onDismiss = {},
        )
    }
}
