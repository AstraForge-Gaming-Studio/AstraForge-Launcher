/*
 * AstraForge Launcher UI layer for PojavLauncher.
 * Ported from mirai-launcher- (Zalith Launcher 2 fork):
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/main/MiraiNavigationRail.kt
 *     (LauncherSection, MiraiNavigationRail, RailIconItem, AccountAvatarRailButton)
 * Account state comes from PojavAccountBridge instead of AccountsManager.currentAccountFlow.
 * Zalith Launcher 2 Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
 * Copyright (C) 2026 AstraForge Launcher contributors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package net.kdt.pojavlaunch.astraforge.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.BuildConfig
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeAccount
import net.kdt.pojavlaunch.astraforge.bridge.PojavAccountBridge
import net.kdt.pojavlaunch.astraforge.components.AstraForgeImageWell
import net.kdt.pojavlaunch.astraforge.components.bringFocusedItemIntoView
import net.kdt.pojavlaunch.astraforge.components.liquidGlass
import net.kdt.pojavlaunch.astraforge.theme.ASTRAFORGE_COMPACT_HEIGHT_THRESHOLD_DP
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeMetrics
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeRadii
import net.kdt.pojavlaunch.astraforge.guide.AstraForgeGuideState
import net.kdt.pojavlaunch.astraforge.guide.guideAnchor
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.astraforge.theme.ThemeMotion
import net.kdt.pojavlaunch.astraforge.theme.accentGlow
import net.kdt.pojavlaunch.astraforge.theme.accentRing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeThemeManager

/** Primary destinations kept visible while the AstraForge launcher is open. */
enum class LauncherSection {
    HOME,
    /** Dedicated AstraForge Client (Minecraft 1.16.5 Testing Edition · Liquid Crystal Clear). */
    ASTRAFORGE_CLIENT,
    MUSICS,
    LIBRARY,
    SERVERS,
    /** Friends, messages and parties - the social launcher, opened from Home and the rail. */
    SOCIALS,
    DISCOVER,
    OTHER_RELEASES,
    DOWNLOADS,
    CONTENT,
    FILES,
    LOGS,
    SETTINGS,
    /** The team page, between Settings and the account entry. */
    CONTRIBUTION,
    /** Team AstraForge modpacks, one press to install. Replaces the old Wallpapers rail entry. */
    MODPACKS,
    ACCOUNTS,
    ABOUT,
    /** Pages opened on top of a section (Mirai "Create New Instance", instance settings, account sign-in). */
    CREATE_INSTANCE,
    INSTANCE_EDITOR,
    /** Home utility destinations; Back returns to the dashboard. */
    QUICK_TOOLS,
    JAR_EXECUTION,
    INSTANCE_SELECTOR,
    ADD_ACCOUNT,
    OFFLINE_ACCOUNT,
    ASTRAFORGE_ACCOUNT,
    /** One team member's page, opened from Contribution. */
    CONTRIBUTION_DETAIL
}

