package com.serg.shiftcalendar.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.serg.shiftcalendar.domain.model.Profile
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun CalendarScreen(navController: androidx.navigation.NavController) {
    val vm: CalendarViewModel = viewModel()
    val state by vm.state.collectAsState()
    val ym = state.currentMonth
    val scope = rememberCoroutineScope()

    val cells: List<LocalDate?> = remember(state.rangeStart, state.rangeEnd) {
        val firstDay = state.rangeStart
        val offset = (firstDay.dayOfWeek.value - 1) % 7
        val totalDays = ChronoUnit.DAYS.between(firstDay, state.rangeEnd).toInt() + 1
        (0 until (offset + totalDays)).map { idx ->
            if (idx < offset) null else firstDay.plusDays((idx - offset).toLong())
        }
    }

    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = cells.indexOfFirst { it == LocalDate.now() }.coerceAtLeast(0))
    var scrolledToToday by remember { mutableStateOf(false) }
    LaunchedEffect(cells) {
        if (!scrolledToToday) {
            val idx = cells.indexOfFirst { it == LocalDate.now() }
            if (idx >= 0) {
                snapshotFlow { gridState.layoutInfo.totalItemsCount }.first { it > 0 }
                gridState.scrollToItem(idx)
                vm.setCurrentMonth(YearMonth.now())
                scrolledToToday = true
            }
        }
    }

    // update current month on scroll
    LaunchedEffect(gridState, cells) {
        snapshotFlow {
            val visible = gridState.layoutInfo.visibleItemsInfo
            if (visible.isNotEmpty()) {
                val viewportCenter = (gridState.layoutInfo.viewportStartOffset + gridState.layoutInfo.viewportEndOffset) / 2
                val centerItem = visible.minByOrNull { kotlin.math.abs((it.offset.y + it.size.height / 2) - viewportCenter) }
                centerItem?.index?.let { cells.getOrNull(it) }
            } else {
                cells.getOrNull(gridState.firstVisibleItemIndex)
            }
        }
            .filterNotNull()
            .map { YearMonth.from(it) }
            .distinctUntilChanged()
            .collect { vm.setCurrentMonth(it) }
    }

    val gradient = Brush.verticalGradient(colors = listOf(Color(0xFF0D0D1A), Color(0xFF1A0033)))
    Box(modifier = Modifier.fillMaxSize().background(gradient)) {
        state.backgroundUri?.let { uri ->
            AsyncImage(model = uri, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = 0.3f)
        }
        Column(modifier = Modifier.fillMaxSize().padding(8.dp).statusBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { navController.navigate("schedules") }) { Icon(Icons.Default.Person, contentDescription = "Профиль", tint = Color.White) }
                Text(ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + ym.year, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp), color = Color.White)
                Row {
                    IconButton(onClick = { navController.navigate("settings") }) { Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = Color.White) }
                    IconButton(onClick = {
                        val idx = cells.indexOfFirst { it == LocalDate.now() }.coerceAtLeast(0)
                        scope.launch { gridState.animateScrollToItem(idx) }
                        vm.setCurrentMonth(YearMonth.now())
                    }) { Icon(Icons.Default.Today, contentDescription = "Сегодня", tint = Color.White) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                for (d in DayOfWeek.values()) {
                    Text(d.getDisplayName(TextStyle.SHORT, Locale.getDefault()), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall.copy(fontSize = 20.sp), color = Color.White)
                }
            }
            Spacer(Modifier.height(12.dp))
            val todayTransition = rememberInfiniteTransition(label = "today")
            val todayPulse by todayTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(animation = tween(700), repeatMode = RepeatMode.Reverse),
                label = "todayPulse"
            )
            LazyVerticalGrid(columns = GridCells.Fixed(7), state = gridState, modifier = Modifier.weight(1f)) {
                items(cells) { date ->
                    if (date == null) {
                        Box(modifier = Modifier.aspectRatio(0.5f))
                    } else {
                        val shiftId = state.shifts[date]
                        val shift = shiftId?.let { state.shiftTypes[it] }
                        val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
                        val baseColor = if (shift != null) Color(shift.color) else if (isWeekend) Color(0xFFE0E0E0) else MaterialTheme.colorScheme.surface
                        val isToday = date == LocalDate.now()
                        val secondId = state.secondShifts[date]
                        val second = secondId?.let { state.shiftTypes[it] }
                        val cellBrush = if (shift != null) Brush.verticalGradient(colors = listOf(Color(shift.color), darken(Color(shift.color)))) else SolidColor(baseColor)
                        val isActiveMonth = YearMonth.from(date) == ym
                        val cellAlpha by animateFloatAsState(targetValue = if (isActiveMonth) 1f else 0.35f, animationSpec = tween(durationMillis = 600), label = "monthAlpha")
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.5f)
                                .padding(2.dp)
                                .alpha(cellAlpha)
                                .background(cellBrush, shape = MaterialTheme.shapes.small)
                                .then(if (isToday) Modifier.border(3.dp, lerp(Color.White, Color(0xFFFFD54F), todayPulse), MaterialTheme.shapes.small) else Modifier)
                                .clickable { },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                date.month.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru")).replace(".", "").take(5),
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(date.dayOfMonth.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            if (shift != null) {
                                Text(shift.shortLabel.ifBlank { shift.name.take(3) }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            if (second != null) {
                                Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(Color(second.color)))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSelector(profiles: List<Profile>, selected: Long?, onSelect: (Long?) -> Unit, label: String, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = profiles.find { it.id == selected }?.name ?: label
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedName, maxLines = 1) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Нет") }, onClick = { onSelect(null); expanded = false })
            profiles.forEach { p ->
                DropdownMenuItem(text = { Text(p.name) }, onClick = { onSelect(p.id); expanded = false })
            }
        }
    }
}
fun darken(color: androidx.compose.ui.graphics.Color, factor: Float = 0.6f): androidx.compose.ui.graphics.Color {
    return androidx.compose.ui.graphics.Color(color.red * factor, color.green * factor, color.blue * factor, color.alpha)
}
