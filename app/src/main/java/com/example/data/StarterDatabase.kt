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

object StarterDatabase {

    /**
     * Full rule templates for all four supported motorsport disciplines.
     */
    val ruleTemplates: Map<Discipline, LeagueSettings> = mapOf(
        Discipline.FORMULA to LeagueSettings(
            leagueName = "Global Formula Championship",
            discipline = Discipline.FORMULA,
            costCapM = 140.0,
            pointsPreset = PointsPreset.MODERN_25,
            fastestLapBonus = true,
            sprintWeekends = false,
            bopEnabled = false,
            greenWhiteChecker = false,
            safetyCarFrequency = 1.0,
            mechanicalFailureRate = 1.0,
            tireWearMultiplier = 1.05,
        ),
        Discipline.STOCK_CAR to LeagueSettings(
            leagueName = "American Stock Car Series",
            discipline = Discipline.STOCK_CAR,
            costCapM = 48.0,
            pointsPreset = PointsPreset.STOCK_40,
            fastestLapBonus = false,
            sprintWeekends = true,
            bopEnabled = true,
            greenWhiteChecker = true,
            safetyCarFrequency = 1.45,
            mechanicalFailureRate = 0.85,
            tireWearMultiplier = 1.25,
        ),
        Discipline.ENDURANCE to LeagueSettings(
            leagueName = "World Endurance Prototype Cup",
            discipline = Discipline.ENDURANCE,
            costCapM = 95.0,
            pointsPreset = PointsPreset.ENDURANCE_30,
            fastestLapBonus = true,
            sprintWeekends = false,
            bopEnabled = true,
            greenWhiteChecker = false,
            safetyCarFrequency = 1.1,
            mechanicalFailureRate = 0.72,
            tireWearMultiplier = 0.78,
            mandatoryTwoStop = true,
        ),
        Discipline.RALLY to LeagueSettings(
            leagueName = "International Gravel Rally Series",
            discipline = Discipline.RALLY,
            costCapM = 32.0,
            pointsPreset = PointsPreset.CLASSIC_10,
            fastestLapBonus = true,
            sprintWeekends = false,
            bopEnabled = false,
            greenWhiteChecker = false,
            safetyCarFrequency = 0.4,
            mechanicalFailureRate = 1.3,
            tireWearMultiplier = 0.90,
            strictPenalties = true,
        ),
        Discipline.MOTO_GP to MotoGpStarterData.ruleTemplate,
    )

    fun getRuleTemplate(discipline: Discipline): LeagueSettings =
        ruleTemplates[discipline] ?: ruleTemplates.getValue(Discipline.FORMULA)

    fun createInitialLeague(
        preset: SeriesPreset = SeriesPreset.GLOBAL_FORMULA,
        archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    ): LeagueState = when (preset) {
        SeriesPreset.GLOBAL_FORMULA -> createGlobalFormulaLeague(archetype)
        SeriesPreset.AMERICAN_STOCK_CAR -> createAmericanStockCarLeague(archetype)
        SeriesPreset.MOTO_GP -> MotoGpStarterData.createMotoGpLeague(archetype)
    }

    fun createGlobalFormulaLeague(
        archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    ): LeagueState {
        val baseRules = getRuleTemplate(Discipline.FORMULA).copy(archetype = archetype)
        val teams = createFormulaTeams()
        val drivers = createFormulaDrivers()
        val calendar = createFormulaCalendar()
        val regulations = createFormulaRegulations()
        val news = listOf(
            PaddockNewsItem(
                id = "news_gf_1",
                roundNumber = 0,
                season = 2026,
                category = "TECHNICAL",
                title = "2026 Cost Cap Fixed at $140.0M",
                body = "The Technical Directive locks constructor R&D budgets before lights out in Bahrain Harbor. Three midfield teams are lobbying for aero freedom.",
                highlightColor = "CYAN",
            ),
            PaddockNewsItem(
                id = "news_gf_2",
                roundNumber = 0,
                season = 2026,
                category = "GOVERNANCE",
                title = "${archetype.label} Mandate Active",
                body = archetype.tagline + ". TV rights valued at $320.0M across 12 iconic global Grands Prix.",
                highlightColor = "AMBER",
            ),
            PaddockNewsItem(
                id = "news_gf_3",
                roundNumber = 0,
                season = 2026,
                category = "PADDOCK",
                title = "Title Fight Wide Open",
                body = "Pre-season telemetry puts Valkyrie Works, Scuderia Corsica, and Nordvik Motorsport within two tenths across high-speed sectors.",
                highlightColor = "GREEN",
            ),
        )

        return LeagueState(
            schemaVersion = 2,
            season = 2026,
            currentRoundIndex = 0,
            seasonComplete = false,
            discipline = Discipline.FORMULA,
            archetype = archetype,
            fanInterest = (84 + archetype.fanBonus).coerceIn(40, 100),
            manufacturerSupport = (80 + archetype.oemBonus).coerceIn(40, 100),
            tvRevenueM = 320.0,
            activeCrisis = CrisisEvent(
                id = "crisis_gf_porpoise",
                title = "Active Aero Deflection Dispute",
                summary = "Three rival principals protested rear wing flex measured in pre-season testing. Use Regulations or Stewards to steer OEM trust.",
                severity = IncidentSeverity.MODERATE,
                fanImpact = 2,
                oemImpact = -4,
            ),
            settings = baseRules,
            teams = teams,
            drivers = drivers,
            calendar = calendar,
            regulations = regulations,
            newsFeed = news,
            lastSavedTimestamp = System.currentTimeMillis(),
            commissionerReputation = (80 + archetype.techBonus / 2).coerceIn(50, 99),
        )
    }

