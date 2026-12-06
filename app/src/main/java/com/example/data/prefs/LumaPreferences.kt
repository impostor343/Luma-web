package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.lumaDataStore: DataStore<Preferences> by preferencesDataStore(name = "luma_settings_v2")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AccentPalette(val label: String) {
    EUCALYPTUS("Eucalyptus Forest"),
    ROYAL_BLUE("Royal Blue"),
    SKY_TEAL("Sky & Teal"),
    SOFT_LAVENDER("Soft Lavender"),
    WARM_TERRACOTTA("Warm Terracotta"),
    CORAL_ROSE("Coral & Sand"),
    COBALT_AMBER("Cobalt & Amber"),
    PLUM_GOLD("Plum & Gold")
}

enum class LumaFontStyle(val label: String) {
    LUMA_SANS("Luma Sans"),
    EDITORIAL_SERIF("Editorial Serif"),
    CASUAL_ROUNDED("Casual Rounded"),
    MONOSPACE("JetBrains Mono"),
    HANDWRITTEN("Handwritten Headings"),
    CONDENSED("Condensed Sans")
}

enum class FontScalePreset(val label: String, val multiplier: Float) {
    SMALL("Small", 0.92f),
    MEDIUM("Medium", 1.0f),
    LARGE("Large", 1.12f)
}

enum class FreestyleStatus { OFF, ON, PAUSE }

enum class OversleepRoundingPolicy(val label: String) {
    COMPLETED_HOURS("Completed extra hours only"),
    HALF_HOURS("Completed half-hours"),
    EXACT_PROPORTIONAL("Proportional by minute")
}

enum class SnoozeMissedPolicy(val label: String) {
    NEVER_PENALIZE_WHILE_SNOOZED("Snooze resets grace window"),
    MAX_THREE_SNOOZES("Penalize after 3 snoozes"),
    PENALIZE_AFTER_FIRST_SNOOZE("Penalize if snoozed past grace")
}

data class LumaSettings(
    // Onboarding & Audience
    val onboardingCompleted: Boolean = false,
    val languageCode: String = "system",
    val personaPreset: String = "Balanced",
    val collegeModuleEnabled: Boolean = true,
    val collegeModuleTitle: String = "College",
    val scoringModuleEnabled: Boolean = true,
    val mascotModuleEnabled: Boolean = true,
    val freestyleModuleEnabled: Boolean = true,
    val diaryModuleEnabled: Boolean = true,
    val reviewsModuleEnabled: Boolean = true,

    // Appearance & Display
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EUCALYPTUS,
    val fontStyle: LumaFontStyle = LumaFontStyle.LUMA_SANS,
    val fontScale: FontScalePreset = FontScalePreset.MEDIUM,
    val reducedMotion: Boolean = false,
    val compactDashboard: Boolean = false,

    // Time & Calendar
    val use24HourFormat: Boolean = false,
    val manualTimeZoneId: String = "SYSTEM",
    val weekStartIsoDay: Int = 1, // 1=Mon, 7=Sun
    val visibleStartHour: Int = 6,
    val visibleEndHour: Int = 23,

    // Dashboard visibility & order
    val dashboardOrderCsv: String = "MASCOT,PROGRESS,BLOCKS,DEADLINES,LECTURES,AGENDA,SLEEP,FREESTYLE,QUOTE",
    val hiddenDashboardCardsCsv: String = "",

    // Central Points & Rules (Single source of truth)
    val blockMaxPoints: Double = 100.0,
    val sleepTargetMinutes: Int = 450, // 7h 30m
    val sleepMaxMinutes: Int = 480,    // 8h 00m default
    val sleepContributionPoints: Double = 15.0,
    val oversleepDeductionEnabled: Boolean = true,
    val oversleepPointsPerExtraHour: Double = 2.0,
    val oversleepMaxDeduction: Double = 16.0,
    val oversleepRounding: OversleepRoundingPolicy = OversleepRoundingPolicy.COMPLETED_HOURS,
    val sleepAngryThresholdMinutes: Int = 540, // 9h
    val missedAlarmDeductionEnabled: Boolean = true,
    val missedAlarmPoints: Double = 5.0,
    val alarmGracePeriodMinutes: Int = 5,
    val alarmRewardPoints: Double = 0.0,
    val snoozeMissedPolicy: SnoozeMissedPolicy = SnoozeMissedPolicy.NEVER_PENALIZE_WHILE_SNOOZED,
    val defaultSnoozeMinutes: Int = 9,

    // Mascot & Companion
    val selectedMascotId: String = "lumi",
    val mascotAutoExpression: Boolean = true,
    val mascotManualExpression: String = "NEUTRAL",
    val mascotCelebrateThreshold: Int = 85,
    val mascotHappyThreshold: Int = 65,
    val mascotNeutralThreshold: Int = 40,
    val mascotSadThreshold: Int = 20,
    val mascotShowDeadlineBadge: Boolean = true,
    val mascotDeadlineWindowDays: Int = 3,
    val mascotShowSleepyWhenSleeping: Boolean = true,
    val mascotShowAngryOnOversleep: Boolean = true,
    val mascotPersonalTasksInfluence: Boolean = false,
    val mascotIdleAnimation: Boolean = false,

    // Freestyle session persistence
    val freestyleStatus: FreestyleStatus = FreestyleStatus.OFF,
    val freestyleCurrentStartMillis: Long = 0L,
    val freestyleAccumulatedMillis: Long = 0L,
    val freestyleCurrentActivityType: String = "Study/Reading",
    val freestyleHourlyCheckInEnabled: Boolean = true,

    // Reminders, Flash & Quiet Hours
    val globalFlashEnabled: Boolean = true,
    val flashRespectScreenOff: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val notificationVibrationEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val dailyDigestEnabled: Boolean = false,
    val dailyDigestHour: Int = 20,
    val dailyDigestMinute: Int = 30,

    // Quotes
    val quoteUseCustomOnly: Boolean = false,
    val quoteVisibleOnHome: Boolean = true,

    // Widgets
    val mascotWidgetEnabled: Boolean = true,
    val mascotWidgetTransparent: Boolean = true,
    val widgetCompactDensity: Boolean = false,

    // Two Independent Privacy Locks
    val appLockEnabled: Boolean = false,
    val appLockSalt: String = "",
    val appLockHash: String = "",
    val appLockTimeoutSeconds: Int = 60,
    val appLockFailedAttempts: Int = 0,
    val appLockLockoutUntilMillis: Long = 0L,

    val journalLockEnabled: Boolean = false,
    val journalLockReuseAppPin: Boolean = false,
    val journalLockIncludeReviews: Boolean = false,
    val journalLockSalt: String = "",
    val journalLockHash: String = "",
    val journalLockFailedAttempts: Int = 0,
    val journalLockLockoutUntilMillis: Long = 0L,
    val hidePrivateInRecents: Boolean = true,

    // Responsible Advertising & Consent
    val adsEnabled: Boolean = true,
    val nonPersonalizedAdsOnly: Boolean = true,
    val adConsentReviewed: Boolean = false
)

class LumaPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val PERSONA_PRESET = stringPreferencesKey("persona_preset")
        val COLLEGE_ENABLED = booleanPreferencesKey("college_enabled")
        val COLLEGE_TITLE = stringPreferencesKey("college_title")
        val SCORING_ENABLED = booleanPreferencesKey("scoring_enabled")
        val MASCOT_ENABLED = booleanPreferencesKey("mascot_enabled")
        val FREESTYLE_ENABLED = booleanPreferencesKey("freestyle_enabled")
        val DIARY_ENABLED = booleanPreferencesKey("diary_enabled")
        val REVIEWS_ENABLED = booleanPreferencesKey("reviews_enabled")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val COMPACT_DASHBOARD = booleanPreferencesKey("compact_dashboard")

        val USE_24H = booleanPreferencesKey("use_24h")
        val MANUAL_TZ = stringPreferencesKey("manual_tz")
        val WEEK_START = intPreferencesKey("week_start")
        val VISIBLE_START_HOUR = intPreferencesKey("visible_start_hour")
        val VISIBLE_END_HOUR = intPreferencesKey("visible_end_hour")

        val DASHBOARD_ORDER = stringPreferencesKey("dashboard_order")
        val HIDDEN_DASHBOARD = stringPreferencesKey("hidden_dashboard")

        val BLOCK_MAX = doublePreferencesKey("block_max")
        val SLEEP_TARGET = intPreferencesKey("sleep_target")
        val SLEEP_MAX = intPreferencesKey("sleep_max")
        val SLEEP_CONTRIB = doublePreferencesKey("sleep_contrib")
        val OVERSLEEP_ENABLED = booleanPreferencesKey("oversleep_enabled")
        val OVERSLEEP_PER_HR = doublePreferencesKey("oversleep_per_hr")
        val OVERSLEEP_MAX = doublePreferencesKey("oversleep_max")
        val OVERSLEEP_ROUNDING = stringPreferencesKey("oversleep_rounding")
        val SLEEP_ANGRY_MIN = intPreferencesKey("sleep_angry_min")
        val MISSED_ALARM_ENABLED = booleanPreferencesKey("missed_alarm_enabled")
        val MISSED_ALARM_PTS = doublePreferencesKey("missed_alarm_pts")
        val ALARM_GRACE_MIN = intPreferencesKey("alarm_grace_min")
        val ALARM_REWARD_PTS = doublePreferencesKey("alarm_reward_pts")
        val SNOOZE_POLICY = stringPreferencesKey("snooze_policy")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_min")

        val MASCOT_ID = stringPreferencesKey("mascot_id")
        val MASCOT_AUTO = booleanPreferencesKey("mascot_auto")
        val MASCOT_MANUAL = stringPreferencesKey("mascot_manual")
        val MASCOT_CELEBRATE = intPreferencesKey("mascot_celebrate")
        val MASCOT_HAPPY = intPreferencesKey("mascot_happy")
        val MASCOT_NEUTRAL = intPreferencesKey("mascot_neutral")
        val MASCOT_SAD = intPreferencesKey("mascot_sad")
        val MASCOT_DEADLINE_BADGE = booleanPreferencesKey("mascot_deadline_badge")
        val MASCOT_DEADLINE_DAYS = intPreferencesKey("mascot_deadline_days")
        val MASCOT_SLEEPY = booleanPreferencesKey("mascot_sleepy")
        val MASCOT_ANGRY = booleanPreferencesKey("mascot_angry")
        val MASCOT_PERSONAL_INFLUENCE = booleanPreferencesKey("mascot_personal_influence")
        val MASCOT_IDLE_ANIM = booleanPreferencesKey("mascot_idle_anim")

        val FREESTYLE_STATUS = stringPreferencesKey("freestyle_status")
        val FREESTYLE_START = longPreferencesKey("freestyle_start")
        val FREESTYLE_ACCUM = longPreferencesKey("freestyle_accum")
        val FREESTYLE_TYPE = stringPreferencesKey("freestyle_type")
        val FREESTYLE_HOURLY = booleanPreferencesKey("freestyle_hourly")

        val FLASH_GLOBAL = booleanPreferencesKey("flash_global")
        val FLASH_SCREEN_OFF = booleanPreferencesKey("flash_screen_off")
        val NOTIF_SOUND = booleanPreferencesKey("notif_sound")
        val NOTIF_VIB = booleanPreferencesKey("notif_vib")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val DIGEST_ENABLED = booleanPreferencesKey("digest_enabled")
        val DIGEST_HOUR = intPreferencesKey("digest_hour")
        val DIGEST_MIN = intPreferencesKey("digest_min")

        val QUOTE_CUSTOM_ONLY = booleanPreferencesKey("quote_custom_only")
        val QUOTE_VISIBLE = booleanPreferencesKey("quote_visible")

        val MASCOT_WIDGET_ENABLED = booleanPreferencesKey("mascot_widget_enabled")
        val MASCOT_WIDGET_TRANSPARENT = booleanPreferencesKey("mascot_widget_transparent")
        val WIDGET_COMPACT = booleanPreferencesKey("widget_compact")

        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_SALT = stringPreferencesKey("app_lock_salt")
        val APP_LOCK_HASH = stringPreferencesKey("app_lock_hash")
        val APP_LOCK_TIMEOUT = intPreferencesKey("app_lock_timeout")
        val APP_LOCK_FAILS = intPreferencesKey("app_lock_fails")
        val APP_LOCK_LOCKOUT = longPreferencesKey("app_lock_lockout")

        val JOURNAL_LOCK_ENABLED = booleanPreferencesKey("journal_lock_enabled")
        val JOURNAL_LOCK_REUSE = booleanPreferencesKey("journal_lock_reuse")
        val JOURNAL_LOCK_REVIEWS = booleanPreferencesKey("journal_lock_reviews")
        val JOURNAL_LOCK_SALT = stringPreferencesKey("journal_lock_salt")
        val JOURNAL_LOCK_HASH = stringPreferencesKey("journal_lock_hash")
        val JOURNAL_LOCK_FAILS = intPreferencesKey("journal_lock_fails")
        val JOURNAL_LOCK_LOCKOUT = longPreferencesKey("journal_lock_lockout")
        val HIDE_PRIVATE_RECENTS = booleanPreferencesKey("hide_private_recents")

        val ADS_ENABLED = booleanPreferencesKey("ads_enabled")
        val NON_PERSONALIZED_ADS = booleanPreferencesKey("non_personalized_ads")
        val AD_CONSENT_REVIEWED = booleanPreferencesKey("ad_consent_reviewed")
    }

    val settingsFlow: Flow<LumaSettings> = dataStore.data.map { p ->
        LumaSettings(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            languageCode = p[Keys.LANGUAGE_CODE] ?: "system",
            personaPreset = p[Keys.PERSONA_PRESET] ?: "Balanced",
            collegeModuleEnabled = p[Keys.COLLEGE_ENABLED] ?: true,
            collegeModuleTitle = p[Keys.COLLEGE_TITLE] ?: "College",
            scoringModuleEnabled = p[Keys.SCORING_ENABLED] ?: true,
            mascotModuleEnabled = p[Keys.MASCOT_ENABLED] ?: true,
            freestyleModuleEnabled = p[Keys.FREESTYLE_ENABLED] ?: true,
            diaryModuleEnabled = p[Keys.DIARY_ENABLED] ?: true,
            reviewsModuleEnabled = p[Keys.REVIEWS_ENABLED] ?: true,

            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            accentPalette = runCatching { AccentPalette.valueOf(p[Keys.ACCENT_PALETTE] ?: "EUCALYPTUS") }.getOrDefault(AccentPalette.EUCALYPTUS),
            fontStyle = runCatching { LumaFontStyle.valueOf(p[Keys.FONT_STYLE] ?: "LUMA_SANS") }.getOrDefault(LumaFontStyle.LUMA_SANS),
            fontScale = runCatching { FontScalePreset.valueOf(p[Keys.FONT_SCALE] ?: "MEDIUM") }.getOrDefault(FontScalePreset.MEDIUM),
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            compactDashboard = p[Keys.COMPACT_DASHBOARD] ?: false,

            use24HourFormat = p[Keys.USE_24H] ?: false,
            manualTimeZoneId = p[Keys.MANUAL_TZ] ?: "SYSTEM",
            weekStartIsoDay = p[Keys.WEEK_START] ?: 1,
            visibleStartHour = p[Keys.VISIBLE_START_HOUR] ?: 6,
            visibleEndHour = p[Keys.VISIBLE_END_HOUR] ?: 23,

            dashboardOrderCsv = p[Keys.DASHBOARD_ORDER] ?: "MASCOT,PROGRESS,BLOCKS,DEADLINES,LECTURES,AGENDA,SLEEP,FREESTYLE,QUOTE",
            hiddenDashboardCardsCsv = p[Keys.HIDDEN_DASHBOARD] ?: "",

            blockMaxPoints = p[Keys.BLOCK_MAX] ?: 100.0,
            sleepTargetMinutes = p[Keys.SLEEP_TARGET] ?: 450,
            sleepMaxMinutes = p[Keys.SLEEP_MAX] ?: 480,
            sleepContributionPoints = p[Keys.SLEEP_CONTRIB] ?: 15.0,
            oversleepDeductionEnabled = p[Keys.OVERSLEEP_ENABLED] ?: true,
            oversleepPointsPerExtraHour = p[Keys.OVERSLEEP_PER_HR] ?: 2.0,
            oversleepMaxDeduction = p[Keys.OVERSLEEP_MAX] ?: 16.0,
            oversleepRounding = runCatching { OversleepRoundingPolicy.valueOf(p[Keys.OVERSLEEP_ROUNDING] ?: "COMPLETED_HOURS") }.getOrDefault(OversleepRoundingPolicy.COMPLETED_HOURS),
            sleepAngryThresholdMinutes = p[Keys.SLEEP_ANGRY_MIN] ?: 540,
            missedAlarmDeductionEnabled = p[Keys.MISSED_ALARM_ENABLED] ?: true,
            missedAlarmPoints = p[Keys.MISSED_ALARM_PTS] ?: 5.0,
            alarmGracePeriodMinutes = p[Keys.ALARM_GRACE_MIN] ?: 5,
            alarmRewardPoints = p[Keys.ALARM_REWARD_PTS] ?: 0.0,
            snoozeMissedPolicy = runCatching { SnoozeMissedPolicy.valueOf(p[Keys.SNOOZE_POLICY] ?: "NEVER_PENALIZE_WHILE_SNOOZED") }.getOrDefault(SnoozeMissedPolicy.NEVER_PENALIZE_WHILE_SNOOZED),
            defaultSnoozeMinutes = p[Keys.DEFAULT_SNOOZE_MIN] ?: 9,

            selectedMascotId = p[Keys.MASCOT_ID] ?: "lumi",
            mascotAutoExpression = p[Keys.MASCOT_AUTO] ?: true,
            mascotManualExpression = p[Keys.MASCOT_MANUAL] ?: "NEUTRAL",
            mascotCelebrateThreshold = p[Keys.MASCOT_CELEBRATE] ?: 85,
            mascotHappyThreshold = p[Keys.MASCOT_HAPPY] ?: 65,
            mascotNeutralThreshold = p[Keys.MASCOT_NEUTRAL] ?: 40,
            mascotSadThreshold = p[Keys.MASCOT_SAD] ?: 20,
            mascotShowDeadlineBadge = p[Keys.MASCOT_DEADLINE_BADGE] ?: true,
            mascotDeadlineWindowDays = p[Keys.MASCOT_DEADLINE_DAYS] ?: 3,
            mascotShowSleepyWhenSleeping = p[Keys.MASCOT_SLEEPY] ?: true,
            mascotShowAngryOnOversleep = p[Keys.MASCOT_ANGRY] ?: true,
            mascotPersonalTasksInfluence = p[Keys.MASCOT_PERSONAL_INFLUENCE] ?: false,
            mascotIdleAnimation = p[Keys.MASCOT_IDLE_ANIM] ?: false,

            freestyleStatus = runCatching { FreestyleStatus.valueOf(p[Keys.FREESTYLE_STATUS] ?: "OFF") }.getOrDefault(FreestyleStatus.OFF),
            freestyleCurrentStartMillis = p[Keys.FREESTYLE_START] ?: 0L,
            freestyleAccumulatedMillis = p[Keys.FREESTYLE_ACCUM] ?: 0L,
            freestyleCurrentActivityType = p[Keys.FREESTYLE_TYPE] ?: "Study/Reading",
            freestyleHourlyCheckInEnabled = p[Keys.FREESTYLE_HOURLY] ?: true,

            globalFlashEnabled = p[Keys.FLASH_GLOBAL] ?: true,
            flashRespectScreenOff = p[Keys.FLASH_SCREEN_OFF] ?: true,
            notificationSoundEnabled = p[Keys.NOTIF_SOUND] ?: true,
            notificationVibrationEnabled = p[Keys.NOTIF_VIB] ?: true,
            quietHoursEnabled = p[Keys.QUIET_ENABLED] ?: false,
            quietStartHour = p[Keys.QUIET_START] ?: 22,
            quietEndHour = p[Keys.QUIET_END] ?: 7,
            dailyDigestEnabled = p[Keys.DIGEST_ENABLED] ?: false,
            dailyDigestHour = p[Keys.DIGEST_HOUR] ?: 20,
            dailyDigestMinute = p[Keys.DIGEST_MIN] ?: 30,

            quoteUseCustomOnly = p[Keys.QUOTE_CUSTOM_ONLY] ?: false,
            quoteVisibleOnHome = p[Keys.QUOTE_VISIBLE] ?: true,

            mascotWidgetEnabled = p[Keys.MASCOT_WIDGET_ENABLED] ?: true,
            mascotWidgetTransparent = p[Keys.MASCOT_WIDGET_TRANSPARENT] ?: true,
            widgetCompactDensity = p[Keys.WIDGET_COMPACT] ?: false,

            appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            appLockSalt = p[Keys.APP_LOCK_SALT] ?: "",
            appLockHash = p[Keys.APP_LOCK_HASH] ?: "",
            appLockTimeoutSeconds = p[Keys.APP_LOCK_TIMEOUT] ?: 60,
            appLockFailedAttempts = p[Keys.APP_LOCK_FAILS] ?: 0,
            appLockLockoutUntilMillis = p[Keys.APP_LOCK_LOCKOUT] ?: 0L,

            journalLockEnabled = p[Keys.JOURNAL_LOCK_ENABLED] ?: false,
            journalLockReuseAppPin = p[Keys.JOURNAL_LOCK_REUSE] ?: false,
            journalLockIncludeReviews = p[Keys.JOURNAL_LOCK_REVIEWS] ?: false,
            journalLockSalt = p[Keys.JOURNAL_LOCK_SALT] ?: "",
            journalLockHash = p[Keys.JOURNAL_LOCK_HASH] ?: "",
            journalLockFailedAttempts = p[Keys.JOURNAL_LOCK_FAILS] ?: 0,
            journalLockLockoutUntilMillis = p[Keys.JOURNAL_LOCK_LOCKOUT] ?: 0L,
            hidePrivateInRecents = p[Keys.HIDE_PRIVATE_RECENTS] ?: true,

            adsEnabled = p[Keys.ADS_ENABLED] ?: true,
            nonPersonalizedAdsOnly = p[Keys.NON_PERSONALIZED_ADS] ?: true,
            adConsentReviewed = p[Keys.AD_CONSENT_REVIEWED] ?: false
        )
    }

    suspend fun update(transform: (LumaSettings) -> LumaSettings) {
        dataStore.edit { p ->
            val current = LumaSettings(
                onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
                languageCode = p[Keys.LANGUAGE_CODE] ?: "system",
                personaPreset = p[Keys.PERSONA_PRESET] ?: "Balanced",
                collegeModuleEnabled = p[Keys.COLLEGE_ENABLED] ?: true,
                collegeModuleTitle = p[Keys.COLLEGE_TITLE] ?: "College",
                scoringModuleEnabled = p[Keys.SCORING_ENABLED] ?: true,
                mascotModuleEnabled = p[Keys.MASCOT_ENABLED] ?: true,
                freestyleModuleEnabled = p[Keys.FREESTYLE_ENABLED] ?: true,
                diaryModuleEnabled = p[Keys.DIARY_ENABLED] ?: true,
                reviewsModuleEnabled = p[Keys.REVIEWS_ENABLED] ?: true,
                themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
                accentPalette = runCatching { AccentPalette.valueOf(p[Keys.ACCENT_PALETTE] ?: "EUCALYPTUS") }.getOrDefault(AccentPalette.EUCALYPTUS),
                fontStyle = runCatching { LumaFontStyle.valueOf(p[Keys.FONT_STYLE] ?: "LUMA_SANS") }.getOrDefault(LumaFontStyle.LUMA_SANS),
                fontScale = runCatching { FontScalePreset.valueOf(p[Keys.FONT_SCALE] ?: "MEDIUM") }.getOrDefault(FontScalePreset.MEDIUM),
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                compactDashboard = p[Keys.COMPACT_DASHBOARD] ?: false,
                use24HourFormat = p[Keys.USE_24H] ?: false,
                manualTimeZoneId = p[Keys.MANUAL_TZ] ?: "SYSTEM",
                weekStartIsoDay = p[Keys.WEEK_START] ?: 1,
                visibleStartHour = p[Keys.VISIBLE_START_HOUR] ?: 6,
                visibleEndHour = p[Keys.VISIBLE_END_HOUR] ?: 23,
                dashboardOrderCsv = p[Keys.DASHBOARD_ORDER] ?: "MASCOT,PROGRESS,BLOCKS,DEADLINES,LECTURES,AGENDA,SLEEP,FREESTYLE,QUOTE",
                hiddenDashboardCardsCsv = p[Keys.HIDDEN_DASHBOARD] ?: "",
                blockMaxPoints = p[Keys.BLOCK_MAX] ?: 100.0,
                sleepTargetMinutes = p[Keys.SLEEP_TARGET] ?: 450,
                sleepMaxMinutes = p[Keys.SLEEP_MAX] ?: 480,
                sleepContributionPoints = p[Keys.SLEEP_CONTRIB] ?: 15.0,
                oversleepDeductionEnabled = p[Keys.OVERSLEEP_ENABLED] ?: true,
                oversleepPointsPerExtraHour = p[Keys.OVERSLEEP_PER_HR] ?: 2.0,
                oversleepMaxDeduction = p[Keys.OVERSLEEP_MAX] ?: 16.0,
                oversleepRounding = runCatching { OversleepRoundingPolicy.valueOf(p[Keys.OVERSLEEP_ROUNDING] ?: "COMPLETED_HOURS") }.getOrDefault(OversleepRoundingPolicy.COMPLETED_HOURS),
                sleepAngryThresholdMinutes = p[Keys.SLEEP_ANGRY_MIN] ?: 540,
                missedAlarmDeductionEnabled = p[Keys.MISSED_ALARM_ENABLED] ?: true,
                missedAlarmPoints = p[Keys.MISSED_ALARM_PTS] ?: 5.0,
                alarmGracePeriodMinutes = p[Keys.ALARM_GRACE_MIN] ?: 5,
                alarmRewardPoints = p[Keys.ALARM_REWARD_PTS] ?: 0.0,
                snoozeMissedPolicy = runCatching { SnoozeMissedPolicy.valueOf(p[Keys.SNOOZE_POLICY] ?: "NEVER_PENALIZE_WHILE_SNOOZED") }.getOrDefault(SnoozeMissedPolicy.NEVER_PENALIZE_WHILE_SNOOZED),
                defaultSnoozeMinutes = p[Keys.DEFAULT_SNOOZE_MIN] ?: 9,
                selectedMascotId = p[Keys.MASCOT_ID] ?: "sora",
                mascotAutoExpression = p[Keys.MASCOT_AUTO] ?: true,
                mascotManualExpression = p[Keys.MASCOT_MANUAL] ?: "NEUTRAL",
                mascotCelebrateThreshold = p[Keys.MASCOT_CELEBRATE] ?: 85,
                mascotHappyThreshold = p[Keys.MASCOT_HAPPY] ?: 65,
                mascotNeutralThreshold = p[Keys.MASCOT_NEUTRAL] ?: 40,
                mascotSadThreshold = p[Keys.MASCOT_SAD] ?: 20,
                mascotShowDeadlineBadge = p[Keys.MASCOT_DEADLINE_BADGE] ?: true,
                mascotDeadlineWindowDays = p[Keys.MASCOT_DEADLINE_DAYS] ?: 3,
                mascotShowSleepyWhenSleeping = p[Keys.MASCOT_SLEEPY] ?: true,
                mascotShowAngryOnOversleep = p[Keys.MASCOT_ANGRY] ?: true,
                mascotPersonalTasksInfluence = p[Keys.MASCOT_PERSONAL_INFLUENCE] ?: false,
                mascotIdleAnimation = p[Keys.MASCOT_IDLE_ANIM] ?: false,
                freestyleStatus = runCatching { FreestyleStatus.valueOf(p[Keys.FREESTYLE_STATUS] ?: "OFF") }.getOrDefault(FreestyleStatus.OFF),
                freestyleCurrentStartMillis = p[Keys.FREESTYLE_START] ?: 0L,
                freestyleAccumulatedMillis = p[Keys.FREESTYLE_ACCUM] ?: 0L,
                freestyleCurrentActivityType = p[Keys.FREESTYLE_TYPE] ?: "Study/Reading",
                freestyleHourlyCheckInEnabled = p[Keys.FREESTYLE_HOURLY] ?: true,
                globalFlashEnabled = p[Keys.FLASH_GLOBAL] ?: true,
                flashRespectScreenOff = p[Keys.FLASH_SCREEN_OFF] ?: true,
                notificationSoundEnabled = p[Keys.NOTIF_SOUND] ?: true,
                notificationVibrationEnabled = p[Keys.NOTIF_VIB] ?: true,
                quietHoursEnabled = p[Keys.QUIET_ENABLED] ?: false,
                quietStartHour = p[Keys.QUIET_START] ?: 22,
                quietEndHour = p[Keys.QUIET_END] ?: 7,
                dailyDigestEnabled = p[Keys.DIGEST_ENABLED] ?: false,
                dailyDigestHour = p[Keys.DIGEST_HOUR] ?: 20,
                dailyDigestMinute = p[Keys.DIGEST_MIN] ?: 30,
                quoteUseCustomOnly = p[Keys.QUOTE_CUSTOM_ONLY] ?: false,
                quoteVisibleOnHome = p[Keys.QUOTE_VISIBLE] ?: true,
                mascotWidgetEnabled = p[Keys.MASCOT_WIDGET_ENABLED] ?: true,
                mascotWidgetTransparent = p[Keys.MASCOT_WIDGET_TRANSPARENT] ?: true,
                widgetCompactDensity = p[Keys.WIDGET_COMPACT] ?: false,
                appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
                appLockSalt = p[Keys.APP_LOCK_SALT] ?: "",
                appLockHash = p[Keys.APP_LOCK_HASH] ?: "",
                appLockTimeoutSeconds = p[Keys.APP_LOCK_TIMEOUT] ?: 60,
                appLockFailedAttempts = p[Keys.APP_LOCK_FAILS] ?: 0,
                appLockLockoutUntilMillis = p[Keys.APP_LOCK_LOCKOUT] ?: 0L,
                journalLockEnabled = p[Keys.JOURNAL_LOCK_ENABLED] ?: false,
                journalLockReuseAppPin = p[Keys.JOURNAL_LOCK_REUSE] ?: false,
                journalLockIncludeReviews = p[Keys.JOURNAL_LOCK_REVIEWS] ?: false,
                journalLockSalt = p[Keys.JOURNAL_LOCK_SALT] ?: "",
                journalLockHash = p[Keys.JOURNAL_LOCK_HASH] ?: "",
                journalLockFailedAttempts = p[Keys.JOURNAL_LOCK_FAILS] ?: 0,
                journalLockLockoutUntilMillis = p[Keys.JOURNAL_LOCK_LOCKOUT] ?: 0L,
                hidePrivateInRecents = p[Keys.HIDE_PRIVATE_RECENTS] ?: true,
                adsEnabled = p[Keys.ADS_ENABLED] ?: true,
                nonPersonalizedAdsOnly = p[Keys.NON_PERSONALIZED_ADS] ?: true,
                adConsentReviewed = p[Keys.AD_CONSENT_REVIEWED] ?: false
            )
            val next = transform(current)
            p[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            p[Keys.LANGUAGE_CODE] = next.languageCode
            p[Keys.PERSONA_PRESET] = next.personaPreset
            p[Keys.COLLEGE_ENABLED] = next.collegeModuleEnabled
            p[Keys.COLLEGE_TITLE] = next.collegeModuleTitle
            p[Keys.SCORING_ENABLED] = next.scoringModuleEnabled
            p[Keys.MASCOT_ENABLED] = next.mascotModuleEnabled
            p[Keys.FREESTYLE_ENABLED] = next.freestyleModuleEnabled
            p[Keys.DIARY_ENABLED] = next.diaryModuleEnabled
            p[Keys.REVIEWS_ENABLED] = next.reviewsModuleEnabled
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.ACCENT_PALETTE] = next.accentPalette.name
            p[Keys.FONT_STYLE] = next.fontStyle.name
            p[Keys.FONT_SCALE] = next.fontScale.name
            p[Keys.REDUCED_MOTION] = next.reducedMotion
            p[Keys.COMPACT_DASHBOARD] = next.compactDashboard
            p[Keys.USE_24H] = next.use24HourFormat
            p[Keys.MANUAL_TZ] = next.manualTimeZoneId
            p[Keys.WEEK_START] = next.weekStartIsoDay
            p[Keys.VISIBLE_START_HOUR] = next.visibleStartHour
            p[Keys.VISIBLE_END_HOUR] = next.visibleEndHour
            p[Keys.DASHBOARD_ORDER] = next.dashboardOrderCsv
            p[Keys.HIDDEN_DASHBOARD] = next.hiddenDashboardCardsCsv
            p[Keys.BLOCK_MAX] = next.blockMaxPoints
            p[Keys.SLEEP_TARGET] = next.sleepTargetMinutes
            p[Keys.SLEEP_MAX] = next.sleepMaxMinutes
            p[Keys.SLEEP_CONTRIB] = next.sleepContributionPoints
            p[Keys.OVERSLEEP_ENABLED] = next.oversleepDeductionEnabled
            p[Keys.OVERSLEEP_PER_HR] = next.oversleepPointsPerExtraHour
            p[Keys.OVERSLEEP_MAX] = next.oversleepMaxDeduction
            p[Keys.OVERSLEEP_ROUNDING] = next.oversleepRounding.name
            p[Keys.SLEEP_ANGRY_MIN] = next.sleepAngryThresholdMinutes
            p[Keys.MISSED_ALARM_ENABLED] = next.missedAlarmDeductionEnabled
            p[Keys.MISSED_ALARM_PTS] = next.missedAlarmPoints
            p[Keys.ALARM_GRACE_MIN] = next.alarmGracePeriodMinutes
            p[Keys.ALARM_REWARD_PTS] = next.alarmRewardPoints
            p[Keys.SNOOZE_POLICY] = next.snoozeMissedPolicy.name
            p[Keys.DEFAULT_SNOOZE_MIN] = next.defaultSnoozeMinutes
            p[Keys.MASCOT_ID] = next.selectedMascotId
            p[Keys.MASCOT_AUTO] = next.mascotAutoExpression
            p[Keys.MASCOT_MANUAL] = next.mascotManualExpression
            p[Keys.MASCOT_CELEBRATE] = next.mascotCelebrateThreshold
            p[Keys.MASCOT_HAPPY] = next.mascotHappyThreshold
            p[Keys.MASCOT_NEUTRAL] = next.mascotNeutralThreshold
            p[Keys.MASCOT_SAD] = next.mascotSadThreshold
            p[Keys.MASCOT_DEADLINE_BADGE] = next.mascotShowDeadlineBadge
            p[Keys.MASCOT_DEADLINE_DAYS] = next.mascotDeadlineWindowDays
            p[Keys.MASCOT_SLEEPY] = next.mascotShowSleepyWhenSleeping
            p[Keys.MASCOT_ANGRY] = next.mascotShowAngryOnOversleep
            p[Keys.MASCOT_PERSONAL_INFLUENCE] = next.mascotPersonalTasksInfluence
            p[Keys.MASCOT_IDLE_ANIM] = next.mascotIdleAnimation
            p[Keys.FREESTYLE_STATUS] = next.freestyleStatus.name
            p[Keys.FREESTYLE_START] = next.freestyleCurrentStartMillis
            p[Keys.FREESTYLE_ACCUM] = next.freestyleAccumulatedMillis
            p[Keys.FREESTYLE_TYPE] = next.freestyleCurrentActivityType
            p[Keys.FREESTYLE_HOURLY] = next.freestyleHourlyCheckInEnabled
            p[Keys.FLASH_GLOBAL] = next.globalFlashEnabled
            p[Keys.FLASH_SCREEN_OFF] = next.flashRespectScreenOff
            p[Keys.NOTIF_SOUND] = next.notificationSoundEnabled
            p[Keys.NOTIF_VIB] = next.notificationVibrationEnabled
            p[Keys.QUIET_ENABLED] = next.quietHoursEnabled
            p[Keys.QUIET_START] = next.quietStartHour
            p[Keys.QUIET_END] = next.quietEndHour
            p[Keys.DIGEST_ENABLED] = next.dailyDigestEnabled
            p[Keys.DIGEST_HOUR] = next.dailyDigestHour
            p[Keys.DIGEST_MIN] = next.dailyDigestMinute
            p[Keys.QUOTE_CUSTOM_ONLY] = next.quoteUseCustomOnly
            p[Keys.QUOTE_VISIBLE] = next.quoteVisibleOnHome
            p[Keys.MASCOT_WIDGET_ENABLED] = next.mascotWidgetEnabled
            p[Keys.MASCOT_WIDGET_TRANSPARENT] = next.mascotWidgetTransparent
            p[Keys.WIDGET_COMPACT] = next.widgetCompactDensity
            p[Keys.APP_LOCK_ENABLED] = next.appLockEnabled
            p[Keys.APP_LOCK_SALT] = next.appLockSalt
            p[Keys.APP_LOCK_HASH] = next.appLockHash
            p[Keys.APP_LOCK_TIMEOUT] = next.appLockTimeoutSeconds
            p[Keys.APP_LOCK_FAILS] = next.appLockFailedAttempts
            p[Keys.APP_LOCK_LOCKOUT] = next.appLockLockoutUntilMillis
            p[Keys.JOURNAL_LOCK_ENABLED] = next.journalLockEnabled
            p[Keys.JOURNAL_LOCK_REUSE] = next.journalLockReuseAppPin
            p[Keys.JOURNAL_LOCK_REVIEWS] = next.journalLockIncludeReviews
            p[Keys.JOURNAL_LOCK_SALT] = next.journalLockSalt
            p[Keys.JOURNAL_LOCK_HASH] = next.journalLockHash
            p[Keys.JOURNAL_LOCK_FAILS] = next.journalLockFailedAttempts
            p[Keys.JOURNAL_LOCK_LOCKOUT] = next.journalLockLockoutUntilMillis
            p[Keys.HIDE_PRIVATE_RECENTS] = next.hidePrivateInRecents
            p[Keys.ADS_ENABLED] = next.adsEnabled
            p[Keys.NON_PERSONALIZED_ADS] = next.nonPersonalizedAdsOnly
            p[Keys.AD_CONSENT_REVIEWED] = next.adConsentReviewed
        }
    }
}
