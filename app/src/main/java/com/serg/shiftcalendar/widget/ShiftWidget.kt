package com.serg.shiftcalendar.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.GlanceModifier
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serg.shiftcalendar.ShiftCalendarApp
import com.serg.shiftcalendar.data.repository.ProfileRepository
import com.serg.shiftcalendar.data.repository.ScheduleRepository
import com.serg.shiftcalendar.data.repository.ShiftTypeRepository
import com.serg.shiftcalendar.domain.calc.ScheduleCalculator
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class ShiftWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ShiftCalendarApp
        val profileRepo = ProfileRepository(app.database.profileDao())
        val scheduleRepo = ScheduleRepository(app.database.scheduleDao())
        val typeRepo = ShiftTypeRepository(app.database.shiftTypeDao())

        val profiles = profileRepo.observeAll().first()
        val profile = profiles.firstOrNull()
        val schedule = profile?.let { scheduleRepo.getById(it.scheduleId) }
        val shiftType = if (profile != null && schedule != null) {
            val shiftId = ScheduleCalculator.shiftFor(schedule, profile.startDate, LocalDate.now())
            shiftId?.let { typeRepo.observeAll().first().find { t -> t.id == it } }
        } else null

        val label = shiftType?.let { "${it.shortLabel} ${it.name}" } ?: "Нет графика"

        provideContent {
            Column(modifier = GlanceModifier.fillMaxSize().padding(8.dp)) {
                Text("Сегодня", style = TextStyle(fontSize = 12.sp))
                Text(label, style = TextStyle(fontSize = 16.sp))
            }
        }
    }
}

class ShiftWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShiftWidget()
}
