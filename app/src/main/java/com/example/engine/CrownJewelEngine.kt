package com.example.engine

import com.example.model.CrownJewelWinnerEntry
import com.example.model.Driver
import com.example.model.FinaleFormat
import com.example.model.LeagueSettings
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RaceResult
import com.example.model.Track
import kotlin.math.abs

object CrownJewelEngine {

    private val iconicKeywords = listOf(
        "monaco", "monte carlo", "montecarlo", "daytona", "sarthe", "le mans",
        "mugello", "phillip island", "silverstone", "monza", "suzuka", "spa",
        "indianapolis", "indy", "interlagos", "bathurst", "assen", "talladega",
    )

    fun isCrownJewelTrack(track: Track): Boolean {
        if (track.isCrownJewel) return true
        val name = "${track.name} ${track.city}".lowercase()
        return iconicKeywords.any { name.contains(it) }
    }

    fun prestigeRating(track: Track): Int {
        if (track.prestigeRating != 70) return track.prestigeRating.coerceIn(1, 100)
        val name = "${track.name} ${track.city}".lowercase()
        return when {
            name.contains("monaco") || name.contains("monte carlo") || name.contains("sarthe") || name.contains("le mans") -> 99
            name.contains("daytona") || name.contains("indianapolis") || name.contains("monza") -> 96
            name.contains("mugello") || name.contains("phillip island") || name.contains("silverstone") || name.contains("spa") -> 93
            name.contains("suzuka") || name.contains("interlagos") || name.contains("assen") || name.contains("talladega") -> 90
            else -> 68 + (abs(track.id.hashCode()) % 18)
        }
    }

    fun effectiveFinaleFormat(settings: LeagueSettings): FinaleFormat = when {
        settings.finaleFormat != FinaleFormat.STANDARD_POINTS -> settings.finaleFormat
        settings.doublePointsFinale -> FinaleFormat.DOUBLE_POINTS_FINALE
        else -> FinaleFormat.STANDARD_POINTS
    }

    fun applyFinaleFormatVote(state: LeagueState, format: FinaleFormat): Pair<LeagueState, String> {
        val current = effectiveFinaleFormat(state.settings)
        if (current == format) return state to "${format.label} is already ratified."
        val fanDiff = format.fanDelta - current.fanDelta
        val oemDiff = format.oemDelta - current.oemDelta
        val appDiff = format.approvalDelta - current.approvalDelta
        val news = PaddockNewsItem(
            id = "news_finale_${format.name}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "RULEBOOK",
            title = "Finale Format: ${format.label}",
            body = "${format.description} (Fan ${TelemetryFormat.signedInt(fanDiff)}%, OEM ${TelemetryFormat.signedInt(oemDiff)}%, Approval ${TelemetryFormat.signedInt(appDiff)}%).",
            highlightColor = if (format == FinaleFormat.PLAYOFF_FINAL_FOUR) "PURPLE" else "CYAN",
        )
        val updatedSettings = state.settings.copy(
            finaleFormat = format,
            doublePointsFinale = format == FinaleFormat.DOUBLE_POINTS_FINALE,
        )
        val updated = state.copy(
            settings = updatedSettings,
            fanInterest = (state.fanInterest + fanDiff).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemDiff).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + appDiff).coerceIn(10, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to "Ratified Championship Finale: ${format.label}."
    }

    /** Records a Crown Jewel race winner into the Legacy Archive & milestones feed. */
    fun recordCrownJewelWinnerIfApplicable(
        state: LeagueState,
        track: Track,
        result: RaceResult,
    ): LeagueState {
        if (!isCrownJewelTrack(track)) return state
        val winnerRes = result.results.firstOrNull { it.status == "FIN" } ?: result.results.firstOrNull() ?: return state
        val drv = state.drivers.find { it.id == winnerRes.driverId } ?: return state
        val team = state.teams.find { it.id == winnerRes.teamId }
        val prestige = prestigeRating(track)
        val entry = CrownJewelWinnerEntry(
            season = state.season,
            roundNumber = result.roundNumber,
            trackName = track.name,
            driverName = drv.fullName,
            teamShortName = team?.shortName ?: "IND",
            prestigeRating = prestige,
        )
        val milestone = "S${state.season} Crown Jewel: ${drv.fullName} (${entry.teamShortName}) conquered ${track.name} [Prestige $prestige]."
        return state.copy(
            commercial = state.commercial.copy(
                crownJewelWinners = (listOf(entry) + state.commercial.crownJewelWinners).take(24),
                historicMilestones = (listOf(milestone) + state.commercial.historicMilestones).take(28),
            ),
        )
    }

    /**
     * Resolves the World Champion respecting PLAYOFF_FINAL_FOUR (top 4 entering the finale race
     * battle winner-take-all where highest finisher in the final round wins the title).
     */
    fun determineSeasonChampion(state: LeagueState, sortedDrivers: List<Driver>): Driver {
        val fallback = sortedDrivers.first()
        if (effectiveFinaleFormat(state.settings) != FinaleFormat.PLAYOFF_FINAL_FOUR) return fallback
        val finale = state.completedRaces.maxByOrNull { it.roundNumber } ?: return fallback
        val finalePts = finale.results.associate { it.driverId to it.pointsAwarded }
        val topFourIds = state.drivers
            .sortedByDescending { it.seasonPoints - (finalePts[it.id] ?: 0) }
            .take(4)
            .map { it.id }
            .toSet()
        val winnerRes = finale.results
            .filter { it.driverId in topFourIds }
            .minByOrNull { if (it.status == "FIN") it.finalPosition else 100 + it.finalPosition }
            ?: return fallback
        return state.drivers.find { it.id == winnerRes.driverId } ?: fallback
    }
}
