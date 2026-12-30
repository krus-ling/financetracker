# 📚 Документация проекта Лимито

База знаний и техническая документация проекта. Продуктовое описание для пользователей находится в корневом [README.md](../README.md).

---

## 📑 Разделы документации

1. [**🛠 Руководство разработчика (`docs/development.md`)**](development.md)
   - Актуальный стек и версии библиотек (`libs.versions.toml`), карта итераций 1–9, сборка flavor/AAB/ABI-сплитов, тесты, правила веток и коммитов.

2. [**🚀 Чеклист публикации `v1.0.0` (`docs/store-release-checklist.md`)**](store-release-checklist.md)
   - Команды сборки для RuStore, Google Play, Galaxy Store и GitHub Releases, R8 `mapping.txt`, справка для Data Safety, smoke-тест и фиксация тега `v1.0.0`.

3. [**🔒 Политика конфиденциальности (`docs/privacy-policy.md`)**](privacy-policy.md)
   - Публичная Markdown-версия политики конфиденциальности Лимито (синхронизирована с `legal_strings.xml`) для ссылок в карточках магазинов.

4. [**📋 Сводный отчёт по аудитам (`docs/audit-summary.md`)**](audit-summary.md)
   - Единый актуальный трекер по безопасности, Room, производительности, доступности, UX и стилю; итоги закрытия волн Итерации 8 и `PERF-4` в Итерации 9.

5. [**🏛️ Общая архитектура приложения (`docs/app-architecture.md`)**](app-architecture.md)
   - 9 Gradle-модулей (включая `:baselineprofile`), 6 Koin-модулей, 4 `store`-flavor, 10 ViewModel, двухуровневая навигация (4 вкладки `HorizontalPager` + Navigation 3 с 9 маршрутами), поток данных UDF.

6. [**🗄️ База данных и слой хранения (`docs/database-architecture.md`)**](database-architecture.md)
   - Схема таблиц Room **v16** (`exportSchema = true`), внешние ключи, снимки удалённых счетов и категорий, скрытие категорий (`isHidden`), транзакционность, `BackupRestoreRepository` и DataStore `AppSettings`.

7. [**🎨 UI Kit и Дизайн-система (`docs/uikit-components.md`)**](uikit-components.md)
   - Каталог компонентов `:core:uikit`: тема One UI 9, 53 Lucide-иконки `AppIcons`, `UserAvatar`, `ScrollEdgeFade`, `AppFormBottomSheet`, `AppInfoBottomSheet`, `AppDatePickerSheet`, `AppSnackbarHost`, `GroupedCardRow`, `AmountCalculatorKeyboard`, `VoiceInputOverlay`.

8. [**🧠 Быстрый ввод текста и голоса (`docs/fast-input-nlp-architecture.md`)**](fast-input-nlp-architecture.md)
   - 7-стадийный пайплайн `FastTransactionParser`, 4-уровневый Entity Matcher и On-Device BERT (ONNX Runtime).

---

## 📌 Отчёты по итерациям

- [Итерация 1: Формирование ТЗ и прототипирование](../iterations/iteration-1/README.md)
- [Итерация 2: Scaffolding, зависимости и чистая архитектура](../iterations/iteration-2/README.md)
- [Итерация 3: Многомодульность, Room DB и навигация](../iterations/iteration-3/README.md)
- [Итерация 4: Дашборд, счета и бюджеты](../iterations/iteration-4/README.md)
- [Итерация 5: Быстрый ввод, ONNX, кастомизация категорий и UX](../iterations/iteration-5/README.md)
- [Итерация 6: Полный CRUD операций, корзина, снимки счетов и скрытие баланса](../iterations/iteration-6/README.md)
- [Итерация 7: `Money`, Аналитика, Динамика, калькулятор, голос, экспорт и One UI 9](../iterations/iteration-7/README.md)
- [Итерация 8: Релизная безопасность, R8, оптимизация ленты, календарь One UI 9 и восстановление бэкапов](../iterations/iteration-8/README.md)
- [Итерация 9: Ребрендинг «Лимито», store-flavors, Baseline Profile и релиз `v1.0.0`](../iterations/iteration-9/README.md)
