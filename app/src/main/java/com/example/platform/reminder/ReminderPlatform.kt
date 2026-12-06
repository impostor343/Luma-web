package com.example.platform.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.LumaApplication
import com.example.MainActivity
import com.example.R
import com.example.platform.flash.FlashPopupActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object NotificationChannels {
    const val CHANNEL_ALARMS = "luma_alarms"
    const val CHANNEL_REMINDERS = "luma_reminders"
    const val CHANNEL_DIGEST = "luma_digest"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(CHANNEL_ALARMS, "Clock Alarms", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_REMINDERS, "Calendar & Flash Reminders", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_DIGEST, "Daily Digest & Weekly Review", NotificationManager.IMPORTANCE_DEFAULT)
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Luma Reminder"
        val category = intent.getStringExtra("category") ?: "Reminder"
        val wantFlash = intent.getBooleanExtra("flash", false)
        val isFreestyle = intent.getBooleanExtra("is_freestyle", false)

        val app = context.applicationContext as? LumaApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.preferences.settingsFlow.first()
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val screenInteractive = pm.isInteractive

            // Respect screen-off setting for Flash Interruption; always fall back to truthful notification if skipped
            val launchFlash = wantFlash && settings.globalFlashEnabled && (!settings.flashRespectScreenOff || screenInteractive)
            if (launchFlash) {
                runCatching {
                    val flashIntent = Intent(context, FlashPopupActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra(FlashPopupActivity.EXTRA_TITLE, title)
                        putExtra(FlashPopupActivity.EXTRA_CONTEXT, category)
                        putExtra(FlashPopupActivity.EXTRA_IS_FREESTYLE, isFreestyle)
                    }
                    context.startActivity(flashIntent)
                }
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(context, title.hashCode(), openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notif = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_REMINDERS)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText("$category • Tap to open Luma")
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            nm.notify(title.hashCode(), notif)
        }
    }
}

class DailyDigestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val openIntent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(context, 4401, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_DIGEST)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Luma Daily Summary")
            .setContentText("Review today's 3-hour blocks, upcoming deadlines, and sleep goal.")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(4401, notif)
    }
}
