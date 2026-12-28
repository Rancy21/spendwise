# AGENTS.md: UI and UX improvement of ExpenseTracker

## 1. Your task

Make this Android app look good and feel quick to use. It already works. You are redesigning the presentation and fixing usability problems, **not** rebuilding the app or changing how data is stored.

The owner is new to Kotlin and Compose and is learning by building this. Write simple, readable code, and explain your changes in plain language.

Success looks like this:
- Logging an everyday purchase takes a few taps and a few seconds.
- Cash and mobile money balances are readable at a glance.
- Every screen works in light and dark mode, with the keyboard open, and with large system fonts.
- All existing data is still there afterwards.

## 2. The app

A personal expense tracker with four tabs:

| Tab | Purpose |
|---|---|
| Home (`WalletKey`) | Cash and mobile money balances, add money, transfer with fee, recent movements |
| Items | Catalogue of items (name, unit, price, many categories) |
| Record | Pick item, type quantity, choose date and account, save. Recent expenses |
| Reports | Weekly or monthly spending: total, transfer fees, per item, per category |

## 3. Stack and code map

Kotlin, Jetpack Compose, Material 3, Room 2.8.5 with KSP, Navigation 3 (1.2.2), lifecycle 2.11.1, Gradle version catalog (`gradle/libs.versions.toml`), AGP 9.5.3, compileSdk 37. Package: `com.larr.expensetracker`.

`minSdk` should be 26 because the code uses `java.time`. Check `app/build.gradle.kts` and tell the owner if it is lower.

| File | Contents |
|---|---|
| `MainActivity.kt` | Sets the theme and calls `AppNavigation()`. Has unused `Greeting` template code |
| `AppNavigation.kt` | Keys, bottom bar, `NavDisplay` |
| `Database.kt` | Item, Category, cross-ref, Expense, `Account`, DAOs, `AppDatabase` |
| `Money.kt` | `Movement`, `MovementDao`, balance query |
| `Reports.kt` | `ReportDao` |
| `ItemScreenV2.kt`, `ItemContent.kt`, `ItemsViewModel.kt` | Items tab |
| `RecordScreen.kt`, `RecordViewModel.kt` | Record tab |
| `WalletScreen.kt`, `WalletViewModel.kt` | Home tab |
| `ReportScreen.kt`, `ReportViewModel.kt` | Reports tab |
| `ui/theme/` | Theme files. Read them before changing anything |

Read every file before editing. This document may be out of date, and the code is the truth.

## 4. Hard rules

**The phone may hold real financial records. Losing them is the worst possible outcome.**

1. Do not change any `@Entity`, table, column, database `version`, or migration.
2. Never add `fallbackToDestructiveMigration`.
3. Never edit or delete files in `app/schemas/`.
4. Never run `adb uninstall`, `pm clear`, or `./gradlew uninstall*`.
5. Never run `./gradlew connectedAndroidTest`. It can uninstall the app afterwards and wipe its data.
6. Do not change stored values: account names `CASH` and `MOMO`, unit strings `kg`, `litre`, `piece`, and dates as `yyyy-MM-dd`. You may change how they are **displayed**.
7. Money stays `Long`. Never use `Float` or `Double` to store or sum money.
8. Expenses keep their saved `unitPrice` and `total`. Never recalculate them from the item's current price.
9. Do not add dependencies, change versions, or upgrade tooling without asking. The project uses `material-icons-core`, not the extended icon set.
10. Keep the structure: Screen (talks to ViewModel) → Content (plain UI, state down, events up) → ViewModel → DAO.

If a task seems to require breaking a rule, stop and ask.

You may add ViewModel functions and UI state. You may add a read-only DAO query only after asking.

## 5. Before you start

1. Check that Git is initialised and the working tree is committed. If not, ask the owner to commit.
2. Run `./gradlew :app:assembleDebug`. If it fails, report it before changing anything.
3. Check `Database.kt` against `app/schemas/`. It declares version 5 with an auto migration from 4, so both `4.json` and `5.json` should exist. `Expense` currently has no `note` field. If anything looks inconsistent, report it and do not fix it yourself.
4. Ask the owner which **currency** to display and whether it uses decimals. Until answered, show plain whole numbers with thousands separators.
5. Present a short plan and wait for approval. Work in the small steps in section 9, one at a time.

## 6. Design direction

