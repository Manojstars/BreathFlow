package com.breathflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import android.app.Activity
import android.view.WindowManager
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.breathflow.app.BreathSession
import com.breathflow.app.BreathState
import com.breathflow.app.CueVoice
import com.breathflow.app.Pace
import com.breathflow.app.PhaseType
import com.breathflow.app.Prefs
import com.breathflow.app.Step
import com.breathflow.app.Technique
import com.breathflow.app.WELLNESS_DISCLAIMER
import kotlinx.coroutines.delay

private val lengthOptions = listOf(0 to "Open", 5 to "5 min", 10 to "10 min", 15 to "15 min", 20 to "20 min")

private fun mmss(totalSeconds: Int): String = "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)

private fun secondsText(millis: Long): String =
    if (millis % 1000L == 0L) "${millis / 1000}" else "${millis / 1000.0}"

/** Display word for a phase on pills and the stage: "Inhale", "Hold", "Hum"… */
private fun phaseWord(type: PhaseType): String = when (type) {
    PhaseType.INHALE -> "Inhale"
    PhaseType.SIP -> "Sip"
    PhaseType.EXHALE -> "Exhale"
    PhaseType.HOLD_FULL, PhaseType.HOLD_EMPTY -> "Hold"
    PhaseType.OBSERVE -> "Observe"
    PhaseType.HUM -> "Hum"
}

/** The distinct phases of a technique, in order — one pill each. */
private fun phasePills(technique: Technique): List<Step> {
    val out = mutableListOf<Step>()
    for (step in technique.steps) {
        val last = out.lastOrNull()
        if (last == null || last.type != step.type || last.millis != step.millis) out.add(step)
    }
    return out.take(4)
}

