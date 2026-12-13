package com.breathflow.app

/** The kind of breath phase. Drives the animation and the spoken cue. */
enum class PhaseType(val label: String) {
    INHALE("Breathe in"),
    HOLD_FULL("Hold"),
    EXHALE("Breathe out"),
    HOLD_EMPTY("Hold"),
    SIP("Sip in"),
    OBSERVE("Observe"),
    HUM("Hum")
}

/**
 * One phase in a cycle. [cue] is spoken at the start of the phase.
 * Pass cue = null for phases too fast to speak (e.g. Kapalabhati strokes).
 */
data class Step(
    val type: PhaseType,
    val millis: Long,
    val cue: String? = type.label
)

data class Technique(
    val id: String,
    val name: String,
    val origin: String,
    val summary: String,
    val steps: List<Step>,
    val cycles: Int = 0,          // 0 = run until stopped
    val caution: String? = null,
    /** Overrides the auto-generated pattern line when steps don't read well as a list (Anapana, Kapalabhati). */
    val patternLabel: String? = null
)

/** Shared caution for every technique that asks for a breath hold. */
const val HOLD_CAUTION: String =
    "Breath holds are not for everyone. Skip the holds, shorten them, or stop " +
        "if you feel dizzy, light-headed, or uncomfortable. If you are pregnant " +
        "or have high blood pressure, a heart or lung condition, epilepsy, or " +
        "glaucoma, check with your clinician before breath-hold practice. " +
        "Never practise holds while driving or in water."

/** The app-wide wellness disclaimer, shown in the You tab and on technique pages. */
const val WELLNESS_DISCLAIMER: String =
    "BreathFlow is a general wellness app. It does not diagnose, treat, cure, " +
        "or prevent any medical condition and is not a substitute for medical " +
        "advice, diagnosis, or treatment. Breathe gently, never force a breath " +
        "or a hold, and return to normal breathing if you feel dizzy or unwell. " +
        "Seek medical care for concerning symptoms."

/**
 * Timings verified against standard protocols on 2026-12-01 —
 * see TECHNIQUES-RESEARCH.md in the repo for the source for every pattern.
 */
