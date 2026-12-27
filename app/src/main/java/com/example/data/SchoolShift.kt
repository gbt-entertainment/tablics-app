package com.example.data

import java.util.Locale

enum class SchoolShift(
    val id: Int,
    val titleRu: String,
    val subtitleRu: String
) {
    FIRST(1, "1-я смена", "Утренняя (08:30 – 14:00)"),
    SECOND(2, "2-я смена", "Дневная (13:30 – 19:00)");

    companion object {
        fun fromId(id: Int): SchoolShift = if (id == 2) SECOND else FIRST

        data class BellSlot(
            val lessonNum: Int,
            val label: String,
            val start: String,
            val end: String
        )

        /**
         * 1st shift standard bells.
         * Lesson 3: 10:25 - 11:10 (user prompt explicit example).
         */
        val FIRST_SHIFT_BELLS = listOf(
            BellSlot(1, "1 урок", "08:30", "09:15"),
            BellSlot(2, "2 урок", "09:25", "10:10"),
            BellSlot(3, "3 урок", "10:25", "11:10"),
            BellSlot(4, "4 урок", "11:25", "12:10"),
            BellSlot(5, "5 урок", "12:20", "13:05"),
            BellSlot(6, "6 урок", "13:15", "14:00"),
            BellSlot(7, "7 урок", "14:10", "14:55")
        )

        val SECOND_SHIFT_BELLS = listOf(
            BellSlot(1, "1 урок", "13:30", "14:15"),
            BellSlot(2, "2 урок", "14:25", "15:10"),
            BellSlot(3, "3 урок", "15:20", "16:05"),
            BellSlot(4, "4 урок", "16:15", "17:00"),
            BellSlot(5, "5 урок", "17:10", "17:55"),
            BellSlot(6, "6 урок", "18:05", "18:50"),
            BellSlot(7, "7 урок", "18:55", "19:40")
        )

        /**
         * Shifts a "HH:mm" time string by [deltaMinutes] (-5..+5 or any minutes).
         * Example: shiftTime("10:25", -3) -> "10:22"
         */
        fun shiftTime(time: String, deltaMinutes: Int): String {
            if (deltaMinutes == 0) return time
            val parts = time.split(":")
            if (parts.size != 2) return time
            val h = parts[0].toIntOrNull() ?: return time
            val m = parts[1].toIntOrNull() ?: return time
            var totalMinutes = h * 60 + m + deltaMinutes
            while (totalMinutes < 0) totalMinutes += 1440
            totalMinutes %= 1440
            val newH = totalMinutes / 60
            val newM = totalMinutes % 60
            return String.format(Locale.US, "%02d:%02d", newH, newM)
        }

        fun getBellsForShift(shift: SchoolShift, offsetMinutes: Int = 0): List<BellSlot> {
            val baseList = if (shift == SECOND) SECOND_SHIFT_BELLS else FIRST_SHIFT_BELLS
            if (offsetMinutes == 0) return baseList
            return baseList.map { slot ->
                slot.copy(
                    start = shiftTime(slot.start, offsetMinutes),
                    end = shiftTime(slot.end, offsetMinutes)
                )
            }
        }
    }
}
