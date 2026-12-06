package com.example.data.repo

import com.example.core.time.LumaTimeEngine
import com.example.data.db.AlarmEntity
import com.example.data.db.AlarmOutcomeEntity
import com.example.data.db.AlarmOutcomeStatus
import com.example.data.db.AttendanceEntity
import com.example.data.db.AttendanceHistoryEntity
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.db.CategoryEntity
import com.example.data.db.CrashReportEntity
import com.example.data.db.DiaryEntryEntity
import com.example.data.db.FreestyleLogEntity
import com.example.data.db.LectureEntity
import com.example.data.db.LedgerSourceType
import com.example.data.db.LumaDatabase
import com.example.data.db.MascotDailyStateEntity
import com.example.data.db.PointLedgerEntity
import com.example.data.db.QuoteEntity
import com.example.data.db.ReminderRuleEntity
import com.example.data.db.ReviewEntity
import com.example.data.db.SemesterEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SubjectEntity
import com.example.data.db.SubjectResultEntity
import com.example.data.db.WidgetSectionEntity
import com.example.data.prefs.FreestyleStatus
import com.example.data.prefs.LumaPreferencesRepository
import com.example.data.prefs.LumaSettings
import com.example.domain.engine.ScoringEngine
import com.example.domain.importtool.CollegeImportPreview
import com.example.domain.importtool.MediaImportPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class LumaRepository(
    val db: LumaDatabase,
    val prefs: LumaPreferencesRepository
) {
    val settings: Flow<LumaSettings> = prefs.settingsFlow
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val calendarItems: Flow<List<CalendarItemEntity>> = db.calendarItemDao().observeAll()
    val activeDeadlines: Flow<List<CalendarItemEntity>> = db.calendarItemDao().observeActiveDeadlines()
    val reminderRules: Flow<List<ReminderRuleEntity>> = db.reminderRuleDao().observeAll()
    val freestyleLogs: Flow<List<FreestyleLogEntity>> = db.freestyleLogDao().observeAll()
    val sleepLogs: Flow<List<SleepLogEntity>> = db.sleepLogDao().observeAll()
    val activeSleepSession: Flow<SleepLogEntity?> = db.sleepLogDao().observeActiveSession()
    val pointLedger: Flow<List<PointLedgerEntity>> = db.pointLedgerDao().observeAll()
    val alarms: Flow<List<AlarmEntity>> = db.alarmDao().observeAll()
    val alarmOutcomes: Flow<List<AlarmOutcomeEntity>> = db.alarmOutcomeDao().observeAll()
    val diaryEntries: Flow<List<DiaryEntryEntity>> = db.diaryDao().observeAll()
    val reviews: Flow<List<ReviewEntity>> = db.reviewDao().observeAll()
    val seriesList: Flow<List<SeriesEntity>> = db.seriesDao().observeAll()
    val semesters: Flow<List<SemesterEntity>> = db.collegeDao().observeSemesters()
    val subjects: Flow<List<SubjectEntity>> = db.collegeDao().observeSubjects()
    val lectures: Flow<List<LectureEntity>> = db.collegeDao().observeLectures()
    val attendance: Flow<List<AttendanceEntity>> = db.collegeDao().observeAttendance()
    val attendanceHistory: Flow<List<AttendanceHistoryEntity>> = db.collegeDao().observeAttendanceHistory()
    val subjectResults: Flow<List<SubjectResultEntity>> = db.collegeDao().observeResults()
    val quotes: Flow<List<QuoteEntity>> = db.quoteDao().observeAll()
    val mascotDailyStates: Flow<List<MascotDailyStateEntity>> = db.mascotStateDao().observeAll()
    val widgetSections: Flow<List<WidgetSectionEntity>> = db.widgetSectionDao().observeAll()
    val crashReports: Flow<List<CrashReportEntity>> = db.crashReportDao().observeAll()

    suspend fun ensureSeeded() {
        if (db.categoryDao().count() == 0) {
            seedDefaultCategories()
        }
        if (db.quoteDao().count() == 0) {
            seedDefaultQuotes()
        }
        if (db.widgetSectionDao().count() == 0) {
            seedDefaultWidgetSections()
        }
    }

    private suspend fun seedDefaultCategories() {
        val studyId = db.categoryDao().upsert(
            CategoryEntity(
                name = "Study & Focus",
                mainGroup = CalendarItemType.SCHEDULE,
                iconKey = "school",
                colorHex = "#2D6A4F",
                plannedPointsPerHour = 35.0,
                unplannedPointsPerHour = 25.0,
                sortOrder = 0,
                systemKey = "study"
            )
        )
        val healthId = db.categoryDao().upsert(
            CategoryEntity(
                name = "Health & Movement",
                mainGroup = CalendarItemType.SCHEDULE,
                iconKey = "fitness",
                colorHex = "#2A9D8F",
                plannedPointsPerHour = 30.0,
                unplannedPointsPerHour = 24.0,
                sortOrder = 1,
                systemKey = "health"
            )
        )
        val personalId = db.categoryDao().upsert(
            CategoryEntity(
                name = "Personal & Life",
                mainGroup = CalendarItemType.SCHEDULE,
                iconKey = "person",
                colorHex = "#457B9D",
                plannedPointsPerHour = 22.0,
                unplannedPointsPerHour = 16.0,
                sortOrder = 2,
                systemKey = "personal"
            )
        )
        val entertainmentId = db.categoryDao().upsert(
            CategoryEntity(
                name = "Entertainment & Rest",
                mainGroup = CalendarItemType.SCHEDULE,
                iconKey = "movie",
                colorHex = "#8E7DBE",
                plannedPointsPerHour = 12.0,
                unplannedPointsPerHour = 8.0,
                sortOrder = 3,
                systemKey = "entertainment"
            )
        )
        db.categoryDao().upsertAll(
            listOf(
                // Subcategories
                CategoryEntity(parentId = studyId, name = "College Lectures", mainGroup = CalendarItemType.SCHEDULE, iconKey = "class", colorHex = "#1D4E89", plannedPointsPerHour = 35.0, unplannedPointsPerHour = 25.0, sortOrder = 10, systemKey = "college_lectures"),
                CategoryEntity(parentId = studyId, name = "College Exams", mainGroup = CalendarItemType.SCHEDULE, iconKey = "quiz", colorHex = "#C44536", plannedPointsPerHour = 40.0, unplannedPointsPerHour = 30.0, sortOrder = 11, systemKey = "college_exams"),
                CategoryEntity(parentId = studyId, name = "Assignments", mainGroup = CalendarItemType.TASK, iconKey = "assignment", colorHex = "#D97706", plannedPointsPerHour = 36.0, unplannedPointsPerHour = 24.0, sortOrder = 12, systemKey = "assignments"),
                CategoryEntity(parentId = studyId, name = "Projects", mainGroup = CalendarItemType.TASK, iconKey = "work", colorHex = "#0F766E", plannedPointsPerHour = 36.0, unplannedPointsPerHour = 26.0, sortOrder = 13, systemKey = "projects"),
                CategoryEntity(parentId = studyId, name = "Deadlines", mainGroup = CalendarItemType.TASK, iconKey = "flag", colorHex = "#DC2626", plannedPointsPerHour = 40.0, unplannedPointsPerHour = 30.0, sortOrder = 14, systemKey = "deadlines"),
                CategoryEntity(parentId = studyId, name = "Study / Reading", mainGroup = CalendarItemType.SCHEDULE, iconKey = "book", colorHex = "#3A7D44", plannedPointsPerHour = 32.0, unplannedPointsPerHour = 24.0, sortOrder = 15, systemKey = "study_reading"),
                CategoryEntity(parentId = healthId, name = "Exercise", mainGroup = CalendarItemType.SCHEDULE, iconKey = "run", colorHex = "#2A9D8F", plannedPointsPerHour = 34.0, unplannedPointsPerHour = 28.0, sortOrder = 20, systemKey = "exercise"),
                CategoryEntity(parentId = personalId, name = "Working Day", mainGroup = CalendarItemType.EVENT, iconKey = "event", colorHex = "#475569", plannedPointsPerHour = 20.0, unplannedPointsPerHour = 15.0, sortOrder = 30, systemKey = "working_day"),
                CategoryEntity(parentId = personalId, name = "Holiday", mainGroup = CalendarItemType.EVENT, iconKey = "celebration", colorHex = "#E76F51", plannedPointsPerHour = 15.0, unplannedPointsPerHour = 15.0, sortOrder = 31, systemKey = "holiday"),
                CategoryEntity(parentId = personalId, name = "Personal Reminder", mainGroup = CalendarItemType.REMINDER, iconKey = "alarm", colorHex = "#6D597A", plannedPointsPerHour = 15.0, unplannedPointsPerHour = 10.0, sortOrder = 32, systemKey = "personal_reminder"),
                CategoryEntity(parentId = studyId, name = "College Reminder", mainGroup = CalendarItemType.REMINDER, iconKey = "notifications", colorHex = "#355070", plannedPointsPerHour = 15.0, unplannedPointsPerHour = 10.0, sortOrder = 33, systemKey = "college_reminder"),
                CategoryEntity(parentId = entertainmentId, name = "Movies", mainGroup = CalendarItemType.SCHEDULE, iconKey = "movie", colorHex = "#9A6FB0", plannedPointsPerHour = 12.0, unplannedPointsPerHour = 8.0, sortOrder = 40, systemKey = "movies"),
                CategoryEntity(parentId = entertainmentId, name = "Series", mainGroup = CalendarItemType.SCHEDULE, iconKey = "tv", colorHex = "#7B68EE", plannedPointsPerHour = 12.0, unplannedPointsPerHour = 8.0, sortOrder = 41, systemKey = "series"),
                CategoryEntity(parentId = entertainmentId, name = "Books", mainGroup = CalendarItemType.SCHEDULE, iconKey = "menu_book", colorHex = "#C97B63", plannedPointsPerHour = 22.0, unplannedPointsPerHour = 18.0, sortOrder = 42, systemKey = "books"),
                CategoryEntity(parentId = entertainmentId, name = "Social Media", mainGroup = CalendarItemType.SCHEDULE, iconKey = "public", colorHex = "#E07A5F", plannedPointsPerHour = 4.0, unplannedPointsPerHour = 0.0, isNegative = false, sortOrder = 43, systemKey = "social_media"),
                CategoryEntity(parentId = entertainmentId, name = "Doomscrolling", mainGroup = CalendarItemType.SCHEDULE, iconKey = "hourglass", colorHex = "#B56576", plannedPointsPerHour = 0.0, unplannedPointsPerHour = -6.0, isNegative = true, sortOrder = 44, systemKey = "doomscrolling"),
                CategoryEntity(parentId = personalId, name = "Did Nothing", mainGroup = CalendarItemType.SCHEDULE, iconKey = "self_improvement", colorHex = "#94A3B8", plannedPointsPerHour = 6.0, unplannedPointsPerHour = 4.0, sortOrder = 45, systemKey = "did_nothing"),
                CategoryEntity(name = "Diary Marker", mainGroup = CalendarItemType.SCHEDULE, iconKey = "book", colorHex = "#A3B18A", plannedPointsPerHour = 0.0, unplannedPointsPerHour = 0.0, sortOrder = 99, isInternalOnly = true, systemKey = "diary_marker")
            )
        )
    }

    private suspend fun seedDefaultQuotes() {
        val defaults = listOf(
            "Small steps still move you forward.",
            "Progress is built one day at a time.",
            "Begin where you are.",
            "Consistency matters more than perfection.",
            "Make today count.",
            "Rest is part of progress.",
            "You can always begin again.",
            "Focus on the next step.",
            "Your pace is still progress.",
            "A better day can start now."
        )
        db.quoteDao().upsertAll(
            defaults.map { QuoteEntity(text = it, attribution = "", isBuiltIn = true, isEnabled = true) }
        )
    }

    private suspend fun seedDefaultWidgetSections() {
        db.widgetSectionDao().upsertAll(
            listOf(
                WidgetSectionEntity(title = "Personal", sourceType = "PERSONAL", colorHex = "#2D6A4F", sortOrder = 0),
                WidgetSectionEntity(title = "College", sourceType = "COLLEGE", colorHex = "#1D4E89", sortOrder = 1),
                WidgetSectionEntity(title = "Deadlines", sourceType = "DEADLINES", colorHex = "#DC2626", sortOrder = 2)
            )
        )
    }

    // --- Category Operations (Never cascade-delete historical records) ---

    suspend fun saveCategory(category: CategoryEntity): Long = db.categoryDao().upsert(category)

    suspend fun archiveCategory(category: CategoryEntity, archived: Boolean) {
        db.categoryDao().update(category.copy(isArchived = archived))
    }

    suspend fun safeDeleteCategory(categoryId: Long, reassignToId: Long?) {
        db.calendarItemDao().reassignCategory(categoryId, reassignToId)
        db.categoryDao().deleteById(categoryId)
    }

    // --- Calendar Operations ---

    suspend fun saveCalendarItem(item: CalendarItemEntity, reminders: List<ReminderRuleEntity> = emptyList()): Long {
        val id = db.calendarItemDao().upsert(item.copy(updatedAtMillis = System.currentTimeMillis()))
        if (reminders.isNotEmpty()) {
            db.reminderRuleDao().deleteForItem(id)
            reminders.forEach { rule ->
                db.reminderRuleDao().upsert(rule.copy(id = 0, calendarItemId = id))
            }
        }
        return id
    }

    suspend fun toggleCalendarItemCompleted(item: CalendarItemEntity) {
        val nowCompleted = !item.isCompleted
        db.calendarItemDao().upsert(
            item.copy(
                isCompleted = nowCompleted,
                completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCalendarItem(id: Long) {
        db.reminderRuleDao().deleteForItem(id)
        db.calendarItemDao().deleteById(id)
        // Reviews use soft references; deleting a calendar item never deletes reviews or diary entries.
    }

    // --- Sleep Tracking with Reversible Oversleep Penalty Ledger ---

    suspend fun startSleepSession(nowMillis: Long = System.currentTimeMillis()): Long {
        val currentSettings = settings.first()
        val existingOpen = db.sleepLogDao().getAll().firstOrNull { it.isOpen }
        if (existingOpen != null) return existingOpen.id
        val dateIso = LumaTimeEngine.todayIso(nowMillis, currentSettings.manualTimeZoneId)
        return db.sleepLogDao().upsert(
            SleepLogEntity(
                dateIso = dateIso,
                startMillis = nowMillis,
                endMillis = null,
                isOpen = true,
                durationMinutes = 0,
                oversleepPenaltyApplied = 0.0
            )
        )
    }

    suspend fun endActiveSleepSession(nowMillis: Long = System.currentTimeMillis()): SleepLogEntity? {
        val currentSettings = settings.first()
        val open = db.sleepLogDao().getAll().firstOrNull { it.isOpen } ?: return null
        val duration = LumaTimeEngine.durationMinutesBetween(open.startMillis, nowMillis).coerceAtLeast(1)
        val wakeDateIso = LumaTimeEngine.todayIso(nowMillis, currentSettings.manualTimeZoneId)
        val penalty = ScoringEngine.calculateOversleepPenalty(duration, isOpen = false, settings = currentSettings)
        val closed = open.copy(
            dateIso = wakeDateIso,
            endMillis = nowMillis,
            isOpen = false,
            durationMinutes = duration,
            oversleepPenaltyApplied = penalty,
            updatedAtMillis = nowMillis
        )
        db.sleepLogDao().upsert(closed)
        applyOrAdjustSleepPenaltyLedger(closed, oldPenalty = 0.0, newPenalty = penalty)
        return closed
    }

    suspend fun saveOrEditSleepLog(
        existing: SleepLogEntity?,
        dateIso: String,
        startMillis: Long,
        endMillis: Long,
        notes: String
    ): SleepLogEntity {
        val currentSettings = settings.first()
        val duration = LumaTimeEngine.durationMinutesBetween(startMillis, endMillis).coerceAtLeast(1)
        val newPenalty = ScoringEngine.calculateOversleepPenalty(duration, isOpen = false, settings = currentSettings)
        val oldPenalty = existing?.oversleepPenaltyApplied ?: 0.0
        val record = (existing ?: SleepLogEntity(dateIso = dateIso, startMillis = startMillis, endMillis = endMillis)).copy(
            dateIso = dateIso,
            startMillis = startMillis,
            endMillis = endMillis,
            isOpen = false,
            durationMinutes = duration,
            oversleepPenaltyApplied = newPenalty,
            notes = notes,
            updatedAtMillis = System.currentTimeMillis()
        )
        val id = db.sleepLogDao().upsert(record)
        val saved = record.copy(id = id)
        applyOrAdjustSleepPenaltyLedger(saved, oldPenalty, newPenalty)
        return saved
    }

    suspend fun deleteSleepLog(log: SleepLogEntity) {
        if (log.oversleepPenaltyApplied > 0.0) {
            applyOrAdjustSleepPenaltyLedger(log, oldPenalty = log.oversleepPenaltyApplied, newPenalty = 0.0)
        }
        db.sleepLogDao().deleteById(log.id)
    }

    private suspend fun applyOrAdjustSleepPenaltyLedger(
        sleep: SleepLogEntity,
        oldPenalty: Double,
        newPenalty: Double
    ) {
        if (oldPenalty == newPenalty && newPenalty == 0.0) return
        val baseKey = "sleep_oversleep_${sleep.id}"
        val activeExisting = db.pointLedgerDao().getAll().filter {
            it.sourceType == LedgerSourceType.OVERSLEEP && it.sourceId == sleep.id && !it.isReversed
        }
        if (oldPenalty != newPenalty && activeExisting.isNotEmpty()) {
            val revKey = "${baseKey}_rev_${System.nanoTime()}"
            var reversedTotal = 0.0
            activeExisting.forEach { entry ->
                db.pointLedgerDao().markReversed(entry.sourceKey, revKey)
                reversedTotal += -entry.pointsDelta
            }
            if (reversedTotal > 0.0) {
                db.pointLedgerDao().upsert(
                    PointLedgerEntity(
                        sourceKey = revKey,
                        dateIso = sleep.dateIso,
                        blockIndex = 2,
                        sourceType = LedgerSourceType.REVERSAL,
                        sourceId = sleep.id,
                        title = "Sleep Penalty Adjustment",
                        reason = "Reversed previous oversleep deduction (-$reversedTotal pts) after sleep log edit.",
                        pointsDelta = reversedTotal
                    )
                )
            }
        }
        val alreadyMatches = activeExisting.isNotEmpty() && oldPenalty == newPenalty
        if (newPenalty > 0.0 && !alreadyMatches) {
            val key = if (db.pointLedgerDao().getBySourceKey(baseKey) == null) {
                baseKey
            } else {
                "${baseKey}_v${System.nanoTime()}"
            }
            db.pointLedgerDao().insertIfAbsent(
                PointLedgerEntity(
                    sourceKey = key,
                    dateIso = sleep.dateIso,
                    blockIndex = 2,
                    sourceType = LedgerSourceType.OVERSLEEP,
                    sourceId = sleep.id,
                    title = "Oversleep Deduction",
                    reason = "Recorded ${LumaTimeEngine.formatDurationMinutes(sleep.durationMinutes)} sleep beyond allowance.",
                    pointsDelta = -newPenalty
                )
            )
        }
    }

    suspend fun findOverlappingSleepLogs(startMillis: Long, endMillis: Long, excludeId: Long = 0): List<SleepLogEntity> {
        return db.sleepLogDao().getAll().filter { log ->
            if (log.id == excludeId || log.endMillis == null) return@filter false
            startMillis < log.endMillis && endMillis > log.startMillis
        }
    }

    // --- Freestyle Operations (ON / PAUSE / OFF with accurate elapsed accumulation) ---

    suspend fun setFreestyleOn(activityType: String, nowMillis: Long = System.currentTimeMillis()) {
        prefs.update { s ->
            when (s.freestyleStatus) {
                FreestyleStatus.OFF -> s.copy(
                    freestyleStatus = FreestyleStatus.ON,
                    freestyleCurrentStartMillis = nowMillis,
                    freestyleAccumulatedMillis = 0L,
                    freestyleCurrentActivityType = activityType
                )
                FreestyleStatus.PAUSE -> s.copy(
                    freestyleStatus = FreestyleStatus.ON,
                    freestyleCurrentStartMillis = nowMillis,
                    freestyleCurrentActivityType = activityType
                )
                FreestyleStatus.ON -> s.copy(freestyleCurrentActivityType = activityType)
            }
        }
    }

    suspend fun setFreestylePause(nowMillis: Long = System.currentTimeMillis()) {
        prefs.update { s ->
            if (s.freestyleStatus != FreestyleStatus.ON) return@update s
            val delta = (nowMillis - s.freestyleCurrentStartMillis).coerceAtLeast(0L)
            s.copy(
                freestyleStatus = FreestyleStatus.PAUSE,
                freestyleAccumulatedMillis = s.freestyleAccumulatedMillis + delta,
                freestyleCurrentStartMillis = 0L
            )
        }
    }

    suspend fun stopAndLogFreestyle(
        title: String,
        activityType: String,
        notes: String,
        nowMillis: Long = System.currentTimeMillis()
    ): FreestyleLogEntity? {
        val s = settings.first()
        val runningDelta = if (s.freestyleStatus == FreestyleStatus.ON && s.freestyleCurrentStartMillis > 0L) {
            (nowMillis - s.freestyleCurrentStartMillis).coerceAtLeast(0L)
        } else 0L
        val totalMs = s.freestyleAccumulatedMillis + runningDelta
        val durationMin = (totalMs / 60_000L).toInt().coerceAtLeast(1)
        val startMillis = nowMillis - totalMs.coerceAtLeast(60_000L)
        val dateIso = LumaTimeEngine.todayIso(nowMillis, s.manualTimeZoneId)

        val matchedCategory = db.categoryDao().getAll()
            .firstOrNull { it.name.equals(activityType, ignoreCase = true) }

        val log = FreestyleLogEntity(
            activityType = activityType,
            title = title.ifBlank { activityType },
            notes = notes,
            dateIso = dateIso,
            startMillis = startMillis,
            endMillis = nowMillis,
            durationMinutes = durationMin,
            categoryId = matchedCategory?.id,
            categoryNameSnapshot = matchedCategory?.name ?: activityType,
            categoryColorSnapshot = matchedCategory?.colorHex ?: "#457B9D",
            isPlanned = false,
            pointsPerHourSnapshot = matchedCategory?.unplannedPointsPerHour ?: 14.0
        )
        val id = db.freestyleLogDao().upsert(log)
        prefs.update {
            it.copy(
                freestyleStatus = FreestyleStatus.OFF,
                freestyleCurrentStartMillis = 0L,
                freestyleAccumulatedMillis = 0L
            )
        }
        return log.copy(id = id)
    }

    suspend fun resetFreestyleOff() {
        prefs.update {
            it.copy(
                freestyleStatus = FreestyleStatus.OFF,
                freestyleCurrentStartMillis = 0L,
                freestyleAccumulatedMillis = 0L
            )
        }
    }

    suspend fun addManualFreestyleLog(log: FreestyleLogEntity): Long = db.freestyleLogDao().upsert(log)

    suspend fun deleteFreestyleLog(id: Long) = db.freestyleLogDao().deleteById(id)

    // --- Alarms & Idempotent Missed-Alarm Penalty ---

    suspend fun saveAlarm(alarm: AlarmEntity): Long = db.alarmDao().upsert(alarm)

    suspend fun deleteAlarm(id: Long) = db.alarmDao().deleteById(id)

    suspend fun recordAlarmOutcome(
        alarm: AlarmEntity,
        occurrenceKey: String,
        scheduledMillis: Long,
        deliveredMillis: Long?,
        status: String,
        handledAtMillis: Long?,
        wasSnoozed: Boolean = false,
        snoozeCount: Int = 0,
        note: String = ""
    ) {
        val currentSettings = settings.first()
        val dateIso = LumaTimeEngine.todayIso(scheduledMillis, currentSettings.manualTimeZoneId)
        val existing = db.alarmOutcomeDao().getByOccurrenceKey(occurrenceKey)
        if (existing != null && existing.penaltyApplied > 0.0 && status == AlarmOutcomeStatus.MISSED) {
            return // Idempotent: never apply missed penalty twice for same occurrence
        }

        val evaluation = if (status == AlarmOutcomeStatus.MISSED) {
            ScoringEngine.evaluateAlarmOutcome(
                scheduledMillis = scheduledMillis,
                deliveredMillis = deliveredMillis,
                handledAtMillis = handledAtMillis,
                wasSnoozed = wasSnoozed,
                snoozeCount = snoozeCount,
                nowMillis = handledAtMillis ?: System.currentTimeMillis(),
                gracePeriodMinutes = alarm.graceMinutes,
                settings = currentSettings
            )
        } else {
            com.example.domain.engine.AlarmPenaltyEvaluation(false, 0.0, note)
        }

        val penalty = if (evaluation.shouldMarkMissed) evaluation.penaltyAmount else 0.0
        db.alarmOutcomeDao().upsert(
            AlarmOutcomeEntity(
                id = existing?.id ?: 0,
                alarmId = alarm.id,
                occurrenceKey = occurrenceKey,
                dateIso = dateIso,
                scheduledMillis = scheduledMillis,
                deliveredMillis = deliveredMillis,
                status = if (deliveredMillis == null && status == AlarmOutcomeStatus.MISSED) AlarmOutcomeStatus.UNCERTAIN_DELIVERY else status,
                handledAtMillis = handledAtMillis,
                penaltyApplied = penalty,
                note = evaluation.reason.ifBlank { note }
            )
        )

        if (penalty > 0.0) {
            val ledgerKey = "alarm_missed_$occurrenceKey"
            val blockIdx = LumaTimeEngine.blockIndexForMinute(
                LumaTimeEngine.currentMinuteOfDay(scheduledMillis, currentSettings.manualTimeZoneId)
            )
            db.pointLedgerDao().insertIfAbsent(
                PointLedgerEntity(
                    sourceKey = ledgerKey,
                    dateIso = dateIso,
                    blockIndex = blockIdx,
                    sourceType = LedgerSourceType.MISSED_ALARM,
                    sourceId = alarm.id,
                    title = "Missed Alarm: ${alarm.label.ifBlank { "Alarm" }}",
                    reason = evaluation.reason,
                    pointsDelta = -penalty
                )
            )
        }
    }

    suspend fun refundAlarmPenalty(outcome: AlarmOutcomeEntity, reason: String) {
        if (outcome.penaltyApplied <= 0.0) return
        val baseKey = "alarm_missed_${outcome.occurrenceKey}"
        val revKey = "${baseKey}_refund_${System.currentTimeMillis()}"
        db.pointLedgerDao().markReversed(baseKey, revKey)
        db.pointLedgerDao().upsert(
            PointLedgerEntity(
                sourceKey = revKey,
                dateIso = outcome.dateIso,
                blockIndex = null,
                sourceType = LedgerSourceType.REVERSAL,
                sourceId = outcome.alarmId,
                title = "Missed Alarm Refund",
                reason = reason.ifBlank { "Corrected outcome by user" },
                pointsDelta = outcome.penaltyApplied
            )
        )
        db.alarmOutcomeDao().upsert(outcome.copy(status = AlarmOutcomeStatus.DISMISSED, penaltyApplied = 0.0, note = "Refunded: $reason"))
    }

    // --- Diary (Privacy-safe short calendar marker, never exposes body) ---

    suspend fun saveDiaryEntry(entry: DiaryEntryEntity, createCalendarMarker: Boolean = true): Long {
        var markerId = entry.linkedCalendarMarkerId
        if (createCalendarMarker && markerId == null) {
            markerId = db.calendarItemDao().upsert(
                CalendarItemEntity(
                    itemType = CalendarItemType.SCHEDULE,
                    title = "Journal Entry", // Privacy rule: NEVER copy diary title or body text!
                    notes = "",
                    dateIso = entry.dateIso,
                    startMinute = entry.minuteOfDay,
                    endMinute = (entry.minuteOfDay + 15).coerceAtMost(1439),
                    categoryNameSnapshot = "Diary Marker",
                    categoryColorSnapshot = "#A3B18A",
                    isPlanned = false,
                    plannedRateSnapshot = 0.0,
                    unplannedRateSnapshot = 0.0,
                    isDiaryMarker = true
                )
            )
        }
        return db.diaryDao().upsert(
            entry.copy(
                linkedCalendarMarkerId = markerId,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteDiaryEntry(id: Long) = db.diaryDao().deleteById(id)

    // --- Reviews & Series (Independent persistent domain) ---

    suspend fun saveReview(review: ReviewEntity): Long =
        db.reviewDao().upsert(review.copy(updatedAtMillis = System.currentTimeMillis()))

    suspend fun deleteReview(id: Long) = db.reviewDao().deleteById(id)

    suspend fun saveSeries(series: SeriesEntity): Long =
        db.seriesDao().upsert(series.copy(updatedAtMillis = System.currentTimeMillis()))

    suspend fun deleteSeries(id: Long) = db.seriesDao().deleteById(id)

    suspend fun bulkImportMoviesAndSeries(
        preview: MediaImportPreview,
        defaultDateIso: String
    ): Triple<Int, Int, Int> {
        var addedMovies = 0
        var addedSeriesShelf = 0
        var addedSeriesReviews = 0

        val existingSeriesByLower = db.seriesDao().getAll()
            .associate { it.title.trim().lowercase() to it.id }
            .toMutableMap()

        for (m in preview.movies) {
            if (m.isDuplicate) continue
            db.reviewDao().upsert(
                ReviewEntity(
                    title = m.title,
                    category = "Movies",
                    dateIso = m.dateIso ?: defaultDateIso,
                    ratingHalfSteps = m.ratingHalfSteps,
                    writtenReview = m.writtenReview,
                    goodThings = m.goodThings,
                    badThings = m.badThings,
                    genre = m.genre,
                    description = m.releaseYear?.let { "Released $it" } ?: ""
                )
            )
            addedMovies++
        }

        for (s in preview.series) {
            val key = s.title.trim().lowercase()
            val seriesId = existingSeriesByLower[key] ?: run {
                val id = db.seriesDao().upsert(
                    SeriesEntity(
                        title = s.title,
                        seasonCount = s.seasonCount,
                        episodeCount = s.episodeCount,
                        genre = s.genre,
                        releaseYear = s.releaseYear,
                        description = s.description
                    )
                )
                existingSeriesByLower[key] = id
                addedSeriesShelf++
                id
            }

            val hasOverallReviewContent = s.overallRatingHalfSteps != null ||
                s.writtenReview.isNotBlank() ||
                s.goodThings.isNotBlank() ||
                s.badThings.isNotBlank()

            if (!s.isDuplicateOverallReview && hasOverallReviewContent) {
                db.reviewDao().upsert(
                    ReviewEntity(
                        title = s.title,
                        category = "Series",
                        dateIso = s.dateIso ?: defaultDateIso,
                        ratingHalfSteps = s.overallRatingHalfSteps ?: 8,
                        writtenReview = s.writtenReview,
                        goodThings = s.goodThings,
                        badThings = s.badThings,
                        genre = s.genre,
                        seriesId = seriesId,
                        description = s.releaseYear?.let { "Released $it" } ?: ""
                    )
                )
                addedSeriesReviews++
            }

            for (ep in s.episodeReviews) {
                if (ep.isDuplicate) continue
                db.reviewDao().upsert(
                    ReviewEntity(
                        title = ep.title,
                        category = "Series",
                        dateIso = ep.dateIso ?: s.dateIso ?: defaultDateIso,
                        ratingHalfSteps = ep.ratingHalfSteps,
                        writtenReview = ep.writtenReview,
                        goodThings = ep.goodThings,
                        badThings = ep.badThings,
                        genre = s.genre,
                        seriesId = seriesId,
                        seasonNumber = ep.seasonNumber,
                        episodeNumber = ep.episodeNumber
                    )
                )
                addedSeriesReviews++
            }
        }

        return Triple(addedMovies, addedSeriesShelf, addedSeriesReviews)
    }

    // --- College Operations ---

    suspend fun saveSemester(semester: SemesterEntity): Long {
        val id = db.collegeDao().upsertSemester(semester)
        if (semester.isActive) {
            db.collegeDao().setActiveSemester(id)
        }
        return id
    }

    suspend fun setActiveSemester(id: Long) = db.collegeDao().setActiveSemester(id)

    suspend fun saveSubject(subject: SubjectEntity): Long = db.collegeDao().upsertSubject(subject)

    suspend fun deleteSubject(id: Long) = db.collegeDao().deleteSubject(id)

    suspend fun saveLecture(lecture: LectureEntity): Long = db.collegeDao().upsertLecture(lecture)

    suspend fun deleteLecture(id: Long) = db.collegeDao().deleteLecture(id)

    suspend fun markAttendance(
        semesterId: Long,
        subjectId: Long,
        lectureId: Long,
        dateIso: String,
        newStatus: String,
        reason: String = ""
    ) {
        val existing = db.collegeDao().findAttendance(semesterId, lectureId, dateIso)
        val previous = existing?.status ?: "PENDING"
        val now = System.currentTimeMillis()
        val id = db.collegeDao().upsertAttendance(
            AttendanceEntity(
                id = existing?.id ?: 0,
                semesterId = semesterId,
                subjectId = subjectId,
                lectureId = lectureId,
                dateIso = dateIso,
                status = newStatus,
                notes = reason,
                markedAtMillis = existing?.markedAtMillis ?: now,
                updatedAtMillis = now
            )
        )
        if (previous != newStatus) {
            db.collegeDao().insertAttendanceHistory(
                AttendanceHistoryEntity(
                    attendanceId = id,
                    semesterId = semesterId,
                    subjectId = subjectId,
                    lectureId = lectureId,
                    dateIso = dateIso,
                    previousStatus = previous,
                    newStatus = newStatus,
                    reason = reason,
                    changedAtMillis = now
                )
            )
        }
    }

    suspend fun saveSubjectResult(result: SubjectResultEntity): Long = db.collegeDao().upsertResult(result)

    suspend fun deleteSubjectResult(id: Long) = db.collegeDao().deleteResult(id)

    suspend fun updateSemesterResultPdf(semesterId: Long, pdfUri: String?, pdfName: String) =
        db.collegeDao().updateSemesterResultPdf(semesterId, pdfUri, pdfName)

    suspend fun addSubjectWithGtuResult(
        semesterId: Long,
        subjectName: String,
        subjectCode: String,
        credits: Double,
        gtuGrade: String,
        midSemMarks: Double? = null,
        internalMarks: Double? = null,
        bonusMarks: Double = 0.0,
        externalMarks: Double? = null
    ) {
        val cleanName = subjectName.trim()
        val existingSub = db.collegeDao().getSubjects()
            .firstOrNull { it.semesterId == semesterId && it.name.equals(cleanName, ignoreCase = true) }
        val subjectId = existingSub?.id ?: db.collegeDao().upsertSubject(
            SubjectEntity(
                semesterId = semesterId,
                name = cleanName,
                code = subjectCode.trim()
            )
        )
        val existingRes = db.collegeDao().getResults()
            .firstOrNull { it.semesterId == semesterId && it.subjectId == subjectId }
        db.collegeDao().upsertResult(
            (existingRes ?: SubjectResultEntity(semesterId = semesterId, subjectId = subjectId)).copy(
                subjectName = cleanName,
                subjectCode = subjectCode.trim(),
                credits = credits.coerceIn(0.5, 20.0),
                gtuGrade = gtuGrade.trim().uppercase(),
                midSemMarks = midSemMarks,
                internalMarks = internalMarks,
                bonusMarks = bonusMarks,
                externalMarks = externalMarks
            )
        )
    }

    suspend fun commitCollegeImport(targetSemesterId: Long, preview: CollegeImportPreview) {
        val existingSubs = db.collegeDao().getSubjects().filter { it.semesterId == targetSemesterId }
        val subIdByName = existingSubs.associate { it.name.lowercase() to it.id }.toMutableMap()

        for (sub in preview.subjects) {
            if (!sub.isDuplicate && !subIdByName.containsKey(sub.name.lowercase())) {
                val id = db.collegeDao().upsertSubject(
                    SubjectEntity(
                        semesterId = targetSemesterId,
                        name = sub.name,
                        code = sub.code,
                        teacher = sub.teacher,
                        defaultRoom = sub.room,
                        colorHex = sub.colorHex
                    )
                )
                subIdByName[sub.name.lowercase()] = id
            }
        }

        for (lec in preview.lectures) {
            if (lec.isDuplicate) continue
            val subId = subIdByName[lec.subjectName.lowercase()] ?: run {
                val newId = db.collegeDao().upsertSubject(
                    SubjectEntity(semesterId = targetSemesterId, name = lec.subjectName, teacher = lec.teacher, defaultRoom = lec.room)
                )
                subIdByName[lec.subjectName.lowercase()] = newId
                newId
            }
            db.collegeDao().upsertLecture(
                LectureEntity(
                    semesterId = targetSemesterId,
                    subjectId = subId,
                    dayOfWeek = lec.dayOfWeek,
                    lectureNumber = lec.lectureNumber,
                    startMinute = lec.startMinute,
                    endMinute = lec.endMinute,
                    room = lec.room,
                    building = lec.building,
                    teacher = lec.teacher
                )
            )
        }

        for (ev in preview.events) {
            db.calendarItemDao().upsert(
                CalendarItemEntity(
                    itemType = ev.itemType,
                    title = ev.title,
                    notes = ev.notes,
                    dateIso = ev.dateIso,
                    startMinute = 9 * 60,
                    endMinute = 11 * 60,
                    categoryNameSnapshot = ev.categoryName,
                    categoryColorSnapshot = "#C44536",
                    isDeadline = ev.categoryName.contains("Exam", ignoreCase = true) || ev.itemType == CalendarItemType.TASK,
                    isCollege = true,
                    semesterId = targetSemesterId
                )
            )
        }
    }

    // --- Quotes, Widget Sections, Mascot State, Crash Reports ---

    suspend fun saveQuote(quote: QuoteEntity): Long = db.quoteDao().upsert(quote)

    suspend fun deleteQuote(id: Long) = db.quoteDao().deleteById(id)

    suspend fun saveWidgetSection(section: WidgetSectionEntity): Long = db.widgetSectionDao().upsert(section)

    suspend fun deleteWidgetSection(id: Long) = db.widgetSectionDao().deleteById(id)

    suspend fun reorderWidgetSections(ordered: List<WidgetSectionEntity>) {
        ordered.forEachIndexed { idx, s ->
            db.widgetSectionDao().upsert(s.copy(sortOrder = idx))
        }
    }

    suspend fun saveMascotDailyState(state: MascotDailyStateEntity) = db.mascotStateDao().upsert(state)

    suspend fun logCrashReport(report: CrashReportEntity) = db.crashReportDao().insert(report)

    suspend fun clearCrashReports() = db.crashReportDao().clearAll()

    suspend fun clearAllUserData() {
        db.clearAllTables()
        ensureSeeded()
    }
}
