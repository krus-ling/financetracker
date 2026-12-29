package com.example.financetracker.feature.profile.presentation.categories.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.category.CategoryStyleRegistry
import com.example.financetracker.core.uikit.components.icon.AppCircleIcon
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

private const val MaxCategoryNameLength = 25

/**
 * Верхняя строка формы: кликабельное превью круглой иконки слева и поле ввода названия справа.
 *
 * @param iconResId Drawable-ресурс выбранной иконки.
 * @param backgroundColor Текущий цвет фона кружка превью.
 * @param iconColor Текущий цвет штриха иконки.
 * @param name Текущее значение поля названия.
 * @param isError Показывать ли состояние ошибки валидации под полем названия.
 * @param imeAction Действие экранной клавиатуры (Next или Done).
 * @param onNameChanged Колбэк изменения текста названия.
 * @param onPreviewClick Колбэк нажатия на круглое превью для открытия/скрытия панели цветов.
 * @param onDone Колбэк завершения ввода с клавиатуры.
 */
@Composable
fun CategoryNameWithPreviewRow(
    iconResId: Int,
    backgroundColor: Color,
    iconColor: Color,
    name: String,
    isError: Boolean,
    imeAction: ImeAction,
    onNameChanged: (String) -> Unit,
    onPreviewClick: () -> Unit,
    onDone: () -> Unit,
    nameReadOnly: Boolean = false,
    lockedSupportingText: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CategoryIconPreviewBadge(
            iconResId = iconResId,
            backgroundColor = backgroundColor,
            iconColor = iconColor,
            onClick = onPreviewClick,
            modifier = Modifier.padding(top = 9.dp)
        )
        AppTextField(
            value = name,
            onValueChange = { input ->
                if (!nameReadOnly && input.length <= MaxCategoryNameLength) {
                    onNameChanged(input)
                }
            },
            label = "Название",
            placeholder = "Например, Спорт или Авто",
            readOnly = nameReadOnly,
            enabled = !nameReadOnly,
            isError = !nameReadOnly && isError,
            trailingIcon = if (nameReadOnly) {
                {
                    Icon(
                        painter = painterResource(AppIcons.Lock),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                null
            },
            supportingText = {
                when {
                    nameReadOnly && !lockedSupportingText.isNullOrBlank() -> Text(
                        text = lockedSupportingText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    !nameReadOnly && isError -> Text(text = "Введите название категории")
                    !nameReadOnly -> Text(
                        text = "${name.length}/$MaxCategoryNameLength",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onDone() }
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Кликабельное круглое превью категории со значком палитры в правом нижнем углу.
 *
 * @param iconResId Drawable-ресурс отображаемой иконки.
 * @param backgroundColor Цвет фона круглой подложки.
 * @param iconColor Цвет контура иконки.
 * @param onClick Колбэк нажатия на превью.
 */
@Composable
private fun CategoryIconPreviewBadge(
    iconResId: Int,
    backgroundColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(54.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AppCircleIcon(
            iconRes = iconResId,
            backgroundColor = backgroundColor,
            iconTint = iconColor,
            size = 50.dp,
            modifier = Modifier
                .clip(CircleShape)
                .indication(interactionSource, ripple())
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(AppIcons.Palette),
                contentDescription = "Настроить цвета",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Preview(name = "Светлая", showBackground = true)
@Composable
private fun CategoryNameWithPreviewRowLightPreview() {
    val style = CategoryStyleRegistry.getStyle("ic_category_sport|E7EEFA|3A74D6")
    FinancetrackerTheme(darkTheme = false) {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CategoryNameWithPreviewRow(
                    iconResId = style.iconResId,
                    backgroundColor = style.backgroundColor,
                    iconColor = style.iconColor,
                    name = "Спорт и фитнес",
                    isError = false,
                    imeAction = ImeAction.Next,
                    onNameChanged = {},
                    onPreviewClick = {},
                    onDone = {}
                )
                CategoryNameWithPreviewRow(
                    iconResId = style.iconResId,
                    backgroundColor = style.backgroundColor,
                    iconColor = style.iconColor,
                    name = "",
                    isError = true,
                    imeAction = ImeAction.Done,
                    onNameChanged = {},
                    onPreviewClick = {},
                    onDone = {}
                )
            }
        }
    }
}

@Preview(name = "Тёмная", showBackground = true)
@Composable
private fun CategoryNameWithPreviewRowDarkPreview() {
    val style = CategoryStyleRegistry.getStyle("ic_category_groceries")
    FinancetrackerTheme(darkTheme = true) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                CategoryNameWithPreviewRow(
                    iconResId = style.iconResId,
                    backgroundColor = style.backgroundColor,
                    iconColor = style.iconColor,
                    name = "Продукты",
                    isError = false,
                    imeAction = ImeAction.Next,
                    onNameChanged = {},
                    onPreviewClick = {},
                    onDone = {}
                )
            }
        }
    }
}