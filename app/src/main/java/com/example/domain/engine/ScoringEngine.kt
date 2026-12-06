package com.example.domain.engine

import com.example.core.time.LumaTimeEngine
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.db.FreestyleLogEntity
import com.example.data.db.PointLedgerEntity
import com.example.data.db.SleepLogEntity
import com.example.data.prefs.LumaSettings
import com.example.data.prefs.OversleepRoundingPolicy
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class BlockBreakdown(
    val blockIndex: Int,
    val startMinute: Int,
    val endMinute: Int,
    val isFuture: Boolean,
    val isCurrent: Boolean,
    val elapsedMinutes: Int,
    val sleepPoints: Double,
    val plannedPoints: Double,
    val unplannedPoints: Double,
    val bonusPoints: Double,
    val deductionPoints: Double,
    val finalScore: Double
)

data class DailyScoreReport(
    val dateIso: String,
    val blocks: List<BlockBreakdown>,
    val startedBlockCount: Int,
    val dailyAveragePercent: Int,
    val cumulativePoints: Double,
    val hasEligibleActivity: Boolean
)

data class MonthScoreReport(
    val year: Int,
    val month1Based: Int,
    val eligibleDayCount: Int,
    val monthlyAveragePercent: Int,
    val cumulativePoints: Double,
    val dailyReports: List<DailyScoreReport>
)

data class SleepPenaltyPreview(
    val oldDurationMinutes: Int,
    val newDurationMinutes: Int,
    val oldPenalty: Double,
    val newPenalty: Double,
    val netAdjustment: Double // positive means refund, negative means extra deduction
)

data class AlarmPenaltyEvaluation(
    val shouldMarkMissed: Boolean,
    val penaltyAmount: Double,
    val reason: String
)

/**
 * Single authoritative scoring engine for LUMA.
 * Drives Home dashboard, Calendar history, Monthly Wrap, Mascot, and Widgets identically.
 */
object ScoringEngine {

    private data class MinuteClaim(
        val startMinute: Int,
        val endMinute: Int,
        val pointsPerMinute: Double,
        val isPlanned: Boolean,
        val isSleep: Boolean,
        val priority: Int // Higher wins on overlap (planned task > schedule > freestyle > sleep)
    )

    /**
     * Calculates oversleep penalty strictly from a CLOSED, valid sleep session.
     * Open/incomplete sessions always return 0.0.
     */
    fun calculateOversleepPenalty(
        durationMinutes: Int,
        isOpen: Boolean,
        settings: LumaSettings
    ): Double {
        if (isOpen || !settings.oversleepDeductionEnabled || durationMinutes <= settings.sleepMaxMinutes) {
            return 0.0
        }
        val extraMinutes = durationMinutes - settings.sleepMaxMinutes
        val rawPenalty = when (settings.oversleepRounding) {
            OversleepRoundingPolicy.COMPLETED_HOURS -> {
                val completedHours = extraMinutes / 60
                completedHours * settings.oversleepPointsPerExtraHour
            }
            OversleepRoundingPolicy.HALF_HOURS -> {
                val halfHours = extraMinutes / 30
                halfHours * (settings.oversleepPointsPerExtraHour / 2.0)
            }
            OversleepRoundingPolicy.EXACT_PROPORTIONAL -> {
                (extraMinutes / 60.0) * settings.oversleepPointsPerExtraHour
            }
        }
        return rawPenalty.coerceIn(0.0, settings.oversleepMaxDeduction)
    }

    fun previewSleepEditAdjustment(
        existing: SleepLogEntity?,
        newDurationMinutes: Int,
        isOpen: Boolean,
        settings: LumaSettings
    ): SleepPenaltyPreview {
        val oldDur = existing?.durationMinutes ?: 0
        val oldPenalty = existing?.oversleepPenaltyApplied ?: 0.0
        val newPenalty = calculateOversleepPenalty(newDurationMinutes, isOpen, settings)
        // If oldPenalty was 4.0 and newPenalty is 2.0, netAdjustment = +2.0 (refund).
        val netAdjustment = oldPenalty - newPenalty
        return SleepPenaltyPreview(
            oldDurationMinutes = oldDur,
            newDurationMinutes = newDurationMinutes,
            oldPenalty = oldPenalty,
            newPenalty = newPenalty,
            netAdjustment = netAdjustment
        )
    }

