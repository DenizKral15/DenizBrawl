package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.model.Club
import com.example.model.CreatorTier
import com.example.model.FriendEntry
import com.example.model.PlayerProfile
import com.example.model.PlayerTier
import com.example.model.PublicProfile
import com.example.model.Punishment
import com.example.model.StaffRole
import com.example.model.TeamRoom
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
fun SocialScreen(
    player: PlayerProfile,
    isGuest: Boolean,
    activeMute: Punishment?,
    publicProfiles: List<PublicProfile>,
    friends: List<FriendEntry>,
    clubs: List<Club>,
    currentTeam: TeamRoom?,
    globalMessages: List<ChatMessage>,
    clubMessages: List<ChatMessage>,
    teamMessages: List<ChatMessage>,
    onAddFriend: (PublicProfile) -> Unit,
    onAcceptFriend: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onCreateClub: (name: String, description: String) -> Unit,
    onJoinClub: (Club) -> Unit,
    onLeaveClub: (Club) -> Unit,
    onCreateTeam: () -> Unit,
    onJoinTeamByCode: (String) -> Unit,
    onLeaveTeam: (TeamRoom) -> Unit,
    onSendChat: (channel: String, text: String) -> Unit,
    onUpgradeGuestClick: () -> Unit
) {
    if (isGuest) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ComicCard(containerColor = ArenaNavySurface, borderColor = CyanSpark) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = CyanSpark, modifier = Modifier.size(48.dp))
                    Text("Sosyal Özellikler Kilitli", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Arkadaşlar, Kulüp, Takım ve Global/Kulüp/Takım Sohbet için DenizBrawl İD hesabına geçmelisin.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    ComicButton(
                        text = "DENİZBRAWL İD'YE GEÇ",
                        onClick = onUpgradeGuestClick,
                        containerColor = BrawlGold,
                        bevelColor = BrawlGoldShadow,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sohbet", "Arkadaş", "Kulüp", "Takım")
    val myClub = clubs.firstOrNull { it.id == player.clubId }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        SectionHeader(title = "Sosyal ve Sohbet", subtitle = "${player.gamerTag} • ${friends.size} arkadaş")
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
            0 -> ChatTabContent(
                activeMute = activeMute,
                hasClub = myClub != null,
                hasTeam = currentTeam != null,
                globalMessages = globalMessages,
                clubMessages = clubMessages,
                teamMessages = teamMessages,
                onSend = onSendChat
            )
            1 -> FriendsTabContent(
                myUid = player.userId,
                friends = friends,
                publicProfiles = publicProfiles,
                onAdd = onAddFriend,
                onAccept = onAcceptFriend,
                onRemove = onRemoveFriend
            )
            2 -> ClubsTabContent(
                myClub = myClub,
                clubs = clubs,
                onCreate = onCreateClub,
                onJoin = onJoinClub,
                onLeave = onLeaveClub
            )
            3 -> TeamTabContent(
                team = currentTeam,
                onCreate = onCreateTeam,
                onJoinByCode = onJoinTeamByCode,
                onLeave = onLeaveTeam
            )
        }
    }
}

