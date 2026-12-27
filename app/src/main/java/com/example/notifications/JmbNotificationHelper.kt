package com.example.notifications

import android.Manifest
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
import com.example.MainActivity
import com.example.R
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationPriority
import com.example.data.model.SmartNotification

object JmbNotificationHelper {
    const val CHANNEL_ATTENDANCE_URGENT = "jmb_attendance_urgent"
    const val CHANNEL_ATTENDANCE_REMINDERS = "jmb_attendance_reminders"
    const val CHANNEL_ABSENTEES = "jmb_absentees"
    const val CHANNEL_FEES = "jmb_fees"
    const val CHANNEL_ADMIN_NOTICES = "jmb_admin_notices"

    const val EXTRA_NAV_ROUTE = "jmb_nav_route"
    const val EXTRA_CLASS_ID = "jmb_class_id"
    const val EXTRA_DATE_ISO = "jmb_date_iso"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_ATTENDANCE_URGENT,
                "Urgent Attendance Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical alerts when attendance is not marked past deadline"
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_ATTENDANCE_REMINDERS,
                "Attendance Deadline Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled reminders before and at attendance deadlines"
            },
            NotificationChannel(
                CHANNEL_ABSENTEES,
                "Yesterday's Absentees & Inquiries",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Next-day absentee follow-up lists and inquiry reminders"
            },
            NotificationChannel(
                CHANNEL_FEES,
                "Fee Due & Payment Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Upcoming and overdue fee balance reminders"
            },
            NotificationChannel(
                CHANNEL_ADMIN_NOTICES,
                "Administrative Notices",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Official Jamiah Muhammadia Badaria notices"
            },
        )
        channels.forEach { mgr.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun channelForCategory(category: NotificationCategory, priority: NotificationPriority): String = when {
        priority == NotificationPriority.URGENT || category == NotificationCategory.ATTENDANCE_NOT_MARKED ->
            CHANNEL_ATTENDANCE_URGENT
        category == NotificationCategory.ATTENDANCE_DEADLINE_REMINDER -> CHANNEL_ATTENDANCE_REMINDERS
        category == NotificationCategory.YESTERDAY_ABSENT || category == NotificationCategory.PENDING_ABSENCE_INQUIRY ->
            CHANNEL_ABSENTEES
        category == NotificationCategory.UNPAID_FEE || category == NotificationCategory.FEE_DUE_REMINDER ->
            CHANNEL_FEES
        else -> CHANNEL_ADMIN_NOTICES
    }

    fun showLocalNotification(context: Context, notif: SmartNotification): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        val channelId = channelForCategory(notif.categoryEnum, notif.priorityEnum)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_ROUTE, notif.deepLinkRoute.ifBlank { "notifications" })
            putExtra(EXTRA_CLASS_ID, notif.classId)
            putExtra(EXTRA_DATE_ISO, notif.dateIso)
        }
        val requestCode = (notif.dedupeKey.ifBlank { notif.title }).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priorityCompat = when (notif.priorityEnum) {
            NotificationPriority.URGENT -> NotificationCompat.PRIORITY_MAX
            NotificationPriority.HIGH -> NotificationCompat.PRIORITY_HIGH
            NotificationPriority.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationPriority.LOW -> NotificationCompat.PRIORITY_LOW
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(notif.title)
            .setContentText(notif.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notif.body))
            .setPriority(priorityCompat)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        return try {
            NotificationManagerCompat.from(context).notify(requestCode, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
