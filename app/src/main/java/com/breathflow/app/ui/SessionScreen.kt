package com.breathflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.breathflow.app.BreathSession
import com.breathflow.app.CueVoice
import com.breathflow.app.Pace
import com.breathflow.app.Prefs
import com.breathflow.app.Technique

private val lengthOptions = listOf(0 to "Open", 5 to "5 min", 10 to "10 min", 15 to "15 min", 20 to "20 min")

private fun mmss(totalSeconds: Int): String = "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)

private fun secondsLabel(millis: Long): String =
    if (millis % 1000L == 0L) "${millis / 1000}s" else "${millis / 1000.0}s"

/** Reel-style pattern line, e.g. "Sip 1s · Sip 1s · Sip 1s · Out 6s". */
private fun patternSubtitle(technique: Technique): String =
    technique.patternLabel ?: technique.steps.joinToString(" · ") { step ->
        val word = when (step.type) {
            com.breathflow.app.PhaseType.INHALE -> "In"
            com.breathflow.app.PhaseType.SIP -> "Sip"
            com.breathflow.app.PhaseType.EXHALE -> "Out"
            com.breathflow.app.PhaseType.HOLD_FULL, com.breathflow.app.PhaseType.HOLD_EMPTY -> "Hold"
            com.breathflow.app.PhaseType.OBSERVE -> "Observe"
            com.breathflow.app.PhaseType.HUM -> "Hum"
        }
        "$word ${secondsLabel(step.millis)}"
    }

@Composable
fun SessionScreen(
    technique: Technique,
    voice: CueVoice,
    prefs: Prefs,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val session = remember(technique.id) { BreathSession(scope, voice) }
    val state by session.state.collectAsState()

    var pace by remember { mutableStateOf(prefs.pace) }
    var lengthMin by remember { mutableStateOf(prefs.lengthMinutes) }
    var voiceOn by remember { mutableStateOf(voice.voiceEnabled) }
    var soundOn by remember { mutableStateOf(voice.soundEnabled) }

    // Stop the timer when leaving this screen.
    DisposableEffect(technique.id) {
        onDispose { session.stop() }
    }

    // When a session completes, the whole screen gives way to the closing
    // screen — a slow crossfade, like the end of a reel.
    AnimatedContent(
        targetState = state.finished,
        transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(400)) },
        label = "sessionOrCompletion"
    ) { finished ->
        if (finished) {
            CompletionScreen(
                technique = technique,
                rounds = state.cycle,
                onHome = {
                    session.stop()
                    onBack()
                },
                onAgain = { session.stop() }
            )
        } else {
            SessionContent(
                technique = technique,
                state = state,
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
                onStartStop = {
                    if (state.running) session.stop() else session.start(technique, pace, lengthMin)
                },
                onBack = {
                    session.stop()
                    onBack()
                }
            )
        }
    }
}

@Composable
private fun SessionContent(
    technique: Technique,
    state: com.breathflow.app.BreathState,
    pace: Pace,
    onPace: (Pace) -> Unit,
    lengthMin: Int,
    onLength: (Int) -> Unit,
    voiceOn: Boolean,
    onVoice: (Boolean) -> Unit,
    soundOn: Boolean,
    onSound: (Boolean) -> Unit,
    onStartStop: () -> Unit,
    onBack: () -> Unit
) {
    val status = when {
        state.running -> state.phase.label
        else -> "Ready"
    }

    val detail = when {
        state.running -> buildString {
            append("${state.secondsLeft}s")
            if (state.totalCycles == 0) {
                append(" · round ${state.cycle}")
            } else {
                append(" · round ${state.cycle} of ${state.totalCycles}")
            }
            state.sessionSecondsLeft?.let { append(" · ${mmss(it)} left") }
        }
        else -> technique.summary
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("← Back", color = MaterialTheme.colorScheme.primary)
            }
        }
        // The stage: reel-style visual with the title at the top of the
        // animation and the synced instruction line at its bottom. It grows
        // smoothly to fill the screen once the options fade away.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .animateContentSize(tween(600))
                .padding(vertical = 8.dp)
                .clip(RoundedCornerShape(28.dp))
                .semantics { contentDescription = "Breathing guide. $status" }
        ) {
            LungsAnimation(
                technique = technique,
                state = state,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = technique.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = patternSubtitle(technique),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // The instruction line crossfades as each phase changes.
                AnimatedContent(
                    targetState = if (state.running) state.cue ?: state.phase.label else "Ready when you are",
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                    label = "cue"
                ) { cueText ->
                    Text(
                        text = cueText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // While a session runs, the options fade away completely — only the
        // breathing visual and one quiet way to end the session remain.
        AnimatedVisibility(
            visible = state.running,
            enter = fadeIn(tween(500)),
            exit = fadeOut(tween(300))
        ) {
            TextButton(onClick = onStartStop) {
                Text(
                    "End session",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        // Controls card: visible while setting up, fades and slides away the
        // moment the session starts.
        AnimatedVisibility(
            visible = !state.running,
            enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 3 },
            exit = fadeOut(tween(450)) + slideOutVertically(tween(450)) { it / 3 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    ChoiceRow(
                        label = "Pace",
                        options = Pace.entries.map { it to it.label },
                        selected = pace,
                        onSelect = onPace
                    )
                    Spacer(Modifier.height(8.dp))
                    ChoiceRow(
                        label = "Length",
                        options = lengthOptions,
                        selected = lengthMin,
                        onSelect = onLength
                    )

                    Spacer(Modifier.height(12.dp))

                    ToggleRow(label = "Voice cues", checked = voiceOn, onChange = onVoice)
                    ToggleRow(label = "Breath sounds & chimes", checked = soundOn, onChange = onSound)

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = onStartStop,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Begin",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    technique.caution?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "⚠ $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** The closing screen shown when a session completes on its own. */
@Composable
private fun CompletionScreen(
    technique: Technique,
    rounds: Int,
    onHome: () -> Unit,
    onAgain: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "🙏", fontSize = 64.sp)
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Namaste 🙏 Thank you for this beautiful experience.",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (rounds > 0) {
                "${technique.name} · $rounds ${if (rounds == 1) "round" else "rounds"} completed"
            } else {
                technique.name
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(40.dp))
        Button(
            onClick = onHome,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text("Back to home", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onAgain) {
            Text("Practise again", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> ChoiceRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, text) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(text) }
            )
        }
    }
}
