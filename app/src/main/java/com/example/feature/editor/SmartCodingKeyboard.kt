package com.example.feature.editor

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.KeyboardTab
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.language.CompletionItem
import com.example.core.language.EmmetEngine
import com.example.core.language.LanguageId

private data class SymbolKeySpec(
    val label: String,
    val primaryInsert: String,
    val closePair: String? = null,
    val secondaryLongPress: String? = null,
    val tag: String
)

private data class SnippetKeySpec(
    val label: String,
    val insertText: String,
    val cursorBack: Int = 0
)

private fun symbolsFor(language: LanguageId): List<SymbolKeySpec> = when (language) {
    LanguageId.HTML, LanguageId.XML, LanguageId.SVG -> listOf(
        SymbolKeySpec("<>", "<", ">", "<", "key_angle"),
        SymbolKeySpec("</>", "</>", null, "<!--  -->", "key_close_tag"),
        SymbolKeySpec("=", "=", null, "=\"\"", "key_equals"),
        SymbolKeySpec("\"\"", "\"", "\"", "\"", "key_dquote"),
        SymbolKeySpec("''", "'", "'", "'", "key_squote"),
        SymbolKeySpec("/", "/", null, "/>", "key_slash"),
        SymbolKeySpec("!", "!", null, "<!DOCTYPE html>", "key_bang"),
        SymbolKeySpec("-", "-", null, "_", "key_minus"),
        SymbolKeySpec(":", ":", null, ";", "key_colon"),
        SymbolKeySpec(".", ".", null, "#", "key_dot"),
        SymbolKeySpec("#", "#", null, ">", "key_hash")
    )
    LanguageId.CSS -> listOf(
        SymbolKeySpec("{}", "{", "}", "{", "key_braces"),
        SymbolKeySpec(":", ": ", null, "::", "key_colon"),
        SymbolKeySpec(";", ";", null, ":", "key_semicolon"),
        SymbolKeySpec("#", "#", null, ".", "key_hash"),
        SymbolKeySpec(".", ".", null, ",", "key_dot"),
        SymbolKeySpec("%", "%", null, "px", "key_percent"),
        SymbolKeySpec("()", "(", ")", "(", "key_parens"),
        SymbolKeySpec("-", "-", null, "--", "key_minus"),
        SymbolKeySpec("@", "@", null, "!", "key_at"),
        SymbolKeySpec("\"\"", "\"", "\"", "'", "key_dquote"),
        SymbolKeySpec("/", "/", null, "*", "key_slash")
    )
    LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> listOf(
        SymbolKeySpec("()", "(", ")", "(", "key_parens"),
        SymbolKeySpec("[]", "[", "]", "[", "key_brackets"),
        SymbolKeySpec("{}", "{", "}", "{", "key_braces"),
        SymbolKeySpec("=>", " => ", null, "->", "key_arrow"),
        SymbolKeySpec("===", " === ", null, "!==", "key_strict_eq"),
        SymbolKeySpec("!==", " !== ", null, "==", "key_strict_neq"),
        SymbolKeySpec(";", ";", null, ":", "key_semicolon"),
        SymbolKeySpec(".", ".", null, "?.", "key_dot"),
        SymbolKeySpec("``", "`", "`", "\${}", "key_backtick"),
        SymbolKeySpec("\"\"", "\"", "\"", "'", "key_dquote"),
        SymbolKeySpec("=", " = ", null, "+=", "key_equals")
    )
    else -> listOf(
        SymbolKeySpec("()", "(", ")", "(", "key_parens"),
        SymbolKeySpec("[]", "[", "]", "[", "key_brackets"),
        SymbolKeySpec("{}", "{", "}", "{", "key_braces"),
        SymbolKeySpec("\"\"", "\"", "\"", "\"\"\"\"\"\"", "key_dquote"),
        SymbolKeySpec("''", "'", "'", "''''''", "key_squote"),
        SymbolKeySpec(":", ":", null, ";", "key_colon"),
        SymbolKeySpec("=", "=", null, "==", "key_equals"),
        SymbolKeySpec("_", "_", null, "-", "key_underscore"),
        SymbolKeySpec("#", "#", null, "@", "key_hash"),
        SymbolKeySpec(".", ".", null, ",", "key_dot"),
        SymbolKeySpec(",", ", ", null, ";", "key_comma")
    )
}

