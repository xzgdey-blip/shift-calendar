package com.serg.shiftcalendar.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.calendarDataStore by preferencesDataStore(name = "calendar_prefs")

class CalendarPreferences(private val context: Context) {
    private val SEL_KEY = longPreferencesKey("selected_profile")
    val selectedProfileId: Flow<Long?> = context.calendarDataStore.data.map { it[SEL_KEY] }
    suspend fun setSelectedProfileId(id: Long?) {
        context.calendarDataStore.edit { prefs ->
            if (id == null) prefs.remove(SEL_KEY) else prefs[SEL_KEY] = id
        }
    }
}
