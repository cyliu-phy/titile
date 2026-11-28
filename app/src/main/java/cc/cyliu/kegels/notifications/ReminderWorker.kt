package cc.cyliu.kegels.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cc.cyliu.kegels.data.repository.NotificationSettingsRepository
import cc.cyliu.kegels.data.repository.ReminderMode
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import cc.cyliu.kegels.MainActivity
import cc.cyliu.kegels.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val appContext: android.content.Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: NotificationSettingsRepository,
    private val scheduler: NotificationScheduler
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = repository.settings.first()
        if (settings.intervalMinutes <= 0) return Result.success()
        scheduler.scheduleNext()
        val now = LocalTime.now()
        if (now < settings.startTime || settings.isQuietAt(now)) {
            return Result.success()
        }
        if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) {
            return Result.success()
        }

        // Deep-link PendingIntent → Exercise screen
        val deepLinkIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("kegel://exercise"),
            appContext,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val manager = appContext.getSystemService(NotificationManager::class.java)
        val channelId = ensureReminderChannel(appContext, settings.mode)
        val headsUp = settings.mode == ReminderMode.HEADS_UP
        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_reminder_bell)
            .setContentTitle(appContext.getString(R.string.notification_title))
            .setContentText(appContext.getString(R.string.notification_body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(if (headsUp) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(NOTIFICATION_ID, notification)

        return Result.success()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
    }
}
