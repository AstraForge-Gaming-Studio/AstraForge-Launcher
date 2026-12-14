/*
 * AstraForge Launcher UI layer for PojavLauncher.
 * Ported from mirai-launcher- (Zalith Launcher 2 fork):
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/main/MainScreen.kt
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/LauncherScreen.kt
 * The Navigation3 back stack is replaced by a section state + AnimatedContent; nested Pojav screens
 * (installers, login, gamepad remapper) are pushed on the fragment back stack.
 * Zalith Launcher 2 Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgePreferences
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeTransitionType
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeWindowInsets
import net.kdt.pojavlaunch.astraforge.bridge.PojavAccountBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavInstanceEditorBridge
import net.kdt.pojavlaunch.astraforge.components.AstraForgeBackground
import net.kdt.pojavlaunch.astraforge.discord.AstraForgeDiscordPresence
import net.kdt.pojavlaunch.astraforge.social.SocialBackend
import net.kdt.pojavlaunch.astraforge.festivals.FestivalEffectsHost
import net.kdt.pojavlaunch.astraforge.festivals.FestivalTitleText
import net.kdt.pojavlaunch.astraforge.festivals.rememberTodayFestivals
import net.kdt.pojavlaunch.astraforge.guide.AstraForgeGuideOverlay
import net.kdt.pojavlaunch.astraforge.guide.AstraForgeGuideState
import net.kdt.pojavlaunch.astraforge.guide.GuideRegistry
import net.kdt.pojavlaunch.astraforge.guide.LocalGuideRegistry
import net.kdt.pojavlaunch.astraforge.guide.rememberGuideSteps
import net.kdt.pojavlaunch.astraforge.theme.ASTRAFORGE_COMPACT_HEIGHT_THRESHOLD_DP
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeThemeManager
import net.kdt.pojavlaunch.astraforge.ui.screens.AboutScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.AccountsScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.AstraForgeAccountSetupScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.AddAccountScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.AstraForgeContribution
import net.kdt.pojavlaunch.astraforge.ui.screens.ContributionDetailScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.ContributionScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.ClientHubScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.ClientOwnerPage
import net.kdt.pojavlaunch.astraforge.ui.screens.CreateInstanceScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.DiscoverScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.FileManagerScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.HomeScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.InstanceEditorScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.InstanceSelectorScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.JarExecutionScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.QuickToolsScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.LibraryScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.MusicsScreen
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeInstallQueue
import net.kdt.pojavlaunch.astraforge.ui.screens.AstraForgeInstallPanel
import net.kdt.pojavlaunch.astraforge.ui.screens.AstraForgeInstallPill
import net.kdt.pojavlaunch.astraforge.ui.screens.LogScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.OfflineAccountScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.SettingsScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.ServersScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.SocialsScreen
import net.kdt.pojavlaunch.astraforge.ui.screens.SocialsNavigation
import net.kdt.pojavlaunch.astraforge.ui.screens.ModpacksScreen

@Composable
fun AstraForgeLauncherScreen(activity: FragmentActivity) {
    AstraForgeNav.init()
    val introPlaying = AstraForgeIntroState.active
    if (!introPlaying) {
        net.kdt.pojavlaunch.astraforge.ui.screens.FirstRunNotificationPopupHost(activity)
        net.kdt.pojavlaunch.astraforge.ui.screens.LauncherUpdateNoticeHost(activity)
    }
    val section = AstraForgeNav.section
    val configuration = LocalConfiguration.current
    val desktopDrawer = configuration.screenWidthDp >= 900 &&
        configuration.screenHeightDp >= ASTRAFORGE_COMPACT_HEIGHT_THRESHOLD_DP
    var clientOwnerPage by rememberSaveable { mutableStateOf(ClientOwnerPage.OWNERS) }
    val navigate: (LauncherSection) -> Unit = { target ->
        when (target) {
            LauncherSection.SETTINGS -> AstraForgeNav.navigate(LauncherSection.SETTINGS)
            LauncherSection.ABOUT -> {
                AstraForgeNav.settingsTab = AstraForgeNav.TAB_ABOUT
                AstraForgeNav.navigate(LauncherSection.SETTINGS)
            }
            // Opening the rail entry always lands on the team list, never on someone's page.
            LauncherSection.CONTRIBUTION -> {
                AstraForgeContribution.openedId = null
                AstraForgeNav.navigate(LauncherSection.CONTRIBUTION)
            }
            LauncherSection.ASTRAFORGE_CLIENT -> {
                clientOwnerPage = ClientOwnerPage.OWNERS
                AstraForgeNav.navigate(LauncherSection.ASTRAFORGE_CLIENT)
            }
            LauncherSection.DOWNLOADS -> AstraForgeNav.navigate(LauncherSection.DISCOVER)
            LauncherSection.CONTENT -> AstraForgeNav.navigate(LauncherSection.INSTANCE_EDITOR)
            else -> AstraForgeNav.navigate(target)
        }
    }
    val duration = AstraForgePreferences.transitionMillis()
    val transitionType = AstraForgePreferences.swapAnimateType
    val extent = AstraForgePreferences.extentScale()
    val festivals = rememberTodayFestivals()
    // The first-run tour: components register where they are, the overlay highlights them.
    // Wait until the first-time Notification ON/OFF popup has been answered so they never overlap.
    val guideRegistry = remember { GuideRegistry() }
    val guideSteps = rememberGuideSteps()
    val notificationPromptAnswered = AstraForgePreferences.notificationPromptShown
    LaunchedEffect(notificationPromptAnswered, introPlaying) {
        if (introPlaying || !notificationPromptAnswered) return@LaunchedEffect
        AstraForgeGuideState.startOnFirstRun()
        // The steps highlight things on the home page, so the tour brings you there rather than
        // starting on whichever section the launcher was left on.
        if (AstraForgeGuideState.running && AstraForgeNav.section != LauncherSection.HOME) {
            AstraForgeNav.navigate(LauncherSection.HOME)
        }
    }

    // Discord Rich Presence: the launcher is on screen, and it says which page you are on.
    // Lifecycle grace-period clear (5 minutes) on leaving the app is driven by LauncherActivity.onStart/onStop.
    LaunchedEffect(Unit) {
        AstraForgeDiscordPresence.attach(activity)
        net.kdt.pojavlaunch.astraforge.music.AstraForgeMusicController.attach(activity)
    }
    val activePartySnapshot = SocialBackend.parties
        .firstOrNull { !it.isExpired() }
        ?.let { "${it.id}:${it.memberCount}:${it.maxMembers}" }
    LaunchedEffect(section, activePartySnapshot) {
        AstraForgeDiscordPresence.inLauncher(section.name)
    }

    BackHandler(enabled = AstraForgeNav.canGoBack) { AstraForgeNav.back() }

    CompositionLocalProvider(LocalGuideRegistry provides guideRegistry) {
    AstraForgeBackground {
      FestivalEffectsHost(festivals = festivals, modifier = Modifier.fillMaxSize()) {
        // The wallpaper and the festival effects run to the edges of the display; the shell
        // itself stays clear of the camera cutout and of the system bars.
        Box(modifier = Modifier.fillMaxSize().padding(AstraForgeWindowInsets.padding())) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Socials has its own navigation. The utility rail at the far right stays in the
                // shell for every destination.
                if (section != LauncherSection.SOCIALS) {
                    AstraForgeNavigationRail(
                        selectedSection = section,
                        onNavigate = navigate,
                        onCreateInstance = { AstraForgeNav.navigate(LauncherSection.CREATE_INSTANCE) },
                        onOpenProfile = {
                            SocialsNavigation.requestMyProfile()
                            navigate(LauncherSection.SOCIALS)
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    AnimatedContent(
                        targetState = section,
                        transitionSpec = { sectionTransition(transitionType, duration, extent) },
                        label = "astraforgeSection"
                    ) { target ->
                        when (target) {
                            LauncherSection.OTHER_RELEASES -> net.kdt.pojavlaunch.astraforge.ui.screens.OtherReleasesScreen(activity, navigate)
                            LauncherSection.HOME -> HomeScreen(activity, navigate)
                            LauncherSection.QUICK_TOOLS -> QuickToolsScreen(activity, navigate)
                            LauncherSection.JAR_EXECUTION -> JarExecutionScreen(activity, navigate)
                            LauncherSection.INSTANCE_SELECTOR -> InstanceSelectorScreen(activity, navigate)
                            LauncherSection.ASTRAFORGE_CLIENT -> ClientHubScreen(activity, clientOwnerPage) { clientOwnerPage = it }
                            LauncherSection.MUSICS -> MusicsScreen(activity)
                            LauncherSection.LIBRARY -> LibraryScreen(activity)
                            LauncherSection.SERVERS -> ServersScreen(activity)
                            LauncherSection.MODPACKS -> ModpacksScreen(navigate)
                            LauncherSection.SOCIALS -> SocialsScreen(activity) { AstraForgeNav.finishTo(LauncherSection.HOME) }
                            LauncherSection.DISCOVER, LauncherSection.DOWNLOADS -> DiscoverScreen(activity, navigate)
                            LauncherSection.FILES -> FileManagerScreen(activity)
                            LauncherSection.LOGS -> LogScreen(activity)
                            LauncherSection.SETTINGS -> SettingsScreen(
                                activity = activity,
                                tabKey = AstraForgeNav.settingsTab,
                                onTabChanged = { AstraForgeNav.settingsTab = it }
                            )
                            LauncherSection.CONTRIBUTION -> ContributionScreen(onOpen = { member ->
                                AstraForgeContribution.openedId = member.id
                                AstraForgeNav.navigate(LauncherSection.CONTRIBUTION_DETAIL)
                            })
                            LauncherSection.CONTRIBUTION_DETAIL -> {
                                val member = AstraForgeContribution.byId(AstraForgeContribution.openedId)
                                if (member == null) {
                                    ContributionScreen(onOpen = { opened -> AstraForgeContribution.openedId = opened.id })
                                } else {
                                    ContributionDetailScreen(member = member, onBack = { AstraForgeNav.back() })
                                }
                            }
                            LauncherSection.ACCOUNTS -> AccountsScreen(activity)
                            LauncherSection.ASTRAFORGE_ACCOUNT -> AstraForgeAccountSetupScreen(activity) { AstraForgeNav.back() }
                            LauncherSection.ABOUT -> AboutScreen(activity)
                            LauncherSection.CREATE_INSTANCE -> CreateInstanceScreen(activity) {
                                AstraForgeNav.finishTo(LauncherSection.LIBRARY)
                            }
                            LauncherSection.INSTANCE_EDITOR, LauncherSection.CONTENT -> InstanceEditorScreen(activity) {
                                PojavInstanceEditorBridge.close()
                                AstraForgeNav.finishTo(LauncherSection.LIBRARY)
                            }
                            LauncherSection.ADD_ACCOUNT -> AddAccountScreen(
                                activity = activity,
                                onClose = { AstraForgeNav.finishTo(LauncherSection.ACCOUNTS) },
                                onOffline = { AstraForgeNav.navigate(LauncherSection.OFFLINE_ACCOUNT) }
                            )
                            LauncherSection.OFFLINE_ACCOUNT -> OfflineAccountScreen(
                                activity = activity,
                                onClose = { AstraForgeNav.navigate(LauncherSection.ADD_ACCOUNT) },
                                onCreated = { AstraForgeNav.finishTo(LauncherSection.ACCOUNTS) }
                            )
                        }
                    }

                    // Login progress bar, the AstraForge replacement for the bar drawn under Pojav's AccountSpinner.
                    val progress = PojavAccountBridge.loginProgress
                    if (progress < 1f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = AstraForgeSpacing.lg),
                            color = if (PojavAccountBridge.loginError) AstraForgeSurface.danger else AstraForgeThemeManager.currentAccent(),
                            trackColor = Color.Transparent
                        )
                    }
                }
                // Keep Home's utility shortcuts pinned to the launcher shell so they remain
                // available while any destination from this rail is open.
                if ((!desktopDrawer && section != LauncherSection.HOME) || section == LauncherSection.SOCIALS) {
                    AstraForgeHomeUtilityRail(
                        selectedSection = section,
                        onNavigate = navigate,
                        onOpenProfile = {
                            SocialsNavigation.requestMyProfile()
                            navigate(LauncherSection.SOCIALS)
                        },
                        onQuickTools = { navigate(LauncherSection.QUICK_TOOLS) },
                        onInstances = { navigate(LauncherSection.INSTANCE_SELECTOR) }
                    )
                }
            }

            FestivalTitleText(
                festivals = festivals,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = AstraForgeSpacing.xs, end = AstraForgeSpacing.lg)
            )

            // Live join toast ("Marie started 1.21.4 · Join?") from Supabase Realtime presence.
            net.kdt.pojavlaunch.astraforge.social.SocialBackend.activeJoinToast?.let { toast ->
                net.kdt.pojavlaunch.astraforge.ui.screens.SocialJoinToastBanner(
                    toast = toast,
                    onJoin = {
                        net.kdt.pojavlaunch.astraforge.social.SocialBackend.dismissJoinToast()
                        val party = toast.partyId?.let { pid ->
                            net.kdt.pojavlaunch.astraforge.social.SocialBackend.parties.firstOrNull { it.id == pid }
                        }
                        net.kdt.pojavlaunch.astraforge.bridge.PojavLaunchBridge.joinSocialSession(
                            activity = activity,
                            mcVersion = party?.mcVersion ?: toast.mcVersion,
                            loaderName = party?.loader ?: toast.loader,
                            instanceHint = party?.instanceName,
                            modpackSource = party?.modpackSource,
                            modpackId = party?.modpackId,
                            modpackIconUrl = party?.modpackIconUrl,
                            serverAddress = party?.serverAddress ?: toast.serverAddress,
                            onNavigate = navigate
                        )
                    },
                    onDismiss = { net.kdt.pojavlaunch.astraforge.social.SocialBackend.dismissJoinToast() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = AstraForgeSpacing.md)
                )
            }

            // Installs outlive the page that started them, so their two surfaces live here: the
            // panel with the progress bars, and the pill it collapses into when minimized.
            if (AstraForgeInstallQueue.visible) {
                if (AstraForgeInstallQueue.panelOpen) {
                    AstraForgeInstallPanel(onMinimize = { AstraForgeInstallQueue.minimizePanel() })
                } else {
                    AstraForgeInstallPill(
                        onExpand = { AstraForgeInstallQueue.openPanel() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(AstraForgeSpacing.lg)
                    )
                }
            }

            // Drawn last so it sits above the rail, the pages and the install panel. Only on the
            // home page: the steps highlight things that live there.
            if (AstraForgeGuideState.running && section == LauncherSection.HOME) {
                key(AstraForgeGuideState.runId) {
                    AstraForgeGuideOverlay(
                        steps = guideSteps,
                        onFinished = { AstraForgeGuideState.finish() }
                    )
                }
            }
        }
      }
    }
    }
}

/**
 * Section transition for the AstraForge "launcherSwapAnimateType" setting
 * (mirai utils/animation/TransitionAnimationType.kt, ui/screens/_Navigation.kt):
 * CLOSE snaps, JELLY_BOUNCE scales in on a low-stiffness spring, BOUNCE rises on a bouncy spring,
 * SLICE_IN slides in from the side. "launcherAnimateExtent" scales the travel distance.
 */
