package com.example

import com.example.data.model.DisplayMode
import com.example.data.model.MosqueSettings
import com.example.data.model.PrayerName
import com.example.data.model.PrayerTimeSlot
import com.example.ui.audio.PrayerAlertEventType
import com.example.ui.viewmodel.AlertSimulationState
import com.example.ui.viewmodel.AutoAzanSkip
import com.example.ui.viewmodel.ManualTimerState
import com.example.ui.viewmodel.PrayerCountdownEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerCountdownEvaluatorTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val sampleSlots = listOf(
        PrayerTimeSlot(PrayerName.SUBUH, "04:30", 4, 30),
        PrayerTimeSlot(PrayerName.DZUHUR, "12:00", 12, 0, isNext = true),
        PrayerTimeSlot(PrayerName.ASHAR, "15:15", 15, 15),
        PrayerTimeSlot(PrayerName.MAGHRIB, "18:00", 18, 0),
        PrayerTimeSlot(PrayerName.ISYA, "19:15", 19, 15)
    )

    @Test
    fun automaticFlow_transitionsAzanIqamahBannerSholatNormal() {
        val settings = MosqueSettings(
            azanDurationSeconds = 60,
            iqamahDzuhurMinutes = 2,
            sholatDurationMinutes = 5,
            autoPrayerModeEnabled = true,
            autoJumatModeEnabled = false
        )

        // 1 second before Dzuhur (11:59:59)
        val before = ZonedDateTime.of(2026, 6, 15, 11, 59, 59, 0, jakarta)
        val countdown = PrayerCountdownEvaluator.computeCountdownToNext(sampleSlots, before)
        assertEquals(1L, countdown.secondsRemaining)
        assertEquals("00:00:01", countdown.formatted)

        // Exact Dzuhur arrival (12:00:00) -> AZAN
        val atAzan = ZonedDateTime.of(2026, 6, 15, 12, 0, 0, 0, jakarta)
        val azanEval = PrayerCountdownEvaluator.evaluate(settings, atAzan, sampleSlots, null, null, null, true)
        assertEquals(DisplayMode.AZAN, azanEval.mode)
        assertEquals(60, azanEval.azanRemainingSec)
        assertEquals(PrayerAlertEventType.AZAN_ARRIVED, azanEval.modeEventType)
        assertEquals(0L, azanEval.phaseElapsedSec)

        // 60s later (12:01:00) -> IQAMAH countdown starts
        val atIqamahStart = ZonedDateTime.of(2026, 6, 15, 12, 1, 0, 0, jakarta)
        val iqEval = PrayerCountdownEvaluator.evaluate(settings, atIqamahStart, sampleSlots, null, null, null, true)
        assertEquals(DisplayMode.IQAMAH, iqEval.mode)
        assertEquals(120, iqEval.iqamahRemainingSec)
        assertEquals(120, iqEval.iqamahTotalSec)
        assertFalse(iqEval.isIqamahBannerActive)
        assertEquals(PrayerAlertEventType.IQAMAH_STARTED, iqEval.modeEventType)

        // 120s later (12:03:00) -> IQAMAH reached banner
        val atIqamahReached = ZonedDateTime.of(2026, 6, 15, 12, 3, 0, 0, jakarta)
        val reachedEval = PrayerCountdownEvaluator.evaluate(settings, atIqamahReached, sampleSlots, null, null, null, true)
        assertEquals(DisplayMode.IQAMAH, reachedEval.mode)
        assertEquals(0, reachedEval.iqamahRemainingSec)
        assertTrue(reachedEval.isIqamahBannerActive)
        assertEquals(PrayerAlertEventType.IQAMAH_REACHED, reachedEval.modeEventType)

        // 12s later (12:03:12) -> SHOLAT
        val atSholat = ZonedDateTime.of(2026, 6, 15, 12, 3, 12, 0, jakarta)
        val sholatEval = PrayerCountdownEvaluator.evaluate(settings, atSholat, sampleSlots, null, null, null, true)
        assertEquals(DisplayMode.SHOLAT, sholatEval.mode)
        assertEquals(300, sholatEval.sholatRemainingSec)
        assertNull(sholatEval.modeEventType)

        // After sholat (12:08:12) -> NORMAL
        val afterSholat = ZonedDateTime.of(2026, 6, 15, 12, 8, 12, 0, jakarta)
        val normalEval = PrayerCountdownEvaluator.evaluate(settings, afterSholat, sampleSlots, null, null, null, true)
        assertEquals(DisplayMode.NORMAL, normalEval.mode)
        assertTrue(normalEval.clearAutoAzanSkip)
    }

    @Test
    fun zeroAzanDuration_entersIqamahWithAzanArrivedEvent() {
        val settings = MosqueSettings(azanDurationSeconds = 0, iqamahDzuhurMinutes = 10)
        val atDzuhur = ZonedDateTime.of(2026, 6, 15, 12, 0, 0, 0, jakarta)
        val eval = PrayerCountdownEvaluator.evaluate(settings, atDzuhur, sampleSlots, null, null, null, true)
        assertEquals(DisplayMode.IQAMAH, eval.mode)
        assertEquals(600, eval.iqamahRemainingSec)
        assertEquals(PrayerAlertEventType.AZAN_ARRIVED, eval.modeEventType)
    }

    @Test
    fun manualTimer_doesNotDecrementWhenNotClockTick() {
        val settings = MosqueSettings()
        val now = ZonedDateTime.of(2026, 6, 15, 10, 0, 0, 0, jakarta)
        val manual = ManualTimerState(
            mode = DisplayMode.IQAMAH,
            runId = 1L,
            activePrayer = PrayerName.DZUHUR,
            azanRemainingSec = 0,
            azanTotalSec = 90,
            iqamahRemainingSec = 300,
            iqamahTotalSec = 600,
            isIqamahBannerActive = false,
            bannerRemainingSec = 0,
            sholatRemainingSec = 720
        )

        val nonTick = PrayerCountdownEvaluator.evaluate(settings, now, sampleSlots, null, manual, null, false)
        assertEquals(300, nonTick.iqamahRemainingSec)

        val tick = PrayerCountdownEvaluator.evaluate(settings, now.plusSeconds(1), sampleSlots, null, nonTick.updatedManual, null, true)
        assertEquals(299, tick.iqamahRemainingSec)
    }

    @Test
    fun autoAzanSkip_startsIqamahImmediately() {
        val settings = MosqueSettings(azanDurationSeconds = 90, iqamahDzuhurMinutes = 10)
        val skipTime = ZonedDateTime.of(2026, 6, 15, 12, 0, 20, 0, jakarta)
        val skip = AutoAzanSkip("2026-06-15|DZUHUR", skipTime.toEpochSecond())

        val eval = PrayerCountdownEvaluator.evaluate(settings, skipTime, sampleSlots, null, null, skip, false)
        assertEquals(DisplayMode.IQAMAH, eval.mode)
        assertEquals(600, eval.iqamahRemainingSec)
        assertEquals(PrayerAlertEventType.IQAMAH_STARTED, eval.modeEventType)
    }

    @Test
    fun simulation_completesFullCycleAndReturnsToNormal() {
        val settings = MosqueSettings()
        val now = ZonedDateTime.of(2026, 6, 15, 10, 0, 0, 0, jakarta)
        val sim = AlertSimulationState(runId = 7L, prayer = PrayerName.MAGHRIB, elapsedSec = 0, azanSec = 2, iqamahSec = 3, bannerSec = 2, sholatSec = 2)

        val t0 = PrayerCountdownEvaluator.evaluate(settings, now, sampleSlots, sim, null, null, false)
        assertEquals(DisplayMode.AZAN, t0.mode)
        assertEquals(2, t0.azanRemainingSec)
        assertTrue(t0.isSimulationRunning)

        val t2 = PrayerCountdownEvaluator.evaluate(settings, now, sampleSlots, sim.copy(elapsedSec = 2), null, null, false)
        assertEquals(DisplayMode.IQAMAH, t2.mode)
        assertEquals(3, t2.iqamahRemainingSec)
        assertEquals(PrayerAlertEventType.IQAMAH_STARTED, t2.modeEventType)

        val t5 = PrayerCountdownEvaluator.evaluate(settings, now, sampleSlots, sim.copy(elapsedSec = 5), null, null, false)
        assertEquals(DisplayMode.IQAMAH, t5.mode)
        assertTrue(t5.isIqamahBannerActive)
        assertEquals(PrayerAlertEventType.IQAMAH_REACHED, t5.modeEventType)

        val t7 = PrayerCountdownEvaluator.evaluate(settings, now, sampleSlots, sim.copy(elapsedSec = 7), null, null, false)
        assertEquals(DisplayMode.SHOLAT, t7.mode)
        assertEquals(2, t7.sholatRemainingSec)

        val done = PrayerCountdownEvaluator.evaluate(settings, now, sampleSlots, sim.copy(elapsedSec = 8), null, null, true)
        assertEquals(DisplayMode.NORMAL, done.mode)
        assertFalse(done.isSimulationRunning)
        assertNull(done.updatedSimulation)
    }
}
