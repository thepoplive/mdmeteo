package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutFromGoogle
import com.example.data.firebase.WeatherCloudRepository
import com.example.data.local.LocalPreferencesStore
import com.example.data.local.MdMeteoDatabase
import com.example.data.remote.LocationTracker
import com.example.data.repository.WeatherRepository
import com.example.model.AppLanguage
import com.example.model.SavedCity
import com.example.model.UserSettings
import com.example.ui.CityDetailTarget
import com.example.ui.MdMeteoViewModel
import com.example.ui.components.LiquidGlassPanel
import com.example.ui.components.LiquidGlassSidebarDrawer
import com.example.ui.components.SidebarSection
import com.example.ui.screens.CityDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.strings.EnglishStrings
import com.example.ui.strings.LocalAppStrings
import com.example.ui.strings.RussianStrings
import com.example.ui.theme.MdMeteoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MdMeteoRoot()
        }
    }
}

@Composable
private fun MdMeteoRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefs = remember(context) { LocalPreferencesStore(context.applicationContext) }
    val localDb = remember(context) { MdMeteoDatabase.getInstance(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val localModeSkipped by localPrefs.localModeSkipped.collectAsStateWithLifecycle(initialValue = false)

    // Attempt silent auto sign-in once on launch when unauthenticated and not skipped
    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val localSettingsEntity by localDb.weatherLocalDao().observeSettings()
        .collectAsStateWithLifecycle(initialValue = null)
    val preAuthSettings = localSettingsEntity?.toDomain() ?: UserSettings()
    val preAuthStrings = if (preAuthSettings.language == AppLanguage.RU) RussianStrings else EnglishStrings

    val user = currentUser
    if (user == null && !localModeSkipped) {
        MdMeteoTheme(
            themeMode = preAuthSettings.themeMode,
            accentColor = preAuthSettings.accentColor,
        ) {
            CompositionLocalProvider(LocalAppStrings provides preAuthStrings) {
                AuthScreen(
                    onAuthSuccess = {
                        scope.launch { localPrefs.setLocalModeSkipped(false) }
                    },
                    onSkipLocally = {
                        scope.launch { localPrefs.setLocalModeSkipped(true) }
                    },
                )
            }
        }
    } else {
        val sessionKey = user?.uid ?: "local"
        key(sessionKey) {
            val viewModel: MdMeteoViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(dbId)
                        MdMeteoViewModel(
                            currentUserId = user?.uid,
                            localDao = MdMeteoDatabase.getInstance(app).weatherLocalDao(),
                            localPrefs = LocalPreferencesStore(app),
                            cloudRepo = WeatherCloudRepository(firestore),
                            weatherRepo = WeatherRepository(),
                            locationTracker = LocationTracker(app),
                        )
                    }
                },
            )
            MdMeteoAuthenticatedShell(
                currentUser = user,
                viewModel = viewModel,
                onSignOut = {
                    signOutFromGoogle(credentialManager, scope) {
                        scope.launch { localPrefs.setLocalModeSkipped(false) }
                    }
                },
            )
        }
    }
}

