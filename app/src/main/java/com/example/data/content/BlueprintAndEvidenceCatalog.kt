package com.example.data.content

import com.example.data.model.ChatMessage

data class EvidenceGuideItem(
    val id: String,
    val title: String,
    val domain: String, // "Indoor Air" or "Lower-Emission Swaps"
    val budgetTag: String, // "$0 Free", "Low Cost", "Moderate"
    val tags: List<String>, // e.g., "Renter-Safe", "No Purifier", "No Car", "Sensitive Groups"
    val summary: String,
    val personalExposureNote: String,
    val emissionsNote: String,
    val tradeOffNote: String,
    val certaintyLabel: String, // "Evidence-Backed Fact", "Qualitative Estimate", "Needs Local Validation"
    val sourceNote: String
)

data class BlueprintSection(
    val number: Int,
    val title: String,
    val subtitle: String,
    val bullets: List<String>
)

object BlueprintAndEvidenceCatalog {

    val evidenceGuides: List<EvidenceGuideItem> = listOf(
        EvidenceGuideItem(
            id = "clean_room_zone",
            title = "Set Up One 'Clean-Air Room' Instead of Whole Home",
            domain = "Indoor Air",
            budgetTag = "$0 Free",
            tags = listOf("Renter-Safe", "No Purifier", "Sensitive Groups"),
            summary = "Close doors and windows in one interior bedroom or living room where children or older adults spend the most time, sealing obvious under-door gaps with a rolled damp towel.",
            personalExposureNote = "Moderate-to-high indoor exposure reduction (Estimate; larger benefit when paired with filtration).",
            emissionsNote = "Neutral direct emissions; reduces energy needed to heat or filter one room.",
            tradeOffNote = "Costs $0; less open flow around the apartment and requires monitoring indoor stuffiness/CO2.",
            certaintyLabel = "Evidence-Backed Fact",
            sourceNote = "US EPA Clean Room Guidance & WHO Indoor Air Quality Guidelines"
        ),
        EvidenceGuideItem(
            id = "ventilation_check",
            title = "Check Outdoor AQI Before Opening Windows",
            domain = "Indoor Air",
            budgetTag = "$0 Free",
            tags = listOf("Renter-Safe", "No Purifier", "Sensitive Groups"),
            summary = "Never vent indoor air blindly during winter inversions. Keep windows closed when outdoor AQI is unhealthy or unknown; use brief 5–10 min cross-ventilation only during confirmed cleaner midday wind windows.",
            personalExposureNote = "Prevents spikes of outdoor PM2.5 entering indoors (Evidence-backed principle).",
            emissionsNote = "Retains indoor heat, lowering winter heating energy demand.",
            tradeOffNote = "Requires avoiding indoor smoke sources (candles, frying without exhaust) while windows stay closed.",
            certaintyLabel = "Evidence-Backed Fact",
            sourceNote = "US EPA / CDC Smoke & Particle Pollution Indoor Guidance"
        ),
        EvidenceGuideItem(
            id = "kitchen_exhaust",
            title = "Cut Indoor Combustion & Use Vented Cooking Exhaust",
            domain = "Indoor Air",
            budgetTag = "$0 Free",
            tags = listOf("Renter-Safe", "No Purifier"),
            summary = "Avoid burning candles, incense, or tobacco indoors during smog alerts. Cook on back burners under a range hood vented outdoors, or favor boiling/microwaving/slow-cooking over high-heat frying.",
            personalExposureNote = "Substantially lowers indoor PM2.5 and NO2 peaks from gas stoves and frying (Evidence-backed).",
            emissionsNote = "Lower-heat or electric kettle/microwave cooking modestly reduces household gas combustion.",
            tradeOffNote = "Costs $0; recirculating hoods without carbon/HEPA filters help less—check whether your hood vents outside.",
            certaintyLabel = "Evidence-Backed Fact",
            sourceNote = "WHO Household Air Pollution & Lawrence Berkeley National Lab Cooking IAQ Studies"
        ),
        EvidenceGuideItem(
            id = "corsi_rosenthal_diy",
            title = "DIY Box-Fan Filter (Corsi-Rosenthal Box) or Sized HEPA",
            domain = "Indoor Air",
            budgetTag = "Low Cost",
            tags = listOf("Renter-Safe", "No Purifier", "Sensitive Groups"),
            summary = "Tape 4 MERV-13 furnace filters and cardboard to a modern safety-certified (UL/ETL 2012+) box fan, or size a true HEPA purifier (no ozone ionizer) to match room square footage (CADR).",
            personalExposureNote = "High fine-particle (PM2.5) reduction when sized to room volume and run continuously (Measured in lab tests; real-home results vary by leakage and filter upkeep).",
            emissionsNote = "Low electricity draw (~30–60W); small emissions footprint compared with heating/driving.",
            tradeOffNote = "~$60–$90 DIY vs. $100–$250 commercial HEPA; generates fan noise and requires replacing filters when gray/clogged.",
            certaintyLabel = "Evidence-Backed Fact",
            sourceNote = "US EPA Research on DIY Air Cleaners & AHAM CADR Room-Sizing Standards"
        ),
        EvidenceGuideItem(
            id = "houseplant_myth",
            title = "Evidence Limit: Why Houseplants Alone Cannot Clean Smog",
            domain = "Indoor Air",
            budgetTag = "$0 Free",
            tags = listOf("Renter-Safe", "No Purifier"),
            summary = "While plants are comforting, peer-reviewed indoor air research shows potted plants remove negligible PM2.5 at normal room airflow—you would need hundreds of plants per square meter to rival one small HEPA unit.",
            personalExposureNote = "Negligible PM2.5 protection during severe smog (Evidence-backed limit).",
            emissionsNote = "No meaningful neighborhood emissions effect.",
            tradeOffNote = "Keep plants for well-being, but rely on source control, sealing, and mechanical filtration for smog safety.",
            certaintyLabel = "Evidence-Backed Fact",
            sourceNote = "Cummings & Waring (2020) Journal of Exposure Science & Environmental Epidemiology; US EPA"
        ),
        EvidenceGuideItem(
            id = "trip_chaining_transit",
            title = "Trip-Chain Errands or Shift to Off-Peak Transit / Walking Bus",
            domain = "Lower-Emission Swaps",
            budgetTag = "$0 Free",
            tags = listOf("No Car", "Renter-Safe"),
            summary = "Combine cold-start car trips into one loop—cold winter engines emit disproportionately high exhaust in the first few minutes—or coordinate a parent walking bus / off-peak bus ride on cleaner side streets.",
            personalExposureNote = "Choosing side streets away from idling arterials modestly lowers near-road NO2/PM exposure; well-fitting N95/KN95/FFP2 masks further reduce inhaled PM2.5 when outdoor travel is unavoidable.",
            emissionsNote = "Eliminating short cold-start car trips lowers local tailpipe PM2.5 and NO2 (Qualitative estimate; citywide impact grows with collective adoption).",
            tradeOffNote = "Requires 10–15 minutes of planning; confirm winter transit schedules and accessible stops locally.",
            certaintyLabel = "Needs Local Validation",
            sourceNote = "US EPA Cold-Start Emissions Guidance & EEA Urban Mobility Briefs"
        ),
        EvidenceGuideItem(
            id = "clean_heating_drafts",
            title = "Skip Recreational Wood Fires & Seal Cold Window Drafts",
            domain = "Lower-Emission Swaps",
            budgetTag = "Low Cost",
            tags = listOf("Renter-Safe", "Sensitive Groups"),
            summary = "Avoid wood-burning fireplaces when alternative heat is available—residential wood smoke is a major winter PM2.5 driver. Renters can use removable thermal curtains or painter's-tape weatherstrip kits to cut heat loss.",
            personalExposureNote = "Strong reduction in both indoor smoke leakage and neighborhood chimney smoke (Evidence-backed).",
            emissionsNote = "High local PM2.5 emissions reduction per household when substituting cleaner heat for wood burning.",
            tradeOffNote = "Thermal curtains or draft snakes cost $0–$25 and lower utility bills; check local burn-ban alerts and utility assistance programs.",
            certaintyLabel = "Needs Local Validation",
            sourceNote = "US EPA Burn Wise Program & WHO Winter PM2.5 Source Apportionment"
        ),
        EvidenceGuideItem(
            id = "community_clean_air_spaces",
            title = "Use & Share Local Public Clean-Air Spaces (Libraries, Rec Centers)",
            domain = "Lower-Emission Swaps",
            budgetTag = "$0 Free",
            tags = listOf("No Purifier", "No Car", "Sensitive Groups"),
            summary = "During multi-day severe inversions, public libraries and community centers with maintained HVAC filtration can offer free daytime relief for families without home purifiers.",
            personalExposureNote = "Potentially significant daytime exposure drop—depends on the building's actual HVAC maintenance and travel exposure getting there.",
            emissionsNote = "Shared heated/filtered spaces avoid duplicating energy use across many homes.",
            tradeOffNote = "Always verify current hours, transit access, and filtration status with municipal offices.",
            certaintyLabel = "Needs Local Validation",
            sourceNote = "CDC Clean Air Shelters & Municipal Air Quality Action Plans"
        )
    )

