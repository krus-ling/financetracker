package com.example.financetracker.core.uikit.components.category

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.R
import java.util.Locale

/**
 * Описание визуального стиля категории: иконка, цвет подложки и цвет контура.
 */
data class CategoryStyle(
    @DrawableRes val iconResId: Int,
    val backgroundColor: Color,
    val iconColor: Color
)

/**
 * Элемент каталога иконок для выбора при создании категории.
 */
data class CategoryIconOption(
    val key: String,
    @DrawableRes val iconResId: Int,
    val defaultStyle: CategoryStyle
)

/**
 * Предустановленная пара цветов: цвет фона кружка и парный контрастный цвет штриха.
 */
data class CategoryColorPreset(
    val backgroundColor: Color,
    val defaultIconColor: Color
)

/**
 * Реестр стилей и иконок категорий.
 *
 * Поддерживает:
 * - системные ключи (`"ic_category_groceries"`) и устаревшие алиасы (`"shopping_cart"`);
 * - все 64 пользовательские иконки категории;
 * - кастомные цвета в формате `"<iconKey>|<BG_HEX>|<FG_HEX>"`.
 */
object CategoryStyleRegistry {

    const val DefaultIconKey = "ic_category_groceries"

    // =========================================================================
    // 1. Базовые стили системных категорий (обратная совместимость)
    // =========================================================================

    val Groceries = CategoryStyle(R.drawable.ic_category_groceries, Color(0xFFD3E7E0), Color(0xFF0F5C4A))
    val Cafe = CategoryStyle(R.drawable.ic_category_cafe, Color(0xFFFAEEE1), Color(0xFFE0892B))
    val Transport = CategoryStyle(R.drawable.ic_category_transport, Color(0xFFE7EEFA), Color(0xFF3A74D6))
    val Housing = CategoryStyle(R.drawable.ic_category_housing, Color(0xFFF1EBF8), Color(0xFF8B5CC7))
    val Internet = CategoryStyle(R.drawable.ic_category_internet, Color(0xFFE4F3F5), Color(0xFF1E9BB0))
    val Health = CategoryStyle(R.drawable.ic_category_health, Color(0xFFF9EBE9), Color(0xFFD4594D))
    val Entertainment = CategoryStyle(R.drawable.ic_category_entertainment, Color(0xFFF7EAF1), Color(0xFFC4508F))
    val Clothing = CategoryStyle(R.drawable.ic_category_clothing, Color(0xFFF6F0DC), Color(0xFFC9A227))
    val Gifts = CategoryStyle(R.drawable.ic_category_gifts, Color(0xFFEAEDE3), Color(0xFF6D7F3A))
    val Other = CategoryStyle(R.drawable.ic_other, Color(0xFFECEEED), Color(0xFF7C8784))
    val Salary = CategoryStyle(R.drawable.ic_category_salary, Color(0xFFE2EFEB), Color(0xFF0F7A5F))
    val Freelance = CategoryStyle(R.drawable.ic_category_freelance, Color(0xFFE7EEFA), Color(0xFF3A74D6))
    val Percent = CategoryStyle(R.drawable.ic_category_percent, Color(0xFFE4F3F5), Color(0xFF1E9BB0))
    val Cashback = CategoryStyle(R.drawable.ic_category_cashback, Color(0xFFF6F0DC), Color(0xFFC9A227))
    val Settings = CategoryStyle(R.drawable.ic_category_settings, Color.Transparent, Color(0xFF8A928F))
    val Sport = CategoryStyle(R.drawable.ic_category_sport, Color(0xFFE2F4E8), Color(0xFF218C4A))

    // =========================================================================
    // 2. Палитра готовых цветов для шторки создания категории
    // =========================================================================

