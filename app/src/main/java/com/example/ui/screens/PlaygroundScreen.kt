package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.remote.CodeExecutionResult
import com.example.data.remote.PlaygroundLanguage
import com.example.i18n.AppStrings
import com.example.model.AiCodeDebugResult
import com.example.model.SavedSnippet
import com.example.ui.components.SyntaxHighlightedCodeBlock
import com.example.ui.components.highlightCodeSyntax
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CodeComment
import com.example.ui.theme.CodeEditorBg
import com.example.ui.theme.CodeEditorGutter
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VioletGem

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaygroundScreen(
    strings: AppStrings,
    selectedLang: PlaygroundLanguage,
    code: String,
    isRunning: Boolean,
    output: CodeExecutionResult?,
    savedSnippets: List<SavedSnippet>,
    onSelectLanguage: (PlaygroundLanguage) -> Unit,
    onCodeChange: (String) -> Unit,
    onRunCode: () -> Unit,
    onResetCode: () -> Unit,
    onClearOutput: () -> Unit,
    onSaveSnippet: (String) -> Unit,
    onLoadSnippet: (SavedSnippet) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    aiEnabled: Boolean = true,
    aiBusy: Boolean = false,
    aiLineNotes: List<String> = emptyList(),
    aiDebugResult: AiCodeDebugResult? = null,
    onAiExplainCode: () -> Unit = {},
    onAiDebugCode: () -> Unit = {},
    onClearAiAssist: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSavedSheet by remember { mutableStateOf(false) }
    var snippetTitle by remember { mutableStateOf("") }
    var webPreviewTrigger by remember { mutableStateOf(code) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.playgroundTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = { showSavedSheet = true }, modifier = Modifier.testTag("open_saved_snippets")) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = strings.savedSnippets)
                    }
                    IconButton(onClick = { showSaveDialog = true }, modifier = Modifier.testTag("save_snippet_button")) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = strings.saveSnippet)
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            onShowMessage("Code copied to clipboard")
                        },
                        modifier = Modifier.testTag("copy_code_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = strings.copyCode)
                    }
                    IconButton(onClick = onResetCode, modifier = Modifier.testTag("reset_code_button")) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = strings.resetCode)
                    }
                }
            }

            // Language Selector Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PlaygroundLanguage.entries, key = { it.id }) { lang ->
                    FilterChip(
                        selected = lang == selectedLang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.label) },
                        modifier = Modifier.testTag("pg_lang_${lang.id}")
                    )
                }
            }

            // Sample Programs Strip
            if (selectedLang.samples.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectedLang.samples) { (sampleTitle, sampleCode) ->
                        OutlinedButton(
                            onClick = { onCodeChange(sampleCode) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Sample: $sampleTitle", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Mobile Symbol Quick-Insert Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("    ", "()", "{}", "[]", "=", "\"\"", ":", ";", "<>").forEach { sym ->
                    Surface(
                        onClick = { onCodeChange(code + sym) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (sym == "    ") "TAB" else sym,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Code Editor with Line Numbers & Live Syntax Highlight Overlay
            val lines = remember(code) { code.lines().ifEmpty { listOf("") } }
            val highlighted = remember(code) { highlightCodeSyntax(code) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CodeEditorBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier
                            .background(CodeEditorGutter)
                            .padding(vertical = 12.dp, horizontal = 10.dp)
                    ) {
                        lines.forEachIndexed { i, _ ->
                            Text(
                                text = "${i + 1}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = CodeComment
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(12.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        // Syntax-colored preview layer + transparent cursor-editable BasicTextField
                        Text(
                            text = highlighted,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                        BasicTextField(
                            value = code,
                            onValueChange = { next ->
                                // Simple auto-indent on newline
                                val updated = if (next.length == code.length + 1 && next.endsWith("\n")) {
                                    val prevLine = code.substringAfterLast("\n")
                                    val indent = prevLine.takeWhile { it == ' ' }
                                    val extra = if (prevLine.trimEnd().endsWith(":") || prevLine.trimEnd().endsWith("{")) "    " else ""
                                    next + indent + extra
                                } else next
                                onCodeChange(updated)
                            },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = Color.Transparent
                            ),
                            cursorBrush = SolidColor(EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("playground_code_editor")
                        )
                    }
                }
            }

            // Run & Clear Output Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (selectedLang.isWebPreview) {
                            webPreviewTrigger = code
                        }
                        onRunCode()
                    },
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF022C22)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("run_code_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF022C22), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.runCode, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onClearOutput,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_output_button")
                ) {
                    Icon(Icons.Filled.ClearAll, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.clearOutput)
                }
            }

            if (aiEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAiExplainCode,
                        enabled = !aiBusy && code.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pg_ai_explain_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletGem, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.explainLineByLine, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onAiDebugCode,
                        enabled = !aiBusy && code.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pg_ai_debug_btn")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.aiFixError, maxLines = 1)
                    }
                }
            }

            // Live Web Preview OR Real Sandbox Output
            if (selectedLang.isWebPreview) {
                Text(strings.livePreview, style = MaterialTheme.typography.titleMedium, color = CyanSecondary)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                            }
                        },
                        update = { webView ->
                            webView.loadDataWithBaseURL(null, webPreviewTrigger, "text/html", "utf-8", null)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Text(strings.consoleOutput, style = MaterialTheme.typography.titleMedium)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (output == null) {
                            Text(
                                text = "Tap Run to execute ${selectedLang.label} in the isolated sandbox.",
                                color = CodeComment,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp
                            )
                        } else {
                            if (output.errorMessage != null) {
                                Text(
                                    text = output.errorMessage,
                                    color = CoralHeart,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp
                                )
                            }
                            if (output.stdout.isNotBlank()) {
                                Text(
                                    text = output.stdout,
                                    color = EmeraldPrimary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp
                                )
                            }
                            if (output.stderr.isNotBlank()) {
                                Text(
                                    text = output.stderr,
                                    color = CoralHeart,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp
                                )
                            }
                            if (output.exitCode != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Exit code: ${output.exitCode}",
                                    color = CodeComment,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            if (aiBusy) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VioletGem.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VioletGem)
                        Spacer(Modifier.width(10.dp))
                        Text("Lingo Assistant analyzing your ${selectedLang.label} code...", color = VioletGem)
                    }
                }
            }

            if (aiLineNotes.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = VioletGem.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.explainLineByLine,
                                style = MaterialTheme.typography.titleSmall,
                                color = VioletGem,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onClearAiAssist) { Text("Dismiss") }
                        }
                        aiLineNotes.forEach { note ->
                            Text(text = "• $note", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (aiDebugResult != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Lingo Assistant • Debug Report",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberGold,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onClearAiAssist) { Text("Dismiss") }
                        }
                        Text(aiDebugResult.diagnosis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        aiDebugResult.stepByStepExplanation.forEach { step ->
                            Text("• $step", style = MaterialTheme.typography.bodySmall)
                        }
                        if (aiDebugResult.fixedCode.isNotBlank()) {
                            SyntaxHighlightedCodeBlock(code = aiDebugResult.fixedCode)
                            Button(
                                onClick = {
                                    onCodeChange(aiDebugResult.fixedCode)
                                    onShowMessage("Fixed code applied to editor!")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF022C22)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pg_apply_ai_fix_btn")
                            ) {
                                Text(strings.applyAiFix, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (aiDebugResult.keyTakeaway.isNotBlank()) {
                            Text(
                                text = "Takeaway: ${aiDebugResult.keyTakeaway}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(strings.saveSnippet) },
            text = {
                OutlinedTextField(
                    value = snippetTitle,
                    onValueChange = { snippetTitle = it },
                    label = { Text("Snippet Title") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSnippet(snippetTitle)
                    snippetTitle = ""
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSavedSheet) {
        ModalBottomSheet(onDismissRequest = { showSavedSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(strings.savedSnippets, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                if (savedSnippets.isEmpty()) {
                    Text("No saved snippets yet. Save code from the editor!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedSnippets, key = { it.id }) { snip ->
                            Card(
                                onClick = {
                                    onLoadSnippet(snip)
                                    showSavedSheet = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(snip.title, style = MaterialTheme.typography.titleMedium)
                                        Text(snip.language.uppercase(), style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                                    }
                                    IconButton(onClick = { onDeleteSnippet(snip.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete snippet", tint = CoralHeart)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
