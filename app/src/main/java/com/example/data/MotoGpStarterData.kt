package com.example.data

import com.example.model.CommissionerArchetype
import com.example.model.ConcessionTier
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
import com.example.model.Team
import com.example.model.Track
import com.example.model.TrackLayoutType
import com.example.model.TrackPoint
import com.example.model.WeatherCondition

/**
 * Fifth Discipline starter preset: Premier MotoGP World Championship.
 * 6 Factory/Satellite teams, 12 riders, and 8 iconic Grand Prix motorcycle circuits.
 */
object MotoGpStarterData {

    val ruleTemplate = LeagueSettings(
        leagueName = "Premier MotoGP World Championship",
        discipline = Discipline.MOTO_GP,
        costCapM = 40.0,
        pointsPreset = PointsPreset.MOTOGP_25,
        fastestLapBonus = false,
        sprintWeekends = true,
        bopEnabled = false,
        greenWhiteChecker = false,
        safetyCarFrequency = 0.55,
        mechanicalFailureRate = 1.05,
        tireWearMultiplier = 1.15,
        rideHeightBanActive = false,
    )

    fun createMotoGpLeague(
        archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    ): LeagueState {
        val teams = createTeams()
        val drivers = createRiders()
        val calendar = createCircuits()
        val regs = listOf(
            RegulationProposal(
                id = "mg_reg_ride_height",
                code = "MS-26-01",
                title = "Ride-Height & Aero Winglet Ban",
                description = "Bans front/rear ride-height devices and oversized winglets to cut dirty-air turbulence and boost close overtaking.",
                effectType = RegulationEffectType.RIDE_HEIGHT_WINGLET_BAN,
                effectSummary = "Boosts overtaking & Fan Interest, trims aero edge",
                votesFor = 4,
                votesAgainst = 2,
            ),
            RegulationProposal(
                id = "mg_reg_rain",
                code = "MS-26-04",
                title = "High-Temp Rain Tire Overhaul",
                description = "Softens wet carcass construction to curb high-side crashes on cooling damp tracks.",
                effectType = RegulationEffectType.RAIN_TIRE_OVERHAUL,
                effectSummary = "Lower wet-weather crash & lap-loss risk",
                votesFor = 5,
                votesAgainst = 1,
            ),
            RegulationProposal(
                id = "mg_reg_cost",
                code = "MS-26-09",
                title = "Cost Cap Cut to $25M",
                description = "Tightens prototype aero & electronics development spend to safeguard satellite outfits.",
                effectType = RegulationEffectType.COST_CAP_DOWN,
                effectSummary = "Cost cap -$15M next cycle",
                votesFor = 3,
                votesAgainst = 3,
            ),
        )
        return LeagueState(
            schemaVersion = 2,
            season = 2026,
            currentRoundIndex = 0,
            seasonComplete = false,
            discipline = Discipline.MOTO_GP,
            archetype = archetype,
            fanInterest = (87 + archetype.fanBonus).coerceIn(40, 100),
            manufacturerSupport = (81 + archetype.oemBonus).coerceIn(40, 100),
            tvRevenueM = 215.0,
            activeCrisis = CrisisEvent(
                id = "crisis_motogp_winglets",
                title = "Aero Winglet Dirty-Air Protest",
                summary = "Riders warn extreme cornering wake from new front winglets is causing front-tire overheating and fewer braking overtakes.",
                severity = IncidentSeverity.MODERATE,
                fanImpact = 3,
                oemImpact = -4,
            ),
            settings = ruleTemplate.copy(archetype = archetype),
            teams = teams,
            drivers = drivers,
            calendar = calendar,
            regulations = regs,
            newsFeed = listOf(
                PaddockNewsItem(
                    id = "news_mg_1",
                    roundNumber = 0,
                    season = 2026,
                    category = "MOTOGP",
                    title = "Premier MotoGP Grid Locked for 2026",
                    body = "6 factory & satellite teams, 12 riders, and 8 classic circuits kick off at Mugello. Rank C & D concessions open for struggling OEMs.",
                    highlightColor = "CYAN",
                ),
                PaddockNewsItem(
                    id = "news_mg_2",
                    roundNumber = 0,
                    season = 2026,
                    category = "SAFETY",
                    title = "Moto2 Reserve Call-Up Rule Active",
                    body = "Riders injured in high-side or low-side crashes miss 1–3 rounds while a Moto2 academy prospect or test rider takes the bike.",
                    highlightColor = "AMBER",
                ),
            ),
            lastSavedTimestamp = System.currentTimeMillis(),
            commissionerReputation = (82 + archetype.techBonus / 2).coerceIn(50, 99),
        )
    }

