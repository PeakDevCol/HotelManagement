package com.peakdevcol.project.hotelmanagement.di

import com.peakdevcol.project.hotelmanagement.AppConfig
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment

/** Entry point for Swift, which cannot use Kotlin default arguments. */
fun initKoinIos(firebaseEnabled: Boolean, development: Boolean) {
    initKoin(
        AppConfig(
            firebaseEnabled = firebaseEnabled,
            environment = if (development) AppEnvironment.Development else AppEnvironment.Production,
            // iOS keeps the local data in the user defaults, so it needs no folder.
            localDataDirectory = "",
        ),
    )
}
