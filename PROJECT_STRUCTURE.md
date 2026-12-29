# Finance Tracker – Project Structure Overview

This document provides an overview of the **Finance Tracker** Android application source tree and module responsibilities across the **8 Gradle modules** (Iteration 7, `0.7.0-beta.1`, Room schema **v15**).

---

## 1. High-Level Layout

```text
finance_tracker/                     # Root of the repository
├─ .gitignore                       # Git ignore rules
├─ README.md                        # Product presentation & links for developers
├─ PROJECT_STRUCTURE.md             # Architecture & module map
├─ settings.gradle.kts              # Gradle settings – registers all 8 modules
├─ build.gradle.kts                 # Top-level Gradle script (plugins, repositories)
├─ docs/                            # Technical guides, architecture, UI Kit & consolidated audits
│   ├─ README.md                    # Documentation index
│   ├─ development.md               # Tech stack, roadmap, build/test & Git workflow
│   ├─ audit-summary.md             # Prioritized audit summary (P0–P3) & 5-wave plan
│   ├─ app-architecture.md          # Modules, UDF, navigation & DI overview
│   ├─ database-architecture.md     # Room v15 schema, migrations & DataStore settings
│   ├─ uikit-components.md          # Design system component catalog
│   └─ fast-input-nlp-architecture.md
├─ iterations/                      # Iteration checklists and reports (iteration-1..7)
├─ gradle/                          # Gradle wrapper & version catalog (libs.versions.toml)
├─ app/                             # Application root module (composite root / APK assembler)
│   └─ src/main/java/com/example/financetracker/
│       ├─ FinanceApp.kt            # Application class – Koin start-up (5 modules)
│       ├─ MainActivity.kt          # Host activity – edge-to-edge Compose host
│       ├─ di/DispatchersModule.kt  # named("io") and named("default") dispatchers
│       └─ navigation/
│           ├─ MainScaffold.kt      # Root Scaffold orchestrator (NavDisplay, sheets, SnackbarHost)
│           ├─ MainTabsContent.kt   # HorizontalPager (4 tabs) + edge fades
│           ├─ BottomNavBar.kt      # Floating splitting bottom bar with central "+" / voice long-press
│           ├─ NavigationTransitions.kt # NavDisplay push/pop/predictive-back transition specs
│           └─ NavTab.kt            # HOME, LIMITS, ANALYTICS, PROFILE
├─ core/                            # Shared lower-level foundation modules
│   ├─ navigation/                  # ScreenKey.kt (9 @Serializable NavKey routes)
│   ├─ model/                       # Pure Kotlin JVM: Money, domain models, AppSettings, Outcome/errors, 6 repo interfaces
│   ├─ database/                    # Room (v15, migrations 7->15), DAOs, DataStore repositories, databaseModule
│   └─ uikit/                       # One UI 9 design system, 52 Lucide AppIcons, UserAvatar (Coil 3), ScrollEdgeFade, sheets
└─ feature/                         # Horizontally-isolated feature modules (compiled in parallel)
    ├─ home/                        # HomeScreen, AccountDetailScreen, history search/filters, calculator, voice, NLP + ONNX
    ├─ analytics/                   # AnalyticsScreen, Dynamics tab, CategoryAnalyticsScreen
    └─ profile/                     # ProfileScreen, EditProfileSheet, AccountsScreen, CategoriesScreen, MonthlyLimitsScreen, TrashScreen, Export CSV/JSON, About/Legal/Licenses
```

---

## 2. Architecture & Module Dependency Graph

The project follows a clean **3-layer horizontal modular architecture**. All feature modules (`:feature:*`) are completely decoupled from each other and from `:core:database`, allowing parallel Gradle compilation.

