package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeMode
import com.example.notifications.NotificationScheduler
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

    // Re-sync permission state & reschedule alarms cleanly on every resume (Android 7–17)
    DisposableEffect(lifecycleOwner, uiState.snapshot.settings) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = NotificationScheduler.hasNotificationPermission(context)
                NotificationScheduler.scheduleAll(context, uiState.snapshot.settings)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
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
        pdfCreateLauncher.launch("2027_Wealth_Report_$dateStamp.pdf")
    }

    val launchJsonExport: () -> Unit = {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        jsonExportLauncher.launch("2027_Wealth_Backup_$dateStamp.json")
    }

    val notificationsActive = uiState.snapshot.settings.notificationsEnabled && hasNotificationPermission

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> HomeScreen(
                    uiState = uiState,
                    notificationsActive = notificationsActive,
                    onOpenNotifications = { showNotificationsDialog = true },
                    onQuickMarkDay = viewModel::markDayPaidQuick,
                    onOpenGrid = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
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
                    onToggleDay = viewModel::toggleDay,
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
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        }

        FloatingBubbleNavBar(
            selectedIndex = pagerState.currentPage,
            onSelectTab = { index ->
                coroutineScope.launch { pagerState.animateScrollToPage(index) }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showNotificationsDialog) {
        NotificationControlsDialog(
            settings = uiState.snapshot.settings,
            hasSystemPermission = hasNotificationPermission,
            onDismiss = { showNotificationsDialog = false },
            onToggleEnabled = requestToggleNotifications,
            onSetEveningTime = viewModel::setEveningReminderTime,
            onTestMorning = triggerTestMorning,
            onTestEvening = triggerTestEvening,
            onOpenSystemSettings = { NotificationScheduler.openSystemNotificationSettings(context) }
        )
    }
}
