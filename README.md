# FinanceTracker

FinanceTracker is an offline-first Android app for tracking daily income and expenses, setting budget limits, and viewing month-wise summaries. All data is stored on the device, so no account or network connection is needed.

| | |
| --- | --- |
| **Package** | `com.sample.financetracker` |
| **Min SDK / Target SDK** | 24 / 36 |
| **Language** | Kotlin (JDK 11 target) |
| **UI** | Jetpack Compose + Material 3 |

## Demo

### App walkthrough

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

## Screens

| Screen | Purpose |
| --- | --- |
| **Home** | Current-month summary (income, expense, balance), comparison with the previous month, and recent transactions. |
| **Add Transaction** | Enter an amount, pick a category and add an optional note for an income or expense entry. |
| **Ledger** | Full transaction history for the selected month. |
| **Budget** | Overall and per-category spending limits with progress against actual spend. |
| **Profile** | User details and the System/Light/Dark theme setting. |

Home, Ledger, Budget and Profile are bottom-navigation tabs. Add Transaction opens as a separate route and receives the transaction type (income or expense) as an argument.

### Categories

- **Expense:** Food, Rent, Travel, Shopping, Bills, Health, Other
- **Income:** Salary, Business, Investments, Gift, Other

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

### Layers

| Layer | Package | Responsibility |
| --- | --- | --- |
| Presentation | `feature/*` | Compose screens and one ViewModel per screen, with a UI state class for each. |
| Domain | `domain/model`, `domain/usecase`, `domain/repository` | Business models, use cases with validation, and repository interfaces. No Android storage dependencies. |
| Data | `data/local`, `data/repository`, `data/mapper` | Room database, DataStore preferences, repository implementations, and entity-to-domain mappers. |
| DI | `di` | Hilt modules for the database, DataStore, repositories, and coroutine dispatchers. |
| Navigation | `navigation` | Routes and the bottom navigation scaffold. |
| Core | `core` | Design system components, theme, error types, formatting and date utilities. |

### Data flow

1. A screen sends a user action to its ViewModel.
2. The ViewModel calls a use case, which validates the input and applies business rules.
3. The use case talks to a repository interface, and the Room or DataStore implementation reads or writes the data.
4. Room and DataStore expose `Flow`s, which the ViewModels turn into UI state for Compose to collect.

### Persistence

- **Room** stores transactions and per-category budgets. Amounts are stored as integers in paise to avoid floating-point rounding errors. The database is at version 3 and uses manual migrations.
- **DataStore (Preferences)** stores the profile and theme preference.

### Validation and error handling

- Use cases reject invalid input, such as amounts above the allowed maximum and notes longer than 100 characters, by throwing `AppError.Validation`.
- Errors are shown to the user through a shared `UiMessage` mechanism.

### Dependency injection

Hilt provides the Room database, DAOs, DataStore, repositories, and coroutine dispatchers. Injecting dispatchers keeps ViewModels and use cases easy to test.

### Why this architecture

- Keeps business rules testable and independent of Android UI.
- Makes data sources replaceable without changing domain logic.
- Supports reactive UI updates using `Flow` end-to-end.
- Encourages feature isolation and easier maintenance as the app grows.

## Tech stack

- Kotlin + Coroutines + Flow
- Jetpack Compose (Material 3)
- Navigation Compose
- Room (local database)
- DataStore (preferences)
- Hilt (dependency injection)
- KSP (Room and Hilt code generation)
- JUnit + kotlinx-coroutines-test (unit tests)

## Design system

Reusable Compose components live in `core/designsystem` and include cards, buttons, text fields, chips, a top bar, a floating action button, charts, and loading/empty/error state views. Colors, typography, and shapes are defined in the theme, which supports System, Light, and Dark modes.

## Testing

Unit tests live in `app/src/test` and run on the JVM using fakes instead of a real database. They cover:

- Use cases: add transaction, save budget limit, profile validation, and the observe use cases.
- ViewModels and UI state classes for Home, Ledger, Budget, and Add Transaction.
- Data layer: repositories and mappers.
- Utilities: currency formatting, dates, percentages, and error handling.

