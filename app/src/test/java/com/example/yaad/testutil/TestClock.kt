package com.example.yaad.testutil

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

object TestClock {
    val clock: Clock = Clock.fixed(Instant.parse("2026-03-30T12:00:00Z"), ZoneId.of("UTC"))
}
