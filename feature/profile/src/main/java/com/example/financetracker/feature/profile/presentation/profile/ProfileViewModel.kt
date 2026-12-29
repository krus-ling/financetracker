package com.example.financetracker.feature.profile.presentation.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.model.repository.AccountRepository
import com.example.financetracker.core.model.repository.AppSettingsRepository
import com.example.financetracker.core.model.repository.CategoryRepository
import com.example.financetracker.core.model.repository.TransactionRepository
import com.example.financetracker.core.model.sumOfMoney
import com.example.financetracker.feature.profile.domain.profile.UserAvatarStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val userAvatarStorage: UserAvatarStorage,
) : ViewModel() {

    /** Обрабатывает ошибки сохранения пользовательских настроек. */
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("ProfileViewModel", "Failed to save settings", throwable)
    }

    /** Количество удалённых счетов и операций в корзине. */
    private val trashCountsFlow = combine(
        accountRepository.getDeletedAccounts().catch { emit(emptyList()) },
        transactionRepository.getDeletedTransactions().catch { emit(emptyList()) },
    ) { accounts, transactions -> accounts.size to transactions.size }

    private data class ProfileSaveState(
        val isSavingProfile: Boolean = false,
        val profileEvent: ProfileEvent? = null,
    )

    private val profileSaveState = MutableStateFlow(ProfileSaveState())

    private val settingsAndProfileFlow = combine(
        appSettingsRepository.observeSettings().catch { emit(AppSettings()) },
        profileSaveState,
    ) { settings, saveState -> settings to saveState }

    val uiState: StateFlow<ProfileUiState> = combine(
        accountRepository.getAllAccounts().catch { emit(emptyList()) },
        categoryRepository.getAllCategories().catch { emit(emptyList()) },
        transactionRepository.observeActiveTransactionCount().catch { emit(0) },
        trashCountsFlow,
        settingsAndProfileFlow,
    ) { accounts, categories, transactionCount, trashCounts, settingsAndProfile ->
        val (deletedAccountsCount, deletedTransactionsCount) = trashCounts
        val (settings, saveState) = settingsAndProfile
        val visibleCategories = categories.filter { !it.isHidden }

        ProfileUiState(
            isLoading = false,
            accountsCount = accounts.size,
            totalBalance = accounts.sumOfMoney { it.balance },
            expenseCategoriesCount = visibleCategories.count { it.type == CategoryType.EXPENSE },
            incomeCategoriesCount = visibleCategories.count { it.type == CategoryType.INCOME },
            activeLimitsCount = visibleCategories.count {
                it.type == CategoryType.EXPENSE && it.budgetLimit?.isPositive == true
            },
            transactionsCount = transactionCount,
            deletedAccountsCount = deletedAccountsCount,
            deletedTransactionsCount = deletedTransactionsCount,
            themeMode = settings.themeMode,
            hideBalanceOnLaunch = settings.hideBalanceOnLaunch,
            quickAddDefaultMode = settings.quickAddDefaultMode,
            quickAddLongPressVoice = settings.quickAddLongPressVoice,
            userName = settings.userName,
            userAvatarPath = settings.userAvatarPath,
            isSavingProfile = saveState.isSavingProfile,
            profileEvent = saveState.profileEvent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    /** Сохраняет выбранный режим оформления приложения. */
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setThemeMode(mode)
        }
    }

    /** Задаёт способ ввода при нажатии на «+» независимо от настройки удержания. */
    fun setQuickAddDefaultMode(mode: QuickAddDefaultMode) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setQuickAddDefaultMode(mode)
        }
    }

    /** Задаёт запуск голосового ввода при удержании кнопки добавления. */
    fun setQuickAddLongPressVoice(enabled: Boolean) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setQuickAddLongPressVoice(enabled)
        }
    }

    /** Задаёт скрытие баланса при запуске приложения. */
    fun setHideBalanceOnLaunch(hide: Boolean) {
        viewModelScope.launch(errorHandler) {
            appSettingsRepository.setHideBalanceOnLaunch(hide)
        }
    }

    /** Сбрасывает уже обработанное событие сохранения. */
    fun consumeProfileEvent() {
        profileSaveState.update { it.copy(profileEvent = null) }
    }

    /** Сохраняет имя и аватар, удаляя прежнее фото после записи настроек. */
    fun saveUserProfile(name: String, avatarChange: AvatarChange) {
        val previousState = profileSaveState.getAndUpdate { state ->
            if (state.isSavingProfile) state else ProfileSaveState(isSavingProfile = true)
        }
        if (previousState.isSavingProfile) return

        viewModelScope.launch {
            var unsavedAvatarPath: String? = null

            try {
                // UiState может отставать от DataStore, когда экран не подписан на поток.
                val oldPath = appSettingsRepository.observeSettings().first().userAvatarPath
                val newPath = when (avatarChange) {
                    AvatarChange.Keep -> oldPath
                    AvatarChange.Remove -> null
                    is AvatarChange.Replace -> userAvatarStorage.saveAvatarFromUri(avatarChange.sourceUri)
                        .also { if (it != oldPath) unsavedAvatarPath = it }
                }

                appSettingsRepository.updateUserProfile(name, newPath)
                unsavedAvatarPath = null

                if (oldPath != null && oldPath != newPath) {
                    deleteAvatarFile(oldPath)
                }
                profileSaveState.update { it.copy(profileEvent = ProfileEvent.Saved) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to save user profile", e)
                unsavedAvatarPath?.let { deleteAvatarFile(it) }
                profileSaveState.update { it.copy(profileEvent = ProfileEvent.AvatarSaveFailed) }
            } finally {
                profileSaveState.update { it.copy(isSavingProfile = false) }
            }
        }
    }

    private suspend fun deleteAvatarFile(path: String) {
        try {
            userAvatarStorage.deleteAvatarFile(path)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileViewModel", "Failed to delete avatar file", e)
        }
    }
}