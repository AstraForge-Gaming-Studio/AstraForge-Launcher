#!/usr/bin/env python3
"""Guard the AstraForge purple dashboard, its real data/actions and repository link."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "app_pojavlauncher/src/main"
HOME = (MAIN / "java/net/kdt/pojavlaunch/astraforge/ui/screens/HomeScreen.kt").read_text()
SURFACES = (MAIN / "java/net/kdt/pojavlaunch/astraforge/theme/AstraForgeSurface.kt").read_text()
PREFS = (MAIN / "java/net/kdt/pojavlaunch/astraforge/bridge/AstraForgePreferences.kt").read_text()
SHELL = (MAIN / "java/net/kdt/pojavlaunch/astraforge/ui/AstraForgeLauncherScreen.kt").read_text()
NAV = (MAIN / "java/net/kdt/pojavlaunch/astraforge/ui/AstraForgeNavigationRail.kt").read_text()
SETTINGS = (MAIN / "java/net/kdt/pojavlaunch/astraforge/ui/screens/SettingsScreen.kt").read_text()
FONTS = (MAIN / "java/net/kdt/pojavlaunch/astraforge/theme/AstraForgeFonts.kt").read_text()

assert "val canvas = Color(0xFF080916)" in SURFACES
assert "val accentDefault = Color(0xFF8C44F5)" in SURFACES
assert "val panel: Color get() = glass(Color(0xCC111326))" in SURFACES
assert 'DEFAULT_WALLPAPER = "wp_22_amethyst_geode"' in PREFS
assert (MAIN / "assets/wallpapers/wp_22_amethyst_geode.webp").is_file()
assert "var uiStyle by mutableStateOf(AstraForgeLauncherUiStyle.PREMIUM)" in PREFS
assert "p.getString(KEY_UI_STYLE, AstraForgeLauncherUiStyle.PREMIUM.name)" in PREFS
assert "private fun HomeWelcomeHeader(" in HOME
assert "AstraForgeUiStyleSwitch" not in HOME
assert "LatestReleasePanel(activity, accent" in HOME and "LauncherUpdater.release" in HOME
assert "PojavTaskBridge.taskCount" in HOME and "RecentWorldsPanel(" in HOME
assert 'AstraForgeFontChoice("default", "AstraForge Sans", R.font.font_poppins)' in FONTS
assert '"default" -> R.style.AstraForgeFont_poppins' in FONTS
assert "homeLayoutEntries" in SETTINGS and "AstraForgePreferences.saveUiStyle" in SETTINGS
assert "R.drawable.ic_astraforge_mark" in HOME
assert "account?.username?.let { \"Welcome back, $it\" }" in HOME
assert "selected?.let { \"${it.name} · ${instanceVersionLabel(it.versionId, vanilla)}\" }" in HOME
assert "PojavLaunchBridge.play(activity)" in HOME
assert "PojavInstanceBridge.select(instance)" in HOME
assert "PojavLaunchBridge.play(activity)" in HOME
assert "https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher" in HOME
assert "PojavNavigator.openDiscord(activity)" in HOME
assert "HomeRepositoryCard(accent, actions.repository" in HOME
assert "HomeDiscordCard(accent, actions.discord" in HOME
assert "net.kdt.pojavlaunch.astraforge.ui.screens.SocialJoinToastBanner" in SHELL
assert "desktopNavigationDrawerWidth" in NAV and "AstraForgeSurface.panel.copy(alpha = 0.96f)" in NAV
assert "if ((!desktopDrawer && section != LauncherSection.HOME) || section == LauncherSection.SOCIALS)" in SHELL
rail_source = (MAIN / "java/net/kdt/pojavlaunch/astraforge/ui/AstraForgeNavigationRail.kt").read_text()
import re
section_enum = re.search(r"enum class LauncherSection\s*\{(.*?)\n\}", rail_source, re.S).group(1)
sections = set(re.findall(r"^\s*([A-Z][A-Z0-9_]+)\s*,?\s*(?://.*)?$", section_enum, re.M))
handled = set()
for branch in re.findall(r"((?:LauncherSection\.[A-Z][A-Z0-9_]+\s*,?\s*)+)\s*->", SHELL):
    handled.update(re.findall(r"LauncherSection\.([A-Z][A-Z0-9_]+)", branch))
assert sections == handled, f"Unwired screen routes: {sorted(sections - handled)}"
assert (MAIN / "res/drawable-nodpi/ic_astraforge_mark.png").is_file()
# No synthetic gaming metrics, announcements, or changelog are presented as launcher data.
for fabricated_widget in ('"Statistics"', '"Latest News"', '"Changelog"', '"Achievements"', '"Play Time"'):
    assert fabricated_widget not in HOME, fabricated_widget

print("AstraForge dark-purple dashboard, real launcher data/actions and repository link: passed")
