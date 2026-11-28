package cc.cyliu.kegels.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import cc.cyliu.kegels.data.datastore.NotificationPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

enum class ReminderMode { SILENT, VIBRATE, SOUND, HEADS_UP }

data class NotificationSettings(
    val intervalMinutes: Int = 60,
    val startMinuteOfDay: Int = 8 * 60,
    val nightModeEnabled: Boolean = true,
    val nightStartHour: Int = 22,
    val nightStartMinute: Int = 0,
    val nightEndHour: Int = 7,
    val nightEndMinute: Int = 0,
    val mode: ReminderMode = ReminderMode.SILENT
) {
    val startTime: LocalTime get() = LocalTime.ofSecondOfDay(startMinuteOfDay * 60L)

    fun isQuietAt(time: LocalTime): Boolean {
        if (!nightModeEnabled) return false
        val start = LocalTime.of(nightStartHour, nightStartMinute)
        val end = LocalTime.of(nightEndHour, nightEndMinute)
        return if (start <= end) time >= start && time < end else time >= start || time < end
    }
}

@Singleton
class NotificationSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val settings: Flow<NotificationSettings> = dataStore.data.map { prefs ->
        NotificationSettings(
            intervalMinutes = prefs[NotificationPreferences.REMINDER_INTERVAL_MINUTES] ?: 60,
            startMinuteOfDay = prefs[NotificationPreferences.REMINDER_START_MINUTE_OF_DAY]?.coerceIn(0, 1439) ?: 480,
            nightModeEnabled = prefs[NotificationPreferences.NIGHT_MODE_ENABLED] ?: true,
            nightStartHour = prefs[NotificationPreferences.NIGHT_START_HOUR] ?: 22,
            nightStartMinute = prefs[NotificationPreferences.NIGHT_START_MINUTE] ?: 0,
            nightEndHour = prefs[NotificationPreferences.NIGHT_END_HOUR] ?: 7,
            nightEndMinute = prefs[NotificationPreferences.NIGHT_END_MINUTE] ?: 0,
            mode = ReminderMode.entries.firstOrNull {
                it.name == prefs[NotificationPreferences.REMINDER_MODE]
            } ?: ReminderMode.SILENT
        )
    }

    suspend fun saveIntervalMinutes(minutes: Int) {
        dataStore.edit { it[NotificationPreferences.REMINDER_INTERVAL_MINUTES] = minutes }
    }

    suspend fun saveStartTime(hour: Int, minute: Int) {
        dataStore.edit { it[NotificationPreferences.REMINDER_START_MINUTE_OF_DAY] = hour * 60 + minute }
    }

    suspend fun saveMode(mode: ReminderMode) {
        dataStore.edit { it[NotificationPreferences.REMINDER_MODE] = mode.name }
    }

    suspend fun saveNightMode(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ) {
        dataStore.edit { prefs ->
            prefs[NotificationPreferences.NIGHT_MODE_ENABLED] = enabled
            prefs[NotificationPreferences.NIGHT_START_HOUR] = startHour
            prefs[NotificationPreferences.NIGHT_START_MINUTE] = startMinute
            prefs[NotificationPreferences.NIGHT_END_HOUR] = endHour
            prefs[NotificationPreferences.NIGHT_END_MINUTE] = endMinute
        }
    }
}
