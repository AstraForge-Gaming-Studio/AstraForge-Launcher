/*
 * AstraForge Launcher UI layer for PojavLauncher.
 * Ported from mirai-launcher- (Zalith Launcher 2 fork):
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/LauncherScreen.kt
 *     (LauncherScreen, ActionMenuCardContent, VersionsContent)
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/home/MiraiHomeDashboard.kt
 *     (MiraiHomeDashboard, WideHomeDashboard, CompactHomeDashboard, LiquidHomeHero, ActiveWorldPanel,
 *      TaskSummaryPanel, RecentWorldsPanel, RecentWorldRow, QuickToolsPanel, HomeToolAction)
 * Data comes from PojavInstanceBridge / PojavAccountBridge / PojavTaskBridge; PLAY goes through PojavLaunchBridge.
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

package net.kdt.pojavlaunch.astraforge.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgePreferences
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeLauncherUiStyle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import net.kdt.pojavlaunch.BuildConfig
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeInstance
import net.kdt.pojavlaunch.astraforge.bridge.LauncherUpdater
import net.kdt.pojavlaunch.astraforge.bridge.GameDownloadTarget
import net.kdt.pojavlaunch.astraforge.bridge.PojavAccountBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavInstanceBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavLaunchBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavNavigator
import net.kdt.pojavlaunch.astraforge.bridge.PojavTaskBridge
import net.kdt.pojavlaunch.astraforge.components.AstraForgeImageWell
import net.kdt.pojavlaunch.astraforge.components.AstraForgeSkinPreview3D
import net.kdt.pojavlaunch.astraforge.components.MetaPill
import net.kdt.pojavlaunch.astraforge.components.QuickActionTile
import net.kdt.pojavlaunch.astraforge.components.QuietEmptyState
import net.kdt.pojavlaunch.astraforge.components.liquidGlass
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeMetrics
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeRadii
import net.kdt.pojavlaunch.astraforge.guide.AstraForgeGuideState
import net.kdt.pojavlaunch.astraforge.guide.guideAnchor
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeThemeManager
import net.kdt.pojavlaunch.astraforge.ui.AstraForgeNav
import net.kdt.pojavlaunch.astraforge.ui.LauncherSection
import net.kdt.pojavlaunch.contracts.OpenDocumentWithExtension
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/** Degrees of doll rotation per pixel of horizontal drag (mirai LauncherScreen). */
private const val DOLL_DRAG_DEG_PER_PX = 0.45f
private const val DOLL_FLING_FRICTION = 5f
private const val DOLL_FLING_MIN_VELOCITY = 60f
private const val DOLL_FLING_STOP_VELOCITY = 20f

/**
 * "Fabric 1.16.5" - the loader and the version of the game it runs, never the loader's own
 * version. A loader id ("fabric-loader-0.16.10-1.16.5") carries both numbers, and the first one is
 * the loader's, so the Minecraft version has to be picked by shape: see
 * [GameDownloadTarget.minecraftVersionIn].
 */
private fun instanceVersionLabel(versionId: String, vanilla: String): String {
    val mcVersion = GameDownloadTarget.minecraftVersionIn(versionId) ?: versionId
    val loader = loaderLabel(versionId, vanilla)
    return if (loader == vanilla) mcVersion else "$loader $mcVersion"
}

private class HomeActions(
    val play: () -> Unit,
    val playInstance: (AstraForgeInstance) -> Unit,
    val select: (AstraForgeInstance) -> Unit,
    val edit: (AstraForgeInstance) -> Unit,
    val create: () -> Unit,
    val socials: () -> Unit,
    val explore: () -> Unit,
    val library: () -> Unit,
    val files: () -> Unit,
    val controls: () -> Unit,
    val runJar: () -> Unit,
    val shareLogs: () -> Unit,
    val gamepad: () -> Unit,
    val content: () -> Unit,
    val downloads: () -> Unit,
    val fileManager: () -> Unit,
    val logs: () -> Unit,
    val accounts: () -> Unit,
    val settings: () -> Unit,
    val astraforgeAccount: () -> Unit,
    val repository: () -> Unit,
    val discord: () -> Unit,
    val quickTools: () -> Unit,
    val instanceSelector: () -> Unit
)

