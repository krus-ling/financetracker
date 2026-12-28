package com.example.financetracker.core.uikit.theme

import androidx.compose.ui.graphics.Color

/* ==========================================================================
   1. Brand & Primary Colors (Брендовые и основные цвета)
   ========================================================================== */
val Primary = Color(0xFF126352)          // Основной изумрудный акцентный цвет (--color-primary)
val PrimaryStrong = Color(0xFF0C483B)    // Тёмно-изумрудный для состояний hover/active (--color-primary-strong)
val PrimarySoft = Color(0xFFDFF0EC)      // Светлый изумрудный для плашек, выбранных элементов и табов (--color-primary-soft)
val PrimaryTint = Color(0xFFEFF7F5)      // Очень светлый изумрудный тинт для фонов иконки EmptyState (--color-primary-tint)
val OnPrimary = Color(0xFFFFFFFF)        // Белый текст/иконки на основном фоне (--color-on-primary)
val OnPrimary2 = Color(0xFFB3DDD3)       // Второстепенный текст на тёмном/брендовом фоне (--color-on-primary-2)

val BrandDark = Color(0xFF156352)            // Глубокий изумруд для залитых акцентов в тёмной теме (баланс, FAB, кнопки)
val OnBrandDark = Color(0xFFF4F7F6)          // Светлый текст/иконки на BrandDark
val PrimaryContainerDark = Color(0xFF1B3831) // Мягкий изумрудный контейнер в тёмной теме
val OnPrimaryDark = Color(0xFF0C1714)        // Тёмный текст на PrimaryAccentDark

/* ==========================================================================
   2. Surfaces & Backgrounds (Фоны и поверхности - Светлая тема)
   ========================================================================== */
val SurfaceBgLight = Color(0xFFF6F6F8)   // Основной подложечный фон экранов (--color-bg)
val SurfaceLight = Color(0xFFFFFFFF)     // Фон карточек, диалогов и плашек (--color-color-surface)
val Surface2Light = Color(0xFFEFEFF2)   // Второстепенный фон (hover, второстепенные контейнеры) (--color-surface-2)
val Surface3Light = Color(0xFFE5E6EB)   // Фон отключенных элементов и трека прогресса (--color-surface-3)
val SurfaceStageLight = Color(0xFFE9EAEE)// Фон внешней подложки макета (--color-stage)

/* ==========================================================================
   3. Surfaces & Backgrounds (Фоны и поверхности - Темная тема)
   ========================================================================== */
val SurfaceBgDark = Color(0xFF111214)    // Основной графитовый фон экранов в тёмной теме (One UI 9)
val SurfaceDark = Color(0xFF1B1C1F)      // Фон карточек и диалогов в тёмной теме
val Surface2Dark = Color(0xFF24262A)     // Второстепенный фон в тёмной теме
val Surface3Dark = Color(0xFF2E3136)     // Фон отключенных элементов в тёмной теме

/* ==========================================================================
   4. Text & Ink Colors (Цвета текста и иконок)
   ========================================================================== */
val TextPrimary = Color(0xFF18191B)      // Основной цвет текста (также используется для расходов в AmountText)
val InkPrimary = Color(0xFF18191B)       // Основной текст и заголовки (--color-ink)
val InkSecondary = Color(0xFF5C5F66)     // Второстепенный текст и подписи (--color-ink-2)
val InkTertiary = Color(0xFF8C9099)      // Третичный текст (плейсхолдеры, иконки) (--color-ink-3)
val InkDisabled = Color(0xFFB6B9C0)      // Текст и элементы в состоянии disabled (--color-ink-4)

val PrimaryAccentDark = Color(0xFF58B69D)  // Спокойный изумрудный акцент для иконок/текста в тёмной теме
val IncomeGreenDark = Color(0xFF58B69D)    // Единый тон с PrimaryAccentDark для доходов в тёмной теме
val TransferBlueDark = Color(0xFF6AA1F8)   // Осветлённый синий для переводов в тёмной теме
val WarnDark = Color(0xFFE8A449)           // Осветлённый оранжевый для предупреждений в тёмной теме

