# 📦 Итерация 7: Финансовый фундамент, аналитика, умный поиск, экспорт и редизайн One UI 9

## 🎯 Цели итерации

1. **Архитектурный фундамент и надёжность:** перевод денежных сумм на `Money` (`Long` в копейках), типизированные ошибки (`Outcome` / `UiError`), DI диспетчеров, разделение God-объектов на независимые ViewModel, декомпозиция крупных экранов и базовое покрытие JVM unit-тестами.
2. **Аналитика и планирование бюджета:** полнофункциональный экран «Аналитика» (кольцевая диаграмма, лимиты, разбивка по категориям), детализация конкретной категории, масштабируемая вкладка «Динамика» и отдельный экран «Лимиты».
3. **Ускорение повседневного ввода и поиска:** встроенная клавиатура-калькулятор, кастомный голосовой ввод с живыми чипами, поиск и многокритериальные фильтры по истории операций.
4. **Профиль, управление данными и прозрачность:** переработанный Профиль, экран «Счета», настройки приложения (DataStore), экспорт в CSV и JSON, снимки удалённых категорий и офлайн-раздел «О приложении».
5. **Редизайн в стиле Samsung One UI 9 (Этапы 1–5):** спокойная изумрудная палитра, 52 собственные Lucide-иконки (без Material Icons Extended), парящая нижняя навигация с раздвижной кнопкой `+`, усиленные градиенты краёв, Predictive Back, скрытие категорий (`Room v15`) и локальный профиль (имя + аватар).

---

## 📋 Детализированный чеклист задач

### 1. Архитектура, деньги, ошибки и тесты (PR #14–#16, #18, #20–#22, #24–#26, #30)
- [x] Миграция денежных сумм с `Double` на `@JvmInline value class Money(val minorUnits: Long)` и `MIGRATION_11_12` (`Room v12`) — PR #14.
- [x] Типизированные ошибки `Outcome<TransactionError, T>` и `UiError` + `stringResource(...)`, устранение утечки `localizedMessage` — PR #15.
- [x] Автозаполнение описания PR из коммитов (`pr-autofill.yml`) — PR #16.
- [x] `dispatchersModule` (`named("io")` / `named("default")`), инъекция диспетчеров во ViewModel и `OnDeviceBertEmbedder`, создание `MainDispatcherRule`, фейков и JVM-тестов `HomeViewModelTest` — PR #18.
- [x] Выделение независимых ViewModel и Koin-модулей: `CategoriesViewModel` (`profileModule`), `TrashViewModel` (`profileModule`), `AccountDetailViewModel` (`homeModule`), подключение `entryDecorators` в `NavDisplay` — PR #20–#22.
- [x] Очистка хардкода цветов и расширение `AppExtendedColors` (`Theme.kt`) — PR #24, #29.
- [x] Декомпозиция топ-3 файлов-гигантов (`AddAccountBottomSheet`, `AccountDetailScreen`, `QuickAddTransactionSheet`) и упорядочивание пакетов — PR #25, #26.
- [x] Настройка параллакс-переходов `NavigationTransitions` в `NavDisplay` — PR #30.

### 2. Аналитика, Динамика и детализация категорий (PR #19, #23, #27, #28, #32, #36, #37)
- [x] Компоненты списков (`AnalyticsCategoryBreakdownCard`, `AnalyticsBudgetLimitsSection`, `AnalyticsEmptyStateCard`) и графиков (`AnalyticsPeriodCard`, `AnalyticsTabSelector`, `AnalyticsSummaryCard`, `AnalyticsDonutChartCard`) — PR #19, #23.
- [x] Экран «Аналитика» (`AnalyticsViewModel`, `analyticsModule`, `observeTransactionsInRange`, тесты) — PR #27.
- [x] Экран детальной аналитики категории (`CategoryAnalyticsScreen`, `CategoryAnalyticsViewModel`, `ScreenKey.CategoryAnalytics`, тесты) — PR #28.
- [x] Экран месячных лимитов (`MonthlyLimitsScreen`, `MonthlyLimitsViewModel`, `EditCategoryLimitSheet`) и иконки банковских счетов (`AccountIcon`, `AccountStyleRegistry`) — PR #32.
- [x] Переработка графика детализации категории (жесты масштабирования/панорамирования) и реализация вкладки «Динамика» — PR #36, #37.

### 3. Главная, калькулятор, голосовой ввод, поиск и фильтры (PR #31, #33–#35, #38, #42, #43)
- [x] Умное создание и подбор категорий в быстром вводе — PR #31.
- [x] Поиск и многокритериальные фильтры в ленте истории (`TransactionHistoryFilterEngine`, `HistoryFilterBottomSheet`, `HomeHistoryControls`) — PR #33.
- [x] Встроенная клавиатура-калькулятор (`AmountExpressionEvaluator`, `AmountCalculatorKeyboard`) с приоритетом операций и округлением `HALF_UP` — PR #34.
- [x] Кастомный голосовой ввод (`VoiceInputOverlay`, `VoiceControlPill`, `VoiceTranscriptBubble`) с эквалайзером и живыми чипами — PR #35.
- [x] Полировка UX форм счетов, операций, калькулятора, истории, корзины и заголовков экранов — PR #38, #42, #43.

