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
        val profileSynced = TelefamProfileRepository(applicationContext).syncPendingOperations()
        val chatSynced = TelefamChatRepository(applicationContext).syncPendingChatOps()
        return if (profileSynced && chatSynced) Result.success() else Result.retry()
    }
}
