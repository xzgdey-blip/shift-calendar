package com.serg.shiftcalendar.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [ShiftTypeEntity::class, ScheduleEntity::class, ProfileEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shiftTypeDao(): ShiftTypeDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun profileDao(): ProfileDao
}
