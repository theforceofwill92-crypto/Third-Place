package com.example.data

import com.example.model.CommissionerArchetype
import com.example.model.CrisisEvent
import com.example.model.Discipline
import com.example.model.Driver
import com.example.model.IncidentSeverity
import com.example.model.LeagueSettings
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.PointsPreset
import com.example.model.RegulationEffectType
import com.example.model.RegulationProposal
import com.example.model.SeriesPreset
import com.example.model.Team
import com.example.model.Track
import com.example.model.TrackLayoutType
import com.example.model.TrackPoint
import com.example.model.WeatherCondition

data class CustomSeriesPreset(
    val id: String,
    val title: String,
    val discipline: Discipline,
    val description: String,
    val rules: LeagueSettings,
    val teams: List<Team>,
    val drivers: List<Driver>,
    val calendar: List<Track>,
    val isPartialPort: Boolean = false,
)

/**
 * Ported from the user's pasted TypeScript starterSeries.ts preset.
 * - Empty `pointsSystem:,` fields default to MODERN_25 (Formula) and STOCK_40 (Stock Car).
 * - Stock Car Cup was truncated after 3 teams in the source snippet, so remaining seats,
 *   drivers, and tracks are completed from StarterDatabase so the preset runs cleanly.
 */
object CustomStarterSeries {

    val formulaPreset: CustomSeriesPreset by lazy { buildFormulaPreset() }
    val stockCarPreset: CustomSeriesPreset by lazy { buildStockCarPreset() }

    val allPresets: Map<Discipline, CustomSeriesPreset>
        get() = mapOf(
            Discipline.FORMULA to formulaPreset,
            Discipline.STOCK_CAR to stockCarPreset,
        )

    fun createLeague(
        discipline: Discipline,
        archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    ): LeagueState = when (discipline) {
        Discipline.STOCK_CAR -> createStockCarLeague(archetype)
        Discipline.MOTO_GP -> MotoGpStarterData.createMotoGpLeague(archetype)
        else -> createFormulaLeague(archetype)
    }

    fun createFormulaLeague(
        archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    ): LeagueState {
        val preset = formulaPreset
        return LeagueState(
            schemaVersion = 2,
            season = 2026,
            currentRoundIndex = 0,
            seasonComplete = false,
            discipline = Discipline.FORMULA,
            archetype = archetype,
            fanInterest = (86 + archetype.fanBonus).coerceIn(40, 100),
            manufacturerSupport = (82 + archetype.oemBonus).coerceIn(40, 100),
            tvRevenueM = 340.0,
            activeCrisis = CrisisEvent(
                id = "crisis_custom_formula_wing",
                title = "Flexible Front-Wing Telemetry Inquiry",
                summary = "Rival constructors submitted onboard footage questioning aero elasticity at high speed ahead of Albert Park.",
                severity = IncidentSeverity.MODERATE,
                fanImpact = 2,
                oemImpact = -3,
            ),
            settings = preset.rules.copy(archetype = archetype),
            teams = preset.teams,
            drivers = preset.drivers,
            calendar = preset.calendar,
            regulations = listOf(
                RegulationProposal("cf_reg_1", "TD-26-02", "Tighten Cost Cap to $120M", "Cuts $15M from the cap to narrow midfield spread.", RegulationEffectType.COST_CAP_DOWN, "Cost cap -$15M", 5, 3),
                RegulationProposal("cf_reg_2", "SR-26-07", "Double Points Finale", "Awards 2x points at Interlagos to amplify title drama.", RegulationEffectType.DOUBLE_POINTS_FINALE, "Final round scores 2x", 4, 4),
                RegulationProposal("cf_reg_3", "TD-26-14", "Mid-Season Aero Freeze", "Locks aerodynamic ratings to curb upgrade spending.", RegulationEffectType.AERO_FREEZE, "Freezes Aero off-season", 5, 3),
            ),
            newsFeed = listOf(
                PaddockNewsItem(
                    id = "news_cf_1",
                    roundNumber = 0,
                    season = 2026,
                    category = "CUSTOM GRID",
                    title = "Global Formula Championship Loaded",
                    body = "8 constructors, 16 drivers, and 8 classic Grands Prix locked under a $135.0M cost cap with Sprint Weekends enabled.",
                    highlightColor = "CYAN",
                ),
                PaddockNewsItem(
                    id = "news_cf_2",
                    roundNumber = 0,
                    season = 2026,
                    category = "RULES",
                    title = "Modern 25-18 Points & SC 65%",
                    body = "Default MODERN_25 points table applied with safety car sensitivity set to 65% and BoP disabled.",
                    highlightColor = "AMBER",
                ),
            ),
            lastSavedTimestamp = System.currentTimeMillis(),
            commissionerReputation = (82 + archetype.techBonus / 2).coerceIn(50, 99),
        )
    }

