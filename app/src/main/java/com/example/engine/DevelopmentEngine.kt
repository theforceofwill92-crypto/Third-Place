package com.example.engine

import com.example.model.Discipline
import com.example.model.InnovationSubsystem
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.UpgradePackage
import kotlin.math.roundToInt
import kotlin.random.Random

object DevelopmentEngine {

    private fun packageNames(discipline: Discipline, subsystem: InnovationSubsystem): List<String> = when (subsystem) {
        InnovationSubsystem.AERO -> when (discipline) {
            Discipline.MOTO_GP -> listOf("Carbon Swingarm & Aero Fairing", "Tri-Plane Front Winglet Pack", "Ground-Effect Underbody Scoop")
            Discipline.STOCK_CAR -> listOf("Low-Drag Nose Splitter Trim", "Rear Diffuser Vortex Strakes", "High-Speed Side Skirt Package")
            else -> listOf("Sidepod & Floor Edge Overhaul", "High-Downforce Beam Wing Spec", "Venturi Tunnel Re-Profile")
        }
        InnovationSubsystem.POWER_UNIT -> listOf("Spec-2 Hybrid Combustion Upgrade", "ERS Harvesting Software Rev B", "Low-Friction Turbo Manifold")
        InnovationSubsystem.RELIABILITY -> listOf("Reinforced Gearbox Sync Pack", "Carbon Cooling Louvre Kit", "Ceramic Thermal Exhaust Liner")
    }

    fun computeSlidingAtrMap(state: LeagueState): Map<String, Int> {
        val ranked = LeagueGovernanceEngine.getConstructorStandings(state)
        if (ranked.isEmpty()) return emptyMap()
        if (!state.commercial.development.atrHandicapEnabled) {
            return ranked.associate { it.id to 100 }
        }
        val denom = (ranked.size - 1).coerceAtLeast(1)
        return ranked.mapIndexed { idx, team ->
            val pct = (70 + (idx.toDouble() / denom.toDouble()) * 45.0).roundToInt().coerceIn(70, 115)
            team.id to pct
        }.toMap()
    }

    fun getAtrPercent(state: LeagueState, teamId: String): Int {
        val dev = state.commercial.development
        if (!dev.atrHandicapEnabled) return 100
        return dev.atrWindTunnelPercentByTeam[teamId] ?: computeSlidingAtrMap(state)[teamId] ?: 100
    }

