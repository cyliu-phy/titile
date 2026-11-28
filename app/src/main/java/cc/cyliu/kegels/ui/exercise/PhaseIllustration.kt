package cc.cyliu.kegels.ui.exercise

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cc.cyliu.kegels.R
import cc.cyliu.kegels.ui.components.StudioInk

@Composable
fun PhaseIllustration(
    phase: Phase,
    modifier: Modifier = Modifier,
    timing: PhaseTiming? = null,
    pausedProgress: Float? = null,
    firstRelax: Boolean = false
) {
    val relaxed = phase == Phase.RELAX
    val currentProgress = remember(phase, timing, pausedProgress) {
        mutableFloatStateOf(pausedProgress ?: timing?.progressAt(SystemClock.elapsedRealtime()) ?: 1f)
    }
    LaunchedEffect(timing) {
        if (timing == null) return@LaunchedEffect
        while (currentProgress.floatValue < 1f) {
            withFrameNanos {
                currentProgress.floatValue = timing.progressAt(SystemClock.elapsedRealtime())
            }
        }
    }
    // A finished phase rests briefly at its target size before the next cue.
    val openness: (Float) -> Float = { progress ->
        val eased = FastOutSlowInEasing.transform((progress / 0.78f).coerceAtMost(1f))
        when {
            pausedProgress == null && timing == null -> if (relaxed) 1f else 0f
            relaxed && firstRelax -> 1f
            relaxed -> eased
            else -> 1f - eased
        }
    }

    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val progress = currentProgress.floatValue
            val expansion = openness(if (motionScale == 0f) 1f else progress)
            val outerRadius = size.minDimension * 0.48f
            drawCircle(Color.White.copy(alpha = 0.45f), radius = outerRadius * (0.56f + 0.44f * expansion))

            if (timing != null || pausedProgress != null) {
                val strokeWidth = 3.dp.toPx()
                val trackRadius = outerRadius - strokeWidth / 2
                val offset = Offset(center.x - trackRadius, center.y - trackRadius)
                val bounds = Size(trackRadius * 2, trackRadius * 2)
                drawCircle(StudioInk.copy(alpha = 0.15f), trackRadius, style = Stroke(strokeWidth))
                drawArc(
                    color = StudioInk.copy(alpha = 0.70f),
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    topLeft = offset,
                    size = bounds,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            painterResource(R.drawable.ic_training_bloom),
            contentDescription = null,
            tint = StudioInk,
            modifier = Modifier.size(minOf(maxWidth, maxHeight) * 0.97f).graphicsLayer {
                val expansion = openness(if (motionScale == 0f) 1f else currentProgress.floatValue)
                scaleX = 0.33f + 0.67f * expansion
                scaleY = scaleX
                rotationZ = 12f - 24f * expansion
            }
        )
    }
}
