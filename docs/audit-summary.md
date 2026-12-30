# 📋 Сводный отчёт по аудитам и план доработок

Единый актуальный трекер всех оставшихся проблем по безопасности, надёжности данных, производительности, доступности, UX и консистентности UI. Обобщён по результатам проверок (аудит безопасности, аудит производительности и UX/One UI 9, архитектурный аудит, UX/UI-бэклог Этапов 1–5) с повторной сверкой по коду ветки `iter-7` (`0f373fd`).

---

## 1. Что уже закрыто в Итерации 7

Ниже задачи, которые **уже реализованы и влиты в `iter-7`** — их больше не нужно держать в очереди:

* **Архитектура и качество кода:**
  * `A1` — денежные суммы переведены с `Double` на `@JvmInline value class Money(val minorUnits: Long)` + Room `MIGRATION_11_12`.
  * `A2` / `A3` — типизированные ошибки `Outcome<TransactionError, T>` и `UiError` + `stringResource(...)`, утечка `throwable.localizedMessage` устранена.
  * `A4` — DI диспетчеров (`dispatchersModule`), инъекция во все ViewModel и `OnDeviceBertEmbedder`, удалены `withContext` из Composable.
  * `A5` — выделены 10 независимых ViewModel по фичам (`Home`, `AccountDetail`, `Analytics`, `CategoryAnalytics`, `Profile`, `Accounts`, `Categories`, `MonthlyLimits`, `Trash`, `DataExport`), подключены `entryDecorators` Navigation 3.
  * `A6` — декомпозированы топ-3 файла-гиганта (`AddAccountBottomSheet`, `AccountDetailScreen`, `QuickAddTransactionSheet`).
  * `A7` — базовое покрытие JVM unit-тестами на ViewModel, `Money`, `AmountFormatter`, парсер, экспорт и Room-тесты.
  * `A8` — документация синхронизирована с кодом и `libs.versions.toml` (обновлено в этом коммите).
  * `A9` (цвета) — единая палитра One UI 9 через `MaterialTheme.colorScheme` и `MaterialTheme.appColors`.
