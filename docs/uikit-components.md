# 🎨 UI Kit и Дизайн-система (`:core:uikit`)

Модуль `:core:uikit` представляет собой независимую дизайн-систему приложения **Finance Tracker**.

---

## 🏛️ Архитектурные принципы

1. **Изоляция от бизнес-логики:** компоненты UI Kit зависят только от `:core:model` и не знают о Room, DataStore, Koin или `ViewModel`.
2. **Семантические токены темы:** в [Theme.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/uikit/src/main/java/com/example/financetracker/core/uikit/theme/Theme.kt) настроены светлая и тёмная схемы Material 3 (`error`, `errorContainer`, `secondaryContainer` для контраста кнопок в тёмной теме) и расширенные токены `MaterialTheme.appColors` (`AppExtendedColors`: `income`, `transfer`, `warn`, соответствующие `*Container`, а также `keyboardBackground` и `keyboardKey`) через `CompositionLocalProvider` — без ручных `isDark`-проверок в компонентах.
3. **Предсказуемость и Zero-Jank:**
   - Форматирование чисел вынесено в кэшируемый синглтон `AmountFormatter`.
   - Анимации сдвига работают на Layout-фазе (`Modifier.offset { IntOffset(...) }`), не перерисовывая дерево целиком.
   - Каждый публичный компонент снабжён `@Preview` для светлой и тёмной тем.

---

## 📦 Каталог компонентов (`components/`)

### 1. `account/` — Счета, балансы и статусные чипы
- **`AccountBalanceCard.kt`**: универсальная акцентная карточка общего баланса (используется на Главной). Поддерживает `trailingContent`, `subtitle`, доходы/расходы за период и флаг `isHidden: Boolean` для маскировки всех сумм.
- **`AccountDetailBalanceCard.kt`**: карточка баланса конкретного счёта (используется на детальном экране счёта и при просмотре удалённого счёта в шторке). Оформлена с радиальным Ambient Glow и мягкой цветной тенью в цвет акцента счёта (`accountStyle`), включает `AccountIcon` и опциональную сводку доходов/расходов за месяц.
- **`AccountCardItem.kt`**: компактная карточка счёта (160×100 dp) для карусели Главной и селектора в шторках; поддерживает `isSelected`, бейдж дефолтного счёта (`isDefault`), опциональный `accountStyle: AccountStyle?` и флаг `isBalanceHidden: Boolean`.
- **`AddAccountCardItem.kt`**: карточка-кнопка добавления нового счёта.
- **`AccountStyle.kt`**: реестр `AccountStyleRegistry` (20 брендовых иконок банков + 16 общих иконок счетов), поддерживает `encodeIconRes`, `getStyle`, `defaultIconKey` и автоматический фолбэк `accentColor` на цвет фона при белой иконке (`luminance() > 0.85f`).
- **`AccountLabel.kt`**: содержит `AccountLabel` и `TransferRouteTitle` — единое отображение счёта и маршрута перевода в трёх состояниях:
  - активный счёт — чистый текст;
  - счёт в корзине — янтарный мини-чип (`appColors.warnContainer` / `appColors.warn`) с иконкой корзины;
  - удалённый навсегда счёт (по `nameSnapshot`) — пунктирная обводка и зачёркнутое название.
- **`AccountTypeSelector.kt`** и **`AccountTypeUtils.kt`**: выбор и маппинг типов счетов (`AccountType` → иконка и подпись).
- **`AccountIcon.kt`**: круглая иконка счёта по `AccountStyle` или сохранённому `iconRes`. Банковские логотипы сохраняют фирменные цвета и получают тонкую обводку. Для обычных иконок используется `AppCircleIcon`.
- **`AccountIconPickerSection.kt`**: выбор иконки счёта во вкладках «Банки» и «Иконки». Сетки `2 × 5` листаются горизонтально, а панель обычных иконок позволяет выбирать пресеты и произвольные цвета.
- **`AccountActionButton.kt`**, **`DefaultAccountSwitchRow.kt`**, **`DeletedAccountBanner.kt`**: кнопки быстрых действий на экране счёта, переключатель «Счёт по умолчанию» и баннер удалённого счёта.

---

