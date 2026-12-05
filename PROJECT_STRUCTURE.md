# Finance Tracker – Project Structure Overview

This document provides an overview of the **Finance Tracker** Android application source tree and module responsibilities across the 8 Gradle modules.

---

## 1. High-Level Layout

```text
finance_tracker/                     # Root of the repository
├─ .gitignore                       # Git ignore rules
├─ README.md                        # Project description & roadmap
├─ PROJECT_STRUCTURE.md             # Architecture & module map
├─ settings.gradle.kts              # Gradle settings – registers all 8 modules
├─ build.gradle.kts                 # Top-level Gradle script (plugins, repositories)
├─ docs/                            # Technical architecture & UI Kit documentation
├─ iterations/                      # Iteration checklists and reports (iteration-1..6)
├─ gradle/                          # Gradle wrapper & version catalog
│   ├─ libs.versions.toml           # Version catalog for dependencies
│   └─ wrapper/                     # Gradle wrapper binaries
├─ app/                             # Application root module (composite root / APK assembler)
│   ├─ build.gradle.kts
│   └─ src/main/java/com/example/financetracker/
│       ├─ FinanceApp.kt            # Application class – Koin start-up (databaseModule, homeModule)
│       ├─ MainActivity.kt          # Host activity – edge-to-edge Compose host
│       └─ navigation/
│           ├─ MainScaffold.kt      # Root Scaffold orchestrator (HorizontalPager, NavDisplay, BottomSheets)
│           ├─ BottomNavBar.kt      # Material 3 Bottom Navigation Bar
│           ├─ NavigationTransitions.kt # NavDisplay push/pop/predictive-back transition specs
│           └─ NavTab.kt            # Enum of root tabs (HOME, ANALYTICS, PROFILE)
├─ core/                            # Shared lower-level foundation modules
│   ├─ navigation/                  # Navigation contracts & typed route keys
│   │   └─ src/main/java/com/example/financetracker/core/navigation/
│   │       └─ ScreenKey.kt         # Sealed interface ScreenKey (Home, AccountDetail, Categories, Trash)
│   ├─ model/                       # Pure Kotlin JVM domain entities & repository interfaces
│   │   └─ src/main/java/com/example/financetracker/core/model/
│   │       ├─ Account.kt, AccountType.kt
│   │       ├─ Category.kt, CategoryType.kt
│   │       ├─ Transaction.kt, TransactionType.kt
│   │       ├─ MonthlySummary.kt, TransactionDayGroup.kt
│   │       └─ repository/          # AccountRepository, CategoryRepository, TransactionRepository, KeywordRepository, UserPreferencesRepository
│   ├─ database/                    # Room (v11) & Jetpack DataStore implementation
│   │   └─ src/main/java/com/example/financetracker/core/database/
│   │       ├─ AppDatabase.kt       # Room database (v11, migrations 7->8->9->10->11, PRAGMA foreign_keys = ON)
│   │       ├─ converters/          # TypeConverters (AccountType, CategoryType, TransactionType)
│   │       ├─ dao/                 # AccountDao, CategoryDao, TransactionDao, KeywordDao
│   │       ├─ entity/              # AccountEntity, CategoryEntity, TransactionEntity, CategoryKeywordEntity, AccountAliasEntity
│   │       ├─ mapper/              # DatabaseMappers (Domain <-> Entity)
│   │       ├─ repository/          # AccountRepositoryImpl, CategoryRepositoryImpl, TransactionRepositoryImpl, KeywordRepositoryImpl, UserPreferencesRepositoryImpl
│   │       └─ di/DatabaseModule.kt # Koin module for Room DAOs, DataStore & Repositories
│   └─ uikit/                       # Reusable UI design system & components
│       └─ src/main/java/com/example/financetracker/core/uikit/
│           ├─ components/
│           │   ├─ account/         # AccountBalanceCard, AccountCardItem, AddAccountCardItem, AccountLabel, TransferRouteTitle, AccountTypeSelector, DefaultAccountSwitchRow, DeletedAccountBanner, AccountActionButton
│           │   ├─ button/          # AppButtons (AppPrimaryButton, AppSecondaryButton, AppDangerButton, AppMiniActionButton)
│           │   ├─ category/        # CategoryIcon, CategoryIconChip, CategoryStyle (64 icons + custom HEX)
│           │   ├─ color/           # AppColorPickerDialog (HSV picker)
│           │   ├─ icon/            # AppCircleIcon
│           │   ├─ indicator/       # AppPagerIndicator
│           │   ├─ input/           # AmountInputField, AppTextField, DateTimePickerRow, ThousandsSeparatorVisualTransformation
│           │   ├─ sheet/           # AppFormBottomSheet, AppFormBottomSheetParts
│           │   ├─ text/            # AmountText, DateHeader
│           │   └─ transaction/     # AppSegmentedControl, TransactionRowItem, TransactionListRow
│           ├─ theme/               # Color, Theme (AppExtendedColors via MaterialTheme.appColors), Type
│           └─ util/                # AmountFormatter, AmountVisualTransformation, LayoutUtils
└─ feature/                         # Horizontally-isolated feature modules (compiled in parallel)
    ├─ home/                        # Home tab – dashboard, accounts carousel, transactions, smart fast input
    │   └─ src/main/java/com/example/financetracker/feature/home/
    │       ├─ data/ai/             # OnDeviceBertEmbedder (ONNX), WordPieceTokenizer
    │       ├─ di/HomeModule.kt
    │       ├─ domain/              # FastTransactionParser (7-stage NLP pipeline), extractors, matchers, RussianStemmer
    │       ├─ presentation/        # HomeScreen, AccountDetailScreen, HomeViewModel, HomeUiState
    │       │   └─ components/      # HomeComponents, HomeHeader, TransactionDayGroupView, fastinput/, transaction/, sheet/ (QuickAddTransaction, EditTransaction, AddAccount, EditAccount)
    │       └─ util/                # DateTimeUtils, TransactionGrouper, DamerauLevenshtein
    ├─ analytics/                   # Analytics tab (placeholder screen; full implementation planned for Iteration 7)
    │   └─ src/main/java/com/example/financetracker/feature/analytics/
    │       └─ AnalyticsScreen.kt
    └─ profile/                     # Profile tab – settings entry points, Categories & Trash
        └─ src/main/java/com/example/financetracker/feature/profile/
            ├─ ProfileScreen.kt
            ├─ CategoriesScreen.kt
            ├─ TrashScreen.kt
            └─ components/          # ProfileItemCard, category/, sheet/ (AddCategory, EditCategory), trash/ (DeletedAccountCard, DeletedTransactionCard, PurgeConfirmDialog, TrashCardActionsRow)
```

