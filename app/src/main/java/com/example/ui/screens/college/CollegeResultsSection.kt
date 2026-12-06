package com.example.ui.screens.college

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.SemesterEntity
import com.example.data.db.SubjectEntity
import com.example.data.db.SubjectResultEntity
import com.example.domain.engine.AttendanceCalculator
import com.example.domain.engine.GtuCumulativeSummary
import com.example.domain.engine.GtuGrade
import com.example.domain.engine.GtuSemesterSummary
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.theme.LumaRoyalBlue
import java.util.Locale

data class GtuResultRowModel(
    val subject: SubjectEntity?,
    val result: SubjectResultEntity?,
    val displayName: String,
    val displayCode: String,
    val credits: Double,
    val gtuGrade: GtuGrade?
)

@Composable
fun GtuAcademicSummaryCard(
    activeSemesterName: String,
    semesterSummary: GtuSemesterSummary,
    cumulativeSummary: GtuCumulativeSummary,
    modifier: Modifier = Modifier
) {
    var showScaleRef by remember { mutableStateOf(false) }

    LumaCard(modifier = modifier.testTag("gtu_academic_summary_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = "GTU Academic Performance",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "GTU Academic Standing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = activeSemesterName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val classColor = when {
                cumulativeSummary.totalBacklogs > 0 -> LumaDanger
                cumulativeSummary.cgpaOverall >= 7.1 -> LumaEmerald
                cumulativeSummary.cgpaOverall >= 6.5 -> LumaRoyalBlue
                cumulativeSummary.cgpaOverall >= 4.0 -> LumaAmber
                else -> MaterialTheme.colorScheme.outline
            }
            LumaPillBadge(text = cumulativeSummary.degreeClass, color = classColor)
        }

        Spacer(Modifier.height(14.dp))

        // 3 primary GTU index tiles: SPI, CPI, CGPA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GtuMetricTile(
                label = "SPI",
                value = formatGpa(semesterSummary.spi),
                caption = "This Sem",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("gtu_spi_tile")
            )
            GtuMetricTile(
                label = "CPI",
                value = formatGpa(cumulativeSummary.cpiUpToActiveSemester),
                caption = "Up to Sem",
                accent = LumaRoyalBlue,
                modifier = Modifier.weight(1f).testTag("gtu_cpi_tile")
            )
            GtuMetricTile(
                label = "CGPA",
                value = formatGpa(cumulativeSummary.cgpaOverall),
                caption = "Overall",
                accent = LumaEmerald,
                modifier = Modifier.weight(1f).testTag("gtu_cgpa_tile")
            )
        }

        Spacer(Modifier.height(12.dp))

        // Secondary GTU breakdown row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GTU Equivalent %",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${String.format(Locale.US, "%.2f", cumulativeSummary.equivalentPercentage)}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Sem Credits",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatCredits(semesterSummary.earnedCredits)}/${formatCredits(semesterSummary.totalCredits)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Backlogs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${semesterSummary.backlogCount} sem • ${cumulativeSummary.totalBacklogs} total",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (cumulativeSummary.totalBacklogs > 0) LumaDanger else LumaEmerald
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        TextButton(
            onClick = { showScaleRef = !showScaleRef },
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            modifier = Modifier.testTag("gtu_formula_toggle_btn")
        ) {
            Text(
                text = "GTU Formula & Grade Points",
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (showScaleRef) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (showScaleRef) "Hide GTU formula reference" else "Show GTU formula reference",
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = showScaleRef) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Grade Points: AA=10 • AB=9 • BB=8 • BC=7 • CC=6 • CD=5 • DD=4 • FF=0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "SPI = Σ(Credits × Grade Points) / Σ(Credits) • GTU % = (CGPA − 0.5) × 10",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Class: ≥7.1 Distinction • ≥6.5 First • ≥5.5 Second • ≥4.0 Pass",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GtuMetricTile(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.11f),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SemesterResultPdfCard(
    semester: SemesterEntity,
    onPickPdf: () -> Unit,
    onOpenPdf: (String) -> Unit,
    onRemovePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPdf = !semester.resultPdfUri.isNullOrBlank()
    LumaCard(modifier = modifier.testTag("semester_result_pdf_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (hasPdf) LumaDanger.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = "Semester Exam Result PDF",
                    tint = if (hasPdf) LumaDanger else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Semester Exam Result PDF",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (hasPdf) {
                        semester.resultPdfName.ifBlank { "Attached GTU Result Sheet.pdf" }
                    } else {
                        "Attach your official GTU grade sheet PDF for ${semester.name} to keep it handy offline."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (hasPdf) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LumaPrimaryButton(
                    text = "Open PDF",
                    icon = Icons.Outlined.OpenInNew,
                    onClick = { onOpenPdf(semester.resultPdfUri!!) },
                    modifier = Modifier.weight(1f),
                    tag = "college_open_result_pdf_btn"
                )
                LumaSecondaryButton(
                    text = "Replace",
                    icon = Icons.Outlined.AttachFile,
                    onClick = onPickPdf,
                    tag = "college_replace_result_pdf_btn"
                )
                IconButton(
                    onClick = onRemovePdf,
                    modifier = Modifier.testTag("college_remove_result_pdf_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Remove attached result PDF",
                        tint = LumaDanger
                    )
                }
            }
        } else {
            LumaTonalButton(
                text = "Attach Semester Result PDF",
                icon = Icons.Outlined.AttachFile,
                onClick = onPickPdf,
                modifier = Modifier.fillMaxWidth(),
                tag = "college_attach_result_pdf_btn"
            )
        }
    }
}

