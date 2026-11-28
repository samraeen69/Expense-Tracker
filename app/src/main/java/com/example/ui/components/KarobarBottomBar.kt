package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.viewmodel.MainTab

private data class NavDestinationSpec(
    val tab: MainTab,
    val labelRes: Int,
    val neLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NavDestinations = listOf(
    NavDestinationSpec(
        tab = MainTab.HOME,
        labelRes = R.string.nav_home,
        neLabel = "गृह",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    NavDestinationSpec(
        tab = MainTab.LEDGER,
        labelRes = R.string.nav_ledger,
        neLabel = "हिसाब",
        selectedIcon = Icons.Rounded.Sort,
        unselectedIcon = Icons.Outlined.Sort,
        testTag = "nav_ledger",
    ),
    NavDestinationSpec(
        tab = MainTab.GOALS,
        labelRes = R.string.nav_goals,
        neLabel = "लक्ष्य",
        selectedIcon = Icons.Rounded.TrackChanges,
        unselectedIcon = Icons.Outlined.TrackChanges,
        testTag = "nav_goals",
    ),
    NavDestinationSpec(
        tab = MainTab.PROFILE,
        labelRes = R.string.nav_profile,
        neLabel = "प्रोफाइल",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile",
    ),
)

/**
 * Floating pill navigation bar matching Screen 3's exact capsule silhouette and 4 icons
 * (Home, Ledger lines, Target Goals, Profile), safely inset above system navigation bars.
 */
@Composable
fun KarobarFloatingBottomBar(
    selectedTab: MainTab,
    isNepaliMode: Boolean,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                ),
            shape = RoundedCornerShape(50),
            color = karobarColors.floatingNav,
            tonalElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavDestinations.forEach { dest ->
                    val selected = dest.tab == selectedTab
                    val label = if (isNepaliMode) dest.neLabel else stringResource(dest.labelRes)
                    val tint by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        },
                        label = "navTint",
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                        },
                        label = "navPill",
                    )
                    val indicatorScale by animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "navDot",
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .testTag(dest.testTag)
                                .clip(RoundedCornerShape(24.dp))
                                .background(pillBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    role = Role.Tab,
                                    onClick = { onSelectTab(dest.tab) },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .height(3.dp)
                                    .width(18.dp)
                                    .graphicsLayer {
                                        scaleX = indicatorScale
                                        alpha = indicatorScale
                                    }
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Canonical NavigationRail for Medium / Expanded tablet & foldable screens.
 */
@Composable
fun KarobarNavigationRail(
    selectedTab: MainTab,
    isNepaliMode: Boolean,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    NavigationRail(
        modifier = modifier,
        containerColor = karobarColors.floatingNav,
        header = {
            KarobarBrandLockup(
                color = MaterialTheme.colorScheme.primary,
                karoSize = 18.sp,
                barSize = 10.sp,
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
            )
        },
    ) {
        Spacer(modifier = Modifier.weight(1f))
        NavDestinations.forEach { dest ->
            val selected = dest.tab == selectedTab
            val label = if (isNepaliMode) dest.neLabel else stringResource(dest.labelRes)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(dest.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label,
                    )
                },
                label = { Text(label) },
                modifier = Modifier.testTag(dest.testTag),
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                ),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
