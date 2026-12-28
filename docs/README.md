# 📚 Документация проекта «Трекер личных финансов»

Добро пожаловать в базу знаний и архитектурную документацию проекта. Ниже представлены подробные руководства по ключевым слоям приложения.

---

## 📑 Разделы документации

1. [**🎨 UI Kit и Дизайн-система (`docs/uikit-components.md`)**](uikit-components.md)
   - Архитектурные правила построения компонентов.
   - Каталог всех UI-элементов: карточки счетов, чипы категорий, специализированные поля ввода, кнопки, пружинный селектор типа операции, компонент денежной суммы и базовая адаптивная шторка `AppFormBottomSheet`.
   - Оптимизация производительности: утилита `AmountFormatter`, исключение лишних рекомпозиций и нагрузки на GC.

2. [**🗄️ База данных и слой хранения (`docs/database-architecture.md`)**](database-architecture.md)
   - Схема таблиц Room (`accounts`, `categories`, `transactions`).
   - Внешние ключи (Foreign Keys), каскадное удаление и защита от рассинхронизации.
   - Атомарность операций через `appDatabase.withTransaction`.
   - Безопасная инициализация базы без гонок потоков и автопосев категорий.
   - Внедрение зависимостей через Koin (`databaseModule`).

3. [**🏛️ Общая архитектура приложения (`docs/app-architecture.md`)**](app-architecture.md)
   - Многомодульная структура (`:app`, `:feature:home`, `:core:database`, `:core:uikit`, `:core:model`).
   - Однонаправленный поток данных (Unidirectional Data Flow) и связка `Flow` $\rightarrow$ `HomeViewModel` $\rightarrow$ `StateFlow` $\rightarrow$ `Compose`.
   - Паттерн Stateful/Stateless для `MainScaffold` и быстрая работа Compose Preview.
   - Цепочки вызова модальных окон (BottomSheet Chaining) и адаптивный Edge-to-Edge дизайн.

4. [**🧠 Быстрый ввод текста и голоса (`docs/fast-input-nlp-architecture.md`)**](fast-input-nlp-architecture.md)
   - 7-стадийный пайплайн `FastTransactionParser` и защита от коллизии дат/сумм.
   - 4-уровневый Entity Matcher (стемминг, Дамерау-Левенштейн, Room-память, On-Device BERT ONNX).

5. [**🔍 Архитектурный аудит и бэклог техдолга (`docs/architecture-audit.md`)**](architecture-audit.md)
   - Выявленные недочёты в коде с оценкой серьёзности (`Double` для денег, тихие ошибки, God-объекты, тестируемость) и пошаговым планом исправления.
   - Отложенные задачи на будущие итерации (Detekt, `build-logic`, харденинг Room, Baseline Profiles).

6. [**🛡️ Аудит безопасности (`docs/security-audit.md`)**](security-audit.md)
   - Проверка манифестов, хранения данных, release-сборки, зависимостей и CI с оценкой рисков и статусом находок.

7. [**🎨 UI/UX, One UI 9 и Performance-аудит (`docs/ui-ux-performance-audit.md`)**](ui-ux-performance-audit.md)
   - Причины лагов истории на Главной (`HomeScreen`, виртуализация дней, индексы Room, `@Immutable`), находки по UX/доступности, фрагментация стиля, соответствие One UI 9 и приоритетный план работ.

---

## 📌 Отчёты по итерациям

- [Итерация 1: Формирование ТЗ и прототипирование](../iterations/iteration-1/README.md)
- [Итерация 2: Scaffolding, зависимости и чистая архитектура](../iterations/iteration-2/README.md)
- [Итерация 3: Многомодульность, Room DB и навигация](../iterations/iteration-3/README.md)
- [Итерация 4: Дашборд, счета и бюджеты](../iterations/iteration-4/README.md)
