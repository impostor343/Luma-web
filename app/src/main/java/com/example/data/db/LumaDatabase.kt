package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        CalendarItemEntity::class,
        ReminderRuleEntity::class,
        FreestyleLogEntity::class,
        SleepLogEntity::class,
        PointLedgerEntity::class,
        AlarmEntity::class,
        AlarmOutcomeEntity::class,
        DiaryEntryEntity::class,
        SeriesEntity::class,
        ReviewEntity::class,
        SemesterEntity::class,
        SubjectEntity::class,
        LectureEntity::class,
        AttendanceEntity::class,
        AttendanceHistoryEntity::class,
        SubjectResultEntity::class,
        QuoteEntity::class,
        MascotDailyStateEntity::class,
        WidgetSectionEntity::class,
        CrashReportEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LumaDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun calendarItemDao(): CalendarItemDao
    abstract fun reminderRuleDao(): ReminderRuleDao
    abstract fun freestyleLogDao(): FreestyleLogDao
    abstract fun sleepLogDao(): SleepLogDao
    abstract fun pointLedgerDao(): PointLedgerDao
    abstract fun alarmDao(): AlarmDao
    abstract fun alarmOutcomeDao(): AlarmOutcomeDao
    abstract fun diaryDao(): DiaryDao
    abstract fun reviewDao(): ReviewDao
    abstract fun seriesDao(): SeriesDao
    abstract fun collegeDao(): CollegeDao
    abstract fun quoteDao(): QuoteDao
    abstract fun mascotStateDao(): MascotStateDao
    abstract fun widgetSectionDao(): WidgetSectionDao
    abstract fun crashReportDao(): CrashReportDao

    companion object {
        private const val DB_NAME = "luma_companion_v2.db"

        /**
         * Intentional non-destructive migration example: removes legacy Bytewise tables if an
         * older install upgraded to LUMA, while preserving all user data.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS bytewise_curriculum")
                db.execSQL("DROP TABLE IF EXISTS bytewise_sync_metadata")
                db.execSQL("DROP TABLE IF EXISTS bytewise_completions")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE semesters ADD COLUMN resultPdfUri TEXT")
                db.execSQL("ALTER TABLE semesters ADD COLUMN resultPdfName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subject_results ADD COLUMN subjectName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subject_results ADD COLUMN subjectCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subject_results ADD COLUMN credits REAL NOT NULL DEFAULT 4.0")
                db.execSQL("ALTER TABLE subject_results ADD COLUMN gtuGrade TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: LumaDatabase? = null

        fun getInstance(context: Context): LumaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumaDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun createInMemory(context: Context): LumaDatabase {
            return Room.inMemoryDatabaseBuilder(context, LumaDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        }
    }
}
