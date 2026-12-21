package com.peakdevcol.project.hotelmanagement.desktop

import android.app.Application
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.google.firebase.FirebasePlatform
import com.peakdevcol.project.hotelmanagement.AppConfig
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import com.peakdevcol.project.hotelmanagement.di.initKoin
import com.peakdevcol.project.hotelmanagement.ui.App
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.initialize

fun main() {
    val firebaseEnabled = initFirebase()
    initKoin(
        AppConfig(
            firebaseEnabled = firebaseEnabled,
            environment = generatedEnvironment,
            localDataDirectory = appDataDirectory(generatedEnvironment).path,
            platformContext = Application(),
        ),
    )

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = windowTitle(generatedEnvironment),
        ) {
            App(usesPointer = true)
        }
    }
}

/** RNF-19: the testing app says so in its window, as next to the version. */
private fun windowTitle(environment: AppEnvironment): String = when (environment) {
    AppEnvironment.Production -> "Hotel Management"
    AppEnvironment.Development -> "Hotel Management · pruebas"
}

/** Starts the JVM Firebase SDK. Returns false when there is no configuration. */
private fun initFirebase(): Boolean {
    val options = generatedFirebaseOptions ?: run {
        System.err.println("Firebase disabled: $generatedFirebaseConfigFile was not found at build time.")
        return false
    }

    FirebasePlatform.initializeFirebasePlatform(DesktopFirebasePlatform(generatedEnvironment))
    Firebase.initialize(Application(), options)
    return true
}
