package com.example

import android.app.Application
import android.os.Build
import com.example.data.db.CrashReportEntity
import com.example.data.db.LumaDatabase
import com.example.data.prefs.LumaPreferencesRepository
import com.example.data.prefs.lumaDataStore
import com.example.data.repo.LumaRepository
import com.example.platform.reminder.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LumaApplication : Application() {

    lateinit var database: LumaDatabase
        private set
    lateinit var preferences: LumaPreferencesRepository
        private set
    lateinit var repository: LumaRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = LumaDatabase.getInstance(this)
        preferences = LumaPreferencesRepository(applicationContext.lumaDataStore)
        repository = LumaRepository(database, preferences)
        NotificationChannels.ensureCreated(this)

        appScope.launch {
            repository.ensureSeeded()
        }

        installPrivacySafeCrashReporter()
    }

    private fun installPrivacySafeCrashReporter() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                // Privacy-safe crash summary: NEVER includes diary, review, alarm labels, or notes.
                val safeSummary = "${throwable.javaClass.simpleName}: ${(throwable.message ?: "Unexpected error").take(140)}"
                val stack = throwable.stackTrace.take(12).joinToString("\n") { it.toString() }
                val report = CrashReportEntity(
                    timestampMillis = System.currentTimeMillis(),
                    appVersion = BuildConfig.VERSION_NAME,
                    androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                    summary = safeSummary,
                    technicalDetails = "Thread: ${thread.name}\n$stack"
                )
                appScope.launch {
                    runCatching { repository.logCrashReport(report) }
                }
            } catch (_: Exception) {
                // Never crash inside crash handler
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