private fun AnimatedContentTransitionScope<LauncherSection>.sectionTransition(
    type: AstraForgeTransitionType,
    duration: Int,
    extent: Float
): ContentTransform {
    if (duration == 0 || type == AstraForgeTransitionType.CLOSE) {
        return fadeIn(snap()) togetherWith fadeOut(snap())
    }
    val exit = fadeOut(tween((duration * 0.75f).toInt().coerceAtLeast(80), easing = FastOutSlowInEasing))
    val forward = targetState.ordinal >= initialState.ordinal
    return when (type) {
        AstraForgeTransitionType.JELLY_BOUNCE -> (fadeIn(tween(duration)) +
            scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                initialScale = 1f - 0.08f * extent)) togetherWith exit
        AstraForgeTransitionType.BOUNCE -> (fadeIn(tween(duration)) +
            slideInVertically(spring<IntOffset>(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow)) {
                (it / 10 * extent).toInt()
            }) togetherWith exit
        AstraForgeTransitionType.SLICE_IN -> (fadeIn(tween(duration)) +
            slideInHorizontally(tween(duration, easing = FastOutSlowInEasing)) {
                val distance = (it / 6 * extent).toInt()
                if (forward) distance else -distance
            }) togetherWith exit
        AstraForgeTransitionType.CLOSE -> fadeIn(snap()) togetherWith fadeOut(snap())
    }
}
