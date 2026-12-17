package com.example.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TroveReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 4100)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Saveyo Reminder" }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty().ifBlank {
            "Check your upcoming Saveyo plan or recurring bill."
        }
        TroveNotificationHelper.postNotification(
            context = context,
            notificationId = notificationId,
            title = title,
            body = body
        )
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
    }
}
