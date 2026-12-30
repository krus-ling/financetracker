# 🗄️ Слой данных и архитектура базы данных (`:core:database`)

Модуль `:core:database` отвечает за надёжное локальное хранение, реактивное чтение, транзакционную модификацию финансовых данных (Room / SQLite) и сохранение пользовательских настроек (Jetpack Preferences DataStore).

---

## 🏗️ Общая схема базы данных

База данных `finance_tracker.db` управляется классом [AppDatabase.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/database/src/main/java/com/example/financetracker/core/database/AppDatabase.kt) (актуальная версия схемы — **16**, история явных миграций `MIGRATION_7_8` → `MIGRATION_8_9` → `MIGRATION_9_10` → `MIGRATION_10_11` → `MIGRATION_11_12` → `MIGRATION_12_13` → `MIGRATION_13_14` → `MIGRATION_14_15` → `MIGRATION_15_16`).

```text
 ┌──────────────────────┐          ┌──────────────────────────────┐
 │       accounts       │ 1      * │         transactions         │
 ├──────────────────────┤◄─────────┼──────────────────────────────┤
 │ id (PK)              │          │ id (PK)                      │
 │ name                 │          │ accountId (FK, SET_NULL)     │────► accounts.id
 │ balance              │          │ targetAccountId (FK,SET_NULL)│────► accounts.id
 │ currency             │          │ categoryId (FK, SET_NULL)    │────► categories.id
 │ type (AccountType)   │          │ amount                       │
 │ colorHex             │          │ type (TransactionType)       │
 │ iconRes              │          │ dateTime                     │
 │ isDefault            │          │ note                         │
 │ isDeleted, deletedAt │          │ isDeleted, deletedAt         │
 └──────────┬───────────┘          │ accountNameSnapshot          │
            ▼ *                    │ targetAccountNameSnapshot    │
 ┌──────────────────────┐          └──────────────┬───────────────┘
 │   account_aliases    │                         │ *
 ├──────────────────────┤                         ▼ 1
 │ aliasStem (PK)       │          ┌──────────────────────────────┐
 │ accountId (PK, FK)   │          │          categories          │
 │ usageCount           │          ├──────────────────────────────┤
 │ lastUsedAt           │          │ id (PK)                      │
 └──────────────────────┘          │ name, type (CategoryType)    │
                                   │ iconRes, budgetLimit         │
 ┌──────────────────────┐          │ isSystem                     │
 │  category_keywords   │ *      1 └──────────────▲───────────────┘
 ├──────────────────────┤─────────────────────────┘
 │ keywordStem (PK)     │
 │ categoryId (PK, FK)  │
 │ usageCount           │
 │ lastUsedAt           │
 └──────────────────────┘
```

---

## 📋 Таблицы и Сущности (`entity/`)

### 1. `AccountEntity` (Таблица `accounts`)
- `id: Long` — первичный автоинкрементный ключ.
- `name: String` — наименование счёта («Основная карта», «Наличные»).
- `balance: Long` — текущий остаток на счёте в копейках (`INTEGER`, маппится в `Money` на границе `DatabaseMappers`).
- `currency: String` — валюта (по умолчанию `"RUB"`).
- `type: AccountType` — тип счёта (`CARD`, `CASH`, `SAVINGS` и др.).
- `colorHex: String` — устаревшее поле цвета оформления (сохранено в схеме ради совместимости и простой миграции `ADD COLUMN`).
- `iconRes: String?` — строковый идентификатор стиля иконки: `"ic_bank_<key>"` (полноцветный бейдж банка), `"<iconKey>|<BG_HEX>|<FG_HEX>"` (кастомная иконка из палитры) или `null` (дефолтный стиль по `AccountType`).
- `isDefault: Boolean` — счёт по умолчанию при быстром вводе и создании операций.
- `isDeleted: Boolean` / `deletedAt: Long?` — поля мягкого удаления (корзина счетов).

