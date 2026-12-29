# 🏛️ Общая архитектура приложения

Приложение **Finance Tracker** построено по принципам **Clean Architecture** с однонаправленным потоком данных (**UDF — Unidirectional Data Flow**) и разделением на **8 независимых Gradle-модулей**.

---

## 📦 Модульная структура

Все `:feature:*` модули горизонтально изолированы друг от друга и **не зависят** от `:core:database`:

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
          │   :core:uikit    │     │ :core:navigation │     │ :core:database │ (Room v15, DataStore)
          └────────┬─────────┘     └──────────────────┘     └───────┬────────┘
                   │                                                │
                   └────────────────────►┌──────────────┐◄──────────┘
                                         │ :core:model  │ (Pure Kotlin JVM: Money, Models, Outcome, Repo Interfaces)
                                         └──────────────┘
```

### Назначение модулей
1. **`:core:model`** — чистая Kotlin JVM-библиотека без Android/Compose зависимостей: `@JvmInline value class Money`, доменные модели (`Account`, `Category`, `Transaction`, `AppSettings`, `MonthlySummary`, `TransactionDayGroup`), `Outcome` / типизированные ошибки и интерфейсы 6 репозиториев (`AccountRepository`, `CategoryRepository`, `TransactionRepository`, `KeywordRepository`, `FastInputHistoryRepository`, `AppSettingsRepository`).
2. **`:core:navigation`** — 9 типизированных `@Serializable` маршрутов Navigation 3 (`ScreenKey.Home`, `AccountDetail`, `Categories`, `Trash`, `Accounts`, `About`, `LegalDocument`, `Licenses`, `CategoryAnalytics`).
3. **`:core:uikit`** — дизайн-система One UI 9: Material 3 тема (`AppExtendedColors` через `MaterialTheme.appColors`), 52 собственные Lucide-иконки (`AppIcons`), `UserAvatar` (Coil 3), `ScrollEdgeFade`, `CollapsibleTopBar`, `AppFormBottomSheet`, `AmountCalculatorKeyboard`, `VoiceInputOverlay`, `UiError` + строковые ресурсы, `AmountFormatter`.
4. **`:core:database`** — Room 2.8 (**схема v15**, `PRAGMA foreign_keys = ON`, миграции `v7 → v15`) + Jetpack DataStore Preferences (`AppSettingsRepositoryImpl`, `FastInputHistoryRepositoryImpl`), скрытые за интерфейсами `:core:model` в `databaseModule`.
5. **`:feature:home`** — Главная (баланс, карусель счетов, поиск и фильтры истории), детали счёта, шторки счетов/операций/калькулятора/голоса, 7-стадийный `FastTransactionParser` + ONNX `OnDeviceBertEmbedder`.
   * ViewModel: `HomeViewModel`, `AccountDetailViewModel` (`homeModule`).
6. **`:feature:analytics`** — Аналитика (период, KPI-сводка, кольцевая диаграмма, лимиты), вкладка «Динамика» (масштабируемый график), детализация по категории.
   * ViewModel: `AnalyticsViewModel`, `CategoryAnalyticsViewModel` (`analyticsModule`).
7. **`:feature:profile`** — Профиль, локальное имя и аватар (`EditProfileSheet`, `AndroidUserAvatarStorage`), «Счета», «Категории» (свайп-вкладки, скрытие системных категорий), «Лимиты бюджета», «Корзина», экспорт `CSV`/`JSON`, «О приложении» (политика, условия, лицензии).
   * ViewModel: `ProfileViewModel`, `AccountsViewModel`, `CategoriesViewModel`, `MonthlyLimitsViewModel`, `TrashViewModel`, `DataExportViewModel` (`profileModule`).
8. **`:app`** — точка входа: `FinanceApp` (инициализирует 5 Koin-модулей: `databaseModule`, `homeModule`, `dispatchersModule`, `profileModule`, `analyticsModule`), `MainActivity` (Edge-to-Edge), корневой оркестратор `MainScaffold` / `MainTabsContent` и парящий `BottomNavBar`.

---

## 🔄 Поток данных (Unidirectional Data Flow)

```text
┌─────────────────────────────────────────────┐   Flow<...>   ┌───────────────────────────┐
│ Room DB (v15) + DataStore + SavedStateHandle├──────────────►│ Repositories / ViewModels │
└─────────────────────────────────────────────┘               └─────────────┬─────────────┘
                                                                            │ combine(...)
                                                                            ▼
┌────────────────────────────────┐ collectAsStateWithLifecycle ┌──────────────────────────┐
│        Compose Screens         │◄────────────────────────────┤   StateFlow<UiState>     │
└───────────────┬────────────────┘                             └──────────▲───────────────┘
                │ UI Callbacks (CRUD, paging, filters, settings)          │
                └─────────────────────────────────────────────────────────┘
```

* **Реактивные источники:** Room публикует изменения таблиц через `Flow`, пользовательские настройки (тема, скрытие баланса при запуске, режим кнопки `+`, имя и аватар) хранятся в DataStore, а сессионное скрытие баланса — в `SavedStateHandle` (`HomeViewModel`).
* **Фоновые вычисления:** все диспетчеры инжектируются через `dispatchersModule` (`named("io")` / `named("default")`); внутри `@Composable` нет `withContext`.
* **Типизированные ошибки:** ожидаемые ошибки бизнес-логики возвращаются через `Outcome<E, D>` и переводятся в `UiError` + `stringResource(...)` на уровне UI.
* **Безопасная подписка:** `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)` во ViewModel и `collectAsStateWithLifecycle()` в Compose.

---

## 🧭 Навигация и оркестрация (`MainScaffold` + `MainTabsContent`)

Корневой каркас [MainScaffold.kt](file:///d:/IT/kotlin/projects/finance_tracker/app/src/main/java/com/example/financetracker/navigation/MainScaffold.kt) разделён на Stateful (`MainScaffold`) и Stateless (`MainScaffoldContent`) части:

1. **Двухуровневая навигация:**
   * верхний уровень — `HorizontalPager` (4 вкладки `NavTab`: **Главная**, **Лимиты**, **Аналитика**, **Профиль**) и парящий `BottomNavBar`, который на Главной плавно разделяется на два островка с центральной кнопкой `+` (поддерживает короткое нажатие и long-press голос);
   * детальные экраны — Navigation 3 (`rememberNavBackStack(ScreenKey.Home)` + `NavDisplay` + `entryDecorators` для ViewModel на `NavEntry` + параллакс-переходы `NavigationTransitions` и разблокированный нативный Predictive Back).
2. **Общие шторки и уведомления:** в корне управляются `QuickAddTransactionSheet`, `EditTransactionSheet`, `AddAccountBottomSheet` и общий `SnackbarHost`.
3. **Эффекты краёв списка:** `TopEdgeFade` / `BottomEdgeFade` (`ScrollEdgeFade.kt`) с явными `colorStops` интерполируются между вкладками и синхронизированы с `CollapsibleTopBar`.

---

## 📱 Адаптивность и Edge-to-Edge

* Прозрачные системные бары (Edge-to-Edge в `MainActivity`), `innerPadding` пробрасывается в `contentPadding` списков.
* Модальные формы `AppFormBottomSheet` учитывают `WindowInsets.ime`, альбомную ориентацию, `animateImeResize` (плавное расширение компактных шторок) и `showHeader = false` (включает свайп за содержимое и верхний отступ).
