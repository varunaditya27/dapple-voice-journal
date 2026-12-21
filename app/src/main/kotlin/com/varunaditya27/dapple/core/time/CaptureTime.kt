package com.varunaditya27.dapple.core.time

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** Wall-clock context at the moment of capture. Durations must never be derived from this. */
data class CaptureTime(
    val epochMs: Long,
    val zoneId: String,
    val utcOffsetSeconds: Int,
    val localDate: LocalDate,
) {
    companion object {
        fun now(clock: Clock = Clock.systemDefaultZone()): CaptureTime {
            val instant = clock.instant()
            val zone: ZoneId = clock.zone
            return CaptureTime(
                epochMs = instant.toEpochMilli(),
                zoneId = zone.id,
                utcOffsetSeconds = zone.rules.getOffset(instant).totalSeconds,
                localDate = instant.atZone(zone).toLocalDate(),
            )
        }
    }
}
