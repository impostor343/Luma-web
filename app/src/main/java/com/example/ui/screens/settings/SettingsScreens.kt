package com.example.ui.screens.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.locale.LumaLanguage
import com.example.core.time.LumaTimeEngine
import com.example.data.db.CategoryEntity
import com.example.data.db.QuoteEntity
import com.example.data.db.WidgetSectionEntity
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.FontScalePreset
import com.example.data.prefs.LumaFontStyle
import com.example.data.prefs.OversleepRoundingPolicy
import com.example.data.prefs.SnoozeMissedPolicy
import com.example.data.prefs.ThemeMode
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotExpression
import com.example.platform.alarm.LumaAlarmScheduler
import com.example.platform.widget.WidgetRefresher
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaCategoryDot
import com.example.ui.components.LumaMascotView
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaSegmentedControl
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.theme.buildLumaColorScheme
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.FlashInterruptionPayload
import com.example.ui.viewmodel.LumaViewModel
import kotlinx.coroutines.launch

data class SettingsCategoryMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector
)

private val settingsCategories = listOf(
    SettingsCategoryMeta("appearance", "Appearance & Display", "Theme, 8 accent palettes, 6 fonts, language, reduced motion", "theme dark light color font language rtl motion", Icons.Outlined.Palette),
    SettingsCategoryMeta("mascot", "Anime Companion", "5 anime companions, 15 mood reactions, thresholds, deadline badge", "mascot anime companion expression panic angry sleepy", Icons.Outlined.Pets),
    SettingsCategoryMeta("categories", "Categories & Subcategories", "Add, rename, recolor, archive, planned & unplanned rates", "category subcategory points color archive", Icons.Outlined.Category),
    SettingsCategoryMeta("points_rules", "Customize Points & Rules", "Single control center for 3-hour blocks, sleep & alarm penalties", "points rules scoring sleep oversleep missed alarm grace", Icons.Outlined.Tune),
    SettingsCategoryMeta("sleep", "Sleep & Rest", "Sleep target, max hours, oversleep alert, banner settings", "sleep bedtime wake oversleep", Icons.Outlined.Bedtime),
    SettingsCategoryMeta("freestyle", "Freestyle & Quotes", "Hourly check-ins, motivational lines, custom notes", "freestyle check-in quotes lines motivation", Icons.Outlined.Timer),
    SettingsCategoryMeta("calendar_time", "Calendar & Time", "12h/24h format, timezone, week start, visible timeline hours", "calendar clock timezone week start hours", Icons.Outlined.CalendarMonth),
    SettingsCategoryMeta("college", "College Module", "Enable/hide module, custom label, attendance & GTU results", "college semester student timetable attendance gtu spi cpi cgpa", Icons.Outlined.School),
    SettingsCategoryMeta("journal", "Journal & Reviews", "Diary preferences, calendar markers, review options", "diary journal reviews privacy", Icons.Outlined.Book),
    SettingsCategoryMeta("alarms_flash", "Alarms, Flash & Quiet Hours", "Flash interruption test, screen-off respect, quiet hours, digest", "alarm flash notification sound vibration quiet digest", Icons.Outlined.Alarm),
    SettingsCategoryMeta("widgets", "Widgets", "Companion, Calendar & configurable Agenda widget sections", "widget mascot calendar agenda sections reorder", Icons.Outlined.Widgets),
    SettingsCategoryMeta("rulebook", "Rules & Rulebook", "Interactive 15-chapter Rulebook matching your live rules", "rulebook help formula rules", Icons.Outlined.MenuBook),
    SettingsCategoryMeta("privacy", "Privacy Locks, Backup & Ads", "Independent App Lock & Journal Lock, JSON backup/restore, ads", "lock pin security backup export restore import ads consent", Icons.Outlined.Lock),
    SettingsCategoryMeta("diagnostics", "Help, Permissions & Diagnostics", "Permission status, Android guide, crash reports", "permission exact alarm crash diagnostics help accessibility", Icons.Outlined.HelpOutline),
    SettingsCategoryMeta("about", "About LUMA", "Version, local-first commitment, open architecture", "about version build licences", Icons.Outlined.Info)
)

