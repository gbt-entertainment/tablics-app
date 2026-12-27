package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a lesson/class in Tablics.
 *
 * @param dayOfWeek 1 = Monday .. 7 = Sunday
 * @param startTime "HH:mm" (e.g. "08:30")
 * @param endTime "HH:mm" (e.g. "09:15")
 * @param type "Урок", "Лекция", "Практика", "Лабораторная", "Контрольная"
 * @param homework Specific homework assignment for this class
 * @param isHomeworkDone Flag indicating if homework assignment is completed
 * @param homeworkUpdatedAt Timestamp in epoch millis when homework was saved
 * @param isControlWork Flag indicating if there is an upcoming control work / test / exam
 * @param controlWorkTopic Topic or description of the control work
 * @param note Additional notes or reminders
 * @param iconName Icon identifier (e.g. "book", "math", "science", etc.)
 */
@Entity(tableName = "lessons")
data class Lesson(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subject: String,
    val teacher: String = "",
    val classroom: String = "",
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val type: String = "Урок",
    val colorHex: String = "#4F46E5",
    val homework: String = "",
    val isHomeworkDone: Boolean = false,
    val homeworkUpdatedAt: Long = 0L,
    val isControlWork: Boolean = false,
    val controlWorkTopic: String = "",
    val note: String = "",
    val weekType: Int = 0,
    val isCompleted: Boolean = false,
    val iconName: String = "book"
)