---

## 2. Architecture & Module Dependency Graph

The project follows a clean **3-layer horizontal modular architecture**. All feature modules (`:feature:*`) are completely decoupled from each other and from `:core:database`, allowing **100% parallel Gradle compilation**.

```mermaid
graph TD
    subgraph Layer 1: Application (Composite Root)
        APP[":app<br>(MainActivity, FinanceApp, MainScaffold)"]
    end

    subgraph Layer 2: Feature Layer (Compiled in Parallel)
        F_HOME[":feature:home<br>(Dashboard, Accounts, Fast Input, ViewModel)"]
        F_ANALYTICS[":feature:analytics<br>(Placeholder -> Iteration 7)"]
        F_PROFILE[":feature:profile<br>(Profile, Categories, Trash)"]
    end

    subgraph Layer 3: Core Foundation
        C_NAV[":core:navigation<br>(ScreenKey contracts)"]
        C_UIKIT[":core:uikit<br>(Theme, Design System)"]
        C_MODEL[":core:model<br>(Pure Kotlin Domain & Repo Interfaces)"]
        C_DB[":core:database<br>(Room DB v11, DataStore, Repo Impls)"]
    end

    APP --> F_HOME
    APP --> F_ANALYTICS
    APP --> F_PROFILE
    APP --> C_DB
    APP --> C_UIKIT
    APP --> C_MODEL
    APP --> C_NAV

    F_HOME --> C_NAV
    F_HOME --> C_UIKIT
    F_HOME --> C_MODEL

    F_ANALYTICS --> C_NAV
    F_ANALYTICS --> C_UIKIT
    F_ANALYTICS --> C_MODEL

    F_PROFILE --> C_NAV
    F_PROFILE --> C_UIKIT
    F_PROFILE --> C_MODEL

    C_DB --> C_MODEL
    C_UIKIT --> C_MODEL
```

---

## 3. Core Modules

### 3.1 `:core:navigation`
*Provides typed Navigation 3 routes/keys without depending on heavy UI libraries.*
- `ScreenKey.kt`: `@Serializable sealed interface ScreenKey : NavKey` defining destinations:
  - `ScreenKey.Home`
  - `ScreenKey.AccountDetail(val accountId: String)`
  - `ScreenKey.Categories`
  - `ScreenKey.Trash`

### 3.2 `:core:model`
*Pure Kotlin JVM library holding domain models and repository interfaces.*
- Domain models & enums: `Account`, `AccountType`, `Category`, `CategoryType`, `Transaction`, `TransactionType`, `MonthlySummary`, `TransactionDayGroup`.
- Repository interfaces: `AccountRepository`, `CategoryRepository`, `TransactionRepository`, `KeywordRepository`, `UserPreferencesRepository`.
- No Android SDK, Room, or Compose dependencies — compiles in milliseconds.

