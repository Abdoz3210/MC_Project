package com.lafamilia.la_familia_flutter

import android.content.Intent
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

/**
 * Receives text shared into the board: from La Familia's "Add to family board"
 * (with the chat id) or from any other app's share sheet (text only), and hands it
 * to Dart over the "lafamilia/share" channel.
 */
class MainActivity : FlutterActivity() {

    private var channel: MethodChannel? = null

    /** The share that started the app, kept until Dart asks for it once. */
    private var pending: Map<String, String?>? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        pending = shareOf(intent)
        channel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).apply {
            setMethodCallHandler { call, result ->
                if (call.method == "initial") {
                    result.success(pending)
                    pending = null
                } else {
                    result.notImplemented()
                }
            }
        }
    }

    /** The app was already open (singleTop): pass the new share straight to Dart. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shareOf(intent)?.let { channel?.invokeMethod("share", it) }
    }

    private fun shareOf(intent: Intent?): Map<String, String?>? {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
        return mapOf("text" to text, "conversationId" to intent.getStringExtra(EXTRA_CONVERSATION_ID))
    }

    companion object {
        private const val CHANNEL = "lafamilia/share"

        /** Same key La Familia puts in its intent (FamilyBoard.EXTRA_CONVERSATION_ID). */
        private const val EXTRA_CONVERSATION_ID = "com.lafamilia.extra.CONVERSATION_ID"
    }
}
