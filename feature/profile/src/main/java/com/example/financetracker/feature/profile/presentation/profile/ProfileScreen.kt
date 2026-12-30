package com.example.financetracker.feature.profile.presentation.profile

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetracker.core.model.AppThemeMode
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.QuickAddDefaultMode
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.domain.export.BackupImportError
import com.example.financetracker.feature.profile.domain.export.ExportFormat
import com.example.financetracker.feature.profile.presentation.about.resolveAppVersionName
import com.example.financetracker.feature.profile.presentation.export.DataExportViewModel
import com.example.financetracker.feature.profile.presentation.export.ExportDataSheet
import com.example.financetracker.feature.profile.presentation.export.ExportEvent
import com.example.financetracker.feature.profile.presentation.profile.components.ProfileHeroCard
import com.example.financetracker.feature.profile.presentation.profile.components.ProfileItemCard
import com.example.financetracker.feature.profile.presentation.profile.sheets.EditProfileSheet
import com.example.financetracker.feature.profile.presentation.profile.sheets.QuickAddSettingsSheet
import com.example.financetracker.feature.profile.presentation.profile.sheets.ThemePickerSheet
import com.example.financetracker.feature.profile.presentation.profile.sheets.quickAddSubtitle
import com.example.financetracker.feature.profile.presentation.profile.sheets.titleRes
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * Главный экран профиля пользователя.
 *
 * Отображает информацию о пользователе и сгруппированный блок финансовых настроек:
 * управление категориями, месячными лимитами и доступ к корзине удалённых объектов.
 *
 * @param modifier Модификатор корневого контейнера экрана.
 * @param onOpenCategories Колбэк перехода к управлению категориями.
 * @param onOpenTrash Колбэк перехода в корзину.
 * @param onOpenMonthlyLimits Колбэк перехода к настройке месячных лимитов.
 * @param onOpenAccounts Колбэк открытия списка счетов.
 * @param onOpenAbout Колбэк открытия экрана «О приложении».
 * @param contentPadding Отступы от системных панелей и нижней навигации.
 * @param isBalanceHidden Скрывает сумму баланса в текущей сессии.
 * @param viewModel Поставляет состояние профиля и сохраняет настройки.
 */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onOpenCategories: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenMonthlyLimits: () -> Unit = {},
    onOpenAccounts: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    listState: LazyListState = rememberLazyListState(),
    isBalanceHidden: Boolean = false,
    viewModel: ProfileViewModel = koinViewModel(),
    exportViewModel: DataExportViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportUiState by exportViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val snackbarScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val editProfileSnackbarHostState = remember { SnackbarHostState() }
    val exportSheetSnackbarHostState = remember { SnackbarHostState() }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }
    var showEditProfileSheet by rememberSaveable { mutableStateOf(false) }

    val appVersionName = remember(context) { context.resolveAppVersionName() }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) exportViewModel.exportToUri(uri.toString(), appVersionName)
    }
    val jsonCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) exportViewModel.exportToUri(uri.toString(), appVersionName)
    }
    val jsonOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) exportViewModel.prepareImportFromUri(uri.toString())
    }

    val csvSuccessMsg = stringResource(R.string.export_success_csv)
    val jsonSuccessMsg = stringResource(R.string.export_success_json)
    val emptyMsg = stringResource(R.string.export_error_empty)
    val failedMsg = stringResource(R.string.export_error_failed)
    val importSuccessMsg = stringResource(R.string.backup_import_success)
    val importTooLargeMsg = stringResource(R.string.backup_import_error_too_large)
    val importInvalidFormatMsg = stringResource(R.string.backup_import_error_invalid_format)
    val importUnsupportedVersionMsg = stringResource(R.string.backup_import_error_unsupported_version)
    val importInvalidDataMsg = stringResource(R.string.backup_import_error_invalid_data)
    val importReadFailedMsg = stringResource(R.string.backup_import_error_read_failed)
    val importRestoreFailedMsg = stringResource(R.string.backup_import_error_restore_failed)

    LaunchedEffect(exportUiState.event) {
        val event = exportUiState.event ?: return@LaunchedEffect
        val (hostState, message) = when (event) {
            is ExportEvent.Success -> {
                showExportSheet = false
                exportSheetSnackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState to if (event.format == ExportFormat.CSV) csvSuccessMsg else jsonSuccessMsg
            }
            ExportEvent.ImportSuccess -> {
                showExportSheet = false
                exportSheetSnackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState to importSuccessMsg
            }
            ExportEvent.EmptyData -> {
                val targetHost = if (showExportSheet) exportSheetSnackbarHostState else snackbarHostState
                targetHost to emptyMsg
            }
            ExportEvent.Failed -> {
                val targetHost = if (showExportSheet) exportSheetSnackbarHostState else snackbarHostState
                targetHost to failedMsg
            }
            is ExportEvent.ImportFailed -> {
                val targetHost = if (showExportSheet) exportSheetSnackbarHostState else snackbarHostState
                val errorMessage = when (event.error) {
                    BackupImportError.FILE_TOO_LARGE -> importTooLargeMsg
                    BackupImportError.INVALID_FORMAT -> importInvalidFormatMsg
                    BackupImportError.UNSUPPORTED_VERSION -> importUnsupportedVersionMsg
                    BackupImportError.INVALID_DATA -> importInvalidDataMsg
                    BackupImportError.READ_FAILED -> importReadFailedMsg
                    BackupImportError.RESTORE_FAILED -> importRestoreFailedMsg
                }
                targetHost to errorMessage
            }
        }
        exportViewModel.consumeEvent()
        snackbarScope.launch {
            hostState.currentSnackbarData?.dismiss()
            hostState.showSnackbar(message)
        }
    }

    val profileSavedMsg = stringResource(R.string.profile_saved)
    val profileAvatarSaveErrorMsg = stringResource(R.string.profile_avatar_save_error)

    LaunchedEffect(uiState.profileEvent) {
        when (uiState.profileEvent) {
            ProfileEvent.Saved -> {
                showEditProfileSheet = false
                viewModel.consumeProfileEvent()
                snackbarScope.launch { snackbarHostState.showSnackbar(profileSavedMsg) }
            }
            ProfileEvent.AvatarSaveFailed -> {
                val hostState = if (showEditProfileSheet) editProfileSnackbarHostState else snackbarHostState
                viewModel.consumeProfileEvent()
                snackbarScope.launch { hostState.showSnackbar(profileAvatarSaveErrorMsg) }
            }
            null -> Unit
        }
    }

    ProfileScreenContent(
        uiState = uiState,
        appVersionName = appVersionName,
        onOpenAccounts = onOpenAccounts,
        onOpenCategories = onOpenCategories,
        onOpenTrash = onOpenTrash,
        onOpenMonthlyLimits = onOpenMonthlyLimits,
        onOpenExport = { showExportSheet = true },
        onEditProfile = { showEditProfileSheet = true },
        onOpenAbout = onOpenAbout,
        onThemeSelected = viewModel::setThemeMode,
        onQuickAddModeSelected = viewModel::setQuickAddDefaultMode,
        onQuickAddLongPressVoiceChange = viewModel::setQuickAddLongPressVoice,
        onToggleHideBalanceOnLaunch = viewModel::setHideBalanceOnLaunch,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        contentPadding = contentPadding,
        listState = listState,
        isBalanceHidden = isBalanceHidden,
    )

    if (showEditProfileSheet && !uiState.isLoading) {
        EditProfileSheet(
            initialName = uiState.userName,
            initialAvatarPath = uiState.userAvatarPath,
            isSaving = uiState.isSavingProfile,
            onSave = viewModel::saveUserProfile,
            onDismiss = {
                if (!uiState.isSavingProfile) {
                    editProfileSnackbarHostState.currentSnackbarData?.dismiss()
                    showEditProfileSheet = false
                }
            },
            snackbarHostState = editProfileSnackbarHostState,
        )
    }

    if (showExportSheet) {
        ExportDataSheet(
            uiState = exportUiState,
            onFormatSelected = exportViewModel::setFormat,
            onPeriodSelected = exportViewModel::setPeriodPreset,
            onCustomStartDateSelected = exportViewModel::setCustomStartDate,
            onCustomEndDateSelected = exportViewModel::setCustomEndDate,
            onDelimiterSelected = exportViewModel::setDelimiter,
            onExportClick = {
                val fileName = exportViewModel.buildSuggestedFileName()
                when (exportUiState.format) {
                    ExportFormat.CSV -> csvCreateLauncher.launch(fileName)
                    ExportFormat.JSON -> jsonCreateLauncher.launch(fileName)
                }
            },
            onImportClick = {
                jsonOpenLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            },
            onConfirmImport = exportViewModel::confirmImport,
            onCancelImport = exportViewModel::cancelImport,
            snackbarHostState = exportSheetSnackbarHostState,
            onDismiss = {
                exportSheetSnackbarHostState.currentSnackbarData?.dismiss()
                exportViewModel.cancelImport()
                showExportSheet = false
            },
        )
    }
}

