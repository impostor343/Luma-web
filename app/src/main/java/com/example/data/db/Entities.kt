package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object CalendarItemType {
    const val EVENT = "EVENT"
    const val SCHEDULE = "SCHEDULE"
    const val TASK = "TASK"
    const val REMINDER = "REMINDER"
}

object ReminderUnit {
    const val MINUTES = "MINUTES"
    const val HOURS = "HOURS"
    const val DAYS = "DAYS"
}

object ReminderTiming {
    const val BEFORE = "BEFORE"
    const val AT_START = "AT_START"
    const val AFTER = "AFTER"
}

object AlarmSoundMode {
    const val TONE = "TONE"
    const val READ_ALOUD = "READ_ALOUD"
    const val VIBRATE_ONLY = "VIBRATE_ONLY"
    const val NONE = "NONE"
}

object AlarmOutcomeStatus {
    const val RANG = "RANG"
    const val DISMISSED = "DISMISSED"
    const val SNOOZED = "SNOOZED"
    const val MISSED = "MISSED"
    const val UNCERTAIN_DELIVERY = "UNCERTAIN_DELIVERY"
}

object AttendanceStatus {
    const val ATTENDED = "ATTENDED"
    const val ABSENT = "ABSENT"
    const val CANCELLED = "CANCELLED"
    const val HOLIDAY = "HOLIDAY"
    const val PENDING = "PENDING"
}

object LedgerSourceType {
    const val ACTIVITY = "ACTIVITY"
    const val FREESTYLE = "FREESTYLE"
    const val SLEEP = "SLEEP"
    const val OVERSLEEP = "OVERSLEEP"
    const val MISSED_ALARM = "MISSED_ALARM"
    const val ALARM_REWARD = "ALARM_REWARD"
    const val ADJUSTMENT = "ADJUSTMENT"
    const val REVERSAL = "REVERSAL"
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val parentId: Long? = null,
    val name: String,
    val mainGroup: String = CalendarItemType.SCHEDULE,
    val iconKey: String = "category",
    val colorHex: String = "#2D6A4F",
    val plannedPointsPerHour: Double = 30.0,
    val unplannedPointsPerHour: Double = 18.0,
    val isNegative: Boolean = false,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val isInternalOnly: Boolean = false,
    val systemKey: String? = null,
    val defaultReminderMinutes: Int = 15,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "calendar_items",
    indices = [Index("dateIso"), Index("categoryId"), Index("isDeadline")]
)
data class CalendarItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemType: String = CalendarItemType.TASK,
    val title: String,
    val notes: String = "",
    val dateIso: String,
    val endDateIso: String? = null,
    val startMinute: Int? = null,
    val endMinute: Int? = null,
    val location: String = "",
    val categoryId: Long? = null,
    val categoryNameSnapshot: String = "Personal",
    val categoryColorSnapshot: String = "#2D6A4F",
    val colorOverrideHex: String? = null,
    val plannedRateSnapshot: Double = 30.0,
    val unplannedRateSnapshot: Double = 18.0,
    val isPlanned: Boolean = true,
    val pointOverride: Double? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val isDeadline: Boolean = false,
    val isRoutine: Boolean = false,
    val repeatDaysCsv: String = "",
    val earlyFinishEnabled: Boolean = true,
    val isCollege: Boolean = false,
    val semesterId: Long? = null,
    val subjectId: Long? = null,
    val isDiaryMarker: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminder_rules",
    indices = [Index("calendarItemId"), Index("categoryKey")]
)
data class ReminderRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val calendarItemId: Long? = null,
    val categoryKey: String? = null,
    val offsetValue: Int = 15,
    val offsetUnit: String = ReminderUnit.MINUTES,
    val timing: String = ReminderTiming.BEFORE,
    val enabled: Boolean = true,
    val notificationEnabled: Boolean = true,
    val flashEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val alarmMode: String = AlarmSoundMode.TONE,
    val soundUri: String? = null
)

@Entity(
    tableName = "freestyle_logs",
    indices = [Index("dateIso")]
)
data class FreestyleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityType: String,
    val title: String,
    val notes: String = "",
    val dateIso: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationMinutes: Int,
    val categoryId: Long? = null,
    val categoryNameSnapshot: String = "Personal",
    val categoryColorSnapshot: String = "#457B9D",
    val isPlanned: Boolean = false,
    val pointsPerHourSnapshot: Double = 18.0,
    val linkedReviewId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sleep_logs",
    indices = [Index("dateIso")]
)
data class SleepLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val startMillis: Long,
    val endMillis: Long?,
    val isOpen: Boolean = false,
    val durationMinutes: Int = 0,
    val oversleepPenaltyApplied: Double = 0.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "point_ledger",
    indices = [Index("dateIso"), Index("sourceKey", unique = true)]
)
data class PointLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceKey: String,
    val dateIso: String,
    val blockIndex: Int? = null,
    val sourceType: String,
    val sourceId: Long? = null,
    val title: String,
    val reason: String,
    val pointsDelta: Double,
    val isReversed: Boolean = false,
    val reversedByKey: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    val repeatDaysCsv: String = "",
    val soundMode: String = AlarmSoundMode.TONE,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val customSoundUri: String? = null,
    val snoozeMinutes: Int = 9,
    val graceMinutes: Int = 5,
    val ttsRate: Float = 1.0f,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "alarm_outcomes",
    indices = [Index("occurrenceKey", unique = true), Index("alarmId")]
)
data class AlarmOutcomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    val occurrenceKey: String,
    val dateIso: String,
    val scheduledMillis: Long,
    val deliveredMillis: Long? = null,
    val status: String,
    val handledAtMillis: Long? = null,
    val penaltyApplied: Double = 0.0,
    val note: String = ""
)

