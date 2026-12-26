package com.example.model

enum class Discipline(val label: String, val shortLabel: String) {
    FORMULA("Formula Open-Wheel", "FORMULA"),
    STOCK_CAR("Stock Car Oval", "STOCK CAR"),
    ENDURANCE("Endurance Proto", "ENDURANCE"),
    RALLY("World Rally Stage", "RALLY"),
    MOTO_GP("MotoGP Grand Prix", "MOTOGP"),
}

enum class CommissionerArchetype(
    val label: String,
    val tagline: String,
    val fanBonus: Int,
    val techBonus: Int,
    val oemBonus: Int,
) {
    TECH_PURIST("Tech Purist", "Aero integrity & fair steward authority", -2, 10, 2),
    ENTERTAINMENT_MOGUL("Entertainment Mogul", "Sprint drama & soaring fan draw", 10, -2, 2),
    MANUFACTURER_DIPLOMAT("OEM Diplomat", "Factory alliances & BoP stability", 1, 2, 10);

    val stewardAuthorityBonus: Int get() = techBonus
}

enum class SeriesPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val discipline: Discipline,
) {
    GLOBAL_FORMULA(
        id = "global_formula",
        title = "Global Formula Championship",
        subtitle = "10 Constructors • 20 Drivers • 12 Grand Prix Circuits",
        discipline = Discipline.FORMULA,
    ),
    AMERICAN_STOCK_CAR(
        id = "american_stock_car",
        title = "American Stock Car Series",
        subtitle = "10 Race Teams • 20 Drivers • 12 Ovals & Road Courses",
        discipline = Discipline.STOCK_CAR,
    ),
    MOTO_GP(
        id = "moto_gp",
        title = "Premier MotoGP World Championship",
        subtitle = "6 Teams • 12 Riders • 8 Iconic Bike Circuits",
        discipline = Discipline.MOTO_GP,
    ),
}

enum class TireCompound(val shortCode: String, val displayName: String) {
    SOFT("S", "Soft"),
    MEDIUM("M", "Medium"),
    HARD("H", "Hard"),
    INTER("I", "Inter"),
    WET("W", "Wet"),
}

enum class WeatherCondition(val label: String, val gripMultiplier: Double) {
    CLEAR("Clear Dry", 1.00),
    CLOUDY("Overcast", 0.99),
    DAMP("Damp Track", 0.91),
    RAIN("Wet Rain", 0.82),
    STORM("Heavy Storm", 0.74),
}

enum class TrackFlag(val label: String) {
    GREEN("GREEN"),
    YELLOW("YELLOW"),
    VSC("VSC"),
    SC("SAFETY CAR"),
    RED("RED FLAG"),
}

enum class IncidentSeverity(val label: String) {
    MINOR("MINOR"),
    MODERATE("MODERATE"),
    MAJOR("MAJOR"),
}

enum class IncidentStatus {
    PENDING,
    RESOLVED,
}

enum class StewardRulingType(val label: String, val penaltySeconds: Double, val fineM: Double, val penaltyPoints: Int) {
    NO_FURTHER_ACTION("No Action", 0.0, 0.0, 0),
    REPRIMAND("Reprimand", 0.0, 0.0, 1),
    TIME_PENALTY_5S("+5s Penalty", 5.0, 0.0, 2),
    TIME_PENALTY_10S("+10s Penalty", 10.0, 0.5, 3),
    GRID_DROP_5("Next Race -5 Grid", 0.0, 0.5, 2),
    FINE_2M("$2.0M Team Fine", 0.0, 2.0, 1),
    DISQUALIFY("Disqualify", 9999.0, 3.0, 4),
}

enum class RegulationEffectType {
    COST_CAP_DOWN,
    COST_CAP_UP,
    MANDATORY_TWO_STOP,
    DOUBLE_POINTS_FINALE,
    AERO_FREEZE,
    HIGH_GRIP_TIRES,
    STRICT_PENALTIES,
    SPRINT_WEEKENDS,
    SPEC_PARTS,
    RAIN_TIRE_OVERHAUL,
    RIDE_HEIGHT_WINGLET_BAN,
}

