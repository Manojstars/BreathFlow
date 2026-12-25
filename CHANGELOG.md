# Changelog

## Unreleased — production-hardening pass (staged locally, not released)

- Explore: debounced search (250 ms) with skeleton rows, an empty state with
  clear-search, and a lazily composed list.
- Journey: lazily composed, paginated history (30 at a time, Show more);
  streak/totals computed in one pass over a cached parse instead of four
  re-parses; week chart groups by day once.
- Session recording is idempotent per practice run and rate-limited;
  stored history is validated on decode (corrupt entries dropped).
- Voice guide sits behind a circuit breaker: repeated TTS failures pause
  spoken cues for a cooldown while chimes/on-screen cues continue.
- Structured on-device event log + local p95 latency tracker (memory-only,
  counts/enums only, nothing leaves the phone).
- You tab: JSON history backup export alongside the text export.
- Docs pages: CSP/referrer/theme-color meta (no scripts, cookies or images).
- Still fully offline: no INTERNET permission, account, ads or tracking.

## v1.6 (versionCode 7) — store-readiness release

Supersedes the partial v1.5 release, which was published from an incomplete
push (6 of 9 files) and should not be used.

- Completed the v1.5 icon set (adaptive icon foreground + launcher entries)
  and added a pre-API-26 layered launcher icon.
- Targets Android 16 (API 36); updated Android Gradle Plugin, Kotlin, and
  Compose libraries. Release builds use R8 minification and resource shrinking; the signed APK
  is published by CI (the AAB-producing workflow upgrade is prepared and
  lands with the next workflow update).
- Privacy policy and support pages published; linked in-app under
  You → Privacy & support. Data Safety declarations reconciled
  (store/DATA-SAFETY.md).
- Health-copy pass: removed drug-comparison and treatment claims, cited the
  cyclic-sighing study properly, added breath-hold cautions and an in-app
  wellness disclaimer.
- "Never leaves this phone" is now literal: Auto Backup and device transfer
  exclude all app data. Added in-app Export my history, Delete my history,
  and Reset all local data.
- Removed hardcoded personal profile; the You tab is generic. Version now
  reads from the build.
- Large screens: width-capped adaptive layouts, landscape-safe scrollable
  session stage, edge-to-edge insets handling.
- Accessibility: content descriptions on all icon buttons (including Pause),
  toggle/pill/tab state semantics, live-region phase announcements, chart
  text equivalents, AA-contrast tiles, 48dp touch targets, large-font
  wrapping.
- The screen stays awake only during a session. Session timer updates at
  ~30 fps. Voice-guide unavailability is now surfaced honestly.
- CI: Dependabot (Gradle + Actions) enabled; SHA-pinned actions with
  unit-test/lint/no-INTERNET gates are prepared in the workflow upgrade
  pending maintainer paste (workflow files need maintainer write access). The one-time keystore
  bootstrap workflow was retired (it was never pushed to this repo).

## v1.5 — superseded

Partial release published from an incomplete push; its APK is essentially
the v1.4 interface. Do not use. Replaced by v1.6.

## v1.4

Night Sky, Living Light redesign: starry stage, glowing pattern trace,
outline lungs filling with light, Daily Breath, streaks and history.
