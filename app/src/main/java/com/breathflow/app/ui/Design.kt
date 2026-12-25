package com.breathflow.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.breathflow.app.PhaseType
import com.breathflow.app.Technique
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * "Night Sky, Living Light" — the BreathFlow design system (locked reel-type
 * graphics: starry stage, glowing pattern trace, outline lungs filling with
 * light). Starry near-black indigo, glass surfaces, gold / lavender / sky
 * phase colours, and one sunset gradient for every primary action.
 *
 * Accessibility notes (v1.6): every interactive element carries a content
 * description and role; toggles and pills expose their state; text on
 * coloured tiles sits on a darkened scrim so contrast stays at or above
 * WCAG AA 4.5:1; touch targets are at least 48dp.
 */
object Night {
    val Bg = Color(0xFF07060F)
    val BgTop = Color(0xFF1B1450)
    val Ink = Color(0xFF241A3E)            // dark text on bright gradients
    val TextHi = Color(0xFFF4F1FF)
    val TextMid = Color(0xFFC7C1E8)
    val TextLow = Color(0xFF9D97C4)
    val Gold = Color(0xFFF5B544)
    val GoldLight = Color(0xFFFFD98A)
    val Lavender = Color(0xFFC9A0F5)
    val LavenderLight = Color(0xFFE3CCFF)
    val Sky = Color(0xFF8FA3FF)
    val SkyDeep = Color(0xFF6E8FE8)
    val GlassFill = Color(0x14FFFFFF)
    val GlassFillHi = Color(0x1FFFFFFF)
    val GlassBorder = Color(0x2EFFFFFF)
    val Sunset = listOf(Color(0xFFFFB03A), Color(0xFFFF7E5F), Color(0xFFE86A92))
    val SunsetBrush: Brush
        get() = Brush.horizontalGradient(Sunset)
}

/** The colour a breath phase glows in: gold in, lavender hold, sky out. */
fun phaseColor(type: PhaseType): Color = when (type) {
    PhaseType.INHALE, PhaseType.SIP -> Night.Gold
    PhaseType.HOLD_FULL, PhaseType.HOLD_EMPTY -> Night.Lavender
    PhaseType.EXHALE, PhaseType.HUM -> Night.Sky
    PhaseType.OBSERVE -> Night.LavenderLight
}

/** Drawn glyphs for medallions and navigation — no emoji, no icon font. */
enum class Glyph {
    SQUARE, MOON, WAVE, TIDE, DROP, RING, INFINITY, LEAF, SUN, LOTUS, DIAMOND, BELL, SPIRAL,
    HOME, COMPASS, JOURNEY, PERSON, PLAY, PAUSE, CHECK, CHEVRON, CLOSE, BACK
}

/** Per-technique colour identity: a gradient pair + a drawn glyph. */
data class Identity(
    val colorA: Color,
    val colorB: Color,
    val glyph: Glyph,
    val intent: String,      // Sleep / Energy / Focus / Calm
    val intentWord: String,  // the small-caps word on tiles: "Slow down", "Reset"…
    val tagline: String
)

private val identities = mapOf(
    "box" to Identity(Color(0xFFF7C948), Color(0xFFF08C3A), Glyph.SQUARE, "Focus", "Steady", "Four equal sides to steady the mind"),
    "478" to Identity(Color(0xFF8E7CF0), Color(0xFF5B4BC4), Glyph.MOON, "Sleep", "Wind down", "A slow 4 · 7 · 8 rhythm for winding down"),
    "sigh" to Identity(Color(0xFF3EC6B8), Color(0xFF2E7FA8), Glyph.WAVE, "Calm", "Reset", "One double inhale, one long release"),
    "sip" to Identity(Color(0xFF5B8DEF), Color(0xFF3A4BC0), Glyph.DROP, "Sleep", "Slow down", "Three small sips, then drift off"),
    "resonance" to Identity(Color(0xFFB07CF0), Color(0xFF7C4BC4), Glyph.RING, "Calm", "Balance", "A slow, even pace — 5.5 breaths a minute"),
    "equal" to Identity(Color(0xFF9DB4F5), Color(0xFF6E7FE0), Glyph.INFINITY, "Focus", "Even out", "In and out, exactly the same length"),
    "pursed" to Identity(Color(0xFF7CD4A8), Color(0xFF3E9E8F), Glyph.LEAF, "Calm", "Ease", "A slow, gentle exhale through pursed lips"),
    "belly" to Identity(Color(0xFFF5A65B), Color(0xFFE86A92), Glyph.SUN, "Calm", "Ground", "Deep into the belly, not the chest"),
    "anapana" to Identity(Color(0xFFD9BFFF), Color(0xFF9D7CF0), Glyph.LOTUS, "Focus", "Observe", "Watch the natural breath, change nothing"),
    "nadi" to Identity(Color(0xFFC9A0F5), Color(0xFF7C6CE0), Glyph.DIAMOND, "Focus", "Alternate", "Left and right, in balance"),
    "bhramari" to Identity(Color(0xFFF2C14E), Color(0xFFD97C4B), Glyph.BELL, "Calm", "Hum", "A low bee hum that quietens the mind"),
    "ujjayi" to Identity(Color(0xFF6EC3DF), Color(0xFF4B7CC4), Glyph.TIDE, "Energy", "Ocean", "The soft sound of the sea, in and out"),
    "kapalabhati" to Identity(Color(0xFFF08C3A), Color(0xFFE85D75), Glyph.SPIRAL, "Energy", "Ignite", "Skull-shining strokes that wake you up")
)

