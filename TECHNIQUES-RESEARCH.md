# BreathFlow — technique research & corrections for v1.3

Researched 2026-12-01. Each technique in the app was checked against the
standard protocol from a credible source; timings, phase labels and guidance
text in `Techniques.kt` were corrected to match. "Old" = v1.2 as shipped.

## 1. Box breathing — pattern already correct
- **Standard:** inhale 4 · hold 4 · exhale 4 · hold 4, all through the nose,
  after exhaling fully; practise ~5 minutes. (Mark Divine's SEAL protocol.)
- **Old:** In 4s · Hold 4s · Out 4s · Hold 4s.
- **v1.3:** timings unchanged; cues now say "through your nose" and
  distinguish "Hold — lungs full" / "Hold — lungs empty".
- Source: https://www.digitaldharma.io/if/box-breathing-navy-seals-stress/

## 2. 4-7-8 relaxing breath — timings correct, guidance was incomplete
- **Standard (Dr. Andrew Weil):** tongue tip behind the upper front teeth
  throughout; exhale completely through the mouth with a whoosh first; inhale
  quietly through the nose 4; hold 7; exhale through the mouth with a whoosh 8.
  The 4:7:8 ratio matters more than the absolute speed. **No more than 4
  breaths per session for the first month** (later up to 8).
- **Old:** In 4s · Hold 7s · Out 8s, 4 cycles — but cues never mentioned the
  nose/mouth or the whoosh, and the summary omitted the tongue position.
- **v1.3:** cues "Inhale quietly through your nose" / "Whoosh out through
  your mouth"; summary carries the tongue + whoosh instructions and the
  4-breath limit. Cycles stay 4.
- Sources: https://awcim.arizona.edu/content/CLH00048.html ·
  https://www.drweil.com/blog/health-tips/how-to-perform-the-4-7-8-breath/

## 3. Physiological sigh — first inhale was too short
- **Standard (Stanford / Huberman, Balban et al. 2023):** a full first inhale
  through the nose, then a second short "top-up" inhale through the nose,
  then one long slow exhale through the mouth. 1–3 sighs for instant calm;
  repeated for ~5 minutes it is "cyclic sighing".
- **Old:** Sip 1.2s · Sip 0.8s · Out 6s — the first sip was a sip, not the
  full inhale the protocol starts with.
- **v1.3:** In 2s (full nasal inhale) · Sip 1s (top-up) · Out 7s through the
  mouth. Runs open-ended so it can be used for 1–3 sighs or a 5-minute
  cyclic-sighing session.
- Source: https://www.physio-pedia.com/Cyclic_Sighing

## 4. Sip breathing (for sleep) — kept as the reel variant
- Three short nasal sips (1s each) then a slow 6s exhale, 5 rounds. This is
  the sleep-breathwork variant of the physiological sigh that Manu asked for
  in v1.1 (from the @alerivamind reel); no classical protocol exists, so the
  pattern is unchanged and the summary now says what it is.

## 5. Coherent breathing — already correct
- **Standard:** ~5.5 breaths/minute at the heart's resonance frequency,
  even in and out, no holds. **Old = v1.3:** In 5.5s · Out 5.5s (≈5.45/min).
- Source: https://www.innerteacheracademy.com/blog/navy-seals-got-it-wrong-the-real-science-of-box-breathing/

## 6. Equal breathing (Sama Vritti) — already correct
- Even inhale/exhale (4s/4s to start). Summary now names it Sama Vritti.

## 7. Pursed-lip breathing — already correct
- **Standard (COPD/breathlessness care):** inhale through the nose ~2
  counts, exhale through pursed lips at least twice as long (~4 counts).
  **Old = v1.3:** In 2s · Out 4s; inhale cue now specifies the nose.

## 8. Diaphragmatic belly breathing — already correct
- Deep belly inhale 4s, longer exhale 6s. Summary now adds the standard
  teaching cue: one hand on the chest, one on the belly; only the belly hand
  should move much.

## 9. Anapana (Vipassana) — REBUILT as observation, not a pattern
- **Standard (Goenka tradition; Anapanasati):** Anapana is **awareness of
  the natural breath** — you never control, deepen or count it. Attention
  rests on the breath at the nostrils / the triangle down to the upper lip;
  when the mind wanders, returning it *is* the practice. Sessions are timed
  (10+ minutes), not counted in rounds.
- **Old (wrong):** a single "Observe" step looping every 8 seconds with a
  spoken cue each loop — effectively a paced pattern with constant
  interruption, the opposite of the practice.
- **v1.3:** five quiet 60-second observation segments with one gentle
  spoken reminder per minute (nostrils → upper-lip touch → mind-wandered
  return → long/short just as it is → silence), no counts, no rounds; runs
  until the chosen session length ends. Pattern line reads "Natural breath ·
  no counting — just observe".
- Sources: https://habuild.in/habitology/meditation/anapana-meditation ·
  https://www.mindfulblogger.com/anapana-meditation/ ·
  https://Vipassana.com/meditation/anapanasati_meditation_on_breathing.html

## 10. Nadi Shodhana — breath holds removed (wrong for the default level)
- **Standard:** Vishnu mudra (right thumb = right nostril, ring finger =
  left). Round = inhale left, exhale right, inhale right, exhale left.
  **Beginners practise with NO retention**; then the exhale lengthens
  (in 4 · out 6). The classical 1:4:2 retention ratio is advanced and
  teacher-led only.
- **Old (wrong as a default):** In 4 · **Hold 4** · Out 4 on both sides —
  retention in every round, and equal in/out so the calming longer exhale
  was missing.
- **v1.3:** In left 4s · Out right 6s · In right 4s · Out left 6s, no
  holds; summary explains the mudra and the no-hold rule.
- Sources: https://yogajala.com/nadi-shodhana-technique/ ·
  https://santhiyogaindia.com/blog/nadi-shodhana-alternate-nostril-breathing/

## 11. Bhramari (bee breath) — exhale hum was too short
- **Standard:** inhale slowly through both nostrils (~4–5s), then hum on the
  exhale with lips closed and teeth slightly apart — the hum naturally
  stretches the exhale to 2–3× the inhale (6–10s+; up to 15–20s with
  practice). 5–10 rounds. Often with the ears closed (tragus, Shanmukhi
  mudra); sit quietly for a minute afterwards.
- **Old:** In 4s · Hum 8s, unlimited rounds.
- **v1.3:** In 5s · Hum 10s, 7 rounds; summary adds lips/teeth position and
  the optional ear-closing mudra.
- Sources: https://modernyogi.in/en-in/notes/bhramari ·
  https://swarayoga.org/bhramari · https://yogateket.com/blog/bhramari-pranayama-humming-bee-breath

## 12. Ujjayi (ocean breath) — already correct
- **Standard:** mouth closed, all breathing through the nose with a gentle
  throat constriction; inhale and exhale kept equal (start 4–5 counts).
  **Old = v1.3:** In 5s · Out 5s; summary now states the closed mouth.
- Source: https://yogajala.com/ujjayi-pranayama/

## 13. Kapalabhati — REBUILT: pace, rounds and rests were all missing
- **Standard:** seated, empty stomach. One stroke = a short sharp exhale
  driven by the belly snapping in, then a **passive** inhale as the belly
  releases — about **1 stroke per second** for beginners (exhale ≈0.4s,
  inhale ≈0.6s). Practice is in **rounds of 20–30 strokes, 3 rounds**, with
  slow recovery breaths and rest between rounds. Contraindications:
  pregnancy, high blood pressure, heart disease, hernia, epilepsy,
  glaucoma, recent abdominal/chest surgery; stop if dizzy.
- **Old (wrong):** Exhale 0.8s · Inhale 0.8s (≈37 strokes/min — too slow for
  the practice), no rounds, no rests, running endlessly.
- **v1.3:** each round = a slow settling inhale (2.5s), 30 strokes
  (Out 0.4s · In 0.6s, no spoken cues), then 3 slow recovery breaths
  (In 4s · Out 6s); 3 rounds, then the session completes. Caution expanded
  to the full list above.
- Sources: https://yogateket.com/blog/kapalabhati-pranayama-skull-shining-breath ·
  https://yogasena.com/pranayama/kapalbhati ·
  https://breath.astromooncalendar.com/en/breathings/kapalabhati