The app is a daily ledger for someone who buys things by the kilo, the litre and the piece, and keeps money in two places: a bag and a phone. It should feel calm, clear and fast. Numbers matter most.

**The one distinctive idea:** each account has its own colour, used everywhere it appears (balance, chips, expense rows, transfer form). The user learns "amber is cash, blue is mobile money" without reading.

### Colour tokens

Turn off dynamic colour in the theme so these are used.

| Role | Light | Dark |
|---|---|---|
| background | `#F7F9F8` | `#101513` |
| surface | `#FFFFFF` | `#1A211E` |
| onSurface | `#17211D` | `#E3EAE6` |
| primary | `#17624A` | `#7FD4B2` |
| onPrimary | `#FFFFFF` | `#00382A` |
| primaryContainer | `#CDEBDD` | `#0F4D3A` |
| onPrimaryContainer | `#062B1F` | `#CDEBDD` |
| error | `#B3261E` | `#F2B8B5` |
| cash | `#8A5300` | `#F5BD6B` |
| cashContainer | `#FFE8C7` | `#4A2F00` |
| onCashContainer | `#3D2400` | `#FFDEA8` |
| momo | `#2350A8` | `#A9C4FF` |
| momoContainer | `#DCE6FF` | `#173A7A` |
| onMomoContainer | `#0B2558` | `#DAE3FF` |

Fill in the other Material roles (secondary, surfaceVariant, outline, surface containers) to match, so no default purple remains. Expose the account colours through a small `CompositionLocal` or an extension such as `Account.colors()`. Never hardcode hex values in screens.

Colour must never be the only signal. Always show the account name too.

### Type, spacing, shape
- Use the system font. Set a clear scale in `Type.kt`: large balance, screen title, section title, body, caption.
- Amounts use tabular figures (`fontFeatureSettings = "tnum"`) and are right-aligned in lists.
- Spacing steps: 4, 8, 12, 16, 24 dp. Screen side padding 16 dp.
- Touch targets at least 48 dp.
- Use cards for the balances and dialogs. Lists are plain rows with dividers or spacing, not a card per row.
- Motion only in response to an action. Keep the report bar animation.

### Writing
Sentence case, plain words. A button says what it does: "Save expense", "Add money", "Transfer". Empty screens say what to do next. Move all user-facing text into `strings.xml`.

## 7. Shared building blocks (do these first)

- `formatMoney(amount: Long)`: thousands separators, currency in one place.
- `formatQuantity(q: Double)`: replaces `clean()` in `RecordScreen` and the `BigDecimal` code in `ReportScreen`.
- `formatDate(iso: String)`: "Today", "Yesterday", or for example "Mon 21 Dec".
- `MoneyText`, `SectionHeader`, `EmptyState`, `AccountSelector`, `ConfirmDeleteDialog`.

Put them in a `ui/components/` folder.

## 8. Known problems to fix

Verify each in the code first.

### All screens
- Child elements reuse the parent's `modifier` (`modifier.weight(1f)`, `modifier.fillMaxWidth()`). Use a fresh `Modifier` for children. Only the root uses the parameter.
- Handle the keyboard: content and Save buttons must stay reachable. Check insets with `enableEdgeToEdge()` and avoid double padding.
- Keep typed input across rotation and tab switches with `rememberSaveable`.

### Home
- **Layout bug:** in the movements list, the `Row` closes too early, so the amount and delete button fall below the row. Put them inside it.
- Deleting a movement has no confirmation.
- The fee field has no number keyboard.
- Show two clear balance cards and a total. Negative balances need an explanation ("Check for a missing Add money entry").
- Warn when a transfer plus fee is more than the source balance.
- For transfers, show "From Cash to Mobile money" instead of "From(goes to the other one)".
- Consider moving the form into a bottom sheet opened by "Add money" and "Transfer", so balances and history lead the screen.

### Record (the most used screen)
- **Data bug:** pressing OK in the date picker with nothing selected gives an empty date. That expense never appears in reports. Disable OK until a date is selected.
- The `Date` enum computes "today" once, so it goes stale after midnight. Replace it with a choice (today, yesterday, picked) and calculate the date at save time.
- Block future dates in the picker.
- Recent rows **do not show the amount**. Add it.
- All items appear as chips, which will not scale. Use a search field with a short list of results.
- `query` uses `remember`; use `rememberSaveable`.
- The balance warning is squeezed into the chip row. Put it on its own line, fix "This more than", and show each balance in the account selector.
- Show the total large, next to the Save button.
- Confirm saving with a Snackbar.
- Replace the delete dialog's long sentence with a clear summary, or use delete with an Undo Snackbar (re-insert the same object).
- With no items yet, explain that the user should add one in Items.

