package cc.cyliu.kegels.ui.exercise

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.cyliu.kegels.data.model.ExerciseConfig
import cc.cyliu.kegels.data.repository.ExerciseConfigRepository
import cc.cyliu.kegels.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Phase { CONTRACT, RELAX }

sealed class SessionState {
    object Idle : SessionState()
    object Saving : SessionState()
    data class Preparing(val seconds: Int) : SessionState()
    data class Running(val currentCount: Int, val phase: Phase, val timing: PhaseTiming) : SessionState()
    data class Paused(val currentCount: Int, val phase: Phase, val progress: Float) : SessionState()
    data class Completed(val totalCount: Int, val durationSeconds: Long) : SessionState()
}

data class PhaseTiming(val endsAtMs: Long, val durationMs: Long) {
    fun progressAt(nowMs: Long): Float =
        (1f - (endsAtMs - nowMs).toFloat() / durationMs).coerceIn(0f, 1f)
}

@HiltViewModel
class ExerciseViewModel @Inject constructor(
    private val exerciseConfigRepository: ExerciseConfigRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val config: StateFlow<ExerciseConfig> = exerciseConfigRepository.config
        .stateIn(viewModelScope, SharingStarted.Eagerly, ExerciseConfig())

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Idle)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private var sessionJob: Job? = null
    private var tickerJob: Job? = null
    var sessionConfig = ExerciseConfig()
        private set

    private var sessionStartTime = 0L
    private var activeSince = 0L
    private var accumulatedActiveMs = 0L
    private var remainingPhaseMs = 0L

    fun start() {
        if (_sessionState.value != SessionState.Idle) return
        _sessionState.value = SessionState.Preparing(3)
        sessionJob = viewModelScope.launch {
            val latestConfig = exerciseConfigRepository.config.first()
            for (seconds in 3 downTo 1) {
                _sessionState.value = SessionState.Preparing(seconds)
                delay(1_000)
            }
            startSession(latestConfig)
        }
    }

    fun cancelPreparation() {
        if (_sessionState.value !is SessionState.Preparing) return
        sessionJob?.cancel()
        _sessionState.value = SessionState.Idle
    }

    private fun startSession(latestConfig: ExerciseConfig) {
        sessionStartTime = System.currentTimeMillis()
        sessionConfig = latestConfig
        accumulatedActiveMs = 0L
        _elapsedSeconds.value = 0L
        launchSession(0, Phase.RELAX, sessionConfig.intervalMs - sessionConfig.intervalMs / 2)
    }

    fun pause() {
        val current = _sessionState.value as? SessionState.Running ?: return
        val now = SystemClock.elapsedRealtime()
        remainingPhaseMs = (current.timing.endsAtMs - now).coerceAtLeast(0L)
        freezeClock(now)
        sessionJob?.cancel()
        _sessionState.value = SessionState.Paused(current.currentCount, current.phase, current.timing.progressAt(now))
    }

    fun resume() {
        val paused = _sessionState.value as? SessionState.Paused ?: return
        launchSession(paused.currentCount, paused.phase, remainingPhaseMs)
    }

    fun stop() {
        val count = when (val state = _sessionState.value) {
            is SessionState.Running -> {
                freezeClock(SystemClock.elapsedRealtime())
                state.currentCount
            }
            is SessionState.Paused -> state.currentCount
            else -> return
        }
        sessionJob?.cancel()
        finish(count)
    }

    private fun freezeClock(now: Long) {
        tickerJob?.cancel()
        accumulatedActiveMs += now - activeSince
        _elapsedSeconds.value = accumulatedActiveMs / 1_000L
    }

    private fun launchSession(startCount: Int, startPhase: Phase, firstPhaseMs: Long) {
        activeSince = SystemClock.elapsedRealtime()
        tickerJob = viewModelScope.launch {
            while (true) {
                val activeMs = accumulatedActiveMs + SystemClock.elapsedRealtime() - activeSince
                _elapsedSeconds.value = activeMs / 1_000L
                delay(1_000L - activeMs % 1_000L)
            }
        }

        sessionJob = viewModelScope.launch {
            val halfIntervalMs = sessionConfig.intervalMs / 2
            var currentCount = startCount
            var phase = startPhase
            var phaseDuration = firstPhaseMs

            while (currentCount < sessionConfig.totalKegels) {
                val fullDuration = if (phase == Phase.CONTRACT) halfIntervalMs else sessionConfig.intervalMs - halfIntervalMs
                val timing = PhaseTiming(SystemClock.elapsedRealtime() + phaseDuration, fullDuration)
                _sessionState.value = SessionState.Running(currentCount, phase, timing)
                delay(phaseDuration)
                if (phase == Phase.CONTRACT) currentCount++
                phase = if (phase == Phase.CONTRACT) Phase.RELAX else Phase.CONTRACT
                phaseDuration = if (phase == Phase.CONTRACT) {
                    halfIntervalMs
                } else {
                    sessionConfig.intervalMs - halfIntervalMs
                }
            }

            freezeClock(SystemClock.elapsedRealtime())
            finish(currentCount)
        }
    }

    private fun finish(count: Int) {
        val startTime = sessionStartTime
        val endTime = System.currentTimeMillis()
        val plannedCount = sessionConfig.totalKegels
        val duration = _elapsedSeconds.value
        _sessionState.value = SessionState.Saving
        viewModelScope.launch {
            sessionRepository.logSession(startTime, endTime, plannedCount, count, duration)
            _sessionState.value = SessionState.Completed(count, duration)
        }
    }
}