private enum class SettingsSheet { THEME, QUICK_ADD }

/** Отображает профиль и передаёт действия владельцу состояния. */
@Composable
internal fun ProfileScreenContent(
    uiState: ProfileUiState,
    appVersionName: String,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenMonthlyLimits: () -> Unit,
    onOpenExport: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenAbout: () -> Unit,
    onThemeSelected: (AppThemeMode) -> Unit,
    onQuickAddModeSelected: (QuickAddDefaultMode) -> Unit,
    onQuickAddLongPressVoiceChange: (Boolean) -> Unit,
    onToggleHideBalanceOnLaunch: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contentPadding: PaddingValues = PaddingValues(),
    listState: LazyListState = rememberLazyListState(),
    isBalanceHidden: Boolean = false,
) {
    var settingsSheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    val layoutDirection = LocalLayoutDirection.current
    val listPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 14.dp,
        bottom = contentPadding.calculateBottomPadding() + 24.dp,
    )
    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = listPadding,
        ) {
            item(key = "profile_header") {
                Text(
                    text = stringResource(R.string.profile_title),
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item(key = "profile_hero") {
                ProfileHeroCard(
                    accountsCount = uiState.accountsCount,
                    categoriesCount = uiState.totalCategoriesCount,
                    transactionsCount = uiState.transactionsCount,
                    modifier = Modifier.padding(bottom = 18.dp),
                    userName = uiState.userName,
                    userAvatarPath = uiState.userAvatarPath,
                    onClick = onEditProfile,
                )
            }
            item(key = "profile_finance") {
                ProfileFinanceSection(
                    uiState = uiState,
                    isBalanceHidden = isBalanceHidden,
                    onOpenAccounts = onOpenAccounts,
                    onOpenCategories = onOpenCategories,
                    onOpenMonthlyLimits = onOpenMonthlyLimits,
                    onOpenTrash = onOpenTrash,
                )
            }
            item(key = "profile_data") {
                ProfileSection(
                    title = stringResource(R.string.profile_section_data),
                    modifier = Modifier.padding(top = 18.dp),
                ) {
                    ProfileItemCard(
                        title = stringResource(R.string.profile_export_title),
                        subtitle = stringResource(R.string.profile_export_subtitle),
                        iconRes = AppIcons.Download,
                        onClick = onOpenExport,
                        iconTint = MaterialTheme.appColors.transfer,
                        iconBackgroundColor = MaterialTheme.appColors.transferContainer,
                    )
                }
            }
            item(key = "profile_settings") {
                ProfileSettingsSection(
                    uiState = uiState,
                    appVersionName = appVersionName,
                    onThemeClick = { settingsSheet = SettingsSheet.THEME },
                    onQuickAddClick = { settingsSheet = SettingsSheet.QUICK_ADD },
                    onAboutClick = onOpenAbout,
                    onToggleHideBalanceOnLaunch = onToggleHideBalanceOnLaunch,
                )
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + 12.dp),
        )
    }

    when (settingsSheet) {
        SettingsSheet.THEME -> ThemePickerSheet(
            selectedMode = uiState.themeMode,
            onThemeSelected = onThemeSelected,
            onDismiss = { settingsSheet = null },
        )
        SettingsSheet.QUICK_ADD -> QuickAddSettingsSheet(
            selectedMode = uiState.quickAddDefaultMode,
            longPressVoice = uiState.quickAddLongPressVoice,
            onModeSelected = onQuickAddModeSelected,
            onLongPressVoiceChange = onQuickAddLongPressVoiceChange,
            onDismiss = { settingsSheet = null },
        )
        null -> Unit
    }
}

