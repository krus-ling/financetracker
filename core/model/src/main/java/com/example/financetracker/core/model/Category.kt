package com.example.financetracker.core.model

data class Category(
    val id: String,
    val name: String,
    val type: CategoryType,
    val iconRes: String,
    val budgetLimit: Money? = null,
    val isSystem: Boolean = false,
    val isHidden: Boolean = false,
) {
    /** Базовая системная категория «Другое», защищённая от скрытия. */
    val isSystemOther: Boolean
        get() = isSystem && name.equals(OTHER_CATEGORY_NAME, ignoreCase = true)

    /** Системную категорию можно скрыть, если это не базовая «Другое». */
    val canBeHidden: Boolean
        get() = isSystem && !isSystemOther

    companion object {
        const val OTHER_CATEGORY_NAME = "Другое"
    }
}