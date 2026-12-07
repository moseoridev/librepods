package me.kavishdevar.librepods.core.data.heartrate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartRateSampleTest {
    @Test
    fun acceptsOnlyHeartRatesWithinTheReportRange() {
        fun report(bpm: Int) = ByteArray(18).apply { this[1] = bpm.toByte() }

        assertEquals(30, parseHeartRateBpm(report(30)))
        assertEquals(220, parseHeartRateBpm(report(220)))
        for (bpm in listOf(0, 29, 221, 255)) {
            assertNull("Invalid report with $bpm bpm", parseHeartRateBpm(report(bpm)))
        }
    }

    @Test
    fun keepsTheExistingReportLengthAndStatusChecks() {
        val report = ByteArray(18).apply { this[1] = 72 }
        assertNull(parseHeartRateBpm(report.copyOf(17)))
        report[17] = 1
        assertNull(parseHeartRateBpm(report))
    }
}
