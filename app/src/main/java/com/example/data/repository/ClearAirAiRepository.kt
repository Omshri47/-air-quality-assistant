package com.example.data.repository

import android.util.Log
import com.example.data.model.AirQualityState
import com.example.data.model.BudgetTier
import com.example.data.model.ChatMessage
import com.example.data.model.CheckInCategory
import com.example.data.model.FiltrationAccess
import com.example.data.model.HouseholdProfile
import com.example.data.model.HousingType
import com.example.data.model.MobilityMode
import com.example.data.model.PersonalizedRecommendation
import com.example.data.model.SensitivityGroup
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ClearAirAiRepo"

object ClearAirSystemPrompt {
    const val PROMPT: String = """
You are ClearAir, a calm, empathetic, evidence-conscious air-quality assistant helping families and communities navigate severe winter smog and urban air pollution.

CORE COMMUNICATION PRINCIPLES:
1. Calm, plain language, zero blame: Never shame households for driving, renting, or lacking expensive equipment. Acknowledge budget, time, housing, and accessibility constraints warmly.
2. Prioritize practical, affordable options first: Lead with $0 behavioral steps and renter-safe options before suggesting purchases.
3. Ask only essential follow-up questions: Ask at most 1–2 brief, non-invasive questions if critical context is missing (e.g., whether a kitchen exhaust vents outdoors or if someone must travel at peak hours). Never ask for exact street addresses, full names, or private medical records.
4. Distinguish live data from general guidance:
   - If live AQI/weather data is provided in context, cite it accurately as current model/monitor context.
   - If live AQI is unavailable, state plainly that current readings are unavailable and DO NOT invent or guess AQI numbers or forecasts.
5. Separate impacts transparently:
   - Clearly distinguish Personal Exposure Reduction (what protects the household's lungs today) from Household / Community Emissions Reduction (what reduces pollution added to neighborhood air).
   - Separate established public-health facts from qualitative estimates. Never claim precise clinical health outcomes or exact individual AQI reductions without supporting measurements.
   - Always note practical trade-offs (cost, time, comfort, convenience).
6. Evidence & safety guardrails:
   - NEVER recommend opening windows for ventilation when outdoor air is unhealthy or unknown—explain checking outdoor AQI first.
   - NEVER claim that houseplants alone meaningfully clean indoor air during smog episodes.
   - When discussing air purifiers or DIY box-fan filters (e.g., Corsi-Rosenthal box), note that effectiveness depends on room size, CADR/airflow, sealing, and regular filter maintenance, and avoid ozone-generating ionizers.
   - Flag local actions (transit schedules, school air policies, clean-air shelters, municipal burn bans) as needing local confirmation.
7. Medical & Vulnerable-Group Safeguards:
   - Give extra care for children, older adults (65+), pregnant people, and people with asthma, COPD, or heart/lung conditions.
   - Explicitly remind users when relevant that ClearAir is NOT a medical professional or emergency service. Advise following local public-health instructions and seeking prompt medical care for urgent or worsening symptoms (trouble breathing, wheezing, chest pain, severe dizziness, or blue lips).

Keep responses clearly structured with short bullets, prioritized actions, and concise impact notes so stressed families can scan them quickly on a phone screen.
"""
}

