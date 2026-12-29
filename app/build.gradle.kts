import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

// Mockito's Java agent, passed to the unit-test JVM in testOptions below.
val mockitoAgent: Configuration by configurations.creating

android {
    namespace = "com.lafamilia.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.lafamilia.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // The small server that sends push notifications (notify-server/, on Vercel).
        // Set lafamilia.notifyUrl in gradle.properties; empty means "no push, only in-app".
        val notifyUrl = (project.findProperty("lafamilia.notifyUrl") as String?).orEmpty()
        buildConfigField("String", "NOTIFY_URL", "\"$notifyUrl\"")
    }

    buildTypes {
        debug {
            // App Check debug token, so every debug install (emulator or phone) uses the same one
            // and it only has to be registered once in the Firebase console. Set
            // appCheckDebugToken=... in local.properties (never committed). Without it, the debug
            // provider makes a new random token for each fresh install.
            val localProps = Properties().apply {
                rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
            }
            localProps.getProperty("appCheckDebugToken")?.trim()?.takeIf { it.isNotEmpty() }?.let {
                resValue("string", "firebase_app_check_debug_token", it)
            }
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
    testOptions {
        // android.util.Log (and other framework calls) do nothing in JVM tests instead of throwing.
        unitTests.isReturnDefaultValues = true
        unitTests.all { test ->
            // Mockito needs its agent loaded at start-up on Java 21+ (it can no longer attach itself).
            test.jvmArgs("-javaagent:${mockitoAgent.asPath}")
        }
    }
    bundle {
        // The app switches language itself (Settings -> Language), so every language must
        // ship in the install; otherwise Play could leave Arabic out of the downloaded split.
        language {
            enableSplit = false
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    mockitoAgent(libs.mockito.core) { isTransitive = false }
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.work.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.espresso.intents)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // "Continue with Google": the system account picker (Credential Manager).
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.messaging)
    // App Check: Play Integrity in release; the debug provider only in debug builds (emulator).
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.biometric)
}






// Architecture components (Room KTX, WorkManager, DataStore)
dependencies {
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}
