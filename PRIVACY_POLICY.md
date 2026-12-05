# Privacy Policy — SaveWise

**Effective Date:** December 2026  
**Developer:** Asad Jaffri  
**Contact Email:** asadjaffriking005500@gmail.com  
**Application ID:** `com.aistudio.savewise.kmzqxp`

---

## 1. Overview
SaveWise (*"Track Your Money. Build Your Future."*) is a personal finance, salary tracking, budgeting, udhar (debt) tracking, and smart savings Android application designed for users in Pakistan. Your financial privacy is core to how SaveWise operates.

---

## 2. Information We Process

### A. Offline Guest Mode (Device-Local Only)
When you use SaveWise in **Guest Mode**:
- All transactions, salary records, custom categories, savings goals, challenges, budgets, udhar (debt) entries, and profile preferences are stored **locally on your device** in an encrypted-at-rest Android OS sandbox via **Room Database** and **DataStore**.
- Guest Mode data is **not** uploaded to Cloud Firestore and **not** sent to Cloud AI.

### B. Google Sign-In & Cloud Backup (Optional)
If you choose to sign in with Google (via Android **Jetpack Credential Manager** and **Firebase Authentication**):
- SaveWise receives your basic account identifiers: Firebase `uid`, display name, and email address.
- Your financial records sync securely via **Cloud Firestore** strictly under your private user path (`/users/{yourUid}/...`), protected by zero-trust Firestore Security Rules so only your authenticated account can read or write your records.

### C. AI Savings Coach (Firebase AI Logic / Gemini)
When an authenticated user taps **Smart AI Plan** or sends a question in **AI Savings Coach**:
- Only your aggregated monthly financial summary (income, expense totals, category percentages, goal targets, and budget usage) is processed via **Firebase AI Logic** protected by **Firebase App Check** (Debug provider in debug builds; reCAPTCHA Enterprise in release builds).
- SaveWise never embeds raw Gemini API keys inside the APK and never sends unauthenticated guest data to Cloud AI.

### D. Notifications & File Exports
- **Notifications (`POST_NOTIFICATIONS`)**: Optional runtime permission requested only when you enable Budget Threshold Alerts or Udhar Due Reminders in Settings.
- **CSV / PDF Reports**: Generated locally in your app's private cache (`cache/exports/`) and shared only when you explicitly tap Export and choose an app via the Android Share Sheet (`FileProvider`).

---

## 3. Permissions Used
SaveWise requests only minimal, least-privilege permissions:
- `android.permission.INTERNET` & `android.permission.ACCESS_NETWORK_STATE` — Required for optional Google Sign-In, Cloud Firestore sync, and Cloud AI Savings Coach.
- `android.permission.POST_NOTIFICATIONS` — Optional runtime permission for budget alerts and debt due reminders.

SaveWise does **not** access your SMS messages, contacts, call logs, camera, microphone, location, or external media storage.

---

## 4. Data Retention & Deletion
You are in complete control of your data at all times:
- **In-App Deletion**: Open **Settings → Delete Account & Data** to permanently wipe your local Room database and, when signed in, your Cloud Firestore records under `/users/{uid}`.
- **Direct Support Request**: You can also request assistance or data deletion by emailing **Asad Jaffri** at `asadjaffriking005500@gmail.com`.

---

## 5. Children's Privacy
SaveWise is a personal financial management tool intended for general/adult audiences (13+) and does not knowingly collect personal data from children under 13.

---

## 6. Changes to This Policy
Updates to this Privacy Policy will be published in this repository alongside new app releases. For questions, contact **Asad Jaffri** at `asadjaffriking005500@gmail.com`.
