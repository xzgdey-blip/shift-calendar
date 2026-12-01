package com.serg.shiftcalendar.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.serg.shiftcalendar.MainActivity
import com.serg.shiftcalendar.ShiftCalendarApp
import com.serg.shiftcalendar.data.prefs.CalendarPreferences
import com.serg.shiftcalendar.data.repository.ProfileRepository
import com.serg.shiftcalendar.data.repository.ScheduleRepository
import com.serg.shiftcalendar.data.repository.ShiftTypeRepository
import com.serg.shiftcalendar.domain.calc.ScheduleCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val bgColor = Color(0xFF141428)
private val todayBorder = Color(0xFFFFFFFF)
private val textPrimary = Color(0xFFFFFFFF)
private val textSecondary = Color(0xFFC9C9DA)
private val emptyCell = Color(0xFF2A2A3A)

data class WidgetDay(
    val date: LocalDate,
    val label: String,
    val color: Color,
    val isToday: Boolean
)

class ShiftWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ShiftCalendarApp
        val profileRepo = ProfileRepository(app.database.profileDao())
        val scheduleRepo = ScheduleRepository(app.database.scheduleDao())
        val typeRepo = ShiftTypeRepository(app.database.shiftTypeDao())

        val profiles = profileRepo.observeAll().first()
        val selectedId = CalendarPreferences(context).selectedProfileId.first()
        val profile = profiles.find { it.id == selectedId } ?: profiles.firstOrNull()
        val schedule = profile?.let { scheduleRepo.getById(it.scheduleId) }
        val types = typeRepo.observeAll().first()

        val today = LocalDate.now()
        val days = listOf(today.minusDays(1), today, today.plusDays(1), today.plusDays(2)).map { d ->
            val shiftId = if (profile != null && schedule != null) {
                ScheduleCalculator.shiftFor(schedule, profile.startDate, d)
            } else null
            val shift = shiftId?.let { sid -> types.find { it.id == sid } }
            WidgetDay(
                date = d,
                label = shift?.shortLabel?.ifBlank { shift.name.take(2) } ?: "—",
                color = shift?.let { Color(it.color) } ?: emptyCell,
                isToday = d == today
            )
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    days.forEach { day ->
                        Box(
                            modifier = if (day.isToday) {
                                GlanceModifier.defaultWeight()
                                    .padding(3.dp)
                                    .background(ColorProvider(todayBorder))
                                    .cornerRadius(14.dp)
                                    .padding(2.dp)
                            } else {
                                GlanceModifier.defaultWeight().padding(3.dp)
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = GlanceModifier
                                    .fillMaxSize()
                                    .background(ColorProvider(day.color))
                                    .cornerRadius(12.dp)
                                    .padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = day.date.dayOfMonth.toString(),
                                    style = TextStyle(
                                        color = ColorProvider(textPrimary),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = day.date.month.getDisplayName(JavaTextStyle.SHORT, Locale.forLanguageTag("ru"))
                                        .replace(".", "").take(3),
                                    style = TextStyle(
                                        color = ColorProvider(textSecondary),
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                                Spacer(modifier = GlanceModifier.height(2.dp))
                                Text(
                                    text = day.label,
                                    style = TextStyle(
                                        color = ColorProvider(textPrimary),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class ShiftWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShiftWidget()
}

private val refreshMutex = Mutex()

suspend fun doRefreshShiftWidget(context: Context) {
    refreshMutex.withLock {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        val ids = manager.getGlanceIds(ShiftWidget::class.java)
        if (ids.isEmpty()) {
            val awm = AppWidgetManager.getInstance(appContext)
            val cn = ComponentName(appContext, ShiftWidgetReceiver::class.java)
            val appWidgetIds = awm.getAppWidgetIds(cn)
            appWidgetIds.forEach { awid ->
                try {
                    val gid = manager.getGlanceIdBy(awid)
                    ShiftWidget().update(appContext, gid)
                } catch (e: Exception) {
                }
            }
        } else {
            ids.forEach { id ->
                runCatching { ShiftWidget().update(appContext, id) }
            }
        }
    }
}

fun refreshShiftWidget(context: Context) {
    val appContext = context.applicationContext
    val app = appContext as? ShiftCalendarApp
    app?.applicationScope?.launch {
        runCatching { doRefreshShiftWidget(appContext) }
    }
    try {
        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            "shift_widget_update",
            ExistingWorkPolicy.REPLACE,
            request
        )
    } catch (e: Exception) {
    }
}

class WidgetUpdateWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            doRefreshShiftWidget(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
