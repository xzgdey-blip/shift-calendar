package com.serg.shiftcalendar.domain.calc

import com.serg.shiftcalendar.domain.model.Schedule
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object ScheduleCalculator {
    /**
     * Возвращает id смены (ShiftType) для даты [date] по графику [schedule],
     * стартующему с [startDate]. Если цикл пуст — null.
     */
    fun shiftFor(schedule: Schedule, startDate: LocalDate, date: LocalDate): Long? {
        if (schedule.cycle.isEmpty()) return null
        val days = ChronoUnit.DAYS.between(startDate, date).toInt()
        val idx = ((days % schedule.cycle.size) + schedule.cycle.size) % schedule.cycle.size
        return schedule.cycle[idx]
    }

    fun shiftsInRange(
        schedule: Schedule,
        startDate: LocalDate,
        from: LocalDate,
        to: LocalDate
    ): Map<LocalDate, Long> {
        val result = mutableMapOf<LocalDate, Long>()
        var d = from
        while (!d.isAfter(to)) {
            shiftFor(schedule, startDate, d)?.let { result[d] = it }
            d = d.plusDays(1)
        }
        return result
    }
}
