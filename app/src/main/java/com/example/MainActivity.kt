package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Attendee
import com.example.domain.model.BudgetEstimateItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.ExpenseParticipantShare
import com.example.domain.model.ExpensePayer
import com.example.domain.model.ItineraryItem
import com.example.domain.model.SplitMode
import com.example.domain.model.TourFinanceCalculator
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import com.example.domain.model.sanitizeShareWeight
import com.example.domain.model.totalShareUnits
import kotlin.math.abs
import kotlin.math.roundToInt
import com.example.ui.components.FrostedBackdrop
import com.example.ui.components.FrostedBottomNavBar
import com.example.ui.components.NavTabItem
import com.example.ui.screens.AddChecklistItemDialog
import com.example.ui.screens.AddContributionDialog
import com.example.ui.screens.AttendeeEditorDialog
import com.example.ui.screens.BudgetEstimateEditorDialog
import com.example.ui.screens.BudgetReportSheet
import com.example.ui.screens.CategoryBudgetsDialog
import com.example.ui.screens.ChecklistsScreen
import com.example.ui.screens.CreateTourDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditNoteDialog
import com.example.ui.screens.EditTourDialog
import com.example.ui.screens.ExpenseEditorSheet
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.ExportReportSheet
import com.example.ui.screens.ItineraryItemEditorDialog
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.PlaceEditorDialog
import com.example.ui.screens.ProjectBackupSheet
import com.example.ui.screens.ReceiptViewerDialog
import com.example.ui.screens.RouteEndpointsDialog
import com.example.ui.screens.ScheduleReminderAndCalendarDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareDocumentSheet
import com.example.ui.screens.TourPlannerScreen
import com.example.ui.screens.TourSwitcherSheet
import com.example.ui.theme.IceCyan
import com.example.ui.theme.NavRailBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TripBuddyTheme
import com.example.ui.viewmodel.BackupUiState
import com.example.ui.viewmodel.ExportUiState
import com.example.ui.viewmodel.TripBuddyViewModel
import com.example.util.BudgetReportAction
import com.example.util.BudgetReportExporter
import com.example.util.CalendarShareUtil
import com.example.util.ChecklistReportPayload
import com.example.util.DocShareTarget
import com.example.util.ExpensesLedgerReportPayload
import com.example.util.NotesReportPayload
import com.example.util.OfficeDocBuilder
import com.example.util.ProjectBackupUtil
import com.example.util.ReceiptStorageUtil
import com.example.util.ReminderScheduleResult
import com.example.util.ReportExporter
import com.example.util.WebLinkUtil

private object TripTabRoutes {
    const val DASHBOARD = "dashboard"
    const val EXPENSES = "expenses"
    const val PLANNER = "planner"
    const val CHECKLISTS = "checklists"
    const val NOTES = "notes"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val sharedViewModel: TripBuddyViewModel = viewModel()
            val appSettings by sharedViewModel.appSettings.collectAsStateWithLifecycle()
            TripBuddyTheme(darkTheme = appSettings.isDarkMode) {
                TripBuddyApp(viewModel = sharedViewModel)
            }
        }
    }
}

