package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CodeComment
import com.example.ui.theme.CodeEditorBg
import com.example.ui.theme.CodeEditorGutter
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeNumber
import com.example.ui.theme.CodeString
import com.example.ui.theme.CodeText
import com.example.ui.theme.JetBrainsMonoFontFamily

private val KEYWORDS = setOf(
    "def", "return", "if", "elif", "else", "for", "while", "in", "import", "from", "class",
    "pass", "print", "async", "await", "yield", "True", "False", "None",
    "const", "let", "var", "function", "export", "default", "true", "false", "null",
    "int", "float", "double", "char", "void", "bool", "boolean", "public", "static",
    "String", "System", "include", "std", "SELECT", "FROM", "WHERE", "ORDER", "BY",
    "GROUP", "CREATE", "TABLE", "INSERT", "INTO", "VALUES", "echo", "interface", "type"
)

fun highlightCodeSyntax(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    addStyle(SpanStyle(color = CodeText), 0, code.length)

    // Numbers
    Regex("\\b\\d+(\\.\\d+)?\\b").findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeNumber), m.range.first, m.range.last + 1)
    }
    // Keywords
    Regex("\\b[A-Za-z_][A-Za-z0-9_]*\\b").findAll(code).forEach { m ->
        if (m.value in KEYWORDS) {
            addStyle(SpanStyle(color = CodeKeyword, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
        }
    }
    // Strings
    Regex("(\"[^\"\\n]*\"|'[^'\\n]*'|`[^`\\n]*`)").findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeString), m.range.first, m.range.last + 1)
    }
    // Comments (#, //, --)
    Regex("(#.*|//.*|--.*)").findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeComment), m.range.first, m.range.last + 1)
    }
}

@Composable
fun SyntaxHighlightedCodeBlock(
    code: String,
    modifier: Modifier = Modifier
) {
    val lines = remember(code) { code.lines() }
    val highlighted = remember(code) { highlightCodeSyntax(code) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CodeEditorBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .background(CodeEditorGutter)
                    .padding(vertical = 12.dp, horizontal = 10.dp)
            ) {
                lines.forEachIndexed { idx, _ ->
                    Text(
                        text = "${idx + 1}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = CodeComment
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = highlighted,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Color(0xFFE2E8F0),
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
            )
        }
    }
}
