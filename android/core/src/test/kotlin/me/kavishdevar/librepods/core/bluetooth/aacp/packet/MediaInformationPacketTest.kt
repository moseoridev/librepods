package me.kavishdevar.librepods.core.bluetooth.aacp.packet

import me.kavishdevar.librepods.core.bluetooth.aacp.mediaInformationPacket
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaInformationPacketTest {
    @Test fun bothStreamingStatesEndAtTheNextField() {
        for ((active, expected) in listOf(false to "NO", true to "YES")) {
            val payload = mediaInformationPacket("02:11:22:33:44:55", "02:66:77:88:99:AA", active).payload
            assertEquals(payload.size - 8, (payload[6].toInt() and 255) + (payload[7].toInt() shl 8))
            val bytes = payload.toString(Charsets.ISO_8859_1)
            val key = "HostStreamingState"
            val tag = bytes.indexOf(key) + key.length
            assertEquals(0x40 + expected.length, bytes[tag].code)
            assertEquals(expected + "IbtAddress", bytes.substring(tag + 1, tag + 11 + expected.length))
        }
    }
}
