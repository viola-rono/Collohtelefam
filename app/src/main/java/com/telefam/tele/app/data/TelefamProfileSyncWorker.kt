package com.telefam.tele.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Persisted WorkManager worker that flushes encrypted Room pending profile/media changes
 * automatically whenever network connectivity returns, even after the app has been closed.
 */
class TelefamProfileSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = TelefamProfileRepository(applicationContext)
        val synced = repository.syncPendingOperations()
        return if (synced) Result.success() else Result.retry()
    }
}