    fun createAmericanStockCarLeague(
        archetype: CommissionerArchetype = CommissionerArchetype.ENTERTAINMENT_MOGUL,
    ): LeagueState {
        val baseRules = getRuleTemplate(Discipline.STOCK_CAR).copy(archetype = archetype)
        val teams = createStockCarTeams()
        val drivers = createStockCarDrivers()
        val calendar = createStockCarCalendar()
        val regulations = createStockCarRegulations()
        val news = listOf(
            PaddockNewsItem(
                id = "news_sc_1",
                roundNumber = 0,
                season = 2026,
                category = "OVAL WIRE",
                title = "Green-White-Checker Overtime Confirmed",
                body = "Every superspeedway and short-track classic can push into overtime drama if a late caution flies within the closing laps.",
                highlightColor = "AMBER",
            ),
            PaddockNewsItem(
                id = "news_sc_2",
                roundNumber = 0,
                season = 2026,
                category = "OEM ALLIANCE",
                title = "BoP Parity Window Active",
                body = "Balance of Performance restricts aero outlier swings across Crest V8, Heartland Motors, and Pacific Works entries under the $48.0M cap.",
                highlightColor = "CYAN",
            ),
            PaddockNewsItem(
                id = "news_sc_3",
                roundNumber = 0,
                season = 2026,
                category = "TV DEAL",
                title = "Prime-Time Broadcast Surge",
                body = "American Stock Car Series enters 2026 with $265.0M in broadcast commitments anchored by Daytona, Bristol, and the Charlotte night classic.",
                highlightColor = "GREEN",
            ),
        )

        return LeagueState(
            schemaVersion = 2,
            season = 2026,
            currentRoundIndex = 0,
            seasonComplete = false,
            discipline = Discipline.STOCK_CAR,
            archetype = archetype,
            fanInterest = (88 + archetype.fanBonus).coerceIn(40, 100),
            manufacturerSupport = (82 + archetype.oemBonus).coerceIn(40, 100),
            tvRevenueM = 265.0,
            activeCrisis = CrisisEvent(
                id = "crisis_sc_pack",
                title = "Superspeedway Pack-Racing Aero Protest",
                summary = "Drivers urge less side-force instability on the high banks while sponsors crave three-wide photo finishes.",
                severity = IncidentSeverity.MODERATE,
                fanImpact = 4,
                oemImpact = -3,
            ),
            settings = baseRules,
            teams = teams,
            drivers = drivers,
            calendar = calendar,
            regulations = regulations,
            newsFeed = news,
            lastSavedTimestamp = System.currentTimeMillis(),
            commissionerReputation = (81 + archetype.fanBonus / 3).coerceIn(50, 99),
        )
    }

    private fun createFormulaTeams(): List<Team> = listOf(
        Team("valkyrie", "Valkyrie Works GP", "VAL", "GBR", "H. Aldridge", "Valkyrie Hybrid", "#00D2BE", "#00E5FF", 92, 93, 91, 90, 91, 139.0, 136.5, championships = 6, prestige = 96, sponsorSatisfaction = 88),
        Team("corsica", "Scuderia Corsica", "COR", "ITA", "M. Bellini", "Corsica V6T", "#FF2E4C", "#FF6B81", 94, 89, 90, 84, 83, 138.0, 138.8, championships = 9, prestige = 98, sponsorSatisfaction = 91),
        Team("nordvik", "Nordvik Motorsport", "NRD", "AUT", "K. Lindholm", "Nordvik Aero", "#3B82F6", "#60A5FA", 90, 95, 92, 88, 95, 137.0, 134.0, championships = 4, prestige = 93, sponsorSatisfaction = 87),
        Team("papaya", "Sterling Apex", "STX", "GBR", "T. Sterling", "Valkyrie Hybrid", "#F97316", "#FDBA74", 90, 91, 89, 89, 88, 136.0, 132.5, championships = 3, prestige = 89, sponsorSatisfaction = 84),
        Team("aurelia", "Aurelia Racing", "AUR", "FRA", "C. Delacroix", "Corsica V6T", "#10B981", "#6EE7B7", 86, 87, 85, 86, 82, 131.0, 128.0, championships = 1, prestige = 80, sponsorSatisfaction = 78),
        Team("kuro", "Kuro Velocity", "KUR", "JPN", "R. Takahashi", "Kuro E-Drive", "#A855F7", "#D8B4FE", 88, 84, 84, 87, 84, 129.0, 124.5, prestige = 77, sponsorSatisfaction = 82),
        Team("bavaria", "Rhein Dynamics", "RHN", "DEU", "J. Weber", "Valkyrie Hybrid", "#EAB308", "#FDE047", 85, 82, 83, 85, 80, 122.0, 119.0, prestige = 72, sponsorSatisfaction = 76),
        Team("solaris", "Solaris GP", "SOL", "ESP", "D. Morales", "Corsica V6T", "#EC4899", "#F9A8D4", 83, 81, 80, 82, 79, 118.0, 114.0, prestige = 68, sponsorSatisfaction = 74),
        Team("atlas", "Atlas Foundry", "ATL", "USA", "G. Mercer", "Nordvik Aero", "#94A3B8", "#E2E8F0", 82, 78, 79, 78, 76, 112.0, 109.5, prestige = 64, sponsorSatisfaction = 72),
        Team("southern", "Southern Cross F1", "SCF", "AUS", "L. Brennan", "Kuro E-Drive", "#22D3EE", "#A5F3FC", 80, 77, 78, 79, 75, 108.0, 105.0, prestige = 61, sponsorSatisfaction = 70),
    )

