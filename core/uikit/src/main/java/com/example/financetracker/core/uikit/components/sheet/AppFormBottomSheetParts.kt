package com.example.financetracker.core.uikit.components.sheet

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/**
 * Хранит метрики и состояние закрытия [AppFormBottomSheet] без лишних рекомпозиций.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class AppFormSheetDismissTracker {
    var sheetState: SheetState? = null
    var windowHeightPx: Float by mutableFloatStateOf(0f)
    var imeBottomPx: Float by mutableFloatStateOf(0f)
    var sheetHeightPx: Float by mutableFloatStateOf(1000f)
    var dragHandleHeightPx: Float by mutableFloatStateOf(0f)
    var isDismissing: Boolean by mutableStateOf(false)
    var clearFocus: () -> Unit = {}

    /**
     * Синхронно вычисляемая Y-координата верхнего края шторки в состоянии `Expanded`
     * с учётом внутреннего `imePadding()` у `ModalBottomSheet`.
     */
    val expandedOffsetPx: Float?
        get() = if (windowHeightPx > 0f && sheetHeightPx > 0f) {
            (windowHeightPx - imeBottomPx - sheetHeightPx - dragHandleHeightPx).coerceAtLeast(0f)
        } else {
            null
        }

    /** Проверяет порог свайпа и наличие несохранённых изменений перед закрытием. */
    fun canChangeValue(
        targetValue: SheetValue,
        thresholdFraction: Float,
        hasUnsavedChanges: Boolean,
        onRequestDiscardConfirm: () -> Unit = {},
    ): Boolean {
        if (targetValue != SheetValue.Hidden) return true
        if (isDismissing) return true

        val currentOffset = runCatching { sheetState?.requireOffset() }.getOrNull()
        val baseOffset = expandedOffsetPx
        val draggedDownPx = if (currentOffset != null && baseOffset != null) {
            (currentOffset - baseOffset).coerceAtLeast(0f)
        } else {
            null
        }

        val thresholdPx = sheetHeightPx * thresholdFraction
        val allowDismiss = when {
            draggedDownPx == null -> !hasUnsavedChanges
            draggedDownPx > 2f -> {
                if (draggedDownPx >= thresholdPx) {
                    !hasUnsavedChanges
                } else {
                    false
                }
            }
            else -> !hasUnsavedChanges
        }

        if (!allowDismiss && hasUnsavedChanges && (draggedDownPx == null || draggedDownPx <= 2f || draggedDownPx >= thresholdPx)) {
            clearFocus()
            onRequestDiscardConfirm()
        } else if (allowDismiss) {
            clearFocus()
        }
        return allowDismiss
    }
}

/** Состояние шторки и высота содержимого для отслеживания раскрытого положения. */
@ExperimentalMaterial3Api
private data class ExpandedAnchorSnapshot(
    val currentValue: SheetValue,
    val isAnimating: Boolean,
    val sheetHeightPx: Float,
    val isImeVisible: Boolean
)

private const val DefaultScrimDim = 0.32f

