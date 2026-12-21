package com.example.engine

import com.example.data.FeederProspectsCatalog
import com.example.model.Driver
import com.example.model.FeederTier
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.ProspectDriver
import kotlin.math.max
import kotlin.random.Random

/**
 * Lightweight background simulation for Tier 2 & Tier 3 feeder championships,
 * Super-License progression, commissioner development directives, and seat graduation.
 */
object FeederSimulator {

    private val supportPoints = listOf(25, 18, 15, 12, 10, 8, 6, 4, 2, 1)
    private val tier2SlAward = listOf(40, 30, 20, 15, 10, 8, 6, 4, 2, 1)
    private val tier3SlAward = listOf(20, 15, 12, 10, 8, 6, 4, 2, 1)

    fun simulateWeekendSupportRaces(
        state: LeagueState,
        seed: Long = System.currentTimeMillis(),
    ): LeagueState {
        val rng = Random(seed + state.season * 313L + state.activeRoundNumber * 97L)
        val roster = FeederProspectsCatalog.ensureSeeded(state)
        val fp1Active = state.commercial.mandatoryRookieFp1

        val (updatedT2, t2Winner) = runSupportRace(
            roster.filter { it.feederTier == FeederTier.TIER_2 }, fp1Active, rng
        )
        val (updatedT3, t3Winner) = runSupportRace(
            roster.filter { it.feederTier == FeederTier.TIER_3 }, fp1Active, rng
        )

        val t2Name = FeederProspectsCatalog.tierName(state.discipline, FeederTier.TIER_2)
        val t3Name = FeederProspectsCatalog.tierName(state.discipline, FeederTier.TIER_3)
        val news = if (t2Winner != null && t3Winner != null) {
            PaddockNewsItem(
                id = "news_feeder_${state.season}_${state.activeRoundNumber}",
                roundNumber = state.activeRoundNumber,
                season = state.season,
                category = "ACADEMY",
                title = "Support Winners: ${t2Winner.code} & ${t3Winner.code}",
                body = "${t2Winner.name} claimed $t2Name honors while ${t3Winner.name} topped $t3Name.",
                highlightColor = "CYAN",
            )
        } else null

        return state.copy(
            commercial = state.commercial.copy(feederProspects = updatedT2 + updatedT3),
            newsFeed = if (news != null) (listOf(news) + state.newsFeed).take(30) else state.newsFeed,
        )
    }

    private fun runSupportRace(
        field: List<ProspectDriver>,
        fp1Active: Boolean,
        rng: Random,
    ): Pair<List<ProspectDriver>, ProspectDriver?> {
        if (field.isEmpty()) return emptyList<ProspectDriver>() to null
        val scored = field.map { p ->
            val academyBoost = if (p.academyTeamId != null) 2.2 else 0.0
            val loanBoost = if (p.loanTargetTeamId != null) 1.0 else 0.0
            val fp1Boost = if (fp1Active && p.academyTeamId != null) 1.2 else 0.0
            val score = p.speed * 0.52 + p.consistency * 0.24 + p.potential * 0.12 +
                academyBoost + loanBoost + fp1Boost + rng.nextDouble(-9.5, 9.5)
            p to score
        }.sortedByDescending { it.second }

        val updated = scored.mapIndexed { idx, (p, _) ->
            val pts = supportPoints.getOrElse(idx) { 0 }
            val won = if (idx == 0) 1 else 0
            val gainSpeed = if (fp1Active && p.academyTeamId != null && rng.nextDouble() < 0.08 && p.speed < p.potential) 1 else 0
            val gainCon = if (fp1Active && rng.nextDouble() < 0.10 && p.consistency < 95) 1 else 0
            p.copy(
                feederPoints = p.feederPoints + pts,
                feederWins = p.feederWins + won,
                speed = (p.speed + gainSpeed).coerceIn(65, 98),
                consistency = (p.consistency + gainCon).coerceIn(62, 97),
            )
        }
        return updated to updated.firstOrNull()
    }

