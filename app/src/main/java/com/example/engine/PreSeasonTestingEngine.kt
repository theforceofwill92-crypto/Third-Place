package com.example.engine

import com.example.model.Discipline
import com.example.model.InnovationStatus
import com.example.model.InnovationSubsystem
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.TechInnovation
import com.example.model.TestingDayType
import com.example.model.TestingLeaderboardRow
import kotlin.random.Random

object PreSeasonTestingEngine {

    private fun innovationCatalog(discipline: Discipline): List<Triple<String, InnovationSubsystem, String>> = when (discipline) {
        Discipline.FORMULA -> listOf(
            Triple("Dual-Axis Steering (DAS)", InnovationSubsystem.AERO, "Pulling the steering column adjusts front toe angle live to optimize tire warmup."),
            Triple("Blown Diffuser Floor", InnovationSubsystem.AERO, "Exhaust plumes route through sidepod ducts to seal the floor for massive cornering grip."),
            Triple("Active Aero Nose Flap", InnovationSubsystem.POWER_UNIT, "Flexing nose vane reduces straight-line drag above 290 km/h under high load."),
        )
        Discipline.MOTO_GP -> listOf(
            Triple("Rear Ride-Height Squat Device", InnovationSubsystem.AERO, "Hydraulically lowers the tail exiting hairpins to suppress wheelies and boost launch."),
            Triple("Swingarm Ground-Effect Spoon", InnovationSubsystem.AERO, "Channels cool air beneath the rear tire while generating subtle downforce at lean."),
            Triple("Counter-Rotating Crank Spec", InnovationSubsystem.RELIABILITY, "Unconventional inertia layout cuts chatter and extends rear grip over full race distance."),
        )
        Discipline.STOCK_CAR -> listOf(
            Triple("Skewed Rear Diffuser Strakes", InnovationSubsystem.AERO, "Asymmetric strake angles generate free sideforce through banked 1.5-mile turns."),
            Triple("Variable Camber Suspension", InnovationSubsystem.AERO, "Rear link geometry shifts dynamically under compression to maximize contact patch."),
            Triple("High-Flow Bypass Cooling Flap", InnovationSubsystem.POWER_UNIT, "Blanks radiator intake on straights while opening automatically inside drafting packs."),
        )
        Discipline.ENDURANCE -> listOf(
            Triple("Active Hybrid Regen Map", InnovationSubsystem.POWER_UNIT, "Predictive GPS torque fill deploys electric boost earlier out of slow chicanes."),
            Triple("Low-Drag Flexi Tailplane", InnovationSubsystem.AERO, "High-speed aeroelastic trim cuts drag on long endurance straights without losing corner stability."),
            Triple("Thermal Brake Duct Venting", InnovationSubsystem.RELIABILITY, "Directs waste heat cleanly away from carbon rotors to extend 24-hour stint durability."),
        )
        Discipline.RALLY -> listOf(
            Triple("Anti-Lag Turbo Bypass", InnovationSubsystem.POWER_UNIT, "Aggressive wastegate spark timing keeps peak boost locked through tight switchbacks."),
            Triple("Variable Camber Suspension", InnovationSubsystem.RELIABILITY, "Adaptive strut mounts soak up gravel ruts while sharpening tarmac turn-in."),
            Triple("Active Center Diff Valve", InnovationSubsystem.AERO, "Electronic torque-bias shift anticipates loose crests before wheelspin develops."),
        )
    }

    fun generateInnovations(state: LeagueState, seed: Long = state.season * 31L + state.teams.size): List<TechInnovation> {
        val rng = Random(seed)
        val templates = innovationCatalog(state.discipline)
        val candidateTeams = state.teams.shuffled(rng).take(templates.size)
        return templates.mapIndexed { idx, (title, subsystem, desc) ->
            val team = candidateTeams.getOrNull(idx) ?: state.teams.first()
            TechInnovation(
                id = "innov_${state.season}_${idx}_${team.id}",
                teamId = team.id,
                title = title,
                subsystem = subsystem,
                ratingBoost = rng.nextInt(4, 10),
                controversyLevel = rng.nextInt(58, 96),
                status = InnovationStatus.PENDING_RULING,
                description = desc,
            )
        }
    }

    fun ensureSeeded(state: LeagueState): LeagueState {
        if (state.commercial.pendingInnovations.isNotEmpty()) return state
        val generated = generateInnovations(state)
        return state.copy(commercial = state.commercial.copy(pendingInnovations = generated))
    }

