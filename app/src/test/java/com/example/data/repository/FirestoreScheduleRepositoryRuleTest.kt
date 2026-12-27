package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firebase.FirestoreLesson
import com.example.data.firebase.FirestoreScheduleRepository
import com.example.data.firebase.FirestoreUserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FirestoreScheduleRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun saveUserProfile_authenticatedOwner_succeeds() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repository = FirestoreScheduleRepository(firestore)

        val profile = FirestoreUserProfile(
            userId = uid,
            email = ALICE_EMAIL,
            displayName = "Alice Wonderland",
            schoolShift = "FIRST_SHIFT",
            bellOffsetMinutes = -3
        )

        val result = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveUserProfile(profile) }
        assertTrue(result.isSuccess)

        val fetched = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeUserProfile().first { p: FirestoreUserProfile? -> p != null && p.userId == uid }
        }
        assertNotNull(fetched)
        assertEquals("FIRST_SHIFT", fetched?.schoolShift)
        assertEquals(-3, fetched?.bellOffsetMinutes)
    }

    @Test
    fun saveLesson_and_observeLessons_authenticatedOwner_returnsLesson() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repository = FirestoreScheduleRepository(firestore)

        val lesson = FirestoreLesson(
            id = "lesson_math",
            userId = uid,
            dayOfWeek = 1,
            lessonNumber = 1,
            subjectName = "Алгебра",
            startTime = "08:30",
            endTime = "09:15"
        )

        val saveRes = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveLesson(lesson) }
        assertTrue(saveRes.isSuccess)

        val lessons = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeLessons().first { list -> list.any { it.id == "lesson_math" } }
        }
        assertTrue(lessons.any { it.id == "lesson_math" && it.subjectName == "Алгебра" })
    }

    @Test
    fun crossUserAccess_bobCannotReadAliceLessons_throwsPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = FirestoreScheduleRepository(firestore)

        val lesson = FirestoreLesson(
            id = "alice_secret_lesson",
            userId = aliceUid,
            dayOfWeek = 2,
            lessonNumber = 3,
            subjectName = "Физика",
            startTime = "10:22",
            endTime = "11:07"
        )
        withTimeout(DEFAULT_TIMEOUT_MS) { aliceRepo.saveLesson(lesson) }

        // Switch to Bob
        signInTestUser(BOB_EMAIL)
        // Bob attempts to query Alice's lessons directly via firestore
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid).collection("lessons").get().await()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's lessons")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }

    @Test
    fun unauthenticatedAccess_failsWithIllegalStateException() = runBlocking {
        auth.signOut()
        val repository = FirestoreScheduleRepository(firestore)

        try {
            repository.requireUserId()
            fail("Expected IllegalStateException for unauthenticated user")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("User must be signed in") == true)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice@example.com"
        const val BOB_EMAIL = "bob@example.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
