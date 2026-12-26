package com.example.engine

import com.example.model.RaceLogEntry
import com.example.model.Rivalry
import com.example.model.TrackFlag
import kotlin.math.abs
import kotlin.random.Random

internal data class RivalryLapOutcome(
    val duelingDriverIds: Set<String>,
    val lapEvents: List<RaceLogEntry>,
    val newEscalations: List<RivalryEscalationEvent>,
    val hadBoilingClash: Boolean,
)

internal object RivalryRaceStep {

    fun evaluateLapBattles(
        lap: Int,
        roundNumber: Int,
        trackFlag: TrackFlag,
        sortedCars: List<SimCar>,
        rivalries: List<Rivalry>,
        battleStreaks: MutableMap<String, Int>,
        triggeredPairs: MutableSet<String>,
        rng: Random,
        isCrownJewel: Boolean = false,
    ): RivalryLapOutcome {
        val duelingIds = mutableSetOf<String>()
        val logs = mutableListOf<RaceLogEntry>()
        val escalations = mutableListOf<RivalryEscalationEvent>()
        var boilingClash = false
        val running = sortedCars.filter { it.status == "RUN" }
        val activePairs = mutableSetOf<String>()

        for (i in 1 until running.size) {
            val behind = running[i]
            val ahead = running[i - 1]
            val gap = abs(behind.totalSeconds - ahead.totalSeconds)
            val pairKey = listOf(ahead.driver.id, behind.driver.id).sorted().joinToString("_")
            val rivalry = RivalryEngine.findRivalry(rivalries, ahead.driver.id, behind.driver.id)
            val isBoiling = rivalry?.isBoilingPoint == true

            val hotheadPair = DriverEcosystem.hasTrait(ahead.driver, com.example.model.DriverTrait.HOTHEAD) ||
                DriverEcosystem.hasTrait(behind.driver, com.example.model.DriverTrait.HOTHEAD)
            val clashMult = if (hotheadPair) 1.25 else 1.0

            if (isBoiling && gap <= 1.2) {
                duelingIds.add(ahead.driver.id)
                duelingIds.add(behind.driver.id)
                // Boost overtaking aggression between boiling-point rivals
                if (trackFlag == TrackFlag.GREEN && rng.nextDouble() < 0.35 * clashMult) {
                    behind.totalSeconds -= rng.nextDouble(0.18, 0.55)
                }
                // Double wheel-to-wheel collision probability (+25% for Hothead)
                if (trackFlag == TrackFlag.GREEN && rng.nextDouble() < 0.042 * clashMult && pairKey !in triggeredPairs) {
                    triggeredPairs.add(pairKey)
                    boilingClash = true
                    val origin = if (isCrownJewel) "Crown Jewel Lap $lap Clash" else "Lap $lap Wheel-to-Wheel Clash"
                    val crownMult = if (isCrownJewel) 2.0 else 1.0
                    escalations.add(RivalryEscalationEvent(ahead.driver.id, behind.driver.id, (28 * clashMult * crownMult).toInt(), origin, isClash = true))
                    ahead.totalSeconds += 2.2
                    behind.totalSeconds += 2.8
                    logs.add(
                        RaceLogEntry(
                            id = "ev_r${roundNumber}_rivclash_${lap}_${behind.driver.code}",
                            lap = lap,
                            flag = TrackFlag.YELLOW,
                            headline = "RIVAL CLASH: ${ahead.driver.code} & ${behind.driver.code}",
                            detail = "Boiling-point rivals bang wheels on lap $lap! Both lose time.",
                            accentType = "DANGER",
                        ),
                    )
                }
            }

            if (gap <= 0.5 && trackFlag == TrackFlag.GREEN) {
                activePairs.add(pairKey)
                val count = (battleStreaks[pairKey] ?: 0) + 1
                battleStreaks[pairKey] = count
                if (count >= 5 && pairKey !in triggeredPairs) {
                    triggeredPairs.add(pairKey)
                    val delta = (rng.nextInt(20, 31) * clashMult).toInt()
                    val origin = "Lap $lap 5-Lap Nose-to-Tail Duel"
                    escalations.add(RivalryEscalationEvent(ahead.driver.id, behind.driver.id, delta, origin, isClash = isBoiling))
                    if (isBoiling) boilingClash = true
                    logs.add(
                        RaceLogEntry(
                            id = "ev_r${roundNumber}_rivduel_${lap}_${behind.driver.code}",
                            lap = lap,
                            flag = trackFlag,
                            headline = "Feud Heating Up: ${ahead.driver.code} vs ${behind.driver.code}",
                            detail = "Intense 5-lap battle under 0.5s escalates rivalry (+$delta intensity).",
                            accentType = "WARN",
                        ),
                    )
                }
            }
        }
        battleStreaks.keys.retainAll(activePairs)
        return RivalryLapOutcome(duelingIds, logs, escalations, boilingClash)
    }
}
