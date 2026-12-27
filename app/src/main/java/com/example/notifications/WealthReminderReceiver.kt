package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WealthDatabase
import com.example.data.WealthPreferences
import com.example.data.WealthRepository
import com.example.util.ChallengeCalendar
import com.example.util.StreakStatus
import com.example.widget.WealthWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WealthReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = WealthPreferences(appContext)
                val db = WealthDatabase.getInstance(appContext)
                val repo = WealthRepository(db, prefs)

                if (action == NotificationScheduler.ACTION_MARK_PAID_FROM_NOTIF) {
                    val dayNumber = intent.getIntExtra(NotificationScheduler.EXTRA_DAY_NUMBER, -1)
                    if (dayNumber in 1..ChallengeCalendar.TOTAL_DAYS) {
                        val newlyPaid = repo.markDayPaid(dayNumber, paid = true)
                        NotificationScheduler.cancelActiveReminders(appContext)
                        if (newlyPaid) {
                            NotificationScheduler.showPaidConfirmation(appContext, dayNumber)
                        }
                        WealthWidgetProvider.refreshAllWidgets(appContext)
                    }
                    return@launch
                }

                val settings = prefs.getSettingsOnce()
                if (!settings.notificationsEnabled) return@launch

                val streakState = repo.getStreakStateOnce()
                val isMissed = streakState.status == StreakStatus.MISSED
                val targetDay = streakState.targetDayNumber

                when (action) {
                    NotificationScheduler.ACTION_MORNING -> {
                        if (streakState.status != StreakStatus.DONE_TODAY) {
                            NotificationScheduler.showMorningNotification(
                                context = appContext,
                                dayNumber = targetDay,
                                isMissed = isMissed
                            )
                        }
                        NotificationScheduler.scheduleNextSingle(
                            appContext,
                            NotificationScheduler.ACTION_MORNING,
                            settings.morningHour,
                            settings.morningMinute
                        )
                    }

                    NotificationScheduler.ACTION_EVENING -> {
                        if (streakState.status != StreakStatus.DONE_TODAY) {
                            NotificationScheduler.showEveningStreakAlert(
                                context = appContext,
                                dayNumber = targetDay,
                                isMissed = isMissed
                            )
                        }
                        NotificationScheduler.scheduleNextSingle(
                            appContext,
                            NotificationScheduler.ACTION_EVENING,
                            settings.eveningHour,
                            settings.eveningMinute
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
