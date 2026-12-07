package me.kavishdevar.librepods.core.data.heartrate

import kotlin.time.Instant

data class HeartRateSample (
    val bpm: Int,
    val timestamp: Instant
)

internal fun parseHeartRateBpm(payload: ByteArray): Int? {
    if (payload.size != 18 || payload[17] != 0.toByte()) return null
    return payload[1].toUByte().toInt().takeIf { it in 30..220 }
}