private fun snippetsFor(language: LanguageId): List<SnippetKeySpec> = when (language) {
    LanguageId.HTML -> listOf(
        SnippetKeySpec("! HTML5", EmmetEngine.HTML5_BOILERPLATE, 0),
        SnippetKeySpec("div.box", "<div class=\"box\"></div>", 6),
        SnippetKeySpec("a", "<a href=\"#\"></a>", 4),
        SnippetKeySpec("img", "<img src=\"\" alt=\"\" loading=\"lazy\">", 24),
        SnippetKeySpec("input", "<input type=\"text\" placeholder=\"\">", 2),
        SnippetKeySpec("button", "<button type=\"button\"></button>", 9),
        SnippetKeySpec("script", "<script src=\"script.js\"></script>", 9),
        SnippetKeySpec("link:css", "<link rel=\"stylesheet\" href=\"style.css\">", 0)
    )
    LanguageId.CSS -> listOf(
        SnippetKeySpec("flex", "display: flex;\njustify-content: center;\nalign-items: center;", 0),
        SnippetKeySpec("grid", "display: grid;\ngrid-template-columns: repeat(auto-fit, minmax(220px, 1fr));\ngap: 16px;", 0),
        SnippetKeySpec("glass", "background: rgba(255, 255, 255, 0.12);\nbackdrop-filter: blur(18px);\nborder: 1px solid rgba(255, 255, 255, 0.22);\nborder-radius: 16px;", 0),
        SnippetKeySpec("@media", "@media (max-width: 768px) {\n    \n}", 2),
        SnippetKeySpec("@keyframes", "@keyframes fadeIn {\n    from { opacity: 0; }\n    to { opacity: 1; }\n}", 0),
        SnippetKeySpec(":root", ":root {\n    --accent: #5ac8fa;\n}", 0)
    )
    LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> listOf(
        SnippetKeySpec("log()", "console.log()", 1),
        SnippetKeySpec("qs()", "document.querySelector(\"\")", 2),
        SnippetKeySpec("const", "const  = ", 3),
        SnippetKeySpec("fn", "function () {\n    \n}", 11),
        SnippetKeySpec("=>", "() => {\n    \n}", 2),
        SnippetKeySpec("fetch", "const res = await fetch(\"\");\nconst data = await res.json();", 34),
        SnippetKeySpec("onClick", "addEventListener(\"click\", () => {\n    \n});", 4)
    )
    else -> listOf(
        SnippetKeySpec("print()", "print()", 1),
        SnippetKeySpec("input()", "input(\"\")", 2),
        SnippetKeySpec("def", "def func():\n    ", 0),
        SnippetKeySpec("for", "for i in range():\n    ", 6),
        SnippetKeySpec("if", "if :\n    ", 6),
        SnippetKeySpec("elif", "elif :\n    ", 6),
        SnippetKeySpec("else", "else:\n    ", 0),
        SnippetKeySpec("while", "while :\n    ", 6),
        SnippetKeySpec("class", "class MyClass:\n    def __init__(self):\n        ", 0),
        SnippetKeySpec("import", "import ", 0),
        SnippetKeySpec("from", "from  import ", 8),
        SnippetKeySpec("try", "try:\n    \nexcept Exception as e:\n    print(e)", 32),
        SnippetKeySpec("with", "with open(\"\", \"r\") as f:\n    ", 18),
        SnippetKeySpec("return", "return ", 0)
    )
}

