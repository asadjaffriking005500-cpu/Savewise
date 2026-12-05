# SaveWise — Personal Finance & Smart Savings App (Android)

**SaveWise** (*Track Your Money. Build Your Future.*) is a native Android personal finance application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room Database**, **Firebase Authentication (Google Sign-In)**, **Cloud Firestore**, **WorkManager**, and **Firebase AI Logic (Gemini)**.

Tailored for Pakistan (`PKR` / `Rs.`) with bilingual **English** and **Roman Urdu** support, SaveWise works offline-first in Guest Mode or syncs securely across devices when signed in with Google.

---

## Core Features
- **Onboarding & Auth**: 4-slide walkthrough, PKR salary/target setup (skippable), Google Sign-In via Jetpack Credential Manager, and local Guest Mode.
- **Home Dashboard**: Available Balance, Monthly Income, Monthly Expenses, Actual Savings, Udhar & Assets overview, monthly bar & category donut charts, quick actions, and personalized Daily Savings Tip.
- **Salary & Income Management**: Month-specific salary configuration, duplicate salary entry prevention, Bonus / Freelance / Other Income logging, and full income history.
- **Daily Expense Tracker**: 15 default Pakistani categories + custom categories, Pakistani payment methods (Cash, Bank Transfer, JazzCash, Easypaisa, Credit Card), search, date & category filters, daily/weekly/monthly totals, and edit/delete support.
- **Deterministic PKR Financial Engine**: Integer paisa + `BigDecimal` calculations, month-to-month carry-forward, refund support, and strict separation of expenses vs allocated savings.
- **Smart Savings Hub**: Savings Goals with allocate/withdraw controls, Manual Confirmation Daily/Weekly Challenges (`Rs. 50`, `Rs. 100`, `Rs. 200` daily, `Rs. 500` weekly + custom), and a calendar-based **Future Savings Calculator**.
- **AI Savings Coach (Firebase AI Logic / Gemini + Offline Fallback)**: Analyzes only authenticated users' verified ledger summaries in English or Roman Urdu (saving tips, budget suggestions, and 3/6/12-month projections assuming 0% return). Guest sessions use the deterministic `RuleBasedCoachEngine` offline fallback without exposing API keys or inventing financial figures.
- **Udhar / Debt Manager**: Track Money Borrowed and Money Lent with partial & full repayments, payment history, and due reminders.
- **Budget Threshold Alerts & Notifications**: Category limits with `50%`, `75%`, `90%`, and `100%` alerts via Android Notifications.
- **Reports & Export**: 6-month Income vs Expense vs Savings comparisons, category breakdowns, PDF (`PdfDocument`) and CSV export with Android Share Sheet.

---

## Firebase & Security Configuration
- `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` configure Firebase Auth, Cloud Firestore (`ai-studio-android-savewise-7ffeab08-1f73-4e10-90d4-1e032c7e4201`), App Check (Debug provider in debug builds, reCAPTCHA Enterprise in release builds), and Firebase AI Logic (`Firebase.ai` — no client `GEMINI_API_KEY` required).
- `firestore.rules` enforces zero-trust user ownership under `/users/{uid}/...`, validates schema fields, enforces payload bounds, and keeps `createdAt` immutable.
- Deploy Firestore rules with:
  ```bash
  firebase deploy --only firestore:rules
  ```

---

## Testing & Building APK / Signed Release

### 1. Run Unit Tests
- Pure JVM tests (calculator, bilingual coach engine, structured JSON parser, auth gating, notification thresholds, and navigation routes):
  ```bash
  gradle :app:testDebugUnitTest --tests "com.example.savewise.*" --tests "com.example.ExampleUnitTest"
  ```
- Full Robolectric + JVM test suite (requires Maven artifact access to resolve Robolectric runtime jars):
  ```bash
  gradle :app:testDebugUnitTest
  ```

### 2. Build & Share Debug APK (Including GitHub Repository)
```bash
gradle :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Copy the latest debug APK into the tracked releases/ folder for GitHub push:
gradle :app:exportDebugApkToReleases
# Output: releases/SaveWise-debug.apk (~29 MB, tracked in Git)
```
- `releases/SaveWise-debug.apk` is committed outside the ignored `app/build/` directory so it is included when you push this project to GitHub via AI Studio's **Settings → Push to GitHub** menu.
- `.github/workflows/build-apk.yml` also runs unit tests and builds/uploads a fresh `SaveWise-debug-apk` workflow artifact automatically on GitHub pushes.

### 3. Build Signed Release APK & App Bundle (AAB)
Set your upload keystore environment variables (referenced by `app/build.gradle.kts` `signingConfigs.release`) and build:
```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password

# Signed Release APK
gradle :app:assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk

# Signed Release App Bundle (Google Play)
gradle :app:bundleRelease
# Output: app/build/outputs/bundle/release/app-release.aab
```
Note: Before shipping a release build to devices or Google Play, register your release keystore's SHA-1 and SHA-256 fingerprints in Firebase Console (for Google Sign-In) and configure Firebase App Check Play Integrity / reCAPTCHA Enterprise.

---

## Release & Store Upload Files
- [`PRIVACY_POLICY.md`](./PRIVACY_POLICY.md) — Privacy policy for Google Play Console & GitHub hosting
- [`PLAY_STORE_LISTING.md`](./PLAY_STORE_LISTING.md) — Store listing copy, Data Safety form guide, and release signing checklist
- [`RELEASE_NOTES.md`](./RELEASE_NOTES.md) — Version `1.0` changelog and release audit summary
- [`LICENSE`](./LICENSE) — MIT License

---

## Developer
- **Name:** Asad Jaffri
- **Email:** `asadjaffriking005500@gmail.com`
- **Package ID:** `com.aistudio.savewise.kmzqxp`

