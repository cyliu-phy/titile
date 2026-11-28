package cc.cyliu.kegels.ui.exercise

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import cc.cyliu.kegels.R
import cc.cyliu.kegels.Screen
import cc.cyliu.kegels.data.model.ExerciseConfig
import cc.cyliu.kegels.ui.components.StudioHeading
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioBlue
import cc.cyliu.kegels.ui.components.StudioGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseScreen(
    navController: NavController,
    autoStart: Boolean = false,
    viewModel: ExerciseViewModel = hiltViewModel()
) {
    val state by viewModel.sessionState.collectAsStateWithLifecycle()
    val elapsed by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var autoStartConsumed by rememberSaveable { mutableStateOf(false) }
    var showStop by rememberSaveable { mutableStateOf(false) }
    var resumeOnDismiss by rememberSaveable { mutableStateOf(false) }
    val running = state is SessionState.Running
    val paused = state is SessionState.Paused

    LaunchedEffect(autoStart) {
        if (autoStart && !autoStartConsumed) {
            autoStartConsumed = true
            viewModel.start()
        }
    }
    LaunchedEffect(state) {
        val completed = state as? SessionState.Completed ?: return@LaunchedEffect
        context.getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
        navController.navigate("completion/${completed.totalCount}/${completed.durationSeconds}") {
            popUpTo(Screen.Exercise.pattern) { inclusive = true }
            launchSingleTop = true
        }
    }

    val requestStop = {
        resumeOnDismiss = running
        if (running) viewModel.pause()
        showStop = true
    }
    BackHandler(enabled = state is SessionState.Preparing, onBack = viewModel::cancelPreparation)
    BackHandler(enabled = (running || paused) && !showStop, onBack = requestStop)
    if (showStop) {
        val dismiss = {
            showStop = false
            if (resumeOnDismiss) viewModel.resume()
        }
        ModalBottomSheet(
            onDismissRequest = dismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                Text(stringResource(R.string.exercise_stop_dialog_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.exercise_stop_dialog_body), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(dismiss, Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp)) {
                        Text(stringResource(R.string.exercise_stop_dialog_cancel), textAlign = TextAlign.Center)
                    }
                    Button(
                        onClick = {
                            showStop = false
                            viewModel.stop()
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text(stringResource(R.string.exercise_stop_dialog_confirm), textAlign = TextAlign.Center) }
                }
            }
        }
    }

    AnimatedContent(
        targetState = state,
        modifier = Modifier.fillMaxSize(),
        contentKey = { session ->
            when (session) {
                SessionState.Idle -> ExerciseScene.Preview
                is SessionState.Preparing -> ExerciseScene.Preparation
                is SessionState.Running, is SessionState.Paused -> ExerciseScene.Training
                else -> ExerciseScene.Saving
            }
        },
        transitionSpec = {
            (fadeIn(tween(220, delayMillis = 35)) +
                scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.97f))
                .togetherWith(fadeOut(tween(125)))
        },
        label = "exercise scene"
    ) { session ->
        when (session) {
            SessionState.Idle -> SessionPreview(config, viewModel::start)
            is SessionState.Preparing -> PreparationScreen(session.seconds, viewModel::cancelPreparation)
            is SessionState.Running -> FocusSession(
                session.phase, session.currentCount, viewModel.sessionConfig.totalKegels,
                elapsed, session.timing, null, viewModel::pause, requestStop
            )
            is SessionState.Paused -> FocusSession(
                session.phase, session.currentCount, viewModel.sessionConfig.totalKegels,
                elapsed, null, session.progress, viewModel::resume, requestStop
            )
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

private enum class ExerciseScene { Preview, Preparation, Training, Saving }

@Composable
private fun SessionPreview(config: ExerciseConfig, onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StudioHeading(stringResource(R.string.training_title))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = StudioBlue,
            contentColor = StudioInk
        ) {
            Column(
                Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhaseIllustration(Phase.RELAX, Modifier.fillMaxWidth().height(220.dp))
                Text(stringResource(R.string.exercise_relax), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.training_relax_hint), color = StudioInk, textAlign = TextAlign.Center)
            }
        }
        Text(
            stringResource(R.string.home_session_summary, config.totalKegels, config.durationSeconds / 60, config.durationSeconds % 60),
            style = MaterialTheme.typography.titleMedium
        )
        Button(onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
            Text(stringResource(R.string.exercise_start))
        }
    }
}

@Composable
private fun FocusSession(
    phase: Phase,
    count: Int,
    total: Int,
    elapsed: Long,
    timing: PhaseTiming?,
    pausedProgress: Float?,
    onToggle: () -> Unit,
    onEnd: () -> Unit
) {
    val relaxed = phase == Phase.RELAX
    val paused = pausedProgress != null
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(if (elapsed == 0L && !paused) R.string.training_started else R.string.training_title),
            modifier = Modifier.align(Alignment.Start),
            color = StudioInk,
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TrainingMetric(
                stringResource(R.string.completion_kegels),
                stringResource(R.string.session_count_fmt, count, total),
                Modifier.weight(1f)
            )
            TrainingMetric(
                stringResource(R.string.training_elapsed),
                "%02d:%02d".format(elapsed / 60, elapsed % 60),
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { if (total > 0) count.toFloat() / total else 0f },
            modifier = Modifier.fillMaxWidth(),
            color = StudioGreen,
            trackColor = Color.White.copy(alpha = 0.56f)
        )
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(252.dp)) {
                    PhaseIllustration(
                        phase = phase,
                        modifier = Modifier.matchParentSize(),
                        timing = timing,
                        pausedProgress = pausedProgress,
                        firstRelax = relaxed && count == 0
                    )
                    if (paused) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.68f)
                        ) {
                            Text(
                                stringResource(R.string.exercise_paused),
                                Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                color = StudioInk
                            )
                        }
                    }
                }
                Text(
                    stringResource(if (relaxed) R.string.exercise_relax else R.string.exercise_contract),
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    color = StudioInk
                )
                Text(
                    stringResource(if (relaxed) R.string.training_relax_hint else R.string.training_contract_hint),
                    textAlign = TextAlign.Center,
                    color = StudioInk
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onEnd,
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioInk)
            ) { Text(stringResource(R.string.exercise_stop)) }
            Button(
                onClick = onToggle,
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioInk, contentColor = Color.White)
            ) { Text(stringResource(if (paused) R.string.exercise_resume else R.string.exercise_pause)) }
        }
    }
}

@Composable
private fun PreparationScreen(seconds: Int, onCancel: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        ) {
            Text(stringResource(R.string.training_get_ready), color = StudioInk, style = MaterialTheme.typography.displaySmall)
            PhaseIllustration(Phase.RELAX, Modifier.fillMaxWidth().height(230.dp))
            Text(seconds.toString(), color = StudioInk, style = MaterialTheme.typography.displayMedium)
            Text(stringResource(R.string.training_prepare_relax), color = StudioInk, style = MaterialTheme.typography.titleLarge)
        }
        OutlinedButton(
            onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioInk)
        ) { Text(stringResource(android.R.string.cancel)) }
    }
}

@Composable
private fun TrainingMetric(label: String, value: String, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = Color.White.copy(alpha = 0.67f), contentColor = StudioInk) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}
