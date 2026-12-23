package com.lafamilia.app

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds (emulator or a test phone): the debug provider. It uses appCheckDebugToken from
 * local.properties (see app/build.gradle.kts), which is registered once in the Firebase console
 * under App Check -> Apps -> Manage debug tokens. Without it, each fresh install makes a new
 * random token that has to be registered again.
 */
object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
