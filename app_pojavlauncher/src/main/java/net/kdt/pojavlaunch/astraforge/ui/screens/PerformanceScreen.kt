/*
 * AstraForge Launcher - the Performance settings tab.
 *
 * One screen for the whole performance stack: the three profiles (Battery / Performance / Turbo),
 * the device-tier auto preset, the Android game-mode request, live launcher switches (big cores,
 * sustained GPU clocks, display refresh), frame pacing (FPS limiter, vsync, adaptive resolution
 * against an FPS target), JVM GC tiering, thermal degradation, shader-cache warmup, the curated
 * performance mod pack, and the gate that pauses launcher installs while playing.
 *
 * Every control writes a real mechanism through [net.kdt.pojavlaunch.astraforge.perf.AstraForgePerfTuner];
 * nothing here is decorative.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package net.kdt.pojavlaunch.astraforge.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.astraforge.client.AstraForgeClientInstaller
import net.kdt.pojavlaunch.astraforge.components.CardPosition
import net.kdt.pojavlaunch.astraforge.components.MiraiSettingsCard
import net.kdt.pojavlaunch.astraforge.components.MiraiSwitchSettingsCard
import net.kdt.pojavlaunch.astraforge.components.MiraiTitleAndSummary
import net.kdt.pojavlaunch.astraforge.components.SettingsCardColumn
import net.kdt.pojavlaunch.astraforge.perf.AstraForgePerfTuner
import net.kdt.pojavlaunch.prefs.LauncherPreferences
import net.kdt.pojavlaunch.utils.DisplayRefreshMode

private val PerfGold = Color(0xFFFFB24A)
private val PerfCyan = Color(0xFF6FE3FF)

@Composable
fun PerformanceTabContent(activity: FragmentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }

    fun refresh() { revision++ }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── The three profiles ────────────────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSettingsCard(position = CardPosition.Single) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiraiTitleAndSummary(
                            title = "Performance profile",
                            summary = "One tap moves the game's own presets, sustained GPU clocks, " +
                                "big-core scheduling, display refresh and the GC tier together."
                        )
                        val profile = remember(revision) { AstraForgePerfTuner.profile(context) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PerfChip("Battery", profile == AstraForgePerfTuner.Profile.BATTERY) {
                                AstraForgePerfTuner.applyProfile(context, AstraForgePerfTuner.Profile.BATTERY)
                                status = "Battery profile: cool, quiet, 30 FPS pacing"
                                refresh()
                            }
                            PerfChip("Performance", profile == AstraForgePerfTuner.Profile.PERFORMANCE) {
                                AstraForgePerfTuner.applyProfile(context, AstraForgePerfTuner.Profile.PERFORMANCE)
                                status = "Performance profile: sustained clocks, big cores, 120 FPS ceiling"
                                refresh()
                            }
                            PerfChip("Turbo", profile == AstraForgePerfTuner.Profile.TURBO) {
                                AstraForgePerfTuner.applyProfile(context, AstraForgePerfTuner.Profile.TURBO)
                                status = "Turbo profile: everything at maximum, low-pause GC"
                                refresh()
                            }
                        }
                    }
                }
            }
        }

        // ── Device tier & auto preset ─────────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSettingsCard(
                    position = CardPosition.Single,
                    onClick = {
                        status = AstraForgePerfTuner.applyAutoPreset(context)
                        refresh()
                    }
                ) {
                    val tier = remember(revision) { AstraForgePerfTuner.deviceTier(context) }
                    MiraiTitleAndSummary(
                        title = "Recommended preset · ${tier.name.lowercase()} tier device",
                        summary = "Sets the resolution baseline and profile that fit this hardware. Tap to apply."
                    )
                }
            }
        }

        // ── Launch-time behaviour ─────────────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSwitchSettingsCard(
                    position = CardPosition.Top,
                    title = "Android game mode",
                    summary = "Ask the OS for its performance game mode when Minecraft starts (Android 13+).",
                    checked = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getBoolean(AstraForgePerfTuner.PREF_GAME_MODE, true)
                    },
                    onCheckedChange = {
                        AstraForgePerfTuner.setFlag(context, AstraForgePerfTuner.PREF_GAME_MODE, it)
                        status = if (it) "Game mode will be requested at launch" else "Game mode request off"
                        refresh()
                    }
                )
                MiraiSwitchSettingsCard(
                    position = CardPosition.Middle,
                    title = "Big-core scheduling",
                    summary = "Pin the game's threads to the big CPU cores at launch.",
                    checked = remember(revision) { LauncherPreferences.PREF_BIG_CORE_AFFINITY },
                    onCheckedChange = {
                        LauncherPreferences.DEFAULT_PREF.edit().putBoolean("bigCoreAffinity", it).apply()
                        LauncherPreferences.loadPreferences(context)
                        status = if (it) "Next launch pins the game to the big cores" else "Big-core pin off"
                        refresh()
                    }
                )
                MiraiSwitchSettingsCard(
                    position = CardPosition.Middle,
                    title = "Sustained GPU clocks",
                    summary = "Hold GPU clocks steady on the game window (uses more battery).",
                    checked = remember(revision) { LauncherPreferences.PREF_SUSTAINED_PERFORMANCE },
                    onCheckedChange = {
                        LauncherPreferences.DEFAULT_PREF.edit().putBoolean("sustainedPerformance", it).apply()
                        LauncherPreferences.loadPreferences(context)
                        status = if (it) "Sustained performance mode on" else "Sustained performance mode off"
                        refresh()
                    }
                )
                MiraiSwitchSettingsCard(
                    position = CardPosition.Bottom,
                    title = "Fastest display refresh",
                    summary = "Ask the panel for its fastest mode at this resolution.",
                    checked = remember(revision) { LauncherPreferences.PREF_MAX_REFRESH_RATE },
                    onCheckedChange = {
                        LauncherPreferences.DEFAULT_PREF.edit().putBoolean(DisplayRefreshMode.PREF_KEY, it).apply()
                        LauncherPreferences.loadPreferences(context)
                        runCatching { DisplayRefreshMode.applyTo(activity) }
                        status = if (it) "Display refresh request on" else "Display refresh request off"
                        refresh()
                    }
                )
            }
        }

        // ── Frame pacing ──────────────────────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSettingsCard(position = CardPosition.Top) {
                    val currentFps = remember(revision) {
                        net.kdt.pojavlaunch.astraforge.client.ClientPerformanceSettings.overrides["maxFps"] ?: "260"
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiraiTitleAndSummary(
                            title = "FPS limit · $currentFps",
                            summary = "Minecraft's own frame cap, written to the game's options at launch."
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("30", "45", "60", "90", "120", "260").forEach { value ->
                                PerfChip(if (value == "260") "Unlimited" else value, currentFps == value) {
                                    AstraForgePerfTuner.setFpsLimit(value.toInt())
                                    status = "FPS limit: " + (if (value == "260") "unlimited" else value)
                                    refresh()
                                }
                            }
                        }
                    }
                }
                MiraiSettingsCard(position = CardPosition.Middle) {
                    val vsync = remember(revision) {
                        net.kdt.pojavlaunch.astraforge.client.ClientPerformanceSettings.overrides["enableVsync"] ?: "false"
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiraiTitleAndSummary(
                            title = "Pacing · VSync",
                            summary = "Tear-free pacing with the display's refresh; off keeps latency lowest."
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PerfChip("On", vsync == "true") {
                                AstraForgePerfTuner.setPacing(true); status = "VSync on"; refresh()
                            }
                            PerfChip("Off", vsync == "false") {
                                AstraForgePerfTuner.setPacing(false); status = "VSync off"; refresh()
                            }
                        }
                    }
                }
                MiraiSettingsCard(position = CardPosition.Bottom) {
                    val adaptive = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getBoolean(AstraForgePerfTuner.PREF_ADAPTIVE_RES, false)
                    }
                    val target = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getInt(AstraForgePerfTuner.PREF_RES_TARGET_FPS, 60)
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiraiTitleAndSummary(
                            title = "Dynamic resolution vs FPS target",
                            summary = "While playing, the render resolution steps down when frames miss the " +
                                "target and climbs back when there is headroom. Floor: half your slider value."
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PerfChip(if (adaptive) "On" else "Off", true) {
                                AstraForgePerfTuner.setFlag(context, AstraForgePerfTuner.PREF_ADAPTIVE_RES, !adaptive)
                                status = if (!adaptive) "Dynamic resolution armed for the next session" else "Dynamic resolution off"
                                refresh()
                            }
                            listOf(30, 45, 60, 90, 120).forEach { value ->
                                PerfChip("$value", adaptive && target == value) {
                                    AstraForgePerfTuner.setInt(context, AstraForgePerfTuner.PREF_RES_TARGET_FPS, value)
                                    status = "Resolution target: $value FPS"
                                    refresh()
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── JVM GC tiering ────────────────────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSettingsCard(position = CardPosition.Single) {
                    val mode = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getString(AstraForgePerfTuner.PREF_GC_MODE, "auto") ?: "auto"
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiraiTitleAndSummary(
                            title = "JVM garbage collection tier",
                            summary = "Low-pause suits Turbo, throughput suits Battery, Auto follows the profile " +
                                "and heap size. User-specified Java arguments always win."
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PerfChip("Auto", mode == "auto") {
                                AstraForgePerfTuner.setMode(context, "auto"); status = "GC tier: auto"; refresh()
                            }
                            PerfChip("Low-pause", mode == "pause") {
                                AstraForgePerfTuner.setMode(context, "pause"); status = "GC tier: low-pause (30 ms budget)"; refresh()
                            }
                            PerfChip("Throughput", mode == "throughput") {
                                AstraForgePerfTuner.setMode(context, "throughput"); status = "GC tier: throughput"; refresh()
                            }
                        }
                    }
                }
            }
        }

        // ── Thermal guard & shader warmup ─────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSwitchSettingsCard(
                    position = CardPosition.Top,
                    title = "Thermal guard",
                    summary = "Degrade to the Cool Down preset at launch when the device is already hot " +
                        "(${AstraForgePerfTuner.thermalLabel(context)} right now).",
                    checked = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getBoolean(AstraForgePerfTuner.PREF_THERMAL_GUARD, true)
                    },
                    onCheckedChange = {
                        AstraForgePerfTuner.setFlag(context, AstraForgePerfTuner.PREF_THERMAL_GUARD, it)
                        status = if (it) "Thermal guard on" else "Thermal guard off"
                        refresh()
                    }
                )
                MiraiSettingsCard(
                    position = CardPosition.Middle,
                    onClick = {
                        status = AstraForgePerfTuner.degradeForHeat(context)
                            ?: "Device is cool (${AstraForgePerfTuner.thermalLabel(context)}) - nothing to degrade"
                        refresh()
                    }
                ) {
                    MiraiTitleAndSummary(
                        title = "Run thermal degradation now",
                        summary = "Shedule the Cool Down preset immediately if the thermals demand it."
                    )
                }
                MiraiSwitchSettingsCard(
                    position = CardPosition.Middle,
                    title = "Shader-cache warmup",
                    summary = "Read cached shaders into memory before the game starts, so the first " +
                        "minutes do not compile and load from flash at once.",
                    checked = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getBoolean(AstraForgePerfTuner.PREF_SHADER_WARMUP, true)
                    },
                    onCheckedChange = {
                        AstraForgePerfTuner.setFlag(context, AstraForgePerfTuner.PREF_SHADER_WARMUP, it)
                        status = if (it) "Shader warmup on" else "Shader warmup off"
                        refresh()
                    }
                )
                MiraiSwitchSettingsCard(
                    position = CardPosition.Bottom,
                    title = "Pause installs while playing",
                    summary = "The launcher's install queue waits until the game is closed.",
                    checked = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getBoolean(AstraForgePerfTuner.PREF_PAUSE_BACKGROUND, true)
                    },
                    onCheckedChange = {
                        AstraForgePerfTuner.setFlag(context, AstraForgePerfTuner.PREF_PAUSE_BACKGROUND, it)
                        status = if (it) "Installs will stand aside while playing" else "Installs continue while playing"
                        refresh()
                    }
                )
            }
        }

        // ── Performance mod pack ──────────────────────────────────────────────────────────────
        item {
            SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
                MiraiSwitchSettingsCard(
                    position = CardPosition.Top,
                    title = "Performance mod pack",
                    summary = "FerriteCore · ModernFix · Cull Leaves · More Culling · Krypton · " +
                        "MemoryLeakFix · Noisium - repaired into the AstraForge Client at each start.",
                    checked = remember(revision) {
                        LauncherPreferences.DEFAULT_PREF.getBoolean(AstraForgePerfTuner.PREF_MOD_PACK, true)
                    },
                    onCheckedChange = {
                        AstraForgePerfTuner.setFlag(context, AstraForgePerfTuner.PREF_MOD_PACK, it)
                        status = if (it) "Performance pack enabled" else "Performance pack off"
                        refresh()
                    }
                )
                MiraiSettingsCard(
                    position = CardPosition.Bottom,
                    onClick = {
                        status = "Installing the performance pack..."
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    AstraForgeClientInstaller.installPerfPackNow(activity).getOrElse { error(it) }
                                }.getOrElse { "Install failed: ${it.message}" }
                            }
                            status = result.toString()
                            refresh()
                        }
                    }
                ) {
                    MiraiTitleAndSummary(
                        title = "Install into the AstraForge Client now",
                        summary = "Best-effort: mods a Minecraft version has no build for are skipped."
                    )
                }
            }
        }

        // ── Status line ───────────────────────────────────────────────────────────────────────
        item {
            if (status.isNotEmpty()) {
                Text(
                    text = status,
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/** The little selection chip used by every picker on this page. */
@Composable
private fun PerfChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        text = label,
        color = if (selected) Color.Black else Color.White,
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) PerfGold else Color.White.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}
