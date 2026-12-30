package ru.krusling.limito.feature.profile.presentation.about

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.krusling.limito.core.uikit.components.icon.AppIcons
import ru.krusling.limito.core.uikit.components.scroll.BottomEdgeFade
import ru.krusling.limito.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import ru.krusling.limito.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import ru.krusling.limito.core.uikit.components.topbar.CollapsibleTopBar
import ru.krusling.limito.core.uikit.components.topbar.CompactTopBarHeight
import ru.krusling.limito.core.uikit.components.topbar.rememberTopBarCollapseFraction
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme
import ru.krusling.limito.feature.profile.R
import ru.krusling.limito.feature.profile.presentation.profile.components.ProfileItemCard

/**
 * Экран «О приложении» со сведениями о версии, офлайн-режиме и локальными документами.
 *
 * @param onBack Возвращает на предыдущий экран.
 * @param onOpenPrivacyPolicy Открывает локальную политику конфиденциальности.
 * @param onOpenTermsOfUse Открывает локальные условия использования.
 * @param onOpenLicenses Открывает экран лицензий открытого кода.
 * @param modifier Модификатор корневого контейнера экрана.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfUse: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appVersionName = remember(context) { context.resolveAppVersionName() }

    AboutScreenContent(
        appVersionName = appVersionName,
        onBack = onBack,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onOpenTermsOfUse = onOpenTermsOfUse,
        onOpenLicenses = onOpenLicenses,
        modifier = modifier,
    )
}

/**
 * Отображает содержимое экрана «О приложении» без зависимости от Android-контекста.
 */
@Composable
internal fun AboutScreenContent(
    appVersionName: String,
    onBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfUse: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val collapseFraction = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val layoutDirection = LocalLayoutDirection.current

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
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "about_hero") {
                    AboutHeroSection(appVersionName = appVersionName)
                }
                item(key = "about_offline") {
                    AboutOfflineCard()
                }
                item(key = "about_documents") {
                    AboutDocumentsCard(
                        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                        onOpenTermsOfUse = onOpenTermsOfUse,
                        onOpenLicenses = onOpenLicenses,
                    )
                }
                item(key = "about_footer") {
                    Text(
                        text = stringResource(R.string.profile_about_copyright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = stringResource(R.string.profile_about_title),
                backContentDescription = stringResource(R.string.about_back_cd),
                onBack = onBack,
                collapseFraction = { collapseFraction.value },
            )
        }
    }
}

/** Знак приложения, название, версия и краткое описание. */
@Composable
private fun AboutHeroSection(appVersionName: String) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.size(58.dp),
            shape = RoundedCornerShape(17.dp),
            color = colors.primary,
            shadowElevation = 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(AppIcons.Wallet),
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.profile_about_app_name),
            style = MaterialTheme.typography.titleLarge,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.profile_about_tagline),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.profile_about_version, appVersionName),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.profile_about_description),
            modifier = Modifier.widthIn(max = 280.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Карточка с описанием автономной работы приложения без интернета. */
@Composable
private fun AboutOfflineCard() {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(AppIcons.Smartphone),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.profile_about_offline_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.profile_about_offline_description),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** Группа кликабельных документов и лицензий открытого кода. */
@Composable
private fun AboutDocumentsCard(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfUse: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column {
            ProfileItemCard(
                title = stringResource(R.string.about_privacy_policy),
                iconRes = AppIcons.ShieldCheck,
                onClick = onOpenPrivacyPolicy,
                iconTint = colors.onSurfaceVariant,
                iconBackgroundColor = colors.surfaceVariant,
                showDivider = true,
            )
            ProfileItemCard(
                title = stringResource(R.string.about_terms_of_use),
                iconRes = AppIcons.Document,
                onClick = onOpenTermsOfUse,
                iconTint = colors.onSurfaceVariant,
                iconBackgroundColor = colors.surfaceVariant,
                showDivider = true,
            )
            ProfileItemCard(
                title = stringResource(R.string.about_licenses),
                iconRes = AppIcons.Licenses,
                onClick = onOpenLicenses,
                iconTint = colors.onSurfaceVariant,
                iconBackgroundColor = colors.surfaceVariant,
            )
        }
    }
}

@Preview(name = "About · Light", widthDp = 360, heightDp = 780, locale = "ru")
@Preview(
    name = "About · Dark",
    widthDp = 360,
    heightDp = 780,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "About · Large font", widthDp = 360, heightDp = 780, locale = "ru", fontScale = 1.3f)
@Composable
private fun AboutScreenPreview() {
    FinancetrackerTheme(darkTheme = isSystemInDarkTheme()) {
        AboutScreenContent(
            appVersionName = "0.7.0-beta.1",
            onBack = {},
            onOpenPrivacyPolicy = {},
            onOpenTermsOfUse = {},
            onOpenLicenses = {},
        )
    }
}
