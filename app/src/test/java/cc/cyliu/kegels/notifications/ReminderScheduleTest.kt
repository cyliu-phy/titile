package cc.cyliu.kegels.notifications

import cc.cyliu.kegels.data.repository.NotificationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZonedDateTime

class ReminderScheduleTest {
    private val schedule = NotificationSettings(startMinuteOfDay = 8 * 60 + 30, intervalMinutes = 45)

    @Test
    fun firstAndLaterRemindersUseTheDailyStartAsTheirAnchor() {
        assertNext(schedule, "2026-11-27T08:20+08:00", "2026-11-27T08:30+08:00")
        assertNext(schedule, "2026-11-27T09:20+08:00", "2026-11-27T10:00+08:00")
        assertNext(schedule, "2026-11-27T21:59+08:00", "2026-11-28T08:30+08:00")
    }

    @Test
    fun quietHoursCanDelayTheFirstSlotAndDisabledRemindersHaveNoSlot() {
        val early = schedule.copy(startMinuteOfDay = 6 * 60)
        assertNext(early, "2026-11-27T05:00+08:00", "2026-11-27T07:30+08:00")
        assertNull(schedule.copy(intervalMinutes = 0).nextReminderAfter(ZonedDateTime.parse("2026-11-27T05:00+08:00")))
    }

    private fun assertNext(settings: NotificationSettings, after: String, expected: String) {
        assertEquals(ZonedDateTime.parse(expected), settings.nextReminderAfter(ZonedDateTime.parse(after)))
    }
}
