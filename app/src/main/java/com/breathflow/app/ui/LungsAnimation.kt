package com.breathflow.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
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
fun boundaryLevels(steps: List<Step>): List<Float> {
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

/** The fill colours the lungs take in a phase: gold light in, lavender hold, sky out. */
private fun fillColorsFor(phase: PhaseType): Pair<Color, Color> = when (phase) {
    PhaseType.INHALE, PhaseType.SIP -> Color(0xFFF7CE7B) to Color(0xFFD9A8E8)
    PhaseType.HOLD_FULL, PhaseType.HOLD_EMPTY -> Color(0xFFE9DCFF) to Color(0xFF93A8F5)
    PhaseType.EXHALE, PhaseType.HUM -> Color(0xFFAFC2F5) to Color(0xFFC9A0F5)
    PhaseType.OBSERVE -> Color(0xFFE3CCFF) to Color(0xFF9D97E0)
}

// Rising light particles for the inhale; stillness dots for the hold.
private data class Particle(val seed: Float, val xOff: Float, val speed: Float, val size: Float)

private val particles: List<Particle> = run {
    val rng = Random(11)
    List(16) { Particle(rng.nextFloat(), rng.nextFloat() * 2f - 1f, 0.7f + rng.nextFloat() * 0.6f, 1.4f + rng.nextFloat() * 2.2f) }
}
private val stillDots: List<Float> = run {
    val rng = Random(5)
    List(6) { rng.nextFloat() }
}

/**
 * Draws just the lungs — gradient light fill, breathing halo, fine gold
 * outline, trachea — inside whatever box it is given. Shared by the hero
 * card, the detail header and the session stage.
 *
 * [fill] is the breath level 0..1; [fillTop]/[fillBottom] are the gradient.
 */
@Composable
fun LungsArt(
    fill: Float,
    fillTop: Color,
    fillBottom: Color,
    modifier: Modifier = Modifier,
    haloColor: Color = Night.Lavender
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val top = h * 0.14f
        val bottom = h * 0.92f
        val inner = cx - w * 0.045f
        val outer = cx - w * 0.34f

        // Halo that breathes with the fill
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(haloColor.copy(alpha = 0.14f + 0.16f * fill), Color.Transparent),
                center = Offset(cx, (top + bottom) / 2f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(cx, (top + bottom) / 2f)
        )

        val fillTopY = bottom - (bottom - top) * fill.coerceIn(0f, 1f)
        listOf(false, true).forEach { mirror ->
            val lobe = lobePath(cx, top, bottom, inner, outer, mirror)
            clipPath(lobe) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(fillTop, fillBottom),
                        startY = top, endY = bottom
                    ),
                    topLeft = Offset(0f, fillTopY),
                    size = Size(w, bottom - fillTopY)
                )
            }
            drawPath(
                path = lobe,
                color = Night.GoldLight.copy(alpha = 0.9f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Trachea and bronchi
        val trachea = Color(0xFFE9DCFF).copy(alpha = 0.9f)
        drawLine(trachea, Offset(cx, h * 0.015f), Offset(cx, top + (bottom - top) * 0.07f), 5.dp.toPx(), StrokeCap.Round)
        drawLine(trachea, Offset(cx, top + (bottom - top) * 0.07f), Offset(cx - w * 0.075f, top + (bottom - top) * 0.24f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(trachea, Offset(cx, top + (bottom - top) * 0.07f), Offset(cx + w * 0.075f, top + (bottom - top) * 0.24f), 3.dp.toPx(), StrokeCap.Round)
    }
}

/**
 * Exercise visual v2 — the session stage's heart.
 *
 * A glowing progress ring (its colour follows the phase) wraps the redrawn
 * gradient lungs; a halo breathes with the fill, gold particles rise on the
 * inhale, and stillness dots rest on the ring during a hold. Drawn inside a
 * squarish box; the caller overlays the countdown numeral.
 */
@Composable
fun BreathVisual(
    technique: Technique,
    state: BreathState,
    ambient: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    numeral: String? = null
) {
    val steps = technique.steps
    val levels = remember(technique.id) { boundaryLevels(steps) }

    val phase = if (state.running || state.finished) state.phase else PhaseType.INHALE
    val (targetTop, targetBottom) = fillColorsFor(phase)
    val fillTop by animateColorAsState(targetTop, tween(700), label = "fillTop")
    val fillBottom by animateColorAsState(targetBottom, tween(700), label = "fillBottom")
    val phaseCol by animateColorAsState(phaseColor(phase), tween(700), label = "phaseCol")

    // Current breath level: interpolate inside the active step; idle = gentle wave.
    val fill: Float = if (state.running && steps.isNotEmpty()) {
        val idx = state.stepIndex.coerceIn(0, steps.lastIndex)
        if (steps[idx].type == PhaseType.OBSERVE) {
            // Observation: the lungs drift with a natural, unforced rhythm.
            0.5f - 0.18f * cos(ambient * 2f * PI.toFloat() * 11f)
        } else {
            val before = levels[idx]
            val after = levels[idx + 1]
            before + (after - before) * state.phaseProgress
        }
    } else {
        0.46f - 0.10f * cos(ambient * 2f * PI.toFloat() * 6f)
    }

    val ringProgress = when {
        state.finished -> 1f
        state.sessionProgress > 0f -> state.sessionProgress
        state.running -> state.phaseProgress
        else -> 0f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val ringR = w * 0.415f

        // Progress ring: faint track, then the glowing phase-coloured arc
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )
        if (ringProgress > 0.003f) {
            drawArc(
                color = phaseCol.copy(alpha = 0.35f),
                startAngle = -90f,
                sweepAngle = 360f * ringProgress,
                useCenter = false,
                topLeft = Offset(cx - ringR, cy - ringR),
                size = Size(ringR * 2, ringR * 2),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = phaseCol,
                startAngle = -90f,
                sweepAngle = 360f * ringProgress,
                useCenter = false,
                topLeft = Offset(cx - ringR, cy - ringR),
                size = Size(ringR * 2, ringR * 2),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Stillness dots resting on the ring while holding
        if (state.running && (phase == PhaseType.HOLD_FULL || phase == PhaseType.HOLD_EMPTY) && !reduceMotion) {
            stillDots.forEachIndexed { i, seed ->
                val angle = (seed * 360f + i * 47f) * PI.toFloat() / 180f
                val pulse = 0.35f + 0.4f * abs(sin(ambient * 2f * PI.toFloat() * 3f + seed * 9f))
                drawCircle(
                    color = Night.LavenderLight.copy(alpha = pulse),
                    radius = (2f + seed * 2.4f).dp.toPx(),
                    center = Offset(cx + cos(angle) * ringR, cy + sin(angle) * ringR)
                )
            }
        }

        // The lungs, drawn inside the ring: halo, gradient fill, fine outline
        val top = cy - ringR * 0.82f
        val bottom = cy + ringR * 0.30f
        val inner = cx - w * 0.030f
        val outer = cx - w * 0.215f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(phaseCol.copy(alpha = 0.13f + 0.15f * fill), Color.Transparent),
                center = Offset(cx, (top + bottom) / 2f),
                radius = ringR * 0.95f
            ),
            radius = ringR * 0.95f,
            center = Offset(cx, (top + bottom) / 2f)
        )
        val fillTopY = bottom - (bottom - top) * fill.coerceIn(0f, 1f)
        listOf(false, true).forEach { mirror ->
            val lobe = lobePath(cx, top, bottom, inner, outer, mirror)
            clipPath(lobe) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(fillTop, fillBottom),
                        startY = top, endY = bottom
                    ),
                    topLeft = Offset(0f, fillTopY),
                    size = Size(w, bottom - fillTopY)
                )
                // Liquid light: a soft bright band sweeping slowly across the fill
                val bandCenter = w * ((ambient * 3f) % 1.4f - 0.2f)
                val bandHalf = w * 0.175f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        start = Offset(bandCenter - bandHalf, 0f),
                        end = Offset(bandCenter + bandHalf, 0f)
                    ),
                    topLeft = Offset(0f, fillTopY),
                    size = Size(w, bottom - fillTopY)
                )
            }
            drawPath(
                path = lobe,
                color = Night.GoldLight.copy(alpha = 0.9f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        // Trachea and bronchi
        val trachea = Color(0xFFE9DCFF).copy(alpha = 0.9f)
        drawLine(trachea, Offset(cx, cy - ringR * 1.04f), Offset(cx, top + (bottom - top) * 0.07f), 5.dp.toPx(), StrokeCap.Round)
        drawLine(trachea, Offset(cx, top + (bottom - top) * 0.07f), Offset(cx - w * 0.05f, top + (bottom - top) * 0.24f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(trachea, Offset(cx, top + (bottom - top) * 0.07f), Offset(cx + w * 0.05f, top + (bottom - top) * 0.24f), 3.dp.toPx(), StrokeCap.Round)

        // Rising light particles on the inhale
        if (state.running && (phase == PhaseType.INHALE || phase == PhaseType.SIP) && !reduceMotion) {
            particles.forEach { p ->
                val frac = (state.phaseProgress * p.speed + p.seed * 0.55f) % 1f
                val px = cx + p.xOff * w * 0.13f
                val py = bottom - frac * (bottom - top) * 1.05f
                val alpha = (1f - frac) * 0.75f
                drawCircle(
                    color = Night.GoldLight.copy(alpha = alpha),
                    radius = p.size.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // Falling light motes on the exhale — drifting down and outward
        if (state.running && (phase == PhaseType.EXHALE || phase == PhaseType.HUM) && !reduceMotion) {
            particles.take(12).forEach { p ->
                val frac = (state.phaseProgress * p.speed + p.seed * 0.55f) % 1f
                val px = cx + p.xOff * w * (0.05f + 0.17f * frac)
                val py = top + frac * (bottom - top) * 1.05f
                val alpha = (1f - frac) * 0.7f
                drawCircle(
                    color = Night.Sky.copy(alpha = alpha),
                    radius = p.size.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // The countdown numeral: large, thin, resting under the lungs
        if (numeral != null) {
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(235, 244, 241, 255)
                    textSize = ringR * 0.42f
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.create(
                        android.graphics.Typeface.SERIF, android.graphics.Typeface.NORMAL
                    )
                    isAntiAlias = true
                }
                drawText(numeral, cx, cy + ringR * 0.78f, paint)
            }
        }
    }
}

/**
 * The reel's signature: the breath pattern drawn as a glowing trace.
 *
 * A scrolling window of the last 14 seconds — gold rising on the inhale,
 * lavender resting on the hold, sky falling on the exhale — each segment
 * stroked twice (a wide, faint glow pass under a fine bright line), with a
 * comet head burning at "now". While no session runs it plays a slow
 * demonstration of the pattern on the shared ambient clock.
 */
@Composable
fun BreathTrace(
    technique: Technique,
    state: BreathState,
    paceFactor: Float,
    ambient: Float,
    modifier: Modifier = Modifier
) {
    val steps = technique.steps
    if (steps.isEmpty()) return
    val levels = remember(technique.id) { boundaryLevels(steps) }
    // Effective step durations (seconds) at this pace, their start offsets
    // within the cycle, and the whole cycle's length.
    val (effDur, stepStarts, cycleSeconds) = remember(technique.id, paceFactor) {
        val durations = steps.map { (it.millis * paceFactor / 1000f).coerceAtLeast(0.05f) }
        val starts = ArrayList<Float>(durations.size)
        var acc = 0f
        for (d in durations) {
            starts.add(acc)
            acc += d
        }
        Triple(durations, starts, acc.coerceAtLeast(0.1f))
    }

    /** Breath level and active phase at a moment inside the repeating cycle. */
    fun levelAt(timeInCycle: Float): Pair<Float, PhaseType> {
        val t = ((timeInCycle % cycleSeconds) + cycleSeconds) % cycleSeconds
        var idx = steps.lastIndex
        for (i in steps.indices) {
            if (t < stepStarts[i] + effDur[i]) {
                idx = i
                break
            }
        }
        val step = steps[idx]
        if (step.type == PhaseType.OBSERVE) {
            // Observation drifts on a natural rhythm, not a ramp.
            val local = t - stepStarts[idx]
            return (0.5f - 0.18f * cos(local * 2f * PI.toFloat() / 5.5f)) to step.type
        }
        val frac = ((t - stepStarts[idx]) / effDur[idx]).coerceIn(0f, 1f)
        val before = levels[idx]
        val after = levels[idx + 1]
        return (before + (after - before) * frac) to step.type
    }

    // "Now", in seconds along the endlessly repeating pattern.
    val now: Float = if (state.running) {
        val idx = state.stepIndex.coerceIn(0, steps.lastIndex)
        (state.cycle - 1).coerceAtLeast(0) * cycleSeconds +
            stepStarts[idx] + state.phaseProgress * effDur[idx]
    } else {
        ambient * cycleSeconds * 2f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = h * 0.16f
        val samples = 90
        val window = 14f
        val pts = ArrayList<Pair<Offset, PhaseType>>(samples + 1)
        for (i in 0..samples) {
            val t = now - window + window * i / samples
            val (level, type) = levelAt(t)
            pts.add(
                Offset(
                    x = w * i / samples,
                    y = h - padY - level.coerceIn(0f, 1f) * (h - 2f * padY)
                ) to type
            )
        }
        // Segmented stroke: glow pass first, then the fine line, coloured per phase.
        for (i in 0 until samples) {
            drawLine(
                color = phaseColor(pts[i + 1].second).copy(alpha = 0.18f),
                start = pts[i].first,
                end = pts[i + 1].first,
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        for (i in 0 until samples) {
            drawLine(
                color = phaseColor(pts[i + 1].second),
                start = pts[i].first,
                end = pts[i + 1].first,
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Comet head at "now": a bright core inside a soft halo.
        val head = pts.last().first
        val headCol = phaseColor(pts.last().second)
        drawCircle(color = headCol.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = head)
        drawCircle(color = headCol, radius = 4.dp.toPx(), center = head)
    }
}
