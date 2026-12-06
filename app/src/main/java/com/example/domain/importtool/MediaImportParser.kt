package com.example.domain.importtool

import kotlin.math.roundToInt

data class ParsedMovieImport(
    val title: String,
    val genre: String = "",
    val releaseYear: Int? = null,
    val ratingHalfSteps: Int = 8, // 0..10 => 0.0..5.0
    val dateIso: String? = null,
    val writtenReview: String = "",
    val goodThings: String = "",
    val badThings: String = "",
    val isDuplicate: Boolean = false
)

data class ParsedEpisodeReviewImport(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val ratingHalfSteps: Int = 8,
    val dateIso: String? = null,
    val writtenReview: String = "",
    val goodThings: String = "",
    val badThings: String = "",
    val isDuplicate: Boolean = false
)

data class ParsedSeriesImport(
    val title: String,
    val seasonCount: Int = 1,
    val episodeCount: Int = 10,
    val genre: String = "",
    val releaseYear: Int? = null,
    val description: String = "",
    val overallRatingHalfSteps: Int? = null,
    val dateIso: String? = null,
    val writtenReview: String = "",
    val goodThings: String = "",
    val badThings: String = "",
    val isDuplicateSeries: Boolean = false,
    val isDuplicateOverallReview: Boolean = false,
    val episodeReviews: List<ParsedEpisodeReviewImport> = emptyList()
)

data class MediaImportPreview(
    val movies: List<ParsedMovieImport>,
    val series: List<ParsedSeriesImport>,
    val warnings: List<String>,
    val errors: List<String>
) {
    val newMovieCount: Int get() = movies.count { !it.isDuplicate }
    val duplicateMovieCount: Int get() = movies.count { it.isDuplicate }
    val newSeriesShelfCount: Int get() = series.count { !it.isDuplicateSeries }
    val newSeriesOverallReviewCount: Int get() = series.count {
        !it.isDuplicateOverallReview && (it.overallRatingHalfSteps != null || it.writtenReview.isNotBlank() || it.goodThings.isNotBlank() || it.badThings.isNotBlank())
    }
    val newEpisodeReviewCount: Int get() = series.sumOf { s -> s.episodeReviews.count { !it.isDuplicate } }
    val totalNewReviewCount: Int get() = newMovieCount + newSeriesOverallReviewCount + newEpisodeReviewCount
    val totalSkippedDuplicates: Int get() = duplicateMovieCount +
        series.count { it.isDuplicateSeries } +
        series.sumOf { s -> s.episodeReviews.count { it.isDuplicate } }
    val isValid: Boolean get() = errors.isEmpty() && (newMovieCount > 0 || newSeriesShelfCount > 0 || newSeriesOverallReviewCount > 0 || newEpisodeReviewCount > 0)
}

/**
 * Dedicated offline parser & AI prompt generator strictly for LUMA Journal Movies & Series.
 * Supports bulk insertion of multiple movies, multiple series (with shelf metadata),
 * overall series reviews, and individual episode reviews.
 */
object MediaImportParser {

    /**
     * Tailored prompt for external AI tools to produce strict, bulk-importable JSON
     * specifically for LUMA's Movies & Series library.
     */
    fun generateMoviesAndSeriesPrompt(focusCategory: String = "Movies"): String {
        val focusNote = if (focusCategory.equals("Series", ignoreCase = true)) {
            "Include all my TV series, anime, or mini-series (with seasons, episodes, overall reviews, and optional episodeReviews), plus any movies if mentioned."
        } else {
            "Include all my movies and any TV/web series I list below."
        }
        return """
Convert my list of Movies and Series into strict JSON for bulk import into LUMA.
$focusNote
ONLY include Movies and Series (do NOT include books, exams, lectures, or other categories).

Return ONLY valid JSON matching this exact structure (bulk arrays supported — add as many movies and series as needed):
{
  "movies": [
    {
      "title": "Interstellar",
      "genre": "Sci-Fi, Drama",
      "releaseYear": 2014,
      "rating": 4.5,
      "date": "2026-04-10",
      "review": "Emotional score and breathtaking visuals.",
      "good": "Hans Zimmer soundtrack, Docking scene",
      "bad": "Slightly long third act"
    }
  ],
  "series": [
    {
      "title": "Dark",
      "seasons": 3,
      "episodes": 26,
      "genre": "Sci-Fi, Mystery",
      "releaseYear": 2017,
      "rating": 5.0,
      "date": "2026-04-12",
      "review": "Tightly plotted time-travel thriller with zero loose ends.",
      "good": "Casting, atmosphere, puzzle-box writing",
      "bad": "Needs focus to track family trees",
      "episodeReviews": [
        {
          "season": 1,
          "episode": 1,
          "title": "Secrets",
          "rating": 4.5,
          "review": "Eerie opening that immediately hooks you."
        }
      ]
    }
  ]
}

Rules:
- Ratings must be numbers from 0.0 to 5.0 in 0.5 steps (e.g., 3.5, 4.0, 4.5, 5.0).
- Dates are optional; when provided use YYYY-MM-DD format.
- Omit empty arrays or leave them as [] if I only gave movies or only gave series.
- Output raw JSON only with no extra commentary.
        """.trimIndent()
    }

