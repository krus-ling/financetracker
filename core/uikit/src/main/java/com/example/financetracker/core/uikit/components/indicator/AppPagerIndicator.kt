package com.example.financetracker.core.uikit.components.indicator

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors

/**
 * Индикатор текущей страницы для [androidx.compose.foundation.pager.HorizontalPager]:
 * неактивные страницы отображаются точками, активная — вытягивается в капсулу.
 *
 * @param pageCount Общее количество страниц. При значении `<= 1` индикатор не отрисовывается.
 * @param currentPage Индекс активной страницы (с нуля).
 * @param modifier Внешний модификатор контейнера индикатора (например, отступы).
 * @param activeColor Цвет активного индикатора.
 * @param inactiveColor Цвет неактивных точек.
 */
@Composable
fun AppPagerIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.appColors.primaryAccent,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
) {
    if (pageCount <= 1) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isCurrent = index == currentPage
            val indicatorWidth by animateDpAsState(
                targetValue = if (isCurrent) 16.dp else 6.dp,
                label = "pagerIndicatorWidth"
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(indicatorWidth)
                    .clip(CircleShape)
                    .background(if (isCurrent) activeColor else inactiveColor)
            )
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun AppPagerIndicatorLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppPagerIndicator(pageCount = 4, currentPage = 0)
                AppPagerIndicator(pageCount = 4, currentPage = 2)
            }
        }
    }
}

@Preview(name = "Dark", showBackground = true)
@Composable
private fun AppPagerIndicatorDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppPagerIndicator(pageCount = 4, currentPage = 1)
                AppPagerIndicator(pageCount = 4, currentPage = 3)
            }
        }
    }
}