# Spend Wise

A calm, fast expense tracker for everyday shopping — recording what you bought by the kilogram, litre or piece, and keeping track of both your cash and mobile money in Rwandan Francs (RWF).

## Features

- **Home (Wallet)** — See your Cash and Mobile money balances at a glance, plus the total. Add money, transfer between accounts with an optional fee, and review recent movements.
- **Items** — Manage your catalogue of items with a unit (`kg`, `litre`, `piece`) and price per unit. Search, update prices, and organise items into categories.
- **Record** — Pick an item, enter the quantity, choose an account and date, and save. See the total and balance warning before saving, and review recent expenses.
- **Reports** — View weekly or monthly spending: total spent, transfer fees, spending by item, and spending by category.

## Tech stack

- Kotlin and Jetpack Compose with Material 3
- Room for local storage
- Navigation 3
- AGP 9.5.3, compileSdk 37, minSdk 26
- Gradle version catalog (`gradle/libs.versions.toml`)

## Getting started

Requirements:

- Android Studio, or a command-line Android SDK
- JDK 25 (required by the Gradle daemon toolchain)

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

Install on a connected device (keeps existing app data):

```bash
./gradlew :app:installDebug
```

## Data and privacy

- All data is stored locally on your device in a Room database.
- Nothing is sent to a server, and the app does not request internet access.
- Expenses keep the price that was paid at the time; later price changes only affect new expenses.
