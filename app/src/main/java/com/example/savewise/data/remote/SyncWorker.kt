package com.example.savewise.data.remote

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.savewise.data.local.PreferencesManager
import com.example.savewise.data.local.SaveWiseDatabase
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (Firebase.auth.currentUser == null) {
            // Guest mode or signed out: local Room stays untouched
            return Result.success()
        }

        val db = SaveWiseDatabase.getInstance(applicationContext)
        val syncService = FirestoreSyncService(applicationContext, db)
        val prefs = PreferencesManager(applicationContext)

        val outcome = syncService.syncAllForCurrentUser()
        return if (outcome.isSuccess) {
            val count = outcome.getOrDefault(0)
            prefs.updateSyncMetadata(
                timeMillis = System.currentTimeMillis(),
                message = if (count > 0) "Synced $count changes" else "Up to date"
            )
            Result.success()
        } else {
            val err = outcome.exceptionOrNull()?.localizedMessage ?: "Sync retry queued"
            prefs.updateSyncMetadata(
                timeMillis = System.currentTimeMillis(),
                message = err
            )
            if (runAttemptCount < 4) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_ONE_TIME = "savewise_immediate_sync"
        private const val UNIQUE_PERIODIC = "savewise_periodic_sync"

        fun enqueueImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_ONE_TIME, ExistingWorkPolicy.REPLACE, request)
        }

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