    private fun createFormulaDrivers(): List<Driver> = listOf(
        Driver("d_harvey", "Marcus", "Harvey", "HRV", 1, "GBR", 28, "valkyrie", 94, 92, 91, 90, 90, 74, 94, 86, 22.0, 2, careerWins = 24, careerTitles = 2),
        Driver("d_keller", "Lukas", "Keller", "KEL", 12, "DEU", 24, "valkyrie", 89, 86, 86, 85, 84, 72, 79, 82, 9.5, 2, careerWins = 4),
        Driver("d_moretti", "Luca", "Moretti", "MOR", 16, "ITA", 26, "corsica", 95, 90, 86, 88, 84, 84, 96, 84, 24.0, 3, careerWins = 14, careerTitles = 1),
        Driver("d_alvarez", "Mateo", "Alvarez", "ALV", 55, "ESP", 29, "corsica", 88, 89, 92, 84, 89, 68, 83, 79, 13.5, 1, careerWins = 7),
        Driver("d_bergen", "Henrik", "Bergen", "BRG", 33, "NOR", 27, "nordvik", 96, 94, 93, 95, 88, 86, 92, 90, 28.0, 3, careerWins = 38, careerTitles = 3),
        Driver("d_novak", "Tomas", "Novak", "NOV", 19, "CZE", 25, "nordvik", 85, 84, 85, 80, 86, 66, 70, 75, 7.5, 1, careerWins = 1),
        Driver("d_wright", "Callum", "Wright", "WRT", 4, "GBR", 25, "papaya", 92, 89, 88, 89, 85, 76, 91, 87, 16.0, 3, careerWins = 9),
        Driver("d_sato", "Kenji", "Sato", "SAT", 22, "JPN", 23, "papaya", 88, 87, 87, 84, 83, 73, 86, 84, 8.0, 2, careerWins = 2),
        Driver("d_laurent", "Antoine", "Laurent", "LAU", 10, "FRA", 28, "aurelia", 87, 88, 86, 85, 83, 78, 80, 78, 10.0, 2, careerWins = 3),
        Driver("d_voss", "Elena", "Voss", "VOS", 7, "NLD", 24, "aurelia", 86, 85, 84, 88, 85, 70, 85, 81, 6.5, 2, careerWins = 1),
        Driver("d_tanaka", "Daichi", "Tanaka", "TAN", 27, "JPN", 27, "kuro", 85, 86, 84, 86, 82, 82, 78, 79, 8.5, 2),
        Driver("d_ferreira", "Rafael", "Ferreira", "FER", 14, "BRA", 22, "kuro", 84, 83, 81, 83, 80, 79, 81, 83, 5.2, 2),
        Driver("d_schmidt", "Jonas", "Schmidt", "SCH", 20, "DEU", 30, "bavaria", 83, 85, 88, 82, 87, 65, 71, 77, 7.0, 1),
        Driver("d_lind", "Emil", "Lind", "LND", 24, "SWE", 23, "bavaria", 82, 81, 80, 84, 81, 74, 73, 80, 4.0, 2),
        Driver("d_costa", "Diego", "Costa", "CST", 18, "ESP", 26, "solaris", 82, 80, 79, 81, 79, 80, 74, 74, 6.0, 1),
        Driver("d_dubois", "Claire", "Dubois", "DUB", 31, "FRA", 25, "solaris", 81, 82, 83, 79, 82, 68, 77, 76, 4.5, 2),
        Driver("d_brooks", "Nolan", "Brooks", "BRK", 8, "USA", 29, "atlas", 80, 82, 79, 77, 80, 77, 82, 75, 5.5, 1),
        Driver("d_park", "Min-Jun", "Park", "PRK", 21, "KOR", 22, "atlas", 79, 78, 78, 82, 77, 75, 76, 82, 3.2, 2),
        Driver("d_harper", "Liam", "Harper", "HPR", 6, "AUS", 26, "southern", 81, 79, 78, 80, 78, 72, 79, 78, 4.8, 2),
        Driver("d_silva", "Thiago", "Silva", "SLV", 99, "BRA", 21, "southern", 78, 76, 74, 79, 76, 85, 80, 81, 2.8, 1),
        // Free Agents
        Driver("d_reynolds", "Oliver", "Reynolds", "RYN", 44, "GBR", 32, null, 87, 89, 88, 91, 90, 66, 95, 72, 9.0, 0, careerWins = 11),
        Driver("d_kessler", "Sofia", "Kessler", "KSL", 5, "AUT", 23, null, 83, 81, 82, 84, 83, 71, 77, 78, 3.8, 0),
        Driver("d_diallo", "Malik", "Diallo", "DIA", 77, "FRA", 20, null, 80, 77, 75, 79, 76, 84, 74, 85, 2.2, 0),
        Driver("d_chen", "Wei", "Chen", "CHN", 88, "CHN", 24, null, 79, 78, 80, 75, 81, 69, 83, 76, 2.6, 0),
        Driver("d_ortiz", "Camila", "Ortiz", "ORT", 15, "MEX", 22, null, 81, 80, 78, 78, 79, 77, 84, 82, 2.9, 0),
        Driver("d_okafor", "Chidi", "Okafor", "OKF", 29, "NGA", 21, null, 78, 79, 77, 80, 78, 73, 75, 83, 2.0, 0),
    )

