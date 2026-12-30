# 📦 Итерация 8: Релизная безопасность, R8, оптимизация ленты, календарь One UI 9 и восстановление бэкапов

## 🎯 Цели итерации

1. **Офлайн-приватность и надёжность данных:** полностью очистить release-манифест от лишних сетевых разрешений и телеметрии ONNX Runtime, включить экспорт схем Room (`exportSchema = true`) с тестами миграций, убрать `fallbackToDestructiveMigration` и настроить шифруемые правила резервного копирования Android.
2. **Release-сборка и безопасность CI:** включить R8-оптимизацию (`optimization { enable = true }`) с точечными keep-правилами, убрать `PreviewActivity` и неиспользуемые сетевые библиотеки из `:app`, вырезать `android.util.Log` в release и закрепить GitHub Actions по commit SHA.
3. **Производительность истории операций:** добавить составной индекс `(isDeleted, dateTime)` (`Room v16`), keyset-пагинацию, `debounce` поиска, построчную виртуализацию карточек дня и системный сплэш-экран (`core-splashscreen`).
4. **Безопасность ввода, доступность и единый One UI 9:** защитить формы от случайного закрытия, восстановить редактирование после поворота экрана, довести области нажатия до `>= 48.dp`, добавить TalkBack-действия на графики, создать единые календарь и снекбары в стиле Samsung One UI 9.
5. **Восстановление резервной копии и финальная полировка:** реализовать строгий импорт JSON-бэкапа с предпросмотром и ACID-восстановлением, плитку «+ Новая» категория в шторке операции, защиту миниатюры недавних приложений, насыщающую арифметику `Money` и rationale-диалог перед запросом микрофона.

---

## 📋 Детализированный чеклист задач

### Волна 1 — Релизная безопасность и защита Room (PR #52 — `fix/release-security-and-room-hardening`)
- [x] `SEC-1`: удалены `INTERNET`, `ACCESS_NETWORK_STATE` и `ai.onnxruntime.TelemetryInitializer` из итогового release-манифеста (`tools:node="remove"`).
- [x] `SEC-2 / DB-1`: включён `exportSchema = true` (схема `15.json`), удалён `.fallbackToDestructiveMigration(true)`, добавлены `AppDatabaseSchemaTest` и `AppDatabaseMigrationTest`.
- [x] `SEC-4`: настроены `data_extraction_rules.xml` (`disableIfNoEncryptionCapabilities="true"`) и `backup_rules.xml` (`clientSideEncryption`) с белым списком (`database`, `datastore`, `avatars`) и обновлена Политика конфиденциальности (`legal_strings.xml`).

### Волна 2 — R8, очистка зависимостей и CI-харденинг (PR #53 — `build/release-r8-and-cleanup`)
- [x] `SEC-3 / PERF-2`: включён R8 (`optimization { enable = true }`), настроены keep-правила ONNX Runtime JNI (`app/src/main/keepRules/rules.keep`), `ui-tooling` в `:core:uikit` переведён в `debugImplementation` (`PreviewActivity` удалена из release), неиспользуемые Ktor и `coil-network-okhttp` отключены в `:app`, Ktor убран из `LicensesScreen`.
- [x] `SEC-7`: добавлены `permissions: { contents: read }` в `android-ci.yml`, все экшены в `android-ci.yml` и `pr-autofill.yml` закреплены по commit SHA.
- [x] `SEC-8` (логи): настроено вырезание `android.util.Log` (`v/d/i/w/e`) в release-сборке.

### Волна 3 — Производительность истории, `Room v16` и системный сплэш (PR #54 — `perf/history-scroll-and-db-index`)
- [x] `PERF-1`: добавлен составной индекс `(isDeleted, dateTime)` в `TransactionEntity` (`MIGRATION_15_16`, `16.json`), keyset-пагинация `(dateTime, id)` в `HomeViewModel`/`AccountDetailViewModel`, `presorted = true` + `mergeTransactionDayGroups`, `debounce(200 ms)` для текстового поиска, постраничный вывод отфильтрованных результатов (`60`), построчная виртуализация через `GroupedCardRow` и `contentType`.
- [x] `PERF-3`: снят `@Immutable` с крупных коллекционных `UiState`, поля быстрого ввода вынесены из `HomeUiState`.
- [x] `PERF-4` (быстрые правки): `remember(iconRes)` в `CategoryIcon`, `remember` в `AnalyticsUiMapper`, кэш `Brush` в `VoiceControlPill`, `.graphicsLayer { alpha }` в `QuickAddTransactionSheet` и `AnalyticsDynamicsChartCard`.
- [x] Системный сплэш: подключён `androidx.core:core-splashscreen:1.2.0` (удержание до готовности `AppSettings` и `HomeUiState` с защитным таймаутом `1.5 с`, светлая/тёмная темы).