@Composable
fun HomeScreen(activity: FragmentActivity, navigate: (LauncherSection) -> Unit) {
    LaunchedEffect(Unit) {
        PojavAccountBridge.ensureLoaded()
        net.kdt.pojavlaunch.astraforge.bridge.LauncherUpdateNotices.checkIfDue()
    }
    val instances = PojavInstanceBridge.instances
    val selected = PojavInstanceBridge.selected
    val jarLauncher = rememberLauncherForActivityResult(OpenDocumentWithExtension("jar")) { uri ->
        if (uri != null) PojavNavigator.runJar(activity, uri)
    }
    val actions = HomeActions(
        play = { PojavLaunchBridge.play(activity) },
        playInstance = { instance ->
            PojavInstanceBridge.select(instance)
            PojavLaunchBridge.play(activity)
        },
        select = { PojavInstanceBridge.select(it) },
        edit = { PojavInstanceBridge.edit(activity, it) },
        create = { AstraForgeNav.navigate(LauncherSection.CREATE_INSTANCE) },
        socials = { navigate(LauncherSection.SOCIALS) },
        explore = { navigate(LauncherSection.DISCOVER) },
        library = { navigate(LauncherSection.LIBRARY) },
        files = { PojavInstanceBridge.openGameDirectory(activity) },
        controls = { PojavNavigator.openCustomControls(activity) },
        runJar = { if (PojavNavigator.canRunJar(activity)) jarLauncher.launch(null) },
        shareLogs = { PojavNavigator.shareLogs(activity) },
        gamepad = { PojavNavigator.openGamepadMapper(activity) },
        content = {
            selected?.let { PojavInstanceBridge.edit(activity, it) } ?: navigate(LauncherSection.LIBRARY)
        },
        downloads = { navigate(LauncherSection.DISCOVER) },
        fileManager = { navigate(LauncherSection.FILES) },
        logs = { navigate(LauncherSection.LOGS) },
        accounts = { navigate(LauncherSection.ACCOUNTS) },
        settings = { navigate(LauncherSection.SETTINGS) },
        astraforgeAccount = { AstraForgeNav.navigate(LauncherSection.ASTRAFORGE_ACCOUNT) },
        repository = { PojavNavigator.openUrl(activity, "https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher") },
        discord = { PojavNavigator.openDiscord(activity) },
        quickTools = { navigate(LauncherSection.QUICK_TOOLS) },
        instanceSelector = { navigate(LauncherSection.INSTANCE_SELECTOR) }
    )

    // Dashboard is the data-first Home; Character is the optional 3D skin layout. The layout
    // preference remains live Compose state and is changed from Settings, not a large banner that
    // steals the home page's first row.
    if (AstraForgePreferences.uiStyle == AstraForgeLauncherUiStyle.PREMIUM) {
        val accent = AstraForgeThemeManager.currentAccent()
        val taskCount = PojavTaskBridge.taskCount
        val recent = remember(instances, selected) {
            instances.filterNot { it == selected }.take(8).ifEmpty { instances.take(8) }
        }
        ClassicHomeDashboard(
            activity = activity,
            selected = selected,
            recent = recent,
            count = instances.size,
            accent = accent,
            taskCount = taskCount,
            actions = actions
        )
    } else {
        HomeCharacterStage(
            selected = selected,
            actions = actions,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = AstraForgeSpacing.mdPlus, end = AstraForgeSpacing.xs, top = AstraForgeSpacing.smPlus, bottom = AstraForgeSpacing.smPlus)
        )
    }
}

/** Responsive, data-first Dashboard: a real active-instance hero, live GitHub release details,
 * installed instances, task state and actual launcher shortcuts. Landscape layouts use a split
 * panel; compact layouts become a scrollable card list with a two-column Quick Actions grid. */
@Composable
private fun ClassicHomeDashboard(
    activity: FragmentActivity,
    selected: AstraForgeInstance?,
    recent: List<AstraForgeInstance>,
    count: Int,
    accent: Color,
    taskCount: Int,
    actions: HomeActions
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = AstraForgeSpacing.mdPlus, vertical = AstraForgeSpacing.smPlus)
    ) {
        if (maxWidth >= 720.dp && maxWidth > maxHeight) {
            WideHomeDashboard(activity, selected, recent, count, accent, taskCount, actions)
        } else {
            CompactHomeDashboard(activity, selected, recent, count, accent, taskCount, actions)
        }
    }
}

/** Character-focused alternative to the Dashboard. It keeps the real Minecraft skin preview,
 * instance selection and launch action; the page layout is chosen in Launcher settings. */
