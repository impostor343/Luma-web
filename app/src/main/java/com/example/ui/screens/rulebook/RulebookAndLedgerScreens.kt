package com.example.ui.screens.rulebook

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.time.LumaTimeEngine
import com.example.data.prefs.LumaSettings
import com.example.domain.engine.MascotEngine
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaPillBadge
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.viewmodel.LumaViewModel

private data class RuleChapter(
    val number: Int,
    val title: String,
    val explanation: String,
    val currentRule: String,
    val example: String,
    val settingsTarget: String? = null
)

@Composable
fun RulebookScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onNavigateSetting: (String) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var expandedChapter by remember { mutableStateOf<Int?>(1) }

    val chapters = remember(settings) { buildDynamicChapters(settings) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("rulebook_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Column {
                    Text(stringResource(R.string.rulebook_title), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Reflects your exact active configuration vs factory defaults.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        itemsIndexed(chapters, key = { _, ch -> ch.number }) { _, ch ->
            val expanded = expandedChapter == ch.number
            LumaCard(onClick = { expandedChapter = if (expanded) null else ch.number }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${ch.number}. ${ch.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand"
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(ch.explanation, style = MaterialTheme.typography.bodySmall)
                        LumaPillBadge("Active Rule: ${ch.currentRule}", MaterialTheme.colorScheme.primary)
                        Text(
                            "Example: ${ch.example}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ch.settingsTarget?.let { target ->
                            TextButton(
                                onClick = { onNavigateSetting(target) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Adjust this setting →")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildDynamicChapters(s: LumaSettings): List<RuleChapter> = listOf(
    RuleChapter(
        1, "How Luma Works",
        "Luma brings your calendar, 3-hour time blocks, sleep, alarms, journal, reviews, and optional college tools under one local-first roof.",
        "Active preset: ${s.personaPreset} • Scoring ${if (s.scoringModuleEnabled) "On" else "Off"}",
        "Disable College or Scoring anytime without losing archived records.",
        "appearance"
    ),
    RuleChapter(
        2, "Daily Three-Hour Blocks",
        "Every day is divided into eight 3-hour blocks (12 AM–3 AM through 9 PM–12 AM). Only started blocks enter today's denominator — future blocks never drag down your average.",
        "Block max: ${s.blockMaxPoints.toInt()} pts (Factory default: 100)",
        "Scores of 80, 70, 90, 60 across the first 4 started blocks average 75% (divided by 4, never 8).",
        "points_rules"
    ),
    RuleChapter(
        3, "How Points Are Earned",
        "Timed completed tasks, elapsed schedules, Freestyle logs, and eligible sleep contribute per minute. Each minute is counted at most once with deterministic overlap resolution.",
        "Single authoritative engine drives Home, Calendar, Mascot & Widgets.",
        "If a planned Task overlaps a Freestyle log, the Task rate takes priority without double-counting.",
        "points_rules"
    ),
    RuleChapter(
        4, "Planned & Unplanned Activities",
        "Every category carries separate planned and unplanned hourly point rates so intentional work and spontaneous activity are scored transparently.",
        "Managed centrally under Categories & Points.",
        "Study Planned = 35 pts/hr; Study Unplanned = 25 pts/hr.",
        "categories"
    ),
    RuleChapter(
        5, "Main Categories & Subcategories",
        "Create, rename, recolor, archive, or nest subcategories freely. Historical entries keep a snapshot so renaming or deleting a category never rewrites past scores.",
        "Safe category deletion reassigns or preserves historical records.",
        "Renaming 'Study' to 'Deep Work' leaves last month's logs intact.",
        "categories"
    ),
    RuleChapter(
        6, "Sleep & Oversleep Rules",
        "Sleep contributes points up to your target. Oversleep deductions apply ONLY to confirmed, closed sleep logs exceeding your max allowance.",
        "Max ${LumaTimeEngine.formatDurationMinutes(s.sleepMaxMinutes)} • ${if (s.oversleepDeductionEnabled) "-${s.oversleepPointsPerExtraHour.toInt()} pts/hr (${s.oversleepRounding.label})" else "Deduction Off"} (Default: 8h, -2 pts/completed hr)",
        "Sleeping 10h 20m with an 8h max deducts for 2 completed extra hours (4 pts). Editing a sleep log previews and reverses prior deductions.",
        "points_rules"
    ),
    RuleChapter(
        7, "Freestyle",
        "Switch between ON, PAUSE, and OFF to log spontaneous activities. Hourly check-ins fire only while ON and never monitor other apps.",
        "Hourly check-in: ${if (s.freestyleHourlyCheckInEnabled) "Enabled" else "Disabled"}",
        "Pause for lunch and resume later; Luma accumulates elapsed minutes cleanly.",
        "freestyle"
    ),
    RuleChapter(
        8, "Daily & Monthly Progress",
        "Month-to-date percentage averages eligible tracked days from the start of the month through today, excluding future dates.",
        "Percentage is always displayed distinctly from cumulative points.",
        "Day 1–10 average stays accurate without dividing by 30 days.",
        "points_rules"
    ),
    RuleChapter(
        9, "Mascot Expressions, Sleepiness & Panic",
        "Companion mood uses the average of available Today and Month-to-Date percentages. Mood is separate from score — checking one task won't fake instant celebration.",
        "Companion: ${MascotEngine.companionById(s.selectedMascotId).name} • Celebrate ≥${s.mascotCelebrateThreshold}%, Happy ≥${s.mascotHappyThreshold}%, Neutral ≥${s.mascotNeutralThreshold}%, Sad ≥${s.mascotSadThreshold}%",
        "Shows Sleepy during active sleep and Angry only after confirmed oversleep beyond ${s.sleepAngryThresholdMinutes / 60}h.",
        "mascot"
    ),
    RuleChapter(
        10, "Deadlines & Numerical Indicators",
        "Incomplete tasks flagged as Deadlines within your warning window show a live numerical badge on the mascot and urgent Home cards.",
        "Warning window: ${s.mascotDeadlineWindowDays} days • Badge ${if (s.mascotShowDeadlineBadge) "Visible" else "Hidden"} (Default: 3 days)",
        "2 deadlines due within 3 days display a '2' badge on your companion.",
        "mascot"
    ),
    RuleChapter(
        11, "College & Attendance",
        "Pending lectures are neither attended nor absent. Future lectures are excluded. Safe absences and recovery counts use exact integer math.",
        "Module: ${if (s.collegeModuleEnabled) "Enabled (${s.collegeModuleTitle})" else "Hidden"}",
        "14 attended of 20 countable = 70.0% exact, 0 safe skips at 70% threshold.",
        "college"
    ),
    RuleChapter(
        12, "Alarms & Missed-Alarm Points",
        "After a delivered alarm rings, you receive a grace period before any missed-alarm deduction applies. Uncertain Android delivery never triggers a penalty.",
        "Grace: ${s.alarmGracePeriodMinutes}m (Default: 5m) • Penalty: ${if (s.missedAlarmDeductionEnabled) "-${s.missedAlarmPoints.toInt()} pts" else "Off"} • ${s.snoozeMissedPolicy.label}",
        "Dismiss within ${s.alarmGracePeriodMinutes} minutes = 0 penalty. Mistaken outcomes can be refunded in the Alarms ledger.",
        "points_rules"
    ),
    RuleChapter(
        13, "Widgets & Displayed Information",
        "Mascot (2x2), Monthly Calendar (4x4), and Agenda (4x3) widgets read directly from the same local database and scoring engine. Private Diary text never appears on widgets.",
        "Mascot Widget: ${if (s.mascotWidgetEnabled) "Enabled" else "Hidden"}",
        "Renaming or removing an Agenda widget section never deletes calendar records.",
        "widgets"
    ),
    RuleChapter(
        14, "Historical Records & Rule Changes",
        "Changing current point rates or categories preserves historical snapshots by default. Every point change or reversal is recorded in the transparent Points Ledger.",
        "Non-destructive history preservation active.",
        "All edits and refunds show clear audit entries.",
        "points_rules"
    ),
    RuleChapter(
        15, "Privacy Locks, Local Data & Backups",
        "App Lock and Private Journal Lock operate independently with salted PBKDF2-SHA256 PIN verification (never plaintext). Local JSON backups are merge-safe and exclude PIN secrets.",
        "App Lock: ${if (s.appLockEnabled) "On" else "Off"} • Journal Lock: ${if (s.journalLockEnabled) "On" else "Off"}",
        "Alarms always continue ringing reliably even when App Lock is enabled.",
        "privacy"
    )
)

@Composable
fun PointsLedgerScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit
) {
    val entries by viewModel.pointLedger.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("points_ledger_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Column {
                    Text("Points Ledger", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Transparent audit trail of adjustments, penalties, and reversals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                LumaEmptyState(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "No ledger adjustments yet",
                    subtitle = "Oversleep penalties, missed-alarm deductions, bonuses, and reversals appear here with timestamps and reasons."
                )
            }
        } else {
            items(entries, key = { it.id }) { e ->
                LumaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title + if (e.isReversed) " (Reversed)" else "", style = MaterialTheme.typography.titleSmall)
                            Text("${e.dateIso} • ${e.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val sign = if (e.pointsDelta >= 0) "+" else ""
                        LumaPillBadge(
                            text = "$sign${e.pointsDelta} pts",
                            color = if (e.pointsDelta >= 0) LumaEmerald else LumaDanger
                        )
                    }
                }
            }
        }
    }
}