fun identityOf(technique: Technique): Identity =
    identities[technique.id] ?: Identity(Night.Gold, Night.Lavender, Glyph.RING, "Calm", "Breathe", "")

val intentOrder = listOf("Sleep", "Energy", "Focus", "Calm")

fun techniquesForIntent(intent: String): List<Technique> =
    com.breathflow.app.allTechniques.filter { identityOf(it).intent == intent }

/** Compact pattern text for chips, e.g. "4 · 4 · 4 · 4" or "In 4 · Out 6". */
fun patternChip(technique: Technique): String {
    technique.patternLabel?.let { return it }
    return technique.steps.joinToString(" · ") { step ->
        val secs = if (step.millis % 1000L == 0L) "${step.millis / 1000}" else "${step.millis / 1000.0}"
        when (step.type) {
            PhaseType.INHALE -> "In $secs"
            PhaseType.SIP -> "Sip $secs"
            PhaseType.EXHALE -> "Out $secs"
            PhaseType.HOLD_FULL, PhaseType.HOLD_EMPTY -> "Hold $secs"
            PhaseType.OBSERVE -> "Observe"
            PhaseType.HUM -> "Hum $secs"
        }
    }
}

/** Rough session length for the meta chips: "About 2 min" / "Open-ended". */
fun durationLabel(technique: Technique): String {
    val cycleMs = technique.steps.sumOf { it.millis }
    return if (technique.cycles > 0) {
        val mins = (cycleMs * technique.cycles) / 60000.0
        if (mins < 1.0) "Under a minute" else "About ${Math.round(mins).toInt()} min"
    } else "Open-ended"
}

/** Slow ambient clock (0..1 every 60 s) shared by stars and idle drift. */
@Composable
fun rememberAmbient(): Float {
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
    return ambient
}

// Two fixed star layers: far (small, dim) and near (bigger, twinkling).
private val farStars: List<Triple<Float, Float, Float>> = run {
    val rng = Random(7)
    List(70) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()) }
}
private val nearStars: List<Triple<Float, Float, Float>> = run {
    val rng = Random(21)
    List(26) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()) }
}

/** The full-bleed night sky: indigo depth, a faint nebula, two star layers. */
@Composable
fun StarfieldBackground(modifier: Modifier = Modifier, ambient: Float) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Night.BgTop, Night.Bg, Color(0xFF05040D)),
                startY = 0f, endY = h
            )
        )
        // Faint nebula, top right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6E5BD0).copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.10f), radius = w * 0.75f
            ),
            radius = w * 0.75f, center = Offset(w * 0.85f, h * 0.10f)
        )
        // Second nebula breath, bottom left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2E7FA8).copy(alpha = 0.10f), Color.Transparent),
                center = Offset(w * 0.08f, h * 0.92f), radius = w * 0.7f
            ),
            radius = w * 0.7f, center = Offset(w * 0.08f, h * 0.92f)
        )
        farStars.forEach { (sx, sy, seed) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.16f + seed * 0.22f),
                radius = (0.6f + seed * 0.9f).dp.toPx(),
                center = Offset(sx * w, sy * h)
            )
        }
        nearStars.forEach { (sx, sy, seed) ->
            val twinkle = 0.25f + 0.65f * abs(sin(ambient * 2f * PI.toFloat() * (1.5f + seed) + seed * 20f))
            drawCircle(
                color = Color.White.copy(alpha = twinkle),
                radius = (1.1f + seed * 1.5f).dp.toPx(),
                center = Offset(sx * w, sy * h)
            )
        }
    }
}