@Composable
fun AstraForgeNavigationRail(
    selectedSection: LauncherSection,
    onNavigate: (LauncherSection) -> Unit,
    onCreateInstance: () -> Unit,
    onOpenProfile: () -> Unit = { onNavigate(LauncherSection.SOCIALS) },
    modifier: Modifier = Modifier
) {
    val account = PojavAccountBridge.current
    val scrollState = rememberScrollState()
    val activeAccent = AstraForgeThemeManager.currentAccent()
    val configuration = LocalConfiguration.current
    // Short screens (landscape phones): tighten the rail so every entry stays visible.
    val compactRail = configuration.screenHeightDp < ASTRAFORGE_COMPACT_HEIGHT_THRESHOLD_DP
    val expandedRail = configuration.screenWidthDp >= 900 && !compactRail
    val railShape = if (expandedRail) RoundedCornerShape(AstraForgeRadii.panelSmall) else CircleShape

    Row(modifier = modifier.fillMaxHeight()) {
        Surface(
            modifier = Modifier
                .width(if (expandedRail) AstraForgeMetrics.desktopNavigationDrawerWidth else AstraForgeMetrics.navigationRailWidth)
                .fillMaxHeight()
                .padding(start = if (expandedRail) AstraForgeSpacing.smPlus else 2.dp, end = AstraForgeSpacing.xs, top = AstraForgeSpacing.smPlus, bottom = AstraForgeSpacing.smPlus)
                .liquidGlass(shape = railShape, tint = AstraForgeSurface.glassTint, strength = 0.94f, elevation = AstraForgeMetrics.glassRailElevation),
            shape = railShape,
            color = if (expandedRail) AstraForgeSurface.panel.copy(alpha = 0.96f) else Color.Transparent,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = if (expandedRail) AstraForgeSpacing.smPlus else AstraForgeSpacing.zero)
                    .padding(vertical = if (compactRail) AstraForgeSpacing.xs else AstraForgeSpacing.smPlus),
                horizontalAlignment = if (expandedRail) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactRail) AstraForgeSpacing.xs else AstraForgeSpacing.sm)
            ) {
                // AstraForge monogram and wordmark establish a persistent brand anchor.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AstraForgeRadii.panelSmall))
                        .bringFocusedItemIntoView()
                        .clickable(role = Role.Button) { onNavigate(LauncherSection.HOME) }
                        .semantics { contentDescription = "AstraForge Home" }
                        .padding(horizontal = if (expandedRail) AstraForgeSpacing.xs else 0.dp, vertical = AstraForgeSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (expandedRail) Arrangement.spacedBy(AstraForgeSpacing.smPlus) else Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compactRail) 32.dp else 38.dp)
                            .clip(RoundedCornerShape(AstraForgeRadii.control))
                            .background(activeAccent.copy(alpha = 0.12f))
                            .liquidGlass(
                                shape = RoundedCornerShape(AstraForgeRadii.control),
                                tint = activeAccent,
                                strength = 0.82f,
                                elevation = AstraForgeMetrics.glassSubtleElevation
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_astraforge_mark),
                            contentDescription = "AstraForge",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(if (compactRail) 20.dp else 24.dp)
                        )
                    }
                    if (expandedRail) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(text = "ASTRAFORGE", fontSize = 12.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.ExtraBold, color = AstraForgeSurface.textPrimary)
                            Text(text = "LAUNCHER", fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold, color = activeAccent)
                        }
                    }
                }

                Spacer(Modifier.height(if (compactRail) AstraForgeSpacing.zero else AstraForgeSpacing.xs))
                NavigationGroupLabel("LAUNCHER", expandedRail)
                RailIconItem(R.drawable.astraforge_ic_home_filled, stringResource(R.string.astraforge_nav_home),
                    selectedSection == LauncherSection.HOME, activeAccent, expandedRail, compactRail) { onNavigate(LauncherSection.HOME) }
                if (expandedRail) {
                    AccountAvatarRailButton(
                        account = account,
                        selected = selectedSection == LauncherSection.ACCOUNTS || selectedSection == LauncherSection.ADD_ACCOUNT || selectedSection == LauncherSection.OFFLINE_ACCOUNT,
                        expanded = true,
                        compact = false,
                        onClick = { onNavigate(LauncherSection.ACCOUNTS) }
                    )
                    RailIconItem(R.drawable.astraforge_ic_videogame_asset_outlined, "Instances",
                        librarySelected(selectedSection), activeAccent, expandedRail, compactRail) {
                        onNavigate(LauncherSection.LIBRARY)
                    }
                }
                RailIconItem(R.drawable.astraforge_ic_client_crystal, "AstraForge Client",
                    selectedSection == LauncherSection.ASTRAFORGE_CLIENT, activeAccent, expandedRail, compactRail) { onNavigate(LauncherSection.ASTRAFORGE_CLIENT) }
                RailIconItem(R.drawable.astraforge_ic_add, stringResource(R.string.create_instance),
                    selectedSection == LauncherSection.CREATE_INSTANCE, activeAccent, expandedRail, compactRail,
                    onClick = onCreateInstance, guideKey = AstraForgeGuideState.CREATE)
                NavigationGroupLabel("PLAY & EXPLORE", expandedRail)
                RailIconItem(R.drawable.astraforge_ic_music_note, "Music's",
                    selectedSection == LauncherSection.MUSICS, activeAccent, expandedRail, compactRail,
                    onClick = { onNavigate(LauncherSection.MUSICS) })
                RailIconItem(R.drawable.astraforge_ic_sports_esports_outlined, "Servers",
                    selectedSection == LauncherSection.SERVERS, activeAccent, expandedRail, compactRail) { onNavigate(LauncherSection.SERVERS) }
                // Socials keeps a dedicated rail on compact layouts; the wide drawer exposes it
                // here so the main navigation remains self-contained.
                RailIconItem(R.drawable.astraforge_ic_public, stringResource(R.string.astraforge_nav_discover),
                    discoverSelected(selectedSection), activeAccent, expandedRail, compactRail) { onNavigate(LauncherSection.DISCOVER) }
                RailIconItem(R.drawable.astraforge_ic_rocket_launch_filled, "Other releases",
                    selectedSection == LauncherSection.OTHER_RELEASES, activeAccent, expandedRail, compactRail) { onNavigate(LauncherSection.OTHER_RELEASES) }
                RailIconItem(R.drawable.astraforge_ic_archive_filled, "Modpacks",
                    selectedSection == LauncherSection.MODPACKS, activeAccent, expandedRail, compactRail,
                    guideKey = AstraForgeGuideState.MODPACKS) { onNavigate(LauncherSection.MODPACKS) }

                HorizontalDivider(
                    modifier = if (expandedRail) Modifier.fillMaxWidth().padding(horizontal = AstraForgeSpacing.xs, vertical = AstraForgeSpacing.xxs)
                        else Modifier.width(28.dp).padding(vertical = AstraForgeSpacing.xxs),
                    color = AstraForgeSurface.borderSoft
                )
                NavigationGroupLabel("TOOLS & TEAM", expandedRail)

                // On compact layouts the utility destinations stay on the right rail; the expanded
                // desktop drawer collects them here so navigation matches the reference's single
                // labeled sidebar.
                if (selectedSection != LauncherSection.HOME || expandedRail) {
                    RailIconItem(R.drawable.astraforge_ic_settings_filled, stringResource(R.string.astraforge_nav_settings),
                        settingsSelected(selectedSection), activeAccent, expandedRail, compactRail,
                        onClick = { onNavigate(LauncherSection.SETTINGS) }, guideKey = AstraForgeGuideState.SETTINGS)
                }

                RailIconItem(R.drawable.astraforge_ic_group_outlined, stringResource(R.string.astraforge_nav_contribution),
                    selectedSection == LauncherSection.CONTRIBUTION || selectedSection == LauncherSection.CONTRIBUTION_DETAIL,
                    activeAccent, expandedRail, compactRail) { onNavigate(LauncherSection.CONTRIBUTION) }

                if (selectedSection != LauncherSection.HOME && !expandedRail) {
                    AccountAvatarRailButton(
                        account = account,
                        selected = selectedSection == LauncherSection.ACCOUNTS || selectedSection == LauncherSection.ADD_ACCOUNT || selectedSection == LauncherSection.OFFLINE_ACCOUNT,
                        expanded = expandedRail,
                        compact = compactRail,
                        onClick = { onNavigate(LauncherSection.ACCOUNTS) }
                    )
                }

                if (expandedRail) {
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = AstraForgeSpacing.xs),
                        color = AstraForgeSurface.borderSoft
                    )
                    NavigationGroupLabel("TOOLS", expandedRail)
                    RailIconItem(R.drawable.astraforge_ic_person_outlined, "Socials",
                        selectedSection == LauncherSection.SOCIALS, activeAccent, expandedRail, compactRail) {
                        onOpenProfile()
                    }
                    RailIconItem(R.drawable.astraforge_ic_build_outlined, "Quick Tools",
                        selectedSection == LauncherSection.QUICK_TOOLS, activeAccent, expandedRail, compactRail) {
                        onNavigate(LauncherSection.QUICK_TOOLS)
                    }
                    RailIconItem(R.drawable.astraforge_ic_java, "Jar Execution",
                        selectedSection == LauncherSection.JAR_EXECUTION, activeAccent, expandedRail, compactRail) {
                        onNavigate(LauncherSection.JAR_EXECUTION)
                    }
                    RailIconItem(R.drawable.astraforge_ic_videogame_asset_outlined, "Version selector",
                        selectedSection == LauncherSection.INSTANCE_SELECTOR, activeAccent, expandedRail, compactRail) {
                        onNavigate(LauncherSection.INSTANCE_SELECTOR)
                    }
                    RailIconItem(R.drawable.astraforge_ic_folder_outlined, "Files",
                        selectedSection == LauncherSection.FILES, activeAccent, expandedRail, compactRail) {
                        onNavigate(LauncherSection.FILES)
                    }
                    RailIconItem(R.drawable.astraforge_ic_description_outlined, "Logs",
                        selectedSection == LauncherSection.LOGS, activeAccent, expandedRail, compactRail) {
                        onNavigate(LauncherSection.LOGS)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onNavigate(LauncherSection.ABOUT) },
                        shape = RoundedCornerShape(AstraForgeRadii.cardSmall),
                        color = AstraForgeSurface.panelTrack,
                        border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
                    ) {
                        Column(Modifier.padding(horizontal = AstraForgeSpacing.md, vertical = AstraForgeSpacing.smPlus)) {
                            Text("INSTALLED VERSION", color = AstraForgeSurface.textMuted, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                            Text("AstraForge Launcher v${BuildConfig.VERSION_NAME}", color = AstraForgeSurface.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("About this build", color = activeAccent, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Compact-screen utility rail. Wide screens fold these destinations into the labeled drawer,
 * keeping the dashboard content wide while retaining every route. */
@Composable
fun AstraForgeHomeUtilityRail(
    selectedSection: LauncherSection,
    onNavigate: (LauncherSection) -> Unit,
    onOpenProfile: () -> Unit,
    onQuickTools: () -> Unit,
    onInstances: () -> Unit,
    modifier: Modifier = Modifier
) {
    val account = PojavAccountBridge.current
    val activeAccent = AstraForgeThemeManager.currentAccent()
    val scrollState = rememberScrollState()
    val configuration = LocalConfiguration.current
    val compactRail = configuration.screenHeightDp < ASTRAFORGE_COMPACT_HEIGHT_THRESHOLD_DP
    val expandedRail = configuration.screenWidthDp >= 900 && !compactRail

    Surface(
        modifier = modifier
            .width(if (expandedRail) AstraForgeMetrics.expandedNavigationRailWidth else AstraForgeMetrics.navigationRailWidth)
            .fillMaxHeight()
            .padding(start = AstraForgeSpacing.xs, end = 2.dp, top = AstraForgeSpacing.smPlus, bottom = AstraForgeSpacing.smPlus)
            .liquidGlass(shape = CircleShape, tint = AstraForgeSurface.glassTint, strength = 0.94f, elevation = AstraForgeMetrics.glassRailElevation),
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(vertical = if (compactRail) AstraForgeSpacing.xs else AstraForgeSpacing.smPlus),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactRail) AstraForgeSpacing.xs else AstraForgeSpacing.sm)
        ) {
            RailIconItem(
                R.drawable.astraforge_ic_settings_filled,
                stringResource(R.string.astraforge_nav_settings),
                settingsSelected(selectedSection), activeAccent, expandedRail, compactRail,
                guideKey = AstraForgeGuideState.SETTINGS
            ) { onNavigate(LauncherSection.SETTINGS) }
            RailIconItem(
                R.drawable.astraforge_ic_person_outlined,
                "Profile",
                selectedSection == LauncherSection.SOCIALS,
                activeAccent, expandedRail, compactRail
            ) { onOpenProfile() }
            AccountAvatarRailButton(
                account = account,
                selected = selectedSection == LauncherSection.ACCOUNTS ||
                    selectedSection == LauncherSection.ADD_ACCOUNT ||
                    selectedSection == LauncherSection.OFFLINE_ACCOUNT,
                expanded = expandedRail,
                compact = compactRail,
                onClick = { onNavigate(LauncherSection.ACCOUNTS) }
            )

            HorizontalDivider(
                modifier = Modifier.width(28.dp).padding(vertical = AstraForgeSpacing.xxs),
                color = AstraForgeSurface.borderSoft
            )

            RailIconItem(
                R.drawable.astraforge_ic_build_outlined,
                "Quick Tools",
                selectedSection == LauncherSection.QUICK_TOOLS,
                activeAccent, expandedRail, compactRail
            ) { onQuickTools() }
            RailIconItem(
                R.drawable.astraforge_ic_java,
                "Jar Execution",
                selectedSection == LauncherSection.JAR_EXECUTION,
                activeAccent, expandedRail, compactRail
            ) { onNavigate(LauncherSection.JAR_EXECUTION) }
            RailIconItem(
                R.drawable.astraforge_ic_videogame_asset_outlined,
                "Instances",
                selectedSection == LauncherSection.INSTANCE_SELECTOR || librarySelected(selectedSection),
                activeAccent, expandedRail, compactRail,
                guideKey = AstraForgeGuideState.LIBRARY
            ) { onInstances() }
            RailIconItem(
                R.drawable.astraforge_ic_music_note,
                "Music's",
                selectedSection == LauncherSection.MUSICS, activeAccent, expandedRail, compactRail
            ) { onNavigate(LauncherSection.MUSICS) }
            RailIconItem(
                R.drawable.astraforge_ic_sports_esports_outlined,
                "Servers",
                selectedSection == LauncherSection.SERVERS,
                activeAccent, expandedRail, compactRail
            ) { onNavigate(LauncherSection.SERVERS) }
            RailIconItem(
                R.drawable.astraforge_ic_public,
                stringResource(R.string.astraforge_nav_discover),
                discoverSelected(selectedSection), activeAccent, expandedRail, compactRail
            ) { onNavigate(LauncherSection.DISCOVER) }
            RailIconItem(
                R.drawable.astraforge_ic_folder_outlined,
                "Files",
                selectedSection == LauncherSection.FILES,
                activeAccent, expandedRail, compactRail
            ) { onNavigate(LauncherSection.FILES) }
            RailIconItem(
                R.drawable.astraforge_ic_description_outlined,
                "Logs",
                selectedSection == LauncherSection.LOGS, activeAccent, expandedRail, compactRail
            ) { onNavigate(LauncherSection.LOGS) }
        }
    }
}

@Composable
private fun NavigationGroupLabel(label: String, expanded: Boolean) {
    if (expanded) {
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth().padding(start = AstraForgeSpacing.smPlus, top = AstraForgeSpacing.xs),
            color = AstraForgeSurface.textMuted,
            fontSize = 9.sp,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun librarySelected(section: LauncherSection): Boolean =
    section == LauncherSection.LIBRARY || section == LauncherSection.INSTANCE_EDITOR || section == LauncherSection.CONTENT

private fun discoverSelected(section: LauncherSection): Boolean =
    section == LauncherSection.DISCOVER || section == LauncherSection.DOWNLOADS

/**
 * Settings is one destination with several tabs, so its rail entry stays highlighted on every tab.
 * The former Wallpapers entry had to share the highlight with it; that entry is gone, so the
 * pairing is now simply "Settings is selected whenever Settings is open".
 */
private fun settingsSelected(section: LauncherSection): Boolean =
    section == LauncherSection.SETTINGS || section == LauncherSection.ABOUT

@Composable
private fun RailIconItem(
    iconRes: Int,
    label: String,
    selected: Boolean,
    accentColor: Color,
    expanded: Boolean,
    compact: Boolean,
    /** Names this item for the first-run guide, so the tour can point at it. */
    guideKey: String? = null,
    onClick: () -> Unit
) {
    // The selected item uses the current theme accent; icon, fill and border update together.
    val selectedContentColor = MaterialTheme.colorScheme.onPrimary
    // With the animated theme on, the selected item's accent breathes and carries a glow. Off, it
    // is the identical flat accent as before - and no animation is started for unselected items.
    val motionOn = ThemeMotion.rememberEnabled()
    val liveAccent = ThemeMotion.rememberPulse(accentColor, selected, motionOn)
    val containerColor by animateColorAsState(
        targetValue = if (selected) liveAccent else AstraForgeSurface.panel,
        animationSpec = tween(140),
        label = "railContainerColor"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) selectedContentColor else AstraForgeSurface.textSecondary,
        animationSpec = tween(140),
        label = "railIconTint"
    )
    val itemWidth = when {
        expanded -> 64.dp
        compact -> 36.dp
        else -> 44.dp
    }
    val itemHeight = when {
        expanded -> 40.dp
        compact -> 36.dp
        else -> 42.dp
    }
    val itemShape = RoundedCornerShape(AstraForgeRadii.control)
    Box(
        modifier = Modifier
            .then(if (guideKey != null) Modifier.guideAnchor(guideKey) else Modifier)
            .then(if (expanded) Modifier.fillMaxWidth().height(itemHeight) else Modifier.size(width = itemWidth, height = itemHeight))
            .clip(itemShape)
            .background(containerColor)
            .accentGlow(liveAccent, selected, motionOn)
            .accentRing(liveAccent, itemShape, selected, motionOn, AstraForgeSpacing.hairline)
            .border(BorderStroke(AstraForgeSpacing.hairline, if (selected) liveAccent else AstraForgeSurface.borderSoft), itemShape)
            .bringFocusedItemIntoView()
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        if (expanded) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = AstraForgeSpacing.smPlus),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
            ) {
                Icon(painter = painterResource(iconRes), contentDescription = label, tint = iconTint, modifier = Modifier.size(19.dp))
                Text(
                    text = label,
                    color = if (selected) iconTint else AstraForgeSurface.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Icon(painter = painterResource(iconRes), contentDescription = label, tint = iconTint, modifier = Modifier.size(if (compact) 18.dp else 21.dp))
        }
    }
}

@Composable
private fun AccountAvatarImage(
    account: AstraForgeAccount?,
    selected: Boolean,
    activeAccent: Color,
    ringColor: Color,
    compact: Boolean
) {
    Box(
        modifier = Modifier
            .size(if (compact) 32.dp else 36.dp)
            .clip(CircleShape)
            .background(AstraForgeSurface.panel)
            .liquidGlass(shape = CircleShape, tint = activeAccent, strength = if (selected) 0.82f else 0.34f, elevation = AstraForgeMetrics.glassSelectedElevation)
            .border(width = if (selected) 2.dp else AstraForgeSpacing.hairline, color = ringColor, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AstraForgeImageWell(
            image = account?.face,
            fallback = R.drawable.astraforge_head_steve,
            size = if (compact) 26.dp else 30.dp,
            radius = 15.dp
        )
    }
}

@Composable
private fun AccountAvatarRailButton(
    account: AstraForgeAccount?,
    selected: Boolean,
    expanded: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val activeAccent = AstraForgeThemeManager.currentAccent()
    val ringColor by animateColorAsState(
        targetValue = if (selected) activeAccent else AstraForgeSurface.borderSoft,
        animationSpec = tween(150),
        label = "accountAvatarRing"
    )
    val accountsLabel = stringResource(R.string.astraforge_nav_accounts)
    Column(
        modifier = Modifier
            .then(if (expanded) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(AstraForgeRadii.panelSmall))
            .bringFocusedItemIntoView()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = account?.username ?: accountsLabel }
            .padding(if (expanded) AstraForgeSpacing.xs else AstraForgeSpacing.xs),
        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)
    ) {
        if (expanded) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)) {
                AccountAvatarImage(account, selected, activeAccent, ringColor, compact = false)
                Column {
                    Text(
                        text = account?.username ?: accountsLabel,
                        color = if (selected) AstraForgeSurface.textPrimary else AstraForgeSurface.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (account != null) "Minecraft account" else "Sign in or add account",
                        color = AstraForgeSurface.textMuted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            AccountAvatarImage(account, selected, activeAccent, ringColor, compact)
        }
    }
}
