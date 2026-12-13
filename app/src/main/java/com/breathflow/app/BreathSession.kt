package com.breathflow.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** How fast the practice runs. Scales every phase duration. */
enum class Pace(val label: String, val factor: Float) {
    SLOW("Gentle", 1.25f),
    NORMAL("Standard", 1f),
    BRISK("Brisk", 0.8f)
}

data class BreathState(
    val running: Boolean = false,
    val finished: Boolean = false,
    val paused: Boolean = false,
    val phase: PhaseType = PhaseType.INHALE,
    val phaseProgress: Float = 0f,   // 0..1 within the current phase
    val stepIndex: Int = 0,          // which step of the technique is active
    val cue: String? = null,         // spoken / displayed instruction for the active step
    val cycle: Int = 0,
    val totalCycles: Int = 0,
    val secondsLeft: Int = 0,        // seconds left in the current phase
    val sessionSecondsLeft: Int? = null,  // null when the session has no time limit
    val elapsedSeconds: Int = 0,     // whole seconds practised so far
    val sessionProgress: Float = 0f  // 0..1 across the whole session (0 = unknown/open)
)

/** Runs a technique's steps on a timer, speaking cues and publishing state for the UI. */
class BreathSession(
    private val scope: CoroutineScope,
    private val voice: CueVoice
) {
    private val _state = MutableStateFlow(BreathState())
    val state: StateFlow<BreathState> = _state.asStateFlow()

    private var job: Job? = null

    @Volatile
    private var pauseRequested = false

    /** @param lengthMinutes 0 = no time limit (runs until its cycles end or the user stops). */
    fun start(technique: Technique, pace: Pace, lengthMinutes: Int) {
        stop()
        pauseRequested = false
        val limitMs = if (lengthMinutes == 0) null else lengthMinutes * 60_000L
        val cycleMs = technique.steps.sumOf { (it.millis * pace.factor).toLong() }.coerceAtLeast(1L)

        job = scope.launch {
            var sessionStart = System.nanoTime()
            var cycle = 0

            voice.chime(end = false)
            _state.value = BreathState(
                running = true,
                totalCycles = technique.cycles,
                sessionSecondsLeft = limitMs?.let { (it / 1000).toInt() }
            )

            session@ while (isActive) {
                if (technique.cycles != 0 && cycle >= technique.cycles) break
                cycle++

                for ((stepIndex, step) in technique.steps.withIndex()) {
                    val durationMs = (step.millis * pace.factor).toLong()
                    var begin = System.nanoTime()

                    voice.phaseStarted(step, durationMs)

                    while (isActive) {
                        // Freeze in place while paused: hold the clocks still.
                        if (pauseRequested) {
                            val frozenAt = System.nanoTime()
                            _state.value = _state.value.copy(paused = true)
                            voice.stopSpeaking()
                            while (isActive && pauseRequested) delay(60)
                            val shift = System.nanoTime() - frozenAt
                            begin += shift
                            sessionStart += shift
                            if (!isActive) break
                            _state.value = _state.value.copy(paused = false)
                        }

                        val now = System.nanoTime()
                        val elapsedMs = (now - begin) / 1_000_000
                        val totalElapsedMs = (now - sessionStart) / 1_000_000

                        if (limitMs != null && totalElapsedMs >= limitMs) break@session

                        val progress = (elapsedMs.toFloat() / durationMs).coerceIn(0f, 1f)
                        val sessionProgress = when {
                            limitMs != null ->
                                (totalElapsedMs.toFloat() / limitMs).coerceIn(0f, 1f)
                            technique.cycles > 0 -> {
                                val doneMs = (cycle - 1).toLong() * cycleMs +
                                    technique.steps.take(stepIndex)
                                        .sumOf { (it.millis * pace.factor).toLong() } +
                                    elapsedMs
                                (doneMs.toFloat() / (cycleMs * technique.cycles)).coerceIn(0f, 1f)
                            }
                            else -> 0f
                        }
                        _state.value = BreathState(
                            running = true,
                            phase = step.type,
                            phaseProgress = progress,
                            stepIndex = stepIndex,
                            cue = step.cue,
                            cycle = cycle,
                            totalCycles = technique.cycles,
                            secondsLeft = ((durationMs - elapsedMs).coerceAtLeast(0) + 999).div(1000).toInt(),
                            sessionSecondsLeft = limitMs?.let {
                                ((it - totalElapsedMs).coerceAtLeast(0) / 1000).toInt()
                            },
                            elapsedSeconds = (totalElapsedMs / 1000).toInt(),
                            sessionProgress = sessionProgress
                        )

                        if (elapsedMs >= durationMs) break
                        // ~30 fps state updates: smooth enough for the lungs
                        // fill, half the wake-ups of a 16 ms loop.
                        delay(33)
                    }
                }
            }

            // Reached here only when the session finished on its own, not when cancelled.
            val totalSeconds = ((System.nanoTime() - sessionStart) / 1_000_000_000L).toInt()
            voice.speak("Session complete")
            voice.chime(end = true)
            _state.value = BreathState(
                running = false,
                finished = true,
                cycle = cycle,
                totalCycles = technique.cycles,
                sessionSecondsLeft = 0,
                elapsedSeconds = totalSeconds,
                sessionProgress = 1f
            )
        }
    }

    fun togglePause() {
        if (_state.value.running) pauseRequested = !pauseRequested
    }

    fun stop() {
        pauseRequested = false
        job?.cancel()
        job = null
        _state.value = BreathState()
    }
}