### Волна 4 — Защита форм, доступность, календарь One UI 9 и снекбары (PR #55 — `fix/ux-safety-a11y-consistency`)
- [x] `UX-1`: диалог подтверждения «Выйти без сохранения?» в `AppFormBottomSheet` при `hasUnsavedChanges = true`; восстановление `EditTransactionSheet` после поворота по `editingTransactionId: String?` в `rememberSaveable`.
- [x] `UX-2`: минимальные области нажатия `>= 48.dp`, TalkBack-описание и `customActions` в кольцевой диаграмме (`AnalyticsDonutChartCard`).
- [x] `UX-3`: горизонтальный жест графика «Динамика» изолирован от корневого `HorizontalPager`.
- [x] `UI-1`: общий `AppInfoBottomSheet` (`ProfileSheet` и `CategoryDetailInfoSheet`), адаптация пастельных иконок `CategoryStyle` для тёмной темы, плоские карточки корзины (`Surface(22.dp)`), полная типографика `Type.kt`, `AppShapes` и `inverse*` цвета.
- [x] Календарь и снекбары One UI 9: `AppDatePickerSheet` / `AppDateRangePickerSheet` (`HorizontalPager` на `settledPage` + `key(isPickingYearMonth, minMonth, maxMonth)`, `pageSpacing = 20.dp`, `snapPositionalThreshold = 0.25f`, кэш 42 ячеек, ограничение `maxDate = LocalDate.now()`, фиксированная высота `308.dp`, чипы «Позавчера / Вчера / Сегодня»), поддержка «Позавчера» в `DateTimePickerRow` (`java.time.LocalDate`), единый `AppSnackbarHost` со свайпом влево/вправо (`SwipeToDismissBox`), недостающие подтверждающие снекбары, фикс высоты шапки `EditTransactionSheet` (`48.dp`).

### Волна 5 — Импорт JSON-бэкапа, защиты безопасности и быстрая категория (PR #56 — `feat/backup-import-and-polish`)
- [x] `UX-4` (импорт JSON): `BackupRestoreSnapshot`, `BackupRestoreRepository`, ACID-замена в `BackupRestoreRepositoryImpl` (с обновлением `seedVersion` и сохранением локального `userAvatarPath`), `ExportFileReader` с потоковым лимитом `15 МБ`, строгий `JsonBackupImporter` (версия, enum-ы, суммы, дубли `id`, FK), обратно-совместимое расширение `AppSettingsBackupDto`, кнопка «Восстановить из файла» на вкладке `JSON` и диалог подтверждения с предпросмотром; unit-тесты `JsonBackupImporterTest` и `DataExportViewModelTest`.
- [x] `UX-4` (быстрая категория): плитка «+ Новая» в конце сетки категорий `QuickAddTransactionSheet` с сохранением черновика, открытием `AddCategorySheet` нужного типа и автовыбором созданной категории (`QuickAddTransactionStateTest`).
- [x] `SEC-5`: `setRecentsScreenshotEnabled(!settings.hideBalanceOnLaunch)` на Android 13+ в `MainActivity`.
- [x] `SEC-6`: лимит ручного ввода `Money.MAX_INPUT_MINOR_UNITS` (`999 999 999,99 ₽`) и насыщающая арифметика в `plus`, `minus`, `sumOfMoney`, `unaryMinus`, `abs`, `ofMajor` с unit-тестами (`MoneyTest`).
- [x] `SEC-8`: rationale-диалог перед повторным запросом `RECORD_AUDIO` (`shouldShowRequestPermissionRationale`) в `TransactionVoiceInputState`.
- [x] Полировка шторки «Резервная копия и экспорт»: опциональный `snackbarHostState` в `AppInfoBottomSheet` и `ProfileSheet`, показ снекбаров экспорта/импорта через `snackbarScope.launch` (без отмены при `consumeEvent()`), 2-страничный `HorizontalPager` с живой синхронизацией плашки `AppSegmentedControl` (`indicatorPosition`), единая высота строк (`48.dp`) и вкладок (`360.dp`), плавный `AnimatedVisibility` без рывков.

---

## 🛠 Технологические решения и архитектурные находки

1. **Подтверждённый 100% офлайн-профиль:** release-манифест регулярно проверяется на отсутствие `INTERNET`, `ACCESS_NETWORK_STATE`, `TelemetryInitializer` и `PreviewActivity` — сторонние библиотеки не могут незаметно вернуть сетевые разрешения.
2. **Безопасное восстановление без «слияния»:** импорт JSON-бэкапа выполняется как полная замена внутри одной транзакции `appDatabase.withTransaction` после строгой предварительной валидации — это исключает рассинхрон балансов счетов и битые внешние ключи при `PRAGMA foreign_keys = ON`.
3. **Плавная синхронизация `AppSegmentedControl` и `HorizontalPager`:** опциональный `indicatorPosition: (() -> Float)?` читает прогресс прокрутки прямо в фазе layout (`Modifier.offset { ... }`), убирая задержку `settledPage` и лишние рекомпозиции.
4. **План на Итерацию 9 (`v1.0.0`):** подготовка к публикации в сторы — смена `applicationId`, сборка `.aab` / ABI-сплитов (`arm64-v8a` ~55 MB вместо универсального ~165 MB), генерация Baseline Profiles (`PERF-4`) уже под финальный идентификатор пакета, иконка приложения и опциональные In-App Updates (RuStore / Google Play).