// Аналоги для темной темы
val InkPrimaryDark = Color(0xFFECEEF0)   // Основной текст в темной теме
val InkSecondaryDark = Color(0xFF9DA1A8) // Второстепенный текст в темной теме

/* ==========================================================================
   5. Borders & Lines (Границы и разделители)
   ========================================================================== */
val Line = Color(0xFFE4E4E8)             // Легкие границы и разделители (--color-line)
val LineStrong = Color(0xFFD0D2D9)       // Выраженные границы ввода (TextField) (--color-line-strong)
val LineDark = Color(0xFF303338)         // Разделители в темной теме

/* ==========================================================================
   6. Semantic Financial Colors (Семантические цвета финансовых операций)
   ========================================================================== */
// Доходы (Income)
val IncomeGreen = Color(0xFF17755E)      // Зеленый цвет для сумм и иконки дохода (INCOME) (--color-income)
val IncomeSoft = Color(0xFFE1F2ED)       // Светло-зеленый фон бейджей дохода (--color-income-soft)

// Расходы (Expense)
val Expense = Color(0xFFC9403A)          // Красный цвет для ошибок и кнопок удаления (--color-expense)
val ExpenseSoft = Color(0xFFFBE9E8)      // Светло-красный фон бейджей и предупреждений (--color-expense-soft)
/** Цвет текста ошибки в тёмной теме. */
val ExpenseDark = Color(0xFFF07268)
/** Контрастный текст на залитой поверхности [ExpenseDark]. */
val OnErrorDark = Color(0xFF2B0B09)

// Переводы (Transfer)
val TransferBlue = Color(0xFF2D68CE)     // Синий цвет для операций перевода (TRANSFER) (--color-transfer)
val TransferSoft = Color(0xFFE5EEFC)     // Светло-синий фон бейджей перевода (--color-transfer-soft)

// Предупреждения (Warn)
val Warn = Color(0xFFC97A16)             // Оранжевый цвет предупреждений и оффлайн-индикатора (--color-warn)
val WarnSoft = Color(0xFFFCF0DE)         // Светло-оранжевый фон бейджей предупреждений (--color-warn-soft)

// Затемнение подложки диалогов
val Scrim = Color(0x6C111214)            // Полупрозрачное затемнение (42% opacity) (--color-scrim)

// Акцентный цвет счёта по умолчанию (звёздочка)
val StarGold = Color(0xFFFFB800)

/* ==========================================================================
   7. Category Palette (Палитра категорий и сегментов аналитики)
   ========================================================================== */
val Category1 = Color(0xFF0F7A5F)        // Изумрудный (--color-cat-1)
val Category2 = Color(0xFFE0892B)        // Оранжевый (--color-cat-2)
val Category3 = Color(0xFF3A74D6)        // Синий (--color-cat-3)
val Category4 = Color(0xFF8B5CC7)        // Фиолетовый (--color-cat-4)
val Category5 = Color(0xFFD4594D)        // Кораллово-красный (--color-cat-5)
val Category6 = Color(0xFF1E9BB0)        // Бирюзовый (--color-cat-6)
val Category7 = Color(0xFFC9A227)        // Желтый / Золотистый (--color-cat-7)
val Category8 = Color(0xFFC4508F)        // Пурпурно-розовый (--color-cat-8)
val Category9 = Color(0xFF6D7F3A)        // Оливковый (--color-cat-9)
val Category10 = Color(0xFF7C8784)       // Серый (--color-cat-10)

/**
 * Список цветов категорий для динамического назначения по индексу в диаграммах и списках
 */
val CategoryPalette = listOf(
    Category1,
    Category2,
    Category3,
    Category4,
    Category5,
    Category6,
    Category7,
    Category8,
    Category9,
    Category10
)