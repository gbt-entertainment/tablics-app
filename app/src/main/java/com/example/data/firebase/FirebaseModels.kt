package com.example.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val email: String? = null,
    val displayName: String? = null,
    val schoolShift: String = "FIRST_SHIFT",
    val bellOffsetMinutes: Int = 0,
    val themeMode: String = "SYSTEM",
    val language: String = "RU",
    val activeClassId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreLesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: Int = 1,
    val lessonNumber: Int = 1,
    val subjectName: String = "",
    val teacherName: String? = null,
    val roomNumber: String? = null,
    val startTime: String = "08:30",
    val endTime: String = "09:15",
    val colorHex: String? = null,
    val isCompleted: Boolean = false,
    val homework: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreScheduleBackup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val payload: String = "",
    val lessonCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