@Composable
fun TripBuddyApp(
    viewModel: TripBuddyViewModel = viewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    SideEffect {
        val window = (view.context as? ComponentActivity)?.window
        if (window != null) {
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = !appSettings.isDarkMode
            controller.isAppearanceLightNavigationBars = !appSettings.isDarkMode
        }
    }

    val allTours by viewModel.allTours.collectAsStateWithLifecycle()
    val activeTour by viewModel.activeTour.collectAsStateWithLifecycle()
    val attendees by viewModel.attendees.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()
    val itineraryItems by viewModel.itineraryItems.collectAsStateWithLifecycle()
    val categoryBudgets by viewModel.categoryBudgets.collectAsStateWithLifecycle()
    val budgetEstimateItems by viewModel.budgetEstimateItems.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val contributions by viewModel.contributions.collectAsStateWithLifecycle()
    val checklists by viewModel.checklists.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val summary by viewModel.financialSummary.collectAsStateWithLifecycle()
    val weatherByPlace by viewModel.weatherByPlace.collectAsStateWithLifecycle()
    val placeImages by viewModel.placeImages.collectAsStateWithLifecycle()
    val activeBackdropImageUrl by viewModel.activeBackdropImageUrl.collectAsStateWithLifecycle()
    val routePlan by viewModel.routePlan.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val budgetExportState by viewModel.budgetExportState.collectAsStateWithLifecycle()
    val docExportState by viewModel.docExportState.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(TripTabRoutes.DASHBOARD) }
    var showSettings by remember { mutableStateOf(false) }

    // Modal states
    var showCreateTour by remember { mutableStateOf(false) }
    var editingTour by remember { mutableStateOf<TourSummary?>(null) }
    var showEndpointsEditor by remember { mutableStateOf(false) }
    var showTourSwitcher by remember { mutableStateOf(false) }
    var showExpenseEditor by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseDetail?>(null) }
    var viewingReceiptExpense by remember { mutableStateOf<ExpenseDetail?>(null) }
    var showAddContribution by remember { mutableStateOf(false) }
    var showPlaceEditor by remember { mutableStateOf(false) }
    var editingPlace by remember { mutableStateOf<VisitingPlace?>(null) }
    var showItineraryEditor by remember { mutableStateOf(false) }
    var editingItineraryItem by remember { mutableStateOf<ItineraryItem?>(null) }
    var itineraryDefaultDay by remember { mutableIntStateOf(0) }
    var showAttendeeEditor by remember { mutableStateOf(false) }
    var editingAttendee by remember { mutableStateOf<Attendee?>(null) }
    var showBudgetItemEditor by remember { mutableStateOf(false) }
    var editingBudgetItem by remember { mutableStateOf<BudgetEstimateItem?>(null) }
    var budgetDefaultCategory by remember { mutableStateOf(ExpenseCategory.ACCOMMODATION) }
    var showBudgetsDialog by remember { mutableStateOf(false) }
    var addChecklistType by remember { mutableStateOf<ChecklistType?>(null) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<TripNote?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showBudgetReportSheet by remember { mutableStateOf(false) }
    var budgetReportAction by remember { mutableStateOf(BudgetReportAction.SHARE) }
    var activeDocShareTarget by remember { mutableStateOf<DocShareTarget?>(null) }
    var reminderTargetStop by remember { mutableStateOf<ItineraryItem?>(null) }
    var backupTargetTour by remember { mutableStateOf<TourSummary?>(null) }

    // Pending action after requesting POST_NOTIFICATIONS on Android 13+
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        action?.invoke()
        if (!granted) {
            Toast.makeText(
                context,
                "Reminder saved. Enable notification permission in Settings to see alerts.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun runWithNotificationPermission(onProceed: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingNotificationAction = onProceed
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onProceed()
        }
    }

    fun showReminderToast(result: ReminderScheduleResult) {
        val msg = when (result) {
            is ReminderScheduleResult.Scheduled -> "Reminder scheduled for this activity."
            ReminderScheduleResult.PastTime -> "Reminder preference saved (scheduled time is already in the past)."
            ReminderScheduleResult.Cancelled -> "Reminder cleared."
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    // Keep track of pending file to save via SAF CreateDocument
    var pendingSaveReady by remember { mutableStateOf<ExportUiState.Ready?>(null) }
    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val ready = pendingSaveReady
        if (uri != null && ready != null) {
            viewModel.saveReportToUri(context, ready.file, uri, ready.format)
        }
        pendingSaveReady = null
    }

    var pendingBudgetSaveReady by remember { mutableStateOf<ExportUiState.Ready?>(null) }
    val createBudgetDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val ready = pendingBudgetSaveReady
        if (uri != null && ready != null) {
            viewModel.saveBudgetReportToUri(context, ready.file, uri, ready.format)
        }
        pendingBudgetSaveReady = null
    }

    var pendingDocSaveReady by remember { mutableStateOf<ExportUiState.Ready?>(null) }
    val createSharedDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val ready = pendingDocSaveReady
        if (uri != null && ready != null) {
            viewModel.saveDocumentToUri(context, ready.file, uri, ready.format)
        }
        pendingDocSaveReady = null
    }

    var pendingBackupSaveTourId by remember { mutableStateOf<Long?>(null) }
    val createBackupDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ProjectBackupUtil.BACKUP_MIME_TYPE)
    ) { uri ->
        val tourId = pendingBackupSaveTourId
        if (uri != null && tourId != null) {
            viewModel.saveBackupToUri(context, tourId, uri)
        }
        pendingBackupSaveTourId = null
    }

    val openBackupDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri)
        }
    }

    LaunchedEffect(backupState) {
        when (val state = backupState) {
            is BackupUiState.ReadyToShare -> {
                val intent = ProjectBackupUtil.buildShareIntent(context, state.file, state.tourName)
                context.startActivity(Intent.createChooser(intent, "Share Project Backup"))
                viewModel.resetBackupState()
            }
            is BackupUiState.SavedToDevice -> {
                Toast.makeText(
                    context,
                    "Backup saved for \"${state.tourName}\".",
                    Toast.LENGTH_SHORT
                ).show()
                viewModel.resetBackupState()
            }
            is BackupUiState.Imported -> {
                Toast.makeText(
                    context,
                    "Imported \"${state.tourName}\".",
                    Toast.LENGTH_LONG
                ).show()
                backupTargetTour = null
                showTourSwitcher = false
                currentTab = TripTabRoutes.DASHBOARD
                viewModel.resetBackupState()
            }
            is BackupUiState.Error -> {
                Toast.makeText(context, state.message, Toast.LENGTH_LONG).show()
                if (backupTargetTour == null) {
                    viewModel.resetBackupState()
                }
            }
            BackupUiState.Idle,
            is BackupUiState.Working -> Unit
        }
    }

    // Back navigation returns from Settings or to Dashboard when on secondary tabs
    BackHandler(enabled = showSettings) {
        showSettings = false
    }
    BackHandler(enabled = !showSettings && currentTab != TripTabRoutes.DASHBOARD) {
        currentTab = TripTabRoutes.DASHBOARD
    }

    val navItems = remember {
        listOf(
            NavTabItem(TripTabRoutes.PLANNER, "Planner", Icons.Rounded.Map, Icons.Outlined.Map),
            NavTabItem(TripTabRoutes.EXPENSES, "Expenses", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
            NavTabItem(TripTabRoutes.DASHBOARD, "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            NavTabItem(TripTabRoutes.CHECKLISTS, "Lists", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
            NavTabItem(TripTabRoutes.NOTES, "Notes", Icons.Rounded.StickyNote2, Icons.Outlined.StickyNote2)
        )
    }

    FrostedBackdrop(backgroundImageUrl = activeBackdropImageUrl) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useRail && activeTour != null && !showSettings) {
                        FrostedBottomNavBar(
                            items = navItems,
                            selectedRoute = currentTab,
                            onSelect = { currentTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(innerPadding)
                ) {
                    if (useRail && activeTour != null && !showSettings) {
                        NavigationRail(
                            containerColor = NavRailBg,
                            contentColor = TextPrimary,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.weight(0.2f))
                            navItems.forEach { item ->
                                val selected = item.route == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = item.route },
                                    icon = {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = IceCyan,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = IceCyan.copy(alpha = 0.22f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.width(4.dp))
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (showSettings) {
                            SettingsScreen(
                                settings = appSettings,
                                onToggleDarkMode = { viewModel.setDarkMode(it) },
                                onSaveProfile = { name, start, end ->
                                    viewModel.saveAdminProfile(name, start, end)
                                },
                                onSaveSavedAttendee = { name, share ->
                                    viewModel.saveSavedAttendeeTemplate(name, share)
                                },
                                onRemoveSavedAttendee = { name ->
                                    viewModel.removeSavedAttendee(name)
                                },
                                onBack = { showSettings = false }
                            )
                        } else AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)) +
                                    slideInHorizontally(tween(240)) { it / 16 }) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)) +
                                        slideOutHorizontally(tween(180)) { -it / 16 })
                            },
                            label = "tab_screen_transition"
                        ) { tab ->
                            when (tab) {
                                TripTabRoutes.DASHBOARD -> DashboardScreen(
                                    activeTour = activeTour,
                                    attendees = attendees,
                                    places = places,
                                    placeImages = placeImages,
                                    routePlan = routePlan,
                                    summary = summary,
                                    weatherByPlace = weatherByPlace,
                                    checklists = checklists,
                                    notes = notes,
                                    onOpenTourSwitcher = { showTourSwitcher = true },
                                    onCreateTour = { showCreateTour = true },
                                    onCreateSampleTour = { viewModel.createSampleTour() },
                                    onImportBackup = {
                                        openBackupDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onShareExpensesAndLedger = {
                                        activeTour?.let { tour ->
                                            viewModel.resetDocExportState()
                                            activeDocShareTarget = DocShareTarget.ExpensesLedger(
                                                ExpensesLedgerReportPayload(
                                                    tour = tour,
                                                    expenses = expenses,
                                                    contributions = contributions,
                                                    summary = summary
                                                )
                                            )
                                        }
                                    },
                                    onAddExpense = {
                                        editingExpense = null
                                        showExpenseEditor = true
                                    },
                                    onAddContribution = { showAddContribution = true },
                                    onOpenExport = {
                                        viewModel.resetExportState()
                                        showExportSheet = true
                                    },
                                    onRefreshWeather = { viewModel.refreshAllWeather() },
                                    onSettleTransfer = { tr ->
                                        viewModel.addContribution(
                                            fromAttendeeId = tr.fromAttendee.id,
                                            toAttendeeId = tr.toAttendee.id,
                                            amount = tr.amount,
                                            dayOffset = 0,
                                            note = "Settled balance"
                                        )
                                    },
                                    onSelectBackdropPlace = { placeId ->
                                        viewModel.selectBackdropPlace(placeId)
                                    },
                                    onEditAttendee = { person ->
                                        editingAttendee = person
                                        showAttendeeEditor = true
                                    },
                                    onNavigateToPlanner = { currentTab = TripTabRoutes.PLANNER },
                                    onNavigateToChecklists = { currentTab = TripTabRoutes.CHECKLISTS },
                                    onNavigateToNotes = { currentTab = TripTabRoutes.NOTES }
                                )

                                TripTabRoutes.EXPENSES -> ExpensesScreen(
                                    activeTour = activeTour,
                                    expenses = expenses,
                                    contributions = contributions,
                                    onAddExpense = {
                                        editingExpense = null
                                        showExpenseEditor = true
                                    },
                                    onEditExpense = { exp ->
                                        editingExpense = exp
                                        showExpenseEditor = true
                                    },
                                    onViewReceipt = { exp ->
                                        viewingReceiptExpense = exp
                                    },
                                    onOpenWebLink = { url -> WebLinkUtil.openWebUrl(context, url) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onAddContribution = { showAddContribution = true },
                                    onDeleteContribution = { viewModel.deleteContribution(it) },
                                    onOpenExport = {
                                        viewModel.resetExportState()
                                        showExportSheet = true
                                    },
                                    onShareExpensesAndLedger = {
                                        activeTour?.let { tour ->
                                            viewModel.resetDocExportState()
                                            activeDocShareTarget = DocShareTarget.ExpensesLedger(
                                                ExpensesLedgerReportPayload(
                                                    tour = tour,
                                                    expenses = expenses,
                                                    contributions = contributions,
                                                    summary = summary
                                                )
                                            )
                                        }
                                    }
                                )

                                TripTabRoutes.PLANNER -> TourPlannerScreen(
                                    activeTour = activeTour,
                                    places = places,
                                    placeImages = placeImages,
                                    activeBackdropImageUrl = activeBackdropImageUrl,
                                    routePlan = routePlan,
                                    itineraryItems = itineraryItems,
                                    attendees = attendees,
                                    budgetEstimateItems = budgetEstimateItems,
                                    summary = summary,
                                    weatherByPlace = weatherByPlace,
                                    onEditTour = { editingTour = activeTour },
                                    onEditEndpoints = { showEndpointsEditor = true },
                                    onAddPlace = {
                                        editingPlace = null
                                        showPlaceEditor = true
                                    },
                                    onEditPlace = { place ->
                                        editingPlace = place
                                        showPlaceEditor = true
                                    },
                                    onDeletePlace = { viewModel.deletePlace(it) },
                                    onMovePlace = { placeId, delta -> viewModel.movePlace(placeId, delta) },
                                    onSelectBackdropPlace = { placeId -> viewModel.selectBackdropPlace(placeId) },
                                    onOptimizeRoute = { viewModel.applyOptimizedRoute() },
                                    onRefreshRoute = { viewModel.refreshRoutePlan() },
                                    onOpenGoogleMaps = { url -> openGoogleMapsUrl(context, url) },
                                    onShareRoute = { plan ->
                                        val t = activeTour
                                        if (t != null) {
                                            shareRouteText(context, t.name, viewModel.buildShareRouteText(t, plan))
                                        }
                                    },
                                    onAddItineraryItem = { dayOff ->
                                        editingItineraryItem = null
                                        itineraryDefaultDay = dayOff
                                        showItineraryEditor = true
                                    },
                                    onEditItineraryItem = { item ->
                                        editingItineraryItem = item
                                        itineraryDefaultDay = item.dayOffset
                                        showItineraryEditor = true
                                    },
                                    onDeleteItineraryItem = { viewModel.deleteItineraryItem(it) },
                                    onSetStopReminder = { stop -> reminderTargetStop = stop },
                                    onAddStopToCalendar = { stop ->
                                        activeTour?.let { tour ->
                                            CalendarShareUtil.openStopInCalendarApp(context, tour, stop)
                                        }
                                    },
                                    onExportScheduleToCalendar = {
                                        activeTour?.let { tour ->
                                            CalendarShareUtil.exportFullScheduleToCalendarApp(
                                                context = context,
                                                tour = tour,
                                                places = places,
                                                itineraryItems = itineraryItems
                                            )
                                        }
                                    },
                                    onShareSchedule = {
                                        activeTour?.let { tour ->
                                            CalendarShareUtil.shareScheduleWithOthers(
                                                context = context,
                                                tour = tour,
                                                places = places,
                                                itineraryItems = itineraryItems
                                            )
                                        }
                                    },
                                    onAddAttendee = {
                                        editingAttendee = null
                                        showAttendeeEditor = true
                                    },
                                    onEditAttendee = { person ->
                                        editingAttendee = person
                                        showAttendeeEditor = true
                                    },
                                    onDeleteAttendee = { viewModel.deleteAttendee(it) },
                                    onAddBudgetItem = { cat ->
                                        editingBudgetItem = null
                                        budgetDefaultCategory = cat
                                        showBudgetItemEditor = true
                                    },
                                    onEditBudgetItem = { item ->
                                        editingBudgetItem = item
                                        budgetDefaultCategory = item.category
                                        showBudgetItemEditor = true
                                    },
                                    onDeleteBudgetItem = { viewModel.deleteBudgetEstimateItem(it) },
                                    onConvertBudgetItemToExpense = { item ->
                                        val t = activeTour
                                        if (t != null) {
                                            val total = item.estimatedTotal
                                            val payers = attendees.firstOrNull()?.let {
                                                listOf(ExpensePayer(it.id, it.name, total))
                                            }.orEmpty()
                                            val hasCustomShares = attendees.any {
                                                abs(sanitizeShareWeight(it.shareWeight) - 1.0) > 0.001
                                            }
                                            val totalWeight = attendees.totalShareUnits()
                                            val shares = if (attendees.isEmpty() || totalWeight <= 0.0) {
                                                emptyList()
                                            } else {
                                                var running = 0.0
                                                attendees.mapIndexed { idx, att ->
                                                    val w = sanitizeShareWeight(att.shareWeight)
                                                    val amt = if (idx == attendees.lastIndex) {
                                                        TourFinanceCalculator.round2(total - running)
                                                    } else {
                                                        val calc = TourFinanceCalculator.round2(total * (w / totalWeight))
                                                        running += calc
                                                        calc
                                                    }
                                                    ExpenseParticipantShare(att.id, att.name, amt, w)
                                                }
                                            }
                                            editingExpense = ExpenseDetail(
                                                id = 0L,
                                                tourId = t.id,
                                                title = item.title,
                                                category = item.category,
                                                subCategory = item.subCategory,
                                                totalAmount = total,
                                                tipAmount = 0.0,
                                                dayOffset = item.dayOffset ?: 0,
                                                placeId = item.placeId,
                                                placeName = item.placeName,
                                                splitMode = if (hasCustomShares) SplitMode.WEIGHTED else SplitMode.EQUAL,
                                                paidFromPool = false,
                                                notes = item.notes,
                                                receiptPhotoPath = null,
                                                referenceUrl = item.referenceUrl,
                                                createdAt = System.currentTimeMillis(),
                                                payers = payers,
                                                shares = shares
                                            )
                                            showExpenseEditor = true
                                        }
                                    },
                                    onOpenWebLink = { url -> WebLinkUtil.openWebUrl(context, url) },
                                    onOpenBudgetsDialog = { showBudgetsDialog = true },
                                    onShareBudgetReport = {
                                        viewModel.resetBudgetExportState()
                                        budgetReportAction = BudgetReportAction.SHARE
                                        showBudgetReportSheet = true
                                    },
                                    onDownloadBudgetReport = {
                                        viewModel.resetBudgetExportState()
                                        budgetReportAction = BudgetReportAction.DOWNLOAD
                                        showBudgetReportSheet = true
                                    },
                                    onOpenExport = {
                                        viewModel.resetExportState()
                                        showExportSheet = true
                                    },
                                    onRefreshWeather = { viewModel.refreshAllWeather() }
                                )

                                TripTabRoutes.CHECKLISTS -> ChecklistsScreen(
                                    activeTour = activeTour,
                                    items = checklists,
                                    onAddChecklistItem = { type -> addChecklistType = type },
                                    onToggleItem = { id, done -> viewModel.toggleChecklistItem(id, done) },
                                    onDeleteItem = { viewModel.deleteChecklistItem(it) },
                                    onShareList = { type ->
                                        activeTour?.let { tour ->
                                            viewModel.resetDocExportState()
                                            activeDocShareTarget = DocShareTarget.Checklist(
                                                ChecklistReportPayload(
                                                    tourName = tour.name,
                                                    type = type,
                                                    items = checklists
                                                )
                                            )
                                        }
                                    }
                                )

                                TripTabRoutes.NOTES -> NotesScreen(
                                    activeTour = activeTour,
                                    notes = notes,
                                    onAddNote = {
                                        editingNote = null
                                        showNoteEditor = true
                                    },
                                    onEditNote = { note ->
                                        editingNote = note
                                        showNoteEditor = true
                                    },
                                    onTogglePin = { id, pin -> viewModel.toggleNotePin(id, pin) },
                                    onDeleteNote = { viewModel.deleteNote(it) },
                                    onShareNote = { note ->
                                        activeTour?.let { tour ->
                                            viewModel.resetDocExportState()
                                            activeDocShareTarget = DocShareTarget.Notes(
                                                NotesReportPayload(
                                                    tourName = tour.name,
                                                    titleOverride = note.title,
                                                    notes = listOf(note)
                                                )
                                            )
                                        }
                                    },
                                    onShareAllNotes = {
                                        activeTour?.let { tour ->
                                            viewModel.resetDocExportState()
                                            activeDocShareTarget = DocShareTarget.Notes(
                                                NotesReportPayload(
                                                    tourName = tour.name,
                                                    titleOverride = "Trip Notes",
                                                    notes = notes
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    if (showCreateTour) {
        CreateTourDialog(
            defaultAdminName = appSettings.adminName,
            defaultStartLocation = appSettings.defaultStartLocation,
            defaultEndLocation = appSettings.defaultEndLocation,
            savedAttendees = appSettings.savedAttendees,
            onDismiss = { showCreateTour = false },
            onCreate = { name, currency, start, end, attList, placeList, startingPoint, endingPoint ->
                viewModel.createTour(
                    name = name,
                    currencySymbol = currency,
                    startDate = start,
                    endDate = end,
                    attendeeEntries = attList,
                    initialPlaces = placeList,
                    startingPoint = startingPoint,
                    endingPoint = endingPoint
                )
                showCreateTour = false
            }
        )
    }

    editingTour?.let { tourToEdit ->
        val editAttendees by remember(tourToEdit.id) {
            viewModel.observeAttendeesForTour(tourToEdit.id)
        }.collectAsStateWithLifecycle(initialValue = if (activeTour?.id == tourToEdit.id) attendees else emptyList())
        val editPlaces by remember(tourToEdit.id) {
            viewModel.observePlacesForTour(tourToEdit.id)
        }.collectAsStateWithLifecycle(initialValue = if (activeTour?.id == tourToEdit.id) places else emptyList())
        EditTourDialog(
            tour = tourToEdit,
            existingAttendees = editAttendees,
            existingPlaces = editPlaces,
            savedAttendees = appSettings.savedAttendees,
            onDismiss = { editingTour = null },
            onSave = { updated, updatedAttendees, updatedPlaces ->
                viewModel.updateTourWithDetails(
                    tour = updated,
                    initialAttendees = editAttendees,
                    updatedAttendees = updatedAttendees,
                    initialPlaces = editPlaces,
                    updatedPlaces = updatedPlaces
                )
                editingTour = null
            }
        )
    }

    if (showTourSwitcher) {
        TourSwitcherSheet(
            tours = allTours,
            activeTourId = activeTour?.id,
            onSelectTour = { viewModel.selectTour(it) },
            onEditTour = { editingTour = it },
            onBackupTour = { tour ->
                viewModel.resetBackupState()
                backupTargetTour = tour
            },
            onSetCurrency = { tourId, symbol -> viewModel.updateTourCurrency(tourId, symbol) },
            onCreateNew = { showCreateTour = true },
            onCreateSample = { viewModel.createSampleTour() },
            onImportBackup = {
                openBackupDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onOpenSettings = { showSettings = true },
            onDeleteTour = { viewModel.deleteTour(it) },
            onDismiss = { showTourSwitcher = false }
        )
    }

    backupTargetTour?.let { tourForBackup ->
        ProjectBackupSheet(
            tour = tourForBackup,
            backupState = backupState,
            onShareBackup = { viewModel.prepareBackupForShare(tourForBackup.id) },
            onSaveBackup = {
                pendingBackupSaveTourId = tourForBackup.id
                createBackupDocLauncher.launch(ProjectBackupUtil.suggestedFileName(tourForBackup.name))
            },
            onImportBackup = {
                openBackupDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = {
                backupTargetTour = null
                viewModel.resetBackupState()
            }
        )
    }

    val currentTour = activeTour
    if (showEndpointsEditor && currentTour != null) {
        RouteEndpointsDialog(
            tour = currentTour,
            places = places,
            onDismiss = { showEndpointsEditor = false },
            onSave = { startPoint, endPoint ->
                viewModel.updateTourEndpoints(startPoint, endPoint)
                showEndpointsEditor = false
            }
        )
    }
    if (showExpenseEditor && currentTour != null) {
        ExpenseEditorSheet(
            tour = currentTour,
            attendees = attendees,
            places = places,
            editingExpense = editingExpense,
            onDismiss = { showExpenseEditor = false; editingExpense = null },
            onSave = { expId, title, cat, subCat, total, tipAmt, dayOffsets, createPerDay, placeId, splitMode, fromPool, notesStr, receiptPath, refUrl, payers, shares ->
                viewModel.saveExpense(
                    expenseId = expId,
                    title = title,
                    category = cat,
                    subCategory = subCat,
                    totalAmount = total,
                    tipAmount = tipAmt,
                    dayOffset = dayOffsets.firstOrNull() ?: 0,
                    dayOffsets = dayOffsets,
                    createPerDay = createPerDay,
                    placeId = placeId,
                    splitMode = splitMode,
                    paidFromPool = fromPool,
                    notes = notesStr,
                    receiptPhotoPath = receiptPath,
                    referenceUrl = refUrl,
                    payers = payers,
                    shares = shares
                )
                showExpenseEditor = false
                editingExpense = null
            }
        )
    }

    val receiptExpense = viewingReceiptExpense
    if (receiptExpense != null && currentTour != null) {
        ReceiptViewerDialog(
            expense = receiptExpense,
            currency = currentTour.currencySymbol,
            onShareReceipt = {
                val path = receiptExpense.receiptPhotoPath
                if (!path.isNullOrBlank()) {
                    val intent = ReceiptStorageUtil.buildShareReceiptIntent(
                        context = context,
                        path = path,
                        expenseTitle = "${currentTour.name} — ${receiptExpense.title}"
                    )
                    if (intent != null) {
                        context.startActivity(Intent.createChooser(intent, "Share Receipt Photo"))
                    }
                }
            },
            onOpenWebLink = { url -> WebLinkUtil.openWebUrl(context, url) },
            onDismiss = { viewingReceiptExpense = null }
        )
    }

    if (showAddContribution && currentTour != null) {
        AddContributionDialog(
            tour = currentTour,
            attendees = attendees,
            onDismiss = { showAddContribution = false },
            onSave = { fromId, toId, amt, dayOffsets, note ->
                viewModel.addContribution(fromId, toId, amt, dayOffsets.firstOrNull() ?: 0, note, dayOffsets)
                showAddContribution = false
            }
        )
    }

    if (showPlaceEditor && currentTour != null) {
        PlaceEditorDialog(
            tour = currentTour,
            editingPlace = editingPlace,
            onDismiss = { showPlaceEditor = false; editingPlace = null },
            onSave = { placeId, name, startOff, endOff, placeNotes ->
                viewModel.savePlace(placeId, name, startOff, endOff, placeNotes)
                showPlaceEditor = false
                editingPlace = null
            }
        )
    }

    if (showItineraryEditor && currentTour != null) {
        ItineraryItemEditorDialog(
            tour = currentTour,
            places = places,
            initialDayOffset = itineraryDefaultDay,
            editingItem = editingItineraryItem,
            onDismiss = { showItineraryEditor = false; editingItineraryItem = null },
            onSave = { itemId, dayOffsets, timeLabel, title, placeId, itemNotes, estCost, cat, reminderMins ->
                val saveAction = {
                    viewModel.saveItineraryItem(
                        itemId = itemId,
                        dayOffset = dayOffsets.firstOrNull() ?: 0,
                        dayOffsets = dayOffsets,
                        timeLabel = timeLabel,
                        title = title,
                        placeId = placeId,
                        notes = itemNotes,
                        estimatedCost = estCost,
                        category = cat,
                        reminderMinutesBefore = reminderMins,
                        onReminderResult = { res ->
                            if (reminderMins != null || editingItineraryItem?.reminderMinutesBefore != null) {
                                showReminderToast(res)
                            }
                        }
                    )
                }
                if (reminderMins != null) {
                    runWithNotificationPermission { saveAction() }
                } else {
                    saveAction()
                }
                showItineraryEditor = false
                editingItineraryItem = null
            }
        )
    }

    val targetReminderStop = reminderTargetStop
    if (targetReminderStop != null && currentTour != null) {
        ScheduleReminderAndCalendarDialog(
            tour = currentTour,
            stop = targetReminderStop,
            onDismiss = { reminderTargetStop = null },
            onSaveReminder = { selectedMinutes ->
                val updateAction = {
                    viewModel.setItineraryReminder(targetReminderStop, selectedMinutes) { res ->
                        showReminderToast(res)
                    }
                }
                if (selectedMinutes != null) {
                    runWithNotificationPermission { updateAction() }
                } else {
                    updateAction()
                }
                reminderTargetStop = null
            },
            onAddToCalendar = {
                CalendarShareUtil.openStopInCalendarApp(context, currentTour, targetReminderStop)
            }
        )
    }

    if (showAttendeeEditor) {
        AttendeeEditorDialog(
            editingAttendee = editingAttendee,
            savedAttendees = appSettings.savedAttendees,
            onDismiss = { showAttendeeEditor = false; editingAttendee = null },
            onSave = { attendeeId, name, colorHex, shareWeight ->
                viewModel.saveAttendee(attendeeId, name, colorHex, shareWeight)
                showAttendeeEditor = false
                editingAttendee = null
            }
        )
    }

    if (showBudgetItemEditor && currentTour != null) {
        BudgetEstimateEditorDialog(
            tour = currentTour,
            places = places,
            attendeeCount = attendees.totalShareUnits().roundToInt().coerceAtLeast(1),
            initialCategory = budgetDefaultCategory,
            editingItem = editingBudgetItem,
            onDismiss = { showBudgetItemEditor = false; editingBudgetItem = null },
            onSave = { itemId, title, cat, subCat, unitCost, qty, unitLabel, dayOffsets, createPerDay, placeId, notesStr, refUrl ->
                viewModel.saveBudgetEstimateItem(
                    itemId = itemId,
                    title = title,
                    category = cat,
                    subCategory = subCat,
                    unitCost = unitCost,
                    quantity = qty,
                    unitLabel = unitLabel,
                    dayOffset = dayOffsets.firstOrNull(),
                    dayOffsets = dayOffsets,
                    createPerDay = createPerDay,
                    placeId = placeId,
                    notes = notesStr,
                    referenceUrl = refUrl
                )
                showBudgetItemEditor = false
                editingBudgetItem = null
            }
        )
    }

    if (showBudgetsDialog && currentTour != null) {
        CategoryBudgetsDialog(
            tour = currentTour,
            comparisons = summary.estimateComparisons,
            categoryBudgets = categoryBudgets,
            onSaveBudget = { cat, amt -> viewModel.saveCategoryBudget(cat, amt) },
            onResetToStops = { viewModel.resetCategoryBudgetsToStops() },
            onDismiss = { showBudgetsDialog = false }
        )
    }

    addChecklistType?.let { type ->
        AddChecklistItemDialog(
            type = type,
            attendees = attendees,
            onDismiss = { addChecklistType = null },
            onSave = { title, tag, qty, assigneeId ->
                viewModel.addChecklistItem(type, title, tag, qty, assigneeId)
                addChecklistType = null
            }
        )
    }

    if (showNoteEditor) {
        EditNoteDialog(
            editingNote = editingNote,
            onDismiss = { showNoteEditor = false; editingNote = null },
            onSave = { id, title, content, accent, pinned ->
                viewModel.saveNote(id, title, content, accent, pinned)
                showNoteEditor = false
                editingNote = null
            }
        )
    }

    if (showExportSheet && currentTour != null) {
        ExportReportSheet(
            tourName = currentTour.name,
            exportState = exportState,
            onGenerate = { format -> viewModel.generateReport(format) },
            onShareFile = { ready ->
                val intent = ReportExporter.buildShareIntent(context, ready.files, ready.format, currentTour.name)
                context.startActivity(Intent.createChooser(intent, "Share ${ready.format.label}"))
            },
            onSaveToDevice = { ready ->
                if (ready.pageCount > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    viewModel.saveReportFilesToDownloads(context, ready.files, ready.format)
                } else {
                    pendingSaveReady = ready
                    createDocLauncher.launch(ready.file.name)
                }
            },
            onDismiss = { showExportSheet = false }
        )
    }

    if (showBudgetReportSheet && currentTour != null) {
        BudgetReportSheet(
            tourName = currentTour.name,
            exportState = budgetExportState,
            preferredAction = budgetReportAction,
            onGenerate = { format -> viewModel.generateBudgetReport(format) },
            onShareFile = { ready ->
                val intent = BudgetReportExporter.buildShareIntent(context, ready.files, ready.format, currentTour.name)
                context.startActivity(Intent.createChooser(intent, "Share Budget ${ready.format.label}"))
            },
            onDownloadFile = { ready ->
                if (ready.pageCount > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    viewModel.saveBudgetFilesToDownloads(context, ready.files, ready.format)
                } else {
                    pendingBudgetSaveReady = ready
                    createBudgetDocLauncher.launch(ready.file.name)
                }
            },
            onShareTextSummary = {
                val summaryText = viewModel.buildBudgetShareText()
                if (!summaryText.isNullOrBlank()) {
                    sharePlainText(context, "${currentTour.name} — Budget Report", summaryText, "Share Budget Summary")
                }
            },
            onDismiss = { showBudgetReportSheet = false }
        )
    }

    activeDocShareTarget?.let { target ->
        ShareDocumentSheet(
            target = target,
            exportState = docExportState,
            onGenerate = { format -> viewModel.generateDocumentExport(target, format) },
            onShareFile = { ready ->
                val intent = OfficeDocBuilder.buildShareIntent(
                    context = context,
                    files = ready.files,
                    mimeType = ready.format.mimeType,
                    subject = target.subject
                )
                context.startActivity(Intent.createChooser(intent, "Share ${target.displayTitle}"))
            },
            onSaveFile = { ready ->
                if (ready.pageCount > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    viewModel.saveDocumentFilesToDownloads(context, ready.files, ready.format)
                } else {
                    pendingDocSaveReady = ready
                    createSharedDocLauncher.launch(ready.file.name)
                }
            },
            onShareTextSummary = {
                val text = when (target) {
                    is DocShareTarget.Checklist -> viewModel.buildChecklistShareText(target.payload.type)
                    is DocShareTarget.Notes -> if (target.payload.notes.size == 1) {
                        viewModel.buildNoteShareText(target.payload.notes.first())
                    } else {
                        viewModel.buildAllNotesShareText()
                    }
                    is DocShareTarget.ExpensesLedger -> viewModel.buildExpensesLedgerShareText()
                }
                if (!text.isNullOrBlank()) {
                    sharePlainText(context, target.subject, text, "Share ${target.displayTitle}")
                }
            },
            onDismiss = {
                activeDocShareTarget = null
                viewModel.resetDocExportState()
            }
        )
    }
}

private fun openGoogleMapsUrl(context: Context, url: String?) {
    if (url.isNullOrBlank()) {
        Toast.makeText(context, "Add visiting places first to open a route.", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = Uri.parse(url)
    val nativeMapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(nativeMapsIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Google Maps or browser unavailable.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun shareRouteText(context: Context, tourName: String, text: String) {
    sharePlainText(context, "$tourName — Route Plan", text, "Share Route Plan")
}

private fun sharePlainText(context: Context, subject: String, text: String, chooserTitle: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