    /**
     * Evaluates whether an alarm occurrence should receive a missed-alarm penalty.
     * Guarantees:
     * - Never penalizes if delivery is uncertain (deliveredMillis == null).
     * - Never penalizes if dismissed within grace period.
     * - Never penalizes while legitimately snoozed (under default policy).
     */
    fun evaluateAlarmOutcome(
        scheduledMillis: Long,
        deliveredMillis: Long?,
        handledAtMillis: Long?,
        wasSnoozed: Boolean,
        snoozeCount: Int,
        nowMillis: Long,
        gracePeriodMinutes: Int,
        settings: LumaSettings
    ): AlarmPenaltyEvaluation {
        if (!settings.missedAlarmDeductionEnabled || settings.missedAlarmPoints <= 0.0) {
            return AlarmPenaltyEvaluation(false, 0.0, "Missed alarm penalty disabled")
        }
        if (deliveredMillis == null) {
            return AlarmPenaltyEvaluation(false, 0.0, "Delivery uncertain — no penalty applied")
        }
        val graceEndMillis = deliveredMillis + gracePeriodMinutes.coerceAtLeast(1) * 60_000L
        if (handledAtMillis != null && handledAtMillis <= graceEndMillis) {
            return AlarmPenaltyEvaluation(false, 0.0, "Dismissed within $gracePeriodMinutes-min grace window")
        }
        if (wasSnoozed) {
            return when (settings.snoozeMissedPolicy) {
                com.example.data.prefs.SnoozeMissedPolicy.NEVER_PENALIZE_WHILE_SNOOZED ->
                    AlarmPenaltyEvaluation(false, 0.0, "Snoozed — grace window reset")
                com.example.data.prefs.SnoozeMissedPolicy.MAX_THREE_SNOOZES ->
                    if (snoozeCount <= 3) {
                        AlarmPenaltyEvaluation(false, 0.0, "Snooze $snoozeCount of 3 allowed")
                    } else {
                        AlarmPenaltyEvaluation(true, settings.missedAlarmPoints, "Exceeded 3 snoozes")
                    }
                com.example.data.prefs.SnoozeMissedPolicy.PENALIZE_AFTER_FIRST_SNOOZE ->
                    AlarmPenaltyEvaluation(true, settings.missedAlarmPoints, "Snoozed past grace policy")
            }
        }
        val checkTime = handledAtMillis ?: nowMillis
        return if (checkTime > graceEndMillis) {
            AlarmPenaltyEvaluation(
                shouldMarkMissed = true,
                penaltyAmount = settings.missedAlarmPoints,
                reason = "Unhandled after ${gracePeriodMinutes}m grace period"
            )
        } else {
            AlarmPenaltyEvaluation(false, 0.0, "Within active grace period")
        }
    }