@Composable
fun GtuSubjectResultCard(
    row: GtuResultRowModel,
    onEdit: () -> Unit,
    onDeleteResult: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val grade = row.gtuGrade
    val gradeColor = grade?.let { gtuGradeColor(it) } ?: MaterialTheme.colorScheme.outline
    val marksCalc = row.result?.takeIf {
        it.midSemMarks != null || it.internalMarks != null || it.externalMarks != null || it.bonusMarks > 0.0
    }?.let { AttendanceCalculator.calculateResult(it) }

    LumaCard(
        onClick = onEdit,
        modifier = modifier.testTag("gtu_subject_result_card_${row.displayName.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Grade emblem box
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(gradeColor.copy(alpha = 0.14f))
                    .border(1.5.dp, gradeColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = grade?.code ?: "--",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gradeColor
                    )
                    if (grade != null) {
                        Text(
                            text = "${grade.gradePoints}pt",
                            style = MaterialTheme.typography.labelSmall,
                            color = gradeColor
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = row.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (row.displayCode.isNotBlank()) add(row.displayCode)
                    add("${formatCredits(row.credits)} Cr")
                    if (grade != null) {
                        val pts = row.credits * grade.gradePoints
                        add("Pts: ${formatCredits(pts)}")
                    } else {
                        add("Tap to enter GTU grade")
                    }
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (marksCalc != null) {
                    Text(
                        text = "Marks: ${marksCalc.totalEarned}/${marksCalc.totalMax} (${marksCalc.percentage}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit grade for ${row.displayName}"
                )
            }
            if (onDeleteResult != null) {
                IconButton(onClick = onDeleteResult) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete result for ${row.displayName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GtuResultEditorDialog(
    semesterName: String,
    initialSubjectName: String,
    initialSubjectCode: String,
    initialResult: SubjectResultEntity?,
    isNewSubjectMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        subjectName: String,
        subjectCode: String,
        credits: Double,
        gtuGrade: String,
        midSem: Double?,
        internal: Double?,
        bonus: Double,
        external: Double?
    ) -> Unit
) {
    var subjectName by remember { mutableStateOf(initialSubjectName) }
    var subjectCode by remember { mutableStateOf(initialSubjectCode) }
    var creditsText by remember {
        mutableStateOf(
            formatCredits(initialResult?.credits ?: 4.0)
        )
    }
    var selectedGrade by remember {
        mutableStateOf(
            GtuGrade.fromCode(initialResult?.gtuGrade ?: "")?.code ?: "AA"
        )
    }
    var showMarksSection by remember {
        mutableStateOf(
            initialResult?.midSemMarks != null ||
                initialResult?.internalMarks != null ||
                initialResult?.externalMarks != null ||
                (initialResult?.bonusMarks ?: 0.0) > 0.0
        )
    }
    var mid by remember { mutableStateOf(initialResult?.midSemMarks?.toString() ?: "") }
    var internal by remember { mutableStateOf(initialResult?.internalMarks?.toString() ?: "") }
    var bonus by remember { mutableStateOf((initialResult?.bonusMarks ?: 0.0).let { if (it == 0.0) "" else it.toString() }) }
    var external by remember { mutableStateOf(initialResult?.externalMarks?.toString() ?: "") }

    val parsedCredits = creditsText.toDoubleOrNull()?.coerceIn(0.5, 20.0)
    val parsedGrade = GtuGrade.fromCode(selectedGrade)
    val canSave = subjectName.isNotBlank() && parsedCredits != null && parsedGrade != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Grade, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isNewSubjectMode) "Add GTU Subject Result" else "GTU Grade • $initialSubjectName")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$semesterName • Gujarat Technological University (10-pt CBCS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = { subjectName = it },
                    label = { Text("Subject Name") },
                    placeholder = { Text("e.g. Data Structures") },
                    singleLine = true,
                    enabled = isNewSubjectMode || initialSubjectName.isBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("gtu_dialog_subject_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subjectCode,
                        onValueChange = { subjectCode = it },
                        label = { Text("Subject Code") },
                        placeholder = { Text("3130702") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f).testTag("gtu_dialog_subject_code")
                    )
                    OutlinedTextField(
                        value = creditsText,
                        onValueChange = { creditsText = it },
                        label = { Text("Credits") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f).testTag("gtu_dialog_credits")
                    )
                }

                // Quick credit preset chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(2.0, 3.0, 4.0, 5.0, 6.0).forEach { cr ->
                        val crLabel = formatCredits(cr)
                        FilterChip(
                            selected = parsedCredits == cr,
                            onClick = { creditsText = crLabel },
                            label = { Text("$crLabel Cr", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Select GTU Grade",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GtuGrade.entries.forEach { g ->
                        FilterChip(
                            selected = selectedGrade == g.code,
                            onClick = { selectedGrade = g.code },
                            label = {
                                Text(
                                    text = "${g.code} (${g.gradePoints})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selectedGrade == g.code) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("gtu_grade_chip_${g.code.lowercase()}")
                        )
                    }
                }

                if (parsedCredits != null && parsedGrade != null) {
                    val weighted = parsedCredits * parsedGrade.gradePoints
                    Surface(
                        color = gtuGradeColor(parsedGrade).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${parsedGrade.code} (${parsedGrade.description}) • ${formatCredits(parsedCredits)} Cr × ${parsedGrade.gradePoints} = ${formatCredits(weighted)} pts",
                            style = MaterialTheme.typography.labelMedium,
                            color = gtuGradeColor(parsedGrade),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                HorizontalDivider()

                TextButton(
                    onClick = { showMarksSection = !showMarksSection },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Optional Mid-Sem / Internal / External Marks")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showMarksSection) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showMarksSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = mid,
                                onValueChange = { mid = it },
                                label = { Text("Mid-Sem (/30)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = internal,
                                onValueChange = { internal = it },
                                label = { Text("Internal (/20)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = bonus,
                                onValueChange = { bonus = it },
                                label = { Text("Bonus (/5)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = external,
                                onValueChange = { external = it },
                                label = { Text("External (/50)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            LumaPrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = canSave,
                onClick = {
                    if (canSave && parsedCredits != null && parsedGrade != null) {
                        onSave(
                            subjectName.trim(),
                            subjectCode.trim(),
                            parsedCredits,
                            parsedGrade.code,
                            mid.toDoubleOrNull(),
                            internal.toDoubleOrNull(),
                            bonus.toDoubleOrNull() ?: 0.0,
                            external.toDoubleOrNull()
                        )
                    }
                },
                tag = "gtu_dialog_save_btn"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

fun resolvePdfDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment?.substringAfterLast('/') ?: "Semester_Result.pdf")
}

fun openResultPdfUri(context: Context, uriString: String, onError: (String) -> Unit) {
    runCatching {
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("Unable to open PDF. Please ensure a PDF viewer app is installed or re-attach the file.")
    }
}

private fun gtuGradeColor(grade: GtuGrade): Color = when (grade) {
    GtuGrade.AA, GtuGrade.AB -> LumaEmerald
    GtuGrade.BB, GtuGrade.BC -> LumaRoyalBlue
    GtuGrade.CC, GtuGrade.CD, GtuGrade.DD -> LumaAmber
    GtuGrade.FF -> LumaDanger
}

private fun formatGpa(v: Double): String = String.format(Locale.US, "%.2f", v)

private fun formatCredits(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
