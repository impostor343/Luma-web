package com.example.domain.engine

import com.example.data.prefs.LumaSettings
import kotlin.math.roundToInt

enum class MascotForm {
    MOON_ORB,
    POCKET_BOT,
    ORIGAMI_LANTERN,
    CRYSTAL_PRISM,
    CLOUD_CHARM,
    SOLAR_DIAL
}

enum class MascotExpression(
    val label: String,
    val shortCaption: String,
    val symbol: String
) {
    NEUTRAL("Neutral", "Steady and ready", "•"),
    HAPPY("Happy", "Good momentum", "✦"),
    VERY_HAPPY("Very Happy", "Thriving today", "♥"),
    CELEBRATE("Celebrate", "Outstanding rhythm", "★"),
    SLEEPY("Sleepy", "Resting peacefully", "zZ"),
    SAD("Sad", "Gentle reset ahead", "…"),
    DISAPPOINTED("Disappointed", "Room to bounce back", "∿"),
    WORRIED("Worried", "Keep an eye on timing", "·"),
    PANIC("Panic", "Urgent deadline nearby", "!!"),
    CRYING("Crying", "Tough day — take a breath", ",,"),
    ANGRY("Angry", "Oversleep threshold crossed", "!"),
    FOCUSED("Focused", "Deep in the flow", "◈"),
    CURIOUS("Curious", "Exploring new ground", "?"),
    ENCOURAGING("Encouraging", "One small step next", "↗"),
    RESTING("Resting", "Quiet recharge", "☾")
}

data class MascotCompanion(
    val id: String,
    val name: String,
    val archetype: String,
    val personality: String,
    val form: MascotForm,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val accentColorHex: String,
    val tapQuips: List<String>
)

data class MascotMoodResult(
    val expression: MascotExpression,
    val combinedScorePercent: Int?,
    val urgentDeadlineCount: Int,
    val showDeadlineBadge: Boolean,
    val explanation: String
)

/**
 * Single authoritative LUMA Companion catalogue (6 distinct, sculpted non-living tactile objects)
 * and Mood Engine. Keeps numerical progress score separate from emotional expression.
 */
object MascotEngine {

    val companions: List<MascotCompanion> = listOf(
        MascotCompanion(
            id = "lumi",
            name = "Lumi",
            archetype = "Porcelain Moon Orb",
            personality = "Luminous, serene, and keeps a quiet orbit around your daily rhythm.",
            form = MascotForm.MOON_ORB,
            primaryColorHex = "#34D399",
            secondaryColorHex = "#ECFDF5",
            accentColorHex = "#0F766E",
            tapQuips = listOf(
                "Orbit steady. Ready for your next block.",
                "Small consistent wins glow the brightest.",
                "Breathe in. One clear task at a time.",
                "Quiet focus beats noisy rush."
            )
        ),
        MascotCompanion(
            id = "kibo",
            name = "Kibo",
            archetype = "Pocket OLED Bot",
            personality = "Crisp, witty desk companion with an expressive pixel-glow visor.",
            form = MascotForm.POCKET_BOT,
            primaryColorHex = "#38BDF8",
            secondaryColorHex = "#E0F2FE",
            accentColorHex = "#0369A1",
            tapQuips = listOf(
                "Systems nominal. Let's ship something cool.",
                "Beep — hydration & posture check.",
                "Focus mode primed whenever you are.",
                "Clean schedule, clear mind."
            )
        ),
        MascotCompanion(
            id = "origa",
            name = "Origa",
            archetype = "Origami Fox Lantern",
            personality = "Warm folded-paper lantern that lights up late study sessions.",
            form = MascotForm.ORIGAMI_LANTERN,
            primaryColorHex = "#F97316",
            secondaryColorHex = "#FFEDD5",
            accentColorHex = "#C2410C",
            tapQuips = listOf(
                "Every fold counts — keep shaping today.",
                "Warm light on, distractions off.",
                "Sharp edges, calm mind.",
                "Let's turn this block into gold."
            )
        ),
        MascotCompanion(
            id = "prism",
            name = "Prism",
            archetype = "Crystal Gem Sprite",
            personality = "Faceted geometric gem that refracts your focus into clarity.",
            form = MascotForm.CRYSTAL_PRISM,
            primaryColorHex = "#8B5CF6",
            secondaryColorHex = "#EDE9FE",
            accentColorHex = "#5B21B6",
            tapQuips = listOf(
                "Clarity achieved. Next milestone ahead.",
                "Refracting busy hours into clean momentum.",
                "Stay sharp — you've got this.",
                "Precision over perfection."
            )
        ),
        MascotCompanion(
            id = "nori",
            name = "Nori",
            archetype = "Studio Cloud Charm",
            personality = "Weightless ceramic cloud charm that reminds you to rest well too.",
            form = MascotForm.CLOUD_CHARM,
            primaryColorHex = "#EC4899",
            secondaryColorHex = "#FCE7F3",
            accentColorHex = "#BE185D",
            tapQuips = listOf(
                "Floating light — zero pressure, pure flow.",
                "Rest is part of the craft.",
                "Soft pace, strong finish.",
                "You're doing better than you think."
            )
        ),
        MascotCompanion(
            id = "solis",
            name = "Solis",
            archetype = "Solar Halo Dial",
            personality = "Brushed-gold sun dial built for bright mornings and clean streaks.",
            form = MascotForm.SOLAR_DIAL,
            primaryColorHex = "#EAB308",
            secondaryColorHex = "#FEF9C3",
            accentColorHex = "#A16207",
            tapQuips = listOf(
                "High energy block unlocked.",
                "Keep the streak warm.",
                "Bright start, smooth landing.",
                "Momentum favors the first 5 minutes."
            )
        )
    )