val allTechniques = listOf(
    Technique(
        id = "box",
        name = "Box breathing",
        origin = "Western · used by Navy SEALs and clinicians",
        summary = "Four equal counts: in, hold, out, hold — all through the nose, after one full exhale to empty. Many people use it to steady their focus. About five minutes is a full practice.",
        steps = listOf(
            Step(PhaseType.INHALE, 4000, "Breathe in through your nose"),
            Step(PhaseType.HOLD_FULL, 4000, "Hold — lungs full"),
            Step(PhaseType.EXHALE, 4000, "Breathe out slowly"),
            Step(PhaseType.HOLD_EMPTY, 4000, "Hold — lungs empty")
        ),
        caution = HOLD_CAUTION
    ),
    Technique(
        id = "478",
        name = "4-7-8 relaxing breath",
        origin = "Western · Dr. Andrew Weil",
        summary = "Keep the tip of your tongue behind your upper front teeth throughout. Exhale completely through your mouth with a whoosh, then: inhale quietly through the nose 4, hold 7, whoosh out through the mouth 8. The ratio matters more than the speed. No more than four breaths in a session while you are starting out.",
        steps = listOf(
            Step(PhaseType.INHALE, 4000, "Inhale quietly through your nose"),
            Step(PhaseType.HOLD_FULL, 7000),
            Step(PhaseType.EXHALE, 8000, "Whoosh out through your mouth")
        ),
        cycles = 4,
        caution = HOLD_CAUTION
    ),
    Technique(
        id = "sigh",
        name = "Physiological sigh",
        origin = "Western · cyclic sighing research, 2023",
        summary = "One full inhale through the nose, a second short sip on top, then one long slow exhale through the mouth. One to three sighs can feel calming in the moment; repeated steadily for about five minutes it becomes cyclic sighing, a pattern studied in a 2023 Stanford trial of daily breathwork (Balban et al., Cell Reports Medicine).",
        steps = listOf(
            Step(PhaseType.INHALE, 2000, "Breathe in through your nose"),
            Step(PhaseType.SIP, 1000, "Top up — one short extra sip"),
            Step(PhaseType.EXHALE, 7000, "Long, slow exhale through your mouth")
        )
    ),
    Technique(
        id = "sip",
        name = "Sip breathing (for sleep)",
        origin = "Western · breathwork for sleep",
        summary = "A sleep variant of the physiological sigh: three short sips in through the nose, filling the lungs a little more each time, then one slow exhale for 6. The long exhale helps the mind slow down before sleep.",
        steps = listOf(
            Step(PhaseType.SIP, 1000, "Sip in"),
            Step(PhaseType.SIP, 1000, "Sip again"),
            Step(PhaseType.SIP, 1000, "One more sip"),
            Step(PhaseType.EXHALE, 6000, "Slowly release")
        ),
        cycles = 5
    ),
    Technique(
        id = "resonance",
        name = "Coherent breathing",
        origin = "Western · heart-rate variability research",
        summary = "About 5.5 breaths per minute — a slow, even pace often used in heart-rate-variability practice — in and out the same length, with no holds. Many people find it steadying.",
        steps = listOf(
            Step(PhaseType.INHALE, 5500),
            Step(PhaseType.EXHALE, 5500)
        )
    ),
    Technique(
        id = "equal",
        name = "Equal breathing",
        origin = "Yoga · Sama Vritti",
        summary = "Sama Vritti: breathe in and out for exactly the same length, smoothly, through the nose. Simple, good for beginners.",
        steps = listOf(
            Step(PhaseType.INHALE, 4000),
            Step(PhaseType.EXHALE, 4000)
        )
    ),
    Technique(
        id = "pursed",
        name = "Pursed-lip breathing",
        origin = "Western · slow-exhale practice",
        summary = "Breathe in through the nose for 2, then out for at least twice as long through pursed lips, as if cooling hot soup. A slow, extended exhale that many people find soothing. This is a general wellness practice, not a treatment for any lung condition — if breathlessness is new, severe, or getting worse, please seek medical care.",
        steps = listOf(
            Step(PhaseType.INHALE, 2000, "Breathe in through your nose"),
            Step(PhaseType.EXHALE, 4000, "Out slowly through pursed lips")
        )
    ),
    Technique(
        id = "belly",
        name = "Diaphragmatic belly breathing",
        origin = "Western · core of most relaxation programs",
        summary = "Breathe deep into the belly, not the chest — rest one hand on your chest and one on your belly, and let only the belly hand move much. Longer exhales than inhales.",
        steps = listOf(
            Step(PhaseType.INHALE, 4000, "Breathe into your belly"),
            Step(PhaseType.EXHALE, 6000)
        )
    ),
    Technique(
        id = "anapana",
        name = "Anapana (Vipassana)",
        origin = "Vipassana · Buddhist, Goenka tradition",
        summary = "Do not control the breath at all — no counting, no deepening. Simply rest your attention on the natural breath where it touches the nostrils and the upper lip, and when the mind wanders, gently bring it back. That returning is the practice. Sit for ten minutes or more; use the Length setting as your sitting timer.",
        // Observation is not a pattern: five quiet minutes of sitting, one
        // gentle spoken reminder per minute, then silence. The session runs
        // until the chosen length ends or you stop it.
        steps = listOf(
            Step(PhaseType.OBSERVE, 60000, "Notice the natural breath at the nostrils — do not change it"),
            Step(PhaseType.OBSERVE, 60000, "Feel the touch of the air at the nostrils and the upper lip"),
            Step(PhaseType.OBSERVE, 60000, "If the mind has wandered, gently come back to the breath"),
            Step(PhaseType.OBSERVE, 60000, "Long breath or short breath — simply know it as it is"),
            Step(PhaseType.OBSERVE, 60000, null)
        ),
        patternLabel = "Natural breath · no counting — just observe"
    ),
    Technique(
        id = "nadi",
        name = "Nadi Shodhana",
        origin = "Yoga · alternate-nostril breathing",
        summary = "Use Vishnu mudra: your right thumb closes the right nostril, your ring finger closes the left. One round is in through the left, out through the right, in through the right, out through the left. Beginners practise with no breath holds — the exhale is simply a little longer than the inhale. (The classical holding ratio is advanced, teacher-led practice.)",
        steps = listOf(
            Step(PhaseType.INHALE, 4000, "Inhale through the left nostril"),
            Step(PhaseType.EXHALE, 6000, "Exhale through the right nostril"),
            Step(PhaseType.INHALE, 4000, "Inhale through the right nostril"),
            Step(PhaseType.EXHALE, 6000, "Exhale through the left nostril")
        )
    ),
    Technique(
        id = "bhramari",
        name = "Bhramari (bee breath)",
        origin = "Yoga · humming breath",
        summary = "Inhale slowly through both nostrils, then hum on the exhale with lips closed and teeth slightly apart — a steady, low hum like a bee, for the whole exhale. If you like, close your ears by pressing the small flap (tragus) gently inward with your index fingers. Afterwards, sit quietly for a minute and notice the stillness.",
        steps = listOf(
            Step(PhaseType.INHALE, 5000, "Breathe in slowly through both nostrils"),
            Step(PhaseType.HUM, 10000, "Hum like a bee — steady and low")
        ),
        cycles = 7
    ),
    Technique(
        id = "ujjayi",
        name = "Ujjayi (ocean breath)",
        origin = "Yoga · used in Vinyasa practice",
        summary = "Mouth closed, all breathing through the nose. A slight constriction at the back of the throat makes a soft ocean sound on both the inhale and the exhale, kept equal in length. Steady and grounding.",
        steps = listOf(
            Step(PhaseType.INHALE, 5000, "Inhale with a soft ocean sound"),
            Step(PhaseType.EXHALE, 5000, "Exhale with the same soft sound")
        )
    ),
    Technique(
        id = "kapalabhati",
        name = "Kapalabhati (skull shining)",
        origin = "Yoga · energising breath",
        summary = "Sit tall, on an empty stomach. Each stroke is a short, sharp exhale driven by the belly snapping in — the inhale is passive, the belly simply releases and the air falls back in. One stroke per second, in rounds of 30, with slow breaths between rounds. Only the belly moves; chest, shoulders and face stay still.",
        // One round: a settling inhale, 30 strokes at ~1/second
        // (out 0.4s, passive in 0.6s), then 3 slow recovery breaths.
        steps = buildList {
            add(Step(PhaseType.INHALE, 2500, "Take a slow, deep breath in"))
            repeat(30) {
                add(Step(PhaseType.EXHALE, 400, cue = null))
                add(Step(PhaseType.INHALE, 600, cue = null))
            }
            repeat(3) { i ->
                add(Step(PhaseType.INHALE, 4000, if (i == 0) "Round complete — breathe slowly" else null))
                add(Step(PhaseType.EXHALE, 6000, cue = null))
            }
        },
        cycles = 3,
        patternLabel = "30 strokes · slow breaths · × 3 rounds",
        caution = "Do not practise if you are pregnant or have high blood pressure, heart disease, a hernia, epilepsy, glaucoma, or recent abdominal or chest surgery. Practise on an empty stomach, seated, and stop if you feel dizzy. Never practise while driving or in water."
    )
)
