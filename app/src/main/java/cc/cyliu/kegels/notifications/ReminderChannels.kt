package cc.cyliu.kegels.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import cc.cyliu.kegels.R
import cc.cyliu.kegels.data.repository.ReminderMode

internal fun ensureReminderChannel(context: Context, mode: ReminderMode): String {
    val channelId = when (mode) {
        ReminderMode.SILENT -> "kegel_reminder_silent"
        ReminderMode.VIBRATE -> "kegel_reminder_vibrate"
        ReminderMode.SOUND -> "kegel_reminder_sound"
        ReminderMode.HEADS_UP -> "kegel_reminder_heads_up"
    }
    val channelName = when (mode) {
        ReminderMode.SILENT -> R.string.reminder_mode_silent
        ReminderMode.VIBRATE -> R.string.reminder_mode_vibrate
        ReminderMode.SOUND -> R.string.reminder_mode_sound
        ReminderMode.HEADS_UP -> R.string.reminder_mode_heads_up
    }
    val sound = if (mode == ReminderMode.SOUND || mode == ReminderMode.HEADS_UP) {
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    } else null
    val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .build()
    val headsUp = mode == ReminderMode.HEADS_UP
    val importance = if (headsUp) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(
        channelId, context.getString(channelName), importance
    ).apply {
        setSound(sound, attributes)
        enableVibration(mode == ReminderMode.VIBRATE)
    })

    return channelId
}
