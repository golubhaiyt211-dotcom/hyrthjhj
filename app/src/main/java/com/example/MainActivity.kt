package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.auth.performSignOut
import com.example.data.ReelPulseRepository
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.notifications.ReelPulseNotifier
import com.example.ui.ReelPulseViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.UploadReelScreen
import com.example.ui.theme.ReelPulseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestinationItem("reels", R.string.nav_reels, Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, "nav_reels"),
    NavDestinationItem("dashboard", R.string.nav_dashboard, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_dashboard"),
    NavDestinationItem("upload", R.string.nav_upload, Icons.Rounded.AddBox, Icons.Outlined.AddBox, "nav_upload"),
    NavDestinationItem("alerts", R.string.nav_alerts, Icons.Rounded.Notifications, Icons.Outlined.Notifications, "nav_alerts"),
    NavDestinationItem("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReelPulseNotifier.ensureChannel(this)
        configureHighPerformanceImageLoader()
        val themePrefs = ThemePreferences(applicationContext)

        setContent {
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
            val ultraSmoothEnabled by themePrefs.ultraSmoothEnabled.collectAsStateWithLifecycle(initialValue = true)
            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val scope = rememberCoroutineScope()

            ReelPulseTheme(darkTheme = darkTheme) {
                ReelPulseRoot(
                    themeMode = themeMode,
                    ultraSmoothEnabled = ultraSmoothEnabled,
                    onThemeModeChanged = { mode ->
                        scope.launch { themePrefs.setThemeMode(mode) }
                    },
                    onUltraSmoothChanged = { enabled ->
                        scope.launch { themePrefs.setUltraSmoothEnabled(enabled) }
                    }
                )
            }
        }
    }

    private fun configureHighPerformanceImageLoader() {
        val loader = ImageLoader.Builder(applicationContext)
            .memoryCache {
                MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.25)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(applicationContext.cacheDir.resolve("reel_image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .allowHardware(true)
            .allowRgb565(true)
            .crossfade(false)
            .build()
        Coil.setImageLoader(loader)
    }
}

@Composable
private fun ReelPulseRoot(
    themeMode: ThemeMode,
    ultraSmoothEnabled: Boolean,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onUltraSmoothChanged: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUser = user,
                themeMode = themeMode,
                ultraSmoothEnabled = ultraSmoothEnabled,
                onThemeModeChanged = onThemeModeChanged,
                onUltraSmoothChanged = onUltraSmoothChanged
            )
        }
    }
}

@Composable
private fun AlertsBadgeIcon(
    viewModel: ReelPulseViewModel,
    selected: Boolean,
    item: NavDestinationItem
) {
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadCount = remember(notificationsState) {
        ((notificationsState as? UiState.Success)?.data ?: emptyList()).count { !it.read }
    }
    if (unreadCount > 0) {
        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = stringResource(item.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = stringResource(item.labelRes)
        )
    }
}

@Composable
private fun AuthenticatedShell(
    currentUser: FirebaseUser,
    themeMode: ThemeMode,
    ultraSmoothEnabled: Boolean,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onUltraSmoothChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: ReelPulseViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ReelPulseViewModel(
                    repository = ReelPulseRepository(db),
                    currentUserId = currentUser.uid,
                    firebaseUser = currentUser
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "reels"

    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val onNavigate = remember(navController) {
        { route: String ->
            if (navController.currentDestination?.route != route) {
                navController.navigate(route) {
                    popUpTo("reels") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    val onNavigateToUpload = remember(navController) { { onNavigate("upload") } }
    val onPublishedNavigateToFeed = remember(navController) {
        {
            navController.navigate("reels") {
                popUpTo("reels") { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    val onSignOut = remember(credentialManager, scope) {
        {
            performSignOut(
                credentialManager = credentialManager,
                scope = scope
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.graphicsLayer()
                    ) {
                        Destinations.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(item.route) },
                                icon = {
                                    if (item.route == "alerts") {
                                        AlertsBadgeIcon(viewModel, selected, item)
                                    } else {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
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
                    NavigationRail(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .graphicsLayer(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Destinations.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavigate(item.route) },
                                icon = {
                                    if (item.route == "alerts") {
                                        AlertsBadgeIcon(viewModel, selected, item)
                                    } else {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .let { mod ->
                            if (currentRoute == "reels") mod
                            else mod.windowInsetsPadding(WindowInsets.statusBars)
                        }
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "reels",
                        enterTransition = {
                            if (ultraSmoothEnabled) fadeIn(tween(110)) else fadeIn(tween(220))
                        },
                        exitTransition = {
                            if (ultraSmoothEnabled) fadeOut(tween(90)) else fadeOut(tween(180))
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("reels") {
                            ReelsScreen(
                                viewModel = viewModel,
                                ultraSmoothEnabled = ultraSmoothEnabled,
                                onNavigateToUpload = onNavigateToUpload
                            )
                        }
                        composable("dashboard") {
                            DashboardScreen(viewModel = viewModel)
                        }
                        composable("upload") {
                            UploadReelScreen(
                                viewModel = viewModel,
                                onPublishedNavigateToFeed = onPublishedNavigateToFeed
                            )
                        }
                        composable("alerts") {
                            NotificationsScreen(viewModel = viewModel)
                        }
                        composable("profile") {
                            ProfileScreen(
                                viewModel = viewModel,
                                themeMode = themeMode,
                                ultraSmoothEnabled = ultraSmoothEnabled,
                                onThemeModeChanged = onThemeModeChanged,
                                onUltraSmoothChanged = onUltraSmoothChanged,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}
