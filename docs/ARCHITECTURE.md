# AttendX — Architecture

## 1. Overview

AttendX is an Android attendance and academic management application built with Kotlin and Jetpack Compose.

The project uses a layered structure to separate the user interface, application state, data operations, and attendance calculation logic.

## 2. Technology Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Design system:** Material 3
- **Local database:** Room
- **Asynchronous data:** Kotlin Coroutines and Flow
- **Preferences:** DataStore
- **Calendar integration:** Android Calendar Provider
- **Build system:** Gradle
- **Automation:** GitHub Actions

## 3. Application Architecture

The main application flow is:

```text
MainActivity
    |
    v
MainApp (Compose UI)
    |
    v
AttendanceViewModel
    |
    v
AttendanceRepository
    |
    +----------------------+
    |                      |
    v                      v
Room Database        UserPreferences
    |
    v
DAOs and Entities

AttendanceEngine
    |
    v
Attendance calculations and date-based rules

```

## 4. Main Components

### MainActivity

`MainActivity.kt` is the Android entry point. It initializes the application and displays the main Compose interface.

### User Interface

The `ui` package contains Compose screens, reusable components, navigation-related UI, and theme definitions.

Main screens include:

- Dashboard
- Calendar
- Timetable
- Subjects
- Statistics
- Attendance Planner
- Examinations
- Holidays and Vacations
- Account and Backup
- Settings

### AttendanceViewModel

`AttendanceViewModel.kt` manages UI state and connects user actions to repository operations.

### AttendanceRepository

`AttendanceRepository.kt` acts as the data-access layer between the ViewModel and the database.

### AttendanceEngine

`AttendanceEngine.kt` contains the core attendance calculation and date-related business logic.

### Local Database

The `data/local` package contains the Room database, entities, DAOs, and related local data components.

### Calendar Integration

The calendar integration component handles interaction with the Android device calendar.

## 5. Project Package Structure

The main source packages are organized into:

- `data` — database, repository, and calendar-related components.
- `domain` — attendance calculation logic.
- `model` — application data models.
- `ui` — screens, components, ViewModel, and themes.

## 6. Data Flow

1. The user interacts with a Compose screen.
2. The screen invokes an action exposed by the ViewModel.
3. The ViewModel requests the required operation from the repository.
4. The repository reads or updates local data.
5. Updated data is exposed to the UI.
6. Compose observes the state and updates the interface.

## 7. Design Approach

AttendX follows a local-first approach. Attendance and academic data are stored locally on the device.

Separating the UI, ViewModel, repository, database, and attendance logic helps keep the project organized and maintainable.

---

*This documentation describes the source-code structure of the project.*
