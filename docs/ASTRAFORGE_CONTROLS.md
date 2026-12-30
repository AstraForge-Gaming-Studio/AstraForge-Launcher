# AstraForge Launcher — Mojo / Pojav control compatibility

This repository is based on the latest upstream **Fold Craft Launcher** source
(`FCL-Team/FoldCraftLauncher`, commit `f967d349572284d57f1c882c4eeae54dd8ce90bd`).
On top of it, the control layout converter has been extended so community layouts
made for **MojoLauncher / PojavLauncher** work directly in FCL-style controllers,
and FCL layouts can be shared back in Mojo format.

## What was added

| File | Purpose |
| --- | --- |
| `FCL/src/main/java/com/mio/controlconverter/CcPojavKeycodes.kt` | Android KeyEvent / GLFW / Mojo special-button -> FCL keycode tables (derived from Mojo's `LayoutConverter` and `LwjglGlfwKeycode`). |
| `FCL/src/main/java/com/mio/controlconverter/CcPojavToFcl.kt` | Pojav/Mojo -> FCL converter: `dynamicX`/`dynamicY` expression evaluator, dp sizing, per-mille positions, keycode auto-detection (Android vs GLFW), drawers -> hidden viewGroups, joysticks -> FCL ROCKER direction controls, styles & opacity. |
| `FCL/src/main/java/com/mio/controlconverter/CcFclToPojav.kt` | FCL -> Pojav/Mojo converter for sharing layouts back with the community. |
| `FCL/src/main/java/com/mio/util/LayoutConverter.kt` | Facade: `isPojavLayout`, `convertPojavToFcl`, `convertFclToPojav`. |
| `FCL/src/main/java/com/tungsten/fcl/ui/controller/ControllerManagePage.kt` | Import auto-detects Mojo/Pojav JSON and converts it; share menu gained "Share as Mojo/Pojav layout". |
| `FCL/src/test/java/com/mio/controlconverter/PojavControlConverterTest.kt` | JVM unit tests for keycodes, special buttons, expressions, drawers, joysticks and round-trip conversion. |

## How it maps

| Mojo / Pojav | Fold Craft Launcher |
| --- | --- |
| `mControlDataList[]` | `viewGroups[].viewData.buttonList[]` |
| `mDrawerDataList[]` | hidden `viewGroups` toggled via `bindViewGroup` |
| `mJoystickDataList[]` | `directionList[]` with `ROCKER` style and WASD keycodes |
| `dynamicX` / `dynamicY` (`${screen_width}`, `${margin}`, ...) | 0..1000 `xPosition` / `yPosition` |
| `width` / `height` (dp) | `ABSOLUTE` `absoluteWidth` / `absoluteHeight` |
| Android keycodes (W=51, Space=62, Shift=59) or legacy GLFW (W=87, Space=32, Shift=340) | Linux-style keycodes (W=17, Space=57, Shift=42) |
| Negative special buttons (-3 left click, -4 right click, -7/-8 scroll, -1 keyboard, ...) | 1000-series `outputKeycodes` and `input` / `switchTouchMode` / `switchMouseMode` / `openMenu` flags |

## Building

All upstream binary runtime assets (JRE tarballs, `.aar` renderer libraries, `.so` native
libraries, `.jar`s, keystores) are included in the first commit, so no extra fetch step is
needed:

```bash
./gradlew :FCL:assembleDebug
./gradlew :FCL:testDebugUnitTest --tests com.mio.controlconverter.PojavControlConverterTest
```

## Licenses

- Upstream Fold Craft Launcher — GPL-3.0 (`LICENSE`)
- MojoLauncher / PojavLauncher keycode tables (factual mappings) — LGPL-3.0
- `com.mio.controlconverter` (FCL's ZL2 converter) — MIT (`control-converter`)