@Composable
private fun HomeCharacterStage(
    selected: AstraForgeInstance?,
    actions: HomeActions,
    modifier: Modifier = Modifier
) {
    val account = PojavAccountBridge.current
    val accent = AstraForgeThemeManager.currentAccent()
    val vanilla = stringResource(R.string.astraforge_home_vanilla)
    var dollAzimuth by remember(account?.username) { mutableFloatStateOf(28f) }
    val flingScope = rememberCoroutineScope()
    val velocityTracker = remember(account?.username) { VelocityTracker() }
    var flingJob by remember(account?.username) { mutableStateOf<Job?>(null) }
    val versionLabel = remember(selected, vanilla) {
        selected?.let { instanceVersionLabel(it.versionId, vanilla) } ?: "Choose a Minecraft instance"
    }
    // The Character layout keeps its tighter controls around the same account and instance actions.
    val clean = AstraForgePreferences.uiStyle == AstraForgeLauncherUiStyle.CLEAN
    val stageGap by animateDpAsState(if (clean) AstraForgeSpacing.xs else AstraForgeSpacing.sm, label = "stageGap")
    val stagePadding by animateDpAsState(if (clean) AstraForgeSpacing.xs else AstraForgeSpacing.smPlus, label = "stagePadding")
    val buttonHeight by animateDpAsState(if (clean) 40.dp else 46.dp, label = "playHeight")
    val buttonRadius by animateDpAsState(if (clean) 14.dp else 999.dp, label = "playRadius")
    val panelAlpha by animateFloatAsState(if (clean) 0.55f else 0.8f, label = "panelAlpha")

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(stageGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = stagePadding, vertical = AstraForgeSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (clean) "CHARACTER" else "YOUR CHARACTER", color = AstraForgeSurface.textSecondary,
                    fontSize = if (clean) 9.sp else 10.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                Text(account?.username ?: "AstraForge", color = AstraForgeSurface.textPrimary,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            IconButton(onClick = actions.socials, modifier = Modifier.size(36.dp)) {
                Icon(painterResource(R.drawable.astraforge_ic_people), contentDescription = "Open Socials",
                    tint = AstraForgeSurface.textSecondary, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = actions.settings, modifier = Modifier.size(36.dp)) {
                Icon(painterResource(R.drawable.astraforge_ic_settings_filled), contentDescription = stringResource(R.string.astraforge_nav_settings),
                    tint = AstraForgeSurface.textSecondary, modifier = Modifier.size(19.dp))
            }
            Surface(
                onClick = actions.accounts,
                shape = RoundedCornerShape(999.dp),
                color = if (account == null) accent.copy(alpha = 0.16f) else AstraForgeSurface.panel.copy(alpha = 0.8f),
                border = BorderStroke(AstraForgeSpacing.hairline, if (account == null) accent.copy(alpha = 0.7f) else AstraForgeSurface.borderSoft)
            ) {
                Text(
                    if (account == null) "ADD MINECRAFT ACCOUNT" else "DRAG TO ROTATE",
                    color = if (account == null) accent else AstraForgeSurface.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AstraForgeSpacing.smPlus)
                .clipToBounds()
                .drawWithCache {
                    val glow = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.58f),
                        radius = size.minDimension * 0.54f
                    )
                    onDrawBehind { drawRect(glow) }
                }
                .pointerInput(account?.username) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            flingJob?.cancel()
                            flingJob = null
                            velocityTracker.resetTracking()
                        },
                        onDragEnd = {
                            val releaseVelocity = -velocityTracker.calculateVelocity().x * DOLL_DRAG_DEG_PER_PX
                            flingJob?.cancel()
                            if (abs(releaseVelocity) < DOLL_FLING_MIN_VELOCITY) {
                                flingJob = null
                                return@detectHorizontalDragGestures
                            }
                            flingJob = flingScope.launch {
                                var velocity = releaseVelocity
                                var lastFrame = withFrameNanos { it }
                                while (abs(velocity) > DOLL_FLING_STOP_VELOCITY) {
                                    ensureActive()
                                    val now = withFrameNanos { it }
                                    val dt = ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                    lastFrame = now
                                    dollAzimuth = (dollAzimuth + velocity * dt).mod(360f)
                                    velocity *= exp(-DOLL_FLING_FRICTION * dt)
                                }
                                flingJob = null
                            }
                        },
                        onDragCancel = { flingJob?.cancel(); flingJob = null },
                        onHorizontalDrag = { change, dragAmount ->
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            dollAzimuth = (dollAzimuth - dragAmount * DOLL_DRAG_DEG_PER_PX).mod(360f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            AstraForgeSkinPreview3D(
                account = account,
                azimuth = dollAzimuth.roundToInt(),
                interactionEnabled = false,
                useClientCape = true,
                showOfficialCape = true,
                animationName = "NewIdle",
                cameraDistance = 48,
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = stagePadding),
            shape = RoundedCornerShape(AstraForgeRadii.cardSmall),
            color = AstraForgeSurface.panel.copy(alpha = panelAlpha),
            border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft),
            onClick = actions.instanceSelector
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = AstraForgeSpacing.smPlus, vertical = AstraForgeSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(painterResource(R.drawable.astraforge_ic_videogame_asset_outlined), contentDescription = null,
                    tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(AstraForgeSpacing.xs))
                Text(selected?.name ?: "Select instance", color = AstraForgeSurface.textPrimary,
                    fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(AstraForgeSpacing.xs))
                Text(versionLabel, color = accent, fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = stagePadding).height(buttonHeight)
                .guideAnchor(AstraForgeGuideState.PLAY),
            shape = RoundedCornerShape(buttonRadius),
            color = accent,
            contentColor = AstraForgeSurface.onAccent,
            onClick = if (selected != null) actions.play else actions.instanceSelector
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                Text("PLAY", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold,
                    color = AstraForgeSurface.onAccent)
                Spacer(Modifier.width(AstraForgeSpacing.xs))
                Icon(painterResource(R.drawable.astraforge_ic_play_arrow_filled), contentDescription = "Play",
                    tint = AstraForgeSurface.onAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun WideHomeDashboard(
    activity: FragmentActivity,
    selected: AstraForgeInstance?,
    recent: List<AstraForgeInstance>,
    count: Int,
    accent: Color,
    taskCount: Int,
    actions: HomeActions
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(bottom = AstraForgeSpacing.smPlus),
        verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
    ) {
        HomeWelcomeHeader(selected, actions, Modifier.fillMaxWidth())
        SameVersionNudgeStrip(selected = selected, accent = accent, onOpenSocials = actions.socials)
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.56f),
            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
        ) {
            ActiveWorldPanel(
                selected,
                accent,
                actions,
                Modifier.weight(1.55f).fillMaxHeight().guideAnchor(AstraForgeGuideState.PLAY)
            )
            LatestReleasePanel(activity, accent, Modifier.weight(0.85f).fillMaxHeight())
        }
        QuickTiles(count, accent, actions, Modifier.fillMaxWidth().height(78.dp), scrollable = false)
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.44f),
            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
        ) {
            RecentWorldsPanel(
                recent, selected, accent, actions,
                Modifier.weight(1.2f).fillMaxHeight(),
                lazy = true
            )
            Column(
                modifier = Modifier.weight(0.8f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
            ) {
                TaskSummaryPanel(taskCount, accent, Modifier.fillMaxWidth().height(68.dp))
                QuickToolsPanel(accent, actions, Modifier.weight(1f).fillMaxWidth(), scrollable = true)
            }
        }
    }
}

