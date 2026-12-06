package com.example.domain.importtool

import com.example.data.db.CalendarItemType
import org.json.JSONArray
import org.json.JSONObject

data class ParsedSubjectImport(
    val name: String,
    val code: String,
    val teacher: String,
    val room: String,
    val colorHex: String,
    val isDuplicate: Boolean = false
)

data class ParsedLectureImport(
    val subjectName: String,
    val dayOfWeek: Int,
    val lectureNumber: Int,
    val startMinute: Int,
    val endMinute: Int,
    val room: String,
    val building: String,
    val teacher: String,
    val isDuplicate: Boolean = false
)

data class ParsedAcademicEventImport(
    val title: String,
    val dateIso: String,
    val itemType: String,
    val categoryName: String,
    val notes: String
)

data class CollegeImportPreview(
    val semesterName: String?,
    val semesterNumber: Int?,
    val startDateIso: String?,
    val endDateIso: String?,
    val subjects: List<ParsedSubjectImport>,
    val lectures: List<ParsedLectureImport>,
    val events: List<ParsedAcademicEventImport>,
    val warnings: List<String>,
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty() && (subjects.isNotEmpty() || lectures.isNotEmpty() || events.isNotEmpty())
}

/**
 * Hardened parser & prompt generator for College AI Import Assistant.
 * Supports JSON, CSV, and pasted schedule tables without requiring network access.
 */
object CollegeImportParser {

    fun generateSchemaPrompt(): String = """
        Convert my college timetable and syllabus into strict JSON matching this LUMA schema:
        {
          "semester": { "name": "Fall 2026", "number": 5, "startDate": "2026-08-24", "endDate": "2026-12-18" },
          "subjects": [
            { "name": "Data Structures", "code": "CS201", "teacher": "Dr. Patel", "room": "Room 302", "color": "#2D6A4F" }
          ],
          "lectures": [
            { "subject": "Data Structures", "day": "Monday", "lectureNumber": 1, "start": "09:00", "end": "10:00", "room": "302", "building": "Science Hall" }
          ],
          "events": [
            { "title": "Midterm Exam", "date": "2026-10-15", "type": "SCHEDULE", "category": "College Exams", "notes": "Chapters 1-5" }
          ]
        }
        Return valid JSON only. Use 24-hour HH:mm times and YYYY-MM-DD dates.
    """.trimIndent()

    fun parse(
        rawInput: String,
        existingSubjectNames: Set<String>,
        existingLectureKeys: Set<String>
    ): CollegeImportPreview {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return CollegeImportPreview(null, null, null, null, emptyList(), emptyList(), emptyList(), emptyList(), listOf("Input is empty."))
        }
        // Strip markdown code fences if user pasted from an external AI chat
        val cleaned = trimmed
            .removePrefix("```json").removePrefix("```JSON").removePrefix("```")
            .removeSuffix("```").trim()

