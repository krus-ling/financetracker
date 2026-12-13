package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.components.button.AppPrimaryButton
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.R

/**
 * Пустое состояние вкладки расходов или доходов с переходом к выбору периода.
 *
 * @param isIncome Признак типа вкладки (true — доходы, false — расходы).
 * @param onChoosePeriod Открывает диалог выбора периода.
 * @param modifier Модификатор контейнера карточки.
 */
@Composable
internal fun AnalyticsEmptyPeriodCard(
    isIncome: Boolean,
    onChoosePeriod: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val title = if (isIncome) R.string.analytics_empty_income_title else R.string.analytics_empty_expense_title
    val description = if (isIncome) {
        R.string.analytics_empty_income_description
    } else {
        R.string.analytics_empty_expense_description
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyPeriodIllustration(modifier = Modifier.padding(bottom = 16.dp))
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(description),
                modifier = Modifier.widthIn(max = 240.dp).padding(top = 8.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            AppPrimaryButton(
                text = stringResource(R.string.analytics_empty_period_action),
                onClick = onChoosePeriod,
            )
        }
    }
}

/**
 * Иллюстрация пустого состояния периода с круглым градиентом.
 *
 * @param modifier Модификатор контейнера иллюстрации.
 */
@Composable
private fun EmptyPeriodIllustration(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.appColors.primaryAccent
    val track = accent.copy(alpha = 0.24f)
    val highlight = accent.copy(alpha = 0.72f)

    Surface(
        modifier = modifier.size(92.dp),
        shape = CircleShape,
        color = MaterialTheme.appColors.primaryTint,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Box(
            modifier = Modifier
                .padding(16.dp)
                .drawWithCache {
                    val strokeWidth = 8.dp.toPx()
                    val brush = Brush.sweepGradient(
                        0f to highlight,
                        0.24f to track,
                        0.96f to track,
                        1f to highlight,
                    )
                    val stroke = Stroke(width = strokeWidth)
                    val radius = (size.minDimension - strokeWidth) / 2f

                    onDrawBehind {
                        drawCircle(
                            brush = brush,
                            radius = radius,
                            style = stroke,
                        )
                    }
                }
        )
    }
}

@Preview(name = "Нет расходов — светлая тема", showBackground = true)
@Composable
private fun EmptyExpensePeriodPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AnalyticsEmptyPeriodCard(isIncome = false, onChoosePeriod = {})
    }
}

@Preview(name = "Нет доходов — тёмная тема", showBackground = true)
@Composable
private fun EmptyIncomePeriodPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AnalyticsEmptyPeriodCard(isIncome = true, onChoosePeriod = {})
    }
}