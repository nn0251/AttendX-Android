# AttendX

### Android Attendance & Academic Management

[![Android Build](https://github.com/nn0251/AttendX-Android/actions/workflows/android.yml/badge.svg)](https://github.com/nn0251/AttendX-Android/actions/workflows/android.yml)

AttendX is an Android application designed to help students track attendance and organize their academic activities in one place.

The project focuses on simplifying attendance management through a clean interface, academic planning tools, calendar integration and configurable attendance rules.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/Home%20page.png" width="250" alt="AttendX Home Page" />
  <img src="docs/screenshots/calander.png" width="250" alt="Attendance Calendar" />
</p>

<p align="center">
  <img src="docs/screenshots/timetable.png" width="250" alt="Timetable" />
  <img src="docs/screenshots/subjects.png" width="250" alt="Subjects" />
</p>

<p align="center">
  <img src="docs/screenshots/more%20manu.png" width="250" alt="More Menu" />
  <img src="docs/screenshots/exams.png" width="250" alt="Examinations" />
</p>

<p align="center">
  <img src="docs/screenshots/holidays.png" width="250" alt="Holidays and Vacations" />
  <img src="docs/screenshots/setting.png" width="250" alt="Settings" />
</p>

---

## Features

### Academic Management

- Attendance tracking and monitoring.
- Attendance calendar.
- Timetable management.
- Subject management.
- Attendance statistics.

### Planning & Organization

- Attendance Planner.
- Examination management.
- Holiday and vacation management.
- Sunday exclusion with individual overrides.
- Configurable attendance calculation rules.

### Interface & Experience

- Dark and light themes.
- Floating pill-style bottom navigation.
- Dedicated sections for academic management tools.
- Material Design 3 interface.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Application development |
| Jetpack Compose | UI development |
| Material 3 | Design system |
| Room | Local database |
| Gradle | Build automation |
| GitHub Actions | Continuous integration |

---

## Technical Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Attendance Logic](docs/ATTENDANCE-LOGIC.md)
- [Database](docs/DATABASE.md)

---

## Application Structure

```text
AttendX-Android/
│
├── .github/
│   └── workflows/
│       └── android.yml
│
├── app/
│   └── src/
│
├── docs/
│   └── screenshots/
│
├── gradle/
├── .env.example
├── .gitignore
├── README.md
├── build.gradle.kts
├── gradle.properties
├── gradlew
└── settings.gradle.kts
```

---

## Attendance Calculation

AttendX uses configurable attendance rules to make attendance calculations more meaningful.

The attendance system accounts for:

- Sundays, which are excluded by default unless individually overridden.
- Confirmed holidays and vacations.
- Holiday suggestions, which require confirmation before being treated as holidays.
- Overlapping vacation periods without double-counting.
- Days without scheduled classes, which should not automatically count as absences.
- Subject activity and syllabus-related dates.

These rules are intended to provide more accurate attendance calculations based on the student's academic schedule.

---

## Data & Privacy

AttendX follows a local-first approach.

- Basic app usage does not require a mandatory account.
- Room provides local database storage.
- Calendar access is permission-based.
- Holiday import uses calendar read permission.
- Calendar export requires relevant permission when initiated by the user.

Cloud synchronization and backup should not be considered available unless separately configured and implemented.

---

## Continuous Integration

AttendX uses GitHub Actions to automate the Android build process.

The workflow performs the following tasks:

1. Checks out the repository.
2. Sets up Java 21.
3. Sets up the Android SDK.
4. Configures Gradle.
5. Runs unit tests.
6. Builds the debug APK.
7. Uploads the APK as a workflow artifact.

The generated debug APK can be downloaded from the Artifacts section of a successful GitHub Actions run.

---

## Building the Project

### Requirements

- JDK 21
- Android SDK
- Gradle wrapper included in the repository

### Clone the repository

```bash
git clone https://github.com/nn0251/AttendX-Android.git
```

### Open the project directory

```bash
cd AttendX-Android
```

### Run unit tests

```bash
./gradlew :app:testDebugUnitTest
```

### Build the debug APK

```bash
./gradlew :app:assembleDebug
```

The generated APK is normally available at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Current Limitations

AttendX is an evolving project. Some capabilities may require further development or testing.

- Cloud backup and synchronization are not configured as complete services.
- Account-related functionality may be limited.
- Notification scheduling and other future enhancements require further implementation.
- Features and behaviour may change as development continues.

---

## Development Approach

AttendX was developed through an AI-assisted workflow using Google AI Studio.

Development involved:

- Defining application requirements.
- Making product and interface decisions.
- Planning features and attendance rules.
- Reviewing and refining generated code.
- Managing project files and source code.
- Troubleshooting build issues.
- Configuring GitHub Actions for automated testing and APK generation.

AI assistance was used during development, alongside human direction, review and project management.

---

## Project Status

**Ongoing development**

AttendX is a student Android development project. Its source code, build workflow and documentation are maintained in this repository.

---

**Repository:** [nn0251/AttendX-Android](https://github.com/nn0251/AttendX-Android)
