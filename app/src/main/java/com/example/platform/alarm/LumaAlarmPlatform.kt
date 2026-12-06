package com.example.platform.alarm

import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import com.example.LumaApplication
import com.example.R
import com.example.core.time.LumaTimeEngine
import com.example.data.db.AlarmEntity
import com.example.data.db.AlarmOutcomeStatus
import com.example.data.db.AlarmSoundMode
import com.example.data.db.CalendarItemEntity
import com.example.data.db.ReminderRuleEntity
import com.example.data.db.ReminderUnit
import com.example.data.prefs.LumaSettings
import com.example.platform.reminder.NotificationChannels
import com.example.platform.reminder.ReminderReceiver
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.theme.LumaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

object LumaAlarmScheduler {

    private const val FREESTYLE_CHECKIN_REQ = 99_101

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else true
    }

    fun computeNextTriggerMillis(
        alarm: AlarmEntity,
        nowMillis: Long = System.currentTimeMillis(),
        manualZoneId: String? = null
    ): Long {
        val tz = LumaTimeEngine.resolveTimeZone(manualZoneId)
        val repeatDays = alarm.repeatDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, alarm.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        if (repeatDays.isEmpty()) return cal.timeInMillis

        for (offset in 0..7) {
            val iso = LumaTimeEngine.todayIso(cal.timeInMillis, manualZoneId)
            val dow = LumaTimeEngine.isoDayOfWeek(iso, manualZoneId)
            if (dow in repeatDays) return cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity, manualZoneId: String? = null): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = computeNextTriggerMillis(alarm, System.currentTimeMillis(), manualZoneId)
        val occurrenceKey = "${alarm.id}_$triggerAt"
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_OCCURRENCE_KEY, occurrenceKey)
            putExtra(EXTRA_SCHEDULED_MILLIS, triggerAt)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return try {
            if (canScheduleExactAlarms(context)) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, pi), pi)
                true
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                false
            }
        } catch (_: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            false
        }
    }

    fun scheduleSnooze(context: Context, alarmId: Long, label: String, snoozeMinutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_OCCURRENCE_KEY, "${alarmId}_snooze_$triggerAt")
            putExtra(EXTRA_SCHEDULED_MILLIS, triggerAt)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            (alarmId.toInt() * 31) + 7,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) am.cancel(pi)
    }

    fun scheduleItemReminders(
        context: Context,
        item: CalendarItemEntity,
        rules: List<ReminderRuleEntity>,
        settings: LumaSettings
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val startMin = item.startMinute ?: (9 * 60)
        val baseMillis = LumaTimeEngine.calendarForIsoDate(item.dateIso, settings.manualTimeZoneId, startMin).timeInMillis

        rules.filter { it.enabled }.forEachIndexed { idx, rule ->
            val offsetMs = when (rule.offsetUnit) {
                ReminderUnit.HOURS -> rule.offsetValue * 3_600_000L
                ReminderUnit.DAYS -> rule.offsetValue * 86_400_000L
                else -> rule.offsetValue * 60_000L
            }
            val triggerAt = baseMillis - offsetMs
            if (triggerAt <= System.currentTimeMillis()) return@forEachIndexed
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("title", if (item.isDiaryMarker) "Luma Reminder" else item.title)
                putExtra("category", item.categoryNameSnapshot)
                putExtra("flash", rule.flashEnabled && settings.globalFlashEnabled)
            }
            val req = (item.id.toInt() * 100) + idx
            val pi = PendingIntent.getBroadcast(context, req, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        }
    }

    fun scheduleFreestyleCheckIn(context: Context, activityType: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + 3_600_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("title", "Freestyle Check-In: $activityType")
            putExtra("category", "Freestyle")
            putExtra("flash", true)
            putExtra("is_freestyle", true)
        }
        val pi = PendingIntent.getBroadcast(context, FREESTYLE_CHECKIN_REQ, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
    }

    fun cancelFreestyleCheckIn(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, FREESTYLE_CHECKIN_REQ, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pi != null) am.cancel(pi)
    }

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_OCCURRENCE_KEY = "extra_occurrence_key"
    const val EXTRA_SCHEDULED_MILLIS = "extra_scheduled_millis"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(LumaAlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val occurrenceKey = intent.getStringExtra(LumaAlarmScheduler.EXTRA_OCCURRENCE_KEY) ?: "${alarmId}_${System.currentTimeMillis()}"
        val scheduledMillis = intent.getLongExtra(LumaAlarmScheduler.EXTRA_SCHEDULED_MILLIS, System.currentTimeMillis())

        val svcIntent = Intent(context, AlarmRingService::class.java).apply {
            putExtra(LumaAlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(LumaAlarmScheduler.EXTRA_OCCURRENCE_KEY, occurrenceKey)
            putExtra(LumaAlarmScheduler.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(svcIntent)
        } else {
            context.startService(svcIntent)
        }
    }
}

class AlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? LumaApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val allAlarms = app.database.alarmDao().getAll().filter { it.enabled }
            allAlarms.forEach { alarm ->
                LumaAlarmScheduler.scheduleAlarm(context, alarm)
            }
        }
    }
}