    private fun createFormulaCalendar(): List<Track> = listOf(
        Track("bahrain", "Bahrain Harbor GP", "Sakhir", "BHR", TrackLayoutType.PERMANENT_ROAD, 57, 5.412, 91.4, 0.42, 0.28, 0.30, 1.25, 0.35, 0.08, 0.9, WeatherCondition.CLEAR, 21.5, 52.0,
            listOf(TrackPoint(0.16f, 0.72f), TrackPoint(0.76f, 0.72f), TrackPoint(0.84f, 0.56f), TrackPoint(0.64f, 0.48f), TrackPoint(0.66f, 0.32f), TrackPoint(0.82f, 0.24f), TrackPoint(0.56f, 0.16f), TrackPoint(0.36f, 0.26f), TrackPoint(0.42f, 0.44f), TrackPoint(0.24f, 0.48f), TrackPoint(0.12f, 0.58f))),
        Track("jeddah", "Red Sea Corniche GP", "Jeddah", "SAU", TrackLayoutType.STREET, 50, 6.174, 88.2, 0.45, 0.34, 0.21, 0.85, 0.48, 0.05, 1.65, WeatherCondition.CLEAR, 19.5, 58.0,
            listOf(TrackPoint(0.12f, 0.80f), TrackPoint(0.22f, 0.62f), TrackPoint(0.34f, 0.55f), TrackPoint(0.48f, 0.42f), TrackPoint(0.60f, 0.36f), TrackPoint(0.78f, 0.22f), TrackPoint(0.88f, 0.20f), TrackPoint(0.82f, 0.35f), TrackPoint(0.62f, 0.48f), TrackPoint(0.42f, 0.62f), TrackPoint(0.22f, 0.78f))),
        Track("melbourne", "Southern Park GP", "Melbourne", "AUS", TrackLayoutType.STREET, 58, 5.278, 79.8, 0.34, 0.35, 0.31, 0.95, 0.52, 0.28, 1.35, WeatherCondition.CLOUDY, 19.0, 34.0,
            listOf(TrackPoint(0.18f, 0.62f), TrackPoint(0.48f, 0.74f), TrackPoint(0.78f, 0.66f), TrackPoint(0.86f, 0.44f), TrackPoint(0.68f, 0.28f), TrackPoint(0.50f, 0.20f), TrackPoint(0.28f, 0.28f), TrackPoint(0.14f, 0.44f))),
        Track("suzuka", "Fuji Crest GP", "Suzuka", "JPN", TrackLayoutType.PERMANENT_ROAD, 53, 5.807, 90.1, 0.30, 0.44, 0.26, 1.18, 0.62, 0.36, 1.0, WeatherCondition.DAMP, 22.0, 30.0,
            listOf(TrackPoint(0.14f, 0.68f), TrackPoint(0.38f, 0.72f), TrackPoint(0.52f, 0.52f), TrackPoint(0.74f, 0.58f), TrackPoint(0.88f, 0.40f), TrackPoint(0.72f, 0.22f), TrackPoint(0.50f, 0.38f), TrackPoint(0.32f, 0.24f), TrackPoint(0.16f, 0.38f))),
        Track("monaco", "Principality GP", "Monte Carlo", "MCO", TrackLayoutType.STREET, 78, 3.337, 73.2, 0.14, 0.42, 0.44, 0.72, 0.90, 0.22, 1.55, WeatherCondition.CLEAR, 24.0, 18.0,
            listOf(TrackPoint(0.16f, 0.76f), TrackPoint(0.46f, 0.68f), TrackPoint(0.68f, 0.52f), TrackPoint(0.84f, 0.32f), TrackPoint(0.76f, 0.18f), TrackPoint(0.56f, 0.28f), TrackPoint(0.38f, 0.40f), TrackPoint(0.24f, 0.28f), TrackPoint(0.14f, 0.52f))),
        Track("montreal", "St. Lawrence GP", "Montreal", "CAN", TrackLayoutType.STREET, 70, 4.361, 73.6, 0.44, 0.22, 0.34, 0.92, 0.40, 0.34, 1.45, WeatherCondition.CLOUDY, 18.0, 26.0,
            listOf(TrackPoint(0.10f, 0.50f), TrackPoint(0.32f, 0.34f), TrackPoint(0.58f, 0.26f), TrackPoint(0.84f, 0.32f), TrackPoint(0.90f, 0.50f), TrackPoint(0.70f, 0.64f), TrackPoint(0.44f, 0.68f), TrackPoint(0.18f, 0.64f))),
        Track("silverstone", "Albion Classic GP", "Silverstone", "GBR", TrackLayoutType.PERMANENT_ROAD, 52, 5.891, 87.9, 0.33, 0.43, 0.24, 1.22, 0.42, 0.42, 1.05, WeatherCondition.CLOUDY, 20.5, 29.0,
            listOf(TrackPoint(0.18f, 0.72f), TrackPoint(0.44f, 0.76f), TrackPoint(0.66f, 0.60f), TrackPoint(0.86f, 0.54f), TrackPoint(0.80f, 0.26f), TrackPoint(0.56f, 0.22f), TrackPoint(0.34f, 0.18f), TrackPoint(0.24f, 0.38f), TrackPoint(0.14f, 0.52f))),
        Track("spa", "Ardennes Forest GP", "Spa", "BEL", TrackLayoutType.PERMANENT_ROAD, 44, 7.004, 106.5, 0.46, 0.32, 0.22, 1.08, 0.32, 0.52, 1.25, WeatherCondition.RAIN, 21.0, 24.0,
            listOf(TrackPoint(0.14f, 0.74f), TrackPoint(0.28f, 0.80f), TrackPoint(0.56f, 0.62f), TrackPoint(0.84f, 0.50f), TrackPoint(0.86f, 0.26f), TrackPoint(0.64f, 0.16f), TrackPoint(0.42f, 0.34f), TrackPoint(0.24f, 0.26f), TrackPoint(0.12f, 0.52f))),
        Track("monza", "Lombardy Temple GP", "Monza", "ITA", TrackLayoutType.PERMANENT_ROAD, 53, 5.793, 81.2, 0.56, 0.18, 0.26, 0.82, 0.26, 0.18, 0.95, WeatherCondition.CLEAR, 23.0, 25.0,
            listOf(TrackPoint(0.14f, 0.68f), TrackPoint(0.66f, 0.68f), TrackPoint(0.86f, 0.62f), TrackPoint(0.82f, 0.34f), TrackPoint(0.58f, 0.22f), TrackPoint(0.24f, 0.24f), TrackPoint(0.12f, 0.44f))),
        Track("singapore", "Marina Night GP", "Singapore", "SGP", TrackLayoutType.STREET, 62, 4.940, 93.4, 0.24, 0.38, 0.38, 1.15, 0.72, 0.40, 1.75, WeatherCondition.DAMP, 26.0, 48.0,
            listOf(TrackPoint(0.16f, 0.72f), TrackPoint(0.42f, 0.78f), TrackPoint(0.76f, 0.70f), TrackPoint(0.86f, 0.48f), TrackPoint(0.74f, 0.24f), TrackPoint(0.54f, 0.34f), TrackPoint(0.38f, 0.22f), TrackPoint(0.20f, 0.34f), TrackPoint(0.16f, 0.54f))),
        Track("interlagos", "Sao Paulo Ridge GP", "Interlagos", "BRA", TrackLayoutType.PERMANENT_ROAD, 71, 4.309, 71.8, 0.34, 0.34, 0.32, 1.12, 0.38, 0.44, 1.35, WeatherCondition.RAIN, 19.8, 27.0,
            listOf(TrackPoint(0.16f, 0.68f), TrackPoint(0.38f, 0.78f), TrackPoint(0.72f, 0.72f), TrackPoint(0.86f, 0.48f), TrackPoint(0.70f, 0.26f), TrackPoint(0.48f, 0.38f), TrackPoint(0.30f, 0.22f), TrackPoint(0.14f, 0.42f))),
        Track("abudhabi", "Yas Twilight Finale", "Abu Dhabi", "ARE", TrackLayoutType.PERMANENT_ROAD, 58, 5.281, 85.1, 0.38, 0.32, 0.30, 0.98, 0.45, 0.04, 0.95, WeatherCondition.CLEAR, 20.5, 62.0,
            listOf(TrackPoint(0.14f, 0.70f), TrackPoint(0.46f, 0.74f), TrackPoint(0.82f, 0.68f), TrackPoint(0.86f, 0.42f), TrackPoint(0.68f, 0.22f), TrackPoint(0.50f, 0.30f), TrackPoint(0.32f, 0.24f), TrackPoint(0.16f, 0.46f))),
    )

