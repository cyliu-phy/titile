package cc.cyliu.kegels.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cc.cyliu.kegels.R
import cc.cyliu.kegels.ui.components.StudioBlue
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioHeading
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioPink

@Composable
fun HomeScreen(
    onStartExercise: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenReminders: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val today by viewModel.todayTotal.collectAsStateWithLifecycle()
    val reminder by viewModel.nextReminderTime.collectAsStateWithLifecycle()
    val config by viewModel.exerciseConfig.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudioHeading(stringResource(R.string.home_today_heading))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = StudioGreen,
            contentColor = StudioInk,
            shape = RoundedCornerShape(30.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.home_session_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.home_session_summary, config.totalKegels, config.durationSeconds / 60, config.durationSeconds % 60),
                            color = StudioInk.copy(alpha = 0.78f)
                        )
                    }
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.44f)) {
                        Icon(
                            painterResource(R.drawable.ic_training_bloom),
                            contentDescription = null,
                            tint = StudioInk,
                            modifier = Modifier.padding(15.dp).size(43.dp).rotate(-12f)
                        )
                    }
                }
                Button(
                    onClick = onStartExercise,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text(stringResource(R.string.home_start_exercise)) }
            }
        }
        HomeLink(
            stringResource(R.string.home_today_count), today.toString(), R.drawable.ic_show_chart, StudioPink,
            onClick = onOpenStatistics
        )
        HomeLink(
            stringResource(R.string.home_next_reminder),
            reminder ?: stringResource(R.string.home_no_reminder),
            R.drawable.ic_reminder_bell,
            StudioBlue,
            onClick = onOpenReminders
        )
    }
}

@Composable
private fun HomeLink(label: String, value: String, icon: Int, color: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = color, contentColor = StudioInk) {
        Row(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.49f)) {
                Icon(painterResource(icon), null, tint = StudioInk, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(value, style = MaterialTheme.typography.titleLarge)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, modifier = Modifier.size(20.dp))
        }
    }
}
