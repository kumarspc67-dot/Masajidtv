package com.example.ui.viewmodel

import com.example.data.model.DisplayMode
import com.example.data.model.MosqueSettings
import com.example.data.model.PrayerName
import com.example.data.model.PrayerTimeSlot
import com.example.ui.audio.PrayerAlertEventType
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal const val IQAMAH_BANNER_DURATION_SEC = 12
private const val JUMAT_WINDOW_DURATION_SEC = 40 * 60L

internal data class AlertSimulationState(
    val runId: Long,
    val prayer: PrayerName,
    val elapsedSec: Int = 0,
    val azanSec: Int = 5,
    val iqamahSec: Int = 12,
    val bannerSec: Int = 6,
    val sholatSec: Int = 4
) {
    val totalSec: Int get() = azanSec + iqamahSec + bannerSec + sholatSec
}

internal data class AutoAzanSkip(
    val slotKey: String,
    val iqamahStartEpochSec: Long
)

internal data class ManualTimerState(
    val mode: DisplayMode,
    val runId: Long,
    val activePrayer: PrayerName,
    val azanRemainingSec: Int,
    val azanTotalSec: Int,
    val iqamahRemainingSec: Int,
    val iqamahTotalSec: Int,
    val isIqamahBannerActive: Boolean,
    val bannerRemainingSec: Int,
    val sholatRemainingSec: Int
)

internal data class NextPrayerCountdown(
    val formatted: String,
    val secondsRemaining: Long?
)

internal data class ModeEvalOutput(
    val mode: DisplayMode,
    val activePrayer: PrayerName,
    val azanRemainingSec: Int,
    val azanTotalSec: Int,
    val iqamahRemainingSec: Int,
    val iqamahTotalSec: Int,
    val isIqamahBannerActive: Boolean,
    val sholatRemainingSec: Int,
    val isSimulationRunning: Boolean,
    val updatedSimulation: AlertSimulationState?,
    val updatedManual: ManualTimerState?,
    val clearAutoAzanSkip: Boolean = false,
    val eventScopeKey: String? = null,
    val modeEventKey: String? = null,
    val modeEventType: PrayerAlertEventType? = null,
    val phaseElapsedSec: Long = 0L,
    val isAutoMode: Boolean = false
)

internal object PrayerCountdownEvaluator {