@Composable
private fun CompactHomeDashboard(
    activity: FragmentActivity,
    selected: AstraForgeInstance?,
    recent: List<AstraForgeInstance>,
    count: Int,
    accent: Color,
    taskCount: Int,
    actions: HomeActions
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = AstraForgeSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.md)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
                HomeWelcomeHeader(selected, actions, Modifier.fillMaxWidth())
                SameVersionNudgeStrip(selected = selected, accent = accent, onOpenSocials = actions.socials)
                HomeSectionLabel(stringResource(R.string.astraforge_home_your_space), null)
                QuickTiles(count, accent, actions, Modifier.fillMaxWidth(), scrollable = true)
            }
        }
        // On a phone the side action panel is collapsed, so the play step points at the world card here.
        item {
            ActiveWorldPanel(
                selected, accent, actions,
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .guideAnchor(AstraForgeGuideState.PLAY)
            )
        }
        item { TaskSummaryPanel(taskCount, accent, Modifier.fillMaxWidth().height(74.dp)) }
        item { LatestReleasePanel(activity, accent, Modifier.fillMaxWidth()) }
        item { RecentWorldsPanel(recent, selected, accent, actions, Modifier.fillMaxWidth(), lazy = false) }
        item { QuickToolsPanel(accent, actions, Modifier.fillMaxWidth(), scrollable = false) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
                AstraForgeAccountHomeCard(accent, actions.astraforgeAccount)
                HomeDiscordCard(accent, actions.discord, Modifier.fillMaxWidth())
                HomeRepositoryCard(accent, actions.repository, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun HomeWelcomeHeader(selected: AstraForgeInstance?, actions: HomeActions, modifier: Modifier = Modifier) {
    val account = PojavAccountBridge.current
    val vanilla = stringResource(R.string.astraforge_home_vanilla)
    val subtitle = selected?.let { "${it.name} · ${instanceVersionLabel(it.versionId, vanilla)}" }
        ?: "Select or create an instance to get started"
    Row(
        modifier = modifier.padding(horizontal = AstraForgeSpacing.xs, vertical = AstraForgeSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_astraforge_mark),
            contentDescription = "AstraForge Launcher",
            tint = Color.Unspecified,
            modifier = Modifier.size(34.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = account?.username?.let { "Welcome back, $it" } ?: "Welcome to AstraForge",
                color = AstraForgeSurface.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = AstraForgeSurface.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = actions.socials, modifier = Modifier.size(38.dp)) {
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_people),
                contentDescription = "Open Socials",
                tint = AstraForgeSurface.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = actions.settings, modifier = Modifier.size(38.dp)) {
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_settings_filled),
                contentDescription = stringResource(R.string.astraforge_nav_settings),
                tint = AstraForgeSurface.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Surface(
            onClick = actions.accounts,
            shape = CircleShape,
            color = AstraForgeSurface.panelRaised,
            border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
        ) {
            AstraForgeImageWell(
                image = account?.face,
                fallback = R.drawable.astraforge_ic_person_outlined,
                size = 38.dp,
                radius = 19.dp
            )
        }
    }
}

@Composable
private fun LatestReleasePanel(activity: FragmentActivity, accent: Color, modifier: Modifier = Modifier) {
    val release = LauncherUpdater.release
    val phase = LauncherUpdater.phase.name
    val releaseVersion = release?.version?.let { "${it.major}.${it.minor}.${it.patch}" }
    val notesPreview = remember(release?.tag, release?.notes) {
        release?.notes.orEmpty()
            .lineSequence()
            .map { it.trim().removePrefix("###").removePrefix("##").removePrefix("#").removePrefix("-").trim() }
            .filter { it.isNotBlank() }
            .take(4)
            .joinToString(" · ")
            .ifBlank { "No release notes were published for this version." }
    }
    val stateText = when {
        release != null && phase == "AVAILABLE" -> "Update available"
        release != null -> "Published release"
        phase == "CHECKING" -> "Checking GitHub releases…"
        phase == "ERROR" -> "Could not reach GitHub. Try again."
        phase == "CURRENT" -> "No newer stable release found."
        else -> "Release details will show after a successful check."
    }
    val shape = RoundedCornerShape(AstraForgeRadii.panel)
    Surface(
        modifier = modifier.liquidGlass(shape = shape, tint = accent, strength = 0.62f, elevation = AstraForgeMetrics.glassSubtleElevation),
        shape = shape,
        color = AstraForgeSurface.panel,
        border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(AstraForgeSpacing.mdPlus),
            verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
                Icon(painterResource(R.drawable.astraforge_ic_rocket_launch_filled), contentDescription = null,
                    tint = accent, modifier = Modifier.size(18.dp))
                Text("LATEST RELEASE", color = AstraForgeSurface.textPrimary, fontSize = 11.sp,
                    letterSpacing = 1.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = releaseVersion?.let { "AstraForge Launcher v$it" } ?: "AstraForge Launcher",
                color = AstraForgeSurface.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(stateText, color = if (phase == "ERROR") AstraForgeSurface.warning else accent,
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (release != null) notesPreview else "Installed version: ${BuildConfig.VERSION_NAME}",
                color = AstraForgeSurface.textSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
                Text(
                    text = if (release == null) "CHECK GITHUB" else "VIEW RELEASE",
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(AstraForgeRadii.control))
                        .clickable(role = Role.Button) {
                            if (release == null) LauncherUpdater.check()
                            else PojavNavigator.openUrl(activity, "https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases/latest")
                        }
                        .padding(horizontal = AstraForgeSpacing.sm, vertical = AstraForgeSpacing.xs)
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { LauncherUpdater.check() }, modifier = Modifier.size(34.dp)) {
                    Icon(painterResource(R.drawable.astraforge_ic_refresh), contentDescription = "Check for updates",
                        tint = AstraForgeSurface.textSecondary, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeRepositoryCard(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(AstraForgeRadii.card),
        color = AstraForgeSurface.panelRaised,
        border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_github),
                contentDescription = null,
                tint = AstraForgeSurface.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f)) {
                Text("AstraForge on GitHub", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Repository & releases", color = AstraForgeSurface.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("↗", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeDiscordCard(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(AstraForgeRadii.card),
        color = AstraForgeSurface.panelRaised,
        border = BorderStroke(AstraForgeSpacing.hairline, accent.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_discord),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f)) {
                Text("AstraForge Discord", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Join the community", color = AstraForgeSurface.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("↗", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AstraForgeAccountHomeCard(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val signedIn = net.kdt.pojavlaunch.astraforge.social.SocialBackend.signedIn
    Surface(
        modifier = modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(AstraForgeRadii.card),
        color = AstraForgeSurface.panelRaised,
        border = BorderStroke(AstraForgeSpacing.hairline, accent.copy(alpha = 0.5f))
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.astraforge_ic_person_outlined), contentDescription = null,
                tint = accent, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(if (signedIn) "AstraForge account" else "Sign in to AstraForge account",
                    color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Minecraft name, skin & cape", color = AstraForgeSurface.textSecondary, fontSize = 10.sp)
            }
            Text("›", color = accent, fontSize = 22.sp)
        }
    }
}

@Composable
private fun QuickTiles(count: Int, accent: Color, actions: HomeActions, modifier: Modifier, scrollable: Boolean) {
    // The Socials tile reports only live friends/invites supplied by the backend.
    val socialContext = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        net.kdt.pojavlaunch.astraforge.social.SocialBackend.attach(socialContext)
        if (net.kdt.pojavlaunch.astraforge.social.SocialBackend.signedIn) {
            net.kdt.pojavlaunch.astraforge.social.SocialBackend.refreshFriends()
            net.kdt.pojavlaunch.astraforge.social.SocialBackend.refreshParties()
            net.kdt.pojavlaunch.astraforge.social.SocialBackend.refreshPartyInvites()
            net.kdt.pojavlaunch.astraforge.social.SocialBackend.unreadCount()
        }
    }
    val playableNow = net.kdt.pojavlaunch.astraforge.social.SocialBackend.friends.count { it.online && !it.pendingIncoming && !it.pendingOutgoing }
    val waiting = net.kdt.pojavlaunch.astraforge.social.SocialBackend.totalActionableBadge
    val socialSubtitle = when {
        playableNow > 0 && waiting > 0 -> "$playableNow online · $waiting waiting"
        playableNow > 0 -> "$playableNow online now"
        waiting > 0 -> "$waiting unread / invite${if (waiting == 1) "" else "s"}"
        else -> stringResource(R.string.astraforge_home_quick_socials_sub)
    }
    val tiles = listOf(
        Triple(R.drawable.astraforge_ic_people, stringResource(R.string.astraforge_home_quick_socials) to socialSubtitle, accent to actions.socials),
        Triple(R.drawable.astraforge_ic_search, stringResource(R.string.astraforge_home_quick_explore) to stringResource(R.string.astraforge_home_quick_explore_sub), AstraForgeSurface.glassBlue to actions.explore),
        Triple(R.drawable.astraforge_ic_dashboard_filled, stringResource(R.string.astraforge_home_quick_library) to stringResource(R.string.astraforge_home_quick_library_sub, count), AstraForgeSurface.glassViolet to actions.library),
        Triple(R.drawable.astraforge_ic_folder_outlined, stringResource(R.string.astraforge_home_quick_files) to stringResource(R.string.astraforge_home_quick_files_sub), AstraForgeSurface.glassRose to actions.fileManager)
    )
    if (scrollable) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)) {
            tiles.chunked(2).forEach { rowTiles ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)) {
                    rowTiles.forEach { tile -> QuickActionTile(tile, Modifier.weight(1f).height(78.dp)) }
                }
            }
        }
    } else {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)) {
            tiles.forEach { tile -> QuickActionTile(tile, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun QuickActionTile(
    tile: Triple<Int, Pair<String, String>, Pair<Color, () -> Unit>>,
    modifier: Modifier
) {
    QuickActionTile(
        iconRes = tile.first,
        title = tile.second.first,
        subtitle = tile.second.second,
        accent = tile.third.first,
        onClick = tile.third.second,
        modifier = modifier
    )
}

@Composable
private fun HomeSectionLabel(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = title.uppercase(), color = AstraForgeSurface.textPrimary, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.ExtraBold)
        if (subtitle != null) {
            Text(text = subtitle, color = AstraForgeSurface.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ActiveWorldPanel(selected: AstraForgeInstance?, accent: Color, actions: HomeActions, modifier: Modifier) {
    val shape = RoundedCornerShape(AstraForgeRadii.panel)
    val vanilla = stringResource(R.string.astraforge_home_vanilla)
    Surface(
        modifier = modifier.liquidGlass(shape = shape, tint = accent, strength = 0.82f, elevation = AstraForgeMetrics.glassSubtleElevation),
        shape = shape,
        color = Color.Transparent,
        contentColor = AstraForgeSurface.textPrimary,
        border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AstraForgeSpacing.mdPlus),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HomeSectionLabel(stringResource(R.string.astraforge_home_active_world), stringResource(R.string.astraforge_home_active_sub))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
            ) {
                AstraForgeImageWell(image = selected?.icon, fallback = R.drawable.astraforge_ic_videogame_asset_outlined, size = 68.dp, radius = AstraForgeRadii.card)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)) {
                    Text(
                        text = selected?.name ?: stringResource(R.string.astraforge_home_no_active_world),
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selected?.let {
                            val mcVersion = GameDownloadTarget.minecraftVersionIn(it.versionId) ?: it.versionId
                            "${loaderLabel(it.versionId, vanilla)}  ·  ${stringResource(R.string.astraforge_home_minecraft, mcVersion)}"
                        }
                            ?: stringResource(R.string.astraforge_home_create_first),
                        color = AstraForgeSurface.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .liquidGlass(shape = CircleShape, tint = accent, strength = 0.9f, elevation = AstraForgeMetrics.glassSubtleElevation),
                    shape = CircleShape,
                    color = accent,
                    contentColor = AstraForgeSurface.onAccent,
                    onClick = if (selected != null) actions.play else actions.create
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = AstraForgeSpacing.md),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(if (selected != null) R.drawable.astraforge_ic_play_arrow_filled else R.drawable.astraforge_ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(AstraForgeSpacing.xs))
                        Text(
                            text = stringResource(if (selected != null) R.string.astraforge_home_play else R.string.astraforge_home_create),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                Surface(
                    modifier = Modifier.height(40.dp),
                    shape = CircleShape,
                    color = AstraForgeSurface.panelTrack,
                    border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft),
                    onClick = actions.library
                ) {
                    Box(Modifier.padding(horizontal = AstraForgeSpacing.md), contentAlignment = Alignment.Center) {
                        Text("BROWSE", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
                IconButton(
                    onClick = { selected?.let { actions.edit(it) } },
                    enabled = selected != null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AstraForgeSurface.panelTrack)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.astraforge_ic_settings_filled),
                        contentDescription = stringResource(R.string.astraforge_home_instance_settings),
                        tint = if (selected != null) AstraForgeSurface.textPrimary else AstraForgeSurface.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskSummaryPanel(taskCount: Int, accent: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(AstraForgeRadii.panelSmall)
    Surface(
        modifier = modifier.liquidGlass(
            shape = shape,
            tint = if (taskCount > 0) accent else AstraForgeSurface.glassBlue,
            strength = 0.5f,
            elevation = AstraForgeMetrics.glassSubtleElevation
        ),
        shape = shape,
        color = Color.Transparent,
        contentColor = AstraForgeSurface.textPrimary,
        border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AstraForgeSpacing.mdPlus),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(AstraForgeRadii.control))
                    .background((if (taskCount > 0) accent else AstraForgeSurface.glassBlue).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.astraforge_ic_schedule_outlined),
                    contentDescription = null,
                    tint = if (taskCount > 0) accent else AstraForgeSurface.glassBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.astraforge_home_tasks), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AstraForgeSurface.textPrimary)
                Text(
                    text = if (taskCount > 0) stringResource(R.string.astraforge_home_tasks_running, taskCount) else stringResource(R.string.astraforge_home_tasks_idle),
                    fontSize = 11.sp,
                    color = AstraForgeSurface.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RecentWorldsPanel(
    recent: List<AstraForgeInstance>,
    selected: AstraForgeInstance?,
    accent: Color,
    actions: HomeActions,
    modifier: Modifier,
    lazy: Boolean
) {
    val shape = RoundedCornerShape(AstraForgeRadii.panel)
    Surface(
        modifier = modifier.liquidGlass(shape = shape, strength = 0.6f, elevation = AstraForgeMetrics.glassSubtleElevation),
        shape = shape,
        color = AstraForgeSurface.panel,
        contentColor = AstraForgeSurface.textPrimary,
        border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
    ) {
        Column(modifier = Modifier.padding(AstraForgeSpacing.mdPlus), verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HomeSectionLabel(stringResource(R.string.astraforge_home_recent), stringResource(R.string.astraforge_home_recent_sub), Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.astraforge_home_view_all).uppercase(),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = actions.library)
                        .padding(horizontal = AstraForgeSpacing.sm, vertical = AstraForgeSpacing.xs)
                )
            }
            if (recent.isEmpty()) {
                QuietEmptyState(R.drawable.astraforge_ic_videogame_asset_outlined, stringResource(R.string.astraforge_library_empty), Modifier.fillMaxWidth())
            } else if (lazy) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)) {
                    items(recent) { instance ->
                        RecentWorldRow(instance, instance == selected, accent, actions)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)) {
                    recent.forEach { instance -> RecentWorldRow(instance, instance == selected, accent, actions) }
                }
            }
        }
    }
}

