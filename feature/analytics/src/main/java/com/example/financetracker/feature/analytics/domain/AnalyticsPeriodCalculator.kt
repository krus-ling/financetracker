package com.example.financetracker.feature.analytics.domain

import com.example.financetracker.feature.analytics.presentation.model.AnalyticsPeriodType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Описывает временной интервал (период) для расчёта аналитики.
 *
 * @property startDate Начальная дата периода (включительно).
 * @property endDate Конечная дата периода (включительно).
 * @property startMillis Таймстемп начала периода в миллисекундах.
 * @property endMillis Таймстемп конца периода в миллисекундах. Представляет собой полуинтервал
 * (начало следующих за [endDate] суток), чтобы запрос в БД с условием
 * `dateTime >= startMillis AND dateTime < endMillis` корректно охватывал
 * весь последний день без потерь на часах и миллисекундах.
 */
data class AnalyticsPeriodRange(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startMillis: Long,
    val endMillis: Long
)

/**
 * Утилитный объект для расчёта временных интервалов (периодов) аналитики.
 */
object AnalyticsPeriodCalculator {

    /**
     * Вычисляет точный диапазон дат и соответствующих Unix-таймстемпов для заданного периода.
     * 
     * @param type Тип периода (Неделя, Месяц, Год, Пользовательский).
     * @param anchorDate Опорная дата (относительно неё строятся стандартные периоды).
     * @param customStart Начало произвольного периода (если `type` == [AnalyticsPeriodType.CUSTOM]).
     * @param customEnd Конец произвольного периода (если `type` == [AnalyticsPeriodType.CUSTOM]).
     * @param zoneId Часовой пояс для корректного перевода в миллисекунды.
     * 
     * @return [AnalyticsPeriodRange], где `endMillis` — начало следующих за `endDate` суток.
     */
    fun rangeFor(
        type: AnalyticsPeriodType,
        anchorDate: LocalDate,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AnalyticsPeriodRange {
        val (startDate, endDate) = when (type) {
            AnalyticsPeriodType.WEEK -> {
                val start = anchorDate.with(DayOfWeek.MONDAY)
                start to start.plusDays(6)
            }
            AnalyticsPeriodType.MONTH -> {
                anchorDate.withDayOfMonth(1) to anchorDate.withDayOfMonth(anchorDate.lengthOfMonth())
            }
            AnalyticsPeriodType.YEAR -> {
                LocalDate.of(anchorDate.year, 1, 1) to LocalDate.of(anchorDate.year, 12, 31)
            }
            AnalyticsPeriodType.CUSTOM -> {
                if (customStart != null && customEnd != null) {
                    minOf(customStart, customEnd) to maxOf(customStart, customEnd)
                } else {
                    anchorDate.withDayOfMonth(1) to anchorDate.withDayOfMonth(anchorDate.lengthOfMonth())
                }
            }
        }

        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        return AnalyticsPeriodRange(startDate, endDate, startMillis, endMillis)
    }

    /**
     * Проверяет, можно ли сдвинуть период вперёд (в будущее).
     *
     * @param currentEnd Конечная дата текущего отображаемого периода.
     * @param today Текущая локальная дата (сегодня).
     * @return `true`, если конец текущего периода строго до [today], что не даст уйти в будущий
     *         месяц, неделю или год.
     */
    fun canNavigateForward(
        currentEnd: LocalDate,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        return currentEnd.isBefore(today)
    }

    /**
     * Сдвигает текущий интервал назад или вперёд на один или несколько шагов с учётом типа периода.
     *
     * @param type Тип сдвигаемого периода.
     * @param currentStart Начальная дата текущего периода.
     * @param currentEnd Конечная дата текущего периода.
     * @param direction Направление и количество шагов (например, -1 для шага "назад", 1 для "вперёд").
     * @param today Текущая дата (для ограничения сдвига вперёд и обрезки пользовательских периодов).
     * @return Пара из новой начальной и конечной дат.
     */
    fun shift(
        type: AnalyticsPeriodType,
        currentStart: LocalDate,
        currentEnd: LocalDate,
        direction: Int,
        today: LocalDate = LocalDate.now()
    ): Pair<LocalDate, LocalDate> {
        if (direction == 0 || (direction > 0 && !canNavigateForward(currentEnd, today))) {
            return currentStart to currentEnd
        }

        return when (type) {
            AnalyticsPeriodType.WEEK -> {
                val newStart = currentStart.plusWeeks(direction.toLong())
                newStart to newStart.plusDays(6)
            }
            AnalyticsPeriodType.MONTH -> {
                val newStart = currentStart.withDayOfMonth(1).plusMonths(direction.toLong())
                newStart to newStart.withDayOfMonth(newStart.lengthOfMonth())
            }
            AnalyticsPeriodType.YEAR -> {
                val targetYear = currentStart.year + direction
                LocalDate.of(targetYear, 1, 1) to
                        LocalDate.of(targetYear, 12, 31)
            }
            AnalyticsPeriodType.CUSTOM -> {
                val days = (ChronoUnit.DAYS.between(currentStart, currentEnd) + 1)
                    .coerceAtLeast(1L)
                var newStart = currentStart.plusDays(days * direction)
                var newEnd = currentEnd.plusDays(days * direction)

                // Если уходим в будущее при шаге вперёд — прижимаем к "сегодня", сохраняя длину интервала
                if (direction > 0 && newEnd.isAfter(today)) {
                    newEnd = today
                    newStart = newEnd.minusDays(days - 1)
                }
                
                newStart to newEnd
            }
        }
    }
}