package com.example.financetracker.core.uikit.components.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.uikit.R
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/**
 * Единая информационная модальная шторка с закреплённым заголовком, кнопкой закрытия
 * и прокручиваемым содержимым в стиле Samsung One UI 9.
 *
 * @param title Заголовок шторки.
 * @param onDismiss Закрывает шторку по кнопке, жесту или системному «Назад».
 * @param modifier Внешний [Modifier] шторки.
 * @param closeContentDescription Описание кнопки закрытия для TalkBack.
 * @param content Прокручиваемое содержимое под заголовком.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInfoBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    closeContentDescription: String = stringResource(R.string.sheet_close_cd),
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val color = MaterialTheme.colorScheme.surface

    if (LocalInspectionMode.current) {
        Surface(modifier = modifier, shape = shape, color = color) {
            AppInfoSheetBody(
                title = title,
                closeContentDescription = closeContentDescription,
                onDismiss = onDismiss,
                snackbarHostState = snackbarHostState,
                content = content,
            )
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        shape = shape,
        containerColor = color,
    ) {
        AppInfoSheetBody(
            title = title,
            closeContentDescription = closeContentDescription,
            onDismiss = onDismiss,
            snackbarHostState = snackbarHostState,
            content = content,
        )
    }
}

@Composable
private fun AppInfoSheetBody(
    title: String,
    closeContentDescription: String,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 10.dp, end = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(AppIcons.Close),
                        contentDescription = closeContentDescription,
                        tint = colors.onSurface,
                    )
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }

        if (snackbarHostState != null) {
            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
            )
        }
    }
}

/**
 * Объединяет связанные строки внутри [AppInfoBottomSheet] на общей подложке с тонкой рамкой.
 */
@Composable
fun AppInfoSheetGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
        content = content,
    )
}

@Preview(name = "AppInfoBottomSheet · Light", showBackground = true, locale = "ru")
@Composable
private fun AppInfoBottomSheetLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppInfoBottomSheet(title = "Детали периода", onDismiss = {}) {
            AppInfoSheetGroup {
                Box(modifier = Modifier.padding(16.dp)) {
                    Text("Пример группы параметров")
                }
            }
        }
    }
}

@Preview(name = "AppInfoBottomSheet · Dark", showBackground = true, locale = "ru")
@Composable
private fun AppInfoBottomSheetDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AppInfoBottomSheet(title = "Детали периода", onDismiss = {}) {
            AppInfoSheetGroup {
                Box(modifier = Modifier.padding(16.dp)) {
                    Text("Пример группы параметров")
                }
            }
        }
    }
}
