package com.example.financetracker.feature.home.presentation.sheets.transaction.voice

import android.speech.SpeechRecognizer
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.AccountType
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.CategoryType
import com.example.financetracker.core.model.Money
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.voice.VoiceChipIcon
import com.example.financetracker.core.uikit.components.voice.VoiceChipKind
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * Юнит-тесты вспомогательной логики голосового ввода:
 * нормализации уровня сигнала RMS, маппинга ошибок системного распознавателя,
 * склеивания сегментов фразы и генерации чипов предпросмотра [buildVoiceParsedChips].
 */
class VoiceInputLogicTest {

    private val labels = VoiceChipLabels(
        transfer = "Перевод",
        income = "Доход",
        today = "Сегодня",
        yesterday = "Вчера",
        amountFormat = "%1\$s ₽"
    )
    private val utcZone = ZoneId.of("UTC")
    private val fixedNowMillis = Instant.parse("2026-12-19T12:00:00Z").toEpochMilli()

    private val categories = listOf(
        Category(id = "cat_food", name = "Продукты", type = CategoryType.EXPENSE, iconRes = "ic_food"),
        Category(id = "cat_salary", name = "Зарплата", type = CategoryType.INCOME, iconRes = "ic_salary")
    )

    private val accounts = listOf(
        Account(
            id = "acc_sber",
            name = "Сбер",
            balance = Money.ofMajor(10000),
            type = AccountType.CARD,
            iconRes = "ic_bank_sber",
        ),
        Account(
            id = "acc_zanachka",
            name = "Заначка",
            balance = Money.ofMajor(5000),
            type = AccountType.SAVINGS,
            iconRes = "ic_account_piggy",
        ),
    )

    @Test
    fun normalizeSpeechRms_calculatesCorrectFractionAndClamps() {
        assertEquals(0f, normalizeSpeechRms(-2f), 0.001f)
        assertEquals(0.5f, normalizeSpeechRms(4f), 0.001f)
        assertEquals(1f, normalizeSpeechRms(10f), 0.001f)

        assertEquals(0f, normalizeSpeechRms(-10f), 0.001f)
        assertEquals(1f, normalizeSpeechRms(25f), 0.001f)
    }

    @Test
    fun mapSpeechError_mapsErrorCodesToCorrectActions() {
        assertEquals(
            SpeechErrorAction.PERMISSION_DENIED,
            mapSpeechError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS)
        )

