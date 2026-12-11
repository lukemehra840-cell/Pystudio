package com.example.feature.onboarding

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassCard
import com.example.core.runtime.PyEvaluator
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Phase 7.2 Multi-Page Interactive Onboarding (8 purposeful pages):
 * 1. Welcome to PyStudio
 * 2. Discover Programming
 * 3. Live Interactive Python Demo (runs on real PyEvaluator)
 * 4. Your Coding Studio (Python, Web, SQLite, Workspace)
 * 5. Learn With Your Teacher
 * 6. Choose Your Language (English, Hindi, Hinglish + TTS preview)
 * 7. Learning Preferences (Experience & Daily Goal)
 * 8. Sign In with Admin-Issued User ID & Password (or Continue Offline)
 */
@Composable
fun OnboardingScreen(
    initialLanguage: String,
    initialTrack: String,
    isAuthLoading: Boolean = false,
    authErrorMessage: String? = null,
    onSignInWithUserId: ((userId: String, password: String, language: String, knowledge: String, dailyMinutes: Int) -> Unit)? = null,
    onComplete: (mode: String, language: String, track: String) -> Unit,
    onCompleteExtended: ((mode: String, language: String, track: String, role: String, priorKnowledge: String, dailyGoalMinutes: Int) -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pageCount = 8
    val pagerState = rememberPagerState(pageCount = { pageCount })

    var selectedLanguage by remember { mutableStateOf(initialLanguage) }
    var selectedKnowledge by remember { mutableStateOf("BEGINNER") }
    var dailyGoalMinutes by remember { mutableStateOf(15) }

    // Live interactive Python demo state (Page 3)
    var demoCode by remember { mutableStateOf("print(\"Hello, PyStudio!\")") }
    var demoOutput by remember { mutableStateOf<String?>(null) }
    var demoRunning by remember { mutableStateOf(false) }

    // TTS preview state (Page 6)
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status -> ttsReady = (status == TextToSpeech.SUCCESS) }
        ttsEngine = engine
        onDispose {
            runCatching { engine.stop(); engine.shutdown() }
            ttsEngine = null
        }
    }

    fun speakPreview(lang: String) {
        val sample = when (lang) {
            "Hindi" -> "नमस्ते! पाइस्टूडियो में आपका स्वागत है। आइए स्टेप बाय स्टेप पायथन सीखते हैं।"
            "Hinglish" -> "Namaste! PyStudio mein aapka swagat hai. Chaliye step by step Python seekhte hain."
            else -> "Welcome to PyStudio! Let's learn Python step by step by writing real code."
        }
        if (ttsReady) {
            runCatching {
                ttsEngine?.language = if (lang == "Hindi") Locale("hi", "IN") else Locale.ENGLISH
                ttsEngine?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "onboarding_preview")
            }
        }
    }

    fun finishOffline() {
        if (onCompleteExtended != null) {
            onCompleteExtended("OFFLINE", selectedLanguage, initialTrack, "STUDENT", selectedKnowledge, dailyGoalMinutes)
        } else {
            onComplete("OFFLINE", selectedLanguage, initialTrack)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvasBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("onboarding_screen")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Back + Step Indicator + Skip to Sign In
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    IconButton(onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous", tint = tokens.strongText)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                // Page dots
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(pageCount) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (active) accent else tokens.dividerColor)
                        )
                    }
                }

                TextButton(
                    onClick = {
                        if (pagerState.currentPage < pageCount - 1) {
                            scope.launch { pagerState.animateScrollToPage(pageCount - 1) }
                        } else {
                            finishOffline()
                        }
                    },
                    modifier = Modifier.testTag("onboarding_skip_btn")
                ) {
                    Text(if (pagerState.currentPage < pageCount - 1) "Sign In" else "Offline", color = accent)
                }
            }

            // Pager Content
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (page) {
                        0 -> {
                            // Page 1: Welcome
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_onboarding_studio_1796972863777),
                                    contentDescription = "PyStudio welcome illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.pystudio_user_logo),
                                    contentDescription = "PyStudio logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp)
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                            Text("Learn. Code. Create.", style = MaterialTheme.typography.displaySmall, color = tokens.strongText)
                            Text(
                                "Your personal Computer Science academy and mobile coding studio. Built for Class XI, Class XII, and absolute beginners.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.subtleText
                            )
                            OutlinedButton(
                                onClick = { scope.launch { pagerState.animateScrollToPage(pageCount - 1) } },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("I already have a User ID")
                            }
                        }

                        1 -> {
                            // Page 2: Discover Programming
                            Text("What You Will Build", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("Step-by-step guidance from your very first line of Python to school practicals.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                            OnboardingFeatureRow(Icons.Rounded.Code, "Write Real Python", "Learn print(), loops, lists, functions, and problem solving.")
                            OnboardingFeatureRow(Icons.Rounded.Assignment, "School Practicals", "Complete Class XI & XII practical records and export clean PDFs.")
                            OnboardingFeatureRow(Icons.Rounded.Groups, "Learn With Teachers", "Receive assignments, feedback, and marks directly in Classroom.")
                        }

                        2 -> {
                            // Page 3: Real Interactive Python Demo
                            Text("Try Python Right Now", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("Edit the text inside quotes and tap Run — this executes on the real offline Python engine.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                            OutlinedTextField(
                                value = demoCode,
                                onValueChange = { demoCode = it },
                                label = { Text("hello.py") },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    demoRunning = true
                                    scope.launch(Dispatchers.IO) {
                                        val out = StringBuilder()
                                        val err = StringBuilder()
                                        runCatching {
                                            val dir = File(context.cacheDir, "onboarding_demo").apply { mkdirs() }
                                            PyEvaluator(
                                                workingDir = dir,
                                                onStdout = { out.append(it) },
                                                onStderr = { err.append(it) },
                                                onInput = { "" }
                                            ).executeSource(demoCode, "hello.py")
                                        }.onFailure { err.append(it.message ?: "Error") }
                                        withContext(Dispatchers.Main) {
                                            demoOutput = if (err.isNotBlank()) "Error: $err" else out.toString().trim().ifBlank { "(No output)" }
                                            demoRunning = false
                                        }
                                    }
                                },
                                enabled = !demoRunning,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (demoRunning) "Running..." else "Run Code")
                            }
                            if (demoOutput != null) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Output", style = MaterialTheme.typography.labelSmall, color = accent)
                                    Spacer(Modifier.height(4.dp))
                                    Text(demoOutput!!, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
                                }
                            }
                        }

                        3 -> {
                            // Page 4: Your Coding Studio
                            Text("Your Personal Coding Studio", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("Everything you need to code offline on your phone or tablet.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                            OnboardingFeatureRow(Icons.Rounded.Code, "Python Studio", "Syntax highlighting, inline terminal input, and step debugger.")
                            OnboardingFeatureRow(Icons.Rounded.Folder, "Web Studio", "HTML, CSS, JavaScript projects with local live preview.")
                            OnboardingFeatureRow(Icons.Rounded.Storage, "SQLite Lab", "Create tables, run SQL queries, and export CSV results.")
                        }

                        4 -> {
                            // Page 5: Learn With Your Teacher
                            Text("Connected Classroom", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("No manual join codes needed when your school administrator enrolls you.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                            OnboardingFeatureRow(Icons.Rounded.Assignment, "1. Teacher Publishes", "Assignments, PDFs, and notes arrive automatically.")
                            OnboardingFeatureRow(Icons.Rounded.Code, "2. You Code & Submit", "Write and test Python right inside the assignment workspace.")
                            OnboardingFeatureRow(Icons.Rounded.CheckCircle, "3. Marks & Feedback", "Review teacher remarks and improve your work.")
                        }

                        5 -> {
                            // Page 6: Choose Your Language + Narration Preview
                            Text("Choose Your Language", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("Programming keywords stay in English; explanations adapt to your comfort.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                            listOf(
                                Triple("English", "Clear technical explanations in English.", "Default"),
                                Triple("Hindi", "सरल हिंदी में अवधारणाएं और उदाहरण।", "हिन्दी"),
                                Triple("Hinglish", "Classroom-style Hinglish explanations.", "Popular")
                            ).forEach { (lang, desc, badge) ->
                                val active = selectedLanguage == lang
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (active) accent.copy(alpha = 0.14f) else tokens.surfaceGlass)
                                        .border(if (active) 1.5.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(16.dp))
                                        .clickable { selectedLanguage = lang }
                                        .padding(16.dp)
                                        .testTag("lang_option_$lang")
                                ) {
                                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(lang, style = MaterialTheme.typography.titleMedium, color = tokens.strongText)
                                            Text(badge, style = MaterialTheme.typography.labelSmall, color = accent)
                                        }
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                    }
                                    if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent)
                                }
                            }
                            OutlinedButton(
                                onClick = { speakPreview(selectedLanguage) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play $selectedLanguage Voice Preview")
                            }
                        }

                        6 -> {
                            // Page 7: Learning Preferences
                            Text("Set Your Pace", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("Help us tailor your daily study goal and starting recommendations.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)
                            Text("Experience Level", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "BEGINNER" to "Complete beginner — never coded before",
                                    "BASICS" to "Know some programming basics",
                                    "INTERMEDIATE" to "Experienced learner"
                                ).forEach { (id, label) ->
                                    val active = selectedKnowledge == id
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) accent.copy(alpha = 0.14f) else tokens.surfaceGlass)
                                            .border(if (active) 1.25.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(14.dp))
                                            .clickable { selectedKnowledge = id }
                                            .padding(14.dp)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (active) accent else tokens.strongText, modifier = Modifier.weight(1f))
                                        if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text("Daily Study Goal", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 15, 30, 45).forEach { mins ->
                                    val active = dailyGoalMinutes == mins
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) accent.copy(alpha = 0.16f) else tokens.surfaceGlass)
                                            .border(if (active) 1.25.dp else 0.75.dp, if (active) accent else tokens.dividerColor, RoundedCornerShape(12.dp))
                                            .clickable { dailyGoalMinutes = mins }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text("${mins}m", style = MaterialTheme.typography.labelLarge, color = if (active) accent else tokens.strongText)
                                    }
                                }
                            }
                        }

                        7 -> {
                            // Page 8: Sign In with Admin-Issued User ID & Password
                            var userId by remember { mutableStateOf("") }
                            var password by remember { mutableStateOf("") }
                            var passwordVisible by remember { mutableStateOf(false) }

                            Text("Sign In to Your Account", style = MaterialTheme.typography.headlineMedium, color = tokens.strongText)
                            Text("Enter the User ID and password issued by your school administrator.", style = MaterialTheme.typography.bodyMedium, color = tokens.subtleText)

                            if (!authErrorMessage.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFF453A).copy(alpha = 0.12f))
                                        .padding(12.dp)
                                ) {
                                    Text(authErrorMessage, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF453A))
                                }
                            }

                            OutlinedTextField(
                                value = userId,
                                onValueChange = { userId = it },
                                label = { Text("User ID") },
                                placeholder = { Text("e.g. STU11A01 or TEACHER_01") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                enabled = !isAuthLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_userid_field")
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password")
                                    }
                                },
                                singleLine = true,
                                enabled = !isAuthLoading,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (!isAuthLoading && userId.isNotBlank() && password.isNotBlank()) {
                                        onSignInWithUserId?.invoke(userId, password, selectedLanguage, selectedKnowledge, dailyGoalMinutes)
                                    }
                                }),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_password_field")
                            )
                            Button(
                                onClick = {
                                    if (onSignInWithUserId != null) {
                                        onSignInWithUserId(userId, password, selectedLanguage, selectedKnowledge, dailyGoalMinutes)
                                    } else {
                                        finishOffline()
                                    }
                                },
                                enabled = !isAuthLoading && userId.isNotBlank() && password.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_signin_btn")
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("Sign In & Start Learning", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            OutlinedButton(
                                onClick = { finishOffline() },
                                enabled = !isAuthLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_continue_offline")
                            ) {
                                Icon(Icons.Rounded.WifiOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Continue Offline (Independent Study)")
                            }
                        }
                    }
                }
            }

            // Bottom Next button (pages 0..6)
            if (pagerState.currentPage < pageCount - 1) {
                Button(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_next_btn")
                ) {
                    Text(if (pagerState.currentPage == 0) "Get Started" else "Continue", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureRow(icon: ImageVector, title: String, subtitle: String) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
            }
        }
    }
}
