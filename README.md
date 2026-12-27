# AttendX

### Your attendance. Your academics. One place.

AttendX is an Android attendance and academic management application designed to help students track attendance, manage timetables, organize examinations and plan their academic schedules.

Built with a focus on simplicity, consistency and a local-first experience.

---

## Features

- **Attendance Tracking** — Record and monitor subject-wise attendance.
- **Smart Attendance Engine** — Consistent attendance calculations across the application.
- **Calendar** — View academic schedules, attendance and important dates.
- **Timetable Management** — Organize scheduled classes.
- **Attendance Planner** — Understand attendance requirements and plan future attendance.
- **Holiday Management** — Manage confirmed holidays and vacation periods.
- **Examination Manager** — Organize internal, practical, midterm and final examinations.
- **Subject Management** — Track subjects and syllabus completion.
- **Statistics** — View overall and subject-wise attendance information.
- **Local-first Storage** — Use the application without mandatory account registration.
- **Floating Navigation** — A modern four-tab navigation interface.

## Technology Stack

The project uses the following Android development technologies and tools:

- Kotlin
- Android SDK
- Jetpack Compose
- Material 3
- Room Database
- Gradle
- GitHub Actions

## Application Structure

The application is organized around these primary sections:

| Section | Purpose |
|---|---|
| Home | Attendance overview and daily classes |
| Calendar | Academic calendar and attendance |
| Timetable | Scheduled classes |
| Subjects | Subject-wise attendance and details |
| More | Statistics, examinations, holidays, planner and settings |

## Attendance Calculation

AttendX uses a centralized attendance calculation engine to maintain consistent results across its different screens.

Its calculation rules account for:

- Scheduled classes
- Sunday exclusions and working-day overrides
- Confirmed holidays
- Vacation periods
- Subject completion and reactivation dates

Examinations and unscheduled days are kept separate from attendance calculations.

## Data and Privacy

AttendX follows a local-first approach.

- Account registration is not mandatory.
- Attendance records are stored locally using Room.
- Calendar access is permission-based.
- Imported calendar events require user confirmation before being treated as holidays.

Cloud backup and synchronization are not currently configured.

## Development Approach

AttendX was developed through an AI-assisted development workflow using Google AI Studio, with GitHub for source control and automated Android builds.

The product direction, feature requirements, UI decisions, attendance rules and implementation reviews were guided through an iterative development process.

AI tools assisted with code generation and implementation, while project changes were reviewed and refined through testing and validation.

## Current Limitations

- Firebase authentication and cloud synchronization are not configured.
- Scheduled examination notifications are not yet implemented.
- Google Calendar integration depends on the calendars available and synchronized on the Android device.
- Visual and interactive behaviour should be validated on a physical Android device.

## Building the Project

The project uses Gradle and the Android build system.

To build a debug APK from a compatible development environment:

```bash
./gradlew assembleDebug
```

On Windows:

```bat
gradlew.bat assembleDebug
```

The generated APK is normally located at:

```text
app/build/outputs/apk/debug/
```

Build requirements and configuration should be checked against the project's Gradle files.

## Project Goals

AttendX aims to make everyday academic management simpler by bringing attendance tracking, timetable organization, examinations and academic planning into one application.

## License

No open-source license has been selected yet. All rights are reserved by the project owner unless a license is added.
