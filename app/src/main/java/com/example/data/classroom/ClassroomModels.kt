package com.example.data.classroom

enum class ClassSubTab {
    CHAT, IDEAS, MEMOGRAM, CALLS
}

enum class IdeaStatus {
    PROPOSED,
    IN_PROGRESS,
    DONE,
    DECLINED;

    companion object {
        fun fromCode(raw: String): IdeaStatus =
            entries.firstOrNull { it.name == raw } ?: PROPOSED
    }
}

data class FirestoreClassroom(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val inviteSecret: String = "",
    val codeExpiresAtMs: Long = 0L,
    val customInviteCode: String = "",
    val customCodeExpiresAtMs: Long = 0L,
    val ownerId: String = "",
    val ownerName: String = "",
    val memberCount: Int = 0,
    val restObjectId: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreClassMember(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val roleLabel: String = "STUDENT",
    val isOwner: Boolean = false,
    val joinedAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreClassMessage(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorIsOwner: Boolean = false,
    val text: String = "",
    val replyToId: String? = null,
    val replyToAuthor: String? = null,
    val replyToPreview: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreClassIdea(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = IdeaStatus.PROPOSED.name,
    val votesCount: Int = 0,
    val voterIds: Set<String> = emptySet(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreClassMeme(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "STUDENT",
    val caption: String = "",
    val imageBase64: String? = null,
    val imageObjectId: String? = null,
    val likesCount: Int = 0,
    val likerIds: Set<String> = emptySet(),
    val commentsCount: Int = 0,
    val comments: List<FirestoreMemeComment> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreMemeComment(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class FirestoreCallRoom(
    val id: String = "",
    val title: String = "",
    val createdBy: String = "",
    val isVideoEnabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreCallParticipant(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val micOn: Boolean = true,
    val cameraOn: Boolean = true,
    val deafened: Boolean = false,
    val speaking: Boolean = false,
    val sessionId: String = "",
    val joinedAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class FirestoreCallSignal(
    val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val type: String = "",
    val payload: String = "",
    val fromSessionId: String = "",
    val toSessionId: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)
