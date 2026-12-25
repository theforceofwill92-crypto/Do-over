package com.example.data

import com.example.model.PressAnswerOption
import com.example.model.PressQuestion

/**
 * Modular bank of 48 distinct event-reactive PressQuestion templates covering:
 * TRADE, INJURY, DISCIPLINE, CALLUP, RIVAL_LEAGUE, TV_FLEX, UPSET, LOW_SENTIMENT, and GENERAL.
 * Prompts support dynamic placeholders: {teamName}, {playerName}, and {scoreline}.
 */
object PressQuestionBank {

    private fun q(
        id: String,
        tag: String,
        outlet: String,
        topic: String,
        prompt: String,
        o1: PressAnswerOption,
        o2: PressAnswerOption,
        o3: PressAnswerOption
    ) = PressQuestion(
        id = id,
        outlet = outlet,
        topic = topic,
        prompt = prompt,
        options = listOf(o1, o2, o3),
        eventTag = tag
    )

    val allQuestions: List<PressQuestion> = listOf(
        // --- TRADE (5) ---
        q(
            "pq_trade_01", "TRADE", "Transaction Wire", "Blockbuster Deal",
            "After {teamName}'s latest trade involving {playerName}, rival owners worry about parity. Is the market too loose?",
            PressAnswerOption("tr1a", "DIPLOMATIC", "Praise Activity", "Smart trades keep every fanbase dreaming about October and drive engagement.", fanDelta = 4, tvHypeDelta = 3, ownerDelta = 1),
            PressAnswerOption("tr1b", "BOLD", "Defend Big Moves", "Bold front offices deserve to swing for stars — that's what makes prime time.", tvHypeDelta = 6, fanDelta = 3, ownerDelta = -3, unionDelta = 2),
            PressAnswerOption("tr1c", "TRANSPARENT", "Audit Compliance", "Every swap passed cap and veto checks before hitting the League Wire.", sponsorDelta = 3, ownerDelta = 4, securityDelta = 2)
        ),
        q(
            "pq_trade_02", "TRADE", "Locker Room Beat", "Player Movement",
            "{playerName} just learned of a trade involving {teamName}. Should players get stronger movement protections?",
            PressAnswerOption("tr2a", "DIPLOMATIC", "Balance Both Sides", "We respect player families and club flexibility — both stay central in talks.", unionDelta = 4, ownerDelta = 1),
            PressAnswerOption("tr2b", "BOLD", "Business Reality", "Clubs invest billions to build contenders; trade rights are part of the CBA.", ownerDelta = 5, unionDelta = -5, sponsorDelta = 1),
            PressAnswerOption("tr2c", "TRANSPARENT", "Review Notice Rules", "We're exploring faster trade notification standards with the union this year.", unionDelta = 5, fanDelta = 2, ownerDelta = -2)
        ),
        q(
            "pq_trade_03", "TRADE", "Cap & Draft Ledger", "Draft Pick Frenzy",
            "Executives are flipping future picks after {teamName}'s move. Are clubs mortgaging too much of their future?",
            PressAnswerOption("tr3a", "DIPLOMATIC", "Trust the GMs", "Different franchises run different timelines — that contrast keeps the league healthy.", ownerDelta = 3, fanDelta = 2),
            PressAnswerOption("tr3b", "BOLD", "Embrace the Chaos", "Fans refresh their phones all night for trades like this. Let 'em deal.", tvHypeDelta = 5, fanDelta = 4, ownerDelta = -1),
            PressAnswerOption("tr3c", "TRANSPARENT", "Enforce Stepien Limits", "Our trade rules already prevent stripping draft cupboards completely bare.", sponsorDelta = 3, ownerDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_trade_04", "TRADE", "Regional Sports Desk", "Fanbase Heartbreak",
            "Supporters of {teamName} are furious after losing {playerName}. How do you reassure small-market loyalty?",
            PressAnswerOption("tr4a", "DIPLOMATIC", "Honor the Star", "Transitions hurt, and fans deserve credit for turning every star into a legend.", fanDelta = 5, unionDelta = 2),
            PressAnswerOption("tr4b", "BOLD", "Focus on Winning", "Trophies heal heartbreak. Judge {teamName}'s front office by next season's banner.", ownerDelta = 3, fanDelta = -2, tvHypeDelta = 3),
            PressAnswerOption("tr4c", "TRANSPARENT", "Explain Revenue Sharing", "Our revenue-sharing floor gives every market tools to re-sign core talent.", sponsorDelta = 2, fanDelta = 3, ownerDelta = 2, securityDelta = 2)
        ),
        q(
            "pq_trade_05", "TRADE", "PrimeTime Insider", "Tampering Whispers",
            "Whispers say {teamName} contacted {playerName}'s camp weeks before the trade. Will you investigate?",
            PressAnswerOption("tr5a", "DIPLOMATIC", "Remind Clubs of Rules", "We've issued a quiet memo reminding all 30-plus rooms of tampering boundaries.", ownerDelta = 2, sponsorDelta = 2, securityDelta = 1),
            PressAnswerOption("tr5b", "BOLD", "No Evidence, No Drama", "Until someone files formal proof, we're focused on the games on the floor.", tvHypeDelta = 3, ownerDelta = 3, sponsorDelta = -3),
            PressAnswerOption("tr5c", "TRANSPARENT", "Open Formal Review", "Our compliance desk reviews every tampering tip thoroughly and evenly.", sponsorDelta = 5, fanDelta = 3, ownerDelta = -3, securityDelta = 2)
        ),

        // --- INJURY (5) ---
        q(
            "pq_inj_01", "INJURY", "Sports Medicine Wire", "Injury Spike",
            "{playerName} of {teamName} just hit the injured list. Are schedule demands pushing athletes past the limit?",
            PressAnswerOption("in1a", "DIPLOMATIC", "Prioritize Recovery", "Health always outranks hype — our medical teams are working hand-in-hand with clubs.", unionDelta = 5, fanDelta = 2),
            PressAnswerOption("in1b", "BOLD", "Defend the Calendar", "Physical sports carry risk, and fans rely on the full marquee calendar.", ownerDelta = 4, tvHypeDelta = 2, unionDelta = -5),
            PressAnswerOption("in1c", "TRANSPARENT", "Publish Fatigue Data", "We're sharing rest-gap metrics with the union and reviewing back-to-backs.", unionDelta = 4, sponsorDelta = 3, ownerDelta = -1, securityDelta = 2)
        ),
        q(
            "pq_inj_02", "INJURY", "Broadcast Partner Desk", "Star Availability",
            "With {playerName} sidelined for {teamName}, advertisers worry about ratings dips. Any concern for prime time?",
            PressAnswerOption("in2a", "DIPLOMATIC", "Spotlight Next Stars", "Injuries open doors for emerging heroes to carry the broadcast spotlight.", fanDelta = 3, tvHypeDelta = 3, unionDelta = 2),
            PressAnswerOption("in2b", "BOLD", "No Excuses for Ratings", "The shield is bigger than any single name — every game delivers drama.", ownerDelta = 3, sponsorDelta = 2, unionDelta = -3),
            PressAnswerOption("in2c", "TRANSPARENT", "Coordinate Flex Options", "Our broadcast partners can flex healthier contenders into headline windows.", sponsorDelta = 4, tvHypeDelta = 4, fanDelta = 1)
        ),
        q(
            "pq_inj_03", "INJURY", "Players Tribune Beat", "Surface & Safety",
            "Multiple locker rooms blame turf and travel after {teamName}'s injury to {playerName}. Will the league mandate upgrades?",
            PressAnswerOption("in3a", "DIPLOMATIC", "Fund Joint Audits", "We're commissioning independent surface audits with player reps at the table.", unionDelta = 5, sponsorDelta = 2),
            PressAnswerOption("in3b", "BOLD", "Leave to Venues", "Venue owners know their facilities best; mandates would balloon budgets.", ownerDelta = 5, unionDelta = -6, fanDelta = -2),
            PressAnswerOption("in3c", "TRANSPARENT", "Tie to Stadium Grants", "Future arena refresh grants will require top-tier player safety benchmarks.", unionDelta = 4, fanDelta = 3, ownerDelta = -1, securityDelta = 2)
        ),
        q(
            "pq_inj_04", "INJURY", "Roster Depth Weekly", "Emergency Replacements",
            "{teamName} lost {playerName} and had to dig deep for depth. Are rosters large enough to absorb injuries?",
            PressAnswerOption("in4a", "DIPLOMATIC", "Back Minor Affiliates", "Our minor-league pipeline exists specifically so young talent steps up cleanly.", fanDelta = 3, unionDelta = 3, ownerDelta = 1),
            PressAnswerOption("in4b", "BOLD", "Reward Toughness", "Managing roster depth is what separates great GMs from pretenders.", ownerDelta = 4, fanDelta = -1, tvHypeDelta = 2),
            PressAnswerOption("in4c", "TRANSPARENT", "Expand Emergency Spots", "We'll propose an extra injury-exception roster slot at the next summit.", unionDelta = 5, ownerDelta = -2, sponsorDelta = 1)
        ),
        q(
            "pq_inj_05", "INJURY", "Integrity & Ethics Desk", "Load Management",
            "Critics claim stars rest too much while fans pay full price, even after {playerName}'s setback with {teamName}.",
            PressAnswerOption("in5a", "DIPLOMATIC", "Trust Team Doctors", "Medical clearances shouldn't be second-guessed on talk shows.", unionDelta = 4, fanDelta = -1, sponsorDelta = 1),
            PressAnswerOption("in5b", "BOLD", "Play When Healthy", "If doctors clear a star, fans who bought tickets deserve to see them compete.", fanDelta = 5, sponsorDelta = 3, unionDelta = -5),
            PressAnswerOption("in5c", "TRANSPARENT", "Earlier Injury Reports", "We're mandating clearer 24-hour status updates so supporters aren't blindsided.", fanDelta = 4, sponsorDelta = 4, securityDelta = 2)
        ),

        // --- DISCIPLINE (5) ---
        q(
            "pq_disc_01", "DISCIPLINE", "League Ethics Beat", "Consistency Question",
            "After this week's disciplinary docket around {teamName}, fans ask if punishments apply equally to stars and backups.",
            PressAnswerOption("ds1a", "DIPLOMATIC", "Stand by Process", "Every ruling follows written precedent weighed by our independent desk.", sponsorDelta = 3, ownerDelta = 2, securityDelta = 2),
            PressAnswerOption("ds1b", "BOLD", "Zero Tolerance", "Status never buys immunity — protect the badge above all else.", fanDelta = 5, sponsorDelta = 4, unionDelta = -5),
            PressAnswerOption("ds1c", "TRANSPARENT", "Publish Written Rulings", "We're releasing clearer summaries so players and fans see the exact rationale.", fanDelta = 4, unionDelta = 3, sponsorDelta = 3)
        ),
        q(
            "pq_disc_02", "DISCIPLINE", "Players Union Wire", "Appeal Rights",
            "The union pushed back hard after {playerName}'s case hit the wire. Should a neutral arbitrator hear appeals?",
            PressAnswerOption("ds2a", "DIPLOMATIC", "Respect Appeal Windows", "Fair process makes our league stronger; every player gets their hearing.", unionDelta = 4, ownerDelta = -1),
            PressAnswerOption("ds2b", "BOLD", "Commissioner Authority", "Decisive leadership requires final say when integrity is on the line.", ownerDelta = 5, sponsorDelta = 3, unionDelta = -6),
            PressAnswerOption("ds2c", "TRANSPARENT", "Streamline Arbitrators", "Faster third-party panels resolve disputes before they overshadow games.", unionDelta = 5, sponsorDelta = 2, securityDelta = 2)
        ),
        q(
            "pq_disc_03", "DISCIPLINE", "Sponsor Relations Daily", "Brand Protection",
            "Major brands are watching this week's conduct cases involving {teamName}. How do you safeguard sponsor confidence?",
            PressAnswerOption("ds3a", "DIPLOMATIC", "Highlight Good Works", "Our clubs lead hundreds of community drives alongside holding high standards.", sponsorDelta = 3, fanDelta = 2),
            PressAnswerOption("ds3b", "BOLD", "Unapologetic Standards", "Brands partner with us because we act swiftly whenever lines are crossed.", sponsorDelta = 6, ownerDelta = 2, unionDelta = -4),
            PressAnswerOption("ds3c", "TRANSPARENT", "Proactive Education", "We're expanding player mentorship and conduct workshops across every roster.", sponsorDelta = 4, unionDelta = 3, fanDelta = 2)
        ),
        q(
            "pq_disc_04", "DISCIPLINE", "Talk Radio Pulse", "Physical Play",
            "Old-school fans cheer chippy play while critics demand ejections after {scoreline}. Where's the modern line?",
            PressAnswerOption("ds4a", "DIPLOMATIC", "Competitive & Safe", "We want fierce intensity on the field without crossing into reckless hits.", fanDelta = 3, unionDelta = 3, sponsorDelta = 2),
            PressAnswerOption("ds4b", "BOLD", "Let Them Compete", "Physical rivalries built this sport — don't legislate all the passion out.", fanDelta = 5, tvHypeDelta = 4, unionDelta = -4, sponsorDelta = -2),
            PressAnswerOption("ds4c", "TRANSPARENT", "Tighten Video Review", "Central replay gives crews better angles to flag genuinely dangerous plays.", sponsorDelta = 4, unionDelta = 2, ownerDelta = 1)
        ),
        q(
            "pq_disc_05", "DISCIPLINE", "Legal & Integrity Journal", "Fine Structures",
            "Some say fines barely dent max contracts when discipline hits {teamName}. Should penalties scale to salary?",
            PressAnswerOption("ds5a", "DIPLOMATIC", "Keep Current Scale", "CBA schedules keep penalties predictable and avoid legal stalemates.", ownerDelta = 2, unionDelta = 2),
            PressAnswerOption("ds5b", "BOLD", "Make Fines Bite", "Percentage-based penalties make everyone think twice before crossing lines.", fanDelta = 5, ownerDelta = 3, unionDelta = -6),
            PressAnswerOption("ds5c", "TRANSPARENT", "Direct Fines to Charity", "Every dollar collected funds youth athletics and player wellness grants.", fanDelta = 6, sponsorDelta = 4, unionDelta = 1)
        ),

        // --- CALLUP (5) ---
        q(
            "pq_call_01", "CALLUP", "Prospect Pipeline", "Affiliate Promotion",
            "{playerName} just got called up from {teamName}'s minor affiliate. Is the development system finally paying off?",
            PressAnswerOption("cu1a", "DIPLOMATIC", "Credit Coaches", "Our affiliate staffs pour hours into turning raw prospects into pros.", ownerDelta = 3, fanDelta = 3, unionDelta = 2),
            PressAnswerOption("cu1b", "BOLD", "Future Stars Here", "Get used to hearing {playerName}'s name — the next wave has arrived.", tvHypeDelta = 5, fanDelta = 4, ownerDelta = 1),
            PressAnswerOption("cu1c", "TRANSPARENT", "Protect Growth Paths", "Steady minutes and patient call-ups outperform rushing teenagers early.", unionDelta = 4, sponsorDelta = 2, securityDelta = 2)
        ),
        q(
            "pq_call_02", "CALLUP", "Minor League Chronicle", "Service Time Debate",
            "Fans suspect clubs delay promotions of young talent like {playerName} for payroll reasons. Your reaction?",
            PressAnswerOption("cu2a", "DIPLOMATIC", "Purely Developmental", "Readiness is measured in film and reps, never on a spreadsheet.", ownerDelta = 4, unionDelta = -2),
            PressAnswerOption("cu2b", "BOLD", "Back Player Incentives", "Rewarding early impact keeps superstars hungry and fans energized.", unionDelta = 5, fanDelta = 4, ownerDelta = -3),
            PressAnswerOption("cu2c", "TRANSPARENT", "Review Service Rules", "We're studying incentive bonuses for prospects promoted before midseason.", unionDelta = 4, sponsorDelta = 2, ownerDelta = -1, securityDelta = 2)
        ),
        q(
            "pq_call_03", "CALLUP", "Scouting Report Live", "Emergency Depth",
            "{teamName} promoted {playerName} straight from its affiliate instead of signing a veteran FA. Good trend?",
            PressAnswerOption("cu3a", "DIPLOMATIC", "Great Internal Culture", "Giving homegrown players first shot rewards commitment at every level.", fanDelta = 4, ownerDelta = 3),
            PressAnswerOption("cu3b", "BOLD", "Youth Beats Aging Vets", "Faster, hungrier legs energize arenas and keep payrolls flexible.", ownerDelta = 4, unionDelta = -4, tvHypeDelta = 2),
            PressAnswerOption("cu3c", "TRANSPARENT", "Maintain Healthy FA Pool", "Both strong affiliates and a deep veteran free-agent pool matter equally.", unionDelta = 4, sponsorDelta = 2, securityDelta = 2)
        ),
        q(
            "pq_call_04", "CALLUP", "Regional Beat", "Affiliate Economics",
            "Small-city fans packed the park watching {playerName} before the call-up to {teamName}. Should affiliates get more support?",
            PressAnswerOption("cu4a", "DIPLOMATIC", "Celebrate Farm Towns", "Affiliate cities are the heartbeat of our sport's next generation.", fanDelta = 5, sponsorDelta = 2),
            PressAnswerOption("cu4b", "BOLD", "Focus TV on Majors", "National dollars belong on the flagship league while clubs run farms.", ownerDelta = 4, fanDelta = -3, sponsorDelta = 1),
            PressAnswerOption("cu4c", "TRANSPARENT", "Share Streaming Clips", "Streaming affiliate highlights builds lifelong fans for zero stadium cost.", tvHypeDelta = 4, fanDelta = 4, ownerDelta = 2)
        ),
        q(
            "pq_call_05", "CALLUP", "Development Lab", "Coaching Impact",
            "Clubs with Player Developer coaches are thriving after promoting prospects like {playerName}. Does coaching matter more now?",
            PressAnswerOption("cu5a", "DIPLOMATIC", "Praise Teaching Staffs", "Great development cultures raise the floor of every single franchise.", unionDelta = 3, ownerDelta = 3, fanDelta = 2),
            PressAnswerOption("cu5b", "BOLD", "Superstars Still Win", "Coaching polishes diamonds, but elite front-office talent hunting wins rings.", tvHypeDelta = 3, ownerDelta = 2, unionDelta = -1),
            PressAnswerOption("cu5c", "TRANSPARENT", "Invest in Academies", "Standardized coaching clinics help smaller markets develop elite talent.", sponsorDelta = 3, fanDelta = 3, ownerDelta = 2, securityDelta = 2)
        ),

        // --- RIVAL_LEAGUE (5) ---
        q(
            "pq_riv_01", "RIVAL_LEAGUE", "Sports Business Daily", "Poaching Threat",
            "The rival circuit is dangling cash at stars like {playerName}. How serious is the poaching risk?",
            PressAnswerOption("rv1a", "DIPLOMATIC", "Trust Our Platform", "History, arenas, and global broadcasts beat short-term checks every time.", sponsorDelta = 3, ownerDelta = 2, fanDelta = 2),
            PressAnswerOption("rv1b", "BOLD", "Dismiss the Upstart", "Imitators pop up every decade — none match our championship legacy.", tvHypeDelta = 5, ownerDelta = 3, unionDelta = -2),
            PressAnswerOption("rv1c", "TRANSPARENT", "Monitor Market Shifts", "We take every competitor seriously and keep enhancing player compensation.", unionDelta = 4, sponsorDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_riv_02", "RIVAL_LEAGUE", "Merger Rumor Mill", "Talk of Consolidation",
            "With rival hype buzzing, owners ask if a merger is better than a bidding war over players like {playerName}.",
            PressAnswerOption("rv2a", "DIPLOMATIC", "Keep Doors Open", "The sport wins when top talent plays under one roof — we listen to sensible deals.", ownerDelta = 3, fanDelta = 2, tvHypeDelta = 2),
            PressAnswerOption("rv2b", "BOLD", "No Bailouts", "We won't absorb reckless rivals just to end a headline cycle.", ownerDelta = 4, fanDelta = 2, unionDelta = -3),
            PressAnswerOption("rv2c", "TRANSPARENT", "Protect Existing Clubs", "Any partnership must pass strict franchise-value and parity math.", sponsorDelta = 4, ownerDelta = 4, securityDelta = 2)
        ),
        q(
            "pq_riv_03", "RIVAL_LEAGUE", "Union Beat", "Salary Leverage",
            "Agents love the rival league boosting leverage for players on {teamName}. Are owner margins getting squeezed?",
            PressAnswerOption("rv3a", "DIPLOMATIC", "Fair Pay Grows Pie", "Thriving athletes build thriving broadcasts for everyone involved.", unionDelta = 5, ownerDelta = -2),
            PressAnswerOption("rv3b", "BOLD", "Enforce Discipline", "Sustainable caps protect 30-year franchises from chasing inflated bids.", ownerDelta = 5, unionDelta = -5, sponsorDelta = 2),
            PressAnswerOption("rv3c", "TRANSPARENT", "Highlight Stability", "Guaranteed pensions, health benefits, and packed arenas retain stars long-term.", unionDelta = 3, sponsorDelta = 3, ownerDelta = 2)
        ),
        q(
            "pq_riv_04", "RIVAL_LEAGUE", "Media Rights Weekly", "Streaming Wars",
            "Rivals are experimenting with free streaming gimmicks to steal eyeballs from {teamName}. Will you counter?",
            PressAnswerOption("rv4a", "DIPLOMATIC", "Refine Accessibility", "Making highlights effortless to share beats chasing every viral stunt.", tvHypeDelta = 3, fanDelta = 3, sponsorDelta = 1),
            PressAnswerOption("rv4b", "BOLD", "Double Down on Quality", "Premium production and real stakes draw millions — gimmicks fade fast.", sponsorDelta = 5, tvHypeDelta = 4, fanDelta = -1),
            PressAnswerOption("rv4c", "TRANSPARENT", "Test Interactive Feeds", "We're piloting alt-casts and live play-by-play windows for younger viewers.", tvHypeDelta = 6, fanDelta = 4, sponsorDelta = 2)
        ),
        q(
            "pq_riv_05", "RIVAL_LEAGUE", "Fan Forum Daily", "Legacy Loyalty",
            "Supporters worry money could split the best athletes across two banners. Can you promise unity?",
            PressAnswerOption("rv5a", "DIPLOMATIC", "Fans Come First", "Every strategic decision centers on keeping the world's best under one crown.", fanDelta = 5, unionDelta = 2),
            PressAnswerOption("rv5b", "BOLD", "Bet on Our Crown", "Our trophy means immortality; nothing else carries that weight.", tvHypeDelta = 4, fanDelta = 3, ownerDelta = 2),
            PressAnswerOption("rv5c", "TRANSPARENT", "Share Long-Term Plan", "Long-term media deals and CBA security keep our ecosystem unshakeable.", sponsorDelta = 4, ownerDelta = 3, securityDelta = 2)
        ),

        // --- TV_FLEX (5) ---
        q(
            "pq_tv_01", "TV_FLEX", "PrimeTime Wire", "Short-Rest Flex",
            "Flexing {teamName} into a showcase slot drew huge numbers ({scoreline}) but sparked rest complaints.",
            PressAnswerOption("tv1a", "DIPLOMATIC", "Balance Exposure", "Every club loves prime-time spotlights, and we minimize brutal turnarounds.", ownerDelta = 2, unionDelta = 2, tvHypeDelta = 2),
            PressAnswerOption("tv1b", "BOLD", "Ratings Pay the Bills", "Big TV checks fund the salary cap — prime-time flexes lift everyone.", tvHypeDelta = 6, sponsorDelta = 4, unionDelta = -4),
            PressAnswerOption("tv1c", "TRANSPARENT", "Cap Short-Rest Games", "We're capping flexed short-rest appearances per franchise each season.", unionDelta = 5, fanDelta = 2, ownerDelta = -1, securityDelta = 2)
        ),
        q(
            "pq_tv_02", "TV_FLEX", "Fan Access Desk", "Blackout Frustration",
            "Local fans of {teamName} struggled to find this week's flexed broadcast ({scoreline}). Will you end blackouts?",
            PressAnswerOption("tv2a", "DIPLOMATIC", "Work With RSNs", "Modernizing regional carriage is a top priority with our partners.", fanDelta = 4, ownerDelta = 1),
            PressAnswerOption("tv2b", "BOLD", "Honor Exclusives", "National exclusivity commands record fees that stabilize every club.", sponsorDelta = 4, ownerDelta = 4, fanDelta = -5),
            PressAnswerOption("tv2c", "TRANSPARENT", "Build Direct-to-Fan", "We're pushing unified streaming access so fans never hunt across apps.", fanDelta = 6, tvHypeDelta = 4, ownerDelta = -2)
        ),
        q(
            "pq_tv_03", "TV_FLEX", "Global Broadcast Beat", "International Windows",
            "Overseas viewers spiked during {teamName}'s showcase ({scoreline}). Ready to shift more tip-offs abroad?",
            PressAnswerOption("tv3a", "DIPLOMATIC", "Respect Home Crowds", "Global growth matters, but hometown fans remain our anchor.", fanDelta = 4, sponsorDelta = 2),
            PressAnswerOption("tv3b", "BOLD", "Own Global Prime Time", "International time zones unlock billions of new supporters and sponsors.", tvHypeDelta = 6, sponsorDelta = 5, unionDelta = -3),
            PressAnswerOption("tv3c", "TRANSPARENT", "Select Weekend Slots", "Weekend afternoon showcases reach overseas fans without late domestic strain.", tvHypeDelta = 4, fanDelta = 3, ownerDelta = 2, securityDelta = 2)
        ),
        q(
            "pq_tv_04", "TV_FLEX", "Ad Sales Insider", "Commercial Breaks",
            "Viewers complained about extra ad breaks during {scoreline}. How much interruption is too much?",
            PressAnswerOption("tv4a", "DIPLOMATIC", "Protect Game Flow", "We're trimming dead time so broadcasts stay tense from start to finish.", fanDelta = 5, sponsorDelta = -1),
            PressAnswerOption("tv4b", "BOLD", "Monetize Peak Moments", "High-demand ad inventory keeps ticket prices lower and caps soaring.", sponsorDelta = 5, ownerDelta = 3, fanDelta = -4),
            PressAnswerOption("tv4c", "TRANSPARENT", "Picture-in-Picture Ads", "Split-screen reads satisfy brands without cutting away from live action.", sponsorDelta = 4, fanDelta = 4, tvHypeDelta = 2)
        ),
        q(
            "pq_tv_05", "TV_FLEX", "Small-Market Chronicle", "Spotlight Equality",
            "Smaller markets say big cities hog flexed games like {teamName}'s ({scoreline}). Fair?",
            PressAnswerOption("tv5a", "DIPLOMATIC", "Earn the Window", "Any hot club — big or small — plays its way onto national TV.", fanDelta = 3, ownerDelta = 2, tvHypeDelta = 2),
            PressAnswerOption("tv5b", "BOLD", "Chase Big Eyeballs", "Flagship metros drive revenue that flows back to small markets anyway.", ownerDelta = 3, fanDelta = -3, sponsorDelta = 3),
            PressAnswerOption("tv5c", "TRANSPARENT", "Guarantee Appearances", "Every franchise gets at least one showcase broadcast every season.", fanDelta = 5, ownerDelta = 2, securityDelta = 1)
        ),

        // --- UPSET (5) ---
        q(
            "pq_up_01", "UPSET", "Scoreboard Final", "Shocker of the Week",
            "Nobody saw {scoreline} coming when {teamName} flipped the script! Is parity stronger than ever?",
            PressAnswerOption("up1a", "DIPLOMATIC", "Any Night Drama", "Parity is our secret weapon — every ticket holds a genuine chance at magic.", fanDelta = 5, tvHypeDelta = 4, ownerDelta = 2),
            PressAnswerOption("up1b", "BOLD", "No Free Passes", "If favorites sleepwalk, underdogs embarrass them. Love every second.", tvHypeDelta = 6, fanDelta = 4, ownerDelta = -1),
            PressAnswerOption("up1c", "TRANSPARENT", "Credit Smart Caps", "Balanced draft odds and revenue sharing built this competitive edge.", sponsorDelta = 3, ownerDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_up_02", "UPSET", "Power Rankings Desk", "Favorite Meltdown",
            "After {scoreline}, pundits question whether top contenders are coasting during the regular season.",
            PressAnswerOption("up2a", "DIPLOMATIC", "Salute the Underdog", "Give credit to preparation — {teamName} earned that win cleanly.", fanDelta = 4, unionDelta = 2),
            PressAnswerOption("up2b", "BOLD", "Stakes Need Teeth", "We're exploring seeding perks so every regular-season game feels urgent.", tvHypeDelta = 5, ownerDelta = 2, unionDelta = -2),
            PressAnswerOption("up2c", "TRANSPARENT", "Watch Standings Race", "Tight playoff races naturally push every roster down the stretch.", fanDelta = 3, sponsorDelta = 2, ownerDelta = 2)
        ),
        q(
            "pq_up_03", "UPSET", "Betting & Odds Wire", "Integrity Watch",
            "Shocking results like {scoreline} always spark wild online speculation. Any integrity concerns?",
            PressAnswerOption("up3a", "DIPLOMATIC", "Celebrate Unpredictability", "Wild upsets are why people watch live sports instead of scripted TV.", fanDelta = 4, tvHypeDelta = 3),
            PressAnswerOption("up3b", "BOLD", "Ignore Conspiracy Noise", "We won't legitimize baseless rumor mills every time a favorite loses.", ownerDelta = 3, sponsorDelta = -2, fanDelta = 1),
            PressAnswerOption("up3c", "TRANSPARENT", "Back Real-Time Audits", "Independent integrity partners flag any unusual betting patterns instantly.", sponsorDelta = 5, fanDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_up_04", "UPSET", "Analytics Corner", "Coaching Chess",
            "{teamName}'s tactical wrinkle stunned analysts in {scoreline}. Is innovation beating raw payroll?",
            PressAnswerOption("up4a", "DIPLOMATIC", "Hail Strategy", "Bold coaching and chemistry still outsmart pure spending on any night.", fanDelta = 4, unionDelta = 2, ownerDelta = 2),
            PressAnswerOption("up4b", "BOLD", "Stars Still Decide May", "Great upset story — now let's see if it holds up over a seven-game war.", tvHypeDelta = 4, ownerDelta = 1),
            PressAnswerOption("up4c", "TRANSPARENT", "Healthy League Ecosystem", "When scheme, scouting, and cap smarts align, any city can contend.", sponsorDelta = 3, ownerDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_up_05", "UPSET", "Fan Pulse Weekly", "Cinderella Surge",
            "Merch and ticket searches surged for {teamName} after {scoreline}. Ready to ride the underdog buzz?",
            PressAnswerOption("up5a", "DIPLOMATIC", "Share the Spotlight", "Our digital crews are rushing feature stories to spotlight their locker room.", fanDelta = 5, tvHypeDelta = 4),
            PressAnswerOption("up5b", "BOLD", "Flex Them Now", "Put hot teams on prime time immediately — momentum sells tickets.", tvHypeDelta = 6, sponsorDelta = 3, ownerDelta = 2),
            PressAnswerOption("up5c", "TRANSPARENT", "Keep Pricing Fair", "Surge buzz is great, but loyal fans shouldn't get priced out overnight.", fanDelta = 5, sponsorDelta = 2, ownerDelta = -1)
        ),

        // --- LOW_SENTIMENT (5) ---
        q(
            "pq_low_01", "LOW_SENTIMENT", "National Sports Daily", "Stand Empty Worries",
            "Fan sentiment sits at a bruising low around {teamName}'s market. How do you win the bleachers back?",
            PressAnswerOption("ls1a", "DIPLOMATIC", "Listen & Reset", "We hear every supporter clearly and are launching fan-first initiatives.", fanDelta = 6, ownerDelta = 1, securityDelta = 2),
            PressAnswerOption("ls1b", "BOLD", "Guarantee Fireworks", "Judge us a month from now — the product on the floor will speak loudly.", tvHypeDelta = 5, fanDelta = 4, ownerDelta = -2),
            PressAnswerOption("ls1c", "TRANSPARENT", "Own Every Misstep", "We fell short of our standard and will publish clear weekly fixes.", fanDelta = 7, sponsorDelta = 3, ownerDelta = -2, securityDelta = 2)
        ),
        q(
            "pq_low_02", "LOW_SENTIMENT", "Supporter Watch", "Ticket & Concession Prices",
            "Families say rising prices make attending {teamName} games out of reach. Will the league step in?",
            PressAnswerOption("ls2a", "DIPLOMATIC", "Encourage Value Nights", "Many clubs already run affordable family bundles and youth clinics.", fanDelta = 4, ownerDelta = 1),
            PressAnswerOption("ls2b", "BOLD", "Market Sets Prices", "Arenas invest heavily in experience; demand dictates ticket tiers.", ownerDelta = 4, fanDelta = -5, sponsorDelta = 1),
            PressAnswerOption("ls2c", "TRANSPARENT", "Push Fan-Friendly Caps", "We're urging clubs to lock affordable upper-deck seats and concession deals.", fanDelta = 7, sponsorDelta = 2, ownerDelta = -2)
        ),
        q(
            "pq_low_03", "LOW_SENTIMENT", "Social Pulse Report", "Online Backlash",
            "Hashtags demanding accountability trended all week after friction with {teamName}. Feeling the heat?",
            PressAnswerOption("ls3a", "DIPLOMATIC", "Stay Accessible", "Passion means fans care deeply — our job is earning back their trust.", fanDelta = 5, securityDelta = 1),
            PressAnswerOption("ls3b", "BOLD", "Tune Out Noise", "We run a major sports league, not a social media poll.", ownerDelta = 4, fanDelta = -4, unionDelta = -1),
            PressAnswerOption("ls3c", "TRANSPARENT", "Host Town Halls", "We're setting up direct fan councils with clubs to close the gap.", fanDelta = 6, sponsorDelta = 3, ownerDelta = 1, securityDelta = 2)
        ),
        q(
            "pq_low_04", "LOW_SENTIMENT", "Sponsor Pulse Desk", "Brand Fatigue",
            "With fan mood sagging, partners worry negative headlines dampen sponsorships. Any reassurance?",
            PressAnswerOption("ls4a", "DIPLOMATIC", "Highlight Core Fans", "Millions still pack arenas and tune in loyally every single week.", sponsorDelta = 4, fanDelta = 2),
            PressAnswerOption("ls4b", "BOLD", "Stay the Course", "Temporary noise never erases decades of championship tradition.", ownerDelta = 3, sponsorDelta = 2, fanDelta = -2),
            PressAnswerOption("ls4c", "TRANSPARENT", "Co-Fund Fan Rewards", "We're teaming with sponsors on giveaways and free community broadcasts.", fanDelta = 6, sponsorDelta = 4, ownerDelta = -1)
        ),
        q(
            "pq_low_05", "LOW_SENTIMENT", "Metro Columnist", "Leadership Test",
            "Critics say public trust mirrors the commissioner's office. What changes inside headquarters Monday morning?",
            PressAnswerOption("ls5a", "DIPLOMATIC", "Steady the Ship", "Calm leadership, honest dialogue, and crisp execution win long games.", fanDelta = 4, ownerDelta = 2, securityDelta = 2),
            PressAnswerOption("ls5b", "BOLD", "Shake Up Everything", "Watch us take bold swings on rules, schedules, and showcase events.", tvHypeDelta = 6, fanDelta = 4, ownerDelta = -2),
            PressAnswerOption("ls5c", "TRANSPARENT", "Set Public Targets", "Hold us to measurable goals on attendance, parity, and broadcast access.", fanDelta = 6, sponsorDelta = 3, securityDelta = 3)
        ),

        // --- GENERAL (8) ---
        q(
            "pq_gen_01", "GENERAL", "Global Sports Journal", "League Vision",
            "With {teamName} drawing buzz this week, where should the commissioner's office focus for the next decade?",
            PressAnswerOption("gn1a", "DIPLOMATIC", "Strengthen Foundations", "Deepening existing rivalries and academies builds a lasting legacy.", fanDelta = 4, ownerDelta = 2, securityDelta = 2),
            PressAnswerOption("gn1b", "BOLD", "Expand Globally", "New continents and bigger stages are the future of this sport.", tvHypeDelta = 6, sponsorDelta = 3, ownerDelta = 2, unionDelta = -2),
            PressAnswerOption("gn1c", "TRANSPARENT", "Let Data Decide", "We track attendance, health, and parity weekly before pulling big levers.", sponsorDelta = 4, ownerDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_gen_02", "GENERAL", "All-Star Beat", "Showcase Format",
            "Fans loved debating tweaks to our midseason showcase featuring stars like {playerName}. Any format changes ahead?",
            PressAnswerOption("gn2a", "DIPLOMATIC", "Honor Tradition", "Classic conference matchups still carry pride and history.", fanDelta = 3, ownerDelta = 2),
            PressAnswerOption("gn2b", "BOLD", "Try Radical Formats", "Fresh tournament rules inject viral energy into All-Star Weekend.", tvHypeDelta = 6, fanDelta = 4, sponsorDelta = 2),
            PressAnswerOption("gn2c", "TRANSPARENT", "Poll the Players", "Buy-in from players makes any showcase competitive and electric.", unionDelta = 5, fanDelta = 3)
        ),
        q(
            "pq_gen_03", "GENERAL", "Officiating Wire", "Replay Speed",
            "Game pacing slowed during long video reviews around {scoreline}. Should we enforce a strict replay shot clock?",
            PressAnswerOption("gn3a", "DIPLOMATIC", "Get the Call Right", "Accuracy matters most in crunch time, even when it takes an extra minute.", sponsorDelta = 3, ownerDelta = 2),
            PressAnswerOption("gn3b", "BOLD", "30-Second Limit", "If it isn't obvious in 30 seconds, stick with the call and keep playing.", fanDelta = 5, tvHypeDelta = 4, ownerDelta = -1),
            PressAnswerOption("gn3c", "TRANSPARENT", "Invest in Auto-Calls", "Better camera tech speeds accuracy without stalling momentum.", sponsorDelta = 4, fanDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_gen_04", "GENERAL", "Rulebook Insider", "Scoring Trends",
            "Offenses put on a show across the league ({scoreline}). Too high-scoring or exactly what viewers crave?",
            PressAnswerOption("gn4a", "DIPLOMATIC", "Celebrate Skill", "Athletes today shoot, skate, and scheme better than any era in history.", fanDelta = 3, unionDelta = 3, tvHypeDelta = 2),
            PressAnswerOption("gn4b", "BOLD", "More Fireworks", "High-tempo scoring draws casual viewers like nothing else on TV.", tvHypeDelta = 6, sponsorDelta = 3, ownerDelta = -1),
            PressAnswerOption("gn4c", "TRANSPARENT", "Protect Defense Too", "Our competition committee watches balance closely so defense stays vital.", sponsorDelta = 3, ownerDelta = 3, fanDelta = 2)
        ),
        q(
            "pq_gen_05", "GENERAL", "Front Office Ledger", "Luxury Tax Balance",
            "Owners debate whether revenue sharing helps rebuilders like {teamName} contend fast enough.",
            PressAnswerOption("gn5a", "DIPLOMATIC", "Steady Redistribution", "Balanced sharing keeps every franchise healthy without punishing ambition.", ownerDelta = 3, sponsorDelta = 2, securityDelta = 2),
            PressAnswerOption("gn5b", "BOLD", "Reward Big Markets", "Top spenders lift league-wide TV deals — don't overtax ambition.", ownerDelta = 1, tvHypeDelta = 4, unionDelta = 3),
            PressAnswerOption("gn5c", "TRANSPARENT", "Tighten Second Apron", "Clear guardrails stop payrolls from turning into an arms race.", ownerDelta = 4, unionDelta = -4, sponsorDelta = 3)
        ),
        q(
            "pq_gen_06", "GENERAL", "Youth Hoops Monthly", "Grassroots Reach",
            "Schools ask how the league will keep kids playing as youth sports costs soar.",
            PressAnswerOption("gn6a", "DIPLOMATIC", "Expand Free Clinics", "Every franchise partners with local parks to give kids a ball and a court.", fanDelta = 5, sponsorDelta = 3),
            PressAnswerOption("gn6b", "BOLD", "Create Star Idols", "Electric superstars like {playerName} inspire millions to pick up the game.", tvHypeDelta = 5, fanDelta = 3, unionDelta = 2),
            PressAnswerOption("gn6c", "TRANSPARENT", "Tie Grants to Access", "Community funds go straight to affordable gear and public facilities.", fanDelta = 6, sponsorDelta = 3, securityDelta = 2)
        ),
        q(
            "pq_gen_07", "GENERAL", "Dynasty Almanac", "Greatest Era Debate",
            "Retired legends keep comparing today's stars like {playerName} to classic eras. Who holds the edge?",
            PressAnswerOption("gn7a", "DIPLOMATIC", "Honor Every Era", "Pioneers built the stage and modern stars keep raising the ceiling.", fanDelta = 4, unionDelta = 3),
            PressAnswerOption("gn7b", "BOLD", "Today Is Peak Talent", "Skill, speed, and parity have never been deeper across every roster.", tvHypeDelta = 5, unionDelta = 4, ownerDelta = 1),
            PressAnswerOption("gn7c", "TRANSPARENT", "Let History Judge", "Decades of rings and records will write the verdict honestly.", sponsorDelta = 2, fanDelta = 3, securityDelta = 1)
        ),
        q(
            "pq_gen_08", "GENERAL", "Arena Architecture Review", "Venue Modernization",
            "Cities watching {teamName} ask what separates a modern fan venue from a dated stadium.",
            PressAnswerOption("gn8a", "DIPLOMATIC", "Local Identity First", "Great arenas blend comfort with the spirit and history of their city.", fanDelta = 4, ownerDelta = 2),
            PressAnswerOption("gn8b", "BOLD", "Build Destination Hubs", "Entertainment districts keep venues vibrant 300 nights a year.", ownerDelta = 5, sponsorDelta = 4, fanDelta = -2),
            PressAnswerOption("gn8c", "TRANSPARENT", "Smart Public Math", "Transparent financing earns lasting civic trust for decades.", sponsorDelta = 3, fanDelta = 4, securityDelta = 2)
        )
    )
}
