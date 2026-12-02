# Changelog

## 1.2.0 — New features, animations and privacy-safe bank cards

### Added
- Delete bank accounts: every account now has a delete button with a Persian confirmation dialog («آیا مطمئن هستید که می‌خواهید این بانک را حذف کنید؟» with «بله، حذف کن» / «خیر»). If the account has transactions, a warning is shown and the transactions are safely moved to another account; all balances update automatically. Deleting the last account is blocked.
- Bank card registration: enter a 16-digit card number and the cardholder name manually. The bank is identified offline from a reliable local BIN/IIN database (35+ Iranian banks) and shown with a name and colored badge. Card numbers are validated with the Luhn check, masked everywhere (only the last 4 digits are stored), and CVV2/expiry/PIN/OTP are never requested. The app never guesses the cardholder name or claims to access private banking data.
- Monthly budgets per category with animated progress bars and «نزدیک سقف بودجه» / «از بودجه عبور کردی» warnings; managed from the Reports tab and previewed on Home.
- Transaction search and filtering: free-text search (title/category/account) plus filters for type, category, bank/account, period (this month / last month / last 3 months) and min/max amount, with a live result count.
- Recurring income/expense reminders (monthly Jalali day or weekday) with in-app due reminders on Home, quick record and snooze actions, and a manager dialog with active toggles.
- Financial goals with progress tracking, percentage, add-savings dialog and a success particle effect when a goal is reached.
- Quick-add buttons on Home for frequent expense categories (خوراک، خرید، قبض، حمل‌ونقل).
- Undo after deleting a transaction: a snackbar with a «بازگردانی» action restores the deleted transaction for a while.
- Full JSON backup (v2) now includes transactions, accounts, budgets, goals, reminders and cards, plus settings; an automatic local backup is kept in the app's internal storage and can be restored with one tap. v1 backups (plain entry arrays) are still accepted.
- More exciting financial animations: animated money counters, floating coins on the balance card, animated 6-month income/expense bar chart, animated category donut chart, success particle bursts — all lightweight and fully optional via a new «انیمیشن‌ها» toggle in Settings.
- Persian RTL layout is now enforced app-wide (LocalLayoutDirection.Rtl).

### Fixed
- Bug: Persian/Arabic digits typed in amount fields could fail parsing; all numeric inputs now normalize ۰-۹/٠-٩ to Latin digits before parsing.
- Bug: monthly category expense totals (budgets) could stay stale; they are recomputed on every data change.
- Card dialog accepts Persian digits and auto-groups the card number as 0000 0000 0000 0000.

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
