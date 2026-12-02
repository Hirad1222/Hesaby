# Changelog

## 1.1.0 — Bug fixes and improvements

### Fixed
- Build: real Gradle wrapper added (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`, `gradle-wrapper.properties` @ 8.9); the previous scripts were a fragile custom download hack and `gradle/wrapper/` was empty.
- Build: fixed JVM-target mismatch (`compileDebugJavaWithJavac` 1.8 vs `compileDebugKotlin` 17) by aligning Java/Kotlin compile targets to 17; the project could not compile before.
- Crash: duplicate or invalid transaction ids could crash the lists (LazyColumn `key` collisions); ids are now repaired on load and guaranteed unique on create.
- Bug: dark mode, display currency and the account list were lost on every app restart; all are now persisted.
- Bug: accounts referenced by restored/imported transactions now appear automatically in the Accounts tab.
- Bug: number formatting depended on the device locale (Persian digits/grouping could render inconsistently); formatting is now stable (Latin digits, `,` grouping).
- Bug: when the display currency was Rial, the amount input implied Rial but stored values are Toman; the input is now always labeled Toman (amounts are always stored in Toman, display converts to Rial ×10).
- Bug: add-account dialog accepted untrimmed names and was prefilled with an old value.
- Data: one corrupt record in storage no longer wipes all data on the next save; corrupt records are skipped individually and backups with garbage rows are salvaged.
- Privacy: `allowBackup` disabled so financial data is not copied to cloud backups.
- CI: workflow now builds through the committed wrapper (`./gradlew`) instead of a separately installed Gradle.

### Added
- Edit transactions: tap a transaction (or the edit icon) in the Transactions tab to edit title, amount, type, category or account.
- Backup restore: import a previously exported JSON backup (with confirmation; invalid files are rejected safely).
- Jalali (Solar Hijri) dates: new transactions and the dashboard are labeled with Jalali dates (verified for 1900–2100).
- Dark status/navigation bar follows dark mode; toasts confirm backup export/import results.
- Backup export filename includes the Jalali date.

## 1.0.0 — Initial source project
- Persian RTL Android app shell using Jetpack Compose.
- Dashboard with balance, income and expense summaries.
- Add income and expense transactions with categories and account selection.
- Transaction list with income/expense filters and delete action.
- Reports with financial summary bars.
- Account list and add-account dialog.
- Profit/loss result animation.
- Light/dark theme and toman/rial display preference.
- JSON backup export.
- MIT license and GitHub Actions build workflow.