    private fun createTeams(): List<Team> = listOf(
        Team("mg_duc", "Borgo Panigale Factory", "BPF", "ITA", "L. Dall'Igna", "Desmo V4", "#DC2626", "#FFFFFF", 96, 95, 93, 91, 93, 46.0, 39.2, championships = 5, prestige = 97, sponsorSatisfaction = 92, isSatellite = false, concessionTier = ConcessionTier.NONE),
        Team("mg_apr", "Noale Aero Works", "NAW", "ITA", "M. Rivola", "RS-V4", "#7C3AED", "#22C55E", 90, 92, 91, 86, 87, 37.0, 34.5, championships = 1, prestige = 84, sponsorSatisfaction = 83, isSatellite = false, concessionTier = ConcessionTier.RANK_C),
        Team("mg_ktm", "Mattighofen Orange", "MTO", "AUT", "F. Guidotti", "RC16 V4", "#EA580C", "#111827", 92, 88, 89, 88, 90, 40.0, 37.8, championships = 2, prestige = 87, sponsorSatisfaction = 85, isSatellite = false, concessionTier = ConcessionTier.RANK_C),
        Team("mg_gre", "Rimini Satellite GP", "RSG", "ITA", "N. Padovani", "Desmo V4", "#0EA5E9", "#FDE047", 93, 90, 88, 90, 85, 29.0, 27.4, championships = 0, prestige = 78, sponsorSatisfaction = 84, isSatellite = true, concessionTier = ConcessionTier.NONE),
        Team("mg_yam", "Iwata Blue Racing", "IBR", "JPN", "L. Jarvis", "Crossplane I4", "#1D4ED8", "#38BDF8", 83, 84, 89, 92, 89, 41.0, 35.1, championships = 6, prestige = 90, sponsorSatisfaction = 76, isSatellite = false, concessionTier = ConcessionTier.RANK_D),
        Team("mg_hon", "Hamamatsu Wing", "HMW", "JPN", "A. Puig", "RC-V4", "#F97316", "#FACC15", 84, 82, 83, 84, 86, 42.0, 36.4, championships = 8, prestige = 92, sponsorSatisfaction = 73, isSatellite = false, concessionTier = ConcessionTier.RANK_D),
    )

    private fun createRiders(): List<Driver> = listOf(
        Driver("mr_1", "Francesco", "Marchetti", "MRC", 1, "ITA", 27, "mg_duc", 96, 94, 93, 86, 92, 82, 92, 91, 14.0, 3, careerWins = 26, careerTitles = 2),
        Driver("mr_2", "Marco", "Valenti", "VLT", 93, "ESP", 31, "mg_duc", 97, 96, 86, 95, 88, 94, 98, 90, 18.0, 2, careerWins = 62, careerTitles = 6),
        Driver("mr_3", "Jorge", "Castillo", "CST", 89, "ESP", 26, "mg_apr", 95, 92, 88, 84, 86, 89, 89, 87, 10.5, 2, careerWins = 11, careerTitles = 1),
        Driver("mr_4", "Lorenzo", "Ferrara", "FRR", 72, "ITA", 25, "mg_apr", 89, 88, 85, 87, 84, 86, 80, 84, 6.2, 2, careerWins = 4),
        Driver("mr_5", "Brad", "Keller", "KLR", 33, "RSA", 29, "mg_ktm", 91, 93, 89, 91, 87, 90, 85, 86, 8.4, 2, careerWins = 3),
        Driver("mr_6", "Pedro", "Montoya", "MNT", 37, "ESP", 20, "mg_ktm", 93, 91, 82, 86, 83, 92, 90, 92, 5.5, 3, careerWins = 2),
        Driver("mr_7", "Alex", "Ramos", "RMS", 73, "ESP", 28, "mg_gre", 88, 89, 86, 84, 86, 83, 81, 85, 4.8, 2, careerWins = 1),
        Driver("mr_8", "Fermin", "Soler", "SLR", 54, "ESP", 20, "mg_gre", 87, 85, 80, 82, 82, 88, 79, 88, 2.9, 2),
        Driver("mr_9", "Fabio", "Laurent", "LRT", 20, "FRA", 26, "mg_yam", 94, 92, 91, 88, 90, 80, 93, 80, 12.0, 2, careerWins = 11, careerTitles = 1),
        Driver("mr_10", "Kenji", "Morita", "MRT", 42, "JPN", 27, "mg_yam", 87, 88, 86, 89, 85, 79, 82, 78, 5.2, 2, careerWins = 5),
        Driver("mr_11", "Joan", "Navarro", "NVR", 36, "ESP", 27, "mg_hon", 88, 89, 84, 86, 85, 85, 84, 75, 6.8, 2, careerWins = 1, careerTitles = 1),
        Driver("mr_12", "Luca", "Santoro", "SNT", 10, "ITA", 26, "mg_hon", 85, 86, 87, 83, 86, 76, 78, 79, 4.0, 2),
    )

