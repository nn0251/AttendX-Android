# AttendX — Attendance Logic

## 1. Overview

AttendX uses a dedicated attendance engine to calculate attendance statistics and help students understand their attendance status.

The core calculation logic is separated from the user interface so that attendance rules can be tested independently.

## 2. Attendance Records

Attendance information is maintained for individual subjects and dates.

The attendance system uses recorded attendance data to calculate statistics and display attendance information.

## 3. Attendance Calculation

Attendance percentage is calculated using:

Attendance Percentage = (Classes Attended / Total Classes Held) × 100

The calculation is based on valid attendance records.

## 4. Date-Based Rules

The attendance engine considers date-related conditions when determining expected classes.

These include:

- Sundays and their individual overrides.
- Confirmed holidays.
- Confirmed vacations.
- Subject activity periods.
- Timetable schedules.
- Unscheduled dates.

Suggested holidays are not automatically treated as confirmed exclusions.

## 5. Attendance Planner

The Attendance Planner helps students understand how future attendance decisions may affect their attendance percentage.

It supports attendance-related simulations using the available attendance data and calculation rules.

## 6. Statistics

Attendance statistics provide an overview of attendance records and calculated percentages.

The results depend on the available subject and attendance data.

## 7. Testing

The attendance calculation logic is covered by unit tests to help verify calculation behaviour and date-related rules.

---

*This document describes the attendance logic implemented in AttendX.*