/** Показывает сводку по счетам, категориям, лимитам и корзине. */
@Composable
private fun ProfileFinanceSection(
    uiState: ProfileUiState,
    isBalanceHidden: Boolean,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenMonthlyLimits: () -> Unit,
    onOpenTrash: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accountsLabel = pluralStringResource(
        R.plurals.profile_accounts_plural,
        uiState.accountsCount,
        uiState.accountsCount,
    )
    val balanceLabel = if (isBalanceHidden) {
        stringResource(R.string.profile_balance_hidden)
    } else {
        AmountFormatter.format(uiState.totalBalance)
    }
    val trashCount = uiState.totalTrashCount
    val trashSubtitle = if (trashCount > 0) {
        stringResource(
            R.string.profile_trash_counts,
            uiState.deletedAccountsCount,
            uiState.deletedTransactionsCount,
        )
    } else {
        stringResource(R.string.profile_trash_subtitle)
    }

    ProfileSection(title = stringResource(R.string.profile_section_finance)) {
        ProfileItemCard(
            title = stringResource(R.string.profile_accounts_title),
            subtitle = stringResource(R.string.profile_accounts_subtitle, accountsLabel, balanceLabel),
            iconRes = AppIcons.Wallet,
            onClick = onOpenAccounts,
            showDivider = true,
        )
        ProfileItemCard(
            title = stringResource(R.string.profile_categories_title),
            subtitle = stringResource(
                R.string.profile_categories_counts,
                uiState.expenseCategoriesCount,
                uiState.incomeCategoriesCount,
            ),
            iconRes = AppIcons.Categories,
            onClick = onOpenCategories,
            showDivider = true,
        )
        ProfileItemCard(
            title = stringResource(R.string.profile_limits_title),
            subtitle = pluralStringResource(
                R.plurals.profile_active_limits_plural,
                uiState.activeLimitsCount,
                uiState.activeLimitsCount,
            ),
            iconRes = AppIcons.Speed,
            onClick = onOpenMonthlyLimits,
            showDivider = true,
        )
        ProfileItemCard(
            title = stringResource(R.string.profile_trash_title),
            subtitle = trashSubtitle,
            iconRes = AppIcons.Delete,
            onClick = onOpenTrash,
            iconTint = colors.error,
            iconBackgroundColor = colors.errorContainer,
            badgeText = trashCount.takeIf { it > 0 }?.toString(),
        )
    }
}

