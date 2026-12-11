package com.example.financetracker.feature.home.presentation.sheets.transaction

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun FastInputSection(
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    categories: List<Category>,
    defaultAccountId: String?,
    onDraftParsed: (ParsedTransactionDraft) -> Unit,
    modifier: Modifier = Modifier,
    bottomSpacing: Dp = 0.dp,
    onParseFastInput: (suspend (text: String, defaultAccountId: String?) -> ParsedTransactionDraft)? = null,
    recentPhrases: List<String> = emptyList(),
    onClearHistory: () -> Unit = {},
) {
    val context = LocalContext.current

    var inputText by remember { mutableStateOf("") }
    val inputFocusRequester = remember { FocusRequester() }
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

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                inputText = spokenText
                coroutineScope.launch {
                    parseAndApply(spokenText)
                }
            }
        }
    }

    // Формируем т9 подсказки на основе первых 5 категорий пользователя (fallback)
    val quickSuggestions = remember(categories) {
        val expenseCategories = categories.filter { it.type == CategoryType.EXPENSE }
        listOfNotNull(
            expenseCategories.getOrNull(0)?.let { "${it.name} 1000" },
            expenseCategories.getOrNull(1)?.let { "${it.name} 500 наличка" },
            expenseCategories.getOrNull(2)?.let { "${it.name} 2000" },
            "Зарплата 50000"
        )
    }

    val phrasesToDisplay = if (recentPhrases.isNotEmpty()) recentPhrases else quickSuggestions

    // Развернутая панель ввода
    AnimatedVisibility(
        visible = isExpanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomSpacing)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .border(1.dp, MaterialTheme.appColors.primaryAccent, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Быстрый ввод",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.appColors.primaryAccent
                )
                IconButton(
                    onClick = {
                        onExpandedChange(false)
                        inputText = ""
                        onDraftParsed(ParsedTransactionDraft())
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Скрыть",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Поле ввода фразы
            OutlinedTextField(
                value = inputText,
                onValueChange = { text ->
                    inputText = text
                    if (text.isBlank()) {
                        onDraftParsed(ParsedTransactionDraft())
                    }
                },
                placeholder = {
                    Text(
                        text = "например: продукты 2000 наличка",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Что запишем? (например, «Такси 450»)")
                            }
                            try {
                                voiceLauncher.launch(intent)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Голосовой ввод недоступен на устройстве",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Голосовой ввод",
                            tint = MaterialTheme.appColors.primaryAccent
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.appColors.primaryAccent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(inputFocusRequester)
            )

            // Лента недавних запросов или стартовых подсказок
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                phrasesToDisplay.forEach { suggestion ->
                    Surface(
                        onClick = {
                            inputText = suggestion
                            coroutineScope.launch {
                                parseAndApply(suggestion)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.appColors.primaryAccent)
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.appColors.primaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .widthIn(max = 220.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (recentPhrases.isNotEmpty()) {
                    Surface(
                        onClick = onClearHistory,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = stringResource(R.string.fast_input_clear_history),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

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
        border = BorderStroke(1.dp, MaterialTheme.appColors.primaryAccent),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                tint = MaterialTheme.appColors.primaryAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Быстрый ввод",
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

@Preview(name = "FastInputSection - Light", showBackground = true)
@Composable
private fun FastInputSectionLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        FastInputSection(
            isExpanded = true,
            onExpandedChange = {},
            categories = previewCategories,
            defaultAccountId = "1",
            onDraftParsed = {}
        )
    }
}

@Preview(name = "FastInputSection - Dark", showBackground = true)
@Composable
private fun FastInputSectionDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        FastInputSection(
            isExpanded = true,
            onExpandedChange = {},
            categories = previewCategories,
            defaultAccountId = "1",
            onDraftParsed = {}
        )
    }
}