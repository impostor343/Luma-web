package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface CalendarItemDao {
    @Query("SELECT * FROM calendar_items ORDER BY dateIso ASC, COALESCE(startMinute, 0) ASC")
    fun observeAll(): Flow<List<CalendarItemEntity>>

    @Query("SELECT * FROM calendar_items WHERE dateIso = :dateIso ORDER BY COALESCE(startMinute, 0) ASC")
    fun observeForDate(dateIso: String): Flow<List<CalendarItemEntity>>

    @Query("SELECT * FROM calendar_items WHERE isDeadline = 1 AND isCompleted = 0 ORDER BY dateIso ASC")
    fun observeActiveDeadlines(): Flow<List<CalendarItemEntity>>

    @Query("SELECT * FROM calendar_items")
    suspend fun getAll(): List<CalendarItemEntity>

    @Query("SELECT * FROM calendar_items WHERE id = :id")
    suspend fun getById(id: Long): CalendarItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CalendarItemEntity): Long

    @Query("DELETE FROM calendar_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE calendar_items SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategory(oldCategoryId: Long, newCategoryId: Long?)
}

@Dao
interface ReminderRuleDao {
    @Query("SELECT * FROM reminder_rules")
    fun observeAll(): Flow<List<ReminderRuleEntity>>

    @Query("SELECT * FROM reminder_rules WHERE calendarItemId = :itemId")
    suspend fun getForItem(itemId: Long): List<ReminderRuleEntity>

    @Query("SELECT * FROM reminder_rules")
    suspend fun getAll(): List<ReminderRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: ReminderRuleEntity): Long

    @Query("DELETE FROM reminder_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminder_rules WHERE calendarItemId = :itemId")
    suspend fun deleteForItem(itemId: Long)
}

@Dao
interface FreestyleLogDao {
    @Query("SELECT * FROM freestyle_logs ORDER BY startMillis DESC")
    fun observeAll(): Flow<List<FreestyleLogEntity>>

    @Query("SELECT * FROM freestyle_logs WHERE dateIso = :dateIso ORDER BY startMillis ASC")
    fun observeForDate(dateIso: String): Flow<List<FreestyleLogEntity>>