/** Показывает тему, поведение кнопки добавления, видимость баланса при запуске и версию. */
@Composable
private fun ProfileSettingsSection(
    uiState: ProfileUiState,
    appVersionName: String,
    onThemeClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    onAboutClick: () -> Unit,
    onToggleHideBalanceOnLaunch: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ProfileSection(
        title = stringResource(R.string.profile_section_settings),
        modifier = Modifier.padding(top = 18.dp),
    ) {
        ProfileItemCard(
            title = stringResource(R.string.profile_theme_title),
            subtitle = stringResource(uiState.themeMode.titleRes),
            iconRes = AppIcons.Palette,
            onClick = onThemeClick,
            iconTint = colors.onSurfaceVariant,
            iconBackgroundColor = colors.surfaceVariant,
            showDivider = true,
        )
        ProfileItemCard(
            title = stringResource(R.string.profile_quick_add_title),
            subtitle = quickAddSubtitle(uiState.quickAddDefaultMode, uiState.quickAddLongPressVoice),
            iconRes = if (uiState.quickAddDefaultMode == QuickAddDefaultMode.VOICE) {
                AppIcons.Mic
            } else {
                AppIcons.Add
            },
            onClick = onQuickAddClick,
            iconTint = MaterialTheme.appColors.onBrand,
            iconBackgroundColor = MaterialTheme.appColors.brand,
            showDivider = true,
        )
        HideBalanceOnLaunchRow(
            checked = uiState.hideBalanceOnLaunch,
            onCheckedChange = onToggleHideBalanceOnLaunch,
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 72.dp, end = 16.dp),
            color = colors.outlineVariant.copy(alpha = 0.5f),
        )
        ProfileItemCard(
            title = stringResource(R.string.profile_about_title),
            subtitle = stringResource(R.string.profile_about_version, appVersionName),
            iconRes = AppIcons.Info,
            onClick = onAboutClick,
            iconTint = colors.onSurfaceVariant,
            iconBackgroundColor = colors.surfaceVariant,
        )
    }
}