### 2. `button/` — Фирменные кнопки приложения
- **`AppButtons.kt`**:
  - `AppPrimaryButton`: акцентная кнопка (`appColors.brand` / `appColors.onBrand`), поддерживает опциональный `leadingIcon`.
  - `AppSecondaryButton`: вторичная кнопка на `secondaryContainer` / `onSecondaryContainer` (читаемый контраст в обеих темах), поддерживает `leadingIcon`.
  - `AppDangerButton`: семантическая кнопка разрушительных действий (`isFilled = true` → заливка `error`, `isFilled = false` → мягкий `errorContainer`).
  - `AppMiniActionButton`: компактная инлайн-кнопка подтверждения (`appColors.brand` / `appColors.onBrand`).

---

### 3. `avatar/`, `category/`, `color/`, `icon/`, `indicator/` — Аватар, иконки, палитры и индикаторы
- **`UserAvatar.kt`** (`avatar/`): круглая локальная аватарка пользователя на базе Coil 3 (`Box` с заглушкой под `AsyncImage`, `File`-обёртка локального пути, безопасное отображение в `@Preview`). Если фото не задано или недоступно — показывает первую заглавную букву имени (`codePointAt(0)`) на `primaryTint` / `primaryAccent`, а для пустого имени — иконку `AppIcons.Profile`.
- **`CategoryStyle.kt`** и **`CategoryIcon.kt`**: каталог из **64 векторных иконок** категорий с поддержкой кодирования пользовательских цветов в строку `"<iconKey>|<BG_HEX>|<FG_HEX>"`, плюс вертикальный **`CategoryIconChip.kt`** для выбора категории.
- **`EditCategoryLimitSheet.kt`** (`category/`): модальная шторка установки, редактирования и удаления месячного лимита категории поверх `AppFormBottomSheet` (используется в Аналитике и на экране «Месячные лимиты»).
- **`AppColorPickerDialog.kt`** (`color/`): нативный HSV-пикер произвольных цветов фона и иконки.
- **`AppIconStylePanel.kt`** (`color/`): общая сворачиваемая панель цветовых пресетов подложки и штриха иконки (используется и в категориях, и в счетах).
- **`AppCircleIcon.kt`** (`icon/`) и **`AppPagerIndicator.kt`** (`indicator/`): базовая круглая иконка (`@DrawableRes` / `Painter`) и индикатор страниц сетки/пейджера.
- **`AppIcons.kt`** (`icon/`): единый реестр из **52 системных Lucide-иконок** (`ic_ui_*.xml`, `24dp`, `strokeWidth="2"`, `round`, `autoMirrored` для направленных стрелок, включая `Camera`) и сетка размеров `AppIconSize` (`TopBar`/`NavBar` `24.dp`, `CardAction` `20.dp`, `Inline` `18.dp`). Полностью заменяет Material Icons.
- **`AppBudgetProgressBar.kt`** (`indicator/`): горизонтальная шкала прогресса месячного лимита (`6.dp`, `CircleShape`, без точки на `0%` и с защитой от `NaN`/`Infinity`) и хелпер цвета светофора `budgetLimitStatusColor`.

---

### 4. `input/` — Поля ввода и форматирование на лету
- **`AmountInputField.kt`** — поле суммы с группировкой разрядов. При `enableCalculator = true` показывает результат выражения или ошибку и сообщает об изменении фокуса через `onCalculatorFocusChanged`.
- **`AmountCalculatorKeyboard.kt`** — клавиатура для ввода суммы. `AnimatedAmountCalculatorKeyboard` плавно раскрывает и скрывает клавиатуру, обрабатывает нажатия через `AmountExpressionEvaluator` и передаёт выражение в `onExpressionChange`. Клавиша «=» вычисляет результат, галочка вызывает `onDone`.
- **`AppTextField.kt`**: стилизованное текстовое поле ввода.
- **`ThousandsSeparatorVisualTransformation.kt`**: двусторонний `OffsetMapping`, разделяющий тысячи пробелами при вводе без изменения исходного значения.
- **`DateTimePickerRow.kt`**: строка выбора даты/времени операции с относительными подписями («Сегодня», «Вчера», «Позавчера») на `java.time.LocalDate`.

---