    private fun createFormulaRegulations(): List<RegulationProposal> = listOf(
        RegulationProposal("reg_cost_cap_cut", "TD-26-04", "Lower Cost Cap to $125M", "Tightens constructor spending limit by $15M to compress field spread and protect smaller outfits.", RegulationEffectType.COST_CAP_DOWN, "Cost cap -$15M, parity improves", 6, 4),
        RegulationProposal("reg_two_stop", "SR-26-11", "Mandatory Two-Stop Rule", "Forces every car to use three distinct tire sets during dry Grands Prix, creating undercut strategy chaos.", RegulationEffectType.MANDATORY_TWO_STOP, "Minimum 2 pit stops in dry races", 5, 5),
        RegulationProposal("reg_double_finale", "CR-26-09", "Double Points Finale", "Awards 2x championship points in the final round to keep the title fight alive until twilight.", RegulationEffectType.DOUBLE_POINTS_FINALE, "Final round scores 2x points", 4, 6),
        RegulationProposal("reg_aero_freeze", "TD-26-15", "Mid-Season Aero Freeze", "Halts wind-tunnel aerodynamic upgrades for the remainder of the season to cut development escalation.", RegulationEffectType.AERO_FREEZE, "Locks Aero ratings during off-season", 5, 5),
    )

    // -------------------------------------------------------------------------
    // AMERICAN STOCK CAR SERIES PRESET (10 Teams, 20 Drivers, 12 Iconic Tracks)
    // -------------------------------------------------------------------------

