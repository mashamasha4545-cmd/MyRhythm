package com.example.myrhythm

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

fun reminderDelayMillis(
    nowMillis: Long,
    hour: Int,
    minute: Int
): Long {
    require(hour in 0..23)
    require(minute in 0..59)

    val next = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)

        if (timeInMillis <= nowMillis) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    return next.timeInMillis - nowMillis
}

object ReminderScheduler {

    private const val WORK_NAME = "daily_workout_reminder"
    private const val PREFS_NAME = "workout_reminder"

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun isEnabled(context: Context): Boolean =
        preferences(context).getBoolean("enabled", false)

    fun hour(context: Context): Int =
        preferences(context).getInt("hour", 18)

    fun minute(context: Context): Int =
        preferences(context).getInt("minute", 0)

    fun saveTime(
        context: Context,
        hour: Int,
        minute: Int
    ) {
        require(hour in 0..23)
        require(minute in 0..59)

        preferences(context).edit()
            .putInt("hour", hour)
            .putInt("minute", minute)
            .apply()

        if (isEnabled(context)) {
            schedule(context)
        }
    }

    fun setEnabled(
        context: Context,
        enabled: Boolean
    ) {
        preferences(context).edit()
            .putBoolean("enabled", enabled)
            .apply()

        if (enabled) {
            schedule(context)
        } else {
            WorkManager.getInstance(context)
                .cancelUniqueWork(WORK_NAME)
        }
    }

    private fun schedule(context: Context) {
        ReminderNotifications.createChannel(context)

        val delay = reminderDelayMillis(
            nowMillis = System.currentTimeMillis(),
            hour = hour(context),
            minute = minute(context)
        )

        val request =
            PeriodicWorkRequestBuilder<WorkoutReminderWorker>(
                24,
                TimeUnit.HOURS
            )
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                request
            )
    }

    fun message(context: Context): String {
        return preferences(context).getString(
            "message",
            "Найди время для движения и запиши тренировку."
        ) ?: "Найди время для движения и запиши тренировку."
    }

    fun saveMessage(
        context: Context,
        text: String
    ) {
        require(text.isNotBlank()) {
            "Текст напоминания не должен быть пустым"
        }

        require(text.trim().length <= 300) {
            "Максимум 300 символов"
        }

        preferences(context).edit()
            .putString("message", text.trim())
            .apply()
    }
}