### 4. Профиль, счета, настройки, экспорт и юридические документы (PR #39–#41)
- [x] Обновлённый `ProfileScreen`, отдельный экран «Счета» (`AccountsScreen`, `AccountsViewModel`), `AppSettingsRepository` (Jetpack DataStore: тема, скрытие баланса при запуске) и релизная подпись `0.7.0-beta.1` — PR #39.
- [x] Экспорт данных в `CSV` (с защитой от формул) и полный снимок `JSON` v1 через SAF `CreateDocument` (`DataExportViewModel`, `CsvTransactionExporter`, `JsonBackupExporter`, `AndroidExportFileWriter`) — PR #40.
- [x] Снимки удалённых категорий (`categoryNameSnapshot`, `categoryIconResSnapshot`, `MIGRATION_12_13` / `MIGRATION_13_14`) — PR #41.
- [x] Экран «О приложении» (`AboutScreen`), локальные документы (`LegalDocumentScreen`: политика конфиденциальности, условия использования) и лицензии (`LicensesScreen`), полностью доступные офлайн.

### 5. Редизайн Samsung One UI 9 — Этапы 1–5 (PR #44–#49)
- [x] **Этап 1 (PR #44):** фиксы поиска и плавного IME-скролла, единый чип точной суммы, убран разделитель-точка в сводке, плавное расширение шторок категорий, защита карусели счетов от свайпа пейджера, единые Snackbar.
- [x] **Этап 2 (PR #45):** спокойная изумрудная палитра One UI 9, добавление **51** (затем **52**) собственных Lucide-иконок (`AppIcons`), полное удаление зависимости `material-icons-extended`, единое правило `DragHandle`.
- [x] **Этап 3 (PR #46):** новая 4-я вкладка «Лимиты», парящий `BottomNavBar` с разделением на два островка и перетекающим индикатором, центральная кнопка `+`, `ScrollEdgeFade` и разблокировка нативного Predictive Back.
- [x] **Этап 4 (PR #47):** настройка режима кнопки `+` (ручной / быстрый текст / голос) и long-press голос, редизайн фильтров с 6 частыми категориями, обновлённый `AccountBalanceCard` с пилюлей месяца, унификация обводок карточек (`outline 0.5f`) и шторки «Счёт найден в корзине».
- [x] **Этап 5А (PR #48):** экран «Категории» с `HorizontalPager` («Расходы / Доходы»), группировкой («Пользовательские» / «Системные» / сворачиваемые «Скрытые» с покадровым автоскроллом), флагом `isHidden` и `MIGRATION_14_15` (`Room v15`), закреплённым переключателем в шапке (Вариант C), круглой объёмной FAB, плашками счётчиков секций и усиленным `ScrollEdgeFade` (`colorStops`).
- [x] **Этап 5Б (PR #49):** локальный профиль пользователя — `userName` и `userAvatarPath` в `AppSettings` (DataStore), иконка `AppIcons.Camera`, общий компонент `UserAvatar` на Coil 3 (фото / первая буква / иконка `Profile`), `AndroidUserAvatarStorage` (`ImageDecoder`, `512×512` JPEG, защита `canonicalFile`), шторка `EditProfileSheet` с Android Photo Picker (`PickVisualMedia`), исправленный свайп и верхний отступ `AppFormBottomSheet` при `showHeader = false`, подключение имени и аватара в `ProfileHeroCard` и `HomeHeader`.

---

## 🛠 Технологические решения и архитектурные находки

1. **Деньги без `Double` и Room `v11 → v15`:** переход на `Money(minorUnits: Long)` исключил погрешности IEEE 754 в SQL `SUM()`, аналитике и экспорте; последовательные явные миграции добавили снимки удалённых категорий и флаг `isHidden` для системных категорий с сохранением целостности истории и лимитов.
2. **Полная декомпозиция по фичам:** 10 независимых ViewModel в 5 Koin-модулях (`databaseModule`, `dispatchersModule`, `homeModule`, `analyticsModule`, `profileModule`) и `entryDecorators` в Navigation 3.
3. **Своя система иконок без тяжёлых зависимостей:** удаление `material-icons-extended` и переход на 52 векторные Lucide-иконки (`AppIcons`) унифицировали толщину штриха и скругления во всём приложении.
4. **Безопасная работа с локальным аватаром без разрешений:** системный Photo Picker (`PickVisualMedia`) не требует `READ_MEDIA_IMAGES` и `CAMERA`, `ImageDecoder` с `ALLOCATOR_SOFTWARE` сам обрабатывает EXIF-поворот и даунскейлинг до `512×512`, а уникальные имена файлов `avatar_<timestamp>.jpg` автоматически сбрасывают кэш Coil 3.
5. **Подготовка к релизу:** по итогам [сводного аудита](../../docs/audit-summary.md) ключевые задачи на Итерацию 8 — удаление `INTERNET` / `TelemetryInitializer` от ONNX Runtime, отказ от `fallbackToDestructiveMigration`, включение R8, оптимизация скролла истории (`MIGRATION_15_16`) и импорт JSON-бэкапа.