### 2. `CategoryEntity` (Таблица `categories`)
- `id: Long` — первичный автоинкрементный ключ.
- `name: String` — название категории («Продукты», «Кафе и рестораны», «Зарплата»).
- `type: CategoryType` — тип (`EXPENSE`, `INCOME`).
- `iconRes: String` — строковый ключ иконки или закодированный стиль `"<iconKey>|<BG_HEX>|<FG_HEX>"`.
- `budgetLimit: Long?` — опциональный месячный лимит расходов в копейках (`INTEGER`, маппится в `Money?`).
- `isSystem: Boolean` — защита предустановленных системных категорий от удаления и переименования.
- `isHidden: Boolean` — временное скрытие системной категории (кроме «Другое») из форм ввода, лимитов и счётчиков профиля при сохранении её в истории, аналитике и бэкапе (`MIGRATION_14_15`, `DEFAULT 0`).

### 3. `TransactionEntity` (Таблица `transactions`)
- `id: Long` — первичный автоинкрементный ключ.
- `accountId: Long?` — счёт списания/зачисления (внешний ключ к `accounts.id`, `onDelete = ForeignKey.SET_NULL`).
- `targetAccountId: Long?` — счёт зачисления для `TRANSFER` (внешний ключ к `accounts.id`, `onDelete = ForeignKey.SET_NULL`).
- `categoryId: Long?` — категория операции (внешний ключ к `categories.id`, `onDelete = ForeignKey.SET_NULL`).
- `amount: Long`, `type: TransactionType`, `dateTime: Long`, `note: String?` (сумма в копейках `INTEGER`, для агрегаций `SUM()` используется `MonthlySummaryTuple(income: Long, expense: Long)` с маппингом в `MonthlySummary(Money, Money)`).
- `isDeleted: Boolean` / `deletedAt: Long?` — разделение двух сценариев мягкого удаления:
  - `isDeleted = 1, deletedAt = NULL` — операция скрыта вместе с мягко удалённым счётом (баланс счёта не откатывался);
  - `isDeleted = 1, deletedAt != NULL` — операция удалена пользователем вручную в корзину (баланс счёта откачен).
- `accountNameSnapshot: String?` / `targetAccountNameSnapshot: String?` — снимки названий счетов, заполняемые перед физическим удалением счёта (`purgeAccount`), чтобы выжившие в истории операции сохраняли имя счёта.
- `categoryNameSnapshot: String?` / `categoryIconResSnapshot: String?` — снимки названия и ключа иконки категории, заполняемые атомарно перед удалением пользовательской категории (`CategoryRepositoryImpl.deleteCategory`), чтобы прошлые операции сохраняли исторический контекст.
- `MIGRATION_12_13` и `MIGRATION_13_14` — добавление полей снимков категорий; `MIGRATION_14_15` — добавление флага `isHidden` в `categories`; `MIGRATION_15_16` — составной индекс `index_transactions_isDeleted_dateTime` по колонкам `(isDeleted, dateTime)` для ускорения ленты, сводок и выборки за период.

### 4. `CategoryKeywordEntity` (`category_keywords`) и `AccountAliasEntity` (`account_aliases`)
- Таблицы самообучения быстрого ввода (`FastTransactionParser`).
- Хранят пару `(stem, entityId)` с `usageCount` и `lastUsedAt`, каскадно удаляются при удалении связанной категории или счёта (`ForeignKey.CASCADE`).

---

## 🔒 Внешние ключи, снимки и жизненный цикл в корзине

В `AppDatabase.Callback` при каждом открытии базы включается проверка внешних ключей:
```sql
PRAGMA foreign_keys = ON;
```

### Правила `ForeignKey.SET_NULL` и очистка счетов:
1. **`accountId` / `targetAccountId` → `accounts.id` (`onDelete = SET_NULL`):**
   При окончательном удалении счёта (`purgeAccount` / `purgeAllDeletedAccounts` в [AccountRepositoryImpl.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/database/src/main/java/com/example/financetracker/core/database/repository/AccountRepositoryImpl.kt)) сначала сохраняются `accountNameSnapshot` и `targetAccountNameSnapshot`, затем физически удаляются только операции, скрытые вместе со счётом (`isDeleted = 1 AND deletedAt IS NULL`), и только после этого удаляется сам счёт. Активные и вручную удалённые операции выживают в истории с обнулённым FK и снимком имени.
2. **`categoryId` → `categories.id` (`onDelete = SET_NULL`):**
   При удалении пользовательской категории (`CategoryRepositoryImpl.deleteCategory`) внутри `appDatabase.withTransaction` сначала сохраняются `categoryNameSnapshot` и `categoryIconResSnapshot` для всех её операций (включая корзину), затем выполняется физическое удаление категории. FK обнуляется в `NULL`, а UI отображает приглушённую исходную иконку и зачёркнутое имя.
