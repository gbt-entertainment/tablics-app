package com.example.data.classroom

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class ClassStateReducerTest {

    @Test
    fun normalizeCardId_stripsPunctuationAndUppercases() {
        assertEquals("ABC123", ClassroomRepository.normalizeCardId(" abc-123 "))
        assertEquals("ID998877", ClassroomRepository.normalizeCardId("id 998877"))
    }

    @Test
    fun reducer_ignoresSnapshotFromDifferentClassId() {
        val reducer = ClassroomRepository.ClassStateReducer(expectedClassId = "class_new")
        val staleBundle = ClassStateBundle(
            classroom = FirestoreClassroom(
                id = "class_old",
                name = "Old Class",
                inviteCode = "111222",
                ownerId = "OLD1",
                memberCount = 2,
                updatedAtMs = 9_999_999L
            ),
            members = listOf(
                FirestoreClassMember(id = "OLD1", userId = "OLD1", displayName = "Old Owner", isOwner = true),
                FirestoreClassMember(id = "OLD2", userId = "OLD2", displayName = "Old Member")
            )
        )

        reducer.applySnapshot(staleBundle, isAuthoritativeRemote = true)
        val out = reducer.toBundle()
        assertNull(out.classroom)
        assertTrue(out.members.isEmpty())
    }

    @Test
    fun reducer_authoritativeSnapshotRemovesDepartedMembersAndAppliesTombstones() {
        val reducer = ClassroomRepository.ClassStateReducer(expectedClassId = "class_a")
        val t1 = 1_000L
        val t2 = 2_000L

        reducer.applySnapshot(
            ClassStateBundle(
                classroom = FirestoreClassroom(id = "class_a", name = "10-A", inviteCode = "654321", memberCount = 2, updatedAtMs = t1),
                members = listOf(
                    FirestoreClassMember(id = "U1", userId = "U1", displayName = "Alice", joinedAtMs = t1, updatedAtMs = t1),
                    FirestoreClassMember(id = "U2", userId = "U2", displayName = "Bob", joinedAtMs = t1, updatedAtMs = t1)
                )
            ),
            isAuthoritativeRemote = false
        )
        assertEquals(2, reducer.toBundle().members.size)

        // Authoritative snapshot from server after U2 left at t2
        reducer.applySnapshot(
            ClassStateBundle(
                classroom = FirestoreClassroom(id = "class_a", name = "10-A", inviteCode = "654321", memberCount = 1, updatedAtMs = t2),
                members = listOf(
                    FirestoreClassMember(id = "U1", userId = "U1", displayName = "Alice", joinedAtMs = t1, updatedAtMs = t1)
                ),
                memberTombstones = mapOf("U2" to t2)
            ),
            isAuthoritativeRemote = true
        )

        val afterLeave = reducer.toBundle()
        assertEquals(1, afterLeave.members.size)
        assertEquals("U1", afterLeave.members.first().userId)
        assertEquals(1, afterLeave.classroom?.memberCount)

        // Stale cached snapshot containing U2 at timestamp <= tombstone must not resurrect U2
        reducer.applySnapshot(
            ClassStateBundle(
                classroom = FirestoreClassroom(id = "class_a", name = "10-A", inviteCode = "654321", memberCount = 2, updatedAtMs = t1),
                members = listOf(
                    FirestoreClassMember(id = "U1", userId = "U1", displayName = "Alice", joinedAtMs = t1, updatedAtMs = t1),
                    FirestoreClassMember(id = "U2", userId = "U2", displayName = "Bob", joinedAtMs = t1, updatedAtMs = t1)
                )
            ),
            isAuthoritativeRemote = false
        )
        assertEquals(1, reducer.toBundle().members.size)
    }

    @Test
    fun reducer_preservesNewerMemberJoinWhenEarlierSnapshotArrives() {
        val reducer = ClassroomRepository.ClassStateReducer(expectedClassId = "class_b")
        reducer.applySnapshot(
            ClassStateBundle(
                classroom = FirestoreClassroom(id = "class_b", name = "11-B", inviteCode = "222333", memberCount = 1, updatedAtMs = 1_000L),
                members = listOf(
                    FirestoreClassMember(id = "U1", userId = "U1", displayName = "Owner", joinedAtMs = 1_000L, updatedAtMs = 1_000L),
                    FirestoreClassMember(id = "U3", userId = "U3", displayName = "Newcomer", joinedAtMs = 3_000L, updatedAtMs = 3_000L)
                )
            ),
            isAuthoritativeRemote = false
        )

        // Slightly older authoritative snapshot at 2_000L doesn't yet include U3 from 3_000L
        reducer.applySnapshot(
            ClassStateBundle(
                classroom = FirestoreClassroom(id = "class_b", name = "11-B", inviteCode = "222333", memberCount = 1, updatedAtMs = 2_000L),
                members = listOf(
                    FirestoreClassMember(id = "U1", userId = "U1", displayName = "Owner", joinedAtMs = 1_000L, updatedAtMs = 1_000L)
                )
            ),
            isAuthoritativeRemote = true
        )

        val ids = reducer.toBundle().members.map { it.userId }
        assertEquals(listOf("U1", "U3"), ids)
    }

    @Test
    fun reducer_callStateHandlesClockSkewAndSessionId() {
        val reducer = ClassroomRepository.ClassStateReducer(expectedClassId = "class_call")
        val now = System.currentTimeMillis()
        // Simulate server clock 10 minutes behind local device clock
        val serverTimeMs = now - 600_000L
        val ev = JSONObject().apply {
            put("evType", "CALL_STATE")
            put("evId", "ev1")
            put("classId", "class_call")
            put("roomId", "general")
            put("actorId", "PEER1")
            put("sessionId", "sess_abc")
            put("displayName", "Alice")
            put("micOn", true)
            put("cameraOn", true)
            put("deafened", false)
            put("speaking", false)
            put("ts", serverTimeMs - 1_000L)
        }

        assertTrue(reducer.applyEvent(ev, serverTimeMs))
        val participants = reducer.toBundle().roomParticipants["general"].orEmpty()
        assertEquals(1, participants.size)
        assertEquals("sess_abc", participants.first().sessionId)

        // Pruning 10s later relative to current device time keeps participant alive despite 10-min skew
        assertFalse(reducer.pruneStaleCallParticipants(now + 10_000L))
        assertEquals(1, reducer.toBundle().roomParticipants["general"]?.size)

        // Pruning 40s later removes stale participant
        assertTrue(reducer.pruneStaleCallParticipants(now + 40_000L))
        assertTrue(reducer.toBundle().roomParticipants["general"].orEmpty().isEmpty())
    }

    @Test
    fun reducer_callLeaveIgnoresStaleSessionIdAndRemovesMatchingSession() {
        val reducer = ClassroomRepository.ClassStateReducer(expectedClassId = "class_call")
        val now = System.currentTimeMillis()
        val joinEv = JSONObject().apply {
            put("evType", "CALL_STATE")
            put("evId", "ev_join")
            put("classId", "class_call")
            put("roomId", "general")
            put("actorId", "PEER1")
            put("sessionId", "sess_new")
            put("displayName", "Alice")
            put("ts", now)
        }
        assertTrue(reducer.applyEvent(joinEv, now))

        val staleLeave = JSONObject().apply {
            put("evType", "CALL_LEAVE")
            put("evId", "ev_leave_old")
            put("classId", "class_call")
            put("roomId", "general")
            put("actorId", "PEER1")
            put("sessionId", "sess_old")
            put("ts", now + 100L)
        }
        assertFalse(reducer.applyEvent(staleLeave, now + 100L))
        assertEquals(1, reducer.toBundle().roomParticipants["general"]?.size)

        val validLeave = JSONObject().apply {
            put("evType", "CALL_LEAVE")
            put("evId", "ev_leave_new")
            put("classId", "class_call")
            put("roomId", "general")
            put("actorId", "PEER1")
            put("sessionId", "sess_new")
            put("ts", now + 200L)
        }
        assertTrue(reducer.applyEvent(validLeave, now + 200L))
        assertTrue(reducer.toBundle().roomParticipants["general"].orEmpty().isEmpty())
    }
}
