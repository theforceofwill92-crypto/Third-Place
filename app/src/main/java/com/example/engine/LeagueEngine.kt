package com.example.engine

import com.example.model.DriverRaceResult
import com.example.model.IncidentSeverity
import com.example.model.IncidentStatus
import com.example.model.IncidentTicket
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RaceResult
import com.example.model.RegulationEffectType
import com.example.model.RegulationStatus
import com.example.model.StewardRulingType
import com.example.model.WeatherCondition
import kotlin.math.max
import kotlin.math.min

object LeagueEngine {

    fun commitRaceResult(
        state: LeagueState,
        raceResult: RaceResult,
        newIncidents: List<IncidentTicket>,
        injuredRiderRounds: Map<String, Int> = emptyMap(),
    ): LeagueState {
        val resultByDriver = raceResult.results.associateBy { it.driverId }
        val teamPointsDelta = mutableMapOf<String, Int>()
        val teamWinsDelta = mutableMapOf<String, Int>()
        val teamPodiumsDelta = mutableMapOf<String, Int>()
        val teamFlDelta = mutableMapOf<String, Int>()
        val teamPoleDelta = mutableMapOf<String, Int>()

        val poleTeamId = raceResult.qualifying.firstOrNull()?.teamId
        if (poleTeamId != null) {
            teamPoleDelta[poleTeamId] = (teamPoleDelta[poleTeamId] ?: 0) + 1
        }

        val updatedDrivers = state.drivers.map { d ->
            val r = resultByDriver[d.id]
            if (r == null) {
                d
            } else {
                teamPointsDelta[r.teamId] = (teamPointsDelta[r.teamId] ?: 0) + r.pointsAwarded
                if (r.finalPosition == 1 && r.status == "FIN") {
                    teamWinsDelta[r.teamId] = (teamWinsDelta[r.teamId] ?: 0) + 1
                }
                if (r.finalPosition <= 3 && r.status == "FIN") {
                    teamPodiumsDelta[r.teamId] = (teamPodiumsDelta[r.teamId] ?: 0) + 1
                }
                if (r.fastestLap) {
                    teamFlDelta[r.teamId] = (teamFlDelta[r.teamId] ?: 0) + 1
                }
                val won = if (r.finalPosition == 1 && r.status == "FIN") 1 else 0
                val pod = if (r.finalPosition <= 3 && r.status == "FIN") 1 else 0
                val pole = if (raceResult.poleDriverId == d.id) 1 else 0
                val dnf = if (r.status == "DNF") 1 else 0
                val fl = if (r.fastestLap) 1 else 0
                val moraleShift = when {
                    r.finalPosition == 1 -> 5
                    r.finalPosition <= 3 -> 3
                    r.status == "DNF" -> -4
                    r.positionsGained >= 3 -> 2
                    r.positionsGained <= -4 -> -3
                    else -> 0
                }
                d.copy(
                    seasonPoints = d.seasonPoints + r.pointsAwarded,
                    seasonWins = d.seasonWins + won,
                    careerWins = d.careerWins + won,
                    careerStarts = d.careerStarts + 1,
                    careerPodiums = d.careerPodiums + pod,
                    seasonPodiums = d.seasonPodiums + pod,
                    seasonPoles = d.seasonPoles + pole,
                    seasonDnfs = d.seasonDnfs + dnf,
                    seasonFastestLaps = d.seasonFastestLaps + fl,
                    morale = (d.morale + moraleShift).coerceIn(40, 100),
                    pendingGridDrop = 0,
                )
            }
        }

        val updatedTeams = state.teams.map { t ->
            val teamDeltaPts = teamPointsDelta[t.id] ?: 0
            val sponsorShift = when {
                (teamWinsDelta[t.id] ?: 0) > 0 -> 4
                (teamPodiumsDelta[t.id] ?: 0) > 0 -> 2
                teamDeltaPts == 0 -> -2
                else -> 1
            }
            t.copy(
                points = t.points + teamDeltaPts,
                wins = t.wins + (teamWinsDelta[t.id] ?: 0),
                podiums = t.podiums + (teamPodiumsDelta[t.id] ?: 0),
                poles = t.poles + (teamPoleDelta[t.id] ?: 0),
                fastestLaps = t.fastestLaps + (teamFlDelta[t.id] ?: 0),
                sponsorSatisfaction = (t.sponsorSatisfaction + sponsorShift).coerceIn(30, 100),
            )
        }

        var nextIdx = state.currentRoundIndex + 1
        while (nextIdx < state.calendar.size && state.calendar[nextIdx].isCancelled) {
            nextIdx++
        }
        val seasonDone = nextIdx >= state.calendar.size

        val winnerRes = raceResult.results.firstOrNull()
        val winnerDriver = updatedDrivers.find { it.id == winnerRes?.driverId }
        val winnerTeam = updatedTeams.find { it.id == winnerRes?.teamId }

        val dramaBoost = (if (raceResult.safetyCarCount > 0) 1 else 0) +
            (if (raceResult.overtimeLaps > 0) 2 else 0) +
            (if (state.settings.sprintWeekends) 1 else 0)
        val fanShift = dramaBoost + (if (raceResult.weather != WeatherCondition.CLEAR) 1 else 0) - 1
        val oemShift = (if (state.settings.bopEnabled) 1 else 0) - (if (newIncidents.size >= 2) 1 else 0)
        val newFan = (state.fanInterest + fanShift).coerceIn(35, 100)
        val newOem = (state.manufacturerSupport + oemShift).coerceIn(35, 100)
        val newTvRev = (state.tvRevenueM + (if (fanShift > 0) 2.5 else -0.8)).coerceIn(90.0, 650.0)

        val headlineNews = PaddockNewsItem(
            id = "news_r${raceResult.roundNumber}_${state.season}",
            roundNumber = raceResult.roundNumber,
            season = state.season,
            category = if (raceResult.overtimeLaps > 0) "OVERTIME" else "RESULT",
            title = "${winnerDriver?.fullName ?: "Winner"} wins ${raceResult.trackName}",
            body = "${winnerTeam?.name ?: "Team"} takes home ${winnerRes?.pointsAwarded ?: 25} points under ${raceResult.weather.label}${if (raceResult.overtimeLaps > 0) " (GWC +${raceResult.overtimeLaps} laps)" else ""}. ${newIncidents.size} steward ticket(s) queued.",
            highlightColor = if (newIncidents.isNotEmpty()) "AMBER" else "GREEN",
        )

        val (postInjuryDrivers, medicalNews) = MotoGpEngine.applyPostRaceInjuries(
            state.copy(drivers = updatedDrivers),
            injuredRiderRounds,
        )
        val postRaceState = state.copy(
            currentRoundIndex = nextIdx,
            seasonComplete = seasonDone,
            fanInterest = newFan,
            manufacturerSupport = newOem,
            tvRevenueM = newTvRev,
            teams = updatedTeams,
            drivers = postInjuryDrivers,
            completedRaces = state.completedRaces + raceResult,
            pendingQualifying = emptyList(),
            activeIncidents = newIncidents + state.activeIncidents,
            newsFeed = (medicalNews + listOf(headlineNews) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return BreakawayEngine.evaluatePostRoundEscalation(postRaceState)
    }

    fun applyStewardRuling(
        state: LeagueState,
        incidentId: String,
        ruling: StewardRulingType,
    ): LeagueState {
        val ticket = state.activeIncidents.find { it.id == incidentId } ?: return state
        if (ticket.status == IncidentStatus.RESOLVED) return state

        val updatedIncidents = state.activeIncidents.map {
            if (it.id == incidentId) it.copy(status = IncidentStatus.RESOLVED, ruling = ruling) else it
        }

        var drivers = state.drivers.map { d ->
            if (d.id == ticket.driverId) {
                d.copy(
                    penaltyPoints = d.penaltyPoints + ruling.penaltyPoints,
                    pendingGridDrop = d.pendingGridDrop + if (ruling == StewardRulingType.GRID_DROP_5) 5 else 0,
                    morale = (d.morale - if (ruling.penaltySeconds > 0 || ruling == StewardRulingType.DISQUALIFY) 4 else 0).coerceIn(35, 100),
                )
            } else d
        }

        var teams = state.teams.map { t ->
            if (t.id == ticket.teamId && ruling.fineM > 0.0) {
                t.copy(
                    budgetM = max(10.0, t.budgetM - ruling.fineM),
                    spendingM = t.spendingM + ruling.fineM,
                    complianceWarnings = t.complianceWarnings + if (ruling == StewardRulingType.DISQUALIFY) 1 else 0,
                )
            } else t
        }

        var completedRaces = state.completedRaces
        if (ruling.penaltySeconds > 0.0 || ruling == StewardRulingType.DISQUALIFY) {
            val raceIndex = completedRaces.indexOfFirst { it.roundNumber == ticket.roundNumber && it.season == ticket.season }
            if (raceIndex >= 0) {
                val oldRace = completedRaces[raceIndex]
                val adjusted = oldRace.results.map { r ->
                    if (r.driverId == ticket.driverId) {
                        if (ruling == StewardRulingType.DISQUALIFY) {
                            r.copy(status = "DSQ", penaltySeconds = 999.0, pointsAwarded = 0)
                        } else {
                            r.copy(penaltySeconds = r.penaltySeconds + ruling.penaltySeconds)
                        }
                    } else r
                }

                val reclassified = adjusted.sortedWith(
                    compareByDescending<DriverRaceResult> { it.status == "FIN" }
                        .thenByDescending { it.lapsCompleted }
                        .thenBy { it.rawTotalSeconds + it.penaltySeconds },
                )

                val multiplier = if (oldRace.isDoublePoints) 2 else 1
                val newResults = reclassified.mapIndexed { idx, r ->
                    val newPos = idx + 1
                    val basePts = if (r.status == "FIN") state.settings.pointsPreset.distribution.getOrElse(idx) { 0 } else 0
                    val flBonus = if (state.settings.fastestLapBonus && r.fastestLap && newPos <= 10 && r.status == "FIN") 1 else 0
                    r.copy(
                        finalPosition = newPos,
                        positionsGained = r.startPosition - newPos,
                        pointsAwarded = (basePts + flBonus) * multiplier,
                    )
                }

                val oldMap = oldRace.results.associateBy { it.driverId }
                val newMap = newResults.associateBy { it.driverId }
                val teamPtDiff = mutableMapOf<String, Int>()
                val teamWinDiff = mutableMapOf<String, Int>()
                val teamPodDiff = mutableMapOf<String, Int>()

                drivers = drivers.map { d ->
                    val o = oldMap[d.id]
                    val n = newMap[d.id]
                    if (o == null || n == null) d
                    else {
                        val ptDiff = n.pointsAwarded - o.pointsAwarded
                        val winDiff = (if (n.finalPosition == 1 && n.status == "FIN") 1 else 0) - (if (o.finalPosition == 1 && o.status == "FIN") 1 else 0)
                        val podDiff = (if (n.finalPosition <= 3 && n.status == "FIN") 1 else 0) - (if (o.finalPosition <= 3 && o.status == "FIN") 1 else 0)
                        teamPtDiff[n.teamId] = (teamPtDiff[n.teamId] ?: 0) + ptDiff
                        teamWinDiff[n.teamId] = (teamWinDiff[n.teamId] ?: 0) + winDiff
                        teamPodDiff[n.teamId] = (teamPodDiff[n.teamId] ?: 0) + podDiff
                        d.copy(
                            seasonPoints = max(0, d.seasonPoints + ptDiff),
                            seasonWins = max(0, d.seasonWins + winDiff),
                            careerWins = max(0, d.careerWins + winDiff),
                            careerPodiums = max(0, d.careerPodiums + podDiff),
                            seasonPodiums = max(0, d.seasonPodiums + podDiff),
                        )
                    }
                }

                teams = teams.map { t ->
                    t.copy(
                        points = max(0, t.points + (teamPtDiff[t.id] ?: 0)),
                        wins = max(0, t.wins + (teamWinDiff[t.id] ?: 0)),
                        podiums = max(0, t.podiums + (teamPodDiff[t.id] ?: 0)),
                    )
                }

                completedRaces = completedRaces.toMutableList().apply {
                    this[raceIndex] = oldRace.copy(results = newResults)
                }
            }
        }

        val subject = drivers.find { it.id == ticket.driverId }
        val newsItem = PaddockNewsItem(
            id = "news_steward_${ticket.id}",
            roundNumber = ticket.roundNumber,
            season = state.season,
            category = "STEWARDS",
            title = "Ruling: ${ruling.label} (${subject?.code ?: "DRV"})",
            body = "Commissioners resolved '${ticket.title}' from ${ticket.trackName}. Standings and constructor budgets updated.",
            highlightColor = if (ruling == StewardRulingType.NO_FURTHER_ACTION) "GREEN" else "RED",
        )

        val repDelta = when (ruling) {
            StewardRulingType.NO_FURTHER_ACTION -> if (ticket.severity == IncidentSeverity.MAJOR) -3 else 1
            StewardRulingType.DISQUALIFY -> 2
            else -> 1
        }

        val ruledState = state.copy(
            drivers = drivers,
            teams = teams,
            completedRaces = completedRaces,
            activeIncidents = updatedIncidents,
            newsFeed = (listOf(newsItem) + state.newsFeed).take(30),
            commissionerReputation = (state.commissionerReputation + repDelta).coerceIn(10, 100),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return RivalryEngine.escalateFromStewardRuling(ruledState, ticket, ruling)
    }

    fun resolveRegulation(
        state: LeagueState,
        regulationId: String,
        enact: Boolean,
    ): LeagueState = RegulationEngine.resolveRegulation(state, regulationId, enact)

    fun assignDriverToTeam(
        state: LeagueState,
        driverId: String,
        targetTeamId: String?,
        contractYears: Int = 2,
    ): LeagueState {
        val driver = state.drivers.find { it.id == driverId } ?: return state
        val targetTeam = state.teams.find { it.id == targetTeamId }

        var releasedDriverName: String? = null
        val updatedDrivers = state.drivers.map { d ->
            when {
                d.id == driverId -> d.copy(
                    teamId = targetTeamId,
                    contractYears = if (targetTeamId != null) contractYears else 0,
                    morale = if (targetTeamId != null) 85 else 68,
                )
                targetTeamId != null && d.teamId == targetTeamId -> d
                else -> d
            }
        }.toMutableList()

        if (targetTeamId != null) {
            val teamDrivers = updatedDrivers.filter { it.teamId == targetTeamId }
            if (teamDrivers.size > 2) {
                val dropCandidate = teamDrivers.filter { it.id != driverId }.minByOrNull { it.overall }
                if (dropCandidate != null) {
                    val idx = updatedDrivers.indexOfFirst { it.id == dropCandidate.id }
                    if (idx >= 0) {
                        updatedDrivers[idx] = dropCandidate.copy(teamId = null, contractYears = 0, morale = 60)
                        releasedDriverName = dropCandidate.fullName
                    }
                }
            }
        }

        val newsMsg = when {
            targetTeam == null -> "${driver.fullName} released to Free Agency pool."
            releasedDriverName != null -> "${driver.fullName} signs for ${targetTeam.name} ($contractYears yrs), replacing $releasedDriverName."
            else -> "${driver.fullName} joins ${targetTeam.name} on a $contractYears-year contract."
        }

        val newsItem = PaddockNewsItem(
            id = "news_xfer_${driverId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "MARKET",
            title = if (targetTeam != null) "Confirmed: ${driver.code} to ${targetTeam.shortName}" else "Released: ${driver.code}",
            body = newsMsg,
            highlightColor = "PURPLE",
        )

        return state.copy(
            drivers = updatedDrivers,
            newsFeed = (listOf(newsItem) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun advanceToNextSeason(state: LeagueState): LeagueState =
        SeasonProgressionEngine.advanceToNextSeason(state)

    fun getDriverStandings(state: LeagueState): List<com.example.model.Driver> =
        LeagueGovernanceEngine.getDriverStandings(state)

    fun getConstructorStandings(state: LeagueState): List<com.example.model.Team> =
        LeagueGovernanceEngine.getConstructorStandings(state)

    fun resolveCrisis(state: LeagueState, enforceReform: Boolean): LeagueState =
        LeagueGovernanceEngine.resolveCrisis(state, enforceReform)

    fun signTrackContract(state: LeagueState, trackId: String, years: Int, feeM: Double): LeagueState =
        LeagueGovernanceEngine.signTrackContract(state, trackId, years, feeM)

    fun countOverCapTeams(state: LeagueState): Int =
        state.teams.count { it.spendingM > state.settings.costCapM }

    fun calculateFieldParity(state: LeagueState): Int {
        val ratings = state.teams.map { it.carOverall }
        if (ratings.isEmpty()) return 100
        val spread = (ratings.maxOrNull() ?: 90) - (ratings.minOrNull() ?: 75)
        return (100 - spread * 3).coerceIn(25, 100)
    }
}
