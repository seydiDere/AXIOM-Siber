package com.axiom.siber

import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan

object AnsiParser {

    private val ansiRegex = Regex("\u001B\\[([0-9;]*)m")

    private val colors = mapOf(
        30 to "#555555", 31 to "#FF5555", 32 to "#50FA7B",
        33 to "#F1FA8C", 34 to "#6272A4", 35 to "#FF79C6",
        36 to "#8BE9FD", 37 to "#F8F8F2",
        90 to "#44475A", 91 to "#FF6E6E", 92 to "#69FF94",
        93 to "#FFFFA5", 94 to "#D6ACFF", 95 to "#FF92DF",
        96 to "#A4FFFF", 97 to "#FFFFFF"
    )

    private val boldRegex = Regex("\u001B\\[1m")
    private val resetRegex = Regex("\u001B\\[0?m")
    private val allAnsi = Regex("\u001B\\[[0-9;]*[A-Za-z]")

    fun parse(input: String): CharSequence {
        val cleaned = input.replace("\r", "")
        if (!cleaned.contains('\u001B')) return cleaned

        val sb = SpannableStringBuilder()
        var lastIndex = 0

        for (match in ansiRegex.findAll(cleaned)) {
            if (match.range.first > lastIndex) {
                sb.append(cleaned.substring(lastIndex, match.range.first))
            }

            val codes = match.groupValues[1].split(';').filter { it.isNotEmpty() }
            if (codes.isEmpty() || codes.contains("0")) {
                sb.append("")
            } else {
                for (code in codes) {
                    val colorHex = colors[code.toIntOrNull() ?: -1]
                    if (colorHex != null) {
                        val start = sb.length
                        val next = findNextAnsiEnd(cleaned, match.range.last + 1)
                        val text = cleaned.substring(match.range.last + 1, next)
                        sb.append(text)
                        sb.setSpan(
                            ForegroundColorSpan(Color.parseColor(colorHex)),
                            start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        lastIndex = next
                        break
                    }
                }
            }
            if (match.range.last + 1 > lastIndex) lastIndex = match.range.last + 1
        }

        if (lastIndex < cleaned.length) {
            sb.append(allAnsi.replace(cleaned.substring(lastIndex), ""))
        }

        return if (sb.isEmpty()) cleaned.replace(allAnsi, "") else sb
    }

    private fun findNextAnsiEnd(text: String, start: Int): Int {
        val idx = text.indexOf('\u001B', start)
        return if (idx == -1) text.length else idx
    }

    fun stripAnsi(input: String): String = allAnsi.replace(input, "")
}
