package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.LiveSpectateArena
import com.example.model.Club
import com.example.model.CreatorTier
import com.example.model.GameCatalog
import com.example.model.LiveMatch
import com.example.model.PlayerProfile
import com.example.model.PlayerTier
import com.example.model.PublicProfile
import com.example.model.PunishmentType
import com.example.model.ServerConfig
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
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.SectionHeader

@Composable
fun AdminPanelScreen(
    me: PlayerProfile,
    serverConfig: ServerConfig?,
    publicProfiles: List<PublicProfile>,
    clubs: List<Club>,
    liveMatches: List<LiveMatch>,
    onRenamePlayer: (targetUid: String, newName: String) -> Unit,
    onAdjustDiamonds: (targetUid: String, op: String, amount: Long) -> Unit, // ADD, SUB, SET
    onAdjustTrophiesOrLevel: (targetUid: String, deltaTrophies: Long, deltaLevel: Long) -> Unit,
    onGrantOrRemoveItem: (targetUid: String, category: String, itemId: String, add: Boolean) -> Unit,
    onSetRoles: (targetUid: String, staffRole: StaffRole, creatorTier: CreatorTier, playerTier: PlayerTier) -> Unit,
    onIssuePunishment: (targetUid: String, targetName: String, type: PunishmentType, reason: String, permanent: Boolean, durationLabel: String, durationMs: Long) -> Unit,
    onEditClub: (clubId: String, newName: String, newDesc: String, newLeaderUid: String, newLeaderName: String) -> Unit,
    onToggleMaintenance: (active: Boolean, message: String) -> Unit,
    onSimulateSessionConflict: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Oyuncular", "Cezalar", "Kulüpler", "Canlı İzle")
    var selectedUid by remember { mutableStateOf(me.userId) }
    val selectedProfile = publicProfiles.firstOrNull { it.userId == selectedUid }
        ?: PublicProfile(userId = me.userId, username = me.username, gamerTag = me.gamerTag, trophies = me.trophies, level = me.level, staffRole = me.staffRole, creatorTier = me.creatorTier, playerTier = me.playerTier)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        val role = StaffRole.safeParse(me.staffRole)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(title = "Yetkili Paneli", subtitle = "Yetki: ${role.label}")
            ComicPillBadge(role.label, role.color, icon = Icons.Default.AdminPanelSettings)
        }
        Spacer(Modifier.height(8.dp))
        TabRow(
            selectedTabIndex = tab,
            containerColor = ArenaNavyDark,
            contentColor = BrawlGold,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).border(2.dp, ArenaInk, RoundedCornerShape(12.dp))
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(title, style = MaterialTheme.typography.labelLarge) })
            }
        }
        Spacer(Modifier.height(10.dp))

        when (tab) {
            0 -> AdminPlayersTab(
                profiles = publicProfiles,
                selected = selectedProfile,
                serverConfig = serverConfig,
                onSelectUid = { selectedUid = it },
                onRenamePlayer = onRenamePlayer,
                onAdjustDiamonds = onAdjustDiamonds,
                onAdjustTrophiesOrLevel = onAdjustTrophiesOrLevel,
                onGrantOrRemoveItem = onGrantOrRemoveItem,
                onSetRoles = onSetRoles,
                onToggleMaintenance = onToggleMaintenance,
                onSimulateSessionConflict = onSimulateSessionConflict
            )
            1 -> AdminPunishmentsTab(
                profiles = publicProfiles,
                selected = selectedProfile,
                onSelectUid = { selectedUid = it },
                onIssuePunishment = onIssuePunishment
            )
            2 -> AdminClubsTab(
                clubs = clubs,
                profiles = publicProfiles,
                onEditClub = onEditClub
            )
            3 -> AdminLiveSpectateTab(liveMatches = liveMatches)
        }
    }
}

