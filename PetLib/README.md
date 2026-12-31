# PetLib port for AstraForge-Launcher

This module is a modified port of **Zalith Launcher 2 PetLib**, pinned to upstream commit
`5c028b371dcdb6d085dc20c5b94c260afbc650be` (30 December 2026). It is not an official
Zalith Launcher distribution.

The port contains the pure JVM/Kotlin player model, skin/cape handling, CPU and GLES3
rendering paths, idle/interact animation support, and the controller used by AstraForge's
existing XML skin preview. Compose-only preview wrappers and the Rust build are intentionally
not included.

## Notices

- The Kotlin controller and engine sources retain their original GPL-3.0 copyright and
  license headers.
- The original Minecraft Desktop Pet model/rendering core is MIT licensed; see `LICENSE`.
- Third-party animation/model notices are in `THIRD_PARTY_NOTICES.md` and
  `src/main/res/raw/modrinth_license.txt`.
- AstraForge-specific changes include the custom legacy-pose bridge, angry/yawn reactions,
  and the XML `TextureView` integration in the FCL module.

Upstream source:
https://github.com/ZalithLauncher/ZalithLauncher2/tree/5c028b371dcdb6d085dc20c5b94c260afbc650be/PetLib
