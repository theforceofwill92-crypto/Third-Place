package com.example.engine

import com.example.model.Discipline
import com.example.model.ExpansionApplicant
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.QualifyingEntry
import com.example.model.SprintConfig
import com.example.model.SprintFinishEntry
import com.example.model.SprintGridFormat
import com.example.model.SprintRaceResult
import com.example.model.SprintTeamVote
import com.example.model.Team
import com.example.model.Track
import com.example.model.TrackLayoutType
import com.example.model.TrackPoint
import com.example.model.WeatherCondition
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Handles Expansion Team bidding & mini driver draft, Custom Track Builder polygon generation,
 * Sprint weekend execution with custom points, and Rulebook vote previews.
 */
object ExpansionAndSprintEngine {

    fun defaultApplicants(discipline: Discipline): List<ExpansionApplicant> = listOf(
        ExpansionApplicant(
            id = "exp_oem",
            name = if (discipline == Discipline.STOCK_CAR) "Titan Motors Racing" else "Aurelia Factory Motorsport",
            shortName = if (discipline == Discipline.STOCK_CAR) "TMR" else "AUR",
            archetypeTag = "FACTORY OEM",
            engineSupplier = if (discipline == Discipline.STOCK_CAR) "Titan V8" else "Aurelia Works",
            baseCountry = "GER",
            primaryColorHex = "#10B981",
            accentColorHex = "#6EE7B7",
            entryFeeBidM = 240.0,
            projectedRating = 85,
            powerUnit = 88, aero = 84, chassis = 83, reliability = 84, pitCrew = 82,
            revenueSharePenalty = -2,
        ),
        ExpansionApplicant(
            id = "exp_billionaire",
            name = "Valkyrie Apex Syndicate",
            shortName = "VAS",
            archetypeTag = "BILLIONAIRE PRIVATEER",
            engineSupplier = "Customer Spec",
            baseCountry = "USA",
            primaryColorHex = "#F59E0B",
            accentColorHex = "#FDE68A",
            entryFeeBidM = 310.0,
            projectedRating = 79,
            powerUnit = 81, aero = 78, chassis = 77, reliability = 79, pitCrew = 80,
            revenueSharePenalty = -4,
        ),
        ExpansionApplicant(
            id = "exp_feeder",
            name = "Artisan Junior GP",
            shortName = "AJG",
            archetypeTag = "FEEDER GRADUATE",
            engineSupplier = "Customer Hybrid",
            baseCountry = "GBR",
            primaryColorHex = "#8B5CF6",
            accentColorHex = "#C4B5FD",
            entryFeeBidM = 165.0,
            projectedRating = 76,
            powerUnit = 78, aero = 76, chassis = 75, reliability = 80, pitCrew = 81,
            revenueSharePenalty = -1,
        ),
        ExpansionApplicant(
            id = "exp_consortium",
            name = "Pacific Meridian Consortium",
            shortName = "PMC",
            archetypeTag = "GLOBAL SPONSOR",
            engineSupplier = "Pacific Aero-PU",
            baseCountry = "JPN",
            primaryColorHex = "#06B6D4",
            accentColorHex = "#67E8F9",
            entryFeeBidM = 275.0,
            projectedRating = 82,
            powerUnit = 83, aero = 82, chassis = 80, reliability = 82, pitCrew = 79,
            revenueSharePenalty = -3,
        ),
    )

    fun ensureApplicants(state: LeagueState): List<ExpansionApplicant> =
        state.commercial.expansionApplicants.ifEmpty { defaultApplicants(state.discipline) }

    fun setExpansionSlotsOpen(state: LeagueState, openSlots: Int): LeagueState =
        state.copy(
            commercial = state.commercial.copy(
                expansionSlotsOpen = openSlots.coerceIn(0, 2),
                expansionApplicants = ensureApplicants(state),
            ),
            lastSavedTimestamp = System.currentTimeMillis(),
        )

