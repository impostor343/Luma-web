package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.locale.LumaLocaleManager
import com.example.platform.flash.FlashInterruptionDialog
import com.example.ui.screens.alarms.AlarmsScreen
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.screens.college.CollegeScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.journal.JournalScreen
import com.example.ui.screens.lock.PinUnlockScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.rulebook.PointsLedgerScreen
import com.example.ui.screens.rulebook.RulebookScreen
import com.example.ui.screens.settings.SettingsHubScreen
import com.example.ui.screens.wellness.FreestyleScreen
import com.example.ui.screens.wellness.SleepScreen
import com.example.ui.components.lumaPressScale
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LumaTheme
import com.example.ui.viewmodel.LumaViewModel

object LumaRoutes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val COLLEGE = "college"
    const val JOURNAL = "journal"
    const val ALARMS = "alarms"
    const val SLEEP = "sleep"
    const val FREESTYLE = "freestyle"
    const val RULEBOOK = "rulebook"
    const val LEDGER = "ledger"
    const val SETTINGS = "settings"
    const val SETTINGS_WITH_CAT = "settings/{category}"
    fun settingsCategory(category: String) = "settings/$category"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private var pendingDestination = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDestination.value = intent?.getStringExtra("dest")

        setContent {
            val vm: LumaViewModel = viewModel()
            LumaRootApp(
                viewModel = vm,
                activity = this,
                pendingDest = pendingDestination.value,
                onConsumePendingDest = { pendingDestination.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingDestination.value = intent.getStringExtra("dest")
    }
}

@Composable
private fun LumaRootApp(
    viewModel: LumaViewModel,
    activity: ComponentActivity,
    pendingDest: String?,
    onConsumePendingDest: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val activeFlash by viewModel.activeFlashEvent.collectAsStateWithLifecycle()

    val baseContext = LocalContext.current
    val localizedCtx = remember(settings.languageCode, baseContext) {
        LumaLocaleManager.localizedContext(baseContext, settings.languageCode)
    }
    val layoutDirection = remember(settings.languageCode) {
        LumaLocaleManager.resolveLayoutDirection(settings.languageCode)
    }
    val localizedConfig = localizedCtx.resources.configuration

    SideEffect {
        val shouldSecure = settings.hidePrivateInRecents && (settings.appLockEnabled || settings.journalLockEnabled)
        if (shouldSecure) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedCtx,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection
    ) {
        LumaTheme(
            themeMode = settings.themeMode,
            accentPalette = settings.accentPalette,
            fontStyle = settings.fontStyle,
            fontScale = settings.fontScale,
            reducedMotion = settings.reducedMotion
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when {
                    settings.appLockEnabled && !appUnlocked -> {
                        PinUnlockScreen(
                            title = stringResource(R.string.lock_app_title),
                            subtitle = stringResource(R.string.lock_enter_pin),
                            lockoutUntilMillis = settings.appLockLockoutUntilMillis,
                            onVerifyPin = { pin -> viewModel.verifyAppPin(pin) }
                        )
                    }

                    !settings.onboardingCompleted -> {
                        OnboardingShell(viewModel = viewModel)
                    }

                    else -> {
                        LumaMainShell(
                            viewModel = viewModel,
                            pendingDest = pendingDest,
                            onConsumePendingDest = onConsumePendingDest,
                            statusBanner = statusBanner
                        )
                    }
                }

                // Global Flash Interruption overlay (zero ads ever shown here)
                activeFlash?.let { payload ->
                    FlashInterruptionDialog(
                        payload = payload,
                        onCompleteOrLog = { note ->
                            payload.calendarItemId?.let { id ->
                                val item = viewModel.calendarItems.value.firstOrNull { it.id == id }
                                if (item != null && !item.isCompleted) {
                                    viewModel.toggleCalendarItemCompleted(item)
                                }
                            }
                            if (payload.isFreestyleCheckIn) {
                                viewModel.showBanner("Freestyle check-in logged: $note")
                            } else {
                                viewModel.showBanner("Completed: ${payload.title}")
                            }
                            viewModel.dismissFlashInterruption()
                        },
                        onSnooze = {
                            viewModel.showBanner("Snoozed for 10 minutes")
                            viewModel.dismissFlashInterruption()
                        },
                        onSkipWithReason = { reason ->
                            viewModel.showBanner("Noted ($reason) — zero judgement.")
                            viewModel.dismissFlashInterruption()
                        },
                        onDismiss = { viewModel.dismissFlashInterruption() }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingShell(viewModel: LumaViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var overlay by remember { mutableStateOf<String?>(null) } // "rulebook" | "points_rules"

    BackHandler(enabled = overlay != null) {
        overlay = null
    }

    when (overlay) {
        "rulebook" -> {
            RulebookScreen(
                viewModel = viewModel,
                onBack = { overlay = null },
                onNavigateSetting = { overlay = "points_rules" }
            )
        }
        "points_rules" -> {
            SettingsHubScreen(
                viewModel = viewModel,
                initialCategory = "points_rules",
                onBack = { overlay = null },
                onOpenRulebook = { overlay = "rulebook" }
            )
        }
        else -> {
            OnboardingScreen(
                settings = settings,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onOpenRulebook = { overlay = "rulebook" },
                onOpenCustomizeRules = { overlay = "points_rules" },
                onFinish = { viewModel.updateSettings { it.copy(onboardingCompleted = true) } }
            )
        }
    }
}

@Composable
private fun LumaMainShell(
    viewModel: LumaViewModel,
    pendingDest: String?,
    onConsumePendingDest: () -> Unit,
    statusBanner: String?
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    var openCalendarEditorOnce by remember { mutableStateOf(false) }
    var prefillReviewTitle by remember { mutableStateOf<String?>(null) }
    var prefillReviewCategory by remember { mutableStateOf<String?>(null) }
    var journalInitialTab by remember { mutableStateOf(0) }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(pendingDest) {
        val target = pendingDest ?: return@LaunchedEffect
        val route = when (target) {
            "calendar" -> LumaRoutes.CALENDAR
            "college" -> if (settings.collegeModuleEnabled) LumaRoutes.COLLEGE else LumaRoutes.HOME
            "journal" -> if (settings.diaryModuleEnabled || settings.reviewsModuleEnabled) LumaRoutes.JOURNAL else LumaRoutes.HOME
            "alarms" -> LumaRoutes.ALARMS
            "sleep" -> LumaRoutes.SLEEP
            "freestyle" -> LumaRoutes.FREESTYLE
            "settings" -> LumaRoutes.SETTINGS
            else -> LumaRoutes.HOME
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
        onConsumePendingDest()
    }

    val homeLabel = stringResource(R.string.nav_home)
    val calendarLabel = stringResource(R.string.nav_calendar)
    val collegeLabel = settings.collegeModuleTitle.ifBlank { stringResource(R.string.nav_college) }
    val journalLabel = stringResource(R.string.nav_journal)
    val alarmsLabel = stringResource(R.string.nav_alarms)

    val topDestinations = remember(
        settings.collegeModuleEnabled,
        settings.diaryModuleEnabled,
        settings.reviewsModuleEnabled,
        homeLabel,
        calendarLabel,
        collegeLabel,
        journalLabel,
        alarmsLabel
    ) {
        buildList {
            add(NavDestinationItem(LumaRoutes.HOME, homeLabel, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"))
            add(NavDestinationItem(LumaRoutes.CALENDAR, calendarLabel, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"))
            if (settings.collegeModuleEnabled) {
                add(NavDestinationItem(LumaRoutes.COLLEGE, collegeLabel, Icons.Filled.School, Icons.Outlined.School, "nav_college"))
            }
            if (settings.diaryModuleEnabled || settings.reviewsModuleEnabled) {
                add(NavDestinationItem(LumaRoutes.JOURNAL, journalLabel, Icons.Filled.Book, Icons.Outlined.Book, "nav_journal"))
            }
            add(NavDestinationItem(LumaRoutes.ALARMS, alarmsLabel, Icons.Filled.Alarm, Icons.Outlined.Alarm, "nav_alarms"))
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LumaRoutes.HOME
    val topRoutes = remember(topDestinations) { topDestinations.map { it.route }.toSet() }
    val showTopChrome = currentRoute in topRoutes

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopChrome && !useNavRail) {
                    LumaFloatingNavDock(
                        destinations = topDestinations,
                        currentRoute = currentRoute,
                        onSelect = { navigateTop(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopChrome && useNavRail) {
                    NavigationRail {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val navAnimMs = if (settings.reducedMotion) 0 else 190
                    NavHost(
                        navController = navController,
                        startDestination = LumaRoutes.HOME,
                        enterTransition = { fadeIn(tween(navAnimMs)) },
                        exitTransition = { fadeOut(tween((navAnimMs * 0.8f).toInt())) },
                        popEnterTransition = { fadeIn(tween(navAnimMs)) },
                        popExitTransition = { fadeOut(tween((navAnimMs * 0.8f).toInt())) }
                    ) {
                        composable(LumaRoutes.HOME) {
                            HomeScreen(
                                viewModel = viewModel,
                                onOpenSettings = { navController.navigate(LumaRoutes.SETTINGS) },
                                onOpenRulebook = { navController.navigate(LumaRoutes.RULEBOOK) },
                                onOpenSleep = { navController.navigate(LumaRoutes.SLEEP) },
                                onOpenFreestyle = { navController.navigate(LumaRoutes.FREESTYLE) },
                                onOpenCalendar = { navigateTop(LumaRoutes.CALENDAR) },
                                onOpenCollege = {
                                    if (settings.collegeModuleEnabled) {
                                        navigateTop(LumaRoutes.COLLEGE)
                                    } else {
                                        navController.navigate(LumaRoutes.settingsCategory("college"))
                                    }
                                },
                                onOpenPointsLedger = { navController.navigate(LumaRoutes.LEDGER) },
                                onQuickAddCalendar = {
                                    openCalendarEditorOnce = true
                                    navigateTop(LumaRoutes.CALENDAR)
                                }
                            )
                        }

                        composable(LumaRoutes.CALENDAR) {
                            CalendarScreen(
                                viewModel = viewModel,
                                openEditorInitially = openCalendarEditorOnce,
                                onConsumeInitialEditor = { openCalendarEditorOnce = false }
                            )
                        }

                        composable(LumaRoutes.COLLEGE) {
                            CollegeScreen(viewModel = viewModel)
                        }

                        composable(LumaRoutes.JOURNAL) {
                            JournalScreen(
                                viewModel = viewModel,
                                initialSubTab = journalInitialTab,
                                prefillReviewTitle = prefillReviewTitle,
                                prefillReviewCategory = prefillReviewCategory,
                                onConsumePrefill = {
                                    prefillReviewTitle = null
                                    prefillReviewCategory = null
                                }
                            )
                        }

                        composable(LumaRoutes.ALARMS) {
                            AlarmsScreen(
                                viewModel = viewModel,
                                onOpenPointsRules = {
                                    navController.navigate(LumaRoutes.settingsCategory("points_rules"))
                                }
                            )
                        }

                        composable(LumaRoutes.SLEEP) {
                            SleepScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenPointsRules = {
                                    navController.navigate(LumaRoutes.settingsCategory("points_rules"))
                                }
                            )
                        }

                        composable(LumaRoutes.FREESTYLE) {
                            FreestyleScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onCreateReviewFromLog = { title, cat ->
                                    if (settings.reviewsModuleEnabled) {
                                        prefillReviewTitle = title
                                        prefillReviewCategory = cat
                                        journalInitialTab = 1
                                        navigateTop(LumaRoutes.JOURNAL)
                                    } else {
                                        viewModel.showBanner("Enable Reviews in Settings to save a review.")
                                    }
                                }
                            )
                        }

                        composable(LumaRoutes.RULEBOOK) {
                            RulebookScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onNavigateSetting = { cat ->
                                    navController.navigate(LumaRoutes.settingsCategory(cat))
                                }
                            )
                        }

                        composable(LumaRoutes.LEDGER) {
                            PointsLedgerScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(LumaRoutes.SETTINGS) {
                            SettingsHubScreen(
                                viewModel = viewModel,
                                initialCategory = null,
                                onBack = { navController.popBackStack() },
                                onOpenRulebook = { navController.navigate(LumaRoutes.RULEBOOK) }
                            )
                        }

                        composable(
                            route = LumaRoutes.SETTINGS_WITH_CAT,
                            arguments = listOf(navArgument("category") { type = NavType.StringType })
                        ) { entry ->
                            val category = entry.arguments?.getString("category")
                            SettingsHubScreen(
                                viewModel = viewModel,
                                initialCategory = category,
                                onBack = { navController.popBackStack() },
                                onOpenRulebook = { navController.navigate(LumaRoutes.RULEBOOK) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LumaFloatingNavDock(
    destinations: List<NavDestinationItem>,
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
            tonalElevation = 0.dp,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = tween(if (reducedMotion) 0 else 180),
                        label = "dock_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(if (reducedMotion) 0 else 180),
                        label = "dock_fg"
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .lumaPressScale(interactionSource, 0.94f)
                            .testTag(dest.testTag)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { onSelect(dest.route) }
                            ),
                        shape = RoundedCornerShape(16.dp),
                        color = pillBg,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
