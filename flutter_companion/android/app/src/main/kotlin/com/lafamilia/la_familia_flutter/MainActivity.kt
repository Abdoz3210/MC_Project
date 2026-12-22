package com.lafamilia.la_familia_flutter

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

/**
 * Receives text shared into the board: from La Familia's "Add to family board"
 * (with the chat id) or from any other app's share sheet (text only), and hands it
 * to Dart over the "lafamilia/share" channel.
 *
 * Also switches the home-screen icon to the chosen style over "lafamilia/icon".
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
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, ICON_CHANNEL).setMethodCallHandler { call, result ->
            val style = call.argument<String>("style")
            if (call.method == "set" && style != null && style in STYLES) {
                setIcon(style)
                result.success(null)
            } else {
                result.notImplemented()
            }
        }
    }

    /**
     * Turns on the launcher alias of [style] (bayt, nile, circle, ink) and the others off.
     * The new one goes on first, so the app never has no launcher entry.
     */
    private fun setIcon(style: String) {
        val pm = packageManager
        (listOf(style) + STYLES.filter { it != style }).forEach { s ->
            val component = ComponentName(packageName, "$packageName.Launcher" + s.replaceFirstChar { it.uppercase() })
            val now = pm.getComponentEnabledSetting(component)
            // DEFAULT means "as in the manifest": only Bayt is enabled there.
            val enabledNow = now == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (now == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && s == "bayt")
            if (enabledNow != (s == style)) {
                val wanted = if (s == style) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                pm.setComponentEnabledSetting(component, wanted, PackageManager.DONT_KILL_APP)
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
        private const val ICON_CHANNEL = "lafamilia/icon"

        /** Same names as Dart's AppStyle; each has a Launcher<Name> alias in the manifest. */
        private val STYLES = listOf("bayt", "nile", "circle", "ink")

        /** Same key La Familia puts in its intent (FamilyBoard.EXTRA_CONVERSATION_ID). */
        private const val EXTRA_CONVERSATION_ID = "com.lafamilia.extra.CONVERSATION_ID"
    }
}
