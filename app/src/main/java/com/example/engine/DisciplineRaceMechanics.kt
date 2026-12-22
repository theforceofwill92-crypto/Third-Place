package com.example.engine

import com.example.model.Discipline
import com.example.model.TireCompound
import com.example.model.Track
import com.example.model.TrackFlag
import kotlin.random.Random

/**
 * Discipline-specific simulation modifiers for Formula, Stock Car, Endurance, and Rally.
 */
internal object DisciplineRaceMechanics {

    data class LapDisciplineResult(
        val deltaSeconds: Double,
        val dnfMultiplier: Double,
        val commentaryNote: String? = null,
    )

    fun evaluateLapModifier(
        discipline: Discipline,
        car: SimCar,
        track: Track,
        trackFlag: TrackFlag,
        gapToCarAhead: Double,
        lap: Int,
        totalLaps: Int,
        rng: Random,
    ): LapDisciplineResult {
        if (trackFlag != TrackFlag.GREEN) {
            return LapDisciplineResult(deltaSeconds = 0.0, dnfMultiplier = 0.35)
        }
        return when (discipline) {
            Discipline.FORMULA -> {
                // Undercut advantage on fresh slicks out of the pits
                val undercutBonus = if (car.freshTireLapsLeft > 0 && car.compound != TireCompound.WET) {
                    car.freshTireLapsLeft--
                    -rng.nextDouble(0.75, 1.35)
                } else 0.0
                val degPenalty = if (car.tireLife < 38.0) (38.0 - car.tireLife) * 0.08 else 0.0
                LapDisciplineResult(
                    deltaSeconds = undercutBonus + degPenalty,
                    dnfMultiplier = 1.0,
                    commentaryNote = if (undercutBonus < -1.1) "Undercut flyer for ${car.driver.code} on fresh ${car.compound.displayName}s" else null,
                )
            }

            Discipline.STOCK_CAR -> {
                // Pack drafting slipstream & late-race restart intensity
                val drafting = if (gapToCarAhead in 0.01..1.45) -rng.nextDouble(0.45, 0.85) else 0.0
                val latePack = if (lap >= totalLaps - 6) rng.nextDouble(-0.45, 0.35) else 0.0
                LapDisciplineResult(
                    deltaSeconds = drafting + latePack,
                    dnfMultiplier = 0.90,
                    commentaryNote = if (drafting < -0.75 && rng.nextDouble() < 0.08) "${car.driver.code} surges in the draft pack" else null,
                )
            }

            Discipline.ENDURANCE -> {
                // Multi-class GT/LMP traffic delay + late-race reliability fatigue
                val trafficChance = 0.08 + track.overtakeDifficulty * 0.14
                val trafficLoss = if (rng.nextDouble() < trafficChance) rng.nextDouble(0.65, 2.2) else 0.0
                val fatigue = if (lap > (totalLaps * 0.65)) 1.35 else 0.72
                LapDisciplineResult(
                    deltaSeconds = trafficLoss,
                    dnfMultiplier = fatigue,
                    commentaryNote = if (trafficLoss > 1.85 && rng.nextDouble() < 0.2) "Multi-class traffic holds up ${car.driver.code}" else null,
                )
            }

            Discipline.RALLY -> {
                // Stage-to-stage gravel variance & mechanical attrition
                val stageVar = rng.nextDouble(-1.8, 2.3) * (1.2 - car.driver.consistency / 150.0)
                LapDisciplineResult(
                    deltaSeconds = stageVar,
                    dnfMultiplier = 1.55,
                    commentaryNote = if (stageVar < -1.45 && rng.nextDouble() < 0.2) "Blistering gravel stage split from ${car.driver.code}" else null,
                )
            }

            Discipline.MOTO_GP -> {
                // Lean-angle high-side/low-side risk escalates when tires drop below 42%
                val slipstream = if (gapToCarAhead in 0.01..0.95) -rng.nextDouble(0.35, 0.72) else 0.0
                val tireRiskMult = if (car.tireLife < 42.0) 2.25 else 1.0
                val aggRisk = (car.driver.aggression - 70).coerceAtLeast(0) * 0.018
                val kneeSave = rng.nextDouble() < 0.04 && car.tireLife < 55.0
                LapDisciplineResult(
                    deltaSeconds = slipstream + (if (kneeSave) 0.55 else 0.0),
                    dnfMultiplier = (1.15 + aggRisk) * tireRiskMult,
                    commentaryNote = when {
                        kneeSave -> "Massive elbow save by ${car.driver.code} at full lean angle!"
                        slipstream < -0.62 && rng.nextDouble() < 0.14 -> "${car.driver.code} slingshots out of the slipstream"
                        else -> null
                    },
                )
            }
        }
    }
}
