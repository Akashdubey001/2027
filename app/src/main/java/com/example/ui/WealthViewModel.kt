package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ThemeMode
import com.example.data.UserSettings
import com.example.data.WealthDatabase
import com.example.data.WealthPreferences
import com.example.data.WealthRepository
import com.example.data.WealthSnapshot
import com.example.notifications.NotificationScheduler
import com.example.util.ChallengeCalendar
import com.example.util.StreakState
import com.example.util.StreakStatus
import com.example.util.WealthReportPdfGenerator
import com.example.widget.WealthWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GridFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    PAID("Paid")
}

sealed interface WealthUiEvent {
    data class Message(val text: String) : WealthUiEvent
    data class UndoablePaid(val dayNumber: Int, val text: String) : WealthUiEvent
}

data class WealthUiState(
    val isLoading: Boolean = true,
    val snapshot: WealthSnapshot = WealthSnapshot(
        days = emptyList(),
        paidDaysSet = emptySet(),
        mutualFundEntries = emptyList(),
        goalsWithContributions = emptyList(),
        settings = UserSettings()
    ),
    val paidAtMap: Map<Int, Long?> = emptyMap(),
    val todayDay: Int = ChallengeCalendar.getTodayChallengeDay(),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val streakState: StreakState = StreakState(),
    val gridFilter: GridFilter = GridFilter.ALL,
    val selectedMonthIndex: Int? = null, // null = All Months
    val isGeneratingPdf: Boolean = false
)

class WealthViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = WealthDatabase.getInstance(appContext)
    private val preferences = WealthPreferences(appContext)
    private val repository = WealthRepository(database, preferences)

    private val _gridFilter = MutableStateFlow(GridFilter.ALL)
    private val _selectedMonthIndex = MutableStateFlow<Int?>(null)
    private val _isGeneratingPdf = MutableStateFlow(false)

    private val _events = MutableSharedFlow<WealthUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<WealthUiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<WealthUiState> = combine(
        repository.wealthSnapshotFlow,
        _gridFilter,
        _selectedMonthIndex,
        _isGeneratingPdf
    ) { snapshot, filter, monthIdx, isPdf ->
        val today = ChallengeCalendar.getTodayChallengeDay()
        val paidAtMap = snapshot.days
            .filter { it.isPaid }
            .associate { it.dayNumber to it.paidAtMillis }
        val streakState = ChallengeCalendar.buildStreakState(
            paidDays = snapshot.paidDaysSet,
            streakCount = snapshot.settings.streakCount,
            bestStreak = snapshot.settings.bestStreak,
            lastStreakDateEpoch = snapshot.settings.lastStreakDateEpoch,
            lastCompletedChallengeDay = snapshot.settings.lastCompletedChallengeDay
        )
        WealthUiState(
            isLoading = false,
            snapshot = snapshot,
            paidAtMap = paidAtMap,
            todayDay = today,
            currentStreak = streakState.currentStreak,
            bestStreak = streakState.bestStreak,
            streakState = streakState,
            gridFilter = filter,
            selectedMonthIndex = monthIdx,
            isGeneratingPdf = isPdf
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WealthUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val settings = repository.getSettingsOnce()
            NotificationScheduler.scheduleAll(appContext, settings)
        }
    }

    fun setGridFilter(filter: GridFilter) {
        _gridFilter.value = filter
    }

    fun setSelectedMonth(index: Int?) {
        _selectedMonthIndex.value = index
    }

    fun markDayPaidQuick(dayNumber: Int) {
        viewModelScope.launch {
            val validDay = dayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS)
            val newlyPaid = repository.markDayPaid(validDay, paid = true)
            if (newlyPaid) {
                NotificationScheduler.cancelActiveReminders(appContext)
                WealthWidgetProvider.refreshAllWidgets(appContext)
                _events.emit(
                    WealthUiEvent.UndoablePaid(
                        dayNumber = validDay,
                        text = "Day $validDay paid (+₹$validDay) · 60 min undo"
                    )
                )
            } else {
                _events.emit(WealthUiEvent.Message("Day $validDay is already marked paid"))
            }
        }
    }

    fun undoDay(dayNumber: Int) {
        viewModelScope.launch {
            val validDay = dayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS)
            val result = repository.undoDayPayment(validDay)
            result.fold(
                onSuccess = {
                    WealthWidgetProvider.refreshAllWidgets(appContext)
                    _events.emit(WealthUiEvent.Message("Day $validDay undone"))
                },
                onFailure = {
                    _events.emit(
                        WealthUiEvent.Message(
                            it.message ?: "Day $validDay is permanently locked"
                        )
                    )
                }
            )
        }
    }

    fun showLockedDayMessage(dayNumber: Int) {
        viewModelScope.launch {
            _events.emit(WealthUiEvent.Message("Day $dayNumber is permanently locked"))
        }
    }

    fun addMutualFundSip(amount: Double, label: String) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                _events.emit(WealthUiEvent.Message("Enter a valid amount greater than ₹0"))
                return@launch
            }
            repository.addMutualFundEntry(amount, label)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("Added ${ChallengeCalendar.formatInr(amount)} to Mutual Fund"))
        }
    }

    fun deleteMutualFundEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteMutualFundEntry(id)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("Mutual fund entry deleted"))
        }
    }

    fun addSavingsGoal(name: String, targetAmount: Double, colorKey: String, iconKey: String) {
        viewModelScope.launch {
            if (name.isBlank() || targetAmount <= 0.0) {
                _events.emit(WealthUiEvent.Message("Please enter a valid goal name and target amount"))
                return@launch
            }
            repository.addSavingsGoal(name, targetAmount, colorKey, iconKey)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("Goal \"$name\" created"))
        }
    }

    fun deleteGoal(goalId: Long, goalName: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("Removed \"$goalName\""))
        }
    }

    fun addGoalContribution(goalId: Long, amount: Double, note: String = "") {
        viewModelScope.launch {
            if (amount <= 0.0) {
                _events.emit(WealthUiEvent.Message("Enter a valid contribution amount"))
                return@launch
            }
            repository.addGoalContribution(goalId, amount, note)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("Added ${ChallengeCalendar.formatInr(amount)} to goal"))
        }
    }

    fun deleteGoalContribution(id: Long) {
        viewModelScope.launch {
            repository.deleteGoalContribution(id)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("Contribution removed"))
        }
    }

    fun setMonthlyIncome(income: Double) {
        viewModelScope.launch {
            repository.setMonthlyIncome(income)
        }
    }

    fun setProjectionParams(days: Int, annualRate: Double) {
        viewModelScope.launch {
            repository.setProjectionParams(days, annualRate)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
            val updated = repository.getSettingsOnce()
            NotificationScheduler.scheduleAll(appContext, updated)
            _events.emit(
                WealthUiEvent.Message(
                    if (enabled) "Daily reminders on (${
                        ChallengeCalendar.formatTime12Hour(updated.morningHour, updated.morningMinute)
                    } & ${
                        ChallengeCalendar.formatTime12Hour(updated.eveningHour, updated.eveningMinute)
                    })" else "Daily reminders paused"
                )
            )
        }
    }

    fun setMorningReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setMorningTime(hour, minute)
            val updated = repository.getSettingsOnce()
            NotificationScheduler.scheduleAll(appContext, updated)
            _events.emit(
                WealthUiEvent.Message(
                    "Morning reminder set to ${
                        ChallengeCalendar.formatTime12Hour(updated.morningHour, updated.morningMinute)
                    }"
                )
            )
        }
    }

    fun setEveningReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setEveningTime(hour, minute)
            val updated = repository.getSettingsOnce()
            NotificationScheduler.scheduleAll(appContext, updated)
            _events.emit(
                WealthUiEvent.Message(
                    "Evening streak alert set to ${
                        ChallengeCalendar.formatTime12Hour(updated.eveningHour, updated.eveningMinute)
                    }"
                )
            )
        }
    }

    fun sendTestMorningNotification() {
        val state = uiState.value.streakState
        val isMissed = state.status == StreakStatus.MISSED
        val sent = NotificationScheduler.showMorningNotification(
            context = appContext,
            dayNumber = state.targetDayNumber,
            isMissed = isMissed
        )
        viewModelScope.launch {
            _events.emit(
                WealthUiEvent.Message(
                    if (sent) "Test morning alert sent (₹${state.targetDayNumber})"
                    else "Enable notification permission first"
                )
            )
        }
    }

    fun sendTestEveningNotification() {
        val state = uiState.value.streakState
        val isMissed = state.status == StreakStatus.MISSED
        val isDone = state.status == StreakStatus.DONE_TODAY
        viewModelScope.launch {
            if (isDone) {
                _events.emit(WealthUiEvent.Message("Today is done — evening alert stays silent. Sending preview."))
            }
            val sent = NotificationScheduler.showEveningStreakAlert(
                context = appContext,
                dayNumber = state.targetDayNumber,
                isMissed = isMissed
            )
            if (!sent) {
                _events.emit(WealthUiEvent.Message("Enable notification permission first"))
            } else if (!isDone) {
                _events.emit(WealthUiEvent.Message("Test evening alert sent (₹${state.targetDayNumber})"))
            }
        }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
            }
            result.fold(
                onSuccess = { _events.emit(WealthUiEvent.Message("JSON backup saved successfully")) },
                onFailure = { _events.emit(WealthUiEvent.Message("Backup failed: ${it.localizedMessage ?: "error"}")) }
            )
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Unable to read selected file")
                    repository.restoreBackupJson(raw).getOrThrow()
                }
            }
            result.fold(
                onSuccess = { summary ->
                    WealthWidgetProvider.refreshAllWidgets(appContext)
                    _events.emit(WealthUiEvent.Message(summary))
                },
                onFailure = { _events.emit(WealthUiEvent.Message("Restore failed: ${it.localizedMessage ?: "invalid JSON"}")) }
            )
        }
    }

    fun exportPdfReportToUri(uri: Uri) {
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            val snapshotCopy = uiState.value.snapshot
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        WealthReportPdfGenerator.writeReportPdf(snapshotCopy, out)
                    } ?: error("Unable to open PDF destination")
                }
            }
            _isGeneratingPdf.value = false
            result.fold(
                onSuccess = { _events.emit(WealthUiEvent.Message("PDF financial report downloaded!")) },
                onFailure = { _events.emit(WealthUiEvent.Message("PDF export failed: ${it.localizedMessage ?: "error"}")) }
            )
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            val updated = repository.getSettingsOnce()
            NotificationScheduler.scheduleAll(appContext, updated)
            WealthWidgetProvider.refreshAllWidgets(appContext)
            _events.emit(WealthUiEvent.Message("All challenge data reset to default"))
        }
    }
}
