package me.kavishdevar.librepods.core.bluetooth.aacp.packet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ConnectedDevicesPacketTest {
    private val header = byteArrayOf(4, 0, 4, 0, 0x2e, 0, 0, 0)

    @Test fun countIsRequiredEvenForAnEmptyList() {
        assertThrows(IllegalArgumentException::class.java) { ConnectedDevicesPacket.parse(header) }
        assertEquals(emptyList<Any>(), ConnectedDevicesPacket.parse(header + 0.toByte()).connectedDevices)
    }
}
