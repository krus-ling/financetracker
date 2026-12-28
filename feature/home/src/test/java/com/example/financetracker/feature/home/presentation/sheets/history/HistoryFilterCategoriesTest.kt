package com.example.financetracker.feature.home.presentation.sheets.history

import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тесты отбора частых категорий для шторки фильтров истории. */
class HistoryFilterCategoriesTest {

    private val expenseCategories = (1..8).map { index ->
        Category(
            id = "exp_$index",
            name = "Расход $index",
            type = CategoryType.EXPENSE,
            iconRes = "ic_category_groceries",
        )
    }

    private val incomeCategories = (1..2).map { index ->
        Category(
            id = "inc_$index",
            name = "Доход $index",
            type = CategoryType.INCOME,
            iconRes = "ic_category_salary",
        )
    }

    private val allCategories = expenseCategories + incomeCategories

    @Test
    fun collapsed_returnsTopSixAndHiddenCount() {
        val result = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = null,
            selectedCategoryIds = emptySet(),
            expanded = false,
        )

        assertEquals(allCategories.take(6).map { it.id }, result.visible.map { it.id })
        assertEquals(4, result.hiddenCount)
        assertFalse(result.canCollapse)
    }

    @Test
    fun collapsed_keepsSelectedCategoryOutsideTopSixVisibleInOriginalOrder() {
        val result = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = null,
            selectedCategoryIds = setOf("exp_8"),
            expanded = false,
        )

        assertEquals(listOf("exp_1", "exp_2", "exp_3", "exp_4", "exp_5", "exp_6", "exp_8"), result.visible.map { it.id })
        assertEquals(3, result.hiddenCount)
        assertFalse(result.canCollapse)
    }

    @Test
    fun expanded_returnsAllCategoriesAndAllowsCollapsingWhenExtrasExist() {
        val result = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = null,
            selectedCategoryIds = emptySet(),
            expanded = true,
        )

        assertEquals(allCategories.map { it.id }, result.visible.map { it.id })
        assertEquals(0, result.hiddenCount)
        assertTrue(result.canCollapse)
    }

    @Test
    fun expanded_disablesCollapseWhenEveryCategoryIsSelected() {
        val result = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = null,
            selectedCategoryIds = allCategories.mapTo(mutableSetOf()) { it.id },
            expanded = true,
        )

        assertEquals(allCategories.map { it.id }, result.visible.map { it.id })
        assertEquals(0, result.hiddenCount)
        assertFalse(result.canCollapse)
    }

    @Test
    fun filtersByTransactionTypeAndHidesCategoriesForTransfer() {
        val expenses = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = TransactionType.EXPENSE,
            selectedCategoryIds = emptySet(),
            expanded = false,
        )
        val incomes = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = TransactionType.INCOME,
            selectedCategoryIds = emptySet(),
            expanded = false,
        )
        val transfers = resolveVisibleFilterCategories(
            categories = allCategories,
            selectedType = TransactionType.TRANSFER,
            selectedCategoryIds = setOf("exp_1"),
            expanded = true,
        )

        assertEquals(expenseCategories.take(6).map { it.id }, expenses.visible.map { it.id })
        assertEquals(2, expenses.hiddenCount)
        assertEquals(incomeCategories.map { it.id }, incomes.visible.map { it.id })
        assertEquals(0, incomes.hiddenCount)
        assertFalse(incomes.canCollapse)
        assertTrue(transfers.visible.isEmpty())
        assertEquals(0, transfers.hiddenCount)
        assertFalse(transfers.canCollapse)
    }

    @Test
    fun sixOrFewerCategories_neverShowToggleChip() {
        val smallList = allCategories.take(6)

        val collapsed = resolveVisibleFilterCategories(
            categories = smallList,
            selectedType = null,
            selectedCategoryIds = emptySet(),
            expanded = false,
        )
        val expanded = resolveVisibleFilterCategories(
            categories = smallList,
            selectedType = null,
            selectedCategoryIds = emptySet(),
            expanded = true,
        )

        assertEquals(smallList.map { it.id }, collapsed.visible.map { it.id })
        assertEquals(0, collapsed.hiddenCount)
        assertFalse(collapsed.canCollapse)
        assertEquals(smallList.map { it.id }, expanded.visible.map { it.id })
        assertEquals(0, expanded.hiddenCount)
        assertFalse(expanded.canCollapse)
    }
}
