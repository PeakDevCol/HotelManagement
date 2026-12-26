package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.resources.ds_more_options
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.back
import com.peakdevcol.project.hotelmanagement.resources.ds_hotel_name
import com.peakdevcol.project.hotelmanagement.resources.ds_system_name
import com.peakdevcol.project.hotelmanagement.resources.logout
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

/** A section of the app as the navigation shows it. [badgeCount] warns about something pending, in red when it is [badgeUrgent]. */
data class NavigationDestination<T>(
    val key: T,
    val label: String,
    val icon: DrawableResource,
    val selectedIcon: DrawableResource,
    val badgeCount: Int = 0,
    val badgeUrgent: Boolean = false,
)

/** Names the screen, with an optional [subtitle], and gathers its secondary actions. The back arrow only goes on detail screens. */
@Composable
fun MajesticTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MajesticTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .height(MajesticSizes.topBar)
            .padding(horizontal = MajesticSpacing.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            MajesticIconButton(icon = MajesticIcons.arrowBack, contentDescription = stringResource(Res.string.back), onClick = onBack, tint = colors.ink)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = MajesticSpacing.space3)) {
            Text(text = title, style = MajesticTheme.typography.titleLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(text = subtitle, style = MajesticTheme.typography.caption, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** The top bar while searching: the field takes the place of the title, and the arrow closes the search. */
@Composable
fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MajesticTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = MajesticSizes.topBar)
            .padding(start = MajesticSpacing.space1, end = MajesticSpacing.space4, top = MajesticSpacing.space1, bottom = MajesticSpacing.space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space1),
    ) {
        MajesticIconButton(icon = MajesticIcons.arrowBack, contentDescription = closeDescription, onClick = onClose, tint = colors.ink)
        SearchField(query = query, onQueryChange = onQueryChange, placeholder = placeholder, modifier = Modifier.weight(1f))
    }
}

/**
 * The bottom bar of the phone: three or four destinations by area (RF-AUTH-05, RF-EMP-05). The
 * destinations share the width equally; a label that does not fit is cut with an ellipsis and
 * never pushes the others.
 */
@Composable
fun <T> MajesticNavigationBar(
    destinations: List<NavigationDestination<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MajesticTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.line)
        Row(
            modifier = Modifier.fillMaxWidth().height(MajesticSizes.navigationBar).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val isSelected = destination.key == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(destination.key) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1, Alignment.CenterVertically),
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 64.dp)
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(if (isSelected) colors.primarySoft else colors.surfaceRaised, RoundedCornerShape(percent = 50)),
                        contentAlignment = Alignment.Center,
                    ) {
                        MajesticIcon(
                            icon = if (isSelected) destination.selectedIcon else destination.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.onPrimarySoft else colors.inkMuted,
                        )
                        if (destination.badgeCount > 0) CountBadge(destination.badgeCount, Modifier.align(Alignment.TopEnd).offset(x = (-6).dp), destination.badgeUrgent)
                    }
                    Text(
                        text = destination.label,
                        style = MajesticTheme.typography.caption.copy(fontWeight = MajesticTheme.typography.label.fontWeight),
                        color = if (isSelected) colors.ink else colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = MajesticSpacing.space1),
                    )
                }
            }
        }
    }
}

/** How many things wait in a section, on its icon or on its row of "Más". It is red when one of them is [urgent]. */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier, urgent: Boolean = false) {
    val colors = MajesticTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 18.dp)
            .widthIn(min = 18.dp)
            .background(if (urgent) colors.danger else colors.warning, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = MajesticTheme.typography.overline.copy(letterSpacing = MajesticTheme.typography.caption.letterSpacing),
            color = if (urgent) colors.onDanger else colors.surfaceRaised,
            maxLines = 1,
        )
    }
}

/** An action that is used little and goes in the menu of more options, like cancelling an order. */
data class MenuAction(
    val text: String,
    val icon: DrawableResource,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
)

