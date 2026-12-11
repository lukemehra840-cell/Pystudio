package com.example.feature.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.firebase.AiUiState
import com.example.core.ui.PyStudioExpandableBottomSheet
import com.example.core.ui.SheetDetent

/**
 * Optional opt-in AI Study Helper powered by Firebase AI Logic (Firebase.ai).
 * Never automatically sends student source code; requires explicit consent and
 * clearly distinguishes AI responses from verified built-in curriculum.
 */
@Composable
fun AiAssistantSheet(
    visible: Boolean,
    consented: Boolean,
    activeFileName: String?,
    activeCodeSnippet: String,
    explanationLanguage: String,
    uiState: AiUiState,
    onGrantConsent: () -> Unit,
    onRevokeConsent: () -> Unit,
    onSubmitPrompt: (prompt: String, includeActiveCode: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    var promptText by remember { mutableStateOf("") }
    var includeCode by remember { mutableStateOf(false) }

    PyStudioExpandableBottomSheet(
        visible = visible,
        title = "Optional AI Study Helper",
        subtitle = "AI Assistance — Not Verified Official Curriculum",
        initialDetent = SheetDetent.EXPANDED,
        availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED, SheetDetent.FULL_SCREEN),
        onDismiss = onDismiss,
        testTagName = "ai_assistant_sheet"
    ) {
        if (!consented) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.surfaceGlass)
                        .padding(14.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = accent)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Privacy & Consent Required", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                        Text(
                            "PyStudio never sends your source code to AI automatically. Enable this optional assistant only if you want cloud AI hints or code explanations via Firebase AI Logic. All IDE tools and built-in courses work 100% offline without AI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                }
                Button(
                    onClick = onGrantConsent,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_grant_consent_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enable Optional AI Assistant", fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            // Quick study action chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "Explain Code" to "Explain what this code does step by step in simple terms.",
                    "Guided Hint" to "Give me a small hint without writing the full answer.",
                    "Explain Error" to "Help me understand why common syntax or runtime errors happen here.",
                    "Practice Example" to "Give me a short Class XI/XII practice example on Python functions."
                ).forEach { (label, templatePrompt) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.surfaceGlass)
                            .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(999.dp))
                            .clickable {
                                promptText = templatePrompt
                                onSubmitPrompt(templatePrompt, includeCode)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.strongText)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Explicit opt-in per-request code attachment toggle
            if (!activeFileName.isNullOrBlank() && activeCodeSnippet.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceGlass)
                        .clickable { includeCode = !includeCode }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (includeCode) "Attached: $activeFileName (sent on Submit)" else "Attach $activeFileName? (Off by default)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (includeCode) accent else tokens.subtleText
                    )
                    Text(
                        text = if (includeCode) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (includeCode) accent else tokens.subtleText
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            // Streaming / Output area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.surfaceGlass)
                    .padding(14.dp)
            ) {
                when (uiState) {
                    is AiUiState.Idle -> {
                        Text(
                            "Ask a programming question in $explanationLanguage. Responses are generated by Firebase AI Logic and should be verified against your class syllabus.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.subtleText
                        )
                    }
                    is AiUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = accent, strokeWidth = 2.dp)
                            Text("Thinking with Gemini...", style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                        }
                    }
                    is AiUiState.Streaming -> {
                        Text(
                            text = uiState.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.strongText,
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        )
                    }
                    is AiUiState.Success -> {
                        Text(
                            text = uiState.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.strongText,
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        )
                    }
                    is AiUiState.Error -> {
                        Text(
                            text = "AI Error: ${uiState.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFF453A)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Ask a coding question...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                )
                Button(
                    onClick = {
                        if (promptText.isNotBlank()) {
                            onSubmitPrompt(promptText.trim(), includeCode)
                        }
                    },
                    enabled = uiState !is AiUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(54.dp).testTag("ai_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask AI", modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRevokeConsent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Disable AI Consent")
            }
        }
    }
}
