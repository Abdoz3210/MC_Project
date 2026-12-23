package com.lafamilia.app.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.lafamilia.app.AppGraph
import com.lafamilia.app.MainActivity
import com.lafamilia.app.R
import com.lafamilia.app.data.settings.AppStyle
import com.lafamilia.app.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Message notifications: one per chat, in the Android conversation style, with the sender's
 * photo, Reply and Mark as read. The accent colour follows the chosen style.
 */
object Notifier {
    const val CHANNEL = "messages"
    const val KEY_REPLY = "reply"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.notify_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.notify_channel_hint)
            }
        )
    }

    suspend fun show(context: Context, push: PushMessage) {
        val settings = SettingsRepository.from(context).settings.first()
        val muted = AppGraph.database.conversationDao().get(push.conversationId)?.muted == true
        val me = AppGraph.authRepository.userId
        if (!NotifyRules.shouldShow(push, me, settings.notificationsEnabled, muted, OpenChat.visible)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)

        val id = push.conversationId.hashCode()
        val manager = NotificationManagerCompat.from(context)
        val you = Person.Builder().setName(context.getString(R.string.group_you)).setKey(me).build()
        val sender = Person.Builder()
            .setKey(push.senderId)
            .setName(push.senderName.ifBlank { context.getString(R.string.app_name) })
            .apply { photoOf(push.senderId)?.let { setIcon(IconCompat.createWithBitmap(it)) } }
            .build()
        // Add to the lines already showing for this chat, so a busy group reads like a conversation.
        val previous = manager.activeNotifications.firstOrNull { it.id == id }?.notification
        val style = previous?.let { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(it) }
            ?: NotificationCompat.MessagingStyle(you)
        style.isGroupConversation = push.isGroup
        if (push.isGroup) style.conversationTitle = push.groupName.ifBlank { null }
        style.addMessage(lineFor(context, push), push.sentAt, sender)

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(accentOf(settings.style))
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(openChat(context, push.conversationId))
            .addAction(replyAction(context, push.conversationId))
            .addAction(
                NotificationCompat.Action.Builder(0, context.getString(R.string.notify_mark_read), action(context, NotificationActions.MARK_READ, push.conversationId, mutable = false))
                    .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
                    .setShowsUserInterface(false)
                    .build()
            )
            .build()
        manager.notify(id, notification)
    }

    fun cancel(context: Context, conversationId: String) {
        NotificationManagerCompat.from(context).cancel(conversationId.hashCode())
    }

    private fun lineFor(context: Context, push: PushMessage): String = when (push.kind) {
        "PHOTO" -> push.body.ifBlank { context.getString(R.string.notify_photo) }
        "VOICE" -> context.getString(R.string.notify_voice, NotifyRules.duration(push.durationMs))
        else -> push.body
    }

    private fun accentOf(style: AppStyle): Int = when (style) {
        AppStyle.BAYT -> 0xFFB4492F.toInt()
        AppStyle.NILE -> 0xFF1C7C72.toInt()
        AppStyle.CIRCLE -> 0xFFFF6B57.toInt()
        AppStyle.INK -> 0xFF1E6B4F.toInt()
    }

    /** The sender's profile photo as a circle, if we can get it quickly. */
    private suspend fun photoOf(userId: String): Bitmap? {
        val bytes = withTimeoutOrNull(2_500) { AppGraph.avatars.observe(userId).first() } ?: return null
        val square = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val out = Bitmap.createBitmap(square.width, square.height, Bitmap.Config.ARGB_8888)
        val path = Path().apply { addCircle(square.width / 2f, square.height / 2f, minOf(square.width, square.height) / 2f, Path.Direction.CW) }
        Canvas(out).apply {
            clipPath(path)
            drawBitmap(square, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        }
        return out
    }

    private fun openChat(context: Context, conversationId: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(OpenChat.EXTRA_CONVERSATION, conversationId)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, conversationId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun replyAction(context: Context, conversationId: String): NotificationCompat.Action {
        val input = RemoteInput.Builder(KEY_REPLY).setLabel(context.getString(R.string.notify_reply_hint)).build()
        return NotificationCompat.Action.Builder(0, context.getString(R.string.notify_reply), action(context, NotificationActions.REPLY, conversationId, mutable = true))
            .addRemoteInput(input)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()
    }

    private fun action(context: Context, name: String, conversationId: String, mutable: Boolean): PendingIntent {
        val intent = Intent(context, NotificationActions::class.java)
            .setAction(name)
            .putExtra(OpenChat.EXTRA_CONVERSATION, conversationId)
        // Reply must be mutable: Android writes the typed text into the intent.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE)
        return PendingIntent.getBroadcast(context, (name + conversationId).hashCode(), intent, flags)
    }
}
