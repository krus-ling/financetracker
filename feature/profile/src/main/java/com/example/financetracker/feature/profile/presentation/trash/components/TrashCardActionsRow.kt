package com.example.financetracker.feature.profile.presentation.trash.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.financetracker.feature.profile.R

/**
 * Единый блок кнопок «Восстановить» и «Удалить» для раскрытых карточек корзины.
 * При крупном системном шрифте (`>= 120%`) раскладывается вертикально, чтобы подписи не обрезались.
 */
@Composable
internal fun TrashCardActionsRow(
    onRestore: () -> Unit,
    onPurge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLargeFont = LocalConfiguration.current.fontScale >= 1.2f
    val restoreLabel = stringResource(R.string.trash_action_restore)
    val deleteLabel = stringResource(R.string.trash_action_delete)
    val colors = MaterialTheme.colorScheme

    if (isLargeFont) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrashCompactActionButton(
                text = restoreLabel,
                icon = Icons.Rounded.Restore,
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                onClick = onRestore,
                modifier = Modifier.fillMaxWidth(),
            )
            TrashCompactActionButton(
                text = deleteLabel,
                icon = Icons.Default.DeleteOutline,
                containerColor = colors.errorContainer,
                contentColor = colors.onErrorContainer,
                onClick = onPurge,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrashCompactActionButton(
                text = restoreLabel,
                icon = Icons.Rounded.Restore,
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                onClick = onRestore,
                modifier = Modifier.weight(1.3f),
            )
            TrashCompactActionButton(
                text = deleteLabel,
                icon = Icons.Default.DeleteOutline,
                containerColor = colors.errorContainer,
                contentColor = colors.onErrorContainer,
                onClick = onPurge,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrashCompactActionButton(
    text: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        modifier = modifier.heightIn(min = 44.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}