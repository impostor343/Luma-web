package com.example.ui.screens.wellness

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.locale.LumaLocaleManager
import com.example.core.time.LumaTimeEngine
import com.example.data.db.FreestyleLogEntity
import com.example.data.db.SleepLogEntity
import com.example.data.prefs.FreestyleStatus
import com.example.domain.engine.ScoringEngine
import com.example.domain.engine.SleepPenaltyPreview
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaCircularProgressRing
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaSegmentedControl
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.viewmodel.LumaViewModel
import kotlinx.coroutines.launch

@Composable
fun SleepScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onOpenPointsRules: () -> Unit
) {
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val sleepLogs by viewModel.sleepLogs.collectAsStateWithLifecycle()
    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)
    val scope = rememberCoroutineScope()

    var editingSleep by remember { mutableStateOf<SleepLogEntity?>(null) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var pendingConfirmPreview by remember { mutableStateOf<Pair<SleepPenaltyPreview, () -> Unit>?>(null) }
    var overlapWarning by remember { mutableStateOf<String?>(null) }

    val latestClosed = core.latestClosedSleep
    val activeSleep = core.activeSleep
    val ratio = ((latestClosed?.durationMinutes ?: 0).toFloat() / settings.sleepTargetMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1.25f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.home_sleep_card), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenPointsRules) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Edit sleep point rules")
                }
            }
        }

        item {
            LumaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LumaCircularProgressRing(
                        progress = ratio.coerceAtMost(1f),
                        label = "Last Sleep",
                        valueText = if (latestClosed != null) LumaTimeEngine.formatDurationMinutes(latestClosed.durationMinutes) else "—",
                        size = 118.dp,
                        ringColor = if ((latestClosed?.durationMinutes ?: 0) > settings.sleepMaxMinutes) LumaAmber else MaterialTheme.colorScheme.secondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Target: ${LumaTimeEngine.formatDurationMinutes(settings.sleepTargetMinutes)}", style = MaterialTheme.typography.titleSmall)
                        Text("Max Allowed: ${LumaTimeEngine.formatDurationMinutes(settings.sleepMaxMinutes)}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (settings.oversleepDeductionEnabled)
                                "Oversleep: -${settings.oversleepPointsPerExtraHour.toInt()} pts / completed hr"
                            else "Oversleep deduction: Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onOpenPointsRules, contentPadding = PaddingValues(0.dp)) {
                            Text("Configure in Points & Rules →")
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (activeSleep != null) {
                        LumaPrimaryButton(
                            text = "Wake Up Now",
                            onClick = { viewModel.wakeUpSleep() },
                            modifier = Modifier.weight(1f),
                            tag = "sleep_wake_button"
                        )
                    } else {
                        LumaPrimaryButton(
                            text = "Start Sleep",
                            onClick = { viewModel.startSleep() },
                            modifier = Modifier.weight(1f),
                            tag = "sleep_start_button"
                        )
                    }
                    LumaTonalButton(
                        text = "Manual Log",
                        icon = Icons.Outlined.Add,
                        onClick = { editingSleep = null; overlapWarning = null; showSleepDialog = true },
                        modifier = Modifier.weight(1f),
                        tag = "sleep_manual_add"
                    )
                }
            }
        }

        // 7-day trend bar chart
        item {
            val recent7 = sleepLogs.filter { !it.isOpen }.take(7).reversed()
            if (recent7.isNotEmpty()) {
                LumaCard {
                    Text("Recent Sleep Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(92.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        recent7.forEach { log ->
                            val h = ((log.durationMinutes / 600f).coerceIn(0.15f, 1f) * 68f).dp
                            val over = log.durationMinutes > settings.sleepMaxMinutes
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("${log.durationMinutes / 60}h", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(h)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (over) LumaAmber else MaterialTheme.colorScheme.secondary)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Sleep History", style = MaterialTheme.typography.titleMedium)
        }

        if (sleepLogs.isEmpty()) {
            item {
                LumaEmptyState(
                    icon = Icons.Outlined.Bedtime,
                    title = "No sleep sessions yet",
                    subtitle = "Start a live sleep timer at bedtime or log a past session manually."
                )
            }
        } else {
            items(sleepLogs, key = { it.id }) { log ->
                LumaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${LumaTimeEngine.formatDisplayDate(log.dateIso, settings.manualTimeZoneId, locale)} • " +
                                    if (log.isOpen) "In Progress" else LumaTimeEngine.formatDurationMinutes(log.durationMinutes),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Bed ${LumaTimeEngine.formatTimeFromMillis(log.startMillis, settings.use24HourFormat, settings.manualTimeZoneId, locale)}" +
                                    (log.endMillis?.let { " → Wake ${LumaTimeEngine.formatTimeFromMillis(it, settings.use24HourFormat, settings.manualTimeZoneId, locale)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.oversleepPenaltyApplied > 0.0) {
                                Text(
                                    "Oversleep adjustment: -${log.oversleepPenaltyApplied} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LumaDanger
                                )
                            }
                        }
                        if (!log.isOpen) {
                            IconButton(onClick = { editingSleep = log; overlapWarning = null; showSleepDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit sleep log")
                            }
                        }
                        IconButton(onClick = { viewModel.deleteSleep(log) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete sleep log")
                        }
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        val initBedTotal = editingSleep?.let {
            LumaTimeEngine.currentMinuteOfDay(it.startMillis, settings.manualTimeZoneId)
        } ?: (23 * 60)
        val initWakeTotal = editingSleep?.endMillis?.let {
            LumaTimeEngine.currentMinuteOfDay(it, settings.manualTimeZoneId)
        } ?: (7 * 60)

        var dateIso by remember(editingSleep?.id) { mutableStateOf(editingSleep?.dateIso ?: core.todayIso) }
        var bedHour by remember(editingSleep?.id) { mutableIntStateOf((initBedTotal / 60).coerceIn(0, 23)) }
        var bedMin by remember(editingSleep?.id) { mutableIntStateOf((initBedTotal % 60).coerceIn(0, 59)) }
        var wakeHour by remember(editingSleep?.id) { mutableIntStateOf((initWakeTotal / 60).coerceIn(0, 23)) }
        var wakeMin by remember(editingSleep?.id) { mutableIntStateOf((initWakeTotal % 60).coerceIn(0, 59)) }
        var notes by remember(editingSleep?.id) { mutableStateOf(editingSleep?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showSleepDialog = false; overlapWarning = null },
            title = { Text(if (editingSleep == null) "Log Sleep Manually" else "Edit Sleep Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Wake Date (YYYY-MM-DD)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedHour.toString(),
                            onValueChange = { bedHour = it.toIntOrNull()?.coerceIn(0, 23) ?: bedHour },
                            label = { Text("Bed Hr") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bedMin.toString().padStart(2, '0'),
                            onValueChange = { bedMin = it.toIntOrNull()?.coerceIn(0, 59) ?: bedMin },
                            label = { Text("Bed Min") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wakeHour.toString(),
                            onValueChange = { wakeHour = it.toIntOrNull()?.coerceIn(0, 23) ?: wakeHour },
                            label = { Text("Wake Hr") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = wakeMin.toString().padStart(2, '0'),
                            onValueChange = { wakeMin = it.toIntOrNull()?.coerceIn(0, 59) ?: wakeMin },
                            label = { Text("Wake Min") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") })
                    overlapWarning?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = LumaDanger)
                    }
                }
            },
            confirmButton = {
                LumaPrimaryButton(
                    text = "Preview & Save",
                    onClick = {
                        val (startMs, endMs) = LumaTimeEngine.buildSleepEpochRange(
                            wakeDateIso = dateIso,
                            bedMinuteOfDay = bedHour * 60 + bedMin,
                            wakeMinuteOfDay = wakeHour * 60 + wakeMin,
                            manualZoneId = settings.manualTimeZoneId
                        )
                        val newDur = LumaTimeEngine.durationMinutesBetween(startMs, endMs)
                        scope.launch {
                            val overlaps = viewModel.repo.findOverlappingSleepLogs(startMs, endMs, excludeId = editingSleep?.id ?: 0)
                            if (overlaps.isNotEmpty()) {
                                overlapWarning = "This range overlaps an existing sleep log on ${overlaps.first().dateIso}. Adjust times or delete the older log first."
                                return@launch
                            }
                            overlapWarning = null
                            val preview = ScoringEngine.previewSleepEditAdjustment(editingSleep, newDur, isOpen = false, settings = settings)
                            val commitAction = {
                                viewModel.saveManualSleep(editingSleep, dateIso, startMs, endMs, notes)
                                showSleepDialog = false
                                pendingConfirmPreview = null
                            }
                            if (editingSleep != null || preview.newPenalty > 0.0) {
                                pendingConfirmPreview = preview to commitAction
                            } else {
                                commitAction()
                            }
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showSleepDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    pendingConfirmPreview?.let { (preview, onConfirm) ->
        AlertDialog(
            onDismissRequest = { pendingConfirmPreview = null },
            title = { Text("Confirm Sleep & Point Adjustment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "This sleep log will change the sleep duration and may change or reverse an oversleep deduction already applied. Continue?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Previous Duration: ${LumaTimeEngine.formatDurationMinutes(preview.oldDurationMinutes)}", style = MaterialTheme.typography.bodySmall)
                    Text("New Duration: ${LumaTimeEngine.formatDurationMinutes(preview.newDurationMinutes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Previous Deduction: -${preview.oldPenalty} pts → New Deduction: -${preview.newPenalty} pts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    val netLabel = when {
                        preview.netAdjustment > 0 -> "Net point refund: +${preview.netAdjustment} pts (old entry reversed)"
                        preview.netAdjustment < 0 -> "Net point deduction: ${preview.netAdjustment} pts"
                        else -> "No point change"
                    }
                    Text(netLabel, style = MaterialTheme.typography.titleSmall)
                }
            },
            confirmButton = {
                LumaPrimaryButton(text = stringResource(R.string.action_confirm), onClick = onConfirm)
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmPreview = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreestyleScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onCreateReviewFromLog: (String, String) -> Unit
) {
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val logs by viewModel.freestyleLogs.collectAsStateWithLifecycle()
    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)

    val activityTypes = listOf(
        "Study/Reading", "Learning", "Movies", "Series", "Books",
        "Exercise", "Personal", "Social Media", "Doomscrolling", "Did Nothing", "Custom"
    )
    var selectedType by remember { mutableStateOf(settings.freestyleCurrentActivityType) }
    var sessionTitle by remember { mutableStateOf("") }
    var sessionNotes by remember { mutableStateOf("") }
    var showManualDialog by remember { mutableStateOf(false) }

    val runningMs = if (settings.freestyleStatus == FreestyleStatus.ON && settings.freestyleCurrentStartMillis > 0) {
        (System.currentTimeMillis() - settings.freestyleCurrentStartMillis).coerceAtLeast(0L)
    } else 0L
    val totalMin = ((settings.freestyleAccumulatedMillis + runningMs) / 60_000L).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.home_freestyle_card), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                LumaTonalButton(text = "Manual", icon = Icons.Outlined.Add, onClick = { showManualDialog = true })
            }
        }

        item {
            LumaCard {
                LumaSegmentedControl(
                    options = listOf("OFF", "ON", "PAUSE"),
                    selectedIndex = when (settings.freestyleStatus) {
                        FreestyleStatus.OFF -> 0
                        FreestyleStatus.ON -> 1
                        FreestyleStatus.PAUSE -> 2
                    },
                    onSelect = { idx ->
                        when (idx) {
                            0 -> viewModel.turnOffFreestyle()
                            1 -> viewModel.startFreestyle(selectedType)
                            2 -> viewModel.pauseFreestyle()
                        }
                    }
                )
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LumaCircularProgressRing(
                        progress = (totalMin % 60) / 60f,
                        label = settings.freestyleStatus.name,
                        valueText = LumaTimeEngine.formatDurationMinutes(totalMin),
                        size = 132.dp,
                        ringColor = when (settings.freestyleStatus) {
                            FreestyleStatus.ON -> LumaEmerald
                            FreestyleStatus.PAUSE -> LumaAmber
                            FreestyleStatus.OFF -> MaterialTheme.colorScheme.outline
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("Activity Type", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activityTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                if (settings.freestyleStatus == FreestyleStatus.ON) {
                                    viewModel.startFreestyle(type)
                                }
                            },
                            label = { Text(type, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = sessionTitle,
                    onValueChange = { sessionTitle = it },
                    label = { Text("What are you doing? (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (settings.freestyleStatus != FreestyleStatus.ON) {
                        LumaPrimaryButton(
                            text = if (settings.freestyleStatus == FreestyleStatus.PAUSE) "Resume" else "Start Session",
                            icon = Icons.Outlined.PlayArrow,
                            onClick = { viewModel.startFreestyle(selectedType) },
                            modifier = Modifier.weight(1f),
                            tag = "freestyle_start_btn"
                        )
                    } else {
                        LumaTonalButton(
                            text = "Pause",
                            icon = Icons.Outlined.Pause,
                            onClick = { viewModel.pauseFreestyle() },
                            modifier = Modifier.weight(1f),
                            tag = "freestyle_pause_btn"
                        )
                    }
                    if (settings.freestyleStatus != FreestyleStatus.OFF) {
                        LumaSecondaryButton(
                            text = "Stop & Save",
                            icon = Icons.Outlined.Stop,
                            onClick = {
                                viewModel.stopAndSaveFreestyle(
                                    title = sessionTitle.ifBlank { selectedType },
                                    activityType = selectedType,
                                    notes = sessionNotes
                                )
                                sessionTitle = ""
                                sessionNotes = ""
                            },
                            modifier = Modifier.weight(1f),
                            tag = "freestyle_stop_btn"
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Hourly check-ins run only while Freestyle is ON. Downtime and 'Did Nothing' are valid logs without judgement.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Text("Recent Freestyle Logs", style = MaterialTheme.typography.titleMedium) }

        items(logs, key = { it.id }) { log ->
            val reviewable = log.activityType in setOf("Movies", "Series", "Books", "Study/Reading", "Learning")
            LumaCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${log.activityType} • ${LumaTimeEngine.formatDurationMinutes(log.durationMinutes)} • ${LumaTimeEngine.formatDisplayDate(log.dateIso, settings.manualTimeZoneId, locale)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (reviewable) {
                        val mappedReviewCategory = when (log.activityType) {
                            "Study/Reading", "Learning" -> "Study Topics"
                            else -> log.activityType
                        }
                        IconButton(onClick = { onCreateReviewFromLog(log.title, mappedReviewCategory) }) {
                            Icon(Icons.Outlined.RateReview, contentDescription = "Create review from log", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteFreestyle(log.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete freestyle log")
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        var title by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("45") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Add Manual Freestyle Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = mins, onValueChange = { mins = it }, label = { Text("Duration (minutes)") })
                }
            },
            confirmButton = {
                LumaPrimaryButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        val d = mins.toIntOrNull()?.coerceAtLeast(1) ?: 30
                        val now = System.currentTimeMillis()
                        viewModel.addManualFreestyle(
                            FreestyleLogEntity(
                                activityType = selectedType,
                                title = title.ifBlank { selectedType },
                                dateIso = core.todayIso,
                                startMillis = now - d * 60_000L,
                                endMillis = now,
                                durationMinutes = d,
                                categoryNameSnapshot = selectedType
                            )
                        )
                        showManualDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}
