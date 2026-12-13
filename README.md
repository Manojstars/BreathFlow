# BreathFlow

Guided breathing under the night sky — thirteen researched practices with a
glowing pattern trace, outline lungs that fill with light, spoken cues, and
a calm starry stage.

**Free · fully offline · no account · no ads · no tracking.** BreathFlow
requests no Android permissions (not even internet). Settings and practice
history live only on the phone and are excluded from device backup.

- Privacy policy: https://manojstars.github.io/BreathFlow/privacy.html
- Support: https://manojstars.github.io/BreathFlow/support.html

## Techniques

Box breathing · 4-7-8 · physiological sigh · sip breathing · coherent
breathing · equal breathing · pursed-lip breathing · diaphragmatic
breathing · Anapana · Nadi Shodhana · Bhramari · Ujjayi · Kapalabhati.
Timings and sources: [TECHNIQUES-RESEARCH.md](TECHNIQUES-RESEARCH.md).

BreathFlow is a general wellness app. It does not diagnose, treat, cure, or
prevent any medical condition and is not a substitute for medical advice.

## Building

Native Kotlin + Jetpack Compose, minSdk 24, targetSdk 36. CI
(`.github/workflows/build-apk.yml`) builds the signed release APK and
publishes it to the GitHub release. A workflow upgrade adding unit-test/lint
gates and the AAB build is prepared and pending maintainer paste.
Signing: see [RELEASE_SIGNING.md](RELEASE_SIGNING.md).

## Releases

See [CHANGELOG.md](CHANGELOG.md). Note: the earlier **v1.5** GitHub release
was published from an incomplete push and is superseded by v1.6 — please
use v1.6 or later.
