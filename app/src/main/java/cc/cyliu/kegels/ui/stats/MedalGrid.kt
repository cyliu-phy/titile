package cc.cyliu.kegels.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.cyliu.kegels.R
import cc.cyliu.kegels.data.model.MILESTONE_THRESHOLDS
import cc.cyliu.kegels.ui.components.StudioInk

private val medalTitles = mapOf(
    100 to R.string.medal_starter,
    500 to R.string.medal_motivated,
    1_000 to R.string.medal_consistent,
    2_000 to R.string.medal_dedicated,
    5_000 to R.string.medal_expert,
    10_000 to R.string.medal_master,
    20_000 to R.string.medal_champion,
    50_000 to R.string.medal_legend,
    100_000 to R.string.medal_immortal
)

fun formatThreshold(count: Int): String = if (count >= 1_000) "${count / 1_000}K" else "$count"

fun medalNameRes(threshold: Int): Int = medalTitles[threshold] ?: R.string.medal_starter

@Composable
fun MedalGrid(unlockedThresholds: Set<Int>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        MILESTONE_THRESHOLDS.forEachIndexed { index, threshold ->
            val unlocked = threshold in unlockedThresholds
            val accent = ChartColors[index % ChartColors.size]
            val foreground = if (unlocked) StudioInk else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (unlocked) accent else MaterialTheme.colorScheme.surface,
                contentColor = foreground
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        Modifier.size(46.dp), shape = CircleShape,
                        color = if (unlocked) Color.White.copy(alpha = 0.50f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(formatThreshold(threshold), style = MaterialTheme.typography.labelMedium, color = foreground)
                        }
                    }
                    Text(stringResource(medalNameRes(threshold)), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (unlocked) {
                        Icon(Icons.Filled.Check, stringResource(R.string.stats_unlocked), modifier = Modifier.size(20.dp))
                    } else {
                        Text(stringResource(R.string.stats_locked), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun MedalBadge(threshold: Int, unlocked: Boolean, size: Dp = 64.dp) {
    val index = MILESTONE_THRESHOLDS.indexOf(threshold).coerceAtLeast(0)
    val color = if (unlocked) ChartColors[index % ChartColors.size] else MaterialTheme.colorScheme.surfaceVariant
    val ink = if (unlocked) StudioInk else MaterialTheme.colorScheme.onSurface
    Box(Modifier.size(size).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(formatThreshold(threshold), style = MaterialTheme.typography.headlineMedium, color = ink)
    }
}
