package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.*
import com.example.ui.components.DesignInfoPanel
import com.example.ui.components.LumaBackground
import com.example.ui.components.LumaLens
import com.example.ui.components.LumaNavigationDock
import com.example.ui.theme.RisoColorTokens
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MindScreen
import com.example.ui.screens.MirrorScreen
import com.example.ui.screens.MoneyScreen
import com.example.ui.screens.PatternsScreen
import com.example.ui.screens.TimeScreen
import com.example.ui.screens.dialogs.AddActivityDialog
import com.example.ui.screens.dialogs.AddChapterDialog
import com.example.ui.screens.dialogs.AddDecisionDialog
import com.example.ui.screens.dialogs.AddThoughtDialog
import com.example.ui.screens.dialogs.InsightDetailDialog
import com.example.ui.screens.dialogs.IntegrationsHubDialog
import com.example.ui.screens.dialogs.LumaAgentDialog
import com.example.ui.screens.dialogs.QuickCaptureMenuDialog
import com.example.ui.screens.dialogs.ReflectionReportDialog
import com.example.ui.screens.dialogs.RisoDesignSpecDialog
import com.example.ui.screens.dialogs.SignatureAddExpenseDialog
import com.example.ui.screens.dialogs.SourceConsentDialog
import com.example.ui.screens.dialogs.SovereignVaultDialog
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.AuthManager
import com.example.service.PinSecurityManager
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.viewmodel.LumaViewModel

import com.example.ui.screens.dialogs.InspectableItem
import com.example.ui.screens.dialogs.ItemInspectorDialog

