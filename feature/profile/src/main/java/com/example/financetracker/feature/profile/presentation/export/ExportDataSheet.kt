package com.example.financetracker.feature.profile.presentation.export

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppSecondaryButton
import com.example.financetracker.core.uikit.components.calendar.AppDatePickerSheet
import com.example.financetracker.core.uikit.components.selector.AppSegmentedControl
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.domain.export.BackupImportPreview
import com.example.financetracker.feature.profile.domain.export.CsvDelimiter
import com.example.financetracker.feature.profile.domain.export.CsvPeriodPreset
import com.example.financetracker.feature.profile.domain.export.ExportFormat
import com.example.financetracker.feature.profile.presentation.profile.sheets.ProfileSheet
import com.example.financetracker.feature.profile.presentation.profile.sheets.ProfileSheetGroup
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class CustomDateTarget { START, END }

private val ExportDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val BackupDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val ExportMetricRowMinHeight = 48.dp
private val ExportTabMinHeight = 360.dp

/** Модальная шторка настройки экспорта (CSV/JSON) и восстановления из JSON-бэкапа. */
@Composable
internal fun ExportDataSheet(
    uiState: ExportUiState,
    onFormatSelected: (ExportFormat) -> Unit,
    onPeriodSelected: (CsvPeriodPreset) -> Unit,
    onCustomStartDateSelected: (LocalDate) -> Unit,
    onCustomEndDateSelected: (LocalDate) -> Unit,
    onDelimiterSelected: (CsvDelimiter) -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
) {
    var pickingDateTarget by rememberSaveable { mutableStateOf<CustomDateTarget?>(null) }

    val csvTabLabel = stringResource(R.string.export_format_csv)
    val jsonTabLabel = stringResource(R.string.export_format_json)
    val formats = remember { ExportFormat.entries }
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = uiState.format.ordinal,
        pageCount = { formats.size },
    )
    val currentFormat by rememberUpdatedState(uiState.format)
    val currentOnFormatSelected by rememberUpdatedState(onFormatSelected)

    LaunchedEffect(uiState.format) {
        val target = uiState.format.ordinal
        if (!pagerState.isScrollInProgress && pagerState.targetPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val format = formats[page]
                if (format != currentFormat) {
                    currentOnFormatSelected(format)
                }
            }
    }

    ProfileSheet(
        title = stringResource(R.string.profile_export_title),
        onDismiss = onDismiss,
        snackbarHostState = snackbarHostState,
    ) {
        AppSegmentedControl(
            items = formats,
            selectedItem = formats[pagerState.currentPage],
            onItemSelected = { format ->
                onFormatSelected(format)
                coroutineScope.launch { pagerState.animateScrollToPage(format.ordinal) }
            },
            indicatorPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            label = { format ->
                when (format) {
                    ExportFormat.CSV -> csvTabLabel
                    ExportFormat.JSON -> jsonTabLabel
                }
            },
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            beyondViewportPageCount = 1,
            pageSpacing = 20.dp,
            verticalAlignment = Alignment.Top,
            key = { page -> page },
        ) { page ->
            val format = formats[page]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ExportTabMinHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (format) {
                        ExportFormat.CSV -> CsvExportContent(
                            uiState = uiState,
                            onPeriodSelected = onPeriodSelected,
                            onPickStartDate = { pickingDateTarget = CustomDateTarget.START },
                            onPickEndDate = { pickingDateTarget = CustomDateTarget.END },
                            onDelimiterSelected = onDelimiterSelected,
                        )

                        ExportFormat.JSON -> JsonExportContent(uiState = uiState)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExportPrimaryButton(
                        text = stringResource(
                            if (format == ExportFormat.CSV) {
                                R.string.export_action_csv
                            } else {
                                R.string.export_action_json
                            }
                        ),
                        enabled = uiState.canExport,
                        isLoading = uiState.isExporting,
                        onClick = onExportClick,
                    )

                    if (format == ExportFormat.JSON) {
                        AppSecondaryButton(
                            text = stringResource(R.string.backup_import_action),
                            onClick = onImportClick,
                            enabled = uiState.canImport,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    uiState.pendingImport?.let { preview ->
        BackupImportConfirmDialog(
            preview = preview,
            isImporting = uiState.isImporting,
            onConfirm = onConfirmImport,
            onDismiss = onCancelImport,
        )
    }

    pickingDateTarget?.let { target ->
        val initialDate = if (target == CustomDateTarget.START) {
            uiState.customStartDate
        } else {
            uiState.customEndDate
        }
        ExportDatePickerDialog(
            initialDate = initialDate,
            onDateSelected = { selected ->
                if (target == CustomDateTarget.START) {
                    onCustomStartDateSelected(selected)
                } else {
                    onCustomEndDateSelected(selected)
                }
                pickingDateTarget = null
            },
            onDismiss = { pickingDateTarget = null },
        )
    }
}

@Composable
private fun CsvExportContent(
    uiState: ExportUiState,
    onPeriodSelected: (CsvPeriodPreset) -> Unit,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    onDelimiterSelected: (CsvDelimiter) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        CsvPeriodPreset.entries.forEach { preset ->
            ExportOptionChip(
                text = stringResource(preset.labelRes),
                selected = uiState.periodPreset == preset,
                onClick = { onPeriodSelected(preset) },
            )
        }
    }

    AnimatedVisibility(
        visible = uiState.periodPreset == CsvPeriodPreset.CUSTOM,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DateRangeField(
                label = stringResource(R.string.export_date_from),
                value = remember(uiState.customStartDate) {
                    ExportDateFormatter.format(uiState.customStartDate)
                },
                onClick = onPickStartDate,
                modifier = Modifier.weight(1f),
            )
            DateRangeField(
                label = stringResource(R.string.export_date_to),
                value = remember(uiState.customEndDate) {
                    ExportDateFormatter.format(uiState.customEndDate)
                },
                onClick = onPickEndDate,
                modifier = Modifier.weight(1f),
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    ProfileSheetGroup {
        Column {
            ExportMetricRow(
                label = stringResource(R.string.export_metric_transactions),
                value = uiState.csvTransactionsCount.toString(),
            )
            SheetGroupDivider()
            ExportMetricRow(
                label = stringResource(R.string.export_metric_encoding),
                value = stringResource(R.string.export_metric_encoding_value),
            )
            SheetGroupDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ExportMetricRowMinHeight)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.export_metric_delimiter),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportOptionChip(
                        text = stringResource(R.string.export_delimiter_semicolon),
                        selected = uiState.delimiter == CsvDelimiter.SEMICOLON,
                        onClick = { onDelimiterSelected(CsvDelimiter.SEMICOLON) },
                    )
                    ExportOptionChip(
                        text = stringResource(R.string.export_delimiter_comma),
                        selected = uiState.delimiter == CsvDelimiter.COMMA,
                        onClick = { onDelimiterSelected(CsvDelimiter.COMMA) },
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = uiState.csvTransactionsCount == 0,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Text(
            text = stringResource(R.string.export_csv_empty_hint),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun JsonExportContent(uiState: ExportUiState) {
    ProfileSheetGroup {
        Column {
            ExportMetricRow(
                label = stringResource(R.string.export_metric_accounts),
                value = uiState.jsonAccountsCount.toString(),
            )
            SheetGroupDivider()
            ExportMetricRow(
                label = stringResource(R.string.export_metric_categories),
                value = uiState.jsonCategoriesCount.toString(),
            )
            SheetGroupDivider()
            ExportMetricRow(
                label = stringResource(R.string.export_metric_transactions),
                value = uiState.jsonTransactionsCount.toString(),
            )
            SheetGroupDivider()
            ExportMetricRow(
                label = stringResource(R.string.export_metric_extra),
                value = stringResource(R.string.export_metric_extra_value),
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        text = stringResource(R.string.export_json_footnote),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ExportOptionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surface,
        border = if (selected) null else BorderStroke(1.dp, colors.outline),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun DateRangeField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
        }
    }
}

@Composable
private fun ExportMetricRow(
    label: String,
    value: String,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ExportMetricRowMinHeight)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun SheetGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
    )
}

@Composable
private fun ExportPrimaryButton(
    text: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onPrimary,
            )
        } else {
            Text(text = text, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BackupImportConfirmDialog(
    preview: BackupImportPreview,
    isImporting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val formattedDate = remember(preview.exportedAtEpochMillis) {
        Instant.ofEpochMilli(preview.exportedAtEpochMillis)
            .atZone(ZoneId.systemDefault())
            .format(BackupDateTimeFormatter)
    }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.backup_import_confirm_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.backup_import_confirm_date, formattedDate),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.backup_import_confirm_summary,
                        preview.accountsCount,
                        preview.categoriesCount,
                        preview.transactionsCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.backup_import_confirm_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isImporting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError,
                ),
            ) {
                if (isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.onError,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.backup_import_confirm_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isImporting,
            ) {
                Text(
                    text = stringResource(R.string.backup_import_cancel_button),
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

/**
 * Диалог выбора даты в стиле Samsung One UI 9.
 */
@Composable
private fun ExportDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDatePickerSheet(
        selectedDate = initialDate,
        onDateSelected = onDateSelected,
        onDismiss = onDismiss,
        maxDate = LocalDate.now(),
    )
}

@get:StringRes
private val CsvPeriodPreset.labelRes: Int
    get() = when (this) {
        CsvPeriodPreset.ALL -> R.string.export_period_all
        CsvPeriodPreset.CURRENT_MONTH -> R.string.export_period_month
        CsvPeriodPreset.PREVIOUS_MONTH -> R.string.export_period_prev_month
        CsvPeriodPreset.CURRENT_YEAR -> R.string.export_period_year
        CsvPeriodPreset.CUSTOM -> R.string.export_period_custom
    }

@Preview(name = "Export CSV Custom · Light", widthDp = 360, locale = "ru")
@Composable
private fun ExportCsvLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        ExportDataSheet(
            uiState = ExportUiState(
                format = ExportFormat.CSV,
                periodPreset = CsvPeriodPreset.CUSTOM,
                customStartDate = LocalDate.of(2026, 10, 1),
                customEndDate = LocalDate.of(2026, 12, 28),
                csvTransactionsCount = 124,
            ),
            onFormatSelected = {},
            onPeriodSelected = {},
            onCustomStartDateSelected = {},
            onCustomEndDateSelected = {},
            onDelimiterSelected = {},
            onExportClick = {},
            onImportClick = {},
            onConfirmImport = {},
            onCancelImport = {},
            onDismiss = {},
        )
    }
}

@Preview(
    name = "Export JSON · Dark",
    widthDp = 360,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ExportJsonDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        ExportDataSheet(
            uiState = ExportUiState(
                format = ExportFormat.JSON,
                jsonAccountsCount = 4,
                jsonCategoriesCount = 24,
                jsonTransactionsCount = 767,
            ),
            onFormatSelected = {},
            onPeriodSelected = {},
            onCustomStartDateSelected = {},
            onCustomEndDateSelected = {},
            onDelimiterSelected = {},
            onExportClick = {},
            onImportClick = {},
            onConfirmImport = {},
            onCancelImport = {},
            onDismiss = {},
        )
    }
}