package me.kavishdevar.librepods.core.data.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import me.kavishdevar.librepods.core.bluetooth.aacp.types.MessageOpcode
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MicrophoneFrameStreamTest {
    @Test
    fun publishesFramesInArrivalOrderAcrossPackets() = runTest {
        val stream = MicrophoneFrameStream()
        val received = mutableListOf<Pair<UInt, Byte>>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            stream.frames.collect { received += it.timestamp to it.accessUnit.single() }
        }

        val first = listOf(UInt.MAX_VALUE - 179u to 1.toByte(), 0u to 2.toByte())
        val second = listOf(180u to 3.toByte(), 360u to 4.toByte())
        stream.deliverPacket(packet(first))
        stream.deliverPacket(packet(second))
        runCurrent()

        assertEquals(first + second, received)
    }

    @Test
    fun dropsExcessFramesWithoutDelayingTheNextPacket() = runTest {
        val stream = MicrophoneFrameStream()
        val received = mutableListOf<UInt>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            stream.frames.collect { received += it.timestamp }
        }

        // Leave the collector unscheduled while two packets fill and exceed the buffer.
        val timestamps = (0u..64u).toList()
        stream.deliverPacket(packet(timestamps.take(33).map { it to 0.toByte() }))
        stream.deliverPacket(packet(timestamps.drop(33).map { it to 0.toByte() }))
        runCurrent()
        assertEquals(timestamps.take(64), received)

        stream.deliverPacket(packet(listOf(65u to 0.toByte())))
        runCurrent()
        assertEquals(timestamps.take(64) + 65u, received)
    }

    private fun packet(frames: List<Pair<UInt, Byte>>): ByteArray =
        ByteBuffer.allocate(22 + frames.size * 6).order(ByteOrder.LITTLE_ENDIAN).apply {
            put(4, MessageOpcode.MICROPHONE_STREAM.value)
            put(6, 1)
            position(22)
            for ((timestamp, accessUnit) in frames) {
                putInt(timestamp.toInt())
                put(1)
                put(accessUnit)
            }
        }.array()
}
