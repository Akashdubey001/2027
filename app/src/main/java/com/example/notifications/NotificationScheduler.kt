package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.UserSettings
import com.example.util.ChallengeCalendar
import java.util.Calendar

object NotificationScheduler {
    const val CHANNEL_ID = "wealth_daily_reminders_v2"
    const val ACTION_MORNING = "com.example.ACTION_MORNING_REMINDER"
    const val ACTION_EVENING = "com.example.ACTION_EVENING_REMINDER"
    const val ACTION_MARK_PAID_FROM_NOTIF = "com.example.ACTION_MARK_PAID_FROM_NOTIF"
    const val EXTRA_DAY_NUMBER = "extra_day_number"

    private const val REQUEST_MORNING = 202701
    private const val REQUEST_EVENING = 202702
    private const val REQUEST_PAY_MORNING = 202711
    private const val REQUEST_PAY_EVENING = 202712
    private const val NOTIF_ID_MORNING = 9001
    private const val NOTIF_ID_EVENING = 9002
    private const val NOTIF_ID_CONFIRM = 9003
    private const val BRAND_BLUE_ARGB = 0xFF1877F2.toInt()

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily Streak Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily morning challenge amount and evening unpaid streak alerts"
                    enableVibration(true)
                    lightColor = BRAND_BLUE_ARGB
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Checks both runtime POST_NOTIFICATIONS (Android 13–17+) and system-level
     * notification toggle (Android 7–17+) so settings stay accurate on every version.
     */
    fun hasNotificationPermission(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Checks whether Android / Samsung One UI battery optimization is ignoring this app
     * so daily reminders stay punctual.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Play-Policy compliant helper: opens App Info settings where the user can choose
     * Battery -> Unrestricted on Samsung One UI.
     */
    fun openAppBatterySettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun scheduleAll(context: Context, settings: UserSettings) {
        createChannel(context)
        if (!settings.notificationsEnabled) {
            cancelAll(context)
            return
        }
        scheduleDailyAlarm(
            context = context,
            action = ACTION_MORNING,
            requestCode = REQUEST_MORNING,
            hour = settings.morningHour,
            minute = settings.morningMinute
        )
        scheduleDailyAlarm(
            context = context,
            action = ACTION_EVENING,
            requestCode = REQUEST_EVENING,
            hour = settings.eveningHour,
            minute = settings.eveningMinute
        )
    }

    fun scheduleNextSingle(context: Context, action: String, hour: Int, minute: Int) {
        val requestCode = if (action == ACTION_MORNING) REQUEST_MORNING else REQUEST_EVENING
        scheduleDailyAlarm(context, action, requestCode, hour, minute)
    }

    private fun scheduleDailyAlarm(
        context: Context,
        action: String,
        requestCode: Int,
        hour: Int,
        minute: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WealthReminderReceiver::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, flags)

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Works reliably on API 24 through API 37 without requiring restricted exact-alarm permission
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerCal.timeInMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerCal.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        listOf(ACTION_MORNING to REQUEST_MORNING, ACTION_EVENING to REQUEST_EVENING).forEach { (action, code) ->
            val intent = Intent(context, WealthReminderReceiver::class.java).apply {
                this.action = action
            }
            val pi = PendingIntent.getBroadcast(context, code, intent, flags)
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun cancelActiveReminders(context: Context) {
        val nm = NotificationManagerCompat.from(context)
        nm.cancel(NOTIF_ID_MORNING)
        nm.cancel(NOTIF_ID_EVENING)
    }

    fun showPaidConfirmation(context: Context, dayNumber: Int) {
        createChannel(context)
        if (!hasNotificationPermission(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            102,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wealth)
            .setColor(BRAND_BLUE_ARGB)
            .setContentTitle("Day $dayNumber paid • ₹$dayNumber")
            .setContentText("Saved. Undo in app within 60 min.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_CONFIRM, notification)
        } catch (_: SecurityException) {
            // Ignored safely if user revoked permission mid-flight
        }
    }

    private fun buildPayActionPendingIntent(
        context: Context,
        requestCode: Int,
        dayNumber: Int
    ): PendingIntent {
        val payIntent = Intent(context, WealthReminderReceiver::class.java).apply {
            action = ACTION_MARK_PAID_FROM_NOTIF
            putExtra(EXTRA_DAY_NUMBER, dayNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            payIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showMorningNotification(
        context: Context,
        dayNumber: Int = ChallengeCalendar.getTodayChallengeDay(),
        isMissed: Boolean = false
    ): Boolean {
        createChannel(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (isMissed) "Streak Missed" else "Day $dayNumber • ₹$dayNumber"
        val body = if (isMissed) {
            "Pay ₹$dayNumber to restore your streak."
        } else {
            "Pay ₹$dayNumber to keep your streak."
        }
        val payPi = buildPayActionPendingIntent(context, REQUEST_PAY_MORNING, dayNumber)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wealth)
            .setColor(BRAND_BLUE_ARGB)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_stat_wealth, "Pay ₹$dayNumber", payPi)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_MORNING, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showEveningStreakAlert(
        context: Context,
        dayNumber: Int = ChallengeCalendar.getTodayChallengeDay(),
        isMissed: Boolean = false
    ): Boolean {
        createChannel(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (isMissed) "Streak Pending" else "Streak Alert • ₹$dayNumber"
        val body = if (isMissed) {
            "Pay ₹$dayNumber to save your streak."
        } else {
            "Pay ₹$dayNumber before midnight."
        }
        val payPi = buildPayActionPendingIntent(context, REQUEST_PAY_EVENING, dayNumber)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wealth)
            .setColor(BRAND_BLUE_ARGB)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_stat_wealth, "Pay ₹$dayNumber", payPi)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_EVENING, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
