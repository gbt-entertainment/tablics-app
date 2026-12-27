package com.example.data.csv

import com.example.data.Lesson

object CsvHelper {

    private const val HEADER = "DayOfWeek,Subject,StartTime,EndTime,Classroom,Teacher,Type,ColorHex,Homework,IsHomeworkDone,Note"

    fun exportToCsv(lessons: List<Lesson>): String {
        val sb = StringBuilder()
        sb.append(HEADER).append("\n")

        for (l in lessons) {
            val row = listOf(
                l.dayOfWeek.toString(),
                escapeCsv(l.subject),
                escapeCsv(l.startTime),
                escapeCsv(l.endTime),
                escapeCsv(l.classroom),
                escapeCsv(l.teacher),
                escapeCsv(l.type),
                escapeCsv(l.colorHex),
                escapeCsv(l.homework),
                l.isHomeworkDone.toString(),
                escapeCsv(l.note)
            ).joinToString(",")
            sb.append(row).append("\n")
        }

        return sb.toString()
    }

    fun parseFromCsv(csvContent: String): List<Lesson> {
        val lessons = mutableListOf<Lesson>()
        val lines = csvContent.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val startIndex = if (lines[0].contains("Subject", ignoreCase = true) || lines[0].contains("Day", ignoreCase = true)) 1 else 0

        for (i in startIndex until lines.size) {
            val line = lines[i]
            val columns = parseCsvLine(line)
            if (columns.size < 2) continue

            try {
                val dayOfWeek = columns.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
                val subject = columns.getOrNull(1)?.trim() ?: continue
                if (subject.isBlank()) continue

                val startTime = columns.getOrNull(2)?.trim()?.ifBlank { "08:30" } ?: "08:30"
                val endTime = columns.getOrNull(3)?.trim()?.ifBlank { "09:15" } ?: "09:15"
                val classroom = columns.getOrNull(4)?.trim() ?: ""
                val teacher = columns.getOrNull(5)?.trim() ?: ""
                val type = columns.getOrNull(6)?.trim()?.ifBlank { "Class" } ?: "Class"
                val colorHex = columns.getOrNull(7)?.trim()?.ifBlank { "#4F46E5" } ?: "#4F46E5"
                val homework = columns.getOrNull(8)?.trim() ?: ""
                val isHomeworkDone = columns.getOrNull(9)?.trim()?.toBooleanStrictOrNull() ?: false
                val note = columns.getOrNull(10)?.trim() ?: ""

                lessons.add(
                    Lesson(
                        id = 0,
                        subject = subject,
                        teacher = teacher,
                        classroom = classroom,
                        dayOfWeek = dayOfWeek.coerceIn(1, 7),
                        startTime = startTime,
                        endTime = endTime,
                        type = type,
                        colorHex = colorHex,
                        homework = homework,
                        isHomeworkDone = isHomeworkDone,
                        note = note,
                        weekType = 0,
                        isCompleted = false
                    )
                )
            } catch (_: Exception) {
                // Skip malformed row safely
            }
        }

        return lessons
    }

    private fun escapeCsv(value: String): String {
        var res = value.replace("\r", " ").replace("\n", " ")
        if (res.contains(",") || res.contains("\"")) {
            res = "\"" + res.replace("\"", "\"\"") + "\""
        }
        return res
    }

    private fun parseCsvLine(line: String): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val c = line[i]
            if (c == '\"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '\"') {
                    sb.append('\"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                tokens.add(sb.toString())
                sb.clear()
            } else {
                sb.append(c)
            }
            i++
        }
        tokens.add(sb.toString())
        return tokens
    }
}