    val exampleFamilyConversation: List<ChatMessage> = listOf(
        ChatMessage(
            id = "ex_1",
            isUser = true,
            text = "It's super hazy here in Salt Lake City this morning. We rent a 2-bedroom apartment, don't have an air purifier, and have a 6-year-old with mild asthma. We usually drive 10 minutes to school and then I take the bus to work. What should we do today?"
        ),
        ChatMessage(
            id = "ex_2",
            isUser = false,
            text = """I'm glad you checked in—winter inversions are stressful when you're looking out for a child with asthma. First, a quick reminder: I'm not a medical professional, so please follow your child's asthma action plan, keep their rescue inhaler handy, and contact their clinician or urgent care right away if they have wheezing, persistent coughing, or trouble breathing.

Before I tailor the afternoon plan, two quick questions (skip if you're rushing):
1. Does your kitchen stove hood vent outside, or just blow air back into the room?
2. Is there a school carpool or parent walking group on your block?

Here are prioritized, $0 renter-safe steps for today:

1. Indoor Protection (Highest Priority — $0)
• Keep windows closed while smog is elevated; avoid opening them until official local monitors show cleaner air.
• Pick one interior bedroom as a "clean-air room" with the door closed, and skip candles, incense, or high-heat frying today (microwave, boil, or bake instead).
• Impact: Reduces indoor fine-particle buildup (Evidence-backed principle; exact indoor drop varies by apartment air leakage since you don't have a HEPA unit yet). Emissions impact: Neutral.

2. School Commute & Lower-Emission Alternative
• Driving a cold engine for a 10-minute trip produces disproportionately high tailpipe exhaust per mile. If a neighbor is already driving to the same school, combining into one carpool—or taking a single bus ride with a well-fitting child-sized KN95/KF94 if tolerated and safe—cuts a cold-start trip.
• Impact: A well-fitting respirator reduces inhaled PM2.5 outdoors (Evidence-backed, fit-dependent). Skipping one short cold-start car trip lowers household tailpipe emissions (Qualitative estimate; citywide smog only shifts meaningfully when many households do this together).
• Trade-off: Carpooling or transit may add 10–15 minutes in cold weather—choose whichever keeps your 6-year-old's outdoor waiting time shortest today.

3. Budget-Friendly Next Step (Optional)
• If multi-day inversions are common this winter, a DIY box-fan filter (~$60–$90 with MERV-13 filters and a modern safety-listed fan) or checking your city's public library for filtered indoor play spaces can help—confirm local library hours and transit routes before heading out."""
        )
    )