### 5. `sheet/` — Базовые шторки ввода
- **`AppFormBottomSheet.kt`** и **`AppFormBottomSheetParts.kt`**: шаблон модальной шторки на Material 3 `ModalBottomSheet`:
  - свайп вниз переведён на `Modifier.draggable(Orientation.Vertical)` (`allowContentSheetDrag = false`) с синхронизацией затемнения окна (`FLAG_DIM_BEHIND` / `setDimAmount`) и высоты клавиатуры (`imeBottomPx`);
  - поддержка флага `hasUnsavedChanges` с диалогом подтверждения закрытия;
  - безопасный автофокус после завершения анимации открытия шторки;
  - параметр `animateImeResize` включает плавное раскрытие компактной формы при фокусе и изменении высоты клавиатуры. Кнопки остаются над клавиатурой. По умолчанию выключен, используется при создании и редактировании категорий;
  - поддержка слота встроенной клавиатуры (`bottomKeyboardContent`, `isBottomKeyboardVisible`) с перехватом кнопки «Назад» и сохранением фокуса при переключении с системного IME;
  - поддержка слота оверлея (`overlayContent`) поверх содержимого шторки без прокрутки с формой (используется для `VoiceInputOverlay`);
  - **единое правило `DragHandle`:** компактная ручка `AppFormSheetDragHandle` (`32 × 4 dp`) сохраняется в формах `AppFormBottomSheet` со свайпом за шапку (`allowContentSheetDrag = false`), а в компактных информационных и диалоговых шторках (`ProfileSheet`, `CategoryAnalyticsSheets`) используется `dragHandle = null`.

---

### 6. `text/` и `util/` — Типографика, суммы и утилиты
- **`AmountFormatter.kt`** (`util/`): высокопроизводительное кэшируемое форматирование валюты (пробелы между тысячами, скрытие `.00`).
- **`AmountExpressionEvaluator.kt`** (`util/`): вычислитель арифметических выражений сумм (`+ − × ÷` с приоритетом умножения и деления, `BigDecimal`, округление `HALF_UP` до копеек), обработка клавиш `CalculatorKey`, визуальное форматирование и расширение `String.evaluateToMoneyOrNull()`. Покрыт юнит-тестами (`AmountExpressionEvaluatorTest`).
- **`AmountText.kt`** (`text/`): семантический вывод суммы (`INCOME` → `+ `, `EXPENSE` → `− `, `TRANSFER` → `appColors.transfer`), поддерживает `isHidden: Boolean` (маска `"•••• $currencySymbol"` без утечки знака и разрядности).
- **`DateHeader.kt`** (`text/`): заголовок дня в ленте с чистым итогом за день и поддержкой `isAmountHidden: Boolean`.
- **`LayoutUtils.kt`** (`util/`): расчёт адаптивной ширины карточек (`rememberHalfWidth`).

---

### 7. `transaction/` — Элементы ленты операций
- **`AppSegmentedControl.kt`** (`AppSegmentedControl`): универсальный сегментированный переключатель со скользящей пружинной анимацией и опциональным `indicatorPosition: (() -> Float)?` для живой синхронизации с `HorizontalPager` без задержки `settledPage`.
- **`TransactionRowItem.kt`**: базовая двухколончатая строка операции с поддержкой `titleContent`, `trailingSubtitle`, nullable `onClick` и `isAmountHidden: Boolean`.
- **`TransactionListRow.kt`**: доменная обёртка над `TransactionRowItem` для всех лент приложения (`HomeScreen`, `AccountDetailScreen`, «Дежавю» в `AddAccountBottomSheet`, `DeletedAccountCard`, `DeletedTransactionCard`). Поддерживает 3 режима правой подписи через `TransactionTrailingMode`:
  - `ACCOUNT` — название или чип состояния счёта (или «Перевод»);
  - `TIME` — время операции (`HH:mm`);
  - `DATE` — короткая дата (`24 ноя`).

---

### 8. `state/` и `topbar/` — Пустые состояния и верхние панели
- **`AppEmptyStateCard.kt`** (`state/`): универсальная карточка пустого состояния поверх `AppCircleIcon` (настраиваемый `iconSize`, опциональная обводка `showBorder` и опциональная кнопка действия `AppSecondaryButton`).
- **`CollapsibleTopBar.kt`** (`topbar/`): верхняя панель с плавным переходом в плавающие круглые кнопки при скролле в Draw-фазе (`Modifier.drawBehind`). Поддерживает:
  - компактную верхнюю панель с автоскладыванием заголовка при скролле;
  - опциональный слот правых действий `actions` с плавающей круглой/капсульной подложкой (`drawRoundRect`);
  - общий хелпер `rememberTopBarCollapseFraction(listState)` и константу `CompactTopBarCollapseDistance = 18.dp`.

---

