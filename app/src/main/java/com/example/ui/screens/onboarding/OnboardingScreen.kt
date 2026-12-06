package com.example.ui.screens.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.locale.LumaLanguage
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.LumaSettings
import com.example.data.prefs.ThemeMode
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotExpression
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaMascotView
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaSegmentedControl
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.buildLumaColorScheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    settings: LumaSettings,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit,
    onOpenRulebook: () -> Unit,
    onOpenCustomizeRules: () -> Unit,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 7
    var previewExpression by remember { mutableStateOf(MascotExpression.HAPPY) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LUMA",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${step + 1} / $totalSteps",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (step + 1f) / totalSteps.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (step) {
                0 -> {
                    // Step 1: Welcome + Global Language Picker + Privacy
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LumaMascotView(
                            mascotId = settings.selectedMascotId,
                            expression = MascotExpression.HAPPY,
                            size = 112.dp
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.app_name)} — ${stringResource(R.string.app_tagline)}",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "A calm, modular companion for your calendar, 3-hour time blocks, sleep, alarms, journal, reviews, and studies — tailored to how you live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LumaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LumaLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.languageCode == lang.code,
                                    onClick = { onUpdateSettings { it.copy(languageCode = lang.code) } },
                                    label = { Text(lang.nativeLabel) }
                                )
                            }
                        }
                    }
                    LumaCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Private & Local by Default", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Your personal life data deserves privacy. Luma keeps your activities, diary entries, sleep logs, and personal settings stored locally on your device by default. No account required. You decide whether to export, back up, or share your information.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Step 2: Broad-Audience Modules & Persona
                    Text("Tailor Luma to Your Life", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Pick a starter preset or toggle individual modules. Disabled modules stay out of sight without deleting data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val presets = listOf(
                        "Student" to "All modules including College & Attendance",
                        "Professional" to "Calendar, 3-Hour Blocks, Sleep, Alarms, Journal",
                        "Mindful Minimal" to "Calendar, Sleep, Alarms & Private Diary"
                    )
                    presets.forEach { (name, desc) ->
                        val active = settings.personaPreset == name
                        LumaCard(
                            borderColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            onClick = {
                                onUpdateSettings { s ->
                                    when (name) {
                                        "Student" -> s.copy(personaPreset = name, collegeModuleEnabled = true, scoringModuleEnabled = true, mascotModuleEnabled = true, freestyleModuleEnabled = true, diaryModuleEnabled = true, reviewsModuleEnabled = true)
                                        "Professional" -> s.copy(personaPreset = name, collegeModuleEnabled = false, scoringModuleEnabled = true, mascotModuleEnabled = true, freestyleModuleEnabled = true, diaryModuleEnabled = true, reviewsModuleEnabled = true)
                                        else -> s.copy(personaPreset = name, collegeModuleEnabled = false, scoringModuleEnabled = false, mascotModuleEnabled = false, freestyleModuleEnabled = false, diaryModuleEnabled = true, reviewsModuleEnabled = false)
                                    }
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleMedium)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) {
                                    Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    LumaCard {
                        ModuleToggleRow("College & Timetable", settings.collegeModuleEnabled) { v -> onUpdateSettings { it.copy(collegeModuleEnabled = v) } }
                        ModuleToggleRow("3-Hour Productivity Scoring", settings.scoringModuleEnabled) { v -> onUpdateSettings { it.copy(scoringModuleEnabled = v) } }
                        ModuleToggleRow("Companion Mascot", settings.mascotModuleEnabled) { v -> onUpdateSettings { it.copy(mascotModuleEnabled = v) } }
                        ModuleToggleRow("Freestyle Activity Timer", settings.freestyleModuleEnabled) { v -> onUpdateSettings { it.copy(freestyleModuleEnabled = v) } }
                        ModuleToggleRow("Private Diary", settings.diaryModuleEnabled) { v -> onUpdateSettings { it.copy(diaryModuleEnabled = v) } }
                        ModuleToggleRow("Media & Study Reviews", settings.reviewsModuleEnabled) { v -> onUpdateSettings { it.copy(reviewsModuleEnabled = v) } }
                    }
                }

                2 -> {
                    // Step 3: Theme, Accent Palette, Time Format & Week Start
                    Text("Style & Time Preferences", style = MaterialTheme.typography.headlineSmall)
                    LumaCard {
                        Text("Theme", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        LumaSegmentedControl(
                            options = listOf("System", "Light", "Dark"),
                            selectedIndex = settings.themeMode.ordinal,
                            onSelect = { idx -> onUpdateSettings { it.copy(themeMode = ThemeMode.entries[idx]) } }
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Accent Palette", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentPalette.entries.forEach { pal ->
                                val previewScheme = buildLumaColorScheme(pal, darkTheme = false)
                                val selected = settings.accentPalette == pal
                                Surface(
                                    onClick = { onUpdateSettings { it.copy(accentPalette = pal) } },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) previewScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) BorderStroke(1.5.dp, previewScheme.primary) else null
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(previewScheme.primary)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(pal.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                    LumaCard {
                        Text("Clock Format", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        LumaSegmentedControl(
                            options = listOf("12-Hour (AM/PM)", "24-Hour"),
                            selectedIndex = if (settings.use24HourFormat) 1 else 0,
                            onSelect = { idx -> onUpdateSettings { it.copy(use24HourFormat = idx == 1) } }
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Week Starts On", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        LumaSegmentedControl(
                            options = listOf("Monday", "Sunday"),
                            selectedIndex = if (settings.weekStartIsoDay == 7) 1 else 0,
                            onSelect = { idx -> onUpdateSettings { it.copy(weekStartIsoDay = if (idx == 1) 7 else 1) } }
                        )
                    }
                }

                3 -> {
                    // Step 4: Choose Your Interactive Companion (6 sculpted non-living companions + expression previews)
                    Text("Choose Your Companion", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Pick a tactile minimalist companion. Tap or hold the preview to interact, or test moods below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val chosen = MascotEngine.companionById(settings.selectedMascotId)
                    var previewQuip by remember(chosen.id) { mutableStateOf<String?>(null) }
                    LumaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LumaMascotView(
                                mascotId = chosen.id,
                                expression = previewExpression,
                                size = 94.dp,
                                showDeadlineBadge = previewExpression == MascotExpression.PANIC,
                                deadlineBadgeCount = 2,
                                interactive = true,
                                onTapReaction = { previewQuip = it }
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chosen.name, style = MaterialTheme.typography.titleLarge)
                                Text(chosen.archetype, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = previewQuip ?: chosen.personality,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (previewQuip != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                MascotExpression.NEUTRAL,
                                MascotExpression.HAPPY,
                                MascotExpression.CELEBRATE,
                                MascotExpression.SLEEPY,
                                MascotExpression.FOCUSED,
                                MascotExpression.PANIC,
                                MascotExpression.SAD
                            ).forEach { expr ->
                                FilterChip(
                                    selected = previewExpression == expr,
                                    onClick = { previewExpression = expr },
                                    label = { Text(expr.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MascotEngine.companions.forEach { m ->
                            val selected = m.id == settings.selectedMascotId
                            Surface(
                                onClick = { onUpdateSettings { it.copy(selectedMascotId = m.id) } },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.85.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LumaMascotView(mascotId = m.id, expression = MascotExpression.HAPPY, size = 56.dp, interactive = false)
                                    Text(m.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                4 -> {
                    // Step 5: Sleep Target & Oversleep Rules
                    Text("Sleep & Rest Rhythm", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Set your healthy sleep target and maximum allowance. Oversleep deductions apply only to confirmed closed sleep sessions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LumaCard {
                        Text("Daily Sleep Maximum: ${settings.sleepMaxMinutes / 60}h ${settings.sleepMaxMinutes % 60}m", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(420 to "7h", 480 to "8h (Default)", 540 to "9h").forEach { (mins, label) ->
                                FilterChip(
                                    selected = settings.sleepMaxMinutes == mins,
                                    onClick = { onUpdateSettings { it.copy(sleepMaxMinutes = mins) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ModuleToggleRow(
                            "Oversleep Deduction (${settings.oversleepPointsPerExtraHour.toInt()} pts / completed extra hr)",
                            settings.oversleepDeductionEnabled
                        ) { v -> onUpdateSettings { it.copy(oversleepDeductionEnabled = v) } }
                        Text(
                            "Example: Sleeping 10h 20m with an 8h max deducts for 2 completed extra hours only (4 points). Editing a sleep log previews and reverses prior deductions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                5 -> {
                    // Step 6: Your Basic Rules & Rulebook Access (MANDATORY Part 14)
                    Text("Your Basic Rules", style = MaterialTheme.typography.headlineSmall)
                    LumaCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Text(
                            "These are Luma's basic rules. You can adjust them to suit your routine at any time in Settings.",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LumaCard {
                        val rulesList = listOf(
                            "Each day is divided into eight 3-hour blocks (12 AM–3 AM through 9 PM–12 AM).",
                            "Each block has a maximum of ${settings.blockMaxPoints.toInt()} points.",
                            "Today's percentage averages only blocks that have started — future blocks never lower your score.",
                            "Activities earn points using their category's planned or unplanned hourly rates.",
                            "Sleep allowance defaults to ${settings.sleepMaxMinutes / 60}h; oversleep deducts ${settings.oversleepPointsPerExtraHour.toInt()} pts per completed extra hour if enabled.",
                            "Missed alarms allow a ${settings.alarmGracePeriodMinutes}-minute grace period before applying -${settings.missedAlarmPoints.toInt()} pts.",
                            "The companion's expression is separate from raw points — checking one task won't fake instant happiness.",
                            "Historical records are preserved when you change rules unless you explicitly request recalculation."
                        )
                        rulesList.forEach { rule ->
                            Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                                Text("• ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(rule, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LumaTonalButton(
                            text = "Open Rulebook",
                            icon = Icons.Outlined.MenuBook,
                            onClick = onOpenRulebook,
                            modifier = Modifier.weight(1f),
                            tag = "onboarding_open_rulebook"
                        )
                        LumaSecondaryButton(
                            text = "Customise Rules",
                            onClick = onOpenCustomizeRules,
                            modifier = Modifier.weight(1f),
                            tag = "onboarding_customize_rules"
                        )
                    }
                }

                else -> {
                    // Step 7: Summary, Motivational Lines note & Ready
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LumaMascotView(
                            mascotId = settings.selectedMascotId,
                            expression = MascotExpression.CELEBRATE,
                            size = 104.dp
                        )
                    }
                    Text("You're All Set", style = MaterialTheme.typography.headlineMedium)
                    LumaCard {
                        Text("Setup Summary", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("• Language: ${LumaLanguage.fromCode(settings.languageCode).nativeLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("• Companion: ${MascotEngine.companionById(settings.selectedMascotId).name}", style = MaterialTheme.typography.bodySmall)
                        Text("• Clock: ${if (settings.use24HourFormat) "24-Hour" else "12-Hour AM/PM"}", style = MaterialTheme.typography.bodySmall)
                        Text("• Modules: Calendar, Alarms, Sleep" +
                            (if (settings.collegeModuleEnabled) ", ${settings.collegeModuleTitle}" else "") +
                            (if (settings.diaryModuleEnabled) ", Diary" else "") +
                            (if (settings.reviewsModuleEnabled) ", Reviews" else ""),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "10 starter daily notes are ready for you — add or edit your own motivational lines anytime in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LumaCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Permissions (notifications, exact alarms) are requested only when you schedule an alarm or reminder.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                LumaSecondaryButton(
                    text = stringResource(R.string.action_back),
                    onClick = { step-- },
                    modifier = Modifier.weight(1f),
                    tag = "onboarding_back"
                )
            }
            LumaPrimaryButton(
                text = when (step) {
                    5 -> "Continue with these rules"
                    totalSteps - 1 -> "Enter LUMA"
                    else -> stringResource(R.string.action_continue)
                },
                onClick = {
                    if (step < totalSteps - 1) step++ else onFinish()
                },
                modifier = Modifier.weight(1.4f),
                tag = "onboarding_next"
            )
        }
    }
}

@Composable
private fun ModuleToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