    val BackgroundPresets: List<CategoryColorPreset> = listOf(
        CategoryColorPreset(Color(0xFFD3E7E0), Color(0xFF0F5C4A)), // Мятный
        CategoryColorPreset(Color(0xFFFAEEE1), Color(0xFFE0892B)), // Янтарный
        CategoryColorPreset(Color(0xFFE7EEFA), Color(0xFF3A74D6)), // Небесный
        CategoryColorPreset(Color(0xFFF1EBF8), Color(0xFF8B5CC7)), // Сиреневый
        CategoryColorPreset(Color(0xFFF9EBE9), Color(0xFFD4594D)), // Коралловый
        CategoryColorPreset(Color(0xFFF7EAF1), Color(0xFFC4508F)), // Розовый
        CategoryColorPreset(Color(0xFFF6F0DC), Color(0xFFC9A227)), // Золотистый
        CategoryColorPreset(Color(0xFFEAEDE3), Color(0xFF6D7F3A)), // Оливковый
        CategoryColorPreset(Color(0xFFECEEED), Color(0xFF56605C)), // Серый
        CategoryColorPreset(Color(0xFF0F5C4A), Color(0xFFFFFFFF))  // Изумрудный насыщенный
    )
    val IconColorPresets: List<Color> = listOf(
        Color(0xFF0F5C4A),
        Color(0xFFE0892B),
        Color(0xFF3A74D6),
        Color(0xFF8B5CC7),
        Color(0xFFD4594D),
        Color(0xFFC4508F),
        Color(0xFFC9A227),
        Color(0xFF6D7F3A),
        Color(0xFF1B2220),
        Color(0xFFFFFFFF)
    )

    // =========================================================================
    // 3. Полный каталог иконок (14 системных + 50 пользовательских)
    // =========================================================================

    private val PickerCatalog: List<CategoryIconOption> = listOf(
        // Базовые (расходы)
        option("ic_category_groceries", Groceries),
        option("ic_category_cafe", Cafe),
        option("ic_category_coffee", R.drawable.ic_category_coffee, BackgroundPresets[1]),
        option("ic_category_fastfood", R.drawable.ic_category_fastfood, BackgroundPresets[4]),
        option("ic_category_bar", R.drawable.ic_category_bar, BackgroundPresets[3]),
        option("ic_category_bakery", R.drawable.ic_category_bakery, BackgroundPresets[6]),
        option("ic_category_fruits", R.drawable.ic_category_fruits, BackgroundPresets[7]),
        option("ic_category_shopping", R.drawable.ic_category_shopping, BackgroundPresets[6]),
        option("ic_category_delivery", R.drawable.ic_category_delivery, BackgroundPresets[1]),
        option("ic_category_transport", Transport),
        option("ic_category_car", R.drawable.ic_category_car, BackgroundPresets[1]),
        option("ic_category_fuel", R.drawable.ic_category_fuel, BackgroundPresets[4]),
        option("ic_category_train", R.drawable.ic_category_train, BackgroundPresets[2]),
        option("ic_category_bike", R.drawable.ic_category_bike, BackgroundPresets[0]),
        option("ic_category_travel", R.drawable.ic_category_travel, BackgroundPresets[2]),
        option("ic_category_trips", R.drawable.ic_category_trips, BackgroundPresets[4]),
        option("ic_category_vacation", R.drawable.ic_category_vacation, BackgroundPresets[6]),
        option("ic_category_housing", Housing),
        option("ic_category_rent", R.drawable.ic_category_rent, BackgroundPresets[3]),
        option("ic_category_electricity", R.drawable.ic_category_electricity, BackgroundPresets[6]),
        option("ic_category_water", R.drawable.ic_category_water, BackgroundPresets[2]),
        option("ic_category_heating", R.drawable.ic_category_heating, BackgroundPresets[4]),
        option("ic_category_repair", R.drawable.ic_category_repair, BackgroundPresets[8]),
        option("ic_category_furniture", R.drawable.ic_category_furniture, BackgroundPresets[7]),
        option("ic_category_internet", Internet),
        option("ic_category_mobile", R.drawable.ic_category_mobile, BackgroundPresets[2]),
        option("ic_category_health", Health),
        option("ic_category_pharmacy", R.drawable.ic_category_pharmacy, BackgroundPresets[4]),
        option("ic_category_doctor", R.drawable.ic_category_doctor, BackgroundPresets[0]),
        option("ic_category_sport", Sport),
        option("ic_category_beauty", R.drawable.ic_category_beauty, BackgroundPresets[5]),
        option("ic_category_care", R.drawable.ic_category_care, BackgroundPresets[3]),
        option("ic_category_pets", R.drawable.ic_category_pets, BackgroundPresets[1]),
        option("ic_category_kids", R.drawable.ic_category_kids, BackgroundPresets[6]),
        option("ic_category_family", R.drawable.ic_category_family, BackgroundPresets[2]),
        option("ic_category_entertainment", Entertainment),
        option("ic_category_clothing", Clothing),
        option("ic_category_gifts", Gifts),
        option("ic_category_subscriptions", R.drawable.ic_category_subscriptions, BackgroundPresets[3]),
        option("ic_category_games", R.drawable.ic_category_games, BackgroundPresets[3]),
        option("ic_category_music", R.drawable.ic_category_music, BackgroundPresets[5]),
        option("ic_category_tickets", R.drawable.ic_category_tickets, BackgroundPresets[1]),
        option("ic_category_photo", R.drawable.ic_category_photo, BackgroundPresets[8]),
        option("ic_category_education", R.drawable.ic_category_education, BackgroundPresets[2]),
        option("ic_category_books", R.drawable.ic_category_books, BackgroundPresets[1]),
        option("ic_category_hobby", R.drawable.ic_category_hobby, BackgroundPresets[5]),
        option("ic_category_garden", R.drawable.ic_category_garden, BackgroundPresets[7]),
        option("ic_category_charity", R.drawable.ic_category_charity, BackgroundPresets[4]),
        option("ic_category_luxury", R.drawable.ic_category_luxury, BackgroundPresets[3]),

        // Финансы и доходы
        option("ic_category_salary", Salary),
        option("ic_category_freelance", Freelance),
        option("ic_category_percent", Percent),
        option("ic_category_cashback", Cashback),
        option("ic_category_investments", R.drawable.ic_category_investments, BackgroundPresets[3]),
        option("ic_category_savings", R.drawable.ic_category_savings, BackgroundPresets[5]),
        option("ic_category_bank", R.drawable.ic_category_bank, BackgroundPresets[2]),
        option("ic_category_dividends", R.drawable.ic_category_dividends, BackgroundPresets[6]),
        option("ic_category_allowance", R.drawable.ic_category_allowance, BackgroundPresets[0]),
        option("ic_category_bills", R.drawable.ic_category_bills, BackgroundPresets[8]),
        option("ic_category_insurance", R.drawable.ic_category_insurance, BackgroundPresets[2]),
        option("ic_category_bonus", R.drawable.ic_category_bonus, BackgroundPresets[1]),
        option("ic_category_debt", R.drawable.ic_category_debt, BackgroundPresets[1]),
        option("ic_category_business", R.drawable.ic_category_business, BackgroundPresets[8]),
        option("ic_category_other", Other)
    )