    private fun createStockCarTeams(): List<Team> = listOf(
        Team("sc_liberty", "Liberty Motorsports", "LIB", "USA", "R. Dawson", "Crest V8", "#FACC15", "#FEF08A", 92, 88, 91, 90, 94, 48.0, 46.8, championships = 7, prestige = 96, sponsorSatisfaction = 91),
        Team("sc_piedmont", "Piedmont Racing Co.", "PIE", "USA", "B. Galloway", "Heartland V8", "#FF2E4C", "#FDA4AF", 93, 87, 90, 88, 92, 47.0, 48.4, championships = 5, prestige = 93, sponsorSatisfaction = 89),
        Team("sc_blue_ridge", "Blue Ridge Garage", "BRG", "USA", "T. Holloway", "Pacific Works", "#00E5FF", "#A5F3FC", 90, 90, 89, 89, 91, 46.5, 45.2, championships = 3, prestige = 90, sponsorSatisfaction = 85),
        Team("sc_ironhorse", "Ironhorse Autosport", "IRN", "USA", "C. Mercer", "Heartland V8", "#F97316", "#FDBA74", 89, 86, 88, 86, 89, 44.0, 43.1, championships = 2, prestige = 86, sponsorSatisfaction = 84),
        Team("sc_magnolia", "Magnolia Speedworks", "MAG", "USA", "S. Landry", "Crest V8", "#10B981", "#6EE7B7", 87, 85, 86, 87, 87, 42.5, 41.0, championships = 1, prestige = 82, sponsorSatisfaction = 80),
        Team("sc_heartland", "Heartland Factory", "HRT", "USA", "D. Pruitt", "Heartland V8", "#3B82F6", "#93C5FD", 88, 84, 85, 84, 85, 41.0, 40.2, prestige = 79, sponsorSatisfaction = 78),
        Team("sc_redwood", "Redwood Trackhouse", "RDW", "USA", "M. Callahan", "Crest V8", "#A855F7", "#D8B4FE", 85, 86, 84, 85, 84, 39.5, 38.4, prestige = 76, sponsorSatisfaction = 83),
        Team("sc_lone_star", "Lone Star Foundry", "LSR", "USA", "J. Travis", "Pacific Works", "#EC4899", "#F9A8D4", 84, 83, 83, 82, 82, 37.0, 35.8, prestige = 72, sponsorSatisfaction = 75),
        Team("sc_summit", "Summit Ridge Crew", "SUM", "USA", "K. Boone", "Heartland V8", "#94A3B8", "#E2E8F0", 81, 80, 81, 80, 79, 34.5, 33.0, prestige = 68, sponsorSatisfaction = 72),
        Team("sc_cascade", "Cascade Stock GP", "CAS", "USA", "E. Vance", "Pacific Works", "#22D3EE", "#67E8F9", 80, 79, 80, 79, 77, 32.0, 31.4, prestige = 64, sponsorSatisfaction = 70),
    )

