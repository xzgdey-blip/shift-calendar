package com.serg.shiftcalendar.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.LocalDate

@Entity(tableName = "shift_types")
data class ShiftTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val shortLabel: String
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val cycleCsv: String,   // "1,2,3" ids
    val startDateEpoch: Long? // epoch day
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val scheduleId: Long,
    val startDateEpoch: Long
)

class Converters {
    @TypeConverter
    fun fromEpochDay(v: Long?): LocalDate? = v?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun toEpochDay(d: LocalDate?): Long? = d?.toEpochDay()
}