/** Glass surface: translucent fill, a light border, generous corners. */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.verticalGradient(listOf(Night.GlassFillHi, Night.GlassFill))
            )
            .border(1.dp, Night.GlassBorder, RoundedCornerShape(corner))
    ) { content() }
}

/** The one primary action style: a sunset-gradient pill with dark text. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null
) {
    Row(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(50))
            .background(Night.SunsetBrush)
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (glyph != null) {
            GlyphCanvas(glyph, Night.Ink, Modifier.size(18.dp))
            Box(Modifier.size(10.dp))
        }
        Text(
            text = text,
            color = Night.Ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Quiet secondary action: glass outline pill. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(50))
            .background(Night.GlassFill)
            .border(1.dp, Night.GlassBorder, RoundedCornerShape(50))
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(text = text, color = Night.TextHi, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Centres [content] in a width-capped column on large screens (tablets,
 * foldables, landscape phones) and lets it fill narrow phones. Width caps
 * follow the Material window-size breakpoints: 600dp and 840dp.
 */
@Composable
fun AdaptiveContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cap = when {
            maxWidth >= 840.dp -> 720.dp
            maxWidth >= 600.dp -> 640.dp
            else -> maxWidth
        }
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(modifier = Modifier.widthIn(max = cap).fillMaxSize()) { content() }
        }
    }
}

/** Blends [color] toward the night background so white text on it passes AA. */
fun scrimmed(color: Color, fraction: Float = 0.52f): Color {
    fun mix(a: Float, b: Float) = a + (b - a) * fraction
    return Color(
        red = mix(color.red, Night.Bg.red),
        green = mix(color.green, Night.Bg.green),
        blue = mix(color.blue, Night.Bg.blue),
        alpha = 1f
    )
}

/** Small round glass icon button (back, close, pause…). 48dp+ touch target. */
@Composable
fun RoundIconButton(
    glyph: Glyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Night.TextHi,
    size: Dp = 48.dp,
    contentDescription: String
) {
    val target = if (size < 48.dp) 48.dp else size
    Box(
        modifier = modifier
            .size(target)
            .clip(CircleShape)
            .background(Night.GlassFill)
            .border(1.dp, Night.GlassBorder, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        GlyphCanvas(glyph, tint, Modifier.size(target * 0.42f))
    }
}

/**
 * Segmented pill row — the only option-picker style in the app.
 * Selected = sunset gradient with dark text; the rest are glass.
 */
@Composable
fun <T> SegmentedPills(
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSel = value == selectedValue
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (isSel) Modifier.background(Night.SunsetBrush)
                        else Modifier.background(Night.GlassFill)
                            .border(1.dp, Night.GlassBorder, RoundedCornerShape(50))
                    )
                    .semantics {
                        selected = isSel
                        contentDescription = label
                        stateDescription = if (isSel) "Selected" else "Not selected"
                    }
                    .clickable(role = Role.RadioButton) { onSelect(value) }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSel) Night.Ink else Night.TextMid,
                    fontSize = 15.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Gradient toggle — replaces the stock Switch everywhere. The visible track
 * stays 54×32dp; the touch target is a full 64×48dp and the on/off state is
 * exposed to accessibility services.
 */
