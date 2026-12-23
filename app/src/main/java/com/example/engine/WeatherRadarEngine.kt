package com.example.engine

import com.example.model.RainIntensity
import com.example.model.TireCompound
import com.example.model.Track
import com.example.model.WeatherCondition
import com.example.model.WeatherRadarState
import kotlin.math.roundToInt
import kotlin.random.Random

internal class WeatherCellSimulator(
    private val volatility: Double,
    private val rng: Random,
    startWeather: WeatherCondition,
) {
    private var wetness: Double = when (startWeather) {
        WeatherCondition.STORM -> 84.0
        WeatherCondition.RAIN -> 58.0
        WeatherCondition.DAMP -> 34.0
        WeatherCondition.CLOUDY -> 8.0
        WeatherCondition.CLEAR -> 0.0
    }
    private var targetWetness: Double = wetness
    private var shiftCooldownLaps: Int = rng.nextInt(4, 9)
    private var prevWetness: Double = wetness
    private var hadWetCross: Boolean = false
    private var hadDryCross: Boolean = false

    fun currentWetness(): Int = wetness.roundToInt().coerceIn(0, 100)

    fun currentCondition(): WeatherCondition = when {
        wetness >= 76.0 -> WeatherCondition.STORM
        wetness >= 48.0 -> WeatherCondition.RAIN
        wetness >= 26.0 -> WeatherCondition.DAMP
        wetness >= 10.0 -> WeatherCondition.CLOUDY
        else -> WeatherCondition.CLEAR
    }

    fun stepLap(): Pair<WeatherRadarState, String?> {
        prevWetness = wetness
        shiftCooldownLaps--
        if (shiftCooldownLaps <= 0) {
            shiftCooldownLaps = rng.nextInt(5, 11)
            val roll = rng.nextDouble()
            targetWetness = when {
                roll < volatility * 0.28 -> rng.nextDouble(72.0, 96.0)
                roll < volatility * 0.62 -> rng.nextDouble(34.0, 66.0)
                roll < volatility * 0.80 -> rng.nextDouble(16.0, 32.0)
                else -> rng.nextDouble(0.0, 10.0)
            }
        }
        val delta = (targetWetness - wetness) * 0.28 + rng.nextDouble(-1.8, 1.8)
        wetness = (wetness + delta).coerceIn(0.0, 100.0)

        var crossoverAlert: String? = null
        if (prevWetness < 30.0 && wetness >= 30.0) {
            crossoverAlert = "CROSSOVER: 30% WET — Box for Inters!"
            hadWetCross = true
        } else if (prevWetness >= 25.0 && wetness < 25.0 && hadWetCross) {
            crossoverAlert = "CROSSOVER: <25% DRYING — Slick Window Open!"
            hadDryCross = true
        }

        val rainIntensity = when {
            wetness >= 76.0 -> RainIntensity.MONSOON
            wetness >= 48.0 -> RainIntensity.DOWNPOUR
            wetness >= 20.0 -> RainIntensity.DRIZZLE
            else -> RainIntensity.DRY
        }

        val forecast = (1..5).map { step ->
            val proj = wetness + (targetWetness - wetness) * (0.28 * step).coerceAtMost(1.0)
            proj.roundToInt().coerceIn(0, 100)
        }
        val eta = if (wetness < 28.0 && targetWetness >= 32.0) {
            forecast.indexOfFirst { it >= 30 }.takeIf { it >= 0 }?.plus(1)
        } else null

        val radar = WeatherRadarState(
            trackWetness = currentWetness(),
            rainIntensity = rainIntensity,
            incomingRainEtaLaps = eta,
            forecastWetness = forecast,
            crossoverAlert = crossoverAlert,
        )
        return radar to crossoverAlert
    }

    fun hasSeenCrossoverSwing(): Boolean = hadWetCross || hadDryCross

    companion object {
        fun isWrongCompoundForWetness(wetnessPct: Int, compound: TireCompound): Boolean {
            val isSlick = compound == TireCompound.SOFT || compound == TireCompound.MEDIUM || compound == TireCompound.HARD
            return (wetnessPct >= 30 && isSlick) || (wetnessPct < 25 && !isSlick)
        }

        fun wrongCompoundPenaltySeconds(wetnessPct: Int, compound: TireCompound): Double {
            val isSlick = compound == TireCompound.SOFT || compound == TireCompound.MEDIUM || compound == TireCompound.HARD
            return when {
                wetnessPct >= 65 && isSlick -> 8.2
                wetnessPct >= 42 && isSlick -> 6.4
                wetnessPct >= 30 && isSlick -> 4.3
                wetnessPct < 15 && compound == TireCompound.WET -> 7.6
                wetnessPct < 25 && compound == TireCompound.WET -> 5.8
                wetnessPct < 20 && compound == TireCompound.INTER -> 4.2
                else -> 0.0
            }
        }

        fun createForTrack(track: Track, rng: Random): WeatherCellSimulator =
            WeatherCellSimulator(track.weatherVolatility.coerceIn(0.18, 0.95), rng, track.primaryWeather)
    }
}
