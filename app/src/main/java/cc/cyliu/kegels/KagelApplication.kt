package cc.cyliu.kegels

import android.app.Application
import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import cc.cyliu.kegels.data.datastore.AppPreferences
import dagger.hilt.android.HiltAndroidApp
import cc.cyliu.kegels.notifications.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@HiltAndroidApp
class KagelApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var dataStore: DataStore<Preferences>

    @Inject
    lateinit var scheduler: javax.inject.Provider<NotificationScheduler>

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        applyLanguagePreference()
        appScope.launch { scheduler.get().observeSchedule() }
    }

    /**
     * Reads the saved language tag from DataStore on startup and applies it via the
     * system LocaleManager (API 33+). runBlocking is acceptable here since DataStore
     * reads from disk are fast and this is in Application.onCreate().
     */
    private fun applyLanguagePreference() {
        val tag = runBlocking {
            dataStore.data.first()[AppPreferences.LANGUAGE_TAG]
        } ?: return
        if (tag == "system") return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSystemService(LocaleManager::class.java)
                .applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            @Suppress("DEPRECATION")
            val config = android.content.res.Configuration(resources.configuration)
            config.setLocale(locale)
            @Suppress("DEPRECATION")
            resources.updateConfiguration(config, resources.displayMetrics)
        }
    }

}
