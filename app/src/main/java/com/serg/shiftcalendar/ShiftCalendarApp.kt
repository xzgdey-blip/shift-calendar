package com.serg.shiftcalendar

import android.app.Application
import androidx.room.Room
import com.serg.shiftcalendar.data.db.AppDatabase

class ShiftCalendarApp : Application() {
    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "shift_calendar.db"
        ).fallbackToDestructiveMigration().build()
    }
}