* **Производительность:**
  * `P1` — прямое чтение `listState.layoutInfo.viewportEndOffset - viewportStartOffset` в теле `HomeScreenContent` удалено (PR #44); оставшиеся чтения `listState.layoutInfo` в `HomeScreen.kt` находятся внутри `derivedStateOf` (подгрузка) и `LaunchedEffect` (однократный автоскролл поиска).
* **UX/UI-бэклог (Этапы 1–5):**
  * Закрыты **все 18/18 задач** (PR #44–#49): палитра One UI 9, 52 собственные Lucide-иконки (`AppIcons`) и удаление `material-icons-extended`, парящий `BottomNavBar` (4 вкладки + раздвижной `+`), `ScrollEdgeFade` (усилен градиент `colorStops`), разблокированный нативный Predictive Back, режимы быстрого ввода и long-press голос, фильтры с 6 частыми категориями, редизайн карточки баланса/лимитов/корзины, скрытие категорий (`Room v15`) и локальный профиль (`UserAvatar` + Photo Picker).
* **Волна 1 (`iter-8`, `fix/release-security-and-room-hardening`):**
  * `SEC-1` — из release-манифеста удалены `INTERNET`, `ACCESS_NETWORK_STATE` и `ai.onnxruntime.TelemetryInitializer` (`tools:node="remove"`).
  * `SEC-2 / DB-1` — включён `exportSchema = true` (экспорт `15.json`), удалён `.fallbackToDestructiveMigration(true)`, добавлены `AppDatabaseSchemaTest` и `AppDatabaseMigrationTest`.
  * `SEC-4` — настроены `data_extraction_rules.xml` (`disableIfNoEncryptionCapabilities="true"`) и `backup_rules.xml` (`clientSideEncryption`) с белым списком (`database`, `datastore`, `avatars`) и обновлена Политика конфиденциальности (`legal_strings.xml`).
* **Волна 2 (`iter-8`, `build/release-r8-and-cleanup`):**
  * `SEC-3 / PERF-2` — включён R8 (`optimization { enable = true }`) с точечными keep-правилами для ONNX Runtime JNI (`app/src/main/keepRules/rules.keep`), `ui-tooling` в `:core:uikit` переведён в `debugImplementation` (`PreviewActivity` удалена из release), неиспользуемые Ktor и `coil-network-okhttp` отключены в `:app` (записи в `libs.versions.toml` сохранены на будущее), Ktor убран из `LicensesScreen`.
  * `SEC-7` — добавлены `permissions: { contents: read }` в `android-ci.yml`, все экшены в `android-ci.yml` и `pr-autofill.yml` обновлены и запинены по commit SHA.
  * `SEC-8` (логи) — в `app/src/main/keepRules/rules.keep` добавлено вырезание `android.util.Log` (`v/d/i/w/e`) в release-сборке.
* **Волна 3 (`iter-8`, `perf/history-scroll-and-db-index`):**
  * `PERF-1` — добавлен составной индекс `(isDeleted, dateTime)` в `TransactionEntity` (`Room v16`, `MIGRATION_15_16`), keyset-пагинация `(dateTime, id)` в `HomeViewModel`/`AccountDetailViewModel`, `presorted = true` + `mergeTransactionDayGroups` в `TransactionGrouper`, `debounce(200 ms)` только на текстовый `query` и постраничный вывод отфильтрованных результатов (`60`), построчная виртуализация карточек дня через `GroupedCardRow` и `contentType` в `HomeScreen`, `AccountDetailScreen` и `CategoryAnalyticsScreen`.
  * `PERF-3` — снят `@Immutable` с крупных коллекционных `UiState` для `LazyColumn`/`HorizontalPager` (оставлен `O(1)` `===` под Strong Skipping Mode); `learnedCategoryKeywords`, `learnedAccountAliases` и `recentFastInputPhrases` вынесены из `HomeUiState`.
  * `PERF-4` (быстрые правки) — `remember(iconRes)` в `CategoryIcon`, `remember` в мапперах `AnalyticsUiMapper`, кэш `Brush` в `VoiceControlPill`, `.graphicsLayer { alpha }` в `QuickAddTransactionSheet` и `AnalyticsDynamicsChartCard`.
  * `UX` запуска — подключён `androidx.core:core-splashscreen:1.2.0` (удержание системного сплэша до загрузки `AppSettings` и `HomeUiState` с защитным таймаутом `1.5 с`, светлая и тёмная темы в `values/themes.xml` и `values-night/themes.xml`).
* **Волна 4 (`iter-8`, `fix/ux-safety-a11y-consistency`):**
  * `UX-1` — диалог подтверждения «Выйти без сохранения?» в `AppFormBottomSheet` при `hasUnsavedChanges = true` (тап по фону, системное «Назад», свайп, «Отмена»); восстановление `EditTransactionSheet` после поворота по `editingTransactionId: String?` в `rememberSaveable` с догрузкой из Room.
  * `UX-2` — touch target `>= 48.dp` у кнопок в `HomeScreen`, `HomeHistoryControls`, `EditTransactionSheet`, `FastInputSection`, `AnalyticsDynamicsChartCard` и `AnalyticsDonutChartCard`; TalkBack-описание и `customActions` на кольцевой диаграмме.
  * `UX-3` — горизонтальный жест графика «Динамика» изолирован от корневого `HorizontalPager` (поглощение свайпа во время доводки окна + `nestedScroll` guard).
  * `UI-1` — вынесен общий `AppInfoBottomSheet` (переведены `ProfileSheet` и `CategoryDetailInfoSheet`); пастельные фоны `CategoryStyle` адаптируются под тёмную тему; карточки корзины переведены на плоские `Surface(22.dp)`; заполнена типографика `Type.kt`, добавлены `AppShapes` и `inverse*` цвета в `Theme.kt`.
  * Календарь и снекбары One UI 9 — созданы `AppDatePickerSheet`, `AppDateRangePickerSheet` и `AppSnackbarHost` в `:core:uikit`, заменены все 3 Material `DatePicker`/`DateRangePicker` и все 9 сырых `SnackbarHost`, добавлены недостающие подтверждающие снекбары (`account_created`, `account_restored`, `account_updated`, `transaction_saved`, `category_saved`, `monthly_limit_saved/removed`).
* **Волна 5 (`iter-8`, `feat/backup-import-and-polish`):**
  * `UX-4` — реализован импорт / восстановление JSON-бэкапа (`BackupRestoreSnapshot`, `BackupRestoreRepository`, ACID `BackupRestoreRepositoryImpl`, `ExportFileReader` с лимитом `15 МБ`, строгий `JsonBackupImporter` с проверкой версии, enum-ов, сумм, дублей `id` и FK, диалог подтверждения с предпросмотром на вкладке `JSON`); добавлена плитка «+ Новая» категория в сетку категорий `QuickAddTransactionSheet` с возвратом и автовыбором созданной категории.
  * `SEC-5` — в `MainActivity` на Android 13+ подключён `setRecentsScreenshotEnabled(!settings.hideBalanceOnLaunch)` для скрытия балансов в миниатюре недавних приложений.
  * `SEC-6` — в `Money` добавлен верхний предел ручного ввода `MAX_INPUT_MINOR_UNITS` (`999 999 999,99 ₽`) и насыщающая арифметика в `plus`, `minus`, `sumOfMoney`, `unaryMinus`, `abs` с unit-тестами.
  * `SEC-8` — в `TransactionVoiceInputState` добавлен rationale-диалог перед запросом `RECORD_AUDIO` (`shouldShowRequestPermissionRationale`).
* **Итерация 9 (`iter-9`, `perf/baseline-profile-and-aab`):**
  * `PERF-4` (Baseline Profiles) — подключены `androidx.profileinstaller:1.4.1` и модуль `:baselineprofile` (`androidx.baselineprofile:1.5.0`), устранён конфликт AGP 9.5 `optimization.enable` с `nonMinifiedRelease`, сгенерированы и встроены необфусцированные `baseline-prof.txt` / `startup-prof.txt` (25 724 строки), настроены `.aab` и опциональные ABI-сплиты (`arm64-v8a` `56.14 MB` вместо `165.38 MB` универсального APK).

---

## 2. Сводная матрица оставшихся проблем

| Приоритет | ID | Область | Суть проблемы | Влияние |
|:---:|:---|:---|:---|:---|
| **🟢 P3** | `DEV-1` | Поддержка / DevEx | Detekt + ktlint + Compose Rules (`detekt-baseline.xml`), `build-logic` Convention Plugins, постепенный вынос оставшихся хардкод-строк в `strings.xml` | Поддерживаемость |

---

## 3. Детализация по уровням опасности и важности

### 🔴 P0 — Критические (блокеры публичного релиза)

1. **`SEC-1`: Незадекларированные `INTERNET`, `ACCESS_NETWORK_STATE` и `TelemetryInitializer` от ONNX Runtime.**
   * В [app/src/main/AndroidManifest.xml](../app/src/main/AndroidManifest.xml) нужно явно удалить оба разрешения и `ai.onnxruntime.TelemetryInitializer` через `tools:node="remove"`.
   * После правки обязательно проверить итоговый файл `app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml` командой `.\gradlew.bat :app:processReleaseMainManifest`.
2. **`SEC-2 / DB-1`: Риск безвозвратной потери БД (`fallbackToDestructiveMigration` + `exportSchema = false`).**
   * [AppDatabase.kt:32](../core/database/src/main/java/com/example/financetracker/core/database/AppDatabase.kt#L32) (`exportSchema = false`) и [AppDatabase.kt:266](../core/database/src/main/java/com/example/financetracker/core/database/AppDatabase.kt#L266) (`.fallbackToDestructiveMigration(true)`).
   * Решение: включить `exportSchema = true` с директорией схем KSP, убрать destructive fallback (или жёстко ограничить только debug при осознанном решении), написать тесты миграций на `MigrationTestHelper`.
3. **`PERF-1`: Каскад лагов ленты истории на 120 Гц и при росте таблицы `transactions`.**
   * [TransactionDayGroupView.kt:100](../feature/home/src/main/java/com/example/financetracker/feature/home/presentation/components/TransactionDayGroupView.kt#L100) — рендер всех операций дня внутри одного `item(key = "day_card_...")` без `itemsIndexed` и `contentType` (аналогично в `CategoryAnalyticsScreen.kt`).
   * [TransactionEntity.kt:33-35](../core/database/src/main/java/com/example/financetracker/core/database/entity/TransactionEntity.kt#L33-L35) — нет индекса `(isDeleted, dateTime)` (добавить в `MIGRATION_15_16`).
   * `HomeViewModel.kt` — квадратичная дозагрузка `LIMIT 30 → 60 → N`, двойная сортировка в `TransactionGrouper.kt`, поиск по всей таблице без `debounce(150..200 ms)` и пагинации отфильтрованной выдачи.

### 🟠 P1 — Высокая важность (релизная защита, сохранность ввода, доступность)

4. **`SEC-3 / PERF-2`: Release-сборка без R8 и лишние компоненты/зависимости.**
   * [app/build.gradle.kts:51-53](../app/build.gradle.kts#L51-L53): `optimization { enable = false }` → включить R8/shrinkResources с проверенными keep-правилами для ONNX Runtime и `kotlinx-serialization`.
   * [core/uikit/build.gradle.kts:31](../core/uikit/build.gradle.kts#L31): перевести `implementation(libs.androidx.compose.ui.tooling)` в `debugImplementation`, чтобы не экспортировать `PreviewActivity` в release.
   * Временно убрать неиспользуемые сетевые зависимости (`ktor-client-*`, `coil-network-okhttp`) до старта этапа облачной синхронизации.
5. **`SEC-4`: Резервное копирование Android Auto Backup.**
   * Принять явное решение для `allowBackup` в [AndroidManifest.xml](../app/src/main/AndroidManifest.xml) и правил `backup_rules.xml` / `data_extraction_rules.xml`: либо `<cloud-backup disableIfNoEncryptionCapabilities="true">`, либо `allowBackup="false"` с опорой на ручной JSON-экспорт (и синхронизировать раздел 6 Политики конфиденциальности).
6. **`UX-1`: Потеря черновика формы и редактирования при повороте.**
   * Перехватывать `hasUnsavedChanges` в `AppFormBottomSheet.onDismissRequest` с диалогом «Отбросить изменения?».
   * В [MainScaffold.kt:250](../app/src/main/java/com/example/financetracker/navigation/MainScaffold.kt#L250) хранить `editingTransactionId: String?` в `rememberSaveable` вместо `Transaction?` в `remember`.
7. **`UX-2`: Минимальные области нажатия (`48.dp`) и TalkBack для диаграммы.**
   * Добавить `minimumInteractiveComponentSize()` / внешний padding на частые кнопки `< 48.dp` (`HomeScreen`, `HomeHistoryControls`, `FastInputSection`, `EditTransactionSheet`, `AnalyticsDynamicsChartCard`).
   * Добавить доступную семантику для `AnalyticsDonutChartCard` (описание сегментов и выбор через список категорий под кольцом).

### 🟡 P2 — Средняя важность (плавность, полнота сценариев, стиль)

8. **`PERF-3`:** Снять `@Immutable` с крупных экранных `UiState` со списками (Strong Skipping Mode сравнивает списки по ссылке за `O(1)`), вынести данные быстрого ввода из `HomeUiState`, проверить `beyondViewportPageCount = 0` в `MainTabsContent.kt`.
9. **`UX-3`:** Проверить и изолировать горизонтальный жест `chartGestures` (вкладка «Динамика») от корневого `HorizontalPager`.
10. **`UX-4`:** Реализовать импорт/восстановление JSON-бэкапа (парсер с жёсткой валидацией схемы, лимитом размера файла и атомарной записью в `withTransaction`); добавить поиск/кнопку «+ Категория» в `TransactionFormSelectors`.
11. **`UI-1`:** Вынести общий `AppInfoBottomSheet` (`:core:uikit`) вместо `ProfileSheet` и `CategoryDetailInfoSheet`; адаптировать пастельные фоны `CategoryStyle` под тёмную тему; перевести `DeletedTransactionCard` / `DeletedAccountCard` с `Card(elevation)` на плоские `Surface(22.dp)` с рамкой `outline.copy(alpha = 0.5f)`; заполнить шкалы `Type.kt` и `MaterialTheme.shapes`.

### 🟢 P3 — Низкий риск (полировка, безопасность мелочей и DevEx)

12. **`SEC-5`:** `setRecentsScreenshotEnabled(false)` (API 33+) при включённом `hideBalanceOnLaunch`.
13. **`SEC-6`:** Проверки переполнения в `Money` (`Math.addExact` / верхний предел суммы на входе).
14. **`SEC-8`:** Пояснение перед запросом `RECORD_AUDIO` (`shouldShowRequestPermissionRationale`).
15. **`PERF-4`:** `remember(iconRes)` в [CategoryIcon.kt:51](../core/uikit/src/main/java/com/example/financetracker/core/uikit/components/category/CategoryIcon.kt#L51), `remember` мапперов в [AnalyticsScreen.kt:225-226](../feature/analytics/src/main/java/com/example/financetracker/feature/analytics/presentation/AnalyticsScreen.kt#L225-L226), кэш `Brush` в `VoiceControlPill`, `graphicsLayer { alpha }` вместо `Modifier.alpha`, а затем замеры **Macrobenchmark / Baseline Profiles** строго на release-сборке.
16. **`DEV-1`:** Подключить Detekt + ktlint + Compose Rules (`detekt-baseline.xml`), рассмотреть `build-logic` Convention Plugins и продолжать выносить оставшиеся строки в `strings.xml` по правилу бойскаута.

---

## 4. План выполнения по волнам

| Волна | Ветка | Задачи | Зачем именно в таком порядке |
|:---:|:---|:---|:---|
| **1** | `fix/release-security-and-room-hardening` | `SEC-1`, `SEC-2 / DB-1`, `SEC-4` | Сначала устранить блокеры сторов, риск потери БД и несоответствие Политики конфиденциальности |
| **2** | `build/release-r8-and-cleanup` | `SEC-3 / PERF-2`, `SEC-8` (логи), `SEC-7` (CI) | Включить R8, убрать `PreviewActivity` и лишние сетевые библиотеки — дальше замеры производительности будут честными |
| **3** | `perf/history-scroll-and-db-index` | `PERF-1` (`MIGRATION_15_16`), `PERF-3`, `PERF-4` (быстрые правки) | Убрать фризы ленты, ускорить запросы и поиск, опираясь уже на схему с `exportSchema = true` и release-сборку |
| **4** | `fix/ux-safety-a11y-consistency` | `UX-1`, `UX-2`, `UX-3`, `UI-1` | Закрыть потерю черновиков, доступность TalkBack/`48.dp`, конфликт жестов графика и остатки стилевых дублей |
| **5** | `feat/backup-import-and-polish` | `UX-4` (импорт JSON), `SEC-5`, `SEC-6`, `PERF-4` (Baseline Profiles), `DEV-1` | Добавить восстановление резервной копии, защитить миниатюру недавних, границы `Money` и инструменты качества |

---

## 5. Что обязательно проверить на устройстве

* **Merged release manifest:** убедиться, что в release APK нет `INTERNET`, `ACCESS_NETWORK_STATE`, `TelemetryInitializer` и `PreviewActivity`.
* **R8 release-сборка:** полный прогон всех сценариев — ONNX-подбор категорий в быстром вводе, голосовой ввод, экспорт CSV/JSON, Navigation 3 сериализация, фото профиля (`ImageDecoder` + Coil 3).
* **Производительность (release + Macrobenchmark / Perfetto):** тестовая база 3 000+ операций, быстрый флинг Главной, дозагрузка страниц и поиск до и после Волны 3.
* **Жесты и доступность:** прокрутка графика «Динамика» у обоих краёв истории внутри `HorizontalPager`, обход TalkBack по `AnalyticsDonutChartCard` и кнопкам с `48.dp`, шрифт `130–200%`, светлая и тёмная темы.
