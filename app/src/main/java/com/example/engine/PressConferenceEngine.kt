package com.example.engine

import com.example.model.IncidentTicket
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.PressConferenceOption
import com.example.model.PressConferenceQuestion
import com.example.model.PressConferenceSession
import com.example.model.PressConferenceStance
import com.example.model.RaceResult
import com.example.model.WeatherCondition
import kotlin.math.max

object PressConferenceEngine {

    fun buildIfTriggered(
        state: LeagueState,
        result: RaceResult,
        incidents: List<IncidentTicket>,
        hadRivalryClash: Boolean,
        hadWeatherUpset: Boolean,
    ): PressConferenceSession? {
        val reason = when {
            hadRivalryClash -> "High-Intensity Rivalry Clash"
            result.redFlagCount > 0 -> "Red Flag Stoppage Controversy"
            hadWeatherUpset || result.weather == WeatherCondition.RAIN || result.weather == WeatherCondition.STORM -> "Wet-Weather Gamble Drama"
            result.safetyCarCount >= 2 -> "Multiple Safety Car Interventions"
            incidents.isNotEmpty() -> "Steward Penalty Fallout"
            else -> return null
        }

        val driverMap = state.drivers.associateBy { it.id }
        val teamMap = state.teams.associateBy { it.id }
        val winner = result.results.firstOrNull()
        val winnerDriver = driverMap[winner?.driverId]
        val secondDriver = driverMap[result.results.getOrNull(1)?.driverId]
        val inc = incidents.firstOrNull()
        val incDriver = driverMap[inc?.driverId] ?: secondDriver ?: winnerDriver
        val incTeam = teamMap[incDriver?.teamId]

        val topRivalry = state.commercial.rivalries.maxByOrNull { it.intensity }
        val rivalA = driverMap[topRivalry?.driverAId] ?: winnerDriver
        val rivalB = driverMap[topRivalry?.driverBId] ?: secondDriver
        val penalizeIds = listOfNotNull(incDriver?.id ?: rivalB?.id)

        val q1 = PressConferenceQuestion(
            id = "pc_q1_${result.roundNumber}",
            speakerName = rivalB?.fullName ?: "Lead Rival",
            speakerRole = "Driver • ${teamMap[rivalB?.teamId]?.shortName ?: "Paddock"}",
            topic = reason,
            quote = if (hadRivalryClash) {
                "\"${rivalA?.lastName ?: "They"} pushed me onto the wet kerbs at 300 km/h. Either Race Control steps in or the drivers will.\""
            } else if (hadWeatherUpset) {
                "\"Leaving cars out on slicks past the crossover was a lottery. Fans loved it, but our strategy team is furious.\""
            } else {
                "\"That ${if (result.redFlagCount > 0) "Red Flag restart" else "steward ruling"} flipped the podium overnight. The paddock needs clarity.\""
            },
            options = listOf(
                PressConferenceOption(
                    stance = PressConferenceStance.PR_DIPLOMAT,
                    label = "Corporate Polish",
                    quoteResponse = "\"We respect every competitor and are reviewing telemetry jointly with the OEMs.\"",
                    approvalDelta = 1, fanDelta = -2, oemDelta = 5, tvDeltaM = 0.0,
                ),
                PressConferenceOption(
                    stance = PressConferenceStance.BOX_OFFICE,
                    label = "Box-Office Promoter",
                    quoteResponse = "\"Hard wheel-to-wheel drama is why millions tuned in today—let them race!\"",
                    approvalDelta = -3, fanDelta = 6, oemDelta = -1, tvDeltaM = 6.5,
                ),
                PressConferenceOption(
                    stance = PressConferenceStance.IRON_FIST,
                    label = "Iron-Fist Regulator",
                    quoteResponse = "\"The rulebook is absolute. Anyone crossing the line faces harsher sanctions next round.\"",
                    approvalDelta = 5, fanDelta = 1, oemDelta = -3, tvDeltaM = 0.0,
                    moralePenaltyDriverIds = penalizeIds,
                ),
            ),
        )

        val q2 = PressConferenceQuestion(
            id = "pc_q2_${result.roundNumber}",
            speakerName = "${incTeam?.shortName ?: "Factory"} Principal",
            speakerRole = "Team Principal • Parc Ferme",
            topic = "Broadcast & Sporting Credibility",
            quote = "\"Sponsors are asking whether ${state.settings.leagueName} rewards pure engineering or Sunday chaos. What is your message?\"",
            options = listOf(
                PressConferenceOption(
                    stance = PressConferenceStance.PR_DIPLOMAT,
                    label = "Assure Manufacturers",
                    quoteResponse = "\"Long-term technical stability and brand integrity remain our top priority.\"",
                    approvalDelta = 2, fanDelta = -1, oemDelta = 4, tvDeltaM = 1.5,
                ),
                PressConferenceOption(
                    stance = PressConferenceStance.BOX_OFFICE,
                    label = "Sell the Spectacle",
                    quoteResponse = "\"Unpredictable races break streaming records. We're entering a golden era.\"",
                    approvalDelta = -2, fanDelta = 5, oemDelta = -2, tvDeltaM = 8.0,
                ),
                PressConferenceOption(
                    stance = PressConferenceStance.IRON_FIST,
                    label = "Back the Stewards",
                    quoteResponse = "\"Our stewards hold total authority. Teams should focus on racing cleanly.\"",
                    approvalDelta = 6, fanDelta = 0, oemDelta = -2, tvDeltaM = 0.0,
                    moralePenaltyDriverIds = penalizeIds,
                ),
            ),
        )

        return PressConferenceSession(
            id = "pc_${state.season}_r${result.roundNumber}",
            roundNumber = result.roundNumber,
            trackName = result.trackName,
            headlineReason = reason,
            questions = listOf(q1, q2),
        )
    }

    fun applyAnswer(state: LeagueState, option: PressConferenceOption, finishSession: Boolean): LeagueState {
        val updatedDrivers = if (option.moralePenaltyDriverIds.isNotEmpty()) {
            state.drivers.map { d ->
                if (d.id in option.moralePenaltyDriverIds) d.copy(morale = (d.morale - 6).coerceIn(35, 100)) else d
            }
        } else state.drivers
        val news = if (finishSession) {
            listOf(
                PaddockNewsItem(
                    id = "news_pc_${state.activeRoundNumber}_${System.currentTimeMillis() % 1000}",
                    roundNumber = state.activeRoundNumber,
                    season = state.season,
                    category = "MEDIA SCRUM",
                    title = "Commissioner Goes ${option.stance.label}",
                    body = option.quoteResponse,
                    highlightColor = when (option.stance) {
                        PressConferenceStance.BOX_OFFICE -> "PURPLE"
                        PressConferenceStance.IRON_FIST -> "RED"
                        PressConferenceStance.PR_DIPLOMAT -> "CYAN"
                    },
                ),
            )
        } else emptyList()
        return state.copy(
            commissionerReputation = (state.commissionerReputation + option.approvalDelta).coerceIn(10, 100),
            fanInterest = (state.fanInterest + option.fanDelta).coerceIn(30, 100),
            manufacturerSupport = (state.manufacturerSupport + option.oemDelta).coerceIn(25, 100),
            tvRevenueM = max(70.0, state.tvRevenueM + option.tvDeltaM),
            drivers = updatedDrivers,
            commercial = state.commercial.copy(
                pendingPressConference = if (finishSession) null else state.commercial.pendingPressConference,
            ),
            newsFeed = (news + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }
}
