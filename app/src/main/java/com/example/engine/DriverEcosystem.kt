package com.example.engine

import com.example.model.ContractOffer
import com.example.model.Driver
import com.example.model.DriverEcosystemState
import com.example.model.DriverTrait
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.TeamOrderControversy
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object DriverEcosystem {

    fun resolveTraits(driver: Driver): List<DriverTrait> {
        if (driver.traits.isNotEmpty()) return driver.traits.distinct().take(2)
        val picked = mutableListOf<DriverTrait>()
        if (driver.wetSkill >= 90) picked.add(DriverTrait.RAIN_MASTER)
        if (driver.tireMgmt >= 90) picked.add(DriverTrait.TIRE_WHISPERER)
        if (driver.pace - driver.consistency >= 5) picked.add(DriverTrait.QUALIFYING_SPECIALIST)
        if (driver.aggression >= 86) picked.add(DriverTrait.HOTHEAD)
        if (driver.aggression <= 72 && driver.morale >= 76) picked.add(DriverTrait.TEAM_PLAYER)
        if (driver.racecraft >= 90 && (driver.careerWins >= 5 || driver.consistency >= 88)) {
            picked.add(DriverTrait.CLUTCH_FINISHER)
        }
        val hash = abs(driver.id.hashCode())
        if (driver.overall <= 83 && (driver.marketability >= 68 || hash % 4 == 0)) {
            picked.add(DriverTrait.PAY_DRIVER)
        }
        if (picked.isEmpty()) {
            picked.add(
                when (hash % 5) {
                    0 -> DriverTrait.TEAM_PLAYER
                    1 -> DriverTrait.TIRE_WHISPERER
                    2 -> DriverTrait.CLUTCH_FINISHER
                    3 -> DriverTrait.RAIN_MASTER
                    else -> DriverTrait.QUALIFYING_SPECIALIST
                },
            )
        }
        // Keep TEAM_PLAYER and HOTHEAD mutually exclusive
        val cleaned = if (DriverTrait.HOTHEAD in picked && DriverTrait.TEAM_PLAYER in picked) {
            picked.filter { it != DriverTrait.TEAM_PLAYER }
        } else picked
        return cleaned.distinct().take(2)
    }

    fun hasTrait(driver: Driver, trait: DriverTrait): Boolean = trait in resolveTraits(driver)

    fun isNumberOneDriver(driver: Driver, allDrivers: List<Driver>): Boolean {
        if (driver.teamId == null) return false
        val mates = allDrivers.filter { it.teamId == driver.teamId }
        if (mates.size <= 1) return true
        if (mates.any { it.isTeamNumberOne }) return driver.isTeamNumberOne
        val top = mates.maxByOrNull { it.careerTitles * 100 + it.careerWins * 4 + it.seasonPoints * 2 + it.overall }
        return top?.id == driver.id
    }

    fun marketValueM(driver: Driver): Double {
        val traits = resolveTraits(driver)
        val base = (driver.overall - 68).coerceAtLeast(1) * 1.45
        val trophyBonus = driver.careerTitles * 5.0 + (driver.careerWins * 0.25).coerceAtMost(9.0)
        val ageMod = when {
            driver.age <= 23 -> 3.5
            driver.age <= 28 -> 2.0
            driver.age >= 35 -> -4.5
            driver.age >= 32 -> -2.0
            else -> 0.0
        }
        val traitMod = (if (DriverTrait.RAIN_MASTER in traits) 2.2 else 0.0) +
            (if (DriverTrait.CLUTCH_FINISHER in traits) 2.5 else 0.0) +
            (if (DriverTrait.QUALIFYING_SPECIALIST in traits) 1.5 else 0.0) +
            (if (DriverTrait.PAY_DRIVER in traits) -3.5 else 0.0)
        return ((base + trophyBonus + ageMod + traitMod).coerceIn(2.0, 52.0) * 10.0).roundToInt() / 10.0
    }

    fun estimatedCareerStarts(driver: Driver, completedRounds: Int): Int {
        if (driver.careerStarts > 0) return driver.careerStarts
        val base = if (driver.age <= 21) completedRounds else max(completedRounds, (driver.age - 19) * 14)
        return max(base, driver.careerWins * 3 + completedRounds)
    }

    fun estimatedCareerPodiums(driver: Driver): Int {
        if (driver.careerPodiums > 0) return driver.careerPodiums
        return max(driver.seasonPodiums, driver.careerWins * 2 + (driver.careerTitles * 6))
    }

    /** Ensures drivers have traits/baseline career totals and applies annual PAY_DRIVER +$8M/yr team budget bonuses. */
    fun ensureRosterEcosystem(state: LeagueState): LeagueState {
        val completed = state.completedRaces.size
        val enrichedDrivers = state.drivers.map { d ->
            val traits = if (d.traits.isEmpty()) resolveTraits(d) else d.traits
            val numOne = isNumberOneDriver(d, state.drivers)
            val starts = if (d.careerStarts == 0) estimatedCareerStarts(d, completed) else d.careerStarts
            val pods = if (d.careerPodiums == 0) estimatedCareerPodiums(d) else d.careerPodiums
            d.copy(traits = traits, isTeamNumberOne = numOne, careerStarts = starts, careerPodiums = pods)
        }
        val eco = state.commercial.driverEcosystem
        val payBonusPending = eco.lastPayDriverBonusSeason < state.season
        val bonusByTeam = if (payBonusPending) {
            enrichedDrivers
                .filter { it.teamId != null && DriverTrait.PAY_DRIVER in it.traits }
                .groupBy { it.teamId!! }
                .mapValues { it.value.size * 8.0 }
        } else emptyMap()
        val updatedTeams = if (bonusByTeam.isEmpty()) state.teams else state.teams.map { t ->
            val bonus = bonusByTeam[t.id] ?: 0.0
            if (bonus > 0.0) t.copy(budgetM = t.budgetM + bonus) else t
        }
        val offers = if (eco.contractOffers.isEmpty()) buildContractOffers(state.copy(drivers = enrichedDrivers, teams = updatedTeams)) else eco.contractOffers
        return state.copy(
            teams = updatedTeams,
            drivers = enrichedDrivers,
            commercial = state.commercial.copy(
                driverEcosystem = eco.copy(
                    contractOffers = offers,
                    lastPayDriverBonusSeason = if (payBonusPending) state.season else eco.lastPayDriverBonusSeason,
                ),
            ),
        )
    }

    fun buildContractOffers(state: LeagueState, seed: Long = state.season * 131L + state.activeRoundNumber * 17L): List<ContractOffer> {
        val rng = Random(seed)
        val targets = state.drivers
            .filter { it.teamId != null && (it.contractYears <= 1 || it.morale < 74 || it.overall >= 88) }
            .sortedWith(compareBy<Driver> { it.contractYears }.thenBy { it.morale }.thenByDescending { it.overall })
            .take(5)
        if (targets.isEmpty() || state.teams.size < 2) return emptyList()
        return targets.mapNotNull { drv ->
            val rivals = state.teams.filter { it.id != drv.teamId }
            val suitor = rivals.randomOrNull(rng) ?: return@mapNotNull null
            val market = marketValueM(drv)
            val isPoach = drv.contractYears >= 1
            val buyout = if (isPoach) ((market * 0.45 * drv.contractYears).roundToInt()).toDouble().coerceAtLeast(3.0) else 0.0
            val salary = ((market * rng.nextDouble(0.95, 1.18)) * 10.0).roundToInt() / 10.0
            val note = when {
                drv.morale < 70 -> "Unhappy at current team — pushing for a fresh seat."
                hasTrait(drv, DriverTrait.PAY_DRIVER) -> "Brings +\$8.0M/yr sponsor package with seat."
                drv.contractYears <= 1 -> "Expiring contract — free transfer window approaching."
                else -> "Aggressive rival buyout bid for marquee talent."
            }
            ContractOffer(
                id = "offer_${state.season}_${state.activeRoundNumber}_${drv.id}_${suitor.id}",
                driverId = drv.id,
                driverName = drv.fullName,
                fromTeamId = drv.teamId,
                toTeamId = suitor.id,
                toTeamName = suitor.shortName,
                annualSalaryM = salary,
                contractYears = if (drv.age >= 33) 1 else rng.nextInt(2, 4),
                buyoutFeeM = buyout,
                isPoachingOffer = isPoach,
                note = note,
            )
        }
    }

    fun applyPostRaceTeamOrders(
        state: LeagueState,
        moraleDeltas: Map<String, Int>,
        controversy: TeamOrderControversy?,
        orderLogs: List<String>,
        hadDefianceFanBoost: Boolean,
    ): LeagueState {
        val eco = state.commercial.driverEcosystem
        val updatedDrivers = if (moraleDeltas.isEmpty()) state.drivers else state.drivers.map { d ->
            val delta = moraleDeltas[d.id] ?: 0
            if (delta == 0) d else d.copy(morale = (d.morale + delta).coerceIn(35, 100))
        }
        val extraNews = controversy?.let {
            listOf(
                PaddockNewsItem(
                    id = "news_to_${it.id}",
                    roundNumber = it.roundNumber,
                    season = state.season,
                    category = "CONTROVERSY",
                    title = it.headline,
                    body = "${it.summary} \"${it.radioQuote}\"",
                    highlightColor = "RED",
                ),
            )
        }.orEmpty()
        val refreshedOffers = buildContractOffers(state.copy(drivers = updatedDrivers))
        return state.copy(
            drivers = updatedDrivers,
            fanInterest = (state.fanInterest + if (hadDefianceFanBoost) 3 else 0).coerceIn(35, 100),
            newsFeed = (extraNews + state.newsFeed).take(30),
            commercial = state.commercial.copy(
                driverEcosystem = eco.copy(
                    pendingTeamOrderControversy = controversy ?: eco.pendingTeamOrderControversy,
                    recentTeamOrderLogs = (orderLogs + eco.recentTeamOrderLogs).take(10),
                    contractOffers = refreshedOffers.ifEmpty { eco.contractOffers },
                ),
                sillySeasonEvents = if (orderLogs.isNotEmpty()) {
                    (orderLogs.take(2) + state.commercial.sillySeasonEvents).take(12)
                } else state.commercial.sillySeasonEvents,
            ),
        )
    }

    fun resolveTeamOrderControversy(state: LeagueState, banCodedOrders: Boolean): Pair<LeagueState, String> {
        val controversy = state.commercial.driverEcosystem.pendingTeamOrderControversy
            ?: return state to "No active team-orders controversy."
        val headline = if (banCodedOrders) "FIA Bans Coded Team Orders" else "Teams Granted Full Radio Autonomy"
        val body = if (banCodedOrders) {
            "Following ${controversy.defiantName}'s radio defiance at ${controversy.trackName}, coded swap calls are now prohibited. Fans cheer (+3%), OEMs wary (-3%)."
        } else {
            "Commissioners uphold team strategic freedom after the ${controversy.teamName} flashpoint. OEM backing rises (+5%), purist fans grumble (-2%)."
        }
        val news = PaddockNewsItem(
            id = "news_torule_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "GOVERNANCE",
            title = headline,
            body = body,
            highlightColor = if (banCodedOrders) "GREEN" else "AMBER",
        )
        val updated = state.copy(
            commissionerReputation = (state.commissionerReputation + if (banCodedOrders) 4 else 2).coerceIn(10, 100),
            fanInterest = (state.fanInterest + if (banCodedOrders) 3 else -2).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + if (banCodedOrders) -3 else 5).coerceIn(35, 100),
            commercial = state.commercial.copy(
                driverEcosystem = state.commercial.driverEcosystem.copy(
                    codedTeamOrdersBanned = banCodedOrders,
                    pendingTeamOrderControversy = null,
                ),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to headline
    }

    fun acceptContractOffer(state: LeagueState, offerId: String): Pair<LeagueState, String> {
        val offer = state.commercial.driverEcosystem.contractOffers.find { it.id == offerId }
            ?: return state to "Contract offer expired."
        val drv = state.drivers.find { it.id == offer.driverId } ?: return state to "Driver not found."
        val toTeam = state.teams.find { it.id == offer.toTeamId } ?: return state to "Team not found."
        val fromTeam = state.teams.find { it.id == offer.fromTeamId }

        var drivers = state.drivers.map { d ->
            if (d.id == drv.id) {
                d.copy(
                    teamId = toTeam.id,
                    salaryM = offer.annualSalaryM,
                    contractYears = offer.contractYears,
                    morale = (d.morale + 10).coerceIn(45, 100),
                    isTeamNumberOne = d.overall >= (state.drivers.filter { it.teamId == toTeam.id }.maxOfOrNull { it.overall } ?: 0),
                )
            } else d
        }
        val seatCount = drivers.count { it.teamId == toTeam.id }
        if (seatCount > 2) {
            val displaced = drivers.filter { it.teamId == toTeam.id && it.id != drv.id }
                .minByOrNull { it.contractYears * 12 + it.morale }
            if (displaced != null) {
                drivers = drivers.map {
                    if (it.id == displaced.id) it.copy(teamId = null, contractYears = 0, isTeamNumberOne = false, morale = 58) else it
                }
            }
        }
        val payBonus = if (hasTrait(drv, DriverTrait.PAY_DRIVER)) 8.0 else 0.0
        val teams = state.teams.map { t ->
            when (t.id) {
                toTeam.id -> t.copy(budgetM = max(15.0, t.budgetM - offer.buyoutFeeM + payBonus))
                fromTeam?.id -> t.copy(budgetM = t.budgetM + offer.buyoutFeeM)
                else -> t
            }
        }
        val line = "Rd ${state.activeRoundNumber}: ${toTeam.shortName} poached ${drv.fullName} (${TelemetryFormat.moneyM(offer.annualSalaryM)}/yr${if (offer.buyoutFeeM > 0) ", buyout ${TelemetryFormat.moneyM(offer.buyoutFeeM)}" else ""})."
        val news = PaddockNewsItem(
            id = "news_poach_${offer.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SILLY SEASON",
            title = "Blockbuster Move: ${drv.code} → ${toTeam.shortName}",
            body = line,
            highlightColor = "PURPLE",
        )
        val remaining = state.commercial.driverEcosystem.contractOffers.filter { it.id != offerId && it.driverId != drv.id }
        val updated = state.copy(
            teams = teams,
            drivers = drivers,
            fanInterest = (state.fanInterest + 2).coerceIn(35, 100),
            commercial = state.commercial.copy(
                driverEcosystem = state.commercial.driverEcosystem.copy(contractOffers = remaining),
                sillySeasonEvents = (listOf(line) + state.commercial.sillySeasonEvents).take(12),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to "${drv.fullName} signed with ${toTeam.shortName}!"
    }

    fun fastTrackAcademyBuyout(state: LeagueState, prospectId: String, veteranDriverId: String): Pair<LeagueState, String> {
        val prospect = state.commercial.feederProspects.find { it.id == prospectId }
            ?: return state to "Prospect not found."
        if (prospect.superLicensePoints < state.commercial.superLicenseThreshold) {
            return state to "${prospect.name} needs ${state.commercial.superLicenseThreshold} Super-License pts."
        }
        val vet = state.drivers.find { it.id == veteranDriverId && it.teamId != null }
            ?: return state to "Expiring veteran not found."
        val team = state.teams.find { it.id == vet.teamId } ?: return state to "Team not found."
        val buyoutM = max(2.5, (vet.salaryM * 0.5 * 10.0).roundToInt() / 10.0)
        val newTraits = if (prospect.consistency >= 85) listOf(DriverTrait.TEAM_PLAYER) else listOf(DriverTrait.QUALIFYING_SPECIALIST)
        val promoted = Driver(
            id = "ft_${prospect.id}",
            firstName = prospect.firstName,
            lastName = prospect.lastName,
            code = prospect.code,
            number = (40..98).random(Random(prospect.id.hashCode())),
            nationality = prospect.nationality,
            age = prospect.age,
            teamId = team.id,
            pace = prospect.speed.coerceIn(74, 96),
            racecraft = (prospect.speed - 2).coerceIn(72, 95),
            consistency = prospect.consistency.coerceIn(70, 94),
            wetSkill = (prospect.speed - 3).coerceIn(70, 94),
            tireMgmt = (prospect.consistency - 2).coerceIn(70, 94),
            aggression = if (prospect.consistency >= 84) 70 else 82,
            marketability = prospect.marketability,
            morale = 94,
            salaryM = (prospect.fundingBackingM * 0.8 + 1.8).coerceIn(1.5, 5.0),
            contractYears = 2,
            traits = newTraits,
            careerStarts = 0,
            careerPodiums = 0,
            isTeamNumberOne = false,
        )
        val updatedDrivers = state.drivers.map {
            if (it.id == vet.id) it.copy(teamId = null, contractYears = 0, isTeamNumberOne = false, morale = 52) else it
        } + promoted
        val updatedTeams = state.teams.map {
            if (it.id == team.id) it.copy(budgetM = max(12.0, it.budgetM - buyoutM + prospect.fundingBackingM)) else it
        }
        val line = "Rd ${state.activeRoundNumber}: Academy Fast-Track! ${team.shortName} bought out ${vet.fullName} (${TelemetryFormat.moneyM(buyoutM)}) to promote ${promoted.fullName}."
        val news = PaddockNewsItem(
            id = "news_ft_${prospect.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "ACADEMY",
            title = "Fast-Track Debut: ${promoted.code} Replaces ${vet.code}",
            body = line,
            highlightColor = "PURPLE",
        )
        val updated = state.copy(
            teams = updatedTeams,
            drivers = updatedDrivers,
            fanInterest = (state.fanInterest + 2).coerceIn(35, 100),
            commercial = state.commercial.copy(
                feederProspects = state.commercial.feederProspects.filter { it.id != prospectId },
                sillySeasonEvents = (listOf(line) + state.commercial.sillySeasonEvents).take(12),
                graduationHighlights = (listOf("${promoted.fullName} fast-tracked to ${team.shortName} mid-season.") + state.commercial.graduationHighlights).take(10),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to "Fast-tracked ${promoted.fullName} into ${team.shortName}!"
    }
}
