package net.kdt.pojavlaunch.authenticator.impl

import kotlinx.coroutines.runBlocking
import net.kdt.pojavlaunch.PojavApplication
import net.kdt.pojavlaunch.Tools
import net.kdt.pojavlaunch.astraforge.social.SocialBackend
import net.kdt.pojavlaunch.authenticator.AuthType
import net.kdt.pojavlaunch.authenticator.BackgroundLogin
import net.kdt.pojavlaunch.authenticator.accounts.Account
import net.kdt.pojavlaunch.authenticator.accounts.Accounts
import net.kdt.pojavlaunch.authenticator.listener.LoginListener
import java.io.IOException

/** Uses the current AstraForge social login to issue a scoped, expiring game credential. */
class AstraForgeBackgroundLogin : BackgroundLogin {
    companion object {
        @JvmField val CREATOR = BackgroundLogin.Creator { AstraForgeBackgroundLogin() }
    }

    override fun createAccount(listener: LoginListener, code: String) {
        PojavApplication.sExecutorService.execute {
            try {
                val owner = SocialBackend.myUserId() ?: throw IOException("Sign in to AstraForge first")
                val session = runBlocking { SocialBackend.issueGameSession(owner) }
                    ?: throw IOException(SocialBackend.lastError ?: "Could not start an AstraForge game session")
                if (SocialBackend.myUserId() != owner) throw IOException("AstraForge account changed")
                val existing = Accounts.load().accounts.firstOrNull { it.authType == AuthType.ASTRAFORGE && it.astraforgeOwnerId == owner }
                val account = existing ?: Accounts.create { acc -> fill(acc, owner, session) }
                if (existing != null) { fill(account, owner, session); account.save() }
                Tools.runOnUiThread { listener.onLoginDone(account) }
            } catch (error: Exception) {
                Tools.runOnUiThread { listener.onLoginError(error) }
            }
        }
    }

    override fun refreshAccount(listener: LoginListener, account: Account) {
        PojavApplication.sExecutorService.execute {
            try {
                val owner = account.astraforgeOwnerId ?: throw IOException("AstraForge account needs to be added again")
                if (SocialBackend.myUserId() != owner) throw IOException("Sign in to the AstraForge account linked to this player")
                val session = runBlocking { SocialBackend.issueGameSession(owner) }
                    ?: throw IOException(SocialBackend.lastError ?: "Could not renew the AstraForge game session")
                if (SocialBackend.myUserId() != owner || session.name != account.username ||
                    !session.profileId.equals(account.profileId, ignoreCase = true)) throw IOException("AstraForge identity changed")
                fill(account, owner, session)
                account.save()
                Tools.runOnUiThread { listener.onLoginDone(account) }
            } catch (error: Exception) {
                Tools.runOnUiThread { listener.onLoginError(error) }
            }
        }
    }

    private fun fill(account: Account, owner: String, session: SocialBackend.GameSession) {
        account.authType = AuthType.ASTRAFORGE
        account.astraforgeOwnerId = owner
        account.username = session.name
        account.profileId = session.profileId
        account.accessToken = session.token
        account.expiresAt = session.expiresAt
        account.refreshToken = "0"
        account.xuid = null
    }
}
