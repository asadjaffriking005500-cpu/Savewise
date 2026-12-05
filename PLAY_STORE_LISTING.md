# Google Play Store Listing & Upload Checklist — SaveWise

Use this reference when uploading **SaveWise** to Google Play Console or distributing releases on GitHub.

---

## 1. Store Listing Metadata (Play Policy Compliant)
- **App Title (<= 30 chars):** `SaveWise`
- **Short Description (<= 80 chars):**
  `Track PKR expenses, monthly salary, udhar debts, budgets & smart savings.`
- **App Category:** `Finance`
- **Tags:** Personal Finance, Expense Tracker, Budget Planner, Savings
- **Default Language:** English (`en-US`) — App UI supports English & Roman Urdu
- **Developer Name:** `Asad Jaffri`
- **Support / Privacy Email:** `asadjaffriking005500@gmail.com`
- **Application ID:** `com.aistudio.savewise.kmzqxp`
- **Privacy Policy File:** [`PRIVACY_POLICY.md`](./PRIVACY_POLICY.md) *(Host via GitHub Pages or Raw GitHub URL and paste the public HTTPS link into Play Console → App content → Privacy policy)*

### Full Description (Suggested)
> **SaveWise — Track Your Money. Build Your Future.**
>
> Built for everyday personal finance in Pakistan (`PKR / Rs.`) with support for both **English** and **Roman Urdu**, SaveWise helps you control daily spending, manage your monthly salary, track udhar, and grow consistent savings.
>
> **Key Features:**
> - **Smart Dashboard:** View Available Balance, Monthly Income, Monthly Expenses, Actual Savings, Budget usage, and category breakdowns at a glance.
> - **Salary & Income Management:** Configure salary by month, prevent duplicate salary logs, and track bonuses or freelance income.
> - **Daily Expense Tracker:** Log expenses across 15 Pakistani categories + custom categories with Cash, Bank Transfer, JazzCash, Easypaisa, and Credit Card tracking.
> - **Savings Goals & Challenges:** Track dedicated savings goals, confirm daily/weekly savings challenges (`Rs. 50`, `Rs. 100`, `Rs. 200`, `Rs. 500`), and project future savings.
> - **Udhar / Debt Manager:** Track money borrowed and lent with partial/full repayments and optional due reminders.
> - **Budget Alerts & Reports:** Set category thresholds (`50%`, `75%`, `90%`, `100%`) and export monthly summaries to PDF or CSV.
> - **Offline Guest Mode or Google Cloud Backup:** Use completely offline in Guest Mode or sign in with Google for encrypted Cloud Firestore sync and AI Savings Coach insights.

---

## 2. Google Play App Content & Data Safety Answers
- **Contains Ads:** No
- **In-App Purchases:** No
- **Account Creation / Sign-In:** Optional (Google Sign-In via Credential Manager + Guest Mode offline option)
- **In-App Account & Data Deletion:** Yes (`Settings → Delete Account & Data`)
- **Data Collected (Only when Google Sign-In is used):**
  - *Personal info:* Name, Email address, User IDs (Firebase Auth) — App functionality, account management
  - *Financial info:* User-entered transactions, budgets, goals, and debt logs stored in Cloud Firestore under `/users/{uid}` — App functionality
- **Encrypted in transit:** Yes (HTTPS / TLS via Firebase SDKs)
- **Users can request data deletion:** Yes (in-app deletion + `asadjaffriking005500@gmail.com`)
- **Permissions Justification:**
  - `INTERNET` / `ACCESS_NETWORK_STATE`: Cloud sync, Google Sign-In, Firebase AI Logic
  - `POST_NOTIFICATIONS`: User-opted budget alerts & udhar reminders

---

## 3. Pre-Upload Technical Checklist
1. **Generate Release Upload Keystore** (keep `.jks` and passwords strictly private — NEVER commit to Git!):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. **Register Release SHA-1 & SHA-256 in Firebase Console:**
   ```bash
   keytool -list -v -keystore my-upload-key.jks -alias upload
   ```
   Add both SHA-1 and SHA-256 to Project Settings → Your Android App (`com.aistudio.savewise.kmzqxp`) so Google Sign-In works in release builds.
3. **Verify Firebase App Check (Release):**
   Ensure reCAPTCHA Enterprise / Play Integrity is linked for `com.aistudio.savewise.kmzqxp` in Firebase Console → App Check.
4. **Build Signed Release AAB (for Google Play) & APK (for GitHub Release):**
   ```bash
   export KEYSTORE_PATH=/path/to/my-upload-key.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password

   gradle :app:bundleRelease
   gradle :app:assembleRelease
   ```
   - Upload `app/build/outputs/bundle/release/app-release.aab` to Google Play Console.
   - Attach signed APK or debug APK (`releases/SaveWise-debug.apk`) to GitHub Releases.
5. **Upload Assets Needed in Play Console:**
   - App icon (`512 x 512 px` PNG — export from adaptive icon assets)
   - Feature graphic (`1024 x 500 px` PNG)
   - Phone screenshots (at least 2–4 screenshots from Home, Transactions, Savings, Reports, Settings)
   - Public HTTPS Privacy Policy URL (e.g., GitHub Pages link to `PRIVACY_POLICY.md`)
