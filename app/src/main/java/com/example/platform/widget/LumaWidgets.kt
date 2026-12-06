package com.example.platform.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.LumaApplication
import com.example.MainActivity
import com.example.R
import com.example.core.time.LumaTimeEngine
import com.example.data.prefs.FreestyleStatus
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.ScoringEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object WidgetRefresher {
    fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        listOf(
            MascotWidgetProvider::class.java,
            MonthlyCalendarWidgetProvider::class.java,
            AgendaWidgetProvider::class.java
        ).forEach { cls ->
            val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

class MascotWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? LumaApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.preferences.settingsFlow.first()
            val items = app.database.calendarItemDao().getAll()
            val freestyle = app.database.freestyleLogDao().getAll()
            val sleep = app.database.sleepLogDao().getAll()
            val ledger = app.database.pointLedgerDao().getAll()
            val now = System.currentTimeMillis()
            val today = LumaTimeEngine.todayIso(now, settings.manualTimeZoneId)
            val nowMin = LumaTimeEngine.currentMinuteOfDay(now, settings.manualTimeZoneId)
            val (y, m) = LumaTimeEngine.yearMonthOf(today)

            val daily = ScoringEngine.calculateDailyScore(today, today, nowMin, items, freestyle, sleep, ledger, settings)
            val monthly = ScoringEngine.calculateMonthScore(y, m, today, nowMin, items, freestyle, sleep, ledger, settings)
            val activeSleep = sleep.firstOrNull { it.isOpen }
            val latestClosed = sleep.firstOrNull { !it.isOpen }
            val urgentCount = items.count {
                it.isDeadline && !it.isCompleted && !it.isDiaryMarker &&
                    LumaTimeEngine.daysBetween(today, it.dateIso, settings.manualTimeZoneId) <= settings.mascotDeadlineWindowDays
            }

            val mood = MascotEngine.evaluateMood(
                dailyScorePercent = if (daily.hasEligibleActivity) daily.dailyAveragePercent else null,
                monthlyScorePercent = if (monthly.eligibleDayCount > 0) monthly.monthlyAveragePercent else null,
                isCurrentlySleeping = activeSleep != null,
                confirmedLatestSleepMinutes = if (latestClosed?.dateIso == today) latestClosed.durationMinutes else null,
                urgentDeadlineCount = urgentCount,
                isFreestyleActive = settings.freestyleStatus == FreestyleStatus.ON,
                settings = settings
            )

            val bmp = MascotBitmapRenderer.renderMascotBitmap(
                context = context,
                mascotId = settings.selectedMascotId,
                expression = mood.expression,
                sizePx = 240,
                deadlineCount = mood.urgentDeadlineCount,
                showDeadlineBadge = mood.showDeadlineBadge
            )

            val openPi = PendingIntent.getActivity(
                context, 1001, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_mascot).apply {
                    setImageViewBitmap(R.id.widget_mascot_image, bmp)
                    setTextViewText(R.id.widget_mascot_caption, "${daily.dailyAveragePercent}% • ${mood.expression.label}")
                    setOnClickPendingIntent(R.id.widget_mascot_root, openPi)
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}

class MonthlyCalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? LumaApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.preferences.settingsFlow.first()
            val today = LumaTimeEngine.todayIso(manualZoneId = settings.manualTimeZoneId)
            val (y, m) = LumaTimeEngine.yearMonthOf(today)
            val monthTitle = LumaTimeEngine.formatMonthYear(y, m)
            val items = app.database.calendarItemDao().getAll().filter { !it.isDiaryMarker }
            val monthPrefix = String.format(java.util.Locale.US, "%04d-%02d", y, m)
            val monthEvents = items.filter { it.dateIso.startsWith(monthPrefix) }
            val summaryLines = monthEvents.take(5).joinToString("\n") {
                "${it.dateIso.takeLast(2)} • ${it.title}"
            }.ifBlank { "No events this month yet." }

            val openPi = PendingIntent.getActivity(
                context, 1002,
                Intent(context, MainActivity::class.java).apply { putExtra("dest", "calendar") },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            appWidgetIds.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_calendar).apply {
                    setTextViewText(R.id.widget_cal_title, monthTitle)
                    setTextViewText(R.id.widget_cal_body, summaryLines)
                    setOnClickPendingIntent(R.id.widget_cal_root, openPi)
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}

class AgendaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? LumaApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.preferences.settingsFlow.first()
            val today = LumaTimeEngine.todayIso(manualZoneId = settings.manualTimeZoneId)
            val sections = app.database.widgetSectionDao().getAll().filter { it.enabled }
            // Privacy guarantee: NEVER include diary markers or diary text in widgets!
            val upcoming = app.database.calendarItemDao().getAll()
                .filter { !it.isDiaryMarker && !it.isCompleted && it.dateIso >= today }
                .sortedBy { it.dateIso }

            val lines = buildString {
                sections.take(3).forEach { sec ->
                    val filtered = when (sec.sourceType) {
                        "COLLEGE" -> upcoming.filter { it.isCollege }
                        "DEADLINES" -> upcoming.filter { it.isDeadline }
                        else -> upcoming.filter { !it.isCollege }
                    }
                    append("${sec.title} (${filtered.size})\n")
                    filtered.take(2).forEach { item ->
                        val t = item.startMinute?.let { LumaTimeEngine.formatTime(it, settings.use24HourFormat) } ?: "All day"
                        append("  • ${item.title} ($t)\n")
                    }
                }
            }.trim().ifBlank { "All caught up for today." }

            val openPi = PendingIntent.getActivity(
                context, 1003,
                Intent(context, MainActivity::class.java).apply { putExtra("dest", "home") },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            appWidgetIds.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_agenda).apply {
                    setTextViewText(R.id.widget_agenda_title, "LUMA Agenda • $today")
                    setTextViewText(R.id.widget_agenda_body, lines)
                    setOnClickPendingIntent(R.id.widget_agenda_root, openPi)
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
