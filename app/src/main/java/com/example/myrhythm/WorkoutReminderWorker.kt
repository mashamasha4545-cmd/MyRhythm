package com.example.myrhythm

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters

class WorkoutReminderWorker(
    context: Context,
    parameters: WorkerParameters
) : Worker(context, parameters) {

    override fun doWork(): Result {
        if (!ReminderScheduler.isEnabled(applicationContext)) {
            return Result.success()
        }

        return try {
            val shown = ReminderNotifications.show(
                applicationContext
            )

            Log.d(
                "MyRhythmReminder",
                "Напоминание выполнено. Уведомление показано: $shown"
            )

            Result.success()
        } catch (error: Exception) {
            Log.e(
                "MyRhythmReminder",
                "Ошибка локального напоминания",
                error
            )

            Result.failure()
        }
    }
}