    private val CatalogByKey: Map<String, CategoryIconOption> = PickerCatalog.associateBy { it.key }

    private val IncomePriorityKeys = listOf(
        "ic_category_salary",
        "ic_category_freelance",
        "ic_category_investments",
        "ic_category_dividends",
        "ic_category_percent",
        "ic_category_cashback",
        "ic_category_bonus",
        "ic_category_savings",
        "ic_category_bank",
        "ic_category_business",
        "ic_category_allowance",
        "ic_category_debt",
        "ic_category_gifts",
        "ic_category_rent",
        "ic_category_bills",
        "ic_category_insurance",
        "ic_category_luxury",
        "ic_category_other"
    )

    private val IncomeCatalog: List<CategoryIconOption> by lazy {
        val prioritySet = IncomePriorityKeys.toSet()
        val prioritized = IncomePriorityKeys.mapNotNull { CatalogByKey[it] }
        val rest = PickerCatalog.filterNot { it.key in prioritySet }
        prioritized + rest
    }

    /**
     * Возвращает полный список из 64 иконок, отсортированный под выбранный тип категории.
     */
    fun getPickerOptions(type: CategoryType): List<CategoryIconOption> {
        return when (type) {
            CategoryType.EXPENSE -> PickerCatalog
            CategoryType.INCOME -> IncomeCatalog
        }
    }

