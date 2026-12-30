package com.example.financetracker.core.uikit.components.sheet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.input.LocalCalculatorSideBySide
import com.example.financetracker.core.uikit.theme.appColors
import kotlinx.coroutines.launch

/**
 * Позволяет закрыть [AppFormBottomSheet] из содержимого формы с анимацией.
 *
 * При закрытии шторка снимает фокус, скрывает системную клавиатуру и после завершения
 * анимации вызывает `onDismiss`. Вне содержимого формы вызов ничего не делает.
 */
val LocalAppFormSheetDismiss = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Модальная шторка с заголовком, прокручиваемой формой и кнопками действий.
 *
 * Заголовок, кнопки и встроенная клавиатура остаются на месте при прокрутке формы.
 * Шторка учитывает нижние отступы системной клавиатуры и панели навигации.
 * Нажатие на свободную область формы снимает фокус и скрывает системную клавиатуру.
 *
 * Для программного закрытия из [content] используйте [LocalAppFormSheetDismiss].
 *
 * @param title Заголовок формы.
 * @param onDismiss Вызывается при закрытии шторки. В этом обработчике уберите шторку
 *   из композиции.
 * @param modifier Модификатор модальной шторки.
 * @param dismissThresholdFraction Минимальная доля высоты шторки, на которую нужно
 *   потянуть её вниз для закрытия свайпом. По умолчанию — 20 %.
 * @param primaryButtonText Подпись основной кнопки. При `null` кнопка скрыта.
 * @param onPrimaryClick Выполняется после снятия фокуса при нажатии основной кнопки.
 *   Верните `true`, чтобы закрыть шторку, или `false`, чтобы оставить форму открытой,
 *   например при ошибке валидации. Без обработчика кнопка закрывает шторку.
 * @param isPrimaryEnabled Доступна ли основная кнопка для нажатия.
 * @param cancelButtonText Подпись кнопки отмены. При `null` кнопка скрыта.
 * @param onSheetOpened Вызывается один раз после завершения анимации раскрытия.
 *   Подходит для запроса фокуса на первом поле.
 * @param titleLeadingContent Содержимое перед текстом заголовка.
 * @param titleTrailingContent Содержимое в конце строки заголовка, например кнопка сброса.
 * @param containerColor Цвет фона шторки.
 * @param allowContentSheetDrag Разрешает тянуть шторку за форму, кнопки и встроенную клавиатуру.
 *   При `false` для перетаскивания доступны заголовок и верхняя ручка.
 * @param hasUnsavedChanges Защищает от случайного закрытия нажатием на фон.
 *   Свайп за порог [dismissThresholdFraction] и явное закрытие остаются доступны.
 * @param fillMaxHeight Если `true`, шторка занимает всю доступную высоту, а кнопки
 *   располагаются внизу над встроенной клавиатурой. Иначе высота зависит от содержимого.
 * @param animateImeResize Плавно изменяет высоту компактной формы при открытии и закрытии клавиатуры.
 * @param isBottomKeyboardVisible Признак отображения встроенной клавиатуры.
 *   Позволяет сохранить фокус поля при скрытии системной клавиатуры.
 * @param bottomKeyboardContent Встроенная клавиатура под кнопками формы. Ей доступна
 *   вся ширина шторки и функция снятия фокуса внутри диалога. При `null` место
 *   под клавиатуру не выделяется.
 * @param overlayContent Оверлей поверх содержимого шторки без прокрутки с формой.
 * @param isOverlayActive Блокирует свайп и закрытие шторки, пока поверх неё показан активный оверлей.
 * @param showHeader Показывает заголовок и ручку перетаскивания. При `false` добавляется верхний отступ и включается свайп шторки за содержимое.
 * @param content Поля формы в прокручиваемой колонке. Переданная функция `clearFocus`
 *   снимает фокус и скрывает системную клавиатуру.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppFormBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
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
    animateImeResize: Boolean = false,
    isBottomKeyboardVisible: Boolean = false,
    bottomKeyboardContent: (@Composable (clearFocus: () -> Unit) -> Unit)? = null,
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
    isOverlayActive: Boolean = false,
    showHeader: Boolean = true,
    content: @Composable ColumnScope.(clearFocus: () -> Unit) -> Unit
) {
    if (LocalInspectionMode.current) {
        AppFormSheetPreview(
            title = title,
            modifier = modifier,
            containerColor = containerColor,
            titleLeadingContent = titleLeadingContent,
            titleTrailingContent = titleTrailingContent,
            cancelButtonText = cancelButtonText,
            primaryButtonText = primaryButtonText,
            isPrimaryEnabled = isPrimaryEnabled,
            bottomKeyboardContent = bottomKeyboardContent,
            overlayContent = overlayContent,
            showHeader = showHeader,
            content = content
        )
        return
    }

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnSheetOpened by rememberUpdatedState(onSheetOpened)
    val currentThresholdFraction by rememberUpdatedState(dismissThresholdFraction)
    val currentHasUnsavedChanges by rememberUpdatedState(hasUnsavedChanges)
    val currentIsOverlayActive by rememberUpdatedState(isOverlayActive)

    var showDiscardConfirmDialog by remember { mutableStateOf(false) }

    val tracker = remember { AppFormSheetDismissTracker() }
    val confirmValueChange: (SheetValue) -> Boolean = remember(tracker) {
        { targetValue ->
            if (currentIsOverlayActive && targetValue == SheetValue.Hidden) {
                false
            } else {
                val allowed = tracker.canChangeValue(
                    targetValue = targetValue,
                    thresholdFraction = currentThresholdFraction,
                    hasUnsavedChanges = currentHasUnsavedChanges,
                    onRequestDiscardConfirm = { showDiscardConfirmDialog = true },
                )
                allowed
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = confirmValueChange
    )
    tracker.sheetState = sheetState

    val (windowWidthDp, windowHeightDp) = rememberAppFormWindowSizeDp()
    val isShortWindow = windowHeightDp < 480.dp
    // Не завязываемся на isBottomKeyboardVisible, иначе переключение ветки размонтирует поле суммы и сбрасывает фокус
    val isLandscapeLayout =
        bottomKeyboardContent != null &&
            isShortWindow &&
            windowWidthDp >= 560.dp

    ModalBottomSheet(
        onDismissRequest = {
            if (currentIsOverlayActive) return@ModalBottomSheet
            tracker.clearFocus()
            if (currentHasUnsavedChanges && !tracker.isDismissing) {
                showDiscardConfirmDialog = true
            } else if (!tracker.isDismissing) {
                currentOnDismiss()
            }
        },
        modifier = modifier
            .statusBarsPadding()
            .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier),
        sheetState = sheetState,
        sheetMaxWidth = if (isShortWindow) Dp.Unspecified else BottomSheetDefaults.SheetMaxWidth,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }, // Фон шторки заходит под системный бар
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = containerColor,
        scrimColor = Color.Transparent,
        dragHandle = null
    ) {
        // Получаем менеджер фокуса и клавиатуру именно из окна диалога шторки
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val clearAllFocus: () -> Unit = remember(focusManager, keyboardController) {
            {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
        }
        tracker.clearFocus = clearAllFocus

        // Плавное программное закрытие с анимацией спуска
        val animateDismiss: (onFinished: (() -> Unit)?) -> Unit = remember(sheetState, coroutineScope, tracker, clearAllFocus) {
            { onFinished ->
                if (!tracker.isDismissing) {
                    tracker.isDismissing = true
                    clearAllFocus()
                    coroutineScope.launch {
                        try {
                            sheetState.hide()
                            if (!sheetState.isVisible) {
                                onFinished?.invoke()
                                currentOnDismiss()
                            }
                        } finally {
                            if (sheetState.isVisible) {
                                tracker.isDismissing = false
                            }
                        }
                    }
                }
            }
        }

        AppFormSheetWindowEffects(
            sheetState = sheetState,
            tracker = tracker,
            clearAllFocus = clearAllFocus,
            onSheetOpened = currentOnSheetOpened,
            isBottomKeyboardVisible = isBottomKeyboardVisible,
        )

        BackHandler(enabled = isBottomKeyboardVisible) {
            clearAllFocus()
        }

        BackHandler(
            enabled = currentHasUnsavedChanges && !isBottomKeyboardVisible && !currentIsOverlayActive && !showDiscardConfirmDialog,
        ) {
            clearAllFocus()
            showDiscardConfirmDialog = true
        }

        val requestCancel: () -> Unit = remember(animateDismiss, clearAllFocus) {
            {
                clearAllFocus()
                if (currentHasUnsavedChanges && !tracker.isDismissing) {
                    showDiscardConfirmDialog = true
                } else {
                    animateDismiss(null)
                }
            }
        }

        // Скрываем клавиатуру при начале свайпа вниз внутри контента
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

        // Поглощает остаток вертикального скролла/флинга, чтобы скролл формы не тянул саму шторку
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
        val blockSheetDragState = rememberDraggableState {}
        val effectiveAllowContentSheetDrag = allowContentSheetDrag || !showHeader
        val contentDragGuard = if (effectiveAllowContentSheetDrag) {
            Modifier
        } else {
            Modifier
                .nestedScroll(blockParentSheetDragConnection)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = blockSheetDragState
                )
        }

        val dismissSheet = remember(animateDismiss) { { animateDismiss(null) } }
        val formItemSpacing = if (isShortWindow) 10.dp else 12.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                    .onSizeChanged { size ->
                        if (size.height > 0) {
                            tracker.sheetHeightPx = size.height.toFloat()
                        }
                    }
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.ime)
                            .only(WindowInsetsSides.Bottom)
                    )
                    .pointerInput(clearAllFocus) {
                        detectTapGestures(onTap = { clearAllFocus() })
                    }
            ) {
                if (showHeader) {
                    AppFormSheetDragHandle(
                        isCompact = isShortWindow,
                        onTap = clearAllFocus,
                    )

                    AppFormSheetHeader(
                        title = title,
                        titleLeadingContent = titleLeadingContent,
                        titleTrailingContent = titleTrailingContent,
                        bottomPadding = when {
                            isLandscapeLayout -> 6.dp
                            isShortWindow -> 8.dp
                            else -> 12.dp
                        },
                        onHeaderTap = clearAllFocus,
                    )
                }

                // 2. Всё ниже шапки: при allowContentSheetDrag = false вертикальный свайп самой шторки отключён
                if (isLandscapeLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(contentDragGuard)
                                .padding(
                                    start = 16.dp,
                                    top = if (showHeader) 0.dp else 12.dp,
                                    end = 12.dp,
                                    bottom = 6.dp,
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .nestedScroll(nestedScrollConnection)
                                    .verticalScroll(scrollState),
                                verticalArrangement = Arrangement.spacedBy(formItemSpacing)
                            ) {
                                CompositionLocalProvider(LocalAppFormSheetDismiss provides dismissSheet) {
                                    content(clearAllFocus)
                                }
                            }

                            AppFormSheetFooter(
                                cancelButtonText = cancelButtonText,
                                primaryButtonText = primaryButtonText,
                                isPrimaryEnabled = isPrimaryEnabled,
                                onCancelClick = requestCancel,
                                onPrimaryClick = {
                                    clearAllFocus()
                                    val shouldDismiss = onPrimaryClick?.invoke() ?: true
                                    if (shouldDismiss) {
                                        animateDismiss(null)
                                    }
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .then(contentDragGuard),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            CompositionLocalProvider(LocalCalculatorSideBySide provides true) {
                                bottomKeyboardContent(clearAllFocus)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = fillMaxHeight)
                            .then(contentDragGuard)
                            .padding(horizontal = 20.dp)
                            .padding(
                                top = if (showHeader) 0.dp else 20.dp,
                                bottom = if (isShortWindow) 4.dp else 8.dp,
                            )
                    ) {
                        // Тело формы: скроллится внутри, не перетягивает саму шторку
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = fillMaxHeight)
                                .animateSheetViewport(enabled = animateImeResize && !fillMaxHeight)
                                .nestedScroll(nestedScrollConnection)
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(formItemSpacing)
                        ) {
                            CompositionLocalProvider(LocalAppFormSheetDismiss provides dismissSheet) {
                                content(clearAllFocus)
                            }
                        }

                        // Подвал шторки: кнопки с отступами
                        AppFormSheetFooter(
                            cancelButtonText = cancelButtonText,
                            primaryButtonText = primaryButtonText,
                            isPrimaryEnabled = isPrimaryEnabled,
                            onCancelClick = requestCancel,
                            onPrimaryClick = {
                                clearAllFocus()
                                val shouldDismiss = onPrimaryClick?.invoke() ?: true
                                if (shouldDismiss) {
                                    animateDismiss(null)
                                }
                            }
                        )
                    }

                    if (bottomKeyboardContent != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(contentDragGuard)
                        ) {
                            bottomKeyboardContent(clearAllFocus)
                        }
                    }
                }
            }

            if (overlayContent != null) {
                Box(modifier = Modifier.matchParentSize()) {
                    overlayContent()
                }
            }
        }

        if (showDiscardConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardConfirmDialog = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = stringResource(R.string.form_discard_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.form_discard_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showDiscardConfirmDialog = false }) {
                        Text(
                            text = stringResource(R.string.form_discard_stay),
                            color = MaterialTheme.appColors.primaryAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDiscardConfirmDialog = false
                            animateDismiss(null)
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.form_discard_confirm),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
            )
        }
    }
}
