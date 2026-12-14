/*
 * AstraForge Launcher UI layer for PojavLauncher.
 * Dedicated Jar Execution destination in the right utility rail, modeled after MojoLauncher
 * (MainMenuFragment + AWTActivity) and PojavLauncher (JavaGUILauncherActivity).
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

import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.astraforge.bridge.PojavNavigator
import net.kdt.pojavlaunch.astraforge.bridge.PojavSettingsBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavTaskBridge
import net.kdt.pojavlaunch.astraforge.components.AstraForgeGhostButton
import net.kdt.pojavlaunch.astraforge.components.AstraForgePrimaryButton
import net.kdt.pojavlaunch.astraforge.components.GlassPanel
import net.kdt.pojavlaunch.astraforge.components.MetaPill
import net.kdt.pojavlaunch.astraforge.components.SectionLabel
import net.kdt.pojavlaunch.astraforge.components.bringFocusedItemIntoView
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeRadii
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeThemeManager
import net.kdt.pojavlaunch.astraforge.ui.AstraForgeNav
import net.kdt.pojavlaunch.astraforge.ui.LauncherSection
import net.kdt.pojavlaunch.contracts.OpenDocumentWithExtension
import net.kdt.pojavlaunch.multirt.MultiRTUtils
import net.kdt.pojavlaunch.multirt.Runtime
import net.kdt.pojavlaunch.prefs.LauncherPreferences

private const val RUNTIME_AUTO = "Auto"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JarExecutionScreen(activity: FragmentActivity, navigate: (LauncherSection) -> Unit) {
    val accent = AstraForgeThemeManager.currentAccent()
    val scope = rememberCoroutineScope()
    val settingsRevision = PojavSettingsBridge.revision
    val taskCount = PojavTaskBridge.taskCount

    var runtimes by remember { mutableStateOf<List<Runtime>>(emptyList()) }
    var selectedRuntimeName by rememberSaveable { mutableStateOf(RUNTIME_AUTO) }
    var runtimeDialogOpen by remember { mutableStateOf(false) }

    var sandboxEnabled by remember(settingsRevision) { mutableStateOf(LauncherPreferences.PREF_JAVA_SANDBOX) }
    var trustNextRun by rememberSaveable { mutableStateOf(false) }
    var openLogOutput by rememberSaveable { mutableStateOf(false) }
    var jvmArgsText by rememberSaveable { mutableStateOf("") }

    var inspecting by remember { mutableStateOf(false) }
    var stagedJar by remember { mutableStateOf<PojavNavigator.JarInspection?>(null) }

    LaunchedEffect(Unit) {
        runtimes = withContext(Dispatchers.IO) {
            runCatching {
                MultiRTUtils.getRuntimes().filter { it.versionString != null && it.javaVersion > 0 }
            }.getOrDefault(emptyList())
        }
    }

    fun launchWithOptions(uri: Uri) {
        if (!PojavNavigator.canRunJar(activity)) return
        val parsedArgs = PojavNavigator.parseJvmArgs(jvmArgsText)
        val runtimeOverride = selectedRuntimeName.takeUnless { it == RUNTIME_AUTO }
        PojavNavigator.runJar(
            context = activity,
            uri = uri,
            javaArgs = parsedArgs,
            trusted = trustNextRun,
            openLogOutput = openLogOutput,
            runtimeName = runtimeOverride
        )
    }

    val executeImmediatelyPicker = rememberLauncherForActivityResult(OpenDocumentWithExtension("jar")) { uri ->
        if (uri != null) launchWithOptions(uri)
    }

    val inspectPicker = rememberLauncherForActivityResult(OpenDocumentWithExtension("jar")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        inspecting = true
        scope.launch {
            val inspected = withContext(Dispatchers.IO) { PojavNavigator.inspectJar(activity, uri) }
            inspecting = false
            if (inspected == null) {
                Toast.makeText(activity, R.string.execute_jar_failed_to_read_file, Toast.LENGTH_LONG).show()
            } else {
                stagedJar = inspected
            }
        }
    }

    val selectedRuntimeSummary = remember(selectedRuntimeName, runtimes) {
        if (selectedRuntimeName == RUNTIME_AUTO) {
            "Auto-detect from .jar"
        } else {
            val match = runtimes.firstOrNull { it.name == selectedRuntimeName }
            if (match != null) "${match.name} (Java ${match.javaVersion})" else selectedRuntimeName
        }
    }

    AstraForgePage(
        title = "Jar execution",
        subtitle = "Execute .jar installers and Java desktop apps using Mojo & Pojav AWT",
        trailing = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaPill(
                    text = if (runtimes.isEmpty()) "No JRE installed" else "${runtimes.size} JREs ready",
                    iconRes = R.drawable.astraforge_ic_java
                )
                AstraForgeGhostButton(
                    text = "Java settings",
                    iconRes = R.drawable.astraforge_ic_settings_filled,
                    onClick = {
                        AstraForgeNav.settingsTab = AstraForgeNav.TAB_JAVA
                        navigate(LauncherSection.SETTINGS)
                    }
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.md)
        ) {
            // Primary Execute Card
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.astraforge_ic_java),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.main_install_jar_file),
                            color = AstraForgeSurface.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Pick a .jar file (OptiFine, Forge, NeoForge, or any Swing/AWT Java tool) to run inside the interactive AWT canvas.",
                            color = AstraForgeSurface.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (taskCount > 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(AstraForgeRadii.control),
                        color = AstraForgeSurface.danger.copy(alpha = 0.16f),
                        border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.danger.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(R.string.tasks_ongoing),
                            color = AstraForgeSurface.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = AstraForgeSpacing.md, vertical = AstraForgeSpacing.sm)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
                ) {
                    AstraForgePrimaryButton(
                        text = stringResource(R.string.main_install_jar_file).uppercase(),
                        iconRes = R.drawable.astraforge_ic_java,
                        accent = accent,
                        enabled = taskCount == 0,
                        onClick = {
                            if (PojavNavigator.canRunJar(activity)) {
                                executeImmediatelyPicker.launch(null)
                            }
                        }
                    )
                    AstraForgeGhostButton(
                        text = if (inspecting) "Inspecting .jar..." else "Select & inspect .jar",
                        iconRes = R.drawable.astraforge_ic_folder_outlined,
                        onClick = {
                            if (!inspecting && PojavNavigator.canRunJar(activity)) {
                                inspectPicker.launch(null)
                            }
                        }
                    )
                }

                // Staged / Inspected JAR preview
                val jar = stagedJar
                if (jar != null) {
                    val autoRuntime = remember(jar, selectedRuntimeName, runtimes) {
                        if (selectedRuntimeName != RUNTIME_AUTO) {
                            selectedRuntimeName
                        } else if (jar.minJavaVersion > 0) {
                            MultiRTUtils.getNearestJreName(jar.minJavaVersion) ?: "None compatible"
                        } else {
                            "Unavailable"
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(AstraForgeRadii.card),
                        color = AstraForgeSurface.panelRaised,
                        border = BorderStroke(AstraForgeSpacing.hairline, accent.copy(alpha = 0.36f))
                    ) {
                        Column(
                            modifier = Modifier.padding(AstraForgeSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = jar.fileName,
                                        color = AstraForgeSurface.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Main-Class: ${jar.mainClass ?: "Missing in MANIFEST.MF"}",
                                        color = if (jar.mainClass != null) AstraForgeSurface.textSecondary else AstraForgeSurface.danger,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "CLEAR",
                                    color = AstraForgeSurface.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .clickable { stagedJar = null }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)
                            ) {
                                MetaPill(Formatter.formatShortFileSize(activity, jar.sizeBytes))
                                MetaPill(
                                    if (jar.minJavaVersion > 0) "Min Java ${jar.minJavaVersion}"
                                    else "Java version unknown"
                                )
                                MetaPill("Runtime: $autoRuntime")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                AstraForgePrimaryButton(
                                    text = "LAUNCH SELECTED .JAR",
                                    iconRes = R.drawable.astraforge_ic_play_arrow_filled,
                                    accent = accent,
                                    enabled = taskCount == 0 && jar.mainClass != null,
                                    onClick = { launchWithOptions(jar.uri) }
                                )
                            }
                        }
                    }
                }
            }

            // Mojo / Pojav Execution Options Card
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("Execution options")

                // Runtime selector
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { runtimeDialogOpen = true },
                    shape = RoundedCornerShape(AstraForgeRadii.card),
                    color = AstraForgeSurface.panelRaised,
                    border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AstraForgeSpacing.md, vertical = AstraForgeSpacing.smPlus),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Java runtime",
                                color = AstraForgeSurface.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Auto reads the .jar class bytecode and selects the nearest compatible JRE, just like MojoLauncher & PojavLauncher.",
                                color = AstraForgeSurface.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        MetaPill(selectedRuntimeSummary)
                    }
                }

                // Java sandbox toggle (synced with LauncherPreferences.PREF_JAVA_SANDBOX)
                JarToggleRow(
                    title = stringResource(R.string.mcl_setting_java_sandbox),
                    subtitle = stringResource(R.string.mcl_setting_java_sandbox_subtitle),
                    checked = sandboxEnabled,
                    accent = accent,
                    onCheckedChange = { enabled ->
                        sandboxEnabled = enabled
                        PojavSettingsBridge.writeBoolean(activity, "java_sandbox", enabled)
                    }
                )

                // Per-run trusted bypass (matches AWTActivity "trusted" extra)
                if (sandboxEnabled) {
                    JarToggleRow(
                        title = "Trust this .jar (bypass sandbox)",
                        subtitle = "Passes trusted=true to AWTActivity so known installers can run without the ProGrade SecurityManager.",
                        checked = trustNextRun,
                        accent = accent,
                        onCheckedChange = { trustNextRun = it }
                    )
                }

                // Open Log Output on Launch (matches AWTActivity "openLogOutput" extra)
                JarToggleRow(
                    title = "Open log output on launch",
                    subtitle = "Automatically opens the live AWT console log overlay while the .jar executes.",
                    checked = openLogOutput,
                    accent = accent,
                    onCheckedChange = { openLogOutput = it }
                )

                // Custom JVM Arguments (matches AWTActivity "javaArgs" extra)
                Column(verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)) {
                    Text(
                        text = "Custom JVM arguments (optional)",
                        color = AstraForgeSurface.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Extra flags passed ahead of the .jar launch (e.g. -Dawt.useSystemAAFontSettings=on). Heap size uses Java settings (${LauncherPreferences.PREF_RAM_ALLOCATION} MB).",
                        color = AstraForgeSurface.textSecondary,
                        fontSize = 11.sp
                    )
                    OutlinedTextField(
                        value = jvmArgsText,
                        onValueChange = { jvmArgsText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                "-Duser.language=en -Dswing.aatext=true",
                                color = AstraForgeSurface.textSecondary.copy(alpha = 0.65f),
                                fontSize = 12.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = AstraForgeSurface.borderSoft,
                            focusedTextColor = AstraForgeSurface.textPrimary,
                            unfocusedTextColor = AstraForgeSurface.textPrimary,
                            cursorColor = accent
                        )
                    )
                }
            }

            // How Mojo & Pojav AWT Execution Works
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("How AWT .jar execution works")
                Text(
                    text = "• Reads META-INF/MANIFEST.MF Main-Class and bytecode version to pick a compatible Java 8 or Java 17+ runtime.\n" +
                        "• Launches the archive with Caciocavallo AWT display, virtual mouse cursor, primary/secondary clicks, keyboard input, copy/paste, and window move controls.\n" +
                        "• Logs output directly to latestlog.txt and the in-window Log Output viewer.",
                    color = AstraForgeSurface.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (runtimeDialogOpen) {
        val options = buildList {
            add(RUNTIME_AUTO to "Auto-detect from .jar (Recommended)")
            runtimes.forEach { rt ->
                add(rt.name to "${rt.name} · Java ${rt.javaVersion}${rt.arch?.let { " ($it)" } ?: ""}")
            }
        }
        AlertDialog(
            onDismissRequest = { runtimeDialogOpen = false },
            containerColor = AstraForgeSurface.panelRaised,
            title = {
                Text(
                    "Select Java runtime",
                    color = AstraForgeSurface.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .selectableGroup()
                ) {
                    items(options) { (key, label) ->
                        val selected = selectedRuntimeName == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringFocusedItemIntoView()
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        selectedRuntimeName = key
                                        runtimeDialogOpen = false
                                    }
                                )
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = accent,
                                    unselectedColor = AstraForgeSurface.textSecondary
                                )
                            )
                            Text(
                                text = label,
                                color = AstraForgeSurface.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        if (key == RUNTIME_AUTO && runtimes.isNotEmpty()) {
                            HorizontalDivider(color = AstraForgeSurface.borderSoft)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { runtimeDialogOpen = false }) {
                    Text("Close", color = accent)
                }
            }
        )
    }
}

@Composable
private fun JarToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        shape = RoundedCornerShape(AstraForgeRadii.card),
        color = AstraForgeSurface.panelRaised,
        border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AstraForgeSpacing.md, vertical = AstraForgeSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = AstraForgeSurface.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = AstraForgeSurface.textSecondary,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.size(AstraForgeSpacing.xs))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AstraForgeSurface.onAccent,
                    checkedTrackColor = accent,
                    uncheckedThumbColor = AstraForgeSurface.textSecondary,
                    uncheckedTrackColor = AstraForgeSurface.panel
                )
            )
        }
    }
}
