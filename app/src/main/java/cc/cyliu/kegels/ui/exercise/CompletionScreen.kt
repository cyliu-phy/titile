package cc.cyliu.kegels.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cc.cyliu.kegels.R
import cc.cyliu.kegels.Screen
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioYellow
import cc.cyliu.kegels.ui.components.StudioBlue

@Composable
fun CompletionScreen(navController: NavController, totalCount: Int, durationSeconds: Long) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
        ) {
            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                Surface(color = StudioGreen, shape = RoundedCornerShape(34.dp)) {
                    Icon(
                        Icons.Filled.Check, null, tint = StudioInk,
                        modifier = Modifier.padding(16.dp).size(44.dp)
                    )
                }
            }
            Text(
                stringResource(R.string.training_finished),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultMetric(stringResource(R.string.completion_kegels), totalCount.toString(), StudioYellow, Modifier.weight(1f))
                ResultMetric(
                    stringResource(R.string.training_elapsed),
                    "%02d:%02d".format(durationSeconds / 60, durationSeconds % 60),
                    StudioBlue, Modifier.weight(1f)
                )
            }
        }
        Button(
            onClick = {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route)
                    launchSingleTop = true
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StudioInk, contentColor = Color.White)
        ) { Text(stringResource(R.string.completion_done)) }
    }
}

@Composable
private fun ResultMetric(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, color = color, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = StudioInk)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = StudioInk)
        }
    }
}
