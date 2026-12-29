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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PlayCircle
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.crypto.E2eeCryptoManager
import com.example.data.AppPrefsState
import com.example.data.DostiPreferences
import com.example.data.DostiRepository
import com.example.ui.AuthScreen
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.dostiCopy
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.MessengerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileAndMenuScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.signOutUser
import com.example.ui.theme.DostiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class DostiTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    FEED(Icons.Filled.Home, Icons.Outlined.Home),
    REELS(Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    FRIENDS(Icons.Filled.People, Icons.Outlined.People),
    GROUPS(Icons.Filled.Groups, Icons.Outlined.Groups),
    MENU(Icons.Filled.Menu, Icons.Outlined.Menu),
}

private enum class OverlayRoute { NONE, MESSENGER, NOTIFICATIONS, SEARCH }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DostiRootApp()
        }
    }
}

@Composable
private fun DostiRootApp() {
    val context = LocalContext.current
    val preferences = remember(context) { DostiPreferences(context.applicationContext) }
    val prefs by preferences.state.collectAsStateWithLifecycle(initialValue = AppPrefsState())
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val isUrdu = prefs.language == "ur"
    val layoutDir = if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr

    DostiTheme(
        themeMode = prefs.themeMode,
        accent = prefs.accent,
        isUrdu = isUrdu,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    isUrdu = isUrdu,
                    onToggleLanguage = {
                        scope.launch { preferences.setLanguage(if (isUrdu) "en" else "ur") }
                    },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                )
            } else {
                key(user.uid) {
                    DostiAuthenticatedShell(
                        user = user,
                        prefs = prefs,
                        preferences = preferences,
                    )
                }
            }
        }
    }
}

@Composable
private fun DostiAuthenticatedShell(
    user: FirebaseUser,
    prefs: AppPrefsState,
    preferences: DostiPreferences,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DostiViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                DostiViewModel(
                    repository = DostiRepository(db),
                    preferences = preferences,
                    cryptoManager = E2eeCryptoManager(app, user.uid),
                    currentUserId = user.uid,
                    authDisplayName = user.displayName.orEmpty(),
                    authEmail = user.email.orEmpty(),
                    authEmailVerified = user.isEmailVerified,
                    authAvatarUrl = user.photoUrl?.toString().orEmpty(),
                )
            }
        }
    )

    val isUrdu = prefs.language == "ur"
    val copy = remember(isUrdu) { dostiCopy(isUrdu) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.toast.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val privateSettingsState by viewModel.privateSettingsState.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfilesState.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPostsState.collectAsStateWithLifecycle()
    val savedIdsState by viewModel.savedPostIdsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val requestsState by viewModel.friendRequestsState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val pagesState by viewModel.pagesState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConvId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val chatUnlocked by viewModel.chatUnlocked.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    val privateSettings = (privateSettingsState as? UiState.Success)?.data
    val allProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val allPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()
    val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()
    val savedIds = (savedIdsState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val pages = (pagesState as? UiState.Success)?.data.orEmpty()
    val adminReports = (adminReportsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifs = (notificationsState as? UiState.Success)?.data.orEmpty().count { !it.readFlag }

    var currentTab by remember { mutableStateOf(DostiTab.FEED) }
    var overlay by remember { mutableStateOf(OverlayRoute.NONE) }

    val tabLabel: (DostiTab) -> String = { tab ->
        when (tab) {
            DostiTab.FEED -> copy.navFeed
            DostiTab.REELS -> copy.navReels
            DostiTab.FRIENDS -> copy.navFriends
            DostiTab.GROUPS -> copy.navCommunities
            DostiTab.MENU -> copy.navProfile
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && overlay == OverlayRoute.NONE) {
                    NavigationBar {
                        DostiTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab),
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && overlay == OverlayRoute.NONE) {
                    NavigationRail {
                        DostiTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab),
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (overlay) {
                        OverlayRoute.MESSENGER -> MessengerScreen(
                            viewModel = viewModel,
                            copy = copy,
                            conversationsState = conversationsState,
                            activeConversationId = activeConvId,
                            messagesState = activeMessagesState,
                            profiles = allProfiles,
                            chatLockPinHash = prefs.chatLockPinHash,
                            isUnlocked = chatUnlocked,
                            onBack = { overlay = OverlayRoute.NONE },
                        )
                        OverlayRoute.NOTIFICATIONS -> NotificationsScreen(
                            notificationsState = notificationsState,
                            copy = copy,
                            onMarkRead = { viewModel.markNotificationRead(it) },
                            onBack = { overlay = OverlayRoute.NONE },
                        )
                        OverlayRoute.SEARCH -> SearchScreen(
                            copy = copy,
                            profiles = allProfiles,
                            posts = allPosts,
                            groups = groups,
                            pages = pages,
                            onBack = { overlay = OverlayRoute.NONE },
                            onOpenChatWith = { peer ->
                                viewModel.startChatWith(peer)
                                overlay = OverlayRoute.MESSENGER
                            },
                        )
                        OverlayRoute.NONE -> when (currentTab) {
                            DostiTab.FEED -> HomeFeedScreen(
                                viewModel = viewModel,
                                copy = copy,
                                myProfile = myProfile,
                                postsState = publicPostsState,
                                storiesState = storiesState,
                                savedIds = savedIds,
                                commentsState = activeCommentsState,
                                unreadNotifications = unreadNotifs,
                                onOpenSearch = { overlay = OverlayRoute.SEARCH },
                                onOpenNotifications = { overlay = OverlayRoute.NOTIFICATIONS },
                                onOpenMessenger = { overlay = OverlayRoute.MESSENGER },
                            )
                            DostiTab.REELS -> ReelsScreen(
                                viewModel = viewModel,
                                copy = copy,
                                postsState = publicPostsState,
                                savedIds = savedIds,
                            )
                            DostiTab.FRIENDS -> FriendsScreen(
                                viewModel = viewModel,
                                copy = copy,
                                profilesState = publicProfilesState,
                                requestsState = requestsState,
                                followsState = followsState,
                                onOpenChatWith = { peer ->
                                    viewModel.startChatWith(peer)
                                    overlay = OverlayRoute.MESSENGER
                                },
                            )
                            DostiTab.GROUPS -> CommunitiesScreen(
                                viewModel = viewModel,
                                copy = copy,
                                groupsState = groupsState,
                                pagesState = pagesState,
                                eventsState = eventsState,
                            )
                            DostiTab.MENU -> ProfileAndMenuScreen(
                                viewModel = viewModel,
                                copy = copy,
                                prefs = prefs,
                                profile = myProfile,
                                privateSettings = privateSettings,
                                myPosts = myPosts,
                                savedIds = savedIds,
                                allPosts = allPosts,
                                allProfiles = allProfiles,
                                groups = groups,
                                pages = pages,
                                adminReports = adminReports,
                                onOpenNotifications = { overlay = OverlayRoute.NOTIFICATIONS },
                                onOpenSearch = { overlay = OverlayRoute.SEARCH },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
