package com.example.financetracker.feature.profile.presentation.about

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetracker.core.uikit.components.scroll.BottomEdgeFade
import com.example.financetracker.core.uikit.components.scroll.StandardBottomEdgeFadeHeight
import com.example.financetracker.core.uikit.components.scroll.rememberBottomEdgeFadeAlpha
import com.example.financetracker.core.uikit.components.topbar.CollapsibleTopBar
import com.example.financetracker.core.uikit.components.topbar.CompactTopBarHeight
import com.example.financetracker.core.uikit.components.topbar.rememberTopBarCollapseFraction
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.feature.profile.R

private data class LegalSection(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
)

private data class LegalMetaRow(
    @StringRes val labelRes: Int,
    @StringRes val valueRes: Int,
)

private val LegalMetadataRows = listOf(
    LegalMetaRow(R.string.legal_app_label, R.string.legal_app_value),
    LegalMetaRow(R.string.legal_effective_date_label, R.string.legal_effective_date_value),
    LegalMetaRow(R.string.legal_developer_label, R.string.legal_developer_value),
    LegalMetaRow(R.string.legal_contact_label, R.string.legal_contact_value),
)

private val PrivacyPolicySections = listOf(
    LegalSection(R.string.privacy_section_1_title, R.string.privacy_section_1_body),
    LegalSection(R.string.privacy_section_2_title, R.string.privacy_section_2_body),
    LegalSection(R.string.privacy_section_3_title, R.string.privacy_section_3_body),
    LegalSection(R.string.privacy_section_4_title, R.string.privacy_section_4_body),
    LegalSection(R.string.privacy_section_5_title, R.string.privacy_section_5_body),
    LegalSection(R.string.privacy_section_6_title, R.string.privacy_section_6_body),
    LegalSection(R.string.privacy_section_7_title, R.string.privacy_section_7_body),
    LegalSection(R.string.privacy_section_8_title, R.string.privacy_section_8_body),
    LegalSection(R.string.privacy_section_9_title, R.string.privacy_section_9_body),
    LegalSection(R.string.privacy_section_10_title, R.string.privacy_section_10_body),
)

private val TermsOfUseSections = listOf(
    LegalSection(R.string.terms_section_1_title, R.string.terms_section_1_body),
    LegalSection(R.string.terms_section_2_title, R.string.terms_section_2_body),
    LegalSection(R.string.terms_section_3_title, R.string.terms_section_3_body),
    LegalSection(R.string.terms_section_4_title, R.string.terms_section_4_body),
    LegalSection(R.string.terms_section_5_title, R.string.terms_section_5_body),
    LegalSection(R.string.terms_section_6_title, R.string.terms_section_6_body),
    LegalSection(R.string.terms_section_7_title, R.string.terms_section_7_body),
)

/**
 * Универсальный офлайн-экран для отображения политики конфиденциальности или условий использования.
 *
 * @param documentType Тип отображаемого документа.
 * @param onBack Возвращает на экран «О приложении».
 * @param modifier Модификатор корневого контейнера экрана.
 */
@Composable
fun LegalDocumentScreen(
    documentType: LegalDocumentType,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val collapseFraction = rememberTopBarCollapseFraction(listState)
    val bottomFadeAlpha = rememberBottomEdgeFadeAlpha(listState)
    val layoutDirection = LocalLayoutDirection.current

    val titleRes = when (documentType) {
        LegalDocumentType.PRIVACY_POLICY -> R.string.about_privacy_policy
        LegalDocumentType.TERMS_OF_USE -> R.string.about_terms_of_use
    }
    val sections = remember(documentType) {
        when (documentType) {
            LegalDocumentType.PRIVACY_POLICY -> PrivacyPolicySections
            LegalDocumentType.TERMS_OF_USE -> TermsOfUseSections
        }
    }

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
                item(key = "legal_metadata") {
                    LegalMetadataCard()
                }
                items(
                    items = sections,
                    key = { it.titleRes },
                ) { section ->
                    LegalSectionCard(section = section)
                }
            }

            BottomEdgeFade(
                alpha = { bottomFadeAlpha.value },
                height = StandardBottomEdgeFadeHeight + innerPadding.calculateBottomPadding(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            CollapsibleTopBar(
                title = stringResource(titleRes),
                backContentDescription = stringResource(R.string.about_back_cd),
                onBack = onBack,
                collapseFraction = { collapseFraction.value },
            )
        }
    }
}

/** Карточка реквизитов документа: приложение, дата, разработчик и email для связи. */
@Composable
private fun LegalMetadataCard() {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column {
            LegalMetadataRows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(row.labelRes),
                        modifier = Modifier.weight(0.45f),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(row.valueRes),
                        modifier = Modifier.weight(0.55f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        textAlign = TextAlign.End,
                    )
                }
                if (index < LegalMetadataRows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

/** Карточка одного раздела юридического документа. */
@Composable
private fun LegalSectionCard(section: LegalSection) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(section.titleRes),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(section.bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Privacy · Light", widthDp = 360, heightDp = 780, locale = "ru")
@Composable
private fun PrivacyPolicyLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        LegalDocumentScreen(documentType = LegalDocumentType.PRIVACY_POLICY, onBack = {})
    }
}

@Preview(
    name = "Privacy · Dark",
    widthDp = 360,
    heightDp = 780,
    locale = "ru",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PrivacyPolicyDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        LegalDocumentScreen(documentType = LegalDocumentType.PRIVACY_POLICY, onBack = {})
    }
}

@Preview(name = "Terms · Large font", widthDp = 360, heightDp = 780, locale = "ru", fontScale = 1.3f)
@Composable
private fun TermsLargeFontPreview() {
    FinancetrackerTheme(darkTheme = false) {
        LegalDocumentScreen(documentType = LegalDocumentType.TERMS_OF_USE, onBack = {})
    }
}