    /**
     * Authoritative daily 8-block scoring calculation.
     * Rules enforced:
     * 1. Eight 3-hour blocks: 0..7 (12AM-3AM .. 9PM-12AM).
     * 2. Each block capped at [settings.blockMaxPoints] (default 100.0), floored at 0.0.
     * 3. Future blocks excluded from denominator (never counted as 0).
     * 4. Current block counts only elapsed minutes up to nowMinute (no future logs inflate score).
     * 5. Overlapping intervals resolved deterministically — each minute counted at most once.
     */
    fun calculateDailyScore(
        dateIso: String,
        todayIso: String,
        nowMinuteOfDay: Int,
        calendarItems: List<CalendarItemEntity>,
        freestyleLogs: List<FreestyleLogEntity>,
        sleepLogs: List<SleepLogEntity>,
        ledgerEntries: List<PointLedgerEntity>,
        settings: LumaSettings
    ): DailyScoreReport {
        val isFutureDate = dateIso > todayIso
        val isToday = dateIso == todayIso
        val currentBlockIndex = when {
            isFutureDate -> -1
            isToday -> LumaTimeEngine.blockIndexForMinute(nowMinuteOfDay)
            else -> 7
        }
        val cutoffMinute = when {
            isFutureDate -> 0
            isToday -> nowMinuteOfDay.coerceIn(0, LumaTimeEngine.MINUTES_PER_DAY)
            else -> LumaTimeEngine.MINUTES_PER_DAY
        }

        val claims = mutableListOf<MinuteClaim>()

        // 1. Sleep contribution claims (on closed sleep logs or elapsed portion of active sleep)
        val daySleeps = sleepLogs.filter { it.dateIso == dateIso }
        for (sleep in daySleeps) {
            if (sleep.durationMinutes <= 0) continue
            val endMin = min(cutoffMinute, 7 * 60 + 30).coerceAtLeast(60)
            val startMin = max(0, endMin - min(sleep.durationMinutes, 480))
            if (endMin > startMin) {
                val perMinute = settings.sleepContributionPoints / max(1, endMin - startMin).toDouble()
                claims.add(
                    MinuteClaim(
                        startMinute = startMin,
                        endMinute = endMin,
                        pointsPerMinute = perMinute,
                        isPlanned = true,
                        isSleep = true,
                        priority = 1
                    )
                )
            }
        }

        // 2. Calendar timed items (completed tasks or elapsed schedules)
        val dayItems = calendarItems.filter {
            it.dateIso == dateIso && !it.isDiaryMarker &&
                (it.itemType == CalendarItemType.SCHEDULE || it.itemType == CalendarItemType.TASK)
        }
        for (item in dayItems) {
            if (item.itemType == CalendarItemType.TASK && !item.isCompleted) continue
            val rawStart = item.startMinute ?: continue
            val rawEnd = (item.endMinute ?: (rawStart + 60)).coerceAtLeast(rawStart + 1)
            val clampedEnd = min(rawEnd, cutoffMinute)
            if (clampedEnd <= rawStart) continue

            val ratePerHour = item.pointOverride?.let {
                val durHours = max(1, rawEnd - rawStart) / 60.0
                it / durHours
            } ?: if (item.isPlanned) item.plannedRateSnapshot else item.unplannedRateSnapshot

            claims.add(
                MinuteClaim(
                    startMinute = rawStart.coerceIn(0, 1439),
                    endMinute = clampedEnd.coerceIn(1, 1440),
                    pointsPerMinute = ratePerHour / 60.0,
                    isPlanned = item.isPlanned,
                    isSleep = false,
                    priority = if (item.itemType == CalendarItemType.TASK) 4 else 3
                )
            )
        }

        // 3. Freestyle logs (deduplicated against higher-priority timed tasks/schedules)
        val dayFreestyle = freestyleLogs.filter { it.dateIso == dateIso && it.durationMinutes > 0 }
        for (log in dayFreestyle) {
            val startMin = LumaTimeEngine.currentMinuteOfDay(log.startMillis, settings.manualTimeZoneId)
            val rawEnd = (startMin + log.durationMinutes).coerceAtMost(LumaTimeEngine.MINUTES_PER_DAY)
            val clampedEnd = min(rawEnd, cutoffMinute)
            if (clampedEnd <= startMin) continue
            claims.add(
                MinuteClaim(
                    startMinute = startMin,
                    endMinute = clampedEnd,
                    pointsPerMinute = log.pointsPerHourSnapshot / 60.0,
                    isPlanned = log.isPlanned,
                    isSleep = false,
                    priority = 2
                )
            )
        }

        // Resolve per-minute ownership deterministically (each minute counted at most once)
        val winningClaimPerMinute = arrayOfNulls<MinuteClaim>(LumaTimeEngine.MINUTES_PER_DAY)
        for (claim in claims.sortedBy { it.priority }) {
            val s = claim.startMinute.coerceIn(0, LumaTimeEngine.MINUTES_PER_DAY - 1)
            val e = claim.endMinute.coerceIn(0, LumaTimeEngine.MINUTES_PER_DAY)
            for (m in s until e) {
                val existing = winningClaimPerMinute[m]
                if (existing == null || claim.priority >= existing.priority) {
                    winningClaimPerMinute[m] = claim
                }
            }
        }

        // Ledger bonuses and deductions for this date (only active non-reversed entries; REVERSAL entries are audit records paired with reversed entries)
        val activeLedger = ledgerEntries.filter {
            it.dateIso == dateIso && !it.isReversed && it.sourceType != com.example.data.db.LedgerSourceType.REVERSAL
        }

        val blockBreakdowns = (0 until LumaTimeEngine.BLOCKS_PER_DAY).map { idx ->
            val bStart = LumaTimeEngine.blockStartMinute(idx)
            val bEnd = LumaTimeEngine.blockEndMinute(idx)
            val isFuture = isFutureDate || idx > currentBlockIndex
            val isCurrent = isToday && idx == currentBlockIndex
            val elapsed = when {
                isFuture -> 0
                isCurrent -> (cutoffMinute - bStart).coerceIn(0, LumaTimeEngine.BLOCK_DURATION_MINUTES)
                else -> LumaTimeEngine.BLOCK_DURATION_MINUTES
            }

            var sleepPts = 0.0
            var plannedPts = 0.0
            var unplannedPts = 0.0

            if (!isFuture && elapsed > 0) {
                val scanEnd = bStart + elapsed
                for (m in bStart until scanEnd) {
                    val claim = winningClaimPerMinute[m] ?: continue
                    when {
                        claim.isSleep -> sleepPts += claim.pointsPerMinute
                        claim.isPlanned -> plannedPts += claim.pointsPerMinute
                        else -> unplannedPts += claim.pointsPerMinute
                    }
                }
            }

            // Allocate ledger bonuses/deductions assigned to this block (or block 0/current if day-level)
            val targetBlockForUnassigned = if (currentBlockIndex >= 0) currentBlockIndex else 0
            val blockLedger = activeLedger.filter {
                (it.blockIndex ?: targetBlockForUnassigned) == idx
            }
            val bonuses = blockLedger.filter { it.pointsDelta > 0 }.sumOf { it.pointsDelta }
            val deductions = blockLedger.filter { it.pointsDelta < 0 }.sumOf { -it.pointsDelta }

            val rawScore = if (isFuture) 0.0 else (sleepPts + plannedPts + unplannedPts + bonuses - deductions)
            val clamped = rawScore.coerceIn(0.0, settings.blockMaxPoints)

            BlockBreakdown(
                blockIndex = idx,
                startMinute = bStart,
                endMinute = bEnd,
                isFuture = isFuture,
                isCurrent = isCurrent,
                elapsedMinutes = elapsed,
                sleepPoints = round1(sleepPts),
                plannedPoints = round1(plannedPts),
                unplannedPoints = round1(unplannedPts),
                bonusPoints = round1(bonuses),
                deductionPoints = round1(deductions),
                finalScore = round1(clamped)
            )
        }

        val startedBlocks = blockBreakdowns.filter { !it.isFuture }
        val cumulative = startedBlocks.sumOf { it.finalScore }
        val avgPercent = if (startedBlocks.isEmpty()) {
            0
        } else {
            val avgPoints = cumulative / startedBlocks.size.toDouble()
            ((avgPoints / settings.blockMaxPoints.coerceAtLeast(1.0)) * 100.0).roundToInt().coerceIn(0, 100)
        }
        val hasActivity = claims.isNotEmpty() || activeLedger.isNotEmpty()

        return DailyScoreReport(
            dateIso = dateIso,
            blocks = blockBreakdowns,
            startedBlockCount = startedBlocks.size,
            dailyAveragePercent = avgPercent,
            cumulativePoints = round1(cumulative),
            hasEligibleActivity = hasActivity
        )
    }