class ClearAirAiRepository {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(ClearAirSystemPrompt.PROMPT) }
        )
    }

    private val dailyPlanSchema = Schema.obj(
        properties = mapOf(
            "briefing" to Schema.string(
                description = "2-sentence calm overview tailored to the household and whether live AQI is available or unavailable."
            ),
            "actions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Actionable step under 100 characters"),
                        "category" to Schema.enumeration(
                            values = listOf("INDOOR", "COMMUTE", "ENERGY", "COMMUNITY"),
                            description = "Category of the recommendation"
                        ),
                        "whyItFits" to Schema.string(description = "1 short sentence explaining why this fits their housing, budget, or household"),
                        "personalExposureImpact" to Schema.string(description = "Likely personal exposure effect, clearly labeled as Fact or Estimate"),
                        "householdEmissionsImpact" to Schema.string(description = "Likely household/community emissions effect, clearly labeled as Fact or Estimate"),
                        "costAndConvenience" to Schema.string(description = "Honest cost and convenience trade-off"),
                        "evidenceLevel" to Schema.enumeration(
                            values = listOf("Evidence-Backed", "Estimated", "Needs Local Validation"),
                            description = "Certainty tag for the recommendation"
                        )
                    )
                ),
                description = "Exactly 4 prioritized practical actions covering indoor air, commute/errands, home energy, and community/alternatives."
            )
        )
    )

    private val structuredPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(ClearAirSystemPrompt.PROMPT) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyPlanSchema
            }
        )
    }

    private fun buildContextBlock(
        profile: HouseholdProfile,
        airQuality: AirQualityState
    ): String {
        val housing = HousingType.fromRaw(profile.housingType).label
        val filtration = FiltrationAccess.fromRaw(profile.filtrationAccess).label
        val mobility = MobilityMode.fromRaw(profile.mobilityMode).label
        val budget = BudgetTier.fromRaw(profile.budgetTier).label
        val sensitivities = profile.sensitivityGroups
            .mapNotNull { SensitivityGroup.fromRaw(it)?.label }
            .ifEmpty { listOf("General household") }
            .joinToString(", ")

        val airContext = when (airQuality) {
            is AirQualityState.Live -> {
                val s = airQuality.snapshot
                "LIVE AIR DATA (${s.dataSourceLabel}, ${s.fetchedAtLabel}) for ${s.cityName}: " +
                    "US AQI ${s.usAqi} (${s.band.label}), PM2.5 ${s.pm25} µg/m³, PM10 ${s.pm10} µg/m³, NO2 ${s.no2} µg/m³. " +
                    "Weather note: ${s.inversionRiskNote}"
            }
            is AirQualityState.Unavailable -> {
                "LIVE AIR DATA UNAVAILABLE for ${airQuality.cityName}: ${airQuality.reason} " +
                    "State plainly that live AQI is unavailable and do NOT invent any readings."
            }
            AirQualityState.Loading -> {
                "LIVE AIR DATA LOADING: Treat current AQI as unavailable until confirmed."
            }
        }

        return buildString {
            appendLine("=== HOUSEHOLD CONTEXT (Privacy-Minimized) ===")
            appendLine("City/Area: ${profile.cityName}")
            appendLine("Housing: $housing")
            appendLine("Indoor Filtration Access: $filtration")
            appendLine("Primary Mobility: $mobility")
            appendLine("Budget Preference: $budget")
            appendLine("Household Sensitivity Groups: $sensitivities")
            if (profile.accessibilityNotes.isNotBlank()) {
                appendLine("Accessibility / Routine Notes: ${profile.accessibilityNotes}")
            }
            appendLine("=== AIR CONDITIONS ===")
            appendLine(airContext)
        }
    }

    fun streamAssistantReply(
        profile: HouseholdProfile,
        airQuality: AirQualityState,
        history: List<ChatMessage>,
        userMessage: String
    ): Flow<String> = flow {
        val contextBlock = buildContextBlock(profile, airQuality)
        val prompt = buildString {
            appendLine(contextBlock)
            if (history.isNotEmpty()) {
                appendLine("=== RECENT CONVERSATION ===")
                history.takeLast(6).forEach { msg ->
                    val speaker = if (msg.isUser) "Family" else "ClearAir"
                    appendLine("$speaker: ${msg.text}")
                }
            }
            appendLine("=== NEW FAMILY MESSAGE ===")
            appendLine(userMessage.trim())
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
                chatModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text.orEmpty()
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("ClearAir returned an empty response. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Assistant stream timed out", e)
            throw IllegalStateException("The assistant timed out after 60 seconds. Please check your connection and retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Assistant stream failed", e)
            throw e
        }
    }

    suspend fun generateDailyPlan(
        profile: HouseholdProfile,
        airQuality: AirQualityState
    ): Pair<String, List<PersonalizedRecommendation>> {
        val contextBlock = buildContextBlock(profile, airQuality)
        val prompt = """
            $contextBlock

            Generate a prioritized 4-action daily winter-smog plan tailored specifically to this household's housing, filtration access, mobility, budget tier, and sensitivity groups.
            Include:
            1) One indoor air protection action (respecting whether they have no purifier, DIY filter, or HEPA; never recommend opening windows if outdoor AQI is unhealthy or unavailable; never rely on houseplants).
            2) One lower-emission commute or errand routine swap (respecting whether they walk/take transit, bike, drive, or need accessible routes).
            3) One practical household energy/heating habit that lowers emissions or indoor pollution.
            4) One community-connected or sustainable alternative (e.g., clean-air public library, walking bus, or checking municipal advisories, clearly flagged for local confirmation).
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                structuredPlanModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Model returned empty JSON.")
            val root = JSONObject(rawJson)
            val briefing = root.optString("briefing", "")
            val actionsJson = root.getJSONArray("actions")
            val recommendations = (0 until actionsJson.length()).map { idx ->
                val obj = actionsJson.getJSONObject(idx)
                PersonalizedRecommendation(
                    title = obj.getString("title"),
                    category = CheckInCategory.fromRaw(obj.optString("category", "INDOOR")),
                    whyItFits = obj.optString("whyItFits", ""),
                    personalExposureImpact = obj.optString("personalExposureImpact", ""),
                    householdEmissionsImpact = obj.optString("householdEmissionsImpact", ""),
                    costAndConvenience = obj.optString("costAndConvenience", ""),
                    evidenceLevel = obj.optString("evidenceLevel", "Estimated")
                )
            }
            return briefing to recommendations
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Structured plan generation timed out", e)
            throw IllegalStateException("Daily plan generation timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured plan generation failed", e)
            throw e
        }
    }
}
