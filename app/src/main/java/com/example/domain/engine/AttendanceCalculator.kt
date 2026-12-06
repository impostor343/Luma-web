package com.example.domain.engine

import com.example.data.db.AttendanceEntity
import com.example.data.db.AttendanceStatus
import com.example.data.db.SubjectResultEntity
import kotlin.math.ceil
import kotlin.math.floor

data class AttendanceSummary(
    val attended: Int,
    val absent: Int,
    val cancelled: Int,
    val holiday: Int,
    val pending: Int,
    val countableTotal: Int,
    val percentage: Double,
    val meetsThreshold: Boolean,
    val safeAbsences: Int,
    val recoveryLecturesNeeded: Int,
    val explanation: String
)

data class ResultSummary(
    val internalEarned: Double,
    val internalMax: Double,
    val bonusApplied: Double,
    val totalEarned: Double,
    val totalMax: Double,
    val percentage: Double
)

/**
 * Integer-safe College attendance and marks calculator.
 * - Pending lectures are never counted as attended or absent.
 * - Future lectures (dateIso > todayIso) are excluded.
 * - Cancelled lectures follow semester policy (countCancelledInTotal).
 * - Holidays are always excluded.
 */
object AttendanceCalculator {

    fun calculate(
        records: List<AttendanceEntity>,
        todayIso: String,
        thresholdPercent: Int,
        countCancelledInTotal: Boolean
    ): AttendanceSummary {
        val eligible = records.filter { it.dateIso <= todayIso }
        val attended = eligible.count { it.status == AttendanceStatus.ATTENDED }
        val absent = eligible.count { it.status == AttendanceStatus.ABSENT }
        val cancelled = eligible.count { it.status == AttendanceStatus.CANCELLED }
        val holiday = eligible.count { it.status == AttendanceStatus.HOLIDAY }
        val pending = eligible.count { it.status == AttendanceStatus.PENDING }

        val countableTotal = attended + absent + if (countCancelledInTotal) cancelled else 0
        val safeThreshold = thresholdPercent.coerceIn(1, 100)

        if (countableTotal == 0) {
            return AttendanceSummary(
                attended = attended,
                absent = absent,
                cancelled = cancelled,
                holiday = holiday,
                pending = pending,
                countableTotal = 0,
                percentage = 0.0,
                meetsThreshold = true,
                safeAbsences = 0,
                recoveryLecturesNeeded = 0,
                explanation = "No marked countable lectures yet. Pending and future classes are excluded."
            )
        }

        // Exact integer comparison: attended * 100 >= safeThreshold * countableTotal
        val meets = attended * 100 >= safeThreshold * countableTotal
        val pct = (attended * 100.0) / countableTotal.toDouble()

        // Safe absences k where attended * 100 >= safeThreshold * (countableTotal + k)
        val safeAbsences = if (meets) {
            val maxTotal = (attended * 100) / safeThreshold
            (maxTotal - countableTotal).coerceAtLeast(0)
        } else {
            0
        }

        // Recovery lectures r where (attended + r) * 100 >= safeThreshold * (countableTotal + r)
        // => r * (100 - T) >= T * total - 100 * attended
        val recoveryNeeded = if (meets || safeThreshold >= 100) {
            if (!meets && safeThreshold == 100) Int.MAX_VALUE else 0
        } else {
            val numerator = safeThreshold * countableTotal - 100 * attended
            val denominator = 100 - safeThreshold
            ((numerator + denominator - 1) / denominator).coerceAtLeast(1)
        }

        val explanation = if (meets) {
            "$attended of $countableTotal attended (${formatPct(pct)}%). You can safely skip $safeAbsences class(es) while staying at or above $safeThreshold%."
        } else {
            "$attended of $countableTotal attended (${formatPct(pct)}%). Attend $recoveryNeeded consecutive class(es) to reach $safeThreshold%."
        }

        return AttendanceSummary(
            attended = attended,
            absent = absent,
            cancelled = cancelled,
            holiday = holiday,
            pending = pending,
            countableTotal = countableTotal,
            percentage = floor(pct * 10.0 + 0.5) / 10.0,
            meetsThreshold = meets,
            safeAbsences = safeAbsences,
            recoveryLecturesNeeded = recoveryNeeded,
            explanation = explanation
        )
    }

    fun calculateResult(result: SubjectResultEntity): ResultSummary {
        val mid = result.midSemMarks ?: 0.0
        val internal = result.internalMarks ?: 0.0
        val rawInternal = mid + internal
        val internalMax = result.maxMidSemMarks + result.maxInternalMarks
        val bonus = result.bonusMarks.coerceIn(0.0, result.maxBonusMarks)
        val internalWithBonus = (rawInternal + bonus).coerceAtMost(internalMax)
        val external = result.externalMarks ?: 0.0
        val hasExternal = result.externalMarks != null
        val totalMax = internalMax + if (hasExternal) result.maxExternalMarks else 0.0
        val totalEarned = internalWithBonus + if (hasExternal) external else 0.0
        val pct = if (totalMax > 0.0) (totalEarned / totalMax) * 100.0 else 0.0
        return ResultSummary(
            internalEarned = floor(internalWithBonus * 10.0 + 0.5) / 10.0,
            internalMax = internalMax,
            bonusApplied = bonus,
            totalEarned = floor(totalEarned * 10.0 + 0.5) / 10.0,
            totalMax = totalMax,
            percentage = floor(pct * 10.0 + 0.5) / 10.0
        )
    }

    private fun formatPct(pct: Double): String = String.format(java.util.Locale.US, "%.1f", pct)
}

/**
 * Official Gujarat Technological University (GTU) 10-point CBCS Grade Scale.
 */
