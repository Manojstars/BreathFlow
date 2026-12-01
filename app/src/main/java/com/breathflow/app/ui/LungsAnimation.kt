package com.breathflow.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.breathflow.app.BreathState
import com.breathflow.app.PhaseType
import com.breathflow.app.Step
import com.breathflow.app.Technique
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Fixed starfield: x, y, and a per-star seed for twinkling.
private val stars: List<Triple<Float, Float, Float>> = run {
    val rng = Random(3)
    List(56) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()) }
}

/** Breath level (0 = empty, 1 = full) reached at the END of a step, given the level before it. */
private fun levelAfter(step: Step, levelBefore: Float, sipShare: Float): Float {
    // Fast strokes (Kapalabhati, under a second): shallow oscillation around
    // half-full — the breath never fully empties or fills between strokes.
    if (step.millis < 1000L) {
        return when (step.type) {
            PhaseType.EXHALE -> (levelBefore - 0.25f).coerceAtLeast(0.35f)
            PhaseType.INHALE -> (levelBefore + 0.25f).coerceAtMost(0.65f)
            else -> levelBefore
        }
    }
    return when (step.type) {
        PhaseType.INHALE -> 1f
        // Each sip fills an equal share of the lungs, so the sips in a cycle
        // together reach full (2 sips for the sigh, 3 for sip breathing).
        PhaseType.SIP -> (levelBefore + sipShare).coerceAtMost(1f)
        PhaseType.EXHALE, PhaseType.HUM -> 0f
        PhaseType.HOLD_FULL, PhaseType.HOLD_EMPTY -> levelBefore
        PhaseType.OBSERVE -> 0.5f
    }
}

/** Breath level at every step boundary of a technique, starting from empty. */
private fun boundaryLevels(steps: List<Step>): List<Float> {
    val sipCount = steps.count { it.type == PhaseType.SIP }.coerceAtLeast(1)
    val sipShare = 1f / sipCount
    val levels = mutableListOf(0f)
    var level = 0f
    for (step in steps) {
        level = levelAfter(step, level, sipShare)
        levels.add(level)
    }
    return levels
}

/** One smooth lung lobe. [mirror] flips it for the right lung. */
private fun lobePath(
    cx: Float,
    top: Float,
    bottom: Float,
    innerX: Float,
    outerX: Float,
    mirror: Boolean
): Path {
    fun m(x: Float) = if (mirror) 2 * cx - x else x
    val h = bottom - top
    val path = Path()
    path.moveTo(m(innerX), top)
    path.cubicTo(
        m(outerX + (innerX - outerX) * 0.1f), top - h * 0.04f,
        m(outerX), top + h * 0.18f,
        m(outerX), top + h * 0.55f
    )
    path.cubicTo(
        m(outerX), bottom - h * 0.02f,
        m(outerX + (innerX - outerX) * 0.4f), bottom,
        m(innerX - (innerX - outerX) * 0.15f), bottom
    )
    path.cubicTo(
        m(innerX), bottom - h * 0.1f,
        m(innerX), top + h * 0.4f,
        m(innerX), top
    )
    path.close()
    return path
}

/**
 * The breathing stage, styled after short guided-breathwork reels:
 * a glowing trace of the technique's real pattern across the top (steps up on
 * inhales and sips, flat on holds, one long slide down on the exhale) with a
 * travelling light, over lungs drawn as an outline that fills with light to
 * the current breath level, on a starry near-black sky.
 *
 * Title, pattern subtitle and the synced instruction line are drawn by the
 * caller as overlays, so this canvas stays purely graphical.
 */
