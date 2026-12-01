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

    companion object {
        private const val PREFS_NAME = "shift_widget_sync"
        private const val KEY_SELECTED = "selected_profile"

        fun getSelectedProfileIdSync(context: Context): Long? {
            val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!p.contains(KEY_SELECTED)) return null
            return p.getLong(KEY_SELECTED, -1L).takeIf { it >= 0 }
        }

        fun setSelectedProfileIdSync(context: Context, id: Long?) {
            val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (id == null) p.edit().remove(KEY_SELECTED).commit()
            else p.edit().putLong(KEY_SELECTED, id).commit()
        }
    }
}
