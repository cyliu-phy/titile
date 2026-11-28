package cc.cyliu.kegels.ui.exercise

import org.junit.Assert.assertEquals
import org.junit.Test

class PhaseTimingTest {
    @Test
    fun resumedPhaseStartsAtTheFrozenProgress() {
        val original = PhaseTiming(4_000, 2_000)
        val pausedAt = 2_650L
        val remaining = original.endsAtMs - pausedAt
        val resumedAt = 8_000L
        val resumed = PhaseTiming(resumedAt + remaining, original.durationMs)

        assertEquals(original.progressAt(pausedAt), resumed.progressAt(resumedAt), 0.0001f)
        assertEquals(1f, resumed.progressAt(resumed.endsAtMs + 50), 0.0001f)
    }
}
