"""Check the Rich Presence image points to the shipped logo in both link modes."""
import hashlib
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
base = root / 'app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/astraforge/discord'
src = (base / 'AstraForgeDiscordPresence.kt').read_text()
url = re.search(r'const val ASTRAFORGE_LOGO_URL\s*=\s*"([^"]+)"', src).group(1)
assert url == ('https://raw.githubusercontent.com/AstraForge-Gaming-Studio/AstraForge-Launcher/'
               'main/assets/astraforge-logo.png')
logo = (root / 'assets/astraforge-logo.png').read_bytes()
assert hashlib.sha256(logo).hexdigest() == 'ed1bb835d52f1c116144bb423a7c3361248b34b51a8d578c704b37e65085378f'
assert logo == (root / 'app_pojavlauncher/src/main/res/drawable-nodpi/astraforge_logo.png').read_bytes()
activity = src.split('private fun sendActivity()', 1)[1].split('private fun send(frame:', 1)[0]
assets, links = activity.split('val assets = JSONObject()', 1)[1].split('if (clickable) {', 1)
assert 'assets.put("large_image", ASTRAFORGE_LOGO_URL)' in assets
assert 'assets.put("small_image", ASTRAFORGE_LOGO_URL)' in assets
assert 'clickable && inGameMode && isValidHttpAssetUrl(it)' in assets
assert 'activity.put("assets", assets)' in links
preview = (base / 'AstraForgeDiscordPresenceCard.kt').read_text().split('fun DiscordRichPresenceLivePreview', 1)[1]
assert 'painterResource(R.drawable.astraforge_logo)' in preview
print('Discord presence logo wiring passed')
