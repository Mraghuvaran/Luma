package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary

/**
 * Rich Markdown renderer for Gemini and Agent responses in Compose.
 * Supports headings, code blocks with syntax styling & copy, lists, blockquotes,
 * tables, horizontal rules, and inline bold/italic/code/link formatting.
 */
@Composable
fun LumaMarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = LumaTextPrimary,
    codeBackgroundColor: Color = LumaDeepNavy,
    accentColor: Color = LumaCyan
) {
    val context = LocalContext.current
    val parsedBlocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val textMutedColor = LumaTextMuted
    val textSecondaryColor = LumaTextSecondary
    val borderSubtleColor = LumaBorderSubtle
    val surfaceElevatedColor = LumaSurfaceElevated

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        parsedBlocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val (fontFamily, fontSize, color, topSpace) = when (block.level) {
                        1 -> Quad(EditorialSerifFontFamily, 18.sp, accentColor, 8.dp)
                        2 -> Quad(EditorialSansFontFamily, 15.sp, LumaMint, 6.dp)
                        3 -> Quad(EditorialSansFontFamily, 13.5.sp, textColor, 4.dp)
                        else -> Quad(EditorialSansFontFamily, 12.5.sp, textColor, 2.dp)
                    }
                    if (topSpace > 0.dp) Spacer(modifier = Modifier.height(topSpace))
                    val headingText = remember(block.text, accentColor, textColor) {
                        parseInlineFormatting(block.text, accentColor, textColor)
                    }
                    Text(
                        text = headingText,
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = fontSize,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    val paragraphText = remember(block.text, accentColor, textColor) {
                        parseInlineFormatting(block.text, accentColor, textColor)
                    }
                    Text(
                        text = paragraphText,
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = textColor
                        )
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp, end = 8.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        val bulletText = remember(block.text, accentColor, textColor) {
                            parseInlineFormatting(block.text, accentColor, textColor)
                        }
                        Text(
                            text = bulletText,
                            style = TextStyle(
                                fontFamily = EditorialSansFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = textColor
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = TextStyle(
                                fontFamily = EditorialMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            ),
                            modifier = Modifier.width(22.dp)
                        )
                        val numberedText = remember(block.text, accentColor, textColor) {
                            parseInlineFormatting(block.text, accentColor, textColor)
                        }
                        Text(
                            text = numberedText,
                            style = TextStyle(
                                fontFamily = EditorialSansFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = textColor
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(codeBackgroundColor)
                            .border(1.dp, borderSubtleColor, RoundedCornerShape(8.dp))
                    ) {
                        // Header bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(surfaceElevatedColor)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = block.language.ifBlank { "code" }.lowercase(),
                                style = TextStyle(
                                    fontFamily = EditorialMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = textMutedColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Code", block.code))
                                    Toast.makeText(context, "Code copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy code",
                                    tint = textMutedColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        // Code contents
                        val codeText = codeTextColor(codeBackgroundColor, accentColor)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = block.code,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = codeText
                                )
                            )
                        }
                    }
                }

                is MarkdownBlock.Blockquote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(surfaceElevatedColor)
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = null,
                            tint = textMutedColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val quoteText = remember(block.text, accentColor, textSecondaryColor, codeBackgroundColor, textMutedColor) {
                            parseInlineFormatting(block.text, accentColor, textSecondaryColor, codeBackgroundColor, textMutedColor)
                        }
                        Text(
                            text = quoteText,
                            style = TextStyle(
                                fontFamily = EditorialSansFontFamily,
                                fontSize = 12.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 17.sp,
                                color = textSecondaryColor
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.HorizontalRule -> {
                    HorizontalDivider(
                        color = borderSubtleColor,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                is MarkdownBlock.Table -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaSurface)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        // Headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            block.headers.forEach { header ->
                                Text(
                                    text = header.trim(),
                                    style = TextStyle(
                                        fontFamily = EditorialMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    ),
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .width(110.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = LumaBorderSubtle)
                        // Rows
                        block.rows.forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                row.forEach { cell ->
                                    Text(
                                        text = cell.trim(),
                                        style = TextStyle(
                                            fontFamily = EditorialSansFontFamily,
                                            fontSize = 11.sp,
                                            color = LumaTextPrimary
                                        ),
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .width(110.dp)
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

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

// Compiled once at load: these run for every line of every parse pass.
private val BulletLineRegex = Regex("""^(\s*)([*+\-•])\s+(.*)$""")
private val NumberedLineRegex = Regex("""^(\s*)(\d+)[\.\)]\s+(.*)$""")
private val NumberedBreakRegex = Regex("""^\d+\.\s""")

/**
 * Code text needs a lightened accent on dark chips so it clears 4.5:1
 * (plain LumaCyan on #1E1D19 is only ~3.3:1); on light chips the full
 * accent already passes.
 */
private fun codeTextColor(background: Color, accent: Color): Color =
    if (background.luminance() < 0.4f) Color(0xFF8FB0FF) else accent

private sealed class MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
    data class BulletItem(val text: String, val indentLevel: Int = 0) : MarkdownBlock()
    data class NumberedItem(val number: String, val text: String, val indentLevel: Int = 0) : MarkdownBlock()
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock()
    data class Blockquote(val text: String) : MarkdownBlock()
    object HorizontalRule : MarkdownBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock()
}

private fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val lines = markdown.lines()
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // 1. Code block ```
        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim()
            val codeBuilder = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeBuilder.appendLine(lines[i])
                i++
            }
            // Skip closing ```
            if (i < lines.size) i++
            blocks.add(MarkdownBlock.CodeBlock(language, codeBuilder.toString().trimEnd()))
            continue
        }

        // 2. Horizontal divider
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            blocks.add(MarkdownBlock.HorizontalRule)
            i++
            continue
        }

        // 3. Headings (#, ##, ###, ####)
        if (trimmed.startsWith("#")) {
            val level = trimmed.takeWhile { it == '#' }.length
            val headingText = trimmed.drop(level).trim()
            blocks.add(MarkdownBlock.Heading(level.coerceIn(1, 4), headingText))
            i++
            continue
        }

        // 4. Blockquote (> )
        if (trimmed.startsWith(">")) {
            val quoteText = trimmed.removePrefix(">").trim()
            blocks.add(MarkdownBlock.Blockquote(quoteText))
            i++
            continue
        }

        // 5. Table (| a | b |)
        if (trimmed.startsWith("|") && trimmed.endsWith("|") && i + 1 < lines.size && lines[i + 1].contains("---")) {
            val headerCols = trimmed.split("|").filter { it.isNotBlank() }
            i += 2 // skip header and delimiter row
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|") && lines[i].trim().endsWith("|")) {
                val cols = lines[i].trim().split("|").filter { it.isNotBlank() }
                rows.add(cols)
                i++
            }
            blocks.add(MarkdownBlock.Table(headerCols, rows))
            continue
        }

        // 6. Bullet lists (*, -, +, •)
        val bulletMatch = BulletLineRegex.find(line)
        if (bulletMatch != null) {
            val indentSpaces = bulletMatch.groupValues[1].length
            val content = bulletMatch.groupValues[3]
            blocks.add(MarkdownBlock.BulletItem(content, indentSpaces / 2))
            i++
            continue
        }

        // 7. Numbered lists (1. , 2. )
        val numberedMatch = NumberedLineRegex.find(line)
        if (numberedMatch != null) {
            val indentSpaces = numberedMatch.groupValues[1].length
            val num = numberedMatch.groupValues[2]
            val content = numberedMatch.groupValues[3]
            blocks.add(MarkdownBlock.NumberedItem(num, content, indentSpaces / 2))
            i++
            continue
        }

        // 8. Regular paragraph / empty line
        if (trimmed.isNotBlank()) {
            // Collect multi-line paragraph
            val paragraphBuilder = StringBuilder(trimmed)
            i++
            while (i < lines.size) {
                val nextLine = lines[i].trim()
                if (nextLine.isBlank() ||
                    nextLine.startsWith("#") ||
                    nextLine.startsWith("```") ||
                    nextLine.startsWith(">") ||
                    nextLine.startsWith("|") ||
                    nextLine.startsWith("- ") ||
                    nextLine.startsWith("* ") ||
                    NumberedBreakRegex.containsMatchIn(nextLine)
                ) {
                    break
                }
                paragraphBuilder.append(" ").append(nextLine)
                i++
            }
            blocks.add(MarkdownBlock.Paragraph(paragraphBuilder.toString()))
            continue
        }

        i++
    }

    return blocks
}

/**
 * Parses inline formatting: **bold**, *italic*, `inline_code`, ~~strikethrough~~, [links](url)
 */
private fun parseInlineFormatting(
    text: String,
    accentColor: Color,
    defaultColor: Color,
    codeBgColor: Color = Color(0xFF1E1D19),
    mutedColor: Color = Color(0xFFA8A296)
): AnnotatedString {
    val inlineCodeColor = codeTextColor(codeBgColor, accentColor)
    return buildAnnotatedString {
        var cursor = 0
        val length = text.length

        while (cursor < length) {
            // Inline code `code`
            if (text[cursor] == '`') {
                val end = text.indexOf('`', cursor + 1)
                if (end != -1) {
                    val codeContent = text.substring(cursor + 1, end)
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = inlineCodeColor,
                            background = codeBgColor
                        )
                    )
                    append(" $codeContent ")
                    pop()
                    cursor = end + 1
                    continue
                }
            }

            // Bold + Italic ***text***
            if (cursor + 2 < length && text.substring(cursor, cursor + 3) == "***") {
                val end = text.indexOf("***", cursor + 3)
                if (end != -1) {
                    val content = text.substring(cursor + 3, end)
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = defaultColor))
                    append(content)
                    pop()
                    cursor = end + 3
                    continue
                }
            }

            // Bold **text** or __text__
            if (cursor + 1 < length && (text.substring(cursor, cursor + 2) == "**" || text.substring(cursor, cursor + 2) == "__")) {
                val marker = text.substring(cursor, cursor + 2)
                val end = text.indexOf(marker, cursor + 2)
                if (end != -1) {
                    val content = text.substring(cursor + 2, end)
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = defaultColor))
                    append(content)
                    pop()
                    cursor = end + 2
                    continue
                }
            }

            // Strikethrough ~~text~~
            if (cursor + 1 < length && text.substring(cursor, cursor + 2) == "~~") {
                val end = text.indexOf("~~", cursor + 2)
                if (end != -1) {
                    val content = text.substring(cursor + 2, end)
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = mutedColor))
                    append(content)
                    pop()
                    cursor = end + 2
                    continue
                }
            }

            // Italic *text* or _text_
            if (text[cursor] == '*' || text[cursor] == '_') {
                val marker = text[cursor]
                val end = text.indexOf(marker, cursor + 1)
                if (end != -1 && end > cursor + 1 && !text.substring(cursor + 1, end).contains("\n")) {
                    val content = text.substring(cursor + 1, end)
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = defaultColor))
                    append(content)
                    pop()
                    cursor = end + 1
                    continue
                }
            }

            // Links [title](url)
            if (text[cursor] == '[') {
                val closeBracket = text.indexOf(']', cursor + 1)
                if (closeBracket != -1 && closeBracket + 1 < length && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen != -1) {
                        val linkText = text.substring(cursor + 1, closeBracket)
                        pushStyle(SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold))
                        append(linkText)
                        pop()
                        cursor = closeParen + 1
                        continue
                    }
                }
            }

            // Normal character
            append(text[cursor])
            cursor++
        }
    }
}
