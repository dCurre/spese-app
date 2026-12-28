package com.dcapps.spese.feature.update

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

private val BOLD = Regex("""\*\*(.+?)\*\*""")

/** Riga del CHANGELOG con i `**grassetti**` markdown resi in grassetto (asterischi tolti). */
internal fun changelogLine(line: String): AnnotatedString = buildAnnotatedString {
    var last = 0
    BOLD.findAll(line).forEach { m ->
        append(line, last, m.range.first)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.groupValues[1]) }
        last = m.range.last + 1
    }
    append(line, last, line.length)
}
