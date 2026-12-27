# AttendX — Attendance Logic

## 1. Overview

AttendX uses a centralized attendance calculation engine implemented in `AttendanceEngine.kt`.

The engine contains the core business rules for attendance percentages, expected class dates, date exclusions, subject lifecycle management, and future attendance simulations.

It is implemented in pure Kotlin, allowing its calculation logic to be tested independently of the Android UI.

## 2. Attendance Records and Statistics

Attendance records are maintained separately for individual subjects and dates.

The engine calculates:

- Present classes
- Absent classes
- Holiday records
- Excluded attendance records
- Expected class dates

Present and absent records form the effective attendance total. Holiday records and excluded records are tracked separately.

**Attendance Percentage:**

`(Present Classes / (Present Classes + Absent Classes)) × 100`

If there are no effective classes, the attendance percentage is 0%, not 100%.

## 3. Expected Class Dates

The engine determines whether a date should count as an expected class date.

A date qualifies when:

1. A timetable slot exists for that subject on the weekday.
2. The date is not excluded by a vacation or confirmed holiday.
3. The date is not a Sunday, unless specifically overridden as a working day.
4. The subject is active on that date.

Unscheduled days are not counted as expected classes or automatic absences.

## 4. Sundays, Holidays and Vacations

### Sundays

Sundays are excluded by default.

A specific Sunday can be marked as a working day through an individual date override. A scheduled subject class is still required for that date to count.

### Holidays

Only confirmed holidays affect expected class calculations.

- Suggested holidays do not exclude classes.
- Rejected holidays do not exclude classes.
- Confirmed holidays exclude the date.
- Multiple confirmed holidays on the same date exclude that date only once.

### Vacations

Vacation date ranges exclude covered dates from expected classes.

Overlapping or adjacent vacation ranges are merged when calculating distinct vacation days, preventing duplicate counting.

If attendance records exist on excluded dates, they are preserved in the database but excluded from effective present and absent statistics.

## 5. Subject Lifecycle

The attendance engine supports subject-specific activity periods.

- **Effective start date:** Classes before this date are not expected.
- **Completion date:** The completion date itself can still count, but later classes are no longer expected.
- **Reactivation date:** Expected classes resume on and after the reactivation date.

These rules apply independently to each subject.

## 6. Overall Attendance Statistics

Overall attendance is calculated by aggregating raw present and absent counts across subjects rather than averaging individual subject percentages.

The engine also identifies subjects that are above or below their attendance targets.

## 7. Attendance Planner and Simulation

The engine provides future attendance simulations using:

- Current present classes
- Current effective class total
- Additional classes attended
- Additional classes missed
- Target attendance percentage

The simulation calculates the projected percentage, percentage change, safe additional absences, and classes needed to reach the target.

It also identifies when a target is impossible to reach, such as 100% attendance after an absence has already been recorded.

## 8. Examinations

Examinations are handled separately from attendance calculations.

Exam records can appear in monthly summaries, but they do not increase or decrease attendance percentages.

## 9. Testing

`AttendanceEngineTest.kt` contains unit tests covering important calculation rules, including:

- Sunday exclusions and working-day overrides
- Overlapping vacation ranges
- Suggested, rejected, and confirmed holidays
- Subject completion and reactivation
- Examination independence
- Future attendance simulations
- Invalid date ranges
- Zero-class attendance calculations

These tests help verify that attendance rules behave consistently.

---

*This document describes the attendance calculation logic implemented in AttendX.*
