/*
 * AstraForge Launcher UI layer for PojavLauncher.
 * "Add Account" page: Microsoft, Ely.by and Offline, plus the installed accounts strip.
 * Follows mirai-launcher-
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/account/LoginMethodScreen.kt
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/account/AccountManagerScreen.kt
 * Sign-in runs through the PojavLauncher login fragments (see PojavAuthBridge).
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
 * You should have received a copy of the GNU General Public License along
 * with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package net.kdt.pojavlaunch.astraforge.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeAccount
import net.kdt.pojavlaunch.astraforge.bridge.PojavAccountBridge
import net.kdt.pojavlaunch.astraforge.bridge.PojavAuth
import net.kdt.pojavlaunch.astraforge.bridge.PojavAuthBridge
import net.kdt.pojavlaunch.astraforge.components.AstraForgeGhostButton
import net.kdt.pojavlaunch.astraforge.components.AstraForgeImageWell
import net.kdt.pojavlaunch.astraforge.components.AstraForgePrimaryButton
import net.kdt.pojavlaunch.astraforge.components.GlassPanel
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeLayoutDefaults
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeRadii
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeThemeManager

@Composable
fun AddAccountScreen(activity: FragmentActivity, onClose: () -> Unit, onOffline: () -> Unit) {
    val accounts = PojavAccountBridge.accounts
    val current = PojavAccountBridge.current
    val accent = AstraForgeThemeManager.currentAccent()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(AstraForgeLayoutDefaults.pagePadding()),
        verticalArrangement = Arrangement.spacedBy(AstraForgeSpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.astraforge_ic_arrow_back),
                    contentDescription = stringResource(R.string.astraforge_create_close),
                    tint = AstraForgeSurface.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.astraforge_account_add_title),
                    color = AstraForgeSurface.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = stringResource(R.string.astraforge_account_add_subtitle),
                    color = AstraForgeSurface.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.md)
        ) {
            AuthCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                iconRes = R.drawable.ic_auth_ms,
                title = "Microsoft",
                subtitle = stringResource(R.string.astraforge_account_microsoft_sub),
                action = stringResource(R.string.astraforge_account_sign_in),
                primary = true,
                onClick = { PojavAuthBridge.openLogin(activity, PojavAuth.MICROSOFT) }
            )
            AuthCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                iconRes = R.drawable.ic_auth_elyby,
                title = "Ely.by",
                subtitle = stringResource(R.string.astraforge_account_elyby_sub),
                action = stringResource(R.string.astraforge_account_sign_in),
                primary = false,
                onClick = { PojavAuthBridge.openLogin(activity, PojavAuth.ELYBY) }
            )
            AuthCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                iconRes = R.drawable.astraforge_head_steve,
                title = "Offline",
                subtitle = stringResource(R.string.astraforge_account_offline_sub),
                action = stringResource(R.string.astraforge_account_create),
                primary = false,
                onClick = onOffline
            )
        }

        // ---- installed accounts ---------------------------------------------------------------
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            radius = AstraForgeRadii.panelSmall,
            contentPadding = AstraForgeSpacing.md
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.sm)) {
                Text(
                    text = stringResource(R.string.astraforge_account_your_accounts),
                    color = AstraForgeSurface.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (accounts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.astraforge_account_none),
                        color = AstraForgeSurface.textMuted,
                        fontSize = 12.sp
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)
                    ) {
                        accounts.forEach { account ->
                            AccountChip(
                                account = account,
                                selected = account == current,
                                accent = accent,
                                onClick = { PojavAccountBridge.select(account) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthCard(
    modifier: Modifier,
    iconRes: Int,
    title: String,
    subtitle: String,
    action: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    val accent = AstraForgeThemeManager.currentAccent()
    val shape = RoundedCornerShape(AstraForgeRadii.cardSmall)
    GlassPanel(modifier = modifier, radius = AstraForgeRadii.cardSmall, contentPadding = AstraForgeSpacing.md) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(46.dp)
            )
        }
        Text(
            text = title,
            color = AstraForgeSurface.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = subtitle,
            color = AstraForgeSurface.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(AstraForgeSpacing.xs))
        if (primary) {
            AstraForgePrimaryButton(
                text = action,
                iconRes = null,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                accent = accent
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(AstraForgeSurface.panelRaised.copy(alpha = 0.2f), CircleShape)
                    .border(BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft), CircleShape)
                    .clickable(role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Text(text = action, color = AstraForgeSurface.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AccountChip(account: AstraForgeAccount, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val shape = CircleShape
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.22f) else AstraForgeSurface.panelRaised.copy(alpha = 0.17f), shape)
            .border(BorderStroke(AstraForgeSpacing.hairline, if (selected) accent else AstraForgeSurface.borderSoft), shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AstraForgeSpacing.sm, vertical = AstraForgeSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AstraForgeSpacing.xs)
    ) {
        AstraForgeImageWell(
            image = account.face,
            fallback = R.drawable.astraforge_ic_person_outlined,
            size = 22.dp,
            radius = 11.dp
        )
        Text(
            text = account.username + " · " + labelFor(account),
            color = if (selected) accent else AstraForgeSurface.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun labelFor(account: AstraForgeAccount): String = when (account.authType.name.lowercase()) {
    "microsoft" -> "Microsoft"
    "ely_by", "elyby" -> "Ely.by"
    "astraforge" -> "AstraForge Auth"
    else -> "Offline"
}
