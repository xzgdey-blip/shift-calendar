package com.serg.shiftcalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.serg.shiftcalendar.ui.navigation.Routes
import com.serg.shiftcalendar.ui.screens.calendar.CalendarScreen
import com.serg.shiftcalendar.ui.screens.schedules.SchedulesScreen
import com.serg.shiftcalendar.ui.screens.settings.SettingsScreen
import com.serg.shiftcalendar.ui.theme.ShiftCalendarTheme
import com.serg.shiftcalendar.widget.refreshShiftWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ShiftCalendarTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ShiftCalendarAppContent()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as ShiftCalendarApp).applicationScope.launch {
            kotlinx.coroutines.delay(100)
            refreshShiftWidget(this@MainActivity)
        }
    }

    override fun onResume() {
        super.onResume()
        (application as ShiftCalendarApp).applicationScope.launch {
            kotlinx.coroutines.delay(200)
            refreshShiftWidget(this@MainActivity)
        }
    }

    override fun onStop() {
        super.onStop()
        (application as ShiftCalendarApp).applicationScope.launch {
            kotlinx.coroutines.delay(300)
            refreshShiftWidget(this@MainActivity)
        }
    }
}

@Composable
fun ShiftCalendarAppContent() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.CALENDAR) {
        composable(Routes.CALENDAR) { CalendarScreen(navController) }
        composable(Routes.SCHEDULES) { SchedulesScreen(navController) }
        composable(Routes.SETTINGS) { SettingsScreen(navController) }
    }
}
