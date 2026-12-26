package com.example.data

import com.example.model.CrisisChoice
import com.example.model.IncidentSeverity
import com.example.model.RichCrisisScenario
import kotlin.random.Random

/**
 * Library of 20 realistic motorsport commissioner crisis events, each offering
 * 3 distinct choices with numeric impacts on Approval, Fan Interest, OEM Support, and TV Revenue.
 */
object CrisisLibrary {

    val allScenarios: List<RichCrisisScenario> = listOf(
        RichCrisisScenario(
            id = "flexi_wing", category = "SCRUTINEERING", title = "Illegal Flexi-Wing & Fuel-Flow Loophole",
            summary = "Post-race laser scans caught a front-runner using aero deflection and intermittent fuel-flow pulsing.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("fw_dsq", "Disqualify & Issue Tech Directive", "STRICT", 7, 5, -9, 2.0, "Zero-tolerance stance praised by fans; factories furious."),
                CrisisChoice("fw_fine", "Confidential Fine & Fix by Next Round", "COMPROMISE", -3, -5, 6, 4.0, "Quietly preserves the title fight but sparks fan conspiracy theories."),
                CrisisChoice("fw_allow", "Legalize Concept for All Teams", "OPEN RULES", 2, 3, 2, -1.5, "Evens the field long term while costing teams emergency R&D cash."),
            ),
        ),
        RichCrisisScenario(
            id = "tire_delamination", category = "SAFETY", title = "Tire Supplier Delamination Crisis",
            summary = "High-speed kerb loads blistered left-rear sidewalls during practice, risking catastrophic blowouts.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("td_chicane", "Install Emergency Chicane", "SAFE", 6, -4, 4, -2.0, "Protects drivers but ruins iconic high-speed corners."),
                CrisisChoice("td_stints", "Mandate 18-Lap Maximum Stints", "TACTICAL", 4, 5, 2, 3.5, "Forces chaotic 3-stop strategy thriller safely."),
                CrisisChoice("td_run", "Keep Layout & Advise Teams", "HIGH RISK", -9, 2, -6, -8.0, "Severe safety backlash from drivers and sponsors."),
            ),
        ),
        RichCrisisScenario(
            id = "oem_breakaway", category = "POLITICS", title = "OEM Breakaway Series Threat",
            summary = "Three leading works manufacturers threatened to launch a rival championship over cost caps and revenue split.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("ob_concede", "Grant Works Concorde Concessions", "PACIFY", -4, -3, 12, -10.0, "Peace secured with factories at the expense of commercial control."),
                CrisisChoice("ob_stand", "Hold Firm & Court Privateers", "DEFY", 6, 7, -11, 5.0, "Fans cheer defending the sport's soul; OEM stock wobbles."),
                CrisisChoice("ob_summit", "Create Joint Technical Steering Board", "DIPLOMACY", 3, 1, 6, 3.0, "Balanced coalition keeps everyone at the negotiating table."),
            ),
        ),
        RichCrisisScenario(
            id = "rain_farce", category = "RACE CONTROL", title = "Rain-Soaked 2-Lap Farce Race",
            summary = "Monsoon visibility stopped the Grand Prix after two Safety Car laps, yet half-points were awarded.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("rf_refund", "Void Points & Subsidize Refunds", "INTEGRITY", 8, 9, -4, -12.0, "Historic goodwill gesture heals angry trackside crowd."),
                CrisisChoice("rf_half", "Uphold Half-Points Rulebook", "LITERAL", -7, -10, 3, 2.0, "Avoids legal challenges while infuriating global viewers."),
                CrisisChoice("rf_rework", "Enforce 25% Green-Lap Minimum", "REFORM", 5, 4, 1, 4.0, "Closes the sporting loophole immediately for future races."),
            ),
        ),
        RichCrisisScenario(
            id = "crashgate", category = "INTEGRITY", title = "Deliberate Caution 'Crashgate' Scandal",
            summary = "Leaked radio transcripts suggest a team ordered its second car into the wall to gift a teammate track position.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("cg_ban", "Suspend Principal & Strip Win", "CLEANUP", 10, 7, -7, 5.0, "Restores credibility and dominates sports headlines."),
                CrisisChoice("cg_probation", "Heavy Fine & 2-Year Probation", "SOFT", -6, -6, 3, -3.0, "Critics claim the punishment doesn't fit the crime."),
                CrisisChoice("cg_void", "Throw Out Entire Team Season Points", "NUCLEAR", 5, 8, -12, -4.0, "Shocking precedent thrills outrage fans but scares investors."),
            ),
        ),
        RichCrisisScenario(
            id = "cost_cap_catering", category = "FINANCE", title = "Cost Cap Catering & Accounting Breach",
            summary = "Auditors flagged a title contender $4.2M over the cap after misclassifying catering and hospitality staff.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("cc_points", "Deduct 20 Constructor Points", "HARSH", 6, 4, -8, 1.5, "Sends unmistakable message on financial integrity."),
                CrisisChoice("cc_aero", "Cut 10% Wind-Tunnel Time + $7M Fine", "MEASURED", 5, 1, -2, 3.0, "Widely seen as proportionate technical enforcement."),
                CrisisChoice("cc_waive", "Accept 'Accepted Breach' Apology", "LENIENT", -5, -7, 5, 0.0, "Rivals mock the weak penalty and demand rule clarity."),
            ),
        ),
        RichCrisisScenario(
            id = "star_media_boycott", category = "MEDIA", title = "Star Driver Refuses Media & Hearings",
            summary = "The championship leader skipped mandatory press conferences and a steward summons in protest of fines.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("sm_grid", "Enforce 3-Place Grid Drop", "AUTHORITY", 5, -4, -2, 1.0, "Protects official governance at the cost of fan pushback."),
                CrisisChoice("sm_dialogue", "Host Live Unfiltered Townhall", "PR PIVOT", 4, 8, 2, 7.5, "Turns controversy into massive streaming engagement."),
                CrisisChoice("sm_fine", "Issue Suspended $250k Fine", "ROUTINE", 1, -1, 1, 0.0, "De-escalates tensions without rewarding the boycott."),
            ),
        ),
        RichCrisisScenario(
            id = "manhole_failure", category = "TRACK SAFETY", title = "Street Circuit Manhole Cover Failure",
            summary = "A loose drain cover ripped open a car's floor in FP1, cancelling running and stranding paying fans.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("mh_weld", "Weld All Covers & Run Late Night", "GRIT", 4, 3, 2, 4.0, "Broadcast window saved after dramatic overnight repair."),
                CrisisChoice("mh_refund", "Cancel Friday & Refund Day Passes", "RESPECT", 6, 5, -2, -6.5, "Expensive call that earns praise for prioritizing fans."),
                CrisisChoice("mh_press", "Blame Promoter & Fine Circuit", "HARDLINE", 2, -2, 1, 5.0, "Shifts liability cleanly but strains venue relations."),
            ),
        ),
        RichCrisisScenario(
            id = "aero_espionage", category = "LEGAL", title = "Rival Aero IP & Blueprint Leak",
            summary = "An engineer moved between title rivals allegedly carrying confidential CAD files of the underfloor diffuser.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("ae_audit", "Independent Code Audit & Freeze", "THOROUGH", 7, 2, 3, 1.0, "Eliminates suspicion of stolen IP fairly."),
                CrisisChoice("ae_fine", "Record $25M Fine & Keep Cars Racing", "COMMERCIAL", -2, 1, -5, 8.0, "Protects grid count while leaving bitterness in the paddock."),
                CrisisChoice("ae_garden", "Double Mandatory Gardening Leave", "REFORM", 4, -1, 4, 0.0, "Tightens future hiring mobility across all teams."),
            ),
        ),
        RichCrisisScenario(
            id = "pit_unsafe_release", category = "SAFETY", title = "Pit Lane Unsafe Release Cluster",
            summary = "Three near-collisions in a crowded pit lane left mechanics scrambling during a Safety Car rush.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("pr_limit", "Cut Pit Speed Limit by 20 km/h", "CAUTIOUS", 5, -3, 1, -1.0, "Safer lane but slightly dulls pit undercut battles."),
                CrisisChoice("pr_sensor", "Mandate Auto-Release Light Sensors", "TECH FIX", 6, 2, -2, 2.0, "Modernizes crew safety across the grid."),
                CrisisChoice("pr_pen", "Triple Fines for Unsafe Releases", "DETERRENT", 3, 1, -3, 1.5, "Simple enforcement pushes risk back onto teams."),
            ),
        ),
        RichCrisisScenario(
            id = "biofuel_pushback", category = "SUSTAINABILITY", title = "Biofuel Mandate Engine Pushback",
            summary = "Independent engine builders claim next year's 100% synthetic fuel mandate is causing severe knock and fires.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("bf_delay", "Delay Mandate by 12 Months", "PRAGMATIC", -2, 3, 7, -3.5, "Protects reliability; green sponsors express concern."),
                CrisisChoice("bf_subsidy", "Pool Shared Fuel Development Fund", "UNITY", 5, 2, 4, -5.0, "Keeps sustainability pledge on schedule smoothly."),
                CrisisChoice("bf_enforce", "Hold Deadline & Permit Extra Units", "BOLD", 4, 4, -5, 4.5, "Champions innovation while accepting higher DNF drama."),
            ),
        ),
        RichCrisisScenario(
            id = "quali_tow_farce", category = "SPORTING", title = "Qualifying Tow & Blocking Farce",
            summary = "Half the grid crawled in the final sector hunting slipstreams and missed the checkered flag together.",
            severity = IncidentSeverity.MINOR,
            choices = listOf(
                CrisisChoice("qt_delta", "Enforce Minimum Out-Lap Delta", "ORDER", 6, 4, 2, 2.0, "Restores clean flying laps for TV viewers."),
                CrisisChoice("qt_shoot", "Trial Single-Car Superpole", "FORMAT", 2, 7, -1, 6.0, "Fans love pure one-shot drama; teams gripe on track evolution."),
                CrisisChoice("qt_fine", "Penalize Only Blocking Leaders", "MINIMAL", -2, -3, 1, 0.0, "Leaves underlying game-theory mess unresolved."),
            ),
        ),
        RichCrisisScenario(
            id = "race_director_exit", category = "GOVERNANCE", title = "Race Director Resigns Mid-Season",
            summary = "After relentless media scrutiny, the veteran Race Director stepped down three days before a major GP.",
            severity = IncidentSeverity.MAJOR,
            choices = listOf(
                CrisisChoice("rd_rotate", "Install Dual Rotating Directors", "MODERN", 3, -2, 2, -1.0, "Spreads workload but risks inconsistent penalty calls."),
                CrisisChoice("rd_vet", "Fast-Track Former Driver Steward", "FAN PICK", 7, 8, 3, 4.0, "Brings racing empathy and instant paddock credibility."),
                CrisisChoice("rd_exec", "Personally Chair Race Control", "POWER PLAY", 4, 2, -4, 3.0, "Shows decisive leadership but raises conflict-of-interest talk."),
            ),
        ),
        RichCrisisScenario(
            id = "sprint_boycott", category = "FORMAT", title = "Teams Threaten Sprint Boycott",
            summary = "Midfield squads claim sprint crash bills destroy cost caps and refuse to field spare chassis.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("sb_allow", "Add $1.5M Sprint Crash Allowance", "PRACTICAL", 5, 3, 5, -2.5, "Preserves extra TV product while soothing budgets."),
                CrisisChoice("sb_cut", "Cut Sprint Schedule in Half", "COMPROMISE", 1, -5, 6, -7.0, "Teams relieved; broadcasters push back on lost sessions."),
                CrisisChoice("sb_bonus", "Double Sprint Prize Payouts", "INCENTIVE", 3, 5, 4, 5.0, "Turns Saturday races into a prized cash grab."),
            ),
        ),
        RichCrisisScenario(
            id = "track_limits_chaos", category = "STEWARDS", title = "Track Limits Mass Lap Deletion",
            summary = "Over 90 lap times were deleted at Turn 9, delaying final race results for five hours post-checkered.",
            severity = IncidentSeverity.MINOR,
            choices = listOf(
                CrisisChoice("tl_gravel", "Install Gravel Strips Outside Kerbs", "CLASSIC", 8, 9, 1, 2.5, "Self-policing natural limits thrilled purists."),
                CrisisChoice("tl_ai", "Deploy Automated Optical Sensors", "TECH", 4, 2, 2, 3.0, "Cuts review times dramatically with strict consistency."),
                CrisisChoice("tl_relax", "Judge Only Persistent Gains", "LOOSE", -3, 1, 0, 0.0, "Fewer deletions but endless gray-area arguments."),
            ),
        ),
        RichCrisisScenario(
            id = "steward_bias", category = "INTEGRITY", title = "Steward Conflict-of-Interest Outcry",
            summary = "Social sleuths uncovered consulting ties between a weekend steward and a top power-unit supplier.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("sb_recuse", "Dismiss Steward & Audit Rulings", "TRANSPARENT", 7, 5, -1, 2.0, "Protects impartiality across the whole championship."),
                CrisisChoice("sb_fulltime", "Fund Permanent Paid Steward Panel", "UPGRADE", 8, 6, 4, -6.0, "Long-overdue professionalism lauded worldwide."),
                CrisisChoice("sb_defend", "Issue Statement Defending Process", "STONEWALL", -6, -7, 2, -2.0, "Fuels fan skepticism over officiating fairness."),
            ),
        ),
        RichCrisisScenario(
            id = "sponsor_loophole", category = "COMMERCIAL", title = "Restricted Sponsor Branding Loophole",
            summary = "A prominent team rolled out cryptic liveries linked to banned advertising categories ahead of a major TV race.",
            severity = IncidentSeverity.MINOR,
            choices = listOf(
                CrisisChoice("sl_ban", "Order Livery Cover-Up Immediately", "COMPLY", 6, 1, -5, -4.0, "Keeps regulators happy while angering team sponsors."),
                CrisisChoice("sl_fine", "Allow One Race + Charity Levy", "PRAGMATIC", 0, 2, 3, 5.5, "Softens the transition without cancelling sponsor checks."),
                CrisisChoice("sl_clear", "Approve Under New Code Review", "PERMISSIVE", -4, -3, 6, 7.0, "Brings big ad money back but draws regulator warnings."),
            ),
        ),
        RichCrisisScenario(
            id = "superlicense_waiver", category = "DRIVERS", title = "Prodigy Superlicense Waiver Demand",
            summary = "A 17-year-old karting phenom dominates testing, and sponsors demand an immediate rule waiver to race.",
            severity = IncidentSeverity.MINOR,
            choices = listOf(
                CrisisChoice("sw_grant", "Grant Special Merit Waiver", "HYPE", -2, 8, 3, 9.0, "Global ratings explode around the teenage rookie debut."),
                CrisisChoice("sw_deny", "Enforce Minimum Age & Points", "ORDER", 5, -3, -2, -2.0, "Upholds ladder integrity for junior feeder series."),
                CrisisChoice("sw_fp1", "Limit to Friday Practice Program", "BALANCED", 4, 4, 2, 3.0, "Builds anticipation safely before full promotion."),
            ),
        ),
        RichCrisisScenario(
            id = "telemetry_leak", category = "CYBERSECURITY", title = "Telemetry Hack & Live Data Leak",
            summary = "Ransomware attackers briefly leaked live pit-wall strategy feeds and threatened to publish engine maps.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("tm_lock", "Halt Cloud Sync & Encrypt Feeds", "SECURE", 6, 0, 5, -3.0, "Contains the breach swiftly with minimal leak impact."),
                CrisisChoice("tm_open", "Embrace Open Fan Telemetry API", "PIVOT", 2, 8, -4, 6.0, "Takes the sting out of leaks by thrilling tech fans."),
                CrisisChoice("tm_probe", "Hire External Audit & Delay Media", "CAUTIOUS", 3, -2, 3, -1.5, "Professional containment keeps insurers satisfied."),
            ),
        ),
        RichCrisisScenario(
            id = "heat_cockpit_crisis", category = "SAFETY", title = "Extreme Heat Cockpit Safety Protest",
            summary = "Ambient temperatures topped 41°C, leaving several drivers dizzy and dehydrated post-session.",
            severity = IncidentSeverity.MODERATE,
            choices = listOf(
                CrisisChoice("hc_cool", "Mandate Cockpit Cooling Kits (+2kg)", "WELFARE", 7, 4, 2, 1.0, "Drivers praise decisive medical action."),
                CrisisChoice("hc_night", "Shift Start Time to Night Slot", "SPECTACLE", 5, 7, 3, 8.5, "Cooler air and prime-time lights create an instant classic."),
                CrisisChoice("hc_water", "Waive Drink-Tube Weight Checks", "LIGHT", 1, 0, 1, 0.0, "Modest tweak helps slightly but misses root heat problem."),
            ),
        ),
    )

    val allScenariosWithExpansion: List<RichCrisisScenario>
        get() = allScenarios + DisciplineCrisisExpansion.asRichScenarios

    fun findById(id: String?): RichCrisisScenario? =
        if (id == null) null else allScenariosWithExpansion.find { it.id == id }

    /**
     * Rolls a random unresolved crisis between race weekends.
     * Matching discipline-specific expansion crises receive a 60% selection weight.
     */
    fun rollBetweenRounds(
        resolvedIds: List<String>,
        seed: Long = System.currentTimeMillis(),
        chance: Double = 0.35,
        discipline: com.example.model.Discipline? = null,
    ): RichCrisisScenario? {
        val rng = Random(seed)
        if (rng.nextDouble() > chance) return null
        val disciplineEvents = if (discipline != null) {
            DisciplineCrisisExpansion.forDiscipline(discipline).map { it.toRichCrisisScenario() }
        } else {
            emptyList()
        }
        val availableDiscipline = disciplineEvents.filter { it.id !in resolvedIds }
        val availableCore = allScenarios.filter { it.id !in resolvedIds }.ifEmpty { allScenarios }
        return if (disciplineEvents.isNotEmpty() && rng.nextDouble() < 0.60) {
            (availableDiscipline.ifEmpty { disciplineEvents }).random(rng)
        } else {
            availableCore.random(rng)
        }
    }
}
