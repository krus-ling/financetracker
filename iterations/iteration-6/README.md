# 📦 Итерация 6: Полный CRUD операций, корзина операций и полировка шторок форм

## 🎯 Цели итерации

1. **Полный жизненный цикл операций (Transaction CRUD):** редактирование существующих операций (включая смену типа `Расход` ↔ `Доход` ↔ `Перевод` и счетов), мягкое удаление (soft-delete) в корзину, восстановление с защитой целостности и безвозвратное удаление с атомарным ACID-пересчётом балансов.
2. **Расширение корзины (`TrashScreen`):** поддержка двух вкладок («Счета» / «Операции») через `AppSegmentedControl`, отображение удалённых операций, подсказки при удалённом счёте и единый диалог окончательного удаления.
3. **Полировка `AppFormBottomSheet` и форм ввода:** стабильное поведение клавиатуры (IME), синхронизация затемнения фона со свайпом шторки, защита от случайной потери несохранённых изменений и переиспользование общих секций формы операций.

---

## 📋 Детализированный чеклист задач

### 1. Полировка `AppFormBottomSheet` и защита несохранённых изменений (`:core:uikit`, `:feature:home`, `:feature:profile`)
- [x] Ограничение перетаскивания шторки за контент (`allowContentSheetDrag = false`), флаг `hasUnsavedChanges` с диалогом подтверждения во всех формах, `fillMaxHeight` и компактные отступы футера.
- [x] Декомпозиция `AppFormBottomSheet.kt` на `AppFormBottomSheet.kt` + `AppFormBottomSheetParts.kt`, перевод жеста свайпа на `Modifier.draggable(Orientation.Vertical)` и синхронизация затемнения окна (`FLAG_DIM_BEHIND` + `window.setDimAmount`).
- [x] Устранение двойного IME-отступа, синхронизация `imeBottomPx` с трекером свайпа (`AppFormSheetDismissTracker`) и перенос `LocalFocusManager`/`LocalSoftwareKeyboardController` внутрь диалога шторки.

### 2. Слой данных, миграция Room `9 -> 10` и ACID-тесты (`:core:model`, `:core:database`)
- [x] Добавление `deletedAt: Long? = null` в `Transaction` и `TransactionEntity`, расширение контракта `TransactionRepository` (`updateTransaction`, `deleteTransaction`, `restoreTransaction`, `purgeTransaction`, `getDeletedTransactions`).
- [x] Инкремент версии схемы `AppDatabase` (`9 -> 10`), явная миграция `MIGRATION_9_10` (`ALTER TABLE transactions ADD COLUMN deletedAt INTEGER DEFAULT NULL`) и обновление запросов в `TransactionDao` с изоляцией ручного удаления (`deletedAt IS NOT NULL`) от скрытия при удалении счёта (`deletedAt IS NULL`).
- [x] Атомарная реализация пересчёта балансов в `TransactionRepositoryImpl` (`applyBalanceDelta`, `updateTransaction`, `deleteTransaction`, `restoreTransaction` с блокировкой восстановления при удалённом счёте, `purgeTransaction` без двойного отката баланса).
- [x] Покрытие сценариев пересчёта балансов и инвариантов soft-delete instrumented in-memory тестами Room (`TransactionRepositoryTest`).
- [x] Снимки названий удалённых счетов и миграция Room `10 -> 11` (`MIGRATION_10_11`): добавление `accountNameSnapshot` и `targetAccountNameSnapshot`, сохранение активных операций при `purgeAccount` (с физическим удалением только скрытых `isDeleted = 1 AND deletedAt IS NULL`), разрешение `restoreTransaction` для счетов в корзине/удалённых и фикс `applyBalanceDelta` для переводов с `accountId == null`.
- [x] Редизайн строк операций (стиль A-Smart): создание `AccountLabel` (чистый текст для активных счетов, янтарный мини-чип с иконкой корзины для архивных, пунктирный зачёркнутый чип для удалённых навсегда) и `TransferRouteTitle` с векторной стрелкой в `:core:uikit`; добавление слотов `titleContent` / `trailingSubtitle` в `TransactionRowItem`; перевод `HomeTransactionRow`, `AccountDetailScreen` (отображение времени `HH:mm` вместо дубля счёта) и `DeletedTransactionCard` на единую двухколончатую иерархию.

### 3. Редактирование операций и декомпозиция форм (`:feature:home`, `:app`)
- [x] Вынос переиспользуемых секций формы из `QuickAddTransactionSheet.kt` в пакет `feature/home/presentation/components/transaction/` (`TransactionFormSelectors.kt`, `TransactionFormInputs.kt`).
- [x] Создание `EditTransactionSheet` (`EditTransactionSheet.kt`): редактирование всех полей операции, отслеживание реальных изменений (`hasDataChanges` / `hasUnsavedChanges`), сброс правок, валидация удалённого счёта, диалог мягкого удаления и `@Preview`.
- [x] Проброс CRUD-методов и счётчика `transactionRevision` в `HomeUiState` / `HomeViewModel` / `AccountDetailScreen` (гарантированное обновление списка старых операций на экране счёта) и подключение клика по операции в `MainScaffold.kt` (заблокировано для счетов в корзине).