    fun computeCountdownToNext(
        slots: List<PrayerTimeSlot>,
        nowSec: ZonedDateTime
    ): NextPrayerCountdown {
        val next = slots.firstOrNull { it.isNext } ?: return NextPrayerCountdown("--:--:--", null)
        val today = nowSec.toLocalDate()
        var target = ZonedDateTime.of(today, LocalTime.of(next.hour, next.minute, 0), nowSec.zone)
        if (!target.isAfter(nowSec)) {
            target = target.plusDays(1)
        }
        val diff = Duration.between(nowSec, target).seconds.coerceAtLeast(0L)
        val hours = diff / 3600
        val minutes = (diff % 3600) / 60
        val seconds = diff % 60
        return NextPrayerCountdown(
            formatted = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds),
            secondsRemaining = diff
        )
    }

    fun evaluate(
        settings: MosqueSettings,
        nowSec: ZonedDateTime,
        slots: List<PrayerTimeSlot>,
        simulation: AlertSimulationState?,
        manual: ManualTimerState?,
        autoAzanSkip: AutoAzanSkip?,
        isClockTick: Boolean
    ): ModeEvalOutput {
        if (simulation != null) {
            val nextElapsed = if (isClockTick) simulation.elapsedSec + 1 else simulation.elapsedSec
            if (nextElapsed < simulation.totalSec) {
                return evaluateSimulation(simulation.copy(elapsedSec = nextElapsed))
            }
        }

        if (manual != null) {
            val manualResult = evaluateManual(
                manual = manual,
                settings = settings,
                isClockTick = isClockTick
            )
            if (manualResult != null) {
                return manualResult
            }
        }

        return evaluateAutomaticOrNormal(
            settings = settings,
            nowSec = nowSec,
            slots = slots,
            autoAzanSkip = autoAzanSkip
        )
    }

    private fun evaluateSimulation(sim: AlertSimulationState): ModeEvalOutput {
        val e = sim.elapsedSec
        val az = sim.azanSec.coerceAtLeast(0)
        val iq = sim.iqamahSec.coerceAtLeast(1)
        val bn = sim.bannerSec.coerceAtLeast(1)
        val scope = "sim:${sim.runId}"

        return when {
            e < az -> ModeEvalOutput(
                mode = DisplayMode.AZAN,
                activePrayer = sim.prayer,
                azanRemainingSec = az - e,
                azanTotalSec = az.coerceAtLeast(1),
                iqamahRemainingSec = iq,
                iqamahTotalSec = iq,
                isIqamahBannerActive = false,
                sholatRemainingSec = sim.sholatSec,
                isSimulationRunning = true,
                updatedSimulation = sim,
                updatedManual = null,
                eventScopeKey = scope,
                modeEventKey = "$scope:AZAN",
                modeEventType = PrayerAlertEventType.AZAN_ARRIVED,
                phaseElapsedSec = e.toLong()
            )

            e < az + iq -> {
                val phaseElapsed = e - az
                ModeEvalOutput(
                    mode = DisplayMode.IQAMAH,
                    activePrayer = sim.prayer,
                    azanRemainingSec = 0,
                    azanTotalSec = az.coerceAtLeast(1),
                    iqamahRemainingSec = az + iq - e,
                    iqamahTotalSec = iq,
                    isIqamahBannerActive = false,
                    sholatRemainingSec = sim.sholatSec,
                    isSimulationRunning = true,
                    updatedSimulation = sim,
                    updatedManual = null,
                    eventScopeKey = scope,
                    modeEventKey = "$scope:IQAMAH",
                    modeEventType = if (az == 0) {
                        PrayerAlertEventType.AZAN_ARRIVED
                    } else {
                        PrayerAlertEventType.IQAMAH_STARTED
                    },
                    phaseElapsedSec = phaseElapsed.toLong()
                )
            }

            e < az + iq + bn -> {
                val phaseElapsed = e - (az + iq)
                ModeEvalOutput(
                    mode = DisplayMode.IQAMAH,
                    activePrayer = sim.prayer,
                    azanRemainingSec = 0,
                    azanTotalSec = az.coerceAtLeast(1),
                    iqamahRemainingSec = 0,
                    iqamahTotalSec = iq,
                    isIqamahBannerActive = true,
                    sholatRemainingSec = sim.sholatSec,
                    isSimulationRunning = true,
                    updatedSimulation = sim,
                    updatedManual = null,
                    eventScopeKey = scope,
                    modeEventKey = "$scope:IQAMAH_REACHED",
                    modeEventType = PrayerAlertEventType.IQAMAH_REACHED,
                    phaseElapsedSec = phaseElapsed.toLong()
                )
            }

            else -> ModeEvalOutput(
                mode = DisplayMode.SHOLAT,
                activePrayer = sim.prayer,
                azanRemainingSec = 0,
                azanTotalSec = az.coerceAtLeast(1),
                iqamahRemainingSec = 0,
                iqamahTotalSec = iq,
                isIqamahBannerActive = false,
                sholatRemainingSec = (sim.totalSec - e).coerceAtLeast(1),
                isSimulationRunning = true,
                updatedSimulation = sim,
                updatedManual = null,
                eventScopeKey = scope,
                modeEventKey = "$scope:SHOLAT",
                modeEventType = null,
                phaseElapsedSec = (e - (az + iq + bn)).toLong()
            )
        }
    }

    private fun evaluateManual(
        manual: ManualTimerState,
        settings: MosqueSettings,
        isClockTick: Boolean
    ): ModeEvalOutput? {
        var next = manual
        if (isClockTick) {
            next = when (manual.mode) {
                DisplayMode.AZAN -> {
                    if (manual.azanRemainingSec > 1) {
                        manual.copy(azanRemainingSec = manual.azanRemainingSec - 1)
                    } else {
                        val iqTot = (settings.iqamahMinutesFor(manual.activePrayer) * 60).coerceAtLeast(60)
                        manual.copy(
                            mode = DisplayMode.IQAMAH,
                            azanRemainingSec = 0,
                            iqamahRemainingSec = iqTot,
                            iqamahTotalSec = iqTot,
                            isIqamahBannerActive = false,
                            bannerRemainingSec = 0
                        )
                    }
                }

                DisplayMode.IQAMAH -> {
                    if (!manual.isIqamahBannerActive) {
                        if (manual.iqamahRemainingSec > 1) {
                            manual.copy(iqamahRemainingSec = manual.iqamahRemainingSec - 1)
                        } else {
                            manual.copy(
                                iqamahRemainingSec = 0,
                                isIqamahBannerActive = true,
                                bannerRemainingSec = IQAMAH_BANNER_DURATION_SEC
                            )
                        }
                    } else if (manual.bannerRemainingSec > 1) {
                        manual.copy(bannerRemainingSec = manual.bannerRemainingSec - 1)
                    } else {
                        manual.copy(
                            mode = DisplayMode.SHOLAT,
                            isIqamahBannerActive = false,
                            bannerRemainingSec = 0,
                            sholatRemainingSec = (settings.sholatDurationMinutes * 60).coerceAtLeast(60)
                        )
                    }
                }

                DisplayMode.SHOLAT -> {
                    if (manual.sholatRemainingSec > 1) {
                        manual.copy(sholatRemainingSec = manual.sholatRemainingSec - 1)
                    } else {
                        return null
                    }
                }

                else -> manual
            }
        }

        val scope = "manual:${next.runId}"
        val (eventKey, eventType) = when {
            next.mode == DisplayMode.AZAN -> "$scope:AZAN" to PrayerAlertEventType.AZAN_ARRIVED
            next.mode == DisplayMode.IQAMAH && next.isIqamahBannerActive ->
                "$scope:IQAMAH_REACHED" to PrayerAlertEventType.IQAMAH_REACHED
            next.mode == DisplayMode.IQAMAH -> "$scope:IQAMAH" to PrayerAlertEventType.IQAMAH_STARTED
            else -> "$scope:${next.mode.name}" to null
        }

        return ModeEvalOutput(
            mode = next.mode,
            activePrayer = next.activePrayer,
            azanRemainingSec = next.azanRemainingSec,
            azanTotalSec = next.azanTotalSec.coerceAtLeast(1),
            iqamahRemainingSec = next.iqamahRemainingSec,
            iqamahTotalSec = next.iqamahTotalSec.coerceAtLeast(1),
            isIqamahBannerActive = next.isIqamahBannerActive,
            sholatRemainingSec = next.sholatRemainingSec,
            isSimulationRunning = false,
            updatedSimulation = null,
            updatedManual = next,
            eventScopeKey = scope,
            modeEventKey = eventKey,
            modeEventType = eventType,
            phaseElapsedSec = 0L
        )
    }

    private fun evaluateAutomaticOrNormal(
        settings: MosqueSettings,
        nowSec: ZonedDateTime,
        slots: List<PrayerTimeSlot>,
        autoAzanSkip: AutoAzanSkip?
    ): ModeEvalOutput {
        if (settings.autoPrayerModeEnabled && slots.isNotEmpty()) {
            val today = nowSec.toLocalDate()
            val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val nowEpoch = nowSec.toEpochSecond()

            for (slot in slots) {
                val prayerZdt = ZonedDateTime.of(today, LocalTime.of(slot.hour, slot.minute, 0), nowSec.zone)
                val elapsedSec = Duration.between(prayerZdt, nowSec).seconds
                if (elapsedSec < 0) continue

                val slotKey = "$todayIso|${slot.prayer.name}"
                val rawAzanDur = settings.azanDurationSeconds.coerceAtLeast(0).toLong()
                val isSkippedAzan = autoAzanSkip?.slotKey == slotKey
                val postAzanElapsed = if (isSkippedAzan) {
                    (nowEpoch - autoAzanSkip.iqamahStartEpochSec).coerceAtLeast(0L)
                } else {
                    elapsedSec - rawAzanDur
                }
                val iqamahDur = (settings.iqamahMinutesFor(slot.prayer) * 60L).coerceAtLeast(60L)
                val bannerDur = IQAMAH_BANNER_DURATION_SEC.toLong()
                val sholatDur = (settings.sholatDurationMinutes * 60L).coerceAtLeast(60L)

                if (settings.autoJumatModeEnabled &&
                    nowSec.dayOfWeek == DayOfWeek.FRIDAY &&
                    slot.prayer == PrayerName.DZUHUR
                ) {
                    if (!isSkippedAzan && elapsedSec < rawAzanDur) {
                        return ModeEvalOutput(
                            mode = DisplayMode.AZAN,
                            activePrayer = slot.prayer,
                            azanRemainingSec = (rawAzanDur - elapsedSec).toInt(),
                            azanTotalSec = rawAzanDur.toInt().coerceAtLeast(1),
                            iqamahRemainingSec = 0,
                            iqamahTotalSec = iqamahDur.toInt(),
                            isIqamahBannerActive = false,
                            sholatRemainingSec = 0,
                            isSimulationRunning = false,
                            updatedSimulation = null,
                            updatedManual = null,
                            eventScopeKey = slotKey,
                            modeEventKey = "$slotKey:AZAN",
                            modeEventType = PrayerAlertEventType.AZAN_ARRIVED,
                            phaseElapsedSec = elapsedSec,
                            isAutoMode = true
                        )
                    }
                    if (elapsedSec < JUMAT_WINDOW_DURATION_SEC) {
                        return ModeEvalOutput(
                            mode = DisplayMode.JUMAT,
                            activePrayer = PrayerName.DZUHUR,
                            azanRemainingSec = 0,
                            azanTotalSec = rawAzanDur.toInt().coerceAtLeast(1),
                            iqamahRemainingSec = 0,
                            iqamahTotalSec = iqamahDur.toInt(),
                            isIqamahBannerActive = false,
                            sholatRemainingSec = (JUMAT_WINDOW_DURATION_SEC - elapsedSec).toInt(),
                            isSimulationRunning = false,
                            updatedSimulation = null,
                            updatedManual = null,
                            eventScopeKey = slotKey,
                            modeEventKey = "$slotKey:JUMAT",
                            modeEventType = if (rawAzanDur == 0L && !isSkippedAzan) {
                                PrayerAlertEventType.AZAN_ARRIVED
                            } else {
                                null
                            },
                            phaseElapsedSec = elapsedSec,
                            isAutoMode = true
                        )
                    }
                }

                if (!isSkippedAzan && elapsedSec < rawAzanDur) {
                    return ModeEvalOutput(
                        mode = DisplayMode.AZAN,
                        activePrayer = slot.prayer,
                        azanRemainingSec = (rawAzanDur - elapsedSec).toInt(),
                        azanTotalSec = rawAzanDur.toInt().coerceAtLeast(1),
                        iqamahRemainingSec = iqamahDur.toInt(),
                        iqamahTotalSec = iqamahDur.toInt(),
                        isIqamahBannerActive = false,
                        sholatRemainingSec = sholatDur.toInt(),
                        isSimulationRunning = false,
                        updatedSimulation = null,
                        updatedManual = null,
                        eventScopeKey = slotKey,
                        modeEventKey = "$slotKey:AZAN",
                        modeEventType = PrayerAlertEventType.AZAN_ARRIVED,
                        phaseElapsedSec = elapsedSec,
                        isAutoMode = true
                    )
                } else if (postAzanElapsed in 0 until iqamahDur) {
                    return ModeEvalOutput(
                        mode = DisplayMode.IQAMAH,
                        activePrayer = slot.prayer,
                        azanRemainingSec = 0,
                        azanTotalSec = rawAzanDur.toInt().coerceAtLeast(1),
                        iqamahRemainingSec = (iqamahDur - postAzanElapsed).toInt(),
                        iqamahTotalSec = iqamahDur.toInt(),
                        isIqamahBannerActive = false,
                        sholatRemainingSec = sholatDur.toInt(),
                        isSimulationRunning = false,
                        updatedSimulation = null,
                        updatedManual = null,
                        eventScopeKey = slotKey,
                        modeEventKey = "$slotKey:IQAMAH",
                        modeEventType = if (rawAzanDur == 0L && !isSkippedAzan) {
                            PrayerAlertEventType.AZAN_ARRIVED
                        } else {
                            PrayerAlertEventType.IQAMAH_STARTED
                        },
                        phaseElapsedSec = postAzanElapsed,
                        isAutoMode = true
                    )
                } else if (postAzanElapsed in iqamahDur until (iqamahDur + bannerDur)) {
                    return ModeEvalOutput(
                        mode = DisplayMode.IQAMAH,
                        activePrayer = slot.prayer,
                        azanRemainingSec = 0,
                        azanTotalSec = rawAzanDur.toInt().coerceAtLeast(1),
                        iqamahRemainingSec = 0,
                        iqamahTotalSec = iqamahDur.toInt(),
                        isIqamahBannerActive = true,
                        sholatRemainingSec = sholatDur.toInt(),
                        isSimulationRunning = false,
                        updatedSimulation = null,
                        updatedManual = null,
                        eventScopeKey = slotKey,
                        modeEventKey = "$slotKey:IQAMAH_REACHED",
                        modeEventType = PrayerAlertEventType.IQAMAH_REACHED,
                        phaseElapsedSec = postAzanElapsed - iqamahDur,
                        isAutoMode = true
                    )
                } else if (postAzanElapsed in (iqamahDur + bannerDur) until (iqamahDur + bannerDur + sholatDur)) {
                    return ModeEvalOutput(
                        mode = DisplayMode.SHOLAT,
                        activePrayer = slot.prayer,
                        azanRemainingSec = 0,
                        azanTotalSec = rawAzanDur.toInt().coerceAtLeast(1),
                        iqamahRemainingSec = 0,
                        iqamahTotalSec = iqamahDur.toInt(),
                        isIqamahBannerActive = false,
                        sholatRemainingSec = (iqamahDur + bannerDur + sholatDur - postAzanElapsed).toInt(),
                        isSimulationRunning = false,
                        updatedSimulation = null,
                        updatedManual = null,
                        eventScopeKey = slotKey,
                        modeEventKey = "$slotKey:SHOLAT",
                        modeEventType = null,
                        phaseElapsedSec = postAzanElapsed - (iqamahDur + bannerDur),
                        isAutoMode = true
                    )
                }
            }
        }

        val fallbackNext = slots.firstOrNull { it.isNext }?.prayer ?: PrayerName.DZUHUR
        val iqTot = (settings.iqamahMinutesFor(fallbackNext) * 60).coerceAtLeast(60)
        return ModeEvalOutput(
            mode = DisplayMode.NORMAL,
            activePrayer = fallbackNext,
            azanRemainingSec = settings.azanDurationSeconds,
            azanTotalSec = settings.azanDurationSeconds.coerceAtLeast(1),
            iqamahRemainingSec = iqTot,
            iqamahTotalSec = iqTot,
            isIqamahBannerActive = false,
            sholatRemainingSec = settings.sholatDurationMinutes * 60,
            isSimulationRunning = false,
            updatedSimulation = null,
            updatedManual = null,
            clearAutoAzanSkip = true,
            isAutoMode = true
        )
    }
}