### 3.3 `:core:database`
*Room and Jetpack DataStore implementation of the persistence layer.*
- Room database `AppDatabase` (**schema version 11**), 5 entities, 4 DAOs with Kotlin Coroutines `Flow`.
- `UserPreferencesRepositoryImpl` backed by Jetpack Preferences DataStore (`1.3.0`) for persistent user preferences (`is_balance_hidden`).
- Implements domain repository interfaces (`AccountRepositoryImpl`, `CategoryRepositoryImpl`, `TransactionRepositoryImpl`, `KeywordRepositoryImpl`, `UserPreferencesRepositoryImpl`) bound via `databaseModule`.

### 3.4 `:core:uikit`
*Design system and shared stateless UI widgets.*
- `theme/`: `Theme.kt` (Material 3 Light/Dark schemes + `AppExtendedColors` via `MaterialTheme.appColors`), `Color.kt`, `Type.kt`.
- `components/`: Account cards & labels (`AccountBalanceCard`, `AccountCardItem`, `AccountLabel`, `TransferRouteTitle`), semantic buttons (`AppPrimaryButton`, `AppSecondaryButton`, `AppDangerButton`), 64 category icons & HSV color picker, formatted amount texts (`AmountText`, `DateHeader` with `isHidden` masking), `AppFormBottomSheet`, `TransactionListRow`.
- `util/`: `AmountFormatter.kt`, `AmountVisualTransformation.kt`, `LayoutUtils.kt`.

---

## 4. Feature Modules

Features are strictly isolated horizontally and do **not** depend on each other or on `:core:database`.

### 4.1 `:feature:home`
- `HomeScreen.kt`: Dashboard with hideable total balance card, accounts carousel, and paginated daily transaction feed.
- `AccountDetailScreen.kt`: Account balance card (default/trash badges), action buttons, monthly summary, paginated account operations, editing and soft-deletion.
- `HomeViewModel.kt`: Orchestrates reactive `HomeUiState` across repositories, pagination, ONNX warm-up, and DataStore balance visibility.
- `domain/` & `data/ai/`: 7-stage offline `FastTransactionParser`, `RussianStemmer`, adaptive keyword/alias matchers, and ONNX `OnDeviceBertEmbedder` (`rubert-mini-retriever`).
- `components/sheet/`: `QuickAddTransactionSheet`, `EditTransactionSheet`, `AddAccount` (with DejaVu deleted-account recovery), `EditAccountBottomSheet`.

### 4.2 `:feature:analytics`
- `AnalyticsScreen.kt`: Placeholder screen for the Analytics tab; interactive charts and category/budget analytics will be built here in Iteration 7 with its own `AnalyticsViewModel`.

### 4.3 `:feature:profile`
- `ProfileScreen.kt`: Profile tab with entry points to `CategoriesScreen` and `TrashScreen`.
- `CategoriesScreen.kt`: Expense/Income category management with `AddCategorySheet` and `EditCategorySheet` (64 icons, custom HSV colors, monthly budget limits).
- `TrashScreen.kt`: Two-tab Trash (`AppSegmentedControl` for Accounts & Transactions), collapsible `DeletedAccountCard` and `DeletedTransactionCard`, restore with error Snackbar feedback, single & bulk purge with `PurgeConfirmDialog`.

---

## 5. Application Module (`:app`)

- **`MainActivity.kt`**: Configures edge-to-edge display and hosts `MainScaffold`.
- **`FinanceApp.kt`**: `Application` class, initializes Koin DI (`databaseModule`, `homeModule`).
- **`navigation/MainScaffold.kt`**: Root orchestrator:
  - Hosts `HorizontalPager` with 3 tabs (`NavTab`) and `BottomNavBar`.
  - Hosts Navigation 3 `NavDisplay` (`NavigationTransitions`) for detailed screens (`AccountDetail`, `Categories`, `Trash`).
  - Coordinates modal bottom sheets (`QuickAddTransactionSheet`, `AddAccount`, `EditTransactionSheet`).
- **`navigation/BottomNavBar.kt`**: Material 3 bottom navigation bar.

---

## 6. How Features Interact (Decoupled Pattern)

Feature modules never import each other. Their coordination is accomplished through:
1. **Shared Reactive Data (Single Source of Truth):**
   When `:feature:home` modifies accounts, categories, or transactions via repository contracts, Room emits updates over `Flow` automatically to every screen observing those repositories.
2. **Navigation via Route Keys & Host Orchestration:**
   When `:feature:profile` needs to open Categories or Trash, it invokes a navigation callback (`onOpenCategories`, `onOpenTrash`). The root `:app` module receives it and pushes `ScreenKey.Categories` or `ScreenKey.Trash` onto the Navigation 3 back stack.