enum class RegulationStatus(val label: String) {
    OPEN("OPEN VOTE"),
    PASSED("ENACTED"),
    REJECTED("REJECTED"),
    VETOED("VETOED"),
}

data class TrackPoint(
    val x: Float,
    val y: Float,
)

data class Team(
    val id: String,
    val name: String,
    val shortName: String,
    val baseCountry: String,
    val principalName: String,
    val engineSupplier: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val powerUnit: Int,
    val aero: Int,
    val chassis: Int,
    val reliability: Int,
    val pitCrew: Int,
    val budgetM: Double,
    val spendingM: Double,
    val points: Int = 0,
    val wins: Int = 0,
    val podiums: Int = 0,
    val poles: Int = 0,
    val fastestLaps: Int = 0,
    val championships: Int = 0,
    val prestige: Int = 75,
    val sponsorSatisfaction: Int = 80,
    val complianceWarnings: Int = 0,
    val bopBallastKg: Int = 0,
    val bopPowerRestrictionPct: Int = 0,
    val windTunnelBanPct: Int = 0,
    val isSatellite: Boolean = false,
    val concessionTier: ConcessionTier = ConcessionTier.NONE,
) {
    val carOverall: Int
        get() = ((powerUnit * 0.34) + (aero * 0.36) + (chassis * 0.30)).toInt()
    val effectiveCarOverall: Int
        get() {
            val effPu = (powerUnit - bopPowerRestrictionPct * 1.15).coerceAtLeast(60.0)
            val base = effPu * 0.34 + aero * 0.36 + chassis * 0.30
            return (base - bopBallastKg * 0.09).toInt().coerceIn(55, 99)
        }
}

data class Driver(
    val id: String, val firstName: String, val lastName: String, val code: String, val number: Int,
    val nationality: String, val age: Int, val teamId: String?,
    val pace: Int, val racecraft: Int, val consistency: Int, val wetSkill: Int, val tireMgmt: Int, val aggression: Int,
    val marketability: Int = 72, val morale: Int = 80, val salaryM: Double, val contractYears: Int,
    val careerWins: Int = 0, val careerTitles: Int = 0,
    val seasonPoints: Int = 0, val seasonWins: Int = 0, val seasonPodiums: Int = 0,
    val seasonPoles: Int = 0, val seasonDnfs: Int = 0, val seasonFastestLaps: Int = 0,
    val penaltyPoints: Int = 0, val pendingGridDrop: Int = 0, val injuryRoundsRemaining: Int = 0,
    val traits: List<DriverTrait> = emptyList(),
    val careerStarts: Int = 0,
    val careerPodiums: Int = 0,
    val isTeamNumberOne: Boolean = false,
) {
    val fullName: String get() = "$firstName $lastName"
    val careerChampionships: Int get() = careerTitles
    val overall: Int
        get() = ((pace * 0.32) + (racecraft * 0.24) + (consistency * 0.20) + (wetSkill * 0.12) + (tireMgmt * 0.12)).toInt()
}

data class Track(
    val id: String,
    val name: String,
    val city: String,
    val countryCode: String,
    val layoutType: TrackLayoutType = TrackLayoutType.PERMANENT_ROAD,
    val laps: Int,
    val lengthKm: Double,
    val baseLapSeconds: Double,
    val powerWeight: Double,
    val aeroWeight: Double,
    val chassisWeight: Double,
    val tireWearFactor: Double,
    val overtakeDifficulty: Double,
    val weatherVolatility: Double,
    val safetyCarFactor: Double,
    val primaryWeather: WeatherCondition,
    val pitLaneTimeLossSeconds: Double,
    val hostingFeeM: Double = 28.0,
    val layoutPoints: List<TrackPoint>,
    val isCancelled: Boolean = false,
    val contractYears: Int = 2,
    val isCrownJewel: Boolean = false,
    val prestigeRating: Int = 70,
) {
    val overtakingDifficultyScore: Int
        get() = (overtakeDifficulty * 100).toInt().coerceIn(1, 100)

    val weatherVolatilityScore: Int
        get() = (weatherVolatility * 100).toInt().coerceIn(1, 100)
}