@Entity(
    tableName = "diary_entries",
    indices = [Index("dateIso")]
)
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val minuteOfDay: Int = 12 * 60,
    val title: String,
    val body: String,
    val mood: String = "Calm",
    val tagsCsv: String = "",
    val category: String = "Personal",
    val linkedCalendarMarkerId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "series_library",
    indices = [Index("title")]
)
data class SeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val coverText: String = "",
    val coverImageUri: String? = null,
    val seasonCount: Int = 1,
    val episodeCount: Int = 10,
    val seasonEpisodeCountsCsv: String = "10",
    val description: String = "",
    val genre: String = "",
    val releaseYear: Int? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reviews",
    indices = [Index("category"), Index("seriesId"), Index("dateIso")]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Movies",
    val customCategory: String = "",
    val dateIso: String,
    val ratingHalfSteps: Int = 8, // 0..10 => 0.0..5.0 in 0.5 steps
    val writtenReview: String = "",
    val goodThings: String = "",
    val badThings: String = "",
    val tagsCsv: String = "",
    val description: String = "",
    val coverImageUri: String? = null,
    val seriesId: Long? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val personalNotes: String = "",
    val genre: String = "",
    val emotionalReaction: String = "",
    val favouriteMoments: String = "",
    val understandingRating: Int? = null, // 1..5 for Study/Lecture reviews
    val difficulty: String? = null,       // Easy / Medium / Hard
    val keyTakeaways: String = "",
    val whatWasLearned: String = "",
    val needsRevision: Boolean = false,
    val sourceCalendarItemId: Long? = null,
    val sourceFreestyleLogId: Long? = null,
    val trackCompletion: Boolean = false,
    val isCompleted: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val semesterNumber: Int = 1,
    val startDateIso: String,
    val endDateIso: String,
    val attendanceThresholdPercent: Int = 70,
    val countCancelledInTotal: Boolean = false,
    val isActive: Boolean = true,
    val isArchived: Boolean = false,
    val notes: String = "",
    val resultPdfUri: String? = null,
    val resultPdfName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subjects",
    indices = [Index("semesterId")]
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val name: String,
    val code: String = "",
    val teacher: String = "",
    val defaultRoom: String = "",
    val defaultBuilding: String = "",
    val colorHex: String = "#3B6998",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lectures",
    indices = [Index("semesterId"), Index("subjectId"), Index("dayOfWeek")]
)
data class LectureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val subjectId: Long,
    val dayOfWeek: Int, // 1=Mon..7=Sun
    val lectureNumber: Int = 1,
    val startMinute: Int,
    val endMinute: Int,
    val room: String = "",
    val building: String = "",
    val teacher: String = "",
    val notes: String = ""
)

@Entity(
    tableName = "attendance",
    indices = [
        Index(value = ["semesterId", "lectureId", "dateIso"], unique = true),
        Index("subjectId")
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val subjectId: Long,
    val lectureId: Long,
    val dateIso: String,
    val status: String = AttendanceStatus.PENDING,
    val notes: String = "",
    val markedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance_history",
    indices = [Index("semesterId"), Index("dateIso")]
)
data class AttendanceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val attendanceId: Long,
    val semesterId: Long,
    val subjectId: Long,
    val lectureId: Long,
    val dateIso: String,
    val previousStatus: String,
    val newStatus: String,
    val reason: String = "",
    val changedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subject_results",
    indices = [Index(value = ["semesterId", "subjectId"], unique = true)]
)
data class SubjectResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val subjectId: Long,
    val midSemMarks: Double? = null,
    val maxMidSemMarks: Double = 30.0,
    val internalMarks: Double? = null,
    val maxInternalMarks: Double = 20.0,
    val bonusMarks: Double = 0.0,
    val maxBonusMarks: Double = 5.0,
    val externalMarks: Double? = null,
    val maxExternalMarks: Double = 50.0,
    val subjectName: String = "",
    val subjectCode: String = "",
    val credits: Double = 4.0,
    val gtuGrade: String = "", // AA, AB, BB, BC, CC, CD, DD, FF
    val notes: String = ""
)

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val attribution: String = "",
    val isBuiltIn: Boolean = false,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "mascot_daily_states")
data class MascotDailyStateEntity(
    @PrimaryKey val dateIso: String,
    val expression: String,
    val dailyScorePercent: Int,
    val monthlyScorePercent: Int,
    val combinedPercent: Int,
    val completedCount: Int,
    val totalCount: Int,
    val deadlineCount: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "widget_sections")
data class WidgetSectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceType: String, // PERSONAL, COLLEGE, DEADLINES, CATEGORY
    val filterCategoryId: Long? = null,
    val colorHex: String = "#1B4D3E",
    val sortOrder: Int = 0,
    val enabled: Boolean = true,
    val compactMode: Boolean = false,
    val showIcons: Boolean = true,
    val showCounts: Boolean = true
)

@Entity(tableName = "crash_reports")
data class CrashReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val appVersion: String,
    val androidVersion: String,
    val deviceModel: String,
    val summary: String,
    val technicalDetails: String
)
