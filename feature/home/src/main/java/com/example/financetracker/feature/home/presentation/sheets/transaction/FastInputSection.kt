package com.example.financetracker.feature.home.presentation.sheets.transaction

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Панель быстрого ввода операции с диктовкой, недавними фразами и разбором текста.
 * [inputFocusRequester] позволяет форме передать фокус после раскрытия шторки.
 */
@Composable
fun FastInputSection(
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    categories: List<Category>,
    defaultAccountId: String?,
    onDraftParsed: (ParsedTransactionDraft) -> Unit,
    modifier: Modifier = Modifier,
    topSpacing: Dp = 0.dp,
    bottomSpacing: Dp = 0.dp,
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    recentPhrases: List<String> = emptyList(),
    onClearHistory: () -> Unit = {},
    inputFocusRequester: FocusRequester = remember { FocusRequester() },
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val coroutineScope = rememberCoroutineScope()
    val currentOnDraftParsed by rememberUpdatedState(onDraftParsed)
    val currentOnParseFastInput by rememberUpdatedState(onParseFastInput)

    suspend fun parseAndApply(phrase: String) {
        val draft = currentOnParseFastInput?.invoke(phrase, defaultAccountId) ?: return
        currentOnDraftParsed(draft)
    }

    // Плавный асинхронный парсинг при наборе текста с debounce 150 мс (без лагов клавиатуры)
    LaunchedEffect(inputText) {
        if (inputText.isNotBlank()) {
            delay(150L.milliseconds)
            parseAndApply(inputText)
        }
    }

    val phrases = if (recentPhrases.isEmpty()) fastInputExamples(categories) else recentPhrases
    val colors = MaterialTheme.colorScheme

    AnimatedVisibility(
        visible = isExpanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(top = topSpacing, bottom = bottomSpacing),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.outline),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FastInputHeader {
                    focusManager.clearFocus()
                    onExpandedChange(false)
                    onInputTextChange("")
                    onDraftParsed(ParsedTransactionDraft())
                }
                FastInputField(
                    value = inputText,
                    onValueChange = { text ->
                        onInputTextChange(text)
                        if (text.isBlank()) onDraftParsed(ParsedTransactionDraft())
                    },
                    inputFocusRequester = inputFocusRequester,
                    onVoiceClick = onVoiceClick,
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                )
                FastInputPhrases(
                    phrases = phrases,
                    onSelect = { phrase ->
                        onInputTextChange(phrase)
                        coroutineScope.launch { parseAndApply(phrase) }
                    },
                    onClear = onClearHistory.takeIf { recentPhrases.isNotEmpty() },
                )
            }
        }
    }
}

/** Использует названия категорий пользователя, пока история быстрого ввода пуста. */
@Composable
private fun fastInputExamples(categories: List<Category>): List<String> {
    val expenses = remember(categories) {
        categories.filter { it.type == CategoryType.EXPENSE }.take(3)
    }
    return listOfNotNull(
        expenses.getOrNull(0)?.let { stringResource(R.string.fast_input_example, it.name, 1000) },
        expenses.getOrNull(1)?.let { stringResource(R.string.fast_input_example_cash, it.name, 500) },
        expenses.getOrNull(2)?.let { stringResource(R.string.fast_input_example, it.name, 2000) },
        stringResource(R.string.fast_input_example_income),
    )
}

@Composable
private fun FastInputHeader(onClose: () -> Unit) {
    val accent = MaterialTheme.appColors.primaryAccent
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(AppIcons.Sparkle),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = accent,
        )
        Text(
            text = stringResource(R.string.fast_input_title),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(AppIcons.Close),
                contentDescription = stringResource(R.string.fast_input_hide_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Поле фразы и кнопка диктовки на общей подложке без внутренней рамки. */
@Composable
private fun FastInputField(
    value: String,
    onValueChange: (String) -> Unit,
    inputFocusRequester: FocusRequester,
    onVoiceClick: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().focusRequester(inputFocusRequester),
        textStyle = MaterialTheme.typography.bodyMedium,
        placeholder = {
            Text(
                text = stringResource(R.string.fast_input_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = {
            IconButton(onClick = onVoiceClick) {
                Icon(
                    painter = painterResource(AppIcons.Mic),
                    contentDescription = stringResource(R.string.fast_input_voice_cd),
                    tint = appColors.onBrand,
                    modifier = Modifier
                        .size(36.dp)
                        .background(appColors.brand, CircleShape)
                        .padding(8.dp),
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

/** Прокручиваемые подсказки. Очистка доступна только для сохранённых фраз. */
@Composable
private fun FastInputPhrases(
    phrases: List<String>,
    onSelect: (String) -> Unit,
    onClear: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        phrases.forEach { phrase ->
            Surface(
                onClick = { onSelect(phrase) },
                shape = CircleShape,
                color = colors.surface,
            ) {
                Text(
                    text = phrase,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 220.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        if (onClear != null) {
            Surface(onClick = onClear, shape = CircleShape, color = Color.Transparent) {
                Text(
                    text = stringResource(R.string.fast_input_clear_history),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** Раскрывает панель быстрого ввода из заголовка формы. */
@Composable
fun FastInputTriggerChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.appColors.primaryTint,
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(AppIcons.Sparkle),
                contentDescription = null,
                tint = MaterialTheme.appColors.primaryAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.fast_input_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.appColors.primaryAccent
            )
        }
    }
}

private val previewCategories = listOf(
    Category(id = "cat1", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_category_groceries"),
    Category(id = "cat2", name = "Кафе", type = CategoryType.EXPENSE, iconRes = "ic_category_cafe"),
    Category(id = "cat3", name = "Транспорт", type = CategoryType.EXPENSE, iconRes = "ic_category_transport"),
    Category(id = "cat4", name = "Одежда", type = CategoryType.EXPENSE, iconRes = "ic_category_clothing"),
    Category(id = "cat5", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_category_salary")
)

@Preview(name = "FastInputSection - Light", widthDp = 336, locale = "ru")
@Preview(name = "FastInputSection - Large", widthDp = 328, fontScale = 1.3f, locale = "ru")
@Composable
private fun FastInputSectionLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        FastInputSection(
            isExpanded = true,
            onExpandedChange = {},
            categories = previewCategories,
            defaultAccountId = "1",
            onDraftParsed = {},
            inputText = "",
            onInputTextChange = {},
            onVoiceClick = {},
        )
    }
}

@Preview(name = "FastInputSection - Dark", widthDp = 336, locale = "ru")
@Composable
private fun FastInputSectionDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        FastInputSection(
            isExpanded = true,
            onExpandedChange = {},
            categories = previewCategories,
            defaultAccountId = "1",
            onDraftParsed = {},
            inputText = "кофе 390 т-банк",
            recentPhrases = listOf("Кофе 390", "Продукты 1000", "Такси 520"),
            onInputTextChange = {},
            onVoiceClick = {},
        )
    }
}