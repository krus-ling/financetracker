package com.example.financetracker.core.model

/**
 * Модель банковского или наличного счёта пользователя.
 *
 * @property id Уникальный идентификатор счёта.
 * @property name Название счёта.
 * @property balance Текущий остаток средств на счёте.
 * @property currency Валюта счёта (по умолчанию `"RUB"`).
 * @property type Тип счёта ([AccountType.CARD], [AccountType.CASH], [AccountType.SAVINGS] и т.д.).
 * @property isDefault Признак основного счёта для списаний по умолчанию.
 * @property isDeleted Признак нахождения счёта в корзине.
 * @property deletedAt Время отправки в корзину в миллисекундах Epoch.
 * @property iconRes Строковый идентификатор кастомного стиля или бейджа банка:
 * - `"ic_bank_<key>"` — полноцветный бейдж банка;
 * - `"<iconKey>|<BG_HEX>|<FG_HEX>"` — кастомная иконка из палитры;
 * - `null` — дефолтный стиль по [AccountType].
 */
data class Account(
    val id: String,
    val name: String,
    val balance: Money,
    val currency: String = "RUB",
    val type: AccountType = AccountType.CARD,
    val isDefault: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val iconRes: String? = null
)