        return if (cleaned.startsWith("{") || cleaned.startsWith("[")) {
            parseJson(cleaned, existingSubjectNames, existingLectureKeys)
        } else {
            parseCsvOrTable(cleaned, existingSubjectNames, existingLectureKeys)
        }
    }

    private fun parseJson(
        jsonText: String,
        existingSubjectNames: Set<String>,
        existingLectureKeys: Set<String>
    ): CollegeImportPreview {
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val subjects = mutableListOf<ParsedSubjectImport>()
        val lectures = mutableListOf<ParsedLectureImport>()
        val events = mutableListOf<ParsedAcademicEventImport>()

        return try {
            val root = JSONObject(jsonText)
            val semObj = root.optJSONObject("semester")
            val semName = semObj?.optString("name")?.takeIf { it.isNotBlank() }
            val semNum = semObj?.optInt("number", 0)?.takeIf { it > 0 }
            val startDate = semObj?.optString("startDate")?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
            val endDate = semObj?.optString("endDate")?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }

            val subArr = root.optJSONArray("subjects") ?: JSONArray()
            val seenSubNames = existingSubjectNames.map { it.lowercase() }.toMutableSet()
            for (i in 0 until subArr.length()) {
                val o = subArr.optJSONObject(i) ?: continue
                val name = o.optString("name").trim()
                if (name.isEmpty()) {
                    warnings.add("Subject row ${i + 1} skipped: missing name.")
                    continue
                }
                val dup = !seenSubNames.add(name.lowercase())
                subjects.add(
                    ParsedSubjectImport(
                        name = name,
                        code = o.optString("code").trim(),
                        teacher = o.optString("teacher").trim(),
                        room = o.optString("room").trim(),
                        colorHex = o.optString("color", "#3B6998").ifBlank { "#3B6998" },
                        isDuplicate = dup
                    )
                )
            }

            val lecArr = root.optJSONArray("lectures") ?: JSONArray()
            val seenLecKeys = existingLectureKeys.toMutableSet()
            for (i in 0 until lecArr.length()) {
                val o = lecArr.optJSONObject(i) ?: continue
                val sub = o.optString("subject").trim()
                val day = parseDayOfWeek(o.optString("day", o.optInt("dayOfWeek", 0).toString()))
                val startMin = parseMinute(o.optString("start"))
                val endMin = parseMinute(o.optString("end"))
                if (sub.isEmpty() || day == null || startMin == null || endMin == null || endMin <= startMin) {
                    warnings.add("Lecture row ${i + 1} skipped: invalid subject, day, or time range.")
                    continue
                }
                val key = "${sub.lowercase()}|$day|$startMin"
                val dup = !seenLecKeys.add(key)
                lectures.add(
                    ParsedLectureImport(
                        subjectName = sub,
                        dayOfWeek = day,
                        lectureNumber = o.optInt("lectureNumber", i + 1).coerceAtLeast(1),
                        startMinute = startMin,
                        endMinute = endMin,
                        room = o.optString("room").trim(),
                        building = o.optString("building").trim(),
                        teacher = o.optString("teacher").trim(),
                        isDuplicate = dup
                    )
                )
            }

            val evArr = root.optJSONArray("events") ?: JSONArray()
            for (i in 0 until evArr.length()) {
                val o = evArr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                val dateIso = o.optString("date").trim()
                if (title.isEmpty() || !dateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    warnings.add("Event row ${i + 1} skipped: invalid title or YYYY-MM-DD date.")
                    continue
                }
                val type = o.optString("type", CalendarItemType.SCHEDULE).uppercase()
                    .takeIf { it in setOf(CalendarItemType.EVENT, CalendarItemType.SCHEDULE, CalendarItemType.TASK, CalendarItemType.REMINDER) }
                    ?: CalendarItemType.SCHEDULE
                events.add(
                    ParsedAcademicEventImport(
                        title = title,
                        dateIso = dateIso,
                        itemType = type,
                        categoryName = o.optString("category", "College Exams").ifBlank { "College Exams" },
                        notes = o.optString("notes").trim()
                    )
                )
            }

            CollegeImportPreview(semName, semNum, startDate, endDate, subjects, lectures, events, warnings, errors)
        } catch (e: Exception) {
            errors.add("Malformed JSON: ${e.localizedMessage ?: "Unable to parse structure."}")
            CollegeImportPreview(null, null, null, null, emptyList(), emptyList(), emptyList(), warnings, errors)
        }
    }

    private fun parseCsvOrTable(
        text: String,
        existingSubjectNames: Set<String>,
        existingLectureKeys: Set<String>
    ): CollegeImportPreview {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val warnings = mutableListOf<String>()
        val subjects = mutableListOf<ParsedSubjectImport>()
        val lectures = mutableListOf<ParsedLectureImport>()
        val seenSubs = existingSubjectNames.map { it.lowercase() }.toMutableSet()
        val seenLecs = existingLectureKeys.toMutableSet()

        for ((index, line) in lines.withIndex()) {
            val cols = line.split(Regex("[,|\t]+")).map { it.trim() }
            if (cols.size < 4) continue
            // Skip header row
            if (index == 0 && cols[0].equals("subject", ignoreCase = true)) continue
            val subName = cols[0]
            val day = parseDayOfWeek(cols[1])
            val startMin = parseMinute(cols[2])
            val endMin = parseMinute(cols[3])
            val room = cols.getOrNull(4).orEmpty()
            val teacher = cols.getOrNull(5).orEmpty()
            if (subName.isEmpty() || day == null || startMin == null || endMin == null || endMin <= startMin) {
                warnings.add("Line ${index + 1} skipped: expected Subject, Day, Start(HH:mm), End(HH:mm).")
                continue
            }
            if (seenSubs.add(subName.lowercase())) {
                subjects.add(ParsedSubjectImport(subName, "", teacher, room, "#3B6998", false))
            }
            val key = "${subName.lowercase()}|$day|$startMin"
            val dup = !seenLecs.add(key)
            lectures.add(
                ParsedLectureImport(
                    subjectName = subName,
                    dayOfWeek = day,
                    lectureNumber = lectures.size + 1,
                    startMinute = startMin,
                    endMinute = endMin,
                    room = room,
                    building = "",
                    teacher = teacher,
                    isDuplicate = dup
                )
            )
        }
        val errors = if (subjects.isEmpty() && lectures.isEmpty()) {
            listOf("Could not detect valid CSV/table rows. Format: Subject, Monday, 09:00, 10:00, Room, Teacher")
        } else emptyList()
        return CollegeImportPreview(null, null, null, null, subjects, lectures, emptyList(), warnings, errors)
    }

    private fun parseDayOfWeek(raw: String): Int? {
        val clean = raw.trim().lowercase()
        clean.toIntOrNull()?.let { if (it in 1..7) return it }
        return when {
            clean.startsWith("mon") -> 1
            clean.startsWith("tue") -> 2
            clean.startsWith("wed") -> 3
            clean.startsWith("thu") -> 4
            clean.startsWith("fri") -> 5
            clean.startsWith("sat") -> 6
            clean.startsWith("sun") -> 7
            else -> null
        }
    }

    private fun parseMinute(raw: String): Int? {
        val trimmed = raw.trim().uppercase()
        val isPm = trimmed.endsWith("PM")
        val isAm = trimmed.endsWith("AM")
        val timePart = trimmed.removeSuffix("AM").removeSuffix("PM").trim()
        val parts = timePart.split(":")
        if (parts.size != 2) return null
        var h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (m !in 0..59) return null
        if (isPm && h in 1..11) h += 12
        if (isAm && h == 12) h = 0
        if (h !in 0..23) return null
        return h * 60 + m
    }
}
