package com.serg.shiftcalendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import com.serg.shiftcalendar.ShiftCalendarApp

class WidgetAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as ShiftCalendarApp
        app.applicationScope.launch {
            try {
                doRefreshShiftWidget(context)
            } finally {
                pendingResult.finish()
            }
        }
        scheduleWidgetAlarm(context)
    }

    companion object {
        fun schedule(context: Context) {
            scheduleWidgetAlarm(context)
        }
    }
}

fun scheduleWidgetAlarm(context: Context) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, WidgetAlarmReceiver::class.java)
    val pi = PendingIntent.getBroadcast(
        context, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = System.currentTimeMillis() + 60_000L
    am.set(AlarmManager.RTC, triggerAt, pi)
}
