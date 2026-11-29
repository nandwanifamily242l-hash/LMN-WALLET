package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity

private const val TAG = "TaskReminder"
const val REMINDER_CHANNEL_ID = "task_reminders_channel"
const val REMINDER_CHANNEL_NAME = "Task Reminders & Scheduled SMS"

object TaskReminderManager {

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = notificationManager.getNotificationChannel(REMINDER_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    REMINDER_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts for scheduled task reminders and text messages to assignees"
                    enableVibration(true)
                    setShowBadge(true)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleReminder(
        context: Context,
        taskId: String,
        taskTitle: String,
        area: String,
        timeMillis: Long,
        phoneNumbers: List<String>,
        message: String
    ) {
        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra("taskId", taskId)
            putExtra("taskTitle", taskTitle)
            putExtra("area", area)
            putStringArrayListExtra("phoneNumbers", ArrayList(phoneNumbers.filter { it.isNotBlank() }))
            putExtra("message", message)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            }
            Log.d(TAG, "Scheduled reminder for task $taskId at $timeMillis for ${phoneNumbers.size} numbers")
        } catch (e: SecurityException) {
            // If exact alarm permission is restricted on Android 12+, fall back to standard alarm
            alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            Log.w(TAG, "Exact alarm permission restricted, used set() instead: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for $taskId", e)
        }
    }

    fun cancelReminder(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TaskReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled reminder for task $taskId")
        }
    }
}

class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("taskId") ?: ""
        val taskTitle = intent.getStringExtra("taskTitle") ?: "Household Task"
        val area = intent.getStringExtra("area") ?: "Home"
        val phoneNumbers = intent.getStringArrayListExtra("phoneNumbers") ?: arrayListOf()
        val message = intent.getStringExtra("message") ?: "Reminder to complete: $taskTitle"

        Log.d(TAG, "Task reminder triggered for '$taskTitle' ($area), recipients: ${phoneNumbers.size}")
        TaskReminderManager.createNotificationChannel(context)

        // 1. PendingIntent to open app on notification click
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("openTaskId", taskId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            taskId.hashCode(),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 2. Action PendingIntent: Send SMS to all 1-4 phone numbers
        val validJoinedNumbers = phoneNumbers.filter { it.isNotBlank() }.joinToString(";")
        val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = if (validJoinedNumbers.isNotBlank()) Uri.parse("smsto:$validJoinedNumbers") else Uri.parse("smsto:")
            putExtra("sms_body", message)
            putExtra("exit_on_sent", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val smsPendingIntent = PendingIntent.getActivity(
            context,
            (taskId.hashCode() + 1),
            smsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val recipientSummary = if (phoneNumbers.isNotEmpty()) {
            "Send to ${phoneNumbers.size} recipient(s): ${phoneNumbers.joinToString(", ")}"
        } else {
            "Tap to send text message"
        }

        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("⏰ Reminder: $taskTitle")
            .setContentText("$area • $recipientSummary")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("📌 Task: $taskTitle in $area\n$recipientSummary\n\n💬 Message:\n$message")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_send,
                "📲 Send SMS Now",
                smsPendingIntent
            )
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(taskId.hashCode(), notification)
    }
}
