package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.BuildCostAiService
import com.example.data.BuildCostRepository
import com.example.data.PreferencesRepository
import com.example.ui.auth.BuildCostAuthScreen
import com.example.ui.components.skyBackdropBrush
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AiExpertScreen
import com.example.ui.screens.BlueprintAnalyzerScreen
import com.example.ui.screens.BoqAndMaterialsScreen
import com.example.ui.screens.CostCalculatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HowItWorksScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.NewEstimateScreen
import com.example.ui.screens.ProjectReportScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.QuotationsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BuildCostTheme
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.NavyPrimary
import com.example.viewmodel.BuildCostViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

object BuildCostRoutes {
    const val HOME = "dashboard"
    const val ANALYSIS = "blueprint_analyzer"
    const val BOQ = "boq_and_materials"
    const val PROJECTS = "projects"
    const val MORE = "more_menu"
    const val NEW_ESTIMATE = "new_estimate"
    const val HOW_IT_WORKS = "how_it_works"
    const val CALCULATOR = "cost_calculator"
    const val QUOTATIONS = "quotations"
    const val AI_EXPERT = "ai_expert"
    const val REPORT = "project_report"
    const val SETTINGS = "settings"
}

private data class TopLevelNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun BuildCostAppRoot() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var showDemoBeforeAuth by rememberSaveable { mutableStateOf(false) }

    if (currentUser == null) {
        BuildCostTheme(darkTheme = isSystemInDarkTheme()) {
            if (showDemoBeforeAuth) {
                HowItWorksScreen(onExit = { showDemoBeforeAuth = false })
            } else {
                BuildCostAuthScreen(
                    onAuthSuccess = { showDemoBeforeAuth = false },
                    onLaunchInteractiveDemo = { showDemoBeforeAuth = true }
                )
            }
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedBuildCostWorkspace(user = user)
        }
    }
}

