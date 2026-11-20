package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HousingType(val label: String, val note: String) {
    RENTER_APARTMENT("Apartment Renter", "No structural changes; portable/draft-seal focus"),
    RENTER_HOUSE("House Renter", "Limited HVAC control; room-zoning & exhaust habits"),
    HOMEOWNER("Homeowner", "Can upgrade HVAC filters & weatherization"),
    SHARED_HOUSING("Shared / Dorm", "Single-room clean-air zone focus");

    companion object {
        fun fromRaw(raw: String): HousingType =
            entries.firstOrNull { it.name == raw } ?: RENTER_APARTMENT
    }
}

enum class FiltrationAccess(val label: String) {
    NONE("No Air Purifier"),
    DIY_FILTER("DIY Box-Fan Filter"),
    PORTABLE_HEPA("Portable HEPA Unit"),
    CENTRAL_HVAC("Central HVAC (MERV 13+)");

    companion object {
        fun fromRaw(raw: String): FiltrationAccess =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MobilityMode(val label: String) {
    TRANSIT_WALK("Walk & Public Transit"),
    BIKE("Bicycle / E-Bike"),
    CAR("Personal Vehicle"),
    ACCESSIBLE_TRANSIT("Step-Free / Accessible"),
    MIXED("Mixed Commute");

    companion object {
        fun fromRaw(raw: String): MobilityMode =
            entries.firstOrNull { it.name == raw } ?: TRANSIT_WALK
    }
}

enum class BudgetTier(val label: String) {
    ZERO_COST("$0 Free Actions First"),
    LOW_BUDGET("Budget-Conscious"),
    FLEXIBLE("Flexible Budget");

    companion object {
        fun fromRaw(raw: String): BudgetTier =
            entries.firstOrNull { it.name == raw } ?: ZERO_COST
    }
}

enum class SensitivityGroup(val label: String, val guidanceTag: String) {
    CHILDREN("Young Children", "Higher breathing rate per body weight; limit vigorous outdoor play on smog days"),
    OLDER_ADULTS("Older Adults (65+)", "Greater cardiovascular and respiratory sensitivity to PM2.5"),
    PREGNANT("Pregnant Person", "Extra precaution against prolonged high fine-particle exposure"),
    HEART_LUNG("Heart / Lung Condition", "Follow clinician action plan; keep rescue inhalers/medications ready"),
    OUTDOOR_WORKER("Outdoor Commuter / Worker", "Consider fit-tested N95/KN95/FFP2 when outdoors in severe smog");

    companion object {
        fun fromRaw(raw: String): SensitivityGroup? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class CheckInCategory(val label: String) {
    INDOOR("Indoor Air"),
    COMMUTE("Commute & Errands"),
    ENERGY("Home Energy"),
    COMMUNITY("Community");

    companion object {
        fun fromRaw(raw: String): CheckInCategory =
            entries.firstOrNull { it.name == raw } ?: INDOOR
    }
}

enum class CommunityCategory(val label: String) {
    CLEAN_AIR_SPACE("Clean-Air Space"),
    COMMUTE_SHARE("Carpool / Walking Bus"),
    SMOG_OBSERVATION("Local Observation"),
    RENTER_TIP("Renter / Budget Tip");

    companion object {
        fun fromRaw(raw: String): CommunityCategory =
            entries.firstOrNull { it.name == raw } ?: RENTER_TIP
    }
}

@Keep
@IgnoreExtraProperties
data class HouseholdProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityName: String = "Salt Lake City",
    val latitude: Double = 40.7608,
    val longitude: Double = -111.8910,
    val housingType: String = HousingType.RENTER_APARTMENT.name,
    val filtrationAccess: String = FiltrationAccess.NONE.name,
    val mobilityMode: String = MobilityMode.TRANSIT_WALK.name,
    val budgetTier: String = BudgetTier.ZERO_COST.name,
    val sensitivityGroups: List<String> = listOf(SensitivityGroup.CHILDREN.name),
    val accessibilityNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyCheckIn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateLabel: String = "",
    val cityName: String = "",
    val aqiAtCheckIn: Int = -1,
    val aqiAvailable: Boolean = false,
    val title: String = "",
    val category: String = CheckInCategory.INDOOR.name,
    val exposureBenefit: String = "",
    val emissionsBenefit: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorLabel: String = "Local Neighbor",
    val cityName: String = "",
    val category: String = CommunityCategory.RENTER_TIP.name,
    val title: String = "",
    val body: String = "",
    val helpfulCount: Long = 0L,
    val visibility: String = "COMMUNITY_PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CityOption(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayName: String
        get() = listOf(name, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

enum class AqiBand(val label: String, val rangeText: String, val summary: String) {
    GOOD("Good", "0–50", "Air quality is generally favorable; brief window ventilation is typically safe."),
    MODERATE("Moderate", "51–100", "Acceptable for most; unusually sensitive people may notice symptoms during heavy exertion."),
    SENSITIVE("Unhealthy for Sensitive Groups", "101–150", "Children, older adults, pregnant people, and those with heart or lung conditions should reduce prolonged outdoor exertion."),
    UNHEALTHY("Unhealthy", "151–200", "Everyone may begin to experience effects; prioritize indoor filtered air and lower-emission trips."),
    VERY_UNHEALTHY("Very Unhealthy", "201–300", "Severe smog alert: minimize outdoor exposure, keep windows sealed, and follow local health advisories."),
    HAZARDOUS("Hazardous", "301+", "Emergency-level pollution: stay indoors in the cleanest available room and follow local official instructions."),
    UNAVAILABLE("Live AQI Unavailable", "—", "Reliable live AQI could not be reached. Showing general winter-smog readiness guidance—check local official monitors.");

    companion object {
        fun fromUsAqi(aqi: Int?): AqiBand = when {
            aqi == null || aqi < 0 -> UNAVAILABLE
            aqi <= 50 -> GOOD
            aqi <= 100 -> MODERATE
            aqi <= 150 -> SENSITIVE
            aqi <= 200 -> UNHEALTHY
            aqi <= 300 -> VERY_UNHEALTHY
            else -> HAZARDOUS
        }
    }
}

data class AirQualitySnapshot(
    val cityName: String,
    val usAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val no2: Double,
    val temperatureC: Double?,
    val windSpeedKmh: Double?,
    val inversionRiskNote: String,
    val fetchedAtLabel: String,
    val dataSourceLabel: String = "Open-Meteo Air Quality & Weather Model (Live)"
) {
    val band: AqiBand get() = AqiBand.fromUsAqi(usAqi)
}

sealed interface AirQualityState {
    data object Loading : AirQualityState
    data class Live(val snapshot: AirQualitySnapshot) : AirQualityState
    data class Unavailable(val cityName: String, val reason: String) : AirQualityState
}

data class PersonalizedRecommendation(
    val title: String,
    val category: CheckInCategory,
    val whyItFits: String,
    val personalExposureImpact: String,
    val householdEmissionsImpact: String,
    val costAndConvenience: String,
    val evidenceLevel: String // "Evidence-Backed", "Estimated", or "Needs Local Validation"
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
