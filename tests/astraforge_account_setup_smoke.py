#!/usr/bin/env python3
"""Wiring checks for the launcher account page and the browser PKCE handoff."""
from pathlib import Path
root = Path(__file__).resolve().parents[1] / 'app_pojavlauncher/src/main/java/net/kdt/pojavlaunch'
home = (root/'astraforge/ui/screens/HomeScreen.kt').read_text()
page = (root/'astraforge/ui/screens/AstraForgeAccountSetupScreen.kt').read_text()
cosmetics = (root/'astraforge/ui/screens/SocialProfileScreen.kt').read_text()
nav = (root/'astraforge/ui/AstraForgeLauncherScreen.kt').read_text()
backend = (root/'astraforge/social/SocialBackend.kt').read_text()
assert home.count('AstraForgeAccountHomeCard(accent, actions.astraforgeAccount)') == 2
assert 'Sign in to AstraForge account' in home
assert 'LauncherSection.ASTRAFORGE_ACCOUNT -> AstraForgeAccountSetupScreen' in nav
assert 'beginGoogleSignIn(activity, true)' in page and 'ProfileCosmeticsPage(activity, setupFlow = true' in page
assert 'claimed != null && setupFlow' in cosmetics
assert 'oauth_pkce_verifier' in backend and 'code_challenge_method=s256' in backend
assert 'grant_type=pkce' in backend and 'auth_code' in backend and 'code_verifier' in backend
callback = backend.split('fun completeBrowserSession(',1)[1].split('suspend fun resendConfirmation',1)[0]
assert 'getQueryParameter("code")' in callback and 'access_token"]' not in callback
assert 'remove("oauth_pkce_verifier")' in callback
print('AstraForge home account page and PKCE sign-in wiring passed')