    private fun createCircuits(): List<Track> = listOf(
        Track("mg_mugello", "Mugello Tuscan Hills", "Scarperia", "ITA", TrackLayoutType.PERMANENT_ROAD, 23, 5.245, 105.6, 0.44, 0.28, 0.28, 1.18, 0.34, 0.32, 0.65, WeatherCondition.CLEAR, 22.0, 19.0, mugelloLoop()),
        Track("mg_phillip", "Phillip Island Bass Strait", "Victoria", "AUS", TrackLayoutType.PERMANENT_ROAD, 27, 4.448, 88.2, 0.34, 0.30, 0.36, 1.38, 0.28, 0.68, 0.75, WeatherCondition.CLOUDY, 21.0, 17.0, phillipLoop()),
        Track("mg_assen", "TT Circuit Assen", "Assen", "NLD", TrackLayoutType.PERMANENT_ROAD, 26, 4.542, 91.5, 0.28, 0.34, 0.38, 1.12, 0.32, 0.62, 0.60, WeatherCondition.DAMP, 21.5, 16.5, assenLoop()),
        Track("mg_sachsen", "Sachsenring Waterfall", "Chemnitz", "DEU", TrackLayoutType.PERMANENT_ROAD, 30, 3.671, 80.4, 0.22, 0.32, 0.46, 1.32, 0.56, 0.54, 0.70, WeatherCondition.CLOUDY, 20.5, 15.0, sachsenLoop()),
        Track("mg_jerez", "Jerez Angel Nieto", "Jerez", "ESP", TrackLayoutType.PERMANENT_ROAD, 25, 4.423, 96.8, 0.26, 0.34, 0.40, 1.24, 0.44, 0.22, 0.55, WeatherCondition.CLEAR, 20.0, 16.0, jerezLoop()),
        Track("mg_sepang", "Sepang Monsoon Circuit", "Sepang", "MYS", TrackLayoutType.PERMANENT_ROAD, 20, 5.543, 118.4, 0.42, 0.30, 0.28, 1.34, 0.30, 0.78, 0.70, WeatherCondition.RAIN, 23.0, 18.5, sepangLoop()),
        Track("mg_silverstone", "Silverstone Bike Classic", "Silverstone", "GBR", TrackLayoutType.PERMANENT_ROAD, 20, 5.900, 117.6, 0.36, 0.34, 0.30, 1.22, 0.30, 0.72, 0.62, WeatherCondition.CLOUDY, 22.0, 18.0, silverstoneLoop()),
        Track("mg_motegi", "Mobility Resort Motegi", "Motegi", "JPN", TrackLayoutType.PERMANENT_ROAD, 24, 4.801, 103.5, 0.38, 0.32, 0.30, 1.15, 0.42, 0.58, 0.65, WeatherCondition.DAMP, 21.0, 17.5, motegiLoop()),
    )

    private fun mugelloLoop() = listOf(TrackPoint(0.14f, 0.68f), TrackPoint(0.58f, 0.72f), TrackPoint(0.86f, 0.58f), TrackPoint(0.76f, 0.30f), TrackPoint(0.54f, 0.42f), TrackPoint(0.36f, 0.20f), TrackPoint(0.16f, 0.38f))
    private fun phillipLoop() = listOf(TrackPoint(0.12f, 0.56f), TrackPoint(0.52f, 0.72f), TrackPoint(0.88f, 0.56f), TrackPoint(0.84f, 0.32f), TrackPoint(0.56f, 0.26f), TrackPoint(0.28f, 0.30f), TrackPoint(0.10f, 0.44f))
    private fun assenLoop() = listOf(TrackPoint(0.18f, 0.72f), TrackPoint(0.46f, 0.68f), TrackPoint(0.74f, 0.74f), TrackPoint(0.86f, 0.44f), TrackPoint(0.68f, 0.20f), TrackPoint(0.36f, 0.28f), TrackPoint(0.14f, 0.48f))
    private fun sachsenLoop() = listOf(TrackPoint(0.20f, 0.70f), TrackPoint(0.60f, 0.76f), TrackPoint(0.84f, 0.48f), TrackPoint(0.64f, 0.24f), TrackPoint(0.40f, 0.36f), TrackPoint(0.22f, 0.26f), TrackPoint(0.12f, 0.52f))
    private fun jerezLoop() = listOf(TrackPoint(0.16f, 0.70f), TrackPoint(0.52f, 0.74f), TrackPoint(0.84f, 0.54f), TrackPoint(0.72f, 0.24f), TrackPoint(0.42f, 0.22f), TrackPoint(0.24f, 0.40f), TrackPoint(0.14f, 0.56f))
    private fun sepangLoop() = listOf(TrackPoint(0.12f, 0.66f), TrackPoint(0.62f, 0.66f), TrackPoint(0.86f, 0.54f), TrackPoint(0.68f, 0.42f), TrackPoint(0.80f, 0.26f), TrackPoint(0.40f, 0.24f), TrackPoint(0.18f, 0.44f))
    private fun silverstoneLoop() = listOf(TrackPoint(0.18f, 0.72f), TrackPoint(0.44f, 0.76f), TrackPoint(0.66f, 0.60f), TrackPoint(0.86f, 0.54f), TrackPoint(0.80f, 0.26f), TrackPoint(0.56f, 0.22f), TrackPoint(0.34f, 0.18f), TrackPoint(0.14f, 0.52f))
    private fun motegiLoop() = listOf(TrackPoint(0.16f, 0.74f), TrackPoint(0.56f, 0.66f), TrackPoint(0.86f, 0.56f), TrackPoint(0.76f, 0.26f), TrackPoint(0.48f, 0.38f), TrackPoint(0.28f, 0.24f), TrackPoint(0.14f, 0.48f))
}
