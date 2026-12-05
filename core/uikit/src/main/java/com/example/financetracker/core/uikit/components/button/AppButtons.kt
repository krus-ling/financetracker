package com.example.financetracker.core.uikit.components.button

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.Primary
import com.example.financetracker.core.uikit.theme.PrimarySoft

/**
 * Основная кнопка действия (Primary) в форме округлой пилюли.
 */
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(48.dp)
    ) {
        ButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon
        )
    }
}

/**
 * Второстепенная кнопка (Secondary) в форме пилюли с мягким фоном.
 * По умолчанию используется для возврата («Назад»).
 */
@Composable
fun AppSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "Назад",
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        modifier = modifier.height(48.dp)
    ) {
        ButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon
        )
    }
}

/**
 * Компактная кнопка действия (Mini Action) с иконкой и текстом.
 * Используется для быстрой цепочки действий (например, «Добавить»).
 */
@Composable
fun AppMiniActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "Добавить",
    icon: ImageVector? = Icons.Default.Check,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Primary,
            contentColor = Color.White,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = modifier.height(34.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Кнопка деструктивного действия («Удалить», «Очистить»).
 *
 * @param isFilled `false` — мягкая плашка (`errorContainer`), `true` — сплошная заливка (`error`)
 *   для финального подтверждения в диалогах.
 */
@Composable
fun AppDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    isFilled: Boolean = false,
) {
    val containerColor = if (isFilled) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (isFilled) {
        MaterialTheme.colorScheme.onError
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(48.dp)
    ) {
        ButtonLabelContent(text = text, leadingIcon = leadingIcon)
    }
}

@Composable
private fun ButtonLabelContent(
    text: String,
    leadingIcon: ImageVector?
) {
    if (leadingIcon != null) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}

@Composable
private fun AppButtonsPreviewContent() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Primary Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppPrimaryButton(text = "Сохранить", onClick = {})
            AppPrimaryButton(text = "Сохранить", leadingIcon = Icons.Default.Check, onClick = {})
            AppPrimaryButton(text = "Сохранить", enabled = false, onClick = {})
        }

        // 2. Secondary Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppSecondaryButton(text = "Назад", onClick = {})
            AppSecondaryButton(text = "Назад", enabled = false, onClick = {})
        }

        // 3. Danger Buttons (мягкая плашка и сплошная заливка)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppDangerButton(text = "Удалить", isFilled = false, onClick = {})
            AppDangerButton(text = "Удалить навсегда", isFilled = true, onClick = {})
            AppDangerButton(text = "Удалить", enabled = false, onClick = {})
        }

        // 4. Mini Action Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppMiniActionButton(text = "Добавить", onClick = {})
            AppMiniActionButton(text = "Без иконки", icon = null, onClick = {})
            AppMiniActionButton(text = "Добавить", enabled = false, onClick = {})
        }
    }
}

@Preview(name = "Кнопки — Светлая тема", showBackground = true)
@Composable
private fun AppButtonsLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            AppButtonsPreviewContent()
        }
    }
}

@Preview(name = "Кнопки — Тёмная тема", showBackground = true)
@Composable
private fun AppButtonsDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            AppButtonsPreviewContent()
        }
    }
}
