# BreathFlow release signing — one stable key, no more "App not installed"

## How signing works today

- One release keystore signs every build. CI restores it from the GitHub
  Actions secret `RELEASE_KEYSTORE_BASE64` (plus `KEYSTORE_PASSWORD`,
  `KEY_ALIAS`, `KEY_PASSWORD`) and signs the release APK + AAB.
- The keystore and its passwords are **never** committed to this repo
  (`.gitignore` blocks `*.keystore`, `*.jks`, and password files).
- With no env vars set, local builds produce unsigned release artifacts, so
  development builds still work without the key.

## Key custody — Manu's checklist (do once, before Play submission)

Losing this keystore means BreathFlow can never be updated under the same
signing key again (for sideloaded installs). Before submitting to Play:

1. **Offline backup (3-2-1):** copy `breathflow-release.keystore` to at
   least two offline locations (e.g. an encrypted USB drive and a second
   drive kept elsewhere). Keep the keystore password in a password manager
   — never in a text file beside the keystore, never in chat.
2. **Remove stray copies:** after the offline backup is verified, delete
   any plaintext password/base64 copies from synced folders. The GitHub
   Actions secrets remain the CI copy.
3. **Play App Signing:** enrol when creating the Play listing (Play Console
   → App integrity). Upload the AAB signed with this key as the *upload
   key*; Google then holds the app signing key. After enrolment, losing
   the upload key is recoverable through Play support — but keep the
   offline backup anyway.
4. **Verify:** install the CI-built APK over the previous version on a
   phone; it must update in place without an uninstall.

## History

Until v1.2, Actions builds were debug-signed with a fresh key each run, so
updates refused to install ("App not installed"). v1.3 introduced the
stable release key; the first release-signed install needed one clean
uninstall, after which every update installs in place.

The one-time `create-release-keystore.yml` bootstrap workflow used to
generate the key has been retired (deleted 13 Dec 2026; it was never part
of the pushed repo history). Do not re-add password-input workflows.
