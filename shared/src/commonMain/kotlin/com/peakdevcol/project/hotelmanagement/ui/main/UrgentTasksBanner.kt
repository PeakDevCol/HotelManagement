package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.tasks_urgent_banner
import com.peakdevcol.project.hotelmanagement.resources.tasks_urgent_open
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * RF-MAN-02 with decision 7A of the second PR of M14: above any screen, how many urgent tasks
 * nobody has started, until someone starts them. Push notifications wait for the Blaze plan (P34).
 */
@Composable
fun UrgentTasksBanner(count: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Banner(
        tone = BannerTone.Danger,
        message = pluralStringResource(Res.plurals.tasks_urgent_banner, count, count),
        icon = MajesticIcons.maintenance,
        actionText = stringResource(Res.string.tasks_urgent_open),
        onAction = onOpen,
        modifier = modifier.padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space2),
    )
}