@Composable
private fun AuthenticatedBuildCostWorkspace(user: FirebaseUser) {
    val context = LocalContext.current.applicationContext
    val viewModel: BuildCostViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                BuildCostViewModel(
                    repository = BuildCostRepository(context),
                    preferencesRepository = PreferencesRepository(context),
                    aiService = BuildCostAiService(),
                    currentUserId = user.uid
                )
            }
        }
    )

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeBoqItems by viewModel.activeBoqItems.collectAsStateWithLifecycle()
    val materialRates by viewModel.materialRates.collectAsStateWithLifecycle()
    val activeEstimate by viewModel.activeEstimate.collectAsStateWithLifecycle()
    val activeQuotations by viewModel.activeQuotations.collectAsStateWithLifecycle()
    val activeExpenses by viewModel.activeExpenses.collectAsStateWithLifecycle()
    val blueprintState by viewModel.blueprintState.collectAsStateWithLifecycle()
    val selectedBlueprintUri by viewModel.selectedBlueprintUri.collectAsStateWithLifecycle()
    val usingSampleBlueprint by viewModel.usingSampleBlueprint.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val isDark = preferences.darkTheme
    val copy = remember(preferences.language) { AppStrings.forLanguage(preferences.language) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var prefillAreaSqFt by remember { mutableStateOf<Double?>(null) }
    var prefillFloors by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BuildCostRoutes.HOME

    val topLevelTabs = remember(copy) {
        listOf(
            TopLevelNavItem(BuildCostRoutes.HOME, copy.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelNavItem(BuildCostRoutes.ANALYSIS, copy.navAnalysis, Icons.Filled.Architecture, Icons.Outlined.Architecture, "nav_analysis"),
            TopLevelNavItem(BuildCostRoutes.BOQ, copy.navBoq, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_boq"),
            TopLevelNavItem(BuildCostRoutes.PROJECTS, copy.navProjects, Icons.Filled.Folder, Icons.Outlined.Folder, "nav_projects"),
            TopLevelNavItem(BuildCostRoutes.MORE, copy.navMore, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_more")
        )
    }

    val showChrome = currentRoute != BuildCostRoutes.HOW_IT_WORKS

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BuildCostTheme(darkTheme = isDark) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(skyBackdropBrush(isDark))
        ) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && showChrome) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ConstructionOrange,
                                    selectedTextColor = ConstructionOrange,
                                    indicatorColor = ConstructionOrangeSoft,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useRail && showChrome) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 6.dp
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = if (isDark) ConstructionOrange else NavyPrimary,
                                            selectedTextColor = if (isDark) ConstructionOrange else NavyPrimary,
                                            indicatorColor = if (isDark) ConstructionOrange.copy(alpha = 0.2f) else ConstructionOrangeSoft,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = BuildCostRoutes.HOME,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(BuildCostRoutes.HOME) {
                                val firstName = user.displayName
                                    ?.trim()
                                    ?.substringBefore(" ")
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Builder"
                                DashboardScreen(
                                    userName = firstName,
                                    projects = projects,
                                    activeProject = activeProject,
                                    expenses = activeExpenses,
                                    copy = copy,
                                    onNewEstimate = {
                                        prefillAreaSqFt = null
                                        prefillFloors = null
                                        navController.navigate(BuildCostRoutes.NEW_ESTIMATE)
                                    },
                                    onHowItWorks = { navController.navigate(BuildCostRoutes.HOW_IT_WORKS) },
                                    onOpenBlueprint = { navigateTopLevel(BuildCostRoutes.ANALYSIS) },
                                    onOpenCalculator = { navController.navigate(BuildCostRoutes.CALCULATOR) },
                                    onOpenQuotations = { navController.navigate(BuildCostRoutes.QUOTATIONS) },
                                    onOpenAiExpert = { navController.navigate(BuildCostRoutes.AI_EXPERT) },
                                    onOpenReport = { navController.navigate(BuildCostRoutes.REPORT) },
                                    onOpenProjects = { navigateTopLevel(BuildCostRoutes.PROJECTS) },
                                    onSelectProject = { projId ->
                                        viewModel.selectProject(projId)
                                        navigateTopLevel(BuildCostRoutes.BOQ)
                                    },
                                    onOpenSettings = { navController.navigate(BuildCostRoutes.SETTINGS) }
                                )
                            }

                            composable(BuildCostRoutes.ANALYSIS) {
                                val ctx = LocalContext.current
                                BlueprintAnalyzerScreen(
                                    blueprintState = blueprintState,
                                    selectedUri = selectedBlueprintUri,
                                    usingSample = usingSampleBlueprint,
                                    onUploadFile = { uri, name ->
                                        viewModel.analyzeUploadedBlueprint(ctx, uri, name)
                                    },
                                    onAnalyzeSampleWithAi = {
                                        viewModel.analyzeBundledSampleWithGemini(ctx)
                                    },
                                    onLoadSampleExtraction = {
                                        viewModel.loadIllustrativeSampleBlueprint()
                                    },
                                    onUpdateRoom = { index, room ->
                                        viewModel.updateExtractedRoom(index, room)
                                    },
                                    onUpdateSummary = { area, doors, windows, floors, scale ->
                                        viewModel.updateBlueprintSummaryMetrics(area, doors, windows, floors, scale)
                                    },
                                    onProceedToEstimate = { areaSqFt, floors ->
                                        prefillAreaSqFt = areaSqFt
                                        prefillFloors = floors
                                        navController.navigate(BuildCostRoutes.NEW_ESTIMATE)
                                    }
                                )
                            }

                            composable(BuildCostRoutes.BOQ) {
                                BoqAndMaterialsScreen(
                                    activeProject = activeProject,
                                    boqItems = activeBoqItems,
                                    materialRates = materialRates,
                                    activeEstimate = activeEstimate,
                                    assumptions = preferences.assumptions,
                                    onAddBoqItem = viewModel::addBoqItem,
                                    onUpdateBoqItem = viewModel::updateBoqItem,
                                    onDeleteBoqItem = viewModel::deleteBoqItem,
                                    onUpdateTaxContingency = viewModel::updateProjectTaxAndContingency,
                                    onUpdateMaterialRate = viewModel::updateMaterialRateAndSyncBoq,
                                    onAddCustomMaterial = viewModel::addCustomMaterialRate,
                                    onUpdateAssumptions = viewModel::updateAssumptions,
                                    onOpenPdfReport = { navController.navigate(BuildCostRoutes.REPORT) }
                                )
                            }

                            composable(BuildCostRoutes.PROJECTS) {
                                ProjectsScreen(
                                    projects = projects,
                                    activeProject = activeProject,
                                    activeExpenses = activeExpenses,
                                    isDark = isDark,
                                    onSelectProject = viewModel::selectProject,
                                    onCreateNewEstimate = {
                                        prefillAreaSqFt = null
                                        prefillFloors = null
                                        navController.navigate(BuildCostRoutes.NEW_ESTIMATE)
                                    },
                                    onOpenBoq = { navigateTopLevel(BuildCostRoutes.BOQ) },
                                    onOpenReport = { navController.navigate(BuildCostRoutes.REPORT) },
                                    onUpdateProject = viewModel::updateProjectDetails,
                                    onDeleteProject = viewModel::deleteProject,
                                    onAddExpense = viewModel::addExpense,
                                    onDeleteExpense = viewModel::deleteExpense
                                )
                            }

                            composable(BuildCostRoutes.MORE) {
                                MoreMenuScreen(
                                    strings = copy,
                                    isDark = isDark,
                                    onOpenHowItWorks = { navController.navigate(BuildCostRoutes.HOW_IT_WORKS) },
                                    onOpenNewEstimate = {
                                        prefillAreaSqFt = null
                                        prefillFloors = null
                                        navController.navigate(BuildCostRoutes.NEW_ESTIMATE)
                                    },
                                    onOpenCalculator = { navController.navigate(BuildCostRoutes.CALCULATOR) },
                                    onOpenQuotations = { navController.navigate(BuildCostRoutes.QUOTATIONS) },
                                    onOpenAiExpert = { navController.navigate(BuildCostRoutes.AI_EXPERT) },
                                    onOpenReport = { navController.navigate(BuildCostRoutes.REPORT) },
                                    onOpenSettings = { navController.navigate(BuildCostRoutes.SETTINGS) }
                                )
                            }

                            composable(BuildCostRoutes.NEW_ESTIMATE) {
                                NewEstimateScreen(
                                    materialRates = materialRates,
                                    assumptions = preferences.assumptions,
                                    prefillAreaSqFt = prefillAreaSqFt,
                                    prefillFloors = prefillFloors,
                                    onBack = { navController.popBackStack() },
                                    onGenerateEstimate = { name, type, location, plot, builtUp, floors, beds, baths, quality, budget, stage ->
                                        viewModel.createNewEstimateProject(
                                            name = name,
                                            buildingType = type,
                                            location = location,
                                            plotAreaSqFt = plot,
                                            builtUpAreaSqFt = builtUp,
                                            floors = floors,
                                            bedrooms = beds,
                                            bathrooms = baths,
                                            quality = quality,
                                            expectedBudget = budget,
                                            stage = stage,
                                            onCreated = {
                                                prefillAreaSqFt = null
                                                prefillFloors = null
                                                navigateTopLevel(BuildCostRoutes.BOQ)
                                            }
                                        )
                                    }
                                )
                            }

                            composable(BuildCostRoutes.HOW_IT_WORKS) {
                                HowItWorksScreen(onExit = { navController.popBackStack() })
                            }

                            composable(BuildCostRoutes.CALCULATOR) {
                                CostCalculatorScreen(onBack = { navController.popBackStack() })
                            }

                            composable(BuildCostRoutes.QUOTATIONS) {
                                QuotationsScreen(
                                    activeProject = activeProject,
                                    quotations = activeQuotations,
                                    isDark = isDark,
                                    onAddQuotation = viewModel::addQuotation,
                                    onDeleteQuotation = viewModel::deleteQuotation,
                                    onAskAiCompare = { prompt ->
                                        viewModel.sendExpertQuestion(prompt)
                                        navController.navigate(BuildCostRoutes.AI_EXPERT)
                                    },
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(BuildCostRoutes.AI_EXPERT) {
                                AiExpertScreen(
                                    activeProject = activeProject,
                                    messages = chatMessages,
                                    isBusy = chatBusy,
                                    errorMessage = chatError,
                                    onSendQuestion = viewModel::sendExpertQuestion,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(BuildCostRoutes.REPORT) {
                                ProjectReportScreen(
                                    project = activeProject,
                                    estimate = activeEstimate,
                                    boqItems = activeBoqItems,
                                    isDark = isDark,
                                    onStatusMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(BuildCostRoutes.SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    isDark = isDark,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetDarkTheme = viewModel::setDarkTheme,
                                    onSetNotifications = viewModel::setNotifications,
                                    onUpdateAssumptions = viewModel::updateAssumptions,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
