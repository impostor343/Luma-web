package com.example.ui.screens.journal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.locale.LumaLocaleManager
import com.example.core.time.LumaTimeEngine
import com.example.data.db.DiaryEntryEntity
import com.example.data.db.ReviewEntity
import com.example.data.db.SeriesEntity
import com.example.platform.ads.AdPlacement
import com.example.platform.ads.LumaResponsibleAdSlot
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaSegmentedControl
import com.example.ui.components.LumaTonalButton
import com.example.ui.screens.lock.PinUnlockScreen
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaViolet
import com.example.ui.viewmodel.LumaViewModel
import kotlin.math.roundToInt

private val REVIEW_CATEGORIES = listOf(
    "All", "Movies", "Series", "Books", "Exams", "Lectures", "Study Topics", "Projects", "Others"
)
private val EDITABLE_REVIEW_CATEGORIES = REVIEW_CATEGORIES.drop(1)
private val STUDY_REVIEW_CATEGORIES = setOf("Exams", "Lectures", "Study Topics")

@Composable
fun JournalScreen(
    viewModel: LumaViewModel,
    initialSubTab: Int = 0,
    prefillReviewTitle: String? = null,
    prefillReviewCategory: String? = null,
    onConsumePrefill: () -> Unit = {}
) {
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val diaryEntries by viewModel.diaryEntries.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val seriesList by viewModel.seriesList.collectAsStateWithLifecycle()
    val journalUnlocked by viewModel.journalUnlocked.collectAsStateWithLifecycle()

    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)

    val diaryEnabled = settings.diaryModuleEnabled
    val reviewsEnabled = settings.reviewsModuleEnabled
    val bothEnabled = diaryEnabled && reviewsEnabled

    var rawSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 1)) }
    val subTab = when {
        bothEnabled -> rawSubTab
        diaryEnabled -> 0
        else -> 1
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedReviewCategory by remember { mutableStateOf("All") }
    var expandedDiaryId by remember { mutableStateOf<Long?>(null) }

    var editingDiary by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var showDiaryDialog by remember { mutableStateOf(false) }

    var editingReview by remember { mutableStateOf<ReviewEntity?>(null) }
    var dialogPrefillTitle by remember { mutableStateOf<String?>(null) }
    var dialogPrefillCategory by remember { mutableStateOf<String?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showSeriesDialog by remember { mutableStateOf(false) }
    var showMediaImportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(prefillReviewTitle, prefillReviewCategory) {
        if (prefillReviewTitle != null) {
            if (reviewsEnabled) {
                rawSubTab = 1
                val normalizedCat = prefillReviewCategory?.takeIf { it in EDITABLE_REVIEW_CATEGORIES } ?: "Movies"
                selectedReviewCategory = normalizedCat
                editingReview = null
                dialogPrefillTitle = prefillReviewTitle
                dialogPrefillCategory = normalizedCat
                showReviewDialog = true
            }
            onConsumePrefill()
        }
    }

    val isCurrentTabLocked = settings.journalLockEnabled && !journalUnlocked &&
        (subTab == 0 || settings.journalLockIncludeReviews)

    val searchPlaceholder = if (subTab == 0) {
        "Search diary entries…"
    } else {
        when (selectedReviewCategory) {
            "Movies" -> "Search movies…"
            "Series" -> "Search series or episodes…"
            "Books" -> "Search books…"
            "All" -> "Search all reviews…"
            else -> "Search ${selectedReviewCategory.lowercase()}…"
        }
    }

    Scaffold(
        floatingActionButton = {
            if (!isCurrentTabLocked) {
                FloatingActionButton(
                    onClick = {
                        if (subTab == 0) {
                            editingDiary = null
                            showDiaryDialog = true
                        } else {
                            editingReview = null
                            dialogPrefillTitle = null
                            dialogPrefillCategory = selectedReviewCategory.takeUnless { it == "All" } ?: "Movies"
                            showReviewDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("journal_add_fab")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = if (subTab == 0) "Add diary entry" else "Add review"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        bothEnabled -> stringResource(R.string.nav_journal)
                        diaryEnabled -> stringResource(R.string.journal_tab_diary)
                        else -> stringResource(R.string.journal_tab_reviews)
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
                if (settings.journalLockEnabled && journalUnlocked) {
                    LumaTonalButton(
                        text = "Lock",
                        icon = Icons.Outlined.Lock,
                        onClick = { viewModel.lockJournalNow() }
                    )
                }
            }

            if (bothEnabled) {
                Spacer(Modifier.height(10.dp))
                LumaSegmentedControl(
                    options = listOf(
                        stringResource(R.string.journal_tab_diary),
                        stringResource(R.string.journal_tab_reviews)
                    ),
                    selectedIndex = subTab,
                    onSelect = { rawSubTab = it }
                )
            }
            Spacer(Modifier.height(12.dp))

            if (isCurrentTabLocked) {
                PinUnlockScreen(
                    title = "Private Journal Locked",
                    subtitle = "Enter your Journal PIN to view private entries. Locked content is hidden from widgets and notifications.",
                    lockoutUntilMillis = settings.journalLockLockoutUntilMillis,
                    onVerifyPin = { viewModel.verifyJournalPin(it) }
                )
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                if (subTab == 0) {
                    // DIARY SUB-TAB (Zero ads ever inside Private Diary)
                    val filteredDiary = remember(diaryEntries, searchQuery) {
                        if (searchQuery.isBlank()) diaryEntries
                        else diaryEntries.filter {
                            it.title.contains(searchQuery, true) ||
                                it.body.contains(searchQuery, true) ||
                                it.tagsCsv.contains(searchQuery, true)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        if (filteredDiary.isEmpty()) {
                            item {
                                LumaEmptyState(
                                    icon = Icons.Outlined.Book,
                                    title = if (searchQuery.isBlank()) "Your private diary is quiet" else "No matching diary entries",
                                    subtitle = if (searchQuery.isBlank()) {
                                        "Entries stay strictly local on your device and never appear in widgets or notifications."
                                    } else {
                                        "Try a different keyword or clear your search filter."
                                    },
                                    actionLabel = if (searchQuery.isBlank()) "Write Entry" else null,
                                    onAction = if (searchQuery.isBlank()) {
                                        { editingDiary = null; showDiaryDialog = true }
                                    } else null
                                )
                            }
                        } else {
                            items(filteredDiary, key = { it.id }) { entry ->
                                val expanded = expandedDiaryId == entry.id
                                LumaCard(onClick = { expandedDiaryId = if (expanded) null else entry.id }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                LumaTimeEngine.formatDisplayDate(entry.dateIso, settings.manualTimeZoneId, locale),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                entry.title.ifBlank { "Untitled Entry" },
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        LumaPillBadge(entry.mood, LumaViolet)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = entry.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    AnimatedVisibility(visible = expanded) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${entry.category}" + if (entry.tagsCsv.isNotBlank()) " • ${entry.tagsCsv}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row {
                                                TextButton(onClick = { editingDiary = entry; showDiaryDialog = true }) { Text("Edit") }
                                                IconButton(onClick = { viewModel.deleteDiary(entry.id) }) {
                                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete diary entry")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // REVIEWS SUB-TAB
                    val isMoviesSection = selectedReviewCategory == "Movies"
                    val isSeriesSection = selectedReviewCategory == "Series"
                    val showAiMediaImport = isMoviesSection || isSeriesSection

                    val filteredReviews = remember(reviews, searchQuery, selectedReviewCategory) {
                        reviews.filter { r ->
                            (selectedReviewCategory == "All" || r.category.equals(selectedReviewCategory, true)) &&
                                (searchQuery.isBlank() || r.title.contains(searchQuery, true) || r.writtenReview.contains(searchQuery, true) || r.genre.contains(searchQuery, true))
                        }
                    }

                    val filteredSeriesShelf = remember(seriesList, searchQuery, isSeriesSection) {
                        if (!isSeriesSection) emptyList()
                        else if (searchQuery.isBlank()) seriesList
                        else seriesList.filter {
                            it.title.contains(searchQuery, true) || it.genre.contains(searchQuery, true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(REVIEW_CATEGORIES) { cat ->
                                    FilterChip(
                                        selected = selectedReviewCategory == cat,
                                        onClick = { selectedReviewCategory = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("review_cat_${cat.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                        }

                        // Contextual actions:
                        // - "Add Series" strictly ONLY in Series section
                        // - "AI Import (Bulk)" strictly ONLY in Movies & Series sections
                        if (isSeriesSection || showAiMediaImport) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isSeriesSection) {
                                        LumaTonalButton(
                                            text = "Add Series",
                                            icon = Icons.Outlined.Tv,
                                            onClick = { showSeriesDialog = true },
                                            tag = "journal_add_series_btn"
                                        )
                                    }
                                    if (showAiMediaImport) {
                                        LumaSecondaryButton(
                                            text = "AI Import (Bulk)",
                                            icon = Icons.Outlined.UploadFile,
                                            onClick = { showMediaImportDialog = true },
                                            tag = "journal_ai_media_import_btn"
                                        )
                                    }
                                }
                            }
                        }

                        // Series Shelf strictly ONLY inside the Series section
                        if (isSeriesSection && filteredSeriesShelf.isNotEmpty()) {
                            item {
                                Text("Series Shelf (${filteredSeriesShelf.size})", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(filteredSeriesShelf, key = { it.id }) { s ->
                                        val linkedCount = reviews.count { it.seriesId == s.id }
                                        LumaCard(
                                            modifier = Modifier.width(210.dp),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        s.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        "${s.seasonCount} Seasons • ${s.episodeCount} Eps",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { viewModel.deleteSeries(s.id) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Delete,
                                                        contentDescription = "Delete series ${s.title}",
                                                        modifier = Modifier.size(18.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (s.genre.isNotBlank()) {
                                                Text(
                                                    s.genre,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                "$linkedCount review(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredReviews.isEmpty()) {
                            item {
                                val emptyIcon = when (selectedReviewCategory) {
                                    "Series" -> Icons.Outlined.Tv
                                    "Books" -> Icons.Outlined.Book
                                    else -> Icons.Outlined.Movie
                                }
                                val emptyTitle = when {
                                    searchQuery.isNotBlank() -> "No matching reviews"
                                    selectedReviewCategory == "All" -> "No reviews yet"
                                    else -> "No $selectedReviewCategory reviews yet"
                                }
                                val emptySubtitle = when {
                                    searchQuery.isNotBlank() -> "Try a different keyword or switch category filters."
                                    isMoviesSection -> "Rate movies you watched or use AI Import (Bulk) to bring in your whole watchlist at once."
                                    isSeriesSection -> "Add series to your shelf, review episodes, or bulk-import your series list with AI Import."
                                    else -> "Save ratings, highlights, and notes for $selectedReviewCategory. Reviews persist independently."
                                }
                                val addLabel = if (selectedReviewCategory == "All") {
                                    "Add Review"
                                } else {
                                    "Add ${selectedReviewCategory.removeSuffix("s")} Review"
                                }
                                LumaEmptyState(
                                    icon = emptyIcon,
                                    title = emptyTitle,
                                    subtitle = emptySubtitle,
                                    actionLabel = if (searchQuery.isBlank()) addLabel else null,
                                    onAction = if (searchQuery.isBlank()) {
                                        {
                                            editingReview = null
                                            dialogPrefillTitle = null
                                            dialogPrefillCategory = selectedReviewCategory.takeUnless { it == "All" } ?: "Movies"
                                            showReviewDialog = true
                                        }
                                    } else null
                                )
                            }
                        } else {
                            items(filteredReviews, key = { it.id }) { rev ->
                                val ratingVal = rev.ratingHalfSteps / 2.0
                                LumaCard(onClick = {
                                    editingReview = rev
                                    dialogPrefillTitle = null
                                    dialogPrefillCategory = null
                                    showReviewDialog = true
                                }) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                        if (!rev.coverImageUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = rev.coverImageUri,
                                                contentDescription = "${rev.title} cover",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(Modifier.width(12.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                LumaPillBadge(rev.category, MaterialTheme.colorScheme.primary)
                                                if (rev.category == "Series" && rev.seasonNumber != null && rev.episodeNumber != null) {
                                                    LumaPillBadge("S${rev.seasonNumber}E${rev.episodeNumber}", LumaViolet)
                                                }
                                                if (rev.category in STUDY_REVIEW_CATEGORIES && rev.needsRevision) {
                                                    LumaPillBadge("Revise", LumaAmber)
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(rev.title, style = MaterialTheme.typography.titleMedium)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Outlined.Star, contentDescription = null, tint = LumaAmber, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("$ratingVal / 5.0", style = MaterialTheme.typography.labelMedium)
                                                if (rev.genre.isNotBlank()) {
                                                    Text(" • ${rev.genre}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            if (rev.writtenReview.isNotBlank()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(rev.writtenReview, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        IconButton(onClick = { viewModel.deleteReview(rev.id) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete review")
                                        }
                                    }
                                }
                            }
                        }

                        // Responsible Native Ad slot only on Reviews (never Diary)
                        item {
                            LumaResponsibleAdSlot(
                                placement = AdPlacement.REVIEWS_NATIVE_CARD,
                                adsEnabled = settings.adsEnabled,
                                nonPersonalizedOnly = settings.nonPersonalizedAdsOnly
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiaryDialog) {
        DiaryEditorDialog(
            initial = editingDiary,
            defaultDateIso = core.todayIso,
            onDismiss = { showDiaryDialog = false },
            onSave = { entry, createMarker ->
                viewModel.saveDiary(entry, createMarker)
                showDiaryDialog = false
            }
        )
    }

    if (showReviewDialog) {
        ReviewEditorDialog(
            initial = editingReview,
            prefillTitle = dialogPrefillTitle,
            prefillCategory = dialogPrefillCategory,
            defaultDateIso = core.todayIso,
            seriesList = seriesList,
            onDismiss = { showReviewDialog = false },
            onSave = { rev ->
                viewModel.saveReview(rev)
                showReviewDialog = false
            }
        )
    }

    if (showSeriesDialog) {
        var title by remember { mutableStateOf("") }
        var seasons by remember { mutableStateOf("1") }
        var episodes by remember { mutableStateOf("10") }
        var genre by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSeriesDialog = false },
            title = { Text("Add Series to Shelf") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Series Title") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = seasons, onValueChange = { seasons = it }, label = { Text("Seasons") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = episodes, onValueChange = { episodes = it }, label = { Text("Episodes") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true)
                }
            },
            confirmButton = {
                LumaPrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = title.isNotBlank(),
                    onClick = {
                        viewModel.saveSeries(
                            SeriesEntity(
                                title = title.trim(),
                                seasonCount = seasons.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                episodeCount = episodes.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                genre = genre.trim()
                            )
                        )
                        showSeriesDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showSeriesDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showMediaImportDialog) {
        MoviesSeriesBulkImportDialog(
            focusCategory = selectedReviewCategory,
            existingSeries = seriesList,
            existingReviews = reviews,
            onDismiss = { showMediaImportDialog = false },
            onConfirmImport = { preview ->
                viewModel.commitMediaImport(preview)
                showMediaImportDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryEditorDialog(
    initial: DiaryEntryEntity?,
    defaultDateIso: String,
    onDismiss: () -> Unit,
    onSave: (DiaryEntryEntity, Boolean) -> Unit
) {
    val moods = listOf("Good", "Calm", "Grateful", "Proud", "Tired", "Stressed", "Low")
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var mood by remember { mutableStateOf(initial?.mood ?: "Calm") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var tags by remember { mutableStateOf(initial?.tagsCsv ?: "") }
    var addCalendarMarker by remember { mutableStateOf(initial?.linkedCalendarMarkerId == null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Diary Entry" else "Edit Diary Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Write freely…") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Text("Mood", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    moods.forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Personal", "Power").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Private marker on Calendar", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = addCalendarMarker, onCheckedChange = { addCalendarMarker = it })
                }
            }
        },
        confirmButton = {
            LumaPrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = body.isNotBlank() || title.isNotBlank(),
                onClick = {
                    val entry = (initial ?: DiaryEntryEntity(dateIso = defaultDateIso, title = title, body = body)).copy(
                        title = title.trim(),
                        body = body.trim(),
                        mood = mood,
                        category = category,
                        tagsCsv = tags.trim()
                    )
                    onSave(entry, addCalendarMarker)
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewEditorDialog(
    initial: ReviewEntity?,
    prefillTitle: String?,
    prefillCategory: String?,
    defaultDateIso: String,
    seriesList: List<SeriesEntity>,
    onDismiss: () -> Unit,
    onSave: (ReviewEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: prefillTitle ?: "") }
    var category by remember {
        mutableStateOf(
            initial?.category
                ?: prefillCategory?.takeIf { it in EDITABLE_REVIEW_CATEGORIES }
                ?: "Movies"
        )
    }
    var ratingHalf by remember { mutableFloatStateOf((initial?.ratingHalfSteps ?: 8).toFloat()) }
    var written by remember { mutableStateOf(initial?.writtenReview ?: "") }
    var good by remember { mutableStateOf(initial?.goodThings ?: "") }
    var bad by remember { mutableStateOf(initial?.badThings ?: "") }
    var genre by remember { mutableStateOf(initial?.genre ?: "") }
    var coverUri by remember { mutableStateOf(initial?.coverImageUri) }
    var selectedSeriesId by remember { mutableStateOf(initial?.seriesId) }
    var seasonNum by remember { mutableStateOf(initial?.seasonNumber?.toString() ?: "") }
    var episodeNum by remember { mutableStateOf(initial?.episodeNumber?.toString() ?: "") }
    var takeaways by remember { mutableStateOf(initial?.keyTakeaways ?: "") }
    var needsRevision by remember { mutableStateOf(initial?.needsRevision ?: false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri.toString()
    }

    val isSeries = category == "Series"
    val isStudyType = category in STUDY_REVIEW_CATEGORIES

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Review" else "Edit Review") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EDITABLE_REVIEW_CATEGORIES.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Text("Rating: ${ratingHalf.roundToInt() / 2.0} / 5.0 (0.5 steps)", style = MaterialTheme.typography.labelLarge)
                Slider(value = ratingHalf, onValueChange = { ratingHalf = it }, valueRange = 0f..10f, steps = 9)

                LumaTonalButton(
                    text = if (coverUri == null) "Pick Cover Photo" else "Change Cover Photo",
                    icon = Icons.Outlined.Image,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )

                if (isSeries) {
                    if (seriesList.isNotEmpty()) {
                        Text("Link to Series", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            seriesList.forEach { s ->
                                FilterChip(
                                    selected = selectedSeriesId == s.id,
                                    onClick = { selectedSeriesId = if (selectedSeriesId == s.id) null else s.id },
                                    label = { Text(s.title) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = seasonNum, onValueChange = { seasonNum = it }, label = { Text("Season # (opt)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = episodeNum, onValueChange = { episodeNum = it }, label = { Text("Episode # (opt)") }, modifier = Modifier.weight(1f))
                    }
                }

                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text(if (isStudyType) "Subject / Topic" else "Genre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = written, onValueChange = { written = it }, label = { Text("Written Review") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = good, onValueChange = { good = it }, label = { Text("Highlights / Good things") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bad, onValueChange = { bad = it }, label = { Text("Drawbacks / Bad things") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (isStudyType) {
                    OutlinedTextField(value = takeaways, onValueChange = { takeaways = it }, label = { Text("Key Takeaways / What Was Learned") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Needs Revision", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = needsRevision, onCheckedChange = { needsRevision = it })
                    }
                }
            }
        },
        confirmButton = {
            LumaPrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = title.isNotBlank(),
                onClick = {
                    val rev = (initial ?: ReviewEntity(title = title.trim(), dateIso = defaultDateIso)).copy(
                        title = title.trim(),
                        category = category,
                        ratingHalfSteps = ratingHalf.roundToInt().coerceIn(0, 10),
                        writtenReview = written.trim(),
                        goodThings = good.trim(),
                        badThings = bad.trim(),
                        genre = genre.trim(),
                        coverImageUri = coverUri,
                        seriesId = if (isSeries) selectedSeriesId else null,
                        seasonNumber = if (isSeries) seasonNum.toIntOrNull() else null,
                        episodeNumber = if (isSeries) episodeNum.toIntOrNull() else null,
                        keyTakeaways = if (isStudyType) takeaways.trim() else "",
                        needsRevision = if (isStudyType) needsRevision else false
                    )
                    onSave(rev)
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
