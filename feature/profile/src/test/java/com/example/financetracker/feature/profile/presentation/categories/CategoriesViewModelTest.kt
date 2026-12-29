package com.example.financetracker.feature.profile.presentation.categories

import app.cash.turbine.test
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.error.UiError
import com.example.financetracker.feature.profile.testing.FakeCategoryRepository
import com.example.financetracker.feature.profile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Юнит-тесты [CategoriesViewModel] с использованием [FakeCategoryRepository], [MainDispatcherRule] и Turbine.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var categoryRepository: FakeCategoryRepository

    @Before
    fun setUp() {
        categoryRepository = FakeCategoryRepository()
    }

    private fun createViewModel(): CategoriesViewModel = CategoriesViewModel(
        categoryRepository = categoryRepository
    )

    /**
     * Проверяет первичную загрузку [CategoriesUiState]: смену isLoading с true на false
     * и соответствие загруженного списка категорий данным из репозитория.
     */
    @Test
    fun uiState_loadsCategoriesFromRepository() =
        runTest(mainDispatcherRule.testDispatcher) {
            val sampleCategories = listOf(
                Category(id = "1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food"),
                Category(id = "2", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_salary")
            )
            categoryRepository.setCategories(sampleCategories)

            val viewModel = createViewModel()

            viewModel.uiState.test {
                val initial = awaitItem()
                assertTrue(initial.isLoading)

                advanceUntilIdle()
                val loaded = expectMostRecentItem()

                assertFalse(loaded.isLoading)
                assertEquals(2, loaded.categories.size)
                assertEquals("Продукты", loaded.categories[0].name)
                assertEquals("Зарплата", loaded.categories[1].name)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет создание новой категории: тримминг имени ("  Кофе  " -> "Кофе")
     * и появление новой категории в [CategoriesUiState.categories].
     */
    @Test
    fun createCategory_trimsNameAndAddsToState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.createCategory(
                    name = "  Кофе  ",
                    type = CategoryType.EXPENSE,
                    iconRes = "ic_coffee"
                )
                advanceUntilIdle()

                val updated = expectMostRecentItem()
                assertEquals(1, updated.categories.size)
                assertEquals("Кофе", updated.categories.first().name)
                assertEquals("Кофе", categoryRepository.createdCategories.first().name)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет реактивное обновление [CategoriesUiState.categories] при изменении категории
     * через [CategoriesViewModel.updateCategory] и последующем удалении через [CategoriesViewModel.deleteCategory].
     */
    @Test
    fun updateAndDeleteCategory_updatesUiState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val initialCategory = Category(
                id = "1",
                name = "Кафе",
                type = CategoryType.EXPENSE,
                iconRes = "ic_cafe"
            )
            categoryRepository.setCategories(listOf(initialCategory))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val updatedCategory = initialCategory.copy(name = "Рестораны")
                viewModel.updateCategory(updatedCategory)
                advanceUntilIdle()

                val stateAfterUpdate = expectMostRecentItem()
                assertEquals("Рестораны", stateAfterUpdate.categories.first().name)

                viewModel.deleteCategory("1")
                advanceUntilIdle()

                val stateAfterDelete = expectMostRecentItem()
                assertTrue(stateAfterDelete.categories.isEmpty())

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет перехват асинхронного сбоя мутации (exceptionToThrow) с установкой [UiError.UnknownError]
     * и сброс ошибки в null при вызове [CategoriesViewModel.clearError].
     */
    @Test
    fun unexpectedMutationException_setsUnknownErrorAndClearErrorResetsIt() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                categoryRepository.exceptionToThrow = IllegalStateException("Disk I/O error")
                viewModel.createCategory(
                    name = "Транспорт",
                    type = CategoryType.EXPENSE
                )
                advanceUntilIdle()

                val stateWithError = expectMostRecentItem()
                assertEquals(UiError.UnknownError, stateWithError.error)

                viewModel.clearError()
                advanceUntilIdle()

                val stateAfterClear = expectMostRecentItem()
                assertNull(stateAfterClear.error)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Проверяет обработку асинхронной ошибки главного потока категорий (flowException) в операторе .catch { ... }:
     * установка [UiError.UnknownError], сброс isLoading в false и возврат пустого списка категорий.
     */
    @Test
    fun flowException_setsUnknownErrorAndEmitsEmptyList() =
        runTest(mainDispatcherRule.testDispatcher) {
            categoryRepository.flowException = IllegalStateException("Database error")

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                val state = expectMostRecentItem()
                assertFalse(state.isLoading)
                assertTrue(state.categories.isEmpty())
                assertEquals(UiError.UnknownError, state.error)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun setCategoryHidden_hidesAndRestoresSystemCategoryAndProtectsOther() =
        runTest(mainDispatcherRule.testDispatcher) {
            val auto = Category(id = "1", name = "Авто", type = CategoryType.EXPENSE, iconRes = "ic_car", isSystem = true)
            val other = Category(id = "2", name = "Другое", type = CategoryType.EXPENSE, iconRes = "ic_other", isSystem = true)
            categoryRepository.setCategories(listOf(auto, other))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.setCategoryHidden("1", true)
                viewModel.setCategoryHidden("2", true)
                advanceUntilIdle()

                val hiddenState = expectMostRecentItem()
                assertTrue(hiddenState.categories.first { it.id == "1" }.isHidden)
                assertFalse(hiddenState.categories.first { it.id == "2" }.isHidden)

                viewModel.setCategoryHidden("1", false)
                advanceUntilIdle()

                val restoredState = expectMostRecentItem()
                assertFalse(restoredState.categories.first { it.id == "1" }.isHidden)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