### 9. `voice/` — Минималистичный голосовой ввод
- **`VoiceInputModels.kt`**: иммутабельные модели `VoiceInputUiState`, `VoiceParsedChip` и `VoiceChipKind` без привязки к Android-сервисам.
- **`VoiceInputOverlay.kt`**, **`VoiceControlPill.kt`**, **`VoiceTranscriptBubble.kt`**: парящая панель голосового ввода с градиентным затемнением фона (тап отменяет запись), 11-полосным симметричным `Canvas`-эквалайзером и двойным ореолом микрофона в Draw-фазе, всплывающим облачком расшифровки (подсветка последнего слова, курсор в `drawBehind`, многострочный `FlowRow` живых чипов) и спокойным состоянием отсутствия доступа к микрофону.

---

### 10. `scroll/` — Градиенты у краёв списка

[`ScrollEdgeFade.kt`](../core/uikit/src/main/java/com/example/financetracker/core/uikit/components/scroll/ScrollEdgeFade.kt) содержит два зеркальных градиента на основе `MaterialTheme.colorScheme.background`. Размещайте их в `Box` поверх `LazyColumn` с обычным направлением прокрутки, под кнопками и панелями. Градиенты не перехватывают касания.

- `TopEdgeFade` и `BottomEdgeFade` принимают высоту слоя `height` и лямбду `alpha`. Градиент задан через явные `colorStops`: непрозрачность меняется от края к центру по ступеням `1 → 0,99 (32%) → 0,86 (52%) → 0,50 (72%) → 0,16 (88%) → 0`. Вынесены общие константы `StandardBottomEdgeFadeHeight = 96.dp` и `TopBarEdgeFadeExtraHeight = 52.dp`.
- `rememberTopEdgeFadeAlpha` усиливает верхний градиент с начала прокрутки. `rememberBottomEdgeFadeAlpha` ослабляет нижний при приближении к концу с учётом нижнего `contentPadding`. Если весь список помещается на экране, оба слоя прозрачны.
- `fadeDistance` задаёт расстояние прокрутки для перехода, по умолчанию `32.dp`. Читайте `State.value` внутри переданной лямбды, чтобы при прокрутке обновлялась только Draw-фаза (`drawBehind`) градиента.

```kotlin
val listState = rememberLazyListState()
val top = rememberTopEdgeFadeAlpha(listState)
val bottom = rememberBottomEdgeFadeAlpha(listState)

Box(Modifier.fillMaxSize()) {
    LazyColumn(state = listState) { /* элементы списка */ }
    TopEdgeFade({ top.value }, 64.dp, Modifier.align(Alignment.TopCenter))
    BottomEdgeFade({ bottom.value }, 64.dp, Modifier.align(Alignment.BottomCenter))
}
```

---

### 11. `card/`, `sheet/`, `calendar/` и `feedback/` — Виртуализация, шторки, календарь и снекбары (One UI 9)
- **`GroupedCardRow.kt`** (`card/`): обёртка строки для `itemsIndexed` внутри `LazyColumn` — сохраняет вид единой скруглённой карточки (`22.dp`) с одной внешней рамкой `1.dp` по периметру и внутренними разделителями без двойных линий.
- **`AppInfoBottomSheet.kt`** (`sheet/`): общая информационная шторка (`ModalBottomSheet`, `28.dp`) с закреплённым заголовком (`semantics { heading() }`), кнопкой закрытия, разделителем, опциональным `snackbarHostState` поверх шторки и прокручиваемым содержимым; переиспользуется в `ProfileSheet` и `CategoryDetailInfoSheet`.
- **`AppDatePickerSheet.kt`** (`calendar/`): нижние плавающие календари в стиле Samsung One UI 9 (`AppDatePickerSheet` для одной даты и `AppDateRangePickerSheet` для диапазона) — затемнение экрана включая статус-бар, `28.dp` карточка над системной панелью, `HorizontalPager` с переключением месяцев (`settledPage`, `key(isPickingYearMonth, minMonth, maxMonth)`, `pageSpacing = 20.dp`, `snapPositionalThreshold = 0.25f`, кэш 42 ячеек), фиксированная высота тела `308.dp`, быстрые чипы «Позавчера / Вчера / Сегодня», ограничение `maxDate = LocalDate.now()`, красные воскресенья и мягкая полоса диапазона.
- **`AppSnackbarHost.kt`** (`feedback/`): единая обёртка над `SnackbarHost` — плавающая капсула `22.dp` с фоном `surface`, тонкой рамкой в обеих темах и свайпом влево/вправо (`SwipeToDismissBox`), без фиолетовых и квадратных дефолтов M3.
