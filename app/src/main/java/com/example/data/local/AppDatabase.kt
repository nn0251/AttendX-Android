package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AttendanceDao
import com.example.data.local.dao.ExamDao
import com.example.data.local.dao.HolidayDao
import com.example.data.local.dao.SubjectDao
import com.example.data.local.dao.SubjectStatusHistoryDao
import com.example.data.local.dao.TimetableDao
import com.example.data.local.dao.VacationDao
import com.example.data.local.dao.WorkingDayOverrideDao
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.HolidayEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.SubjectStatusHistoryEntity
import com.example.data.local.entity.TimetableSlotEntity
import com.example.data.local.entity.VacationEntity
import com.example.data.local.entity.WorkingDayOverrideEntity

@Database(
    entities = [
        SubjectEntity::class,
        AttendanceRecordEntity::class,
        TimetableSlotEntity::class,
        VacationEntity::class,
        HolidayEntity::class,
        WorkingDayOverrideEntity::class,
        ExamEntity::class,
        SubjectStatusHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun subjectDao(): SubjectDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun timetableDao(): TimetableDao
    abstract fun vacationDao(): VacationDao
    abstract fun holidayDao(): HolidayDao
    abstract fun workingDayOverrideDao(): WorkingDayOverrideDao
    abstract fun examDao(): ExamDao
    abstract fun subjectStatusHistoryDao(): SubjectStatusHistoryDao

    companion object {
        const val DATABASE_NAME = "attendx_database.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safely extend existing subjects table without wiping any rows
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `isCompleted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `syllabusCompletedDate` TEXT")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `reactivatedDate` TEXT")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `effectiveStartDate` TEXT")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")

                // Create vacations table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vacations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `endDate` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // Create holidays table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `holidays` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `stateRegion` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `externalEventId` TEXT,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_holidays_date` ON `holidays` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_holidays_externalEventId` ON `holidays` (`externalEventId`)")

                // Create working_day_overrides table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `working_day_overrides` (
                        `date` TEXT NOT NULL,
                        `isWorkingDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )

                // Create examinations table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `examinations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `startTime` TEXT NOT NULL,
                        `endTime` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `reminderEnabled` INTEGER NOT NULL,
                        `googleCalendarEventId` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_examinations_subjectId` ON `examinations` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_examinations_date` ON `examinations` (`date`)")

                // Create subject_status_history table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subject_status_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` INTEGER NOT NULL,
                        `eventType` TEXT NOT NULL,
                        `effectiveDate` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subject_status_history_subjectId` ON `subject_status_history` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subject_status_history_effectiveDate` ON `subject_status_history` (`effectiveDate`)")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
