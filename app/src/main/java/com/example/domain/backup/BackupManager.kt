package com.example.domain.backup

import com.example.data.db.AlarmEntity
import com.example.data.db.AlarmOutcomeEntity
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CategoryEntity
import com.example.data.db.DiaryEntryEntity
import com.example.data.db.FreestyleLogEntity
import com.example.data.db.LumaDatabase
import com.example.data.db.PointLedgerEntity
import com.example.data.db.QuoteEntity
import com.example.data.db.ReviewEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.WidgetSectionEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupIntegrityReport(
    val formatVersion: Int,
    val exportedAtMillis: Long,
    val categoriesCount: Int,
    val calendarItemsCount: Int,
    val freestyleLogsCount: Int,
    val sleepLogsCount: Int,
    val alarmsCount: Int,
    val diaryEntriesCount: Int,
    val reviewsCount: Int,
    val seriesCount: Int,
    val quotesCount: Int,
    val widgetSectionsCount: Int,
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty()
}

data class RestoreSummary(
    val insertedCount: Int,
    val skippedDuplicateCount: Int,
    val errors: List<String>
)

/**
 * Offline, merge-safe, versioned JSON Backup & Restore engine.
 * Security guarantee: NEVER exports PIN hashes, salts, or lock credentials.
 */
object BackupManager {

    const val CURRENT_BACKUP_VERSION = 2

