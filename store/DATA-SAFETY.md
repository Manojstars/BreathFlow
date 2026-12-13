# BreathFlow — Play Data Safety draft (reconciled 13 Dec 2026, v1.6)

Reconciled against the shipped build: the manifest requests **no
permissions**, there is no INTERNET permission, no third-party SDKs, no
ads, no analytics, no account, and no server. App data (settings +
practice history) is stored in app-private SharedPreferences and excluded
from Auto Backup and device transfer (`allowBackup=false` +
data-extraction rules).

## Data Safety form answers

- **Does your app collect or share any of the required user data types?**
  **No.**
  - No data is collected: nothing is transmitted off the device. On-device
    storage that never leaves the phone is not "collection" under Play's
    definition (collection = transmission off device).
  - No data is shared with third parties.
- **Is all of the user data collected by your app encrypted in transit?**
  Not applicable — no data leaves the device; there is no network traffic.
- **Do you provide a way for users to request that their data be deleted?**
  Yes — in-app: You → Delete my history / Reset all local data. (This
  question is only shown when data is collected; answer consistently if
  asked.)
- **Account creation:** none. No account-deletion URL is required; the
  privacy policy explains the in-app deletion controls.
- **Privacy policy URL:** https://manojstars.github.io/BreathFlow/privacy.html

## Supporting declarations

- **Ads:** No ads. No advertising ID.
- **Health apps declaration:** BreathFlow is a consumer-wellness breathing
  app. It makes no diagnosis/treatment claims, carries an in-app wellness
  disclaimer and breath-hold cautions, and reads no health data. Declare
  the wellness/breathing category that matches the Console wording at
  submission time; do **not** declare a medical-device category.
- **Target audience:** 13+ (not designed for children; breath-hold and
  rapid-breathing techniques need adult supervision for minors). Not in
  the Families programme.
- **Permissions:** none. No sensitive-permission declarations needed.
- **Foreground services:** none.
- **Content rating (IARC):** expect Everyone/3+ style answers — no
  violence, no user-generated content, no sharing, no location, no
  purchases. Answer the questionnaire to match.
- **In-app purchases:** none.

## Apple privacy label equivalent (if an iOS build is ever made)

- Data Not Collected. No tracking.
