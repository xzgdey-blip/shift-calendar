package com.serg.shiftcalendar

import android.app.Application
import androidx.room.Room
import com.serg.shiftcalendar.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ShiftCalendarApp : Application() {
    lateinit var database: AppDatabase
        private set
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "shift_calendar.db"
        ).fallbackToDestructiveMigration().build()
        com.serg.shiftcalendar.widget.scheduleWidgetAlarm(this)
    }
}