enum class GtuGrade(
    val code: String,
    val gradePoints: Int,
    val description: String,
    val isPass: Boolean
) {
    AA("AA", 10, "Outstanding", true),
    AB("AB", 9, "Excellent", true),
    BB("BB", 8, "Very Good", true),
    BC("BC", 7, "Good", true),
    CC("CC", 6, "Average", true),
    CD("CD", 5, "Below Average", true),
    DD("DD", 4, "Pass", true),
    FF("FF", 0, "Fail / Backlog", false);

    companion object {
        fun fromCode(code: String): GtuGrade? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

data class GtuSemesterSummary(
    val gradedSubjectCount: Int,
    val totalCredits: Double,
    val earnedCredits: Double,
    val weightedPointsSum: Double,
    val spi: Double,
    val equivalentPercentage: Double,
    val backlogCount: Int
)

data class GtuCumulativeSummary(
    val activeSemesterSpi: Double,
    val cpiUpToActiveSemester: Double,
    val cgpaOverall: Double,
    val equivalentPercentage: Double,
    val degreeClass: String,
    val totalCreditsOverall: Double,
    val earnedCreditsOverall: Double,
    val totalBacklogs: Int,
    val gradedSemestersCount: Int
)

/**
 * Authoritative Gujarat Technological University (GTU) SPI / CPI / CGPA Calculator.
 * - SPI  = sum(C_i * G_i) / sum(C_i) for a single semester (FF contributes 0 points while credits stay in denominator).
 * - CPI  = credit-weighted cumulative average across semesters 1..current.
 * - CGPA = overall credit-weighted cumulative average across all recorded semesters.
 * - GTU Percentage = (CGPA - 0.5) * 10 (0% if CGPA < 0.5).
 * - GTU Degree Class: >=7.1 First Class with Distinction, >=6.5 First Class, >=5.5 Second Class, >=4.0 Pass Class.
 */
object GtuGradeCalculator {

    fun calculateSemesterSpi(results: List<SubjectResultEntity>): GtuSemesterSummary {
        var totalCredits = 0.0
        var earnedCredits = 0.0
        var weightedSum = 0.0
        var gradedCount = 0
        var backlogs = 0

        for (res in results) {
            val grade = GtuGrade.fromCode(res.gtuGrade) ?: continue
            val credits = res.credits
            if (credits <= 0.0) continue
            gradedCount++
            totalCredits += credits
            weightedSum += credits * grade.gradePoints
            if (grade.isPass) {
                earnedCredits += credits
            } else {
                backlogs++
            }
        }

        val spi = if (totalCredits > 0.0) round2(weightedSum / totalCredits) else 0.0
        return GtuSemesterSummary(
            gradedSubjectCount = gradedCount,
            totalCredits = round1(totalCredits),
            earnedCredits = round1(earnedCredits),
            weightedPointsSum = round2(weightedSum),
            spi = spi,
            equivalentPercentage = gtuPercentageFromGpa(spi),
            backlogCount = backlogs
        )
    }

    fun calculateCumulative(
        semesters: List<com.example.data.db.SemesterEntity>,
        allResults: List<SubjectResultEntity>,
        activeSemesterId: Long?
    ): GtuCumulativeSummary {
        val sortedSemesters = semesters.sortedBy { it.semesterNumber }
        val activeSem = sortedSemesters.firstOrNull { it.id == activeSemesterId } ?: sortedSemesters.lastOrNull()
        val activeSemNum = activeSem?.semesterNumber ?: Int.MAX_VALUE

        val activeResults = if (activeSem != null) {
            allResults.filter { it.semesterId == activeSem.id }
        } else emptyList()
        val activeSpi = calculateSemesterSpi(activeResults).spi

        // CPI: all semesters with semesterNumber <= activeSemNum
        val upToIds = sortedSemesters.filter { it.semesterNumber <= activeSemNum }.map { it.id }.toSet()
        val cpiSummary = calculateSemesterSpi(allResults.filter { it.semesterId in upToIds })

        // CGPA: overall across all semesters
        val cgpaSummary = calculateSemesterSpi(allResults)
        val gradedSemCount = sortedSemesters.count { sem ->
            allResults.any { it.semesterId == sem.id && GtuGrade.fromCode(it.gtuGrade) != null && it.credits > 0.0 }
        }

        val pct = gtuPercentageFromGpa(cgpaSummary.spi)
        val degreeClass = when {
            cgpaSummary.gradedSubjectCount == 0 -> "No Grades Yet"
            cgpaSummary.backlogCount > 0 -> "Active Backlogs (${cgpaSummary.backlogCount})"
            cgpaSummary.spi >= 7.1 -> "First Class with Distinction"
            cgpaSummary.spi >= 6.5 -> "First Class"
            cgpaSummary.spi >= 5.5 -> "Second Class"
            cgpaSummary.spi >= 4.0 -> "Pass Class"
            else -> "Below Passing"
        }

        return GtuCumulativeSummary(
            activeSemesterSpi = activeSpi,
            cpiUpToActiveSemester = cpiSummary.spi,
            cgpaOverall = cgpaSummary.spi,
            equivalentPercentage = pct,
            degreeClass = degreeClass,
            totalCreditsOverall = cgpaSummary.totalCredits,
            earnedCreditsOverall = cgpaSummary.earnedCredits,
            totalBacklogs = cgpaSummary.backlogCount,
            gradedSemestersCount = gradedSemCount
        )
    }

    fun gtuPercentageFromGpa(gpa: Double): Double {
        if (gpa < 0.5) return 0.0
        return round2(((gpa - 0.5) * 10.0).coerceIn(0.0, 100.0))
    }

    private fun round1(v: Double): Double = floor(v * 10.0 + 0.5) / 10.0
    private fun round2(v: Double): Double = floor(v * 100.0 + 0.5) / 100.0
}
