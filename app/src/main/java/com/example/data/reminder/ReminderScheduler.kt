package com.example.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private fun uniqueWorkName(itemId: String): String = "holdon_reminder_$itemId"

    fun schedule(context: Context, itemId: String, triggerAtMs: Long) {
        val delayMs = (triggerAtMs - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_ITEM_ID to itemId))
            .addTag("holdon_reminder")
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            uniqueWorkName(itemId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(context: Context, itemId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(uniqueWorkName(itemId))
    }

    /** Tonight at 20:00 (or in 2 hours if already past 18:30, or tomorrow 09:00 if past 22:00). */
    fun tonightPreset(): Pair<String, Long> {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when {
            now.get(Calendar.HOUR_OF_DAY) < 19 -> {
                target.set(Calendar.HOUR_OF_DAY, 20)
                target.set(Calendar.MINUTE, 0)
                "今晚 20:00" to target.timeInMillis
            }
            now.get(Calendar.HOUR_OF_DAY) < 22 -> {
                target.add(Calendar.HOUR_OF_DAY, 2)
                target.set(Calendar.MINUTE, 0)
                "兩小時後" to target.timeInMillis
            }
            else -> {
                target.add(Calendar.DAY_OF_YEAR, 1)
                target.set(Calendar.HOUR_OF_DAY, 9)
                target.set(Calendar.MINUTE, 0)
                "明早 09:00" to target.timeInMillis
            }
        }
    }

    /** Upcoming Saturday 10:00. */
    fun weekendPreset(): Pair<String, Long> {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysUntilSaturday = (Calendar.SATURDAY - now.get(Calendar.DAY_OF_WEEK) + 7) % 7
        target.add(Calendar.DAY_OF_YEAR, daysUntilSaturday)
        if (target.timeInMillis <= now.timeInMillis + 60_000L) {
            target.add(Calendar.DAY_OF_YEAR, 7)
        }
        return "週末再看（週六 10:00）" to target.timeInMillis
    }

    /** Upcoming Monday 09:00. */
    fun nextMondayPreset(): Pair<String, Long> {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var daysUntilMonday = (Calendar.MONDAY - now.get(Calendar.DAY_OF_WEEK) + 7) % 7
        if (daysUntilMonday == 0 && target.timeInMillis <= now.timeInMillis + 60_000L) {
            daysUntilMonday = 7
        } else if (daysUntilMonday == 0) {
            daysUntilMonday = 7
        }
        target.add(Calendar.DAY_OF_YEAR, daysUntilMonday)
        return "下週一 09:00" to target.timeInMillis
    }

    fun formatBadge(epochMs: Long): String {
        val now = System.currentTimeMillis()
        if (epochMs <= now) return "提醒已到期"
        val nowCal = Calendar.getInstance()
        val targetCal = Calendar.getInstance().apply { timeInMillis = epochMs }
        val sameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
        if (sameDay) return "今天 $timeStr"
        val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = tomorrowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            tomorrowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        if (isTomorrow) return "明天 $timeStr"
        return SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(epochMs))
    }
}
