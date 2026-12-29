package com.example.financetracker.core.uikit.components.indicator

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Определяет цвет индикатора лимита по доле использования.
 *
 * @param progress Отношение потраченной суммы к лимиту. Конечные значения строго выше
 * `1f` означают перерасход. Для `NaN` и бесконечности возвращается цвет `income`.
 * @param warningThreshold Нижняя граница предупреждения включительно. По умолчанию `0.8f`.
 * @return Цвет темы для обычного состояния, предупреждения или перерасхода.
 */
@Composable
fun budgetLimitStatusColor(
    progress: Float,
    warningThreshold: Float = 0.8f,
): Color = when {
    !progress.isFinite() -> MaterialTheme.appColors.income
    progress > 1f -> MaterialTheme.colorScheme.error
    progress >= warningThreshold -> MaterialTheme.appColors.warn
    else -> MaterialTheme.appColors.income
}

/**
 * Горизонтальная шкала прогресса месячного лимита со скруглёнными краями.
 *
 * @param progress Отношение потраченной суммы к лимиту. Конечные значения выше `1f`
 * заполняют шкалу целиком. При значениях до нуля включительно, `NaN` и бесконечности
 * остаётся пустой трек без цветовой точки.
 * @param fillColor Цвет заполненной части шкалы.
 * @param modifier Модификатор внешнего контейнера шкалы.
 * @param trackColor Цвет трека. По умолчанию используется `surfaceVariant` текущей темы.
 * @param height Высота шкалы. По умолчанию `6.dp`.
 */
@Composable
fun AppBudgetProgressBar(
    progress: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 6.dp,
) {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (safeProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(safeProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillColor)
            )
        }
    }
}

@Preview(name = "Светлая тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun AppBudgetProgressBarLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        AppBudgetProgressBarPreviewContent()
    }
}

@Preview(name = "Тёмная тема", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppBudgetProgressBarDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        AppBudgetProgressBarPreviewContent()
    }
}

@Composable
private fun AppBudgetProgressBarPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (percent in listOf(0, 50, 85, 110)) {
                val progress = percent / 100f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${percent}%",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    AppBudgetProgressBar(
                        progress = progress,
                        fillColor = budgetLimitStatusColor(progress),
                    )
                }
            }
        }
    }
}