/** Группирует строки профиля в карточку с заголовком. */
@Composable
private fun ProfileSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.appColors.primaryAccent,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
        ) {
            Column(content = content)
        }
    }
}

/** Представляет всю строку как один переключатель для касаний и TalkBack. */
@Composable
private fun HideBalanceOnLaunchRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppCircleIcon(
            iconRes = AppIcons.EyeOff,
            backgroundColor = colors.surfaceVariant,
            iconTint = colors.onSurfaceVariant,
            size = 42.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.profile_hide_balance_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.profile_hide_balance_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceVariant,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

@Preview(name = "Profile · Light", widthDp = 360, heightDp = 780, locale = "ru")
@Preview(
    name = "Profile · Dark",
    widthDp = 360,
    heightDp = 780,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Profile · Large font", widthDp = 360, heightDp = 780, locale = "ru", fontScale = 1.3f)
@Composable
private fun ProfileScreenPreview() {
    val isDark = isSystemInDarkTheme()

    FinancetrackerTheme(darkTheme = isDark) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreenContent(
                uiState = ProfileUiState(
                    isLoading = false,
                    accountsCount = 4,
                    totalBalance = Money.ofMajor(5_359_805),
                    expenseCategoriesCount = 16,
                    incomeCategoriesCount = 8,
                    activeLimitsCount = 3,
                    transactionsCount = 767,
                    deletedAccountsCount = if (isDark) 0 else 1,
                    deletedTransactionsCount = if (isDark) 0 else 2,
                    themeMode = if (isDark) AppThemeMode.DARK else AppThemeMode.SYSTEM,
                    hideBalanceOnLaunch = isDark,
                    userName = if (isDark) "Егор" else "",
                ),
                appVersionName = "0.7.0-beta.1",
                onOpenAccounts = {},
                onOpenCategories = {},
                onOpenTrash = {},
                onOpenMonthlyLimits = {},
                onOpenExport = {},
                onEditProfile = {},
                onOpenAbout = {},
                onThemeSelected = {},
                onQuickAddModeSelected = {},
                onQuickAddLongPressVoiceChange = {},
                onToggleHideBalanceOnLaunch = {},
                isBalanceHidden = isDark,
            )
        }
    }
}