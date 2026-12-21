package com.lafamilia.app.data.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lafamilia.app.AppGraph
import com.lafamilia.app.data.remote.SendResult

/**
 * Runs in the background (even if the app is closed) once the phone has internet,
 * and sends one queued message. If it keeps failing it gives up and marks the message FAILED
 * so the user can tap it to retry.
 */
class SendMessageWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val messageId = inputData.getString(KEY_MESSAGE_ID) ?: return Result.failure()
        val sender = AppGraph.messageSender
        return when (decide(sender.send(messageId), runAttemptCount)) {
            Outcome.SUCCESS -> Result.success()
            Outcome.RETRY -> Result.retry()
            Outcome.GIVE_UP -> {
                sender.markFailed(messageId)
                Result.failure()
            }
        }
    }

    /** What the worker does after one send attempt. */
    enum class Outcome { SUCCESS, RETRY, GIVE_UP }

    companion object {
        const val KEY_MESSAGE_ID = "message_id"
        const val MAX_ATTEMPTS = 5

        /**
         * Pure decision, kept out of doWork() so it can be unit-tested without WorkManager:
         * delivered → success; failed but attempts left → retry (WorkManager backs off);
         * failed [MAX_ATTEMPTS] times → give up and mark the message FAILED.
         */
        fun decide(result: SendResult, attempt: Int): Outcome = when {
            result == SendResult.DONE -> Outcome.SUCCESS
            attempt >= MAX_ATTEMPTS -> Outcome.GIVE_UP
            else -> Outcome.RETRY
        }
    }
}
