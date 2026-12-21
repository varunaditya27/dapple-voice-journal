package com.varunaditya27.dapple.data.transcription

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.varunaditya27.dapple.DappleApplication
import java.util.concurrent.TimeUnit

/** Durable resume point: WorkManager restarts it after a process death and spaces out retries. */
class TranscriptionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as DappleApplication).container
        return if (container.transcription.drain()) Result.success() else Result.retry()
    }

    companion object {
        private const val NAME = "transcription"

        /** Keeps an already queued run, so calling this often is cheap. */
        fun ensureScheduled(context: Context) {
            val request = OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
