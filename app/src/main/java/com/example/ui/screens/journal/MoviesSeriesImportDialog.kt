package com.example.ui.screens.journal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.ReviewEntity
import com.example.data.db.SeriesEntity
import com.example.domain.importtool.MediaImportParser
import com.example.domain.importtool.MediaImportPreview
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald

/**
 * Dedicated bulk AI Import dialog strictly for Journal Movies & Series.
 * Lets users copy a tailored Movies & Series bulk JSON prompt, paste or load a JSON file,
 * preview counts & duplicate checks, and import everything in one batch.
 */
@Composable
fun MoviesSeriesBulkImportDialog(
    focusCategory: String,
    existingSeries: List<SeriesEntity>,
    existingReviews: List<ReviewEntity>,
    onDismiss: () -> Unit,
    onConfirmImport: (MediaImportPreview) -> Unit
) {
    val context = LocalContext.current
    var rawJson by remember { mutableStateOf("") }
    var promptCopied by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<MediaImportPreview?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                rawJson = text
                preview = null
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bulk AI Import • Movies & Series") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Import dozens of Movies, Series, and Episode Reviews at once. Copy the LUMA prompt into any AI with your list, then paste the JSON response below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LumaTonalButton(
                        text = "Copy AI Prompt",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val prompt = MediaImportParser.generateMoviesAndSeriesPrompt(focusCategory)
                            cm.setPrimaryClip(ClipData.newPlainText("LUMA Movies & Series Prompt", prompt))
                            promptCopied = true
                        },
                        modifier = Modifier.weight(1f),
                        tag = "media_import_copy_prompt_btn"
                    )
                    LumaSecondaryButton(
                        text = "JSON File",
                        icon = Icons.Outlined.FileOpen,
                        onClick = { filePicker.launch(arrayOf("application/json", "text/*")) },
                        tag = "media_import_pick_file_btn"
                    )
                }

                if (promptCopied) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LumaEmerald.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = LumaEmerald)
                            Text(
                                "Movies & Series bulk prompt copied! Paste it into your AI, add your list, and paste the JSON below.",
                                style = MaterialTheme.typography.labelSmall,
                                color = LumaEmerald
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rawJson,
                    onValueChange = {
                        rawJson = it
                        preview = null
                    },
                    label = { Text("Paste Movies & Series JSON") },
                    placeholder = { Text("{\"movies\": [...], \"series\": [...]}") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("media_import_json_input")
                )

                LumaTonalButton(
                    text = "Validate & Preview Bulk Import",
                    enabled = rawJson.isNotBlank(),
                    onClick = {
                        val existingSeriesTitles = existingSeries.map { it.title }.toSet()
                        val existingReviewKeys = existingReviews.map {
                            MediaImportParser.reviewDedupKey(
                                category = it.category,
                                title = it.title,
                                season = it.seasonNumber,
                                episode = it.episodeNumber
                            )
                        }.toSet()
                        preview = MediaImportParser.parse(
                            rawInput = rawJson,
                            existingSeriesTitles = existingSeriesTitles,
                            existingReviewKeys = existingReviewKeys
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "media_import_validate_btn"
                )

                preview?.let { p ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Import Preview", style = MaterialTheme.typography.titleSmall)
                            if (p.errors.isNotEmpty()) {
                                p.errors.forEach { err ->
                                    Text(err, style = MaterialTheme.typography.bodySmall, color = LumaDanger)
                                }
                            } else {
                                Text(
                                    buildString {
                                        append("Ready to import: ")
                                        append("${p.newMovieCount} movie(s), ")
                                        append("${p.newSeriesShelfCount} series shelf item(s), ")
                                        append("${p.newSeriesOverallReviewCount + p.newEpisodeReviewCount} series/episode review(s).")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LumaEmerald
                                )
                                if (p.totalSkippedDuplicates > 0) {
                                    Text(
                                        "${p.totalSkippedDuplicates} duplicate item(s) will be skipped automatically.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            p.warnings.take(4).forEach { w ->
                                Text("Note: $w", style = MaterialTheme.typography.labelSmall, color = LumaAmber)
                            }
                            if (p.warnings.size > 4) {
                                Text(
                                    "+${p.warnings.size - 4} more warning(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LumaAmber
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val validPreview = preview?.takeIf { it.isValid }
            LumaPrimaryButton(
                text = if (validPreview != null) {
                    "Import (${validPreview.totalNewReviewCount + validPreview.newSeriesShelfCount})"
                } else {
                    "Import"
                },
                enabled = validPreview != null,
                onClick = {
                    validPreview?.let { onConfirmImport(it) }
                },
                tag = "media_import_confirm_btn"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