    fun toggleAtrHandicap(state: LeagueState, enabled: Boolean): LeagueState {
        val nextDev = state.commercial.development.copy(atrHandicapEnabled = enabled)
        val interim = state.copy(commercial = state.commercial.copy(development = nextDev))
        val newMap = computeSlidingAtrMap(interim)
        val news = PaddockNewsItem(
            id = "news_atr_${System.currentTimeMillis() % 10000}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "R&D / ATR",
            title = if (enabled) "Sliding-Scale ATR Activated" else "ATR Wind-Tunnel Caps Lifted",
            body = if (enabled) "70%–115% wind-tunnel/dyno sliding scale enforced based on standings." else "All constructors granted equal 100% aero testing allocation.",
            highlightColor = if (enabled) "CYAN" else "AMBER",
        )
        return interim.copy(
            commercial = interim.commercial.copy(development = nextDev.copy(atrWindTunnelPercentByTeam = newMap)),
            fanInterest = (state.fanInterest + if (enabled) 2 else -1).coerceIn(30, 100),
            manufacturerSupport = (state.manufacturerSupport + if (enabled) -1 else 3).coerceIn(25, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun toggleEngineFreeze(state: LeagueState, frozen: Boolean): LeagueState {
        val nextDev = state.commercial.development.copy(midSeasonEngineFreeze = frozen)
        val news = PaddockNewsItem(
            id = "news_freeze_${System.currentTimeMillis() % 10000}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "ENGINE FREEZE",
            title = if (frozen) "Mid-Season PU Freeze Enacted" else "Power Unit Freeze Lifted",
            body = if (frozen) "Power unit performance upgrades halted to curb runaway R&D costs." else "OEMs cleared to deploy mid-season combustion and hybrid upgrades.",
            highlightColor = if (frozen) "AMBER" else "GREEN",
        )
        return state.copy(
            commercial = state.commercial.copy(development = nextDev),
            fanInterest = (state.fanInterest + if (frozen) 1 else 2).coerceIn(30, 100),
            manufacturerSupport = (state.manufacturerSupport + if (frozen) -4 else 4).coerceIn(25, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun processBetweenRoundUpgrades(state: LeagueState): LeagueState {
        val dev = state.commercial.development
        val round = state.completedRaces.size
        if (round <= 0) return state
        val rng = Random(state.season * 97L + round * 31L)
        val isSummerBreak = round == (state.totalActiveRounds / 2).coerceAtLeast(2)
        val updatedAtr = if (isSummerBreak || dev.atrWindTunnelPercentByTeam.isEmpty()) computeSlidingAtrMap(state) else dev.atrWindTunnelPercentByTeam

        val newsList = mutableListOf<PaddockNewsItem>()
        if (isSummerBreak && dev.atrHandicapEnabled) {
            newsList.add(
                PaddockNewsItem(
                    id = "news_atr_reset_${state.season}_$round",
                    roundNumber = round,
                    season = state.season,
                    category = "ATR RESET",
                    title = "Mid-Season Wind-Tunnel Reset",
                    body = "Sliding-scale ATR allocations (70%–115%) recalculated from Constructor standings.",
                    highlightColor = "CYAN",
                ),
            )
        }

        val capLimit = state.settings.costCapM
        val isEuroPush = round in 2..(state.totalActiveRounds - 1)
        val newPackages = mutableListOf<UpgradePackage>()
        val updatedTeams = state.teams.map { team ->
            val headroom = (capLimit - team.spendingM).coerceAtLeast(0.0)
            val atrPct = updatedAtr[team.id] ?: 100
            val chance = (if (isEuroPush) 0.24 else 0.14) * (atrPct / 100.0)
            if (headroom < 2.2 || newPackages.size >= 2 || rng.nextDouble() > chance) return@map team

            val allowedSubsystems = buildList {
                add(InnovationSubsystem.AERO)
                add(InnovationSubsystem.RELIABILITY)
                if (!dev.midSeasonEngineFreeze) add(InnovationSubsystem.POWER_UNIT)
            }
            val subsystem = allowedSubsystems.random(rng)
            val cost = rng.nextDouble(2.0, minOf(6.2, headroom)).let { (it * 10.0).roundToInt() / 10.0 }
            val correlationSuccess = rng.nextDouble() >= 0.18 // 18% wind-tunnel correlation failure risk
            val delta = if (correlationSuccess) rng.nextInt(1, 5) else if (rng.nextBoolean()) 0 else -1
            val pkgName = packageNames(state.discipline, subsystem).random(rng)
            val pkg = UpgradePackage(
                id = "upg_${state.season}_r${round}_${team.id}",
                teamId = team.id,
                roundDelivered = round,
                packageName = pkgName,
                subsystem = subsystem,
                ratingDelta = delta,
                costCapImpact = cost,
                correlationSuccess = correlationSuccess,
            )
            newPackages.add(pkg)
            newsList.add(
                PaddockNewsItem(
                    id = "news_${pkg.id}",
                    roundNumber = round,
                    season = state.season,
                    category = if (correlationSuccess) "R&D UPGRADE" else "CORRELATION FAIL",
                    title = "${team.shortName}: $pkgName",
                    body = if (correlationSuccess) {
                        "${subsystem.label} +$delta rating (${TelemetryFormat.moneyM(cost)} cap spend)."
                    } else {
                        "Wind-tunnel mismatch! ${subsystem.label} $delta gain despite ${TelemetryFormat.moneyM(cost)} spend."
                    },
                    highlightColor = if (correlationSuccess) "GREEN" else "RED",
                ),
            )
            when (subsystem) {
                InnovationSubsystem.AERO -> team.copy(aero = (team.aero + delta).coerceIn(65, 99), spendingM = team.spendingM + cost)
                InnovationSubsystem.POWER_UNIT -> team.copy(powerUnit = (team.powerUnit + delta).coerceIn(65, 99), spendingM = team.spendingM + cost)
                InnovationSubsystem.RELIABILITY -> team.copy(reliability = (team.reliability + delta).coerceIn(65, 99), spendingM = team.spendingM + cost)
            }
        }

        return state.copy(
            teams = updatedTeams,
            commercial = state.commercial.copy(
                development = dev.copy(
                    atrWindTunnelPercentByTeam = updatedAtr,
                    upgradeHistory = (newPackages + dev.upgradeHistory).take(24),
                ),
            ),
            newsFeed = (newsList + state.newsFeed).take(30),
        )
    }
}