/**
 * Изолирует настройку системного окна диалога шторки, отслеживание клавиатуры и обновление базовой
 * позиции якоря `Expanded` для расчёта свайпа.
 *
 * @param isBottomKeyboardVisible При видимой встроенной клавиатуре сохраняет
 *   фокус поля, когда системная клавиатура скрывается.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AppFormSheetWindowEffects(
    sheetState: SheetState,
    tracker: AppFormSheetDismissTracker,
    clearAllFocus: () -> Unit,
    onSheetOpened: (() -> Unit)?,
    isBottomKeyboardVisible: Boolean,
) {
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    var dialogWindow by remember { mutableStateOf<Window?>(null) }

    var isAppeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { isAppeared = true }
    val openDimAlphaState = animateFloatAsState(
        targetValue = if (isAppeared) DefaultScrimDim else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "sheetOpenDim"
    )

    // Делаем нижний системный бар прозрачным, отключаем авто-сжатие под IME и отслеживаем высоту окна
    DisposableEffect(view) {
        if (view.height > 0) {
            tracker.windowHeightPx = view.height.toFloat()
        }
        val layoutListener = View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            if (v.height > 0) {
                tracker.windowHeightPx = v.height.toFloat()
            }
        }
        view.addOnLayoutChangeListener(layoutListener)

        var parent = view.parent
        while (parent != null) {
            if (parent is DialogWindowProvider) {
                val window = parent.window
                dialogWindow = window
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setSoftInputMode(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                    } else {
                        @Suppress("DEPRECATION")
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    }
                )
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                window.setDimAmount(0f)
                @Suppress("DEPRECATION")
                run {
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    window.isNavigationBarContrastEnforced = false
                }
                break
            }
            parent = parent.parent
        }
        onDispose {
            view.removeOnLayoutChangeListener(layoutListener)
            dialogWindow = null
        }
    }

    // Синхронизируем затемнение позади окна с реальной позицией шторки без задержки на кадр
    LaunchedEffect(dialogWindow, sheetState) {
        val window = dialogWindow ?: return@LaunchedEffect
        var lastAppliedDim = -1f
        snapshotFlow {
            val currentOffset = runCatching { sheetState.requireOffset() }.getOrNull()
            val baseOffset = tracker.expandedOffsetPx
            val progress = if (baseOffset != null && currentOffset != null) {
                ((currentOffset - baseOffset).coerceAtLeast(0f) / tracker.sheetHeightPx.coerceAtLeast(1f))
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
            val computedDim = (openDimAlphaState.value * (1f - progress)).coerceIn(0f, DefaultScrimDim)
            if (tracker.isDismissing && lastAppliedDim >= 0f) {
                minOf(computedDim, lastAppliedDim)
            } else {
                computedDim
            }
        }.collect { dim ->
            if (abs(dim - lastAppliedDim) >= 0.004f || dim == 0f || dim == DefaultScrimDim) {
                window.setDimAmount(dim)
                lastAppliedDim = dim
            }
        }
    }

    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    LaunchedEffect(density, imeInsets, tracker) {
        snapshotFlow { imeInsets.getBottom(density).toFloat() }
            .collect { imePx ->
                tracker.imeBottomPx = imePx
            }
    }

    // Колбэк завершения анимации раскрытия шторки (для безопасного автофокуса)
    LaunchedEffect(sheetState) {
        snapshotFlow {
            sheetState.currentValue == SheetValue.Expanded && !sheetState.isAnimationRunning
        }.first { it }
        onSheetOpened?.invoke()
    }

    // Сохраняем фокус при переходе с системной клавиатуры на встроенную.
    val isImeVisible = WindowInsets.isImeVisible
    var wasImeOpened by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible, isBottomKeyboardVisible) {
        if (wasImeOpened && !isImeVisible && !isBottomKeyboardVisible) {
            focusManager.clearFocus(force = true)
        }
        wasImeOpened = isImeVisible
    }

    // Скрываем клавиатуру сразу при переходе шторки в закрытие
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.targetValue }
            .collect { target ->
                if (target == SheetValue.Hidden) {
                    clearAllFocus()
                }
            }
    }

    // Гарантированное скрытие клавиатуры при уничтожении шторки
    DisposableEffect(clearAllFocus) {
        onDispose { clearAllFocus() }
    }
}

/** Возвращает доступные ширину и высоту окна в `dp` с запасом на `LocalConfiguration`. */
@Composable
internal fun rememberAppFormWindowSizeDp(): Pair<Dp, Dp> {
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val configuration = LocalConfiguration.current
    val widthDp = if (containerSize.width > 0) {
        with(density) { containerSize.width.toDp() }
    } else {
        configuration.screenWidthDp.dp
    }
    val heightDp = if (containerSize.height > 0) {
        with(density) { containerSize.height.toDp() }
    } else {
        configuration.screenHeightDp.dp
    }
    return widthDp to heightDp
}

