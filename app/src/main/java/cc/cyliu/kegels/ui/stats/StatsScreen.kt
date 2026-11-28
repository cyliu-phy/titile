package cc.cyliu.kegels.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cc.cyliu.kegels.R
import cc.cyliu.kegels.ui.components.StudioHeading
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioYellow
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioPink
import cc.cyliu.kegels.ui.components.StudioBlue
import androidx.compose.ui.graphics.Color

@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Congratulation dialog for newly unlocked milestone
    uiState.pendingThreshold?.let { threshold ->
        MilestoneCongratsDialog(
            threshold = threshold,
            onDismiss = { viewModel.acknowledgeMilestone(threshold) }
        )
    }

    var openSection by rememberSaveable { mutableStateOf<StatsSection?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { StudioHeading(stringResource(R.string.stats_heading)) }
        item(key = "overview") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(stringResource(R.string.stats_today), uiState.todayTotal.toString(), StudioYellow, Modifier.weight(1f))
                    StatCard(stringResource(R.string.stats_this_week), uiState.weekTotal.toString(), StudioBlue, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(stringResource(R.string.stats_all_time), uiState.allTimeTotal.toString(), StudioPink, Modifier.weight(1f))
                    StatCard(
                        stringResource(R.string.stats_streak),
                        pluralStringResource(R.plurals.stats_streak_days, uiState.streakDays, uiState.streakDays),
                        StudioGreen, Modifier.weight(1f)
                    )
                }
            }
        }
        StatsSection.entries.forEach { section ->
            item(key = section.name) {
                ExpandableStatsSection(
                    title = stringResource(section.title),
                    accent = ChartColors[section.ordinal],
                    expanded = openSection == section,
                    onToggle = { openSection = if (openSection == section) null else section }
                ) {
                    when (section) {
                        StatsSection.Calendar -> HeatmapGrid(uiState.dailyTotals, Modifier.fillMaxWidth())
                        StatsSection.Weekly -> WeeklyChart(uiState.weeklyTotals, Modifier.fillMaxWidth())
                        StatsSection.Hourly -> HourlyChart(uiState.hourlyDistribution, Modifier.fillMaxWidth())
                        StatsSection.Achievements -> MedalGrid(uiState.unlockedThresholds, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneCongratsDialog(threshold: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.medal_congrats_title),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                MedalBadge(threshold = threshold, unlocked = true, size = 96.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.medal_congrats_body, formatThreshold(threshold)),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(medalNameRes(threshold)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.medal_congrats_ok))
            }
        }
    )
}

private enum class StatsSection(val title: Int) {
    Calendar(R.string.stats_heatmap),
    Weekly(R.string.stats_weekly),
    Hourly(R.string.stats_hourly),
    Achievements(R.string.stats_medals)
}

@Composable
private fun ExpandableStatsSection(
    title: String,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val state = stringResource(if (expanded) R.string.stats_expanded else R.string.stats_collapsed)
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = state }
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(modifier = Modifier.size(14.dp), shape = RoundedCornerShape(50), color = accent) {}
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp).rotate(if (expanded) -90f else 90f)
                )
            }
            AnimatedVisibility(expanded) {
                Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 16.dp)) { content() }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = color) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = StudioInk)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = StudioInk)
        }
    }
}