    @Query("SELECT * FROM freestyle_logs")
    suspend fun getAll(): List<FreestyleLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: FreestyleLogEntity): Long

    @Query("DELETE FROM freestyle_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SleepLogDao {
    @Query("SELECT * FROM sleep_logs ORDER BY startMillis DESC")
    fun observeAll(): Flow<List<SleepLogEntity>>

    @Query("SELECT * FROM sleep_logs WHERE isOpen = 1 LIMIT 1")
    fun observeActiveSession(): Flow<SleepLogEntity?>

    @Query("SELECT * FROM sleep_logs")
    suspend fun getAll(): List<SleepLogEntity>

    @Query("SELECT * FROM sleep_logs WHERE id = :id")
    suspend fun getById(id: Long): SleepLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: SleepLogEntity): Long

    @Query("DELETE FROM sleep_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PointLedgerDao {
    @Query("SELECT * FROM point_ledger ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<PointLedgerEntity>>

    @Query("SELECT * FROM point_ledger WHERE dateIso = :dateIso ORDER BY timestampMillis DESC")
    fun observeForDate(dateIso: String): Flow<List<PointLedgerEntity>>

    @Query("SELECT * FROM point_ledger")
    suspend fun getAll(): List<PointLedgerEntity>

    @Query("SELECT * FROM point_ledger WHERE sourceKey = :sourceKey LIMIT 1")
    suspend fun getBySourceKey(sourceKey: String): PointLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entry: PointLedgerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PointLedgerEntity): Long

    @Query("UPDATE point_ledger SET isReversed = 1, reversedByKey = :reversedByKey WHERE sourceKey = :sourceKey")
    suspend fun markReversed(sourceKey: String, reversedByKey: String)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms")
    suspend fun getAll(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AlarmOutcomeDao {
    @Query("SELECT * FROM alarm_outcomes ORDER BY scheduledMillis DESC")
    fun observeAll(): Flow<List<AlarmOutcomeEntity>>

    @Query("SELECT * FROM alarm_outcomes")
    suspend fun getAll(): List<AlarmOutcomeEntity>

    @Query("SELECT * FROM alarm_outcomes WHERE occurrenceKey = :key LIMIT 1")
    suspend fun getByOccurrenceKey(key: String): AlarmOutcomeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(outcome: AlarmOutcomeEntity): Long
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY dateIso DESC, minuteOfDay DESC")
    fun observeAll(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries")
    suspend fun getAll(): List<DiaryEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntryEntity): Long

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews ORDER BY dateIso DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeForSeries(seriesId: Long): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews")
    suspend fun getAll(): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: ReviewEntity): Long

    @Query("DELETE FROM reviews WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SeriesDao {
    @Query("SELECT * FROM series_library ORDER BY title ASC")
    fun observeAll(): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series_library")
    suspend fun getAll(): List<SeriesEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(series: SeriesEntity): Long

    @Query("DELETE FROM series_library WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CollegeDao {
    @Query("SELECT * FROM semesters ORDER BY isActive DESC, semesterNumber DESC")
    fun observeSemesters(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters")
    suspend fun getSemesters(): List<SemesterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSemester(semester: SemesterEntity): Long

    @Query("UPDATE semesters SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
    suspend fun setActiveSemester(activeId: Long)

    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects")
    suspend fun getSubjects(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubject(subject: SubjectEntity): Long

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubject(id: Long)

    @Query("SELECT * FROM lectures ORDER BY dayOfWeek ASC, startMinute ASC")
    fun observeLectures(): Flow<List<LectureEntity>>

    @Query("SELECT * FROM lectures")
    suspend fun getLectures(): List<LectureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLecture(lecture: LectureEntity): Long

    @Query("DELETE FROM lectures WHERE id = :id")
    suspend fun deleteLecture(id: Long)

    @Query("SELECT * FROM attendance ORDER BY dateIso DESC")
    fun observeAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance")
    suspend fun getAttendance(): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE semesterId = :semesterId AND lectureId = :lectureId AND dateIso = :dateIso LIMIT 1")
    suspend fun findAttendance(semesterId: Long, lectureId: Long, dateIso: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(attendance: AttendanceEntity): Long

    @Query("SELECT * FROM attendance_history ORDER BY changedAtMillis DESC")
    fun observeAttendanceHistory(): Flow<List<AttendanceHistoryEntity>>

    @Query("SELECT * FROM attendance_history")
    suspend fun getAttendanceHistory(): List<AttendanceHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceHistory(history: AttendanceHistoryEntity): Long

    @Query("SELECT * FROM subject_results")
    fun observeResults(): Flow<List<SubjectResultEntity>>

    @Query("SELECT * FROM subject_results")
    suspend fun getResults(): List<SubjectResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResult(result: SubjectResultEntity): Long

    @Query("DELETE FROM subject_results WHERE id = :id")
    suspend fun deleteResult(id: Long)

    @Query("UPDATE semesters SET resultPdfUri = :pdfUri, resultPdfName = :pdfName WHERE id = :semesterId")
    suspend fun updateSemesterResultPdf(semesterId: Long, pdfUri: String?, pdfName: String)
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY isBuiltIn ASC, id ASC")
    fun observeAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes")
    suspend fun getAll(): List<QuoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(quote: QuoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(quotes: List<QuoteEntity>)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun count(): Int
}

@Dao
interface MascotStateDao {
    @Query("SELECT * FROM mascot_daily_states ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<MascotDailyStateEntity>>

    @Query("SELECT * FROM mascot_daily_states")
    suspend fun getAll(): List<MascotDailyStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: MascotDailyStateEntity)
}

@Dao
interface WidgetSectionDao {
    @Query("SELECT * FROM widget_sections ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<WidgetSectionEntity>>

    @Query("SELECT * FROM widget_sections ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<WidgetSectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(section: WidgetSectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sections: List<WidgetSectionEntity>)

    @Query("DELETE FROM widget_sections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM widget_sections")
    suspend fun count(): Int
}

@Dao
interface CrashReportDao {
    @Query("SELECT * FROM crash_reports ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CrashReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: CrashReportEntity): Long

    @Query("DELETE FROM crash_reports")
    suspend fun clearAll()
}
