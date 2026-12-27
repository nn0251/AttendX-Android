package com.example.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.ExamType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val isHolidayCalendar: Boolean,
    val isWritable: Boolean
)

data class ImportedCalendarEvent(
    val externalId: String,
    val calendarId: Long,
    val calendarName: String,
    val title: String,
    val date: LocalDate,
    val description: String,
    val isAllDay: Boolean,
    val isLikelyPublicHoliday: Boolean
)

sealed class CalendarSyncResult<out T> {
    data class Success<T>(val data: T) : CalendarSyncResult<T>()
    data object PermissionDenied : CalendarSyncResult<Nothing>()
    data class Error(val message: String) : CalendarSyncResult<Nothing>()
}

/**
 * Integrates with Android's Calendar Provider (CalendarContract) so users can read
 * synced Google Calendars (including Indian public/festival holiday calendars) and
 * optionally export AttendX examinations without requiring hardcoded OAuth secrets.
 */
class CalendarProviderHelper(private val context: Context) {

    fun hasReadPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasWritePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getAvailableCalendars(): CalendarSyncResult<List<DeviceCalendarInfo>> {
        if (!hasReadPermission()) return CalendarSyncResult.PermissionDenied

        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )

        return try {
            val calendars = mutableListOf<DeviceCalendarInfo>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val acctIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val accessIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx) ?: "Calendar"
                    val acct = cursor.getString(acctIdx) ?: ""
                    val access = cursor.getInt(accessIdx)
                    val lower = "$name $acct".lowercase()
                    val isHolidayCal = lower.contains("holiday") ||
                        lower.contains("festival") ||
                        lower.contains("india")
                    calendars.add(
                        DeviceCalendarInfo(
                            id = cursor.getLong(idIdx),
                            displayName = name,
                            accountName = acct,
                            accountType = cursor.getString(typeIdx) ?: "",
                            isHolidayCalendar = isHolidayCal,
                            isWritable = access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR
                        )
                    )
                }
            }
            CalendarSyncResult.Success(calendars.sortedByDescending { it.isHolidayCalendar })
        } catch (_: SecurityException) {
            CalendarSyncResult.PermissionDenied
        } catch (e: Exception) {
            CalendarSyncResult.Error(e.message ?: "Unable to read calendars")
        }
    }

    fun fetchEventsInRange(
        calendarId: Long,
        calendarName: String,
        fromDate: LocalDate,
        toDate: LocalDate,
        isHolidayCalendar: Boolean
    ): CalendarSyncResult<List<ImportedCalendarEvent>> {
        if (!hasReadPermission()) return CalendarSyncResult.PermissionDenied

        val zone = ZoneId.systemDefault()
        val startMillis = fromDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = toDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMillis)
        ContentUris.appendId(uriBuilder, endMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_ID
        )

        val selection = "${CalendarContract.Instances.CALENDAR_ID} = ?"
        val selectionArgs = arrayOf(calendarId.toString())

        return try {
            val events = mutableListOf<ImportedCalendarEvent>()
            val seenKeys = mutableSetOf<String>()

            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val descIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DESCRIPTION)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext()) {
                    val eventId = cursor.getLong(idIdx).toString()
                    val title = cursor.getString(titleIdx)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val begin = cursor.getLong(beginIdx)
                    val isAllDay = cursor.getInt(allDayIdx) == 1
                    val description = cursor.getString(descIdx).orEmpty()

                    // All-day events are stored in UTC midnight in Android CalendarProvider
                    val eventDate = if (isAllDay) {
                        Instant.ofEpochMilli(begin).atZone(ZoneId.of("UTC")).toLocalDate()
                    } else {
                        Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
                    }

                    val dedupKey = "$eventId:$eventDate"
                    if (!seenKeys.add(dedupKey)) continue

                    events.add(
                        ImportedCalendarEvent(
                            externalId = eventId,
                            calendarId = calendarId,
                            calendarName = calendarName,
                            title = title,
                            date = eventDate,
                            description = description,
                            isAllDay = isAllDay,
                            isLikelyPublicHoliday = isLikelyIndianOrPublicHoliday(
                                title = title,
                                description = description,
                                isHolidayCalendar = isHolidayCalendar
                            )
                        )
                    )
                }
            }

            CalendarSyncResult.Success(events)
        } catch (_: SecurityException) {
            CalendarSyncResult.PermissionDenied
        } catch (e: Exception) {
            CalendarSyncResult.Error(e.message ?: "Failed to load calendar events")
        }
    }

    /**
     * Exports an examination to a writable device/Google calendar without duplicating an
     * event that already exists with the same saved ID or identical title/day.
     */
    fun exportExamToCalendar(
        calendarId: Long,
        exam: ExamEntity,
        subjectName: String
    ): CalendarSyncResult<String> {
        if (!hasReadPermission() || !hasWritePermission()) {
            return CalendarSyncResult.PermissionDenied
        }

        val date = try {
            LocalDate.parse(exam.date)
        } catch (_: Exception) {
            return CalendarSyncResult.Error("Invalid exam date")
        }

        val title = "${exam.name} ($subjectName)"
        val zone = ZoneId.systemDefault()
        val hasStartTime = exam.startTime.matches(Regex("\\d{2}:\\d{2}"))
        val hasEndTime = exam.endTime.matches(Regex("\\d{2}:\\d{2}"))

        val (startMillis, endMillis, allDay) = if (hasStartTime) {
            val startTime = LocalTime.parse(exam.startTime)
            val endTime = if (hasEndTime) LocalTime.parse(exam.endTime) else startTime.plusHours(2)
            val s = date.atTime(startTime).atZone(zone).toInstant().toEpochMilli()
            val e = date.atTime(endTime).atZone(zone).toInstant().toEpochMilli().coerceAtLeast(s + 3600_000L)
            Triple(s, e, 0)
        } else {
            val utc = ZoneId.of("UTC")
            val s = date.atStartOfDay(utc).toInstant().toEpochMilli()
            val e = date.plusDays(1).atStartOfDay(utc).toInstant().toEpochMilli()
            Triple(s, e, 1)
        }

        return try {
            // Check if saved event ID still exists in provider
            if (!exam.googleCalendarEventId.isNullOrBlank()) {
                val existingId = exam.googleCalendarEventId.toLongOrNull()
                if (existingId != null && eventExists(existingId)) {
                    return CalendarSyncResult.Success(existingId.toString())
                }
            }

            // Also avoid duplicates by title + exact start timestamp
            val duplicateId = findEventIdByTitleAndStart(calendarId, title, startMillis)
            if (duplicateId != null) {
                return CalendarSyncResult.Success(duplicateId.toString())
            }

            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, title)
                put(
                    CalendarContract.Events.DESCRIPTION,
                    buildString {
                        append(ExamType.fromString(exam.type).displayName)
                        if (exam.notes.isNotBlank()) {
                            append("\n")
                            append(exam.notes)
                        }
                        append("\nExported from AttendX")
                    }
                )
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.ALL_DAY, allDay)
                put(
                    CalendarContract.Events.EVENT_TIMEZONE,
                    if (allDay == 1) "UTC" else TimeZone.getDefault().id
                )
            }

            val insertedUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val newId = insertedUri?.lastPathSegment
                ?: return CalendarSyncResult.Error("Calendar did not return an event ID")
            CalendarSyncResult.Success(newId)
        } catch (_: SecurityException) {
            CalendarSyncResult.PermissionDenied
        } catch (e: Exception) {
            CalendarSyncResult.Error(e.message ?: "Unable to export exam to calendar")
        }
    }

    private fun eventExists(eventId: Long): Boolean {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        return context.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Events._ID),
            "${CalendarContract.Events.DELETED} = 0",
            null,
            null
        )?.use { it.moveToFirst() } ?: false
    }

    private fun findEventIdByTitleAndStart(calendarId: Long, title: String, startMillis: Long): Long? {
        return context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            arrayOf(CalendarContract.Events._ID),
            "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.TITLE} = ? AND ${CalendarContract.Events.DTSTART} = ? AND ${CalendarContract.Events.DELETED} = 0",
            arrayOf(calendarId.toString(), title, startMillis.toString()),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }

    companion object {
        private val PERSONAL_EXCLUSION_KEYWORDS = listOf(
            "birthday", "anniversary", "meeting", "call", "reminder", "appointment", "doctor", "gym", "dentist", "invoice", "bill"
        )

        private val HOLIDAY_KEYWORDS = listOf(
            "holiday", "republic day", "independence day", "gandhi jayanti", "diwali", "deepavali",
            "holi", "eid", "christmas", "good friday", "dussehra", "vijayadashami", "navratri",
            "ganesh chaturthi", "pongal", "makar sankranti", "ugadi", "gudi padwa", "onam",
            "baisakhi", "vaisakhi", "raksha bandhan", "janmashtami", "mahashivratri", "ram navami",
            "buddha purnima", "mahavir jayanti", "guru nanak", "ambedkar jayanti", "muharram",
            "milad", "chhath", "bihu", "durga puja", "lohri", "may day", "labour day",
            "new year", "observance"
        )

        fun isLikelyIndianOrPublicHoliday(
            title: String,
            description: String,
            isHolidayCalendar: Boolean
        ): Boolean {
            val lowerTitle = title.lowercase()
            val lowerDesc = description.lowercase()
            if (PERSONAL_EXCLUSION_KEYWORDS.any { lowerTitle.contains(it) }) return false
            if (isHolidayCalendar) return true
            if (lowerDesc.contains("public holiday") || lowerDesc.contains("gazetted holiday") || lowerDesc.contains("national holiday")) {
                return true
            }
            return HOLIDAY_KEYWORDS.any { lowerTitle.contains(it) }
        }
    }
}
