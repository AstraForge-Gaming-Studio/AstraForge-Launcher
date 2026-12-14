package net.kdt.pojavlaunch.astraforge.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import net.kdt.pojavlaunch.astraforge.bridge.PojavInstanceBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavLaunchBridge
import net.kdt.pojavlaunch.astraforge.client.AstraForgeClientInstaller
import net.kdt.pojavlaunch.astraforge.client.AstraForgeClientStore
import net.kdt.pojavlaunch.astraforge.components.GlassPanel
import net.kdt.pojavlaunch.astraforge.components.liquidGlass
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeRadii
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.instances.Instances

/**
 * Minimal Liquid Glass `AstraForge Client` Sidebar Tab:
 * Transparent backdrop over the launcher's live wallpaper, showing ONLY `AstraForge Client`
 * and Liquid Glass client version download / launch cards below it.
 */
@Composable
fun AstraForgeClientScreen(activity: FragmentActivity, onBack: () -> Unit) {
    LaunchedEffect(Unit) {
        AstraForgeClientStore.init(activity)
    }

    var refreshTick by remember { mutableIntStateOf(0) }
    var modpackSearchOpen by remember { mutableStateOf(false) }
    var preparingLaunchVer by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val accent = AstraForgeSurface.accent

    AstraForgePage(
        title = "AstraForge Client",
        subtitle = null,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Modpacks used to be reachable only from the Discover tab, which does not know
                // that the player is here to set up a client: searching for a pack and installing it
                // with or without AstraForge Client belongs on this page.
                Text(
                    text = "Search modpacks",
                    modifier = Modifier
                        .clip(RoundedCornerShape(AstraForgeRadii.card))
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(AstraForgeRadii.card))
                        .clickable { modpackSearchOpen = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                ClientOwnerBackButton(onBack)
            }
        }
    ) {
        // Active download progress banner in Liquid Glass
        if (AstraForgeClientInstaller.isInstalling) {
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                radius = AstraForgeRadii.card,
                strength = 1.0f,
                color = AstraForgeSurface.panelRaised
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AstraForgeClientInstaller.statusHeadline,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(AstraForgeClientInstaller.progressFraction * 100).toInt()}%",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { AstraForgeClientInstaller.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
            }
        }

        AstraForgeClientInstaller.lastError?.takeIf { it.isNotBlank() && !AstraForgeClientInstaller.isInstalling }?.let { err ->
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                radius = AstraForgeRadii.card,
                color = AstraForgeSurface.errorDarkContainer.copy(alpha = 0.55f)
            ) {
                Text(text = err, color = Color.White, fontSize = 12.sp)
            }
        }

        if (modpackSearchOpen) {
            AstraForgePackSearchDialog(activity, ClientOwnerPage.SAHIL, onDismiss = { modpackSearchOpen = false }) {
                // A pack creates its own instance, so the version list below is stale.
                refreshTick++
            }
        }

        // Load the instance list once, rather than scanning disk for every version card.
        val installedClients = remember(refreshTick, AstraForgeClientInstaller.isInstalling) {
            runCatching { Instances.loadAllInstances() }.getOrDefault(emptyList())
        }
        // Liquid Glass Version Download & Launch List (Nothing More)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
        ) {
            AstraForgeClientInstaller.availableVersions.forEach { spec ->
                val installed = remember(refreshTick, AstraForgeClientInstaller.isInstalling, spec.mcVersion) {
                    AstraForgeClientInstaller.findInstalledClientInstance(spec.mcVersion, installedClients)
                }
                val isSelected = AstraForgeClientStore.selectedClientVersion == spec.mcVersion
                val rowShape = RoundedCornerShape(AstraForgeRadii.card)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            shape = rowShape,
                            tint = if (isSelected) accent else AstraForgeSurface.glassTint,
                            strength = if (isSelected) 1.0f else 0.90f
                        )
                        .background(
                            brush = Brush.linearGradient(
                                colors = if (isSelected) {
                                    listOf(
                                        Color.White.copy(alpha = 0.20f),
                                        accent.copy(alpha = 0.14f),
                                        AstraForgeSurface.panelRaised
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        AstraForgeSurface.panel
                                    )
                                }
                            ),
                            shape = rowShape
                        )
                        .clickable {
                            AstraForgeClientStore.selectedClientVersion = spec.mcVersion
                            AstraForgeClientStore.persist()
                            if (installed != null) {
                                Instances.setSelectedInstance(installed)
                                PojavInstanceBridge.reload()
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Minecraft ${spec.mcVersion}",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (installed != null) {
                                val badgeShape = RoundedCornerShape(999.dp)
                                Box(
                                    modifier = Modifier
                                        .clip(badgeShape)
                                        .background(accent.copy(alpha = 0.22f))
                                        .border(0.9.dp, accent.copy(alpha = 0.65f), badgeShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "INSTALLED",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = spec.summary,
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val busy = AstraForgeClientInstaller.isInstalling || preparingLaunchVer != null
                        val pillShape = RoundedCornerShape(999.dp)

                        // Liquid Glass Download / Re-download Pill
                        Box(
                            modifier = Modifier
                                .liquidGlass(
                                    shape = pillShape,
                                    tint = if (installed == null) accent else AstraForgeSurface.glassTint,
                                    strength = 0.95f
                                )
                                .background(
                                    brush = if (installed == null) {
                                        Brush.horizontalGradient(
                                            listOf(
                                                accent.copy(alpha = 0.42f),
                                                AstraForgeSurface.glassBlue.copy(alpha = 0.30f)
                                            )
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.14f),
                                                Color.White.copy(alpha = 0.07f)
                                            )
                                        )
                                    },
                                    shape = pillShape
                                )
                                .clickable(enabled = !busy) {
                                    AstraForgeClientStore.selectedClientVersion = spec.mcVersion
                                    AstraForgeClientStore.persist()
                                    scope.launch {
                                        val res = AstraForgeClientInstaller.installClientVersion(activity, spec.mcVersion)
                                        refreshTick++
                                        PojavInstanceBridge.reload()
                                        res.onSuccess {
                                            Toast.makeText(
                                                activity,
                                                "AstraForge Client ${spec.mcVersion} ready!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                activity,
                                                err.message ?: "Download failed",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val isThisDownloading =
                                AstraForgeClientInstaller.isInstalling && AstraForgeClientInstaller.installingVersion == spec.mcVersion
                            Text(
                                text = when {
                                    isThisDownloading -> "Downloading..."
                                    installed == null -> "Download"
                                    else -> "Re-download"
                                },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // "Update my mods" - the only path that writes jars of ours into an
                        // instance folder, and it needs a tap. The answer is shown, not swallowed,
                        // so a Modrinth that did not answer reads as "unavailable" instead of success.
                        if (installed != null) {
                            Box(
                                modifier = Modifier
                                    .liquidGlass(
                                        shape = pillShape,
                                        tint = AstraForgeSurface.glassTint,
                                        strength = 0.9f
                                    )
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.14f),
                                                AstraForgeSurface.glassBlue.copy(alpha = 0.22f)
                                            )
                                        ),
                                        shape = pillShape
                                    )
                                    .clickable(enabled = !busy && !AstraForgeClientInstaller.isUpdatingMods) {
                                        scope.launch {
                                            val summary = AstraForgeClientInstaller.updateOwnMods(activity, installed)
                                            refreshTick++
                                            summary.onSuccess { text ->
                                                Toast.makeText(activity, text, Toast.LENGTH_LONG).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    activity,
                                                    err.message ?: "The mod update failed",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (AstraForgeClientInstaller.isUpdatingMods)
                                        AstraForgeClientInstaller.modUpdateState.ifBlank { "Updating mods..." }
                                    else "Update my mods",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Liquid Glass Launch Pill (upgrades existing instance pack + WaveyCapes + FPS before launch!)
                        if (installed != null) {
                            Box(
                                modifier = Modifier
                                    .liquidGlass(
                                        shape = pillShape,
                                        tint = accent,
                                        strength = 1.0f
                                    )
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                accent.copy(alpha = 0.55f),
                                                AstraForgeSurface.glassBlue.copy(alpha = 0.38f)
                                            )
                                        ),
                                        shape = pillShape
                                    )
                                    .clickable(enabled = !busy) {
                                        AstraForgeClientStore.selectedClientVersion = spec.mcVersion
                                        AstraForgeClientStore.persist()
                                        scope.launch {
                                            preparingLaunchVer = spec.mcVersion
                                            val sync = AstraForgeClientInstaller.syncExistingInstanceForLaunch(
                                                activity,
                                                installed,
                                                spec.mcVersion
                                            )
                                            sync.onFailure { error ->
                                                Toast.makeText(activity, "Client update failed: ${error.message}", Toast.LENGTH_LONG).show()
                                            }
                                            preparingLaunchVer = null
                                            Instances.setSelectedInstance(installed)
                                            PojavInstanceBridge.reload()
                                            PojavLaunchBridge.play(activity)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (preparingLaunchVer == spec.mcVersion) "Syncing..." else "Launch",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
