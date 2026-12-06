package com.example.ui.screens.calendar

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.locale.LumaLocaleManager
import com.example.core.time.LumaTimeEngine
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.db.CategoryEntity
import com.example.data.db.ReminderRuleEntity
import com.example.data.db.ReminderTiming
import com.example.data.db.ReminderUnit
import com.example.domain.engine.ScoringEngine
import com.example.platform.ads.AdPlacement
import com.example.platform.ads.LumaResponsibleAdSlot
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaCategoryDot
import com.example.ui.components.LumaCircularProgressRing
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSegmentedControl
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.theme.LumaRoyalBlue
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.LumaViewModel

@Composable
fun CalendarScreen(
    viewModel: LumaViewModel,
    openEditorInitially: Boolean = false,
    onConsumeInitialEditor: () -> Unit = {}
) {
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val allItems by viewModel.calendarItems.collectAsStateWithLifecycle()
    val allFreestyle by viewModel.freestyleLogs.collectAsStateWithLifecycle()
    val allSleep by viewModel.sleepLogs.collectAsStateWithLifecycle()
    val allLedger by viewModel.pointLedger.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)
    val todayIso = core.todayIso

    var selectedDateIso by remember { mutableStateOf(todayIso) }
    val (initYear, initMonth) = LumaTimeEngine.yearMonthOf(todayIso)
    var displayYear by remember { mutableIntStateOf(initYear) }
    var displayMonth by remember { mutableIntStateOf(initMonth) }
    var viewMode by remember { mutableIntStateOf(0) } // 0=Month, 1=Day Timeline, 2=Monthly Wrap
    var editingItem by remember { mutableStateOf<CalendarItemEntity?>(null) }
    var prefillStartMinute by remember { mutableStateOf<Int?>(null) }
    var prefillEndMinute by remember { mutableStateOf<Int?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LaunchedEffect(openEditorInitially) {
        if (openEditorInitially) {
            editingItem = null
            prefillStartMinute = null
            prefillEndMinute = null
            showEditor = true
            onConsumeInitialEditor()
        }
    }

    val selectedDayItems = remember(allItems, selectedDateIso) {
        allItems.filter { it.dateIso == selectedDateIso }
    }
    val selectedDayFreestyle = remember(allFreestyle, selectedDateIso) {
        allFreestyle.filter { it.dateIso == selectedDateIso }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    prefillStartMinute = null
                    prefillEndMinute = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("calendar_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add calendar item")
            }
        }
    ) { innerPadding ->
        if (viewMode == 1) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.nav_calendar), style = MaterialTheme.typography.headlineMedium)
                        IconButton(onClick = {
                            selectedDateIso = todayIso
                            val (y, m) = LumaTimeEngine.yearMonthOf(todayIso)
                            displayYear = y
                            displayMonth = m
                        }) {
                            Icon(Icons.Outlined.Today, contentDescription = "Jump to today")
                        }
                    }
                    LumaSegmentedControl(
                        options = listOf("Month", "Day View", "Monthly Wrap"),
                        selectedIndex = viewMode,
                        onSelect = { viewMode = it }
                    )
                }
                GoogleStyleDayTimeline(
                    selectedDateIso = selectedDateIso,
                    todayIso = todayIso,
                    nowMinuteOfDay = LumaTimeEngine.currentMinuteOfDay(manualZoneId = settings.manualTimeZoneId),
                    weekStartIsoDay = settings.weekStartIsoDay,
                    use24Hour = settings.use24HourFormat,
                    manualTimeZoneId = settings.manualTimeZoneId,
                    locale = locale,
                    dayItems = selectedDayItems,
                    dayFreestyle = selectedDayFreestyle,
                    onSelectDate = { iso ->
                        selectedDateIso = iso
                        val (y, m) = LumaTimeEngine.yearMonthOf(iso)
                        displayYear = y
                        displayMonth = m
                    },
                    onCreateAtMinute = { startMin, endMin ->
                        editingItem = null
                        prefillStartMinute = startMin
                        prefillEndMinute = endMin
                        showEditor = true
                    },
                    onEditItem = { item ->
                        editingItem = item
                        prefillStartMinute = null
                        prefillEndMinute = null
                        showEditor = true
                    },
                    onUpdateItemTime = { item, newStart, newEnd ->
                        viewModel.saveCalendarItem(item.copy(startMinute = newStart, endMinute = newEnd))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.nav_calendar), style = MaterialTheme.typography.headlineMedium)
                    IconButton(onClick = {
                        selectedDateIso = todayIso
                        val (y, m) = LumaTimeEngine.yearMonthOf(todayIso)
                        displayYear = y
                        displayMonth = m
                    }) {
                        Icon(Icons.Outlined.Today, contentDescription = "Jump to today")
                    }
                }
            }

            item {
                LumaSegmentedControl(
                    options = listOf("Month", "Day View", "Monthly Wrap"),
                    selectedIndex = viewMode,
                    onSelect = { viewMode = it }
                )
            }

            when (viewMode) {
                0 -> {
                    // MONTH GRID
                    item {
                        LumaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    if (displayMonth == 1) { displayMonth = 12; displayYear-- } else displayMonth--
                                }) {
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month")
                                }
                                Text(
                                    LumaTimeEngine.formatMonthYear(displayYear, displayMonth, locale),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                IconButton(onClick = {
                                    if (displayMonth == 12) { displayMonth = 1; displayYear++ } else displayMonth++
                                }) {
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month")
                                }
                            }
                            Spacer(Modifier.height(8.dp))

                            // Weekday headers respecting weekStartIsoDay
                            val orderedDays = (0 until 7).map { ((settings.weekStartIsoDay - 1 + it) % 7) + 1 }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                orderedDays.forEach { dow ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(
                                            LumaTimeEngine.dayOfWeekLabel(dow, locale).take(2),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))

                            val gridDates = remember(displayYear, displayMonth, settings.weekStartIsoDay, settings.manualTimeZoneId) {
                                LumaTimeEngine.monthGridDates(displayYear, displayMonth, settings.weekStartIsoDay, settings.manualTimeZoneId)
                            }
                            val itemsByDate = remember(allItems) { allItems.groupBy { it.dateIso } }

                            gridDates.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    week.forEach { dateIso ->
                                        val parsed = LumaTimeEngine.parseIsoDate(dateIso)
                                        val inMonth = parsed?.second == displayMonth
                                        val isToday = dateIso == todayIso
                                        val isSelected = dateIso == selectedDateIso
                                        val dayEvents = itemsByDate[dateIso].orEmpty()

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    when {
                                                        isSelected -> MaterialTheme.colorScheme.primary
                                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable { selectedDateIso = dateIso }
                                                .padding(vertical = 6.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "${parsed?.third ?: ""}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                dayEvents.take(3).forEach { ev ->
                                                    val dot = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else parseHexColor(ev.colorOverrideHex ?: ev.categoryColorSnapshot, LumaEmerald)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(dot)
                                                    )
                                                }
                                                if (dayEvents.size > 3) {
                                                    Text(
                                                        "+",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Selected-Day Agenda split into College & Personal
                    item {
                        Text(
                            LumaTimeEngine.formatDisplayDate(selectedDateIso, settings.manualTimeZoneId, locale),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    val collegeItems = selectedDayItems.filter { it.isCollege }
                    val personalItems = selectedDayItems.filter { !it.isCollege }

                    if (selectedDayItems.isEmpty()) {
                        item {
                            LumaEmptyState(
                                icon = Icons.Outlined.Event,
                                title = "Nothing scheduled",
                                subtitle = "Add an Event, Schedule, Task, or Reminder for this date.",
                                actionLabel = "Add Item",
                                onAction = { editingItem = null; showEditor = true }
                            )
                        }
                    } else {
                        if (collegeItems.isNotEmpty() && settings.collegeModuleEnabled) {
                            item {
                                Text(settings.collegeModuleTitle, style = MaterialTheme.typography.labelLarge, color = LumaRoyalBlue)
                            }
                            items(collegeItems, key = { "col_${it.id}" }) { item ->
                                CalendarItemRowCard(
                                    item = item,
                                    use24Hour = settings.use24HourFormat,
                                    locale = locale,
                                    onToggle = { viewModel.toggleCalendarItemCompleted(item) },
                                    onEdit = { editingItem = item; showEditor = true },
                                    onDelete = { viewModel.deleteCalendarItem(item.id) }
                                )
                            }
                        }
                        if (personalItems.isNotEmpty()) {
                            item {
                                Text("Personal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            items(personalItems, key = { "per_${it.id}" }) { item ->
                                CalendarItemRowCard(
                                    item = item,
                                    use24Hour = settings.use24HourFormat,
                                    locale = locale,
                                    onToggle = { viewModel.toggleCalendarItemCompleted(item) },
                                    onEdit = { editingItem = item; showEditor = true },
                                    onDelete = { viewModel.deleteCalendarItem(item.id) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Handled above in full-height GoogleStyleDayTimeline
                }

                else -> {
                    // MONTHLY WRAP
                    item {
                        val wrap = remember(displayYear, displayMonth, allItems, allFreestyle, allSleep, allLedger, settings) {
                            ScoringEngine.calculateMonthScore(
                                year = displayYear,
                                month1Based = displayMonth,
                                todayIso = todayIso,
                                nowMinuteOfDay = LumaTimeEngine.currentMinuteOfDay(manualZoneId = settings.manualTimeZoneId),
                                calendarItems = allItems,
                                freestyleLogs = allFreestyle,
                                sleepLogs = allSleep,
                                ledgerEntries = allLedger,
                                settings = settings
                            )
                        }
                        val monthPrefix = String.format(java.util.Locale.US, "%04d-%02d", displayYear, displayMonth)
                        val completedTasks = allItems.count { it.dateIso.startsWith(monthPrefix) && it.isCompleted }
                        val freestyleMins = allFreestyle.filter { it.dateIso.startsWith(monthPrefix) }.sumOf { it.durationMinutes }
                        val monthSleeps = allSleep.filter { it.dateIso.startsWith(monthPrefix) && !it.isOpen }
                        val avgSleepMins = if (monthSleeps.isEmpty()) 0 else monthSleeps.sumOf { it.durationMinutes } / monthSleeps.size

                        LumaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    if (displayMonth == 1) { displayMonth = 12; displayYear-- } else displayMonth--
                                }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month") }
                                Text("Wrap • ${LumaTimeEngine.formatMonthYear(displayYear, displayMonth, locale)}", style = MaterialTheme.typography.titleLarge)
                                IconButton(onClick = {
                                    if (displayMonth == 12) { displayMonth = 1; displayYear++ } else displayMonth++
                                }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month") }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LumaCircularProgressRing(
                                    progress = wrap.monthlyAveragePercent / 100f,
                                    label = "Monthly Avg",
                                    valueText = "${wrap.monthlyAveragePercent}%",
                                    size = 112.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Cumulative: ${wrap.cumulativePoints.toInt()} pts", style = MaterialTheme.typography.titleSmall)
                                    Text("Tracked days: ${wrap.eligibleDayCount}", style = MaterialTheme.typography.bodySmall)
                                    Text("Completed tasks: $completedTasks", style = MaterialTheme.typography.bodySmall)
                                    Text("Freestyle: ${LumaTimeEngine.formatDurationMinutes(freestyleMins)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Avg sleep: ${LumaTimeEngine.formatDurationMinutes(avgSleepMins)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item {
                LumaResponsibleAdSlot(
                    placement = AdPlacement.CALENDAR_FOOTER_BANNER,
                    adsEnabled = settings.adsEnabled,
                    nonPersonalizedOnly = settings.nonPersonalizedAdsOnly
                )
                Spacer(Modifier.height(72.dp))
            }
        }
        }
    }

    if (showEditor) {
        CalendarItemEditorDialog(
            initial = editingItem,
            defaultDateIso = selectedDateIso,
            prefillStartMinute = prefillStartMinute,
            prefillEndMinute = prefillEndMinute,
            categories = categories.filter { !it.isArchived && !it.isInternalOnly },
            collegeEnabled = settings.collegeModuleEnabled,
            onDismiss = { showEditor = false },
            onSave = { item, rules ->
                viewModel.saveCalendarItem(item, rules)
                showEditor = false
            }
        )
    }
}

@Composable
private fun CalendarItemRowCard(
    item: CalendarItemEntity,
    use24Hour: Boolean,
    locale: java.util.Locale,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = parseHexColor(item.colorOverrideHex ?: item.categoryColorSnapshot, LumaEmerald)
    LumaCard(onClick = { if (!item.isDiaryMarker) onEdit() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.itemType == CalendarItemType.TASK) {
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (item.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = "Complete task",
                        tint = if (item.isCompleted) LumaEmerald else accent
                    )
                }
            } else {
                LumaCategoryDot(accent, size = 12.dp)
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item.isDiaryMarker) "Journal Entry (Private)" else item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val timeLabel = when {
                    item.itemType == CalendarItemType.EVENT -> "All-day Event"
                    item.itemType == CalendarItemType.REMINDER && item.startMinute != null ->
                        "Reminder at ${LumaTimeEngine.formatTime(item.startMinute, use24Hour, locale)}"
                    item.startMinute != null && item.endMinute != null ->
                        "${LumaTimeEngine.formatTime(item.startMinute, use24Hour, locale)} – ${LumaTimeEngine.formatTime(item.endMinute, use24Hour, locale)}"
                    else -> item.itemType
                }
                Text(
                    text = "$timeLabel • ${item.categoryNameSnapshot}" + if (item.location.isNotBlank()) " • ${item.location}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.isDeadline) {
                LumaPillBadge("Deadline", LumaDanger)
                Spacer(Modifier.width(4.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarItemEditorDialog(
    initial: CalendarItemEntity?,
    defaultDateIso: String,
    prefillStartMinute: Int? = null,
    prefillEndMinute: Int? = null,
    categories: List<CategoryEntity>,
    collegeEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarItemEntity, List<ReminderRuleEntity>) -> Unit
) {
    var itemType by remember {
        mutableStateOf(
            initial?.itemType ?: if (prefillStartMinute != null) CalendarItemType.SCHEDULE else CalendarItemType.TASK
        )
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var dateIso by remember { mutableStateOf(initial?.dateIso ?: defaultDateIso) }
    val initStartMinTotal = (initial?.startMinute ?: prefillStartMinute ?: 540).coerceIn(0, 1439)
    val initEndMinTotal = (initial?.endMinute ?: prefillEndMinute ?: (initStartMinTotal + 60)).coerceIn(1, 1439)
    var startHour by remember { mutableIntStateOf(initStartMinTotal / 60) }
    var startMinPart by remember { mutableIntStateOf(initStartMinTotal % 60) }
    var endHour by remember { mutableIntStateOf(initEndMinTotal / 60) }
    var endMinPart by remember { mutableIntStateOf(initEndMinTotal % 60) }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var isPlanned by remember { mutableStateOf(initial?.isPlanned ?: true) }
    var isDeadline by remember { mutableStateOf(initial?.isDeadline ?: false) }
    var isCollege by remember { mutableStateOf(initial?.isCollege ?: false) }
    var selectedCategory by remember {
        mutableStateOf(
            categories.firstOrNull { it.id == initial?.categoryId }
                ?: categories.firstOrNull()
        )
    }
    var reminderOffsetMin by remember { mutableIntStateOf(15) }
    var reminderFlash by remember { mutableStateOf(false) }

    val supportsPoints = itemType == CalendarItemType.SCHEDULE || itemType == CalendarItemType.TASK
    val durationHours = if (supportsPoints) {
        val totalStart = startHour * 60 + startMinPart
        val totalEnd = (endHour * 60 + endMinPart).coerceAtLeast(totalStart + 30)
        (totalEnd - totalStart) / 60.0
    } else 0.0
    val previewRate = if (isPlanned) (selectedCategory?.plannedPointsPerHour ?: 25.0) else (selectedCategory?.unplannedPointsPerHour ?: 15.0)
    val previewPoints = (previewRate * durationHours).toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Calendar Item" else "Edit Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Item Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        CalendarItemType.EVENT to "Event (All-day)",
                        CalendarItemType.SCHEDULE to "Schedule",
                        CalendarItemType.TASK to "Task",
                        CalendarItemType.REMINDER to "Reminder"
                    ).forEach { (t, label) ->
                        FilterChip(
                            selected = itemType == t,
                            onClick = { itemType = t },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("calendar_editor_title")
                )

                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (itemType != CalendarItemType.EVENT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startHour.toString(),
                            onValueChange = { startHour = it.toIntOrNull()?.coerceIn(0, 23) ?: startHour },
                            label = { Text(if (itemType == CalendarItemType.REMINDER) "Hr (0-23)" else "Start Hr") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startMinPart.toString().padStart(2, '0'),
                            onValueChange = { startMinPart = it.toIntOrNull()?.coerceIn(0, 59) ?: startMinPart },
                            label = { Text("Min") },
                            singleLine = true,
                            modifier = Modifier.weight(0.85f)
                        )
                        if (itemType != CalendarItemType.REMINDER) {
                            OutlinedTextField(
                                value = endHour.toString(),
                                onValueChange = { endHour = it.toIntOrNull()?.coerceIn(0, 23) ?: endHour },
                                label = { Text("End Hr") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endMinPart.toString().padStart(2, '0'),
                                onValueChange = { endMinPart = it.toIntOrNull()?.coerceIn(0, 59) ?: endMinPart },
                                label = { Text("Min") },
                                singleLine = true,
                                modifier = Modifier.weight(0.85f)
                            )
                        }
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.take(10).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory?.id == cat.id,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (supportsPoints) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Point Preview: ~$previewPoints pts (${if (isPlanned) "Planned" else "Unplanned"} @ ${previewRate.toInt()}/hr)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Planned activity", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isPlanned, onCheckedChange = { isPlanned = it })
                    }
                }
                if (itemType == CalendarItemType.TASK) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mark as Deadline", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isDeadline, onCheckedChange = { isDeadline = it })
                    }
                }
                if (collegeEnabled) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("College item", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isCollege, onCheckedChange = { isCollege = it })
                    }
                }

                if (itemType != CalendarItemType.EVENT) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Flash Interruption alert", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = reminderFlash, onCheckedChange = { reminderFlash = it })
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            LumaPrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = title.isNotBlank() && LumaTimeEngine.parseIsoDate(dateIso) != null,
                onClick = {
                    val cat = selectedCategory
                    val startMin = if (itemType == CalendarItemType.EVENT) null else (startHour * 60 + startMinPart).coerceIn(0, 1439)
                    val endMin = when (itemType) {
                        CalendarItemType.EVENT, CalendarItemType.REMINDER -> null
                        else -> (endHour * 60 + endMinPart).coerceAtLeast((startMin ?: 0) + 15).coerceAtMost(1439)
                    }
                    val item = (initial ?: CalendarItemEntity(title = title.trim(), dateIso = dateIso)).copy(
                        itemType = itemType,
                        title = title.trim(),
                        notes = notes.trim(),
                        dateIso = dateIso.trim(),
                        startMinute = startMin,
                        endMinute = endMin,
                        location = location.trim(),
                        categoryId = cat?.id,
                        categoryNameSnapshot = cat?.name ?: "Personal",
                        categoryColorSnapshot = cat?.colorHex ?: "#2D6A4F",
                        plannedRateSnapshot = cat?.plannedPointsPerHour ?: 25.0,
                        unplannedRateSnapshot = cat?.unplannedPointsPerHour ?: 15.0,
                        isPlanned = if (supportsPoints) isPlanned else true,
                        isDeadline = if (itemType == CalendarItemType.TASK) isDeadline else false,
                        isCollege = if (collegeEnabled) isCollege else false
                    )
                    val rules = if (itemType == CalendarItemType.EVENT) {
                        emptyList()
                    } else {
                        listOf(
                            ReminderRuleEntity(
                                offsetValue = reminderOffsetMin,
                                offsetUnit = ReminderUnit.MINUTES,
                                timing = ReminderTiming.BEFORE,
                                enabled = true,
                                notificationEnabled = true,
                                flashEnabled = reminderFlash
                            )
                        )
                    }
                    onSave(item, rules)
                },
                tag = "calendar_editor_save"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