    fun reviewDedupKey(category: String, title: String, season: Int? = null, episode: Int? = null): String {
        val cat = category.trim().lowercase()
        val t = title.trim().lowercase()
        return if (season != null && episode != null) "$cat|$t|s${season}e${episode}" else "$cat|$t"
    }

    fun parse(
        rawInput: String,
        existingSeriesTitles: Set<String> = emptySet(),
        existingReviewKeys: Set<String> = emptySet()
    ): MediaImportPreview {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return MediaImportPreview(emptyList(), emptyList(), emptyList(), listOf("Paste JSON or pick a JSON file first."))
        }

        val cleaned = extractJsonPayload(trimmed)
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val movies = mutableListOf<ParsedMovieImport>()
        val seriesList = mutableListOf<ParsedSeriesImport>()

        val seenSeriesTitles = existingSeriesTitles.map { it.trim().lowercase() }.toMutableSet()
        val seenReviewKeys = existingReviewKeys.map { it.trim().lowercase() }.toMutableSet()

        try {
            if (!cleaned.startsWith("{") && !cleaned.startsWith("[")) {
                errors.add("Input must be valid JSON starting with { or [. Copy the LUMA Movies & Series prompt to generate it.")
            } else {
                val parsed = SimpleJsonReader(cleaned).parseRoot()
                when (parsed) {
                    is Map<*, *> -> {
                        val moviesArr = parsed["movies"] as? List<*>
                        val seriesArr = parsed["series"] as? List<*>
                        val itemsArr = (parsed["items"] ?: parsed["reviews"]) as? List<*>

                        if (moviesArr == null && seriesArr == null && itemsArr == null) {
                            if (parsed.containsKey("title")) {
                                parseFlatItem(parsed, 0, movies, seriesList, seenSeriesTitles, seenReviewKeys, warnings)
                            } else {
                                errors.add("JSON object must contain \"movies\" and/or \"series\" arrays.")
                            }
                        } else {
                            moviesArr?.forEachIndexed { i, entry ->
                                val obj = entry as? Map<*, *> ?: return@forEachIndexed
                                parseMovieObject(obj, i, movies, seenReviewKeys, warnings)
                            }
                            seriesArr?.forEachIndexed { i, entry ->
                                val obj = entry as? Map<*, *> ?: return@forEachIndexed
                                parseSeriesObject(obj, i, seriesList, seenSeriesTitles, seenReviewKeys, warnings)
                            }
                            itemsArr?.forEachIndexed { i, entry ->
                                val obj = entry as? Map<*, *> ?: return@forEachIndexed
                                parseFlatItem(obj, i, movies, seriesList, seenSeriesTitles, seenReviewKeys, warnings)
                            }
                        }
                    }

                    is List<*> -> {
                        parsed.forEachIndexed { i, entry ->
                            val obj = entry as? Map<*, *> ?: return@forEachIndexed
                            parseFlatItem(obj, i, movies, seriesList, seenSeriesTitles, seenReviewKeys, warnings)
                        }
                    }

                    else -> {
                        errors.add("Expected a JSON object or JSON array for Movies & Series import.")
                    }
                }
            }
        } catch (e: Exception) {
            errors.add("Invalid JSON format: ${e.localizedMessage ?: "unable to parse"}")
        }

        if (errors.isEmpty() && movies.isEmpty() && seriesList.isEmpty()) {
            errors.add("No valid Movie or Series items found. Only Movies and Series are supported here.")
        }

