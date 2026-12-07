package com.example.financetracker.feature.analytics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.analytics.presentation.model.AnalyticsSummaryUi

@Composable
fun AnalyticsSummaryCard(
    summary: AnalyticsSummaryUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val incomeColor = MaterialTheme.appColors.income
    val lineColor = colors.outline.copy(alpha = 0.5f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, lineColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 10.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryColumn("Доходы", summary.incomeText, incomeColor, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(28.dp), thickness = 1.dp, color = lineColor)
            SummaryColumn("Расходы", summary.expenseText, colors.error, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(28.dp), thickness = 1.dp, color = lineColor)
            SummaryColumn(
                title = "Разница",
                value = summary.balanceText,
                valueColor = if (summary.isBalancePositive) incomeColor else colors.error,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryColumn(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Положительная разница — светлая", widthDp = 360)
@Composable
private fun AnalyticsSummaryLightPreview() {
    AnalyticsSummaryPreview(
        darkTheme = false,
        summary = AnalyticsSummaryUi("76 625 ₽", "69 830 ₽", "+6 795 ₽", true),
    )
}

@Preview(name = "Отрицательная разница — тёмная", widthDp = 360)
@Preview(name = "Большие суммы — крупный шрифт", widthDp = 288, fontScale = 1.5f)
@Composable
private fun AnalyticsSummaryDarkPreview() {
    AnalyticsSummaryPreview(
        darkTheme = true,
        summary = AnalyticsSummaryUi("1 250 000 ₽", "1 450 000 ₽", "−200 000 ₽", false),
    )
}

@Composable
private fun AnalyticsSummaryPreview(darkTheme: Boolean, summary: AnalyticsSummaryUi) {
    FinancetrackerTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsSummaryCard(summary = summary, modifier = Modifier.padding(16.dp))
        }
    }
}
