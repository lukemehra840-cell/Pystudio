package com.example.feature.learning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.AcademyStatsEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.runtime.PyEvaluator
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AcademyTrack(val displayName: String, val extension: String, val badgeColor: Color) {
    PYTHON("Python", "py", Color(0xFF38BDF8)),
    HTML5("HTML5", "html", Color(0xFFF97316)),
    CSS3("CSS3", "css", Color(0xFFA855F7)),
    JAVASCRIPT("JavaScript", "js", Color(0xFFFACC15))
}

data class AcademyLesson(
    val id: String,
    val track: AcademyTrack,
    val number: Int,
    val title: String,
    val category: String,
    val xpReward: Int,
    val summaryEn: String,
    val summaryHi: String,
    val summaryHinglish: String,
    val hint: String,
    val starterCode: String,
    val expectedTokens: List<String>,
    val fileName: String
) {
    fun summaryFor(lang: String): String = when (lang) {
        "Hindi" -> summaryHi
        "Hinglish" -> summaryHinglish
        else -> summaryEn
    }
}

object PythonAcademyCatalog {
    val lessons: List<AcademyLesson> = listOf(
        // PYTHON TRACK
        AcademyLesson(
            id = "basics_print",
            track = AcademyTrack.PYTHON,
            number = 1,
            title = "Variables, Types & f-Strings",
            category = "Python Fundamentals",
            xpReward = 25,
            summaryEn = "Store values in variables and display formatted output with Python f-strings.",
            summaryHi = "वेरिएबल्स में मान सेव करें और Python f-strings के साथ फ़ॉर्मेट किया हुआ आउटपुट प्रिंट करें।",
            summaryHinglish = "Variables mein data store karo aur f-string use karke clean formatted output print karo.",
            hint = "Use print(f\"Hello from {language} {version}!\")",
            starterCode = "language = \"Python\"\nversion = 3.12\nprint(f\"Hello from {language} {version}!\")",
            expectedTokens = listOf("Hello from Python 3.12!"),
            fileName = "lesson_py_1.py"
        ),
        AcademyLesson(
            id = "math_operators",
            track = AcademyTrack.PYTHON,
            number = 2,
            title = "Operators & math Module",
            category = "Python Fundamentals",
            xpReward = 25,
            summaryEn = "Use Python arithmetic operators and the built-in math library offline.",
            summaryHi = "Python के गणितीय ऑपरेटर और अंतर्निहित math लाइब्रेरी का उपयोग करें।",
            summaryHinglish = "Built-in math module import karke math.sqrt(144) aur power operator (**) try karo.",
            hint = "Call math.sqrt(144) to produce 12.0.",
            starterCode = "import math\nprint(\"sqrt(144) =\", math.sqrt(144))\nprint(\"2 ** 8 =\", 2 ** 8)",
            expectedTokens = listOf("12.0"),
            fileName = "lesson_py_2.py"
        ),
        AcademyLesson(
            id = "loops_range",
            track = AcademyTrack.PYTHON,
            number = 3,
            title = "Conditions & for Loops",
            category = "Control Flow",
            xpReward = 30,
            summaryEn = "Iterate with range() and filter even numbers using an if condition.",
            summaryHi = "range() के साथ लूप चलाएँ और if कंडीशन से सम संख्याएँ फ़िल्टर करें।",
            summaryHinglish = "range(10) loop chalao aur i % 2 == 0 check karke evens list mein append karo.",
            hint = "Check if i % 2 == 0 inside the for loop.",
            starterCode = "evens = []\nfor i in range(10):\n    if i % 2 == 0:\n        evens.append(i)\nprint(\"Evens:\", evens)",
            expectedTokens = listOf("[0, 2, 4, 6, 8]"),
            fileName = "lesson_py_3.py"
        ),
        AcademyLesson(
            id = "lists_dicts",
            track = AcademyTrack.PYTHON,
            number = 4,
            title = "Comprehensions & Dictionaries",
            category = "Data Structures",
            xpReward = 35,
            summaryEn = "Build concise list comprehensions and key-value dictionaries.",
            summaryHi = "लिस्ट कॉम्प्रिहेंशन और डिक्शनरी से साफ़-सुथरा डेटा स्ट्रक्चर बनाएँ।",
            summaryHinglish = "Ek line mein [x * x for x in range(1, 6)] banao aur dictionary mein store karo.",
            hint = "Use [x * x for x in range(1, 6)] to generate squares 1 to 25.",
            starterCode = "squares = [x * x for x in range(1, 6)]\nprofile = {\"ide\": \"PyStudio\", \"squares\": squares}\nprint(profile[\"ide\"], squares)",
            expectedTokens = listOf("[1, 4, 9, 16, 25]"),
            fileName = "lesson_py_4.py"
        ),
        AcademyLesson(
            id = "functions_recursion",
            track = AcademyTrack.PYTHON,
            number = 5,
            title = "Functions & Recursion",
            category = "Functions",
            xpReward = 35,
            summaryEn = "Define reusable functions with parameters and recursive base cases.",
            summaryHi = "पैरामीटर और रिकर्सन के साथ पुन: उपयोग योग्य फ़ंक्शन लिखें।",
            summaryHinglish = "factorial(n) function likho jo n <= 1 par 1 return kare, warna n * factorial(n - 1).",
            hint = "factorial(5) returns 120.",
            starterCode = "def factorial(n):\n    return 1 if n <= 1 else n * factorial(n - 1)\n\nprint(\"5! =\", factorial(5))",
            expectedTokens = listOf("120"),
            fileName = "lesson_py_5.py"
        ),
        AcademyLesson(
            id = "oop_classes",
            track = AcademyTrack.PYTHON,
            number = 6,
            title = "Object-Oriented Python",
            category = "OOP",
            xpReward = 40,
            summaryEn = "Create classes with __init__ constructors and instance methods.",
            summaryHi = "__init__ कंस्ट्रक्टर और मेथड्स के साथ Python क्लास बनाएँ।",
            summaryHinglish = "Vector class banao jisme __init__(self, x, y) aur length(self) method ho.",
            hint = "Vector(3, 4).length() evaluates to 5.0.",
            starterCode = "class Vector:\n    def __init__(self, x, y):\n        self.x = x\n        self.y = y\n    def length(self):\n        return (self.x ** 2 + self.y ** 2) ** 0.5\n\nv = Vector(3, 4)\nprint(\"Length:\", v.length())",
            expectedTokens = listOf("5.0"),
            fileName = "lesson_py_6.py"
        ),

        // HTML5 TRACK
        AcademyLesson(
            id = "html_semantic",
            track = AcademyTrack.HTML5,
            number = 1,
            title = "Semantic HTML5 Structure",
            category = "HTML5 Essentials",
            xpReward = 25,
            summaryEn = "Build accessible pages using <header>, <main>, <article>, and <footer> tags.",
            summaryHi = "<header>, <main>, <article> और <footer> टैग्स से सुलभ HTML5 पेज बनाएँ।",
            summaryHinglish = "Sirf <div> ki jagah semantic tags <header>, <main>, aur <h1> use karo better accessibility ke liye.",
            hint = "Include <main>, <h1>, and <p> with proper closing tags.",
            starterCode = "<header>\n  <h1>PyStudio Web</h1>\n</header>\n<main>\n  <p>Semantic HTML5 builds accessible apps.</p>\n</main>",
            expectedTokens = listOf("<header>", "</header>", "<main>", "</main>", "<h1>"),
            fileName = "lesson_html_1.html"
        ),
        AcademyLesson(
            id = "html_accessible_img",
            track = AcademyTrack.HTML5,
            number = 2,
            title = "Accessible Images & Forms",
            category = "HTML5 Accessibility",
            xpReward = 30,
            summaryEn = "Always include descriptive alt text on <img> and labels on <input> elements.",
            summaryHi = "<img> पर हमेशा alt एट्रिब्यूट और <input> के साथ label जोड़ें।",
            summaryHinglish = "Screen readers ke liye <img> mein alt attribute aur <input> mein type & placeholder zaroor add karo.",
            hint = "Ensure your <img> has both src and alt attributes, and <input> has type.",
            starterCode = "<figure>\n  <img src=\"logo.png\" alt=\"PyStudio glass emblem\" loading=\"lazy\" />\n</figure>\n<input type=\"email\" placeholder=\"dev@pystudio.app\" required />",
            expectedTokens = listOf("<img", "alt=", "<input", "type="),
            fileName = "lesson_html_2.html"
        ),
        AcademyLesson(
            id = "html_nav_links",
            track = AcademyTrack.HTML5,
            number = 3,
            title = "Navigation Lists & Anchors",
            category = "HTML5 Components",
            xpReward = 30,
            summaryEn = "Create structured navigation menus with <nav>, <ul>, <li>, and <a href>.",
            summaryHi = "<nav>, <ul>, <li> और <a href> की मदद से नेविगेशन मेन्यू बनाएँ।",
            summaryHinglish = "Emmet mein nav>ul>li*3>a likh kar instant navigation list expand kar sakte ho!",
            hint = "Include <nav>, <ul>, <li>, and <a href=\"...\">.",
            starterCode = "<nav>\n  <ul>\n    <li><a href=\"#home\">Home</a></li>\n    <li><a href=\"#projects\">Projects</a></li>\n    <li><a href=\"#docs\">Docs</a></li>\n  </ul>\n</nav>",
            expectedTokens = listOf("<nav>", "<ul>", "<li>", "<a ", "href="),
            fileName = "lesson_html_3.html"
        ),

        // CSS3 TRACK
        AcademyLesson(
            id = "css_flexbox",
            track = AcademyTrack.CSS3,
            number = 1,
            title = "Flexbox Alignment Mastery",
            category = "CSS3 Layouts",
            xpReward = 30,
            summaryEn = "Center and space items cleanly using display: flex, justify-content, and gap.",
            summaryHi = "display: flex, justify-content और gap का उपयोग करके एलिमेंट्स को संरेखित करें।",
            summaryHinglish = "Container par display: flex; justify-content: space-between; align-items: center; lagao.",
            hint = "Define display: flex, justify-content, and align-items inside your rule.",
            starterCode = ".toolbar {\n  display: flex;\n  justify-content: space-between;\n  align-items: center;\n  gap: 12px;\n}",
            expectedTokens = listOf("display:", "flex", "justify-content:", "align-items:"),
            fileName = "lesson_css_1.css"
        ),
        AcademyLesson(
            id = "css_glassmorphism",
            track = AcademyTrack.CSS3,
            number = 2,
            title = "Liquid Glass Card Styling",
            category = "Modern CSS3",
            xpReward = 35,
            summaryEn = "Craft translucent glass surfaces using backdrop-filter blur and rgba borders.",
            summaryHi = "backdrop-filter blur और पारदर्शी बॉर्डर से ग्लासमॉर्फ़िज़्म कार्ड बनाएँ।",
            summaryHinglish = "backdrop-filter: blur(20px) aur border-radius ke saath premium Liquid Glass card style karo.",
            hint = "Include backdrop-filter: blur(...), background, and border-radius.",
            starterCode = ".glass-card {\n  background: rgba(255, 255, 255, 0.14);\n  backdrop-filter: blur(20px);\n  border: 1px solid rgba(255, 255, 255, 0.28);\n  border-radius: 20px;\n}",
            expectedTokens = listOf("backdrop-filter:", "blur(", "border-radius:"),
            fileName = "lesson_css_2.css"
        ),
        AcademyLesson(
            id = "css_grid_responsive",
            track = AcademyTrack.CSS3,
            number = 3,
            title = "Responsive CSS Grid",
            category = "CSS3 Layouts",
            xpReward = 35,
            summaryEn = "Build fluid multi-column grids using grid-template-columns and auto-fit.",
            summaryHi = "grid-template-columns और repeat(auto-fit, ...) से रिस्पॉन्सिव ग्रिड बनाएँ।",
            summaryHinglish = "display: grid aur grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)) se automatic responsive cards banao.",
            hint = "Include display: grid and grid-template-columns.",
            starterCode = ".cards {\n  display: grid;\n  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));\n  gap: 16px;\n}",
            expectedTokens = listOf("display:", "grid", "grid-template-columns:"),
            fileName = "lesson_css_3.css"
        ),

        // JAVASCRIPT TRACK
        AcademyLesson(
            id = "js_dom_events",
            track = AcademyTrack.JAVASCRIPT,
            number = 1,
            title = "DOM Selection & Event Listeners",
            category = "JavaScript ES6+",
            xpReward = 30,
            summaryEn = "Select DOM nodes with querySelector and respond to clicks with addEventListener.",
            summaryHi = "querySelector से DOM एलिमेंट चुनें और addEventListener से क्लिक हैंडल करें।",
            summaryHinglish = "document.querySelector se button pakdo aur addEventListener('click', ...) lagao.",
            hint = "Use document.querySelector and addEventListener.",
            starterCode = "const btn = document.querySelector('#run-btn');\nbtn.addEventListener('click', () => {\n  console.log('Button clicked!');\n});",
            expectedTokens = listOf("querySelector", "addEventListener", "console.log"),
            fileName = "lesson_js_1.js"
        ),
        AcademyLesson(
            id = "js_async_fetch",
            track = AcademyTrack.JAVASCRIPT,
            number = 2,
            title = "Async / Await & Fetch API",
            category = "Modern JavaScript",
            xpReward = 40,
            summaryEn = "Fetch JSON data cleanly using async functions, await, and response.json().",
            summaryHi = "async/await और fetch API से JSON डेटा लोड करें।",
            summaryHinglish = "async function banao, await fetch(url) call karo aur await res.json() return karo.",
            hint = "Include async, await, fetch(, and .json().",
            starterCode = "async function loadTodos() {\n  const res = await fetch('/data.json');\n  const data = await res.json();\n  console.log(data);\n}",
            expectedTokens = listOf("async", "await", "fetch(", ".json()"),
            fileName = "lesson_js_2.js"
        )
    )
}

