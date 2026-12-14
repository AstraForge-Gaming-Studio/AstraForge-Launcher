# AstraForge Launcher — Minecraft: Java Edition on Android

<p align="center">
  <img src="assets/astraforge-logo-wide.png" alt="AstraForge Gaming Studio — AstraForge Launcher" width="640" />
</p>

<p align="center">
  <strong>✨ 🚀 ASTRAFORGE LAUNCHER</strong><br>
  <em>Minecraft: Java Edition on Android</em><br>
  Hand-built. Privately kept. Tested on real phones. Maintained by its owner.
</p>

<p align="center">
  <a href="https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform"></a>
  <a href="#-quality-bar"><img src="https://img.shields.io/badge/100%25-Human%20Made-7C3AED?style=for-the-badge" alt="Human Made"></a>
  <a href="#-the-team"><img src="https://img.shields.io/badge/Maintained%20by-entitybrian-F59E0B?style=for-the-badge" alt="Team"></a>
  <a href="#%EF%B8%8F-private-on-purpose"><img src="https://img.shields.io/badge/Privacy-No%20Trackers-111827?style=for-the-badge" alt="Privacy"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge" alt="License"></a>
  <a href="https://discord.gg/RS7q9KaCm6"><img src="https://img.shields.io/badge/Discord-Community%20%26%20suggestions-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Discord"></a>
</p>

<p align="center">
  <a href="https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases"><img src="https://img.shields.io/github/downloads/AstraForge-Gaming-Studio/AstraForge-Launcher/total?style=for-the-badge&label=TOTAL%20DOWNLOADS&color=7C3AED&logo=github&logoColor=white" alt="Total downloads across every release"></a>
  <a href="https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases/latest"><img src="https://img.shields.io/github/downloads/AstraForge-Gaming-Studio/AstraForge-Launcher/latest/total?style=for-the-badge&label=THIS%20RELEASE&color=101014&logo=android&logoColor=3DDC84" alt="Downloads of the latest release"></a>
  <a href="https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases/latest"><img src="https://img.shields.io/github/v/release/AstraForge-Gaming-Studio/AstraForge-Launcher?style=for-the-badge&label=LATEST&color=7C3AED" alt="Latest release"></a>
  <a href="https://astraforge-gaming-studio.github.io/AstraForge-Launcher/"><img src="https://img.shields.io/badge/Website-Live-7C3AED?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Website"></a>
</p>

***

> ⚠️ **CRITICAL PROJECT REBOOT NOTICE (READ FIRST)**  
> The legacy codebase of AstraForge Launcher was completely discontinued and deleted by the developer due to unfixable internal architectural bugs. **This repository represents a completely fresh, optimized, written-from-scratch codebase.** Any historical download pages, third-party mirrors (such as old Appteka links), or legacy forks referencing old builds are completely obsolete and broken. **This is the single official, live, and actively maintained repository for AstraForge Launcher.**

***

## Android package and existing data

The current Android application IDs are `com.astraforge.launcher` (release), `com.astraforge.launcher.debug` (testing), and `com.astraforge.launcher.nightly` (nightly). These are new IDs; previous app builds used `net.al.aerixlauncher` and its variants, while older PojavLauncher builds used `net.kdt.pojavlaunch`. Android treats the AstraForge IDs as separate apps: they will not update an old install or automatically copy private app data. The importer keeps compatibility with both legacy package families. On Android 10 and newer, use the first-run import prompt or **Settings → Import data** to copy supported game files, instances, and control maps; Android 9 and older already share the game-data folder. Accounts, sign-in tokens, preferences, and runtimes do not transfer, so sign in again and download runtimes as needed. Keep the old app installed until the new one is verified. Debug and release builds also remain separate apps and cannot update each other. See [the migration guide](docs/APP_ID_MIGRATION.md) for step-by-step instructions and the [rebrand rollout checklist](docs/ASTRAFORGE_REBRAND.md) for required GitHub, Supabase, OAuth, and Discord setup.

## 🗺️ Quick Links
<p align="center">
  <strong>
    <a href="#-install">▶ Play</a> &nbsp;·&nbsp; 
    <a href="#-discover">🔍 Discover</a> &nbsp;·&nbsp; 
    <a href="#%EF%B8%8F-settings">⚙️ Settings</a> &nbsp;·&nbsp; 
    <a href="#-accounts-skins-and-capes">👤 Offline Accounts & Capes</a> &nbsp;·&nbsp; 
    <a href="#%EF%B8%8F-private-on-purpose">🔒 Private by Design</a>
  </strong>
</p>

## 📸 Screenshots

**Home**

![Home](assets/screenshots/readme-01-home.jpg)

**AstraForge Client**

![AstraForge Client](assets/screenshots/readme-02-astraforge-client.jpg)

**Create New Instance**

![Create New Instance](assets/screenshots/readme-03-create-instance.jpg)

**Instance Management**

