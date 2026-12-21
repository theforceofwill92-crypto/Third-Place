package com.example.data

import com.example.model.BroadcastDeal
import com.example.model.RookieProspect
import com.example.model.TitleSponsor
import com.example.model.Track
import com.example.model.TrackLayoutType
import com.example.model.TrackPoint
import com.example.model.WeatherCondition

object MediaAndTracksCatalog {

    val broadcastDeals: List<BroadcastDeal> = listOf(
        BroadcastDeal(
            id = "bc_fta",
            name = "Global Free-to-Air Alliance",
            model = "FREE TV",
            annualValueM = 250.0,
            upfrontCashM = 18.0,
            fanReachDelta = 8,
            description = "Open broadcast in 140 countries. Lower annual rights fee, massive audience surge.",
        ),
        BroadcastDeal(
            id = "bc_hybrid",
            name = "Hybrid Network + OTT Split",
            model = "HYBRID",
            annualValueM = 320.0,
            upfrontCashM = 32.0,
            fanReachDelta = 3,
            description = "Flagship races free-to-air with full practice/qualifying behind streaming tier.",
        ),
        BroadcastDeal(
            id = "bc_streaming",
            name = "ApexStream+ Exclusive OTT",
            model = "EXCLUSIVE STREAM",
            annualValueM = 415.0,
            upfrontCashM = 65.0,
            fanReachDelta = -5,
            description = "Record upfront cash and annual rights, but paywall shrinks casual fan reach.",
        ),
        BroadcastDeal(
            id = "bc_cable",
            name = "Prestige Sports Cable Pack",
            model = "PAY TV",
            annualValueM = 375.0,
            upfrontCashM = 48.0,
            fanReachDelta = -2,
            description = "High production quality and strong per-subscriber checks with slight barrier.",
        ),
        BroadcastDeal(
            id = "bc_creator",
            name = "Open Digital Simulcast",
            model = "SOCIAL LIVE",
            annualValueM = 225.0,
            upfrontCashM = 14.0,
            fanReachDelta = 11,
            description = "Watch-along creator rights spark explosive Gen-Z engagement at lower upfront fee.",
        ),
    )

    val titleSponsors: List<TitleSponsor> = listOf(
        TitleSponsor("sp_veloce", "Veloce Global Energy", "ENERGY", 38.0, 2, 3, "Official fuel & hybrid partner"),
        TitleSponsor("sp_kronos", "Kronos Financial Group", "FINANCE", 52.0, -1, 4, "Prestige banking & hospitality backing"),
        TitleSponsor("sp_aether", "Aether Cloud Systems", "TECH", 45.0, 4, 3, "Real-time AI telemetry & streaming graphics"),
        TitleSponsor("sp_nordik", "Nordik Zero Mobility", "AUTOMOTIVE", 34.0, 5, 6, "Sustainability & synthetic fuel alignment"),
        TitleSponsor("sp_solaris", "Solaris Chronographs", "LUXURY", 42.0, 3, 2, "Heritage timing & global VIP circuits"),
    )

    private val streetRingPoints = listOf(
        TrackPoint(0.14f, 0.22f), TrackPoint(0.84f, 0.22f), TrackPoint(0.88f, 0.42f),
        TrackPoint(0.72f, 0.48f), TrackPoint(0.72f, 0.72f), TrackPoint(0.50f, 0.78f),
        TrackPoint(0.28f, 0.68f), TrackPoint(0.12f, 0.56f),
    )

    private val roadCoursePoints = listOf(
        TrackPoint(0.16f, 0.72f), TrackPoint(0.32f, 0.30f), TrackPoint(0.56f, 0.20f),
        TrackPoint(0.82f, 0.38f), TrackPoint(0.74f, 0.66f), TrackPoint(0.52f, 0.52f),
        TrackPoint(0.34f, 0.76f),
    )

