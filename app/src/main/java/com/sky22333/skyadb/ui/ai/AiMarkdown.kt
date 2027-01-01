package com.sky22333.skyadb.ui.ai

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sky22333.skyadb.ui.theme.isDarkColorScheme
import com.sky22333.skyadb.ui.theme.successColor
import com.sky22333.skyadb.ui.theme.warningColor
import com.swmansion.enriched.markdown.compose.MarkdownStyle
import com.swmansion.enriched.markdown.compose.markdownStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Full Markdown theme resolved from the Miuix color scheme. Every block (headings, paragraphs,
 * inline code, code blocks, quotes, lists, task lists, tables, rules and highlights) receives
 * explicit theme colors so dark mode never falls back to the library's light defaults.
 */
@Composable
internal fun rememberAiMarkdownStyle(): MarkdownStyle {
    val colors = MiuixTheme.colorScheme
    val surface = colors.surface
    val onSurface = colors.onSurface
    val surfaceContainer = colors.surfaceContainer
    val surfaceContainerHigh = colors.surfaceContainerHigh
    val primary = colors.primary
    val onPrimary = colors.onPrimary
    val outline = colors.outline
    val error = colors.error
    val summary = colors.onSurfaceVariantSummary
    val dark = isDarkColorScheme()
    val success = successColor()
    val warning = warningColor()
    return remember(
        surface, onSurface, surfaceContainer, surfaceContainerHigh, primary, onPrimary,
        outline, error, summary, dark, success, warning,
    ) {
        val ink = onSurface
        val subtleBorder = outline.copy(alpha = if (dark) 0.30f else 0.22f)
        val inlineCodeBackground = onSurface.copy(alpha = if (dark) 0.12f else 0.07f)
        val tableHeader = onSurface.copy(alpha = if (dark) 0.10f else 0.06f)
        markdownStyle {
            paragraph {
                fontSize = 16.sp
                lineHeight = 25.sp
                color = ink
                marginBottom = 10.dp
            }
            h1 {
                fontSize = 22.sp
                lineHeight = 30.sp
                fontWeight = FontWeight.Bold
                color = ink
                marginTop = 10.dp
                marginBottom = 8.dp
            }
            h2 {
                fontSize = 20.sp
                lineHeight = 28.sp
                fontWeight = FontWeight.Bold
                color = ink
                marginTop = 10.dp
                marginBottom = 6.dp
            }
            h3 {
                fontSize = 18.sp
                lineHeight = 26.sp
                fontWeight = FontWeight.Bold
                color = ink
                marginTop = 8.dp
                marginBottom = 6.dp
            }
            h4 {
                fontSize = 17.sp
                lineHeight = 24.sp
                fontWeight = FontWeight.SemiBold
                color = ink
                marginTop = 8.dp
                marginBottom = 4.dp
            }
            h5 {
                fontSize = 16.sp
                lineHeight = 23.sp
                fontWeight = FontWeight.SemiBold
                color = ink
                marginTop = 6.dp
                marginBottom = 4.dp
            }
            h6 {
                fontSize = 14.sp
                lineHeight = 20.sp
                fontWeight = FontWeight.SemiBold
                color = summary
                marginTop = 6.dp
                marginBottom = 4.dp
            }
            strong {
                color = ink
                fontWeight = FontWeight.Bold
            }
            emphasis {
                color = ink
            }
            link {
                color = primary
                textDecoration = TextDecoration.Underline
            }
            code {
                fontSize = 14.sp
                fontFamily = FontFamily.Monospace
                color = ink
                backgroundColor = inlineCodeBackground
                borderColor = Color.Transparent
            }
            codeBlock {
                fontSize = 13.sp
                lineHeight = 20.sp
                fontFamily = FontFamily.Monospace
                color = ink
                backgroundColor = surfaceContainerHigh
                borderColor = subtleBorder
                borderWidth = 0.5.dp
                cornerRadius = 12.dp
                padding = 12.dp
                marginTop = 6.dp
                marginBottom = 12.dp
            }
            blockquote {
                fontSize = 15.sp
                lineHeight = 23.sp
                color = ink.copy(alpha = 0.88f)
                backgroundColor = surfaceContainer
                borderColor = outline.copy(alpha = 0.65f)
                borderWidth = 3.dp
                gapWidth = 12.dp
                cornerRadius = 10.dp
                padding = 10.dp
                marginTop = 4.dp
                marginBottom = 12.dp
                admonitions {
                    note {
                        color = primary
                        backgroundColor = primary.copy(alpha = 0.10f)
                    }
                    tip {
                        color = success
                        backgroundColor = success.copy(alpha = 0.10f)
                    }
                    important {
                        color = Color(0xFF8B5CF6)
                        backgroundColor = Color(0xFF8B5CF6).copy(alpha = 0.10f)
                    }
                    warning {
                        color = warning
                        backgroundColor = warning.copy(alpha = 0.12f)
                    }
                    caution {
                        color = error
                        backgroundColor = error.copy(alpha = 0.10f)
                    }
                }
            }
            list {
                fontSize = 16.sp
                lineHeight = 25.sp
                color = ink
                bulletColor = summary
                markerColor = summary
                bulletSize = 6.dp
                gapWidth = 10.dp
                marginStart = 20.dp
                marginTop = 2.dp
                marginBottom = 10.dp
            }
            taskList {
                checkedColor = primary
                borderColor = outline
                checkmarkColor = onPrimary
                checkedTextColor = ink
                checkedStrikethrough = false
                checkboxSize = 16.dp
                checkboxCornerRadius = 4.dp
            }
            table {
                fontSize = 14.sp
                lineHeight = 21.sp
                color = ink
                headerTextColor = ink
                headerBackgroundColor = tableHeader
                rowEvenBackgroundColor = surfaceContainer
                rowOddBackgroundColor = surfaceContainerHigh
                borderColor = subtleBorder
                borderWidth = 1.dp
                cornerRadius = 10.dp
                cellPaddingHorizontal = 10.dp
                cellPaddingVertical = 8.dp
                marginTop = 6.dp
                marginBottom = 12.dp
            }
            thematicBreak {
                color = subtleBorder
                height = 1.dp
                marginTop = 16.dp
                marginBottom = 16.dp
            }
            spoiler {
                color = onSurface.copy(alpha = 0.60f)
            }
            highlight {
                color = ink
                backgroundColor = warning.copy(alpha = 0.30f)
            }
        }
    }
}

