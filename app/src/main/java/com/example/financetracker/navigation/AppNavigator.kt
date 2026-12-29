package com.example.financetracker.navigation

import androidx.compose.runtime.Stable
import androidx.navigation3.runtime.NavKey
import com.example.financetracker.core.navigation.ScreenKey

/**
 * Инкапсулирует операции над стеком экранов [androidx.navigation3.ui.NavDisplay] для корневого контейнера.
 *
 * @param backStack Изменяемый стек ключей экранов Navigation 3.
 */
@Stable
internal class AppNavigator(
    private val backStack: MutableList<NavKey>
) {
    /** Текущий верхний экран стека или [ScreenKey.Home] как запасное значение. */
    val currentKey: NavKey
        get() = backStack.lastOrNull() ?: ScreenKey.Home

    /** `true`, если поверх вкладок открыт любой детальный экран. */
    val isDetailOpen: Boolean
        get() = currentKey != ScreenKey.Home

    /** Добавляет [targetKey] в стек, защищаясь от повторного открытия того же экрана. */
    fun navigateTo(targetKey: ScreenKey) {
        if (backStack.lastOrNull() != targetKey) {
            backStack.add(targetKey)
        }
    }

    /** Возвращается на предыдущий экран, сохраняя корневой экран в стеке. */
    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    /**
     * Закрывает экран только если он всё ещё наверху стека.
     * Защищает от двойного закрытия при быстром повторном нажатии кнопки «Назад».
     */
    fun popScreen(expectedKey: ScreenKey) {
        if (backStack.size > 1 && backStack.lastOrNull() == expectedKey) {
            backStack.removeLastOrNull()
        }
    }
}