@Composable
fun SmartCodingKeyboardToolbar(
    language: LanguageId,
    completions: List<CompletionItem>,
    emmetPreview: EmmetEngine.EmmetPreview?,
    hapticEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onInsertPair: (open: String, close: String) -> Unit,
    onInsertText: (text: String, cursorBack: Int) -> Unit,
    onApplyCompletion: (CompletionItem) -> Unit,
    onExpandEmmet: (EmmetEngine.EmmetPreview) -> Unit,
    onOpenCssTools: () -> Unit,
    onTab: () -> Unit,
    onShiftTab: () -> Unit,
    onEnter: () -> Unit,
    onBackspace: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleComment: () -> Unit,
    onPrimaryExecute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val haptic = LocalHapticFeedback.current
    val symbolKeys = remember(language) { symbolsFor(language) }
    val snippetKeys = remember(language) { snippetsFor(language) }
    val isWebLang = language == LanguageId.HTML || language == LanguageId.CSS || language == LanguageId.JAVASCRIPT

    fun tick() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.surfaceGlassElevated)
            .border(0.5.dp, tokens.dividerColor)
            .padding(vertical = 4.dp)
            .testTag("smart_coding_keyboard")
    ) {
        // Row 1: Emmet Expand Pill + Context-aware IntelliSense OR Language Snippets + Quick Action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (emmetPreview != null) {
                    GlassKeyChip(
                        onClick = { tick(); onExpandEmmet(emmetPreview) },
                        highlighted = true,
                        modifier = Modifier.testTag("emmet_expand_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Expand Emmet", tint = accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Emmet: ${emmetPreview.abbreviation}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                    }
                }

                if (language == LanguageId.CSS) {
                    GlassKeyChip(
                        onClick = { tick(); onOpenCssTools() },
                        highlighted = true,
                        modifier = Modifier.testTag("css_visual_tools_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Palette, contentDescription = "CSS Color & Gradient Tool", tint = accent, modifier = Modifier.size(14.dp))
                            Text("CSS Studio", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }

                if (completions.isNotEmpty()) {
                    completions.forEach { item ->
                        GlassKeyChip(
                            onClick = { tick(); onApplyCompletion(item) },
                            highlighted = true,
                            modifier = Modifier.testTag("autocomplete_${item.label}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.kind.badge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = item.label,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = tokens.strongText
                                )
                            }
                        }
                    }
                } else {
                    snippetKeys.forEach { snp ->
                        GlassKeyChip(
                            onClick = { tick(); onInsertText(snp.insertText, snp.cursorBack) },
                            modifier = Modifier.testTag("snippet_${snp.label}")
                        ) {
                            Text(
                                text = snp.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.strongText
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            GlassKeyChip(
                onClick = { tick(); onPrimaryExecute() },
                highlighted = true,
                modifier = Modifier.testTag("toolbar_run_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isWebLang) Icons.Rounded.Public else Icons.Rounded.PlayArrow,
                        contentDescription = if (isWebLang) "Preview web" else "Run script",
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isWebLang) "Live" else "Run",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Row 2: Language-Aware Symbols, Navigation Arrows, Undo/Redo, Comment, Enter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconKey(
                icon = Icons.AutoMirrored.Rounded.KeyboardTab,
                contentDescription = "Tab indent or expand Emmet",
                onClick = {
                    tick()
                    if (emmetPreview != null) onExpandEmmet(emmetPreview) else onTab()
                },
                onLongClick = { tick(); onShiftTab() },
                modifier = Modifier.testTag("key_tab")
            )
            GlassKeyChip(
                onClick = { tick(); onShiftTab() },
                modifier = Modifier.testTag("key_shift_tab")
            ) {
                Text("⇧Tab", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = tokens.subtleText)
            }

            symbolKeys.forEach { key ->
                GlassKeyChip(
                    onClick = {
                        tick()
                        if (key.closePair != null) onInsertPair(key.primaryInsert, key.closePair)
                        else onInsertText(key.primaryInsert, 0)
                    },
                    onLongClick = key.secondaryLongPress?.let { sec ->
                        { tick(); onInsertText(sec, 0) }
                    },
                    modifier = Modifier.testTag(key.tag)
                ) {
                    Text(
                        text = key.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.strongText
                    )
                }
            }

            GlassIconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Cursor left", { tick(); onMoveLeft() })
            GlassIconKey(Icons.AutoMirrored.Rounded.ArrowForward, "Cursor right", { tick(); onMoveRight() })
            GlassIconKey(Icons.Rounded.ArrowUpward, "Cursor up", { tick(); onMoveUp() })
            GlassIconKey(Icons.Rounded.ArrowDownward, "Cursor down", { tick(); onMoveDown() })
            GlassIconKey(
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) tokens.strongText else tokens.subtleText.copy(alpha = 0.4f),
                onClick = { if (canUndo) { tick(); onUndo() } }
            )
            GlassIconKey(
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) tokens.strongText else tokens.subtleText.copy(alpha = 0.4f),
                onClick = { if (canRedo) { tick(); onRedo() } }
            )
            GlassKeyChip(onClick = { tick(); onToggleComment() }) {
                Text("//#", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = tokens.strongText)
            }
            GlassIconKey(Icons.AutoMirrored.Rounded.Backspace, "Smart backspace", { tick(); onBackspace() })
            GlassIconKey(Icons.AutoMirrored.Rounded.KeyboardReturn, "Smart enter", { tick(); onEnter() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassKeyChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "keyScale"
    )
    val bg = if (highlighted) accent.copy(alpha = 0.16f) else tokens.surfaceGlass
    val borderCol = if (highlighted) accent.copy(alpha = 0.45f) else tokens.borderTop.copy(alpha = 0.6f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(0.75.dp, borderCol, RoundedCornerShape(9.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = accent),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 9.dp)
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassIconKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalGlassTokens.current.strongText,
    onLongClick: (() -> Unit)? = null
) {
    GlassKeyChip(onClick = onClick, onLongClick = onLongClick, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}
