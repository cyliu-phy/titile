package cc.cyliu.kegels.notifications

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import cc.cyliu.kegels.data.repository.NotificationSettings
import cc.cyliu.kegels.data.repository.NotificationSettingsRepository
import cc.cyliu.kegels.data.repository.ReminderMode
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    private val workManager: WorkManager,
    private val repository: NotificationSettingsRepository
) {
    private val updateLock = Mutex()

    suspend fun observeSchedule() {
        workManager.cancelAllWorkByTag("kegel_reminder").await()
        repository.settings.map { it.copy(mode = ReminderMode.SILENT) }.distinctUntilChanged().collect {
            scheduleNext(onlyIfChanged = true)
        }
    }

    suspend fun scheduleNext(onlyIfChanged: Boolean = false) = updateLock.withLock {
        val settings = repository.settings.first()
        val scheduleTag = listOf(
            "schedule-v2", settings.intervalMinutes, settings.startMinuteOfDay, settings.nightModeEnabled,
            settings.nightStartHour, settings.nightStartMinute, settings.nightEndHour, settings.nightEndMinute
        ).joinToString(":")
        if (onlyIfChanged && settings.intervalMinutes > 0 &&
            workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).first()
                .any { !it.state.isFinished && scheduleTag in it.tags }
        ) return@withLock

        val next = settings.nextReminderAfter(ZonedDateTime.now())
        if (next == null) {
            workManager.cancelUniqueWork(WORK_NAME).await()
        } else {
            val interval = settings.intervalMinutes.coerceIn(15, 480).toLong()
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(interval, TimeUnit.MINUTES)
                .addTag(scheduleTag)
                .setNextScheduleTimeOverride(next.toInstant().toEpochMilli())
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
            ).await()
        }
    }

    companion object {
        const val WORK_NAME = "recurring_kegel_reminder"
    }
}

internal fun NotificationSettings.nextReminderAfter(now: ZonedDateTime): ZonedDateTime? {
    if (intervalMinutes <= 0) return null
    val interval = intervalMinutes.coerceIn(15, 480).toLong()
    // Look at today and the next two days, including days with a clock change.
    for (dayOffset in 0L..2L) {
        val day = now.toLocalDate().plusDays(dayOffset)
        var slot = day.atTime(startTime)
        while (slot.toLocalDate() == day) {
            val candidate = slot.atZone(now.zone)
            if (candidate.isAfter(now) &&
                candidate.toLocalDate() == day && !isQuietAt(candidate.toLocalTime())
            ) return candidate
            slot = slot.plusMinutes(interval)
        }
    }
    return null
}
