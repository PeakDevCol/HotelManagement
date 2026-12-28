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
import java.io.File

fun main() {
    val dataDirectory = if (isStartupTraining) startupTrainingDirectory() else appDataDirectory(generatedEnvironment)
    val firebaseEnabled = initFirebase(dataDirectory)
    initKoin(
        AppConfig(
            firebaseEnabled = firebaseEnabled,
            environment = generatedEnvironment,
            localDataDirectory = dataDirectory.path,
            platformContext = Application(),
        ),
    )

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = windowTitle(generatedEnvironment),
        ) {
            App(usesPointer = true)
            if (isStartupTraining) CloseAfterStartupTraining(onClose = ::exitApplication)
        }
    }
}

/** RNF-19: the testing app says so in its window, as next to the version. */
private fun windowTitle(environment: AppEnvironment): String = when (environment) {
    AppEnvironment.Production -> "Hotel Management"
    AppEnvironment.Development -> "Hotel Management · pruebas"
}

/** Starts the JVM Firebase SDK. Returns false when there is no configuration. */
private fun initFirebase(dataDirectory: File): Boolean {
    val options = generatedFirebaseOptions ?: run {
        System.err.println("Firebase disabled: $generatedFirebaseConfigFile was not found at build time.")
        return false
    }

    FirebasePlatform.initializeFirebasePlatform(
        if (isStartupTraining) StartupTrainingFirebasePlatform(dataDirectory) else DesktopFirebasePlatform(generatedEnvironment, dataDirectory),
    )
    Firebase.initialize(Application(), options)
    return true
}
