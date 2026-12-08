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
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val CHANNEL_ID = "feelbetter_gentle_reminders"

class GentleReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val slot = inputData.getString("slot") ?: "morning"
        val prefs = PreferencesRepository(applicationContext).preferencesFlow.first()
        val enabled = when (slot) {
            "morning" -> prefs.notifyMorning
            "afternoon" -> prefs.notifyAfternoon
            else -> prefs.notifyEvening
        }
        if (!enabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)
        val body = messageForSlot(slot, prefs.activeLanguage)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            slot.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(applicationContext.getString(R.string.app_name))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(slot.hashCode(), notification)
        return Result.success()
    }

    private fun messageForSlot(slot: String, lang: AppLanguage): String {
        return when (lang) {
            AppLanguage.RU -> when (slot) {
                "morning" -> "Доброе утро! Желаю тебе спокойного и хорошего дня."
                "afternoon" -> "Не забудь немного отдохнуть. Ты тоже заслуживаешь перерыва."
                else -> "Как прошёл твой день? Хочешь поделиться впечатлениями?"
            }
            AppLanguage.KK -> when (slot) {
                "morning" -> "Қайырлы таң! Күнің тыныш әрі жақсы өтсін."
                "afternoon" -> "Аздап демалуды ұмытпа. Сен де үзіліске лайықсың."
                else -> "Күнің қалай өтті? Ойыңмен бөліскің келе ме?"
            }
            else -> when (slot) {
                "morning" -> "Good morning! Wishing you a calm and gentle day ahead."
                "afternoon" -> "Remember to pause for a moment. You deserve a quiet break too."
                else -> "How did your day go? FeelBetter AI is here whenever you'd like to talk."
            }
        }
    }

    companion object {
        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Gentle Check-Ins",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                mgr.createNotificationChannel(channel)
            }
        }
    }
}

object ReminderScheduler {
    fun syncReminders(
        context: Context,
        morning: Boolean,
        afternoon: Boolean,
        evening: Boolean
    ) {
        val wm = WorkManager.getInstance(context.applicationContext)
        updateSlot(wm, "morning", 9, morning)
        updateSlot(wm, "afternoon", 14, afternoon)
        updateSlot(wm, "evening", 20, evening)
    }

    private fun updateSlot(
        wm: WorkManager,
        slot: String,
        targetHour: Int,
        enabled: Boolean
    ) {
        val workName = "feelbetter_reminder_$slot"
        if (!enabled) {
            wm.cancelUniqueWork(workName)
            return
        }
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMs = (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)

        val request = PeriodicWorkRequestBuilder<GentleReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putString("slot", slot).build())
            .build()

        wm.enqueueUniquePeriodicWork(
            workName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