@Composable
private fun ChatTabContent(
    activeMute: Punishment?,
    hasClub: Boolean,
    hasTeam: Boolean,
    globalMessages: List<ChatMessage>,
    clubMessages: List<ChatMessage>,
    teamMessages: List<ChatMessage>,
    onSend: (String, String) -> Unit
) {
    var channelIdx by remember { mutableIntStateOf(0) }
    val channels = listOf("GLOBAL" to "Global", "CLUB" to "Kulüp", "TEAM" to "Takım")
    var draft by remember { mutableStateOf("") }

    val channelKey = channels[channelIdx].first
    val messages = when (channelKey) {
        "CLUB" -> clubMessages
        "TEAM" -> teamMessages
        else -> globalMessages
    }
    val channelUnavailable = (channelKey == "CLUB" && !hasClub) || (channelKey == "TEAM" && !hasTeam)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            channels.forEachIndexed { idx, (_, label) ->
                val active = channelIdx == idx
                ComicButton(
                    text = label,
                    onClick = { channelIdx = idx },
                    containerColor = if (active) BrawlGold else ArenaNavyDark,
                    bevelColor = if (active) BrawlGoldShadow else ArenaInk,
                    contentColor = if (active) ArenaInk else Color.White,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (activeMute != null) {
            ComicCard(containerColor = BrawlRedDeep, borderColor = BrawlOrange) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.MicOff, contentDescription = null, tint = BrawlGold)
                    Column {
                        Text(activeMute.popupTitle(), color = BrawlGold, style = MaterialTheme.typography.titleMedium)
                        Text(activeMute.popupMessage(), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaNavyDark)
                .border(2.5.dp, ArenaInk, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (channelUnavailable) {
                item {
                    Text(
                        text = if (channelKey == "CLUB") "Kulüp sohbetini kullanmak için bir kulübe katıl!" else "Takım sohbeti için bir takım odası oluştur!",
                        color = Color(0xFFB5C7EE),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else if (messages.isEmpty()) {
                item {
                    Text("Henüz mesaj yok. İlk mesajı sen gönder!", color = Color(0xFFB5C7EE), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(messages) { msg ->
                    val sRole = StaffRole.safeParse(msg.staffRole)
                    val cTier = CreatorTier.safeParse(msg.creatorTier)
                    val pTier = PlayerTier.safeParse(msg.playerTier)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ArenaNavySurface)
                            .border(1.5.dp, ArenaInk, RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(msg.senderName, color = BrawlGold, style = MaterialTheme.typography.titleMedium)
                            if (sRole != StaffRole.NONE) ComicPillBadge(sRole.label, sRole.color)
                            if (cTier != CreatorTier.NORMAL) ComicPillBadge(cTier.label, cTier.color)
                            ComicPillBadge(pTier.label, pTier.color, contentColor = ArenaInk)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(msg.text, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 280) draft = it },
                enabled = activeMute == null && !channelUnavailable,
                singleLine = true,
                placeholder = { Text(if (activeMute != null) "Sessize alındın!" else "Mesaj yaz...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrawlGold,
                    unfocusedBorderColor = CyanSpark,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = ArenaNavyDark,
                    unfocusedContainerColor = ArenaNavyDark
                ),
                modifier = Modifier.weight(1f).testTag("chat_input")
            )
            IconButton(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        onSend(channelKey, text)
                        draft = ""
                    }
                },
                enabled = activeMute == null && !channelUnavailable && draft.isNotBlank(),
                modifier = Modifier
                    .testTag("chat_send_button")
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (activeMute == null && !channelUnavailable) BrawlGold else Color.Gray)
                    .border(2.dp, ArenaInk, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", tint = ArenaInk)
            }
        }
    }
}

@Composable
private fun FriendsTabContent(
    myUid: String,
    friends: List<FriendEntry>,
    publicProfiles: List<PublicProfile>,
    onAdd: (PublicProfile) -> Unit,
    onAccept: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val candidates = publicProfiles.filter {
        it.userId != myUid &&
            friends.none { f -> f.friendUid == it.userId } &&
            (search.isBlank() || it.username.contains(search, true) || it.gamerTag.contains(search, true))
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                placeholder = { Text("Kullanıcı adı veya #DB etiketi ara...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrawlGold,
                    unfocusedBorderColor = CyanSpark,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = ArenaNavyDark,
                    unfocusedContainerColor = ArenaNavyDark
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (friends.isNotEmpty()) {
            item { Text("Arkadaşlarım (${friends.size})", color = BrawlGold, style = MaterialTheme.typography.titleLarge) }
            items(friends) { fr ->
                ComicCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fr.friendUsername, color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("${fr.friendTag} • ${fr.trophies} 🏆 • ${if (fr.status == "PENDING") "İstek" else "Arkadaş"}", color = CyanSpark, style = MaterialTheme.typography.labelSmall)
                        }
                        Row {
                            if (fr.status == "PENDING") {
                                IconButton(onClick = { onAccept(fr.friendUid) }) {
                                    Icon(Icons.Default.Check, contentDescription = "Kabul et", tint = BrawlGreen)
                                }
                            }
                            IconButton(onClick = { onRemove(fr.friendUid) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Sil", tint = BrawlRed)
                            }
                        }
                    }
                }
            }
        }
        item { Text("Oyuncu Bul", color = BrawlGold, style = MaterialTheme.typography.titleLarge) }
        if (candidates.isEmpty()) {
            item { Text("Eklenebilecek başka oyuncu bulunamadı.", color = Color(0xFFB5C7EE), style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(candidates.take(20)) { p ->
                ComicCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.username, color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("${p.gamerTag} • ${p.trophies} 🏆", color = CyanSpark, style = MaterialTheme.typography.labelSmall)
                        }
                        ComicButton(
                            text = "EKLE",
                            onClick = { onAdd(p) },
                            leadingIcon = Icons.Default.PersonAdd,
                            containerColor = BrawlGreen,
                            bevelColor = BrawlGreenDeep,
                            height = 48.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubsTabContent(
    myClub: Club?,
    clubs: List<Club>,
    onCreate: (String, String) -> Unit,
    onJoin: (Club) -> Unit,
    onLeave: (Club) -> Unit
) {
    var clubName by remember { mutableStateOf("") }
    var clubDesc by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        if (myClub != null) {
            item {
                ComicCard(containerColor = ArenaNavySurface, borderColor = BrawlGold) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BrawlGold)
                            Spacer(Modifier.width(6.dp))
                            Text(myClub.name, color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                        }
                        Text(myClub.description.ifBlank { "Açıklama yok." }, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        Text("Başkan: ${myClub.leaderName} • Üye: ${myClub.memberCount}/50 • ${myClub.totalTrophies} 🏆", color = CyanSpark, style = MaterialTheme.typography.labelSmall)
                        ComicButton(
                            text = "KULÜPTEN AYRIL",
                            onClick = { onLeave(myClub) },
                            containerColor = BrawlRed,
                            bevelColor = BrawlRedDeep,
                            contentColor = Color.White,
                            height = 48.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            item {
                ComicCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Yeni Kulüp Kur", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = clubName,
                            onValueChange = { if (it.length <= 32) clubName = it },
                            placeholder = { Text("Kulüp adı") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrawlGold, unfocusedBorderColor = CyanSpark,
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedContainerColor = ArenaNavyDark, unfocusedContainerColor = ArenaNavyDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = clubDesc,
                            onValueChange = { if (it.length <= 200) clubDesc = it },
                            placeholder = { Text("Kulüp açıklaması") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrawlGold, unfocusedBorderColor = CyanSpark,
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedContainerColor = ArenaNavyDark, unfocusedContainerColor = ArenaNavyDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        ComicButton(
                            text = "KULÜP KUR",
                            onClick = {
                                if (clubName.isNotBlank()) {
                                    onCreate(clubName, clubDesc)
                                    clubName = ""; clubDesc = ""
                                }
                            },
                            leadingIcon = Icons.Default.Add,
                            containerColor = BrawlGreen,
                            bevelColor = BrawlGreenDeep,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item { Text("Kulüpler (${clubs.size})", color = BrawlGold, style = MaterialTheme.typography.titleLarge) }
        items(clubs) { club ->
            ComicCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(club.name, color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Text(club.description, color = Color(0xFFD6E3FF), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        Text("Başkan: ${club.leaderName} • ${club.memberCount}/50", color = CyanSpark, style = MaterialTheme.typography.labelSmall)
                    }
                    if (myClub == null) {
                        ComicButton(
                            text = "KATIL",
                            onClick = { onJoin(club) },
                            containerColor = CyanSpark,
                            bevelColor = Color(0xFF0B8AC9),
                            height = 48.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamTabContent(
    team: TeamRoom?,
    onCreate: () -> Unit,
    onJoinByCode: (String) -> Unit,
    onLeave: (TeamRoom) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (team != null) {
            ComicCard(containerColor = ArenaNavySurface, borderColor = HyperPurple) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Takım Odası: ${team.code}", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                    Text("Üyeler (${team.memberUids.size}/3):", color = CyanSpark, style = MaterialTheme.typography.titleMedium)
                    team.memberUids.forEach { uid ->
                        val name = team.memberNames[uid] ?: "Oyuncu"
                        val ready = team.readyMap[uid] == true
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• $name", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                            ComicPillBadge(if (ready) "HAZIR" else "BEKLİYOR", if (ready) BrawlGreen else BrawlOrange, contentColor = ArenaInk)
                        }
                    }
                    ComicButton(
                        text = "TAKIMDAN AYRIL",
                        onClick = { onLeave(team) },
                        containerColor = BrawlRed,
                        bevelColor = BrawlRedDeep,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            ComicCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3 Kişilik Takım Sistemi", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                    ComicButton(
                        text = "TAKIM OLUŞTUR",
                        onClick = onCreate,
                        containerColor = HyperPurple,
                        bevelColor = Color(0xFF6B14B8),
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { if (it.length <= 10) codeInput = it.uppercase() },
                        singleLine = true,
                        placeholder = { Text("Takım kodu gir (örn: AB12CD)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrawlGold, unfocusedBorderColor = CyanSpark,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedContainerColor = ArenaNavyDark, unfocusedContainerColor = ArenaNavyDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ComicButton(
                        text = "KODLA KATIL",
                        onClick = { if (codeInput.isNotBlank()) onJoinByCode(codeInput) },
                        containerColor = CyanSpark,
                        bevelColor = Color(0xFF0B8AC9),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
