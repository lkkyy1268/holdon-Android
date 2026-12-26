package com.example.data.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.HoldOnDatabase

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val itemId = inputData.getString(KEY_ITEM_ID)?.takeIf { it.isNotBlank() }
            ?: return Result.success()

        val dao = HoldOnDatabase.getInstance(applicationContext).holdOnDao()
        val itemWithTags = dao.getItemWithTagsById(itemId) ?: return Result.success()
        val item = itemWithTags.item

        // Skip if reminder was canceled or modified to a future time
        val scheduledAt = item.reminderAt ?: return Result.success()
        if (scheduledAt - System.currentTimeMillis() > 60_000L) {
            return Result.success()
        }

        val previewBody = when {
            item.note.isNotBlank() -> item.note
            item.description.isNotBlank() -> item.description
            item.domain.isNotBlank() -> "來自 ${item.domain}，點擊回到這則收藏"
            else -> "你設定了稍後提醒，點我回顧這則收藏"
        }

        ReminderNotificationHelper.showReminderNotification(
            context = applicationContext,
            itemId = item.id,
            title = "先放這提醒：${item.title}",
            body = previewBody.take(160),
        )
        return Result.success()
    }

    companion object {
        const val KEY_ITEM_ID = "item_id"
    }
}
