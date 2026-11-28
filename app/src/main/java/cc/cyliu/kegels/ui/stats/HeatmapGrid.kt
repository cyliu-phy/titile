package cc.cyliu.kegels.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cc.cyliu.kegels.R
import cc.cyliu.kegels.ui.components.StudioBlue
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioPink
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun HeatmapGrid(dailyTotals: Map<String, Int>, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val oldestDay = today.minusDays(90)
    val currentMonth = YearMonth.from(today)
    var monthOffset by rememberSaveable { mutableStateOf(0L) }
    var selectedDate by rememberSaveable { mutableStateOf(today.toString()) }
    val month = currentMonth.plusMonths(monthOffset)
    val leading = month.atDay(1).dayOfWeek.value - 1
    val weeks = (leading + month.lengthOfMonth() + 6) / 7
    val maxCount = dailyTotals.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val selected = LocalDate.parse(selectedDate)
    val dateFormat = DateTimeFormatter.ofPattern("MMM d")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = {
                    monthOffset--
                    selectedDate = month.minusMonths(1).atEndOfMonth().toString()
                },
                enabled = month > YearMonth.from(oldestDay)
            ) { Text(stringResource(R.string.stats_previous_month)) }
            Text(month.format(DateTimeFormatter.ofPattern("MMM yyyy")), style = MaterialTheme.typography.labelLarge)
            TextButton(
                onClick = {
                    monthOffset++
                    selectedDate = minOf(month.plusMonths(1).atEndOfMonth(), today).toString()
                },
                enabled = monthOffset < 0
            ) { Text(stringResource(R.string.stats_next_month)) }
        }
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { weekday ->
                Text(
                    weekday.getDisplayName(TextStyle.NARROW_STANDALONE, java.util.Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        repeat(weeks) { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(7) { column ->
                    val day = week * 7 + column - leading + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (day in 1..month.lengthOfMonth()) {
                            val date = month.atDay(day)
                            val available = date in oldestDay..today
                            val count = dailyTotals[date.toString()] ?: 0
                            val intensity = count.toFloat() / maxCount
                            val color = when {
                                !available || count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                intensity < 0.34f -> StudioBlue
                                intensity < 0.67f -> StudioGreen
                                else -> StudioPink
                            }
                            val ink = when {
                                count > 0 -> StudioInk
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val description = stringResource(R.string.stats_day_count, date.format(dateFormat), count)
                            Surface(
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape)
                                    .selectable(selected = date == selected, enabled = available, role = Role.Button) {
                                        selectedDate = date.toString()
                                    }
                                    .semantics { contentDescription = description },
                                shape = CircleShape,
                                color = color,
                                contentColor = ink,
                                border = if (date == selected) BorderStroke(2.dp, ink) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(day.toString(), style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.stats_day_count, selected.format(dateFormat), dailyTotals[selectedDate] ?: 0),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
