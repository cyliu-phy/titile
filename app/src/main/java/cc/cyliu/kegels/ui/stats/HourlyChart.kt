package cc.cyliu.kegels.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cc.cyliu.kegels.R
import cc.cyliu.kegels.ui.components.StudioInk

@Composable
fun HourlyChart(hourlyDistribution: List<Int>, modifier: Modifier = Modifier) {
    val counts = List(24) { hourlyDistribution.getOrElse(it) { 0 } }
    val bestHour = counts.indices.maxByOrNull { counts[it] } ?: 0
    var selectedPeriod by rememberSaveable { mutableIntStateOf(-1) }
    val period = if (selectedPeriod < 0) bestHour / 6 else selectedPeriod
    val firstHour = period * 6
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) { index ->
                val start = index * 6
                val selected = index == period
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    color = if (selected) ChartColors[index] else MaterialTheme.colorScheme.surface,
                    contentColor = if (selected) StudioInk else MaterialTheme.colorScheme.onSurface
                ) {
                    Box(
                        Modifier.selectable(selected = selected, role = Role.Tab) { selectedPeriod = index }
                            .heightIn(min = 48.dp).padding(horizontal = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "%02d–%02d".format(start, start + 5),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        if (counts.all { it == 0 }) {
            Text(stringResource(R.string.stats_no_data), style = MaterialTheme.typography.bodyMedium)
        } else {
            val bars = (firstHour until firstHour + 6).map { hour ->
                ChartBar("%02d:00".format(hour), counts[hour], ChartColors[period])
            }
            RoundedBarChart(bars, counts.max().coerceAtLeast(1), Modifier.fillMaxWidth())
        }
    }
}
