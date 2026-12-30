# 🛠 Руководство разработчика Лимито

Техническая документация проекта: актуальный стек, модульная архитектура, карта итераций, сборка/тестирование и правила работы с репозиторием. Продуктовое описание находится в корневом [README.md](../README.md).

---

## 📊 Актуальный стек технологий

Источник правды по версиям — [gradle/libs.versions.toml](../gradle/libs.versions.toml).

| Направление | Стек и библиотеки |
|:---|:---|
| **Платформа и язык** | Android (`minSdk 29`, `compileSdk 37`, `targetSdk 37`), Kotlin `2.4.21`, Java 17 |
| **UI-фреймворк** | Jetpack Compose (BOM `2026.09.00`), Material Design 3, Edge-to-Edge, `core-splashscreen:1.2.0`, 53 собственные Lucide-иконки `AppIcons` *(зависимость `material-icons-extended` удалена)* |
| **Архитектура** | Clean Architecture (`domain` / `data` / `presentation` / `di`), UDF (`StateFlow` + `collectAsStateWithLifecycle`), Single Activity |
| **Навигация** | AndroidX Navigation 3 (`1.2.2`: `runtime`, `ui`, `lifecycle-viewmodel`, `adaptive`) + `HorizontalPager` (4 вкладки) |
| **Внедрение зависимостей** | Koin `4.2.2` (`koin-bom`, `koin-android`, `koin-androidx-compose`) — 6 модулей DI (`appUpdateModule`) |
| **Локальное хранилище** | Room `2.8.5` (SQLite, **схема v16**, `exportSchema = true`, KSP `2.3.10`, `PRAGMA foreign_keys = ON`) + Jetpack DataStore Preferences `1.3.0` |
| **On-Device AI / NLP** | ONNX Runtime `1.32.0` (`onnxruntime-android`, модель `rubert-mini-retriever`) + 7-стадийный `FastTransactionParser` |
| **Загрузка изображений** | Coil `3.6.3` (`coil-compose` в `:core:uikit` и `:app`, без сетевого модуля) |
| **In-App Updates** | RuStore App Update `10.6.0` (`rustore` flavor), Google Play App Update `2.1.0` (`googlePlay` flavor), `NoOp` для `standalone`/`galaxyStore` |
| **Производительность старта** | `androidx.profileinstaller:1.4.1`, `androidx.baselineprofile:1.5.0`, `:baselineprofile` (Baseline + Startup Profile) |
| **Сетевой слой (задел)** | Ktor Client `3.6.2` — сохранён в `libs.versions.toml` на будущее, из `:app` отключён |
| **Сборка и защита** | R8 (`optimization { enable = true }`), `rules.keep` для ONNX JNI и вырезания `Log`, шифруемые правила backup |
| **Сериализация** | Kotlinx Serialization `1.13.0` (`core`, `json`) |
| **Асинхронность** | Kotlin Coroutines `1.11.0`, `StateFlow`, `Flow` |
| **Тестирование** | JUnit 4 (`4.13.2`), `kotlinx-coroutines-test` (`1.11.0`), Turbine (`1.2.1`), AndroidX Test / Espresso |
| **Система сборки** | Gradle Version Catalog (`libs.versions.toml`), AGP `9.5.0`, KSP `2.3.10` |

---

## 🗺 Карта разработки (Roadmap)

| Итерация | Фокус этапа | Статус | Отчёт |
|:---:|:---|:---:|:---:|
| **1** | **Аналитика и проектирование:** ТЗ, ролевые модели, сущности, схема переходов, USM, прототип | Выполнено | [iteration-1](../iterations/iteration-1/README.md) |
| **2** | **Архитектурный каркас:** конфигурация сборки, стек зависимостей, пакеты Clean Architecture, Domain-модели | Выполнено | [iteration-2](../iterations/iteration-2/README.md) |
| **3** | **Слой данных и навигация:** Room DB, DAO, предзаполнение БД, мапперы, Koin DI, граф Navigation 3 | Выполнено | [iteration-3](../iterations/iteration-3/README.md) |
| **4** | **Дашборд, счета и бюджеты:** главный экран, карусель счетов, управление категориями и лимитами | Выполнено | [iteration-4](../iterations/iteration-4/README.md) |
| **5** | **Умный быстрый ввод, кастомизация категорий, пагинация и UX:** ONNX-подбор категорий, 64 иконки, HSV-пикер | Выполнено | [iteration-5](../iterations/iteration-5/README.md) |
| **6** | **Полный CRUD операций, корзина операций, снимки счетов, A-Smart UI и скрытие баланса:** миграции v9→11, `SavedStateHandle` | Выполнено | [iteration-6](../iterations/iteration-6/README.md) |
| **7** | **Аналитика, Динамика, деньги `Money` (v12), поиск/фильтры, калькулятор, голос, профиль/экспорт и редизайн One UI 9 (Этапы 1–5, Room v15)** | Выполнено | [iteration-7](../iterations/iteration-7/README.md) |
| **8** | **Харденинг релиза, R8, оптимизация скролла (v16), календарь/снекбары One UI 9, импорт JSON-бэкапа и защиты безопасности** | Выполнено | [iteration-8](../iterations/iteration-8/README.md) |
| **9** | **Публикация в сторы (`v1.0.0`):** ребрендинг «Лимито» (`ru.krusling.limito`), иконка, 4 `store`-flavor и In-App Updates, `.aab`/ABI-сплиты, Baseline Profiles, чеклист релиза | Выполнено | [iteration-9](../iterations/iteration-9/README.md) |