    /**
     * Calculates Month-to-Date average from the first tracked day in the month through today.
     * Excludes future dates.
     */
    fun calculateMonthScore(
        year: Int,
        month1Based: Int,
        todayIso: String,
        nowMinuteOfDay: Int,
        calendarItems: List<CalendarItemEntity>,
        freestyleLogs: List<FreestyleLogEntity>,
        sleepLogs: List<SleepLogEntity>,
        ledgerEntries: List<PointLedgerEntity>,
        settings: LumaSettings
    ): MonthScoreReport {
        val dates = LumaTimeEngine.monthDatesUpTo(year, month1Based, todayIso, settings.manualTimeZoneId)
        val reports = dates.map { date ->
            calculateDailyScore(
                dateIso = date,
                todayIso = todayIso,
                nowMinuteOfDay = nowMinuteOfDay,
                calendarItems = calendarItems,
                freestyleLogs = freestyleLogs,
                sleepLogs = sleepLogs,
                ledgerEntries = ledgerEntries,
                settings = settings
            )
        }
        val eligible = reports.filter { it.hasEligibleActivity || it.dateIso == todayIso }
        val avg = if (eligible.isEmpty()) {
            0
        } else {
            (eligible.sumOf { it.dailyAveragePercent }.toDouble() / eligible.size.toDouble()).roundToInt()
        }
        return MonthScoreReport(
            year = year,
            month1Based = month1Based,
            eligibleDayCount = eligible.size,
            monthlyAveragePercent = avg.coerceIn(0, 100),
            cumulativePoints = round1(reports.sumOf { it.cumulativePoints }),
            dailyReports = reports
        )
    }

    private fun round1(value: Double): Double = floor(value * 10.0 + 0.5) / 10.0
}
