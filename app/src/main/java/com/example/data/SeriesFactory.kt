package com.example.data

import com.example.model.CommissionerArchetype
import com.example.model.CrisisEvent
import com.example.model.Discipline
import com.example.model.IncidentSeverity
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.SeriesPreset
import com.example.model.StartingEra
import kotlin.math.roundToInt

data class StartingMetricsPreview(
    val fanInterest: Int,
    val manufacturerSupport: Int,
    val stewardAuthority: Int,
    val costCapM: Double,
    val tvRevenueM: Double,
)

object SeriesFactory {

    fun previewStartingMetrics(
        discipline: Discipline,
        era: StartingEra,
        archetype: CommissionerArchetype,
    ): StartingMetricsPreview {
        val baseTemplate = StarterDatabase.getRuleTemplate(discipline)
        val baseFan = when (discipline) {
            Discipline.STOCK_CAR -> 82
            Discipline.MOTO_GP -> 84
            Discipline.FORMULA -> 78
            Discipline.ENDURANCE -> 72
            Discipline.RALLY -> 70
        }
        val baseOem = when (discipline) {
            Discipline.ENDURANCE -> 80
            Discipline.MOTO_GP -> 78
            Discipline.FORMULA -> 74
            Discipline.STOCK_CAR -> 76
            Discipline.RALLY -> 72
        }
        val baseSteward = 76
        val capM = era.costCapLimitOverride ?: (baseTemplate.costCapM * era.costCapMultiplier).roundToInt().toDouble().coerceIn(25.0, 220.0)
        val tvM = era.tvRevenueBaseM * when (discipline) {
            Discipline.FORMULA -> 1.0
            Discipline.STOCK_CAR -> 0.85
            Discipline.MOTO_GP -> 0.70
            Discipline.ENDURANCE -> 0.65
            Discipline.RALLY -> 0.45
        }
        return StartingMetricsPreview(
            fanInterest = (baseFan + era.fanModifier + archetype.fanBonus).coerceIn(35, 100),
            manufacturerSupport = (baseOem + era.oemModifier + archetype.oemBonus).coerceIn(35, 100),
            stewardAuthority = (baseSteward + era.stewardAuthorityModifier + archetype.stewardAuthorityBonus).coerceIn(35, 100),
            costCapM = capM,
            tvRevenueM = tvM.roundToInt().toDouble(),
        )
    }

    fun createCustomSeries(
        seriesName: String,
        discipline: Discipline,
        era: StartingEra,
        archetype: CommissionerArchetype,
    ): LeagueState {
        val preset = when (discipline) {
            Discipline.STOCK_CAR -> SeriesPreset.AMERICAN_STOCK_CAR
            Discipline.MOTO_GP -> SeriesPreset.MOTO_GP
            else -> SeriesPreset.GLOBAL_FORMULA
        }
        val baseState = StarterDatabase.createInitialLeague(preset, archetype)
        val template = StarterDatabase.getRuleTemplate(discipline)
        val preview = previewStartingMetrics(discipline, era, archetype)
        val cleanName = seriesName.trim().ifEmpty { template.leagueName }

        val customRules = template.copy(
            leagueName = cleanName,
            discipline = discipline,
            startingEra = era,
            archetype = archetype,
            costCapM = preview.costCapM,
            pointsPreset = if (era == StartingEra.TURBO_80S && discipline == Discipline.FORMULA) {
                era.defaultPointsPreset
            } else {
                template.pointsPreset
            },
            mechanicalFailureRate = (template.mechanicalFailureRate * era.mechanicalFailureMultiplier).coerceIn(0.3, 2.8),
            tireWearMultiplier = (template.tireWearMultiplier * era.tireWearMultiplier).coerceIn(0.6, 1.8),
            sprintWeekends = era == StartingEra.MODERN_STREAMING && template.sprintWeekends,
        )

        val eraNews = PaddockNewsItem(
            id = "news_launch_${era.name.lowercase()}_${System.currentTimeMillis()}",
            roundNumber = 0,
            season = era.startYear,
            category = "INAUGURAL",
            title = "$cleanName Launches in ${era.startYear}",
            body = "${era.label} begins under ${archetype.label} leadership. Starting metrics: Fan ${preview.fanInterest}%, OEM ${preview.manufacturerSupport}%, Authority ${preview.stewardAuthority}.",
            highlightColor = "CYAN",
        )

        val eraCrisis = when (era) {
            StartingEra.TURBO_80S -> CrisisEvent(
                id = "crisis_era_turbo",
                title = "Turbo Boost Limit Rebellion",
                summary = "Factory engineers are running extreme qualifying boost pressures that threaten engine safety across the opening flyaway rounds.",
                severity = IncidentSeverity.MAJOR,
                fanImpact = 6,
                oemImpact = -5,
            )
            StartingEra.MANUFACTURER_00S -> CrisisEvent(
                id = "crisis_era_oem",
                title = "Privateer vs. Factory Budget Rift",
                summary = "Independent teams warn they cannot survive the escalating wind-tunnel and V10 development arms race without spending relief.",
                severity = IncidentSeverity.MODERATE,
                fanImpact = -2,
                oemImpact = 5,
            )
            StartingEra.MODERN_STREAMING -> baseState.activeCrisis
        }

        val adjustedTeams = baseState.teams.map { t ->
            val rawScale = if (era.costCapLimitOverride != null && era == StartingEra.TURBO_80S) era.sponsorCashMultiplier
                else (preview.costCapM / baseState.settings.costCapM.coerceAtLeast(1.0)).coerceIn(0.7, 2.2)
            t.copy(
                budgetM = (t.budgetM * rawScale).roundToInt().toDouble().coerceAtLeast(18.0),
                spendingM = (t.spendingM * rawScale).roundToInt().toDouble().coerceAtLeast(15.0),
            )
        }

        val adjustedCalendar = baseState.calendar.mapIndexed { idx, track ->
            track.copy(
                contractYears = if (idx % 3 == 0) 1 else if (idx % 2 == 0) 2 else 3,
                safetyCarFactor = (track.safetyCarFactor * era.safetyFactorMultiplier).coerceIn(0.35, 2.4),
            )
        }

        return baseState.copy(
            schemaVersion = 2,
            season = era.startYear,
            discipline = discipline,
            startingEra = era,
            archetype = archetype,
            fanInterest = preview.fanInterest,
            manufacturerSupport = preview.manufacturerSupport,
            tvRevenueM = preview.tvRevenueM,
            commissionerReputation = preview.stewardAuthority,
            activeCrisis = eraCrisis,
            settings = customRules,
            teams = adjustedTeams,
            calendar = adjustedCalendar,
            newsFeed = listOf(eraNews) + baseState.newsFeed.drop(1).map { it.copy(season = era.startYear) },
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }
}