// MD4C treats a table immediately following a paragraph as part of that paragraph.
// Insert only the missing block boundary for a recognizable top-level GFM table.
internal fun separateMarkdownTables(markdown: String): String {
    if ('|' !in markdown || '-' !in markdown) return markdown
    val insertions = mutableListOf<Int>()
    var fenceChar = '\u0000'
    var fenceLength = 0
    var lineStart = 0
    var previousStart = -1
    var beforePrevious = ""
    var previous = ""
    while (lineStart < markdown.length) {
        val end = markdown.indexOf('\n', lineStart).let { if (it < 0) markdown.length else it }
        val line = markdown.substring(lineStart, end).removeSuffix("\r")
        val trimmed = line.trimStart(' ')
        val indent = line.length - trimmed.length
        val marker = trimmed.firstOrNull()
        val markerCount = if (marker == '`' || marker == '~') trimmed.takeWhile { it == marker }.length else 0
        if (indent <= 3 && markerCount >= 3) {
            if (fenceChar == '\u0000') { fenceChar = marker!!; fenceLength = markerCount }
            else if (marker == fenceChar && markerCount >= fenceLength && trimmed.drop(markerCount).isBlank()) fenceChar = '\u0000'
        } else if (fenceChar == '\u0000' && previousStart >= 0 && beforePrevious.isNotBlank() &&
            !beforePrevious.trimStart().startsWith('>') && !beforePrevious.trimStart().startsWith('|') &&
            isTableDelimiter(line) && tableColumnCount(previous) == tableColumnCount(line) && tableColumnCount(line) >= 1) {
            insertions.add(previousStart)
        }
        beforePrevious = previous
        previous = line
        previousStart = lineStart
        lineStart = if (end == markdown.length) markdown.length else end + 1
    }
    if (insertions.isEmpty()) return markdown
    return buildString(markdown.length + insertions.size) {
        var start = 0
        for (offset in insertions) { append(markdown, start, offset); append('\n'); start = offset }
        append(markdown, start, markdown.length)
    }
}

private val tableDelimiter = Regex("^ {0,3}\\|?\\s*:?-+:?\\s*(?:\\|\\s*:?-+:?\\s*)*\\|?\\s*$")
private fun isTableDelimiter(line: String): Boolean = '|' in line && tableDelimiter.matches(line)

// Ignore pipes escaped or inside code spans; trailing and leading pipes are optional in GFM.
private fun tableColumnCount(line: String): Int {
    if (line.startsWith("    ") || line.startsWith('\t')) return 0
    val text = line.trim()
    if (text.isEmpty() || text.startsWith('>')) return 0
    var pipes = 0
    var firstPipe = -1
    var lastPipe = -1
    var codeTicks = 0
    var i = 0
    while (i < text.length) {
        when (text[i]) {
            '\\' -> { i += 2; continue }
            '`' -> {
                val start = i
                while (i < text.length && text[i] == '`') i++
                val count = i - start
                if (codeTicks == 0) codeTicks = count else if (codeTicks == count) codeTicks = 0
                continue
            }
            '|' -> if (codeTicks == 0) { if (firstPipe < 0) firstPipe = i; lastPipe = i; pipes++ }
        }
        i++
    }
    if (pipes == 0) return 0
    return pipes + 1 - (if (firstPipe == 0) 1 else 0) - (if (lastPipe == text.lastIndex) 1 else 0)
}
