package com.example.engine

import com.example.data.MediaAndTracksCatalog
import com.example.model.FinancialLedgerEntry
import com.example.model.GrowthInitiative
import com.example.model.LeagueState
import com.example.model.MarketRegion
import com.example.model.PaddockNewsItem
import com.example.model.PrizeDistributionModel
import com.example.model.RegionalMarket
import com.example.model.Track
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

object TreasuryEconomyEngine {

    val initiativesCatalog: List<GrowthInitiative> = listOf(
        GrowthInitiative(
            id = "init_docuseries",
            title = "Streaming Docuseries",
            subtitle = "Behind-the-scenes global access. Huge North America surge; traditionalists wary.",
            costM = 24.0,
            targetRegion = MarketRegion.NORTH_AMERICA,
            fanBaseGainM = 28.0,
            growthTrendDelta = 6,
            tvDealGainM = 18.0,
            fanInterestDelta = 7,
            approvalDelta = -3,
            tag = "MEDIA",
        ),
        GrowthInitiative(
            id = "init_youth_tickets",
            title = "Youth Ticket Subsidies",
            subtitle = "Under-25 grandstand discounts across European heritage venues.",
            costM = 14.0,
            targetRegion = MarketRegion.EUROPE,
            fanBaseGainM = 16.0,
            growthTrendDelta = 3,
            tvDealGainM = 6.0,
            fanInterestDelta = 4,
            approvalDelta = 3,
            tag = "ACCESS",
        ),
        GrowthInitiative(
            id = "init_fan_festivals",
            title = "Global Fan Festivals",
            subtitle = "Live downtown show-car demos and simulator zones in Asia-Pacific hubs.",
            costM = 18.0,
            targetRegion = MarketRegion.ASIA_PACIFIC,
            fanBaseGainM = 22.0,
            growthTrendDelta = 5,
            tvDealGainM = 12.0,
            fanInterestDelta = 5,
            approvalDelta = 2,
            tag = "GLOBAL",
        ),
        GrowthInitiative(
            id = "init_mea_academy",
            title = "Middle East Broadcast Hub",
            subtitle = "Night-race telemetry studio and regional sponsorship activation.",
            costM = 16.0,
            targetRegion = MarketRegion.MIDDLE_EAST,
            fanBaseGainM = 11.0,
            growthTrendDelta = 4,
            tvDealGainM = 14.0,
            fanInterestDelta = 2,
            approvalDelta = 2,
            tag = "OEM",
        ),
        GrowthInitiative(
            id = "init_sam_tour",
            title = "South America Heritage Tour",
            subtitle = "Grassroots karting clinics and free-to-air highlight packages.",
            costM = 12.0,
            targetRegion = MarketRegion.SOUTH_AMERICA,
            fanBaseGainM = 14.0,
            growthTrendDelta = 4,
            tvDealGainM = 7.0,
            fanInterestDelta = 3,
            approvalDelta = 3,
            tag = "HERITAGE",
        ),
    )

    fun defaultMarkets(tvRevenueM: Double): List<RegionalMarket> {
        val base = (tvRevenueM / 5.0).coerceAtLeast(35.0)
        return listOf(
            RegionalMarket(MarketRegion.EUROPE, 182.0, 2, (base * 1.45).round1()),
            RegionalMarket(MarketRegion.NORTH_AMERICA, 94.0, 7, (base * 1.15).round1()),
            RegionalMarket(MarketRegion.ASIA_PACIFIC, 148.0, 6, (base * 1.05).round1()),
            RegionalMarket(MarketRegion.MIDDLE_EAST, 42.0, 5, (base * 0.85).round1()),
            RegionalMarket(MarketRegion.SOUTH_AMERICA, 76.0, 3, (base * 0.55).round1()),
        )
    }

    fun getMarkets(state: LeagueState): List<RegionalMarket> =
        state.commercial.treasury.regionalMarkets.ifEmpty { defaultMarkets(state.tvRevenueM) }