@Composable
private fun RecentWorldRow(instance: AstraForgeInstance, isSelected: Boolean, accent: Color, actions: HomeActions) {
    val shape = RoundedCornerShape(AstraForgeRadii.control)
    val vanilla = stringResource(R.string.astraforge_home_vanilla)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) accent.copy(alpha = 0.14f) else AstraForgeSurface.panelRaised.copy(alpha = 0.17f))
            .clickable(role = Role.Button) { actions.select(instance) }
            .padding(horizontal = AstraForgeSpacing.sm, vertical = AstraForgeSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
    ) {
        AstraForgeImageWell(image = instance.icon, fallback = R.drawable.astraforge_ic_videogame_asset_outlined, size = 36.dp, radius = AstraForgeRadii.controlSmall)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = instance.name, color = AstraForgeSurface.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = instanceVersionLabel(instance.versionId, vanilla),
                color = AstraForgeSurface.textSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = { actions.edit(instance) }, modifier = Modifier.size(32.dp)) {
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_edit_outlined),
                contentDescription = stringResource(R.string.astraforge_home_instance_settings),
                tint = AstraForgeSurface.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(onClick = { actions.playInstance(instance) }, modifier = Modifier.size(32.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f))) {
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_play_arrow_filled),
                contentDescription = stringResource(R.string.astraforge_home_play),
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun QuickToolsPanel(accent: Color, actions: HomeActions, modifier: Modifier, scrollable: Boolean) {
    val shape = RoundedCornerShape(AstraForgeRadii.panel)
    Surface(
        modifier = modifier.liquidGlass(shape = shape, strength = 0.6f, elevation = AstraForgeMetrics.glassSubtleElevation),
        shape = shape,
        color = AstraForgeSurface.panel,
        contentColor = AstraForgeSurface.textPrimary,
        border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
    ) {
        val padded = Modifier.padding(AstraForgeSpacing.mdPlus)
        Column(
            modifier = if (scrollable) padded.verticalScroll(rememberScrollState()) else padded,
            verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)
        ) {
            HomeSectionLabel(stringResource(R.string.astraforge_home_quick_tools), null)
            HomeToolAction(stringResource(R.string.astraforge_download_title), R.drawable.astraforge_ic_download, AstraForgeSurface.modrinthBrand, actions.downloads)
            HomeToolAction(stringResource(R.string.astraforge_content_title), R.drawable.astraforge_ic_extension_outlined, AstraForgeSurface.success, actions.content)
            HomeToolAction(stringResource(R.string.mcl_option_customcontrol), R.drawable.astraforge_ic_touch_app_outlined, accent, actions.controls)
            HomeToolAction(stringResource(R.string.main_install_jar_file), R.drawable.astraforge_ic_java, AstraForgeSurface.glassBlue, actions.runJar)
            HomeToolAction(stringResource(R.string.astraforge_logs_title), R.drawable.astraforge_ic_terminal_outlined, AstraForgeSurface.warning, actions.logs)
            HomeToolAction(stringResource(R.string.main_share_logs), R.drawable.astraforge_ic_share_filled, AstraForgeSurface.glassViolet, actions.shareLogs)
            HomeToolAction(stringResource(R.string.astraforge_files_title), R.drawable.astraforge_ic_folder_filled, AstraForgeSurface.glassBlue, actions.fileManager)
            HomeToolAction(stringResource(R.string.mcl_button_open_directory), R.drawable.astraforge_ic_folder_outlined, AstraForgeSurface.glassRose, actions.files)
            HomeToolAction(stringResource(R.string.preference_remap_controller_title), R.drawable.astraforge_ic_sports_esports_outlined, AstraForgeSurface.auroraCyan, actions.gamepad)
        }
    }
}