### 4. Вкладка «Операции» и декомпозиция корзины (`:feature:profile`, `:app`)
- [x] Добавление переключателя вкладок `AppSegmentedControl` («Счета» / «Операции» со счётчиками) и `SnackbarHost` для показа ошибок восстановления в `TrashScreen.kt`.
- [x] Декомпозиция экрана корзины в пакет `feature/profile/components/trash/` (`DeletedAccountCard`, `DeletedTransactionCard`, единый `PurgeConfirmDialog` с модификатором `internal`), вынос `TrashEmptyState` и добавление `@Preview` для всех компонентов.
- [x] Улучшение UI-темы, кнопок и UX корзины: расширение `Theme.kt` семантическими токенами (`error`/`errorContainer`, `secondaryContainer` для тёмной темы, `MaterialTheme.appColors` через `CompositionLocalProvider` без `isDark`-проверок), добавление `leadingIcon` в `AppPrimaryButton`/`AppSecondaryButton` и новой `AppDangerButton`; унификация всех лент и превью операций через `TransactionListRow` (`TransactionTrailingMode.ACCOUNT/TIME/DATE`) в `:core:uikit` (`HomeScreen`, `AccountDetailScreen`, «Дежавю» в `AddAccountBottomSheet`, `DeletedAccountCard` и `DeletedTransactionCard`); раскрывающиеся карточки корзины в едином стиле (`surfaceVariant`-инсеты, `TrashCardActionsRow`, клик по шапке без ripple) и массовая очистка активной вкладки корзины (`purgeAllDeletedAccounts` / `purgeAllDeletedTransactions`).

### 5. Финализация и закрытие хвостов итерации (`:core:model`, `:core:database`, `:core:uikit`, `:feature:home`, `:app`, `docs/`)
- [x] Обёртка составных операций `AccountRepositoryImpl` (`checkAndSeedDefaultAccount`, `createAccount`, `updateAccount`, `deleteAccount`, `restoreAccount`) в `appDatabase.withTransaction`.
- [x] Удаление неиспользуемой кнопки «Все операции» и мёртвого колбэка `onViewAllTransactions` с `HomeScreen` (до реализации экрана поиска и фильтров в Итерации 7).
- [x] Скрытие баланса и сумм операций на Главной и экране счёта («глазик»): хранение состояния в `SavedStateHandle` в `HomeViewModel` (переживает поворот экрана и process death, сбрасывается при закрытии приложения из недавних), поддержка `isHidden` / `isBalanceHidden` / `isAmountHidden` в `:core:uikit` (`AmountText`, `AccountBalanceCard`, `AccountCardItem`, `DateHeader`, `TransactionRowItem`, `TransactionListRow`), кнопка-глазик на `HomeScreen` и `AccountDetailScreen`, а также подключение `androidx.datastore:datastore-preferences` (`1.3.0`) с заделом под настройки Итерации 7.
- [x] Актуализация проектной документации (`README.md`, `PROJECT_STRUCTURE.md`, `docs/app-architecture.md`, `docs/database-architecture.md`, `docs/uikit-components.md`).

---

## 🛠 Технологические решения и архитектурные находки

1. **Изоляция двух видов soft-delete транзакций через `deletedAt`:** Операции, скрытые при удалении счёта (`deleteAccount(..., deleteTransactions = true)`), имеют `isDeleted = 1, deletedAt = NULL` (баланс счёта не откатывается). Операции, удалённые вручную (`deleteTransaction`), получают `isDeleted = 1, deletedAt = <timestamp>` (баланс счёта откатывается). Благодаря этому восстановление счёта не воскрешает вручную удалённые пользователем операции, а восстановление операции из корзины безопасно блокируется, пока её счёт не восстановлен.
2. **Предотвращение гонки при обновлении `AccountDetailScreen`:** Вместо синхронного рефреша сразу после клика «Сохранить», `HomeViewModel` инкрементирует `_transactionRevision` **после** завершения ACID-транзакции Room, а `AccountDetailScreen` подписывается на `transactionRefreshKey` — это гарантирует свежесть списка даже при редактировании старых операций вне окна `recentTransaction`.
3. **Группировка компонентов по экрану и инкапсуляция через `internal`:** Все вспомогательные компоненты корзины собраны в `feature/profile/components/trash/` и помечены `internal`, чтобы публичным API модуля `:feature:profile` для `:app` оставались только точки входа экранов.
