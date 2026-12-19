package com.example

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.CoupleBundle
import com.example.data.GamferRepository
import com.example.data.UiState
import com.example.location.LiveLocationTracker
import com.example.steps.StepCounterTracker
import com.example.ui.GamferViewModel
import com.example.ui.admin.SecretAdminPinDialog
import com.example.ui.admin.SecretAdminScreen
import com.example.ui.board.SharedBoardScreen
import com.example.ui.chat.CoupleChatScreen
import com.example.ui.home.HomeDashboardScreen
import com.example.ui.lock.AppLockScreen
import com.example.ui.lock.CoupleLoginScreen
import com.example.ui.memories.MemoriesGalleryScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.theme.GamferTheme
import com.example.ui.wheel.WheelScreen
import com.example.widget.LoveCounterWidgetProvider
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_MEMORIES = "memories"
const val ROUTE_WHEEL = "wheel"
const val ROUTE_CHAT = "chat"
const val ROUTE_BOARD = "board"
const val ROUTE_PROFILE = "profile"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GamferTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val viewModel: GamferViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing"
                }
                GamferViewModel(GamferRepository(app))
            }
        }
    )

    val bundleState by viewModel.bundleState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAdminPinDialog by remember { mutableStateOf(false) }
    var showSecretAdminPanel by remember { mutableStateOf(false) }
    var isAppUnlocked by rememberSaveable { mutableStateOf(false) }
    var sessionSignedIn by rememberSaveable { mutableStateOf(false) }
    var awaitingSystemPicker by remember { mutableStateOf(false) }

    val locationTracker = remember(context) { LiveLocationTracker(context.applicationContext) }
    val locationRuntimeStatus by locationTracker.runtimeStatus.collectAsStateWithLifecycle()
    var hasLocationPermission by remember { mutableStateOf(locationTracker.hasLocationPermission()) }
    val stepTracker = remember(context) { StepCounterTracker(context.applicationContext) }
    var hasActivityPermission by remember { mutableStateOf(stepTracker.hasActivityRecognitionPermission()) }
    var permissionPromptedOnce by rememberSaveable { mutableStateOf(false) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        awaitingSystemPicker = false
        hasLocationPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            locationTracker.hasLocationPermission()
        hasActivityPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            result[Manifest.permission.ACTIVITY_RECOGNITION] == true ||
                stepTracker.hasActivityRecognitionPermission()
        } else {
            true
        }
    }

    val requestLocationPermission: () -> Unit = {
        awaitingSystemPicker = true
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }
        permissionsLauncher.launch(perms.toTypedArray())
    }

    val requestActivityPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            awaitingSystemPicker = true
            permissionsLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
        } else {
            hasActivityPermission = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val rotating = activity?.isChangingConfigurations == true
                    if (!rotating && !awaitingSystemPicker) {
                        isAppUnlocked = false
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    awaitingSystemPicker = false
                    hasLocationPermission = locationTracker.hasLocationPermission()
                    locationTracker.refreshProviderStatus()
                    hasActivityPermission = stepTracker.hasActivityRecognitionPermission()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val state = bundleState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Gamfer aşk alanınız hazırlanıyor...")
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        is UiState.Success -> {
            val bundle = state.data
            val couple = bundle.couple
            if (couple == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                // Silent foreground location & step counter checks (UI visible ONLY in Admin Panel)
                LaunchedEffect(Unit) {
                    val missingAny = !hasLocationPermission || !hasActivityPermission
                    if (missingAny && !permissionPromptedOnce) {
                        permissionPromptedOnce = true
                        requestLocationPermission()
                    }
                }

                DisposableEffect(hasLocationPermission, couple.activeRole, showSecretAdminPanel) {
                    val stopUpdates = if (hasLocationPermission) {
                        locationTracker.startForegroundUpdates(
                            scope = scope,
                            highFrequency = showSecretAdminPanel
                        ) { captured ->
                            viewModel.recordLocationSilently(couple, captured)
                        }
                    } else {
                        {}
                    }
                    onDispose {
                        stopUpdates()
                    }
                }

                DisposableEffect(hasActivityPermission, couple.activeRole) {
                    val stopSteps = if (hasActivityPermission) {
                        stepTracker.startForegroundUpdates { update ->
                            viewModel.recordStepSilently(couple, update)
                        }
                    } else {
                        {}
                    }
                    onDispose {
                        stopSteps()
                    }
                }

                val hasPersistentSession = couple.loggedInRole == "OWNER" || couple.loggedInRole == "PARTNER"
                val isUserLoggedIn = hasPersistentSession || sessionSignedIn

                if (couple.appLockEnabled && !isAppUnlocked) {
                    AppLockScreen(
                        coupleName = couple.coupleName,
                        onVerifyPin = { pin -> viewModel.verifyAppLockPin(couple, pin) },
                        onUnlocked = { isAppUnlocked = true }
                    )
                } else if (!isUserLoggedIn) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            CoupleLoginScreen(
                                couple = couple,
                                onAuthenticate = { u, p -> viewModel.authenticateUser(couple, u, p) },
                                onLoginSuccess = { role, rememberMe ->
                                    sessionSignedIn = true
                                    viewModel.loginAsRole(couple, role, rememberMe)
                                }
                            )
                        }
                    }
                } else if (showSecretAdminPanel) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            SecretAdminScreen(
                                bundle = bundle,
                                viewModel = viewModel,
                                hasLocationPermission = hasLocationPermission,
                                locationRuntimeStatus = locationRuntimeStatus,
                                onRequestLocationPermission = requestLocationPermission,
                                onOpenLocationSettings = { locationTracker.openLocationSettings() },
                                onRefreshLocationNow = {
                                    scope.launch {
                                        val captured = locationTracker.captureSingleLocationNow()
                                        if (captured != null) {
                                            viewModel.recordLocationSilently(couple, captured)
                                            snackbarHostState.showSnackbar("Anlık konum güncellendi 📍")
                                        } else {
                                            snackbarHostState.showSnackbar("GPS/Ağ sinyali henüz alınamadı. Konum servisini kontrol edin.")
                                        }
                                    }
                                },
                                hasActivityPermission = hasActivityPermission,
                                stepSensorKind = stepTracker.availableSensorKind,
                                onRequestActivityPermission = requestActivityPermission,
                                onResetStepBaseline = { stepTracker.resetBaseline() },
                                onClose = { showSecretAdminPanel = false }
                            )
                        }
                    }
                } else {
                    GamferMainNavigationShell(
                        bundle = bundle,
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        onLaunchingSystemPicker = { awaitingSystemPicker = it },
                        onKeepSessionUnlocked = { isAppUnlocked = true },
                        onLogoutUser = {
                            sessionSignedIn = false
                            viewModel.logout(couple)
                        },
                        onRequestSecretAdmin = { showAdminPinDialog = true }
                    )

                    if (showAdminPinDialog) {
                        SecretAdminPinDialog(
                            expectedPin = couple.adminPin,
                            onDismiss = { showAdminPinDialog = false },
                            onVerified = {
                                showAdminPinDialog = false
                                showSecretAdminPanel = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GamferMainNavigationShell(
    bundle: CoupleBundle,
    viewModel: GamferViewModel,
    snackbarHostState: SnackbarHostState,
    onLaunchingSystemPicker: (Boolean) -> Unit,
    onKeepSessionUnlocked: () -> Unit,
    onLogoutUser: () -> Unit,
    onRequestSecretAdmin: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val requestPinLoveWidget: () -> Unit = {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, LoveCounterWidgetProvider::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Ana ekrana basılı tutup Widget'lar menüsünden 'Gamfer Aşk Sayacı'nı ekleyebilirsin.")
            }
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(ROUTE_HOME, R.string.nav_home, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_home"),
            NavDestinationItem(ROUTE_MEMORIES, R.string.nav_memories, Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_memories"),
            NavDestinationItem(ROUTE_WHEEL, R.string.nav_wheel, Icons.Filled.Casino, Icons.Outlined.Casino, "nav_wheel"),
            NavDestinationItem(ROUTE_CHAT, R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
            NavDestinationItem(ROUTE_BOARD, R.string.nav_board, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_board")
        )
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val showNavChrome = currentRoute != ROUTE_PROFILE

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && showNavChrome) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useRail && showNavChrome) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomeDashboardScreen(
                            bundle = bundle,
                            onSendLovePulse = { viewModel.sendLovePulse(it) },
                            onSendLoveTouch = { c, emoji, label -> viewModel.sendLoveTouch(c, emoji, label) },
                            onUpdateMoodStatus = { c, m, s -> viewModel.updateMoodAndStatus(c, m, s) },
                            onAddCountdown = { t, millis, e -> viewModel.addCountdown(t, millis, e) },
                            onAnswerQuestion = { c, q, ans -> viewModel.answerCoupleQuestion(c, q, ans) },
                            onAddQuestion = { q -> viewModel.addCoupleQuestion(q) },
                            onUpdateStartDate = { c, millis -> viewModel.updateStartDateMillis(c, millis) },
                            onPinWidget = requestPinLoveWidget,
                            onOpenProfile = {
                                navController.navigate(ROUTE_PROFILE) {
                                    launchSingleTop = true
                                }
                            },
                            onRequestSecretAdmin = onRequestSecretAdmin
                        )
                    }
                    composable(ROUTE_MEMORIES) {
                        MemoriesGalleryScreen(
                            bundle = bundle,
                            onLaunchingSystemPicker = onLaunchingSystemPicker,
                            onAddMemory = { c, t, s, l, d, m, photos ->
                                viewModel.addMemory(c, t, s, l, d, m, photos)
                            },
                            onToggleMemoryFav = { mid, f -> viewModel.toggleMemoryFavorite(mid, f) },
                            onDeleteMemory = { mid -> viewModel.deleteMemory(mid) }
                        )
                    }
                    composable(ROUTE_WHEEL) {
                        WheelScreen(
                            bundle = bundle,
                            onSpinCompleted = { c, cat, t, e, mode -> viewModel.recordSpinResult(c, cat, t, e, mode) },
                            onToggleSpicyPinLock = { c, locked -> viewModel.setSpicyWheelPinLocked(c, locked) }
                        )
                    }
                    composable(ROUTE_CHAT) {
                        CoupleChatScreen(
                            bundle = bundle,
                            onLaunchingSystemPicker = onLaunchingSystemPicker,
                            onSendMessage = { c, text, photo -> viewModel.sendChatMessage(c, text, photo) },
                            onToggleLiked = { mid -> viewModel.toggleChatLiked(mid) },
                            onDeleteMessage = { mid -> viewModel.deleteChatMessage(mid) }
                        )
                    }
                    composable(ROUTE_BOARD) {
                        SharedBoardScreen(
                            bundle = bundle,
                            onAddNote = { c, t, body, tag -> viewModel.addNote(c, t, body, tag) },
                            onHeartNote = { nid -> viewModel.heartNote(nid) },
                            onTogglePinNote = { nid, p -> viewModel.togglePinNote(nid, p) },
                            onDeleteNote = { nid -> viewModel.deleteNote(nid) },
                            onAddBucketItem = { t, cat -> viewModel.addBucketItem(t, cat) },
                            onToggleBucketItem = { c, item -> viewModel.toggleBucketItem(c, item) },
                            onDeleteBucketItem = { bid -> viewModel.deleteBucketItem(bid) },
                            onAddJarNote = { c, msg, cat -> viewModel.addLoveJarNote(c, msg, cat) },
                            onDrawJarNote = { nid -> viewModel.markJarNoteOpened(nid) },
                            onDeleteJarNote = { nid -> viewModel.deleteLoveJarNote(nid) }
                        )
                    }
                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            bundle = bundle,
                            onVerifyUserPassword = { c, role, pwd -> viewModel.verifyUserPassword(c, role, pwd) },
                            onUpdateUserPassword = { c, role, pwd -> viewModel.updateUserPassword(c, role, pwd) },
                            onLogout = {
                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                                onLogoutUser()
                            },
                            onSetAppLockPin = { c, pin ->
                                onKeepSessionUnlocked()
                                viewModel.setAppLockPin(c, pin)
                            },
                            onDisableAppLock = { viewModel.disableAppLock(it) },
                            onVerifyAppLockPin = { c, pin -> viewModel.verifyAppLockPin(c, pin) },
                            onPinWidget = requestPinLoveWidget,
                            onRequestSecretAdmin = onRequestSecretAdmin,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
