package cc.cyliu.kegels.ui.settings

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.app.Activity
import android.app.LocaleManager
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import cc.cyliu.kegels.data.repository.ReminderMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cc.cyliu.kegels.R
import cc.cyliu.kegels.notifications.ensureReminderChannel
import cc.cyliu.kegels.ui.components.StudioHeading
import cc.cyliu.kegels.ui.components.StudioBlue
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioPink
import cc.cyliu.kegels.ui.components.StudioYellow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val notifSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val backupUiState by viewModel.backupUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var notificationsAllowed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // File picker launchers
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { viewModel.exportCsv(it) } }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportBackup(it) } }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importBackup(it) } }

    var kpm by rememberSaveable(config.kegelsPerMinute) { mutableIntStateOf(config.kegelsPerMinute) }
    var total by rememberSaveable(config.totalKegels) { mutableIntStateOf(config.totalKegels) }

    val savedInterval = notifSettings.intervalMinutes
    var intervalKey by rememberSaveable(savedInterval) {
        mutableStateOf(if (savedInterval in listOf(0, 30, 60, 120)) savedInterval.toString() else "custom")
    }
    var customText by rememberSaveable(savedInterval) {
        mutableStateOf(if (savedInterval in listOf(0, 30, 60, 120)) "" else savedInterval.toString())
    }

    var openPanel by rememberSaveable { mutableStateOf<SettingsPanel?>(null) }
    var showReminderStart by rememberSaveable { mutableStateOf(false) }

    // Time picker visibility
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val savedMsg = stringResource(R.string.settings_saved)
    val errorMsg = stringResource(R.string.settings_error_range)
    val backupFailMsg = stringResource(R.string.data_operation_failed)
    val exportedMsg = stringResource(R.string.data_exported_fmt)
    val importedMsg = stringResource(R.string.data_imported_fmt)
    LaunchedEffect(uiState) {
        when (uiState) {
            is SettingsUiState.Saved -> { snackbarHostState.showSnackbar(savedMsg); viewModel.clearUiState() }
            is SettingsUiState.Error -> { snackbarHostState.showSnackbar(errorMsg); viewModel.clearUiState() }
            else -> {}
        }
    }
    LaunchedEffect(backupUiState) {
        when (val state = backupUiState) {
            is BackupUiState.Success -> {
                val msg = if (state.isImport)
                    importedMsg.replace("{n}", state.count.toString())
                else
                    exportedMsg.replace("{n}", state.count.toString())
                snackbarHostState.showSnackbar(msg)
                viewModel.clearBackupUiState()
            }
            is BackupUiState.Failure -> {
                snackbarHostState.showSnackbar(backupFailMsg)
                viewModel.clearBackupUiState()
            }
            else -> {}
        }
    }

    if (showReminderStart) {
        TimePickerDialog(
            initialHour = notifSettings.startTime.hour,
            initialMinute = notifSettings.startTime.minute,
            onConfirm = { hour, minute ->
                showReminderStart = false
                viewModel.saveReminderStart(hour, minute)
            },
            onDismiss = { showReminderStart = false }
        )
    }

    // Time picker dialogs
    if (showStartPicker) {
        TimePickerDialog(
            initialHour = notifSettings.nightStartHour,
            initialMinute = notifSettings.nightStartMinute,
            onConfirm = { h, m ->
                showStartPicker = false
                viewModel.saveNightMode(true, h, m, notifSettings.nightEndHour, notifSettings.nightEndMinute)
            },
            onDismiss = { showStartPicker = false }
        )
    }
    if (showEndPicker) {
        TimePickerDialog(
            initialHour = notifSettings.nightEndHour,
            initialMinute = notifSettings.nightEndMinute,
            onConfirm = { h, m ->
                showEndPicker = false
                viewModel.saveNightMode(true, notifSettings.nightStartHour, notifSettings.nightStartMinute, h, m)
            },
            onDismiss = { showEndPicker = false }
        )
    }

    val intervalMs = 60_000L / kpm
    val durationSec = (total * intervalMs) / 1000
    val durationMin = (durationSec / 60).toInt()
    val durationRemSec = (durationSec % 60).toInt()

    openPanel?.let { panel ->
        key(panel) {
            ModalBottomSheet(
                onDismissRequest = { openPanel = panel.parent },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(panel.title), style = MaterialTheme.typography.headlineMedium)
                    when (panel) {
                        SettingsPanel.Training -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.settings_kegels_per_minute), style = MaterialTheme.typography.bodyLarge)
                                Text("$kpm", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = kpm.toFloat(), onValueChange = { kpm = it.roundToInt() },
                                valueRange = 10f..120f, steps = 21, modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(4.dp))

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.settings_total_kegels), style = MaterialTheme.typography.bodyLarge)
                                Text("$total", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = total.toFloat(), onValueChange = { total = it.roundToInt() },
                                valueRange = 10f..300f, steps = 28, modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = stringResource(R.string.session_duration_fmt, durationMin, durationRemSec),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { viewModel.saveConfig(kpm, total); openPanel = null }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.settings_save))
                            }
                        }
                        SettingsPanel.Quiet -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.settings_night_enabled), style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = notifSettings.nightModeEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.saveNightMode(
                                            enabled,
                                            notifSettings.nightStartHour, notifSettings.nightStartMinute,
                                            notifSettings.nightEndHour, notifSettings.nightEndMinute
                                        )
                                    }
                                )
                            }

                            if (notifSettings.nightModeEnabled) {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(R.string.settings_night_from), style = MaterialTheme.typography.bodyLarge)
                                    TextButton(onClick = { showStartPicker = true }, modifier = Modifier.widthIn(min = 92.dp)) {
                                        Text("%02d:%02d".format(notifSettings.nightStartHour, notifSettings.nightStartMinute))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(R.string.settings_night_to), style = MaterialTheme.typography.bodyLarge)
                                    TextButton(onClick = { showEndPicker = true }, modifier = Modifier.widthIn(min = 92.dp)) {
                                        Text("%02d:%02d".format(notifSettings.nightEndHour, notifSettings.nightEndMinute))
                                    }
                                }
                            }
                        }
                        SettingsPanel.Language -> {
                            val languageOptions = listOf(
                                "system" to stringResource(R.string.settings_language_system),
                                "en" to "English",
                                "zh" to "中文"
                            )
                            Column(
                                Modifier.selectableGroup(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                languageOptions.forEach { (tag, label) ->
                                    SettingsChoice(label, currentLanguage == tag) {
                                        viewModel.saveLanguage(tag)
                                        openPanel = null
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            context.getSystemService(LocaleManager::class.java).applicationLocales =
                                                if (tag == "system") LocaleList.getEmptyLocaleList()
                                                else LocaleList.forLanguageTags(tag)
                                        } else {
                                            val locale = if (tag == "system") {
                                                android.content.res.Resources.getSystem().configuration.locales[0]
                                            } else Locale.forLanguageTag(tag)
                                            Locale.setDefault(locale)
                                            @Suppress("DEPRECATION")
                                            val cfg = Configuration(context.resources.configuration)
                                            cfg.setLocale(locale)
                                            @Suppress("DEPRECATION")
                                            context.resources.updateConfiguration(cfg, context.resources.displayMetrics)
                                            (context as? Activity)?.recreate()
                                        }
                                    }
                                }
                            }
                        }
                        SettingsPanel.Data -> {
                            val actions = listOf(
                                R.string.data_export_csv to { exportCsvLauncher.launch("kegels-$today.csv") },
                                R.string.data_backup to { exportBackupLauncher.launch("kegels-backup-$today.json") },
                                R.string.data_restore to {
                                    importBackupLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                                }
                            )
                            actions.forEach { (label, action) ->
                                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                    SettingsRow(stringResource(label), onClick = action)
                                }
                            }
                        }
                        SettingsPanel.Reminders -> {
                            val interval = notifSettings.intervalMinutes
                            val permissionLabel = stringResource(
                                if (notificationsAllowed) R.string.permission_open_settings else R.string.permission_allow_notifications
                            )
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Column {
                                    SettingsRow(stringResource(R.string.settings_reminder_start), "%02d:%02d".format(notifSettings.startTime.hour, notifSettings.startTime.minute)) {
                                        showReminderStart = true
                                    }
                                    SettingsDivider()
                                    SettingsRow(
                                        stringResource(R.string.settings_interval),
                                        if (interval == 0) stringResource(R.string.settings_reminders_off)
                                        else stringResource(R.string.settings_every_minutes, interval)
                                    ) { openPanel = SettingsPanel.Interval }
                                    SettingsDivider()
                                    SettingsRow(
                                        stringResource(R.string.settings_reminder_mode),
                                        stringResource(notifSettings.mode.label)
                                    ) { openPanel = SettingsPanel.Notification }
                                    SettingsDivider()
                                    SettingsRow(
                                        stringResource(R.string.settings_night_mode),
                                        if (notifSettings.nightModeEnabled)
                                            "%02d:%02d – %02d:%02d".format(notifSettings.nightStartHour, notifSettings.nightStartMinute, notifSettings.nightEndHour, notifSettings.nightEndMinute)
                                        else stringResource(R.string.settings_reminders_off)
                                    ) { openPanel = SettingsPanel.Quiet }
                                    SettingsDivider()
                                    TextButton(onClick = {
                                        if (!notificationsAllowed && Build.VERSION.SDK_INT >= 33) {
                                            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            })
                                        }
                                    }, modifier = Modifier.padding(horizontal = 5.dp)) { Text(permissionLabel) }
                                }
                            }
                        }
                        SettingsPanel.Notification -> {
                            ReminderMode.entries.forEach { mode ->
                                SettingsChoice(stringResource(mode.label), mode == notifSettings.mode) {
                                    viewModel.saveReminderMode(mode)
                                    openPanel = SettingsPanel.Reminders
                                }
                            }
                            Text(stringResource(R.string.settings_heads_up_hint), style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = {
                                val channelId = ensureReminderChannel(context, notifSettings.mode)
                                context.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                                })
                            }) { Text(stringResource(R.string.settings_open_channel)) }
                        }
                        SettingsPanel.Interval -> {
                            val choices = listOf(
                                "0" to R.string.settings_reminders_off,
                                "30" to R.string.settings_interval_30min,
                                "60" to R.string.settings_interval_1hr,
                                "120" to R.string.settings_interval_2hr,
                                "custom" to R.string.settings_interval_custom
                            )
                            choices.forEach { (key, label) ->
                                SettingsChoice(stringResource(label), intervalKey == key) {
                                    intervalKey = key
                                    key.toIntOrNull()?.let {
                                        viewModel.saveIntervalMinutes(it)
                                        openPanel = SettingsPanel.Reminders
                                    }
                                }
                            }
                            if (intervalKey == "custom") {
                                val minutes = customText.toIntOrNull()?.takeIf { it in 15..480 }
                                val saveInterval = {
                                    if (minutes != null) {
                                        viewModel.saveIntervalMinutes(minutes)
                                        openPanel = SettingsPanel.Reminders
                                    }
                                }
                                OutlinedTextField(
                                    value = customText,
                                    onValueChange = { customText = it.filter(Char::isDigit).take(3) },
                                    label = { Text(stringResource(R.string.settings_interval_custom_hint)) },
                                    isError = customText.isNotEmpty() && minutes == null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { saveInterval() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = saveInterval, enabled = minutes != null, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.settings_save))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StudioHeading(stringResource(R.string.settings_heading))

            Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    SettingsRow(
                        stringResource(R.string.settings_reminders),
                        icon = R.drawable.ic_reminder_bell, accent = StudioBlue
                    ) { openPanel = SettingsPanel.Reminders }
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.settings_exercise),
                        icon = R.drawable.ic_fitness_center, accent = StudioGreen
                    ) { openPanel = SettingsPanel.Training }
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.settings_language),
                        icon = R.drawable.ic_settings_language, accent = StudioPink
                    ) { openPanel = SettingsPanel.Language }
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.settings_data),
                        icon = R.drawable.ic_settings_storage, accent = StudioYellow
                    ) { openPanel = SettingsPanel.Data }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private enum class SettingsPanel(val title: Int) {
    Reminders(R.string.settings_reminders),
    Training(R.string.settings_exercise),
    Interval(R.string.settings_interval),
    Notification(R.string.settings_reminder_mode),
    Quiet(R.string.settings_night_mode),
    Language(R.string.settings_language),
    Data(R.string.settings_data);

    val parent: SettingsPanel?
        get() = when (this) {
            Interval, Notification, Quiet -> Reminders
            else -> null
        }
}

private val ReminderMode.label: Int
    get() = when (this) {
        ReminderMode.SILENT -> R.string.reminder_mode_silent
        ReminderMode.VIBRATE -> R.string.reminder_mode_vibrate
        ReminderMode.SOUND -> R.string.reminder_mode_sound
        ReminderMode.HEADS_UP -> R.string.reminder_mode_heads_up
    }

@Composable
private fun SettingsIcon(icon: Int, accent: Color) {
    Surface(shape = CircleShape, color = accent, contentColor = StudioInk) {
        Icon(painterResource(icon), null, modifier = Modifier.padding(8.dp).size(17.dp))
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun SettingsRow(
    title: String,
    summary: String? = null,
    icon: Int? = null,
    accent: Color = Color.Transparent,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) SettingsIcon(icon, accent)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary != null) Text(
                summary, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsChoice(title: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 50.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = androidx.compose.material3.RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(title, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        text = { TimeInput(state = state) }
    )
}
