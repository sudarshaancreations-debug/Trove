package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.domain.FinancialEngine
import com.example.data.model.LifeCalendarEvent
import com.example.data.model.RecurringBill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object TroveNotificationHelper {

    private const val CHANNEL_ID = "trove_reminders"
    private const val CHANNEL_NAME = "Saveyo Plans & Budget Alerts"
    private const val CHANNEL_DESC = "Local reminders for upcoming life calendar plans, bills, and monthly spending thresholds."
    private const val WINDOW_LENGTH_MS = 15L * 60L * 1000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    /**
     * Schedules an inexact-window local reminder (requires zero exact-alarm permissions)
     * for an upcoming Life Calendar plan at 9:00 AM on its scheduled date.
     */
    fun scheduleCalendarReminder(
        context: Context,
        event: LifeCalendarEvent,
        currency: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val triggerAtMillis = computeCalendarTriggerMillis(event.dateIso) ?: return false
        val requestCode = (event.title + event.dateIso).hashCode() and 0x7FFFFFFF
        val costNote = if (event.estimatedCost > 0.0) {
            " · Est. ${FinancialEngine.formatCurrency(event.estimatedCost, currency)}"
        } else ""
        val locationNote = if (event.locationName.isNotBlank()) " at ${event.locationName}" else ""
        return scheduleInexactAlarm(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = triggerAtMillis,
            title = "Upcoming Saveyo Plan: ${event.title}",
            body = "Scheduled for ${event.dateIso}${if (event.timeSlot.isNotBlank()) " (${event.timeSlot})" else ""}$locationNote$costNote"
        )
    }

    /**
     * Schedules an inexact-window local reminder for the next occurrence of a monthly RecurringBill
     * at 9:00 AM on its due day of month.
     */
    fun scheduleRecurringBillReminder(
        context: Context,
        bill: RecurringBill,
        currency: String
    ): Boolean {
        if (!hasNotificationPermission(context) || !bill.active) return false
        val triggerAtMillis = computeNextBillDueMillis(bill.dueDayOfMonth)
        val requestCode = ("bill_" + bill.title + bill.dueDayOfMonth).hashCode() and 0x7FFFFFFF
        return scheduleInexactAlarm(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = triggerAtMillis,
            title = "Bill Due Today: ${bill.title}",
            body = "${FinancialEngine.formatCurrency(bill.amount, currency)} due on day ${bill.dueDayOfMonth}. Open Spending to log in 1 tap."
        )
    }

    private fun scheduleInexactAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        ensureChannel(context)
        val intent = Intent(context, TroveReminderReceiver::class.java).apply {
            putExtra(TroveReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(TroveReminderReceiver.EXTRA_TITLE, title)
            putExtra(TroveReminderReceiver.EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return runCatching {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                WINDOW_LENGTH_MS,
                pendingIntent
            )
            true
        }.getOrDefault(false)
    }

    private fun computeCalendarTriggerMillis(dateIso: String): Long? {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso.trim()) ?: return null
            val cal = Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val now = System.currentTimeMillis()
            if (cal.timeInMillis <= now) {
                // If already past 9 AM today, schedule 5 minutes from now only if it's today; skip past dates
                val todayCal = Calendar.getInstance()
                val sameDay = todayCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
                    todayCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
                if (sameDay) now + 5L * 60L * 1000L else null
            } else {
                cal.timeInMillis
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeNextBillDueMillis(dueDayOfMonth: Int): Long {
        val safeDay = dueDayOfMonth.coerceIn(1, 28)
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, safeDay)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.MONTH, 1)
        }
        return target.timeInMillis
    }
}
