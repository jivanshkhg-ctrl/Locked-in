package com.thandapanda.lockedin

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

// Roughly twice a day (Android picks the exact minute to save battery).
class QuoteWorker(ctx: Context, p: WorkerParameters) : Worker(ctx, p) {
    override fun doWork(): Result {
        val c = applicationContext
        if (!Store.flag(c, "quotes", true)) return Result.success()
        Notifier.createChannels(c)
        val days = Store.daysUntil(Store.date(c, "board"))
        val extra = if (days != null && days >= 0) "\n$days days to boards." else ""
        Notifier.show(
            c, 2, Notifier.CH_QUOTE, "Today's push",
            Quotes.today() + extra + "\n\nToday: " + Store.todaySummary(c)
        )
        return Result.success()
    }

    companion object {
        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<QuoteWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(c)
                .enqueueUniquePeriodicWork("quotes", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
