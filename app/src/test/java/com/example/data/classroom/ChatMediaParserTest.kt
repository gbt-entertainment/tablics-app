package com.example.data.classroom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMediaParserTest {

    @Test
    fun encodeAndParseVoiceMessage_roundTripsCleanly() {
        val raw = ChatMediaParser.encodeVoice(
            objectId = "obj123",
            durationSec = 48,
            bars = listOf(10, 40, 80, 60, 20)
        )
        assertTrue(raw.length < 200)
        val parsed = ChatMediaParser.parse(raw)
        assertTrue(parsed is ChatMessagePayload.Voice)
        val voice = parsed as ChatMessagePayload.Voice
        assertEquals("obj123", voice.objectId)
        assertEquals(48, voice.durationSec)
        assertEquals(28, voice.bars.size)
        assertEquals("🎤 0:48", ChatMediaParser.previewText(raw))
    }

    @Test
    fun encodeAndParseImageMessage_handlesOptionalCaption() {
        val withCaption = ChatMediaParser.encodeImage("img456", "Домашка")
        val parsed = ChatMediaParser.parse(withCaption) as ChatMessagePayload.Image
        assertEquals("img456", parsed.objectId)
        assertEquals("Домашка", parsed.caption)
        assertEquals("🖼 Домашка", ChatMediaParser.previewText(withCaption))

        val noCaption = ChatMediaParser.encodeImage("img789", "")
        val parsed2 = ChatMediaParser.parse(noCaption) as ChatMessagePayload.Image
        assertEquals("img789", parsed2.objectId)
        assertEquals("", parsed2.caption)
        assertEquals("🖼 Photo", ChatMediaParser.previewText(noCaption))
    }

    @Test
    fun plainText_parsesUnchanged() {
        val parsed = ChatMediaParser.parse("Привет, мир!")
        assertEquals(ChatMessagePayload.Text("Привет, мир!"), parsed)
        assertEquals("Привет, мир!", ChatMediaParser.previewText("Привет, мир!"))
    }
}
