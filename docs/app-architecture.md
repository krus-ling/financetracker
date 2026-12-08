# 🏛️ Общая архитектура приложения

Приложение **Finance Tracker** построено по принципам **Clean Architecture** с однонаправленным потоком данных (**UDF — Unidirectional Data Flow**) и разделением на 8 независимых Gradle-модулей.

---

## 📦 Модульная структура

Граф зависимостей модулей (все `:feature:*` модули горизонтально изолированы друг от друга и **не зависят** от `:core:database`):

```text
                       ┌────────────────────┐
                       │        :app        │ (Composite Root: FinanceApp, MainActivity, MainScaffold, Koin)
                       └──┬──────┬───────┬──┘
          ┌───────────────┘      │       └───────────────┐
          ▼                      ▼                       ▼
 ┌──────────────┐      ┌──────────────────┐     ┌──────────────────┐
 │:feature:home │      │:feature:analytics│     │ :feature:profile │
 └──────┬───────┘      └────────┬─────────┘     └────────┬─────────┘
        │                       │                        │
        └───────────┬───────────┴────────────┬───────────┘
                    ▼                        ▼
          ┌──────────────────┐     ┌──────────────────┐     ┌────────────────┐
          │   :core:uikit    │     │ :core:navigation │     │ :core:database │ (Room v11, DataStore)
          └────────┬─────────┘     └──────────────────┘     └───────┬────────┘
                   │                                                │
                   └────────────────────►┌──────────────┐◄──────────┘
                                         │ :core:model  │ (Pure Kotlin JVM: Models & Repo Interfaces)
                                         └──────────────┘
```

### Назначение модулей:
1. **`:core:model`** — чистая Kotlin JVM-библиотека без Android/Compose зависимостей: доменные модели (`Account`, `Category`, `Transaction`, `MonthlySummary`, `TransactionDayGroup`), enum-ы и интерфейсы 4 репозиториев (`AccountRepository`, `CategoryRepository`, `TransactionRepository`, `KeywordRepository`).
2. **`:core:navigation`** — типизированные `@Serializable` маршруты Navigation 3 (`ScreenKey.Home`, `ScreenKey.AccountDetail`, `ScreenKey.Categories`, `ScreenKey.Trash`).
3. **`:core:uikit`** — дизайн-система: Material 3 тема, `AppExtendedColors` (`MaterialTheme.appColors`), компоненты счетов, кнопок, инпутов, шторок, строк операций и утилит форматирования.
4. **`:core:database`** — локальное хранилище (Room 2.8, схема v11, `PRAGMA foreign_keys = ON`), скрытое за интерфейсами `:core:model` через `databaseModule` (+ подключённая зависимость Jetpack DataStore Preferences `1.3.0` для настроек в Итерации 7).
5. **`:feature:home`** — Главный экран, экран деталей счёта, `HomeViewModel`, шторки создания/редактирования счетов и операций, 7-стадийный `FastTransactionParser` и ONNX-эмбеддер `OnDeviceBertEmbedder`.
6. **`:feature:profile`** — экран Профиля, «Категории и бюджеты» (`CategoriesScreen` + `AddCategorySheet` / `EditCategorySheet`), «Корзина» (`TrashScreen` со счетами и операциями).
7. **`:feature:analytics`** — вкладка «Аналитика» (заглушка; в Итерации 7 получит собственный `AnalyticsViewModel` и Koin-модуль без раздувания `HomeViewModel`).
8. **`:app`** — точка входа: `FinanceApp` (инициализация Koin: `databaseModule`, `homeModule`), `MainActivity` (Edge-to-Edge), корневой оркестратор `MainScaffold`.

---

## 🔄 Поток данных (Unidirectional Data Flow)

Приложение использует реактивную модель на базе Kotlin Coroutines и `Flow`:

```text
┌──────────────────────────────────────┐   Flow<...>   ┌───────────────────────────┐
│ Room DB (v11) + SavedStateHandle     ├──────────────►│ Repositories / HomeVM     │
└──────────────────────────────────────┘               └─────────────┬─────────────┘
                                                                     │ combine(...)
                                                                     ▼
┌───────────────────────────┐  collectAsStateWithLifecycle ┌──────────────────────┐
│      Compose Screens      │◄─────────────────────────────┤    HomeViewModel     │
└─────────────┬─────────────┘                              │ StateFlow<UiState>   │
              │ UI Callbacks (CRUD, paging, visibility)    └──────────▲───────────┘
              └───────────────────────────────────────────────────────┘
```

1. **Реактивный источник истины:** изменения в Room автоматически триггерят `Flow`, а сессионное состояние скрытия баланса (`isBalanceHidden`) хранится в `SavedStateHandle` (переживает поворот экрана и process death, сбрасывается при закрытии приложения).
2. **Пагинация и фоновая группировка:** история операций подгружается страницами по 30 записей через `flatMapLatest` и `snapshotFlow`, а группировка по дням (`groupTransactionByDay`) выполняется на `Dispatchers.Default`.
3. **Безопасная подписка:** `HomeViewModel.uiState` использует `SharingStarted.WhileSubscribed(5_000)`, а экраны читают состояние строго через `collectAsStateWithLifecycle()`.
4. **Согласованность детального списка:** инкремент `_transactionRevision` происходит после завершения ACID-транзакции Room, что гарантирует актуальность списка операций на `AccountDetailScreen`.

---

## 🧭 Навигация и оркестрация (`MainScaffold`)

Корневой каркас [MainScaffold.kt](file:///d:/IT/kotlin/projects/finance_tracker/app/src/main/java/com/example/financetracker/navigation/MainScaffold.kt) разделён на Stateful (`MainScaffold`) и Stateless (`MainScaffoldContent`) части:

1. **Двухуровневая навигация:**
   - верхний уровень — `HorizontalPager` (3 вкладки `NavTab`: Главная, Аналитика, Профиль) с `BottomNavBar` и `BackHandler` на вкладках ≠ Главная;
   - детальные экраны — Navigation 3 (`rememberNavBackStack(ScreenKey.Home)` + `NavDisplay` + `NavigationTransitions`).
2. **Модальные шторки и цепочка создания счёта:**
   - в корне управляются `QuickAddTransactionSheet`, `EditTransactionSheet` и `AddAccountBottomSheet`;
   - при создании нового счёта из шторки добавления операции `MainScaffold` бесшовно переключает пользователя между `QuickAddTransactionSheet` и `AddAccountBottomSheet` с сохранением контекста.

---

## 📱 Адаптивность и Edge-to-Edge

1. Системные панели настроены прозрачными (Edge-to-Edge в `MainActivity`).
2. `innerPadding` из `Scaffold` пробрасывается напрямую в `contentPadding` у `LazyColumn`, чтобы списки прокручивались под `BottomNavBar` и FAB без перекрытия последних элементов.
