package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MascotAndSearchUnitTest {

    @Test
    fun mascotSpeechIntervalBoundsAreTwentyToFortySeconds() {
        assertEquals(20L * 1_000L, MascotPhraseBank.MIN_INTERVAL_MS)
        assertEquals(40L * 1_000L, MascotPhraseBank.MAX_INTERVAL_MS)

        val random = Random(42)
        repeat(200) {
            val delayMs = MascotPhraseBank.nextRandomDelayMs(random)
            assertTrue(
                "Expected delay between 20 and 40 sec, got $delayMs",
                delayMs in MascotPhraseBank.MIN_INTERVAL_MS..MascotPhraseBank.MAX_INTERVAL_MS
            )
        }
    }

    @Test
    fun mascotPhraseBankHas100UniqueRussianPhrasesAndAvoidsImmediateRepeat() {
        assertEquals(100, MascotPhraseBank.russianPhrases.size)
        assertEquals(100, MascotPhraseBank.russianPhrases.map { it.first }.distinct().size)
        assertTrue(
            MascotPhraseBank.russianPhrases.any { (text, emotion) ->
                text == "Честно, я уже устал учиться." && emotion == MascotEmotion.SAD
            }
        )
        assertTrue(MascotPhraseBank.englishPhrases.isNotEmpty())

        val first = MascotPhraseBank.pickRandomPhrase(isRussian = true, lastPhrase = null, random = Random(7))
        val second = MascotPhraseBank.pickRandomPhrase(isRussian = true, lastPhrase = first.text, random = Random(7))
        assertNotEquals(first.text, second.text)
    }
}
