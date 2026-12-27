# AttendX — Database Documentation

## 1. Overview

AttendX uses Room, an abstraction layer over SQLite, to store attendance and academic information locally on the device.

The database is designed to keep related information organized and provide structured access through Data Access Objects (DAOs).

**Database name:** `attendx_database.db`

**Current database version:** 2

## 2. Database Entities

The Room database contains eight entities.

| Entity | Table | Purpose |
|---|---|---|
| SubjectEntity | `subjects` | Stores subject details, targets and lifecycle information. |
| AttendanceRecordEntity | `attendance_records` | Stores attendance records for subjects and dates. |
| TimetableSlotEntity | `timetable_slots` | Stores subject schedules, weekdays and timings. |
| VacationEntity | `vacations` | Stores vacation periods and related notes. |
| HolidayEntity | `holidays` | Stores holidays, their sources and confirmation status. |
| WorkingDayOverrideEntity | `working_day_overrides` | Stores date-specific working-day settings. |
| ExamEntity | `examinations` | Stores examination schedules and related details. |
| SubjectStatusHistoryEntity | `subject_status_history` | Stores subject completion and reactivation history. |

## 3. Relationships and Data Integrity

Attendance records, timetable slots and examinations are associated with subjects through `subjectId`.

Examinations and subject status history also define foreign-key relationships with the subjects table.

The database uses foreign-key constraints with cascading deletion for dependent records.

Indexes are defined on frequently queried columns, including subject IDs and dates, to support database queries.

## 4. Data Access Objects (DAOs)

AttendX uses separate DAOs to access each database entity.

| DAO | Responsibility |
|---|---|
| SubjectDao | Subject creation, updates, deletion and retrieval. |
| AttendanceDao | Attendance record management and date-based queries. |
| TimetableDao | Timetable slot management and retrieval. |
| VacationDao | Vacation period management. |
| HolidayDao | Holiday retrieval, confirmation-related queries and updates. |
| WorkingDayOverrideDao | Date-specific working-day overrides. |
| ExamDao | Examination record management. |
| SubjectStatusHistoryDao | Subject lifecycle history management. |

DAOs use Kotlin Flow for observable database queries and suspend functions for asynchronous database operations.

## 5. Database Migration

The current database version is 2.

AttendX includes a migration from version 1 to version 2 through `MIGRATION_1_2` in `AppDatabase.kt`.

The migration:

- Adds subject completion and lifecycle-related columns.
- Creates the vacations table.
- Creates the holidays table.
- Creates the working-day overrides table.
- Creates the examinations table.
- Creates the subject status history table.
- Adds the required indexes and foreign-key relationships.

The migration is designed to preserve existing subject, attendance and timetable records rather than deleting user data.

## 6. Migration Testing

`DatabaseMigrationTest.kt` verifies the version 1 to version 2 migration.

The test creates a version 1 SQLite database containing existing subject, attendance and timetable records, then opens it using the version 2 Room database.

It verifies that:

- Existing subject information is preserved.
- Existing attendance records remain available.
- Existing timetable information remains available.
- Newly introduced tables support database operations.
- A fresh database starts without sample records.

## 7. User Preferences

AttendX also uses Jetpack DataStore Preferences for application settings.

The preferences are stored separately from the Room database.

They include:

- Theme mode.
- Global attendance target.
- Selected state.
- Selected device calendar ID and name.
- Examination reminder preference.
- Last synchronization timestamp.

## 8. Local Data Approach

AttendX follows a local-first data storage approach.

Room stores structured academic and attendance records, while DataStore stores application preferences.

This keeps the application's core data available locally without requiring a mandatory user account.

---

*This document describes the Room database and local preference implementation in AttendX.*
