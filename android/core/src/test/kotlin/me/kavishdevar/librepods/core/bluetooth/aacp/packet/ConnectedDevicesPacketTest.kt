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

    @Test fun refreshKeepsLabelsOnlyForReturningAddresses() {
        val mac = byteArrayOf(2, 0, 0, 0, 0, 1)
        val other = byteArrayOf(2, 0, 0, 0, 0, 2)
        val first = ConnectedDevicesPacket.parse(header + byteArrayOf(1) + mac + byteArrayOf(0, 0))
        first.connectedDevices.single().type = "Mac"
        val refresh = header + byteArrayOf(2) + other + byteArrayOf(0, 0) + mac + byteArrayOf(3, 4)
        val devices = ConnectedDevicesPacket.parse(refresh, first.connectedDevices).connectedDevices
        assertEquals(listOf(null, "Mac"), devices.map { it.type })
        assertEquals(3.toByte(), devices.last().info1)
    }
}
