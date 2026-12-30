package ru.krusling.limito.core.uikit.components.icon

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.krusling.limito.core.uikit.R
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme

/**
 * Фирменная векторная иконка приложения Лимито в стиле Samsung One UI 9.
 *
 * @param modifier Модификатор корневого контейнера.
 * @param size Размер стороны иконки.
 * @param cornerRadius Радиус скругления углов контейнера.
 */
@Composable
fun LimitoBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    cornerRadius: Dp = size * 0.28f,
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = 4.dp,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_brand_limito_icon),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(name = "LimitoBrandIcon · Light", showBackground = true)
@Preview(
    name = "LimitoBrandIcon · Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LimitoBrandIconPreview() {
    FinancetrackerTheme(darkTheme = isSystemInDarkTheme()) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LimitoBrandIcon(size = 48.dp)
                LimitoBrandIcon(size = 64.dp)
                LimitoBrandIcon(size = 96.dp)
                LimitoBrandIcon(size = 64.dp, cornerRadius = 32.dp)
            }
        }
    }
}