        return MediaImportPreview(movies, seriesList, warnings, errors)
    }

    private fun parseMovieObject(
        o: Map<*, *>,
        index: Int,
        out: MutableList<ParsedMovieImport>,
        seenReviewKeys: MutableSet<String>,
        warnings: MutableList<String>
    ) {
        val title = optString(o, "title")
        if (title.isEmpty()) {
            warnings.add("Movie #${index + 1} skipped: missing title.")
            return
        }
        val key = reviewDedupKey("Movies", title)
        val isDup = !seenReviewKeys.add(key)
        out.add(
            ParsedMovieImport(
                title = title,
                genre = optString(o, "genre"),
                releaseYear = parseOptionalYear(o),
                ratingHalfSteps = parseRatingHalfSteps(o, defaultHalfSteps = 8),
                dateIso = parseOptionalDate(o),
                writtenReview = firstNonBlank(o, "review", "writtenReview", "notes"),
                goodThings = firstNonBlank(o, "good", "goodThings", "pros"),
                badThings = firstNonBlank(o, "bad", "badThings", "cons"),
                isDuplicate = isDup
            )
        )
    }

    private fun parseSeriesObject(
        o: Map<*, *>,
        index: Int,
        out: MutableList<ParsedSeriesImport>,
        seenSeriesTitles: MutableSet<String>,
        seenReviewKeys: MutableSet<String>,
        warnings: MutableList<String>
    ) {
        val title = optString(o, "title")
        if (title.isEmpty()) {
            warnings.add("Series #${index + 1} skipped: missing title.")
            return
        }
        val seasons = (optInt(o, "seasons") ?: optInt(o, "seasonCount") ?: 1).coerceAtLeast(1)
        val episodes = (optInt(o, "episodes") ?: optInt(o, "episodeCount") ?: 10).coerceAtLeast(1)
        val genre = optString(o, "genre")
        val year = parseOptionalYear(o)
        val desc = optString(o, "description")
        val written = firstNonBlank(o, "review", "writtenReview", "notes")
        val good = firstNonBlank(o, "good", "goodThings", "pros")
        val bad = firstNonBlank(o, "bad", "badThings", "cons")
        val overallRating = if (o["rating"] != null) parseRatingHalfSteps(o, 8) else null

        val isDupSeries = !seenSeriesTitles.add(title.lowercase())
        val overallKey = reviewDedupKey("Series", title)
        val wantsOverallReview = overallRating != null || written.isNotBlank() || good.isNotBlank() || bad.isNotBlank()
        val isDupOverall = if (wantsOverallReview) !seenReviewKeys.add(overallKey) else false

        val epReviews = mutableListOf<ParsedEpisodeReviewImport>()
        val epArr = (o["episodeReviews"] ?: o["episodesList"]) as? List<*>
        epArr?.forEachIndexed { j, rawEp ->
            val epObj = rawEp as? Map<*, *> ?: return@forEachIndexed
            val sNum = (optInt(epObj, "season") ?: optInt(epObj, "seasonNumber") ?: 1).coerceAtLeast(1)
            val eNum = (optInt(epObj, "episode") ?: optInt(epObj, "episodeNumber") ?: (j + 1)).coerceAtLeast(1)
            val epTitle = optString(epObj, "title").ifBlank { "$title S${sNum}E${eNum}" }
            val epKey = reviewDedupKey("Series", epTitle, sNum, eNum)
            val epDup = !seenReviewKeys.add(epKey)
            epReviews.add(
                ParsedEpisodeReviewImport(
                    seasonNumber = sNum,
                    episodeNumber = eNum,
                    title = epTitle,
                    ratingHalfSteps = parseRatingHalfSteps(epObj, 8),
                    dateIso = parseOptionalDate(epObj) ?: parseOptionalDate(o),
                    writtenReview = firstNonBlank(epObj, "review", "writtenReview", "notes"),
                    goodThings = firstNonBlank(epObj, "good", "goodThings", "pros"),
                    badThings = firstNonBlank(epObj, "bad", "badThings", "cons"),
                    isDuplicate = epDup
                )
            )
        }

        out.add(
            ParsedSeriesImport(
                title = title,
                seasonCount = seasons,
                episodeCount = episodes,
                genre = genre,
                releaseYear = year,
                description = desc,
                overallRatingHalfSteps = overallRating,
                dateIso = parseOptionalDate(o),
                writtenReview = written,
                goodThings = good,
                badThings = bad,
                isDuplicateSeries = isDupSeries,
                isDuplicateOverallReview = isDupOverall,
                episodeReviews = epReviews
            )
        )
    }

    private fun parseFlatItem(
        o: Map<*, *>,
        index: Int,
        movies: MutableList<ParsedMovieImport>,
        seriesList: MutableList<ParsedSeriesImport>,
        seenSeriesTitles: MutableSet<String>,
        seenReviewKeys: MutableSet<String>,
        warnings: MutableList<String>
    ) {
        val rawCat = firstNonBlank(o, "category", "type", "mediaType").lowercase()
        val looksLikeSeries = rawCat in setOf("series", "tv", "tv show", "show", "anime", "web series", "miniseries", "mini-series") ||
            o.containsKey("seasons") || o.containsKey("seasonCount") || o.containsKey("episodeReviews")
        val looksLikeMovie = rawCat.isEmpty() || rawCat in setOf("movie", "movies", "film", "films")

        when {
            looksLikeSeries -> parseSeriesObject(o, index, seriesList, seenSeriesTitles, seenReviewKeys, warnings)
            looksLikeMovie -> parseMovieObject(o, index, movies, seenReviewKeys, warnings)
            else -> {
                val title = optString(o, "title").ifBlank { "#${index + 1}" }
                warnings.add("Skipped \"$title\" (category \"$rawCat\"): AI Media Import is strictly for Movies & Series.")
            }
        }
    }

    private fun extractJsonPayload(raw: String): String {
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)\\s*```")
        val match = fenceRegex.find(raw)
        if (match != null) return match.groupValues[1].trim()
        val firstBrace = raw.indexOf('{')
        val firstBracket = raw.indexOf('[')
        val start = listOf(firstBrace, firstBracket).filter { it >= 0 }.minOrNull() ?: return raw
        val end = if (raw[start] == '{') raw.lastIndexOf('}') else raw.lastIndexOf(']')
        return if (end > start) raw.substring(start, end + 1).trim() else raw
    }

    private fun parseRatingHalfSteps(o: Map<*, *>, defaultHalfSteps: Int): Int {
        val raw = optDouble(o, "rating") ?: return defaultHalfSteps
        if (raw.isNaN()) return defaultHalfSteps
        val normalizedFive = if (raw > 5.0 && raw <= 10.0) raw / 2.0 else raw
        return (normalizedFive * 2.0).roundToInt().coerceIn(0, 10)
    }

    private fun parseOptionalYear(o: Map<*, *>): Int? {
        val yr = optInt(o, "releaseYear") ?: optInt(o, "year") ?: return null
        return yr.takeIf { it in 1888..2100 }
    }

    private fun parseOptionalDate(o: Map<*, *>): String? {
        val d = firstNonBlank(o, "date", "dateIso")
        return d.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
    }

    private fun optString(o: Map<*, *>, key: String): String {
        val v = o[key] ?: return ""
        val s = v.toString().trim()
        return if (s.equals("null", ignoreCase = true)) "" else s
    }

    private fun optDouble(o: Map<*, *>, key: String): Double? = when (val v = o[key]) {
        is Number -> v.toDouble()
        is String -> v.trim().toDoubleOrNull()
        else -> null
    }

    private fun optInt(o: Map<*, *>, key: String): Int? = when (val v = o[key]) {
        is Number -> v.toInt()
        is String -> v.trim().toIntOrNull()
        else -> null
    }

    private fun firstNonBlank(o: Map<*, *>, vararg keys: String): String {
        for (k in keys) {
            val v = optString(o, k)
            if (v.isNotEmpty()) return v
        }
        return ""
    }

    /**
     * Lightweight, zero-dependency RFC 8259 JSON parser (with trailing-comma tolerance)
     * that works identically on Android runtime and pure JVM unit tests.
     */
    private class SimpleJsonReader(private val src: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            skipWhitespace()
            val v = parseValue()
            skipWhitespace()
            if (pos < src.length) throw IllegalArgumentException("Unexpected trailing character '${src[pos]}' at index $pos")
            return v
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '${src[pos]}' at index $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                if (pos < src.length && src[pos] == '}') { // tolerate trailing comma
                    pos++
                    return map
                }
                if (src[pos] != '"') throw IllegalArgumentException("Expected string key at index $pos")
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') throw IllegalArgumentException("Expected ':' after key \"$key\"")
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    continue
                }
                if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                }
                throw IllegalArgumentException("Expected ',' or '}' at index $pos")
            }
            throw IllegalArgumentException("Unterminated JSON object")
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                skipWhitespace()
                if (pos < src.length && src[pos] == ']') { // tolerate trailing comma
                    pos++
                    return list
                }
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    continue
                }
                if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                }
                throw IllegalArgumentException("Expected ',' or ']' at index $pos")
            }
            throw IllegalArgumentException("Unterminated JSON array")
        }

        private fun parseString(): String {
            pos++ // opening '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string literal")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            }
        }

        private fun expectLiteral(lit: String) {
            if (!src.regionMatches(pos, lit, 0, lit.length)) {
                throw IllegalArgumentException("Expected '$lit' at index $pos")
            }
            pos += lit.length
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos] <= ' ') pos++
        }
    }
}
