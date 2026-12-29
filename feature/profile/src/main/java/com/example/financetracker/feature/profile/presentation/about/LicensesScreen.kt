package com.example.financetracker.feature.profile.presentation.about

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R

private data class OpenSourceLibrary(
    val id: String,
    val name: String,
    val author: String,
    @StringRes val licenseNameRes: Int,
    @StringRes val licenseTextRes: Int,
)

private val ProjectLibraries = listOf(
    OpenSourceLibrary(
        id = "androidx_jetpack",
        name = "AndroidX Jetpack (Compose, Material 3, Navigation 3, Room, DataStore, Lifecycle)",
        author = "Google LLC",
        licenseNameRes = R.string.license_type_apache_2,
        licenseTextRes = R.string.license_apache_2_text,
    ),
    OpenSourceLibrary(
        id = "kotlin",
        name = "Kotlin, Coroutines & Serialization",
        author = "JetBrains s.r.o.",
        licenseNameRes = R.string.license_type_apache_2,
        licenseTextRes = R.string.license_apache_2_text,
    ),
    OpenSourceLibrary(
        id = "koin",
        name = "Koin",
        author = "InsertKoin.io",
        licenseNameRes = R.string.license_type_apache_2,
        licenseTextRes = R.string.license_apache_2_text,
    ),
    OpenSourceLibrary(
        id = "onnxruntime",
        name = "ONNX Runtime",
        author = "Microsoft Corporation",
        licenseNameRes = R.string.license_type_mit,
        licenseTextRes = R.string.license_mit_text,
    ),
    OpenSourceLibrary(
        id = "coil",
        name = "Coil",
        author = "Coil Contributors",
        licenseNameRes = R.string.license_type_apache_2,
        licenseTextRes = R.string.license_apache_2_text,
    ),
    OpenSourceLibrary(
        id = "ktor",
        name = "Ktor Client",
        author = "JetBrains s.r.o.",
        licenseNameRes = R.string.license_type_apache_2,
        licenseTextRes = R.string.license_apache_2_text,
    ),
    OpenSourceLibrary(
        id = "lucide_icons",
        name = "Lucide Icons",
        author = "Lucide Contributors",
        licenseNameRes = R.string.license_type_isc,
        licenseTextRes = R.string.license_isc_text,
    ),
)

/**
 * Экран со списком библиотек с открытым исходным кодом и текстами их лицензий.
 *
 * @param onBack Возвращает на экран «О приложении».
 * @param modifier Модификатор корневого контейнера экрана.
 */
@Composable
fun LicensesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val collapseFraction = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val layoutDirection = LocalLayoutDirection.current
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
    ) { innerPadding ->
        val topAndSideInsets = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(topAndSideInsets)
                .consumeWindowInsets(topAndSideInsets),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = CompactTopBarHeight + 8.dp,
                    end = 16.dp,
                    bottom = 24.dp + innerPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "licenses_intro") {
                    Text(
                        text = stringResource(R.string.licenses_intro),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                items(
                    items = ProjectLibraries,
                    key = { it.id },
                ) { library ->
                    LicenseItemCard(
                        library = library,
                        isExpanded = expandedId == library.id,
                        onToggle = {
                            expandedId = if (expandedId == library.id) null else library.id
                        },
                    )
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = stringResource(R.string.about_licenses),
                backContentDescription = stringResource(R.string.about_back_cd),
                onBack = onBack,
                collapseFraction = { collapseFraction.value },
            )
        }
    }
}

/** Раскрывающаяся карточка одной библиотеки с автором, типом и текстом лицензии. */
@Composable
private fun LicenseItemCard(
    library: OpenSourceLibrary,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = library.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = library.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceVariant,
                        ) {
                            Text(
                                text = stringResource(library.licenseNameRes),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                Icon(
                    painter = painterResource(
                        if (isExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown
                    ),
                    contentDescription = stringResource(
                        if (isExpanded) R.string.licenses_collapse_cd else R.string.licenses_expand_cd,
                    ),
                    tint = colors.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.outlineVariant.copy(alpha = 0.5f),
                    )
                    Text(
                        text = stringResource(library.licenseTextRes),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "Licenses · Light", widthDp = 360, heightDp = 780, locale = "ru")
@Composable
private fun LicensesLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        LicensesScreen(onBack = {})
    }
}

@Preview(
    name = "Licenses · Dark",
    widthDp = 360,
    heightDp = 780,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LicensesDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        LicensesScreen(onBack = {})
    }
}

@Preview(name = "Licenses · Large font", widthDp = 360, heightDp = 780, locale = "ru", fontScale = 1.3f)
@Composable
private fun LicensesLargeFontPreview() {
    FinancetrackerTheme(darkTheme = false) {
        LicensesScreen(onBack = {})
    }
}