    val blueprintSections: List<BlueprintSection> = listOf(
        BlueprintSection(
            number = 1,
            title = "Product Concept",
            subtitle = "Household protection meets collective neighborhood clean-air action",
            bullets = listOf(
                "Target Users: Urban families (especially renters, lower-income households, car-free commuters, and homes with children, older adults, pregnant people, or heart/lung sensitivities) plus neighborhood organizers.",
                "Problem Solved: Generic AQI numbers cause anxiety without answering 'What can my household actually afford to do right now—and how do we avoid adding to the smog?'",
                "Value Proposition: ClearAir pairs live (or transparently unavailable) air data with empathetic, budget-aware indoor protection, lower-emission daily swaps, and hyper-local community sharing."
            )
        ),
        BlueprintSection(
            number = 2,
            title = "Core Experience & Data Minimization",
            subtitle = "Zero street addresses, zero medical records, high practical relevance",
            bullets = listOf(
                "5 Core Journeys: Privacy-first onboarding -> Daily Smog Briefing & Checklist -> Conversational AI Check-In -> Indoor & Lower-Emission Swaps Library -> Community Clean-Air Board.",
                "Minimal Data Asked: City/area name (no exact street address), housing type, filtration access, mobility mode, budget tier, and broad sensitivity tags (no diagnoses or patient names).",
                "Explicit Privacy Guardrails: No background GPS tracking, no PII in community posts, and user-controlled profile edits or sign-out anytime."
            )
        ),
        BlueprintSection(
            number = 3,
            title = "Personalization & Honest Data Logic",
            subtitle = "Separates live measurements from general readiness guidance",
            bullets = listOf(
                "Context Inputs: Live Open-Meteo US AQI, PM2.5, PM10, NO2, temperature, and wind speed (inversion trap detection) combined with household constraints.",
                "Strict Honesty Fallback: When live monitors are unreachable, ClearAir switches to 'Live AQI Unavailable — General Guidance Mode' and explicitly refuses to fabricate readings.",
                "Constraint Filtering: Renters receive no-drill/draft-seal ideas; $0-budget households see free habits before DIY or HEPA purchases; car-free users see transit/side-street routing."
            )
        ),
        BlueprintSection(
            number = 4,
            title = "Transparent Impact Explanations",
            subtitle = "Separating personal lung protection from community emissions",
            bullets = listOf(
                "Two Distinct Axes: Every recommendation separates Personal Exposure Reduction (your lungs today) from Household/Community Emissions (pollutants added to shared air).",
                "Certainty Badges: Every claim is tagged as Evidence-Backed Fact, Qualitative Estimate, or Needs Local Validation—never implying precise clinical outcomes without proof.",
                "Trade-Off Honesty: Explicitly surfaces cost, commute time, indoor comfort, and filter-maintenance requirements."
            )
        ),
        BlueprintSection(
            number = 5,
            title = "Assistant Behavior & Medical Safety",
            subtitle = "Ready-to-use system prompt wired live into Firebase AI Logic",
            bullets = listOf(
                "Tone: Calm, empathetic, plain language, zero guilt or blame, concise scannable bullets.",
                "Vulnerable Group Safeguards: Proactive guidance for children, 65+, pregnant people, and heart/lung conditions.",
                "Medical Boundary: Clear disclaimer that ClearAir is not a clinician or emergency alert system; directs urgent symptoms (wheezing, chest pain, breathing trouble) to immediate medical care and local public health authorities."
            )
        ),
        BlueprintSection(
            number = 6,
            title = "Evidence Base & Practical Limits",
            subtitle = "Grounded in WHO, US EPA, and CDC public-health consensus",
            bullets = listOf(
                "No Unsafe Ventilation: Never tells families to open windows without checking that outdoor air is cleaner than indoor air.",
                "Myth Correction: Clearly states that houseplants alone cannot meaningfully remove winter PM2.5 smog.",
                "Filtration Realism: Notes that HEPA and DIY Corsi-Rosenthal filters depend on room volume, CADR airflow, door sealing, safety-listed fans, and filter replacement—and warns against ozone ionizers.",
                "Local Validation Needed: School air policies, burn bans, public clean-air shelters, and transit schedules always carry a local-verification cue."
            )
        ),
        BlueprintSection(
            number = 7,
            title = "Example Family Interaction",
            subtitle = "Realistic severe-inversion Salt Lake City renter scenario",
            bullets = listOf(
                "Demonstrated live in the Assistant tab via 'Load Family Example': a renting family with a 6-year-old with asthma and no air purifier.",
                "Shows minimal follow-up questions (2 optional questions), $0 indoor protection first, cold-start carpool/transit alternatives, and honest uncertainty notes."
            )
        ),
        BlueprintSection(
            number = 8,
            title = "MVP Scope, Integrations & Evaluation",
            subtitle = "Focused first release with measurable trust and equity metrics",
            bullets = listOf(
                "MVP Stack: Android Jetpack Compose + Firebase AI Logic (Gemini 3.8 Flash + App Check) + Cloud Firestore (Google Sign-In via Credential Manager) + Open-Meteo Live Air/Weather API.",
                "Evaluation Metrics: Usefulness (% completing >=1 daily action), Safety (0% unsafe ventilation/medical hallucination in red-team audits), Accessibility (WCAG AA contrast, 48dp targets, <=8th-grade reading level), Trust (% rating impact uncertainty clear), Equity (adoption across renters & zero-cost tier)."
            )
        )
    )
}
