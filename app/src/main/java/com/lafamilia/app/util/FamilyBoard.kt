package com.lafamilia.app.util

import android.content.Context
import android.content.Intent

/**
 * The Flutter "La Familia Board" app in flutter_companion/. It uses the same Firebase
 * project and keeps the family's notes, shopping list and events.
 *
 * Both intents are explicit (setPackage), so only the board app can receive them.
 */
object FamilyBoard {
    const val PACKAGE = "com.lafamilia.la_familia_flutter"

    /** Read by the board app's MainActivity, so the item is shared with this chat's members. */
    const val EXTRA_CONVERSATION_ID = "com.lafamilia.extra.CONVERSATION_ID"

    /** ACTION_SEND with the message text: the board opens "Add to board" already filled in. */
    fun addIntent(text: String, conversationId: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage(PACKAGE)
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }

    /**
     * Opens the board on its home screen. Android only starts a launcher activity from
     * another app when we name it, so we ask the package manager for the board's launch
     * intent. If the board is not installed we still return the MAIN + LAUNCHER request,
     * which then fails cleanly and La Familia shows "install it first".
     */
    fun openIntent(context: Context): Intent =
        context.packageManager.getLaunchIntentForPackage(PACKAGE)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(PACKAGE)
            }
}
