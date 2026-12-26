package com.example.data

import com.example.model.CrisisChoice
import com.example.model.Discipline
import com.example.model.IncidentSeverity
import com.example.model.RichCrisisScenario

data class DisciplineCrisisEvent(
    val id: String,
    val discipline: Discipline,
    val category: String,
    val title: String,
    val summary: String,
    val severity: IncidentSeverity,
    val choices: List<CrisisChoice>,
) {
    fun toRichCrisisScenario(): RichCrisisScenario = RichCrisisScenario(
        id = id,
        category = "${discipline.shortLabel} • $category",
        title = title,
        summary = summary,
        severity = severity,
        choices = choices,
    )
}

/**
 * Discipline-specific commissioner crisis expansion containing 4 MotoGP and 4 World Rally events.
 */
object DisciplineCrisisExpansion {

    val events: List<DisciplineCrisisEvent> = listOf(
        DisciplineCrisisEvent(
            id = "mgp_ride_height_loophole",
            discipline = Discipline.MOTO_GP,
            category = "TECHNICAL",
            title = "Mechanical Rear Ride-Height Loophole",
            summary = "Rival factories protest a mechanical cable linkage dropping the rear suspension out of corners to bypass electronic ride-height bans.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("ban_midseason", "Ban the Linkage Immediately", "STRICT", 5, 6, -9, 2.0, "Enforces the spirit of the rules; the innovating factory fumes."),
                CrisisChoice("allow_until_winter", "Allow Until Next Season Rules Reset", "DEFER", -3, -4, 7, 0.0, "Avoids mid-season upheaval while rivals complain about fairness."),
                CrisisChoice("open_spec_design", "Publish Blueprints for All Teams", "OPEN SPEC", 4, 5, -4, 1.0, "Levels the mechanical playing field across the MotoGP grid."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "mgp_concession_sandbag",
            discipline = Discipline.MOTO_GP,
            category = "POLITICAL",
            title = "Concession Threshold Manipulation",
            summary = "Telemetry suggests a struggling OEM deliberately parked its bike on the final lap to stay below the Rank D concession podium cutoff and keep unlimited private testing.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("strip_concessions", "Revoke Rank D Testing Privileges", "STRICT", 7, 4, -8, 0.0, "Protects competitive integrity against tactical sandbagging."),
                CrisisChoice("switch_to_laptime", "Tie Concessions to Qualifying Pace", "REFORM", 4, 2, 3, 1.0, "Replaces easy-to-game podium cutoffs with raw pace metrics."),
                CrisisChoice("dismiss_allegation", "Accept Mechanical Excuse", "LENIENT", -6, -6, 4, -1.0, "Keeps factory relations calm but fuels paddock cynicism."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "mgp_tire_pressure_dq",
            discipline = Discipline.MOTO_GP,
            category = "SAFETY",
            title = "Front Tire Minimum Pressure Row",
            summary = "Half the top ten finished below the mandatory minimum front tire pressure after riding in clean air instead of hot slipstream turbulence.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("enforce_time_penalties", "Hand Out Post-Race 16-Second Penalties", "LITERAL", 3, -10, -4, -3.0, "Rulebook upheld, though reshuffled results anger trackside fans."),
                CrisisChoice("lower_threshold", "Cut Required Laps in Spec Window", "PRAGMATIC", 2, 5, 6, 1.0, "Gives riders breathing room without undermining safety checks."),
                CrisisChoice("supplier_redesign", "Order Emergency Casing Revision", "SAFETY", 5, 4, 2, -2.0, "Addresses the root thermal sensitivity for the rest of the year."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "mgp_satellite_orders",
            discipline = Discipline.MOTO_GP,
            category = "POLITICAL",
            title = "Satellite Team Contract Ultimatum",
            summary = "An independent satellite squad threatens to switch bike suppliers mid-contract after a factory boss allegedly ordered them not to pass the works title contender.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("independent_clause", "Mandate Anti-Interference Clauses", "PROTECT", 6, 8, -7, 3.0, "Defends pure racing independence; works bosses push back."),
                CrisisChoice("stay_out_of_leases", "Treat Bike Leases as Private Contracts", "HANDS OFF", -5, -6, 6, -1.0, "Avoids legal battles while critics blast factory dominance."),
                CrisisChoice("subsidize_spec_bike", "Co-Fund Current-Spec Satellite Parts", "INVEST", 4, 6, 1, -3.0, "Closes the hardware gap and steadies independent grid entries."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "ral_spectator_stage_cancel",
            discipline = Discipline.RALLY,
            category = "SAFETY",
            title = "Crowd Control Breach on Signature Stage",
            summary = "Thousands of spectators climbed past safety tape onto the outside of a blind crest minutes before the first rally car is due to launch.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("cancel_stage", "Cancel the Stage Immediately", "SAFETY", 8, -7, 2, -4.0, "Zero tolerance for crowd danger, though broadcasters lose prime airtime."),
                CrisisChoice("delay_and_clear", "Delay 45 Minutes for Police Sweep", "CONTROL", 3, 6, 1, 2.0, "Saves the iconic stage safely after marshals restore perimeters."),
                CrisisChoice("run_virtual_chicane", "Insert Temporary Slow Zone Over Crest", "COMPROMISE", 1, -2, -3, 0.0, "Cuts crest speeds while leaving crews frustrated by rhythm disruption."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "ral_road_order_tactics",
            discipline = Discipline.RALLY,
            category = "SPORTING",
            title = "Deliberate Check-In Lateness to Sweep Gravel",
            summary = "Title contenders intentionally arrived late at a time control to incur tiny penalties and avoid sweeping loose gravel first on the road.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("qualifying_stage_pick", "Replace Order with Shakedown Picks", "REFORM", 5, 7, 4, 2.0, "Adds exciting shakedown stakes and removes time-control gamesmanship."),
                CrisisChoice("escalate_late_penalties", "Triple Time-Control Lateness Fines", "STRICT", 4, 2, -5, 0.0, "Deters intentional lateness swiftly with steep sporting penalties."),
                CrisisChoice("preserve_tradition", "Keep Classic Championship Road Order", "CLASSIC", -2, -3, 2, 0.0, "Protects heritage format even as sweeping complaints continue."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "ral_hybrid_battery_fault",
            discipline = Discipline.RALLY,
            category = "TECHNICAL",
            title = "Spec Hybrid Unit Service-Park Lockdown",
            summary = "A high-voltage warning light forced mechanics to quarantine two top-class rally cars for 30 minutes, threatening their restart eligibility.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("allow_non_hybrid_run", "Permit Combustion-Only Restart", "PRAGMATIC", 4, 6, 3, 2.0, "Keeps star crews fighting in front of fans without electrical risk."),
                CrisisChoice("enforce_safety_park", "Retire Both Cars for Full Inspection", "SAFETY", 6, -8, -6, -4.0, "Follows strict high-voltage protocol at heavy sporting cost."),
                CrisisChoice("audit_spec_supplier", "Freeze Spec Hybrid Costs & Penalty Waivers", "FAIRNESS", 2, 3, 5, -1.0, "Shields teams from supplier reliability faults going forward."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "ral_sunday_points_split",
            discipline = Discipline.RALLY,
            category = "SPORTING",
            title = "Backlash Over Sunday-Only Points System",
            summary = "Saturday's rally leader cruised at half-throttle to save tires for Sunday bonus points, leaving fans confused when the runner-up scored more points overall.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("reward_overall_winner", "Guarantee Overall Winner Top Score", "MERIT", 6, 9, 3, 2.0, "Restores intuitive championship logic cheered by rally purists."),
                CrisisChoice("keep_sunday_sprint", "Keep Aggressive Sunday TV Format", "BROADCAST", -4, -3, -2, 4.0, "Prioritizes late-weekend broadcast drama despite sporting backlash."),
                CrisisChoice("power_stage_only", "Revert to Classic Points + Power Stage", "CLASSIC", 5, 6, 2, 0.0, "Simplifies scoring immediately while retaining finale excitement."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "end_bop_sandbag_leak",
            discipline = Discipline.ENDURANCE,
            category = "TECHNICAL",
            title = "Leaked BoP Sandbagging Memo",
            summary = "A leaked engineering chat shows a factory hypercar team deliberately lifting on long straights during test days to dodge pre-race weight ballast.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("emergency_ballast", "Add +18 kg Emergency Ballast", "STRICT", 6, 7, -8, 2.0, "Immediate deterrence applauded by fans and rival garages."),
                CrisisChoice("freeze_bop_table", "Refuse Pre-Race BoP Edits", "STABLE", -4, -6, 4, -2.0, "Preserves homologation predictability but fuels outrage over sandbagging."),
                CrisisChoice("torque_sensor_audit", "Mandate Live Driveshaft Torque Audits", "TECH FIX", 7, 4, 2, 0.0, "Replaces guesswork BoP protests with real-time power telemetry."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "end_night_safety_car",
            discipline = Discipline.ENDURANCE,
            category = "SAFETY",
            title = "Four-Hour Fog Safety Car Procession",
            summary = "Thick overnight fog blankets the back straight during the flagship endurance round, keeping the field circulating behind safety cars for hours.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("hold_under_caution", "Keep Running Behind Safety Cars", "CAUTIOUS", 3, -7, 2, -3.0, "Protects clock timing while overnight viewers tune out."),
                CrisisChoice("red_flag_pause", "Red-Flag Until Visibility Clears", "SAFETY", 5, 6, 1, 2.0, "Resets cleanly for sunrise racing once fog lifts."),
                CrisisChoice("slow_zone_sector", "Run Local Slow Zone in Fog Sector", "ADAPTIVE", 2, 4, -3, 1.0, "Keeps most of the circuit green, though crews question visibility variance."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "end_multiclass_incident",
            discipline = Discipline.ENDURANCE,
            category = "SPORTING",
            title = "Prototype vs. GT Traffic Feud",
            summary = "The overall race leader wrecked while diving past an amateur GT driver at a fast kink, triggering calls to split prototypes and GT cars onto separate weekends.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("defend_multiclass", "Keep Multi-Class Grid Intact", "HERITAGE", 4, 8, -2, 3.0, "Preserves endurance racing's signature weaving drama."),
                CrisisChoice("raise_bronze_standard", "Tighten Amateur Driver Licensing", "QUALITY", 5, 2, 5, -3.0, "Raises closing-speed safety at the cost of gentleman-driver entry fees."),
                CrisisChoice("blue_flag_mandate", "Enforce Strict Blue-Flag Yield Rule", "ORDER", 1, -3, 4, 0.0, "Clears traffic swiftly for prototypes while dimming GT battles."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "end_pit_stop_refuel_ban",
            discipline = Discipline.ENDURANCE,
            category = "TECHNICAL",
            title = "Simultaneous Tire & Fuel Pit Proposal",
            summary = "Teams lobby to let mechanics change all four tires during refueling instead of waiting until fuel stops finish, cutting pit times in half.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("approve_fast_stops", "Allow Simultaneous Tire & Fuel Work", "SPEED", -3, 8, 6, 3.0, "Electric pit choreography dazzles fans despite higher fire risk."),
                CrisisChoice("keep_staggered_stops", "Keep Staggered Safety Sequence", "SAFETY", 6, -2, -2, 0.0, "Protects crew safety with predictable pit-lane pacing."),
                CrisisChoice("cap_crew_over_wall", "Allow It With Fewer Over-Wall Crew", "BALANCED", 4, 4, 2, 1.0, "Speeds stops responsibly while reducing crowded pit-box exposure."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "stk_overtime_wreckfest",
            discipline = Discipline.STOCK_CAR,
            category = "SPORTING",
            title = "Quadruple Overtime Wreckfest Backlash",
            summary = "Four straight green-white-checkered restart attempts wiped out half the lead lap and pushed the live broadcast 55 minutes past its TV window.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("unlimited_overtime", "Keep Unlimited Green-Flag Finishes", "CHAOS", -3, 9, -6, 4.0, "Guarantees wild sprint finishes even as teams burn spare chassis."),
                CrisisChoice("cap_two_attempts", "Cap Overtime at Two Attempts", "DISCIPLINE", 5, -6, 6, 1.0, "Reins in crash bills and TV overruns at the cost of dramatic restarts."),
                CrisisChoice("single_file_restarts", "Switch Overtime to Single-File Restarts", "CLEAN", 4, 2, 4, 0.0, "Cuts late-race pileups while preserving green-flag duels."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "stk_spec_part_tampering",
            discipline = Discipline.STOCK_CAR,
            category = "TECHNICAL",
            title = "Modified Spec Underbody Penalty Appeal",
            summary = "Post-race laser inspection caught a powerhouse team altering a sealed spec underbody panel by two millimeters to gain rear downforce.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("uphold_massive_penalty", "Uphold Point Deduction & Crew Suspension", "STRICT", 8, 5, -7, 1.0, "Sends an unmistakable message defending spec-part parity."),
                CrisisChoice("reduce_to_fine", "Convert Point Hit to Record Cash Fine", "LENIENT", -5, -4, 5, 0.0, "Keeps the title race intact, drawing cries of favoritism."),
                CrisisChoice("tighten_prerace_scan", "Impound Spec Panels Before Qualifying", "SYSTEM", 5, 3, 1, 0.0, "Shuts down tampering loopholes cleanly before cars hit the oval."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "stk_short_track_tire_falloff",
            discipline = Discipline.STOCK_CAR,
            category = "SPORTING",
            title = "Extreme Short-Track Tire Falloff Debate",
            summary = "A softer compound shredded cords in 40 laps, producing wild comers-and-goers passing—along with complaints from drivers who want predictable grip.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("double_down_soft", "Bring the Same Soft Tire Everywhere", "SHOWTIME", 4, 10, 2, 4.0, "Creates thrilling tire-management duels celebrated by fans."),
                CrisisChoice("revert_durable_tire", "Return to Durable Hard Compound", "CONSERVATIVE", 2, -8, 3, -2.0, "Prevents cord blowouts but leads to freight-train racing."),
                CrisisChoice("add_option_compound", "Give Teams Two Sets of Soft Option Tires", "STRATEGY", 6, 7, 4, 2.0, "Rewards bold pit calls with high-drama late-stint passing."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "stk_charter_revenue_boycott",
            discipline = Discipline.STOCK_CAR,
            category = "POLITICAL",
            title = "Team Owner Charter Revenue Boycott",
            summary = "Team owners skip the mandatory pre-race marketing summit to demand permanent franchise charters and a larger slice of the new media contract.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("grant_permanent_charters", "Grant Permanent Charters + Revenue Bump", "CONCEDE", 3, 4, 8, -4.0, "Secures long-term owner peace at the cost of league margin."),
                CrisisChoice("open_grid_threat", "Threaten Open Non-Chartered Entries", "HARDLINE", 4, -3, -9, 1.0, "Reasserts series leverage while risking a bitter team standoff."),
                CrisisChoice("tie_bonus_to_ratings", "Offer Ratings-Linked Bonus Pool", "ALIGN", 6, 5, 4, 2.0, "Links owner payouts directly to growing broadcast viewership."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "frm_flexi_wing_load_test",
            discipline = Discipline.FORMULA,
            category = "TECHNICAL",
            title = "High-Speed Front Wing Flex Video",
            summary = "Onboard nose-cam footage shows the championship leader's front wing flattening sharply past 280 km/h while still passing static garage load tests.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("midseason_load_hike", "Double Static Load Test Weights Immediately", "STRICT", 6, 5, -8, 1.0, "Cracks down on aero elasticity mid-season; leading engineers protest."),
                CrisisChoice("marker_camera_audit", "Mandate FIA Laser Tracking Dots First", "AUDIT", 4, 2, 2, 0.0, "Gathers objective high-speed deflection telemetry before rewriting tests."),
                CrisisChoice("defer_to_next_year", "Honor Static Test Results Until Next Season", "STABLE", -4, -5, 6, 0.0, "Respects existing homologation while rivals cry foul over aero gains."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "frm_track_limits_backlog",
            discipline = Discipline.FORMULA,
            category = "SPORTING",
            title = "1,200 Track-Limits Lap Deletions After Flag",
            summary = "Stewards are buried under over a thousand white-line breach reports from a fast final corner, threatening to scramble the race result five hours after the podium.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("install_gravel_strip", "Order Temporary Gravel Trap Before Next Visit", "CLASSIC", 7, 9, 3, 2.0, "Natural track boundaries end endless white-line protests for good."),
                CrisisChoice("audit_every_breach", "Process Every Lap Deletion Overnight", "LITERAL", 0, -10, -4, -3.0, "Enforces the letter of the law while frustrating fans awaiting final results."),
                CrisisChoice("cap_warning_strikes", "Switch to Five Strikes + Automated Loop Sensors", "TECH FIX", 5, 6, 4, 1.0, "Cuts steward backlog immediately with transparent live tracking."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "frm_engine_oil_burn_loophole",
            discipline = Discipline.FORMULA,
            category = "TECHNICAL",
            title = "Auxiliary Oil-Tank Combustion Trick",
            summary = "Rival engine bosses claim a works manufacturer burns high-additive lubricant during qualifying laps to gain an extra 20 horsepower without breaching fuel-flow limits.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("seal_oil_tanks", "Cap Oil Consumption at 0.3L per 100 km", "STRICT", 7, 4, -7, 0.0, "Shuts down combustion-oil loopholes swiftly across the entire grid."),
                CrisisChoice("freeze_spec_lubricants", "Require Pre-Season Chemical Approval of All Oils", "REFORM", 5, 3, 2, 0.0, "Closes exotic-additive workarounds cleanly before future cycles."),
                CrisisChoice("reject_protest", "Dismiss Protest Without Teardown", "HANDS OFF", -6, -5, 5, -1.0, "Avoids costly engine teardowns while suspicion lingers in the paddock."),
            ),
        ),
        DisciplineCrisisEvent(
            id = "frm_heat_index_cockpit",
            discipline = Discipline.FORMULA,
            category = "SAFETY",
            title = "Extreme Humidity Cockpit Heat Crisis",
            summary = "Trackside wet-bulb readings pass the emergency heat threshold during a night street race, leaving multiple drivers dizzy in parc ferme after finishing.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("mandate_cooling_vest", "Mandate Active Cockpit Cooling Kits Next Round", "WELFARE", 8, 4, -2, 1.0, "Driver association hails urgent thermal protection standards."),
                CrisisChoice("shorten_race_distance", "Cut Race Distance by 15% on Heat-Alert Rounds", "SAFETY", 4, -5, 2, -2.0, "Lowers heat exhaustion risk while disappointing long-race ticket holders."),
                CrisisChoice("shift_night_slot", "Move Start Time Two Hours Later for Broadcast", "COOLER SLOT", 3, 5, 3, 3.0, "Drops ambient temperatures while capturing prime late-night viewers."),
            ),
        ),
    )

    val asRichScenarios: List<RichCrisisScenario> by lazy {
        events.map { it.toRichCrisisScenario() }
    }

    fun forDiscipline(discipline: Discipline): List<DisciplineCrisisEvent> =
        events.filter { it.discipline == discipline }

    fun disciplineById(id: String?): Discipline? =
        if (id == null) null else events.find { it.id == id }?.discipline
}
