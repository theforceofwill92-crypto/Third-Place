package com.example.model

data class CrisisChoice(
    val id: String,
    val label: String,
    val riskTag: String,
    val approvalDelta: Int,
    val fanDelta: Int,
    val oemDelta: Int,
    val tvDeltaM: Double,
    val outcomeNote: String,
)

data class RichCrisisScenario(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val severity: IncidentSeverity,
    val choices: List<CrisisChoice>,
)

data class BroadcastDeal(
    val id: String,
    val name: String,
    val model: String,
    val annualValueM: Double,
    val upfrontCashM: Double,
    val fanReachDelta: Int,
    val description: String,
)

data class TitleSponsor(
    val id: String,
    val name: String,
    val sector: String,
    val annualFeeM: Double,
    val fanBonus: Int,
    val oemBonus: Int,
    val tagline: String,
)

data class RookieProspect(
    val id: String,
    val firstName: String,
    val lastName: String,
    val code: String,
    val number: Int,
    val nationality: String,
    val age: Int,
    val academyOrigin: String,
    val pace: Int,
    val racecraft: Int,
    val consistency: Int,
    val wetSkill: Int,
    val tireMgmt: Int,
    val aggression: Int,
    val salaryM: Double,
) {
    val fullName: String get() = "$firstName $lastName"
    val overall: Int get() = ((pace * 0.32) + (racecraft * 0.24) + (consistency * 0.20) + (wetSkill * 0.12) + (tireMgmt * 0.12)).toInt()
}

enum class FeederTier(val label: String) {
    TIER_2("Tier 2"),
    TIER_3("Tier 3"),
}

data class ProspectDriver(
    val id: String,
    val name: String,
    val code: String,
    val nationality: String,
    val age: Int,
    val academyTeamId: String?,
    val feederTier: FeederTier,
    val speed: Int,
    val potential: Int,
    val consistency: Int,
    val marketability: Int,
    val superLicensePoints: Int,
    val feederPoints: Int = 0,
    val feederWins: Int = 0,
    val fundingBackingM: Double = 1.0,
    val loanTargetTeamId: String? = null,
    val scholarshipGranted: Boolean = false,
) {
    val firstName: String get() = name.substringBefore(' ')
    val lastName: String get() = name.substringAfter(' ', name)
    val scoutGrade: String
        get() = when {
            potential >= 93 -> "A+"
            potential >= 88 -> "A"
            potential >= 83 -> "B+"
            potential >= 78 -> "B"
            else -> "C"
        }
}

data class CommercialState(
    val broadcastDealId: String? = "bc_hybrid",
    val titleSponsorId: String? = "sp_veloce",
    val broadcastContractYears: Int = 2,
    val sponsorContractYears: Int = 2,
    val cashReserveM: Double = 45.0,
    val resolvedCrisisIds: List<String> = emptyList(),
    val activeRichCrisisId: String? = null,
    val sillySeasonEvents: List<String> = emptyList(),
    val historicMilestones: List<String> = emptyList(),
    val feederProspects: List<ProspectDriver> = emptyList(),
    val superLicenseThreshold: Int = 40,
    val mandatoryRookieFp1: Boolean = false,
    val scholarshipGrantM: Double = 3.5,
    val graduationHighlights: List<String> = emptyList(),
    val expansionSlotsOpen: Int = 0,
    val expansionApplicants: List<ExpansionApplicant> = emptyList(),
    val customTracks: List<Track> = emptyList(),
    val sprintConfig: SprintConfig = SprintConfig(),
    val lastSprintResult: SprintRaceResult? = null,
    val pendingDraftTeamId: String? = null,
    val hallOfFame: List<HallOfFameInductee> = emptyList(),
    val breakaway: BreakawayState = BreakawayState(),
    val rivalries: List<Rivalry> = emptyList(),
    val pendingPressConference: PressConferenceSession? = null,
    val roundSnapshots: List<RoundSnapshot> = emptyList(),
    val isPreSeasonTestingComplete: Boolean = false,
    val pendingInnovations: List<TechInnovation> = emptyList(),
    val development: DevelopmentState = DevelopmentState(),
    val driverEcosystem: DriverEcosystemState = DriverEcosystemState(),
    val treasury: TreasuryEconomyState = TreasuryEconomyState(),
    val crownJewelWinners: List<CrownJewelWinnerEntry> = emptyList(),
)

enum class HallOfFameTier(val label: String) {
    FIRST_BALLOT_LEGEND("First-Ballot Legend"),
    MODERN_ICON("Modern Icon"),
    CULT_HERO("Cult Hero"),
}

data class HallOfFameInductee(
    val id: String,
    val name: String,
    val nationality: String,
    val discipline: Discipline,
    val retiredYear: Int,
    val totalChampionships: Int,
    val careerWins: Int,
    val careerPodiums: Int,
    val iconicTeam: String,
    val hallOfFameTier: HallOfFameTier,
    val inductionQuote: String,
)
