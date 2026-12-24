package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BrawlerDef
import com.example.model.CosmeticDef
import com.example.model.GameCatalog
import com.example.model.PlayerProfile
import com.example.model.UpgradeDef
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.ArenaNavySurface
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGoldShadow
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlGreenDeep
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.ComicPillBadge
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.SectionHeader

@Composable
fun BrawlersScreen(
    player: PlayerProfile,
    onSelectBrawler: (String) -> Unit,
    onUnlockBrawler: (BrawlerDef) -> Unit,
    onUpgradeBrawlerLevel: (BrawlerDef) -> Unit,
    onBuyOrEquipUpgrade: (UpgradeDef) -> Unit,
    onBuyOrEquipCosmetic: (CosmeticDef) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Savaşçılar", "Güçlendirme", "Kozmetikler")
    val activeBrawler = GameCatalog.brawlerById(player.selectedBrawlerId)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        SectionHeader(
            title = "Savaşçılar ve Teçhizat",
            subtitle = "Seçili: ${activeBrawler.name} • Sv.${player.brawlerLevel(activeBrawler.id)}"
        )
        Spacer(Modifier.height(8.dp))
        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = ArenaNavyDark,
            contentColor = BrawlGold,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).border(2.dp, ArenaInk, RoundedCornerShape(12.dp))
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (tabIndex) {
            0 -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(GameCatalog.brawlers) { b ->
                    val unlocked = player.unlockedBrawlerIds.contains(b.id)
                    val selected = player.selectedBrawlerId == b.id
                    val lvl = player.brawlerLevel(b.id)
                    ComicCard(
                        containerColor = if (selected) ArenaNavySurface else ArenaNavyDark,
                        borderColor = if (selected) BrawlGold else ArenaInk,
                        borderWidth = if (selected) 3.5.dp else 2.5.dp,
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.clickable { if (unlocked) onSelectBrawler(b.id) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (unlocked) b.primaryColor else Color.Gray)
                                        .border(2.dp, ArenaInk, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (unlocked) {
                                        Text(b.symbol, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                                    } else {
                                        Icon(Icons.Default.Lock, contentDescription = "Kilitli", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                ComicPillBadge(b.rarity.label, b.rarity.color, contentColor = ArenaInk)
                            }
                            Text(b.name, color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("Can: ${b.baseHp} • ${b.roleLabel}", color = Color(0xFFCFE0FF), style = MaterialTheme.typography.labelSmall)
                            if (unlocked) {
                                ComicButton(
                                    text = if (lvl >= 11) "Sv.11 MAX" else "YÜKSELT (Sv.$lvl)",
                                    onClick = { onUpgradeBrawlerLevel(b) },
                                    enabled = lvl < 11,
                                    leadingIcon = Icons.Default.ArrowUpward,
                                    containerColor = BrawlGreen,
                                    bevelColor = BrawlGreenDeep,
                                    height = 48.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                ComicButton(
                                    text = "${b.unlockDiamonds} Elmas",
                                    onClick = { onUnlockBrawler(b) },
                                    leadingIcon = Icons.Default.Diamond,
                                    containerColor = CyanSpark,
                                    bevelColor = Color(0xFF0B8AC9),
                                    height = 48.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                val brawlerUpgrades = GameCatalog.upgrades.filter { it.brawlerId == activeBrawler.id }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(brawlerUpgrades) { up ->
                        val owned = player.ownedUpgrades.contains(up.id)
                        val kindLabel = when (up.kind) {
                            "GADGET" -> "Aksesuar"
                            "STAR_POWER" -> "Yıldız Gücü"
                            "HYPERCHARGE" -> "Hiperşarj"
                            else -> "Buffie"
                        }
                        val kindColor = when (up.kind) {
                            "GADGET" -> BrawlGreen
                            "STAR_POWER" -> BrawlGold
                            "HYPERCHARGE" -> HyperPurple
                            else -> CyanSpark
                        }
                        ComicCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    ComicPillBadge(kindLabel, kindColor, contentColor = ArenaInk)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${activeBrawler.name} - ${up.name}", color = Color.White, style = MaterialTheme.typography.titleLarge)
                                    Text(up.description, color = Color(0xFFD6E3FF), style = MaterialTheme.typography.bodyMedium)
                                }
                                Spacer(Modifier.width(8.dp))
                                ComicButton(
                                    text = if (owned) "AÇIK" else "${up.goldCost} Altın",
                                    onClick = { onBuyOrEquipUpgrade(up) },
                                    leadingIcon = if (owned) Icons.Default.Check else null,
                                    containerColor = if (owned) BrawlGreen else BrawlGold,
                                    bevelColor = if (owned) BrawlGreenDeep else BrawlGoldShadow,
                                    height = 48.dp
                                )
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(GameCatalog.cosmetics) { cos ->
                    val owned = player.ownedCosmetics.contains(cos.id)
                    val equipped = when (cos.kind) {
                        "PIN" -> player.equippedPin == cos.id
                        "SPRAY" -> player.equippedSpray == cos.id
                        "AVATAR" -> player.avatarId == cos.id
                        else -> player.equippedSkins[cos.brawlerId] == cos.id
                    }
                    val typeLabel = when (cos.kind) {
                        "SKIN" -> "Karakter Skini"
                        "PIN" -> "Pin"
                        "SPRAY" -> "Sprey"
                        else -> "Profil Simgesi"
                    }
                    ComicCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(cos.primaryTint))
                                        .border(2.dp, ArenaInk, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(cos.emoji, fontSize = 22.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    ComicPillBadge(typeLabel, BrawlOrange, contentColor = ArenaInk)
                                    Text(cos.name, color = Color.White, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                            ComicButton(
                                text = when {
                                    equipped -> "KUŞANILDI"
                                    owned -> "KUŞAN"
                                    else -> "${cos.diamondCost} Elmas"
                                },
                                onClick = { onBuyOrEquipCosmetic(cos) },
                                containerColor = when {
                                    equipped -> BrawlGreen
                                    owned -> CyanSpark
                                    else -> DiamondBlue
                                },
                                bevelColor = when {
                                    equipped -> BrawlGreenDeep
                                    else -> Color(0xFF0B8AC9)
                                },
                                height = 48.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
