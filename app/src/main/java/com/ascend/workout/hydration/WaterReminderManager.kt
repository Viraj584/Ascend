package com.ascend.workout.hydration

import android.Manifest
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
import com.ascend.workout.MainActivity
import com.ascend.workout.R
import com.ascend.workout.data.preferences.UserPreferences
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WaterCalculator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class WaterReminderManager(
    private val context: Context,
    private val preferences: UserPreferences
) {
    init {
        createNotificationChannel()
    }

    fun syncSchedule(nowMillis: Long = System.currentTimeMillis()): Long? {
        val settings = preferences.settings.value
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val pendingIntent = reminderPendingIntent()

        if (!settings.waterReminderEnabled) {
            alarmManager.cancel(pendingIntent)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return null
        }

        val nextTriggerMs = WaterCalculator.nextReminderTriggerMillis(
            nowMillis = nowMillis,
            startHour = settings.waterReminderStartHour,
            endHour = settings.waterReminderEndHour,
            intervalMinutes = settings.waterReminderIntervalMinutes
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTriggerMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTriggerMs,
                    pendingIntent
                )
            }
        }
        return nextTriggerMs
    }

    fun getNextReminderLabel(nowMillis: Long = System.currentTimeMillis()): String? {
        val settings = preferences.settings.value
        if (!settings.waterReminderEnabled) return null
        val triggerMs = WaterCalculator.nextReminderTriggerMillis(
            nowMillis = nowMillis,
            startHour = settings.waterReminderStartHour,
            endHour = settings.waterReminderEndHour,
            intervalMinutes = settings.waterReminderIntervalMinutes
        )
        val formatted = Instant.ofEpochMilli(triggerMs)
            .atZone(ZoneId.systemDefault())
            .format(TIME_FORMATTER)
        return formatted
    }

    fun onAlarmTriggered() {
        val settings = preferences.settings.value
        if (!settings.waterReminderEnabled) {
            syncSchedule()
            return
        }
        postReminderNotification()
        syncSchedule(System.currentTimeMillis() + 60_000L)
    }

    fun dismissNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun postReminderNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val settings = preferences.settings.value
        val unit = settings.weightUnit
        val goalLabel = WaterCalculator.formatTotalVolume(settings.waterDailyGoalMl, unit)
        val quickAmountMl = when (unit) {
            WeightUnit.KG -> 250
            WeightUnit.LBS -> 237
        }
        val quickLabel = WaterCalculator.formatCupSize(quickAmountMl, unit)

        val openAppIntent = PendingIntent.getActivity(
            context,
            OPEN_APP_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                setPackage(context.packageName)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Hydration Reminder")
            .setContentText(
                if (settings.appLockEnabled) {
                    "Time to drink water."
                } else {
                    "Time to hydrate — stay on track for your $goalLabel daily goal."
                }
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(
                if (settings.appLockEnabled) {
                    NotificationCompat.VISIBILITY_PRIVATE
                } else {
                    NotificationCompat.VISIBILITY_PUBLIC
                }
            )
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)

        if (!settings.appLockEnabled) {
            val quickLogIntent = PendingIntent.getBroadcast(
                context,
                QUICK_LOG_REQUEST_CODE,
                Intent(context, WaterReminderReceiver::class.java).apply {
                    action = WaterReminderReceiver.ACTION_LOG_QUICK_WATER
                    putExtra(WaterReminderReceiver.EXTRA_AMOUNT_ML, quickAmountMl)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "+$quickLabel", quickLogIntent)
        }

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
    }

    private fun reminderPendingIntent(): PendingIntent {
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = WaterReminderReceiver.ACTION_REMINDER_TRIGGER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.water_reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.water_reminder_channel_desc)
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "ascend_water_reminders"
        private const val NOTIFICATION_ID = 1004
        private const val ALARM_REQUEST_CODE = 1005
        private const val OPEN_APP_REQUEST_CODE = 1006
        private const val QUICK_LOG_REQUEST_CODE = 1007
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    }
}
