package com.serg.shiftcalendar.ui.screens.schedules

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.serg.shiftcalendar.ShiftCalendarApp
import com.serg.shiftcalendar.data.repository.ProfileRepository
import com.serg.shiftcalendar.data.repository.ScheduleRepository
import com.serg.shiftcalendar.data.repository.ShiftTypeRepository
import com.serg.shiftcalendar.domain.model.Profile
import com.serg.shiftcalendar.domain.model.Schedule
import com.serg.shiftcalendar.domain.model.ScheduleTemplates
import com.serg.shiftcalendar.domain.model.ShiftType
import com.serg.shiftcalendar.widget.refreshShiftWidget
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private val monthNames = listOf("РЇРЅРІ", "Р¤РµРІ", "РњР°СЂ", "РђРїСЂ", "РњР°Р№", "РСЋРЅ", "РСЋР»", "РђРІРі", "РЎРµРЅ", "РћРєС‚", "РќРѕСЏ", "Р”РµРє")

data class SchedulesUiState(
    val profiles: List<Profile> = emptyList(),
    val schedules: List<Schedule> = emptyList(),
    val shiftTypes: List<ShiftType> = emptyList()
)

class SchedulesViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ShiftCalendarApp
    private val profileRepo = ProfileRepository(app.database.profileDao())
    private val scheduleRepo = ScheduleRepository(app.database.scheduleDao())
    private val typeRepo = ShiftTypeRepository(app.database.shiftTypeDao())
    private val prefs = com.serg.shiftcalendar.data.prefs.CalendarPreferences(application)

    private val _state = MutableStateFlow(SchedulesUiState())
    val state: StateFlow<SchedulesUiState> = _state.asStateFlow()
    private val _selectedProfileId = MutableStateFlow<Long?>(null)
    val selectedProfileId: StateFlow<Long?> = _selectedProfileId.asStateFlow()

    init {
        viewModelScope.launch {
            combine(profileRepo.observeAll(), scheduleRepo.observeAll(), typeRepo.observeAll()) { p, s, t ->
                SchedulesUiState(p, s, t)
            }.collect { _state.value = it }
        }
        viewModelScope.launch {
            prefs.selectedProfileId.collect { _selectedProfileId.value = it }
        }
    }

    private suspend fun ensureShiftTypes(): Map<String, Long> {
        val existing = _state.value.shiftTypes.associateBy { it.name }
        val map = mutableMapOf<String, Long>()
        for (t in ScheduleTemplates.defaultShiftTypes) {
            val found = existing[t.name]
            if (found != null) map[t.name] = found.id
            else map[t.name] = typeRepo.upsert(t)
        }
        return map
    }

    fun createFromTemplate(templateName: String, profileName: String = templateName) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            val template = ScheduleTemplates.all.find { it.name == templateName } ?: return@launch
            val nameToId = ensureShiftTypes().toMutableMap()
            val cycle = template.cycleNames.map { nm ->
                nameToId.getOrPut(nm) {
                    typeRepo.upsert(ShiftType(0, nm, 0xFF9E9E9E.toInt(), nm.take(1)))
                }
            }
            val schedId = scheduleRepo.upsert(Schedule(0, template.name, cycle, LocalDate.now()))
            profileRepo.upsert(Profile(0, profileName, schedId, LocalDate.now()))
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }

    fun createCustom(name: String, cycleNames: List<String>, startDate: LocalDate, profileName: String = name) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            val existing = _state.value.shiftTypes.associateBy { it.name }.toMutableMap()
            val cycle = cycleNames.map { nm ->
                val found = existing[nm]
                if (found != null) found.id
                else {
                    val newId = typeRepo.upsert(ShiftType(0, nm, 0xFF9E9E9E.toInt(), nm.take(1)))
                    existing[nm] = ShiftType(newId, nm, 0xFF9E9E9E.toInt(), nm.take(1))
                    newId
                }
            }
            val schedId = scheduleRepo.upsert(Schedule(0, name, cycle, startDate))
            profileRepo.upsert(Profile(0, profileName, schedId, startDate))
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }

    fun updateScheduleWithNames(schedule: Schedule, name: String, cycleNames: List<String>, startDate: LocalDate) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            val existing = _state.value.shiftTypes.associateBy { it.name }.toMutableMap()
            val cycle = cycleNames.map { nm ->
                val found = existing[nm]
                if (found != null) found.id
                else {
                    val newId = typeRepo.upsert(ShiftType(0, nm, 0xFF9E9E9E.toInt(), nm.take(1)))
                    existing[nm] = ShiftType(newId, nm, 0xFF9E9E9E.toInt(), nm.take(1))
                    newId
                }
            }
            scheduleRepo.upsert(schedule.copy(name = name, cycle = cycle, startDate = startDate))
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }

    fun applyProfile(id: Long) {
        _selectedProfileId.value = id
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            prefs.setSelectedProfileId(id)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }

    fun deleteProfile(p: Profile) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            profileRepo.delete(p)
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }

    fun deleteSchedule(s: Schedule) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            scheduleRepo.delete(s)
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }
}