@Composable
fun LungsAnimation(
    technique: Technique,
    state: BreathState,
    modifier: Modifier = Modifier
) {
    // Slow ambient clock (0..1 every 60 s) for the stars and gentle drift.
    val transition = rememberInfiniteTransition(label = "ambient")
    val ambient by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient"
    )

    val gold = Color(0xFFF2B84B)
    val goldLight = Color(0xFFFFD98A)
    val lavender = Color(0xFFC9A0F5)
    val slideBlue = Color(0xFF8FA3FF)

    val steps = technique.steps
    val levels = boundaryLevels(steps)
    val totalMs = steps.sumOf { it.millis }.coerceAtLeast(1L)

    // Current breath level: interpolate inside the active step; idle = gentle wave.
    val fill: Float
    val dotStep: Int
    val dotProgress: Float
    if (state.running && steps.isNotEmpty()) {
        val idx = state.stepIndex.coerceIn(0, steps.lastIndex)
        val before = levels[idx]
        val after = levels[idx + 1]
        fill = if (steps[idx].type == PhaseType.OBSERVE) {
            // Observation mode: the lungs drift with a natural, unforced
            // breath rhythm (~5.5 s per breath) — never a counted pattern.
            0.5f - 0.18f * cos(ambient * 2f * PI.toFloat() * 11f)
        } else {
            before + (after - before) * state.phaseProgress
        }
        dotStep = idx
        dotProgress = state.phaseProgress
    } else {
        fill = 0.42f - 0.10f * cos(ambient * 2f * PI.toFloat() * 6f)
        dotStep = 0
        dotProgress = 0f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // 1. Background: near-black indigo glow
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF241D5E), Color(0xFF07060F)),
                center = Offset(cx, h * 0.32f),
                radius = h * 0.9f
            )
        )

        // 2. Starfield, gently twinkling
        stars.forEach { (sx, sy, seed) ->
            val twinkle = 0.15f + 0.6f * abs(sin(ambient * 2f * PI.toFloat() * (2f + seed) + seed * 12f))
            drawCircle(
                color = Color.White.copy(alpha = twinkle),
                radius = (0.8f + seed * 1.6f).dp.toPx(),
                center = Offset(sx * w, sy * h)
            )
        }

        // 3. The pattern trace, in the band under the title overlay.
        //    x is proportional to each step's duration, y is the breath level.
        val traceLeft = w * 0.08f
        val traceRight = w * 0.92f
        val traceTop = h * 0.20f
        val traceBottom = h * 0.36f
        fun tracePoint(stepBoundary: Int, level: Float): Offset {
            val elapsed = steps.take(stepBoundary).sumOf { it.millis }
            val x = traceLeft + (traceRight - traceLeft) * (elapsed.toFloat() / totalMs)
            val y = traceBottom - (traceBottom - traceTop) * level
            return Offset(x, y)
        }
        if (steps.isNotEmpty()) {
            // Glow pass
            for (i in steps.indices) {
                val a = tracePoint(i, levels[i])
                val b = tracePoint(i + 1, levels[i + 1])
                val falling = levels[i + 1] < levels[i] - 0.01f
                val col = if (falling) slideBlue else gold
                drawLine(
                    color = col.copy(alpha = 0.20f),
                    start = a, end = b,
                    strokeWidth = 13.dp.toPx(), cap = StrokeCap.Round
                )
                drawLine(
                    color = if (falling) slideBlue else goldLight,
                    start = a, end = b,
                    strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round
                )
            }
            // Travelling light on the trace
            val a = tracePoint(dotStep, levels.getOrElse(dotStep) { 0f })
            val b = tracePoint(dotStep + 1, levels.getOrElse(dotStep + 1) { 0f })
            val dot = Offset(
                a.x + (b.x - a.x) * dotProgress,
                a.y + (b.y - a.y) * dotProgress
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(gold.copy(alpha = 0.75f), gold.copy(alpha = 0.15f), Color.Transparent),
                    center = dot, radius = 56.dp.toPx()
                ),
                radius = 56.dp.toPx(), center = dot
            )
            drawCircle(color = Color(0xFFFFF4D6), radius = 6.dp.toPx(), center = dot)
        }

        // 4. Lungs: outline that fills with light up to the breath level.
        val top = h * 0.46f
        val bottom = h * 0.86f
        val inner = cx - w * 0.035f
        val outer = cx - w * 0.26f

        // Soft halo behind the lungs, breathing with the fill
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lavender.copy(alpha = 0.20f + 0.15f * fill), Color.Transparent),
                center = Offset(cx, (top + bottom) / 2f),
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = Offset(cx, (top + bottom) / 2f)
        )

        val fillTop = bottom - (bottom - top) * fill.coerceIn(0f, 1f)
        listOf(false, true).forEach { mirror ->
            val lobe = lobePath(cx, top, bottom, inner, outer, mirror)
            // Light fill, clipped to the lobe and rising to the breath level
            clipPath(lobe) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(goldLight, lavender),
                        startY = fillTop,
                        endY = bottom
                    ),
                    topLeft = Offset(0f, fillTop),
                    size = androidx.compose.ui.geometry.Size(w, bottom - fillTop)
                )
            }
            // The outline itself
            drawPath(
                path = lobe,
                color = goldLight.copy(alpha = 0.85f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Trachea and bronchi
        val trachea = Color(0xFFE6D2FF).copy(alpha = 0.85f)
        drawLine(
            color = trachea,
            start = Offset(cx, h * 0.38f),
            end = Offset(cx, top + (bottom - top) * 0.06f),
            strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round
        )
        drawLine(
            color = trachea,
            start = Offset(cx, top + (bottom - top) * 0.06f),
            end = Offset(cx - w * 0.06f, top + (bottom - top) * 0.22f),
            strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round
        )
        drawLine(
            color = trachea,
            start = Offset(cx, top + (bottom - top) * 0.06f),
            end = Offset(cx + w * 0.06f, top + (bottom - top) * 0.22f),
            strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round
        )

        // Baseline under the lungs, like the reel's ground line
        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(w * 0.14f, bottom + 10.dp.toPx()),
            end = Offset(w * 0.86f, bottom + 10.dp.toPx()),
            strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round
        )
    }
}
