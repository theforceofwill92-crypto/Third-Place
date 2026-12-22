package com.example.model

enum class TrackLayoutType(val label: String) {
    STREET("Street"),
    PERMANENT_ROAD("Road Course"),
    OVAL("Superspeedway"),
    GRAVEL_STAGE("Gravel Stage"),
}

enum class ConcessionTier(val label: String, val badge: String, val powerBonus: Int, val testBonus: String) {
    NONE("No Concessions", "RANK A/B", 0, "Standard testing"),
    RANK_C("Rank C Concessions", "RANK C", 2, "Extra test days + aero update"),
    RANK_D("Rank D Concessions", "RANK D", 4, "Open engine dev + extra tires"),
}

enum class PointsPreset(val label: String, val distribution: List<Int>) {
    MODERN_25("Modern 25-18", listOf(25, 18, 15, 12, 10, 8, 6, 4, 2, 1)),
    STOCK_40("Stock Car 40-1", listOf(40, 35, 34, 33, 32, 31, 30, 29, 28, 27, 26, 25, 24, 23, 22, 21, 20, 19, 18, 17)),
    CLASSIC_10("Classic 10-6", listOf(10, 6, 4, 3, 2, 1)),
    ENDURANCE_30("Endurance Top 12", listOf(30, 24, 20, 16, 13, 10, 8, 6, 4, 3, 2, 1)),
    FLAT_CHAOS("Parity Chaos", listOf(16, 14, 12, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1)),
    MOTOGP_25("MotoGP Top 15", listOf(25, 20, 16, 13, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1)),
}

enum class StartingEra(
    val label: String,
    val shortLabel: String,
    val startYear: Int,
    val tagline: String,
    val costCapMultiplier: Double,
    val mechanicalFailureMultiplier: Double,
    val tireWearMultiplier: Double,
    val tvRevenueBaseM: Double,
    val fanModifier: Int,
    val oemModifier: Int,
    val stewardAuthorityModifier: Int,
    val defaultPointsPreset: PointsPreset,
) {
    TURBO_80S(
        label = "1980s Tobacco & Turbo Era",
        shortLabel = "1980s Turbo",
        startYear = 1986,
        tagline = "High-boost chaos, fragile engines, classic 10-6 scoring",
        costCapMultiplier = 1.25,
        mechanicalFailureMultiplier = 1.55,
        tireWearMultiplier = 1.15,
        tvRevenueBaseM = 140.0,
        fanModifier = 5,
        oemModifier = -2,
        stewardAuthorityModifier = -6,
        defaultPointsPreset = PointsPreset.CLASSIC_10,
    ),
    MANUFACTURER_00S(
        label = "2000s Manufacturer Boom",
        shortLabel = "2000s OEM Boom",
        startYear = 2004,
        tagline = "Factory works spending wars & soaring OEM backing",
        costCapMultiplier = 1.40,
        mechanicalFailureMultiplier = 1.10,
        tireWearMultiplier = 1.00,
        tvRevenueBaseM = 250.0,
        fanModifier = 2,
        oemModifier = 10,
        stewardAuthorityModifier = 0,
        defaultPointsPreset = PointsPreset.MODERN_25,
    ),
    MODERN_STREAMING(
        label = "Modern Cost-Cap & Streaming Era",
        shortLabel = "Modern Era",
        startYear = 2026,
        tagline = "Tight cost caps, global streaming growth & strict policing",
        costCapMultiplier = 1.00,
        mechanicalFailureMultiplier = 0.85,
        tireWearMultiplier = 1.05,
        tvRevenueBaseM = 340.0,
        fanModifier = 8,
        oemModifier = 2,
        stewardAuthorityModifier = 6,
        defaultPointsPreset = PointsPreset.MODERN_25,
    ),
}
