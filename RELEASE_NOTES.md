# Release Notes — SaveWise

## Version 1.0 (`versionCode: 1`)
**Developer:** Asad Jaffri (`asadjaffriking005500@gmail.com`)  
**Package ID:** `com.aistudio.savewise.kmzqxp`

### Highlights
- Obsidian Dark & Pastel Mint/Lavender/Cream/Blush Material 3 UI across all screens
- Complete PKR personal finance tracking (Income, Monthly Salary, Expenses, Refunds, Savings Goals, Challenges, Udhar/Debts)
- Bilingual **English** and **Roman Urdu** interface + deterministic `RuleBasedCoachEngine` offline coach fallback
- Authenticated Cloud AI Savings Coach powered by Firebase AI Logic (`Firebase.ai`) and App Check
- Google Sign-In via Jetpack Credential Manager + offline Guest Mode powered by Room Database
- Cloud Firestore zero-trust sync (`/users/{uid}/...`) and WorkManager background sync
- PDF & CSV monthly financial report exports via `FileProvider`
- Category budget threshold alerts (`50%`, `75%`, `90%`, `100%`) and udhar due reminders

### Fixes & Release Hardening Included
- Explicit `NoCredentialException` and `GetCredentialException` handling in Google Sign-In flows
- Bounded Today & This Week date filters (`[start, end)`) so future-dated entries do not skew daily/weekly totals
- Descending chronological sorting on PDF monthly transaction exports
- Duplicate completion guard on Savings Challenges and smart threshold preservation when editing Budgets
- Clean Android Auto Backup (`backup_rules.xml`) and Android 12+ Data Extraction (`data_extraction_rules.xml`) configurations
- About & Developer credit section in Settings