@Composable
private fun AdminPlayersTab(
    profiles: List<PublicProfile>,
    selected: PublicProfile,
    serverConfig: ServerConfig?,
    onSelectUid: (String) -> Unit,
    onRenamePlayer: (String, String) -> Unit,
    onAdjustDiamonds: (String, String, Long) -> Unit,
    onAdjustTrophiesOrLevel: (String, Long, Long) -> Unit,
    onGrantOrRemoveItem: (String, String, String, Boolean) -> Unit,
    onSetRoles: (String, StaffRole, CreatorTier, PlayerTier) -> Unit,
    onToggleMaintenance: (Boolean, String) -> Unit,
    onSimulateSessionConflict: () -> Unit
) {
    var nameDraft by remember(selected.userId) { mutableStateOf(selected.username) }
    var diamondInput by remember { mutableStateOf("100") }
    var maintMsg by remember(serverConfig?.maintenanceMessage) {
        mutableStateOf(serverConfig?.maintenanceMessage ?: "Sunucularımız bakım molasındadır.")
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Text("Hedef Oyuncu Seç", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(profiles) { p ->
                    val active = p.userId == selected.userId
                    ComicPillBadge(
                        text = "${p.username} (${p.gamerTag})",
                        backgroundColor = if (active) BrawlGold else ArenaNavyDark,
                        contentColor = if (active) ArenaInk else Color.White,
                        modifier = Modifier.clickable { onSelectUid(p.userId) }.padding(vertical = 4.dp)
                    )
                }
            }
        }

        // Rename & Diamonds
        item {
            ComicCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hesap Adı & Elmaslar", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { if (it.length <= 24) nameDraft = it },
                            singleLine = true,
                            label = { Text("Yeni kullanıcı adı") },
                            colors = adminFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        ComicButton(
                            text = "KAYDET",
                            onClick = { onRenamePlayer(selected.userId, nameDraft) },
                            containerColor = CyanSpark,
                            bevelColor = Color(0xFF0B8AC9),
                            height = 48.dp
                        )
                    }
                    OutlinedTextField(
                        value = diamondInput,
                        onValueChange = { diamondInput = it.filter { ch -> ch.isDigit() }.take(7) },
                        singleLine = true,
                        label = { Text("Elmas Miktarı") },
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val amt = diamondInput.toLongOrNull() ?: 0L
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ComicButton("+$amt", { onAdjustDiamonds(selected.userId, "ADD", amt) }, Modifier.weight(1f), BrawlGreen, BrawlGreenDeep, height = 48.dp)
                        ComicButton("-$amt", { onAdjustDiamonds(selected.userId, "SUB", amt) }, Modifier.weight(1f), BrawlRed, BrawlRedDeep, Color.White, height = 48.dp)
                        ComicButton("=$amt", { onAdjustDiamonds(selected.userId, "SET", amt) }, Modifier.weight(1f), BrawlGold, BrawlGoldShadow, height = 48.dp)
                    }
                }
            }
        }

        // Trophies & Level
        item {
            ComicCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kupa & Seviye Düzenle", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ComicButton("+100 🏆", { onAdjustTrophiesOrLevel(selected.userId, 100, 0) }, Modifier.weight(1f), BrawlGold, BrawlGoldShadow, height = 48.dp)
                        ComicButton("-50 🏆", { onAdjustTrophiesOrLevel(selected.userId, -50, 0) }, Modifier.weight(1f), BrawlOrange, Color(0xFFBA5100), height = 48.dp)
                        ComicButton("+1 Sv", { onAdjustTrophiesOrLevel(selected.userId, 0, 1) }, Modifier.weight(1f), CyanSpark, Color(0xFF0B8AC9), height = 48.dp)
                        ComicButton("-1 Sv", { onAdjustTrophiesOrLevel(selected.userId, 0, -1) }, Modifier.weight(1f), BrawlRed, BrawlRedDeep, Color.White, height = 48.dp)
                    }
                }
            }
        }

        // Grant / Remove Items (Resources / Brawlers / Upgrades / Cosmetics)
        item {
            ComicCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Öğe Ekle / Sil", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ComicButton("+500 Altın", { onGrantOrRemoveItem(selected.userId, "GOLD", "500", true) }, Modifier.weight(1f), BrawlGold, BrawlGoldShadow, height = 48.dp)
                        ComicButton("+100 Mücevher", { onGrantOrRemoveItem(selected.userId, "GEMS", "100", true) }, Modifier.weight(1f), HyperPurple, Color(0xFF6B14B8), Color.White, height = 48.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ComicButton("+Leon Aç", { onGrantOrRemoveItem(selected.userId, "BRAWLER", "leon", true) }, Modifier.weight(1f), BrawlGreen, BrawlGreenDeep, height = 48.dp)
                        ComicButton("-Leon Sil", { onGrantOrRemoveItem(selected.userId, "BRAWLER", "leon", false) }, Modifier.weight(1f), BrawlRed, BrawlRedDeep, Color.White, height = 48.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ComicButton("+Shelly Hiper", { onGrantOrRemoveItem(selected.userId, "UPGRADE", "shelly_hypercharge", true) }, Modifier.weight(1f), HyperPurple, Color(0xFF6B14B8), Color.White, height = 48.dp)
                        ComicButton("+Taç Avatar", { onGrantOrRemoveItem(selected.userId, "COSMETIC", "avatar_crown", true) }, Modifier.weight(1f), CyanSpark, Color(0xFF0B8AC9), height = 48.dp)
                    }
                    Text("Not: Tüm karakterler (${GameCatalog.brawlers.size}) ve kozmetikler desteklenir.", color = Color(0xFFB5C7EE), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Roles & Tiers
        item {
            ComicCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Yetki / Creator / Oyuncu Seviyesi", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                    Text("Yetkili Seviyesi", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StaffRole.entries) { r ->
                            ComicPillBadge(
                                text = r.label,
                                backgroundColor = if (selected.staffRole == r.name) r.color else ArenaNavyDark,
                                modifier = Modifier.clickable {
                                    onSetRoles(selected.userId, r, CreatorTier.safeParse(selected.creatorTier), PlayerTier.safeParse(selected.playerTier))
                                }.padding(vertical = 4.dp)
                            )
                        }
                    }
                    Text("Creator Seviyesi", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CreatorTier.entries) { c ->
                            ComicPillBadge(
                                text = c.label,
                                backgroundColor = if (selected.creatorTier == c.name) c.color else ArenaNavyDark,
                                modifier = Modifier.clickable {
                                    onSetRoles(selected.userId, StaffRole.safeParse(selected.staffRole), c, PlayerTier.safeParse(selected.playerTier))
                                }.padding(vertical = 4.dp)
                            )
                        }
                    }
                    Text("Oyuncu Seviyesi", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlayerTier.entries.forEach { pt ->
                            ComicPillBadge(
                                text = pt.label,
                                backgroundColor = if (selected.playerTier == pt.name) pt.color else ArenaNavyDark,
                                contentColor = if (selected.playerTier == pt.name) ArenaInk else Color.White,
                                modifier = Modifier.clickable {
                                    onSetRoles(selected.userId, StaffRole.safeParse(selected.staffRole), CreatorTier.safeParse(selected.creatorTier), pt)
                                }.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Server maintenance & Session conflict test
        item {
            ComicCard(borderColor = BrawlOrange) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = BrawlOrange)
                            Spacer(Modifier.width(6.dp))
                            Text("Bakım Molası", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                        }
                        Switch(
                            checked = serverConfig?.maintenanceActive == true,
                            onCheckedChange = { onToggleMaintenance(it, maintMsg) }
                        )
                    }
                    OutlinedTextField(
                        value = maintMsg,
                        onValueChange = { if (it.length <= 280) maintMsg = it },
                        singleLine = true,
                        label = { Text("Bakım mesajı") },
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicButton(
                        text = "HESAP PAYLAŞIM KİLİDİNİ TEST ET",
                        onClick = onSimulateSessionConflict,
                        leadingIcon = Icons.Default.DevicesOther,
                        containerColor = BrawlOrange,
                        bevelColor = Color(0xFFBA5100),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminPunishmentsTab(
    profiles: List<PublicProfile>,
    selected: PublicProfile,
    onSelectUid: (String) -> Unit,
    onIssuePunishment: (String, String, PunishmentType, String, Boolean, String, Long) -> Unit
) {
    var reason by remember { mutableStateOf("Uygunsuz davranış") }
    var permanent by remember { mutableStateOf(false) }
    var durationIdx by remember { mutableIntStateOf(0) }
    val durations = listOf(
        Triple("1 Saat", 3_600_000L, "1 Saat"),
        Triple("24 Saat", 86_400_000L, "24 Saat"),
        Triple("7 Gün", 604_800_000L, "7 Gün")
    )

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Text("Ceza Uygulanacak Hesap", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(profiles) { p ->
                    ComicPillBadge(
                        text = p.username,
                        backgroundColor = if (p.userId == selected.userId) BrawlGold else ArenaNavyDark,
                        contentColor = if (p.userId == selected.userId) ArenaInk else Color.White,
                        modifier = Modifier.clickable { onSelectUid(p.userId) }.padding(vertical = 4.dp)
                    )
                }
            }
        }
        item {
            ComicCard(borderColor = BrawlRed) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Block, contentDescription = null, tint = BrawlRed)
                        Spacer(Modifier.width(6.dp))
                        Text("Ceza Formu (${selected.username})", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 220) reason = it },
                        label = { Text("Ceza Sebebi (Reason)") },
                        colors = adminFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Kalıcı Ceza", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Switch(checked = permanent, onCheckedChange = { permanent = it })
                    }
                    if (!permanent) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            durations.forEachIndexed { idx, (label, _, _) ->
                                ComicButton(
                                    text = label,
                                    onClick = { durationIdx = idx },
                                    containerColor = if (durationIdx == idx) BrawlGold else ArenaNavyDark,
                                    bevelColor = if (durationIdx == idx) BrawlGoldShadow else ArenaInk,
                                    contentColor = if (durationIdx == idx) ArenaInk else Color.White,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    val selDur = durations[durationIdx]
                    ComicButton(
                        text = "BAN UYGULA (Engellendin!)",
                        onClick = { onIssuePunishment(selected.userId, selected.username, PunishmentType.BAN, reason, permanent, selDur.third, selDur.second) },
                        containerColor = BrawlRed,
                        bevelColor = BrawlRedDeep,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicButton(
                        text = "MUTE UYGULA (Sessize alındın!)",
                        onClick = { onIssuePunishment(selected.userId, selected.username, PunishmentType.MUTE, reason, permanent, selDur.third, selDur.second) },
                        containerColor = BrawlOrange,
                        bevelColor = Color(0xFFBA5100),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicButton(
                        text = "WARN GÖNDER (Bir uyarı aldın!)",
                        onClick = { onIssuePunishment(selected.userId, selected.username, PunishmentType.WARN, reason, false, "", 0L) },
                        containerColor = BrawlGold,
                        bevelColor = BrawlGoldShadow,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminClubsTab(
    clubs: List<Club>,
    profiles: List<PublicProfile>,
    onEditClub: (String, String, String, String, String) -> Unit
) {
    if (clubs.isEmpty()) {
        ComicCard { Text("Henüz düzenlenecek kulüp yok. Sosyal sekmesinden kulüp oluşturabilirsin.", color = Color.White) }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        items(clubs) { club ->
            var name by remember(club.id) { mutableStateOf(club.name) }
            var desc by remember(club.id) { mutableStateOf(club.description) }
            var leaderUid by remember(club.id) { mutableStateOf(club.leaderUid) }
            ComicCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = BrawlGold)
                        Spacer(Modifier.width(6.dp))
                        Text(club.name, color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                    }
                    OutlinedTextField(value = name, onValueChange = { if (it.length <= 32) name = it }, label = { Text("Kulüp Adı") }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { if (it.length <= 220) desc = it }, label = { Text("Açıklama") }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                    Text("Kulüp Başkanı Seç:", color = CyanSpark, style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(profiles) { p ->
                            ComicPillBadge(
                                text = p.username,
                                backgroundColor = if (leaderUid == p.userId) BrawlGold else ArenaNavyDark,
                                contentColor = if (leaderUid == p.userId) ArenaInk else Color.White,
                                modifier = Modifier.clickable { leaderUid = p.userId }.padding(vertical = 4.dp)
                            )
                        }
                    }
                    val chosenLeaderName = profiles.firstOrNull { it.userId == leaderUid }?.username ?: club.leaderName
                    ComicButton(
                        text = "KULÜBÜ GÜNCELLE",
                        onClick = { onEditClub(club.id, name, desc, leaderUid, chosenLeaderName) },
                        containerColor = BrawlGreen,
                        bevelColor = BrawlGreenDeep,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminLiveSpectateTab(liveMatches: List<LiveMatch>) {
    if (liveMatches.isEmpty()) {
        ComicCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = CyanSpark)
                Spacer(Modifier.height(6.dp))
                Text("Şu anda canlı maç yok", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                Text("Bir maç başladığında burada gerçek zamanlı 2D denetim ekranı görünür.", color = Color(0xFFD6E3FF), style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        items(liveMatches) { match ->
            ComicCard(borderColor = BrawlRed) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Yayıncı: ${match.ownerName}", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    LiveSpectateArena(match = match)
                }
            }
        }
    }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = BrawlGold,
    unfocusedBorderColor = CyanSpark,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = ArenaNavyDark,
    unfocusedContainerColor = ArenaNavyDark
)