/**
 * Root Composable for Luma Personal OS
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumaApp(
    windowSizeClass: WindowSizeClass? = null,
    viewModel: LumaViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val pinSecurityManager = remember { PinSecurityManager(context) }
    var isAppUnlocked by remember { mutableStateOf(!pinSecurityManager.isPinSet()) }

    val authManager = remember { AuthManager(context) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: LumaLens.SNAPSHOT.route
    val currentLens = LumaLens.fromRoute(currentRoute)

    // Dialog & Sheet states
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var showQuickActionSheet by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showAddThoughtDialog by remember { mutableStateOf(false) }
    var showAddActivityDialog by remember { mutableStateOf(false) }
    var showAddDecisionDialog by remember { mutableStateOf(false) }
    var showReflectionReport by remember { mutableStateOf(false) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var showSovereignVault by remember { mutableStateOf(false) }
    var showIntegrationsHub by remember { mutableStateOf(false) }
    var showAgentChatDialog by remember { mutableStateOf(false) }
    var showRisoDesignSpec by remember { mutableStateOf(false) }
    var selectedInsightForDetail by remember { mutableStateOf<PatternInsightEntity?>(null) }
    var selectedSourceForConsent by remember { mutableStateOf<ConnectedSourceEntity?>(null) }
    var inspectedItem by remember { mutableStateOf<InspectableItem?>(null) }

    // Sovereign 4-Digit PIN Lock Screen Check
    if (!isAppUnlocked) {
        PinLockScreen(
            pinManager = pinSecurityManager,
            onUnlocked = { isAppUnlocked = true }
        )
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = RoundedCornerShape(0.dp),
                drawerContainerColor = RisoColorTokens.PaperStock,
                modifier = Modifier.widthIn(max = 380.dp)
            ) {
                DesignInfoPanel(
                    onClose = { coroutineScope.launch { drawerState.close() } }
                )
            }
        }
    ) {
        LumaBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = LumaLens.SNAPSHOT.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(LumaLens.SNAPSHOT.route) {
                        HomeScreen(
                            uiState = uiState,
                            onExploreInsight = { selectedInsightForDetail = it },
                            onDismissInsight = { viewModel.dismissInsight(it) },
                            onSaveInsight = { viewModel.saveInsight(it) },
                            onCorrectInsight = { selectedInsightForDetail = it },
                            onOpenAddExpense = { showAddExpenseDialog = true },
                            onNavigateToMirror = {
                                navController.navigate(LumaLens.MIRROR.route) {
                                    launchSingleTop = true
                                }
                            },
                            dao = viewModel.getDao(),
                            onFileNaturalLanguageInput = { rawText, callback ->
                                viewModel.parseAndFileNaturalLanguageInput(rawText, callback)
                            },
                            onPredictCategory = { rawText ->
                                viewModel.predictInputCategoryLocally(rawText)
                            },
                            onOpenAgentChat = { showAgentChatDialog = true },
                            onOpenDesignSpec = {
                                coroutineScope.launch { drawerState.open() }
                            },
                            onOpenAuth = {
                                navController.navigate("auth") {
                                    launchSingleTop = true
                                }
                            },
                            onInspectExpense = { inspectedItem = InspectableItem.Expense(it) },
                            onInspectThought = { inspectedItem = InspectableItem.Thought(it) }
                        )
                    }
                    composable(LumaLens.MONEY.route) {
                        MoneyScreen(
                            uiState = uiState,
                            onOpenAddExpense = { showAddExpenseDialog = true },
                            onContributeGoal = { id, amt -> viewModel.contributeToGoal(id, amt) },
                            onOpenIntegrationsHub = { showIntegrationsHub = true },
                            onInspectExpense = { inspectedItem = InspectableItem.Expense(it) },
                            onInspectGoal = { inspectedItem = InspectableItem.Goal(it) }
                        )
                    }
                    composable(LumaLens.TIME.route) {
                        TimeScreen(
                            uiState = uiState,
                            onOpenSourceSettings = { showIntegrationsHub = true },
                            onOpenAddActivity = { showAddActivityDialog = true },
                            onInspectActivity = { inspectedItem = InspectableItem.Activity(it) }
                        )
                    }
                    composable(LumaLens.MIND.route) {
                        MindScreen(
                            uiState = uiState,
                            onOpenAddThought = { showAddThoughtDialog = true },
                            onOpenAddDecision = { showAddDecisionDialog = true },
                            onResolveDecision = { id, outcome, reflection ->
                                viewModel.resolveDecision(id, outcome, reflection)
                            },
                            onOpenIntegrationsHub = { showIntegrationsHub = true },
                            onInspectThought = { inspectedItem = InspectableItem.Thought(it) },
                            onInspectDecision = { inspectedItem = InspectableItem.Decision(it) }
                        )
                    }
                    composable(LumaLens.PATTERNS.route) {
                        PatternsScreen(
                            uiState = uiState,
                            onExploreInsight = { selectedInsightForDetail = it },
                            onDismissInsight = { viewModel.dismissInsight(it) },
                            onSaveInsight = { viewModel.saveInsight(it) },
                            onCorrectInsight = { selectedInsightForDetail = it }
                        )
                    }
                    composable(LumaLens.MIRROR.route) {
                        MirrorScreen(
                            uiState = uiState,
                            onOpenSourceConsent = { selectedSourceForConsent = it },
                            onOpenReflectionReport = { showReflectionReport = true },
                            onOpenSovereignVault = { showSovereignVault = true },
                            onOpenAddChapter = { showAddChapterDialog = true },
                            onOpenIntegrationsHub = { showIntegrationsHub = true },
                            onInspectChapter = { inspectedItem = InspectableItem.Chapter(it) }
                        )
                    }
                    composable("auth") {
                        AuthScreen(
                            authManager = authManager,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToModule = { targetRoute ->
                                navController.navigate(targetRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }

                // Floating Navigation Dock
                if (currentRoute != "auth") {
                    LumaNavigationDock(
                        currentLens = currentLens,
                        onLensSelect = { lens ->
                            if (currentRoute != lens.route) {
                                navController.navigate(lens.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        onQuickActionClick = { showQuickActionSheet = true },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }

    // Central Quick Action Menu Sheet (§6)
    if (showQuickActionSheet) {
        QuickCaptureMenuDialog(
            onDismiss = { showQuickActionSheet = false },
            onSelectExpense = { showAddExpenseDialog = true },
            onSelectThought = { showAddThoughtDialog = true },
            onSelectActivity = { showAddActivityDialog = true },
            onSelectDecision = { showAddDecisionDialog = true },
            onSelectChapter = { showAddChapterDialog = true },
            onSelectReport = { showReflectionReport = true },
            onSelectVault = {
                navController.navigate("auth") { launchSingleTop = true }
            },
            onSelectIntegrations = { showIntegrationsHub = true },
            onSelectAgentChat = { showAgentChatDialog = true }
        )
    }

    // Add Expense Sheet
    if (showAddExpenseDialog) {
        SignatureAddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSaveExpense = { amount, category, note, isIncome ->
                viewModel.addExpense(amount, category, note, isIncome)
                showAddExpenseDialog = false
            }
        )
    }

    // Add Activity Sheet
    if (showAddActivityDialog) {
        AddActivityDialog(
            onDismiss = { showAddActivityDialog = false },
            onSaveActivity = { title, type, duration, energy ->
                viewModel.addActivity(title, type, duration, energy)
                showAddActivityDialog = false
            }
        )
    }

    // Add Thought Sheet
    if (showAddThoughtDialog) {
        AddThoughtDialog(
            onDismiss = { showAddThoughtDialog = false },
            onSaveThought = { content, type, tags ->
                viewModel.addThought(content, type, tags)
                showAddThoughtDialog = false
            }
        )
    }

    // Add Decision Sheet
    if (showAddDecisionDialog) {
        AddDecisionDialog(
            onDismiss = { showAddDecisionDialog = false },
            onSaveDecision = { decision, context, know, dontKnow, outcome, confidence ->
                viewModel.addDecision(decision, context, know, dontKnow, outcome, confidence)
                showAddDecisionDialog = false
            }
        )
    }

    // Insight Detail Dialog
    selectedInsightForDetail?.let { insight ->
        InsightDetailDialog(
            insight = insight,
            onDismiss = { selectedInsightForDetail = null },
            onSaveInsight = { viewModel.saveInsight(it) },
            onDismissInsight = { viewModel.dismissInsight(it) },
            onCorrectInsight = { id, note -> viewModel.correctInsight(id, note) }
        )
    }

    // Source Consent Dialog
    selectedSourceForConsent?.let { source ->
        SourceConsentDialog(
            source = source,
            onDismiss = { selectedSourceForConsent = null },
            onToggleConnection = { viewModel.toggleSource(it) }
        )
    }

    // State of Life Reflection Report Dialog (Phase 8, §14)
    if (showReflectionReport) {
        ReflectionReportDialog(
            uiState = uiState,
            onDismiss = { showReflectionReport = false }
        )
    }

    // Life Chapter Transition Dialog (Phase 7, §40)
    if (showAddChapterDialog) {
        AddChapterDialog(
            onDismiss = { showAddChapterDialog = false },
            onSaveChapter = { chapter ->
                viewModel.addChapter(chapter)
                showAddChapterDialog = false
            }
        )
    }

    // Sovereign Vault & Portability Dialog (Phase 8, §35, §62)
    if (showSovereignVault) {
        SovereignVaultDialog(
            uiState = uiState,
            onDismiss = { showSovereignVault = false },
            onClearData = { viewModel.clearAllUserData() },
            onLoadSampleData = { viewModel.loadSampleData() }
        )
    }

    // Sovereign Conduits & Integrations Hub Dialog
    if (showIntegrationsHub) {
        IntegrationsHubDialog(
            uiState = uiState,
            onDismiss = { showIntegrationsHub = false },
            onToggleSource = { viewModel.toggleSource(it) },
            onOpenConsentDetail = {
                selectedSourceForConsent = it
                showIntegrationsHub = false
            },
            onSyncAll = { viewModel.syncAllSources() },
            onSyncSingle = { viewModel.syncSingleSource(it) },
            onScanDevice = { sourceId, callback -> viewModel.scanDeviceSource(sourceId, callback) },
            onIngestBankSms = { text, callback -> viewModel.ingestBankSms(text, callback) },
            onIngestCalendarEvent = { title, dur, cal, callback -> viewModel.ingestCalendarEvent(title, dur, cal, callback) },
            onIngestWorkSignal = { plat, title, dur, isMtg, callback -> viewModel.ingestWorkSignal(plat, title, dur, isMtg, callback) },
            onIngestNote = { title, content, app, callback -> viewModel.ingestNote(title, content, app, callback) }
        )
    }

    // Riso Design System Spec & Dials Studio
    if (showRisoDesignSpec) {
        RisoDesignSpecDialog(
            onDismissRequest = { showRisoDesignSpec = false }
        )
    }

    // Single agent chat surface: conversation, personas, voice input and tools
    if (showAgentChatDialog) {
        LumaAgentDialog(
            viewModel = viewModel,
            onDismiss = { showAgentChatDialog = false }
        )
    }

    // Sovereign Item Inspector & Universal CRUD Editor (§6)
    inspectedItem?.let { item ->
        ItemInspectorDialog(
            item = item,
            dao = viewModel.getDao(),
            onDismiss = { inspectedItem = null },
            onConsultAi = { prompt ->
                inspectedItem = null
                showAgentChatDialog = true
            }
        )
    }
}
