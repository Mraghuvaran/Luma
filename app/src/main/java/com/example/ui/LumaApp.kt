package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.ConnectedSourceEntity
import com.example.data.model.PatternInsightEntity
import com.example.service.PinSecurityManager
import com.example.ui.components.LumaBackground
import com.example.ui.components.LumaLens
import com.example.ui.components.LumaNavigationDock
import com.example.ui.screens.LifeScreen
import com.example.ui.screens.MindScreen
import com.example.ui.screens.MoneyScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.TimeScreen
import com.example.ui.screens.dialogs.AddActivityDialog
import com.example.ui.screens.dialogs.AddChapterDialog
import com.example.ui.screens.dialogs.AddDecisionDialog
import com.example.ui.screens.dialogs.AddThoughtDialog
import com.example.ui.screens.dialogs.InspectableItem
import com.example.ui.screens.dialogs.InsightDetailDialog
import com.example.ui.screens.dialogs.IntegrationsHubDialog
import com.example.ui.screens.dialogs.ItemInspectorDialog
import com.example.ui.screens.dialogs.LumaAgentDialog
import com.example.ui.screens.dialogs.ReflectionReportDialog
import com.example.ui.screens.dialogs.SignatureAddExpenseDialog
import com.example.ui.screens.dialogs.SourceConsentDialog
import com.example.ui.screens.dialogs.SovereignVaultDialog
import com.example.ui.viewmodel.LumaUiEvent
import com.example.ui.viewmodel.LumaViewModel

/**
 * Root Composable for Luma Personal OS
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumaApp(
    windowSizeClass: WindowSizeClass? = null,
    viewModel: LumaViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pinSecurityManager = remember { PinSecurityManager(context) }
    var isAppUnlocked by rememberSaveable { mutableStateOf(!pinSecurityManager.isPinSet()) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: LumaLens.MONEY.route
    val currentLens = LumaLens.fromRoute(currentRoute)

    // Dialog states
    var showAddExpenseDialog by rememberSaveable { mutableStateOf(false) }
    var showAddThoughtDialog by rememberSaveable { mutableStateOf(false) }
    var showAddActivityDialog by rememberSaveable { mutableStateOf(false) }
    var showAddDecisionDialog by rememberSaveable { mutableStateOf(false) }
    var showReflectionReport by rememberSaveable { mutableStateOf(false) }
    var showAddChapterDialog by rememberSaveable { mutableStateOf(false) }
    var showSovereignVault by rememberSaveable { mutableStateOf(false) }
    var showIntegrationsHub by rememberSaveable { mutableStateOf(false) }
    var showAgentChatDialog by rememberSaveable { mutableStateOf(false) }
    var selectedInsightForDetail by remember { mutableStateOf<PatternInsightEntity?>(null) }
    var selectedSourceForConsent by remember { mutableStateOf<ConnectedSourceEntity?>(null) }
    var inspectedItem by remember { mutableStateOf<InspectableItem?>(null) }

    // One-shot user messages from the ViewModel (save failures, scan errors, …)
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is LumaUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    // Sovereign 4-Digit PIN Lock Screen Check
    if (!isAppUnlocked) {
        PinLockScreen(
            pinManager = pinSecurityManager,
            onUnlocked = { isAppUnlocked = true }
        )
        return
    }

    LumaBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            NavHost(
                navController = navController,
                startDestination = LumaLens.MONEY.route,
                modifier = Modifier.fillMaxSize()
            ) {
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
                composable(LumaLens.LIFE.route) {
                    LifeScreen(
                        uiState = uiState,
                        onOpenSourceConsent = { selectedSourceForConsent = it },
                        onOpenReflectionReport = { showReflectionReport = true },
                        onOpenSovereignVault = { showSovereignVault = true },
                        onOpenAddChapter = { showAddChapterDialog = true },
                        onOpenIntegrationsHub = { showIntegrationsHub = true },
                        onInspectChapter = { inspectedItem = InspectableItem.Chapter(it) },
                        onOpenInsight = { selectedInsightForDetail = it }
                    )
                }
            }

            // Floating Navigation Dock: four domain lenses and one agent entry point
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
                onAgentClick = { showAgentChatDialog = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 112.dp)
            )
        }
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
            onToggleConnection = { viewModel.toggleSource(it) },
            onDeleteImported = { viewModel.deleteImportedSignals(source.sourceId) }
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
            onSyncAll = { onComplete -> viewModel.syncAllSources(onComplete) },
            onSyncSingle = { viewModel.syncSingleSource(it) },
            onScanDevice = { sourceId, callback -> viewModel.scanDeviceSource(sourceId, callback) },
            onIngestBankSms = { text, callback -> viewModel.ingestBankSms(text, callback) },
            onIngestCalendarEvent = { title, dur, cal, callback -> viewModel.ingestCalendarEvent(title, dur, cal, callback) },
            onIngestWorkSignal = { plat, title, dur, isMtg, callback -> viewModel.ingestWorkSignal(plat, title, dur, isMtg, callback) },
            onIngestNote = { title, content, app, callback -> viewModel.ingestNote(title, content, app, callback) }
        )
    }

    // Single agent chat surface: conversation, voice input and tools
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
                if (prompt.isNotBlank()) viewModel.sendChatMessage(prompt)
                showAgentChatDialog = true
            }
        )
    }
}
