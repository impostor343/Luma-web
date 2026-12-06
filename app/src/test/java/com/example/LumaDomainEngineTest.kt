package com.example

import com.example.core.time.LumaTimeEngine
import com.example.data.db.AttendanceEntity
import com.example.data.db.AttendanceStatus
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.db.LedgerSourceType
import com.example.data.db.PointLedgerEntity
import com.example.data.db.SemesterEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SubjectResultEntity
import com.example.data.prefs.LumaSettings
import com.example.data.prefs.OversleepRoundingPolicy
import com.example.data.prefs.SnoozeMissedPolicy
import com.example.domain.engine.AttendanceCalculator
import com.example.domain.engine.GtuGrade
import com.example.domain.engine.GtuGradeCalculator
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotExpression
import com.example.domain.engine.ScoringEngine
import com.example.domain.importtool.CollegeImportParser
import com.example.domain.importtool.MediaImportParser
import com.example.platform.ads.AdPlacement
import com.example.platform.ads.LumaAdConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LumaDomainEngineTest {

    private val defaultSettings = LumaSettings(manualTimeZoneId = "UTC")

    @Test
    fun scoringEngine_excludesFutureBlocksFromDailyAverageDenominator() {
        // 11:59 AM -> 4 blocks started (0..3). Scores: 80, 70, 90, 60 -> average 75% (NOT 300/8 = 37.5%)
        val today = "2026-04-10"
        val items = listOf(
            CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "B0", dateIso = today, startMinute = 0, endMinute = 180, pointOverride = 80.0),
            CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "B1", dateIso = today, startMinute = 180, endMinute = 360, pointOverride = 70.0),
            CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "B2", dateIso = today, startMinute = 360, endMinute = 540, pointOverride = 90.0),
            CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "B3", dateIso = today, startMinute = 540, endMinute = 719, pointOverride = 60.0),
            // Future schedule in block 5 must be ignored completely
            CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "Future", dateIso = today, startMinute = 900, endMinute = 1080, pointOverride = 100.0)
        )

        val report = ScoringEngine.calculateDailyScore(
            dateIso = today,
            todayIso = today,
            nowMinuteOfDay = 719,
            calendarItems = items,
            freestyleLogs = emptyList(),
            sleepLogs = emptyList(),
            ledgerEntries = emptyList(),
            settings = defaultSettings
        )

        assertEquals(8, report.blocks.size)
        assertEquals(4, report.startedBlockCount)
        assertEquals(75, report.dailyAveragePercent)
        assertTrue(report.blocks[4].isFuture)
        assertEquals(0.0, report.blocks[5].finalScore, 0.01)
    }

    @Test
    fun scoringEngine_deduplicatesOverlappingIntervalsAndCapsAt100() {
        val today = "2026-04-10"
        // Two overlapping 2-hour activities from 9:00 to 11:00; higher-priority completed TASK wins cleanly (no double count)
        val items = listOf(
            CalendarItemEntity(
                itemType = CalendarItemType.SCHEDULE,
                title = "Background Schedule",
                dateIso = today,
                startMinute = 540,
                endMinute = 660,
                isPlanned = true,
                plannedRateSnapshot = 40.0
            ),
            CalendarItemEntity(
                itemType = CalendarItemType.TASK,
                title = "Deep Focus Task",
                dateIso = today,
                startMinute = 540,
                endMinute = 660,
                isPlanned = true,
                isCompleted = true,
                plannedRateSnapshot = 30.0
            )
        )

        val report = ScoringEngine.calculateDailyScore(
            dateIso = today,
            todayIso = today,
            nowMinuteOfDay = 720,
            calendarItems = items,
            freestyleLogs = emptyList(),
            sleepLogs = emptyList(),
            ledgerEntries = emptyList(),
            settings = defaultSettings
        )

        // Task wins over Schedule for 2 hours @ 30 pts/hr = 60.0 (NOT 60 + 80 = 140)
        assertEquals(60.0, report.blocks[3].finalScore, 0.2)

        // Cap at 100 pts per block even with huge override
        val cappedReport = ScoringEngine.calculateDailyScore(
            dateIso = today,
            todayIso = today,
            nowMinuteOfDay = 720,
            calendarItems = listOf(
                CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "Huge", dateIso = today, startMinute = 540, endMinute = 660, pointOverride = 250.0)
            ),
            freestyleLogs = emptyList(),
            sleepLogs = emptyList(),
            ledgerEntries = emptyList(),
            settings = defaultSettings
        )
        assertEquals(100.0, cappedReport.blocks[3].finalScore, 0.01)
    }

    @Test
    fun scoringEngine_oversleepPolicyUsesCompletedExtraHoursAndIgnoresOpenSessions() {
        // Default: 8h (480m) max, 2 pts per completed extra hour
        assertEquals(0.0, ScoringEngine.calculateOversleepPenalty(480, isOpen = false, defaultSettings), 0.01)
        assertEquals(0.0, ScoringEngine.calculateOversleepPenalty(539, isOpen = false, defaultSettings), 0.01)
        assertEquals(2.0, ScoringEngine.calculateOversleepPenalty(540, isOpen = false, defaultSettings), 0.01)
        assertEquals(4.0, ScoringEngine.calculateOversleepPenalty(620, isOpen = false, defaultSettings), 0.01)
        // Open session must NEVER incur penalty
        assertEquals(0.0, ScoringEngine.calculateOversleepPenalty(720, isOpen = true, defaultSettings), 0.01)

        // Sleep edit preview: reducing 10h20m (-4 pts) down to 8h30m (0 pts) yields +4.0 net refund
        val existing = SleepLogEntity(id = 1, dateIso = "2026-04-10", startMillis = 0L, endMillis = 620 * 60_000L, isOpen = false, durationMinutes = 620, oversleepPenaltyApplied = 4.0)
        val preview = ScoringEngine.previewSleepEditAdjustment(existing, newDurationMinutes = 510, isOpen = false, settings = defaultSettings)
        assertEquals(4.0, preview.oldPenalty, 0.01)
        assertEquals(0.0, preview.newPenalty, 0.01)
        assertEquals(4.0, preview.netAdjustment, 0.01)

        // Half-hour policy verification
        val halfHourSettings = defaultSettings.copy(oversleepRounding = OversleepRoundingPolicy.HALF_HOURS)
        assertEquals(3.0, ScoringEngine.calculateOversleepPenalty(570, isOpen = false, halfHourSettings), 0.01)
    }

    @Test
    fun scoringEngine_missedAlarmPolicyRespectsGraceWindowUncertainDeliveryAndSnooze() {
        val scheduled = 1_700_000_000_000L
        val delivered = scheduled + 1_000L

        // Dismissed within 5-minute grace window -> 0 penalty
        val inGrace = ScoringEngine.evaluateAlarmOutcome(
            scheduledMillis = scheduled,
            deliveredMillis = delivered,
            handledAtMillis = delivered + 4 * 60_000L,
            wasSnoozed = false,
            snoozeCount = 0,
            nowMillis = delivered + 4 * 60_000L,
            gracePeriodMinutes = 5,
            settings = defaultSettings
        )
        assertFalse(inGrace.shouldMarkMissed)
        assertEquals(0.0, inGrace.penaltyAmount, 0.01)

        // Unhandled past 5-minute grace window -> -5 pts penalty
        val missed = ScoringEngine.evaluateAlarmOutcome(
            scheduledMillis = scheduled,
            deliveredMillis = delivered,
            handledAtMillis = null,
            wasSnoozed = false,
            snoozeCount = 0,
            nowMillis = delivered + 6 * 60_000L,
            gracePeriodMinutes = 5,
            settings = defaultSettings
        )
        assertTrue(missed.shouldMarkMissed)
        assertEquals(5.0, missed.penaltyAmount, 0.01)

        // Uncertain delivery (deliveredMillis == null) -> NEVER penalized
        val uncertain = ScoringEngine.evaluateAlarmOutcome(
            scheduledMillis = scheduled,
            deliveredMillis = null,
            handledAtMillis = null,
            wasSnoozed = false,
            snoozeCount = 0,
            nowMillis = scheduled + 20 * 60_000L,
            gracePeriodMinutes = 5,
            settings = defaultSettings
        )
        assertFalse(uncertain.shouldMarkMissed)
        assertEquals(0.0, uncertain.penaltyAmount, 0.01)

        // Legitimately snoozed under default policy -> NOT prematurely penalized
        val snoozed = ScoringEngine.evaluateAlarmOutcome(
            scheduledMillis = scheduled,
            deliveredMillis = delivered,
            handledAtMillis = null,
            wasSnoozed = true,
            snoozeCount = 1,
            nowMillis = delivered + 10 * 60_000L,
            gracePeriodMinutes = 5,
            settings = defaultSettings.copy(snoozeMissedPolicy = SnoozeMissedPolicy.NEVER_PENALIZE_WHILE_SNOOZED)
        )
        assertFalse(snoozed.shouldMarkMissed)
    }

    @Test
    fun scoringEngine_reversedLedgerEntriesNeverCreatePhantomBonuses() {
        val today = "2026-04-10"
        val ledger = listOf(
            PointLedgerEntity(sourceKey = "sleep_oversleep_1", dateIso = today, blockIndex = 2, sourceType = LedgerSourceType.OVERSLEEP, title = "Oversleep", reason = "10h sleep", pointsDelta = -4.0, isReversed = true, reversedByKey = "rev_1"),
            PointLedgerEntity(sourceKey = "rev_1", dateIso = today, blockIndex = 2, sourceType = LedgerSourceType.REVERSAL, title = "Reversal", reason = "Edited sleep", pointsDelta = 4.0, isReversed = false)
        )
        val report = ScoringEngine.calculateDailyScore(
            dateIso = today,
            todayIso = today,
            nowMinuteOfDay = 720,
            calendarItems = emptyList(),
            freestyleLogs = emptyList(),
            sleepLogs = emptyList(),
            ledgerEntries = ledger,
            settings = defaultSettings
        )
        assertEquals(0.0, report.blocks[2].bonusPoints, 0.01)
        assertEquals(0.0, report.blocks[2].deductionPoints, 0.01)
        assertEquals(0.0, report.blocks[2].finalScore, 0.01)
    }

    @Test
    fun mascotEngine_evaluatesCombinedScoreSleepyAngryPanicAndManualModes() {
        assertEquals(6, MascotEngine.companions.size)
        assertEquals("lumi", MascotEngine.companionById("sora").id)
        assertEquals("lumi", MascotEngine.companionById("sprout").id)
        assertEquals("nori", MascotEngine.companionById("mallow").id)
        assertEquals("kibo", MascotEngine.companionById("ren").id)
        assertEquals(15, MascotExpression.entries.size)

        // Both scores missing -> neutral
        val emptyMood = MascotEngine.evaluateMood(null, null, false, null, 0, false, defaultSettings)
        assertEquals(MascotExpression.NEUTRAL, emptyMood.expression)
        assertNull(emptyMood.combinedScorePercent)

        // Combined average (80 + 90) / 2 = 85 -> CELEBRATE (>=85)
        val celebrate = MascotEngine.evaluateMood(80, 90, false, null, 0, false, defaultSettings)
        assertEquals(85, celebrate.combinedScorePercent)
        assertEquals(MascotExpression.CELEBRATE, celebrate.expression)

        // Active sleep -> SLEEPY (never ANGRY even if long)
        val sleepy = MascotEngine.evaluateMood(70, 70, isCurrentlySleeping = true, confirmedLatestSleepMinutes = 650, urgentDeadlineCount = 2, isFreestyleActive = false, settings = defaultSettings)
        assertEquals(MascotExpression.SLEEPY, sleepy.expression)

        // Confirmed oversleep > 9h (540m) -> ANGRY
        val angry = MascotEngine.evaluateMood(70, 70, isCurrentlySleeping = false, confirmedLatestSleepMinutes = 570, urgentDeadlineCount = 0, isFreestyleActive = false, settings = defaultSettings)
        assertEquals(MascotExpression.ANGRY, angry.expression)

        // Urgent deadlines -> PANIC + exact badge count
        val panic = MascotEngine.evaluateMood(80, 80, false, 450, urgentDeadlineCount = 3, isFreestyleActive = false, settings = defaultSettings)
        assertEquals(MascotExpression.PANIC, panic.expression)
        assertEquals(3, panic.urgentDeadlineCount)
        assertTrue(panic.showDeadlineBadge)

        // Manual expression mode respected
        val manual = MascotEngine.evaluateMood(20, 20, false, null, 0, false, defaultSettings.copy(mascotAutoExpression = false, mascotManualExpression = MascotExpression.CURIOUS.name))
        assertEquals(MascotExpression.CURIOUS, manual.expression)
    }

    @Test
    fun attendanceCalculator_integerSafeThresholdExcludesPendingFutureAndHandlesCancelledPolicy() {
        val today = "2026-04-10"
        val records = listOf(
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 1, dateIso = "2026-04-01", status = AttendanceStatus.ATTENDED),
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 2, dateIso = "2026-04-02", status = AttendanceStatus.ATTENDED),
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 3, dateIso = "2026-04-03", status = AttendanceStatus.ATTENDED),
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 4, dateIso = "2026-04-04", status = AttendanceStatus.ABSENT),
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 5, dateIso = "2026-04-05", status = AttendanceStatus.CANCELLED),
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 6, dateIso = "2026-04-06", status = AttendanceStatus.PENDING),
            AttendanceEntity(semesterId = 1, subjectId = 1, lectureId = 7, dateIso = "2026-04-20", status = AttendanceStatus.ABSENT) // future
        )

        // 3/4 = 75.0% when cancelled excluded -> meets 75% threshold, 0 safe absences
        val excl = AttendanceCalculator.calculate(records, today, thresholdPercent = 75, countCancelledInTotal = false)
        assertEquals(4, excl.countableTotal)
        assertEquals(75.0, excl.percentage, 0.01)
        assertTrue(excl.meetsThreshold)
        assertEquals(0, excl.safeAbsences)
        assertEquals(0, excl.recoveryLecturesNeeded)

        // 3/5 = 60.0% when cancelled counted -> below 75%, needs 3 consecutive lectures ((3+3)/(5+3) = 6/8 = 75%)
        val incl = AttendanceCalculator.calculate(records, today, thresholdPercent = 75, countCancelledInTotal = true)
        assertEquals(5, incl.countableTotal)
        assertEquals(60.0, incl.percentage, 0.01)
        assertFalse(incl.meetsThreshold)
        assertEquals(3, incl.recoveryLecturesNeeded)

        // Subject result marks with bonus cap
        val resSummary = AttendanceCalculator.calculateResult(
            SubjectResultEntity(
                semesterId = 1, subjectId = 1,
                midSemMarks = 18.0, maxMidSemMarks = 20.0,
                internalMarks = 19.0, maxInternalMarks = 20.0,
                bonusMarks = 5.0, maxBonusMarks = 5.0,
                externalMarks = 50.0, maxExternalMarks = 60.0
            )
        )
        // Internal capped at 40.0 (18+19+5=42 -> capped at 40), plus 50 external = 90/100 = 90%
        assertEquals(40.0, resSummary.internalEarned, 0.01)
        assertEquals(90.0, resSummary.percentage, 0.01)
    }

    @Test
    fun gtuGradeCalculator_computesOfficialSpiCpiCgpaPercentageBacklogsAndClass() {
        val sem1 = SemesterEntity(id = 1L, name = "Sem 1", semesterNumber = 1, startDateIso = "2025-07-01", endDateIso = "2025-11-30")
        val sem2 = SemesterEntity(id = 2L, name = "Sem 2", semesterNumber = 2, startDateIso = "2026-01-01", endDateIso = "2026-05-30")
        val sem3 = SemesterEntity(id = 3L, name = "Sem 3", semesterNumber = 3, startDateIso = "2026-07-01", endDateIso = "2026-11-30")

        // Sem 1: 4cr AA(10) + 4cr AB(9) + 2cr BB(8) = (40 + 36 + 16) / 10 = 92 / 10 = 9.20
        val sem1Results = listOf(
            SubjectResultEntity(semesterId = 1L, subjectId = 1L, subjectName = "Maths 1", credits = 4.0, gtuGrade = "AA"),
            SubjectResultEntity(semesterId = 1L, subjectId = 2L, subjectName = "PPS", credits = 4.0, gtuGrade = "AB"),
            SubjectResultEntity(semesterId = 1L, subjectId = 3L, subjectName = "Workshop", credits = 2.0, gtuGrade = "BB")
        )
        val s1Summary = GtuGradeCalculator.calculateSemesterSpi(sem1Results)
        assertEquals(9.20, s1Summary.spi, 0.01)
        assertEquals(10.0, s1Summary.totalCredits, 0.01)
        assertEquals(10.0, s1Summary.earnedCredits, 0.01)
        assertEquals(0, s1Summary.backlogCount)
        assertEquals(87.0, s1Summary.equivalentPercentage, 0.01) // (9.20 - 0.5) * 10 = 87.0%

        // Sem 2: 5cr BB(8) + 5cr BC(7) = (40 + 35) / 10 = 7.50
        val sem2Results = listOf(
            SubjectResultEntity(semesterId = 2L, subjectId = 4L, subjectName = "DSA", credits = 5.0, gtuGrade = "BB"),
            SubjectResultEntity(semesterId = 2L, subjectId = 5L, subjectName = "DBMS", credits = 5.0, gtuGrade = "BC")
        )
        // Sem 3: 4cr AB(9) + 4cr CC(6) = (36 + 24) / 8 = 7.50
        val sem3Results = listOf(
            SubjectResultEntity(semesterId = 3L, subjectId = 6L, subjectName = "OS", credits = 4.0, gtuGrade = "AB"),
            SubjectResultEntity(semesterId = 3L, subjectId = 7L, subjectName = "CN", credits = 4.0, gtuGrade = "CC")
        )

        val allResults = sem1Results + sem2Results + sem3Results
        // Viewing Sem 2: SPI=7.50, CPI (Sem 1..2) = (92+75)/20 = 8.35, CGPA (Sem 1..3) = (92+75+60)/28 = 227/28 = 8.11
        val cumAtSem2 = GtuGradeCalculator.calculateCumulative(listOf(sem1, sem2, sem3), allResults, activeSemesterId = 2L)
        assertEquals(7.50, cumAtSem2.activeSemesterSpi, 0.01)
        assertEquals(8.35, cumAtSem2.cpiUpToActiveSemester, 0.01)
        assertEquals(8.11, cumAtSem2.cgpaOverall, 0.01)
        assertEquals(76.10, cumAtSem2.equivalentPercentage, 0.05) // (8.11 - 0.5) * 10 = 76.10%
        assertEquals("First Class with Distinction", cumAtSem2.degreeClass)
        assertEquals(3, cumAtSem2.gradedSemestersCount)

        // Backlog (FF) keeps credits in denominator with 0 grade points
        val backlogResults = listOf(
            SubjectResultEntity(semesterId = 1L, subjectId = 10L, subjectName = "Maths", credits = 4.0, gtuGrade = "AA"),
            SubjectResultEntity(semesterId = 1L, subjectId = 11L, subjectName = "Physics", credits = 4.0, gtuGrade = "FF")
        )
        val backlogSummary = GtuGradeCalculator.calculateSemesterSpi(backlogResults)
        assertEquals(5.00, backlogSummary.spi, 0.01) // (40 + 0) / 8 = 5.0
        assertEquals(8.0, backlogSummary.totalCredits, 0.01)
        assertEquals(4.0, backlogSummary.earnedCredits, 0.01)
        assertEquals(1, backlogSummary.backlogCount)
        assertEquals(GtuGrade.FF, GtuGrade.fromCode("ff"))
    }

    @Test
    fun collegeImportParser_handlesJsonCsvMalformedInputAndDuplicates() {
        val csv = """
            Subject, Day, Start, End, Room, Teacher
            Data Structures, Monday, 09:00, 10:00, 302, Dr. Patel
            Data Structures, Monday, 09:00, 10:00, 302, Dr. Patel
            Algorithms, Wednesday, 11:00, 12:30, 105, Prof. Lin
        """.trimIndent()

        val preview = CollegeImportParser.parse(csv, existingSubjectNames = emptySet(), existingLectureKeys = emptySet())
        assertTrue(preview.isValid)
        assertEquals(2, preview.subjects.size)
        assertEquals(3, preview.lectures.size)
        assertEquals(1, preview.lectures.count { it.isDuplicate })

        val brokenJson = CollegeImportParser.parse("{ not valid json", emptySet(), emptySet())
        assertFalse(brokenJson.isValid)
        assertTrue(brokenJson.errors.isNotEmpty())
    }

    @Test
    fun timeEngine_formats12h24hAndOvernightDurationsCorrectly() {
        assertEquals("12:00 AM", LumaTimeEngine.formatTime(0, use24Hour = false))
        assertEquals("00:00", LumaTimeEngine.formatTime(0, use24Hour = true))
        assertEquals("1:30 PM", LumaTimeEngine.formatTime(13 * 60 + 30, use24Hour = false))
        assertEquals("13:30", LumaTimeEngine.formatTime(13 * 60 + 30, use24Hour = true))

        val (start, end) = LumaTimeEngine.buildSleepEpochRange("2026-04-10", 23 * 60, 7 * 60 + 30, "UTC")
        assertEquals(8 * 60 + 30, LumaTimeEngine.durationMinutesBetween(start, end))
    }

    @Test
    fun adPolicy_prohibitsCriticalAndPrivateScreensAlways() {
        assertTrue(LumaAdConfig.isPlacementPermitted(AdPlacement.HOME_FOOTER_BANNER, adsEnabled = true))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.HOME_FOOTER_BANNER, adsEnabled = false))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.ALARM_SCREEN, adsEnabled = true))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.ALARM_RINGING, adsEnabled = true))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.LOCK_SCREEN, adsEnabled = true))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.PRIVATE_DIARY, adsEnabled = true))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.FLASH_INTERRUPTION, adsEnabled = true))
        assertFalse(LumaAdConfig.isPlacementPermitted(AdPlacement.PERMISSION_PROMPT, adsEnabled = true))
    }

    @Test
    fun mediaImportParser_bulkParsesMoviesSeriesEpisodesDeduplicatesAndRejectsOtherCategories() {
        val prompt = MediaImportParser.generateMoviesAndSeriesPrompt("Series")
        assertTrue(prompt.contains("\"movies\""))
        assertTrue(prompt.contains("\"series\""))
        assertTrue(prompt.contains("episodeReviews"))

        val bulkJson = """
            ```json
            {
              "movies": [
                { "title": "Interstellar", "genre": "Sci-Fi", "releaseYear": 2014, "rating": 4.5, "review": "Masterpiece", "good": "Score", "bad": "Long" },
                { "title": "Dune", "genre": "Sci-Fi", "rating": 5.0 }
              ],
              "series": [
                {
                  "title": "Dark",
                  "seasons": 3,
                  "episodes": 26,
                  "genre": "Mystery",
                  "rating": 5.0,
                  "review": "Tight time-travel plot",
                  "episodeReviews": [
                    { "season": 1, "episode": 1, "title": "Secrets", "rating": 4.5, "review": "Strong hook" },
                    { "season": 1, "episode": 2, "title": "Lies", "rating": 4.0 }
                  ]
                }
              ]
            }
            ```
        """.trimIndent()

        val preview = MediaImportParser.parse(
            rawInput = bulkJson,
            existingSeriesTitles = setOf("Breaking Bad"),
            existingReviewKeys = setOf(MediaImportParser.reviewDedupKey("Movies", "Dune"))
        )
        assertTrue(preview.isValid)
        assertEquals(2, preview.movies.size)
        assertEquals(1, preview.newMovieCount)
        assertEquals(1, preview.duplicateMovieCount)
        assertEquals(1, preview.newSeriesShelfCount)
        assertEquals(1, preview.newSeriesOverallReviewCount)
        assertEquals(2, preview.newEpisodeReviewCount)

        // Flat array with non-movie/series entry (e.g. Books) must be skipped with warning
        val mixedFlat = """
            [
              { "title": "Atomic Habits", "category": "Books", "rating": 4.5 },
              { "title": "Inception", "category": "Movies", "rating": 5.0 }
            ]
        """.trimIndent()
        val flatPreview = MediaImportParser.parse(mixedFlat)
        assertTrue(flatPreview.isValid)
        assertEquals(1, flatPreview.newMovieCount)
        assertEquals(0, flatPreview.series.size)
        assertTrue(flatPreview.warnings.any { it.contains("Atomic Habits") })

        // Mascot crying symbol must never be a water drop emoji
        assertFalse(MascotExpression.CRYING.symbol.contains("💧"))
    }
}
