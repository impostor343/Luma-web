package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LumaApplication
import com.example.core.security.PrivacyLockCrypto
import com.example.core.time.LumaTimeEngine
import com.example.data.db.AlarmEntity
import com.example.data.db.AlarmOutcomeEntity
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CategoryEntity
import com.example.data.db.CrashReportEntity
import com.example.data.db.DiaryEntryEntity
import com.example.data.db.FreestyleLogEntity
import com.example.data.db.LectureEntity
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
import com.example.data.prefs.LumaSettings
import com.example.domain.backup.BackupIntegrityReport
import com.example.domain.backup.BackupManager
import com.example.domain.backup.RestoreSummary
import com.example.domain.engine.DailyScoreReport
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotMoodResult
import com.example.domain.engine.MonthScoreReport
import com.example.domain.engine.ScoringEngine
import com.example.domain.importtool.CollegeImportPreview
import com.example.domain.importtool.MediaImportPreview
import com.example.platform.alarm.LumaAlarmScheduler
import com.example.platform.widget.WidgetRefresher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LumaCoreUiState(
    val settings: LumaSettings = LumaSettings(),
    val todayIso: String = LumaTimeEngine.todayIso(),
    val dailyScore: DailyScoreReport? = null,
    val monthScore: MonthScoreReport? = null,
    val mascotMood: MascotMoodResult? = null,
    val urgentDeadlines: List<CalendarItemEntity> = emptyList(),
    val activeSleep: SleepLogEntity? = null,
    val latestClosedSleep: SleepLogEntity? = null,
    val dailyQuote: QuoteEntity? = null
)

class LumaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LumaApplication
    val repo = app.repository

    val settings: StateFlow<LumaSettings> = repo.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), LumaSettings()
    )
    val categories = repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val calendarItems = repo.calendarItems.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminderRules = repo.reminderRules.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val freestyleLogs = repo.freestyleLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sleepLogs = repo.sleepLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pointLedger = repo.pointLedger.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val alarms = repo.alarms.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val alarmOutcomes = repo.alarmOutcomes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val diaryEntries = repo.diaryEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reviews = repo.reviews.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val seriesList = repo.seriesList.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val semesters = repo.semesters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val subjects = repo.subjects.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lectures = repo.lectures.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val attendance = repo.attendance.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val attendanceHistory = repo.attendanceHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val subjectResults = repo.subjectResults.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val quotes = repo.quotes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val widgetSections = repo.widgetSections.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val crashReports = repo.crashReports.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Runtime lock session states (in-memory only)
    private val _appUnlocked = MutableStateFlow(false)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked

    private val _journalUnlocked = MutableStateFlow(false)
    val journalUnlocked: StateFlow<Boolean> = _journalUnlocked

    // Active in-app Flash Interruption preview / dialog state
    private val _activeFlashEvent = MutableStateFlow<FlashInterruptionPayload?>(null)
    val activeFlashEvent: StateFlow<FlashInterruptionPayload?> = _activeFlashEvent

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner

    val coreUiState: StateFlow<LumaCoreUiState> = combine(
        combine(settings, calendarItems, freestyleLogs) { s, c, f -> Triple(s, c, f) },
        combine(sleepLogs, pointLedger, quotes) { sl, pl, q -> Triple(sl, pl, q) }
    ) { (s, items, fLogs), (sLogs, ledger, allQuotes) ->
        val nowMillis = System.currentTimeMillis()
        val todayIso = LumaTimeEngine.todayIso(nowMillis, s.manualTimeZoneId)
        val nowMinute = LumaTimeEngine.currentMinuteOfDay(nowMillis, s.manualTimeZoneId)

        val daily = ScoringEngine.calculateDailyScore(
            dateIso = todayIso,
            todayIso = todayIso,
            nowMinuteOfDay = nowMinute,
            calendarItems = items,
            freestyleLogs = fLogs,
            sleepLogs = sLogs,
            ledgerEntries = ledger,
            settings = s
        )
        val (year, month) = LumaTimeEngine.yearMonthOf(todayIso)
        val monthly = ScoringEngine.calculateMonthScore(
            year = year,
            month1Based = month,
            todayIso = todayIso,
            nowMinuteOfDay = nowMinute,
            calendarItems = items,
            freestyleLogs = fLogs,
            sleepLogs = sLogs,
            ledgerEntries = ledger,
            settings = s
        )

        val activeSleep = sLogs.firstOrNull { it.isOpen }
        val latestClosedSleep = sLogs.firstOrNull { !it.isOpen }

        val urgentDeadlines = items.filter { item ->
            item.isDeadline && !item.isCompleted && !item.isDiaryMarker &&
                LumaTimeEngine.daysBetween(todayIso, item.dateIso, s.manualTimeZoneId) <= s.mascotDeadlineWindowDays
        }.sortedBy { it.dateIso }

        val mood = MascotEngine.evaluateMood(
            dailyScorePercent = if (daily.hasEligibleActivity) daily.dailyAveragePercent else null,
            monthlyScorePercent = if (monthly.eligibleDayCount > 0 && monthly.cumulativePoints > 0) monthly.monthlyAveragePercent else null,
            isCurrentlySleeping = activeSleep != null,
            confirmedLatestSleepMinutes = if (latestClosedSleep?.dateIso == todayIso) latestClosedSleep.durationMinutes else null,
            urgentDeadlineCount = urgentDeadlines.size,
            isFreestyleActive = s.freestyleStatus == FreestyleStatus.ON,
            settings = s
        )

        val enabledCustomQuotes = allQuotes.filter { !it.isBuiltIn && it.isEnabled }
        val quotePool = if (s.quoteUseCustomOnly && enabledCustomQuotes.isNotEmpty()) {
            enabledCustomQuotes
        } else {
            allQuotes.filter { it.isEnabled }
        }
        val daySeed = todayIso.hashCode().let { if (it < 0) -it else it }
        val dailyQuote = if (quotePool.isNotEmpty()) quotePool[daySeed % quotePool.size] else null

        LumaCoreUiState(
            settings = s,
            todayIso = todayIso,
            dailyScore = daily,
            monthScore = monthly,
            mascotMood = mood,
            urgentDeadlines = urgentDeadlines,
            activeSleep = activeSleep,
            latestClosedSleep = latestClosedSleep,
            dailyQuote = dailyQuote
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LumaCoreUiState())

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun updateSettings(transform: (LumaSettings) -> LumaSettings) {
        viewModelScope.launch {
            repo.prefs.update(transform)
            WidgetRefresher.refreshAll(app)
        }
    }

    // --- Privacy Locks ---

    fun verifyAppPin(pin: String): Boolean {
        val s = settings.value
        val now = System.currentTimeMillis()
        if (s.appLockLockoutUntilMillis > now) return false
        val ok = PrivacyLockCrypto.verifyPin(pin, s.appLockSalt, s.appLockHash)
        if (ok) {
            _appUnlocked.value = true
            updateSettings { it.copy(appLockFailedAttempts = 0, appLockLockoutUntilMillis = 0L) }
        } else {
            val fails = s.appLockFailedAttempts + 1
            val lockout = PrivacyLockCrypto.lockoutDurationMillis(fails)
            updateSettings {
                it.copy(
                    appLockFailedAttempts = fails,
                    appLockLockoutUntilMillis = if (lockout > 0) now + lockout else 0L
                )
            }
        }
        return ok
    }

    fun verifyJournalPin(pin: String): Boolean {
        val s = settings.value
        val now = System.currentTimeMillis()
        if (s.journalLockLockoutUntilMillis > now) return false
        val salt = if (s.journalLockReuseAppPin && s.appLockEnabled) s.appLockSalt else s.journalLockSalt
        val hash = if (s.journalLockReuseAppPin && s.appLockEnabled) s.appLockHash else s.journalLockHash
        val ok = PrivacyLockCrypto.verifyPin(pin, salt, hash)
        if (ok) {
            _journalUnlocked.value = true
            updateSettings { it.copy(journalLockFailedAttempts = 0, journalLockLockoutUntilMillis = 0L) }
        } else {
            val fails = s.journalLockFailedAttempts + 1
            val lockout = PrivacyLockCrypto.lockoutDurationMillis(fails)
            updateSettings {
                it.copy(
                    journalLockFailedAttempts = fails,
                    journalLockLockoutUntilMillis = if (lockout > 0) now + lockout else 0L
                )
            }
        }
        return ok
    }

    fun setAppLockPin(pin: String) {
        val verifier = PrivacyLockCrypto.createVerifier(pin)
        _appUnlocked.value = true
        updateSettings {
            it.copy(
                appLockEnabled = true,
                appLockSalt = verifier.saltBase64,
                appLockHash = verifier.hashBase64,
                appLockFailedAttempts = 0,
                appLockLockoutUntilMillis = 0L
            )
        }
    }

    fun disableAppLock() {
        _appUnlocked.value = true
        updateSettings {
            it.copy(appLockEnabled = false, appLockSalt = "", appLockHash = "")
        }
    }

    fun setJournalLockPin(pin: String, includeReviews: Boolean) {
        val verifier = PrivacyLockCrypto.createVerifier(pin)
        _journalUnlocked.value = true
        updateSettings {
            it.copy(
                journalLockEnabled = true,
                journalLockReuseAppPin = false,
                journalLockIncludeReviews = includeReviews,
                journalLockSalt = verifier.saltBase64,
                journalLockHash = verifier.hashBase64,
                journalLockFailedAttempts = 0,
                journalLockLockoutUntilMillis = 0L
            )
        }
    }

    fun enableJournalLockReusingAppPin(includeReviews: Boolean) {
        _journalUnlocked.value = true
        updateSettings {
            it.copy(
                journalLockEnabled = true,
                journalLockReuseAppPin = true,
                journalLockIncludeReviews = includeReviews
            )
        }
    }

    fun disableJournalLock() {
        _journalUnlocked.value = true
        updateSettings {
            it.copy(journalLockEnabled = false, journalLockSalt = "", journalLockHash = "", journalLockReuseAppPin = false)
        }
    }

    fun lockJournalNow() {
        _journalUnlocked.value = false
    }

    fun lockAppNow() {
        if (settings.value.appLockEnabled) _appUnlocked.value = false
    }

    // --- Categories ---

    fun saveCategory(cat: CategoryEntity) {
        viewModelScope.launch {
            repo.saveCategory(cat)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun archiveCategory(cat: CategoryEntity, archived: Boolean) {
        viewModelScope.launch { repo.archiveCategory(cat, archived) }
    }

    fun deleteCategorySafely(categoryId: Long, reassignToId: Long?) {
        viewModelScope.launch { repo.safeDeleteCategory(categoryId, reassignToId) }
    }

    // --- Calendar ---

    fun saveCalendarItem(item: CalendarItemEntity, rules: List<ReminderRuleEntity> = emptyList()) {
        viewModelScope.launch {
            val id = repo.saveCalendarItem(item, rules)
            LumaAlarmScheduler.scheduleItemReminders(app, item.copy(id = id), rules, settings.value)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun toggleCalendarItemCompleted(item: CalendarItemEntity) {
        viewModelScope.launch {
            repo.toggleCalendarItemCompleted(item)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun deleteCalendarItem(id: Long) {
        viewModelScope.launch {
            repo.deleteCalendarItem(id)
            WidgetRefresher.refreshAll(app)
        }
    }

    // --- Sleep ---

    fun startSleep() {
        viewModelScope.launch {
            repo.startSleepSession()
            WidgetRefresher.refreshAll(app)
            showBanner("Sleep session started — rest peacefully.")
        }
    }

    fun wakeUpSleep() {
        viewModelScope.launch {
            val closed = repo.endActiveSleepSession()
            WidgetRefresher.refreshAll(app)
            if (closed != null) {
                showBanner("Logged ${LumaTimeEngine.formatDurationMinutes(closed.durationMinutes)} sleep.")
            }
        }
    }

    fun saveManualSleep(existing: SleepLogEntity?, dateIso: String, startMillis: Long, endMillis: Long, notes: String) {
        viewModelScope.launch {
            repo.saveOrEditSleepLog(existing, dateIso, startMillis, endMillis, notes)
            WidgetRefresher.refreshAll(app)
            showBanner("Sleep log saved.")
        }
    }

    fun deleteSleep(log: SleepLogEntity) {
        viewModelScope.launch {
            repo.deleteSleepLog(log)
            WidgetRefresher.refreshAll(app)
        }
    }

    // --- Freestyle & Flash Interruptions ---

    fun startFreestyle(activityType: String) {
        viewModelScope.launch {
            repo.setFreestyleOn(activityType)
            if (settings.value.freestyleHourlyCheckInEnabled && settings.value.globalFlashEnabled) {
                LumaAlarmScheduler.scheduleFreestyleCheckIn(app, activityType)
            }
            WidgetRefresher.refreshAll(app)
        }
    }

    fun pauseFreestyle() {
        viewModelScope.launch {
            repo.setFreestylePause()
            LumaAlarmScheduler.cancelFreestyleCheckIn(app)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun stopAndSaveFreestyle(title: String, activityType: String, notes: String) {
        viewModelScope.launch {
            LumaAlarmScheduler.cancelFreestyleCheckIn(app)
            repo.stopAndLogFreestyle(title, activityType, notes)
            WidgetRefresher.refreshAll(app)
            showBanner("Freestyle activity saved.")
        }
    }

    fun turnOffFreestyle() {
        viewModelScope.launch {
            LumaAlarmScheduler.cancelFreestyleCheckIn(app)
            repo.resetFreestyleOff()
            WidgetRefresher.refreshAll(app)
        }
    }

    fun addManualFreestyle(log: FreestyleLogEntity) {
        viewModelScope.launch {
            repo.addManualFreestyleLog(log)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun deleteFreestyle(id: Long) {
        viewModelScope.launch {
            repo.deleteFreestyleLog(id)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun triggerFlashInterruption(payload: FlashInterruptionPayload) {
        _activeFlashEvent.value = payload
    }

    fun dismissFlashInterruption() {
        _activeFlashEvent.value = null
    }

    // --- Alarms ---

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val id = repo.saveAlarm(alarm)
            val saved = alarm.copy(id = id)
            if (saved.enabled) {
                LumaAlarmScheduler.scheduleAlarm(app, saved, settings.value.manualTimeZoneId)
            } else {
                LumaAlarmScheduler.cancelAlarm(app, saved.id)
            }
        }
    }

    fun deleteAlarm(id: Long) {
        viewModelScope.launch {
            LumaAlarmScheduler.cancelAlarm(app, id)
            repo.deleteAlarm(id)
        }
    }

    fun refundAlarmPenalty(outcome: AlarmOutcomeEntity, reason: String) {
        viewModelScope.launch {
            repo.refundAlarmPenalty(outcome, reason)
            WidgetRefresher.refreshAll(app)
            showBanner("Missed alarm penalty reversed.")
        }
    }

    // --- Diary, Reviews & Series ---

    fun saveDiary(entry: DiaryEntryEntity, createMarker: Boolean = true) {
        viewModelScope.launch {
            repo.saveDiaryEntry(entry, createMarker)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun deleteDiary(id: Long) {
        viewModelScope.launch { repo.deleteDiaryEntry(id) }
    }

    fun saveReview(review: ReviewEntity) {
        viewModelScope.launch { repo.saveReview(review) }
    }

    fun deleteReview(id: Long) {
        viewModelScope.launch { repo.deleteReview(id) }
    }

    fun saveSeries(series: SeriesEntity) {
        viewModelScope.launch { repo.saveSeries(series) }
    }

    fun deleteSeries(id: Long) {
        viewModelScope.launch { repo.deleteSeries(id) }
    }

    fun commitMediaImport(preview: MediaImportPreview) {
        viewModelScope.launch {
            val today = coreUiState.value.todayIso
            val (moviesAdded, seriesAdded, seriesReviewsAdded) = repo.bulkImportMoviesAndSeries(preview, today)
            val summaryParts = buildList {
                if (moviesAdded > 0) add("$moviesAdded movie(s)")
                if (seriesAdded > 0) add("$seriesAdded series")
                if (seriesReviewsAdded > 0) add("$seriesReviewsAdded series/episode review(s)")
            }
            val msg = if (summaryParts.isEmpty()) {
                "No new movies or series were imported (all duplicates)."
            } else {
                "Imported ${summaryParts.joinToString(", ")}."
            }
            showBanner(msg)
        }
    }

    // --- College ---

    fun saveSemester(semester: SemesterEntity) {
        viewModelScope.launch { repo.saveSemester(semester) }
    }

    fun setActiveSemester(id: Long) {
        viewModelScope.launch { repo.setActiveSemester(id) }
    }

    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch { repo.saveSubject(subject) }
    }

    fun deleteSubject(id: Long) {
        viewModelScope.launch { repo.deleteSubject(id) }
    }

    fun saveLecture(lecture: LectureEntity) {
        viewModelScope.launch {
            repo.saveLecture(lecture)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun deleteLecture(id: Long) {
        viewModelScope.launch { repo.deleteLecture(id) }
    }

    fun markAttendance(semesterId: Long, subjectId: Long, lectureId: Long, dateIso: String, status: String, reason: String = "") {
        viewModelScope.launch {
            repo.markAttendance(semesterId, subjectId, lectureId, dateIso, status, reason)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun saveSubjectResult(result: SubjectResultEntity) {
        viewModelScope.launch { repo.saveSubjectResult(result) }
    }

    fun deleteSubjectResult(id: Long) {
        viewModelScope.launch { repo.deleteSubjectResult(id) }
    }

    fun attachSemesterResultPdf(semesterId: Long, pdfUri: String?, pdfName: String) {
        viewModelScope.launch {
            repo.updateSemesterResultPdf(semesterId, pdfUri, pdfName)
            showBanner(if (pdfUri != null) "Attached result PDF: $pdfName" else "Removed result PDF")
        }
    }

    fun addSubjectWithGtuResult(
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
        viewModelScope.launch {
            repo.addSubjectWithGtuResult(
                semesterId = semesterId,
                subjectName = subjectName,
                subjectCode = subjectCode,
                credits = credits,
                gtuGrade = gtuGrade,
                midSemMarks = midSemMarks,
                internalMarks = internalMarks,
                bonusMarks = bonusMarks,
                externalMarks = externalMarks
            )
            showBanner("Saved GTU result for $subjectName")
        }
    }

    fun commitCollegeImport(semesterId: Long, preview: CollegeImportPreview) {
        viewModelScope.launch {
            repo.commitCollegeImport(semesterId, preview)
            WidgetRefresher.refreshAll(app)
            showBanner("Imported ${preview.subjects.count { !it.isDuplicate }} subjects and ${preview.lectures.count { !it.isDuplicate }} lectures.")
        }
    }

    // --- Quotes, Widgets, Backup, Diagnostics ---

    fun saveQuote(quote: QuoteEntity) {
        viewModelScope.launch { repo.saveQuote(quote) }
    }

    fun deleteQuote(id: Long) {
        viewModelScope.launch { repo.deleteQuote(id) }
    }

    fun saveWidgetSection(section: WidgetSectionEntity) {
        viewModelScope.launch {
            repo.saveWidgetSection(section)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun deleteWidgetSection(id: Long) {
        viewModelScope.launch {
            repo.deleteWidgetSection(id)
            WidgetRefresher.refreshAll(app)
        }
    }

    fun reorderWidgetSections(ordered: List<WidgetSectionEntity>) {
        viewModelScope.launch {
            repo.reorderWidgetSections(ordered)
            WidgetRefresher.refreshAll(app)
        }
    }

    suspend fun exportBackupJson(): String = BackupManager.exportToJson(repo.db)

    fun inspectBackupJson(json: String): BackupIntegrityReport = BackupManager.inspectBackup(json)

    suspend fun mergeRestoreBackupJson(json: String): RestoreSummary {
        val summary = BackupManager.mergeRestoreFromJson(repo.db, json)
        WidgetRefresher.refreshAll(app)
        return summary
    }

    fun clearAllUserData() {
        viewModelScope.launch {
            repo.clearAllUserData()
            WidgetRefresher.refreshAll(app)
            showBanner("All local records cleared and defaults restored.")
        }
    }

    fun clearCrashReports() {
        viewModelScope.launch { repo.clearCrashReports() }
    }
}

data class FlashInterruptionPayload(
    val title: String,
    val contextLabel: String,
    val detail: String,
    val isFreestyleCheckIn: Boolean = false,
    val calendarItemId: Long? = null
)
