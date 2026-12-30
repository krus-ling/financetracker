package ru.krusling.limito.core.model

data class MonthlySummary(
    val income: Money = Money.ZERO,
    val expense: Money = Money.ZERO
)