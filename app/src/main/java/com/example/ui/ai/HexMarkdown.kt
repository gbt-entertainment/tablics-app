package com.example.ui.ai

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

private val InlineMarkdownRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`|\\*[^*\\n]+\\*)")

fun parseHexMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        for (match in InlineMarkdownRegex.findAll(text)) {
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(token.substring(2, token.length - 2))
                    pop()
                }
                token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                    pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium))
                    append(token.substring(1, token.length - 1))
                    pop()
                }
                token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(token.substring(1, token.length - 1))
                    pop()
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
