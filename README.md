# FinanceTracker

FinanceTracker is an Android app for tracking daily income/expenses, monitoring budget limits, and viewing month-wise summaries.

## Demo

### App walkthrough video

The 1-minute walkthrough plays automatically and loops. [Download the full-quality MP4](docs/media/finance-tracker-demo.mp4).

<p align="center">
  <img src="docs/media/finance-tracker-demo.gif" alt="FinanceTracker walkthrough" width="220">
</p>

### Screenshots

<p align="center">
  <img src="docs/media/screenshot-home.png" alt="Home screen" width="220">
  <img src="docs/media/screenshot-add-transaction.png" alt="Add transaction screen" width="220">
  <img src="docs/media/screenshot-ledger.png" alt="Ledger screen" width="220">
</p>
<p align="center">
  <img src="docs/media/screenshot-budget.png" alt="Budget screen" width="220">
  <img src="docs/media/screenshot-profile.png" alt="Profile screen" width="220">
</p>

## Features

- Add income and expense transactions with category and optional note.
- View month-level summary with current/previous month comparison.
- Track overall and category-level budget limits.
- View recent transactions and full ledger history.
- Save profile details and theme preference (System/Light/Dark).

## Architecture

This project uses a **layered, clean-style architecture** with **MVVM** in presentation.

```text
UI (Jetpack Compose screens)
  -> ViewModel (state + UI actions)
    -> Use Cases (business rules + validation)
      -> Repository Interfaces (domain contracts)
        -> Repository Implementations (data layer)
          -> Room / DataStore
```

### Layer details

- `feature/*`: Screen-level UI and ViewModels (`Home`, `Ledger`, `Budget`, `Profile`, `AddTransaction`).
- `domain/model`: Pure business models such as `Transaction`, `BudgetOverview`, `UserProfile`.
- `domain/usecase`: Business logic and validation (for example amount limits, profile validation).
- `domain/repository`: Interfaces that keep domain independent from storage.
- `data/repository`: Concrete implementations wired to Room DAO/DataStore.
- `data/local/db`: Room entities, DAOs, database + migrations.
- `data/local/datastore`: User preferences persistence.
- `di`: Hilt modules for dependency graph (database, repositories, dispatchers, datastore).
- `navigation`: App routes and bottom navigation setup.
- `core`: Shared utilities, error handling, design system, and theme.

### Why this architecture

- Keeps business rules testable and independent of Android UI.
- Makes data sources replaceable without changing domain logic.
- Supports reactive UI updates using `Flow` end-to-end.
- Encourages feature isolation and easier maintenance as app grows.

## Tech stack

- Kotlin + Coroutines + Flow
- Jetpack Compose (Material 3)
- Navigation Compose
- Room (local database)
- DataStore (preferences)
- Hilt (dependency injection)
- JUnit (unit tests)

## Project structure

```text
app/src/main/kotlin/com/sample/financetracker/
  core/
  data/
    local/
      db/
      datastore/
    mapper/
    repository/
  di/
  domain/
    model/
    repository/
    usecase/
  feature/
    home/
    ledger/
    budget/
    profile/
    transaction/
  navigation/
  MainActivity.kt
  FinanceTrackerApplication.kt
```

## Getting started

### Prerequisites

- Android Studio (latest stable recommended)
- JDK 11
- Android SDK (compileSdk 36)

### Build and run

```bash
cd /Users/bti-00098/Documents/Samples/FinanceTracker
./gradlew assembleDebug
```

To run on a device/emulator, open the project in Android Studio and launch the `app` configuration.

### Run tests

```bash
cd /Users/bti-00098/Documents/Samples/FinanceTracker
./gradlew :app:testDebugUnitTest --console=plain
```

## Media files

All media lives in `docs/media/`:

- `finance-tracker-demo.mp4` (full quality)
- `finance-tracker-demo.gif` (autoplay preview used in this README)
- `screenshot-home.png`
- `screenshot-add-transaction.png`
- `screenshot-ledger.png`
- `screenshot-budget.png`
- `screenshot-profile.png`

To re-record from a running emulator:

```bash
adb shell screenrecord --time-limit 60 /sdcard/demo.mp4
adb pull /sdcard/demo.mp4 docs/media/finance-tracker-demo.mp4
adb exec-out screencap -p > docs/media/screenshot-home.png
```