    fun acceptExpansionBid(state: LeagueState, applicantId: String): Pair<LeagueState, String> {
        val applicants = ensureApplicants(state)
        val app = applicants.find { it.id == applicantId } ?: return state to "Applicant not found."
        if (app.accepted) return state to "${app.name} is already accepted."
        if (state.commercial.expansionSlotsOpen <= 0) return state to "Open an expansion grid slot first (1–2)."

        val newTeamId = "team_${app.id}_${state.season}"
        val newTeam = Team(
            id = newTeamId,
            name = app.name,
            shortName = app.shortName,
            baseCountry = app.baseCountry,
            principalName = "Principal ${app.shortName}",
            engineSupplier = app.engineSupplier,
            primaryColorHex = app.primaryColorHex,
            accentColorHex = app.accentColorHex,
            powerUnit = app.powerUnit,
            aero = app.aero,
            chassis = app.chassis,
            reliability = app.reliability,
            pitCrew = app.pitCrew,
            budgetM = state.settings.costCapM * 0.92,
            spendingM = state.settings.costCapM * 0.72,
            prestige = app.projectedRating - 12,
            sponsorSatisfaction = 86,
        )
        val dilutedTeams = state.teams.map {
            it.copy(sponsorSatisfaction = (it.sponsorSatisfaction + app.revenueSharePenalty).coerceIn(30, 100))
        } + newTeam
        val news = PaddockNewsItem(
            id = "news_exp_${app.id}_${state.season}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "EXPANSION",
            title = "${app.name} Joins the Grid!",
            body = "${TelemetryFormat.moneyM(app.entryFeeBidM)} entry fee deposited. Existing team revenue satisfaction shifted ${app.revenueSharePenalty}%.",
            highlightColor = "GREEN",
        )
        val next = state.copy(
            teams = dilutedTeams,
            fanInterest = (state.fanInterest + 4).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + if (app.archetypeTag == "FACTORY OEM") 3 else -2).coerceIn(35, 100),
            commercial = state.commercial.copy(
                cashReserveM = state.commercial.cashReserveM + app.entryFeeBidM,
                expansionSlotsOpen = max(0, state.commercial.expansionSlotsOpen - 1),
                expansionApplicants = applicants.map { if (it.id == app.id) it.copy(accepted = true) else it },
                pendingDraftTeamId = newTeamId,
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return next to "${app.name} admitted! Draft up to 2 drivers now."
    }

    fun draftDriverForExpansion(state: LeagueState, teamId: String, driverId: String): Pair<LeagueState, String> {
        val team = state.teams.find { it.id == teamId } ?: return state to "Expansion team not found."
        val driver = state.drivers.find { it.id == driverId } ?: return state to "Driver not found."
        val currentSeats = state.drivers.count { it.teamId == teamId }
        if (currentSeats >= 2) return state to "${team.shortName} already has 2 drivers."
        val updatedDrivers = state.drivers.map {
            if (it.id == driverId) it.copy(teamId = teamId, contractYears = 2, morale = 92) else it
        }
        val seatsNow = currentSeats + 1
        val next = state.copy(
            drivers = updatedDrivers,
            commercial = state.commercial.copy(
                pendingDraftTeamId = if (seatsNow >= 2) null else state.commercial.pendingDraftTeamId,
                sillySeasonEvents = (listOf("${driver.fullName} signed for expansion entry ${team.shortName}") + state.commercial.sillySeasonEvents).take(12),
            ),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return next to "${driver.fullName} signed to ${team.shortName} ($seatsNow/2 seats)."
    }

    fun dismissDraftWindow(state: LeagueState): LeagueState =
        state.copy(commercial = state.commercial.copy(pendingDraftTeamId = null))

    fun createCustomTrack(
        state: LeagueState,
        name: String,
        country: String,
        layoutType: TrackLayoutType,
        laps: Int,
        overtakingDifficulty: Int,
        weatherVolatility: Int,
        hostingFeeM: Double,
        addToCalendar: Boolean,
    ): Pair<LeagueState, String> {
        val cleanName = name.trim().ifEmpty { "Custom Apex Circuit" }
        val cleanCountry = country.trim().uppercase().take(3).ifEmpty { "INT" }
        val id = "trk_custom_${System.currentTimeMillis()}"
        val track = Track(
            id = id,
            name = cleanName,
            city = cleanCountry,
            countryCode = cleanCountry,
            layoutType = layoutType,
            laps = laps.coerceIn(18, 90),
            lengthKm = when (layoutType) {
                TrackLayoutType.OVAL -> 2.4
                TrackLayoutType.STREET -> 4.3
                TrackLayoutType.GRAVEL_STAGE -> 12.8
                TrackLayoutType.PERMANENT_ROAD -> 5.2
            },
            baseLapSeconds = when (layoutType) {
                TrackLayoutType.OVAL -> 31.5
                TrackLayoutType.GRAVEL_STAGE -> 96.0
                TrackLayoutType.STREET -> 84.5
                TrackLayoutType.PERMANENT_ROAD -> 79.0
            },
            powerWeight = if (layoutType == TrackLayoutType.OVAL) 0.55 else 0.35,
            aeroWeight = if (layoutType == TrackLayoutType.PERMANENT_ROAD) 0.40 else 0.30,
            chassisWeight = if (layoutType == TrackLayoutType.STREET || layoutType == TrackLayoutType.GRAVEL_STAGE) 0.42 else 0.25,
            tireWearFactor = if (layoutType == TrackLayoutType.OVAL) 1.15 else 1.0,
            overtakeDifficulty = (overtakingDifficulty.coerceIn(1, 100) / 100.0),
            weatherVolatility = (weatherVolatility.coerceIn(1, 100) / 100.0),
            safetyCarFactor = if (layoutType == TrackLayoutType.STREET) 1.35 else 1.0,
            primaryWeather = if (weatherVolatility >= 65) WeatherCondition.DAMP else WeatherCondition.CLEAR,
            pitLaneTimeLossSeconds = if (layoutType == TrackLayoutType.OVAL) 14.0 else 21.0,
            hostingFeeM = hostingFeeM.coerceIn(8.0, 95.0),
            layoutPoints = buildProceduralLayout(layoutType, cleanName.hashCode()),
            contractYears = 3,
        )
        val updatedCalendar = if (addToCalendar) state.calendar + track else state.calendar
        val news = PaddockNewsItem(
            id = "news_custom_${track.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "VENUE",
            title = "New Circuit Built: ${track.name}",
            body = "${layoutType.label} (${track.laps} laps, ${TelemetryFormat.moneyM(track.hostingFeeM)} fee)" +
                if (addToCalendar) " added to active calendar." else " saved to venue pool.",
            highlightColor = "CYAN",
        )
        val next = state.copy(
            calendar = updatedCalendar,
            commercial = state.commercial.copy(customTracks = listOf(track) + state.commercial.customTracks),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return next to "${track.name} created${if (addToCalendar) " & added to calendar" else ""}."
    }

    private fun buildProceduralLayout(type: TrackLayoutType, seed: Int): List<TrackPoint> {
        val rng = Random(seed)
        return when (type) {
            TrackLayoutType.OVAL -> (0..11).map { i ->
                val a = (i / 12.0) * Math.PI * 2.0
                TrackPoint((0.5 + cos(a) * 0.42).toFloat(), (0.5 + sin(a) * 0.25).toFloat())
            }
            TrackLayoutType.STREET -> listOf(
                TrackPoint(0.14f, 0.24f), TrackPoint(0.46f, 0.20f), TrackPoint(0.52f, 0.42f),
                TrackPoint(0.84f, 0.36f), TrackPoint(0.86f, 0.72f), TrackPoint(0.56f, 0.76f),
                TrackPoint(0.48f, 0.56f), TrackPoint(0.18f, 0.68f),
            )
            TrackLayoutType.GRAVEL_STAGE -> (0..9).map { i ->
                TrackPoint(0.08f + i * 0.09f, (0.5f + sin(i * 1.15) * 0.26 + rng.nextDouble(-0.08, 0.08)).toFloat().coerceIn(0.14f, 0.86f))
            }
            TrackLayoutType.PERMANENT_ROAD -> (0..11).map { i ->
                val a = (i / 12.0) * Math.PI * 2.0
                val r = 0.28 + rng.nextDouble(-0.08, 0.14)
                TrackPoint((0.5 + cos(a) * r * 1.25).toFloat().coerceIn(0.1f, 0.9f), (0.5 + sin(a) * r).toFloat().coerceIn(0.12f, 0.88f))
            }
        }
    }

    fun isSprintWeekend(state: LeagueState, roundNumber: Int): Boolean {
        val count = state.commercial.sprintConfig.sprintCount
        return when {
            count == -1 -> true
            count <= 0 -> false
            else -> roundNumber <= count || (roundNumber % (state.totalActiveRounds / count).coerceAtLeast(1) == 0 && roundNumber <= state.totalActiveRounds)
        }
    }

    fun simulateSprintRace(
        state: LeagueState,
        track: Track,
        qualifying: List<QualifyingEntry>,
        seed: Long = System.currentTimeMillis(),
    ): LeagueState {
        val rng = Random(seed + state.activeRoundNumber * 53L)
        val cfg = state.commercial.sprintConfig
        val baseOrder = qualifying.sortedBy { it.gridPosition }.toMutableList()
        val reverseCount = when (cfg.sprintGridFormat) {
            SprintGridFormat.REVERSE_TOP_8 -> 8.coerceAtMost(baseOrder.size)
            SprintGridFormat.REVERSE_TOP_10 -> 10.coerceAtMost(baseOrder.size)
            SprintGridFormat.SEPARATE_QUALIFYING -> 0
        }
        val sprintGrid = if (reverseCount > 1) {
            baseOrder.take(reverseCount).reversed() + baseOrder.drop(reverseCount)
        } else baseOrder

        val driverMap = state.drivers.associateBy { it.id }
        val teamMap = state.teams.associateBy { it.id }
        val scored = sprintGrid.mapIndexed { gridIdx, q ->
            val drv = driverMap[q.driverId]
            val tm = teamMap[q.teamId]
            val pace = ((drv?.pace ?: 80) * 0.55) + ((tm?.effectiveCarOverall ?: 80) * 0.45) - (gridIdx * 0.38) + rng.nextDouble(-6.5, 6.5)
            Triple(q, gridIdx + 1, pace)
        }.sortedByDescending { it.third }

        val topScore = scored.firstOrNull()?.third ?: 0.0
        val entries = scored.mapIndexed { idx, (q, startPos, score) ->
            val pts = cfg.sprintPointsSystem.getOrElse(idx) { 0 }
            SprintFinishEntry(
                driverId = q.driverId,
                teamId = q.teamId,
                startPosition = startPos,
                finishPosition = idx + 1,
                pointsAwarded = pts,
                gapSeconds = if (idx == 0) 0.0 else max(0.2, (topScore - score) * 1.15),
            )
        }
        val ptsByDriver = entries.associate { it.driverId to it.pointsAwarded }
        val ptsByTeam = entries.groupBy { it.teamId }.mapValues { (_, list) -> list.sumOf { it.pointsAwarded } }
        val winnerCode = driverMap[entries.firstOrNull()?.driverId]?.code ?: "P1"
        val news = PaddockNewsItem(
            id = "news_sprint_${state.season}_${state.activeRoundNumber}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SPRINT",
            title = "Sprint Winner: $winnerCode (${cfg.sprintGridFormat.label})",
            body = "Short-distance Sprint at ${track.name} awarded custom points (+${entries.firstOrNull()?.pointsAwarded ?: 0} to P1).",
            highlightColor = "PURPLE",
        )
        return state.copy(
            drivers = state.drivers.map { d -> d.copy(seasonPoints = d.seasonPoints + (ptsByDriver[d.id] ?: 0)) },
            teams = state.teams.map { t -> t.copy(points = t.points + (ptsByTeam[t.id] ?: 0)) },
            commercial = state.commercial.copy(lastSprintResult = SprintRaceResult(state.activeRoundNumber, track.name, cfg.sprintGridFormat, entries)),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
        )
    }

    fun computeSprintPackageVote(state: LeagueState, config: SprintConfig): List<SprintTeamVote> {
        val ranked = LeagueEngine.getConstructorStandings(state)
        val isReverse = config.sprintGridFormat != SprintGridFormat.SEPARATE_QUALIFYING
        return ranked.mapIndexed { idx, team ->
            val isTopTeam = idx < (ranked.size / 3).coerceAtLeast(2)
            val isUnderdog = idx >= (ranked.size * 2 / 3)
            val supports = when {
                isReverse && isTopTeam -> false
                isReverse && isUnderdog -> true
                config.sprintCount == -1 && isTopTeam -> false
                config.sprintCount == 0 && isUnderdog -> false
                else -> (idx % 2 == 0) || !isTopTeam
            }
            val reason = when {
                isReverse && isTopTeam -> "Opposes reverse grid penalty on fast qualifiers."
                isReverse && isUnderdog -> "Backs reverse grid chaos for podium upside."
                config.sprintCount == -1 -> if (supports) "Loves maximum TV exposure." else "Worries about crash repair costs."
                else -> if (supports) "Balanced sporting & broadcast format." else "Prefers traditional single-race weekends."
            }
            SprintTeamVote(team.id, team.shortName, team.primaryColorHex, supports, reason)
        }
    }

    fun ratifySprintConfig(state: LeagueState, config: SprintConfig): LeagueState {
        val votes = computeSprintPackageVote(state, config)
        val forCount = votes.count { it.supports }
        val fanShift = if (config.sprintGridFormat != SprintGridFormat.SEPARATE_QUALIFYING) 3 else 1
        val countLabel = if (config.sprintCount == -1) "All Rounds" else "${config.sprintCount} Rds"
        val news = PaddockNewsItem(
            id = "news_sprint_cfg_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "RULES",
            title = "Sprint & Points Package Ratified",
            body = "$countLabel • ${config.sprintGridFormat.label} • Vote $forCount-${votes.size - forCount}. Feature P1=${config.featurePointsSystem.firstOrNull() ?: 25}, Sprint P1=${config.sprintPointsSystem.firstOrNull() ?: 8}.",
            highlightColor = "CYAN",
        )
        return state.copy(
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            settings = state.settings.copy(sprintWeekends = config.sprintCount != 0),
            commercial = state.commercial.copy(sprintConfig = config.copy(ratifiedForSeason = true)),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }
}
