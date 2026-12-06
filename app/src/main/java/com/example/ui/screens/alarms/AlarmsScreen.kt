package com.example.ui.screens.alarms

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.locale.LumaLocaleManager
import com.example.core.time.LumaTimeEngine
import com.example.data.db.AlarmEntity
import com.example.data.db.AlarmOutcomeStatus
import com.example.data.db.AlarmSoundMode
import com.example.platform.alarm.LumaAlarmScheduler
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.viewmodel.LumaViewModel

/**
 * Clock Alarms Screen.
 * Policy: ZERO advertisements on alarm setup, list, ringing, snooze, or penalty screens.
 */
@Composable
fun AlarmsScreen(
    viewModel: LumaViewModel,
    onOpenPointsRules: () -> Unit
) {
    val context = LocalContext.current
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val outcomes by viewModel.alarmOutcomes.collectAsStateWithLifecycle()

    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)
    val lifecycleOwner = LocalLifecycleOwner.current
    var canExact by remember { mutableStateOf(LumaAlarmScheduler.canScheduleExactAlarms(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canExact = LumaAlarmScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingAlarm = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("alarms_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add alarm")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.nav_alarms), style = MaterialTheme.typography.headlineMedium)
                    IconButton(onClick = onOpenPointsRules) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Missed alarm rules")
                    }
                }
            }

            if (!canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    LumaCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)) {
                        Text("Exact Alarm Permission Recommended", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Android requires Exact Alarm access for precise wake-up timing. If delivery is delayed by Android, Luma will never falsely apply a missed-alarm penalty.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        LumaTonalButton(
                            text = "Open Alarm Settings",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                }
                            }
                        )
                    }
                }
            }

            item {
                LumaCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Grace Period: ${settings.alarmGracePeriodMinutes}m • Missed Penalty: " +
                                    if (settings.missedAlarmDeductionEnabled) "-${settings.missedAlarmPoints.toInt()} pts" else "Off",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                "Policy: ${settings.snoozeMissedPolicy.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenPointsRules) { Text("Edit Rules") }
                    }
                }
            }

            if (alarms.isEmpty()) {
                item {
                    LumaEmptyState(
                        icon = Icons.Outlined.Alarm,
                        title = "No alarms set",
                        subtitle = "Supports Tone, Read-Aloud TTS, Vibration-Only, repeat weekdays, and 5-minute grace window.",
                        actionLabel = "Create Alarm",
                        onAction = { editingAlarm = null; showEditor = true }
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    val timeStr = LumaTimeEngine.formatTime(alarm.hour * 60 + alarm.minute, settings.use24HourFormat, locale)
                    val daysSummary = formatRepeatDays(alarm.repeatDaysCsv, locale)
                    LumaCard(onClick = { editingAlarm = alarm; showEditor = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(timeStr, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                                Text(
                                    (alarm.label.ifBlank { "Alarm" }) + " • $daysSummary",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                LumaPillBadge(
                                    text = when (alarm.soundMode) {
                                        AlarmSoundMode.READ_ALOUD -> "Read Aloud (TTS)"
                                        AlarmSoundMode.VIBRATE_ONLY -> "Vibrate Only"
                                        AlarmSoundMode.NONE -> "Silent"
                                        else -> "Alarm Tone"
                                    },
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Switch(
                                    checked = alarm.enabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.saveAlarm(alarm.copy(enabled = enabled))
                                    }
                                )
                                IconButton(onClick = { viewModel.deleteAlarm(alarm.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete alarm")
                                }
                            }
                        }
                    }
                }
            }

            if (outcomes.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Recent Alarm Outcomes", style = MaterialTheme.typography.titleMedium)
                }
                items(outcomes.take(10), key = { it.id }) { outcome ->
                    LumaCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${outcome.dateIso} • ${outcome.status}", style = MaterialTheme.typography.titleSmall)
                                Text(outcome.note.ifBlank { "Recorded outcome" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (outcome.penaltyApplied > 0.0) {
                                    Text("-${outcome.penaltyApplied} pts applied", style = MaterialTheme.typography.labelSmall, color = LumaDanger)
                                }
                            }
                            if (outcome.penaltyApplied > 0.0 && outcome.status == AlarmOutcomeStatus.MISSED) {
                                IconButton(onClick = { viewModel.refundAlarmPenalty(outcome, "User corrected outcome") }) {
                                    Icon(Icons.Outlined.Undo, contentDescription = "Reverse missed alarm penalty", tint = LumaEmerald)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showEditor) {
        AlarmEditorDialog(
            initial = editingAlarm,
            defaultSnooze = settings.defaultSnoozeMinutes,
            defaultGrace = settings.alarmGracePeriodMinutes,
            locale = locale,
            onDismiss = { showEditor = false },
            onSave = { alarm ->
                viewModel.saveAlarm(alarm)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditorDialog(
    initial: AlarmEntity?,
    defaultSnooze: Int,
    defaultGrace: Int,
    locale: java.util.Locale,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit
) {
    var hour by remember { mutableIntStateOf(initial?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var soundMode by remember { mutableStateOf(initial?.soundMode ?: AlarmSoundMode.TONE) }
    var vibrate by remember { mutableStateOf(initial?.vibrationEnabled ?: true) }
    var selectedDays by remember {
        mutableStateOf(
            initial?.repeatDaysCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet() ?: emptySet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Alarm" else "Edit Alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hour.toString(),
                        onValueChange = { hour = it.toIntOrNull()?.coerceIn(0, 23) ?: hour },
                        label = { Text("Hour (0-23)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minute.toString().padStart(2, '0'),
                        onValueChange = { minute = it.toIntOrNull()?.coerceIn(0, 59) ?: minute },
                        label = { Text("Minute") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = {
                        Text(
                            if (soundMode == AlarmSoundMode.READ_ALOUD) {
                                "Label (spoken aloud when ringing)"
                            } else {
                                "Alarm Label (optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Repeat Days (empty = one-time)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..7).forEach { d ->
                        val active = d in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active) selectedDays - d else selectedDays + d
                            },
                            label = { Text(LumaTimeEngine.dayOfWeekLabel(d, locale).take(2)) }
                        )
                    }
                }
                Text("Sound Mode", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        AlarmSoundMode.TONE to "Tone",
                        AlarmSoundMode.READ_ALOUD to "Read Aloud",
                        AlarmSoundMode.VIBRATE_ONLY to "Vibrate Only"
                    ).forEach { (mode, lbl) ->
                        FilterChip(selected = soundMode == mode, onClick = { soundMode = mode }, label = { Text(lbl) })
                    }
                }
                if (soundMode == AlarmSoundMode.VIBRATE_ONLY) {
                    Text(
                        "Vibration stays on in Vibrate Only mode.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Vibration", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                    }
                }
            }
        },
        confirmButton = {
            LumaPrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    val entity = (initial ?: AlarmEntity(hour = hour, minute = minute)).copy(
                        hour = hour,
                        minute = minute,
                        label = label.trim(),
                        enabled = true,
                        repeatDaysCsv = selectedDays.sorted().joinToString(","),
                        soundMode = soundMode,
                        soundEnabled = soundMode != AlarmSoundMode.VIBRATE_ONLY && soundMode != AlarmSoundMode.NONE,
                        vibrationEnabled = vibrate || soundMode == AlarmSoundMode.VIBRATE_ONLY,
                        snoozeMinutes = defaultSnooze,
                        graceMinutes = defaultGrace
                    )
                    onSave(entity)
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

private fun formatRepeatDays(csv: String, locale: java.util.Locale): String {
    val days = csv.split(",").mapNotNull { it.trim().toIntOrNull() }.sorted()
    return when {
        days.isEmpty() -> "Once"
        days == listOf(1, 2, 3, 4, 5, 6, 7) -> "Every day"
        days == listOf(1, 2, 3, 4, 5) -> "Weekdays"
        days == listOf(6, 7) -> "Weekends"
        else -> days.joinToString(", ") { LumaTimeEngine.dayOfWeekLabel(it, locale).take(3) }
    }
}
