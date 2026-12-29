package com.example.financetracker.feature.home.presentation.sheets.transaction.voice

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.financetracker.core.model.Account
import com.example.financetracker.core.model.Category
import com.example.financetracker.core.model.TransactionType
import com.example.financetracker.core.uikit.components.voice.VoiceChipIcon
import com.example.financetracker.core.uikit.components.voice.VoiceChipKind
import com.example.financetracker.core.uikit.components.voice.VoiceParsedChip
import com.example.financetracker.core.uikit.util.AmountFormatter
import com.example.financetracker.feature.home.R
import com.example.financetracker.feature.home.domain.model.ParsedTransactionDraft
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Локализованные подписи чипов. В тестах их можно передать без Android-ресурсов.
 *
 * @property transfer Подпись типа операции для перевода между счетами.
 * @property income Подпись типа операции для дохода.
 * @property today Подпись операции за текущий день.
 * @property yesterday Подпись операции за предыдущий день.
 * @property amountFormat Шаблон чипа суммы. `%1$s` заменяется отформатированной суммой.
 */
internal data class VoiceChipLabels(
    val transfer: String,
    val income: String,
    val today: String,
    val yesterday: String,
    val amountFormat: String,
)

/** Читает подписи в текущей конфигурации перед вызовом [buildVoiceParsedChips]. */
@Composable
internal fun voiceChipLabels(): VoiceChipLabels = VoiceChipLabels(
    transfer = stringResource(R.string.voice_chip_transfer),
    income = stringResource(R.string.voice_chip_income),
    today = stringResource(R.string.voice_chip_today),
    yesterday = stringResource(R.string.voice_chip_yesterday),
    amountFormat = stringResource(R.string.voice_chip_amount),
)

/** Форматирует календарную дату с сокращённым названием месяца в русской локали. */
private val ShortDateFormatter = DateTimeFormatter.ofPattern(
    "d MMM",
    Locale.forLanguageTag("ru")
)

/**
 * Формирует чипы предпросмотра из распознанных полей операции.
 * Пропускает отсутствующие поля и тип расхода, заданный по умолчанию.
 * Для перевода показывает найденные счета и пропускает категорию.
 *
 * @param draft Черновик, полученный при разборе голосовой фразы.
 * @param categories Категории для поиска названия по идентификатору.
 * @param accounts Счета для поиска названий по идентификаторам.
 * @param labels Подписи типа, относительных дат и формат суммы из ресурсов экрана.
 * @param nowMillis Текущий момент в миллисекундах с начала эпохи Unix.
 * @param zoneId Часовой пояс для сравнения даты операции с текущей датой.
 * @return Чипы в порядке отображения от типа операции до заметки.
 */
internal fun buildVoiceParsedChips(
    draft: ParsedTransactionDraft,
    categories: List<Category>,
    accounts: List<Account>,
    labels: VoiceChipLabels,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<VoiceParsedChip> = buildList {

    // 1. Тип операции
    when (draft.type) {
        TransactionType.TRANSFER ->
            add(VoiceParsedChip(VoiceChipKind.TYPE, labels.transfer))

        TransactionType.INCOME ->
            add(VoiceParsedChip(VoiceChipKind.TYPE, labels.income))

        TransactionType.EXPENSE -> Unit
    }

    // 2. Сумма
    draft.amount?.takeIf { it.isPositive }?.let { amount ->
        add(
            VoiceParsedChip(
                kind = VoiceChipKind.AMOUNT,
                label = labels.amountFormat.format(AmountFormatter.format(amount))
            )
        )
    }

    // 3. Категория
    if (draft.type != TransactionType.TRANSFER) {
        categories.firstOrNull { it.id == draft.categoryId }?.let { category ->
            add(
                VoiceParsedChip(
                    kind = VoiceChipKind.CATEGORY,
                    label = category.name,
                    icon = VoiceChipIcon.Category(category.iconRes),
                )
            )
        }
    }

    // 4. Счёт
    val sourceAccount = accounts.firstOrNull { it.id == draft.accountId }

    if (draft.type == TransactionType.TRANSFER) {
        val targetAccount = accounts.firstOrNull { it.id == draft.targetAccountId }
        when {
            sourceAccount != null && targetAccount != null -> add(
                VoiceParsedChip(
                    kind = VoiceChipKind.ACCOUNT,
                    label = "${sourceAccount.name} → ${targetAccount.name}",
                    icon = VoiceChipIcon.Account(sourceAccount.iconRes, sourceAccount.type),
                    trailingIcon = VoiceChipIcon.Account(targetAccount.iconRes, targetAccount.type),
                )
            )

            sourceAccount != null -> add(
                VoiceParsedChip(
                    kind = VoiceChipKind.ACCOUNT,
                    label = "${sourceAccount.name} →",
                    icon = VoiceChipIcon.Account(sourceAccount.iconRes, sourceAccount.type),
                )
            )

            targetAccount != null -> add(
                VoiceParsedChip(
                    kind = VoiceChipKind.ACCOUNT,
                    label = "→ ${targetAccount.name}",
                    icon = VoiceChipIcon.Account(targetAccount.iconRes, targetAccount.type),
                )
            )
        }
    } else {
        sourceAccount?.let { account ->
            add(
                VoiceParsedChip(
                    kind = VoiceChipKind.ACCOUNT,
                    label = account.name,
                    icon = VoiceChipIcon.Account(account.iconRes, account.type),
                )
            )
        }
    }

    // 5. Дата
    draft.date?.let { timestamp ->
        val date = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()

        val dateLabel = when (date) {
            today -> labels.today
            today.minusDays(1) -> labels.yesterday
            else -> date.format(ShortDateFormatter).removeSuffix(".")
        }

        add(VoiceParsedChip(VoiceChipKind.DATE, dateLabel))
    }

    // 6. Заметка
    draft.note.trim().takeIf { it.isNotEmpty() }?.let { note ->
        add(VoiceParsedChip(VoiceChipKind.NOTE, note))
    }
}