data class QualifyingEntry(
    val driverId: String,
    val teamId: String,
    val bestLapSeconds: Double,
    val gapToPoleSeconds: Double,
    val gridPosition: Int,
    val eliminatedSession: String,
)

data class LiveCarTelemetry(
    val driverId: String,
    val teamId: String,
    val driverCode: String,
    val driverLastName: String,
    val teamColorHex: String,
    val position: Int,
    val lap: Int,
    val trackProgress: Float,
    val compound: TireCompound,
    val tireLifePct: Int,
    val gapSeconds: Double,
    val intervalSeconds: Double,
    val lastLapSeconds: Double,
    val bestLapSeconds: Double,
    val pits: Int,
    val status: String, // "RUN", "PIT", "DNF", "DSQ"
    val dnfReason: String? = null,
    val penaltySeconds: Double = 0.0,
    val fastestLap: Boolean = false,
    val positionsGained: Int = 0,
    val recentLaps: List<LapTelemetryPoint> = emptyList(),
    val wrongTireGamble: Boolean = false, val rivalDuelActive: Boolean = false,
)

data class RaceLogEntry(
    val id: String,
    val lap: Int,
    val flag: TrackFlag,
    val headline: String,
    val detail: String,
    val accentType: String = "INFO", // "INFO", "WARN", "DANGER", "PURPLE", "GREEN", "CYAN"
)

data class RaceSnapshot(
    val lap: Int,
    val totalLaps: Int,
    val weather: WeatherCondition,
    val trackFlag: TrackFlag,
    val standings: List<LiveCarTelemetry>,
    val latestEvents: List<RaceLogEntry>,
    val pendingIncident: IncidentTicket? = null,
    val radar: WeatherRadarState = WeatherRadarState(),
)

data class DriverRaceResult(
    val driverId: String,
    val teamId: String,
    val startPosition: Int,
    val finishPosition: Int,
    val rawTotalSeconds: Double,
    val penaltySeconds: Double,
    val finalPosition: Int,
    val lapsCompleted: Int,
    val pits: Int,
    val bestLapSeconds: Double,
    val pointsAwarded: Int,
    val fastestLap: Boolean,
    val status: String, // "FIN", "DNF", "DSQ"
    val dnfReason: String? = null,
    val positionsGained: Int,
    val finalCompound: TireCompound,
)

data class RaceResult(
    val roundNumber: Int,
    val trackId: String,
    val trackName: String,
    val season: Int,
    val weather: WeatherCondition,
    val safetyCarCount: Int,
    val redFlagCount: Int,
    val poleDriverId: String,
    val fastestLapDriverId: String,
    val qualifying: List<QualifyingEntry>,
    val results: List<DriverRaceResult>,
    val events: List<RaceLogEntry>,
    val isDoublePoints: Boolean = false,
    val overtimeLaps: Int = 0,
)

data class IncidentTicket(
    val id: String,
    val roundNumber: Int,
    val season: Int,
    val trackName: String,
    val driverId: String,
    val teamId: String,
    val title: String,
    val summary: String,
    val telemetryNote: String,
    val severity: IncidentSeverity,
    val status: IncidentStatus = IncidentStatus.PENDING,
    val ruling: StewardRulingType? = null,
    val createdAtLap: Int,
)

data class RegulationProposal(
    val id: String,
    val code: String,
    val title: String,
    val description: String,
    val effectType: RegulationEffectType,
    val effectSummary: String,
    val votesFor: Int,
    val votesAgainst: Int,
    val status: RegulationStatus = RegulationStatus.OPEN,
    val commissionerNote: String? = null,
)