/** Компактная ручка перетаскивания без лишнего 48 dp отступа сверху. */
@Composable
internal fun AppFormSheetDragHandle(
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    onTap: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onTap != null) {
                    Modifier.pointerInput(onTap) {
                        detectTapGestures(onTap = { onTap() })
                    }
                } else {
                    Modifier
                }
            )
            .padding(
                top = if (isCompact) 6.dp else 10.dp,
                bottom = if (isCompact) 4.dp else 6.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    shape = CircleShape,
                )
        )
    }
}

/**
 * Единая шапка формы: используется и в runtime-шторке и в `@Preview`.
 */
@Composable
internal fun AppFormSheetHeader(
    title: String,
    titleLeadingContent: @Composable (RowScope.() -> Unit)?,
    titleTrailingContent: @Composable (RowScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 12.dp,
    onHeaderTap: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onHeaderTap != null) {
                    Modifier.pointerInput(onHeaderTap) {
                        detectTapGestures(onTap = { onHeaderTap() })
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 20.dp)
            .padding(bottom = bottomPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = if (titleTrailingContent != null) {
                Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            } else {
                Modifier
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            titleLeadingContent?.invoke(this)
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        titleTrailingContent?.invoke(this)
    }
}

/**
 * Единый подвал с кнопками отмена и основного действия для runtime и `@Preview`.
 */
@Composable
internal fun AppFormSheetFooter(
    cancelButtonText: String?,
    primaryButtonText: String?,
    isPrimaryEnabled: Boolean,
    onCancelClick: () -> Unit,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasCancel = cancelButtonText != null
    val hasPrimary = primaryButtonText != null
    if (!hasPrimary && !hasCancel) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasCancel) {
            AppSecondaryButton(
                text = cancelButtonText,
                onClick = onCancelClick,
                modifier = if (hasPrimary) Modifier.weight(1f) else Modifier.fillMaxWidth()
            )
        }
        if (hasPrimary) {
            AppPrimaryButton(
                text = primaryButtonText,
                onClick = onPrimaryClick,
                enabled = isPrimaryEnabled,
                modifier = if (hasCancel) Modifier.weight(1.3f) else Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Повторяет разметку шторки в окне Preview Android Studio.
 *
 * @param bottomKeyboardContent Слот под кнопками формы. В превью переданная
 *   функция снятия фокуса оставляет состояние формы без изменений.
 * @param overlayContent Оверлей поверх содержимого шторки (например, окно голосового ввода).
 * @param showHeader Показывает заголовок и ручку перетаскивания.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppFormSheetPreview(
    title: String,
    modifier: Modifier,
    containerColor: Color,
    titleLeadingContent: @Composable (RowScope.() -> Unit)?,
    titleTrailingContent: @Composable (RowScope.() -> Unit)?,
    cancelButtonText: String?,
    primaryButtonText: String?,
    isPrimaryEnabled: Boolean,
    bottomKeyboardContent: (@Composable (clearFocus: () -> Unit) -> Unit)? = null,
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
    showHeader: Boolean = true,
    content: @Composable ColumnScope.(clearFocus: () -> Unit) -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = containerColor
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                if (showHeader) {
                    AppFormSheetDragHandle()

                    AppFormSheetHeader(
                        title = title,
                        titleLeadingContent = titleLeadingContent,
                        titleTrailingContent = titleTrailingContent,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = if (showHeader) 0.dp else 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    content {}

                    AppFormSheetFooter(
                        cancelButtonText = cancelButtonText,
                        primaryButtonText = primaryButtonText,
                        isPrimaryEnabled = isPrimaryEnabled,
                        onCancelClick = {},
                        onPrimaryClick = {}
                    )
                }

                bottomKeyboardContent?.invoke {}
            }

            if (overlayContent != null) {
                Box(modifier = Modifier.matchParentSize()) {
                    overlayContent()
                }
            }
        }
    }
}