3. **Восстановление операций из корзины:**
   Восстановление разрешено даже если связанный счёт в корзине или уже удалён навсегда: баланс живого счёта обновляется через `applyBalanceDelta`, а при `accountId == null` в переводе живой `targetAccountId` всё равно корректно пересчитывается.

---

## ⚡ Транзакционность и атомарность (ACID)

Все составные мутации в [TransactionRepositoryImpl.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/database/src/main/java/com/example/financetracker/core/database/repository/TransactionRepositoryImpl.kt) (`addTransaction`, `updateTransaction`, `deleteTransaction`, `restoreTransaction`), [AccountRepositoryImpl.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/database/src/main/java/com/example/financetracker/core/database/repository/AccountRepositoryImpl.kt) (`checkAndSeedDefaultAccount`, `createAccount`, `updateAccount`, `deleteAccount`, `restoreAccount`, `purgeAccount`, `purgeAllDeletedAccounts`) и [BackupRestoreRepositoryImpl.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/database/src/main/java/com/example/financetracker/core/database/repository/BackupRestoreRepositoryImpl.kt) (`restoreAll` — полная замена счетов, категорий и операций после валидации JSON-бэкапа с последующим обновлением `SeedPreferences` и настроек DataStore) обёрнуты в `appDatabase.withTransaction { ... }`.

В `AppDatabase` включён `exportSchema = true` (экспортируются `15.json`, `16.json`, проверка целостности выполняется в `AppDatabaseSchemaTest` и `AppDatabaseMigrationTest`), а `.fallbackToDestructiveMigration(...)` удалён.

> [!IMPORTANT]
> При любом сбое или отмене между обновлением счёта, сохранением снимка и изменением транзакций SQLite автоматически выполняет **ROLLBACK**, гарантируя согласованность балансов и флагов по умолчанию.

---

## ⚙️ Пользовательские настройки (Jetpack Preferences DataStore)

**Jetpack DataStore Preferences (`1.3.0`)** используется в двух репозиториях:
- **`AppSettingsRepositoryImpl`** (`AppSettings`):
  - `app_theme_mode` — тема оформления (`SYSTEM`, `LIGHT`, `DARK`);
  - `hide_balance_on_launch` — автоматическое скрытие баланса при запуске;
  - `quick_add_default_mode` — режим короткого нажатия на `+` (`MANUAL`, `FAST_TEXT`, `VOICE`);
  - `quick_add_long_press_voice` — запуск голосового ввода при удержании `+`;
  - `user_name` и `user_avatar_path` — локальное имя (до 32 символов) и путь к JPEG-аватару в `filesDir/avatars/`. Обновляются атомарно методом `updateUserProfile(name, avatarPath)`.
- **`FastInputHistoryRepositoryImpl`** — локальная история недавних фраз быстрого ввода.

Состояние скрытия баланса на время сессии намеренно хранится в `SavedStateHandle` (`HomeViewModel`), чтобы автоматически сбрасываться при полном закрытии приложения из недавних.

---

## 🔄 Инициализация и автопосев данных (Data Seeding)

При первом запуске `HomeViewModel` асинхронно проверяет пустоту таблиц через `AccountRepository.checkAndSeedDefaultAccount()` (создаёт «Основная карта» с `isDefault = true`) и `CategoryRepository.checkAndSeedDefaultCategories()` (засевает предустановленные категории расходов и доходов с `isSystem = true`).

---

## 💉 Внедрение зависимостей (Koin DI)

Модуль [DatabaseModule.kt](file:///d:/IT/kotlin/projects/finance_tracker/core/database/di/DatabaseModule.kt) регистрирует `AppDatabase`, `SeedPreferences`, 4 DAO и скрывает все реализации за доменными интерфейсами из `:core:model`:
- `AccountRepository` → `AccountRepositoryImpl`
- `TransactionRepository` → `TransactionRepositoryImpl`
- `CategoryRepository` → `CategoryRepositoryImpl`
- `KeywordRepository` → `KeywordRepositoryImpl`
- `FastInputHistoryRepository` → `FastInputHistoryRepositoryImpl`
- `AppSettingsRepository` → `AppSettingsRepositoryImpl`
