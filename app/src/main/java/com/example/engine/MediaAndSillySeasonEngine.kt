package com.example.engine

import com.example.data.CrisisLibrary
import com.example.data.MediaAndTracksCatalog
import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RichCrisisScenario
import com.example.model.RookieProspect
import com.example.model.Track
import com.example.model.TrackLayoutType
import kotlin.math.max
import kotlin.random.Random

/**
 * Handles rich Crisis resolution & 35% between-round rolls, global venue bidding/replacement,
 * broadcast & title sponsor deals, rookie promotions, and AI silly season movements.
 */
object MediaAndSillySeasonEngine {

    fun triggerBetweenRoundCrisisIfRolled(
        state: LeagueState,
        seed: Long = System.currentTimeMillis(),
    ): Pair<LeagueState, RichCrisisScenario?> {
        if (state.seasonComplete || state.commercial.activeRichCrisisId != null) return state to null
        val rolled = CrisisLibrary.rollBetweenRounds(
            resolvedIds = state.commercial.resolvedCrisisIds,
            seed = seed,
            chance = 0.35,
            discipline = state.discipline,
        ) ?: return state to null
        val updated = state.copy(
            commercial = state.commercial.copy(activeRichCrisisId = rolled.id),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to rolled
    }

    fun resolveRichCrisis(state: LeagueState, crisisId: String, choiceId: String): LeagueState {
        val scenario = CrisisLibrary.findById(crisisId) ?: return state
        val choice = scenario.choices.find { it.id == choiceId } ?: return state
        val news = PaddockNewsItem(
            id = "news_rcrisis_${crisisId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "CRISIS",
            title = "${scenario.title}: ${choice.label}",
            body = "${choice.outcomeNote} (App ${TelemetryFormat.signedInt(choice.approvalDelta)}, Fan ${TelemetryFormat.signedInt(choice.fanDelta)}, OEM ${TelemetryFormat.signedInt(choice.oemDelta)}, TV ${if (choice.tvDeltaM >= 0) "+" else ""}${TelemetryFormat.moneyM(choice.tvDeltaM)}).",
            highlightColor = if (choice.approvalDelta >= 0 && choice.fanDelta >= 0) "GREEN" else "AMBER",
        )
        return state.copy(
            commissionerReputation = (state.commissionerReputation + choice.approvalDelta).coerceIn(10, 100),
            fanInterest = (state.fanInterest + choice.fanDelta).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + choice.oemDelta).coerceIn(35, 100),
            tvRevenueM = (state.tvRevenueM + choice.tvDeltaM).coerceIn(90.0, 680.0),
            commercial = state.commercial.copy(
                activeRichCrisisId = null,
                resolvedCrisisIds = (state.commercial.resolvedCrisisIds + crisisId).distinct(),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun replaceTrackVenue(
        state: LeagueState,
        oldTrackId: String,
        candidate: Track,
        contractYears: Int = 3,
    ): LeagueState {
        val idx = state.calendar.indexOfFirst { it.id == oldTrackId }
        if (idx < state.currentRoundIndex || idx < 0) return state
        val oldTrack = state.calendar[idx]
        val newTrack = candidate.copy(
            id = "${candidate.id}_${state.season}_${idx}",
            contractYears = contractYears.coerceIn(1, 5),
            isCancelled = false,
        )
        val feeGain = newTrack.hostingFeeM - oldTrack.hostingFeeM
        val isBoringStreet = newTrack.layoutType == TrackLayoutType.STREET && newTrack.overtakingDifficultyScore >= 65
        val fanShift = when {
            isBoringStreet -> -4
            newTrack.overtakingDifficultyScore <= 40 -> 3
            else -> 1
        }
        val oemShift = if (newTrack.layoutType == TrackLayoutType.STREET) 2 else 1
        val newCalendar = state.calendar.toMutableList().apply { this[idx] = newTrack }
        val note = if (isBoringStreet) {
            "High hosting fee (+${TelemetryFormat.moneyM(feeGain.coerceAtLeast(0.0))}) sparks fan backlash over low overtaking (${newTrack.overtakingDifficultyScore}/100 diff)."
        } else {
            "Strong overtaking (${100 - newTrack.overtakingDifficultyScore} passing index) boosts fan interest."
        }
        val news = PaddockNewsItem(
            id = "news_venue_${newTrack.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "CALENDAR",
            title = "${newTrack.name} Replaces ${oldTrack.name}",
            body = note,
            highlightColor = if (isBoringStreet) "AMBER" else "GREEN",
        )
        return state.copy(
            calendar = newCalendar,
            tvRevenueM = (state.tvRevenueM + feeGain * 0.45).coerceIn(90.0, 680.0),
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemShift).coerceIn(35, 100),
            commercial = state.commercial.copy(
                cashReserveM = max(0.0, state.commercial.cashReserveM + feeGain * 0.5),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun signBroadcastDeal(state: LeagueState, dealId: String): LeagueState {
        val deal = MediaAndTracksCatalog.findBroadcastDeal(dealId) ?: return state
        if (state.commercial.broadcastDealId == dealId) return state
        val prev = MediaAndTracksCatalog.findBroadcastDeal(state.commercial.broadcastDealId)
        val fanShift = deal.fanReachDelta - (prev?.fanReachDelta ?: 0)
        val tvDiff = deal.annualValueM - (prev?.annualValueM ?: 320.0)
        val news = PaddockNewsItem(
            id = "news_bc_${dealId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "MEDIA",
            title = "Broadcast Signed: ${deal.name}",
            body = "${deal.model} rights locked (${TelemetryFormat.moneyM(deal.annualValueM)}/yr, +${TelemetryFormat.moneyM(deal.upfrontCashM)} upfront, Fan ${TelemetryFormat.signedInt(fanShift)}%).",
            highlightColor = "CYAN",
        )
        return state.copy(
            tvRevenueM = (state.tvRevenueM + tvDiff).coerceIn(90.0, 680.0),
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            commercial = state.commercial.copy(
                broadcastDealId = deal.id,
                broadcastContractYears = 3,
                cashReserveM = state.commercial.cashReserveM + deal.upfrontCashM,
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun signTitleSponsor(state: LeagueState, sponsorId: String): LeagueState {
        val sponsor = MediaAndTracksCatalog.findTitleSponsor(sponsorId) ?: return state
        if (state.commercial.titleSponsorId == sponsorId) return state
        val prev = MediaAndTracksCatalog.findTitleSponsor(state.commercial.titleSponsorId)
        val feeDiff = sponsor.annualFeeM - (prev?.annualFeeM ?: 38.0)
        val fanShift = sponsor.fanBonus - (prev?.fanBonus ?: 2)
        val oemShift = sponsor.oemBonus - (prev?.oemBonus ?: 3)
        val news = PaddockNewsItem(
            id = "news_sp_${sponsorId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SPONSOR",
            title = "Title Partner: ${sponsor.name}",
            body = "${sponsor.sector} backing at ${TelemetryFormat.moneyM(sponsor.annualFeeM)}/yr (${sponsor.tagline}).",
            highlightColor = "GREEN",
        )
        return state.copy(
            tvRevenueM = (state.tvRevenueM + feeDiff).coerceIn(90.0, 680.0),
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemShift).coerceIn(35, 100),
            commercial = state.commercial.copy(
                titleSponsorId = sponsor.id,
                sponsorContractYears = 3,
                cashReserveM = state.commercial.cashReserveM + sponsor.annualFeeM * 0.25,
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun promoteRookieToTeam(state: LeagueState, rookie: RookieProspect, targetTeamId: String): LeagueState {
        val team = state.teams.find { it.id == targetTeamId } ?: return state
        if (state.drivers.any { it.id == rookie.id }) return state
        val newDriver = Driver(
            id = rookie.id, firstName = rookie.firstName, lastName = rookie.lastName,
            code = rookie.code, number = rookie.number, nationality = rookie.nationality,
            age = rookie.age, teamId = targetTeamId, pace = rookie.pace, racecraft = rookie.racecraft,
            consistency = rookie.consistency, wetSkill = rookie.wetSkill, tireMgmt = rookie.tireMgmt,
            aggression = rookie.aggression, marketability = 74, morale = 92,
            salaryM = rookie.salaryM, contractYears = 2,
        )
        var updatedDrivers = state.drivers + newDriver
        val teamDrivers = updatedDrivers.filter { it.teamId == targetTeamId }
        var replacedName: String? = null
        if (teamDrivers.size > 2) {
            val outgoing = teamDrivers.filter { it.id != newDriver.id }.minByOrNull { it.morale + it.contractYears * 12 }
            if (outgoing != null) {
                replacedName = outgoing.fullName
                updatedDrivers = updatedDrivers.map {
                    if (it.id == outgoing.id) it.copy(teamId = null, contractYears = 0, morale = 58) else it
                }
            }
        }
        val line = if (replacedName != null) {
            "Rd ${state.activeRoundNumber}: ${team.shortName} promoted rookie ${newDriver.fullName} (replacing $replacedName)."
        } else {
            "Rd ${state.activeRoundNumber}: ${team.shortName} signed rookie ${newDriver.fullName} (${rookie.academyOrigin})."
        }
        val news = PaddockNewsItem(
            id = "news_rk_${rookie.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SILLY SEASON",
            title = "Rookie Debut: ${newDriver.code} at ${team.shortName}",
            body = line,
            highlightColor = "PURPLE",
        )
        return state.copy(
            drivers = updatedDrivers,
            fanInterest = (state.fanInterest + 2).coerceIn(35, 100),
            commercial = state.commercial.copy(
                sillySeasonEvents = (listOf(line) + state.commercial.sillySeasonEvents).take(12),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun processBetweenRoundSillySeason(state: LeagueState, seed: Long = System.currentTimeMillis()): LeagueState {
        val rng = Random(seed)
        if (rng.nextDouble() > 0.45) return state
        val expiring = state.drivers.filter { it.teamId != null && it.contractYears <= 1 }
        val lowMorale = state.drivers.filter { it.teamId != null && it.morale < 68 }
        val target = (lowMorale + expiring).distinctBy { it.id }.randomOrNull(rng) ?: return state
        val currentTeam = state.teams.find { it.id == target.teamId } ?: return state
        return if (target.morale < 68 && rng.nextBoolean()) {
            val line = "Rd ${state.activeRoundNumber}: ${target.fullName} (${currentTeam.shortName}) rumored to shop rival seats — morale warning (${target.morale}%)."
            state.copy(
                commercial = state.commercial.copy(sillySeasonEvents = (listOf(line) + state.commercial.sillySeasonEvents).take(12)),
            )
        } else {
            val newYears = rng.nextInt(2, 4)
            val line = "Rd ${state.activeRoundNumber}: ${currentTeam.shortName} extended ${target.fullName} for $newYears seasons."
            state.copy(
                drivers = state.drivers.map { if (it.id == target.id) it.copy(contractYears = newYears, morale = (it.morale + 5).coerceIn(40, 100)) else it },
                commercial = state.commercial.copy(sillySeasonEvents = (listOf(line) + state.commercial.sillySeasonEvents).take(12)),
            )
        }
    }
}
