package com.lafamilia.app

import android.app.Application

/**
 * Application entry point. It runs once when the process starts, before any Activity,
 * so it is the right place to build the objects the whole app shares (see [AppGraph]).
 */
class LaFamiliaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Before anything talks to Firebase: the assistant's Gemini calls need an App Check token.
        AppCheckSetup.install()
        AppGraph.init(this)
    }
}