    suspend fun exportToJson(db: LumaDatabase): String {
        val root = JSONObject()
        root.put("backupVersion", CURRENT_BACKUP_VERSION)
        root.put("app", "LUMA")
        root.put("exportedAtMillis", System.currentTimeMillis())

        root.put("categories", JSONArray().apply {
            db.categoryDao().getAll().forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name)
                    put("mainGroup", c.mainGroup)
                    put("iconKey", c.iconKey)
                    put("colorHex", c.colorHex)
                    put("plannedPointsPerHour", c.plannedPointsPerHour)
                    put("unplannedPointsPerHour", c.unplannedPointsPerHour)
                    put("isNegative", c.isNegative)
                    put("sortOrder", c.sortOrder)
                    put("isArchived", c.isArchived)
                    put("systemKey", c.systemKey ?: JSONObject.NULL)
                })
            }
        })

        root.put("calendarItems", JSONArray().apply {
            db.calendarItemDao().getAll().forEach { e ->
                put(JSONObject().apply {
                    put("itemType", e.itemType)
                    put("title", e.title)
                    put("notes", e.notes)
                    put("dateIso", e.dateIso)
                    put("startMinute", e.startMinute ?: JSONObject.NULL)
                    put("endMinute", e.endMinute ?: JSONObject.NULL)
                    put("location", e.location)
                    put("categoryNameSnapshot", e.categoryNameSnapshot)
                    put("categoryColorSnapshot", e.categoryColorSnapshot)
                    put("isPlanned", e.isPlanned)
                    put("isCompleted", e.isCompleted)
                    put("isDeadline", e.isDeadline)
                    put("isCollege", e.isCollege)
                    put("createdAtMillis", e.createdAtMillis)
                })
            }
        })

        root.put("freestyleLogs", JSONArray().apply {
            db.freestyleLogDao().getAll().forEach { f ->
                put(JSONObject().apply {
                    put("activityType", f.activityType)
                    put("title", f.title)
                    put("notes", f.notes)
                    put("dateIso", f.dateIso)
                    put("startMillis", f.startMillis)
                    put("endMillis", f.endMillis)
                    put("durationMinutes", f.durationMinutes)
                    put("categoryNameSnapshot", f.categoryNameSnapshot)
                    put("categoryColorSnapshot", f.categoryColorSnapshot)
                    put("pointsPerHourSnapshot", f.pointsPerHourSnapshot)
                })
            }
        })

        root.put("sleepLogs", JSONArray().apply {
            db.sleepLogDao().getAll().forEach { s ->
                put(JSONObject().apply {
                    put("dateIso", s.dateIso)
                    put("startMillis", s.startMillis)
                    put("endMillis", s.endMillis ?: JSONObject.NULL)
                    put("isOpen", s.isOpen)
                    put("durationMinutes", s.durationMinutes)
                    put("oversleepPenaltyApplied", s.oversleepPenaltyApplied)
                    put("notes", s.notes)
                })
            }
        })

        root.put("alarms", JSONArray().apply {
            db.alarmDao().getAll().forEach { a ->
                put(JSONObject().apply {
                    put("hour", a.hour)
                    put("minute", a.minute)
                    put("label", a.label)
                    put("enabled", a.enabled)
                    put("repeatDaysCsv", a.repeatDaysCsv)
                    put("soundMode", a.soundMode)
                    put("soundEnabled", a.soundEnabled)
                    put("vibrationEnabled", a.vibrationEnabled)
                    put("snoozeMinutes", a.snoozeMinutes)
                    put("graceMinutes", a.graceMinutes)
                })
            }
        })

        root.put("diaryEntries", JSONArray().apply {
            db.diaryDao().getAll().forEach { d ->
                put(JSONObject().apply {
                    put("dateIso", d.dateIso)
                    put("minuteOfDay", d.minuteOfDay)
                    put("title", d.title)
                    put("body", d.body)
                    put("mood", d.mood)
                    put("tagsCsv", d.tagsCsv)
                    put("category", d.category)
                    put("createdAtMillis", d.createdAtMillis)
                })
            }
        })

        root.put("reviews", JSONArray().apply {
            db.reviewDao().getAll().forEach { r ->
                put(JSONObject().apply {
                    put("title", r.title)
                    put("category", r.category)
                    put("customCategory", r.customCategory)
                    put("dateIso", r.dateIso)
                    put("ratingHalfSteps", r.ratingHalfSteps)
                    put("writtenReview", r.writtenReview)
                    put("goodThings", r.goodThings)
                    put("badThings", r.badThings)
                    put("tagsCsv", r.tagsCsv)
                    put("genre", r.genre)
                    put("keyTakeaways", r.keyTakeaways)
                    put("whatWasLearned", r.whatWasLearned)
                    put("needsRevision", r.needsRevision)
                    put("createdAtMillis", r.createdAtMillis)
                })
            }
        })

        root.put("series", JSONArray().apply {
            db.seriesDao().getAll().forEach { s ->
                put(JSONObject().apply {
                    put("title", s.title)
                    put("seasonCount", s.seasonCount)
                    put("episodeCount", s.episodeCount)
                    put("seasonEpisodeCountsCsv", s.seasonEpisodeCountsCsv)
                    put("description", s.description)
                    put("genre", s.genre)
                    put("releaseYear", s.releaseYear ?: JSONObject.NULL)
                })
            }
        })

        root.put("quotes", JSONArray().apply {
            db.quoteDao().getAll().filter { !it.isBuiltIn }.forEach { q ->
                put(JSONObject().apply {
                    put("text", q.text)
                    put("attribution", q.attribution)
                    put("isEnabled", q.isEnabled)
                })
            }
        })

        root.put("widgetSections", JSONArray().apply {
            db.widgetSectionDao().getAll().forEach { w ->
                put(JSONObject().apply {
                    put("title", w.title)
                    put("sourceType", w.sourceType)
                    put("colorHex", w.colorHex)
                    put("sortOrder", w.sortOrder)
                    put("enabled", w.enabled)
                    put("compactMode", w.compactMode)
                })
            }
        })

        return root.toString(2)
    }

    fun inspectBackup(jsonText: String): BackupIntegrityReport {
        return try {
            val root = JSONObject(jsonText)
            val version = root.optInt("backupVersion", -1)
            val errors = mutableListOf<String>()
            if (version !in 1..CURRENT_BACKUP_VERSION) {
                errors.add("Unsupported or missing backupVersion ($version).")
            }
            BackupIntegrityReport(
                formatVersion = version,
                exportedAtMillis = root.optLong("exportedAtMillis", 0L),
                categoriesCount = root.optJSONArray("categories")?.length() ?: 0,
                calendarItemsCount = root.optJSONArray("calendarItems")?.length() ?: 0,
                freestyleLogsCount = root.optJSONArray("freestyleLogs")?.length() ?: 0,
                sleepLogsCount = root.optJSONArray("sleepLogs")?.length() ?: 0,
                alarmsCount = root.optJSONArray("alarms")?.length() ?: 0,
                diaryEntriesCount = root.optJSONArray("diaryEntries")?.length() ?: 0,
                reviewsCount = root.optJSONArray("reviews")?.length() ?: 0,
                seriesCount = root.optJSONArray("series")?.length() ?: 0,
                quotesCount = root.optJSONArray("quotes")?.length() ?: 0,
                widgetSectionsCount = root.optJSONArray("widgetSections")?.length() ?: 0,
                errors = errors
            )
        } catch (e: Exception) {
            BackupIntegrityReport(
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                listOf("Corrupted backup file: ${e.localizedMessage ?: "Invalid JSON"}")
            )
        }
    }

    /**
     * Merge-safe restore: never deletes existing local records, skips duplicates cleanly.
     */
    suspend fun mergeRestoreFromJson(db: LumaDatabase, jsonText: String): RestoreSummary {
        val inspection = inspectBackup(jsonText)
        if (!inspection.isValid) {
            return RestoreSummary(0, 0, inspection.errors)
        }
        var inserted = 0
        var skipped = 0
        val errors = mutableListOf<String>()

        try {
            val root = JSONObject(jsonText)

            // Categories
            val existingCats = db.categoryDao().getAll().map { it.name.lowercase() }.toMutableSet()
            root.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) continue
                    if (existingCats.add(name.lowercase())) {
                        db.categoryDao().upsert(
                            CategoryEntity(
                                name = name,
                                mainGroup = o.optString("mainGroup", "SCHEDULE"),
                                iconKey = o.optString("iconKey", "category"),
                                colorHex = o.optString("colorHex", "#2D6A4F"),
                                plannedPointsPerHour = o.optDouble("plannedPointsPerHour", 30.0),
                                unplannedPointsPerHour = o.optDouble("unplannedPointsPerHour", 18.0),
                                isNegative = o.optBoolean("isNegative", false),
                                sortOrder = o.optInt("sortOrder", i),
                                isArchived = o.optBoolean("isArchived", false)
                            )
                        )
                        inserted++
                    } else skipped++
                }
            }

            // Calendar items
            val existingItems = db.calendarItemDao().getAll()
                .map { "${it.dateIso}|${it.title.lowercase()}|${it.startMinute}" }.toMutableSet()
            root.optJSONArray("calendarItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim()
                    val dateIso = o.optString("dateIso").trim()
                    if (title.isEmpty() || dateIso.isEmpty()) continue
                    val startMin = if (o.isNull("startMinute")) null else o.optInt("startMinute")
                    val endMin = if (o.isNull("endMinute")) null else o.optInt("endMinute")
                    val key = "$dateIso|${title.lowercase()}|$startMin"
                    if (existingItems.add(key)) {
                        db.calendarItemDao().upsert(
                            CalendarItemEntity(
                                itemType = o.optString("itemType", "TASK"),
                                title = title,
                                notes = o.optString("notes"),
                                dateIso = dateIso,
                                startMinute = startMin,
                                endMinute = endMin,
                                location = o.optString("location"),
                                categoryNameSnapshot = o.optString("categoryNameSnapshot", "Personal"),
                                categoryColorSnapshot = o.optString("categoryColorSnapshot", "#2D6A4F"),
                                isPlanned = o.optBoolean("isPlanned", true),
                                isCompleted = o.optBoolean("isCompleted", false),
                                isDeadline = o.optBoolean("isDeadline", false),
                                isCollege = o.optBoolean("isCollege", false)
                            )
                        )
                        inserted++
                    } else skipped++
                }
            }

            // Sleep logs
            val existingSleeps = db.sleepLogDao().getAll().map { "${it.dateIso}|${it.startMillis}" }.toMutableSet()
            root.optJSONArray("sleepLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = "${o.optString("dateIso")}|${o.optLong("startMillis")}"
                    if (existingSleeps.add(key)) {
                        db.sleepLogDao().upsert(
                            SleepLogEntity(
                                dateIso = o.optString("dateIso"),
                                startMillis = o.optLong("startMillis"),
                                endMillis = if (o.isNull("endMillis")) null else o.optLong("endMillis"),
                                isOpen = o.optBoolean("isOpen", false),
                                durationMinutes = o.optInt("durationMinutes", 0),
                                oversleepPenaltyApplied = o.optDouble("oversleepPenaltyApplied", 0.0),
                                notes = o.optString("notes")
                            )
                        )
                        inserted++
                    } else skipped++
                }
            }

            // Diary entries
            val existingDiaries = db.diaryDao().getAll()
                .map { "${it.dateIso}|${it.title.lowercase()}|${it.createdAtMillis}" }.toMutableSet()
            root.optJSONArray("diaryEntries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = "${o.optString("dateIso")}|${o.optString("title").lowercase()}|${o.optLong("createdAtMillis")}"
                    if (existingDiaries.add(key)) {
                        db.diaryDao().upsert(
                            DiaryEntryEntity(
                                dateIso = o.optString("dateIso"),
                                minuteOfDay = o.optInt("minuteOfDay", 720),
                                title = o.optString("title"),
                                body = o.optString("body"),
                                mood = o.optString("mood", "Calm"),
                                tagsCsv = o.optString("tagsCsv"),
                                category = o.optString("category", "Personal"),
                                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                            )
                        )
                        inserted++
                    } else skipped++
                }
            }

            // Reviews
            val existingReviews = db.reviewDao().getAll()
                .map { "${it.dateIso}|${it.title.lowercase()}|${it.category.lowercase()}" }.toMutableSet()
            root.optJSONArray("reviews")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = "${o.optString("dateIso")}|${o.optString("title").lowercase()}|${o.optString("category").lowercase()}"
                    if (existingReviews.add(key)) {
                        db.reviewDao().upsert(
                            ReviewEntity(
                                title = o.optString("title"),
                                category = o.optString("category", "Movies"),
                                customCategory = o.optString("customCategory"),
                                dateIso = o.optString("dateIso"),
                                ratingHalfSteps = o.optInt("ratingHalfSteps", 8),
                                writtenReview = o.optString("writtenReview"),
                                goodThings = o.optString("goodThings"),
                                badThings = o.optString("badThings"),
                                tagsCsv = o.optString("tagsCsv"),
                                genre = o.optString("genre"),
                                keyTakeaways = o.optString("keyTakeaways"),
                                whatWasLearned = o.optString("whatWasLearned"),
                                needsRevision = o.optBoolean("needsRevision", false)
                            )
                        )
                        inserted++
                    } else skipped++
                }
            }

            // Quotes
            val existingQuotes = db.quoteDao().getAll().map { it.text.lowercase() }.toMutableSet()
            root.optJSONArray("quotes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val text = o.optString("text").trim()
                    if (text.isNotEmpty() && existingQuotes.add(text.lowercase())) {
                        db.quoteDao().upsert(
                            QuoteEntity(
                                text = text,
                                attribution = o.optString("attribution"),
                                isBuiltIn = false,
                                isEnabled = o.optBoolean("isEnabled", true)
                            )
                        )
                        inserted++
                    } else skipped++
                }
            }
        } catch (e: Exception) {
            errors.add("Restore error: ${e.localizedMessage ?: "Unknown failure"}")
        }

        return RestoreSummary(inserted, skipped, errors)
    }
}
