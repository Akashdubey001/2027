package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.Color
import com.example.data.ThemeMode
import com.example.notifications.NotificationScheduler
import com.example.ui.WealthUiEvent
import com.example.ui.WealthViewModel
import com.example.ui.components.FloatingBubbleNavBar
import com.example.ui.components.NotificationControlsDialog
import com.example.ui.components.WealthTab
import com.example.ui.screens.GoalsMfScreen
import com.example.ui.screens.Grid365Screen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.theme.WealthChallengeTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationScheduler.createChannel(this)

        setContent {
            val viewModel: WealthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (uiState.snapshot.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            WealthChallengeTheme(darkTheme = darkTheme) {
                WealthChallengeRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun WealthChallengeRoot(viewModel: WealthViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { WealthTab.entries.size })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationScheduler.hasNotificationPermission(context))
    }
    var isIgnoringBattery by remember {
        mutableStateOf(NotificationScheduler.isIgnoringBatteryOptimizations(context))
    }
    // Triggers smooth counting & entrance animations on every app open / foreground return
    var openAnimationKey by remember { mutableIntStateOf(1) }

    DisposableEffect(lifecycleOwner, uiState.snapshot.settings) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    openAnimationKey += 1
                }
                Lifecycle.Event.ON_RESUME -> {
                    hasNotificationPermission = NotificationScheduler.hasNotificationPermission(context)
                    isIgnoringBattery = NotificationScheduler.isIgnoringBatteryOptimizations(context)
                    NotificationScheduler.scheduleAll(context, uiState.snapshot.settings)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is WealthUiEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is WealthUiEvent.UndoablePaid -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "UNDO",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDay(event.dayNumber)
                    }
                }
            }
        }
    }

    val pdfCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportPdfReportToUri(uri)
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonToUri(uri)
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importJsonFromUri(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = NotificationScheduler.hasNotificationPermission(context)
        if (granted) {
            viewModel.setNotificationsEnabled(true)
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Enable notifications in Android Settings to get daily reminders.")
            }
        }
    }

    val requestToggleNotifications: (Boolean) -> Unit = { enabled ->
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationScheduler.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (enabled && !NotificationScheduler.hasNotificationPermission(context)) {
            NotificationScheduler.openSystemNotificationSettings(context)
        } else {
            viewModel.setNotificationsEnabled(enabled)
        }
    }

    val triggerTestMorning: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationScheduler.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.sendTestMorningNotification()
        }
    }

    val triggerTestEvening: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationScheduler.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.sendTestEveningNotification()
        }
    }

    val launchPdfDownload: () -> Unit = {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        pdfCreateLauncher.launch("Wealth_Report_$dateStamp.pdf")
    }

    val launchJsonExport: () -> Unit = {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        jsonExportLauncher.launch("Wealth_Backup_$dateStamp.json")
    }

    val notificationsActive = uiState.snapshot.settings.notificationsEnabled && hasNotificationPermission

    // Fluid OriginOS-inspired spring fling behavior for smooth water-like page transitions
    val liquidFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 320f
        )
    )

    val navigateToTab: (Int) -> Unit = { index ->
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = index,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 320f
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            flingBehavior = liquidFlingBehavior,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val absOffset = abs(pageOffset).coerceIn(0f, 1f)

            // Soft OriginOS liquid-water elastic depth/parallax transition between tabs
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - 0.045f * absOffset
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.20f * absOffset
                        translationX = pageOffset * -size.width * 0.06f
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (pageOffset >= 0f) 1f else 0f,
                            pivotFractionY = 0.5f
                        )
                    }
            ) {
                when (page) {
                    0 -> HomeScreen(
                        uiState = uiState,
                        openAnimationKey = openAnimationKey,
                        notificationsActive = notificationsActive,
                        onOpenNotifications = { showNotificationsDialog = true },
                        onQuickMarkDay = viewModel::markDayPaidQuick,
                        onOpenGrid = { navigateToTab(1) },
                        onCycleTheme = viewModel::setThemeMode,
                        onDownloadPdf = launchPdfDownload,
                        onExportJson = launchJsonExport,
                        onRestoreJson = { jsonImportLauncher.launch(arrayOf("application/json", "text/*")) },
                        onResetAll = viewModel::resetAllData
                    )

                    1 -> Grid365Screen(
                        uiState = uiState,
                        notificationsActive = notificationsActive,
                        onOpenNotifications = { showNotificationsDialog = true },
                        onMarkDayPaid = viewModel::markDayPaidQuick,
                        onUndoDay = viewModel::undoDay,
                        onShowLockedMessage = viewModel::showLockedDayMessage,
                        onSelectFilter = viewModel::setGridFilter,
                        onSelectMonth = viewModel::setSelectedMonth,
                        onDownloadPdf = launchPdfDownload
                    )

                    2 -> GoalsMfScreen(
                        uiState = uiState,
                        notificationsActive = notificationsActive,
                        onOpenNotifications = { showNotificationsDialog = true },
                        onAddMfEntry = viewModel::addMutualFundSip,
                        onDeleteMfEntry = viewModel::deleteMutualFundEntry,
                        onAddGoal = viewModel::addSavingsGoal,
                        onDeleteGoal = viewModel::deleteGoal,
                        onAddGoalContribution = viewModel::addGoalContribution,
                        onDeleteGoalContribution = viewModel::deleteGoalContribution
                    )

                    3 -> PlannerScreen(
                        uiState = uiState,
                        notificationsActive = notificationsActive,
                        onOpenNotifications = { showNotificationsDialog = true },
                        onUpdateIncome = viewModel::setMonthlyIncome,
                        onUpdateProjection = viewModel::setProjectionParams
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, bottom = 86.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(12.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = Color(0xFF60A5FA)
            )
        }

        FloatingBubbleNavBar(
            selectedIndex = pagerState.currentPage,
            pagerPosition = pagerState.currentPage + pagerState.currentPageOffsetFraction,
            onSelectTab = navigateToTab,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showNotificationsDialog) {
        NotificationControlsDialog(
            settings = uiState.snapshot.settings,
            hasSystemPermission = hasNotificationPermission,
            isIgnoringBatteryOptimizations = isIgnoringBattery,
            onDismiss = { showNotificationsDialog = false },
            onToggleEnabled = requestToggleNotifications,
            onSetMorningTime = viewModel::setMorningReminderTime,
            onSetEveningTime = viewModel::setEveningReminderTime,
            onTestMorning = triggerTestMorning,
            onTestEvening = triggerTestEvening,
            onOpenSystemSettings = { NotificationScheduler.openSystemNotificationSettings(context) },
            onOpenBatterySettings = { NotificationScheduler.openAppBatterySettings(context) }
        )
    }
}
