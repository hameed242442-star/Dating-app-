package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.MoodPartnerAiService
import com.example.appcheck.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.BuiltInCompanions
import com.example.data.CompanionCard
import com.example.data.EmotionalMood
import com.example.data.OWNER_ADMIN_EMAIL
import com.example.data.PartnerTone
import com.example.data.RentPalRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookHangoutSheet
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MoodCheckInSheet
import com.example.ui.screens.PartnerChatScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegistrationOnboardingScreen
import com.example.ui.theme.RentPalTheme
import com.example.ui.viewmodel.RentPalViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            RentPalTheme {
                RentPalApp()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    CHATS("Chats", Icons.Rounded.Forum, Icons.Outlined.Forum),
    BOOKINGS("Bookings", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun RentPalApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedRentPalContent(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@Composable
private fun AuthenticatedRentPalContent(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    isEmailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RentPalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RentPalViewModel(
                    repository = RentPalRepository(db),
                    aiService = MoodPartnerAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val accountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val companions by viewModel.companionsState.collectAsStateWithLifecycle()
    val allCompanions by viewModel.allCompanions.collectAsStateWithLifecycle()
    val genderFilter by viewModel.genderFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val moodLogsState by viewModel.moodLogsState.collectAsStateWithLifecycle()
    val registrationBankSettings by viewModel.registrationBankState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesForChat.collectAsStateWithLifecycle()
    val streamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val isOwnerAdmin = userEmail.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val handleSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    when (val acct = accountState) {
        UiState.Loading -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            RegistrationOnboardingScreen(
                defaultName = userDisplayName,
                email = userEmail,
                bankSettings = registrationBankSettings,
                isSubmitting = isSubmitting,
                errorMessage = acct.message,
                onActivatePass = { name, gender, lookingFor, age, city, bio, publish, vibe, rate, paymentMethod, paymentRef ->
                    viewModel.completeRegistration(
                        displayName = name,
                        email = userEmail,
                        gender = gender,
                        lookingFor = lookingFor,
                        age = age,
                        city = city,
                        bio = bio,
                        publishToDiscover = publish,
                        vibeTag = vibe,
                        hourlyRate = rate,
                        interests = listOf("Coffee", "Music", "City Walks"),
                        paymentMethod = paymentMethod,
                        paymentReference = paymentRef
                    )
                },
                onSignOutClick = handleSignOut
            )
        }
        is UiState.Success -> {
            val account = acct.data
            if (account == null || account.registrationStatus != "ACTIVE") {
                RegistrationOnboardingScreen(
                    defaultName = account?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
                    email = userEmail,
                    bankSettings = registrationBankSettings,
                    isSubmitting = isSubmitting,
                    errorMessage = feedbackMessage,
                    onActivatePass = { name, gender, lookingFor, age, city, bio, publish, vibe, rate, paymentMethod, paymentRef ->
                        viewModel.completeRegistration(
                            displayName = name,
                            email = userEmail,
                            gender = gender,
                            lookingFor = lookingFor,
                            age = age,
                            city = city,
                            bio = bio,
                            publishToDiscover = publish,
                            vibeTag = vibe,
                            hourlyRate = rate,
                            interests = listOf("Coffee", "Music", "City Walks"),
                            paymentMethod = paymentMethod,
                            paymentReference = paymentRef
                        )
                    },
                    onSignOutClick = handleSignOut
                )
            } else {
                var selectedTab by rememberSaveable { mutableStateOf(MainTab.DISCOVER) }
                var activeChatMatchId by rememberSaveable { mutableStateOf<String?>(null) }
                var moodCheckInTarget by remember { mutableStateOf<CompanionCard?>(null) }
                var bookingTarget by remember { mutableStateOf<CompanionCard?>(null) }

                val matchesList = (matchesState as? UiState.Success)?.data ?: emptyList()
                val activeMatch = activeChatMatchId?.let { id ->
                    matchesList.firstOrNull { it.companionId == id }
                }

                if (activeChatMatchId != null && activeMatch != null) {
                    val companionCard = allCompanions.firstOrNull { it.id == activeMatch.companionId }
                        ?: BuiltInCompanions.findById(activeMatch.companionId)
                        ?: CompanionCard(
                            id = activeMatch.companionId,
                            displayName = activeMatch.companionName,
                            age = 24,
                            gender = activeMatch.companionGender,
                            vibeTag = activeMatch.companionVibe,
                            bio = activeMatch.companionVibe,
                            city = account.city,
                            hourlyRate = 500L,
                            interests = emptyList(),
                            avatarKey = activeMatch.avatarKey,
                            rating = 4.9,
                            personaStyle = "You are ${activeMatch.companionName}, a warm ${activeMatch.companionGender} companion."
                        )

                    LaunchedEffect(activeMatch.companionId) {
                        viewModel.openMatchChat(activeMatch.companionId)
                    }

                    PartnerChatScreen(
                        match = activeMatch,
                        companion = companionCard,
                        messagesState = messagesState,
                        streamState = streamState,
                        onBack = { activeChatMatchId = null },
                        onChangeMoodCheckIn = { moodCheckInTarget = companionCard },
                        onBookHangout = { bookingTarget = companionCard },
                        onSendMessage = { history, text ->
                            viewModel.sendChatMessage(
                                match = activeMatch,
                                companion = companionCard,
                                historyMessages = history,
                                userText = text,
                                userName = account.displayName
                            )
                        }
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        MainTab.entries.forEach { tab ->
                                            val selected = selectedTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { selectedTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail {
                                        MainTab.entries.forEach { tab ->
                                            val selected = selectedTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { selectedTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    when (selectedTab) {
                                        MainTab.DISCOVER -> DiscoverScreen(
                                            userAccount = account,
                                            companions = companions,
                                            genderFilter = genderFilter,
                                            searchQuery = searchQuery,
                                            onGenderFilterSelected = viewModel::setGenderFilter,
                                            onSearchQueryChange = viewModel::setSearchQuery,
                                            onStartMoodChat = { companion ->
                                                moodCheckInTarget = companion
                                            },
                                            onBookHangout = { companion ->
                                                bookingTarget = companion
                                            }
                                        )

                                        MainTab.CHATS -> ChatsListScreen(
                                            matchesState = matchesState,
                                            onOpenChat = { match ->
                                                viewModel.openMatchChat(match.companionId)
                                                activeChatMatchId = match.companionId
                                            }
                                        )

                                        MainTab.BOOKINGS -> BookingsScreen(
                                            bookingsState = bookingsState,
                                            onMarkCompleted = { id ->
                                                viewModel.updateBookingStatus(id, "COMPLETED")
                                            },
                                            onCancelBooking = { id ->
                                                viewModel.updateBookingStatus(id, "CANCELLED")
                                            }
                                        )

                                        MainTab.PROFILE -> ProfileScreen(
                                            userAccount = account,
                                            bankSettings = registrationBankSettings,
                                            isOwnerAdmin = isOwnerAdmin,
                                            moodLogsState = moodLogsState,
                                            isSubmitting = isSubmitting,
                                            onSavePreferences = { name, gender, lookingFor, age, city, bio, publish, vibe, rate ->
                                                viewModel.updateProfile(
                                                    displayName = name,
                                                    gender = gender,
                                                    lookingFor = lookingFor,
                                                    age = age,
                                                    city = city,
                                                    bio = bio,
                                                    publishToDiscover = publish,
                                                    vibeTag = vibe,
                                                    hourlyRate = rate
                                                )
                                            },
                                            onSaveBankSettings = viewModel::saveRegistrationBankSettings,
                                            onSignOut = handleSignOut
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mood Check-In Bottom Sheet (triggered at start of conversation or mood update)
                val checkInCompanion = moodCheckInTarget
                if (checkInCompanion != null) {
                    val existingMatch = matchesList.firstOrNull { it.companionId == checkInCompanion.id }
                    MoodCheckInSheet(
                        companion = checkInCompanion,
                        initialMood = EmotionalMood.fromLabel(
                            existingMatch?.currentMood ?: account.defaultMood ?: "Calm"
                        ),
                        initialIntensity = (existingMatch?.moodIntensity ?: 3L).toInt(),
                        initialTone = PartnerTone.fromLabel(existingMatch?.preferredTone ?: "Balanced"),
                        initialNote = existingMatch?.moodNote.orEmpty(),
                        onDismiss = { moodCheckInTarget = null },
                        onSubmitCheckIn = { mood, intensity, note, tone ->
                            moodCheckInTarget = null
                            viewModel.startOrUpdateConversationWithMood(
                                companion = checkInCompanion,
                                mood = mood,
                                intensity = intensity,
                                moodNote = note,
                                preferredTone = tone,
                                userName = account.displayName,
                                onNavigateToChat = { matchId ->
                                    selectedTab = MainTab.CHATS
                                    activeChatMatchId = matchId
                                }
                            )
                        }
                    )
                }

                // Book Hangout Bottom Sheet
                val bookCompanion = bookingTarget
                if (bookCompanion != null) {
                    BookHangoutSheet(
                        companion = bookCompanion,
                        defaultMood = account.defaultMood ?: "Happy",
                        isSubmitting = isSubmitting,
                        onDismiss = { bookingTarget = null },
                        onConfirmBooking = { activity, dateLabel, timeSlot, duration, mood, notes ->
                            bookingTarget = null
                            viewModel.createBooking(
                                companion = bookCompanion,
                                activityType = activity,
                                dateLabel = dateLabel,
                                timeSlot = timeSlot,
                                durationHours = duration,
                                moodAtBooking = mood,
                                notes = notes
                            )
                            selectedTab = MainTab.BOOKINGS
                        }
                    )
                }
            }
        }
    }
}
