package com.lafamilia.app

import com.lafamilia.app.data.remote.SendResult
import com.lafamilia.app.data.work.SendMessageWorker
import com.lafamilia.app.data.work.SendMessageWorker.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

/** The worker's retry rules, tested without WorkManager or a device. */
class SendMessageWorkerTest {

    @Test
    fun delivered_isSuccess() {
        assertEquals(Outcome.SUCCESS, SendMessageWorker.decide(SendResult.DONE, attempt = 0))
    }

    @Test
    fun delivered_onLastAttempt_isStillSuccess() {
        assertEquals(Outcome.SUCCESS, SendMessageWorker.decide(SendResult.DONE, attempt = SendMessageWorker.MAX_ATTEMPTS))
    }

    @Test
    fun failed_withAttemptsLeft_retries() {
        assertEquals(Outcome.RETRY, SendMessageWorker.decide(SendResult.RETRY, attempt = 0))
        assertEquals(Outcome.RETRY, SendMessageWorker.decide(SendResult.RETRY, attempt = SendMessageWorker.MAX_ATTEMPTS - 1))
    }

    @Test
    fun failed_atTheLimit_givesUp() {
        assertEquals(Outcome.GIVE_UP, SendMessageWorker.decide(SendResult.RETRY, attempt = SendMessageWorker.MAX_ATTEMPTS))
    }
}