![Instance Management](assets/screenshots/readme-04-instance-management.jpg)

**Discover**

![Discover](assets/screenshots/readme-05-discover.jpg)

**Other Releases**

![Other Releases](assets/screenshots/readme-06-other-releases.jpg)

**Wallpapers**

![Wallpapers](assets/screenshots/readme-07-wallpapers.jpg)

**Renderer Settings**

![Renderer Settings](assets/screenshots/readme-08-renderer-settings.jpg)

**Contribution**

![Contribution](assets/screenshots/readme-09-contribution.jpg)

**Skins**

![Skins](assets/screenshots/readme-10-skins.jpg)

---

## 🏆 Why AstraForge?
AstraForge Launcher brings Minecraft: Java Edition instances, renderers, accounts, and optimization tools neatly together under a single native Android client. 

This is **not** a generic, automated app template. This is **not** a bloated team product with commercial analytics trackers bolted onto the side. It is a well-developed, frequently optimized launcher written and deeply tested by its sole owner on multiple physical test phones to ensure that the code which ships is the code that actually runs fluidly in your hands.

> ✨ **One Developer. Zero AI-generation. Real-device verified. Private by default.**

---

## ⚙️ Tools For Your Setup
AstraForge natively organizes launcher layouts, renderer stacks, and instance folders inside one clean workspace.

*   **⚡ Quick Access:** Your most recently launched singleplayer worlds and instances stay right on the main dashboard.
*   **🧩 Serious Render Stack:** Pick the exact engine that maps to your SoC. LTW and LTW Legacy are built completely from source in this repository (covering Minecraft 1.17+ and 1.8–1.16.5 respectively), alongside GL4ES, VirGL, Zink-class (Vulkan), and Mesa architectures. AstraForge bundles dual VGPU parameters for 1.16.5 and older, and picks the renderer from the game version: **1.17 and newer start on LTW, anything below 1.17 starts on Emesis**, with the choice written onto each instance and never taken from a manual pick.
*   **🧮 Smart RAM Allocation:** A global memory allocation slider paired with per-instance overrides for running dense modpacks.
*   **📱 Universal UI Pass:** Responsive UI scaling, menu layouts, skins, and launch hooks are verified across multiple device displays.
*   **🛠️ Agile Deployment:** Polish passes and bug fixes land regularly, with an open automated check hook mapping straight to the GitHub Releases API.

---

## 🛡️ Private. On Purpose.
AstraForge respects user privacy. Your worlds are yours. Your accounts are yours. AstraForge does not take a cut or a look at either.

*   🚫 **No Ads:** No popups, banners, or monetization layers.
*   🚫 **No Network Telemetry:** nothing here uploads cosmetic or appearance state on its own. The optional AstraForge Client HUD snapshot is disabled by default, requires a local opt-in file, and remains in that instance's `config/` folder; it is not uploaded anywhere.
*   🚫 **No Harvesting:** No credential logging or advertising profile is created by the launcher.
*   🔒 **Local-First Security:** Profiles, custom skins, and capes remain on device unless you deliberately use an account, skin service, or social feature that requests a remote connection. Nothing cosmetic adds a network endpoint of its own.
*   📦 **GPL-3.0 Verification:** Fully open-source code so the internal application mechanics are completely inspectable by anyone.

---

## 👤 Accounts, Skins, and Capes
*   **👤 Offline Profiles:** Create an instantaneous local username without region restrictions or network locks. 
*   **👕 Skin Customization:** Equip any standard Java format skin onto offline accounts.
*   **🧥 Cape Customization:** Full companion support for rendering local capes on local offline profiles.
*   **🌐 Microsoft Integration:** Secure OAuth login endpoints for native Java Edition accounts that legitimately own the game.
*   **🔑 Yggdrasil Support:** Native integration for authenticating against alternative third-party login/auth servers.
*   **🖼️ 3D Previews:** Includes a fully animated 3D skin viewer so you can check your character cosmetics before spinning up the Java engine.

---

## 📋 Full Feature List## 📋 Full Feature List

### ▶ Play
*   Unified Play hub linking your file path library and recent worlds together.
*   Instantly boot, tweak, duplicate, delete, and manage local directory instances.
*   Personalize profiles using specialized instance icons (colors, symbols, or emojis).
*   Sort directory structures using instance groups to segregate survival worlds from pack directories.
*   Seamless manual version installations alongside individual game adjustments.

### 🔍 Discover
*   Browse and install modpacks, standalone mods, resource packs, shaders, and custom maps.
*   Sift through databases using full text searching, strict categories, and item favorites.
*   Intelligent target down-patching: assets land directly into their corresponding instance directories rather than a generic downloads folder.

### ⚙️ Settings
*   Full Material You / Material 3 interface integration supporting automatic light and dark styling matching your Android OS theme.
*   Granular accent and background theme coloring controls.
*   Direct version-by-version engine adjustments.
*   Global memory sliders alongside discrete system profiling tools.
*   Multi-language file maps.
*   Clean about documentation confirming project ownership under **entitybrian**.
*   Direct version updates using a strict GitHub Releases API lookup.

