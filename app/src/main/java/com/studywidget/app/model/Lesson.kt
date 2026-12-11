package com.studywidget.app.model

import com.studywidget.app.data.IconStyle
import com.studywidget.app.data.NumberingMode
import java.util.UUID

data class Lesson(
    val id: String = UUID.randomUUID().toString(),
    val number: Int,
    val subject: String,
    val startTime: String,
    val endTime: String
) {
    fun startMinutes(): Int = parseMinutes(startTime)
    fun endMinutes(): Int = parseMinutes(endTime)
    fun timeRange(): String = "$startTime-$endTime"

    fun displayTitle(
        numberingMode: NumberingMode = NumberingMode.NUMBERS,
        iconStyle: IconStyle = IconStyle.NONE
    ): String {
        val prefix = when (numberingMode) {
            NumberingMode.NUMBERS -> "$number. "
            NumberingMode.DOTS -> "• "
        }
        val icon = if (iconStyle == IconStyle.SUBJECT_ICONS) "${subjectIcon(subject)} " else ""
        return "$icon$prefix$subject"
    }

    companion object {
        fun parseMinutes(hhMm: String): Int {
            val parts = hhMm.trim().split(":")
            if (parts.size != 2) return 0
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            return h * 60 + m
        }

        fun subjectIcon(subject: String): String {
            val s = subject.lowercase()
            return when {
                "матем" in s || "алгебр" in s || "геометр" in s -> "∑"
                "физик" in s -> "⚡"
                "информ" in s -> "⌘"
                "географ" in s -> "◎"
                "биолог" in s -> "❀"
                "истор" in s -> "◈"
                "англ" in s -> "Aa"
                "литер" in s || "літар" in s -> "☰"
                "русск" in s || "белар" in s -> "✎"
                "физ" in s || "здоров" in s -> "★"
                "искус" in s -> "✦"
                "труд" in s -> "⚙"
                "классн" in s || "информацион" in s -> "◉"
                else -> "▪"
            }
        }
    }
}