    fun simulateTestingDay(state: LeagueState, day: TestingDayType): List<TestingLeaderboardRow> {
        val rng = Random(state.season * 17L + day.ordinal * 131L + state.teams.size)
        val baseLap = state.calendar.firstOrNull()?.baseLapSeconds ?: 84.0
        val dayOffset = when (day) {
            TestingDayType.DAY_1_SHAKEDOWN -> 2.1
            TestingDayType.DAY_2_LONGRUN -> 1.15
            TestingDayType.DAY_3_GLORY -> -0.25
        }
        val avgOverall = state.teams.map { it.carOverall }.average().takeIf { !it.isNaN() } ?: 85.0

        return state.teams.map { team ->
            val leadDriver = state.drivers.filter { it.teamId == team.id }.maxByOrNull { it.overall }
            val sandbagging = day != TestingDayType.DAY_3_GLORY && team.carOverall >= avgOverall + 2.0 && rng.nextDouble() < 0.65
            val sandbagPenalty = if (sandbagging) rng.nextDouble(0.85, 1.65) else 0.0
            val paceDelta = (92.0 - team.carOverall) * 0.14 + sandbagPenalty + rng.nextDouble(-0.35, 0.45)
            val redFlags = if (team.reliability < 84 && rng.nextDouble() < 0.45) 1 else if (rng.nextDouble() < 0.14) 1 else 0
            val baseLaps = when (day) {
                TestingDayType.DAY_1_SHAKEDOWN -> rng.nextInt(42, 74)
                TestingDayType.DAY_2_LONGRUN -> rng.nextInt(82, 134)
                TestingDayType.DAY_3_GLORY -> rng.nextInt(54, 92)
            }
            TestingLeaderboardRow(
                teamId = team.id,
                driverCode = leadDriver?.code ?: "TST",
                teamName = team.shortName,
                primaryColorHex = team.primaryColorHex,
                fastestLapSec = (baseLap + dayOffset + paceDelta).coerceAtLeast(18.0),
                totalLaps = (baseLaps - redFlags * 18).coerceAtLeast(16),
                redFlags = redFlags,
                sandbaggingSuspicion = sandbagging,
            )
        }.sortedBy { it.fastestLapSec }
    }

    fun resolveInnovation(state: LeagueState, innovationId: String, ruling: InnovationStatus): LeagueState {
        val seeded = ensureSeeded(state)
        val innov = seeded.commercial.pendingInnovations.find { it.id == innovationId } ?: return seeded
        if (innov.status != InnovationStatus.PENDING_RULING) return seeded

        val boostApplied = when (ruling) {
            InnovationStatus.LEGALIZED -> innov.ratingBoost
            InnovationStatus.PHASE_OUT_5 -> (innov.ratingBoost / 2).coerceAtLeast(2)
            else -> 0
        }
        val updatedTeams = seeded.teams.map { t ->
            if (t.id != innov.teamId) t
            else when {
                boostApplied > 0 && innov.subsystem == InnovationSubsystem.AERO -> t.copy(aero = (t.aero + boostApplied).coerceIn(65, 99))
                boostApplied > 0 && innov.subsystem == InnovationSubsystem.POWER_UNIT -> t.copy(powerUnit = (t.powerUnit + boostApplied).coerceIn(65, 99))
                boostApplied > 0 -> t.copy(reliability = (t.reliability + boostApplied).coerceIn(65, 99))
                ruling == InnovationStatus.BANNED -> t.copy(sponsorSatisfaction = (t.sponsorSatisfaction - 6).coerceIn(30, 100))
                else -> t
            }
        }
        val (repShift, fanShift, oemShift) = when (ruling) {
            InnovationStatus.LEGALIZED -> Triple(-2, 3, -3)
            InnovationStatus.BANNED -> Triple(4, -1, -2)
            InnovationStatus.PHASE_OUT_5 -> Triple(2, 2, 1)
            else -> Triple(0, 0, 0)
        }
        val updatedInnovs = seeded.commercial.pendingInnovations.map {
            if (it.id == innovationId) it.copy(status = ruling) else it
        }
        val tmName = updatedTeams.find { it.id == innov.teamId }?.shortName ?: "Team"
        val news = PaddockNewsItem(
            id = "news_innov_${innov.id}",
            roundNumber = 0,
            season = seeded.season,
            category = "TECH DIRECTIVE",
            title = "${innov.title}: ${ruling.label}",
            body = "$tmName loophole (${innov.subsystem.label}) ruled ${ruling.label.lowercase()}${if (boostApplied > 0) " (+$boostApplied rating)." else " — stripped before Round 1."}",
            highlightColor = when (ruling) { InnovationStatus.LEGALIZED -> "GREEN"; InnovationStatus.BANNED -> "RED"; else -> "AMBER" },
        )
        return seeded.copy(
            teams = updatedTeams,
            commissionerReputation = (seeded.commissionerReputation + repShift).coerceIn(10, 100),
            fanInterest = (seeded.fanInterest + fanShift).coerceIn(30, 100),
            manufacturerSupport = (seeded.manufacturerSupport + oemShift).coerceIn(25, 100),
            commercial = seeded.commercial.copy(pendingInnovations = updatedInnovs),
            newsFeed = (listOf(news) + seeded.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun completeTesting(state: LeagueState): LeagueState {
        val news = PaddockNewsItem(
            id = "news_test_done_${state.season}",
            roundNumber = 0,
            season = state.season,
            category = "TESTING",
            title = "${state.season} Pre-Season Testing Complete",
            body = "All technical directives ratified. Grid is locked for Round 1.",
            highlightColor = "CYAN",
        )
        return state.copy(
            commercial = state.commercial.copy(isPreSeasonTestingComplete = true),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun resetForNewSeason(state: LeagueState): LeagueState = state.copy(
        commercial = state.commercial.copy(
            isPreSeasonTestingComplete = false,
            pendingInnovations = generateInnovations(state),
        ),
    )
}
