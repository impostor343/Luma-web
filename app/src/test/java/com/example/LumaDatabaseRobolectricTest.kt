package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.locale.LumaLocaleManager
import com.example.core.security.PrivacyLockCrypto
import com.example.data.db.AlarmEntity
import com.example.data.db.AlarmOutcomeStatus
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.db.CategoryEntity
import com.example.data.db.DiaryEntryEntity
import com.example.data.db.LedgerSourceType
import com.example.data.db.LumaDatabase
import com.example.data.db.ReviewEntity
import com.example.data.prefs.LumaPreferencesRepository
import com.example.data.repo.LumaRepository
import com.example.domain.backup.BackupManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LumaDatabaseRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: LumaDatabase
    private lateinit var repo: LumaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LumaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { File(context.cacheDir, "luma_test_${System.nanoTime()}.preferences_pb") }
        )
        val prefs = LumaPreferencesRepository(dataStore)
        repo = LumaRepository(db, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun privacyLockCrypto_saltedPbkdf2VerifiesCorrectPinAndRateLimits() {
        val verifier = PrivacyLockCrypto.createVerifier("2580")
        assertTrue(PrivacyLockCrypto.verifyPin("2580", verifier.saltBase64, verifier.hashBase64))
        assertFalse(PrivacyLockCrypto.verifyPin("0000", verifier.saltBase64, verifier.hashBase64))
        assertFalse(verifier.hashBase64.contains("2580"))
        assertEquals(0L, PrivacyLockCrypto.lockoutDurationMillis(2))
        assertEquals(15_000L, PrivacyLockCrypto.lockoutDurationMillis(3))
        assertEquals(300_000L, PrivacyLockCrypto.lockoutDurationMillis(6))
    }

    @Test
    fun repository_safeCategoryDeletionPreservesCalendarRecords() = runBlocking {
        repo.ensureSeeded()
        val customCatId = repo.saveCategory(CategoryEntity(name = "Music Practice", colorHex = "#2D6A4F"))
        val itemId = repo.saveCalendarItem(
            CalendarItemEntity(
                itemType = CalendarItemType.SCHEDULE,
                title = "Piano Scales",
                dateIso = "2026-04-10",
                startMinute = 600,
                endMinute = 660,
                categoryId = customCatId,
                categoryNameSnapshot = "Music Practice"
            )
        )

        repo.safeDeleteCategory(customCatId, reassignToId = null)

        val saved = db.calendarItemDao().getById(itemId)
        assertNotNull(saved)
        assertEquals("Piano Scales", saved?.title)
        assertEquals("Music Practice", saved?.categoryNameSnapshot)
    }

    @Test
    fun repository_sleepMultipleEditsReversePriorOversleepPenaltiesWithoutDrift() = runBlocking {
        val start = 1_700_000_000_000L
        // 10h sleep -> -4.0 pts penalty
        val saved10h = repo.saveOrEditSleepLog(null, "2026-04-10", start, start + 10 * 3_600_000L, "Long night")
        assertEquals(4.0, saved10h.oversleepPenaltyApplied, 0.01)

        // Edit #1: 10h -> 9h -> reverses -4.0 and applies -2.0
        val edited9h = repo.saveOrEditSleepLog(saved10h, "2026-04-10", start, start + 9 * 3_600_000L, "Corrected wake")
        assertEquals(2.0, edited9h.oversleepPenaltyApplied, 0.01)

        // Edit #2: 9h -> 8h -> reverses -2.0 and applies 0.0
        val edited8h = repo.saveOrEditSleepLog(edited9h, "2026-04-10", start, start + 8 * 3_600_000L, "Exact 8h")
        assertEquals(0.0, edited8h.oversleepPenaltyApplied, 0.01)

        val activeOversleeps = db.pointLedgerDao().getAll().filter {
            it.sourceType == LedgerSourceType.OVERSLEEP && !it.isReversed
        }
        assertEquals(0, activeOversleeps.size)
    }

    @Test
    fun repository_missedAlarmPenaltyIsIdempotentAndRefundable() = runBlocking {
        val alarmId = repo.saveAlarm(AlarmEntity(hour = 7, minute = 0, label = "Morning Run", graceMinutes = 5))
        val alarm = db.alarmDao().getById(alarmId)!!
        val scheduled = 1_700_000_000_000L
        val delivered = scheduled + 500L
        val occurrenceKey = "${alarm.id}_2026-04-10"

        // Record missed twice for same occurrence -> must deduct ONCE only
        repo.recordAlarmOutcome(alarm, occurrenceKey, scheduled, delivered, AlarmOutcomeStatus.MISSED, handledAtMillis = delivered + 8 * 60_000L)
        repo.recordAlarmOutcome(alarm, occurrenceKey, scheduled, delivered, AlarmOutcomeStatus.MISSED, handledAtMillis = delivered + 9 * 60_000L)

        val activePenalties = db.pointLedgerDao().getAll().filter { it.sourceType == LedgerSourceType.MISSED_ALARM && !it.isReversed }
        assertEquals(1, activePenalties.size)
        assertEquals(-5.0, activePenalties.first().pointsDelta, 0.01)

        // Refund restores cleanly
        val outcome = db.alarmOutcomeDao().getByOccurrenceKey(occurrenceKey)!!
        repo.refundAlarmPenalty(outcome, "Phone was updating")
        val remainingActive = db.pointLedgerDao().getAll().filter { it.sourceType == LedgerSourceType.MISSED_ALARM && !it.isReversed }
        assertEquals(0, remainingActive.size)
    }

    @Test
    fun repository_diaryCalendarMarkerNeverExposesBodyAndDeletingCalendarItemKeepsReview() = runBlocking {
        val secretBody = "Super private thoughts that must never appear on calendar."
        repo.saveDiaryEntry(
            DiaryEntryEntity(dateIso = "2026-04-10", minuteOfDay = 1260, title = "Secret Title", body = secretBody),
            createCalendarMarker = true
        )
        val markers = db.calendarItemDao().getAll().filter { it.isDiaryMarker }
        assertEquals(1, markers.size)
        assertEquals("Journal Entry", markers.first().title)
        assertFalse(markers.first().notes.contains("private"))

        val calId = repo.saveCalendarItem(
            CalendarItemEntity(itemType = CalendarItemType.SCHEDULE, title = "Watch Arrival", dateIso = "2026-04-10", startMinute = 1140, endMinute = 1260)
        )
        val reviewId = repo.saveReview(
            ReviewEntity(title = "Arrival", category = "Movies", dateIso = "2026-04-10", ratingHalfSteps = 10, sourceCalendarItemId = calId)
        )
        repo.deleteCalendarItem(calId)
        val keptReviews = db.reviewDao().getAll().filter { it.id == reviewId }
        assertEquals(1, keptReviews.size)
    }

    @Test
    fun backupManager_exportExcludesPinSecretsAndMergeRestoreSkipsDuplicates() = runBlocking {
        repo.ensureSeeded()
        repo.saveCalendarItem(CalendarItemEntity(itemType = CalendarItemType.TASK, title = "Submit Report", dateIso = "2026-04-10", startMinute = 600, endMinute = 660))
        repo.saveReview(ReviewEntity(title = "Dune", category = "Books", dateIso = "2026-04-10", ratingHalfSteps = 9))

        val exported = BackupManager.exportToJson(db)
        assertFalse(exported.contains("appLockHash"))
        assertFalse(exported.contains("journalLockHash"))

        val report = BackupManager.inspectBackup(exported)
        assertTrue(report.isValid)
        assertEquals(1, report.calendarItemsCount)
        assertEquals(1, report.reviewsCount)

        // Merge-restoring the same backup should skip duplicates without duplicating records
        val summary = BackupManager.mergeRestoreFromJson(db, exported)
        assertTrue(summary.errors.isEmpty())
        assertEquals(0, summary.insertedCount)
        assertTrue(summary.skippedDuplicateCount > 0)
    }

    @Test
    fun localization_loadsMultipleGlobalLanguagesIncludingRtlArabic() {
        val esCtx = LumaLocaleManager.localizedContext(context, "es")
        val arCtx = LumaLocaleManager.localizedContext(context, "ar")
        val jaCtx = LumaLocaleManager.localizedContext(context, "ja")

        assertEquals("Inicio", esCtx.getString(R.string.nav_home))
        assertEquals("الرئيسية", arCtx.getString(R.string.nav_home))
        assertEquals("ホーム", jaCtx.getString(R.string.nav_home))
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, LumaLocaleManager.resolveLayoutDirection("ar"))
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Ltr, LumaLocaleManager.resolveLayoutDirection("en"))
    }
}
