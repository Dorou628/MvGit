package com.mvgit.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class DailySyncWorker(
  appContext: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val application = applicationContext as MvGitApplication

    return try {
      val outcome = application.container.repository.refreshAll()
      if (outcome.shouldNotify && outcome.syncedDate == currentShanghaiDate()) {
        application.container.notifier.showDailyUpdate(outcome.syncedDate)
      }
      Result.success()
    } catch (error: IOException) {
      Result.retry()
    } catch (error: Exception) {
      Result.failure()
    }
  }

  companion object {
    private const val WORK_NAME = "daily_snapshot_sync"
    private val SHANGHAI_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

    fun schedule(context: Context) {
      val initialDelay = computeInitialDelayMillis(ZonedDateTime.now(SHANGHAI_ZONE))
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val workRequest = PeriodicWorkRequestBuilder<DailySyncWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        workRequest
      )
    }

    internal fun computeInitialDelayMillis(now: ZonedDateTime): Long {
      var nextRun = now
        .withHour(9)
        .withMinute(0)
        .withSecond(0)
        .withNano(0)

      if (!nextRun.isAfter(now)) {
        nextRun = nextRun.plusDays(1)
      }

      return Duration.between(now, nextRun).toMillis()
    }

    private fun currentShanghaiDate(): String {
      val formatter = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
      return ZonedDateTime.now(SHANGHAI_ZONE).toLocalDate().format(formatter)
    }
  }
}
