package com.lafamilia.app.push

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Which chat is on screen right now (no notification for it), and which chat a tapped
 * notification asked to open.
 */
object OpenChat {
    @Volatile var visible: String? = null

    /** Set by MainActivity from a notification tap; the navigation opens it and clears it. */
    val requested = MutableStateFlow<String?>(null)

    const val EXTRA_CONVERSATION = "com.lafamilia.app.CONVERSATION"
}
