package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.WealthDatabase
import com.example.data.WealthPreferences
import com.example.data.WealthRepository
import com.example.data.WidgetSummaryData
import com.example.notifications.NotificationScheduler
import com.example.util.ChallengeCalendar
import com.example.util.StreakStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WealthWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(appContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = buildRepository(appContext)
                val summary = repo.getWidgetSummaryOnce()
                val views = buildRemoteViews(appContext, newOptions, summary)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_PAY_DAY) {
            val dayNumber = intent.getIntExtra(EXTRA_DAY_NUMBER, -1)
            if (dayNumber !in 1..ChallengeCalendar.TOTAL_DAYS) return
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = buildRepository(appContext)
                    val newlyPaid = repo.markDayPaid(dayNumber, paid = true)
                    if (newlyPaid) {
                        NotificationScheduler.cancelActiveReminders(appContext)
                        NotificationScheduler.showPaidConfirmation(appContext, dayNumber)
                    }
                    val manager = AppWidgetManager.getInstance(appContext)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(appContext, WealthWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        updateWidgetsNow(appContext, manager, ids)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_PAY_DAY = "com.example.widget.ACTION_WIDGET_PAY_DAY"
        const val EXTRA_DAY_NUMBER = "extra_widget_day_number"

        private fun buildRepository(context: Context): WealthRepository {
            val db = WealthDatabase.getInstance(context)
            val prefs = WealthPreferences(context)
            return WealthRepository(db, prefs)
        }

        /**
         * Safely refreshes all placed home screen widgets immediately after any data change.
         * No-op if the user has not placed a widget.
         */
        fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, WealthWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgetsNow(appContext, manager, ids)
            }
        }

        private suspend fun updateWidgetsNow(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val repo = buildRepository(context)
            val summary = repo.getWidgetSummaryOnce()
            appWidgetIds.forEach { appWidgetId ->
                val options = manager.getAppWidgetOptions(appWidgetId)
                val views = buildRemoteViews(context, options, summary)
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            options: Bundle?,
            summary: WidgetSummaryData
        ): RemoteViews {
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) ?: 250
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110) ?: 110

            val isCompact = minWidthDp < 205 || minHeightDp < 64
            val isWideStrip = !isCompact && minHeightDp < 105

            val layoutRes = when {
                isCompact -> R.layout.widget_wealth_compact
                isWideStrip -> R.layout.widget_wealth_wide
                else -> R.layout.widget_wealth_full
            }

            val views = RemoteViews(context.packageName, layoutRes)

            // Root click always opens the app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                302700,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

            val streak = summary.streakState
            val isDoneToday = streak.status == StreakStatus.DONE_TODAY
            val targetDay = streak.targetDayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS)
            val formattedTotal = ChallengeCalendar.formatInr(summary.totalNetWealth)

            views.setTextViewText(R.id.widget_total_text, formattedTotal)

            // Scale typography smoothly to match Samsung One UI resize dimensions
            when {
                isCompact -> {
                    val widthFactor = ((minWidthDp - 110) / 95f).coerceIn(0f, 1f)
                    views.setTextViewTextSize(
                        R.id.widget_total_text,
                        TypedValue.COMPLEX_UNIT_SP,
                        15f + 3f * widthFactor
                    )
                    views.setTextViewTextSize(
                        R.id.widget_streak_text,
                        TypedValue.COMPLEX_UNIT_SP,
                        10.5f + 1.5f * widthFactor
                    )
                    views.setTextViewText(R.id.widget_streak_text, "${streak.currentStreak}d streak")

                    val btnText = if (isDoneToday) {
                        "Paid ✓"
                    } else if (minWidthDp < 155) {
                        "₹$targetDay"
                    } else {
                        "Pay ₹$targetDay"
                    }
                    views.setTextViewText(R.id.widget_pay_button, btnText)
                    views.setTextViewTextSize(
                        R.id.widget_pay_button,
                        TypedValue.COMPLEX_UNIT_SP,
                        11f + 1.5f * widthFactor
                    )
                }

                isWideStrip -> {
                    val widthFactor = ((minWidthDp - 205) / 140f).coerceIn(0f, 1f)
                    views.setTextViewTextSize(
                        R.id.widget_total_text,
                        TypedValue.COMPLEX_UNIT_SP,
                        19f + 5f * widthFactor
                    )
                    views.setTextViewText(R.id.widget_streak_text, "${streak.currentStreak}d")
                    views.setProgressBar(
                        R.id.widget_progress_bar,
                        ChallengeCalendar.TOTAL_DAYS,
                        summary.daysCompleted.coerceIn(0, ChallengeCalendar.TOTAL_DAYS),
                        false
                    )
                    views.setTextViewText(
                        R.id.widget_pay_button,
                        if (isDoneToday) "Paid ✓" else "Pay ₹$targetDay"
                    )
                    views.setTextViewTextSize(
                        R.id.widget_pay_button,
                        TypedValue.COMPLEX_UNIT_SP,
                        12f + 1.5f * widthFactor
                    )
                }

                else -> {
                    val widthFactor = ((minWidthDp - 205) / 160f).coerceIn(0f, 1f)
                    val heightFactor = ((minHeightDp - 105) / 100f).coerceIn(0f, 1f)
                    val scale = (widthFactor * 0.55f + heightFactor * 0.45f).coerceIn(0f, 1f)

                    views.setTextViewTextSize(
                        R.id.widget_total_text,
                        TypedValue.COMPLEX_UNIT_SP,
                        24f + 9f * scale
                    )
                    views.setTextViewTextSize(
                        R.id.widget_title_text,
                        TypedValue.COMPLEX_UNIT_SP,
                        12f + 2f * scale
                    )
                    views.setTextViewText(
                        R.id.widget_streak_text,
                        "${streak.currentStreak}d streak"
                    )
                    views.setProgressBar(
                        R.id.widget_progress_bar,
                        ChallengeCalendar.TOTAL_DAYS,
                        summary.daysCompleted.coerceIn(0, ChallengeCalendar.TOTAL_DAYS),
                        false
                    )
                    views.setTextViewText(
                        R.id.widget_days_text,
                        "${summary.daysCompleted} / ${ChallengeCalendar.TOTAL_DAYS}"
                    )
                    views.setTextViewText(
                        R.id.widget_pay_button,
                        if (isDoneToday) "Paid Today ✓" else "Pay ₹$targetDay"
                    )
                    views.setTextViewTextSize(
                        R.id.widget_pay_button,
                        TypedValue.COMPLEX_UNIT_SP,
                        13f + 2f * scale
                    )
                }
            }

            // Button appearance & action
            if (isDoneToday) {
                views.setInt(R.id.widget_pay_button, "setBackgroundResource", R.drawable.widget_btn_done)
                views.setTextColor(
                    R.id.widget_pay_button,
                    ContextCompat.getColor(context, R.color.widget_success)
                )
                views.setOnClickPendingIntent(R.id.widget_pay_button, openAppPi)
            } else {
                views.setInt(R.id.widget_pay_button, "setBackgroundResource", R.drawable.widget_btn_blue)
                views.setTextColor(R.id.widget_pay_button, Color.WHITE)
                val payIntent = Intent(context, WealthWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_PAY_DAY
                    putExtra(EXTRA_DAY_NUMBER, targetDay)
                }
                val payPi = PendingIntent.getBroadcast(
                    context,
                    302701 + targetDay,
                    payIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_pay_button, payPi)
            }

            return views
        }
    }
}
