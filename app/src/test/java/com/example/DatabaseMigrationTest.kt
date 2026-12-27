package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.HolidayEntity
import com.example.data.local.entity.VacationEntity
import com.example.data.local.entity.WorkingDayOverrideEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {

    @Test
    fun migration1To2_preservesExistingUserData_andCreatesNewTables() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // 1. Create a real v1 SQLite database using public SupportSQLiteOpenHelper API
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `subjects` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `code` TEXT NOT NULL,
                            `targetPercentage` REAL NOT NULL,
                            `colorHex` TEXT NOT NULL,
                            `faculty` TEXT NOT NULL,
                            `room` TEXT NOT NULL,
                            `notes` TEXT NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `attendance_records` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `subjectId` INTEGER NOT NULL,
                            `date` TEXT NOT NULL,
                            `status` TEXT NOT NULL,
                            `timeSlot` TEXT NOT NULL,
                            `note` TEXT NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_subjectId` ON `attendance_records` (`subjectId`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_date` ON `attendance_records` (`date`)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `timetable_slots` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `subjectId` INTEGER NOT NULL,
                            `dayOfWeek` INTEGER NOT NULL,
                            `startTime` TEXT NOT NULL,
                            `endTime` TEXT NOT NULL,
                            `room` TEXT NOT NULL,
                            FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_slots_subjectId` ON `timetable_slots` (`subjectId`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_slots_dayOfWeek` ON `timetable_slots` (`dayOfWeek`)")

                    // Insert genuine v1 user data
                    db.execSQL(
                        "INSERT INTO `subjects` (`id`, `name`, `code`, `targetPercentage`, `colorHex`, `faculty`, `room`, `notes`, `createdAt`) " +
                            "VALUES (1, 'Operating Systems', 'CS301', 75.0, '#10B981', 'Dr. Rao', 'B-204', 'Core', 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO `attendance_records` (`id`, `subjectId`, `date`, `status`, `timeSlot`, `note`, `timestamp`) " +
                            "VALUES (1, 1, '2026-02-10', 'PRESENT', '09:00', '', 1700000001000)"
                    )
                    db.execSQL(
                        "INSERT INTO `timetable_slots` (`id`, `subjectId`, `dayOfWeek`, `startTime`, `endTime`, `room`) " +
                            "VALUES (1, 1, 2, '09:00', '10:00', 'B-204')"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        helper.writableDatabase.close()
        helper.close()

        // 2. Open with Room v2 — Room executes MIGRATION_1_2 and validates the entire schema
        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            val subjects = roomDb.subjectDao().getAllSubjects().first()
            assertEquals(1, subjects.size)
            assertEquals("Operating Systems", subjects.first().name)
            assertEquals(false, subjects.first().isCompleted)

            val records = roomDb.attendanceDao().getAllRecords().first()
            assertEquals(1, records.size)
            assertEquals("PRESENT", records.first().status)

            val slots = roomDb.timetableDao().getAllSlots().first()
            assertEquals(1, slots.size)
            assertEquals("09:00", slots.first().startTime)

            // Verify new tables work cleanly
            roomDb.vacationDao().insertVacation(
                VacationEntity(name = "Summer Break", startDate = "2026-05-01", endDate = "2026-05-31")
            )
            assertEquals(1, roomDb.vacationDao().getAllVacations().first().size)

            roomDb.holidayDao().insertHoliday(
                HolidayEntity(date = "2026-08-15", name = "Independence Day")
            )
            assertEquals(1, roomDb.holidayDao().getConfirmedHolidays().first().size)

            roomDb.workingDayOverrideDao().upsertOverride(
                WorkingDayOverrideEntity(date = "2026-03-01", isWorkingDay = true)
            )
            assertEquals(1, roomDb.workingDayOverrideDao().getAllOverrides().first().size)

            roomDb.examDao().insertExam(
                ExamEntity(subjectId = 1, name = "Midterm", type = "MIDTERM", date = "2026-03-20")
            )
            assertEquals(1, roomDb.examDao().getAllExams().first().size)
        } finally {
            roomDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun freshDatabase_containsNoSampleData() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertTrue(db.subjectDao().getAllSubjects().first().isEmpty())
            assertTrue(db.attendanceDao().getAllRecords().first().isEmpty())
            assertTrue(db.timetableDao().getAllSlots().first().isEmpty())
            assertTrue(db.vacationDao().getAllVacations().first().isEmpty())
            assertTrue(db.holidayDao().getAllHolidays().first().isEmpty())
            assertTrue(db.examDao().getAllExams().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