@Composable
fun SessionScreen(
    technique: Technique,
    voice: CueVoice,
    prefs: Prefs,
    autoStart: Boolean,
    reduceMotion: Boolean,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val session = remember(technique.id) { BreathSession(scope, voice) }
    val state by session.state.collectAsState()
    val haptics = LocalHapticFeedback.current

    var pace by remember { mutableStateOf(prefs.pace) }
    var lengthMin by remember { mutableStateOf(prefs.lengthMinutes) }
    var voiceOn by remember { mutableStateOf(voice.voiceEnabled) }
    var soundOn by remember { mutableStateOf(voice.soundEnabled) }
    var hapticsOn by remember { mutableStateOf(prefs.hapticsOn) }
    var started by remember { mutableStateOf(false) }
    var recorded by remember { mutableStateOf(false) }
    // Idempotency key for this practice run: completion and End can both
    // report it, but Prefs stores it exactly once.
    var runId by remember { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    var lastState by remember { mutableStateOf(BreathState()) }

    // One-tap Begin from the Daily Breath hero card.
    LaunchedEffect(autoStart) {
        if (autoStart && !started) {
            started = true
            session.start(technique, pace, lengthMin)
        }
    }

    // Keep the last live state so an early End can still be logged.
    LaunchedEffect(state) {
        if (state.running) lastState = state
    }

    // A gentle tap at each phase change; a soft double-tap at completion.
    LaunchedEffect(state.stepIndex, state.cycle, state.running) {
        if (state.running && hapticsOn && !state.paused) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    LaunchedEffect(state.finished) {
        if (state.finished) {
            if (hapticsOn) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                delay(180)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (!recorded) {
                recorded = true
                prefs.recordSession(technique.id, state.elapsedSeconds, state.cycle, runId)
            }
        }
    }

    DisposableEffect(technique.id) {
        onDispose { session.stop() }
    }

    val screen = when {
        state.finished -> 2
        started -> 1
        else -> 0
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(200)) togetherWith fadeOut(tween(200))
            } else if (targetState > initialState) {
                (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                    (fadeOut(tween(240)) +
                        slideOutHorizontally(tween(240)) { -it / 4 })
            } else {
                fadeIn(tween(600)) togetherWith fadeOut(tween(350))
            }
        },
        label = "detailStageCompletion"
    ) { current ->
        when (current) {
            2 -> CompletionScreen(
                technique = technique,
                rounds = state.cycle,
                seconds = state.elapsedSeconds,
                streak = prefs.streakDays(),
                ambient = rememberAmbient(),
                onHome = {
                    session.stop()
                    onBack()
                },
                onAgain = {
                    recorded = false
                    runId = java.util.UUID.randomUUID().toString()
                    session.stop()
                    started = true
                    session.start(technique, pace, lengthMin)
                }
            )
            1 -> StageContent(
                technique = technique,
                state = state,
                pace = pace,
                ambient = rememberAmbient(),
                reduceMotion = reduceMotion,
                onPauseResume = { session.togglePause() },
                onEnd = {
                    if (lastState.elapsedSeconds >= 30 && !recorded) {
                        recorded = true
                        prefs.recordSession(technique.id, lastState.elapsedSeconds, lastState.cycle, runId)
                    }
                    session.stop()
                    started = false
                }
            )
            else -> DetailContent(
                technique = technique,
                pace = pace,
                onPace = {
                    pace = it
                    prefs.pace = it
                },
                lengthMin = lengthMin,
                onLength = {
                    lengthMin = it
                    prefs.lengthMinutes = it
                },
                voiceOn = voiceOn,
                onVoice = {
                    voiceOn = it
                    voice.voiceEnabled = it
                    prefs.voiceOn = it
                },
                soundOn = soundOn,
                onSound = {
                    soundOn = it
                    voice.soundEnabled = it
                    prefs.soundOn = it
                },
                hapticsOn = hapticsOn,
                onHaptics = {
                    hapticsOn = it
                    prefs.hapticsOn = it
                },
                ambient = rememberAmbient(),
                onBegin = {
                    recorded = false
                    runId = java.util.UUID.randomUUID().toString()
                    started = true
                    session.start(technique, pace, lengthMin)
                },
                onBack = onBack
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Detail: header art, meta chips, the pattern drawn as time, custom options.
// ---------------------------------------------------------------------------

@Composable
private fun DetailContent(
    technique: Technique,
    pace: Pace,
    onPace: (Pace) -> Unit,
    lengthMin: Int,
    onLength: (Int) -> Unit,
    voiceOn: Boolean,
    onVoice: (Boolean) -> Unit,
    soundOn: Boolean,
    onSound: (Boolean) -> Unit,
    hapticsOn: Boolean,
    onHaptics: (Boolean) -> Unit,
    ambient: Float,
    onBegin: () -> Unit,
    onBack: () -> Unit
) {
    val identity = identityOf(technique)
    Box(modifier = Modifier.fillMaxSize()) {
        StarfieldBackground(ambient = ambient)
        AdaptiveContent {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundIconButton(Glyph.BACK, onBack, contentDescription = "Back")
                    Text(
                        text = "TECHNIQUE",
                        style = MaterialTheme.typography.labelLarge,
                        color = Night.TextLow,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    RoundIconButton(
                        glyph = if (soundOn) Glyph.BELL else Glyph.CLOSE,
                        onClick = { onSound(!soundOn) },
                        contentDescription = if (soundOn) "Ambient sound on. Turn off" else "Ambient sound off. Turn on"
                    )
                }
                Spacer(Modifier.height(16.dp))

                // Header art panel: the technique's colours, glowing lungs, name overlaid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 218.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    identity.colorB.copy(alpha = 0.55f),
                                    Color(0xFF141033),
                                    Color(0xFF0B0820)
                                )
                            )
                        )
                        .border(1.dp, Night.GlassBorder, RoundedCornerShape(28.dp))
                ) {
                    LungsArt(
                        fill = 0.52f - 0.07f * kotlin.math.cos(ambient * 2f * Math.PI.toFloat() * 6f),
                        fillTop = Color(0xFFF7CE7B),
                        fillBottom = identity.colorA,
                        haloColor = identity.colorA,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(0.52f)
                            .fillMaxHeight(0.72f)
                            .padding(top = 10.dp)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "FOR ${identity.intent.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Night.Gold
                        )
                        Text(
                            text = technique.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Night.TextHi
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                // Meta chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetaChip(technique.origin)
                    if (technique.cycles > 0) MetaChip("${technique.cycles} cycles")
                    MetaChip(durationLabel(technique))
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = technique.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Night.TextMid
                )

                technique.caution?.let {
                    Spacer(Modifier.height(14.dp))
                    GlassBox(modifier = Modifier.fillMaxWidth(), corner = 18.dp) {
                        Text(
                            text = "Please note — $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = Night.GoldLight,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = WELLNESS_DISCLAIMER,
                    style = MaterialTheme.typography.bodySmall,
                    color = Night.TextLow
                )

                Spacer(Modifier.height(22.dp))
                Text(
                    text = "THE PATTERN",
                    style = MaterialTheme.typography.labelLarge,
                    color = Night.TextLow
                )
                Spacer(Modifier.height(10.dp))
                PatternTimeline(technique)

                Spacer(Modifier.height(22.dp))
                Text(
                    text = "SESSION LENGTH",
                    style = MaterialTheme.typography.labelLarge,
                    color = Night.TextLow
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    SegmentedPills(
                        options = lengthOptions,
                        selectedValue = lengthMin,
                        onSelect = onLength
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = "PACE",
                    style = MaterialTheme.typography.labelLarge,
                    color = Night.TextLow
                )
                Spacer(Modifier.height(10.dp))
                SegmentedPills(
                    options = Pace.entries.map { it to it.label },
                    selectedValue = pace,
                    onSelect = onPace
                )

                Spacer(Modifier.height(20.dp))
                OptionToggleRow(
                    title = "Voice guide",
                    subtitle = "Spoken cues at each phase change",
                    checked = voiceOn,
                    onChange = onVoice
                )
                OptionToggleRow(
                    title = "Ambient sound",
                    subtitle = "Breath sounds and singing-bowl chimes",
                    checked = soundOn,
                    onChange = onSound
                )
                OptionToggleRow(
                    title = "Haptics",
                    subtitle = "A gentle tap as each phase changes",
                    checked = hapticsOn,
                    onChange = onHaptics
                )
                Spacer(Modifier.height(16.dp))
            }

            // Pinned Begin
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GradientButton(
                    text = "Begin session",
                    onClick = onBegin,
                    glyph = Glyph.PLAY,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Options fade away once the session starts",
                    style = MaterialTheme.typography.bodySmall,
                    color = Night.TextLow
                )
            }
        }
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Night.GlassFill)
            .border(1.dp, Night.GlassBorder, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = Night.TextMid)
    }
}

/** The pattern drawn as blocks sized by their seconds, coloured by phase. */
@Composable
private fun PatternTimeline(technique: Technique) {
    val label = technique.patternLabel
    if (label != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(listOf(Night.Gold.copy(alpha = 0.30f), Night.Lavender.copy(alpha = 0.30f), Night.Sky.copy(alpha = 0.30f)))
                )
                .border(1.dp, Night.GlassBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Night.TextHi)
        }
        return
    }
    val total = technique.steps.sumOf { it.millis }.coerceAtLeast(1L)
    // The row weights (small steps get a floor so their labels stay readable);
    // the playhead overlay reads these same proportions to stay in step.
    val weights = technique.steps.map { (it.millis.toFloat() / total).coerceAtLeast(0.14f) }
    val weightSum = weights.sum().coerceAtLeast(0.01f)

    // A light playhead sweeping the pattern on a loop — at most 12 s a pass.
    val sweepSeconds = (total / 1000f).coerceIn(2f, 12f)
    val transition = rememberInfiniteTransition(label = "patternPlayhead")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (sweepSeconds * 1000).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "patternSweep"
    )
    val activeIndex = run {
        var acc = 0f
        var idx = technique.steps.lastIndex
        for (i in weights.indices) {
            if (sweep < (acc + weights[i]) / weightSum) {
                idx = i
                break
            }
            acc += weights[i]
        }
        idx
    }

    val patternDescription = "Breathing pattern: " + technique.steps.joinToString(", ") {
        "${phaseWord(it.type)} ${secondsText(it.millis)} seconds"
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = patternDescription }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            technique.steps.forEachIndexed { index, step ->
                val col = phaseColor(step.type)
                val isActive = index == activeIndex
                Column(
                    modifier = Modifier
                        .weight(weights[index])
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(col.copy(alpha = if (isActive) 0.38f else 0.20f))
                        .border(
                            1.dp,
                            col.copy(alpha = if (isActive) 0.85f else 0.45f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = phaseWord(step.type).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = col,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${secondsText(step.millis)} sec",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Night.TextHi,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        // The playhead itself: a slim light line with a dot at its head.
        Canvas(modifier = Modifier.matchParentSize()) {
            val gap = 6.dp.toPx()
            val avail = size.width - gap * (weights.size - 1).coerceAtLeast(0)
            var x = 0f
            var acc = 0f
            var px = size.width
            for (i in weights.indices) {
                val blockW = weights[i] / weightSum * avail
                val startFrac = acc / weightSum
                val endFrac = (acc + weights[i]) / weightSum
                if (sweep <= endFrac || i == weights.lastIndex) {
                    val local = if (endFrac > startFrac) {
                        ((sweep - startFrac) / (endFrac - startFrac)).coerceIn(0f, 1f)
                    } else 0f
                    px = x + local * blockW
                    break
                }
                x += blockW + gap
                acc += weights[i]
            }
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(px, 3.dp.toPx()),
                end = Offset(px, size.height - 3.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White,
                radius = 3.5.dp.toPx(),
                center = Offset(px, 7.dp.toPx())
            )
        }
    }
}

@Composable
private fun OptionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = Night.TextHi)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = Night.TextLow)
        }
        GradientToggle(checked = checked, onChange = onChange, contentDescription = title)
    }
}

