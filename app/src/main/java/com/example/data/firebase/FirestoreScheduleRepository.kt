package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreScheduleRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = FirebaseAuth.getInstance()

    fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentUserId(): String? = auth.currentUser?.uid

    // --- User Profile ---

    fun observeUserProfile(): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(FirestoreUserProfile::class.java)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(profile: FirestoreUserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val data = mutableMapOf<String, Any>(
                "userId" to uid,
                "schoolShift" to profile.schoolShift,
                "bellOffsetMinutes" to profile.bellOffsetMinutes,
                "themeMode" to profile.themeMode,
                "language" to profile.language,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profile.email?.let { data["email"] = it }
            profile.displayName?.let { data["displayName"] = it }

            if (!snapshot.exists()) {
                data["createdAt"] = FieldValue.serverTimestamp()
            }

            docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val uid = currentUserId() ?: "unauth"
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Lessons Subcollection ---

    fun observeLessons(): Flow<List<FirestoreLesson>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/lessons"
        emitAll(
            db.collection("users").document(uid).collection("lessons")
                .snapshots()
                .map { snapshot -> snapshot.toObjects(FirestoreLesson::class.java) }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveLesson(lesson: FirestoreLesson): Result<String> {
        val uid = requireUserId()
        val lessonId = if (lesson.id.isNotBlank()) lesson.id else db.collection("users").document(uid).collection("lessons").document().id
        val docRef = db.collection("users").document(uid).collection("lessons").document(lessonId)

        return try {
            val snapshot = docRef.get().await()
            val map = mutableMapOf<String, Any>(
                "userId" to uid,
                "dayOfWeek" to lesson.dayOfWeek,
                "lessonNumber" to lesson.lessonNumber,
                "subjectName" to lesson.subjectName,
                "startTime" to lesson.startTime,
                "endTime" to lesson.endTime,
                "isCompleted" to lesson.isCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            lesson.teacherName?.let { map["teacherName"] = it }
            lesson.roomNumber?.let { map["roomNumber"] = it }
            lesson.colorHex?.let { map["colorHex"] = it }
            lesson.homework?.let { map["homework"] = it }
            lesson.notes?.let { map["notes"] = it }

            if (!snapshot.exists()) {
                map["createdAt"] = FieldValue.serverTimestamp()
            }

            docRef.set(map, com.google.firebase.firestore.SetOptions.merge()).await()
            Result.success(lessonId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("lessons").document(lessonId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Schedule Backups Subcollection ---

    fun observeBackups(): Flow<List<FirestoreScheduleBackup>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/backups"
        emitAll(
            db.collection("users").document(uid).collection("backups")
                .snapshots()
                .map { snapshot -> snapshot.toObjects(FirestoreScheduleBackup::class.java) }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveBackup(name: String, payloadJson: String, lessonCount: Int): Result<String> {
        val uid = requireUserId()
        val backupId = db.collection("users").document(uid).collection("backups").document().id
        val docRef = db.collection("users").document(uid).collection("backups").document(backupId)

        return try {
            val map = hashMapOf<String, Any>(
                "userId" to uid,
                "name" to name,
                "payload" to payloadJson,
                "lessonCount" to lessonCount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(map).await()
            Result.success(backupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