### Items
- **Biggest problem:** the add form is fixed above the list, so the list is squeezed and the form can't scroll. Make the list the main content and open the form from a floating "Add item" button, in a bottom sheet.
- Add search.
- Replace the delete icon inside the category `FilterChip`. It is tiny and easy to tap by mistake. Use a separate "Manage categories" view.
- Deleting a category should say it will be removed from its items.
- Saving a duplicate item or category does nothing visible. Show the reason.
- The price update dialog uses `fontSize = 4.em`; use a theme style. Disable Update for empty, zero or unchanged prices. State that old expenses keep their old price.
- Keep the message shown when an item with expenses can't be deleted.

### Reports
- Initial state shows blank dates. Show a sensible loading or empty state.
- Show friendly ranges ("21–27 Dec", "December 2026").
- Make clear whether fees are included in "Spent" (they are not).
- Explain that category percentages can add to more than 100% because an item can have several categories.
- Give `ReportContent` a default `modifier`.

### Cleanup, last
- Rename `ItemScreenV2` to `ItemScreen`. Delete an old `ItemScreen.kt` only if nothing uses it.
- Rename `ReportSate` to `ReportState`.
- Remove unused `Greeting` code and imports.

## 9. Order of work: small steps only

The owner reviews every change and is still learning, so each step must be small enough to read in one sitting.

**Rules for every step**
- Do **one step at a time**, then stop. Do not start the next until the owner approves.
- One screen and one concern per step. Aim for at most about 150 changed lines and 3 files (a new file or a string move may exceed this; say so first).
- If a step turns out bigger, split it and tell the owner before coding.
- Before a step, say in 2 or 3 sentences what you will change.
- The app must build and run after every step.
- Do not mix in unrelated cleanup or reformatting.
- Do not commit. The owner commits after reviewing.

**Steps**

Foundation
1. Colour tokens and theme (light and dark).
2. Typography.
3. Formatters: money, quantity, date.
4. Shared components, added as screens first need them.

Record
5. Fix the date bugs (empty date, stale "today", future dates).
6. Show amounts in recent rows and fix delete confirmation.
7. Item search and picker.
8. Quantity, total, account selector and balance warning.
9. Save feedback, empty state, strings.

Home
10. Fix the movement row layout, add delete confirmation and the fee keyboard.
11. Balance cards and warnings.
12. Add money and transfer form, strings.

Items
13. Make the list the main content and move the add form to a bottom sheet.
14. Item search and empty state.
15. Manage categories and duplicate messages.
16. Price update dialog, strings.

Reports
17. Date ranges, loading and empty states.
18. Totals, item rows and category bars, strings.

Finish
19. Navigation and keyboard insets check.
20. Rename files and classes, remove unused code.

## 10. Verification

After each step:
- `./gradlew :app:assembleDebug` passes with no new warnings.
- Install with `./gradlew installDebug`, which keeps data.
- Add `@Preview`s for each Content composable: light, dark, empty, long names, large amounts, font scale 1.5.

Ask the owner to check by hand the items that the step affects:
- [ ] Old items, expenses and balances are unchanged.
- [ ] Record 1.5 and 1,5 of an item priced 1500: total is 2250.
- [ ] Record for yesterday and for a picked date; both appear in the right report.
- [ ] A transfer with a fee lowers the source by amount plus fee.
- [ ] Deleting an expense restores the balance.
- [ ] Deleting an item with expenses shows a message, with no crash.
- [ ] Rotate and switch tabs mid-entry: typed input survives.
- [ ] Every screen is usable with the keyboard open and in dark mode.

## 11. Out of scope

Suggest these, but do not build them without approval: editing expenses, editing item name, unit or categories, budgets, charts libraries, export and backup, sync, login, dependency injection, custom fonts.

## 12. Reporting

At the end of each step, tell the owner (keep it short):
1. What changed and why, in plain words.
2. Which files changed.
3. One or two Compose ideas used that are worth learning.
4. What to test.
5. Anything you were unsure about. Never claim something works if you have not run it.
