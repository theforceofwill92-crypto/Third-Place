package com.example.engine

import com.example.model.DriverTrait
import com.example.model.RaceLogEntry
import com.example.model.TeamOrderControversy
import com.example.model.TrackFlag
import kotlin.math.abs
import kotlin.random.Random

internal data class TeamOrderLapOutcome(
    val lapEvents: List<RaceLogEntry> = emptyList(),
    val logSummaries: List<String> = emptyList(),
    val moraleDeltas: Map<String, Int> = emptyMap(),
    val newControversy: TeamOrderControversy? = null,
    val hadDefianceFanBoost: Boolean = false,
)

internal object TeamOrderRaceStep {

    private val defianceQuotes = listOf(
        "No chance! Tell him to catch me on pace.",
        "I'm faster on these tires — stop asking me to move over!",
        "Not today. I didn't brake this late to hand away a podium.",
        "Copy… radio breaking up… keeping my foot down!",
    )

    fun evaluateLateRaceTeamOrders(
        lap: Int,
        totalLaps: Int,
        roundNumber: Int,
        trackName: String,
        trackFlag: TrackFlag,
        sortedCars: List<SimCar>,
        codedOrdersBanned: Boolean,
        alreadyTriggeredTeams: MutableSet<String>,
        allowNewControversy: Boolean,
        rng: Random,
    ): TeamOrderLapOutcome {
        if (codedOrdersBanned || trackFlag != TrackFlag.GREEN) return TeamOrderLapOutcome()
        if (lap < (totalLaps * 0.62).toInt()) return TeamOrderLapOutcome()

        val running = sortedCars.filter { it.status == "RUN" }
        val logs = mutableListOf<RaceLogEntry>()
        val summaries = mutableListOf<String>()
        val morale = mutableMapOf<String, Int>()
        var controversy: TeamOrderControversy? = null
        var defianceFan = false

        val allDrivers = running.map { it.driver }
        for (i in 1 until minOf(running.size, 8)) {
            val behind = running[i]
            val ahead = running[i - 1]
            if (ahead.team.id != behind.team.id) continue
            if (ahead.team.id in alreadyTriggeredTeams) continue
            val gap = abs(behind.totalSeconds - ahead.totalSeconds)
            if (gap > 1.8) continue

            val behindIsOne = DriverEcosystem.isNumberOneDriver(behind.driver, allDrivers)
            val aheadIsOne = DriverEcosystem.isNumberOneDriver(ahead.driver, allDrivers)
            if (!behindIsOne || aheadIsOne) continue

            alreadyTriggeredTeams.add(ahead.team.id)
            val aheadTraits = DriverEcosystem.resolveTraits(ahead.driver)
            val isTeamPlayer = DriverTrait.TEAM_PLAYER in aheadTraits
            val isHothead = DriverTrait.HOTHEAD in aheadTraits
            val defyChance = when {
                isTeamPlayer -> 0.0
                isHothead -> 0.68
                ahead.driver.aggression >= 84 -> 0.42
                else -> 0.14
            }

            if (rng.nextDouble() < defyChance) {
                defianceFan = true
                val quote = defianceQuotes.random(rng)
                val headline = "Radio Defiance: ${ahead.driver.code} Ignores Team Orders"
                val detail = "${ahead.driver.lastName} refuses to let #1 teammate ${behind.driver.lastName} through at P${i}-P${i + 1}."
                logs.add(
                    RaceLogEntry(
                        id = "ev_r${roundNumber}_to_defy_${lap}_${ahead.driver.code}",
                        lap = lap, flag = trackFlag, headline = headline, detail = "\"$quote\"", accentType = "DANGER",
                    ),
                )
                summaries.add("Rd $roundNumber: ${ahead.driver.code} defied ${ahead.team.shortName} team orders vs ${behind.driver.code}!")
                morale[behind.driver.id] = (morale[behind.driver.id] ?: 0) - 4
                morale[ahead.driver.id] = (morale[ahead.driver.id] ?: 0) - 2
                if (allowNewControversy && controversy == null) {
                    controversy = TeamOrderControversy(
                        id = "toc_${roundNumber}_${lap}_${ahead.team.id}",
                        roundNumber = roundNumber,
                        trackName = trackName,
                        teamId = ahead.team.id,
                        teamName = ahead.team.name,
                        numberOneDriverId = behind.driver.id,
                        numberOneName = behind.driver.fullName,
                        defiantDriverId = ahead.driver.id,
                        defiantName = ahead.driver.fullName,
                        radioQuote = quote,
                        headline = headline,
                        summary = detail,
                    )
                }
            } else {
                // Clean teammate swap favoring #1
                val swapTarget = ahead.totalSeconds
                ahead.totalSeconds = behind.totalSeconds + 0.35
                behind.totalSeconds = swapTarget
                val headline = "Team Orders: ${ahead.driver.code} Yields to ${behind.driver.code}"
                val detail = if (isTeamPlayer) {
                    "${ahead.driver.lastName} obeys pitwall smoothly (Team Player — zero morale loss)."
                } else {
                    "${ahead.team.shortName} orders P${i}-P${i + 1} swap favoring #1 driver ${behind.driver.lastName}."
                }
                logs.add(
                    RaceLogEntry(
                        id = "ev_r${roundNumber}_to_swap_${lap}_${ahead.driver.code}",
                        lap = lap, flag = trackFlag, headline = headline, detail = detail, accentType = "WARN",
                    ),
                )
                summaries.add("Rd $roundNumber: ${ahead.team.shortName} swapped ${ahead.driver.code} for #1 ${behind.driver.code}.")
                morale[behind.driver.id] = (morale[behind.driver.id] ?: 0) + 2
                if (!isTeamPlayer) morale[ahead.driver.id] = (morale[ahead.driver.id] ?: 0) - 3
            }
        }
        return TeamOrderLapOutcome(logs, summaries, morale, controversy, defianceFan)
    }
}
