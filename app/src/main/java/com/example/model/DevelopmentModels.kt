package com.example.model

data class UpgradePackage(
    val id: String,
    val teamId: String,
    val roundDelivered: Int,
    val packageName: String,
    val subsystem: InnovationSubsystem,
    val ratingDelta: Int, // -2 to +6
    val costCapImpact: Double, // $M
    val correlationSuccess: Boolean,
)

data class DevelopmentState(
    val atrHandicapEnabled: Boolean = true,
    val midSeasonEngineFreeze: Boolean = false,
    val atrWindTunnelPercentByTeam: Map<String, Int> = emptyMap(),
    val upgradeHistory: List<UpgradePackage> = emptyList(),
)
