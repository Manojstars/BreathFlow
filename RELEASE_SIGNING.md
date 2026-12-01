# BreathFlow release signing — one stable key, no more "App not installed"

## Why

Until v1.2 the GitHub Actions build made a **debug** APK, and every Actions
run signed it with a **fresh debug key**. Android refuses to install an APK
over an existing copy signed with a different key — so every new build hit
"App not installed" unless the old BreathFlow was uninstalled first. That is
what happened with v1.0 and again with v1.2 on 1 Dec 2026.

v1.3 fixes this permanently: one release keystore, same key for every build
from now on. **One honest catch:** the first release build still needs one
clean uninstall — v1.3 is signed with the new key, the debug builds on the
phone were signed with throwaway keys, so Android will refuse v1.3 over
them. After that one uninstall, every future update installs cleanly over
the previous one.

## What changed (prepared, not yet pushed)

- `app/build.gradle.kts` — versionCode 4 / versionName `1.3`; a `release`
  signing config that reads the keystore from env vars
  (`KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
  With no env vars set it builds unsigned, so local builds still work.
- `.github/workflows/build-apk.yml` — now builds `assembleRelease` and
  restores the keystore from the `RELEASE_KEYSTORE_BASE64` repo secret.
  Artifact is now `BreathFlow-v1.3-release-apk`.
- `.github/workflows/create-release-keystore.yml` — one-time bootstrap
  workflow (see below). No secrets are in any file here.

## Setup (once, in Manu's GitHub — his Chrome, or on his word)

1. **Create the keystore** — Actions tab → "Create release keystore
   (one-time)" → Run workflow. Type a key alias (e.g. `breathflow`) and
   strong passwords; save those passwords somewhere safe (password
   manager). Download the `breathflow-release-keystore` artifact, then
   **delete that workflow run + artifact**. Back the `.keystore` file up
   offline — losing it means the app can never be updated under the same
   signing key again.
2. **Add 4 repo secrets** — repo Settings → Secrets and variables →
   Actions → New repository secret:
   - `RELEASE_KEYSTORE_BASE64` — the keystore file, base64-encoded
     (on a PC: `certutil -encode` on Windows, or `base64 -w0
     release.keystore` on Linux/Mac; paste the single-line output)
   - `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` — the values from step 1.
   Passwords go only into GitHub Secrets — never in chat, never in code.
3. **Push this patch** to `Manojstars/BreathFlow` (needs Manu's go — the
   last push approval timed out, so this is still waiting). Actions builds
   v1.3; the release APK is in the run's artifacts.
4. **On the phone:** uninstall BreathFlow once, install v1.3. Done —
   future builds update in place.

## Fallback if this still fails

If v1.3 still says "App not installed" after a clean uninstall, it is not
signing any more — check MIUI "Install unknown apps" permission for the app
opening the APK (Drive/Files), Play Protect "Install anyway", and ~100 MB
free space.