        assertEquals(
            SpeechErrorAction.UNAVAILABLE,
            mapSpeechError(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
        )
        assertEquals(
            SpeechErrorAction.UNAVAILABLE,
            mapSpeechError(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
        )
        assertEquals(
            SpeechErrorAction.UNAVAILABLE,
            mapSpeechError(SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT)
        )

        assertEquals(
            SpeechErrorAction.SILENT_DISMISS,
            mapSpeechError(SpeechRecognizer.ERROR_NO_MATCH)
        )
        assertEquals(
            SpeechErrorAction.SILENT_DISMISS,
            mapSpeechError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
        )
        assertEquals(
            SpeechErrorAction.SILENT_DISMISS,
            mapSpeechError(SpeechRecognizer.ERROR_NETWORK)
        )
        assertEquals(
            SpeechErrorAction.SILENT_DISMISS,
            mapSpeechError(SpeechRecognizer.ERROR_AUDIO)
        )
        assertEquals(
            SpeechErrorAction.SILENT_DISMISS,
            mapSpeechError(SpeechRecognizer.ERROR_RECOGNIZER_BUSY)
        )
    }

    @Test
    fun combineSpeechSegments_joinsNonBlankSegmentsWithSingleSpace() {
        assertEquals("", combineSpeechSegments(emptyList(), ""))
        assertEquals("такси 450", combineSpeechSegments(emptyList(), "   такси 450   "))
        assertEquals(
            "такси 450 вчера со сбера",
            combineSpeechSegments(listOf("такси 450", " ", "вчера"), "  со сбера ")
        )
    }

    @Test
    fun buildVoiceParsedChips_expenseDraft_generatesChipsWithoutTypeAndFormatsDate() {
        val todayDraft = ParsedTransactionDraft(
            type = TransactionType.EXPENSE,
            amount = Money.ofMajor(450),
            categoryId = "cat_food",
            accountId = "acc_sber",
            date = fixedNowMillis,
            note = "  обед  "
        )

        val todayChips = buildVoiceParsedChips(
            draft = todayDraft,
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertEquals(5, todayChips.size)
        assertEquals(VoiceChipKind.AMOUNT, todayChips[0].kind)
        assertEquals("450 ₽", todayChips[0].label)
        assertEquals(VoiceChipKind.CATEGORY, todayChips[1].kind)
        assertEquals("Продукты", todayChips[1].label)
        assertEquals(VoiceChipIcon.Category("ic_food"), todayChips[1].icon)
        assertEquals(VoiceChipKind.ACCOUNT, todayChips[2].kind)
        assertEquals("Сбер", todayChips[2].label)
        assertEquals(VoiceChipIcon.Account("ic_bank_sber", AccountType.CARD), todayChips[2].icon)
        assertEquals(VoiceChipKind.DATE, todayChips[3].kind)
        assertEquals("Сегодня", todayChips[3].label)
        assertEquals(VoiceChipKind.NOTE, todayChips[4].kind)
        assertEquals("обед", todayChips[4].label)

        // Вчерашняя дата
        val yesterdayMillis = fixedNowMillis - 86_400_000L
        val yesterdayChips = buildVoiceParsedChips(
            draft = todayDraft.copy(date = yesterdayMillis),
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )
        assertEquals("Вчера", yesterdayChips.first { it.kind == VoiceChipKind.DATE }.label)

        // Конкретная дата без хвостовой точки
        val dec15Millis = Instant.parse("2026-12-15T12:00:00Z").toEpochMilli()
        val dec15Chips = buildVoiceParsedChips(
            draft = todayDraft.copy(date = dec15Millis),
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )
        assertEquals("15 дек", dec15Chips.first { it.kind == VoiceChipKind.DATE }.label)
    }

    @Test
    fun buildVoiceParsedChips_incomeDraft_includesTypeAndCategoryChips() {
        val draft = ParsedTransactionDraft(
            type = TransactionType.INCOME,
            amount = Money.ofMajor(50000),
            categoryId = "cat_salary",
            accountId = "acc_sber",
            date = fixedNowMillis,
            note = "премия"
        )

        val chips = buildVoiceParsedChips(
            draft = draft,
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertEquals(6, chips.size)
        assertEquals(VoiceChipKind.TYPE, chips[0].kind)
        assertEquals("Доход", chips[0].label)
        assertEquals(VoiceChipKind.CATEGORY, chips[2].kind)
        assertEquals("Зарплата", chips[2].label)
    }

    @Test
    fun buildVoiceParsedChips_transferDraft_includesTypeSkipsCategoryAndFormatsAccountCases() {
        val baseDraft = ParsedTransactionDraft(
            type = TransactionType.TRANSFER,
            amount = Money.ofMajor(1000),
            categoryId = "cat_food", // Категория должна быть пропущена
            accountId = "acc_sber",
            targetAccountId = "acc_zanachka",
            date = fixedNowMillis
        )

        // Оби со стороны
        val bothAccountsChips = buildVoiceParsedChips(
            draft = baseDraft,
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )
        assertEquals(VoiceChipKind.TYPE, bothAccountsChips[0].kind)
        assertEquals("Перевод", bothAccountsChips[0].label)
        assertTrue(bothAccountsChips.none { it.kind == VoiceChipKind.CATEGORY })
        val bothAccountChip = bothAccountsChips.first { it.kind == VoiceChipKind.ACCOUNT }
        assertEquals("Сбер → Заначка", bothAccountChip.label)
        assertEquals(VoiceChipIcon.Account("ic_bank_sber", AccountType.CARD), bothAccountChip.icon)
        assertEquals(VoiceChipIcon.Account("ic_account_piggy", AccountType.SAVINGS), bothAccountChip.trailingIcon)

        // Только источник
        val sourceOnlyChips = buildVoiceParsedChips(
            draft = baseDraft.copy(targetAccountId = null),
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )
        val sourceOnlyChip = sourceOnlyChips.first { it.kind == VoiceChipKind.ACCOUNT }
        assertEquals("Сбер →", sourceOnlyChip.label)
        assertEquals(VoiceChipIcon.Account("ic_bank_sber", AccountType.CARD), sourceOnlyChip.icon)
        assertEquals(null, sourceOnlyChip.trailingIcon)

        // Только цель
        val targetOnlyChips = buildVoiceParsedChips(
            draft = baseDraft.copy(accountId = null),
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )
        val targetOnlyChip = targetOnlyChips.first { it.kind == VoiceChipKind.ACCOUNT }
        assertEquals("→ Заначка", targetOnlyChip.label)
        assertEquals(VoiceChipIcon.Account("ic_account_piggy", AccountType.SAVINGS), targetOnlyChip.icon)
        assertEquals(null, targetOnlyChip.trailingIcon)
    }

    @Test
    fun buildVoiceParsedChips_emptyOrInvalidDraft_returnsEmptyList() {
        val emptyDraft = ParsedTransactionDraft(
            type = TransactionType.EXPENSE,
            amount = Money.ZERO,
            categoryId = "non_existent",
            accountId = "non_existent",
            date = null,
            note = "   "
        )

        val chips = buildVoiceParsedChips(
            draft = emptyDraft,
            categories = categories,
            accounts = accounts,
            labels = labels,
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertTrue(chips.isEmpty())
    }
}