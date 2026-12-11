package com.example.feature.admin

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.firebase.CloudUserProfile
import com.example.core.glass.LiquidGlassCard
import com.example.core.ui.PyStudioExpandableBottomSheet
import com.example.core.ui.SheetDetent

/**
 * Dedicated Administrator Console for provisioning Student & Teacher accounts,
 * assigning Class XI / XII Computer Science sections, and managing account lifecycle.
 * Never displays or stores existing plaintext passwords.
 */
@Composable
fun AdminDashboardScreen(
    adminName: String,
    statusMessage: String?,
    users: List<CloudUserProfile> = emptyList(),
    onToggleAccountStatus: (targetUid: String, newStatus: String) -> Unit = { _, _ -> },
    onCreateAccountRequested: (
        role: String,
        fullName: String,
        userId: String,
        tempPassword: String,
        classLevel: String,
        section: String,
        rollNumber: String,
        assignedTeacher: String
    ) -> Unit,
    onSignOut: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current

    var showCreateAccountSheet by remember { mutableStateOf(false) }
    var createRole by remember { mutableStateOf("STUDENT") }
    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }

    val filteredUsers = remember(users, searchQuery, roleFilter) {
        users.filter { u ->
            (roleFilter == "ALL" || u.role.equals(roleFilter, ignoreCase = true)) &&
                (searchQuery.isBlank() ||
                    u.displayName.contains(searchQuery, ignoreCase = true) ||
                    u.userId.contains(searchQuery, ignoreCase = true))
        }
    }

    Box(modifier = modifier.fillMaxSize().testTag("admin_dashboard_screen")) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Open sidebar", tint = tokens.strongText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Admin Console", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                        Text(
                            text = "${adminName.ifBlank { "Administrator" }} • Class XI & XII CS",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                    OutlinedButton(onClick = onSignOut, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign Out")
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

            item {
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = accent)
                            Text("Account Provisioning", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                        }
                        Text(
                            "Create User IDs and temporary passwords for Computer Science teachers and Class XI / XII students.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    createRole = "STUDENT"
                                    showCreateAccountSheet = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Student")
                            }
                            OutlinedButton(
                                onClick = {
                                    createRole = "TEACHER"
                                    showCreateAccountSheet = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Teacher")
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Provisioned Accounts (${filteredUsers.size})", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by Name or User ID...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All", "TEACHER" to "Teachers", "STUDENT" to "Students").forEach { (key, label) ->
                                val active = roleFilter == key
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) accent else tokens.surfaceGlass)
                                        .clickable { roleFilter = key }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(label, color = if (active) Color.White else tokens.strongText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            items(filteredUsers, key = { it.uid.ifBlank { it.id } }) { u ->
                val isDisabled = u.accountStatus == "disabled"
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${u.displayName} (${u.userId.ifBlank { u.uid.take(8) }})", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Text(
                                text = "${u.role.uppercase()} • ${u.classLevel.replace('_', ' ')} ${if (u.section.isNotBlank()) "Sec ${u.section}" else ""} • ${u.accountStatus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDisabled) Color(0xFFFF453A) else tokens.subtleText
                            )
                        }
                        if (u.role != "admin") {
                            OutlinedButton(
                                onClick = {
                                    onToggleAccountStatus(u.uid, if (isDisabled) "active" else "disabled")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    if (isDisabled) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isDisabled) "Activate" else "Disable", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        PyStudioExpandableBottomSheet(
            visible = showCreateAccountSheet,
            title = if (createRole == "TEACHER") "Create Teacher Account" else "Create Student Account",
            subtitle = "User must change the temporary password on first sign-in.",
            initialDetent = SheetDetent.EXPANDED,
            availableDetents = listOf(SheetDetent.MEDIUM, SheetDetent.EXPANDED),
            onDismiss = { showCreateAccountSheet = false },
            testTagName = "admin_create_account_sheet"
        ) {
            var fullName by remember { mutableStateOf("") }
            var userId by remember { mutableStateOf("") }
            var tempPassword by remember { mutableStateOf("") }
            var classLevel by remember { mutableStateOf("CLASS_XI") }
            var section by remember { mutableStateOf("A") }
            var rollNumber by remember { mutableStateOf("") }
            var assignedTeacher by remember { mutableStateOf("TEACHER_01") }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = userId, onValueChange = { userId = it }, label = { Text("User ID (e.g. STU11A01 or TEACHER_01)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tempPassword, onValueChange = { tempPassword = it }, label = { Text("Temporary Password (min 8 chars)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CLASS_XI" to "Class XI CS", "CLASS_XII" to "Class XII CS").forEach { (id, label) ->
                        val active = classLevel == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent else tokens.surfaceGlass)
                                .clickable { classLevel = id }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(label, color = if (active) Color.White else tokens.strongText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(1f))
                    if (createRole == "STUDENT") {
                        OutlinedTextField(value = rollNumber, onValueChange = { rollNumber = it }, label = { Text("Roll No.") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                if (createRole == "STUDENT") {
                    OutlinedTextField(value = assignedTeacher, onValueChange = { assignedTeacher = it }, label = { Text("Assigned Teacher ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Button(
                    onClick = {
                        onCreateAccountRequested(createRole, fullName, userId, tempPassword, classLevel, section, rollNumber, assignedTeacher)
                        showCreateAccountSheet = false
                    },
                    enabled = fullName.isNotBlank() && userId.isNotBlank() && tempPassword.length >= 8,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Provision ${if (createRole == "TEACHER") "Teacher" else "Student"} Account")
                }
            }
        }
    }
}
