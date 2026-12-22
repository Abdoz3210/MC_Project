package com.lafamilia.app

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds (emulator): the debug provider. On first launch it prints a debug token in
 * Logcat (tag DebugAppCheckProvider); add it once in the Firebase console under
 * App Check -> Apps -> Manage debug tokens.
 */
object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
