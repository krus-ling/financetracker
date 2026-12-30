# 🚀 Чеклист публикации Лимито `v1.0.0`

Практическое руководство для релиза **Лимито** (`ru.krusling.limito`, `versionCode = 3`, `versionName = "1.0.0"`) в RuStore, Google Play, Samsung Galaxy Store и GitHub Releases.

---

## 1. Проверки перед сборкой

- [x] `applicationId` переведён на `ru.krusling.limito`.
- [x] `versionCode = 3`, `versionName = "1.0.0"` в [app/build.gradle.kts](../app/build.gradle.kts).
- [x] Все unit-тесты проходят (**264 / 264**, 0 ошибок, 0 пропусков).
- [x] Все 4 release-манифеста проверены: отсутствуют `INTERNET`, `ACCESS_NETWORK_STATE`, `TelemetryInitializer` и `PreviewActivity`.
- [x] Сгенерирован и сохранён необфусцированный Baseline Profile + Startup Profile в `app/src/main/baselineProfiles/`.
- [ ] **Резервная копия ключей подписи:** убедитесь, что `keystore.properties` и release-файл `*.jks` / `*.keystore` сохранены в надёжном внешнем хранилище (не в Git!). Потеря ключа заблокирует обновление приложения в RuStore и Galaxy Store (в Google Play при включённом Play App Signing можно запросить сброс upload-ключа).

---

## 2. Сборка артефактов для площадок

Все команды выполняются в Windows PowerShell из корня репозитория (последовательно, не параллельно):

| Площадка | Команда сборки | Артефакт и ориентировочный размер | R8 `mapping.txt` |
| :--- | :--- | :--- | :--- |
| **RuStore** | `.\gradlew.bat :app:bundleRustoreRelease --build-cache` | `app/build/outputs/bundle/rustoreRelease/app-rustore-release.aab` (~79.3 МБ контейнер; ~32 МБ загрузка / ~56 МБ на диске для `arm64-v8a`) | `app/build/outputs/mapping/rustoreRelease/mapping.txt` |
| **Google Play** | `.\gradlew.bat :app:bundleGooglePlayRelease --build-cache` | `app/build/outputs/bundle/googlePlayRelease/app-googlePlay-release.aab` (~79.3 МБ контейнер) | `app/build/outputs/mapping/googlePlayRelease/mapping.txt` |
| **Samsung Galaxy Store** | `.\gradlew.bat :app:assembleGalaxyStoreRelease -PenableAbiSplits=true --build-cache` | `app/build/outputs/apk/galaxyStore/release/` (ABI-сплиты; `arm64-v8a` ~56 МБ) | `app/build/outputs/mapping/galaxyStoreRelease/mapping.txt` |
| **GitHub Releases (`standalone`)** | `.\gradlew.bat :app:assembleStandaloneRelease -PenableAbiSplits=true --build-cache` | `app/build/outputs/apk/standalone/release/` (`arm64-v8a` ~56.1 МБ, `armeabi-v7a` ~46.1 МБ, `x86_64` ~64.4 МБ, `universal` ~165.4 МБ) | `app/build/outputs/mapping/standaloneRelease/mapping.txt` |

> **Замечание по размеру `.aab`:** в `.aab` упакованы все 4 архитектуры ONNX Runtime и метаданные `BUNDLE-METADATA` (R8 mapping, таблицы символов, профили), сжатые DEFLATE. Стору отдаётся весь контейнер (~79 МБ), а пользователь на `arm64-v8a` скачивает только свой сплит (~32 МБ по сети, ~56 МБ на устройстве).

> Сохраняйте `mapping.txt` каждого опубликованного релиза для расшифровки возможных стектрейсов.

---

## 3. Справка для карточки приложения и Data Safety

| Поле | Значение |
| :--- | :--- |
| **Название в сторе** | `Лимито — трекер финансов` |
| **Название под иконкой** | `Лимито` |
| **Имя пакета (`applicationId`)** | `ru.krusling.limito` |
| **Иконка 512×512 PNG** | [docs/store-assets/ic_limito_512.png](store-assets/ic_limito_512.png) |
| **Минимальная ОС** | Android 10 (API 29) |
| **Целевая ОС** | Android 17 (API 37) |
| **Реклама / встроенные покупки** | Нет |
| **Аккаунты / регистрация** | Нет |
| **Контактный email** | `gurecznyruble2@gmail.com` |
| **Политика конфиденциальности** | [docs/privacy-policy.md](privacy-policy.md) |

> **Важно про ссылку на политику конфиденциальности:** RuStore, Google Play и Galaxy Store требуют публичную **HTTPS-ссылку**, доступную модераторам без авторизации. Если репозиторий на GitHub приватный, опубликуйте текст из `docs/privacy-policy.md` через GitHub Pages, отдельный публичный репозиторий или публичный Gist.

### Декларация данных и разрешений (Data Safety)
- **Сетевые разрешения:** отсутствуют (`INTERNET` и `ACCESS_NETWORK_STATE` удалены из release-манифеста).
- **Сбор и передача данных разработчику / третьим лицам:** **не ведётся** (0 телеметрии, 0 аналитики, 0 облачных серверов).
- **Чувствительные разрешения:** только опциональное `RECORD_AUDIO` — запрашивается исключительно при нажатии пользователем кнопки голосового ввода; само приложение аудио не записывает и не сохраняет.
- **Системный бэкап:** Android Auto Backup разрешён только при включённом сквозном шифровании устройства (`disableIfNoEncryptionCapabilities="true"`).

---

## 4. Smoke-тест на реальном устройстве перед отправкой

- [ ] Чистая установка release-сборки (`arm64-v8a`) на физическое устройство.
- [ ] Обновление поверх `0.8.0-beta.1` (`versionCode = 2` → `3`): счета, операции, категории, лимиты и настройки сохраняются.
- [ ] Холодный старт: корректный системный SplashScreen без миганий и падений.
- [ ] Быстрый текстовый ввод (ONNX-модель под R8) распознаёт сумму, категорию и счёт.
- [ ] Голосовой ввод: при отказе и повторном нажатии показывается поясняющий rationale-диалог `RECORD_AUDIO`.
- [ ] Экспорт `CSV` и `JSON`, восстановление резервной копии с предпросмотром.
- [ ] Экран «О приложении»: версия `1.0.0`, Политика конфиденциальности, Условия использования, Лицензии (включая `SplashScreen` и `ProfileInstaller`).
- [ ] Светлая и тёмная темы, системный крупный шрифт `130%`.

---

## 5. Фиксация релиза в Git

После проверки и мержа PR `docs/release-v1` → `iter-9` и финального PR `iter-9` → `main`:

```powershell
git checkout main
git pull origin main
git tag -a v1.0.0 -m "Релиз Лимито v1.0.0"
git push origin v1.0.0
```
