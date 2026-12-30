# 🚀 Итерация 9: Ребрендинг «Лимито», store-flavors, Baseline Profile и релиз `v1.0.0`

## 🎯 Цели итерации

1. **Ребрендинг и идентификатор пакета:** переименовать приложение в **Лимито**, перевести `applicationId` и внутренние пакеты с `com.example.financetracker` на `ru.krusling.limito`.
2. **Фирменная иконка и экран «О приложении»:** добавить адаптивную/монохромную иконки, `ic_splash_logo`, иконку для сторов `512×512`, обновить `AboutScreen` и продуктовый `README.md`.
3. **CI и процесс PR:** упростить шаблон PR, улучшить автозаполнение `pr-autofill.yml`, ускорить `android-ci.yml` кэшем Gradle и проверками release-манифестов.
4. **Мультимагазинность и In-App Updates:** разделить сборку на 4 `productFlavors` (`standalone`, `rustore`, `googlePlay`, `galaxyStore`), реализовать компактный баннер обновлений в стиле One UI 9 без добавления `INTERNET` в манифест.
5. **Производительность и размер поставки:** настроить `.aab` и опциональные ABI-сплиты, подключить `profileinstaller` и `:baselineprofile`, собрать необфусцированный Baseline Profile + Startup Profile.
6. **Подготовка к публикации `v1.0.0`:** поднять `versionCode = 3` / `versionName = "1.0.0"`, подготовить `docs/privacy-policy.md`, `docs/store-release-checklist.md` и синхронизировать всю документацию проекта.

---

## 📋 Детализированный чеклист задач

### Этап 1 — Ребрендинг и миграция пакета (PR #59 — `refactor/rebrand-and-package`)
- [x] Переименовано приложение в **Лимито**, переведены `applicationId` и внутренние пакеты на `ru.krusling.limito` (без `com.example`).
- [x] В Политике конфиденциальности и Условиях использования блок реквизитов приложения и разработчика перенесён вниз экрана.

### Этап 2 — Иконка приложения и витрина (PR #60 — `feat/app-icon`)
- [x] Добавлена адаптивная иконка (кошелёк с мятной картой), монохромная версия, `ic_splash_logo`, `LimitoBrandIcon`, `mipmap-*` WebP и `app/src/main/ic_limito_512.png`.
- [x] Переработан hero-блок на `AboutScreen`, обновлён пользовательский `README.md` (с иконкой, без технического раздела).
- [x] Разрешён перенос длинных заголовков в 2 строки в `ProfileItemCard` и `CollapsibleTopBar`.

### Этап 2.5 — Улучшение GitHub CI и шаблона PR (PR #61 — `ci/improve-workflows`)
- [x] Упрощён `.github/PULL_REQUEST_TEMPLATE.md` (оставлен раздел `## Что сделано`).
- [x] Доработан `pr-autofill.yml` для автоматического заполнения изменений и затронутых областей.
- [x] Включён `org.gradle.caching=true`, добавлены быстрый пропуск docs-only PR, сводная таблица JUnit-тестов и проверка release-манифестов на запрещённые разрешения.

### Этап 3 — Store-flavors и In-App Updates (PR #62 — `feat/store-flavors-and-updates`)
- [x] Добавлены 4 `productFlavors` измерения `store`: `standalone` (default), `rustore`, `googlePlay`, `galaxyStore`.
- [x] Реализованы `AppUpdateState`, `dismissedUpdateVersionCode` в DataStore, гибридная капсула `AppUpdateBanner` в стиле One UI 9 и иконка `ic_ui_refresh.xml`.
- [x] Подключены изолированные контроллеры обновлений: `RuStoreAppUpdateController` (`10.6.0`), `GooglePlayAppUpdateController` (`2.1.0`) и `NoOpAppUpdateController`, покрыты `AppUpdatePolicyTest`.
- [x] `android-ci.yml` переведён на flavor-aware задачи.

