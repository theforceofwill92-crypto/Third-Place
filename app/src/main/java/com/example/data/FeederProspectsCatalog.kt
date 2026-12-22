package com.example.data

import com.example.model.Discipline
import com.example.model.FeederTier
import com.example.model.LeagueState
import com.example.model.ProspectDriver

/**
 * Discipline-aware feeder series naming and 24-prospect starter database across Tier 2 and Tier 3.
 */
object FeederProspectsCatalog {

    fun tierName(discipline: Discipline, tier: FeederTier): String = when (discipline) {
        Discipline.FORMULA -> if (tier == FeederTier.TIER_2) "Formula 2" else "Formula 3"
        Discipline.STOCK_CAR -> if (tier == FeederTier.TIER_2) "Xfinity Series" else "Craftsman Truck Series"
        Discipline.ENDURANCE -> if (tier == FeederTier.TIER_2) "LMP2 / GT3 Pro" else "GT4 Cup"
        Discipline.RALLY -> if (tier == FeederTier.TIER_2) "WRC2" else "Junior WRC"
        Discipline.MOTO_GP -> if (tier == FeederTier.TIER_2) "Moto2" else "Moto3"
    }

    private data class SeedSpec(
        val id: String, val name: String, val code: String, val nat: String, val age: Int,
        val teamSlot: Int?, val loanSlot: Int?, val tier: FeederTier,
        val spd: Int, val pot: Int, val con: Int, val mkt: Int, val sl: Int, val fundM: Double,
    )

    private val seeds: List<SeedSpec> = listOf(
        // TIER 2 (12 prospects)
        SeedSpec("fp_01", "Luca Bellini", "BEL", "ITA", 19, 0, null, FeederTier.TIER_2, 85, 95, 81, 82, 36, 1.8),
        SeedSpec("fp_02", "Callum Mercer", "MER", "GBR", 20, 1, 6, FeederTier.TIER_2, 84, 92, 83, 79, 32, 2.4),
        SeedSpec("fp_03", "Haruto Watanabe", "WAT", "JPN", 21, 2, null, FeederTier.TIER_2, 83, 89, 84, 80, 40, 3.1),
        SeedSpec("fp_04", "Tomasz Kowalski", "KOW", "POL", 22, null, null, FeederTier.TIER_2, 79, 77, 76, 74, 28, 8.8),
        SeedSpec("fp_05", "Diego Castellano", "CAS", "ESP", 20, 3, 7, FeederTier.TIER_2, 82, 88, 80, 81, 30, 2.9),
        SeedSpec("fp_06", "Noah Lindqvist", "LNQ", "SWE", 19, 4, null, FeederTier.TIER_2, 83, 93, 79, 77, 26, 1.2),
        SeedSpec("fp_07", "Devon Brooks", "BRK", "USA", 21, 5, 8, FeederTier.TIER_2, 81, 86, 82, 88, 34, 4.5),
        SeedSpec("fp_08", "Amir Mansour", "MAN", "UAE", 22, null, null, FeederTier.TIER_2, 77, 75, 74, 79, 24, 9.5),
        SeedSpec("fp_09", "Chloe Beaumont", "BEA", "FRA", 20, 1, 9, FeederTier.TIER_2, 82, 90, 81, 86, 29, 2.1),
        SeedSpec("fp_10", "Rafael Monteiro", "MON", "BRA", 21, 0, null, FeederTier.TIER_2, 80, 85, 78, 84, 40, 5.2),
        SeedSpec("fp_11", "Joon-Ho Kang", "KNG", "KOR", 20, 2, 8, FeederTier.TIER_2, 81, 87, 83, 78, 25, 3.6),
        SeedSpec("fp_12", "Finn O'Sullivan", "OSU", "IRL", 22, null, null, FeederTier.TIER_2, 78, 80, 77, 72, 22, 6.4),
        // TIER 3 (12 prospects)
        SeedSpec("fp_13", "Soren Halvorsen", "HAL", "NOR", 17, 0, null, FeederTier.TIER_3, 78, 94, 74, 72, 14, 0.9),
        SeedSpec("fp_14", "Maya Al-Rashid", "ALR", "SAU", 18, 4, null, FeederTier.TIER_3, 76, 89, 75, 80, 12, 5.5),
        SeedSpec("fp_15", "Giacomo Conti", "CNT", "ITA", 18, 3, 9, FeederTier.TIER_3, 77, 87, 76, 71, 16, 1.5),
        SeedSpec("fp_16", "Ethan McAllister", "MCA", "CAN", 19, null, null, FeederTier.TIER_3, 75, 81, 74, 75, 10, 4.8),
        SeedSpec("fp_17", "Kenji Fujimoto", "FUJ", "JPN", 18, 2, null, FeederTier.TIER_3, 77, 91, 73, 76, 18, 1.4),
        SeedSpec("fp_18", "Bram Vermeulen", "VRM", "NED", 17, 1, null, FeederTier.TIER_3, 78, 93, 72, 73, 15, 1.1),
        SeedSpec("fp_19", "Klara Nowak", "NWK", "CZE", 18, 5, null, FeederTier.TIER_3, 75, 86, 76, 74, 11, 2.2),
        SeedSpec("fp_20", "Santiago Herrera", "HRR", "MEX", 19, null, null, FeederTier.TIER_3, 74, 79, 71, 81, 14, 7.6),
        SeedSpec("fp_21", "Leo Deschamps", "DES", "FRA", 18, 6, null, FeederTier.TIER_3, 76, 85, 74, 72, 13, 1.9),
        SeedSpec("fp_22", "Zane Pillay", "PIL", "RSA", 19, 7, null, FeederTier.TIER_3, 75, 84, 75, 70, 9, 2.6),
        SeedSpec("fp_23", "Oliver Lindholm", "LND", "FIN", 16, null, null, FeederTier.TIER_3, 76, 95, 70, 74, 6, 0.7),
        SeedSpec("fp_24", "Tyson Vance", "VNC", "USA", 18, 8, null, FeederTier.TIER_3, 74, 82, 73, 83, 12, 6.2),
    )

