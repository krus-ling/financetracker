package com.example.financetracker.core.uikit.components.feedback

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Единый стилизованный `SnackbarHost` в стиле Samsung One UI 9.
 *
 * Автоматически подстраивает светлую и тёмную поверхности через `MaterialTheme.colorScheme`
 * и `MaterialTheme.appColors`, полностью убирая дефолтные квадратные/фиолетовые снекбары M3.
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { snackbarData ->
        key(snackbarData) {
            val dismissState = rememberSwipeToDismissBoxState()
            LaunchedEffect(dismissState.currentValue) {
                if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                    snackbarData.dismiss()
                }
            }
            SwipeToDismissBox(
                state = dismissState,
                enableDismissFromStartToEnd = true,
                enableDismissFromEndToStart = true,
                backgroundContent = {},
            ) {
                AppSnackbarCard(snackbarData = snackbarData)
            }
        }
    }
}

@Composable
private fun AppSnackbarCard(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier,
) {
    val visuals = snackbarData.visuals
    AppSnackbarBody(
        message = visuals.message,
        actionLabel = visuals.actionLabel,
        showDismissAction = visuals.withDismissAction,
        onAction = { snackbarData.performAction() },
        onDismiss = { snackbarData.dismiss() },
        modifier = modifier,
    )
}

@Composable
private fun AppSnackbarBody(
    message: String,
    actionLabel: String?,
    showDismissAction: Boolean,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val hasTrailingAction = actionLabel != null || showDismissAction

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 18.dp,
                    end = if (hasTrailingAction) 6.dp else 18.dp,
                    top = if (hasTrailingAction) 4.dp else 14.dp,
                    bottom = if (hasTrailingAction) 4.dp else 14.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (actionLabel != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryAccent,
                    )
                }
            }

            if (showDismissAction) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(AppIcons.Close),
                        contentDescription = stringResource(R.string.sheet_close_cd),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "AppSnackbar · Light", showBackground = true, locale = "ru")
@Composable
private fun AppSnackbarLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppSnackbarBody(
            message = "Операция перемещена в корзину",
            actionLabel = "Отменить",
            showDismissAction = true,
            onAction = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "AppSnackbar · Dark", showBackground = true, locale = "ru")
@Composable
private fun AppSnackbarDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AppSnackbarBody(
            message = "Счёт успешно обновлён",
            actionLabel = null,
            showDismissAction = false,
            onAction = {},
            onDismiss = {},
        )
    }
}
