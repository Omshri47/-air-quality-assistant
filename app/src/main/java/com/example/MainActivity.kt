package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.HouseholdProfile
import com.example.data.model.UiState
import com.example.firebase.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.CityPickerDialog
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.ProfileBlueprintScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.ClearAirTheme
import com.example.ui.viewmodel.ClearAirViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class ClearAirTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", "Today", Icons.Filled.Air, Icons.Outlined.Air),
    ASSISTANT("assistant", "Assistant", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    GUIDE("guide", "Indoor", Icons.Filled.Home, Icons.Outlined.Home),
    COMMUNITY("community", "Community", Icons.Filled.Groups, Icons.Outlined.Groups),
    PROFILE("profile", "Household", Icons.Filled.Tune, Icons.Outlined.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MANDATORY STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ClearAirTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ClearAirAppRoot()
                }
            }
        }
    }
}

@Composable
private fun ClearAirAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val email = currentUser?.email
        key(uid) {
            ClearAirAuthenticatedShell(
                currentUserId = uid,
                userEmail = email,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun ClearAirAuthenticatedShell(
    currentUserId: String,
    userEmail: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ClearAirViewModel = viewModel(
        key = currentUserId,
        factory = remember(context) { ClearAirViewModel.Factory(context.applicationContext) }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val checkInsState by viewModel.checkInsState.collectAsStateWithLifecycle()
    val communityPostsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val airQualityState by viewModel.airQualityState.collectAsStateWithLifecycle()
    val cityResults by viewModel.cityResults.collectAsStateWithLifecycle()
    val isSearchingCities by viewModel.isSearchingCities.collectAsStateWithLifecycle()
    val dailyPlanState by viewModel.dailyPlanState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAssistantStreaming by viewModel.isAssistantStreaming.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistantError.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val effectiveProfile = (profileState as? UiState.Success)?.data ?: HouseholdProfile()
    var currentTab by remember { mutableStateOf(ClearAirTab.TODAY) }
    var showCityPicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // System back returns to Today tab from secondary tabs
    BackHandler(enabled = currentTab != ClearAirTab.TODAY) {
        currentTab = ClearAirTab.TODAY
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        ClearAirTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        ClearAirTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        ClearAirTab.TODAY -> TodayScreen(
                            profile = effectiveProfile,
                            airQualityState = airQualityState,
                            dailyPlanState = dailyPlanState,
                            checkInsState = checkInsState,
                            onChangeCityClick = { showCityPicker = true },
                            onRefreshAqiClick = {
                                viewModel.refreshAirQuality(
                                    effectiveProfile.cityName,
                                    effectiveProfile.latitude,
                                    effectiveProfile.longitude
                                )
                            },
                            onGeneratePlanClick = { viewModel.generatePersonalizedDailyPlan() },
                            onSaveRecommendation = { rec -> viewModel.saveRecommendationToCheckIns(rec) },
                            onAddCustomCheckIn = { title, cat, exp, emis ->
                                viewModel.addCustomCheckIn(title, cat, exp, emis)
                            },
                            onToggleCheckIn = { checkIn -> viewModel.toggleCheckIn(checkIn) },
                            onDeleteCheckIn = { id -> viewModel.deleteCheckIn(id) },
                            onOpenAssistantClick = { currentTab = ClearAirTab.ASSISTANT }
                        )

                        ClearAirTab.ASSISTANT -> AssistantScreen(
                            cityName = effectiveProfile.cityName,
                            airQualityState = airQualityState,
                            messages = chatMessages,
                            isStreaming = isAssistantStreaming,
                            errorMessage = assistantError,
                            onSendMessage = { text -> viewModel.sendAssistantMessage(text) },
                            onLoadExampleConversation = { viewModel.loadExampleFamilyConversation() },
                            onResetConversation = { viewModel.resetConversation() },
                            onDismissError = { viewModel.clearAssistantError() }
                        )

                        ClearAirTab.GUIDE -> GuideScreen(
                            onAddGuideToChecklist = { title, cat, exp, emis ->
                                viewModel.addCustomCheckIn(title, cat, exp, emis)
                            }
                        )

                        ClearAirTab.COMMUNITY -> CommunityScreen(
                            currentUserId = currentUserId,
                            defaultCityName = effectiveProfile.cityName,
                            postsState = communityPostsState,
                            onCreatePost = { city, cat, title, body, onSuccess ->
                                viewModel.submitCommunityPost(city, cat, title, body, onSuccess)
                            },
                            onUpvotePost = { postId -> viewModel.upvoteCommunityPost(postId) },
                            onDeletePost = { postId -> viewModel.deleteCommunityPost(postId) }
                        )

                        ClearAirTab.PROFILE -> ProfileBlueprintScreen(
                            profile = effectiveProfile,
                            userEmail = userEmail,
                            onChangeCityClick = { showCityPicker = true },
                            onSaveProfile = { updated -> viewModel.saveHouseholdProfile(updated) },
                            onSignOutClick = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            currentCity = effectiveProfile.cityName,
            cityResults = cityResults,
            isSearching = isSearchingCities,
            onQueryChange = { q -> viewModel.searchCities(q) },
            onSelectCity = { city ->
                viewModel.selectCity(city)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
