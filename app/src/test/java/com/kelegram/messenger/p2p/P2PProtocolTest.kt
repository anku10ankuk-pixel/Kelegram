package com.kelegram.messenger.p2p

import com.kelegram.messenger.data.local.MessageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Round-trips the wire format that two nearby devices exchange. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class P2PProtocolTest {

    @Test
    fun textEnvelopeSurvivesEncoding() {
        val bytes = P2PProtocol.text("id-1", "Hello nearby", 1_700_000_000_000, "quoted")
        val decoded = P2PProtocol.decode(bytes) as P2PProtocol.Envelope.Text

        assertEquals("id-1", decoded.id)
        assertEquals("Hello nearby", decoded.text)
        assertEquals(1_700_000_000_000, decoded.timestamp)
        assertEquals("quoted", decoded.replyTo)
    }

    @Test
    fun fileMetadataKeepsMediaAttributes() {
        val bytes = P2PProtocol.fileMeta(
            id = "media-1",
            name = "photo.jpg",
            mime = "image/jpeg",
            size = 2048,
            type = MessageType.PHOTO,
            caption = "Look",
            durationMs = 0,
            waveform = null,
            width = 1080,
            height = 720,
        )
        val decoded = P2PProtocol.decode(bytes) as P2PProtocol.Envelope.FileMeta

        assertEquals("media-1", decoded.id)
        assertEquals(MessageType.PHOTO, decoded.type)
        assertEquals(2048, decoded.size)
        assertEquals(1080, decoded.width)
        assertEquals("Look", decoded.caption)
        assertNull(decoded.waveform)
    }

    @Test
    fun voiceEnvelopeCarriesWaveformAndDuration() {
        val bytes = P2PProtocol.fileMeta(
            id = "voice-1",
            name = "voice.m4a",
            mime = "audio/mp4",
            size = 512,
            type = MessageType.VOICE,
            caption = "",
            durationMs = 3_200,
            waveform = "10,20,30",
            width = 0,
            height = 0,
        )
        val decoded = P2PProtocol.decode(bytes) as P2PProtocol.Envelope.FileMeta

        assertEquals(MessageType.VOICE, decoded.type)
        assertEquals(3_200, decoded.durationMs)
        assertEquals("10,20,30", decoded.waveform)
    }

    @Test
    fun acknowledgementKeepsStatus() {
        val decoded = P2PProtocol.decode(P2PProtocol.ack("id-9", "READ"))
            as P2PProtocol.Envelope.Ack

        assertEquals("id-9", decoded.id)
        assertEquals("READ", decoded.status)
    }

    @Test
    fun helloAndTypingAreRecognised() {
        val hello = P2PProtocol.decode(P2PProtocol.hello("Pixel 9", "Jordan"))
            as P2PProtocol.Envelope.Hello
        assertEquals("Pixel 9", hello.name)
        assertTrue(P2PProtocol.decode(P2PProtocol.typing()) is P2PProtocol.Envelope.Typing)
    }

    @Test
    fun malformedPayloadIsIgnored() {
        assertNull(P2PProtocol.decode("not json".toByteArray()))
    }
}
