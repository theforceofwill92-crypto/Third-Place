package com.example.engine

import com.example.model.Driver
import com.example.model.QualifyingEntry
import com.example.model.Team
import com.example.model.Track
import com.example.model.WeatherCondition
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object QualifyingEngine {

    fun simulateQualifying(
        track: Track,
        teams: List<Team>,
        drivers: List<Driver>,
        seed: Long = System.currentTimeMillis(),
    ): List<QualifyingEntry> {
        val rng = Random(seed)
        val teamMap = teams.associateBy { it.id }
        val activeDrivers = drivers.filter { it.teamId != null && teamMap.containsKey(it.teamId) }

        val rawTimes = activeDrivers.map { driver ->
            val team = teamMap[driver.teamId]!!
            val carScore = RegulationEngine.effectiveCarScore(team, track)
            val isWetQuali = track.primaryWeather == WeatherCondition.RAIN || track.primaryWeather == WeatherCondition.STORM || track.primaryWeather == WeatherCondition.DAMP
            val traits = DriverEcosystem.resolveTraits(driver)
            val qualiTraitBoost = (if (com.example.model.DriverTrait.QUALIFYING_SPECIALIST in traits) 3.0 else 0.0) +
                (if (isWetQuali && com.example.model.DriverTrait.RAIN_MASTER in traits) 4.0 else 0.0)
            val driverScore = (driver.pace + qualiTraitBoost) * 0.65 + driver.consistency * 0.20 +
                if (isWetQuali) driver.wetSkill * 0.15 else driver.racecraft * 0.15
            val trackEvolutionBias = track.overtakeDifficulty * 0.35
            val perfDelta = ((94.0 - carScore) * (0.135 + track.overtakeDifficulty * 0.03)) +
                ((94.0 - driverScore) * (0.085 + trackEvolutionBias * 0.04))
            val noise = rng.nextDouble(-0.28, 0.34) * (1.15 - track.overtakeDifficulty * 0.25)
            val weatherDrag = if (track.primaryWeather.gripMultiplier < 0.95) {
                (1.0 - track.primaryWeather.gripMultiplier) * 58.0
            } else {
                0.0
            }
            val lapTime = max(12.0, track.baseLapSeconds + perfDelta + weatherDrag + noise)
            Pair(driver, lapTime)
        }.sortedBy { it.second }

        val gridOrder = rawTimes.mapIndexed { index, pair ->
            val targetSlot = min(rawTimes.size - 1, index + pair.first.pendingGridDrop)
            Triple(pair.first, pair.second, targetSlot + rng.nextDouble(0.0, 0.01))
        }.sortedBy { it.third }

        val poleTime = rawTimes.firstOrNull()?.second ?: track.baseLapSeconds
        return gridOrder.mapIndexed { idx, triple ->
            val driver = triple.first
            val time = triple.second
            val eliminated = when {
                idx >= 15 -> "Q1"
                idx >= 10 -> "Q2"
                else -> "Q3"
            }
            QualifyingEntry(
                driverId = driver.id,
                teamId = driver.teamId!!,
                bestLapSeconds = time,
                gapToPoleSeconds = max(0.0, time - poleTime),
                gridPosition = idx + 1,
                eliminatedSession = eliminated,
            )
        }
    }
}