/** The "more options" button of a top bar, with the actions that do not need to be in sight. */
@Composable
fun MajesticOverflowMenu(actions: List<MenuAction>, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        MajesticIconButton(
            icon = MajesticIcons.moreOptions,
            contentDescription = stringResource(Res.string.ds_more_options),
            onClick = { expanded = true },
            tint = colors.ink,
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(MajesticRadius.medium),
            containerColor = colors.surfaceRaised,
            border = BorderStroke(1.dp, colors.line),
        ) {
            actions.forEach { action ->
                val content = if (action.destructive) colors.danger else colors.ink
                DropdownMenuItem(
                    text = { Text(text = action.text, style = MajesticTheme.typography.bodyLarge, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { MajesticIcon(icon = action.icon, contentDescription = null, tint = content) },
                    enabled = action.enabled,
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                )
            }
        }
    }
}

/** A labelled group of destinations in the side navigation, like "Operación" or "Administración". */
data class NavigationSection<T>(val title: String, val destinations: List<NavigationDestination<T>>)

/**
 * All the sections of the role on desktop and tablets, on the brand color. When the window is
 * short, the sections scroll and the footer with the employee stays at the bottom. [compact] shows
 * only icons with a short label, for widths between 600 and 839 dp. [version] goes last, small,
 * and in two lines when compact, so that a version with the environment (RNF-19) fits.
 */
@Composable
fun <T> SideNavigation(
    sections: List<NavigationSection<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    employeeName: String,
    employeeArea: String,
    onLogOut: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    version: String? = null,
) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.brand)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .width(if (compact) MajesticSizes.sideNavigationCompact else MajesticSizes.sideNavigation)
            .padding(start = MajesticSpacing.space3, top = MajesticSpacing.space6, end = MajesticSpacing.space3, bottom = MajesticSpacing.space4),
    ) {
        Row(
            modifier = Modifier.padding(start = MajesticSpacing.space2, end = MajesticSpacing.space2, bottom = MajesticSpacing.space6),
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HotelLogo()
            if (!compact) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(Res.string.ds_system_name), style = typography.title.copy(fontSize = typography.bodyLarge.fontSize, fontWeight = typography.amount.fontWeight), color = colors.onBrand, maxLines = 1)
                    Text(text = stringResource(Res.string.ds_hotel_name), style = typography.caption, color = colors.onBrandMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            sections.forEach { section ->
                if (!compact) {
                    SectionLabel(
                        text = section.title,
                        color = colors.onBrandMuted,
                        modifier = Modifier.padding(start = MajesticSpacing.space3, top = MajesticSpacing.space4, bottom = MajesticSpacing.space2),
                    )
                }
                section.destinations.forEach { destination ->
                    SideNavigationItem(destination = destination, selected = destination.key == selected, compact = compact, onClick = { onSelect(destination.key) })
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.brandRaised, modifier = Modifier.padding(top = MajesticSpacing.space2))
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = MajesticSpacing.space4, start = MajesticSpacing.space2),
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!compact) {
                Box(
                    modifier = Modifier.size(MajesticSizes.avatar).background(colors.brandRaised, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = initialsOf(employeeName), style = typography.label, color = colors.onBrand, maxLines = 1)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = employeeName, style = typography.label, color = colors.onBrand, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = employeeArea, style = typography.caption, color = colors.onBrandMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            MajesticIconButton(icon = MajesticIcons.logOut, contentDescription = stringResource(Res.string.logout), onClick = onLogOut, tint = colors.onBrandMuted)
        }
        version?.let {
            Text(
                text = it,
                style = typography.caption,
                color = colors.onBrandMuted,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = MajesticSpacing.space2, top = MajesticSpacing.space2),
            )
        }
    }
}

@Composable
private fun <T> SideNavigationItem(destination: NavigationDestination<T>, selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    val colors = MajesticTheme.colors
    val content = if (selected) colors.onBrand else colors.onBrandMuted
    val itemModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = MajesticSizes.control)
        .background(if (selected) colors.brandRaised else colors.brand, RoundedCornerShape(MajesticRadius.medium))
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
    if (compact) {
        Column(
            modifier = itemModifier.padding(vertical = MajesticSpacing.space2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MajesticIcon(icon = if (selected) destination.selectedIcon else destination.icon, contentDescription = null, tint = content)
                if (destination.badgeCount > 0) CountBadge(destination.badgeCount, Modifier.align(Alignment.TopEnd), destination.badgeUrgent)
            }
            Text(text = destination.label, style = MajesticTheme.typography.caption, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Row(
            modifier = itemModifier.padding(horizontal = MajesticSpacing.space3),
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MajesticIcon(icon = if (selected) destination.selectedIcon else destination.icon, contentDescription = null, tint = content)
            Text(text = destination.label, style = MajesticTheme.typography.label, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (destination.badgeCount > 0) CountBadge(destination.badgeCount, urgent = destination.badgeUrgent)
        }
    }
}

/** Switches between views of the same content without leaving the screen. They scroll if they do not fit. */
@Composable
fun MajesticTabs(tabs: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier,
        containerColor = colors.surfaceRaised.copy(alpha = 0f),
        contentColor = colors.primary,
        edgePadding = 0.dp,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = true),
                width = 24.dp,
                height = 3.dp,
                color = colors.primary,
            )
        },
        divider = { HorizontalDivider(thickness = 1.dp, color = colors.line) },
    ) {
        tabs.forEachIndexed { index, tab ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                selectedContentColor = colors.primary,
                unselectedContentColor = colors.inkMuted,
                text = { Text(text = tab, style = MajesticTheme.typography.label, maxLines = 1) },
            )
        }
    }
}