### Этап 4 — Baseline Profile, AAB и ABI-сплиты (PR #63 — `perf/baseline-profile-and-aab`)
- [x] Настроен `bundle` (сплиты по ABI и density, `language.enableSplit = false`) и условный `splits.abi` (`-PenableAbiSplits=true`, `arm64-v8a`, `armeabi-v7a`, `x86_64`, `universal`).
- [x] Подключён `androidx.profileinstaller:1.4.1`, создан модуль `:baselineprofile` (`androidx.baselineprofile:1.5.0`, `benchmark-macro-junit4:1.4.1`, `uiautomator:2.3.0`) и добавлен `baselineprofile/.gitignore`.
- [x] Устранён конфликт AGP 9.5 `optimization { enable = true }` с `nonMinifiedRelease` через `androidComponents.finalizeDsl` — профиль собран без R8-обфускации.
- [x] Сгенерирован и сохранён профиль в `app/src/main/baselineProfiles/` (`baseline-prof.txt` и `startup-prof.txt`, **25 724 строки**, 2 824 392 Б; `Lru/krusling/limito/` — 2 954 строки, `Landroidx/compose/` — 15 351, `Landroidx/room/` — 479, `Lorg/koin/` — 347).
- [x] В `android-ci.yml` добавлена сборка `:app:bundleRustoreRelease` и `:app:bundleGooglePlayRelease` для `main` / `workflow_dispatch`.
- [x] Замеры артефактов:
  - `app-googlePlay-release.aab`: `79.25 MB` (`baseline.prof`: 11 452 Б, `baseline.profm`: 673 Б);
  - `app-rustore-release.aab`: `79.32 MB` (`baseline.prof`: 10 327 Б, `baseline.profm`: 671 Б);
  - `app-standalone-arm64-v8a-release.apk`: **`56.14 MB`** (vs `universal`: `165.38 MB`; `armeabi-v7a`: `46.08 MB`; `x86_64`: `64.38 MB`), несжатый `assets/dexopt/baseline.prof` (11 474 Б).

### Этап 5 — Финальная документация и релиз `v1.0.0` (`docs/release-v1`)
- [x] Поднята версия в `app/build.gradle.kts` (`versionCode = 3`, `versionName = "1.0.0"`), обновлено превью `AboutScreen` и список компонентов AndroidX в `LicensesScreen` (`SplashScreen`, `ProfileInstaller`).
- [x] Созданы `docs/privacy-policy.md` и `docs/store-release-checklist.md`.
- [x] Обновлены `README.md`, `PROJECT_STRUCTURE.md`, `docs/README.md`, `docs/development.md`, `docs/app-architecture.md` и `docs/audit-summary.md` (`PERF-4` закрыт).

---

## 🛠 Технологические решения и архитектурные находки

1. **AGP 9.5 + `androidx.baselineprofile:1.5.0`:** новый DSL `optimization { enable = true }` не сбрасывается плагином `baselineprofile` автоматически для `nonMinifiedRelease`, из-за чего профиль изначально попадал под R8-обфускацию. Явный сброс `bt.optimization { enable = false }` через `androidComponents.finalizeDsl` гарантирует чистый, человекочитаемый профиль.
2. **Контейнер `.aab` vs доставка пользователю:** `.aab` (~79.3 МБ) содержит все 4 ABI ONNX Runtime и `BUNDLE-METADATA` (mapping, символы, профили), сжатые DEFLATE. Для `arm64-v8a` стор отдаёт пользователю только свой сплит (~32 МБ по сети, ~56 МБ на диске).
3. **Офлайн-интеграция In-App Updates:** `RuStoreAppUpdateController` и `GooglePlayAppUpdateController` общаются с установленными магазинами по IPC без добавления `INTERNET` в release-манифест приложения.
4. **План после `v1.0.0`:** вынесение ONNX-модели и NLP в отдельный модуль (`:core:nlp` / `:core:ai`), когда появится второй потребитель или переход на KMP, а также `DEV-1` (Detekt / ktlint / Convention Plugins).