class AlarmRingService : Service(), TextToSpeech.OnInitListener {
    private var ringtone: Ringtone? = null
    private var tts: TextToSpeech? = null
    private var pendingSpeakText: String? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val alarmId = intent?.getLongExtra(LumaAlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        val occurrenceKey = intent?.getStringExtra(LumaAlarmScheduler.EXTRA_OCCURRENCE_KEY) ?: ""
        val scheduledMillis = intent?.getLongExtra(LumaAlarmScheduler.EXTRA_SCHEDULED_MILLIS, System.currentTimeMillis()) ?: System.currentTimeMillis()
        val deliveredMillis = System.currentTimeMillis()

        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(LumaAlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(LumaAlarmScheduler.EXTRA_OCCURRENCE_KEY, occurrenceKey)
            putExtra(LumaAlarmScheduler.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
            putExtra("delivered_millis", deliveredMillis)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            alarmId.toInt(),
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Luma Alarm")
            .setContentText("Tap to snooze or dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPi, true)
            .setOngoing(true)
            .build()

        startForeground(7001, notification)

        val app = applicationContext as? LumaApplication
        CoroutineScope(Dispatchers.IO).launch {
            val alarm = app?.database?.alarmDao()?.getById(alarmId)
            if (alarm != null) {
                app.repository.recordAlarmOutcome(
                    alarm = alarm,
                    occurrenceKey = occurrenceKey,
                    scheduledMillis = scheduledMillis,
                    deliveredMillis = deliveredMillis,
                    status = AlarmOutcomeStatus.RANG,
                    handledAtMillis = null
                )
                startAudioAndVibration(alarm)
            }
        }
        return START_NOT_STICKY
    }

    private fun startAudioAndVibration(alarm: AlarmEntity) {
        if (alarm.vibrationEnabled || alarm.soundMode == AlarmSoundMode.VIBRATE_ONLY) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
            }
        }

        // Strict guarantee: VIBRATE_ONLY never plays audio
        if (alarm.soundMode == AlarmSoundMode.VIBRATE_ONLY || alarm.soundMode == AlarmSoundMode.NONE || !alarm.soundEnabled) {
            return
        }

        if (alarm.soundMode == AlarmSoundMode.READ_ALOUD) {
            pendingSpeakText = alarm.label.ifBlank { "Luma alarm" }
            tts = TextToSpeech(this, this)
            return
        }

        val uri = alarm.customSoundUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            play()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            pendingSpeakText?.let { text ->
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "luma_alarm_tts")
            }
        }
    }

    override fun onDestroy() {
        runCatching { ringtone?.stop() }
        runCatching { vibrator?.cancel() }
        runCatching { tts?.stop(); tts?.shutdown() }
        super.onDestroy()
    }
}

/**
 * High-contrast, uncluttered Alarm Ring screen.
 * Policy: ZERO advertisements on alarm ringing, snooze, or dismissal screens.
 */
class AlarmRingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val alarmId = intent.getLongExtra(LumaAlarmScheduler.EXTRA_ALARM_ID, -1L)
        val occurrenceKey = intent.getStringExtra(LumaAlarmScheduler.EXTRA_OCCURRENCE_KEY) ?: ""
        val scheduledMillis = intent.getLongExtra(LumaAlarmScheduler.EXTRA_SCHEDULED_MILLIS, System.currentTimeMillis())
        val deliveredMillis = intent.getLongExtra("delivered_millis", System.currentTimeMillis())
        val timeDisplay = LumaTimeEngine.formatTimeFromMillis(System.currentTimeMillis(), use24Hour = false)

        setContent {
            LumaTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("ALARM", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(timeDisplay, fontSize = 54.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(40.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                            LumaSecondaryButton(
                                text = stringResource(R.string.alarm_ring_snooze),
                                onClick = {
                                    stopService(Intent(this@AlarmRingActivity, AlarmRingService::class.java))
                                    LumaAlarmScheduler.scheduleSnooze(this@AlarmRingActivity, alarmId, "Snoozed Alarm", 9)
                                    val app = applicationContext as? LumaApplication
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val alarm = app?.database?.alarmDao()?.getById(alarmId)
                                        if (alarm != null) {
                                            app.repository.recordAlarmOutcome(
                                                alarm, occurrenceKey, scheduledMillis, deliveredMillis,
                                                AlarmOutcomeStatus.SNOOZED, System.currentTimeMillis(), wasSnoozed = true
                                            )
                                        }
                                    }
                                    finish()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            LumaPrimaryButton(
                                text = stringResource(R.string.alarm_ring_dismiss),
                                onClick = {
                                    stopService(Intent(this@AlarmRingActivity, AlarmRingService::class.java))
                                    val app = applicationContext as? LumaApplication
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val alarm = app?.database?.alarmDao()?.getById(alarmId)
                                        if (alarm != null) {
                                            val now = System.currentTimeMillis()
                                            val graceEnd = deliveredMillis + alarm.graceMinutes * 60_000L
                                            val status = if (now > graceEnd) AlarmOutcomeStatus.MISSED else AlarmOutcomeStatus.DISMISSED
                                            app.repository.recordAlarmOutcome(
                                                alarm, occurrenceKey, scheduledMillis, deliveredMillis, status, now
                                            )
                                            // One-time alarm turns itself off after ringing
                                            if (alarm.repeatDaysCsv.isBlank()) {
                                                app.repository.saveAlarm(alarm.copy(enabled = false))
                                            } else {
                                                LumaAlarmScheduler.scheduleAlarm(this@AlarmRingActivity, alarm)
                                            }
                                        }
                                    }
                                    finish()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
