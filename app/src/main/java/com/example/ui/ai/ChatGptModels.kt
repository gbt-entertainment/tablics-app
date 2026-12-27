package com.example.ui.ai

import com.example.data.Lesson

enum class MessageSender {
    USER, AI
}

sealed class AssistantAction {
    data class LessonAdded(val lesson: Lesson) : AssistantAction()
    data class LessonDeleted(val lesson: Lesson) : AssistantAction()
    data class HomeworkUpdated(val subject: String, val homework: String) : AssistantAction()
    data class HomeworkCompleted(val subject: String) : AssistantAction()
    data object ScheduleCleared : AssistantAction()
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val action: AssistantAction? = null
)
