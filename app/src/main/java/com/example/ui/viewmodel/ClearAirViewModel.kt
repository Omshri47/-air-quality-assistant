package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.content.BlueprintAndEvidenceCatalog
import com.example.data.model.AirQualityState
import com.example.data.model.ChatMessage
import com.example.data.model.CheckInCategory
import com.example.data.model.CityOption
import com.example.data.model.CommunityCategory
import com.example.data.model.CommunityPost
import com.example.data.model.DailyCheckIn
import com.example.data.model.HouseholdProfile
import com.example.data.model.PersonalizedRecommendation
import com.example.data.model.UiState
import com.example.data.remote.AirQualityRemoteRepository
import com.example.data.repository.ClearAirAiRepository
import com.example.data.repository.ClearAirRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "ClearAirViewModel"

sealed interface DailyPlanUiState {
    data object Idle : DailyPlanUiState
    data object Loading : DailyPlanUiState
    data class Ready(
        val briefing: String,
        val recommendations: List<PersonalizedRecommendation>
    ) : DailyPlanUiState
    data class Error(val message: String) : DailyPlanUiState
}

class ClearAirViewModel(
    private val repository: ClearAirRepository,
    private val airRemoteRepository: AirQualityRemoteRepository = AirQualityRemoteRepository(),
    private val aiRepository: ClearAirAiRepository = ClearAirAiRepository()
) : ViewModel() {

    val profileState: StateFlow<UiState<HouseholdProfile?>> = repository.observeHouseholdProfile()
        .map<HouseholdProfile?, UiState<HouseholdProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load household profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val checkInsState: StateFlow<UiState<List<DailyCheckIn>>> = repository.observeCheckIns()
        .map<List<DailyCheckIn>, UiState<List<DailyCheckIn>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load daily check-ins."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> = repository.observeCommunityPosts()
        .map<List<CommunityPost>, UiState<List<CommunityPost>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load community updates."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _airQualityState = MutableStateFlow<AirQualityState>(AirQualityState.Loading)
    val airQualityState: StateFlow<AirQualityState> = _airQualityState.asStateFlow()

    private val _cityResults = MutableStateFlow<List<CityOption>>(airRemoteRepository.presetCities)
    val cityResults: StateFlow<List<CityOption>> = _cityResults.asStateFlow()

    private val _isSearchingCities = MutableStateFlow(false)
    val isSearchingCities: StateFlow<Boolean> = _isSearchingCities.asStateFlow()

    private val _dailyPlanState = MutableStateFlow<DailyPlanUiState>(DailyPlanUiState.Idle)
    val dailyPlanState: StateFlow<DailyPlanUiState> = _dailyPlanState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome_0",
                isUser = false,
                text = "Hi, I'm ClearAir. Ask me about today's smog, school commutes, renter-safe indoor air steps, or lower-emission alternatives—tailored to your budget and household.\n\nReminder: I'm not a medical professional. Follow local public-health advisories and seek medical care right away for urgent or worsening symptoms."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAssistantStreaming = MutableStateFlow(false)
    val isAssistantStreaming: StateFlow<Boolean> = _isAssistantStreaming.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var lastFetchedCoords: Pair<Double, Double>? = null
    private var citySearchJob: Job? = null
    private var streamJob: Job? = null

    init {
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success) {
                    val effective = state.data ?: HouseholdProfile()
                    val coords = effective.latitude to effective.longitude
                    if (lastFetchedCoords != coords) {
                        lastFetchedCoords = coords
                        refreshAirQuality(effective.cityName, effective.latitude, effective.longitude)
                    }
                }
            }
        }
    }

    fun currentEffectiveProfile(): HouseholdProfile {
        val state = profileState.value
        return (state as? UiState.Success)?.data ?: HouseholdProfile()
    }

    fun hasSavedProfile(): Boolean {
        val state = profileState.value
        return state is UiState.Success && state.data != null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearAssistantError() {
        _assistantError.value = null
    }

    fun refreshAirQuality(cityName: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _airQualityState.value = AirQualityState.Loading
            _airQualityState.value = airRemoteRepository.fetchLiveAirQuality(
                cityName = cityName,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun searchCities(query: String) {
        citySearchJob?.cancel()
        citySearchJob = viewModelScope.launch {
            _isSearchingCities.value = true
            try {
                _cityResults.value = airRemoteRepository.searchCities(query)
            } finally {
                _isSearchingCities.value = false
            }
        }
    }

    fun selectCity(city: CityOption) {
        val existing = currentEffectiveProfile()
        val updated = existing.copy(
            cityName = city.name,
            latitude = city.latitude,
            longitude = city.longitude
        )
        saveHouseholdProfile(updated)
        refreshAirQuality(city.name, city.latitude, city.longitude)
    }

    fun saveHouseholdProfile(profile: HouseholdProfile) {
        viewModelScope.launch {
            val result = repository.saveHouseholdProfile(
                profile = profile,
                alreadyExists = hasSavedProfile()
            )
            result.onSuccess {
                _statusMessage.value = "Household preferences saved."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save profile."
            }
        }
    }

    fun generatePersonalizedDailyPlan() {
        viewModelScope.launch {
            _dailyPlanState.value = DailyPlanUiState.Loading
            try {
                val (briefing, recs) = aiRepository.generateDailyPlan(
                    profile = currentEffectiveProfile(),
                    airQuality = _airQualityState.value
                )
                _dailyPlanState.value = DailyPlanUiState.Ready(briefing, recs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily plan error", e)
                _dailyPlanState.value = DailyPlanUiState.Error(
                    e.localizedMessage ?: "Could not generate today's tailored plan. Please retry."
                )
            }
        }
    }

    fun saveRecommendationToCheckIns(rec: PersonalizedRecommendation) {
        val profile = currentEffectiveProfile()
        val air = _airQualityState.value
        val aqiVal = (air as? AirQualityState.Live)?.snapshot?.usAqi ?: -1
        val aqiAvailable = air is AirQualityState.Live
        val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        viewModelScope.launch {
            val result = repository.addCheckIn(
                dateLabel = dateLabel,
                cityName = profile.cityName,
                aqiAtCheckIn = aqiVal,
                aqiAvailable = aqiAvailable,
                title = rec.title,
                category = rec.category,
                exposureBenefit = rec.personalExposureImpact,
                emissionsBenefit = rec.householdEmissionsImpact
            )
            result.onSuccess {
                _statusMessage.value = "Added to Today's Household Check-Ins."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save check-in."
            }
        }
    }

    fun addCustomCheckIn(
        title: String,
        category: CheckInCategory,
        exposureNote: String,
        emissionsNote: String
    ) {
        val profile = currentEffectiveProfile()
        val air = _airQualityState.value
        val aqiVal = (air as? AirQualityState.Live)?.snapshot?.usAqi ?: -1
        val aqiAvailable = air is AirQualityState.Live
        val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        viewModelScope.launch {
            val result = repository.addCheckIn(
                dateLabel = dateLabel,
                cityName = profile.cityName,
                aqiAtCheckIn = aqiVal,
                aqiAvailable = aqiAvailable,
                title = title,
                category = category,
                exposureBenefit = exposureNote,
                emissionsBenefit = emissionsNote
            )
            result.onSuccess {
                _statusMessage.value = "Action saved to your checklist."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save action."
            }
        }
    }

    fun toggleCheckIn(checkIn: DailyCheckIn) {
        viewModelScope.launch {
            val result = repository.toggleCheckInCompleted(checkIn.id, !checkIn.completed)
            result.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to update check-in."
            }
        }
    }

    fun deleteCheckIn(checkInId: String) {
        viewModelScope.launch {
            val result = repository.deleteCheckIn(checkInId)
            result.onSuccess {
                _statusMessage.value = "Check-in removed."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to delete check-in."
            }
        }
    }

    fun sendAssistantMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _isAssistantStreaming.value) return

        val priorHistory = _chatMessages.value
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderMsg = ChatMessage(id = assistantMsgId, isUser = false, text = "", isStreaming = true)

        _assistantError.value = null
        _chatMessages.value = priorHistory + userMsg + placeholderMsg
        _isAssistantStreaming.value = true

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            try {
                aiRepository.streamAssistantReply(
                    profile = currentEffectiveProfile(),
                    airQuality = _airQualityState.value,
                    history = priorHistory,
                    userMessage = trimmed
                ).collect { partialText ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = partialText, isStreaming = true)
                        } else msg
                    }
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == assistantMsgId) msg.copy(isStreaming = false) else msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat stream error", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                    .map { if (it.id == assistantMsgId) it.copy(isStreaming = false) else it }
                _assistantError.value = e.localizedMessage ?: "Assistant failed to respond. Please try again."
            } finally {
                _isAssistantStreaming.value = false
            }
        }
    }

    fun loadExampleFamilyConversation() {
        streamJob?.cancel()
        _isAssistantStreaming.value = false
        _assistantError.value = null
        _chatMessages.value = BlueprintAndEvidenceCatalog.exampleFamilyConversation
    }

    fun resetConversation() {
        streamJob?.cancel()
        _isAssistantStreaming.value = false
        _assistantError.value = null
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = "Conversation cleared. Tell me what your household is planning today (commute, school run, cooking, or indoor air), and I'll tailor practical options to your setup."
            )
        )
    }

    fun submitCommunityPost(
        cityName: String,
        category: CommunityCategory,
        title: String,
        body: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addCommunityPost(cityName, category, title, body)
            result.onSuccess {
                _statusMessage.value = "Community tip shared with neighbors."
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not publish update."
            }
        }
    }

    fun upvoteCommunityPost(postId: String) {
        viewModelScope.launch {
            val result = repository.upvoteCommunityPost(postId)
            result.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not mark helpful."
            }
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            val result = repository.deleteCommunityPost(postId)
            result.onSuccess {
                _statusMessage.value = "Post deleted."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not delete post."
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClearAirViewModel(
                repository = ClearAirRepository(context.applicationContext)
            ) as T
        }
    }
}
