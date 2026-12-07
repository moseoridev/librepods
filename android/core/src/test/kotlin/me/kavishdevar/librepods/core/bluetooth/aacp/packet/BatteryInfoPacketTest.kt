package me.kavishdevar.librepods.core.bluetooth.aacp.packet

import me.kavishdevar.librepods.core.devices.BatteryComponent
import org.junit.Assert.*
import org.junit.Test

class BatteryInfoPacketTest {
    private val header = byteArrayOf(4, 0, 4, 0, 4, 0)
    private fun row(component: Int, level: Int = 0, status: Int = 2) =
        byteArrayOf(component.toByte(), 0, level.toByte(), status.toByte(), 0)
    @Test fun singleHeadsetAndThreeComponentPacketsKeepZeroAsARealReading() {
        val headset = BatteryInfoPacket.parse(header + byteArrayOf(1) + row(1, 0))
        assertEquals(0, headset.batteries.single().level)
        assertEquals(BatteryComponent.HEADSET, headset.batteries.single().component)
        val buds = BatteryInfoPacket.parse(header + byteArrayOf(3) + row(4, 0) + row(2, 100) + row(8, 255))
        assertEquals(3, buds.batteries.size)
        assertEquals(-1, buds.batteries.single { it.component == BatteryComponent.CASE }.level)
    }
    @Test fun caseDisplayDistinguishesUnavailableFromReallyEmpty() {
        fun caseLevel(level: Int, status: Int) =
            BatteryInfoPacket.parse(header + byteArrayOf(1) + row(8, level, status)).batteries.single().knownLevel

        assertNull(caseLevel(0, 0)) // Unknown
        assertNull(caseLevel(0, 4)) // Disconnected
        assertNull(caseLevel(96, 4)) // Stale cached reading
        assertNull(caseLevel(255, 1)) // No valid percentage while charging
        assertEquals(0, caseLevel(0, 2))
        assertEquals(96, caseLevel(96, 1))
        assertEquals(96, caseLevel(96, 5))
    }
    @Test fun truncatedExtraAndDuplicateReadingsAreRejectedBeforePublication() {
        val packet = header + byteArrayOf(1) + row(4)
        assertThrows(IllegalArgumentException::class.java) { BatteryInfoPacket.parse(packet.dropLast(1).toByteArray()) }
        assertThrows(IllegalArgumentException::class.java) { BatteryInfoPacket.parse(packet + byteArrayOf(0)) }
        assertThrows(IllegalArgumentException::class.java) { BatteryInfoPacket.parse(header + byteArrayOf(2) + row(4) + row(4)) }
    }
}