    private fun createStockCarDrivers(): List<Driver> = listOf(
        Driver("sd_kyle", "Wyatt", "Harlan", "HRL", 5, "USA", 29, "sc_liberty", 95, 93, 91, 82, 89, 88, 93, 88, 12.5, 3, careerWins = 26, careerTitles = 2),
        Driver("sd_chase", "Colt", "Bramwell", "BRM", 9, "USA", 27, "sc_liberty", 91, 90, 92, 88, 90, 76, 95, 86, 10.8, 2, careerWins = 17, careerTitles = 1),
        Driver("sd_boone", "Jaxon", "Boone", "BNE", 11, "USA", 33, "sc_piedmont", 93, 92, 90, 79, 91, 86, 89, 82, 11.2, 2, careerWins = 34, careerTitles = 1),
        Driver("sd_calhoun", "Ty", "Calhoun", "CLH", 20, "USA", 26, "sc_piedmont", 90, 88, 86, 84, 85, 83, 84, 83, 8.6, 3, careerWins = 9),
        Driver("sd_reagan", "Hunter", "Reagan", "RGN", 22, "USA", 30, "sc_blue_ridge", 92, 91, 89, 80, 88, 84, 88, 85, 9.8, 2, careerWins = 21, careerTitles = 2),
        Driver("sd_tate", "Austin", "Tate", "TAT", 12, "USA", 25, "sc_blue_ridge", 89, 87, 88, 81, 86, 78, 82, 84, 7.2, 2, careerWins = 6),
        Driver("sd_maddox", "Cole", "Maddox", "MDX", 1, "USA", 28, "sc_ironhorse", 88, 89, 84, 78, 84, 93, 87, 80, 7.9, 2, careerWins = 8),
        Driver("sd_kessler", "Mason", "Hayes", "HYS", 24, "USA", 24, "sc_ironhorse", 87, 86, 87, 83, 85, 75, 81, 82, 6.4, 2, careerWins = 4),
        Driver("sd_cruz", "Mateo", "Reyes", "RYS", 99, "MEX", 27, "sc_magnolia", 86, 88, 83, 89, 84, 87, 92, 86, 6.8, 2, careerWins = 5),
        Driver("sd_miller", "Logan", "Miller", "MLR", 8, "USA", 26, "sc_magnolia", 85, 84, 85, 77, 83, 79, 80, 79, 5.9, 1, careerWins = 3),
        Driver("sd_benson", "Garrett", "Benson", "BNS", 17, "USA", 31, "sc_heartland", 86, 85, 88, 80, 87, 74, 78, 77, 6.5, 2, careerWins = 7),
        Driver("sd_cole", "Savannah", "Cole", "CLE", 48, "USA", 23, "sc_heartland", 84, 83, 84, 82, 82, 80, 88, 84, 5.1, 3, careerWins = 2),
        Driver("sd_barnes", "Noah", "Barnes", "BRN", 45, "USA", 25, "sc_redwood", 85, 84, 82, 84, 81, 82, 79, 81, 5.4, 2, careerWins = 2),
        Driver("sd_vance", "Luke", "Sterling", "STL", 6, "USA", 34, "sc_redwood", 83, 86, 87, 78, 88, 73, 86, 78, 6.0, 1, careerWins = 12),
        Driver("sd_parker", "Eli", "Parker", "PKR", 23, "USA", 24, "sc_lone_star", 83, 82, 80, 76, 80, 85, 84, 80, 4.9, 2, careerWins = 1),
        Driver("sd_grant", "Carter", "Grant", "GRN", 3, "USA", 28, "sc_lone_star", 82, 83, 81, 75, 82, 89, 85, 76, 4.6, 1, careerWins = 2),
        Driver("sd_foster", "Dalton", "Foster", "FST", 43, "USA", 25, "sc_summit", 81, 80, 82, 79, 81, 74, 74, 76, 3.8, 2),
        Driver("sd_dunn", "Beau", "Dunn", "DNN", 38, "USA", 27, "sc_summit", 80, 81, 79, 77, 79, 82, 72, 75, 3.5, 1),
        Driver("sd_walker", "Trey", "Walker", "WLK", 7, "CAN", 23, "sc_cascade", 81, 79, 78, 86, 78, 81, 77, 81, 3.4, 2),
        Driver("sd_chen", "Jordan", "Lin", "LIN", 77, "USA", 22, "sc_cascade", 79, 78, 79, 83, 77, 76, 79, 82, 3.0, 1),
        // Free Agents
        Driver("sd_fa_holt", "Rusty", "Holt", "HLT", 88, "USA", 35, null, 85, 88, 86, 75, 89, 84, 94, 73, 5.5, 0, careerWins = 19, careerTitles = 1),
        Driver("sd_fa_bates", "Chloe", "Bates", "BTS", 14, "USA", 23, null, 82, 81, 82, 85, 80, 77, 86, 80, 3.2, 0),
        Driver("sd_fa_nash", "Bo", "Nash", "NSH", 41, "USA", 26, null, 80, 82, 78, 74, 79, 90, 75, 76, 2.9, 0),
        Driver("sd_fa_cruz", "Rafael", "Vega", "VGA", 91, "BRA", 24, null, 81, 80, 79, 88, 79, 79, 78, 82, 2.7, 0),
    )

    private fun ovalPoints(): List<TrackPoint> = listOf(
        TrackPoint(0.24f, 0.24f), TrackPoint(0.76f, 0.24f), TrackPoint(0.90f, 0.50f),
        TrackPoint(0.76f, 0.76f), TrackPoint(0.24f, 0.76f), TrackPoint(0.10f, 0.50f),
    )

    private fun triOvalPoints(): List<TrackPoint> = listOf(
        TrackPoint(0.24f, 0.22f), TrackPoint(0.76f, 0.22f), TrackPoint(0.90f, 0.48f),
        TrackPoint(0.74f, 0.74f), TrackPoint(0.50f, 0.62f), TrackPoint(0.26f, 0.74f),
        TrackPoint(0.10f, 0.48f),
    )

