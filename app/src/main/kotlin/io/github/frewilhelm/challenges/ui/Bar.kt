package io.github.frewilhelm.challenges.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.State
import io.github.frewilhelm.challenges.core.pace
import io.github.frewilhelm.challenges.core.progress
import io.github.frewilhelm.challenges.core.state
import java.time.LocalDate

/**
 * The progress, with a tick where it should be by now and a ring for each
 * milestone. [background] is the color behind the bar. Everything the bar shows is
 * also written next to it, so screen readers skip it.
 */
@Composable
fun Bar(challenge: Challenge, today: LocalDate, background: Color, modifier: Modifier = Modifier) {
    fun part(amount: Long) = (amount.toFloat() / challenge.target).coerceIn(0f, 1f)

    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(part(challenge.progress), label = "progress")
    val pace = when (challenge.state(today)) {
        State.OnTrack, is State.Ahead, is State.Behind -> challenge.pace(today)?.let(::part)
        else -> null
    }

    Canvas(modifier.fillMaxWidth().height(20.dp)) {
        val thickness = 10.dp.toPx()
        line(colors.secondaryContainer, 0f, size.width, thickness)
        // Starts below the round end of the progress, so that there is no gap
        if (pace != null && pace > progress) {
            val start = (size.width * progress - thickness).coerceAtLeast(0f)
            line(colors.behindOnBar, start, size.width * pace, thickness)
        }
        if (progress > 0) line(colors.primary, 0f, (size.width * progress).coerceAtLeast(thickness), thickness)

        for (milestone in challenge.milestones) {
            val center = Offset(size.width * part(milestone.target), center.y)
            drawCircle(background, 6.dp.toPx(), center)
            drawCircle(colors.onSurface, 5.dp.toPx(), center, style = Stroke(2.5.dp.toPx()))
        }
        if (pace != null) {
            val width = 3.dp.toPx()
            val left = (size.width * pace - width / 2).coerceIn(0f, size.width - width)
            drawRoundRect(colors.onSurface, Offset(left, 0f), Size(width, size.height), CornerRadius(width / 2))
        }
    }
}

private fun DrawScope.line(color: Color, from: Float, to: Float, thickness: Float) = drawRoundRect(
    color = color,
    topLeft = Offset(from, center.y - thickness / 2),
    size = Size(to - from, thickness),
    cornerRadius = CornerRadius(thickness / 2),
)
