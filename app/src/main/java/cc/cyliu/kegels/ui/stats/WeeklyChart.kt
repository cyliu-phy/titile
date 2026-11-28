package cc.cyliu.kegels.ui.stats

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import cc.cyliu.kegels.R
import cc.cyliu.kegels.data.db.DailyTotal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun WeeklyChart(weeklyTotals: List<DailyTotal>, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val totals = weeklyTotals.associate { it.date to it.total }
    val locale = LocalConfiguration.current.locales[0]
    val dayLabel = DateTimeFormatter.ofPattern("d", locale)
    val bars = (6 downTo 0).map { daysAgo ->
        val day = today.minusDays(daysAgo.toLong())
        ChartBar(day.format(dayLabel), totals[day.toString()] ?: 0, ChartColors[(6 - daysAgo) % ChartColors.size])
    }
    if (bars.all { it.value == 0 }) {
        Text(stringResource(R.string.stats_no_data), modifier = modifier, style = MaterialTheme.typography.bodyMedium)
    } else {
        RoundedBarChart(bars, bars.maxOf { it.value }, modifier)
    }
}