    private val motoSeeds: List<SeedSpec> = listOf(
        SeedSpec("mp_01", "Matteo Corsi", "CRS", "ITA", 20, 0, null, FeederTier.TIER_2, 84, 94, 80, 82, 34, 1.4),
        SeedSpec("mp_02", "Alvaro Serrano", "SRN", "ESP", 21, 1, null, FeederTier.TIER_2, 83, 91, 82, 80, 32, 1.8),
        SeedSpec("mp_03", "Riku Takahashi", "TKH", "JPN", 20, 4, null, FeederTier.TIER_2, 82, 89, 81, 84, 29, 2.2),
        SeedSpec("mp_04", "David Alonso-Gil", "ALG", "COL", 18, 2, null, FeederTier.TIER_3, 79, 95, 76, 86, 18, 1.1),
        SeedSpec("mp_05", "Ivan Ortola", "ORT", "ESP", 19, 3, null, FeederTier.TIER_3, 78, 88, 77, 74, 16, 1.3),
        SeedSpec("mp_06", "Angel Piqueras", "PQR", "ESP", 18, 5, null, FeederTier.TIER_3, 77, 90, 75, 78, 14, 0.9),
    )

    fun createProspects(state: LeagueState): List<ProspectDriver> {
        val teamIds = state.teams.map { it.id }
        val pool = if (state.discipline == Discipline.MOTO_GP) motoSeeds else seeds
        return pool.map { s ->
            ProspectDriver(
                id = s.id,
                name = s.name,
                code = s.code,
                nationality = s.nat,
                age = s.age,
                academyTeamId = s.teamSlot?.let { teamIds.getOrNull(it % teamIds.size) },
                feederTier = s.tier,
                speed = s.spd,
                potential = s.pot,
                consistency = s.con,
                marketability = s.mkt,
                superLicensePoints = s.sl,
                fundingBackingM = s.fundM,
                loanTargetTeamId = s.loanSlot?.let { teamIds.getOrNull(it % teamIds.size) },
            )
        }
    }

    fun ensureSeeded(state: LeagueState): List<ProspectDriver> =
        state.commercial.feederProspects.ifEmpty { createProspects(state) }
}
