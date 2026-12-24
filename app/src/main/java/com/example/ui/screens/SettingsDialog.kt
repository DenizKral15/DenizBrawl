package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.CreatorTier
import com.example.model.PlayerProfile
import com.example.model.PlayerTier
import com.example.model.StaffRole
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.ArenaNavySurface
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGoldShadow
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlGreenDeep
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.BrawlRedDeep
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.ComicPillBadge
import com.example.ui.theme.CyanSpark

@Composable
fun SettingsDialog(
    player: PlayerProfile,
    isGuest: Boolean,
    onChangeMyRoles: (StaffRole, CreatorTier, PlayerTier) -> Unit,
    onReplayTutorial: () -> Unit,
    onUpgradeGuestToGoogle: () -> Unit,
    onTestSessionConflict: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val curStaff = StaffRole.safeParse(player.staffRole)
    val curCreator = CreatorTier.safeParse(player.creatorTier)
    val curPlayer = PlayerTier.safeParse(player.playerTier)

    Dialog(onDismissRequest = onDismiss) {
        ComicCard(containerColor = ArenaNavySurface, borderColor = BrawlGold, borderWidth = 3.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Ayarlar ve Rol Testi", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                Text("${player.username} • ${player.gamerTag}", color = CyanSpark, style = MaterialTheme.typography.bodyMedium)

                Text("Yetki Seviyesi Değiştir:", color = Color.White, style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StaffRole.entries) { r ->
                        ComicPillBadge(
                            text = r.label,
                            backgroundColor = if (curStaff == r) r.color else ArenaNavyDark,
                            modifier = Modifier.clickable { onChangeMyRoles(r, curCreator, curPlayer) }.padding(vertical = 4.dp)
                        )
                    }
                }
                Text("Creator Seviyesi:", color = Color.White, style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CreatorTier.entries) { c ->
                        ComicPillBadge(
                            text = c.label,
                            backgroundColor = if (curCreator == c) c.color else ArenaNavyDark,
                            modifier = Modifier.clickable { onChangeMyRoles(curStaff, c, curPlayer) }.padding(vertical = 4.dp)
                        )
                    }
                }
                Text("Oyuncu Seviyesi:", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlayerTier.entries.forEach { pt ->
                        ComicPillBadge(
                            text = pt.label,
                            backgroundColor = if (curPlayer == pt) pt.color else ArenaNavyDark,
                            contentColor = if (curPlayer == pt) ArenaInk else Color.White,
                            modifier = Modifier.clickable { onChangeMyRoles(curStaff, curCreator, pt) }.padding(vertical = 4.dp)
                        )
                    }
                }

                ComicButton(
                    text = "ÖĞRETİCİYİ TEKRAR OYNA",
                    onClick = { onDismiss(); onReplayTutorial() },
                    containerColor = BrawlGreen,
                    bevelColor = BrawlGreenDeep,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isGuest) {
                    ComicButton(
                        text = "DENİZBRAWL İD'YE GEÇ (MİSAFİRİ SİL)",
                        onClick = { onDismiss(); onUpgradeGuestToGoogle() },
                        containerColor = BrawlGold,
                        bevelColor = BrawlGoldShadow,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ComicButton(
                        text = "BAŞKA CİHAZ BAĞLANTISI TEST ET",
                        onClick = { onDismiss(); onTestSessionConflict() },
                        containerColor = BrawlOrange,
                        bevelColor = Color(0xFFBA5100),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicButton(
                        text = "ÇIKIŞ YAP",
                        onClick = { onDismiss(); onSignOut() },
                        containerColor = BrawlRed,
                        bevelColor = BrawlRedDeep,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ComicButton(
                    text = "KAPAT",
                    onClick = onDismiss,
                    containerColor = ArenaNavyDark,
                    bevelColor = ArenaInk,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