// ---------------------------------------------------------------------------
// Stage: three things only — the visual, a slim progress bar, one pause button.
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageContent(
    technique: Technique,
    state: BreathState,
    pace: Pace,
    ambient: Float,
    reduceMotion: Boolean,
    onPauseResume: () -> Unit,
    onEnd: () -> Unit
) {
    val pills = phasePills(technique)
    val activePill = pills.indexOfFirst { it.type == state.phase }
    val progress = if (state.sessionProgress > 0f) state.sessionProgress else state.phaseProgress
    val context = LocalContext.current

    // Keep the screen awake only while a session stage is on screen.
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StarfieldBackground(ambient = ambient)
        AdaptiveContent {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // The visual is capped by width, height and an absolute
                // ceiling so landscape and tablet layouts never push the
                // controls off-screen; the column also scrolls as a backstop.
                val visualSize = minOf(maxWidth - 40.dp, maxHeight * 0.52f, 520.dp)
                    .coerceAtLeast(180.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoundIconButton(Glyph.CLOSE, onEnd, contentDescription = "End session")
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = technique.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = Night.TextHi,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = when {
                                    state.totalCycles > 0 -> "ROUND ${state.cycle} OF ${state.totalCycles}"
                                    state.cycle > 0 -> "ROUND ${state.cycle}"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Night.TextLow,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.size(48.dp))
                    }
                    Spacer(Modifier.height(14.dp))

                    // Phase pills wrap onto extra lines at large font scales.
                    if (technique.patternLabel == null && pills.size > 1) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pills.forEachIndexed { i, step ->
                                val col = phaseColor(step.type)
                                val isActive = i == activePill && !state.paused
                                val isDone = i < activePill
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isActive) col.copy(alpha = 0.22f) else Night.GlassFill)
                                        .border(
                                            1.dp,
                                            if (isActive) col else Night.GlassBorder,
                                            RoundedCornerShape(50)
                                        )
                                        .semantics {
                                            contentDescription =
                                                "${phaseWord(step.type)}, ${secondsText(step.millis)} seconds"
                                            stateDescription = when {
                                                isActive -> "Current phase"
                                                isDone -> "Completed"
                                                else -> "Upcoming"
                                            }
                                        }
                                        .padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${phaseWord(step.type)} · ${secondsText(step.millis)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isActive) col else Night.TextLow,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (isDone) {
                                        Spacer(Modifier.width(5.dp))
                                        GlyphCanvas(Glyph.CHECK, col, Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    // The visual, resting in a soft glow tinted by the live phase
                    val glowCol by animateColorAsState(
                        targetValue = phaseColor(state.phase),
                        animationSpec = tween(700),
                        label = "stageGlow"
                    )
                    Box(
                        modifier = Modifier
                            .size(visualSize)
                            .semantics {
                                contentDescription = "Breathing guide. ${state.phase.label}" +
                                    if (state.paused) ". Paused" else ". ${state.secondsLeft} seconds left in this phase"
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(glowCol.copy(alpha = 0.13f), Color.Transparent)
                                    )
                                )
                        )
                        BreathVisual(
                            technique = technique,
                            state = state,
                            ambient = ambient,
                            reduceMotion = reduceMotion,
                            numeral = if (state.running && !state.paused) "${state.secondsLeft}" else null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // The reel's signature: the breath pattern as a glowing trace
                    Spacer(Modifier.height(10.dp))
                    BreathTrace(
                        technique = technique,
                        state = state,
                        paceFactor = pace.factor,
                        ambient = ambient,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .semantics {
                                contentDescription =
                                    "Breath pattern trace. Current phase: ${phaseWord(state.phase)}"
                            }
                    )
                    Spacer(Modifier.height(6.dp))

                    // Phase word + cue, announced politely to screen readers
                    AnimatedContent(
                        targetState = if (state.paused) "Paused" else state.phase.label,
                        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(180)) },
                        label = "phaseWord"
                    ) { word ->
                        Text(
                            text = word,
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                            color = Night.TextHi,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                    AnimatedContent(
                        targetState = if (state.paused) "Take your time" else state.cue ?: "",
                        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(180)) },
                        label = "cueLine"
                    ) { cue ->
                        Text(
                            text = cue,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Night.TextMid,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Slim progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.10f))
                            .semantics {
                                contentDescription = "Session progress"
                                progressBarRangeInfo =
                                    ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(Night.SunsetBrush)
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    // One round pause button, time on the left, a quiet End on the right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.sessionSecondsLeft?.let { "${mmss(it)} left" }
                                ?: "${mmss(state.elapsedSeconds)} in",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Night.TextMid,
                            modifier = Modifier.weight(1f)
                        )
                        RoundIconButton(
                            glyph = if (state.paused) Glyph.PLAY else Glyph.PAUSE,
                            onClick = onPauseResume,
                            size = 60.dp,
                            contentDescription = if (state.paused) "Resume session" else "Pause session"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = "End session" }
                                .clickable(role = Role.Button) { onEnd() },
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = "End",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Night.TextMid
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Completion ceremony — on the starry stage, never off it.
// ---------------------------------------------------------------------------

@Composable
private fun CompletionScreen(
    technique: Technique,
    rounds: Int,
    seconds: Int,
    streak: Int,
    ambient: Float,
    onHome: () -> Unit,
    onAgain: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        StarfieldBackground(ambient = ambient)
        // Slow expanding light rings behind the ceremony — gold, lavender, sky
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.30f
            val ringBase = size.minDimension * 0.48f
            val ringCols = listOf(Night.Gold, Night.Lavender, Night.Sky)
            for (i in 0 until 3) {
                val frac = (ambient * 3f + i / 3f) % 1f
                drawCircle(
                    color = ringCols[i].copy(alpha = (1f - frac) * 0.35f),
                    radius = ringBase * frac.coerceAtLeast(0.02f),
                    center = Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }
        }
        AdaptiveContent {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(26.dp))
            Text(
                text = "SESSION COMPLETE",
                style = MaterialTheme.typography.labelLarge,
                color = Night.TextLow
            )
            Spacer(Modifier.height(22.dp))

            // Glowing petal orb with folded hands at its heart
            Box(modifier = Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringR = size.width * 0.47f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Night.Gold.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(cx, cy), radius = ringR
                        ),
                        radius = ringR, center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = ringR,
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
                    )
                    val petalR = ringR * 0.52f
                    for (i in 0 until 6) {
                        val a = i * Math.PI / 3
                        drawCircle(
                            color = Night.Gold.copy(alpha = 0.75f),
                            radius = petalR,
                            center = Offset(
                                cx + (kotlin.math.cos(a) * ringR * 0.42f).toFloat(),
                                cy + (kotlin.math.sin(a) * ringR * 0.42f).toFloat()
                            ),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
                Text(text = "🙏", fontSize = 42.sp)
            }

            Spacer(Modifier.height(6.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics {
                    contentDescription = "Namaste 🙏 Thank you for this beautiful experience."
                }
            ) {
                Text(
                    text = "Namaste 🙏",
                    style = TextStyle(
                        brush = Brush.horizontalGradient(
                            listOf(Night.Gold, Color(0xFFF0A58A), Night.Lavender)
                        ),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 46.sp
                    )
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Thank you for this\nbeautiful experience.",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Normal,
                    color = Night.TextHi,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(26.dp))

            // Session stats in glass
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(value = "$rounds", label = "ROUNDS", modifier = Modifier.weight(1f))
                StatCard(value = mmss(seconds), label = "MINUTES", modifier = Modifier.weight(1f))
                StatCard(value = patternChipShort(technique), label = "PRACTICE", modifier = Modifier.weight(1f))
            }
            if (streak > 0) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(9.dp)) {
                        drawCircle(color = Night.Gold, radius = size.minDimension / 2f)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Day $streak of your streak · see you tomorrow",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Night.GoldLight
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            GradientButton(
                text = "Back to home",
                onClick = onHome,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            GhostButton(
                text = "Practise again",
                onClick = onAgain,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    GlassBox(modifier = modifier, corner = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Night.TextHi
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Night.TextLow
            )
        }
    }
}

/** Short practice tag for the completion stats, e.g. "4-7-8". */
private fun patternChipShort(technique: Technique): String = when (technique.id) {
    "478" -> "4-7-8"
    "box" -> "Box"
    "sigh" -> "Sigh"
    "sip" -> "Sip"
    "resonance" -> "5.5/min"
    "anapana" -> "Anapana"
    "kapalabhati" -> "Kapala"
    else -> technique.name.split(" ").firstOrNull() ?: technique.name
}
