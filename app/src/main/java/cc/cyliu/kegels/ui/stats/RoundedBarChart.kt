package cc.cyliu.kegels.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cc.cyliu.kegels.ui.components.StudioBlue
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioPink
import cc.cyliu.kegels.ui.components.StudioYellow

internal val ChartColors = listOf(StudioBlue, StudioPink, StudioGreen, StudioYellow)

internal data class ChartBar(val label: String, val value: Int, val color: Color)

@Composable
internal fun RoundedBarChart(
    bars: List<ChartBar>,
    maximum: Int,
    modifier: Modifier = Modifier
) {
    val track = MaterialTheme.colorScheme.surface
    val capsule = RoundedCornerShape(50)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        bars.forEach { bar ->
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(bar.value.toString(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                Box(
                    Modifier.fillMaxWidth().height(112.dp).background(track, capsule),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (bar.value > 0) {
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight(bar.value.toFloat() / maximum)
                                .background(bar.color, capsule)
                        )
                    }
                }
                Text(bar.label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
    }
}