---

## 📁 Многомодульная структура

Проект разделён на **9 независимых Gradle-модулей** (`settings.gradle.kts`) с горизонтальной изоляцией фич (`:feature:*` не зависят друг от друга и не зависят от `:core:database`):

```text
finance_tracker/
├── app/                            # Composite Root: FinanceApp, MainActivity, MainScaffold, 4 store-flavors, сборка Koin (6 модулей)
├── baselineprofile/                # com.android.test модуль генерации Baseline Profile и Startup Profile (emulator)
│
├── core/                           # Базовые общие модули
│   ├── model/                      # Pure Kotlin JVM: Money, доменные модели, Outcome/ошибки, интерфейсы репозиториев
│   ├── database/                   # Data Layer: Room DB (v16, exportSchema), DAO, миграции v7→v16, BackupRestoreRepository, DataStore, databaseModule
│   ├── navigation/                 # Navigation 3: @Serializable маршруты ScreenKey : NavKey (9 ключей)
│   └── uikit/                      # Дизайн-система: тема One UI 9, AppIcons (53 Lucide), UserAvatar, ScrollEdgeFade, AppUpdateBanner, шторки
│
└── feature/                        # Горизонтально-изолированные фичи
    ├── home/                       # Главная, детали счёта, поиск/фильтры, FastTransactionParser + ONNX, шторки операций и счетов
    ├── analytics/                  # Аналитика, Динамика (масштабируемый график), детализация по категориям
    └── profile/                    # Профиль, локальный профиль, Счета, Категории (скрытие), Лимиты, Корзина, Экспорт CSV/JSON, О приложении
```

Подробное дерево файлов и граф зависимостей см. в [PROJECT_STRUCTURE.md](../PROJECT_STRUCTURE.md).

---

## ⚙️ Сборка, запуск и тесты

1. Клонируйте репозиторий:
   ```bash
   git clone https://github.com/krus-ling/financetracker.git
   ```
2. Откройте проект в Android Studio и дождитесь синхронизации Gradle (требуется **JDK 17+**).
3. Для запуска используйте конфигурацию `app` на эмуляторе или устройстве с Android 10 (API 29)+.

Основные команды (Windows PowerShell):
```powershell
# Все unit-тесты проекта
.\gradlew.bat testDebugUnitTest

# Сборка standalone debug APK
.\gradlew.bat :app:assembleStandaloneDebug

# Релизные бандлы для сторов (.aab)
.\gradlew.bat :app:bundleRustoreRelease --build-cache
.\gradlew.bat :app:bundleGooglePlayRelease --build-cache

# Релизные APK с разбиением по ABI (arm64-v8a ~56 МБ вместо ~165 МБ)
.\gradlew.bat :app:assembleStandaloneRelease -PenableAbiSplits=true --build-cache

# Быстрая проверка компиляции отдельного модуля
.\gradlew.bat :feature:profile:compileDebugKotlin

# Тесты отдельного модуля
.\gradlew.bat :feature:home:testDebugUnitTest
```

---

## 📋 Правила работы с репозиторием

### 1. Декомпозиция задач и многомодульность
Разработка ведётся итеративно с декомпозицией на атомарные подзадачи:
* **Итерация (Epic):** крупный функциональный этап (например, Итерация 7).
* **Модуль / фича:** изменение конкретного Gradle-модуля (`:core:uikit`, `:core:database`, `:feature:profile` и др.).
* **Микрозадача (один коммит):** минимальное логически завершённое изменение, которое компилируется и не ломает сборку.

### 2. Ведение документации по итерациям (`iterations/`)
Для каждого этапа создаётся папка `iterations/iteration-N/README.md`:
* **Цели итерации**;
* **Детализированный чеклист выполненных задач** (`- [x]`);
* **Технологические решения и архитектурные находки**.

### 3. Стратегия веток
* `main` — стабильная ветка завершённых итераций.
* `iter-N` — родительская ветка текущей итерации (создаётся от `main`).
* Тематические ветки создаются от `iter-N` по шаблону `<тип>/<модуль-или-задача>`:
  * `feat/<name>` — новая функциональность, модуль или экран;
  * `refactor/<name>` — рефакторинг архитектуры/кода;
  * `fix/<name>` — исправление багов и дефектов UI/логики;
  * `ui/<name>` — визуальная полировка;
  * `build/<name>` / `docs/<name>` — сборка и документация.
* Готовая подзадача вливается в `iter-N` через Pull Request; завершённая итерация — в `main`.

### 4. Формат коммитов (Conventional Commits на русском)
Каждый коммит состоит из однострочного заголовка (**≤ 72 символов**, в прошедшем времени) и маркированного списка деталей через пустую строку:

```text
<тип>(<модуль/область>): <краткое описание сути изменений в одну строку>

- Подробный пункт 1: что именно создано или изменено.
- Подробный пункт 2: какие компоненты, модели или зависимости затронуты.
- Подробный пункт 3: причина изменений или архитектурная деталь.
```

Допустимые типы: `feat`, `refactor`, `fix`, `build`, `chore`, `docs`, `ui`, `style`, `test`.
