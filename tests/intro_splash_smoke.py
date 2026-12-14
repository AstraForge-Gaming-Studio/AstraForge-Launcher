#!/usr/bin/env python3
"""Smoke checks for the hardware-accelerated 1080p60 MP4 intro splash screen."""
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "app_pojavlauncher/src/main/res/raw/astraforge_intro.mp4"
RAW_COMPAT = ROOT / "app_pojavlauncher/src/main/res/raw/astraforge_intro_compat.mp4"
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"

assert RAW.is_file() and RAW.stat().st_size == 3365447, "astraforge_intro.mp4 must preserve original 1080p60 bytes"
assert RAW_COMPAT.is_file() and RAW_COMPAT.stat().st_size > 100_000, "astraforge_intro_compat.mp4 must exist"
head = RAW.read_bytes()[:32]
assert head[4:8] == b"ftyp", "astraforge_intro.mp4 must be a valid MP4 container"
assert RAW_COMPAT.read_bytes()[:32][4:8] == b"ftyp", "astraforge_intro_compat.mp4 must be a valid MP4 container"

gradle = (ROOT / "app_pojavlauncher/build.gradle").read_text()
assert "noCompress += 'mp4'" in gradle

splash_xml = (ROOT / "app_pojavlauncher/src/main/res/drawable/astraforge_splash.xml").read_text()
assert "#FF000000" in splash_xml

test_storage = (JAVA / "TestStorageActivity.java").read_text()
assert "LauncherActivity.EXTRA_PLAY_INTRO" in test_storage
assert "overridePendingTransition(0, 0)" in test_storage

launcher = (JAVA / "LauncherActivity.java").read_text()
assert "EXTRA_PLAY_INTRO" in launcher
assert "shouldPlayIntroOnLaunch" in launcher
assert "AstraForgeIntroController" in launcher
assert "mIntroController.onPause()" in launcher and "mIntroController.onDestroy()" in launcher

intro = (JAVA / "astraforge/ui/AstraForgeIntroSplash.kt").read_text()
assert "TextureView" in intro and "MediaPlayer" in intro
assert "R.raw.astraforge_intro" in intro and "R.raw.astraforge_intro_compat" in intro
assert "prepareAsync()" in intro
assert "MEDIA_INFO_VIDEO_RENDERING_START" in intro
assert "supportsHardware1080p60Avc" in intro
assert "maxOf(cw.toFloat() / vw.toFloat(), ch.toFloat() / vh.toFloat())" in intro
assert "AstraForgeIntroState" in intro

screen = (JAVA / "astraforge/ui/AstraForgeLauncherScreen.kt").read_text()
assert "AstraForgeIntroState.active" in screen
bg = (JAVA / "astraforge/components/AstraForgeBackground.kt").read_text()
assert "AstraForgeIntroState.active" in bg

print("Intro splash screen (1080p60 SurfaceView + MediaPlayer): smoke checks passed")