    /**
     * Кодирует выбранную иконку и пользовательские цвета в строку для хранения в БД.
     */
    fun encodeIconRes(
        iconKey: String,
        backgroundColor: Color,
        iconColor: Color
    ): String {
        val baseKey = iconKey.substringBefore('|').ifBlank { DefaultIconKey }
        return "$baseKey|${colorToHex6(backgroundColor)}|${colorToHex6(iconColor)}"
    }

    /**
     * Возвращает только базовый ключ иконки без суффикса цветов.
     */
    fun extractBaseKey(iconRes: String?): String {
        val rawKey = iconRes?.substringBefore('|')?.trim().orEmpty()
        return normalizeLegacyKey(rawKey)
    }

    /**
     * Поиск стиля по строковому идентификатору iconRes (сохраняется в БД).
     * Поддерживает базовые ключи, устаревшие алиасы и кастомные цвета `"key|BG_HEX|FG_HEX"`.
     */
    fun getStyle(iconRes: String?): CategoryStyle {
        val parts = iconRes?.split('|').orEmpty()
        val normalizedKey = normalizeLegacyKey(parts.getOrNull(0)?.trim().orEmpty())
        val baseStyle = when (normalizedKey) {
            "ic_category_settings" -> Settings
            else -> CatalogByKey[normalizedKey]?.defaultStyle ?: Other
        }
        val customBg = parts.getOrNull(1)?.let(::parseColorHex)
        val customFg = parts.getOrNull(2)?.let(::parseColorHex)
        return if (customBg != null || customFg != null) {
            baseStyle.copy(
                backgroundColor = customBg ?: baseStyle.backgroundColor,
                iconColor = customFg ?: baseStyle.iconColor
            )
        } else {
            baseStyle
        }
    }

    /**
     * Мягко адаптирует светлые пастельные подложки категорий под тёмную тему,
     * сохраняя пользовательские тёмные и насыщенные заливки без изменений.
     */
    fun resolveForTheme(
        style: CategoryStyle,
        isDarkTheme: Boolean,
        darkSurface: Color,
    ): CategoryStyle {
        if (!isDarkTheme || style.backgroundColor == Color.Transparent) return style
        val isLightPastel = style.backgroundColor.luminance() > 0.72f
        val isDarkIcon = style.iconColor.luminance() < 0.65f
        return if (isLightPastel && isDarkIcon) {
            style.copy(
                backgroundColor = lerp(darkSurface, style.iconColor, 0.22f),
                iconColor = lerp(style.iconColor, Color.White, 0.30f),
            )
        } else {
            style
        }
    }

    private fun normalizeLegacyKey(key: String): String = when (key) {
        "shopping_cart" -> "ic_category_groceries"
        "restaurant" -> "ic_category_cafe"
        "directions_bus" -> "ic_category_transport"
        "home" -> "ic_category_housing"
        "wifi" -> "ic_category_internet"
        "favorite", "health" -> "ic_category_health"
        "theater_comedy" -> "ic_category_entertainment"
        "shirt" -> "ic_category_clothing"
        "gift" -> "ic_category_gifts"
        "work" -> "ic_category_salary"
        "laptop" -> "ic_category_freelance"
        "coins" -> "ic_category_cashback"
        "ic_other", "more_horiz", "other" -> "ic_category_other"
        else -> key
    }

    private fun option(key: String, style: CategoryStyle): CategoryIconOption {
        return CategoryIconOption(key = key, iconResId = style.iconResId, defaultStyle = style)
    }

    private fun option(
        key: String,
        @DrawableRes iconResId: Int,
        preset: CategoryColorPreset
    ): CategoryIconOption {
        return CategoryIconOption(
            key = key,
            iconResId = iconResId,
            defaultStyle = CategoryStyle(
                iconResId = iconResId,
                backgroundColor = preset.backgroundColor,
                iconColor = preset.defaultIconColor
            )
        )
    }

    internal fun colorToHex6(color: Color): String {
        return String.format(Locale.US, "%06X", color.toArgb() and 0xFFFFFF)
    }

    internal fun parseColorHex(raw: String): Color? {
        val clean = raw.trim().removePrefix("#")
        val argb = when (clean.length) {
            6 -> clean.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> clean.toLongOrNull(16)
            else -> null
        } ?: return null
        return Color(argb)
    }
}