### 🎮 In-Game Controls & System Utilities
*   Modular touch control canvas editor allowing you to draft, position, and scale fully customized buttons and layouts.
*   Native physical gamepad translation and controller remapping parameters.
*   Integrated high-level file browser allowing users to tweak configurations, drop mods, move worlds, or run data backups directly inside the application.
*   Per-instance multiplayer server tables supporting instant-connect shortcuts.
*   Real-time system log output terminal for checking runtime exceptions or crash dumps.
*   Direct zip/archive modpack imports.
*   Uncompromised credit matrices—nothing is obscured to force an artificial "minimalist" appearance.

---

## 🛡️ Quality Bar
*   **100% Human-Coded:** Pure handcrafted layout structure. No automated wrappers, no AI passes filling in layouts, and no generated scrap.
*   **Owner Maintained:** The person who writes the modules is the person tracking issues, fixing dependencies, and addressing community reports.
*   **Multi-Device Validation:** Built builds are rigorously evaluated on a cluster of different hardware configurations before moving into stable branches.
*   **Continuous Testing:** AstraForge Nightly CI compiles on every commit and incoming pull request to safeguard against silent deployment breaks.

---

## 🧰 AstraForge at a Glance
AstraForge consolidates instance optimization, engine selection, profile customization, and in-app asset downloads inside an easy-to-use Android application packaging. Our code is distributed under the GNU General Public License v3.0, and our statements outline real capabilities without making generic, platform-wide marketing performance claims.

---

## 👥 The Team
<p align="center">
  <img src="assets/team/entitybrian.jpg" width="140" alt="entitybrian" style="border-radius:50%"><br>
  <strong>entitybrian</strong><br>
  <sub>Owner · Core Developer · Tester · Maintainer</sub>
</p>

<p align="center">
  <a href="https://github.com/AstraForge-Gaming-Studio"><img src="https://img.shields.io/badge/GitHub-entitybrian69--bit-101014?style=for-the-badge&logo=github&logoColor=white" alt="GitHub profile"></a>
  <a href="https://astraforge-gaming-studio.github.io/AstraForge-Launcher/"><img src="https://img.shields.io/badge/Website-AstraForge%20Launcher-7C3AED?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Website"></a>
  <a href="https://discord.gg/RS7q9KaCm6"><img src="https://img.shields.io/badge/Discord-Say%20hello-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Discord"></a>
</p>

entitybrian designs, writes, tests, and ships AstraForge Launcher.

No studio. No outsourced UI. No AI pass that “fills in the screens.”

That is why the product stays coherent: the people who add offline capes are the people who check them on another phone, and who cut a release when it is actually ready.

---

## 📥 Install

1. Download the latest APK from [Releases](https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases).
2. Allow install from this source in Android settings.
3. Open AstraForge, add an offline account or sign in with Microsoft, equip a skin and cape, and play.

**Requires Android 8.0+.** Best on 4 GB RAM or more.

**AstraForge Nightly** builds from CI are for testing — all non-release updates and testing land on that APK: [AstraForge-Nightly.apk](https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases/download/debug-latest/AstraForge-Nightly.apk). Release builds are the ones to keep.

🌐 **Website:** <https://astraforge-gaming-studio.github.io/AstraForge-Launcher/> — screenshots, the full renderer lineup, a setup guide and an FAQ.

---

## 🔄 Updates

Settings → About → Check for update.

AstraForge asks the GitHub Releases API, compares your build, and points you at the newest APK. No mystery JSON. No dead link.

---

## 🤝 Contributing

This is a small project. Help is still welcome.

- ⭐ Star the repo
- 🐛 Open a clear bug report
- 💡 Suggest a feature
- 🌍 Help translate

---

## 💬 Community and suggestions

**Discord channel** — join to talk with other AstraForge users, report a problem, and suggest what should land next.

[![Discord](https://img.shields.io/badge/Discord-Join%20the%20channel-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/RS7q9KaCm6)

**Invite link:** <https://discord.gg/RS7q9KaCm6>

---

## 📜 License

GPL-3.0. See [LICENSE](LICENSE).

Minecraft is a trademark of Mojang Synergies AB. AstraForge Launcher is an independent project and is not affiliated with, endorsed by, or associated with Mojang or Microsoft.

---

<div align="center">

### 🎮 Minecraft: Java Edition, in your pocket.

**Configurable renderers. Private by design. Offline accounts and capes. Updated with care.**

🌐 **[Website](https://astraforge-gaming-studio.github.io/AstraForge-Launcher/)** · 💬 **[Discord](https://discord.gg/RS7q9KaCm6)** · ⭐ [Star AstraForge](https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher) · 📦 [Get the APK](https://github.com/AstraForge-Gaming-Studio/AstraForge-Launcher/releases)

</div>
