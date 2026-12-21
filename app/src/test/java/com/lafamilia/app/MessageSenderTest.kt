package com.lafamilia.app

import com.google.firebase.firestore.FirebaseFirestore
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.data.local.MessageDao
import com.lafamilia.app.data.local.MessageEntity
import com.lafamilia.app.data.remote.MessageSender
import com.lafamilia.app.data.remote.SendResult
import com.lafamilia.app.domain.MessageStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/**
 * MessageSender with its database and Firestore replaced by Mockito mocks:
 * no real database, no network. We check which calls it makes.
 */
class MessageSenderTest {

    private val dao = mock<MessageDao>()
    private val database = mock<AppDatabase> { on { messageDao() } doReturn dao }
    private val firestore = mock<FirebaseFirestore>()
    private val sender = MessageSender(database, firestore)

    private fun message(status: MessageStatus) =
        MessageEntity(id = "m1", conversationId = "c1", senderId = "me", body = "hi", status = status.name, createdAt = 1L)

    @Test
    fun deletedMessage_isDone_withoutTouchingTheServer() = runTest {
        whenever(dao.get("m1")).thenReturn(null)

        assertEquals(SendResult.DONE, sender.send("m1"))
        verify(dao, never()).setStatus(any(), any())
        verifyNoInteractions(firestore)
    }

    @Test
    fun alreadySentMessage_isNotSentTwice() = runTest {
        whenever(dao.get("m1")).thenReturn(message(MessageStatus.SENT))

        assertEquals(SendResult.DONE, sender.send("m1"))
        verify(dao, never()).setStatus(any(), any())
        verifyNoInteractions(firestore)
    }

    @Test
    fun serverError_putsTheMessageBackInTheQueue() = runTest {
        whenever(dao.get("m1")).thenReturn(message(MessageStatus.QUEUED))
        whenever(firestore.collection(any())).thenThrow(RuntimeException("offline"))

        assertEquals(SendResult.RETRY, sender.send("m1"))
        // First SENDING, then back to QUEUED so the worker can try again.
        inOrder(dao) {
            verify(dao).setStatus("m1", MessageStatus.SENDING.name)
            verify(dao).setStatus("m1", MessageStatus.QUEUED.name)
        }
        verify(dao, never()).markSentIfPending(any())
    }

    @Test
    fun markFailed_writesFailed() = runTest {
        sender.markFailed("m1")
        verify(dao).setStatus("m1", MessageStatus.FAILED.name)
    }
}
