package com.example.ui.screens.college

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.locale.LumaLocaleManager
import com.example.core.time.LumaTimeEngine
import com.example.data.db.AttendanceStatus
import com.example.data.db.LectureEntity
import com.example.data.db.SemesterEntity
import com.example.data.db.SubjectEntity
import com.example.data.db.SubjectResultEntity
import com.example.domain.engine.AttendanceCalculator
import com.example.domain.engine.GtuGrade
import com.example.domain.engine.GtuGradeCalculator
import com.example.domain.importtool.CollegeImportParser
import com.example.domain.importtool.CollegeImportPreview
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaCategoryDot
import com.example.ui.components.LumaCircularProgressRing
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaSegmentedControl
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.theme.LumaRoyalBlue
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.LumaViewModel

@Composable
fun CollegeScreen(viewModel: LumaViewModel) {
    val context = LocalContext.current
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val semesters by viewModel.semesters.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val lectures by viewModel.lectures.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val attendanceHistory by viewModel.attendanceHistory.collectAsStateWithLifecycle()
    val results by viewModel.subjectResults.collectAsStateWithLifecycle()

    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)
    val activeSemester = semesters.firstOrNull { it.isActive && !it.isArchived } ?: semesters.firstOrNull()

    var tab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Timetable, 2=Results, 3=AI Import
    var showSemesterDialog by remember { mutableStateOf(false) }
    var showSubjectDialog by remember { mutableStateOf(false) }
    var showLectureDialog by remember { mutableStateOf(false) }
    var showAddGtuResultDialog by remember { mutableStateOf(false) }
    var editingGtuRow by remember { mutableStateOf<GtuResultRowModel?>(null) }

    val semSubjects = remember(subjects, activeSemester) {
        if (activeSemester == null) emptyList() else subjects.filter { it.semesterId == activeSemester.id }
    }
    val semLectures = remember(lectures, activeSemester) {
        if (activeSemester == null) emptyList() else lectures.filter { it.semesterId == activeSemester.id }
    }
    val semAttendance = remember(attendance, activeSemester) {
        if (activeSemester == null) emptyList() else attendance.filter { it.semesterId == activeSemester.id }
    }
    val semResults = remember(results, activeSemester) {
        if (activeSemester == null) emptyList() else results.filter { it.semesterId == activeSemester.id }
    }

    // AI Import state
    var importInput by remember { mutableStateOf("") }
    var importPreview by remember { mutableStateOf<CollegeImportPreview?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                importInput = text
            }
        }
    }

    val resultPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val sem = activeSemester
        if (uri != null && sem != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = resolvePdfDisplayName(context, uri)
            viewModel.attachSemesterResultPdf(sem.id, uri.toString(), displayName)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("college_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(settings.collegeModuleTitle, style = MaterialTheme.typography.headlineMedium)
                LumaTonalButton(
                    text = "New Sem",
                    icon = Icons.Outlined.Add,
                    onClick = { showSemesterDialog = true },
                    tag = "college_new_semester_btn"
                )
            }
        }

        if (semesters.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(semesters, key = { it.id }) { sem ->
                        FilterChip(
                            selected = activeSemester?.id == sem.id,
                            onClick = { viewModel.setActiveSemester(sem.id) },
                            label = { Text("${sem.name} (${sem.attendanceThresholdPercent}%)") }
                        )
                    }
                }
            }
        }

        if (activeSemester == null) {
            item {
                LumaEmptyState(
                    icon = Icons.Outlined.School,
                    title = "Set up your first semester",
                    subtitle = "Track subjects, weekly timetables, integer-safe attendance, internal marks, or import via AI JSON/CSV.",
                    actionLabel = "Create Semester",
                    onAction = { showSemesterDialog = true }
                )
            }
        } else {
            item {
                LumaSegmentedControl(
                    options = listOf("Subjects", "Timetable", "Results", "AI Import"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    // OVERVIEW + SUBJECTS + ATTENDANCE
                    item {
                        val overall = AttendanceCalculator.calculate(
                            records = semAttendance,
                            todayIso = core.todayIso,
                            thresholdPercent = activeSemester.attendanceThresholdPercent,
                            countCancelledInTotal = activeSemester.countCancelledInTotal
                        )
                        LumaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                LumaCircularProgressRing(
                                    progress = (overall.percentage / 100.0).toFloat(),
                                    label = "Overall",
                                    valueText = "${overall.percentage}%",
                                    size = 104.dp,
                                    ringColor = if (overall.meetsThreshold) LumaEmerald else LumaDanger
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(activeSemester.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Target: ${activeSemester.attendanceThresholdPercent}% • Attended ${overall.attended}/${overall.countableTotal}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        overall.explanation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subjects (${semSubjects.size})", style = MaterialTheme.typography.titleMedium)
                            LumaPrimaryButton(
                                text = "Add Subject",
                                icon = Icons.Outlined.Add,
                                onClick = { showSubjectDialog = true },
                                tag = "college_add_subject_btn"
                            )
                        }
                    }

                    items(semSubjects, key = { it.id }) { sub ->
                        val subAtt = semAttendance.filter { it.subjectId == sub.id }
                        val summary = AttendanceCalculator.calculate(
                            records = subAtt,
                            todayIso = core.todayIso,
                            thresholdPercent = activeSemester.attendanceThresholdPercent,
                            countCancelledInTotal = activeSemester.countCancelledInTotal
                        )
                        LumaCard {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                LumaCategoryDot(parseHexColor(sub.colorHex, LumaRoyalBlue), size = 12.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        sub.name + if (sub.code.isNotBlank()) " (${sub.code})" else "",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        listOf(sub.teacher, sub.defaultRoom).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "No instructor set" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${summary.percentage}% (${summary.attended}/${summary.countableTotal}) • " +
                                            if (summary.meetsThreshold) "Safe skips: ${summary.safeAbsences}" else "Need ${summary.recoveryLecturesNeeded} to recover",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (summary.meetsThreshold) LumaEmerald else LumaDanger
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteSubject(sub.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete subject")
                                }
                            }
                        }
                    }

                    if (attendanceHistory.isNotEmpty()) {
                        item {
                            Text("Recent Attendance Changes", style = MaterialTheme.typography.titleSmall)
                        }
                        items(attendanceHistory.take(5), key = { it.id }) { h ->
                            val subName = subjects.firstOrNull { it.id == h.subjectId }?.name ?: "Lecture"
                            LumaCard(contentPadding = PaddingValues(12.dp)) {
                                Text(
                                    "$subName (${h.dateIso}): ${h.previousStatus} → ${h.newStatus}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // WEEKLY TIMETABLE
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Weekly Timetable", style = MaterialTheme.typography.titleMedium)
                            LumaPrimaryButton(
                                text = "Add Lecture",
                                icon = Icons.Outlined.Add,
                                enabled = semSubjects.isNotEmpty(),
                                onClick = { showLectureDialog = true },
                                tag = "college_add_lecture_btn"
                            )
                        }
                    }
                    val byDay = semLectures.groupBy { it.dayOfWeek }
                    for (dow in 1..7) {
                        val dayLecs = byDay[dow].orEmpty().sortedBy { it.startMinute }
                        if (dayLecs.isEmpty()) continue
                        item(key = "dow_$dow") {
                            Text(
                                LumaTimeEngine.dayOfWeekLabel(dow, locale),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(dayLecs, key = { it.id }) { lec ->
                            val sub = semSubjects.firstOrNull { it.id == lec.subjectId }
                            val todayAtt = semAttendance.firstOrNull { it.lectureId == lec.id && it.dateIso == core.todayIso }
                            LumaCard {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub?.name ?: "Lecture ${lec.lectureNumber}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${LumaTimeEngine.formatTime(lec.startMinute, settings.use24HourFormat, locale)} – ${LumaTimeEngine.formatTime(lec.endMinute, settings.use24HourFormat, locale)}" +
                                                if (lec.room.isNotBlank()) " • ${lec.room}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteLecture(lec.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete lecture")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        AttendanceStatus.ATTENDED to "Attended",
                                        AttendanceStatus.ABSENT to "Absent",
                                        AttendanceStatus.CANCELLED to "Cancelled",
                                        AttendanceStatus.HOLIDAY to "Holiday"
                                    ).forEach { (st, label) ->
                                        FilterChip(
                                            selected = todayAtt?.status == st,
                                            onClick = {
                                                viewModel.markAttendance(activeSemester.id, lec.subjectId, lec.id, core.todayIso, st)
                                            },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // GTU RESULTS: SPI, CPI, CGPA, SEMESTER RESULT PDF & SUBJECT GRADES/CREDITS
                    val semesterSummary = GtuGradeCalculator.calculateSemesterSpi(semResults)
                    val cumulativeSummary = GtuGradeCalculator.calculateCumulative(
                        semesters = semesters,
                        allResults = results,
                        activeSemesterId = activeSemester.id
                    )

                    val resultBySubjectId = semResults.associateBy { it.subjectId }
                    val subjectIdsSeen = semSubjects.map { it.id }.toSet()
                    val gtuRows = buildList {
                        semSubjects.forEach { sub ->
                            val res = resultBySubjectId[sub.id]
                            add(
                                GtuResultRowModel(
                                    subject = sub,
                                    result = res,
                                    displayName = res?.subjectName?.takeIf { it.isNotBlank() } ?: sub.name,
                                    displayCode = res?.subjectCode?.takeIf { it.isNotBlank() } ?: sub.code,
                                    credits = res?.credits ?: 4.0,
                                    gtuGrade = res?.gtuGrade?.let { GtuGrade.fromCode(it) }
                                )
                            )
                        }
                        semResults.filter { it.subjectId !in subjectIdsSeen }.forEach { orphan ->
                            add(
                                GtuResultRowModel(
                                    subject = null,
                                    result = orphan,
                                    displayName = orphan.subjectName.ifBlank { "Subject #${orphan.subjectId}" },
                                    displayCode = orphan.subjectCode,
                                    credits = orphan.credits,
                                    gtuGrade = GtuGrade.fromCode(orphan.gtuGrade)
                                )
                            )
                        }
                    }

                    item(key = "gtu_summary") {
                        GtuAcademicSummaryCard(
                            activeSemesterName = activeSemester.name,
                            semesterSummary = semesterSummary,
                            cumulativeSummary = cumulativeSummary
                        )
                    }

                    item(key = "gtu_pdf_card") {
                        SemesterResultPdfCard(
                            semester = activeSemester,
                            onPickPdf = { resultPdfPicker.launch(arrayOf("application/pdf")) },
                            onOpenPdf = { uriStr ->
                                openResultPdfUri(context, uriStr) { err -> viewModel.showBanner(err) }
                            },
                            onRemovePdf = {
                                viewModel.attachSemesterResultPdf(activeSemester.id, null, "")
                            }
                        )
                    }

                    item(key = "gtu_results_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Semester Grades & Credits", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${semesterSummary.gradedSubjectCount} graded • Tap any subject to set GTU grade",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LumaPrimaryButton(
                                text = "Add Grade",
                                icon = Icons.Outlined.Add,
                                onClick = { showAddGtuResultDialog = true },
                                tag = "college_add_gtu_result_btn"
                            )
                        }
                    }

                    if (gtuRows.isEmpty()) {
                        item(key = "gtu_empty") {
                            LumaEmptyState(
                                icon = Icons.Outlined.School,
                                title = "No semester grades yet",
                                subtitle = "Add your GTU subjects with credits and grades (AA–FF) to calculate SPI, CPI, and CGPA.",
                                actionLabel = "Add First Subject Grade",
                                onAction = { showAddGtuResultDialog = true }
                            )
                        }
                    } else {
                        items(
                            items = gtuRows,
                            key = { row -> "gtu_row_${row.subject?.id ?: 0L}_${row.result?.id ?: 0L}_${row.displayName}" }
                        ) { row ->
                            GtuSubjectResultCard(
                                row = row,
                                onEdit = { editingGtuRow = row },
                                onDeleteResult = row.result?.let { existing ->
                                    { viewModel.deleteSubjectResult(existing.id) }
                                }
                            )
                        }
                    }
                }

                else -> {
                    // AI IMPORT ASSISTANT (Offline JSON / CSV / Table Paste + SAF File Picker + Validation Preview)
                    item {
                        LumaCard {
                            Text("AI Timetable & Syllabus Import", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Copy the schema prompt into any external AI tool, or import a JSON/CSV timetable file directly. Everything is validated and deduplicated before saving.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LumaTonalButton(
                                    text = "Copy AI Prompt",
                                    icon = Icons.Outlined.ContentCopy,
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Luma College Schema", CollegeImportParser.generateSchemaPrompt()))
                                        viewModel.showBanner("Schema prompt copied to clipboard.")
                                    }
                                )
                                LumaSecondaryButton(
                                    text = "Pick File",
                                    icon = Icons.Outlined.FileOpen,
                                    onClick = { filePicker.launch(arrayOf("application/json", "text/*")) }
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = importInput,
                                onValueChange = { importInput = it },
                                label = { Text("Paste JSON or CSV (Subject, Day, 09:00, 10:00, Room)") },
                                minLines = 5,
                                maxLines = 10,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            LumaPrimaryButton(
                                text = "Validate & Preview Import",
                                onClick = {
                                    val existingSubs = semSubjects.map { it.name }.toSet()
                                    val subMap = semSubjects.associate { it.id to it.name.lowercase() }
                                    val existingLecs = semLectures.map { "${subMap[it.subjectId] ?: ""}|${it.dayOfWeek}|${it.startMinute}" }.toSet()
                                    importPreview = CollegeImportParser.parse(importInput, existingSubs, existingLecs)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    importPreview?.let { preview ->
                        item {
                            LumaCard {
                                Text("Import Preview", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                if (preview.errors.isNotEmpty()) {
                                    preview.errors.forEach { err ->
                                        Text("Error: $err", color = LumaDanger, style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    Text(
                                        "Ready: ${preview.subjects.count { !it.isDuplicate }} new subject(s) (${preview.subjects.count { it.isDuplicate }} duplicate skipped), " +
                                            "${preview.lectures.count { !it.isDuplicate }} new lecture(s), ${preview.events.size} exam/event(s).",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    preview.warnings.forEach { w ->
                                        Text("Warning: $w", color = LumaAmber, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    LumaPrimaryButton(
                                        text = "Confirm & Import to ${activeSemester.name}",
                                        enabled = preview.isValid,
                                        onClick = {
                                            viewModel.commitCollegeImport(activeSemester.id, preview)
                                            importPreview = null
                                            importInput = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSemesterDialog) {
        var name by remember { mutableStateOf("Semester ${semesters.size + 1}") }
        var threshold by remember { mutableStateOf("75") }
        var countCancelled by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSemesterDialog = false },
            title = { Text("Create Semester") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Semester Name") }, singleLine = true)
                    OutlinedTextField(value = threshold, onValueChange = { threshold = it }, label = { Text("Attendance Threshold (%)") }, singleLine = true)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Count cancelled classes in total", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = countCancelled, onCheckedChange = { countCancelled = it })
                    }
                }
            },
            confirmButton = {
                LumaPrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.saveSemester(
                            SemesterEntity(
                                name = name.trim(),
                                semesterNumber = semesters.size + 1,
                                startDateIso = core.todayIso,
                                endDateIso = LumaTimeEngine.addDays(core.todayIso, 120),
                                attendanceThresholdPercent = threshold.toIntOrNull()?.coerceIn(1, 100) ?: 70,
                                countCancelledInTotal = countCancelled,
                                isActive = true
                            )
                        )
                        showSemesterDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showSemesterDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showSubjectDialog && activeSemester != null) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var teacher by remember { mutableStateOf("") }
        var room by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSubjectDialog = false },
            title = { Text("Add Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (optional)") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Instructor") }, singleLine = true)
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Default Room") }, singleLine = true)
                }
            },
            confirmButton = {
                LumaPrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.saveSubject(
                            SubjectEntity(
                                semesterId = activeSemester.id,
                                name = name.trim(),
                                code = code.trim(),
                                teacher = teacher.trim(),
                                defaultRoom = room.trim()
                            )
                        )
                        showSubjectDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showSubjectDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showLectureDialog && activeSemester != null && semSubjects.isNotEmpty()) {
        var selectedSub by remember { mutableStateOf(semSubjects.first()) }
        var dow by remember { mutableIntStateOf(1) }
        var startHr by remember { mutableIntStateOf(9) }
        var endHr by remember { mutableIntStateOf(10) }
        var room by remember { mutableStateOf(selectedSub.defaultRoom) }
        AlertDialog(
            onDismissRequest = { showLectureDialog = false },
            title = { Text("Add Weekly Lecture") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(semSubjects) { sub ->
                            FilterChip(
                                selected = selectedSub.id == sub.id,
                                onClick = {
                                    if (room.isBlank() || room == selectedSub.defaultRoom) {
                                        room = sub.defaultRoom
                                    }
                                    selectedSub = sub
                                },
                                label = { Text(sub.name) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items((1..7).toList()) { d ->
                            FilterChip(selected = dow == d, onClick = { dow = d }, label = { Text(LumaTimeEngine.dayOfWeekLabel(d, locale)) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startHr.toString(), onValueChange = { startHr = it.toIntOrNull()?.coerceIn(0, 23) ?: startHr }, label = { Text("Start Hr") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endHr.toString(), onValueChange = { endHr = it.toIntOrNull()?.coerceIn(1, 23) ?: endHr }, label = { Text("End Hr") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room / Building") }, singleLine = true)
                }
            },
            confirmButton = {
                LumaPrimaryButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        viewModel.saveLecture(
                            LectureEntity(
                                semesterId = activeSemester.id,
                                subjectId = selectedSub.id,
                                dayOfWeek = dow,
                                lectureNumber = semLectures.size + 1,
                                startMinute = startHr * 60,
                                endMinute = (endHr * 60).coerceAtLeast(startHr * 60 + 30),
                                room = room.trim(),
                                teacher = selectedSub.teacher
                            )
                        )
                        showLectureDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showLectureDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showAddGtuResultDialog && activeSemester != null) {
        GtuResultEditorDialog(
            semesterName = activeSemester.name,
            initialSubjectName = "",
            initialSubjectCode = "",
            initialResult = null,
            isNewSubjectMode = true,
            onDismiss = { showAddGtuResultDialog = false },
            onSave = { subjectName, subjectCode, credits, gtuGrade, mid, internal, bonus, external ->
                viewModel.addSubjectWithGtuResult(
                    semesterId = activeSemester.id,
                    subjectName = subjectName,
                    subjectCode = subjectCode,
                    credits = credits,
                    gtuGrade = gtuGrade,
                    midSemMarks = mid,
                    internalMarks = internal,
                    bonusMarks = bonus,
                    externalMarks = external
                )
                showAddGtuResultDialog = false
            }
        )
    }

    editingGtuRow?.let { row ->
        if (activeSemester != null) {
            GtuResultEditorDialog(
                semesterName = activeSemester.name,
                initialSubjectName = row.displayName,
                initialSubjectCode = row.displayCode,
                initialResult = row.result,
                isNewSubjectMode = false,
                onDismiss = { editingGtuRow = null },
                onSave = { subjectName, subjectCode, credits, gtuGrade, mid, internal, bonus, external ->
                    val subId = row.subject?.id ?: row.result?.subjectId
                    if (subId != null) {
                        val base = row.result ?: SubjectResultEntity(
                            semesterId = activeSemester.id,
                            subjectId = subId
                        )
                        viewModel.saveSubjectResult(
                            base.copy(
                                subjectName = subjectName,
                                subjectCode = subjectCode,
                                credits = credits,
                                gtuGrade = gtuGrade,
                                midSemMarks = mid,
                                internalMarks = internal,
                                bonusMarks = bonus,
                                externalMarks = external
                            )
                        )
                    } else {
                        viewModel.addSubjectWithGtuResult(
                            semesterId = activeSemester.id,
                            subjectName = subjectName,
                            subjectCode = subjectCode,
                            credits = credits,
                            gtuGrade = gtuGrade,
                            midSemMarks = mid,
                            internalMarks = internal,
                            bonusMarks = bonus,
                            externalMarks = external
                        )
                    }
                    editingGtuRow = null
                }
            )
        }
    }
}
