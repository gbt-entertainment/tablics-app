package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lesson_templates")
data class LessonTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subject: String,
    val teacher: String = "",
    val type: String = "Урок",
    val classroom: String = "",
    val colorHex: String = "#4F46E5",
    val iconName: String = "book"
)