data class PaddockNewsItem(
    val id: String,
    val roundNumber: Int,
    val season: Int,
    val category: String,
    val title: String,
    val body: String,
    val highlightColor: String = "CYAN",
)

data class CrisisEvent(
    val id: String,
    val title: String,
    val summary: String,
    val severity: IncidentSeverity,
    val fanImpact: Int,
    val oemImpact: Int,
)

data class LeagueSettings(
    val leagueName: String = "Global Formula Championship",
    val commissionerName: String = "Director Vance",
    val discipline: Discipline = Discipline.FORMULA,
    val startingEra: StartingEra = StartingEra.MODERN_STREAMING,
    val archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    val costCapM: Double = 140.0,
    val pointsPreset: PointsPreset = PointsPreset.MODERN_25,
    val fastestLapBonus: Boolean = true,
    val sprintWeekends: Boolean = false,
    val bopEnabled: Boolean = false,
    val greenWhiteChecker: Boolean = false,
    val safetyCarFrequency: Double = 1.0,
    val mechanicalFailureRate: Double = 1.0,
    val tireWearMultiplier: Double = 1.0,
    val mandatoryTwoStop: Boolean = false,
    val doublePointsFinale: Boolean = false,
    val aeroFreezeActive: Boolean = false,
    val strictPenalties: Boolean = false,
    val specPartsActive: Boolean = false,
    val rainTireOverhaulActive: Boolean = false,
    val rideHeightBanActive: Boolean = false,
    val finaleFormat: FinaleFormat = FinaleFormat.STANDARD_POINTS,
) {
    val safetyCarSensitivity: Int
        get() = ((safetyCarFrequency / 2.0) * 100.0).toInt().coerceIn(1, 100)
}

data class SeasonArchiveEntry(
    val season: Int,
    val discipline: Discipline = Discipline.FORMULA,
    val seriesName: String = "Global Formula Championship",
    val championDriverName: String,
    val championDriverTeam: String,
    val championDriverPoints: Int,
    val championTeamName: String,
    val championTeamPoints: Int,
    val totalRaces: Int,
    val mostWinsDriver: String,
    val closestMarginPoints: Int,
)

data class LeagueState(
    val schemaVersion: Int = 2,
    val season: Int = 2026,
    val currentRoundIndex: Int = 0,
    val seasonComplete: Boolean = false,
    val discipline: Discipline = Discipline.FORMULA,
    val startingEra: StartingEra = StartingEra.MODERN_STREAMING,
    val archetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    val fanInterest: Int = 84,
    val manufacturerSupport: Int = 79,
    val tvRevenueM: Double = 320.0,
    val activeCrisis: CrisisEvent? = null,
    val settings: LeagueSettings = LeagueSettings(),
    val teams: List<Team>,
    val drivers: List<Driver>,
    val calendar: List<Track>,
    val completedRaces: List<RaceResult> = emptyList(),
    val pendingQualifying: List<QualifyingEntry> = emptyList(),
    val activeIncidents: List<IncidentTicket> = emptyList(),
    val regulations: List<RegulationProposal> = emptyList(),
    val newsFeed: List<PaddockNewsItem> = emptyList(),
    val seasonHistory: List<SeasonArchiveEntry> = emptyList(),
    val lastSavedTimestamp: Long = System.currentTimeMillis(),
    val commissionerReputation: Int = 82,
    val commercial: CommercialState = CommercialState(),
) {
    val nextTrack: Track?
        get() = calendar.drop(currentRoundIndex).firstOrNull { !it.isCancelled }

    val activeRoundNumber: Int
        get() = currentRoundIndex + 1

    val totalActiveRounds: Int
        get() = calendar.count { !it.isCancelled }

    val pendingIncidentCount: Int
        get() = activeIncidents.count { it.status == IncidentStatus.PENDING }
}