@Composable
private fun MdMeteoAuthenticatedShell(
    currentUser: FirebaseUser?,
    viewModel: MdMeteoViewModel,
    onSignOut: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val primaryState by viewModel.primaryState.collectAsStateWithLifecycle()
    val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()
    val cityWeatherCards by viewModel.cityWeatherCards.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val bannerError by viewModel.statusBannerError.collectAsStateWithLifecycle()

    val appStrings = if (settings.language == AppLanguage.RU) RussianStrings else EnglishStrings
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SidebarSection.HOME.route

    var isDrawerOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.onLocationPermissionResult()
    }

    LaunchedEffect(Unit) {
        if (!primaryState.hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(bannerError) {
        val msg = bannerError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBannerError()
        }
    }

    BackHandler(enabled = isDrawerOpen) {
        isDrawerOpen = false
    }

    val selectedSection = when (currentRoute) {
        SidebarSection.SEARCH.route -> SidebarSection.SEARCH
        SidebarSection.SETTINGS.route -> SidebarSection.SETTINGS
        else -> SidebarSection.HOME
    }

    val navigateToSection: (SidebarSection) -> Unit = { section ->
        navController.navigate(section.route) {
            popUpTo(SidebarSection.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openDetail: (CityDetailTarget) -> Unit = { target ->
        viewModel.loadDetail(target)
        navController.navigate("detail")
    }

    MdMeteoTheme(
        themeMode = settings.themeMode,
        accentColor = settings.accentColor,
    ) {
        CompositionLocalProvider(LocalAppStrings provides appStrings) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val isExpanded = maxWidth >= 840.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpanded) {
                        LiquidGlassPanel(
                            selectedSection = selectedSection,
                            themeMode = settings.themeMode,
                            isCloudSignedIn = currentUser != null,
                            userName = currentUser?.displayName,
                            showCloseButton = false,
                            onSelectSection = navigateToSection,
                            modifier = Modifier
                                .width(276.dp)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp),
                        )
                    }

                    val contentBlurModifier = if (!isExpanded && isDrawerOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(16.dp)
                    } else {
                        Modifier
                    }

                    Scaffold(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(contentBlurModifier),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            if (currentRoute != "detail") {
                                TopSectionHeader(
                                    title = when (selectedSection) {
                                        SidebarSection.HOME -> appStrings.navHome
                                        SidebarSection.SEARCH -> appStrings.navSearch
                                        SidebarSection.SETTINGS -> appStrings.navSettings
                                    },
                                    showMenuButton = !isExpanded,
                                    onMenuClick = { isDrawerOpen = true },
                                )
                            }
                        },
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = SidebarSection.HOME.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            composable(SidebarSection.HOME.route) {
                                HomeScreen(
                                    primaryState = primaryState,
                                    savedCities = savedCities,
                                    cityWeatherCards = cityWeatherCards,
                                    settings = settings,
                                    onRequestLocationPermission = {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    },
                                    onRefresh = { viewModel.refreshAll() },
                                    onOpenDetail = openDetail,
                                    onRemoveCity = { viewModel.removeSavedCity(it) },
                                    onNavigateToSearch = { navigateToSection(SidebarSection.SEARCH) },
                                )
                            }

                            composable(SidebarSection.SEARCH.route) {
                                SearchScreen(
                                    query = searchQuery,
                                    results = searchResults,
                                    isSearching = isSearching,
                                    searchError = searchError,
                                    savedCities = savedCities,
                                    language = settings.language,
                                    onQueryChange = { viewModel.onSearchQueryChanged(it) },
                                    onToggleSaveCity = { viewModel.toggleSaveCity(it) },
                                    onSetFallbackCity = { res ->
                                        val region = listOf(res.admin1, res.country)
                                            .filter { it.isNotBlank() }
                                            .distinct()
                                            .joinToString(", ")
                                        viewModel.setFallbackCity(res.name, region, res.latitude, res.longitude)
                                        navigateToSection(SidebarSection.HOME)
                                    },
                                    onOpenCityDetail = openDetail,
                                )
                            }

                            composable(SidebarSection.SETTINGS.route) {
                                SettingsScreen(
                                    currentUser = currentUser,
                                    settings = settings,
                                    onSignInSuccess = {},
                                    onSignOutClick = onSignOut,
                                    onThemeModeChange = { viewModel.setThemeMode(it) },
                                    onAccentColorChange = { viewModel.setAccentColor(it) },
                                    onTempUnitChange = { viewModel.setTempUnit(it) },
                                    onWindUnitChange = { viewModel.setWindUnit(it) },
                                    onPressureUnitChange = { viewModel.setPressureUnit(it) },
                                    onAnimationsToggle = { viewModel.setAnimationsEnabled(it) },
                                    onLanguageChange = { viewModel.setLanguage(it) },
                                )
                            }

                            composable("detail") {
                                CityDetailScreen(
                                    detailState = detailState,
                                    savedCities = savedCities,
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onRefresh = {
                                        detailState.target?.let { viewModel.loadDetail(it, forceRefresh = true) }
                                    },
                                    onToggleSaveCity = { city: SavedCity ->
                                        if (savedCities.any { it.id == city.id }) {
                                            viewModel.removeSavedCity(city.id)
                                        } else {
                                            viewModel.saveCity(city)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (!isExpanded) {
                    LiquidGlassSidebarDrawer(
                        isOpen = isDrawerOpen,
                        selectedSection = selectedSection,
                        themeMode = settings.themeMode,
                        isCloudSignedIn = currentUser != null,
                        userName = currentUser?.displayName,
                        onSelectSection = navigateToSection,
                        onDismiss = { isDrawerOpen = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun TopSectionHeader(
    title: String,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showMenuButton) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                tonalElevation = 2.dp,
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_sidebar_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.openMenu,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
