package com.serg.shiftcalendar.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.serg.shiftcalendar.MainActivity
import com.serg.shiftcalendar.ShiftCalendarApp
import com.serg.shiftcalendar.data.prefs.CalendarPreferences
import com.serg.shiftcalendar.data.repository.ProfileRepository
import com.serg.shiftcalendar.data.repository.ScheduleRepository
import com.serg.shiftcalendar.data.repository.ShiftTypeRepository
import com.serg.shiftcalendar.domain.calc.ScheduleCalculator
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val bgColor = Color(0xFF141428)
private val accentFallback = Color(0xFF8B7CF6)
private val textPrimary = Color(0xFFFFFFFF)
private val textSecondary = Color(0xFFC9C9DA)
private val textMuted = Color(0xFF8E8EA6)

private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))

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
        val shiftType = if (profile != null && schedule != null) {
            ScheduleCalculator.shiftFor(schedule, profile.startDate, LocalDate.now())
                ?.let { shiftId -> typeRepo.observeAll().first().find { it.id == shiftId } }
        } else null

        val accent = shiftType?.let { Color(it.color) } ?: accentFallback
        val title = when {
            profile == null -> "График не выбран"
            shiftType != null -> shiftType.name
            else -> "Нет смены"
        }
        val subtitle = when {
            profile == null -> "Откройте приложение"
            shiftType != null -> shiftType.shortLabel.ifBlank { "Смена" }
            else -> "В этот день отдых"
        }
        val today = LocalDate.now().format(dateFormatter)

        provideContent {
            val size = LocalSize.current
            val showProfile = size.height >= 96.dp

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(bgColor))
                    .cornerRadius(22.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "СЕГОДНЯ",
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            color = ColorProvider(textMuted),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = today,
                        style = TextStyle(color = ColorProvider(textSecondary), fontSize = 12.sp),
                        maxLines = 1
                    )
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .width(5.dp)
                            .height(46.dp)
                            .background(ColorProvider(accent))
                            .cornerRadius(3.dp)
                    ) {}
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = TextStyle(
                                color = ColorProvider(textPrimary),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = subtitle,
                            style = TextStyle(color = ColorProvider(textSecondary), fontSize = 13.sp),
                            maxLines = 1
                        )
                    }
                }

                if (showProfile && profile != null) {
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Text(
                        text = profile.name,
                        style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class ShiftWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShiftWidget()
}

/** Обновляет все виджеты «Сегодня» после изменения профилей, графиков или смен. */
suspend fun refreshShiftWidget(context: Context) {
    runCatching { ShiftWidget().updateAll(context.applicationContext) }
}