@Composable
fun GradientToggle(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String
) {
    val knob by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(220),
        label = "toggleKnob"
    )
    Box(
        modifier = modifier
            .sizeIn(minWidth = 64.dp, minHeight = 48.dp)
            .semantics {
                this.contentDescription = contentDescription
                toggleableState = ToggleableState(checked)
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable(role = Role.Switch) { onChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 32.dp)
                .clip(RoundedCornerShape(50))
                .then(
                    if (checked) Modifier.background(Night.SunsetBrush)
                    else Modifier.background(Color(0xFF3A3660))
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(start = (4 + 18 * knob).dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/** A gradient medallion with a drawn glyph — every technique's face. */
@Composable
fun Medallion(
    identity: Identity,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    glyphTint: Color = Night.Ink
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(identity.colorA, identity.colorB),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        GlyphCanvas(identity.glyph, glyphTint, Modifier.size(size * 0.46f))
    }
}

/** Draws one of the app's glyphs in a square canvas. */
@Composable
fun GlyphCanvas(glyph: Glyph, tint: Color, modifier: Modifier = Modifier) {
    val pathColor = tint
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val sw = (w * 0.085f).coerceAtLeast(1.6f)
        fun strokePath(path: Path, width: Float = sw) =
            drawPath(path, color = pathColor, style = Stroke(width = width, cap = StrokeCap.Round))
        when (glyph) {
            Glyph.SQUARE -> drawRect(
                color = pathColor,
                topLeft = Offset(cx - w * 0.26f, cy - h * 0.26f),
                size = Size(w * 0.52f, h * 0.52f),
                style = Stroke(width = sw)
            )
            Glyph.MOON -> {
                val p = Path().apply {
                    moveTo(cx + w * 0.22f, cy - h * 0.30f)
                    cubicTo(cx - w * 0.28f, cy - h * 0.18f, cx - w * 0.28f, cy + h * 0.18f, cx + w * 0.22f, cy + h * 0.30f)
                    cubicTo(cx + w * 0.02f, cy + h * 0.10f, cx + w * 0.02f, cy - h * 0.10f, cx + w * 0.22f, cy - h * 0.30f)
                    close()
                }
                drawPath(p, brush = Brush.linearGradient(listOf(pathColor, pathColor)))
            }
            Glyph.WAVE, Glyph.TIDE -> {
                val lines = if (glyph == Glyph.TIDE) listOf(-0.14f, 0.14f) else listOf(0f)
                lines.forEach { yo ->
                    val p = Path().apply {
                        moveTo(w * 0.10f, cy + h * yo)
                        cubicTo(w * 0.32f, cy + h * (yo - 0.30f), w * 0.45f, cy + h * (yo + 0.30f), w * 0.62f, cy + h * yo)
                        cubicTo(w * 0.72f, cy + h * (yo - 0.18f), w * 0.82f, cy + h * (yo + 0.18f), w * 0.92f, cy + h * yo)
                    }
                    strokePath(p)
                }
            }
            Glyph.DROP -> {
                val p = Path().apply {
                    moveTo(cx, cy - h * 0.32f)
                    cubicTo(cx + w * 0.26f, cy + h * 0.02f, cx + w * 0.20f, cy + h * 0.30f, cx, cy + h * 0.30f)
                    cubicTo(cx - w * 0.20f, cy + h * 0.30f, cx - w * 0.26f, cy + h * 0.02f, cx, cy - h * 0.32f)
                    close()
                }
                strokePath(p)
            }
            Glyph.RING -> drawCircle(color = pathColor, radius = w * 0.27f, style = Stroke(width = sw))
            Glyph.INFINITY -> {
                val p = Path().apply {
                    moveTo(cx, cy)
                    cubicTo(cx - w * 0.05f, cy - h * 0.28f, cx - w * 0.38f, cy - h * 0.28f, cx - w * 0.38f, cy)
                    cubicTo(cx - w * 0.38f, cy + h * 0.28f, cx - w * 0.05f, cy + h * 0.28f, cx, cy)
                    cubicTo(cx + w * 0.05f, cy - h * 0.28f, cx + w * 0.38f, cy - h * 0.28f, cx + w * 0.38f, cy)
                    cubicTo(cx + w * 0.38f, cy + h * 0.28f, cx + w * 0.05f, cy + h * 0.28f, cx, cy)
                }
                strokePath(p)
            }
            Glyph.LEAF -> {
                val p = Path().apply {
                    moveTo(cx - w * 0.26f, cy + h * 0.26f)
                    cubicTo(cx - w * 0.28f, cy - h * 0.10f, cx + w * 0.05f, cy - h * 0.28f, cx + w * 0.28f, cy - h * 0.28f)
                    cubicTo(cx + w * 0.28f, cy + h * 0.05f, cx - w * 0.05f, cy + h * 0.28f, cx - w * 0.26f, cy + h * 0.26f)
                    close()
                }
                strokePath(p)
                drawLine(pathColor, Offset(cx - w * 0.18f, cy + h * 0.18f), Offset(cx + w * 0.16f, cy - h * 0.16f), sw * 0.7f, StrokeCap.Round)
            }
            Glyph.SUN -> {
                drawCircle(color = pathColor, radius = w * 0.15f, style = Stroke(width = sw))
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    drawLine(
                        pathColor,
                        Offset(cx + (cos(a) * w * 0.24f).toFloat(), cy + (sin(a) * h * 0.24f).toFloat()),
                        Offset(cx + (cos(a) * w * 0.34f).toFloat(), cy + (sin(a) * h * 0.34f).toFloat()),
                        sw, StrokeCap.Round
                    )
                }
            }
            Glyph.LOTUS -> {
                val center = Path().apply {
                    moveTo(cx, cy + h * 0.24f)
                    cubicTo(cx - w * 0.13f, cy + h * 0.02f, cx - w * 0.10f, cy - h * 0.18f, cx, cy - h * 0.30f)
                    cubicTo(cx + w * 0.10f, cy - h * 0.18f, cx + w * 0.13f, cy + h * 0.02f, cx, cy + h * 0.24f)
                    close()
                }
                strokePath(center)
                listOf(-1f, 1f).forEach { s ->
                    val side = Path().apply {
                        moveTo(cx + s * w * 0.06f, cy + h * 0.24f)
                        cubicTo(cx + s * w * 0.30f, cy + h * 0.14f, cx + s * w * 0.34f, cy - h * 0.04f, cx + s * w * 0.36f, cy - h * 0.16f)
                        cubicTo(cx + s * w * 0.18f, cy - h * 0.10f, cx + s * w * 0.08f, cy + h * 0.04f, cx + s * w * 0.06f, cy + h * 0.24f)
                        close()
                    }
                    strokePath(side)
                }
            }
            Glyph.DIAMOND -> {
                val p = Path().apply {
                    moveTo(cx, cy - h * 0.30f)
                    lineTo(cx + w * 0.24f, cy)
                    lineTo(cx, cy + h * 0.30f)
                    lineTo(cx - w * 0.24f, cy)
                    close()
                }
                strokePath(p)
            }
            Glyph.BELL -> {
                val p = Path().apply {
                    moveTo(cx - w * 0.22f, cy + h * 0.14f)
                    cubicTo(cx - w * 0.22f, cy - h * 0.16f, cx - w * 0.10f, cy - h * 0.26f, cx, cy - h * 0.26f)
                    cubicTo(cx + w * 0.10f, cy - h * 0.26f, cx + w * 0.22f, cy - h * 0.16f, cx + w * 0.22f, cy + h * 0.14f)
                    lineTo(cx - w * 0.22f, cy + h * 0.14f)
                }
                strokePath(p)
                drawLine(pathColor, Offset(cx - w * 0.28f, cy + h * 0.14f), Offset(cx + w * 0.28f, cy + h * 0.14f), sw, StrokeCap.Round)
                drawCircle(color = pathColor, radius = w * 0.05f, center = Offset(cx, cy + h * 0.26f))
            }
            Glyph.SPIRAL -> {
                val p = Path()
                var first = true
                var t = 0f
                while (t <= 4.4f * PI.toFloat()) {
                    val r = w * 0.015f + t * w * 0.020f
                    val x = cx + (cos(t.toDouble()) * r).toFloat()
                    val y = cy + (sin(t.toDouble()) * r).toFloat()
                    if (first) { p.moveTo(x, y); first = false } else p.lineTo(x, y)
                    t += 0.15f
                }
                strokePath(p)
            }
            Glyph.HOME -> {
                val p = Path().apply {
                    moveTo(cx - w * 0.28f, cy + h * 0.02f)
                    lineTo(cx, cy - h * 0.28f)
                    lineTo(cx + w * 0.28f, cy + h * 0.02f)
                }
                strokePath(p)
                val body = Path().apply {
                    moveTo(cx - w * 0.19f, cy - h * 0.06f)
                    lineTo(cx - w * 0.19f, cy + h * 0.26f)
                    lineTo(cx + w * 0.19f, cy + h * 0.26f)
                    lineTo(cx + w * 0.19f, cy - h * 0.06f)
                }
                strokePath(body)
            }
            Glyph.COMPASS -> {
                drawCircle(color = pathColor, radius = w * 0.30f, style = Stroke(width = sw))
                val needle = Path().apply {
                    moveTo(cx, cy - h * 0.20f)
                    lineTo(cx + w * 0.08f, cy)
                    lineTo(cx, cy + h * 0.20f)
                    lineTo(cx - w * 0.08f, cy)
                    close()
                }
                drawPath(needle, brush = Brush.linearGradient(listOf(pathColor, pathColor)))
            }
            Glyph.JOURNEY -> {
                drawCircle(color = pathColor, radius = w * 0.055f, center = Offset(cx - w * 0.24f, cy + h * 0.22f))
                drawCircle(color = pathColor, radius = w * 0.055f, center = Offset(cx + w * 0.02f, cy - h * 0.02f))
                drawCircle(color = pathColor, radius = w * 0.09f, center = Offset(cx + w * 0.25f, cy - h * 0.24f), style = Stroke(width = sw))
                val p = Path().apply {
                    moveTo(cx - w * 0.24f, cy + h * 0.22f)
                    cubicTo(cx - w * 0.05f, cy + h * 0.28f, cx - w * 0.12f, cy - h * 0.10f, cx + w * 0.02f, cy - h * 0.02f)
                    cubicTo(cx + w * 0.12f, cy + h * 0.05f, cx + w * 0.12f, cy - h * 0.16f, cx + w * 0.25f, cy - h * 0.24f)
                }
                strokePath(p, sw * 0.7f)
            }
            Glyph.PERSON -> {
                drawCircle(color = pathColor, radius = w * 0.13f, center = Offset(cx, cy - h * 0.13f), style = Stroke(width = sw))
                val p = Path().apply {
                    moveTo(cx - w * 0.24f, cy + h * 0.30f)
                    cubicTo(cx - w * 0.22f, cy + h * 0.06f, cx + w * 0.22f, cy + h * 0.06f, cx + w * 0.24f, cy + h * 0.30f)
                }
                strokePath(p)
            }
            Glyph.PLAY -> {
                val p = Path().apply {
                    moveTo(cx - w * 0.16f, cy - h * 0.24f)
                    lineTo(cx + w * 0.22f, cy)
                    lineTo(cx - w * 0.16f, cy + h * 0.24f)
                    close()
                }
                drawPath(p, brush = Brush.linearGradient(listOf(pathColor, pathColor)))
            }
            Glyph.PAUSE -> {
                drawLine(pathColor, Offset(cx - w * 0.11f, cy - h * 0.22f), Offset(cx - w * 0.11f, cy + h * 0.22f), sw * 1.5f, StrokeCap.Round)
                drawLine(pathColor, Offset(cx + w * 0.11f, cy - h * 0.22f), Offset(cx + w * 0.11f, cy + h * 0.22f), sw * 1.5f, StrokeCap.Round)
            }
            Glyph.CHECK -> {
                val p = Path().apply {
                    moveTo(cx - w * 0.24f, cy + h * 0.02f)
                    lineTo(cx - w * 0.07f, cy + h * 0.20f)
                    lineTo(cx + w * 0.26f, cy - h * 0.20f)
                }
                strokePath(p)
            }
            Glyph.CHEVRON -> {
                val p = Path().apply {
                    moveTo(cx - w * 0.10f, cy - h * 0.22f)
                    lineTo(cx + w * 0.14f, cy)
                    lineTo(cx - w * 0.10f, cy + h * 0.22f)
                }
                strokePath(p)
            }
            Glyph.BACK -> {
                val p = Path().apply {
                    moveTo(cx + w * 0.10f, cy - h * 0.22f)
                    lineTo(cx - w * 0.14f, cy)
                    lineTo(cx + w * 0.10f, cy + h * 0.22f)
                }
                strokePath(p)
            }
            Glyph.CLOSE -> {
                drawLine(pathColor, Offset(cx - w * 0.18f, cy - h * 0.18f), Offset(cx + w * 0.18f, cy + h * 0.18f), sw, StrokeCap.Round)
                drawLine(pathColor, Offset(cx + w * 0.18f, cy - h * 0.18f), Offset(cx - w * 0.18f, cy + h * 0.18f), sw, StrokeCap.Round)
            }
        }
    }
}

/** Remembered so composables can share one random-free star/particle field. */
@Composable
fun rememberSeededRandom(seed: Int): Random = remember(seed) { Random(seed) }

/**
 * Skeleton placeholder with the same fixed height as a technique row, shown
 * while a debounced search settles — content swaps in without layout shift.
 * Static (no shimmer) so it stays calm and respects reduce-motion by design.
 */
@Composable
fun SkeletonRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .semantics { contentDescription = "Loading practices" }
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Night.GlassFill)
                .border(1.dp, Night.GlassBorder, CircleShape)
        )
        Box(Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Night.GlassFill)
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Night.GlassFill)
            )
        }
    }
}