@Composable
fun SchedulesScreen(navController: androidx.navigation.NavController) {
    val vm: SchedulesViewModel = viewModel()
    val state by vm.state.collectAsState()
    val selectedId by vm.selectedProfileId.collectAsState()
    var showTemplates by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Schedule?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).statusBarsPadding()) {
        Text("Р“СЂР°С„РёРєРё", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { showTemplates = true }) { Text("Р”РѕР±Р°РІРёС‚СЊ РёР· С€Р°Р±Р»РѕРЅР°") }
        Spacer(Modifier.height(4.dp))
        Button(onClick = { showCustom = true }) { Text("РЎРѕР·РґР°С‚СЊ СЃРІРѕР№ РіСЂР°С„РёРє") }
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(state.schedules) { s ->
                val isSelected = state.profiles.any { it.scheduleId == s.id && it.id == selectedId }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium) else Modifier)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                        Text("Р¦РёРєР»: " + s.cycle.map { id -> state.shiftTypes.find { it.id == id }?.name ?: "?" }.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        Text("РЎС‚Р°СЂС‚: " + (s.startDate?.toString() ?: ""), style = MaterialTheme.typography.bodySmall)
                        state.profiles.filter { it.scheduleId == s.id }.forEach { p ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(p.name, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { vm.applyProfile(p.id) }) { Text("РџСЂРёРјРµРЅРёС‚СЊ") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { editing = s }) { Text("Р РµРґР°РєС‚РёСЂРѕРІР°С‚СЊ") }
                            TextButton(onClick = { vm.deleteSchedule(s) }) { Text("РЈРґР°Р»РёС‚СЊ") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { navController.popBackStack() }) { Text("РќР°Р·Р°Рґ") }
    }

    if (showTemplates) {
        AlertDialog(
            onDismissRequest = { showTemplates = false },
            title = { Text("Р’С‹Р±РµСЂРёС‚Рµ С€Р°Р±Р»РѕРЅ") },
            text = {
                LazyColumn {
                    items(ScheduleTemplates.all) { t ->
                        TextButton(onClick = { vm.createFromTemplate(t.name); showTemplates = false }) { Text(t.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTemplates = false }) { Text("Р—Р°РєСЂС‹С‚СЊ") } }
        )
    }

    if (showCustom) {
        CreateCustomDialog(state.shiftTypes, onDismiss = { showCustom = false }, onSave = { name, cycle, sd ->
            vm.createCustom(name, cycle, sd)
            showCustom = false
        })
    }

    editing?.let { s ->
        EditScheduleDialog(s, state.shiftTypes, onDismiss = { editing = null }, onSave = { sch, n, c, d -> vm.updateScheduleWithNames(sch, n, c, d); editing = null })
    }
}

@Composable
fun EditScheduleDialog(schedule: Schedule, types: List<ShiftType>, onDismiss: () -> Unit, onSave: (Schedule, String, List<String>, LocalDate) -> Unit) {
    var name by remember { mutableStateOf(schedule.name) }
    var cycleText by remember { mutableStateOf(schedule.cycle.map { id -> types.find { it.id == id }?.name ?: "" }.joinToString(", ")) }
    var startDateText by remember { mutableStateOf(schedule.startDate?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Р РµРґР°РєС‚РёСЂРѕРІР°С‚СЊ РіСЂР°С„РёРє") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("РќР°Р·РІР°РЅРёРµ") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = cycleText, onValueChange = { cycleText = it }, label = { Text("Р¦РёРєР» (РёРјРµРЅР° СЃРјРµРЅ С‡РµСЂРµР· Р·Р°РїСЏС‚СѓСЋ)") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = startDateText, onValueChange = { startDateText = it }, label = { Text("РЎС‚Р°СЂС‚РѕРІР°СЏ РґР°С‚Р° (Р“Р“Р“Р“-РњРњ-Р”Р”)") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cycleNames = cycleText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val sd = try { LocalDate.parse(startDateText) } catch (e: Exception) { schedule.startDate ?: LocalDate.now() }
                onSave(schedule, name, cycleNames, sd)
            }) { Text("РЎРѕС…СЂР°РЅРёС‚СЊ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("РћС‚РјРµРЅР°") } }
    )
}

@Composable
fun CreateCustomDialog(types: List<ShiftType>, onDismiss: () -> Unit, onSave: (String, List<String>, LocalDate) -> Unit) {
    var name by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(LocalDate.now()) }
    var days by remember { mutableStateOf(7) }
    val cycle = remember { mutableStateListOf<String>() }
    while (cycle.size < days) cycle.add("")
    while (cycle.size > days) cycle.removeAt(cycle.lastIndex)
    val shiftOptions = if (types.isNotEmpty()) types.map { it.name } else listOf("РЈС‚СЂРѕ", "Р”РµРЅСЊ", "Р’РµС‡РµСЂ", "РќРѕС‡СЊ", "Р’С‹С…РѕРґРЅРѕР№")

    var year by remember { mutableStateOf(startDate.year) }
    var month by remember { mutableStateOf(startDate.monthValue) }
    var day by remember { mutableStateOf(startDate.dayOfMonth) }

    val maxDay = YearMonth.of(year, month).lengthOfMonth()
    LaunchedEffect(year, month) { if (day > maxDay) day = maxDay }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("РЎРѕР·РґР°С‚СЊ СЃРІРѕР№ РіСЂР°С„РёРє (С‚СЂР°С„Р°СЂРµС‚)") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("РќР°Р·РІР°РЅРёРµ РіСЂР°С„РёРєР°") })
                Spacer(Modifier.height(8.dp))
                Text("Р”Р°С‚Р° РЅР°С‡Р°Р»Р°:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPicker(
                        items = (1..maxDay).map { it.toString() },
                        selectedIndex = (day - 1).coerceIn(0, maxDay - 1),
                        modifier = Modifier.weight(0.8f),
                        onSelected = { day = it + 1 }
                    )
                    WheelPicker(
                        items = monthNames,
                        selectedIndex = (month - 1).coerceIn(0, 11),
                        modifier = Modifier.weight(1.5f),
                        onSelected = { month = it + 1 }
                    )
                    WheelPicker(
                        items = (2020..2040).map { it.toString() },
                        selectedIndex = (year - 2020).coerceIn(0, 20),
                        modifier = Modifier.weight(1.1f),
                        onSelected = { year = 2020 + it }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Р”РЅРµР№ РІ С†РёРєР»Рµ: $days")
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { if (days > 1) days-- }) { Text("-") }
                    Spacer(Modifier.width(4.dp))
                    Button(onClick = { if (days < 31) days++ }) { Text("+") }
                }
                Spacer(Modifier.height(8.dp))
                Text("РќР°Р¶РёРјР°Р№С‚Рµ РЅР° РґРµРЅСЊ, С‡С‚РѕР±С‹ РјРµРЅСЏС‚СЊ СЃРјРµРЅСѓ:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val cols = 7
                    val rows = (days + cols - 1) / cols
                    for (row in 0 until rows) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (col in 0 until cols) {
                                val idx = row * cols + col
                                if (idx < days) {
                                    val shiftColor = when (cycle[idx]) {
                                        "Р”РµРЅСЊ" -> Color(0xFF4CAF50)
                                        "РќРѕС‡СЊ" -> Color(0xFF2196F3)
                                        "Р’РµС‡РµСЂ" -> Color(0xFFFF9800)
                                        "РЈС‚СЂРѕ" -> Color(0xFFFFEB3B)
                                        "Р’С‹С…РѕРґРЅРѕР№", "Р’С‹С…" -> Color(0xFF9E9E9E)
                                        else -> if (cycle[idx].isBlank()) Color(0xFFE0E0E0) else Color(0xFF4CAF50)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.4f)
                                            .background(shiftColor, shape = MaterialTheme.shapes.small)
                                            .clickable {
                                                val cur = cycle[idx]
                                                val opts = listOf("") + shiftOptions
                                                val next = opts[(opts.indexOf(cur) + 1) % opts.size]
                                                cycle[idx] = next
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (cycle[idx].isBlank()) (idx + 1).toString() else cycle[idx].take(4), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (shiftColor.luminance() > 0.5f) Color(0xFF1B1B1B) else Color.White)
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val sd = LocalDate.of(year, month, day)
                val trimmed = cycle.toMutableList()
                while (trimmed.isNotEmpty() && trimmed.last().isBlank()) trimmed.removeAt(trimmed.lastIndex)
                val selected = trimmed.map { if (it.isBlank()) "Р’С‹С…РѕРґРЅРѕР№" else it }
                onSave(name.ifBlank { "РњРѕР№ РіСЂР°С„РёРє" }, selected, sd)
            }) { Text("РЎРѕС…СЂР°РЅРёС‚СЊ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("РћС‚РјРµРЅР°") } }
    )
}

@Composable
fun WheelPicker(
    items: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    visibleCount: Int = 3,
    itemHeight: Dp = 34.dp,
    onSelected: (Int) -> Unit
) {
    if (items.isEmpty()) return
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex.coerceIn(0, items.lastIndex))
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val half = visibleCount / 2
    val current by remember { derivedStateOf { state.firstVisibleItemIndex } }

    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { onSelected(it) }
    }

    Box(
        modifier = modifier.height(itemHeight * visibleCount),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), MaterialTheme.shapes.small)
        )
        LazyColumn(
            state = state,
            flingBehavior = fling,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = itemHeight * half),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(items) { index, label ->
                val isSelected = index == current
                Box(modifier = Modifier.fillMaxWidth().height(itemHeight), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        fontSize = if (isSelected) 20.sp else 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