    fun ensureSeeded(state: LeagueState): LeagueState {
        val tr = state.commercial.treasury
        if (tr.regionalMarkets.isNotEmpty() && tr.financialLedger.isNotEmpty()) return state
        val markets = tr.regionalMarkets.ifEmpty { defaultMarkets(state.tvRevenueM) }
        val seedLedger = tr.financialLedger.ifEmpty {
            listOf(
                FinancialLedgerEntry(0, "Opening Treasury Reserve", state.commercial.cashReserveM, "INCOME"),
                FinancialLedgerEntry(0, "Annual Broadcast Rights Pool", (state.tvRevenueM * 0.12).round1(), "INCOME"),
                FinancialLedgerEntry(0, "Title Sponsor Upfront", (MediaAndTracksCatalog.findTitleSponsor(state.commercial.titleSponsorId)?.annualFeeM ?: 38.0).let { (it * 0.25).round1() }, "INCOME"),
                FinancialLedgerEntry(0, "Safety & Medical Operations", -8.5, "EXPENSE"),
            )
        }
        return state.copy(
            commercial = state.commercial.copy(
                treasury = tr.copy(regionalMarkets = markets, financialLedger = seedLedger),
            ),
        )
    }

    fun setPrizeModel(state: LeagueState, model: PrizeDistributionModel): Pair<LeagueState, String> {
        val tr = state.commercial.treasury
        if (tr.prizeModel == model) return state to "${model.label} is already active."
        val prev = tr.prizeModel
        val oemDiff = model.oemDelta - prev.oemDelta
        val appDiff = model.approvalDelta - prev.approvalDelta
        val fanDiff = model.fanDelta - prev.fanDelta
        val news = PaddockNewsItem(
            id = "news_prize_${model.name}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "ECONOMY",
            title = "Prize Model: ${model.label}",
            body = "${model.description} (OEM ${TelemetryFormat.signedInt(oemDiff)}, Approval ${TelemetryFormat.signedInt(appDiff)}, Fan ${TelemetryFormat.signedInt(fanDiff)}).",
            highlightColor = if (model == PrizeDistributionModel.EQUAL_FRANCHISE_SPLIT) "GREEN" else "AMBER",
        )
        val updated = state.copy(
            manufacturerSupport = (state.manufacturerSupport + oemDiff).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + appDiff).coerceIn(10, 100),
            fanInterest = (state.fanInterest + fanDiff).coerceIn(35, 100),
            commercial = state.commercial.copy(
                treasury = tr.copy(prizeModel = model, regionalMarkets = getMarkets(state)),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to "Switched prize distribution to ${model.label}."
    }

    fun launchInitiative(state: LeagueState, initiativeId: String): Pair<LeagueState, String> {
        val init = initiativesCatalog.find { it.id == initiativeId } ?: return state to "Initiative not found."
        val tr = state.commercial.treasury
        if (init.id in tr.launchedInitiativeIds) return state to "${init.title} already funded this cycle."
        if (state.commercial.cashReserveM < init.costM) {
            return state to "Need ${TelemetryFormat.moneyM(init.costM)} in Treasury (have ${TelemetryFormat.moneyM(state.commercial.cashReserveM)})."
        }
        val updatedMarkets = getMarkets(state).map { m ->
            if (m.region == init.targetRegion) {
                m.copy(
                    fanBaseMillions = (m.fanBaseMillions + init.fanBaseGainM).round1(),
                    growthTrend = (m.growthTrend + init.growthTrendDelta).coerceIn(-10, 15),
                    tvDealValueM = (m.tvDealValueM + init.tvDealGainM).round1(),
                )
            } else m
        }
        val entry = FinancialLedgerEntry(
            round = state.activeRoundNumber,
            label = "Growth: ${init.title} (${init.targetRegion.code})",
            amountM = -init.costM,
            category = "EXPENSE",
        )
        val news = PaddockNewsItem(
            id = "news_init_${init.id}_${state.season}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "GROWTH",
            title = "Launched: ${init.title}",
            body = "+${init.fanBaseGainM}M fans in ${init.targetRegion.label}, TV rights +${TelemetryFormat.moneyM(init.tvDealGainM)}/yr (Fan ${TelemetryFormat.signedInt(init.fanInterestDelta)}%, Approval ${TelemetryFormat.signedInt(init.approvalDelta)}%).",
            highlightColor = "CYAN",
        )
        val updated = state.copy(
            fanInterest = (state.fanInterest + init.fanInterestDelta).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + init.approvalDelta).coerceIn(10, 100),
            tvRevenueM = (state.tvRevenueM + init.tvDealGainM).coerceIn(90.0, 750.0),
            commercial = state.commercial.copy(
                cashReserveM = max(0.0, (state.commercial.cashReserveM - init.costM).round1()),
                treasury = tr.copy(
                    regionalMarkets = updatedMarkets,
                    financialLedger = (listOf(entry) + tr.financialLedger).take(40),
                    launchedInitiativeIds = tr.launchedInitiativeIds + init.id,
                ),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        return updated to "Funded ${init.title} (-${TelemetryFormat.moneyM(init.costM)})."
    }

    /** Computes team-by-team share ($M) of the season Constructor Prize Pool based on active PrizeDistributionModel. */
    fun computePrizePoolShares(
        totalPoolM: Double,
        teamCount: Int,
        model: PrizeDistributionModel,
    ): List<Double> {
        if (teamCount <= 0) return emptyList()
        val rawWeights = when (model) {
            PrizeDistributionModel.TOP_HEAVY_HERITAGE -> List(teamCount) { idx ->
                when (idx) { 0 -> 28.0; 1 -> 18.0; 2 -> 13.0; else -> max(2.2, 8.0 * 0.78.pow(idx - 2)) }
            }
            PrizeDistributionModel.BALANCED_MERIT -> List(teamCount) { idx -> (teamCount - idx + 2.5) }
            PrizeDistributionModel.EQUAL_FRANCHISE_SPLIT -> List(teamCount) { 1.0 }
        }
        val sum = rawWeights.sum().coerceAtLeast(1.0)
        return rawWeights.map { (totalPoolM * (it / sum)).round1() }
    }

    /** Records per-round hosting fee, broadcast installment, sponsor drip, safety ops & Crown Jewel bonus into ledger. */
    fun recordPostRaceCashflow(
        state: LeagueState,
        track: Track,
        roundNumber: Int,
        isCrownJewel: Boolean,
    ): LeagueState {
        val tr = state.commercial.treasury
        val markets = getMarkets(state)
        val hosting = (track.hostingFeeM * 0.35).round1()
        val crownBonus = if (isCrownJewel) (hosting * 0.25 + 6.5).round1() else 0.0
        val sponsorInstall = ((MediaAndTracksCatalog.findTitleSponsor(state.commercial.titleSponsorId)?.annualFeeM ?: 38.0) / state.totalActiveRounds.coerceAtLeast(6)).round1()
        val safetyOps = -if (isCrownJewel) 5.5 else 3.8
        val newEntries = buildList {
            if (crownBonus > 0.0) add(FinancialLedgerEntry(roundNumber, "Crown Jewel Bonus (${track.name})", crownBonus, "INCOME"))
            add(FinancialLedgerEntry(roundNumber, "Hosting Fee (${track.name})", hosting, "INCOME"))
            add(FinancialLedgerEntry(roundNumber, "Title Sponsor Installment", sponsorInstall, "INCOME"))
            add(FinancialLedgerEntry(roundNumber, "Safety & Medical Operations", safetyOps, "EXPENSE"))
        }
        val netDelta = hosting + crownBonus + sponsorInstall + safetyOps
        return state.copy(
            tvRevenueM = (state.tvRevenueM + if (isCrownJewel) 4.5 else 0.0).coerceIn(90.0, 750.0),
            commercial = state.commercial.copy(
                cashReserveM = max(0.0, (state.commercial.cashReserveM + netDelta).round1()),
                treasury = tr.copy(
                    regionalMarkets = markets,
                    financialLedger = (newEntries + tr.financialLedger).take(40),
                ),
            ),
        )
    }

    /** Records end-of-season Constructor Prize Pool & Feeder Series Grant expenses and resets annual initiatives. */
    fun recordSeasonEndLedger(state: LeagueState, totalPoolM: Double, feederGrantM: Double): LeagueState {
        val tr = state.commercial.treasury
        val entries = listOf(
            FinancialLedgerEntry(state.completedRaces.size, "S${state.season} Prize Pool (${tr.prizeModel.shortLabel})", -totalPoolM.round1(), "EXPENSE"),
            FinancialLedgerEntry(state.completedRaces.size, "S${state.season} Feeder Series Grants", -feederGrantM.round1(), "EXPENSE"),
        )
        val refreshedMarkets = getMarkets(state).map { m ->
            val factor = 1.0 + (m.growthTrend / 100.0) * 0.45
            m.copy(fanBaseMillions = (m.fanBaseMillions * factor).coerceAtLeast(10.0).round1())
        }
        return state.copy(
            commercial = state.commercial.copy(
                cashReserveM = max(15.0, (state.commercial.cashReserveM - feederGrantM).round1()),
                treasury = tr.copy(
                    regionalMarkets = refreshedMarkets,
                    financialLedger = (entries + tr.financialLedger).take(40),
                    launchedInitiativeIds = emptyList(),
                ),
            ),
        )
    }

    private fun Double.round1(): Double = (this * 10.0).roundToInt() / 10.0
}