@Composable
private fun HomeToolAction(label: String, iconRes: Int, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AstraForgeRadii.control))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AstraForgeSpacing.xs, vertical = AstraForgeSpacing.smCompact),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.smPlus)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(AstraForgeRadii.compact))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painter = painterResource(iconRes), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Text(text = label, color = AstraForgeSurface.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SameVersionNudgeStrip(
    selected: AstraForgeInstance?,
    accent: Color,
    onOpenSocials: () -> Unit
) {
    val myVer = remember(selected?.versionId) {
        net.kdt.pojavlaunch.astraforge.social.SocialBackend.extractMcVersion(selected?.versionId)
    } ?: return
    val matching = net.kdt.pojavlaunch.astraforge.social.SocialBackend.friends.filter { f ->
        !f.pendingIncoming && !f.pendingOutgoing && f.online && f.mcVersion.equals(myVer, ignoreCase = true)
    }
    if (matching.isEmpty()) return
    val names = matching.take(2).joinToString(", ") { it.effectiveName }
    val shape = RoundedCornerShape(AstraForgeRadii.control)
    Surface(
        shape = shape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(AstraForgeSpacing.hairline, accent.copy(alpha = 0.48f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenSocials)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AstraForgeSpacing.md, vertical = AstraForgeSpacing.xsPlus),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
        ) {
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_people),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "$names ${if (matching.size == 1) "is" else "are"} also on $myVer — tap to party up or join!",
                color = AstraForgeSurface.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(R.drawable.astraforge_ic_chevron_right),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
