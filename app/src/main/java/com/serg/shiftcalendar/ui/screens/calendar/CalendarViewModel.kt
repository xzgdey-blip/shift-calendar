package com.serg.shiftcalendar.ui.screens.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.serg.shiftcalendar.ShiftCalendarApp
import com.serg.shiftcalendar.data.prefs.CalendarPreferences
import com.serg.shiftcalendar.data.repository.ProfileRepository
import com.serg.shiftcalendar.data.repository.ScheduleRepository
import com.serg.shiftcalendar.data.repository.ShiftTypeRepository
import com.serg.shiftcalendar.domain.calc.ScheduleCalculator
import com.serg.shiftcalendar.domain.model.Profile
import com.serg.shiftcalendar.domain.model.Schedule
import com.serg.shiftcalendar.domain.model.ShiftType
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class CalendarUiState(
    val rangeStart: LocalDate = LocalDate.now().minusYears(1).withDayOfMonth(1),
    val rangeEnd: LocalDate = LocalDate.now().plusYears(2).withDayOfMonth(1).plusMonths(1).minusDays(1),
    val currentMonth: YearMonth = YearMonth.now(),
    val profiles: List<Profile> = emptyList(),
    val selectedProfileId: Long? = null,
    val shiftTypes: Map<Long, ShiftType> = emptyMap(),
    val schedule: Schedule? = null,
    val shifts: Map<LocalDate, Long> = emptyMap(),
    val secondShifts: Map<LocalDate, Long> = emptyMap(),
    val secondProfileId: Long? = null,
    val backgroundUri: String? = null
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ShiftCalendarApp
    private val profileRepo = ProfileRepository(app.database.profileDao())
    private val scheduleRepo = ScheduleRepository(app.database.scheduleDao())
    private val shiftTypeRepo = ShiftTypeRepository(app.database.shiftTypeDao())
    private val prefs = CalendarPreferences(application)

    private val _state = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()
    private var recomputeJob: kotlinx.coroutines.Job? = null

    init {
        // align range to weeks (Monday)
        val now = LocalDate.now()
        val rs = now.minusYears(1).withDayOfMonth(1)
        val alignedStart = rs.minusDays(((rs.dayOfWeek.value - 1).toLong()))
        val re = now.plusYears(2).withDayOfMonth(1).plusMonths(1).minusDays(1)
        val alignedEnd = re.plusDays((7 - re.dayOfWeek.value).toLong() % 7)
        _state.update { it.copy(rangeStart = alignedStart, rangeEnd = alignedEnd) }

        viewModelScope.launch {
            profileRepo.observeAll().collect { profiles: List<Profile> ->
                _state.update { it.copy(profiles = profiles) }
                if (_state.value.selectedProfileId == null && profiles.isNotEmpty()) {
                    selectProfile(profiles.first().id)
                }
                recompute()
            }
        }
        viewModelScope.launch {
            var mergeDone = false
            var seeded = false
            shiftTypeRepo.observeAll().collect { types: List<ShiftType> ->
                if (!seeded && types.isEmpty()) {
                    seeded = true
                    com.serg.shiftcalendar.domain.model.ScheduleTemplates.defaultShiftTypes.forEach { shiftTypeRepo.upsert(it) }
                    return@collect
                }
                if (types.isNotEmpty()) seeded = true
                val vyh = types.find { it.name == "Вых" }
                val vyhodnoy = types.find { it.name == "Выходной" }
                if (!mergeDone && vyh != null && vyhodnoy != null) {
                    mergeDone = true
                    val schedules = scheduleRepo.observeAll().first()
                    schedules.forEach { s ->
                        if (vyh.id in s.cycle) scheduleRepo.upsert(s.copy(cycle = s.cycle.map { if (it == vyh.id) vyhodnoy.id else it }))
                    }
                    shiftTypeRepo.delete(vyh)
                    recompute()
                    return@collect
                }
                if (!mergeDone && vyh != null && vyhodnoy == null) {
                    mergeDone = true
                    shiftTypeRepo.upsert(vyh.copy(name = "Выходной"))
                    recompute()
                    return@collect
                }
                val vyhFixed = types.find { it.name == "Выходной" }
                if (vyhFixed != null && vyhFixed.shortLabel == "В") {
                    shiftTypeRepo.upsert(vyhFixed.copy(shortLabel = "Вых"))
                    return@collect
                }
                val typeMap = types.filter { it.name != "Вых" }.associateBy { it.id }
                _state.update { it.copy(shiftTypes = typeMap) }
                recompute()
            }
        }
        viewModelScope.launch {
            prefs.selectedProfileId.collect { id ->
                if (id != null) selectProfile(id)
            }
        }
    }

    fun selectProfile(id: Long?) {
        _state.update { it.copy(selectedProfileId = id) }
        recompute()
    }

    fun selectSecondProfile(id: Long?) {
        _state.update { it.copy(secondProfileId = id) }
        recompute()
    }

    fun setCurrentMonth(ym: YearMonth) {
        if (_state.value.currentMonth == ym) return
        _state.update { it.copy(currentMonth = ym) }
    }

    fun jumpToMonth(ym: YearMonth) {
        _state.update { it.copy(currentMonth = ym) }
    }

    fun setBackgroundUri(uri: String?) {
        viewModelScope.launch { prefs.setBackgroundUri(uri) }
    }

    private fun recompute() {
        val s = _state.value
        recomputeJob?.cancel()
        recomputeJob = viewModelScope.launch {
            val profile: Profile? = s.selectedProfileId?.let { id -> profileRepo.getById(id) }
            val schedule: Schedule? = profile?.let { scheduleRepo.getById(it.scheduleId) }
            val shifts = if (profile != null && schedule != null) {
                ScheduleCalculator.shiftsInRange(schedule, profile.startDate, s.rangeStart, s.rangeEnd)
            } else emptyMap()
            val profile2: Profile? = s.secondProfileId?.let { id -> profileRepo.getById(id) }
            val schedule2: Schedule? = profile2?.let { scheduleRepo.getById(it.scheduleId) }
            val shifts2 = if (profile2 != null && schedule2 != null) {
                ScheduleCalculator.shiftsInRange(schedule2, profile2.startDate, s.rangeStart, s.rangeEnd)
            } else emptyMap()
            _state.update { cur ->
                if (cur.selectedProfileId == s.selectedProfileId && cur.secondProfileId == s.secondProfileId && cur.rangeStart == s.rangeStart && cur.rangeEnd == s.rangeEnd) {
                    cur.copy(schedule = schedule, shifts = shifts, secondShifts = shifts2)
                } else cur
            }
        }
    }
}