    fun createStockCarLeague(
        archetype: CommissionerArchetype = CommissionerArchetype.ENTERTAINMENT_MOGUL,
    ): LeagueState {
        val preset = stockCarPreset
        val base = StarterDatabase.createAmericanStockCarLeague(archetype)
        return base.copy(
            settings = preset.rules.copy(archetype = archetype),
            teams = preset.teams,
            drivers = preset.drivers,
            calendar = preset.calendar,
            newsFeed = listOf(
                PaddockNewsItem(
                    id = "news_csc_1",
                    roundNumber = 0,
                    season = 2026,
                    category = "CUSTOM GRID",
                    title = "American Stock Car Cup Loaded",
                    body = "Piedmont, Appalachian, and Keystone headline the $45.0M BoP grid with Green-White-Checker overtime. Remaining entries completed from the base roster.",
                    highlightColor = "AMBER",
                ),
            ) + base.newsFeed.take(2),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    private fun buildFormulaPreset(): CustomSeriesPreset {
        val rules = LeagueSettings(
            leagueName = "Global Formula Championship",
            discipline = Discipline.FORMULA,
            costCapM = 135.0,
            pointsPreset = PointsPreset.MODERN_25,
            fastestLapBonus = true,
            sprintWeekends = true,
            bopEnabled = false,
            greenWhiteChecker = false,
            safetyCarFrequency = 1.3, // 65% sensitivity
            mechanicalFailureRate = 1.0,
            tireWearMultiplier = 1.05,
        )

        val teams = listOf(
            customTeam("f_rb", "Aether Bull Racing", "ABR", "AUT", "Aether Powertrains", "#1E41FF", "#FFD700", aero = 95, pu = 93, rel = 90, pit = 96, budget = 165.0, spend = 131.0, sponsor = 88, prestige = 96),
            customTeam("f_fer", "Scuderia Valenti", "SCV", "ITA", "Valenti", "#DC0000", "#FFFFFF", aero = 91, pu = 94, rel = 85, pit = 84, budget = 170.0, spend = 134.0, sponsor = 92, prestige = 98),
            customTeam("f_mer", "Stuttgart Silver Arrows", "SSA", "DEU", "Stuttgart", "#00D2BE", "#111827", aero = 89, pu = 92, rel = 93, pit = 90, budget = 160.0, spend = 132.0, sponsor = 85, prestige = 95),
            customTeam("f_mcl", "Woking Papaya GP", "WPG", "GBR", "Stuttgart", "#FF8000", "#1E293B", aero = 93, pu = 92, rel = 91, pit = 92, budget = 145.0, spend = 129.0, sponsor = 90, prestige = 92),
            customTeam("f_ast", "Silverstone Emerald", "SVE", "GBR", "Stuttgart", "#006F62", "#CEDC00", aero = 84, pu = 92, rel = 88, pit = 85, budget = 140.0, spend = 126.0, sponsor = 80, prestige = 82),
            customTeam("f_alp", "Enstone Bleu", "ENB", "FRA", "Gallic Works", "#0090FF", "#FF69B4", aero = 80, pu = 81, rel = 79, pit = 81, budget = 125.0, spend = 118.0, sponsor = 72, prestige = 76),
            customTeam("f_wil", "Grove Heritage", "GRH", "GBR", "Stuttgart", "#005AFF", "#E2E8F0", aero = 78, pu = 92, rel = 84, pit = 82, budget = 112.0, spend = 109.0, sponsor = 76, prestige = 81),
            customTeam("f_sau", "Hinwil Apex", "HWA", "CHE", "Valenti", "#52E252", "#090D16", aero = 75, pu = 94, rel = 80, pit = 76, budget = 108.0, spend = 104.0, sponsor = 70, prestige = 70),
        )

        val drivers = listOf(
            customDriver("fd_1", "Maxime", "Lindqvist", "LND", 1, "NED", 27, "f_rb", 97, 95, 98, 91, 95, 90, 42.0, 3),
            customDriver("fd_2", "Liam", "Lawson-Blake", "LSB", 30, "NZL", 23, "f_rb", 84, 80, 82, 85, 76, 85, 6.0, 1),
            customDriver("fd_3", "Charles", "Moreau", "MRU", 16, "MON", 27, "f_fer", 95, 87, 89, 86, 94, 88, 32.0, 3),
            customDriver("fd_4", "Lewis", "Vance", "VNC", 44, "GBR", 39, "f_fer", 93, 94, 96, 80, 99, 91, 45.0, 2),
            customDriver("fd_5", "George", "Sterling", "STR", 63, "GBR", 27, "f_mer", 90, 88, 88, 84, 86, 86, 18.0, 2),
            customDriver("fd_6", "Andrea", "Bellini", "BLN", 12, "ITA", 19, "f_mer", 86, 77, 85, 88, 83, 92, 4.0, 2),
            customDriver("fd_7", "Lando", "Mercer", "MRC", 4, "GBR", 25, "f_mcl", 94, 89, 91, 83, 93, 90, 24.0, 3),
            customDriver("fd_8", "Oscar", "Vance-Kerr", "VKR", 81, "AUS", 24, "f_mcl", 91, 91, 87, 81, 85, 89, 14.0, 2),
            customDriver("fd_9", "Fernando", "Navarro", "NVR", 14, "ESP", 43, "f_ast", 91, 95, 95, 89, 94, 82, 20.0, 2),
            customDriver("fd_10", "Lance", "Cross", "CRS", 18, "CAN", 26, "f_ast", 78, 76, 83, 82, 68, 80, 8.0, 3),
            customDriver("fd_11", "Pierre", "Delaunay", "DLN", 10, "FRA", 28, "f_alp", 86, 85, 86, 84, 82, 78, 11.0, 2),
            customDriver("fd_12", "Jack", "Hawthorne", "HWT", 7, "AUS", 22, "f_alp", 80, 78, 79, 81, 74, 84, 3.0, 1),
            customDriver("fd_13", "Alexei", "Albonov", "ALB", 23, "THA", 28, "f_wil", 87, 88, 85, 79, 84, 85, 10.0, 2),
            customDriver("fd_14", "Carlos", "Mendoza", "MDZ", 55, "ESP", 30, "f_wil", 91, 92, 90, 82, 89, 83, 16.0, 2),
            customDriver("fd_15", "Nico", "Kruger", "KRG", 27, "GER", 37, "f_sau", 85, 89, 86, 80, 80, 81, 7.0, 2),
            customDriver("fd_16", "Gabriel", "Costa", "CST", 5, "BRA", 20, "f_sau", 83, 79, 82, 84, 81, 88, 3.0, 2),
        )

        val tracks = listOf(
            Track("ft_1", "Albert Park Street Circuit", "Melbourne", "AUS", TrackLayoutType.STREET, 58, 5.278, 79.8, 0.34, 0.35, 0.31, 0.96, 0.55, 0.45, 1.35, WeatherCondition.CLOUDY, 19.0, 38.0, streetLoop()),
            Track("ft_2", "Suzuka Figure-Eight", "Suzuka", "JPN", TrackLayoutType.PERMANENT_ROAD, 53, 5.807, 90.1, 0.30, 0.44, 0.26, 1.18, 0.62, 0.60, 1.05, WeatherCondition.DAMP, 22.0, 32.0, figEightLoop()),
            Track("ft_3", "Monte Carlo Harbor", "Monaco", "MCO", TrackLayoutType.STREET, 78, 3.337, 73.2, 0.14, 0.42, 0.44, 0.72, 0.95, 0.35, 1.60, WeatherCondition.CLEAR, 24.0, 25.0, harborLoop()),
            Track("ft_4", "Silverstone Airfield", "Silverstone", "GBR", TrackLayoutType.PERMANENT_ROAD, 52, 5.891, 87.9, 0.33, 0.43, 0.24, 1.22, 0.40, 0.75, 1.05, WeatherCondition.CLOUDY, 20.5, 34.0, fastRoadLoop()),
            Track("ft_5", "Spa-Francorchamps Forest", "Spa", "BEL", TrackLayoutType.PERMANENT_ROAD, 44, 7.004, 106.5, 0.46, 0.32, 0.22, 1.08, 0.35, 0.88, 1.25, WeatherCondition.RAIN, 21.0, 30.0, forestLoop()),
            Track("ft_6", "Monza Temple of Speed", "Monza", "ITA", TrackLayoutType.PERMANENT_ROAD, 53, 5.793, 81.2, 0.56, 0.18, 0.26, 0.82, 0.30, 0.30, 0.95, WeatherCondition.CLEAR, 23.0, 35.0, templeLoop()),
            Track("ft_7", "Circuit of the Americas", "Austin", "USA", TrackLayoutType.PERMANENT_ROAD, 56, 5.513, 96.4, 0.34, 0.36, 0.30, 1.15, 0.42, 0.40, 1.15, WeatherCondition.CLEAR, 21.5, 45.0, techRoadLoop()),
            Track("ft_8", "Interlagos Autodromo", "Sao Paulo", "BRA", TrackLayoutType.PERMANENT_ROAD, 71, 4.309, 71.8, 0.34, 0.34, 0.32, 1.12, 0.38, 0.82, 1.35, WeatherCondition.DAMP, 19.8, 33.0, sambaLoop()),
        )

        return CustomSeriesPreset(
            id = "preset_formula",
            title = "Global Formula Championship",
            discipline = Discipline.FORMULA,
            description = "High-downforce open-wheel constructors battling aerodynamics, cost caps, and global street circuits.",
            rules = rules,
            teams = teams,
            drivers = drivers,
            calendar = tracks,
        )
    }

    private fun buildStockCarPreset(): CustomSeriesPreset {
        val base = StarterDatabase.createInitialLeague(SeriesPreset.AMERICAN_STOCK_CAR)
        val rules = LeagueSettings(
            leagueName = "American Stock Car Cup",
            discipline = Discipline.STOCK_CAR,
            costCapM = 45.0,
            pointsPreset = PointsPreset.STOCK_40,
            fastestLapBonus = false,
            sprintWeekends = false,
            bopEnabled = true,
            greenWhiteChecker = true,
            safetyCarFrequency = 1.7, // 85% sensitivity
            mechanicalFailureRate = 0.85,
            tireWearMultiplier = 1.25,
        )

        val customTopTeams = listOf(
            customTeam("s_hen", "Piedmont Motorsports", "PMR", "USA", "Bowtie", "#2563EB", "#FACC15", aero = 93, pu = 94, rel = 91, pit = 95, budget = 55.0, spend = 43.0, sponsor = 90, prestige = 96),
            customTeam("s_gib", "Appalachian Racing", "APR", "USA", "Apex-J", "#DC2626", "#111827", aero = 92, pu = 93, rel = 89, pit = 92, budget = 54.0, spend = 44.0, sponsor = 88, prestige = 94),
            customTeam("s_pen", "Keystone Speedworks", "KSW", "USA", "Blue Oval", "#EAB308", "#B91C1C", aero = 90, pu = 91, rel = 92, pit = 91, budget = 50.0, spend = 41.0, sponsor = 86, prestige = 91),
        )
        val replacementMap = mapOf(
            "sc_liberty" to "s_hen",
            "sc_piedmont" to "s_gib",
            "sc_blue_ridge" to "s_pen",
        )
        val mergedTeams = customTopTeams + base.teams.filterNot { it.id in replacementMap.keys }
        val mergedDrivers = base.drivers.map { d ->
            val mapped = replacementMap[d.teamId]
            if (mapped != null) d.copy(teamId = mapped) else d
        }

        return CustomSeriesPreset(
            id = "preset_stock_car",
            title = "American Stock Car Cup",
            discipline = Discipline.STOCK_CAR,
            description = "Pack drafting, BoP parity, and Green-White-Checker overtime across superspeedways (3 pasted teams + base grid).",
            rules = rules,
            teams = mergedTeams,
            drivers = mergedDrivers,
            calendar = base.calendar,
            isPartialPort = true,
        )
    }

    private fun customTeam(
        id: String,
        name: String,
        shortName: String,
        country: String,
        manufacturer: String,
        primaryHex: String,
        accentHex: String,
        aero: Int,
        pu: Int,
        rel: Int,
        pit: Int,
        budget: Double,
        spend: Double,
        sponsor: Int,
        prestige: Int,
    ) = Team(
        id = id,
        name = name,
        shortName = shortName,
        baseCountry = country,
        principalName = "$shortName Principal",
        engineSupplier = manufacturer,
        primaryColorHex = primaryHex,
        accentColorHex = accentHex,
        powerUnit = pu,
        aero = aero,
        chassis = ((aero + pu) / 2),
        reliability = rel,
        pitCrew = pit,
        budgetM = budget,
        spendingM = spend,
        prestige = prestige,
        sponsorSatisfaction = sponsor,
    )

    private fun customDriver(
        id: String,
        first: String,
        last: String,
        code: String,
        number: Int,
        nat: String,
        age: Int,
        teamId: String,
        speed: Int,
        consistency: Int,
        wetSkill: Int,
        aggression: Int,
        marketability: Int,
        morale: Int,
        salaryM: Double,
        years: Int,
    ) = Driver(
        id = id,
        firstName = first,
        lastName = last,
        code = code,
        number = number,
        nationality = nat,
        age = age,
        teamId = teamId,
        pace = speed,
        racecraft = ((speed + consistency) / 2),
        consistency = consistency,
        wetSkill = wetSkill,
        tireMgmt = (consistency - 2).coerceIn(70, 96),
        aggression = aggression,
        marketability = marketability,
        morale = morale,
        salaryM = salaryM,
        contractYears = years,
    )

    private fun streetLoop() = listOf(TrackPoint(0.18f, 0.62f), TrackPoint(0.48f, 0.74f), TrackPoint(0.78f, 0.66f), TrackPoint(0.86f, 0.44f), TrackPoint(0.68f, 0.28f), TrackPoint(0.50f, 0.20f), TrackPoint(0.28f, 0.28f), TrackPoint(0.14f, 0.44f))
    private fun figEightLoop() = listOf(TrackPoint(0.14f, 0.68f), TrackPoint(0.38f, 0.72f), TrackPoint(0.52f, 0.52f), TrackPoint(0.74f, 0.58f), TrackPoint(0.88f, 0.40f), TrackPoint(0.72f, 0.22f), TrackPoint(0.50f, 0.38f), TrackPoint(0.32f, 0.24f), TrackPoint(0.16f, 0.38f))
    private fun harborLoop() = listOf(TrackPoint(0.16f, 0.76f), TrackPoint(0.46f, 0.68f), TrackPoint(0.68f, 0.52f), TrackPoint(0.84f, 0.32f), TrackPoint(0.76f, 0.18f), TrackPoint(0.56f, 0.28f), TrackPoint(0.38f, 0.40f), TrackPoint(0.24f, 0.28f), TrackPoint(0.14f, 0.52f))
    private fun fastRoadLoop() = listOf(TrackPoint(0.18f, 0.72f), TrackPoint(0.44f, 0.76f), TrackPoint(0.66f, 0.60f), TrackPoint(0.86f, 0.54f), TrackPoint(0.80f, 0.26f), TrackPoint(0.56f, 0.22f), TrackPoint(0.34f, 0.18f), TrackPoint(0.24f, 0.38f), TrackPoint(0.14f, 0.52f))
    private fun forestLoop() = listOf(TrackPoint(0.14f, 0.74f), TrackPoint(0.28f, 0.80f), TrackPoint(0.56f, 0.62f), TrackPoint(0.84f, 0.50f), TrackPoint(0.86f, 0.26f), TrackPoint(0.64f, 0.16f), TrackPoint(0.42f, 0.34f), TrackPoint(0.24f, 0.26f), TrackPoint(0.12f, 0.52f))
    private fun templeLoop() = listOf(TrackPoint(0.14f, 0.68f), TrackPoint(0.66f, 0.68f), TrackPoint(0.86f, 0.62f), TrackPoint(0.82f, 0.34f), TrackPoint(0.58f, 0.22f), TrackPoint(0.24f, 0.24f), TrackPoint(0.12f, 0.44f))
    private fun techRoadLoop() = listOf(TrackPoint(0.14f, 0.76f), TrackPoint(0.50f, 0.70f), TrackPoint(0.84f, 0.52f), TrackPoint(0.80f, 0.26f), TrackPoint(0.56f, 0.36f), TrackPoint(0.38f, 0.20f), TrackPoint(0.18f, 0.44f))
    private fun sambaLoop() = listOf(TrackPoint(0.16f, 0.68f), TrackPoint(0.38f, 0.78f), TrackPoint(0.72f, 0.72f), TrackPoint(0.86f, 0.48f), TrackPoint(0.70f, 0.26f), TrackPoint(0.48f, 0.38f), TrackPoint(0.30f, 0.22f), TrackPoint(0.14f, 0.42f))
}
