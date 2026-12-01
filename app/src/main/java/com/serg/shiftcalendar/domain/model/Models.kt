package com.serg.shiftcalendar.domain.model

import java.time.LocalDate

data class ShiftType(
    val id: Long = 0,
    val name: String,
    val color: Int,          // ARGB
    val shortLabel: String
)

data class Schedule(
    val id: Long = 0,
    val name: String,
    val cycle: List<Long>,   // список id ShiftType в порядке цикла
    val startDate: LocalDate? = null
)

data class Profile(
    val id: Long = 0,
    val name: String,
    val scheduleId: Long,
    val startDate: LocalDate
)
