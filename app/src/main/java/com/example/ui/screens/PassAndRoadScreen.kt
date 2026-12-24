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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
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
import com.example.model.GameCatalog
import com.example.model.PlayerProfile
import com.example.model.RewardTier
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGoldShadow
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlGreenDeep
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.ComicPillBadge
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.GemMagenta
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.HyperPurpleDeep
import com.example.ui.theme.SectionHeader

@Composable
fun PassAndRoadScreen(
    player: PlayerProfile,
    onClaimTrophyMilestone: (RewardTier) -> Unit,
    onClaimPassTier: (RewardTier) -> Unit,
    onBuyPremiumPass: () -> Unit,
    onShopPurchase: (packId: String, label: String, diamondsCost: Long, goldGain: Long, gemsGain: Long, ppGain: Long) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Brawl Pass", "Kupa Yolu", "Dükkan")

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        SectionHeader(
            title = "Ödüller ve Dükkan",
            subtitle = "Pass XP: ${player.passXp} • Kupa: ${player.trophies}"
        )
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
            0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    ComicCard(containerColor = HyperPurpleDeep, borderColor = BrawlGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Brawl Pass Sezon 1", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    if (player.passPremium) "Premium aktif! Tüm ödüller açık." else "Premium açarak özel Leon ve skin ödüllerini kazan!",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (!player.passPremium) {
                                Spacer(Modifier.width(8.dp))
                                ComicButton(
                                    text = "99 Elmas",
                                    onClick = onBuyPremiumPass,
                                    containerColor = BrawlGold,
                                    bevelColor = BrawlGoldShadow,
                                    height = 48.dp
                                )
                            }
                        }
                    }
                }
                items(GameCatalog.brawlPassTiers) { tier ->
                    val key = "pass_${tier.tier}"
                    val claimed = player.claimedPassTiers.contains(key)
                    val unlocked = player.passXp >= tier.requiredValue && (!tier.isPremium || player.passPremium)
                    RewardTierRow(
                        badgeText = "Aşama ${tier.tier}",
                        requirementText = "${tier.requiredValue} XP",
                        rewardLabel = tier.label + if (tier.isPremium) " (Premium)" else "",
                        accentColor = if (tier.isPremium) HyperPurple else BrawlGold,
                        claimed = claimed,
                        unlocked = unlocked,
                        lockedByPremium = tier.isPremium && !player.passPremium,
                        onClaim = { onClaimPassTier(tier) }
                    )
                }
            }

            1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(GameCatalog.trophyRoad) { tier ->
                    val key = "road_${tier.tier}"
                    val claimed = player.claimedTrophyMilestones.contains(key)
                    val unlocked = player.trophies >= tier.requiredValue
                    RewardTierRow(
                        badgeText = "${tier.requiredValue} 🏆",
                        requirementText = "Kupa Hedefi",
                        rewardLabel = tier.label,
                        accentColor = CyanSpark,
                        claimed = claimed,
                        unlocked = unlocked,
                        lockedByPremium = false,
                        onClaim = { onClaimTrophyMilestone(tier) }
                    )
                }
            }

            2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    ShopPackCard(
                        title = "Büyük Altın Paketi",
                        subtitle = "+1500 Altın",
                        costText = "25 Elmas",
                        iconColor = BrawlGold,
                        onClick = { onShopPurchase("gold_big", "1500 Altın", 25, 1500, 0, 0) }
                    )
                }
                item {
                    ShopPackCard(
                        title = "Kristal Mücevher Sandığı",
                        subtitle = "+200 Mücevher",
                        costText = "35 Elmas",
                        iconColor = GemMagenta,
                        onClick = { onShopPurchase("gem_chest", "200 Mücevher", 35, 0, 200, 0) }
                    )
                }
                item {
                    ShopPackCard(
                        title = "Güç Puanı Destesi",
                        subtitle = "+450 Güç Puanı",
                        costText = "20 Elmas",
                        iconColor = Color(0xFFFF59B0),
                        onClick = { onShopPurchase("pp_bundle", "450 Güç Puanı", 20, 0, 0, 450) }
                    )
                }
                item {
                    ShopPackCard(
                        title = "Günlük Ücretsiz Hediye",
                        subtitle = "+100 Altın • +20 Güç Puanı",
                        costText = "ÜCRETSİZ",
                        iconColor = BrawlGreen,
                        onClick = { onShopPurchase("daily_free", "Günlük Hediye", 0, 100, 0, 20) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardTierRow(
    badgeText: String,
    requirementText: String,
    rewardLabel: String,
    accentColor: Color,
    claimed: Boolean,
    unlocked: Boolean,
    lockedByPremium: Boolean,
    onClaim: () -> Unit
) {
    ComicCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor)
                        .border(2.dp, ArenaInk, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (lockedByPremium) Icons.Default.Lock else Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = ArenaInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    ComicPillBadge("$badgeText • $requirementText", ArenaNavyDark, contentColor = accentColor)
                    Spacer(Modifier.height(3.dp))
                    Text(rewardLabel, color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
            ComicButton(
                text = when {
                    claimed -> "ALINDI"
                    unlocked -> "TOPLA"
                    else -> "KİLİTLİ"
                },
                onClick = onClaim,
                enabled = unlocked && !claimed,
                leadingIcon = if (claimed) Icons.Default.Check else null,
                containerColor = if (unlocked && !claimed) BrawlGreen else ArenaNavyDark,
                bevelColor = if (unlocked && !claimed) BrawlGreenDeep else ArenaInk,
                contentColor = if (unlocked && !claimed) ArenaInk else Color.LightGray,
                height = 48.dp
            )
        }
    }
}

@Composable
private fun ShopPackCard(
    title: String,
    subtitle: String,
    costText: String,
    iconColor: Color,
    onClick: () -> Unit
) {
    ComicCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconColor)
                        .border(2.dp, ArenaInk, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = ArenaInk, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text(subtitle, color = BrawlGold, style = MaterialTheme.typography.bodyMedium)
                }
            }
            ComicButton(
                text = costText,
                onClick = onClick,
                containerColor = if (costText == "ÜCRETSİZ") BrawlGreen else CyanSpark,
                bevelColor = if (costText == "ÜCRETSİZ") BrawlGreenDeep else Color(0xFF0B8AC9),
                height = 48.dp
            )
        }
    }
}
