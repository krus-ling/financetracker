package com.example.financetracker.core.uikit.components.sheet

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

/**
 * Оптимизированная универсальная шторка (bottom sheet) для форм ввода данных.
 *
 * Особенности и архитектура:
 * - Безопасный автофокус без фризов через колбэк [onSheetOpened] (запрос фокуса строго
 *   после завершения анимации раскрытия шторки);
 * - Защита от удара о верхний край экрана: отступ [statusBarsPadding] + 16.dp гарантирует,
 *   что шторка никогда не бьётся о строку состояния и сохраняет скруглённые углы и затемнение сверху;
 * - Плавное программное закрытие: кнопки «Отмена» и действие формы [onPrimaryClick]
 *   закрывают шторку с естественной плавной анимацией скольжения вниз;
 * - Мгновенное скрытие клавиатуры при начале свайпа вниз (за ручку шторки или контент);
 * - Компактные отступы (12.dp) для комфортного размещения формы без растягивания во весь экран;
 * - Автоматический сброс скролла наверх к заголовку при скрытии клавиатуры;
 * - Снятие фокуса при скрытии клавиатуры по системной кнопке «Назад».
 */

/**
 * Колбэк плавного программного закрытия текущей [AppFormBottomSheet].
 */
val LocalAppFormSheetDismiss = staticCompositionLocalOf<() -> Unit> { {} }
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppFormBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState? = null,
    dismissThresholdFraction: Float = 0.20f,
    primaryButtonText: String? = null,
    onPrimaryClick: (() -> Boolean)? = null,
    isPrimaryEnabled: Boolean = true,
    cancelButtonText: String? = "Отмена",
    onSheetOpened: (() -> Unit)? = null,
    titleLeadingContent: @Composable (RowScope.() -> Unit)? = null,
    titleTrailingContent: @Composable (RowScope.() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    allowContentSheetDrag: Boolean = false,
    hasUnsavedChanges: Boolean = false,
    fillMaxHeight: Boolean = false,
    content: @Composable ColumnScope.(clearFocus: () -> Unit) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    // Если мы в окне Preview Android Studio — рендерим как Surface,
    // так как LayoutLib Студии не поддерживает отображение ModalBottomSheetDialog
    if (LocalInspectionMode.current) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = containerColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Полоска шторки
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BottomSheetDefaults.DragHandle()
                }

                // Заголовок
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

                // Контент формы
                content {}

                // Кнопки шторки
                val hasCancel = cancelButtonText != null
                val hasPrimary = primaryButtonText != null
                if (hasCancel || hasPrimary) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (hasCancel) {
                            AppSecondaryButton(
                                text = cancelButtonText,
                                onClick = {},
                                modifier = if (hasPrimary) Modifier.weight(1f) else Modifier.fillMaxWidth()
                            )
                        }
                        if (hasPrimary) {
                            AppPrimaryButton(
                                text = primaryButtonText,
                                onClick = {},
                                enabled = isPrimaryEnabled,
                                modifier = if (hasCancel) Modifier.weight(1.3f) else Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val scrollState = rememberScrollState()

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnSheetOpened by rememberUpdatedState(onSheetOpened)

    // Флаг для предотвращения повторных вызовов анимации закрытия
    var isDismissing by remember { mutableStateOf(false) }

    // Реальная высота контента шторки в пикселях для вычисления 20% порога
    var sheetHeightPx by remember { mutableFloatStateOf(1000f) }

    val sheetStateRef = remember { mutableStateOf<SheetState?>(null) }
    val currentThresholdFraction by rememberUpdatedState(dismissThresholdFraction)
    val currentHasUnsavedChanges by rememberUpdatedState(hasUnsavedChanges)

    val confirmValueChange: (SheetValue) -> Boolean = remember {
        { targetValue ->
            if (targetValue == SheetValue.Hidden) {
                if (isDismissing) {
                    true // По кнопке Отмена или по сохранению закрываем всегда
                } else {
                    val currentOffset = runCatching {
                        sheetStateRef.value?.requireOffset()
                    }.getOrNull()
                    when {
                        // Не удалось прочитать смещение - закрываем только если нет правок
                        currentOffset == null -> !currentHasUnsavedChanges
                        // Пользователь тянет шторку за шапку: закрываем при протяжке >= 20%
                        currentOffset > 2f -> currentOffset >= (sheetHeightPx * currentThresholdFraction)
                        // Клик по затемненному фону (шторка не сдвинута): закрываем только если нет изменений
                        else -> !currentHasUnsavedChanges
                    }
                }
            } else {
                true
            }
        }
    }

    val defaultSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = confirmValueChange
    )
    val actualSheetState = sheetState ?: defaultSheetState
    sheetStateRef.value = actualSheetState

    ModalBottomSheet(
        onDismissRequest = {
            if (!isDismissing) {
                currentOnDismiss()
            }
        },
        modifier = modifier
            .statusBarsPadding()
            .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier),
        sheetState = actualSheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }, // Фон шторки заходит под системный бар
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = containerColor,
        dragHandle = {
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            BottomSheetDefaults.DragHandle(
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        }
                    )
                }
            )
        }
    ) {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        // Делаем системный бар снизу полностью прозрачным в окне диалога шторки
        val view = LocalView.current
        DisposableEffect(view) {
            var parent = view.parent
            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    val window = parent.window
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    window.setSoftInputMode(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                        } else {
                            @Suppress("DEPRECATION")
                            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                        }
                    )
                    @Suppress("DEPRECATION")
                    run {
                        window.navigationBarColor = android.graphics.Color.TRANSPARENT
                        window.isNavigationBarContrastEnforced = false
                    }

                    break
                }
                parent = parent.parent
            }
            onDispose {  }
        }

        val clearAllFocus: () -> Unit = remember(focusManager, keyboardController) {
            {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
        }

        // Плавное закрытие шторки с анимацией спуска
        val animateDismiss: (onFinished: (() -> Unit)?) -> Unit = remember(actualSheetState, coroutineScope) {
            { onFinished ->
                if (!isDismissing) {
                    isDismissing = true
                    clearAllFocus()
                    coroutineScope.launch {
                        actualSheetState.hide()
                    }.invokeOnCompletion {
                        onFinished?.invoke()
                        if (!actualSheetState.isVisible) {
                            currentOnDismiss()
                        }
                    }
                }
            }
        }

        // Колбэк после завершения анимации открытия шторки (для безопасного автофокуса)
        LaunchedEffect(actualSheetState) {
            snapshotFlow { actualSheetState.currentValue == SheetValue.Expanded && !actualSheetState.isAnimationRunning }
                .filter { it }
                .first()
            currentOnSheetOpened?.invoke()
        }

        // Отслеживаем системное закрытие клавиатуры (например, по системной кнопке Назад)
        val isImeVisible = WindowInsets.isImeVisible
        var wasImeOpened by remember { mutableStateOf(false) }

        LaunchedEffect(isImeVisible) {
            if (isImeVisible) {
                wasImeOpened = true
            } else {
                if (wasImeOpened) {
                    focusManager.clearFocus(force = true)
                    wasImeOpened = false
                }
            }
        }

        // Скрываем клавиатуру сразу при переходе шторки в закрытие
        LaunchedEffect(actualSheetState) {
            snapshotFlow { actualSheetState.targetValue }
                .collect { target ->
                    if (target == SheetValue.Hidden) {
                        clearAllFocus()
                    }
                }
        }

        // Перехват жеста смахивания контента вниз для мгновенного скрытия клавиатуры
        val nestedScrollConnection = remember(clearAllFocus) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y > 0 && source == NestedScrollSource.UserInput) {
                        clearAllFocus()
                    }
                    return Offset.Zero
                }
            }
        }

        // Когда allowContentSheetDrag = false, поглощает остаточный вертикальный жест/инерцию,
        // чтобы свайп внутри формы не тянул саму шторку вниз (работает только верхняя шапка / dragHandle)
        val blockParentSheetDragConnection = remember {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset = Offset(0f, available.y)

                override suspend fun onPostFling(
                    consumed: Velocity,
                    available: Velocity
                ): Velocity = Velocity(0f, available.y)
            }
        }

        // Гарантированное скрытие клавиатуры при уничтожении шторки
        DisposableEffect(clearAllFocus) {
            onDispose {
                clearAllFocus()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                .onSizeChanged { size ->
                    if (size.height > 0) {
                        sheetHeightPx = size.height.toFloat()
                    }
                }
                .windowInsetsPadding(
                    WindowInsets.navigationBars
                        .union(WindowInsets.ime)
                        .only(WindowInsetsSides.Bottom)
                )
                .pointerInput(clearAllFocus) {
                    detectTapGestures(onTap = { clearAllFocus() })
                }
        ) {
            // Верхняя шапка — за неё (и за dragHandle выше) шторку можно потянуть вниз
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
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

            // Тело формы и кнопки: скроллится при клавиатуре, но при allowContentSheetDrag = false не тянет шторку
            // 2. Всё содержимое ниже шапки (тело + подвал + боковые поля):
            // при allowContentSheetDrag = false вертикальный свайп здесь не тянет шторку
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = fillMaxHeight)
                    .then(
                        if (!allowContentSheetDrag) {
                            Modifier
                                .nestedScroll(blockParentSheetDragConnection)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var isVerticalDrag = false
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed || change.isConsumed) break

                                            val offset = change.position - down.position
                                            if (!isVerticalDrag) {
                                                if (abs(offset.y) >= viewConfiguration.touchSlop &&
                                                    abs(offset.y) > abs(offset.x)
                                                ) {
                                                    isVerticalDrag = true
                                                } else if (abs(offset.x) > viewConfiguration.touchSlop) {
                                                    // Горизонтальный свайп (LazyRow / Pager) — не перехватываем
                                                    break
                                                }
                                            }

                                            if (isVerticalDrag) {
                                                change.consume()
                                            }
                                        }
                                    }
                                }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp)
            ) {
                // Тело формы: скроллится внутри, не перетягивает саму шторку
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = fillMaxHeight)
                        .nestedScroll(nestedScrollConnection)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val dismissSheet = remember(animateDismiss) { { animateDismiss(null) } }
                    CompositionLocalProvider(LocalAppFormSheetDismiss provides dismissSheet) {
                        content(clearAllFocus)
                    }
                }

                // Подвал шторки: кнопки с компактными отступами
                val hasCancel = cancelButtonText != null
                val hasPrimary = primaryButtonText != null
                if (hasCancel || hasPrimary) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (hasCancel) {
                            AppSecondaryButton(
                                text = cancelButtonText,
                                onClick = { animateDismiss(null) },
                                modifier = if (hasPrimary) Modifier.weight(1f) else Modifier.fillMaxWidth()
                            )
                        }

                        if (hasPrimary) {
                            AppPrimaryButton(
                                text = primaryButtonText,
                                onClick = {
                                    clearAllFocus()
                                    val shouldDismiss = onPrimaryClick?.invoke() ?: true
                                    if (shouldDismiss) {
                                        animateDismiss(null)
                                    }
                                },
                                enabled = isPrimaryEnabled,
                                modifier = if (hasCancel) Modifier.weight(1.3f) else Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