    fun processOffSeasonFeederRollover(
        state: LeagueState,
        seed: Long = System.currentTimeMillis(),
    ): LeagueState {
        val rng = Random(seed + state.season * 797L)
        val roster = FeederProspectsCatalog.ensureSeeded(state)
        val fp1Active = state.commercial.mandatoryRookieFp1
        val threshold = state.commercial.superLicenseThreshold

        val t2Sorted = roster.filter { it.feederTier == FeederTier.TIER_2 }
            .sortedWith(compareByDescending<ProspectDriver> { it.feederPoints }.thenByDescending { it.feederWins })
        val t3Sorted = roster.filter { it.feederTier == FeederTier.TIER_3 }
            .sortedWith(compareByDescending<ProspectDriver> { it.feederPoints }.thenByDescending { it.feederWins })

        val t3ChampionId = t3Sorted.firstOrNull()?.id
        val t2Next = t2Sorted.mapIndexed { idx, p -> evolveProspect(p, tier2SlAward.getOrElse(idx) { 0 }, fp1Active, false, rng) }
        val t3Next = t3Sorted.mapIndexed { idx, p -> evolveProspect(p, tier3SlAward.getOrElse(idx) { 0 }, fp1Active, p.id == t3ChampionId, rng) }
        val allNext = t2Next + t3Next

        val eligible = allNext.filter { it.superLicensePoints >= threshold }
            .sortedByDescending { it.potential }
            .take(3)
        val retiring = state.drivers.filter { it.age >= 35 }.sortedByDescending { it.age }.take(2)
        val t2Name = FeederProspectsCatalog.tierName(state.discipline, FeederTier.TIER_2)
        val t3Name = FeederProspectsCatalog.tierName(state.discipline, FeederTier.TIER_3)

        val highlights = buildList {
            t3Sorted.firstOrNull()?.let { champ ->
                add("$t3Name Champion ${champ.name} graduated to $t2Name for S${state.season}.")
            }
            if (eligible.isNotEmpty()) {
                val names = eligible.joinToString(", ") { "${it.name} (${it.superLicensePoints} SL)" }
                val seatNote = if (retiring.isNotEmpty()) {
                    " alongside retiring veteran${if (retiring.size > 1) "s" else ""} ${retiring.joinToString(", ") { it.lastName }}."
                } else " — ready for vacant main-grid seats."
                add("Eligible graduates: $names$seatNote")
            }
        }

        return state.copy(
            commercial = state.commercial.copy(
                feederProspects = allNext,
                graduationHighlights = highlights,
            ),
        )
    }

    private fun evolveProspect(
        p: ProspectDriver,
        slAward: Int,
        fp1Active: Boolean,
        promoteFromT3: Boolean,
        rng: Random,
    ): ProspectDriver {
        val gap = (p.potential - p.speed).coerceAtLeast(0)
        val academyBonus = if (p.academyTeamId != null) 1 else 0
        val fp1Bonus = if (fp1Active) 1 else 0
        val speedGain = ((gap * 0.25).toInt() + academyBonus + if (rng.nextDouble() < 0.45) fp1Bonus else 0).coerceIn(0, 4)
        val conGain = (if (p.age <= 21) rng.nextInt(1, 3) else rng.nextInt(0, 2)) + if (fp1Active) 1 else 0
        return p.copy(
            age = (p.age + 1).coerceAtMost(24),
            feederTier = if (promoteFromT3) FeederTier.TIER_2 else p.feederTier,
            speed = (p.speed + speedGain).coerceIn(66, 98),
            consistency = (p.consistency + conGain).coerceIn(64, 96),
            superLicensePoints = (p.superLicensePoints + slAward).coerceIn(0, 40),
            feederPoints = 0,
            feederWins = 0,
            scholarshipGranted = false,
        )
    }

