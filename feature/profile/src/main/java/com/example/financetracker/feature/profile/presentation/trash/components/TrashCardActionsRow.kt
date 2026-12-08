package com.example.financetracker.feature.profile.presentation.trash.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppDangerButton
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton

/**
 * Единый блок кнопок "Восстановить" и "Удалить" для раскрытых карточек корзины.
 */
@Composable
internal fun TrashCardActionsRow(
    onRestore: () -> Unit,
    onPurge: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppPrimaryButton(
            text = "Восстановить",
            onClick = onRestore,
            leadingIcon = Icons.Rounded.Restore,
            modifier = Modifier.weight(1.35f)
        )
        AppDangerButton(
            text = "Удалить",
            onClick = onPurge,
            leadingIcon = Icons.Default.DeleteOutline,
            modifier = Modifier.weight(1f)
        )
    }
}