@Composable
fun SettingsHubScreen(
    viewModel: LumaViewModel,
    initialCategory: String? = null,
    onBack: () -> Unit,
    onOpenRulebook: () -> Unit
) {
    var activeCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }

    if (activeCategory == "rulebook") {
        onOpenRulebook()
        activeCategory = null
        return
    }

    if (activeCategory != null) {
        SettingsDetailRouter(
            categoryId = activeCategory!!,
            viewModel = viewModel,
            onBack = { activeCategory = null },
            onOpenCategory = { activeCategory = it },
            onOpenRulebook = onOpenRulebook
        )
        return
    }

    val filtered = remember(searchQuery) {
        if (searchQuery.isBlank()) settingsCategories
        else settingsCategories.filter {
            it.title.contains(searchQuery, true) ||
                it.subtitle.contains(searchQuery, true) ||
                it.keywords.contains(searchQuery, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_hub_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
            )
        }
        items(filtered, key = { it.id }) { cat ->
            LumaCard(
                onClick = {
                    if (cat.id == "rulebook") onOpenRulebook() else activeCategory = cat.id
                },
                modifier = Modifier.testTag("settings_cat_${cat.id}")
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(cat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.title, style = MaterialTheme.typography.titleMedium)
                        Text(cat.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsDetailRouter(
    categoryId: String,
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenRulebook: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val quotes by viewModel.quotes.collectAsStateWithLifecycle()
    val widgetSections by viewModel.widgetSections.collectAsStateWithLifecycle()
    val crashReports by viewModel.crashReports.collectAsStateWithLifecycle()

    val title = settingsCategories.firstOrNull { it.id == categoryId }?.title ?: "Settings"

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_detail_$categoryId"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(title, style = MaterialTheme.typography.headlineSmall)
            }
        }

        when (categoryId) {
            "appearance" -> {
                item {
                    LumaCard {
                        Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LumaLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.languageCode == lang.code,
                                    onClick = { viewModel.updateSettings { it.copy(languageCode = lang.code) } },
                                    label = { Text(lang.nativeLabel) }
                                )
                            }
                        }
                    }
                }
                item {
                    LumaCard {
                        Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        LumaSegmentedControl(
                            options = listOf("System", "Light", "Dark"),
                            selectedIndex = settings.themeMode.ordinal,
                            onSelect = { i -> viewModel.updateSettings { it.copy(themeMode = ThemeMode.entries[i]) } }
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Accent Palette", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccentPalette.entries.forEach { pal ->
                                val preview = buildLumaColorScheme(pal, false)
                                val selected = settings.accentPalette == pal
                                Surface(
                                    onClick = { viewModel.updateSettings { it.copy(accentPalette = pal) } },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) preview.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) BorderStroke(1.5.dp, preview.primary) else null
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(preview.primary))
                                        Spacer(Modifier.width(6.dp))
                                        Text(pal.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    LumaCard {
                        Text("Typography & Font Style", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LumaFontStyle.entries.forEach { fs ->
                                FilterChip(
                                    selected = settings.fontStyle == fs,
                                    onClick = { viewModel.updateSettings { it.copy(fontStyle = fs) } },
                                    label = { Text(fs.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Font Size", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        LumaSegmentedControl(
                            options = FontScalePreset.entries.map { it.label },
                            selectedIndex = settings.fontScale.ordinal,
                            onSelect = { i -> viewModel.updateSettings { it.copy(fontScale = FontScalePreset.entries[i]) } }
                        )
                        Spacer(Modifier.height(10.dp))
                        SettingSwitchRow("Reduced Motion (battery friendly)", settings.reducedMotion) { v ->
                            viewModel.updateSettings { it.copy(reducedMotion = v) }
                        }
                    }
                }
            }

            "mascot" -> {
                item {
                    var previewExpr by remember { mutableStateOf(MascotExpression.HAPPY) }
                    val chosen = MascotEngine.companionById(settings.selectedMascotId)
                    LumaCard {
                        SettingSwitchRow("Show Companion Mascot", settings.mascotModuleEnabled) { v ->
                            viewModel.updateSettings { it.copy(mascotModuleEnabled = v) }
                        }
                        Spacer(Modifier.height(10.dp))
                        var previewQuip by remember(chosen.id) { mutableStateOf<String?>(null) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LumaMascotView(
                                mascotId = chosen.id,
                                expression = previewExpr,
                                size = 96.dp,
                                showDeadlineBadge = settings.mascotShowDeadlineBadge && previewExpr == MascotExpression.PANIC,
                                deadlineBadgeCount = 3,
                                interactive = true,
                                onTapReaction = { previewQuip = it }
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chosen.name, style = MaterialTheme.typography.titleLarge)
                                Text(chosen.archetype, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = previewQuip ?: chosen.personality,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (previewQuip != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("All Companions", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MascotEngine.companions.forEach { m ->
                                val selected = settings.selectedMascotId == m.id
                                Surface(
                                    onClick = { viewModel.updateSettings { it.copy(selectedMascotId = m.id) } },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        LumaMascotView(m.id, MascotExpression.HAPPY, size = 48.dp, interactive = false)
                                        Text(m.name, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Preview All 15 Expressions", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MascotExpression.entries.forEach { expr ->
                                FilterChip(
                                    selected = previewExpr == expr,
                                    onClick = {
                                        previewExpr = expr
                                        if (!settings.mascotAutoExpression) {
                                            viewModel.updateSettings { it.copy(mascotManualExpression = expr.name) }
                                        }
                                    },
                                    label = { Text(expr.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
                item {
                    LumaCard {
                        SettingSwitchRow("Automatic Mood Engine", settings.mascotAutoExpression) { v ->
                            viewModel.updateSettings { it.copy(mascotAutoExpression = v) }
                        }
                        SettingSwitchRow("Show Deadline Count Badge", settings.mascotShowDeadlineBadge) { v ->
                            viewModel.updateSettings { it.copy(mascotShowDeadlineBadge = v) }
                        }
                        SettingSwitchRow("Sleepy While Sleeping", settings.mascotShowSleepyWhenSleeping) { v ->
                            viewModel.updateSettings { it.copy(mascotShowSleepyWhenSleeping = v) }
                        }
                        SettingSwitchRow("Angry on Confirmed Oversleep", settings.mascotShowAngryOnOversleep) { v ->
                            viewModel.updateSettings { it.copy(mascotShowAngryOnOversleep = v) }
                        }
                        SettingSwitchRow("Personal Tasks Affect Mood", settings.mascotPersonalTasksInfluence) { v ->
                            viewModel.updateSettings { it.copy(mascotPersonalTasksInfluence = v) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Thresholds: Celebrate ≥${settings.mascotCelebrateThreshold}% • Happy ≥${settings.mascotHappyThreshold}% • Neutral ≥${settings.mascotNeutralThreshold}% • Sad ≥${settings.mascotSadThreshold}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Deadline Warning Window: ${settings.mascotDeadlineWindowDays} days", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 3, 5, 7).forEach { d ->
                                FilterChip(
                                    selected = settings.mascotDeadlineWindowDays == d,
                                    onClick = { viewModel.updateSettings { it.copy(mascotDeadlineWindowDays = d) } },
                                    label = { Text("${d}d") }
                                )
                            }
                        }
                    }
                }
            }

            "categories" -> {
                item {
                    var showAddCat by remember { mutableStateOf(false) }
                    LumaPrimaryButton(
                        text = "Add Category / Subcategory",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddCat = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (showAddCat) {
                        var name by remember { mutableStateOf("") }
                        var planned by remember { mutableStateOf("30") }
                        var unplanned by remember { mutableStateOf("18") }
                        var colorHex by remember { mutableStateOf("#2D6A4F") }
                        AlertDialog(
                            onDismissRequest = { showAddCat = false },
                            title = { Text("New Category") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = planned, onValueChange = { planned = it }, label = { Text("Planned /hr") }, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = unplanned, onValueChange = { unplanned = it }, label = { Text("Unplanned /hr") }, modifier = Modifier.weight(1f))
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("#2D6A4F", "#2563EB", "#0D9488", "#7C5CBF", "#E06D53", "#D97706").forEach { hex ->
                                            FilterChip(selected = colorHex == hex, onClick = { colorHex = hex }, label = { LumaCategoryDot(parseHexColor(hex)) })
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                LumaPrimaryButton(
                                    text = stringResource(R.string.action_save),
                                    enabled = name.isNotBlank(),
                                    onClick = {
                                        viewModel.saveCategory(
                                            CategoryEntity(
                                                name = name.trim(),
                                                colorHex = colorHex,
                                                plannedPointsPerHour = planned.toDoubleOrNull() ?: 25.0,
                                                unplannedPointsPerHour = unplanned.toDoubleOrNull() ?: 15.0
                                            )
                                        )
                                        showAddCat = false
                                    }
                                )
                            },
                            dismissButton = { TextButton(onClick = { showAddCat = false }) { Text(stringResource(R.string.action_cancel)) } }
                        )
                    }
                }
                items(categories.filter { !it.isInternalOnly }, key = { it.id }) { cat ->
                    LumaCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            LumaCategoryDot(parseHexColor(cat.colorHex), size = 14.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    (if (cat.parentId != null) "↳ " else "") + cat.name + if (cat.isArchived) " (Archived)" else "",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Planned: ${cat.plannedPointsPerHour.toInt()}/hr • Unplanned: ${cat.unplannedPointsPerHour.toInt()}/hr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { viewModel.archiveCategory(cat, !cat.isArchived) }) {
                                Text(if (cat.isArchived) "Restore" else "Archive")
                            }
                            if (cat.systemKey == null) {
                                IconButton(onClick = { viewModel.deleteCategorySafely(cat.id, null) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Safely delete category")
                                }
                            }
                        }
                    }
                }
            }

            "points_rules" -> {
                // CENTRAL SINGLE SOURCE OF TRUTH FOR ALL POINT VALUES & PENALTIES
                item {
                    LumaCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Text("Central Points & Rules Control", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Every point rate, oversleep rule, and missed-alarm penalty lives here. Historical scores are preserved when you change rules.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(6.dp))
                        LumaTonalButton(text = "Open Rulebook", icon = Icons.Outlined.MenuBook, onClick = onOpenRulebook)
                    }
                }
                item {
                    LumaCard {
                        Text("Sleep & Oversleep Policy", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Max Sleep Allowance: ${LumaTimeEngine.formatDurationMinutes(settings.sleepMaxMinutes)} (Default: 8h)", style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(420, 450, 480, 510, 540).forEach { mins ->
                                FilterChip(
                                    selected = settings.sleepMaxMinutes == mins,
                                    onClick = { viewModel.updateSettings { it.copy(sleepMaxMinutes = mins) } },
                                    label = { Text(LumaTimeEngine.formatDurationMinutes(mins)) }
                                )
                            }
                        }
                        SettingSwitchRow("Enable Oversleep Deduction", settings.oversleepDeductionEnabled) { v ->
                            viewModel.updateSettings { it.copy(oversleepDeductionEnabled = v) }
                        }
                        Text("Deduction per Completed Extra Hour: -${settings.oversleepPointsPerExtraHour.toInt()} pts (Default: -2)", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1.0, 2.0, 3.0, 5.0).forEach { pts ->
                                FilterChip(
                                    selected = settings.oversleepPointsPerExtraHour == pts,
                                    onClick = { viewModel.updateSettings { it.copy(oversleepPointsPerExtraHour = pts) } },
                                    label = { Text("-${pts.toInt()} pts/hr") }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Rounding Policy", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OversleepRoundingPolicy.entries.forEach { rp ->
                                FilterChip(
                                    selected = settings.oversleepRounding == rp,
                                    onClick = { viewModel.updateSettings { it.copy(oversleepRounding = rp) } },
                                    label = { Text(rp.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
                item {
                    LumaCard {
                        Text("Missed-Alarm Penalty Policy", style = MaterialTheme.typography.titleMedium)
                        SettingSwitchRow("Enable Missed-Alarm Deduction", settings.missedAlarmDeductionEnabled) { v ->
                            viewModel.updateSettings { it.copy(missedAlarmDeductionEnabled = v) }
                        }
                        Text("Grace Period After Ringing: ${settings.alarmGracePeriodMinutes} min (Default: 5m)", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 10, 15).forEach { g ->
                                FilterChip(
                                    selected = settings.alarmGracePeriodMinutes == g,
                                    onClick = { viewModel.updateSettings { it.copy(alarmGracePeriodMinutes = g) } },
                                    label = { Text("${g}m") }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Missed Alarm Deduction: -${settings.missedAlarmPoints.toInt()} pts (Default: -5)", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.0, 2.0, 5.0, 10.0).forEach { p ->
                                FilterChip(
                                    selected = settings.missedAlarmPoints == p,
                                    onClick = { viewModel.updateSettings { it.copy(missedAlarmPoints = p) } },
                                    label = { Text("-${p.toInt()} pts") }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Snooze Policy", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SnoozeMissedPolicy.entries.forEach { sp ->
                                FilterChip(
                                    selected = settings.snoozeMissedPolicy == sp,
                                    onClick = { viewModel.updateSettings { it.copy(snoozeMissedPolicy = sp) } },
                                    label = { Text(sp.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LumaSecondaryButton(
                            text = stringResource(R.string.action_reset),
                            onClick = {
                                viewModel.updateSettings {
                                    it.copy(
                                        blockMaxPoints = 100.0,
                                        sleepMaxMinutes = 480,
                                        oversleepDeductionEnabled = true,
                                        oversleepPointsPerExtraHour = 2.0,
                                        oversleepRounding = OversleepRoundingPolicy.COMPLETED_HOURS,
                                        missedAlarmDeductionEnabled = true,
                                        missedAlarmPoints = 5.0,
                                        alarmGracePeriodMinutes = 5,
                                        snoozeMissedPolicy = SnoozeMissedPolicy.NEVER_PENALIZE_WHILE_SNOOZED
                                    )
                                }
                                viewModel.showBanner("Point rules reset to factory defaults.")
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            "sleep" -> {
                item {
                    LumaCard {
                        Text("Sleep Target: ${LumaTimeEngine.formatDurationMinutes(settings.sleepTargetMinutes)}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(390, 420, 450, 480).forEach { m ->
                                FilterChip(
                                    selected = settings.sleepTargetMinutes == m,
                                    onClick = { viewModel.updateSettings { it.copy(sleepTargetMinutes = m) } },
                                    label = { Text(LumaTimeEngine.formatDurationMinutes(m)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Mascot Angry Oversleep Threshold: ${LumaTimeEngine.formatDurationMinutes(settings.sleepAngryThresholdMinutes)}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(480, 540, 600).forEach { m ->
                                FilterChip(
                                    selected = settings.sleepAngryThresholdMinutes == m,
                                    onClick = { viewModel.updateSettings { it.copy(sleepAngryThresholdMinutes = m) } },
                                    label = { Text(LumaTimeEngine.formatDurationMinutes(m)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LumaTonalButton(
                            text = "Edit Oversleep Penalties in Points & Rules →",
                            onClick = { onOpenCategory("points_rules") }
                        )
                    }
                }
            }

            "freestyle" -> {
                item {
                    LumaCard {
                        SettingSwitchRow("Enable Freestyle Module", settings.freestyleModuleEnabled) { v ->
                            viewModel.updateSettings { it.copy(freestyleModuleEnabled = v) }
                        }
                        SettingSwitchRow("Hourly Flash Check-In (only when ON)", settings.freestyleHourlyCheckInEnabled) { v ->
                            viewModel.updateSettings { it.copy(freestyleHourlyCheckInEnabled = v) }
                        }
                        SettingSwitchRow("Show Daily Motivational Line on Home", settings.quoteVisibleOnHome) { v ->
                            viewModel.updateSettings { it.copy(quoteVisibleOnHome = v) }
                        }
                        SettingSwitchRow("Use Only My Custom Lines", settings.quoteUseCustomOnly) { v ->
                            viewModel.updateSettings { it.copy(quoteUseCustomOnly = v) }
                        }
                    }
                }
                item {
                    var newLine by remember { mutableStateOf("") }
                    var newAttr by remember { mutableStateOf("") }
                    LumaCard {
                        Text("Add Your Own Motivational Line", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = newLine, onValueChange = { newLine = it }, label = { Text("Line text") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = newAttr, onValueChange = { newAttr = it }, label = { Text("Attribution (optional)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        LumaPrimaryButton(
                            text = "Add Line",
                            enabled = newLine.isNotBlank() && newLine.length <= 180,
                            onClick = {
                                viewModel.saveQuote(QuoteEntity(text = newLine.trim(), attribution = newAttr.trim(), isBuiltIn = false))
                                newLine = ""
                                newAttr = ""
                            }
                        )
                    }
                }
                items(quotes, key = { it.id }) { q ->
                    LumaCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.text, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    if (q.isBuiltIn) "Built-in starter" else q.attribution.ifBlank { "Custom line" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!q.isBuiltIn) {
                                IconButton(onClick = { viewModel.deleteQuote(q.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete quote")
                                }
                            }
                        }
                    }
                }
            }

            "calendar_time" -> {
                item {
                    LumaCard {
                        Text("Time Format", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        LumaSegmentedControl(
                            options = listOf("12-Hour (AM/PM)", "24-Hour"),
                            selectedIndex = if (settings.use24HourFormat) 1 else 0,
                            onSelect = { i -> viewModel.updateSettings { it.copy(use24HourFormat = i == 1) } }
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Week Starts On", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        LumaSegmentedControl(
                            options = listOf("Monday", "Sunday"),
                            selectedIndex = if (settings.weekStartIsoDay == 7) 1 else 0,
                            onSelect = { i -> viewModel.updateSettings { it.copy(weekStartIsoDay = if (i == 1) 7 else 1) } }
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Timezone (${settings.manualTimeZoneId})", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LumaTimeEngine.availableCommonTimeZones().forEach { tz ->
                                FilterChip(
                                    selected = settings.manualTimeZoneId == tz,
                                    onClick = { viewModel.updateSettings { it.copy(manualTimeZoneId = tz) } },
                                    label = { Text(tz, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            "college" -> {
                item {
                    var customTitle by remember { mutableStateOf(settings.collegeModuleTitle) }
                    LumaCard {
                        SettingSwitchRow("Show College Module", settings.collegeModuleEnabled) { v ->
                            viewModel.updateSettings { it.copy(collegeModuleEnabled = v) }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Module Label (e.g. College, University, Courses)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        LumaPrimaryButton(
                            text = "Save Label",
                            enabled = customTitle.isNotBlank(),
                            onClick = { viewModel.updateSettings { it.copy(collegeModuleTitle = customTitle.trim()) } }
                        )
                    }
                }
            }

            "journal" -> {
                item {
                    LumaCard {
                        SettingSwitchRow("Show Diary Tab", settings.diaryModuleEnabled) { v ->
                            viewModel.updateSettings { it.copy(diaryModuleEnabled = v) }
                        }
                        SettingSwitchRow("Show Reviews Tab", settings.reviewsModuleEnabled) { v ->
                            viewModel.updateSettings { it.copy(reviewsModuleEnabled = v) }
                        }
                        SettingSwitchRow("Hide Private Screens in App Switcher (FLAG_SECURE)", settings.hidePrivateInRecents) { v ->
                            viewModel.updateSettings { it.copy(hidePrivateInRecents = v) }
                        }
                    }
                }
            }

            "alarms_flash" -> {
                item {
                    LumaCard {
                        SettingSwitchRow("Global Flash Interruptions", settings.globalFlashEnabled) { v ->
                            viewModel.updateSettings { it.copy(globalFlashEnabled = v) }
                        }
                        SettingSwitchRow("Respect Screen-Off State (skip popup if screen off)", settings.flashRespectScreenOff) { v ->
                            viewModel.updateSettings { it.copy(flashRespectScreenOff = v) }
                        }
                        SettingSwitchRow("Notification Sound", settings.notificationSoundEnabled) { v ->
                            viewModel.updateSettings { it.copy(notificationSoundEnabled = v) }
                        }
                        SettingSwitchRow("Notification Vibration", settings.notificationVibrationEnabled) { v ->
                            viewModel.updateSettings { it.copy(notificationVibrationEnabled = v) }
                        }
                        SettingSwitchRow("Quiet Hours (${settings.quietStartHour}:00–${settings.quietEndHour}:00)", settings.quietHoursEnabled) { v ->
                            viewModel.updateSettings { it.copy(quietHoursEnabled = v) }
                        }
                        SettingSwitchRow("Daily Digest Summary", settings.dailyDigestEnabled) { v ->
                            viewModel.updateSettings { it.copy(dailyDigestEnabled = v) }
                        }
                        Spacer(Modifier.height(10.dp))
                        LumaTonalButton(
                            text = "Preview Flash Interruption",
                            icon = Icons.Outlined.Bolt,
                            onClick = {
                                viewModel.triggerFlashInterruption(
                                    FlashInterruptionPayload(
                                        title = "Flash Interruption Preview",
                                        contextLabel = "Test Preview",
                                        detail = "This is how Luma's actionable check-in appears. You can complete, snooze, or skip with a reason."
                                    )
                                )
                            }
                        )
                    }
                }
            }

            "widgets" -> {
                item {
                    LumaCard {
                        Text("Home-Screen Widgets (3 Families)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Long-press your Android home screen → Widgets → Luma to place Mascot (2x2), Monthly Calendar (4x4), or Agenda (4x3). All widgets read directly from Luma's local database and scoring engine.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        SettingSwitchRow("Mascot Widget Enabled", settings.mascotWidgetEnabled) { v ->
                            viewModel.updateSettings { it.copy(mascotWidgetEnabled = v) }
                        }
                        SettingSwitchRow("Transparent Mascot Background", settings.mascotWidgetTransparent) { v ->
                            viewModel.updateSettings { it.copy(mascotWidgetTransparent = v) }
                        }
                        SettingSwitchRow("Compact Widget Text Density", settings.widgetCompactDensity) { v ->
                            viewModel.updateSettings { it.copy(widgetCompactDensity = v) }
                        }
                        Spacer(Modifier.height(8.dp))
                        LumaTonalButton(
                            text = "Refresh Widgets Now",
                            onClick = {
                                WidgetRefresher.refreshAll(context)
                                viewModel.showBanner("Widgets refresh triggered.")
                            }
                        )
                    }
                }
                item {
                    var showAddSec by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Agenda Widget Sections", style = MaterialTheme.typography.titleMedium)
                        LumaPrimaryButton(text = "Add Section", icon = Icons.Outlined.Add, onClick = { showAddSec = true })
                    }
                    Text(
                        "Rename, reorder, add, or remove Agenda widget sections safely — removing a section never deletes source calendar or college items.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showAddSec) {
                        var secTitle by remember { mutableStateOf("") }
                        var secSource by remember { mutableStateOf("PERSONAL") }
                        AlertDialog(
                            onDismissRequest = { showAddSec = false },
                            title = { Text("New Agenda Widget Section") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = secTitle, onValueChange = { secTitle = it }, label = { Text("Section Name (e.g. Work, Family)") }, singleLine = true)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("PERSONAL", "COLLEGE", "DEADLINES").forEach { src ->
                                            FilterChip(selected = secSource == src, onClick = { secSource = src }, label = { Text(src) })
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                LumaPrimaryButton(
                                    text = stringResource(R.string.action_save),
                                    enabled = secTitle.isNotBlank(),
                                    onClick = {
                                        viewModel.saveWidgetSection(
                                            WidgetSectionEntity(
                                                title = secTitle.trim(),
                                                sourceType = secSource,
                                                sortOrder = widgetSections.size
                                            )
                                        )
                                        showAddSec = false
                                    }
                                )
                            },
                            dismissButton = { TextButton(onClick = { showAddSec = false }) { Text(stringResource(R.string.action_cancel)) } }
                        )
                    }
                }
                items(widgetSections, key = { it.id }) { sec ->
                    val idx = widgetSections.indexOfFirst { it.id == sec.id }
                    LumaCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            LumaCategoryDot(parseHexColor(sec.colorHex))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sec.title, style = MaterialTheme.typography.titleSmall)
                                Text("Source: ${sec.sourceType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(enabled = idx > 0, onClick = {
                                val mutable = widgetSections.toMutableList()
                                val item = mutable.removeAt(idx)
                                mutable.add(idx - 1, item)
                                viewModel.reorderWidgetSections(mutable)
                            }) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Move section up") }
                            IconButton(enabled = idx in 0 until widgetSections.lastIndex, onClick = {
                                val mutable = widgetSections.toMutableList()
                                val item = mutable.removeAt(idx)
                                mutable.add(idx + 1, item)
                                viewModel.reorderWidgetSections(mutable)
                            }) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Move section down") }
                            IconButton(onClick = { viewModel.deleteWidgetSection(sec.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove widget section")
                            }
                        }
                    }
                }
            }

            "privacy" -> {
                item {
                    // LOCK 1: WHOLE APP LOCK
                    var pinInput by remember { mutableStateOf("") }
                    LumaCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Lock 1: Whole App Lock", style = MaterialTheme.typography.titleMedium)
                            LumaPillBadge(if (settings.appLockEnabled) "Enabled" else "Off", if (settings.appLockEnabled) LumaEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Protects opening Luma with a salted PBKDF2-SHA256 PIN verifier. Alarms always continue ringing reliably.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                            label = { Text("4–8 Digit App PIN") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LumaPrimaryButton(
                                text = if (settings.appLockEnabled) "Update PIN" else "Enable App Lock",
                                enabled = pinInput.length >= 4,
                                onClick = {
                                    viewModel.setAppLockPin(pinInput)
                                    pinInput = ""
                                    viewModel.showBanner("Whole App Lock enabled.")
                                }
                            )
                            if (settings.appLockEnabled) {
                                LumaSecondaryButton(text = "Disable", onClick = { viewModel.disableAppLock() })
                            }
                        }
                    }
                }
                item {
                    // LOCK 2: INDEPENDENT PRIVATE JOURNAL LOCK
                    var jPin by remember { mutableStateOf("") }
                    var includeReviews by remember { mutableStateOf(settings.journalLockIncludeReviews) }
                    LumaCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Lock 2: Private Journal Lock", style = MaterialTheme.typography.titleMedium)
                            LumaPillBadge(if (settings.journalLockEnabled) "Enabled" else "Off", if (settings.journalLockEnabled) LumaEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Independent lock for private Diary entries. Locked content never leaks into search, widgets, or notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SettingSwitchRow("Also lock Reviews tab", includeReviews) { v ->
                            includeReviews = v
                            if (settings.journalLockEnabled) {
                                viewModel.updateSettings { it.copy(journalLockIncludeReviews = v) }
                            }
                        }
                        OutlinedTextField(
                            value = jPin,
                            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) jPin = it },
                            label = { Text("Separate 4–8 Digit Journal PIN") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LumaPrimaryButton(
                                text = "Set Journal PIN",
                                enabled = jPin.length >= 4,
                                onClick = {
                                    viewModel.setJournalLockPin(jPin, includeReviews)
                                    jPin = ""
                                    viewModel.showBanner("Private Journal Lock enabled.")
                                }
                            )
                            if (settings.appLockEnabled) {
                                LumaTonalButton(
                                    text = "Reuse App PIN",
                                    onClick = { viewModel.enableJournalLockReusingAppPin(includeReviews) }
                                )
                            }
                            if (settings.journalLockEnabled) {
                                LumaSecondaryButton(text = "Disable", onClick = { viewModel.disableJournalLock() })
                            }
                        }
                    }
                }
                item {
                    // OFFLINE SAF JSON BACKUP & MERGE-SAFE RESTORE
                    var backupMessage by remember { mutableStateOf<String?>(null) }
                    var showClearConfirm by remember { mutableStateOf(false) }

                    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                        if (uri != null) {
                            scope.launch {
                                val json = viewModel.exportBackupJson()
                                runCatching {
                                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                                    backupMessage = "Backup exported successfully (PIN secrets excluded)."
                                }.onFailure { backupMessage = "Export failed: ${it.localizedMessage}" }
                            }
                        }
                    }

                    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        if (uri != null) {
                            scope.launch {
                                runCatching {
                                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                                    val report = viewModel.inspectBackupJson(text)
                                    if (!report.isValid) {
                                        backupMessage = "Integrity check failed: ${report.errors.joinToString()}"
                                    } else {
                                        val res = viewModel.mergeRestoreBackupJson(text)
                                        backupMessage = "Merge-safe restore complete: +${res.insertedCount} added, ${res.skippedDuplicateCount} duplicates skipped."
                                    }
                                }.onFailure { backupMessage = "Restore failed: ${it.localizedMessage}" }
                            }
                        }
                    }

                    LumaCard {
                        Text("Offline Backup & Merge-Safe Restore", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Export your local data to a JSON file via Android Storage Access Framework, or merge-restore without overwriting existing records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LumaPrimaryButton(
                                text = "Export JSON",
                                onClick = { exportLauncher.launch("luma_backup_${LumaTimeEngine.todayIso()}.json") },
                                modifier = Modifier.weight(1f)
                            )
                            LumaTonalButton(
                                text = "Restore JSON",
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        backupMessage?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text("Clear All Local Data…", color = LumaDanger)
                        }
                    }

                    if (showClearConfirm) {
                        AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            title = { Text("Clear All Local Data?") },
                            text = { Text("This deletes all local calendar items, sleep logs, diary entries, reviews, college records, and alarms. Export a backup first if needed.") },
                            confirmButton = {
                                LumaPrimaryButton(
                                    text = "Delete Everything",
                                    onClick = {
                                        viewModel.clearAllUserData()
                                        showClearConfirm = false
                                    }
                                )
                            },
                            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.action_cancel)) } }
                        )
                    }
                }
                item {
                    // RESPONSIBLE ADVERTISING PREFERENCES
                    LumaCard {
                        Text("Responsible Advertising & Privacy", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ads never appear on alarms, lock screens, private diary entries, or active flash interruptions. Private data is never shared with ad networks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SettingSwitchRow("Show Responsible Banner/Native Slots", settings.adsEnabled) { v ->
                            viewModel.updateSettings { it.copy(adsEnabled = v, adConsentReviewed = true) }
                        }
                        SettingSwitchRow("Non-Personalized Ads Only", settings.nonPersonalizedAdsOnly) { v ->
                            viewModel.updateSettings { it.copy(nonPersonalizedAdsOnly = v, adConsentReviewed = true) }
                        }
                    }
                }
            }

            "diagnostics" -> {
                item {
                    val exactOk = LumaAlarmScheduler.canScheduleExactAlarms(context)
                    LumaCard {
                        Text("System & Permission Diagnostics", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("• Exact Alarms: ${if (exactOk) "Granted" else "Needs approval"}", style = MaterialTheme.typography.bodySmall)
                        Text("• Android Version: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodySmall)
                        Text("• Storage Model: 100% Local Room + DataStore (Zero mandatory cloud)", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        LumaTonalButton(
                            text = "Open App System Settings",
                            onClick = {
                                runCatching {
                                    val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = android.net.Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(i)
                                }
                            }
                        )
                    }
                }
                item {
                    LumaCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Privacy-Safe Crash Reports (${crashReports.size})", style = MaterialTheme.typography.titleMedium)
                            if (crashReports.isNotEmpty()) {
                                TextButton(onClick = { viewModel.clearCrashReports() }) { Text("Clear") }
                            }
                        }
                        Text(
                            "Reports capture only timestamp, app/Android version, device model, and sanitized stack traces — never diary, review, or alarm labels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        crashReports.take(5).forEach { r ->
                            Spacer(Modifier.height(6.dp))
                            Text("• ${r.summary} (${r.appVersion})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            else -> {
                item {
                    LumaCard {
                        Text("LUMA", style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Designed for a broad global audience with 8 languages, RTL support, offline-first architecture, modular life tools, interactive minimalist companions, and responsible monetization.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
