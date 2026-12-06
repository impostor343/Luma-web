package com.example.platform.flash

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaTheme
import com.example.ui.viewmodel.FlashInterruptionPayload

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlashInterruptionDialog(
    payload: FlashInterruptionPayload,
    onCompleteOrLog: (String) -> Unit,
    onSnooze: () -> Unit,
    onSkipWithReason: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showReasonPicker by remember { mutableStateOf(false) }
    var selectedReason by remember { mutableStateOf("Shifted priority") }
    var customReason by remember { mutableStateOf("") }
    val presets = listOf("Shifted priority", "Taking needed rest", "In transit", "Waiting on someone", "Other")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            LumaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LumaPillBadge(payload.contextLabel, MaterialTheme.colorScheme.tertiary)
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.size(36.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(payload.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    payload.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))

                if (showReasonPicker) {
                    Text("Record a brief reason (no judgement)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason) }
                            )
                        }
                    }
                    if (selectedReason == "Other") {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customReason,
                            onValueChange = { customReason = it },
                            label = { Text("Custom note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LumaSecondaryButton(text = "Back", onClick = { showReasonPicker = false }, modifier = Modifier.weight(1f))
                        LumaPrimaryButton(
                            text = "Confirm Skip",
                            onClick = { onSkipWithReason(if (selectedReason == "Other") customReason.ifBlank { "Skipped" } else selectedReason) },
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                } else {
                    LumaPrimaryButton(
                        text = if (payload.isFreestyleCheckIn) "Still Going — Keep Logging" else "Complete / Log Now",
                        onClick = { onCompleteOrLog(payload.title) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LumaTonalButton(text = "Snooze 10m", onClick = onSnooze, modifier = Modifier.weight(1f))
                        LumaSecondaryButton(text = "Skip / Reason", onClick = { showReasonPicker = true }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    LumaSecondaryButton(text = "Dismiss", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

class FlashPopupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Luma Check-In"
        val detail = intent.getStringExtra(EXTRA_DETAIL) ?: "Take a quick moment to confirm your current activity."
        val contextLabel = intent.getStringExtra(EXTRA_CONTEXT) ?: "Flash Interruption"
        val isFreestyle = intent.getBooleanExtra(EXTRA_IS_FREESTYLE, false)

        setContent {
            LumaTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f)) {
                    FlashInterruptionDialog(
                        payload = FlashInterruptionPayload(title, contextLabel, detail, isFreestyle),
                        onCompleteOrLog = { finish() },
                        onSnooze = { finish() },
                        onSkipWithReason = { finish() },
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_TITLE = "extra_flash_title"
        const val EXTRA_DETAIL = "extra_flash_detail"
        const val EXTRA_CONTEXT = "extra_flash_context"
        const val EXTRA_IS_FREESTYLE = "extra_flash_freestyle"
    }
}
