package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.app_version
import com.peakdevcol.project.hotelmanagement.resources.app_version_development
import com.peakdevcol.project.hotelmanagement.resources.app_version_short_development
import org.jetbrains.compose.resources.stringResource

/**
 * The version of the app, as "Más" and the side navigation show it. On the development project it
 * says so (RNF-19); on production it stays as it was. [short] leaves out the word "Versión".
 */
@Composable
internal fun appVersionText(environment: AppEnvironment, short: Boolean = false): String = when (environment) {
    AppEnvironment.Production ->
        if (short) APP_VERSION_NAME else stringResource(Res.string.app_version, APP_VERSION_NAME)
    AppEnvironment.Development ->
        stringResource(if (short) Res.string.app_version_short_development else Res.string.app_version_development, APP_VERSION_NAME)
}
