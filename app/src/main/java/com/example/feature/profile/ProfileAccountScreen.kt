package com.example.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.AcademyStatsEntity
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.firebase.CloudUserProfile
import com.example.core.glass.LiquidGlassCard

/**
 * Apple-inspired Student Profile & Account Center.
 * Handles Google Sign-In / Sign-Out via Credential Manager, academic metadata sync,
 * learning metrics, and navigation to Progress, Practical Notebook, Resources, Permissions, and Settings.
 */
@Composable
fun ProfileAccountScreen(
    isSignedIn: Boolean,
    isAuthLoading: Boolean,
    email: String?,
    cloudProfile: CloudUserProfile?,
    academicTrack: String,
    explanationLanguage: String,
    academyStats: AcademyStatsEntity,
    completedLessonsCount: Int,
    practicalCount: Int,
    statusMessage: String?,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onChangePassword: ((String) -> Unit)? = null,
    onSaveProfile: (displayName: String, classLevel: String, section: String, rollNumber: String) -> Unit,
    onSyncNow: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenPracticals: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var displayName by remember(cloudProfile?.displayName, email) {
        mutableStateOf(cloudProfile?.displayName?.ifBlank { email?.substringBefore("@") ?: "PyStudio Learner" } ?: "PyStudio Learner")
    }
    var section by remember(cloudProfile?.section) { mutableStateOf(cloudProfile?.section ?: "") }
    var rollNumber by remember(cloudProfile?.rollNumber) { mutableStateOf(cloudProfile?.rollNumber ?: "") }
    var classLevel by remember(cloudProfile?.classLevel, academicTrack) {
        mutableStateOf(cloudProfile?.classLevel?.ifBlank { academicTrack } ?: academicTrack)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_account_screen")
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                    }
                    Text("Profile", style = MaterialTheme.typography.displaySmall, color = tokens.strongText)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp).testTag("profile_settings_btn")) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.strongText)
                }
            }
        }

        // Identity Hero Card
        item {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = accent, modifier = Modifier.size(38.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.headlineSmall, color = tokens.strongText)
                            Text(
                                text = if (isSignedIn) (email ?: "Google Account Connected") else "Offline Local Learner",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (isSignedIn) Color(0xFF30D158) else tokens.subtleText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isSignedIn) "Role: ${(cloudProfile?.role ?: "student").uppercase()} • Cloud Sync Active" else "Local Room Storage Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSignedIn) Color(0xFF30D158) else tokens.subtleText
                                )
                            }
                        }
                    }

                    if (!isSignedIn) {
                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !isAuthLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("profile_signin_btn")
                        ) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign in with User ID", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(
                            text = "Use the User ID and password issued by your school administrator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onSyncNow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_sync_now_btn")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sync Progress")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_signout_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                }
            }
        }

        // Real Metrics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatTile("XP", "${academyStats.xp}", Modifier.weight(1f))
                ProfileStatTile("Lessons", "$completedLessonsCount", Modifier.weight(1f))
                ProfileStatTile("Practicals", "$practicalCount", Modifier.weight(1f))
                ProfileStatTile("Streak", "${academyStats.streakDays}d", Modifier.weight(1f))
            }
        }

        // Academic Metadata Editor (when signed in)
        if (isSignedIn) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Academic Details", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = section,
                                onValueChange = { section = it },
                                label = { Text("Section") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rollNumber,
                                onValueChange = { rollNumber = it },
                                label = { Text("Roll No.") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { onSaveProfile(displayName, classLevel, section, rollNumber) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_btn")
                        ) {
                            Text("Save Cloud Profile")
                        }
                    }
                }
            }
        }

        // Quick Academic & Privacy Destinations
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Records & Controls", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                    Spacer(Modifier.height(4.dp))
                    ProfileMenuRow("Progress Analytics", "Mastery rings & weekly activity", Icons.Rounded.BarChart, onOpenProgress)
                    ProfileMenuRow("Digital Practical Notebook", "$practicalCount practical records ready", Icons.Rounded.Assignment, onOpenPracticals)
                    ProfileMenuRow("Resource Library & Viva Q&A", "Cheat sheets, notes & bookmarks", Icons.Rounded.LibraryBooks, onOpenResources)
                    ProfileMenuRow("Coding Notes & Mistakes", "Personal study flashcards & fixes", Icons.Rounded.MenuBook, onOpenNotebook)
                    ProfileMenuRow("Permissions & Privacy", "Zero-nag Android permission center", Icons.Rounded.Security, onOpenPermissions)
                    ProfileMenuRow("Settings & Appearance", "Language: $explanationLanguage • Themes", Icons.Rounded.Settings, onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    LiquidGlassCard(contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp), modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, maxLines = 1, softWrap = false)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.subtleText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = tokens.strongText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
        }
    }
}
