package me.kavishdevar.librepods.core.data.audio

import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal class MicrophoneFrameStream {
    private val pendingFrames = MutableSharedFlow<MicrophoneFrame>(extraBufferCapacity = 64)
    val frames = pendingFrames.asSharedFlow()

    /** Called by the serial AACP packet reader. A slow decoder must never stall that reader. */
    fun deliverPacket(packet: ByteArray) {
        var dropped = 0
        for (frame in MicrophoneFrame.parsePacket(packet)) {
            if (!pendingFrames.tryEmit(frame)) dropped++
        }
        if (dropped != 0) Log.w("MicrophoneFrameStream", "Microphone buffer full, dropped $dropped frames")
    }
}
