package me.kavishdevar.librepods.core.bluetooth.aacp.packet

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioSourcePacketTest {
    @Test fun capturedAudioSourceAndConnectedDevicesDecodeToTheSameHost() {
        // AirPods 5, firmware 9B47. The two captures use a substituted host address.
        val connected = "040004002e000100010211223344550202".hexToByteArray()
        val source = "040004000e0055443322110200".hexToByteArray()
        val peers = ConnectedDevicesPacket.parse(connected)
        val audio = AudioSourcePacket.parse(source)

        assertEquals("02:11:22:33:44:55", peers.connectedDevices.single().macAddress.value)
        assertEquals(peers.connectedDevices.single().macAddress, audio.audioSource.mac)
        assertArrayEquals(source, audio.rawPacket)
    }
}
