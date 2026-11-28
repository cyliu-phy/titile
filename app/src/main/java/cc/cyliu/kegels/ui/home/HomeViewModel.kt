package cc.cyliu.kegels.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import cc.cyliu.kegels.notifications.NotificationScheduler
import kotlinx.coroutines.flow.combine
import cc.cyliu.kegels.data.model.ExerciseConfig
import cc.cyliu.kegels.data.repository.ExerciseConfigRepository
import cc.cyliu.kegels.data.repository.NotificationSettingsRepository
import cc.cyliu.kegels.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    sessionRepository: SessionRepository,
    notificationSettingsRepository: NotificationSettingsRepository,
    workManager: WorkManager,
    exerciseConfigRepository: ExerciseConfigRepository
) : ViewModel() {

    private val todayStr = LocalDate.now().toString()

    val todayTotal: StateFlow<Int> = sessionRepository
        .getDailyTotals(todayStr, todayStr)
        .map { list -> list.firstOrNull()?.total ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val exerciseConfig = exerciseConfigRepository.config
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseConfig())

    val nextReminderTime: StateFlow<String?> = combine(
        notificationSettingsRepository.settings,
        workManager.getWorkInfosForUniqueWorkFlow(NotificationScheduler.WORK_NAME)
    ) { settings, work ->
        val scheduled = work.firstOrNull { it.state == WorkInfo.State.ENQUEUED }
            ?.nextScheduleTimeMillis ?: return@combine null
        if (settings.intervalMinutes <= 0 || scheduled == Long.MAX_VALUE) return@combine null
        Instant.ofEpochMilli(scheduled).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