    val candidateCircuits: List<Track> = listOf(
        Track(
            id = "cand_las_vegas", name = "Las Vegas Strip Circuit", city = "Las Vegas", countryCode = "US",
            layoutType = TrackLayoutType.STREET, laps = 50, lengthKm = 6.20, baseLapSeconds = 95.8,
            powerWeight = 0.48, aeroWeight = 0.26, chassisWeight = 0.26, tireWearFactor = 0.90,
            overtakeDifficulty = 0.72, weatherVolatility = 0.08, safetyCarFactor = 1.35,
            primaryWeather = WeatherCondition.CLEAR, pitLaneTimeLossSeconds = 21.0,
            hostingFeeM = 58.0, layoutPoints = streetRingPoints, contractYears = 3,
        ),
        Track(
            id = "cand_singapore", name = "Marina Bay Night Ring", city = "Singapore", countryCode = "SG",
            layoutType = TrackLayoutType.STREET, laps = 62, lengthKm = 4.94, baseLapSeconds = 91.4,
            powerWeight = 0.28, aeroWeight = 0.36, chassisWeight = 0.36, tireWearFactor = 1.15,
            overtakeDifficulty = 0.84, weatherVolatility = 0.32, safetyCarFactor = 1.60,
            primaryWeather = WeatherCondition.CLOUDY, pitLaneTimeLossSeconds = 24.5,
            hostingFeeM = 54.0, layoutPoints = streetRingPoints, contractYears = 3,
        ),
        Track(
            id = "cand_madrid", name = "Madrid IFEMA Street Ring", city = "Madrid", countryCode = "ES",
            layoutType = TrackLayoutType.STREET, laps = 57, lengthKm = 5.47, baseLapSeconds = 88.2,
            powerWeight = 0.34, aeroWeight = 0.34, chassisWeight = 0.32, tireWearFactor = 1.02,
            overtakeDifficulty = 0.76, weatherVolatility = 0.14, safetyCarFactor = 1.25,
            primaryWeather = WeatherCondition.CLEAR, pitLaneTimeLossSeconds = 22.0,
            hostingFeeM = 48.0, layoutPoints = streetRingPoints, contractYears = 3,
        ),
        Track(
            id = "cand_kyoto", name = "Kyoto Mountain GP", city = "Kyoto", countryCode = "JP",
            layoutType = TrackLayoutType.PERMANENT_ROAD, laps = 53, lengthKm = 5.81, baseLapSeconds = 89.6,
            powerWeight = 0.34, aeroWeight = 0.40, chassisWeight = 0.26, tireWearFactor = 1.12,
            overtakeDifficulty = 0.34, weatherVolatility = 0.36, safetyCarFactor = 0.95,
            primaryWeather = WeatherCondition.CLOUDY, pitLaneTimeLossSeconds = 20.5,
            hostingFeeM = 30.0, layoutPoints = roadCoursePoints, contractYears = 3,
        ),
        Track(
            id = "cand_sepang", name = "Sepang Tropical Circuit", city = "Kuala Lumpur", countryCode = "MY",
            layoutType = TrackLayoutType.PERMANENT_ROAD, laps = 56, lengthKm = 5.54, baseLapSeconds = 93.1,
            powerWeight = 0.38, aeroWeight = 0.34, chassisWeight = 0.28, tireWearFactor = 1.24,
            overtakeDifficulty = 0.31, weatherVolatility = 0.48, safetyCarFactor = 1.05,
            primaryWeather = WeatherCondition.DAMP, pitLaneTimeLossSeconds = 21.8,
            hostingFeeM = 26.0, layoutPoints = roadCoursePoints, contractYears = 3,
        ),
        Track(
            id = "cand_kyalami", name = "Kyalami Heritage Circuit", city = "Midrand", countryCode = "ZA",
            layoutType = TrackLayoutType.PERMANENT_ROAD, laps = 66, lengthKm = 4.52, baseLapSeconds = 76.4,
            powerWeight = 0.36, aeroWeight = 0.32, chassisWeight = 0.32, tireWearFactor = 1.08,
            overtakeDifficulty = 0.36, weatherVolatility = 0.20, safetyCarFactor = 0.90,
            primaryWeather = WeatherCondition.CLEAR, pitLaneTimeLossSeconds = 19.6,
            hostingFeeM = 29.0, layoutPoints = roadCoursePoints, contractYears = 3,
        ),
    )

    val rookiePool: List<RookieProspect> = listOf(
        RookieProspect("rk_antonelli", "Matteo", "Ferraro", "FER", 12, "ITA", 19, "F2 Champion", 87, 83, 80, 86, 78, 84, 3.2),
        RookieProspect("rk_sato", "Ren", "Takahashi", "TAK", 39, "JPN", 20, "Super Formula", 85, 84, 83, 84, 82, 79, 2.8),
        RookieProspect("rk_okafor", "Chidi", "Okafor", "OKA", 28, "GBR", 21, "Endurance LMP2", 83, 86, 85, 82, 86, 76, 2.6),
        RookieProspect("rk_mendoza", "Sofia", "Mendoza", "MEN", 51, "ESP", 19, "Euro F3 Winner", 86, 81, 79, 85, 80, 83, 2.4),
        RookieProspect("rk_lindholm", "Oskar", "Lindholm", "LIN", 67, "SWE", 21, "Rally Junior", 84, 82, 81, 90, 79, 82, 2.5),
        RookieProspect("rk_park", "Min-Jun", "Park", "PRK", 74, "KOR", 20, "Academy Reserve", 82, 83, 84, 80, 85, 75, 2.1),
    )

    fun trackSafetyRating(track: Track): Int =
        (96 - (track.safetyCarFactor * 14).toInt() - if (track.layoutType == TrackLayoutType.STREET) 8 else 0).coerceIn(62, 98)

    fun trackExcitementRating(track: Track): Int =
        (100 - track.overtakingDifficultyScore * 0.65 + track.weatherVolatility * 24).toInt().coerceIn(38, 99)

    fun findBroadcastDeal(id: String?): BroadcastDeal? = broadcastDeals.find { it.id == id }
    fun findTitleSponsor(id: String?): TitleSponsor? = titleSponsors.find { it.id == id }
}
