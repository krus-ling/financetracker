<div align="center">

# 💳 Finance Tracker

**Современное нативное Android-приложение для учёта личных финансов, планирования бюджетов и наглядной аналитики расходов.**

Приложение спроектировано по принципу **Offline-First**: полноценная функциональность доступна локально без подключения к интернету с последующей облачной синхронизацией.

---

<!-- Платформа и UI -->
![Android](https://img.shields.io/badge/Android-API%2029–37-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.09-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%20Design%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-9.5.0-02303A?style=for-the-badge&logo=gradle&logoColor=white)

<!-- Архитектура и Данные -->
![Clean Architecture](https://img.shields.io/badge/Architecture-Clean%20%2B%20UDF-0EA5E9?style=for-the-badge)
![Room DB](https://img.shields.io/badge/Room%20DB-2.8.5%20(v11)-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![DataStore](https://img.shields.io/badge/DataStore-1.3.0-10B981?style=for-the-badge&logo=android&logoColor=white)
![Koin](https://img.shields.io/badge/DI-Koin%204.2.2-F59E0B?style=for-the-badge)
![Coroutines](https://img.shields.io/badge/Async-Coroutines%201.11-6366F1?style=for-the-badge&logo=kotlin&logoColor=white)
![Ktor](https://img.shields.io/badge/Network-Ktor%203.6.2-087CFA?style=for-the-badge)

</div>

---

## 🚀 Ключевые возможности

* **100% Offline-First:** мгновенный отклик интерфейса, локальное хранение всех счетов, категорий и транзакций в Room (`PRAGMA foreign_keys = ON`, ACID-транзакции) без обязательного интернета.
* **Финансовый учёт и корзина:** создание, редактирование и переводы между счетами с атомарным пересчётом балансов, мягкое удаление счетов и операций в корзину с сохранением снимков названий удалённых счетов и защитой от случайной потери изменений.
* **Умный быстрый ввод текста и голоса:** 7-стадийный офлайн-парсер `FastTransactionParser` (суммы, даты, опечатки, заметки), адаптивная память предпочтений в Room и локальная ONNX-модель `rubert-mini-retriever` для семантического подбора категорий.
* **Приватность балансов:** скрытие общего баланса, сводки за месяц, балансов счетов и сумм операций на Главной и в деталях счёта на время сессии через `SavedStateHandle` (сбрасывается при полном закрытии приложения).
* **Категории и лимиты (в развитии):** 64 векторные иконки с кастомным HSV-пикером цветов; в Итерации 7 — живые прогресс-бары бюджетов, аналитика, поиск по истории и экспорт `CSV` / `JSON`.

---

## 🛠 Стек технологий

| Направление                | Стек и библиотеки                                                                    |
|:---------------------------|:-------------------------------------------------------------------------------------|
| **Платформа и язык**       | Android (`minSdk 29`, `compileSdk 37`), Kotlin `2.4.21`, Java 17                     |
| **UI-фреймворк**           | Jetpack Compose (BOM `2026.09.00`), Material Design 3, Material Icons Extended       |
| **Архитектура**            | Clean Architecture (`domain` / `data` / `presentation` / `di`), UDF, Single Activity |
| **Навигация**              | AndroidX Navigation 3 (`1.2.2`: `runtime`, `ui`, `lifecycle-viewmodel`, `adaptive`)  |
| **Внедрение зависимостей** | Koin `4.2.2` (`koin-bom`, `koin-android`, `koin-androidx-compose`)                   |
| **Локальное хранилище**    | Room `2.8.5` (SQLite, схема v11, KSP `2.3.10`) + Jetpack DataStore Preferences `1.3.0` |
| **On-Device AI**           | ONNX Runtime `1.32.0` (`onnxruntime-android`, модель `rubert-mini-retriever`)        |
| **Сетевой слой**           | Ktor Client `3.6.2` (`core`, `cio`, `content-negotiation`, `logging`)                |
| **Сериализация**           | Kotlinx Serialization `1.13.0` (`core`, `json`)                                      |
| **Асинхронность**          | Kotlin Coroutines `1.11.0`, `StateFlow`, `Flow`                                      |
| **Загрузка изображений**   | Coil `3.6.3` (`coil-compose`, `coil-network-okhttp`)                                 |
| **Система сборки**         | Gradle Version Catalog (`libs.versions.toml`), AGP `9.5.0`, KSP `2.3.10`             |

---

## 🗺 Карта разработки (Roadmap)

| Итерация | Фокус этапа                                                                                                    |                                     Статус                                      |                       Отчёт                       |
|:--------:|:---------------------------------------------------------------------------------------------------------------|:-------------------------------------------------------------------------------:|:-------------------------------------------------:|
|  **1**   | **Аналитика и проектирование:** ТЗ, ролевые модели, сущности, схема переходов, USM, прототип                   |    ![Done](https://img.shields.io/badge/Выполнено-22C55E?style=flat-square)     | [iteration-1](./iterations/iteration-1/README.md) |
|  **2**   | **Архитектурный каркас:** конфигурация сборки, стек зависимостей, пакеты Clean Architecture, Domain-модели     |    ![Done](https://img.shields.io/badge/Выполнено-22C55E?style=flat-square)     | [iteration-2](./iterations/iteration-2/README.md) |
|  **3**   | **Слой данных и навигация:** Room DB, DAO, предзаполнение БД, мапперы, Koin DI, граф Navigation 3              |    ![Done](https://img.shields.io/badge/Выполнено-22C55E?style=flat-square)     | [iteration-3](./iterations/iteration-3/README.md) |
|  **4**   | **Дашборд, счета и бюджеты:** главный экран, карусель счетов, управление категориями и лимитами                |    ![Done](https://img.shields.io/badge/Выполнено-22C55E?style=flat-square)     | [iteration-4](./iterations/iteration-4/README.md) |
|  **5**   | **Умный быстрый ввод, кастомизация категорий, пагинация и UX:** ONNX-подбор категорий, 64 иконки, HSV-пикер    |    ![Done](https://img.shields.io/badge/Выполнено-22C55E?style=flat-square)     | [iteration-5](./iterations/iteration-5/README.md) |
|  **6**   | **Полный CRUD операций, корзина операций, снимки счетов, A-Smart UI и скрытие баланса:** миграции v9→11, `SavedStateHandle` |    ![Done](https://img.shields.io/badge/Выполнено-22C55E?style=flat-square)     | [iteration-6](./iterations/iteration-6/README.md) |
|  **7**   | **Аналитика, живые бюджеты, поиск/фильтры истории, настройки профиля и экспорт CSV/JSON**                      | ![Next](https://img.shields.io/badge/Следующий%20этап-3B82F6?style=flat-square) |                   `iteration-7`                   |
|  **8**   | **Облачная синхронизация и авторизация (`AuthMerge`)**                                                         |  ![Planned](https://img.shields.io/badge/По%20плану-64748B?style=flat-square)   |                   `iteration-8`                   |

---

## 📁 Архитектура и структура модулей (Feature-Based Multi-Module)

Проект разделён на 8 независимых Gradle-модулей (`settings.gradle.kts`) с горизонтальной изоляцией фич (`:feature:*` не зависят друг от друга и не зависят от `:core:database`):

```text
finance_tracker/
├── app/                            # Точка входа (FinanceApp, MainActivity, MainScaffold, сборка Koin)
│
├── core/                           # Базовые общие модули
│   ├── model/                      # Pure Kotlin JVM: доменные модели, enum-ы и контракты репозиториев
│   ├── database/                   # Data Layer: Room DB (v11), DAO, миграции, databaseModule (+ DataStore)
│   ├── navigation/                 # Navigation 3: @Serializable маршруты ScreenKey : NavKey
│   └── uikit/                      # Дизайн-система (тема, AppExtendedColors, кнопки, шторки, строки операций)
│
└── feature/                        # Горизонтально-изолированные фичи
    ├── home/                       # Главная, детали счёта, FastTransactionParser + ONNX, шторки счетов/операций
    ├── analytics/                  # Вкладка «Аналитика» (подготовка под Итерацию 7)
    └── profile/                    # Профиль, «Категории и бюджеты», «Корзина» (счета и операции)
```

---

## 📋 Правила работы с репозиторием и процесс разработки

### 1. Декомпозиция задач и многомодульность
Разработка ведётся строго итеративно с декомпозицией на атомарные подзадачи:
* Уровень итерации (Epic): крупный функциональный этап (например, Итерация 6: Полный CRUD операций и корзина)
* Уровень модуля/фичи: создание или расширение конкретного Gradle-модуля (например, `:core:uikit` или `:core:database`).
* Уровень микрозадачи (один коммит): минимальное логически завершённое изменение внутри модуля, которое компилируется и не ломает сборку проекта.

### 2. Ведение документации по итерациям (`iterations/`)
В корне репозитория находится директория `iterations/`, внутри которой для каждого этапа создаётся папка текущей итерации (например, `iterations/iteration-1/`, `iterations/iteration-6/` и т.д.):

```agsl
iterations/
├── iteration-1/
│   └── README.md           # Чеклист задач и результатов 1-й итерации
├── iteration-6/
│   └── README.md           # План, выполненные задачи и решения 6-й итерации
└── ...
```

В файле итерации фиксируются:
* **Цель итерации**;
* **Выполненные задачи** (`- [x]`);
* **Задачи в работе / План на итерацию** (`- [ ]`).
  *(В качестве эталона оформления используется отчёт первой выполненной итерации).*

### 3. Правила именования веток
В проекте используется двухуровневая стратегия веток (сочетание итераций и фиче-веток):

* `main` — основная стабильная ветка с завершёнными и протестированными итерациями.
* `iter-N` — базовая родительская ветка текущей итерации (например, `iter-6`), создаваемая от `main`.
* Тематические ветки подзадач создаются от текущей ветки итерации (`iter-N`) по шаблону `<тип>/<модуль-или-задача>`:
  * `feat/<название>` — разработка нового модуля, экрана или функциональности (например, `feat/core-uikit`, `feat/core-database`, `feat/navigation-setup`);
  * `refactor/<название>` — рефакторинг архитектуры или вынос кода в модуль (например, `refactor/extract-core-model`);
  * `fix/<название>` — исправление багов и дефектов вёрстки/логики;
  * `docs/<название>` — обновление документации и отчётов.
* Слияние изменений:
  * Готовая подзадача вливается в ветку итерации (`iter-N`) через Pull Request.
  * Полностью завершённая итерация вливается в `main` через итоговый Pull Request итерации.

### 4. Правила оформления коммитов (Conventional Commits)
Каждый коммит должен иметь строгую двухчастную структуру: **заголовок в одну строку** и **подробное описание списком** через пустую строку.

**Формат:**

```text
<тип>(<модуль/область>): <краткое описание сути изменений в одну строку>

- Подробный пункт 1: что именно было создано или изменено.
- Подробный пункт 2: какие компоненты, модели или зависимости затронуты.
- Подробный пункт 3: причина изменений или архитектурная деталь.
```

**Допустимые типы (<тип>):**

* `feat` — добавление новой функциональности, моделей, экранов или слоёв;
* `refactor` — изменение структуры кода без изменения внешнего поведения;
* `fix` — исправление ошибок и багов;
* `build` / `chore` — настройка Gradle, обновление зависимостей в `libs.versions.toml`, конфигурация проекта;
* `docs` — обновление `README.md` или отчётов в папке `iterations/`;
* `ui` / `style` — вёрстка компонентов, правка тем, цветов и отступов;
* `test` — добавление или обновление модульных и инструментальных тестов.

**Пример правильного коммита:**
```agsl
feat(core-uikit): создал базовую дизайн-систему и тему приложения

- Настроена цветовая палитра Material 3 для светлой и тёмной тем.
- Определены стили типографики и формы компонентов.
- Созданы переиспользуемые компоненты AppButton и CategoryBadge.
```

```agsl
feat(core-database): реализовал сущности Room и интерфейсы DAO

- Описаны таблицы AccountEntity, CategoryEntity и TransactionEntity.
- Реализованы TypeConverters для сохранения дат и перечислений.
- Настроен интерфейс AppDatabase с версионированием.
```

---

## ⚙️ Сборка и запуск проекта

1. Клонируйте репозиторий:
   ```bash
   git clone https://github.com/krus-ling/financetracker.git
   ```
2. Откройте проект в Android Studio.
3. Дождитесь завершения синхронизации Gradle (требуется JDK 17+).
4. Запустите конфигурацию `app` на эмуляторе или физическом устройстве с Android 10 (API 29) или выше.
