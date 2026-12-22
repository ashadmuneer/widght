package com.stickmanme.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.stickmanme.data.GitHubRepository
import com.stickmanme.data.StickmanPreferences
import com.stickmanme.data.WeatherRepository
import com.stickmanme.widget.StickmanSmallWidget
import com.stickmanme.widget.StickmanWidget
import java.util.concurrent.TimeUnit

class StickmanUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = StickmanPreferences.read(applicationContext)
        GitHubRepository.fetchActivity(applicationContext, prefs.githubUsername)
        if (prefs.enableRainyState) {
            WeatherRepository.isRaining(
                applicationContext,
                prefs.weatherLatitude,
                prefs.weatherLongitude
            )
        }
        StickmanWidget().updateAll(applicationContext)
        StickmanSmallWidget().updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC = "stickman_me_periodic_refresh"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<StickmanUpdateWorker>(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context).enqueue(
                OneTimeWorkRequestBuilder<StickmanUpdateWorker>().build()
            )
        }
    }
}
