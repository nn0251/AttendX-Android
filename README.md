# AttendX

**An Android attendance and academic management application.**

[![AttendX Android Build](https://github.com/nn0251/AttendX-Android/actions/workflows/android.yml/badge.svg)](https://github.com/nn0251/AttendX-Android/actions/workflows/android.yml)

AttendX is an Android application designed to help students manage attendance and organize important academic information in one place. It brings together attendance tracking, calendars, timetables, subjects, examinations and academic planning in a clean interface.

## Screenshots

<p align="center">
  <img src="Home%20page.png" width="250" alt="AttendX Home Page" />
  <img src="calander.png" width="250" alt="Attendance Calendar" />
</p>

<p align="center">
  <img src="timetable.png" width="250" alt="Timetable" />
  <img src="subjects.png" width="250" alt="Subjects" />
</p>

<p align="center">
  <img src="more%20manu.png" width="250" alt="More Menu" />
  <img src="exams.png" width="250" alt="Examinations" />
</p>

<p align="center">
  <img src="holidays.png" width="250" alt="Holidays and Vacations" />
  <img src="setting.png" width="250" alt="Settings" />
</p>

## Features

- **Attendance Tracking:** Record and monitor attendance.
- **Attendance Calendar:** View attendance information through a calendar interface.
- **Timetable:** Organize class schedules.
- **Subject Management:** Manage academic subjects.
- **Statistics:** View attendance-related statistics.
- **Attendance Planner:** Plan attendance and evaluate attendance scenarios.
- **Examinations:** Organize examination-related information.
- **Holidays and Vacations:** Manage holidays and vacation periods.
- **Account and Backup:** Access account and backup-related settings.
- **Theme Support:** Dark and light appearance options.
- **Floating Navigation:** Navigate through the application using a floating pill-style bottom navigation bar.

## Technology Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Design System:** Material 3
- **Local Database:** Room
- **Build System:** Gradle
- **Automation:** GitHub Actions

## Project Structure

```text
AttendX-Android/
├── .github/
│   └── workflows/
│       └── android.yml
├── app/
│   └── src/
├── gradle/
├── .env.example
├── .gitignore
├── README.md
├── build.gradle.kts
├── gradle.properties
├── gradlew
└── settings.gradle.kts
```

## Attendance Calculation

AttendX uses attendance rules designed to make attendance calculations more meaningful.

The planned and implemented rules include:

- Sundays can be excluded from attendance calculations by default, with individual overrides.
- Confirmed holidays and vacations can be excluded from attendance calculations.
- Suggested holidays are not treated as confirmed until accepted.
- Overlapping vacation periods should not be counted twice.
- Days without scheduled classes should not automatically be treated as absences.
- Subject activity and syllabus-related dates can affect attendance calculations.

Actual behaviour depends on the implemented app version and its configured data.

## Privacy and Data

AttendX is designed around local-first usage.

- A mandatory user account is not required for basic local usage.
- Room is used for local database storage.
- Calendar access is permission-based.
- Holiday import uses calendar read access.
- Calendar export or other write operations require the relevant permission when the user initiates them.

Cloud backup and synchronization should not be considered available unless separately configured and implemented.

## Building the Project

### Requirements

- Android Studio or another compatible Android development environment.
- JDK 21.
- Android SDK.
- Gradle wrapper included in the repository.

### Build using Gradle

Clone the repository:

```bash
git clone https://github.com/nn0251/AttendX-Android.git
```

Open the project directory:

```bash
cd AttendX-Android
```

Run unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

The generated APK is normally located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `gradlew.bat` if available, or run the commands through a compatible shell.

## Continuous Integration

This repository uses GitHub Actions to automate the Android build process.

The workflow is configured to:

- Set up Java and the Android SDK.
- Prepare the Gradle environment.
- Run unit tests.
- Build the debug APK.
- Upload the generated APK as a workflow artifact.

The build status badge at the top links to the workflow.

## Current Limitations

AttendX is an evolving project. Not every planned feature is necessarily available in the current build.

- Cloud synchronization and backup are not configured as complete services.
- Some account and backup functionality may be limited.
- Notification scheduling and other future enhancements require separate implementation and testing.

## Development

AttendX was developed through an AI-assisted workflow using Google AI Studio.

The project involved defining product requirements, making UI and feature decisions, reviewing generated code, managing source files, troubleshooting builds and configuring GitHub Actions.

AI assistance was used during development; the project should not be represented as entirely hand-written code.

## Project Status

**An ongoing Android development project.**

The repository contains the Android source code and an automated build workflow. Features and behaviour may evolve as development continues.

---

*Built as a student Android development project.*
