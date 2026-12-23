package com.example.model

data class Rivalry(
    val id: String,
    val driverAId: String,
    val driverBId: String,
    val intensity: Int, // 0-100
    val originEvent: String,
    val isTeammateCivilWar: Boolean = false,
    val headToHeadA: Int = 0,
    val headToHeadB: Int = 0,
) {
    val isBoilingPoint: Boolean get() = intensity >= 70
}

enum class RainIntensity(val label: String) {
    DRY("DRY"),
    DRIZZLE("DRIZZLE"),
    DOWNPOUR("DOWNPOUR"),
    MONSOON("MONSOON"),
}

data class WeatherRadarState(
    val trackWetness: Int = 0, // 0-100
    val rainIntensity: RainIntensity = RainIntensity.DRY,
    val incomingRainEtaLaps: Int? = null,
    val forecastWetness: List<Int> = listOf(0, 0, 0, 0, 0),
    val crossoverAlert: String? = null,
)

enum class PressConferenceStance(val label: String) {
    PR_DIPLOMAT("PR Diplomat"),
    BOX_OFFICE("Box-Office Promoter"),
    IRON_FIST("Iron-Fist Regulator"),
}

data class PressConferenceOption(
    val stance: PressConferenceStance,
    val label: String,
    val quoteResponse: String,
    val approvalDelta: Int,
    val fanDelta: Int,
    val oemDelta: Int,
    val tvDeltaM: Double,
    val moralePenaltyDriverIds: List<String> = emptyList(),
)

data class PressConferenceQuestion(
    val id: String,
    val speakerName: String,
    val speakerRole: String,
    val topic: String,
    val quote: String,
    val options: List<PressConferenceOption>,
)

data class PressConferenceSession(
    val id: String,
    val roundNumber: Int,
    val trackName: String,
    val headlineReason: String,
    val questions: List<PressConferenceQuestion>,
)
