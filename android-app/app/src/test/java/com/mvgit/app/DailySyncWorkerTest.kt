package com.mvgit.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DailySyncWorkerTest {
  private val zone = ZoneId.of("Asia/Shanghai")

  @Test
  fun computesDelayUntilNextMorningNine() {
    val now = ZonedDateTime.of(2026, 3, 23, 8, 30, 0, 0, zone)
    val delayMillis = DailySyncWorker.computeInitialDelayMillis(now)

    assertEquals(30 * 60 * 1000L, delayMillis)
  }

  @Test
  fun rollsOverToNextDayAfterNine() {
    val now = ZonedDateTime.of(2026, 3, 23, 10, 0, 0, 0, zone)
    val delayMillis = DailySyncWorker.computeInitialDelayMillis(now)

    assertEquals(23 * 60 * 60 * 1000L, delayMillis)
  }
}