```mermaid
graph TD
    subgraph Layer 1: Application (Composite Root)
        APP[":app<br>(MainActivity, FinanceApp, MainScaffold, MainTabsContent)"]
    end

    subgraph Layer 2: Feature Layer (Compiled in Parallel)
        F_HOME[":feature:home<br>(Home, AccountDetail, Search, Fast Input)"]
        F_ANALYTICS[":feature:analytics<br>(Analytics, Dynamics, CategoryDetail)"]
        F_PROFILE[":feature:profile<br>(Profile, Accounts, Categories, Limits, Trash, Export, About)"]
    end

    subgraph Layer 3: Core Foundation
        C_NAV[":core:navigation<br>(9 ScreenKey contracts)"]
        C_UIKIT[":core:uikit<br>(One UI 9 Theme, AppIcons, UserAvatar, Sheets)"]
        C_MODEL[":core:model<br>(Pure Kotlin Money, Models, Outcome, Repo Interfaces)"]
        C_DB[":core:database<br>(Room DB v15, DataStore, Repo Impls)"]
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
- `ScreenKey.kt`: `@Serializable sealed interface ScreenKey : NavKey` with 9 destinations:
  - `Home`, `AccountDetail(accountId)`, `Categories`, `Trash`, `Accounts`, `About`, `LegalDocument(documentTypeName)`, `Licenses`, `CategoryAnalytics(categoryId, periodTypeName, startEpochDay, endEpochDay)`.

### 3.2 `:core:model`
*Pure Kotlin JVM library — zero Android/Compose dependencies.*
- `@JvmInline value class Money(val minorUnits: Long)` + `sumOfMoney`.
- Domain models & enums: `Account`, `AccountType`, `Category` (incl. `isHidden`, `isSystemOther`, `canBeHidden`), `CategoryType`, `Transaction`, `TransactionType`, `MonthlySummary`, `TransactionDayGroup`, `AppSettings`, `AppThemeMode`, `QuickAddDefaultMode`.
- Typed results & errors: `Outcome<E, D>`, `TransactionError`.
- 6 repository interfaces: `AccountRepository`, `CategoryRepository`, `TransactionRepository`, `KeywordRepository`, `FastInputHistoryRepository`, `AppSettingsRepository`.

### 3.3 `:core:database`
- Room database `AppDatabase` (**schema v15**, explicit migrations `7 → 8 → ... → 15`, `PRAGMA foreign_keys = ON`), 5 entities, 4 DAOs.
- Jetpack DataStore Preferences (`1.3.0`) for `AppSettingsRepositoryImpl` and `FastInputHistoryRepositoryImpl`.
- Bound via `databaseModule`.

### 3.4 `:core:uikit`
- Theme: Material 3 Light/Dark One UI 9 palette + `AppExtendedColors` (`MaterialTheme.appColors`).
- Key packages under `components/`: `account/`, `avatar/` (`UserAvatar` on Coil 3), `button/`, `category/` (64 icons + HSV picker), `color/`, `icon/` (`AppIcons` — 52 Lucide vector icons, no Material Icons Extended), `indicator/`, `input/` (`AmountCalculatorKeyboard`, `AppTextField`), `scroll/` (`ScrollEdgeFade`), `selector/` (`AppSegmentedControl`), `sheet/` (`AppFormBottomSheet`), `state/`, `text/`, `topbar/` (`CollapsibleTopBar`), `transaction/`, `voice/` (`VoiceInputOverlay`).
- `error/`: `UiError` + `@StringRes` mapping.

---

## 4. Feature Modules

### 4.1 `:feature:home` (`homeModule`)
- ViewModels: `HomeViewModel`, `AccountDetailViewModel`.
- Screens & flows: `HomeScreen` (profile header with `UserAvatar`, hideable balance card with month pill, accounts carousel, search & multi-criteria history filter), `AccountDetailScreen`, `QuickAddTransactionSheet` (manual / fast text / voice), `EditTransactionSheet`, `AddAccountBottomSheet` (incl. trash recovery), `EditAccountBottomSheet`.
- Domain & AI: `FastTransactionParser` (7-stage pipeline), `TransactionHistoryFilterEngine`, `OnDeviceBertEmbedder` (ONNX Runtime `rubert-mini-retriever`).

### 4.2 `:feature:analytics` (`analyticsModule`)
- ViewModels: `AnalyticsViewModel`, `CategoryAnalyticsViewModel`.
- Screens & flows: `AnalyticsScreen` (period selector, KPI summary, interactive donut chart, category breakdown, budget limits, scalable **Dynamics** tab), `CategoryAnalyticsScreen`.

### 4.3 `:feature:profile` (`profileModule`)
- ViewModels: `ProfileViewModel`, `AccountsViewModel`, `CategoriesViewModel`, `MonthlyLimitsViewModel`, `TrashViewModel`, `DataExportViewModel`.
- Screens & flows: `ProfileScreen` + `EditProfileSheet` (local name & Photo Picker avatar via `AndroidUserAvatarStorage`), `AccountsScreen`, `CategoriesScreen` (swipe tabs, grouping, hiding system categories), `MonthlyLimitsScreen`, `TrashScreen`, `ExportDataSheet` (CSV & JSON v1 via SAF), `AboutScreen`, `LegalDocumentScreen`, `LicensesScreen`.

---

## 5. Application Module (`:app`)

- `MainActivity.kt` — edge-to-edge host for `MainScaffold`.
- `FinanceApp.kt` — starts Koin with `databaseModule`, `homeModule`, `dispatchersModule`, `profileModule`, `analyticsModule`.
- `navigation/MainScaffold.kt` — Navigation 3 `NavDisplay` + `entryDecorators`, modal bottom sheets, global `SnackbarHost`.
- `navigation/MainTabsContent.kt` — `HorizontalPager` for 4 `NavTab` tabs (`HOME`, `LIMITS`, `ANALYTICS`, `PROFILE`) + interpolated `TopEdgeFade` / `BottomEdgeFade`.
- `navigation/BottomNavBar.kt` — floating splitting pill bar with animated indicator and central `+` / voice long-press button.
