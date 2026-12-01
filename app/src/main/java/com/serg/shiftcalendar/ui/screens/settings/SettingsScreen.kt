package com.serg.shiftcalendar.ui.screens.settings

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.serg.shiftcalendar.ShiftCalendarApp
import com.serg.shiftcalendar.data.repository.ShiftTypeRepository
import com.serg.shiftcalendar.domain.model.ShiftType
import com.serg.shiftcalendar.widget.refreshShiftWidget
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ShiftCalendarApp
    private val typeRepo = ShiftTypeRepository(app.database.shiftTypeDao())
    private val scheduleRepo = com.serg.shiftcalendar.data.repository.ScheduleRepository(app.database.scheduleDao())
    private val _types = MutableStateFlow<List<ShiftType>>(emptyList())
    val types: StateFlow<List<ShiftType>> = _types.asStateFlow()
    private var mergeDone = false
    private var seeded = false

    init {
        viewModelScope.launch {
            typeRepo.observeAll().collect { types ->
                if (!seeded && types.isEmpty()) {
                    seeded = true
                    com.serg.shiftcalendar.domain.model.ScheduleTemplates.defaultShiftTypes.forEach { typeRepo.upsert(it) }
                    return@collect
                }
                if (types.isNotEmpty()) seeded = true

                val seen = mutableSetOf<String>()
                val toDelete = mutableListOf<ShiftType>()
                types.sortedBy { it.id }.forEach { t ->
                    if (!seen.add(t.name)) toDelete.add(t)
                }
                if (toDelete.isNotEmpty()) {
                    toDelete.forEach { typeRepo.delete(it) }
                    return@collect
                }

                val vyh = types.find { it.name == "Р’С‹С…" }
                val vyhodnoy = types.find { it.name == "Р’С‹С…РѕРґРЅРѕР№" }
                if (!mergeDone && (vyh != null || vyhodnoy != null)) {
                    mergeDone = true
                    val canonical = vyhodnoy ?: vyh!!.copy(name = "Р’С‹С…РѕРґРЅРѕР№")
                    val canonicalId = if (vyhodnoy != null) vyhodnoy.id else typeRepo.upsert(canonical)
                    if (vyhodnoy == null) {
                        typeRepo.upsert(vyh!!.copy(id = canonicalId, name = "Р’С‹С…РѕРґРЅРѕР№"))
                    }
                    if (vyh != null && vyh.id != canonicalId) {
                        val schedules = scheduleRepo.observeAll().first()
                        schedules.forEach { s ->
                            if (vyh.id in s.cycle) {
                                scheduleRepo.upsert(s.copy(cycle = s.cycle.map { if (it == vyh.id) canonicalId else it }))
                            }
                        }
                        typeRepo.delete(vyh)
                        return@collect
                    }
                }

                _types.value = types.filter { it.name != "Р’С‹С…" || types.none { t -> t.name == "Р’С‹С…РѕРґРЅРѕР№" } }
            }
        }
    }

    fun save(s: ShiftType) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            typeRepo.upsert(s)
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }

    fun delete(s: ShiftType) {
        val app = getApplication() as com.serg.shiftcalendar.ShiftCalendarApp
        app.applicationScope.launch {
            typeRepo.delete(s)
            kotlinx.coroutines.delay(100)
            com.serg.shiftcalendar.widget.refreshShiftWidget(app)
        }
    }
}

@Composable
fun SettingsScreen(navController: androidx.navigation.NavController) {
    val vm: SettingsViewModel = viewModel()
    val types by vm.types.collectAsState()
    var editing by remember { mutableStateOf<ShiftType?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val allowed = listOf("Р”РµРЅСЊ", "РќРѕС‡СЊ", "Р’РµС‡РµСЂ", "РЈС‚СЂРѕ", "Р’С‹С…РѕРґРЅРѕР№")
    val shown = types.filter { it.name in allowed }.sortedBy { allowed.indexOf(it.name) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).statusBarsPadding()) {
        Text("РќР°СЃС‚СЂРѕР№РєРё", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(shown) { t ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(24.dp).background(Color(t.color), shape = MaterialTheme.shapes.small))
                        Spacer(Modifier.width(8.dp))
                        Text("${t.name} (${t.shortLabel})")
                    }
                    TextButton(onClick = { editing = t }) { Text("РР·Рј.") }
                }
            }
        }
        TextButton(onClick = { navController.popBackStack() }) { Text("РќР°Р·Р°Рґ") }
    }

    editing?.let { t ->
        EditShiftDialog(t, onDismiss = { editing = null }, onSave = { vm.save(it); editing = null })
    }
}

@Composable
fun EditShiftDialog(shift: ShiftType, onDismiss: () -> Unit, onSave: (ShiftType) -> Unit) {
    var name by remember { mutableStateOf(shift.name) }
    var label by remember { mutableStateOf(shift.shortLabel) }
    val hsv = remember {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(shift.color, arr)
        mutableStateOf(arr)
    }
    val hue = hsv.value[0]
    val sat = hsv.value[1]
    val value = hsv.value[2]
    val selectedColor = Color(android.graphics.Color.HSVToColor(hsv.value))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Р РµРґР°РєС‚РёСЂРѕРІР°С‚СЊ СЃРјРµРЅСѓ") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("РќР°Р·РІР°РЅРёРµ") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("РЎРѕРєСЂР°С‰РµРЅРёРµ") })
                Spacer(Modifier.height(12.dp))
                Text("Р¦РІРµС‚", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(selectedColor)
                )
                Spacer(Modifier.height(8.dp))
                GradientSlider(
                    colors = listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    ),
                    value = hue / 360f,
                    onValueChange = {
                        val s = if (sat < 0.05f) 1f else sat
                        val v = if (value < 0.05f) 1f else value
                        hsv.value = floatArrayOf(it * 360f, s, v)
                    }
                )
                Spacer(Modifier.height(8.dp))
                GradientSlider(
                    colors = listOf(Color.White, Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, if (value < 0.05f) 1f else value)))),
                    value = sat,
                    onValueChange = {
                        val v = if (value < 0.05f) 1f else value
                        hsv.value = floatArrayOf(hue, it, v)
                    }
                )
                Spacer(Modifier.height(8.dp))
                GradientSlider(
                    colors = listOf(Color.Black, Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, if (sat < 0.05f) 1f else sat, 1f)))),
                    value = value,
                    onValueChange = { hsv.value = floatArrayOf(hue, sat, it) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val color = android.graphics.Color.HSVToColor(hsv.value)
                onSave(shift.copy(name = name, shortLabel = label, color = color))
            }) { Text("РЎРѕС…СЂР°РЅРёС‚СЊ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("РћС‚РјРµРЅР°") } }
    )
}

@Composable
fun GradientSlider(
    colors: List<Color>,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentSize by rememberUpdatedState(size)
    fun update(x: Float, w: Int) {
        val wf = w.toFloat().coerceAtLeast(1f)
        currentOnValueChange((x / wf).coerceIn(0f, 1f))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(MaterialTheme.shapes.small)
            .background(Brush.horizontalGradient(colors))
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    update(down.position.x, currentSize.width)
                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed) {
                                update(change.position.x, currentSize.width)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        val x = (value.coerceIn(0f, 1f) * (size.width.takeIf { it > 0 } ?: 0)).toInt()
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x - 4, 0) }
                .width(8.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.9f), MaterialTheme.shapes.extraSmall)
        )
    }
}
