package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MoodPartnerAiService
import com.example.data.Booking
import com.example.data.BuiltInCompanions
import com.example.data.ChatMessage
import com.example.data.CompanionCard
import com.example.data.CompanionMatch
import com.example.data.CompanionProfile
import com.example.data.EmotionalMood
import com.example.data.GenderFilter
import com.example.data.MoodLog
import com.example.data.OWNER_ADMIN_EMAIL
import com.example.data.PartnerTone
import com.example.data.RegistrationBankSettings
import com.example.data.RentPalRepository
import com.example.data.UserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ChatStreamState(
    val activeMatchId: String? = null,
    val isResponding: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null
)

class RentPalViewModel(
    private val repository: RentPalRepository,
    private val aiService: MoodPartnerAiService,
    val currentUserId: String
) : ViewModel() {

    val userAccountState: StateFlow<UiState<UserAccount?>> = repository.observeUserAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing user account", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load account"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val publicProfilesFlow = repository.observePublicProfiles()
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing public companion profiles", root)
            emit(emptyList())
        }

    private val _genderFilter = MutableStateFlow(GenderFilter.ALL)
    val genderFilter: StateFlow<GenderFilter> = _genderFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val companionsState: StateFlow<List<CompanionCard>> = combine(
        publicProfilesFlow,
        _genderFilter,
        _searchQuery
    ) { communityProfiles, filter, query ->
        val communityCards = communityProfiles
            .filter { it.ownerId != currentUserId }
            .map { profile -> profile.toCompanionCard() }

        val combined = BuiltInCompanions.all + communityCards
        val genderFiltered = when (filter) {
            GenderFilter.ALL -> combined
            GenderFilter.BOY -> combined.filter { it.gender.equals("Boy", ignoreCase = true) }
            GenderFilter.GIRL -> combined.filter { it.gender.equals("Girl", ignoreCase = true) }
        }

        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            genderFiltered
        } else {
            genderFiltered.filter { card ->
                card.displayName.contains(trimmedQuery, ignoreCase = true) ||
                    card.vibeTag.contains(trimmedQuery, ignoreCase = true) ||
                    card.city.contains(trimmedQuery, ignoreCase = true) ||
                    card.interests.any { it.contains(trimmedQuery, ignoreCase = true) }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BuiltInCompanions.all
    )

    val allCompanions: StateFlow<List<CompanionCard>> = publicProfilesFlow
        .map { communityProfiles ->
            BuiltInCompanions.all + communityProfiles.map { it.toCompanionCard() }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = BuiltInCompanions.all
        )

    val matchesState: StateFlow<UiState<List<CompanionMatch>>> = repository.observeMatches(currentUserId)
        .map<List<CompanionMatch>, UiState<List<CompanionMatch>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing matches", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load conversations"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val bookingsState: StateFlow<UiState<List<Booking>>> = repository.observeBookings(currentUserId)
        .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing bookings", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load bookings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val moodLogsState: StateFlow<UiState<List<MoodLog>>> = repository.observeMoodLogs(currentUserId)
        .map<List<MoodLog>, UiState<List<MoodLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing mood logs", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load mood history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val registrationBankState: StateFlow<RegistrationBankSettings> = repository.observeRegistrationBankSettings()
        .map { settings -> settings ?: RegistrationBankSettings() }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing registration bank settings", root)
            emit(RegistrationBankSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = RegistrationBankSettings()
        )

    private val _selectedMatchId = MutableStateFlow<String?>(null)
    val selectedMatchId: StateFlow<String?> = _selectedMatchId.asStateFlow()

    private val _messagesForChat = MutableStateFlow<UiState<List<ChatMessage>>>(UiState.Loading)
    val messagesForChat: StateFlow<UiState<List<ChatMessage>>> = _messagesForChat.asStateFlow()

    private val _chatStreamState = MutableStateFlow(ChatStreamState())
    val chatStreamState: StateFlow<ChatStreamState> = _chatStreamState.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var messageObserverJob: kotlinx.coroutines.Job? = null

    fun setGenderFilter(filter: GenderFilter) {
        _genderFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearChatError() {
        _chatStreamState.value = _chatStreamState.value.copy(errorMessage = null)
    }

    fun openMatchChat(matchId: String) {
        if (_selectedMatchId.value == matchId && messageObserverJob?.isActive == true) return
        _selectedMatchId.value = matchId
        messageObserverJob?.cancel()
        _messagesForChat.value = UiState.Loading
        messageObserverJob = viewModelScope.launch {
            repository.observeMessages(currentUserId, matchId)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    Log.w(TAG, "Error observing chat messages", root)
                    _messagesForChat.value = UiState.Error(
                        root.localizedMessage ?: "Failed to load messages"
                    )
                }
                .collect { messages ->
                    _messagesForChat.value = UiState.Success(messages)
                }
        }
    }

    fun completeRegistration(
        displayName: String,
        email: String,
        gender: String,
        lookingFor: String,
        age: Long,
        city: String,
        bio: String,
        publishToDiscover: Boolean,
        vibeTag: String,
        hourlyRate: Long,
        interests: List<String>,
        paymentMethod: String = "BANK_TRANSFER",
        paymentReference: String = ""
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.registerAndActivatePass(
                displayName = displayName,
                email = email,
                gender = gender,
                lookingFor = lookingFor,
                age = age,
                city = city,
                bio = bio,
                publishToDiscover = publishToDiscover,
                vibeTag = vibeTag,
                hourlyRate = hourlyRate,
                interests = interests,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Rs. 500 Registration Pass activated! Welcome to Blind Date."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to complete registration."
            }
        }
    }

    fun saveRegistrationBankSettings(
        bankName: String,
        accountHolderName: String,
        accountNumber: String,
        routingOrIfsc: String,
        upiId: String,
        instructions: String,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveRegistrationBankSettings(
                bankName = bankName,
                accountHolderName = accountHolderName,
                accountNumber = accountNumber,
                routingOrIfsc = routingOrIfsc,
                upiId = upiId,
                instructions = instructions,
                enabled = enabled
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Receiving bank account updated for Rs. 500 registration fees."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not save bank account settings."
            }
        }
    }

    fun updateProfile(
        displayName: String,
        gender: String,
        lookingFor: String,
        age: Long,
        city: String,
        bio: String,
        publishToDiscover: Boolean,
        vibeTag: String,
        hourlyRate: Long
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateProfilePreferences(
                displayName = displayName,
                gender = gender,
                lookingFor = lookingFor,
                age = age,
                city = city,
                bio = bio,
                publishToDiscover = publishToDiscover,
                vibeTag = vibeTag,
                hourlyRate = hourlyRate
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Profile preferences updated."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not update profile."
            }
        }
    }

    fun startOrUpdateConversationWithMood(
        companion: CompanionCard,
        mood: EmotionalMood,
        intensity: Int,
        moodNote: String,
        preferredTone: PartnerTone,
        userName: String,
        onNavigateToChat: (String) -> Unit
    ) {
        viewModelScope.launch {
            _chatStreamState.value = ChatStreamState(
                activeMatchId = companion.id,
                isResponding = true,
                streamingText = "",
                errorMessage = null
            )

            // Save initial match state immediately and navigate smoothly so user sees streaming reply
            val initResult = repository.startOrUpdateMatchWithMood(
                companion = companion,
                mood = mood,
                intensity = intensity,
                moodNote = moodNote,
                preferredTone = preferredTone,
                openingMessage = null
            )
            if (initResult.isFailure) {
                _chatStreamState.value = ChatStreamState(
                    activeMatchId = companion.id,
                    isResponding = false,
                    errorMessage = initResult.exceptionOrNull()?.localizedMessage
                        ?: "Unable to start conversation."
                )
                return@launch
            }

            openMatchChat(companion.id)
            onNavigateToChat(companion.id)

            try {
                val greeting = aiService.generateMoodCheckInGreeting(
                    companion = companion,
                    mood = mood,
                    intensity = intensity,
                    moodNote = moodNote,
                    tone = preferredTone,
                    userName = userName,
                    onStreamChunk = { partial ->
                        _chatStreamState.value = _chatStreamState.value.copy(
                            activeMatchId = companion.id,
                            isResponding = true,
                            streamingText = partial
                        )
                    }
                )

                if (greeting.isBlank()) {
                    _chatStreamState.value = ChatStreamState(
                        activeMatchId = companion.id,
                        isResponding = false,
                        errorMessage = "Partner returned an empty response. Try sending a message."
                    )
                    return@launch
                }

                repository.startOrUpdateMatchWithMood(
                    companion = companion,
                    mood = mood,
                    intensity = intensity,
                    moodNote = moodNote,
                    preferredTone = preferredTone,
                    openingMessage = greeting
                )
                _chatStreamState.value = ChatStreamState(activeMatchId = companion.id)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mood check-in greeting timed out", e)
                _chatStreamState.value = ChatStreamState(
                    activeMatchId = companion.id,
                    isResponding = false,
                    errorMessage = "Response timed out. Please try sending a message."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate mood check-in greeting", e)
                _chatStreamState.value = ChatStreamState(
                    activeMatchId = companion.id,
                    isResponding = false,
                    errorMessage = e.localizedMessage ?: "AI companion could not respond."
                )
            }
        }
    }

    fun sendChatMessage(
        match: CompanionMatch,
        companion: CompanionCard,
        historyMessages: List<ChatMessage>,
        userText: String,
        userName: String
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _chatStreamState.value.isResponding) return

        val mood = EmotionalMood.fromLabel(match.currentMood)
        val tone = PartnerTone.fromLabel(match.preferredTone)

        viewModelScope.launch {
            _chatStreamState.value = ChatStreamState(
                activeMatchId = match.companionId,
                isResponding = true,
                streamingText = "",
                errorMessage = null
            )

            try {
                val aiReply = aiService.streamReply(
                    companion = companion,
                    mood = mood,
                    intensity = match.moodIntensity.toInt().coerceIn(1, 5),
                    moodNote = match.moodNote,
                    tone = tone,
                    userName = userName,
                    historyMessages = historyMessages,
                    userMessage = trimmed,
                    onStreamChunk = { partial ->
                        _chatStreamState.value = _chatStreamState.value.copy(
                            activeMatchId = match.companionId,
                            isResponding = true,
                            streamingText = partial
                        )
                    }
                )

                if (aiReply.isBlank()) {
                    _chatStreamState.value = ChatStreamState(
                        activeMatchId = match.companionId,
                        isResponding = false,
                        errorMessage = "Partner returned an empty reply. Please try again."
                    )
                    return@launch
                }

                val saveResult = repository.saveChatTurn(
                    matchId = match.companionId,
                    userText = trimmed,
                    aiText = aiReply,
                    moodTag = mood.label,
                    toneUsed = tone.label
                )
                if (saveResult.isFailure) {
                    _chatStreamState.value = ChatStreamState(
                        activeMatchId = match.companionId,
                        isResponding = false,
                        errorMessage = saveResult.exceptionOrNull()?.localizedMessage
                            ?: "Could not save message."
                    )
                } else {
                    _chatStreamState.value = ChatStreamState(activeMatchId = match.companionId)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat reply timed out", e)
                _chatStreamState.value = ChatStreamState(
                    activeMatchId = match.companionId,
                    isResponding = false,
                    errorMessage = "Response timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat reply failed", e)
                _chatStreamState.value = ChatStreamState(
                    activeMatchId = match.companionId,
                    isResponding = false,
                    errorMessage = e.localizedMessage ?: "Failed to reach companion."
                )
            }
        }
    }

    fun createBooking(
        companion: CompanionCard,
        activityType: String,
        dateLabel: String,
        timeSlot: String,
        durationHours: Long,
        moodAtBooking: String,
        notes: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createBooking(
                companion = companion,
                activityType = activityType,
                dateLabel = dateLabel,
                timeSlot = timeSlot,
                durationHours = durationHours,
                moodAtBooking = moodAtBooking,
                notes = notes
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Hangout booked with ${companion.displayName}!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to create booking."
            }
        }
    }

    fun updateBookingStatus(bookingId: String, newStatus: String) {
        viewModelScope.launch {
            val result = repository.updateBookingStatus(bookingId, newStatus)
            result.onSuccess {
                _feedbackMessage.value = if (newStatus == "COMPLETED") {
                    "Hangout marked as completed."
                } else {
                    "Booking cancelled."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not update booking."
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable? {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            return null
        }
        return firestoreError ?: error
    }

    private fun CompanionProfile.toCompanionCard(): CompanionCard = CompanionCard(
        id = ownerId,
        displayName = displayName,
        age = age.toInt(),
        gender = gender,
        vibeTag = vibeTag,
        bio = bio,
        city = city,
        hourlyRate = hourlyRate,
        interests = interests,
        avatarKey = avatarKey,
        rating = 4.9,
        personaStyle = "You are $displayName, a $age-year-old $gender friend and dating companion from $city. Vibe: $vibeTag. Bio: $bio.",
        isCommunityMember = true
    )

    private companion object {
        const val TAG = "RentPalVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