    fun updateSuperLicenseThreshold(state: LeagueState, threshold: Int): LeagueState {
        val clamped = threshold.coerceIn(20, 40)
        val deltaRep = if (clamped >= 36) 1 else if (clamped <= 25) -1 else 0
        return state.copy(
            commissionerReputation = (state.commissionerReputation + deltaRep).coerceIn(20, 100),
            commercial = state.commercial.copy(superLicenseThreshold = clamped),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun toggleMandatoryRookieFp1(state: LeagueState, enabled: Boolean): LeagueState {
        if (state.commercial.mandatoryRookieFp1 == enabled) return state
        val veteranShift = if (enabled) -2 else 1
        val fanShift = if (enabled) 3 else -2
        val updatedDrivers = state.drivers.map { d ->
            if (d.age >= 30) d.copy(morale = (d.morale + veteranShift).coerceIn(25, 100)) else d
        }
        val news = PaddockNewsItem(
            id = "news_fp1_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "ACADEMY",
            title = if (enabled) "Mandatory Rookie FP1 Enacted" else "Mandatory Rookie FP1 Repealed",
            body = if (enabled) "Teams must run junior testers in FP1 (+3% Fan Interest, veterans lose track time)."
            else "Veterans regain full Friday running (+1 morale, -2% Fan Interest).",
            highlightColor = if (enabled) "GREEN" else "AMBER",
        )
        return state.copy(
            drivers = updatedDrivers,
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            commercial = state.commercial.copy(mandatoryRookieFp1 = enabled),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun updateScholarshipGrantAmount(state: LeagueState, amountM: Double): LeagueState =
        state.copy(
            commercial = state.commercial.copy(scholarshipGrantM = amountM.coerceIn(1.5, 6.0)),
            lastSavedTimestamp = System.currentTimeMillis(),
        )

    fun awardSeriesScholarship(state: LeagueState, grantM: Double): Pair<LeagueState, String> {
        val roster = FeederProspectsCatalog.ensureSeeded(state)
        val amount = grantM.coerceIn(1.5, 6.0)
        if (state.commercial.cashReserveM < amount) {
            return state to "Insufficient Series Treasury for ${TelemetryFormat.moneyM(amount)} scholarship."
        }
        val candidate = roster
            .filter { it.feederTier == FeederTier.TIER_3 && !it.scholarshipGranted }
            .sortedWith(compareByDescending<ProspectDriver> { it.feederPoints }.thenByDescending { it.potential })
            .firstOrNull() ?: return state to "No eligible Tier 3 prospect available for scholarship."

        val t2Name = FeederProspectsCatalog.tierName(state.discipline, FeederTier.TIER_2)
        val updatedRoster = roster.map {
            if (it.id == candidate.id) {
                it.copy(
                    feederTier = FeederTier.TIER_2,
                    scholarshipGranted = true,
                    fundingBackingM = it.fundingBackingM + amount,
                    superLicensePoints = (it.superLicensePoints + 4).coerceAtMost(40),
                )
            } else it
        }
        val news = PaddockNewsItem(
            id = "news_schol_${candidate.id}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "ACADEMY",
            title = "Scholarship Awarded: ${candidate.name}",
            body = "Granted ${TelemetryFormat.moneyM(amount)} from Series Treasury to graduate into $t2Name.",
            highlightColor = "GREEN",
        )
        val next = state.copy(
            fanInterest = (state.fanInterest + 2).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + 2).coerceIn(20, 100),
            commercial = state.commercial.copy(
                cashReserveM = max(0.0, state.commercial.cashReserveM - amount),
                feederProspects = updatedRoster,
                scholarshipGrantM = amount,
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return next to "${candidate.name} funded into $t2Name (${TelemetryFormat.moneyM(amount)})."
    }

    fun promoteProspectToMainGrid(
        state: LeagueState,
        prospectId: String,
        targetTeamId: String,
    ): Pair<LeagueState, String> {
        val roster = FeederProspectsCatalog.ensureSeeded(state)
        val prospect = roster.find { it.id == prospectId } ?: return state to "Prospect not found."
        val team = state.teams.find { it.id == targetTeamId } ?: return state to "Target team not found."
        val threshold = state.commercial.superLicenseThreshold
        if (prospect.superLicensePoints < threshold) {
            return state to "${prospect.name} needs $threshold SL pts (currently ${prospect.superLicensePoints})."
        }

        val usedNumbers = state.drivers.map { it.number }.toSet()
        val chosenNumber = (2..99).firstOrNull { it !in usedNumbers } ?: 99
        val newDriver = Driver(
            id = "drv_acad_${prospect.id}_${state.season}",
            firstName = prospect.firstName,
            lastName = prospect.lastName,
            code = prospect.code,
            number = chosenNumber,
            nationality = prospect.nationality,
            age = prospect.age,
            teamId = team.id,
            pace = prospect.speed.coerceIn(70, 95),
            racecraft = (prospect.speed - 3).coerceIn(68, 92),
            consistency = prospect.consistency.coerceIn(66, 94),
            wetSkill = (prospect.speed - 4).coerceIn(66, 92),
            tireMgmt = (prospect.consistency - 3).coerceIn(65, 92),
            aggression = (72 + (24 - prospect.age)).coerceIn(60, 90),
            marketability = prospect.marketability,
            morale = 90,
            salaryM = (1.2 + (prospect.potential - 75) * 0.14).coerceIn(0.8, 5.5),
            contractYears = 2,
        )

        val teamDrivers = state.drivers.filter { it.teamId == team.id }
        val replacedId = if (teamDrivers.size >= 2) {
            teamDrivers.sortedWith(compareBy<Driver> { it.contractYears }.thenBy { it.morale }).firstOrNull()?.id
        } else null
        val updatedDrivers = state.drivers.map {
            if (it.id == replacedId) it.copy(teamId = null, morale = (it.morale - 15).coerceAtLeast(30)) else it
        } + newDriver

        val updatedTeams = state.teams.map {
            if (it.id == team.id) it.copy(budgetM = it.budgetM + prospect.fundingBackingM * 0.6) else it
        }
        val replacedName = state.drivers.find { it.id == replacedId }?.fullName
        val news = PaddockNewsItem(
            id = "news_grad_${prospect.id}_${state.season}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SILLY SEASON",
            title = "${prospect.name} Graduates to ${team.shortName}",
            body = "Promoted with ${prospect.superLicensePoints} SL pts (${prospect.scoutGrade} grade)" +
                if (replacedName != null) ", replacing $replacedName." else ".",
            highlightColor = "GREEN",
        )
        val next = state.copy(
            teams = updatedTeams,
            drivers = updatedDrivers,
            fanInterest = (state.fanInterest + if (prospect.potential >= 88) 3 else 1).coerceIn(35, 100),
            commercial = state.commercial.copy(
                feederProspects = roster.filterNot { it.id == prospect.id },
                sillySeasonEvents = (listOf("${prospect.name} graduated to ${team.name}") + state.commercial.sillySeasonEvents).take(12),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return next to "${prospect.name} promoted to ${team.shortName}!"
    }
}
