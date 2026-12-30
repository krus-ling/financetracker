package com.example.financetracker.feature.profile.presentation.profile.sheets

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.financetracker.core.uikit.components.sheet.AppInfoBottomSheet
import com.example.financetracker.core.uikit.components.sheet.AppInfoSheetGroup
import com.example.financetracker.feature.profile.R

/**
 * Шторка профиля, делегирующая оформление единому компоненту [AppInfoBottomSheet].
 */
@Composable
internal fun ProfileSheet(
    title: String,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppInfoBottomSheet(
        title = title,
        onDismiss = onDismiss,
        closeContentDescription = stringResource(R.string.profile_sheet_close_cd),
        snackbarHostState = snackbarHostState,
        content = content,
    )
}

/** Объединяет связанные элементы шторки на общей подложке с тонкой рамкой. */
@Composable
internal fun ProfileSheetGroup(content: @Composable () -> Unit) {
    AppInfoSheetGroup(content = content)
}