    fun companionById(id: String): MascotCompanion {
        val mappedId = when (id.lowercase()) {
            "sora", "sprout", "mossy" -> "lumi"
            "ren", "moonlet", "pebble" -> "kibo"
            "kaito", "starling" -> "solis"
            "hana", "mallow", "coral" -> "nori"
            "yuki", "cloud" -> "prism"
            else -> id.lowercase()
        }
        return companions.firstOrNull { it.id == mappedId } ?: companions.first()
    }

    /**
     * Evaluates companion expression from today's score, month-to-date score, sleep state,
     * urgent deadlines, and freestyle status.
     */
    fun evaluateMood(
        dailyScorePercent: Int?,
        monthlyScorePercent: Int?,
        isCurrentlySleeping: Boolean,
        confirmedLatestSleepMinutes: Int?,
        urgentDeadlineCount: Int,
        isFreestyleActive: Boolean,
        settings: LumaSettings
    ): MascotMoodResult {
        if (!settings.mascotAutoExpression) {
            val manual = MascotExpression.entries.firstOrNull { it.name == settings.mascotManualExpression }
                ?: MascotExpression.NEUTRAL
            return MascotMoodResult(
                expression = manual,
                combinedScorePercent = combineScores(dailyScorePercent, monthlyScorePercent),
                urgentDeadlineCount = urgentDeadlineCount,
                showDeadlineBadge = settings.mascotShowDeadlineBadge && urgentDeadlineCount > 0,
                explanation = "Manual mood set to ${manual.label}."
            )
        }

        val combined = combineScores(dailyScorePercent, monthlyScorePercent)
        val showBadge = settings.mascotShowDeadlineBadge && urgentDeadlineCount > 0

        if (isCurrentlySleeping && settings.mascotShowSleepyWhenSleeping) {
            return MascotMoodResult(
                expression = MascotExpression.SLEEPY,
                combinedScorePercent = combined,
                urgentDeadlineCount = urgentDeadlineCount,
                showDeadlineBadge = showBadge,
                explanation = "Resting peacefully while your active sleep session runs."
            )
        }

        val angrySleepThresholdMin = settings.sleepMaxMinutes + 60
        if (settings.mascotShowAngryOnOversleep &&
            confirmedLatestSleepMinutes != null &&
            confirmedLatestSleepMinutes > angrySleepThresholdMin
        ) {
            return MascotMoodResult(
                expression = MascotExpression.ANGRY,
                combinedScorePercent = combined,
                urgentDeadlineCount = urgentDeadlineCount,
                showDeadlineBadge = showBadge,
                explanation = "Confirmed sleep exceeded ${angrySleepThresholdMin / 60}h."
            )
        }

        if (urgentDeadlineCount > 0) {
            return MascotMoodResult(
                expression = MascotExpression.PANIC,
                combinedScorePercent = combined,
                urgentDeadlineCount = urgentDeadlineCount,
                showDeadlineBadge = showBadge,
                explanation = "$urgentDeadlineCount upcoming deadline(s) within ${settings.mascotDeadlineWindowDays} day(s)."
            )
        }

        if (isFreestyleActive && (combined == null || combined >= settings.mascotNeutralThreshold)) {
            return MascotMoodResult(
                expression = MascotExpression.FOCUSED,
                combinedScorePercent = combined,
                urgentDeadlineCount = 0,
                showDeadlineBadge = false,
                explanation = "In flow with an active Freestyle session."
            )
        }

        if (combined == null) {
            return MascotMoodResult(
                expression = MascotExpression.NEUTRAL,
                combinedScorePercent = null,
                urgentDeadlineCount = 0,
                showDeadlineBadge = false,
                explanation = "Calm start — your companion reacts as your day unfolds."
            )
        }

        val veryHappyThreshold = (settings.mascotCelebrateThreshold + settings.mascotHappyThreshold) / 2
        val expr = when {
            combined >= settings.mascotCelebrateThreshold -> MascotExpression.CELEBRATE
            combined >= veryHappyThreshold -> MascotExpression.VERY_HAPPY
            combined >= settings.mascotHappyThreshold -> MascotExpression.HAPPY
            combined >= settings.mascotNeutralThreshold -> MascotExpression.NEUTRAL
            combined >= settings.mascotSadThreshold -> MascotExpression.DISAPPOINTED
            combined >= 10 -> MascotExpression.SAD
            else -> MascotExpression.CRYING
        }

        return MascotMoodResult(
            expression = expr,
            combinedScorePercent = combined,
            urgentDeadlineCount = 0,
            showDeadlineBadge = false,
            explanation = "Combined rhythm: $combined% (${expr.shortCaption})."
        )
    }

    private fun combineScores(daily: Int?, monthly: Int?): Int? = when {
        daily != null && monthly != null -> ((daily + monthly) / 2.0).roundToInt()
        daily != null -> daily
        monthly != null -> monthly
        else -> null
    }
}
