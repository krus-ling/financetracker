package com.example.financetracker.feature.home.presentation.sheets.transaction.voice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.uikit.components.voice.VoiceInputUiState
import com.example.financetracker.core.uikit.components.voice.VoiceParsedChip
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Держатель состояния голосового ввода для шторки добавления операции.
 * Скрывает работу с [VoiceSpeechController], разрешениями и живым предпросмотром чипов.
 *
 * @param initialUiState Начальное UI-состояние оверлея голосового ввода.
 * @param initialIsActive Начальный признак активности сессии прослушивания.
 * @param onStart Функция запуска прослушивания с предварительным снятием фокуса.
 * @param onStop Функция остановки записи и получения результата.
 * @param onCancel Функция отмены сессии без сохранения текста.
 * @param onOpenSettings Функция перехода в системные настройки для выдачи разрешения на запись.
 */
@Stable
internal class TransactionVoiceInputState(
    initialUiState: VoiceInputUiState,
    initialIsActive: Boolean,
    private val onStart: (clearFocus: () -> Unit) -> Unit,
    private val onStop: () -> Unit,
    private val onCancel: () -> Unit,
    private val onOpenSettings: () -> Unit,
) {
    var uiState by mutableStateOf(initialUiState)
        internal set

    var isActive by mutableStateOf(initialIsActive)
        internal set

    fun start(clearFocus: () -> Unit) = onStart(clearFocus)
    fun stop() = onStop()
    fun cancel() = onCancel()
    fun openSettings() = onOpenSettings()
}

/**
 * Создаёт и связывает с жизненным циклом Compose состояние голосового ввода.
 *
 * @param categories Список всех категорий пользователя для матчинга.
 * @param accounts Список доступных счетов пользователя для матчинга.
 * @param defaultAccountId Идентификатор счёта по умолчанию.
 * @param onParseFastInput Функция асинхронного парсинга промежуточного текста фраз.
 * @param onFinalResult Колбэк получения финального распознанного текста.
 */
@Composable
internal fun rememberTransactionVoiceInputState(
    categories: List<Category>,
    accounts: List<Account>,
    defaultAccountId: String?,
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)?,
    onFinalResult: (String) -> Unit,
): TransactionVoiceInputState {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentHaptic by rememberUpdatedState(haptic)
    val currentOnFinalResult by rememberUpdatedState(onFinalResult)
    val currentOnParseFastInput by rememberUpdatedState(onParseFastInput)

    val voiceController = remember(context) {
        VoiceSpeechController(
            context = context,
            onFinalResult = { spokenText ->
                currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnFinalResult(spokenText)
            },
        )
    }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val sessionState by voiceController.state.collectAsStateWithLifecycle()
    val isActive = sessionState != VoiceSpeechSessionState.Idle

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            voiceController.startListening()
        } else {
            voiceController.showPermissionDenied()
        }
    }

    var parsedChips by remember { mutableStateOf<List<VoiceParsedChip>>(emptyList()) }
    val partialText = (sessionState as? VoiceSpeechSessionState.Listening)
        ?.partialText
        .orEmpty()

    val chipLabels = voiceChipLabels()

    LaunchedEffect(partialText, categories, accounts, defaultAccountId, chipLabels) {
        if (partialText.isBlank()) {
            parsedChips = emptyList()
            return@LaunchedEffect
        }
        delay(120L.milliseconds)
        val draft = currentOnParseFastInput?.invoke(partialText, defaultAccountId)
            ?: return@LaunchedEffect
        parsedChips = buildVoiceParsedChips(
            draft = draft,
            categories = categories,
            accounts = accounts,
            labels = chipLabels,
        )
    }

    val uiState = when (val session = sessionState) {
        VoiceSpeechSessionState.Idle -> VoiceInputUiState.Hidden
        is VoiceSpeechSessionState.Listening -> VoiceInputUiState.Listening(
            partialText = session.partialText,
            rmsLevel = session.rmsLevel,
            parsedChips = parsedChips,
        )
        VoiceSpeechSessionState.PermissionDenied -> VoiceInputUiState.PermissionDenied
        VoiceSpeechSessionState.Unavailable -> VoiceInputUiState.Unavailable
    }

    var showPermissionRationale by remember { mutableStateOf(false) }

    val startVoice: (clearFocus: () -> Unit) -> Unit = remember(context, voiceController, audioPermissionLauncher) {
        { clearFocus ->
            clearFocus()
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                voiceController.startListening()
            } else {
                val activity = context.findActivity()
                val shouldShowRationale = activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.RECORD_AUDIO,
                    )
                if (shouldShowRationale) {
                    showPermissionRationale = true
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    if (showPermissionRationale) {
        val colors = MaterialTheme.colorScheme
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = colors.surface,
            title = {
                Text(
                    text = stringResource(R.string.voice_permission_rationale_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.voice_permission_rationale_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionRationale = false
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.voice_permission_rationale_confirm),
                        color = MaterialTheme.appColors.primaryAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text(
                        text = stringResource(R.string.voice_permission_rationale_cancel),
                        color = colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }

    val openSettings: () -> Unit = remember(context, voiceController) {
        {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            voiceController.dismiss()
        }
    }

    val cancelVoice: () -> Unit = remember(voiceController, haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            voiceController.cancel()
        }
    }

    val holder = remember(voiceController, startVoice, cancelVoice, openSettings) {
        TransactionVoiceInputState(
            initialUiState = uiState,
            initialIsActive = isActive,
            onStart = startVoice,
            onStop = voiceController::stopAndFinish,
            onCancel = cancelVoice,
            onOpenSettings = openSettings,
        )
    }
    holder.uiState = uiState
    holder.isActive = isActive
    return holder
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}