@Composable
fun LearningAcademyScreen(
    completedIds: Set<String>,
    stats: AcademyStatsEntity,
    workingDir: File,
    onMarkCompleted: (lessonId: String, code: String, xpReward: Int) -> Unit,
    onRecordMistake: (title: String, details: String, code: String, language: String) -> Unit,
    onUpdatePrefs: (gamificationEnabled: Boolean?, explanationLanguage: String?) -> Unit,
    onOpenInEditor: (fileName: String, code: String) -> Unit,
    onOpenNotebook: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember { mutableStateOf(AcademyTrack.PYTHON) }
    var activeLesson by remember { mutableStateOf<AcademyLesson?>(null) }
    var codeDraft by remember { mutableStateOf("") }
    var runOutput by remember { mutableStateOf("") }
    var passed by remember { mutableStateOf<Boolean?>(null) }
    var showHint by remember { mutableStateOf(false) }

    val trackLessons = remember(selectedTrack) {
        PythonAcademyCatalog.lessons.filter { it.track == selectedTrack }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 12.dp)
                .testTag("coding_academy_screen")
        ) {
            // Top Bar
            LiquidGlassSurface(
                cornerRadius = 16.dp,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (activeLesson != null) activeLesson = null else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeLesson?.title ?: "PyStudio Coding Academy",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.strongText
                        )
                        Text(
                            text = if (activeLesson != null) "${activeLesson!!.track.displayName} • +${activeLesson!!.xpReward} XP"
                            else "${completedIds.size}/${PythonAcademyCatalog.lessons.size} lessons mastered • Offline Interactive",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    LiquidGlassPill(
                        onClick = onOpenNotebook,
                        modifier = Modifier.height(34.dp).testTag("academy_open_notebook_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = "Notebook", tint = accent, modifier = Modifier.size(15.dp))
                            Text("Notebook", fontSize = 11.sp, color = tokens.strongText)
                        }
                    }
                }
            }

            if (activeLesson == null) {
                // Gamification / Streak & Language Switcher Card
                LiquidGlassSurface(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (stats.gamificationEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(18.dp))
                                    Text("${stats.streakDays}d Streak", style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                    Text("${stats.xp} XP", style = MaterialTheme.typography.labelLarge, color = accent)
                                }
                                Text(
                                    "Daily Goal: ${stats.todayXp}/${stats.dailyGoalXp} XP",
                                    fontSize = 11.sp,
                                    color = tokens.subtleText
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (stats.todayXp.toFloat() / stats.dailyGoalXp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = accent,
                                trackColor = tokens.dividerColor,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("English", "Hindi", "Hinglish").forEach { lang ->
                                    val sel = stats.explanationLanguage == lang
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) accent.copy(alpha = 0.2f) else tokens.surfaceGlass)
                                            .border(0.75.dp, if (sel) accent else tokens.dividerColor, RoundedCornerShape(10.dp))
                                            .clickable { onUpdatePrefs(null, lang) }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .testTag("academy_lang_$lang")
                                    ) {
                                        Text(lang, fontSize = 11.sp, color = if (sel) accent else tokens.subtleText, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("XP/Streak", fontSize = 10.sp, color = tokens.subtleText)
                                Switch(
                                    checked = stats.gamificationEnabled,
                                    onCheckedChange = { onUpdatePrefs(it, null) }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Course Track Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademyTrack.entries.forEach { track ->
                        val selected = selectedTrack == track
                        val trackCount = PythonAcademyCatalog.lessons.count { it.track == track }
                        val doneCount = PythonAcademyCatalog.lessons.count { it.track == track && it.id in completedIds }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) track.badgeColor.copy(alpha = 0.2f) else tokens.surfaceGlass)
                                .border(1.dp, if (selected) track.badgeColor else tokens.dividerColor, RoundedCornerShape(14.dp))
                                .clickable { selectedTrack = track }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("academy_track_${track.name}")
                        ) {
                            Column {
                                Text(track.displayName, style = MaterialTheme.typography.labelLarge, color = if (selected) track.badgeColor else tokens.strongText)
                                Text("$doneCount / $trackCount", fontSize = 10.sp, color = tokens.subtleText)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Vertical Roadmap
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    itemsIndexed(trackLessons, key = { _, it -> it.id }) { idx, lesson ->
                        val isDone = lesson.id in completedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Vertical Roadmap Node Connector
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(34.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) syntax.terminalSuccess else selectedTrack.badgeColor.copy(alpha = 0.22f))
                                        .border(1.5.dp, if (isDone) syntax.terminalSuccess else selectedTrack.badgeColor, CircleShape)
                                ) {
                                    Text(
                                        text = if (isDone) "✓" else "${lesson.number}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDone) Color.Black else selectedTrack.badgeColor
                                    )
                                }
                                if (idx < trackLessons.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(54.dp)
                                            .background(if (isDone) syntax.terminalSuccess.copy(alpha = 0.6f) else tokens.dividerColor)
                                    )
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            LiquidGlassSurface(
                                cornerRadius = 16.dp,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 10.dp)
                                    .clickable {
                                        activeLesson = lesson
                                        codeDraft = lesson.starterCode
                                        runOutput = ""
                                        passed = null
                                        showHint = false
                                    }
                                    .testTag("lesson_${lesson.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                        Spacer(Modifier.height(3.dp))
                                        Text(lesson.summaryFor(stats.explanationLanguage), style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                        if (stats.gamificationEnabled) {
                                            Spacer(Modifier.height(4.dp))
                                            Text("+${lesson.xpReward} XP • ${lesson.category}", fontSize = 10.sp, color = selectedTrack.badgeColor, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (isDone) "Completed" else "Incomplete",
                                        tint = if (isDone) syntax.terminalSuccess else tokens.subtleText
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val lesson = activeLesson!!
                LazyColumn(
                    contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        LiquidGlassSurface(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(lesson.summaryFor(stats.explanationLanguage), style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)

                                OutlinedTextField(
                                    value = codeDraft,
                                    onValueChange = { codeDraft = it },
                                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = tokens.strongText),
                                    minLines = 5,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("academy_code_input")
                                )

                                if (showHint) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accent.copy(alpha = 0.14f))
                                            .padding(10.dp)
                                    ) {
                                        Text("Hint: ${lesson.hint}", style = MaterialTheme.typography.bodySmall, color = tokens.strongText)
                                    }
                                }

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LiquidGlassPill(
                                        onClick = {
                                            scope.launch {
                                                if (lesson.track == AcademyTrack.PYTHON) {
                                                    val outBuf = StringBuilder()
                                                    val errBuf = StringBuilder()
                                                    withContext(Dispatchers.Default) {
                                                        try {
                                                            val ev = PyEvaluator(
                                                                workingDir = workingDir,
                                                                onStdout = { outBuf.append(it) },
                                                                onStderr = { errBuf.append(it) },
                                                                onInput = { "PyStudio" }
                                                            )
                                                            ev.executeSource(codeDraft, lesson.fileName)
                                                        } catch (t: Throwable) {
                                                            errBuf.append(t.message ?: "Error")
                                                        }
                                                    }
                                                    val combined = (outBuf.toString() + errBuf.toString()).trim()
                                                    runOutput = combined.ifBlank { "(no output)" }
                                                    val ok = errBuf.isEmpty() && lesson.expectedTokens.all { outBuf.contains(it) }
                                                    passed = ok
                                                    if (ok) {
                                                        onMarkCompleted(lesson.id, codeDraft, lesson.xpReward)
                                                    } else {
                                                        onRecordMistake(
                                                            "Mistake: ${lesson.title}",
                                                            "Expected output containing ${lesson.expectedTokens.joinToString()}, got: $runOutput. Hint: ${lesson.hint}",
                                                            codeDraft,
                                                            lesson.track.displayName
                                                        )
                                                    }
                                                } else {
                                                    val missing = lesson.expectedTokens.filterNot { codeDraft.contains(it, ignoreCase = true) }
                                                    val ok = missing.isEmpty()
                                                    passed = ok
                                                    runOutput = if (ok) {
                                                        "All ${lesson.track.displayName} structure checks passed! Open in Editor to test live in the Preview Browser."
                                                    } else {
                                                        "Missing expected syntax: ${missing.joinToString(", ")}"
                                                    }
                                                    if (ok) {
                                                        onMarkCompleted(lesson.id, codeDraft, lesson.xpReward)
                                                    } else {
                                                        onRecordMistake(
                                                            "Mistake: ${lesson.title}",
                                                            "$runOutput. Hint: ${lesson.hint}",
                                                            codeDraft,
                                                            lesson.track.displayName
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        highlighted = true,
                                        modifier = Modifier.height(38.dp).testTag("academy_run_verify_btn")
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run exercise", tint = accent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Run & Verify", style = MaterialTheme.typography.labelLarge, color = accent)
                                        }
                                    }

                                    LiquidGlassPill(
                                        onClick = { showHint = !showHint },
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Lightbulb, contentDescription = "Show hint", tint = Color(0xFFFACC15), modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Hint", style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
                                        }
                                    }

                                    LiquidGlassPill(
                                        onClick = { onOpenInEditor(lesson.fileName, codeDraft) },
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Code, contentDescription = null, tint = tokens.strongText, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Open in Editor", style = MaterialTheme.typography.labelLarge, color = tokens.strongText)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (runOutput.isNotEmpty() || passed != null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(syntax.editorBackground)
                                    .border(
                                        1.dp,
                                        if (passed == true) syntax.terminalSuccess else syntax.errorUnderline,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = if (passed == true) "✓ Exercise Passed! (+${lesson.xpReward} XP)" else "Check Failed (Saved to Mistake Notebook)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (passed == true) syntax.terminalSuccess else syntax.errorUnderline
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = runOutput,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = syntax.plainText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
