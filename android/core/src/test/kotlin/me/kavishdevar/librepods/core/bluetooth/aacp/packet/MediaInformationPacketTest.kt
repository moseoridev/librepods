package me.kavishdevar.librepods.core.bluetooth.aacp.packet

import me.kavishdevar.librepods.core.bluetooth.aacp.mediaInformationPacket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaInformationPacketTest {
    @Test fun bothMediaReportsDecodeExactlyToTheEndOfTheRelay() {
        val self = "02:11:22:33:44:55"
        for (active in listOf(false, true)) {
            val payload = mediaInformationPacket(self, "02:66:77:88:99:AA", active).payload
            val input = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)
            val address = ByteArray(6).also { input.get(it) }
            assertEquals("aa9988776602", address.toHexString())
            val bodySize = input.short.toInt()
            assertEquals(bodySize, input.remaining())
            assertEquals(1, input.get().toInt())
            assertEquals(0xE5, input.get().toInt() and 255)

            fun readString(): String {
                val length = (input.get().toInt() and 255) - 0x40
                require(length in 0..32)
                return ByteArray(length).also { input.get(it) }.decodeToString()
            }
            assertEquals("playingApp", readString())
            assertEquals(if (active) "com.google.ios.youtube" else "NA", readString())
            assertEquals("hostStreamingState", readString())
            assertEquals(if (active) "YES" else "NO", readString())
            assertEquals("btAddress", readString())
            assertEquals(self, readString())
            assertEquals("btName", readString())
            assertEquals("Android", readString())
            assertEquals("otherDeviceAudioCategory", readString())
            assertEquals(if (active) 0x31 else 0x30, input.get().toInt())
            assertEquals(if (active) 301 else 100, if (active) input.short.toInt() else input.get().toInt())
            assertEquals(0, input.remaining())
        }
    }
}
