package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.lost_item_due
import com.peakdevcol.project.hotelmanagement.resources.lost_item_state_discarded
import com.peakdevcol.project.hotelmanagement.resources.lost_item_state_returned
import com.peakdevcol.project.hotelmanagement.resources.lost_item_state_stored
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource

/**
 * RF-LIM-07: where a forgotten object is, with a word, an icon and a color. A stored one whose days
 * passed says it can be discarded (decision 5A of the third PR of M15).
 */
@Composable
fun LostItemStateBadge(state: LostItemState, dueToDiscard: Boolean = false, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    when {
        dueToDiscard -> Badge(stringResource(Res.string.lost_item_due), MajesticIcons.schedule, Color.Transparent, colors.warning, modifier, outlined = true)
        state == LostItemState.STORED -> Badge(stringResource(Res.string.lost_item_state_stored), MajesticIcons.inventory, colors.primarySoft, colors.onPrimarySoft, modifier)
        state == LostItemState.RETURNED -> Badge(stringResource(Res.string.lost_item_state_returned), MajesticIcons.checkCircle, colors.successSoft, colors.success, modifier)
        else -> Badge(stringResource(Res.string.lost_item_state_discarded), MajesticIcons.delete, colors.surfaceSunken, colors.inkMuted, modifier)
    }
}