    private fun createStockCarCalendar(): List<Track> = listOf(
        Track("daytona", "Atlantic Beach 500", "Daytona", "USA", TrackLayoutType.OVAL, 60, 4.023, 47.4, 0.54, 0.30, 0.16, 0.85, 0.18, 0.22, 1.75, WeatherCondition.CLEAR, 22.0, 20.0, triOvalPoints()),
        Track("atlanta", "Peach State Oval", "Atlanta", "USA", TrackLayoutType.OVAL, 55, 2.478, 31.8, 0.48, 0.30, 0.22, 1.12, 0.22, 0.18, 1.45, WeatherCondition.CLEAR, 21.0, 14.0, ovalPoints()),
        Track("cota_sc", "Austin Ridge Road", "Austin", "USA", TrackLayoutType.PERMANENT_ROAD, 42, 5.513, 129.0, 0.30, 0.36, 0.34, 1.18, 0.46, 0.20, 1.10, WeatherCondition.CLEAR, 26.0, 16.0,
            listOf(TrackPoint(0.14f, 0.76f), TrackPoint(0.50f, 0.70f), TrackPoint(0.84f, 0.52f), TrackPoint(0.80f, 0.26f), TrackPoint(0.56f, 0.36f), TrackPoint(0.38f, 0.20f), TrackPoint(0.18f, 0.44f))),
        Track("bristol", "Thunder Bowl 500", "Bristol", "USA", TrackLayoutType.OVAL, 65, 0.858, 16.4, 0.24, 0.26, 0.50, 1.38, 0.55, 0.24, 1.90, WeatherCondition.CLOUDY, 18.0, 15.0, ovalPoints()),
        Track("martinsville", "Paperclip Short Track", "Martinsville", "USA", TrackLayoutType.OVAL, 62, 0.847, 19.6, 0.20, 0.24, 0.56, 1.24, 0.62, 0.18, 1.65, WeatherCondition.CLEAR, 18.5, 11.0, ovalPoints()),
        Track("talladega", "Alabama Superspeedway", "Talladega", "USA", TrackLayoutType.OVAL, 58, 4.281, 50.8, 0.56, 0.28, 0.16, 0.82, 0.15, 0.26, 1.85, WeatherCondition.CLOUDY, 23.0, 19.0, triOvalPoints()),
        Track("darlington", "Lady in Black Oval", "Darlington", "USA", TrackLayoutType.OVAL, 56, 2.198, 29.4, 0.30, 0.34, 0.36, 1.48, 0.48, 0.18, 1.35, WeatherCondition.CLEAR, 20.5, 13.0,
            listOf(TrackPoint(0.22f, 0.26f), TrackPoint(0.76f, 0.22f), TrackPoint(0.88f, 0.52f), TrackPoint(0.76f, 0.78f), TrackPoint(0.22f, 0.70f), TrackPoint(0.12f, 0.48f))),
        Track("charlotte", "Queen City Night 600", "Charlotte", "USA", TrackLayoutType.OVAL, 64, 2.414, 30.2, 0.40, 0.34, 0.26, 1.15, 0.34, 0.22, 1.30, WeatherCondition.CLEAR, 21.5, 18.0, triOvalPoints()),
        Track("chicago_st", "Lakefront Street 100", "Chicago", "USA", TrackLayoutType.STREET, 46, 3.541, 88.4, 0.26, 0.36, 0.38, 1.04, 0.68, 0.38, 1.70, WeatherCondition.DAMP, 24.0, 22.0,
            listOf(TrackPoint(0.16f, 0.78f), TrackPoint(0.56f, 0.76f), TrackPoint(0.82f, 0.60f), TrackPoint(0.82f, 0.24f), TrackPoint(0.46f, 0.22f), TrackPoint(0.24f, 0.42f), TrackPoint(0.14f, 0.58f))),
        Track("watkins", "Finger Lakes Classic", "Watkins Glen", "USA", TrackLayoutType.PERMANENT_ROAD, 44, 3.943, 71.5, 0.36, 0.34, 0.30, 1.08, 0.42, 0.30, 1.15, WeatherCondition.CLOUDY, 22.0, 13.0,
            listOf(TrackPoint(0.16f, 0.68f), TrackPoint(0.44f, 0.74f), TrackPoint(0.82f, 0.62f), TrackPoint(0.86f, 0.34f), TrackPoint(0.62f, 0.22f), TrackPoint(0.38f, 0.38f), TrackPoint(0.18f, 0.42f))),
        Track("indy_sc", "Brickyard 400", "Indianapolis", "USA", TrackLayoutType.OVAL, 58, 4.023, 49.5, 0.48, 0.28, 0.24, 1.05, 0.58, 0.20, 1.25, WeatherCondition.CLEAR, 22.5, 24.0, ovalPoints()),
        Track("phoenix", "Desert Cup Finale", "Phoenix", "USA", TrackLayoutType.OVAL, 60, 1.609, 26.8, 0.32, 0.32, 0.36, 1.14, 0.40, 0.05, 1.20, WeatherCondition.CLEAR, 20.0, 21.0, triOvalPoints()),
    )

    private fun createStockCarRegulations(): List<RegulationProposal> = listOf(
        RegulationProposal("sc_reg_gwc", "SC-26-03", "Expand Cost Cap to $63M", "Raises chassis & engine budget ceiling for midfield teams chasing factory OEMs.", RegulationEffectType.COST_CAP_UP, "Cost cap +$15M across grid", 7, 3),
        RegulationProposal("sc_reg_soft", "SC-26-07", "High-Grip Short-Track Spec", "Softens compound construction to increase wear and multi-groove passing.", RegulationEffectType.HIGH_GRIP_TIRES, "Tire wear -15% multiplier", 6, 4),
        RegulationProposal("sc_reg_double", "SC-26-14", "Double Points Cup Finale", "Turns Desert Cup Finale in Phoenix into a high-drama 2x championship showdown.", RegulationEffectType.DOUBLE_POINTS_FINALE, "Final round scores 2x points", 5, 5),
        RegulationProposal("sc_reg_strict", "SC-26-18", "Zero-Tolerance Restart Line", "Stewards penalize any early lane change before the start/finish cone.", RegulationEffectType.STRICT_PENALTIES, "Stricter incident review rate", 4, 6),
    )
}
