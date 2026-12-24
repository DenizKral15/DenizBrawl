package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CreatorTier
import com.example.model.FriendlyModifiers
import com.example.model.GameCatalog
import com.example.model.GameModeId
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
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.ComicPillBadge
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.CyanSparkDeep
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.HyperPurpleDeep

@Composable
fun LobbyScreen(
    player: PlayerProfile,
    isGuest: Boolean,
    selectedMode: GameModeId,
    friendlyMode: Boolean,
    modifiers: FriendlyModifiers,
    onSelectMode: (GameModeId) -> Unit,
    onToggleFriendly: (Boolean) -> Unit,
    onUpdateModifiers: (FriendlyModifiers) -> Unit,
    onPlayClick: () -> Unit,
    onTutorialClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBrawlers: () -> Unit,
    onOpenSocial: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_lobby_backdrop) else null
    val brawler = remember(player.selectedBrawlerId) { GameCatalog.brawlerById(player.selectedBrawlerId) }
    val skinDef = remember(player.equippedSkins, brawler.id) {
        player.equippedSkins[brawler.id]?.let { GameCatalog.cosmeticById(it) }
    }
    val staffRole = StaffRole.safeParse(player.staffRole)
    val creatorTier = CreatorTier.safeParse(player.creatorTier)
    val playerTier = PlayerTier.safeParse(player.playerTier)

    var showModeDialog by remember { mutableStateOf(false) }
    var showFriendlyDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_lobby_backdrop,
            contentDescription = "Lobi sahne arka planı",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ArenaInk.copy(alpha = 0.45f), Color.Transparent, ArenaInk.copy(alpha = 0.7f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Player Identity Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ComicCard(
                    containerColor = ArenaNavySurface.copy(alpha = 0.94f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val avEmoji = GameCatalog.cosmeticById(player.avatarId)?.emoji ?: "⭐"
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BrawlGold)
                                    .border(2.dp, ArenaInk, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(avEmoji, fontSize = 18.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.username + if (isGuest) " (Misafir)" else "",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${player.gamerTag} • Sv.${player.level}",
                                    color = CyanSpark,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = "Kupa", tint = BrawlGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${player.trophies}", color = BrawlGold, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (staffRole != StaffRole.NONE) {
                                ComicPillBadge(staffRole.label, staffRole.color)
                            }
                            ComicPillBadge("İçerik: ${creatorTier.label}", creatorTier.color)
                            ComicPillBadge("Oyuncu: ${playerTier.label}", playerTier.color, contentColor = ArenaInk)
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .testTag("open_settings_button")
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArenaNavySurface)
                            .border(2.5.dp, ArenaInk, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = Color.White)
                    }
                    IconButton(
                        onClick = onTutorialClick,
                        modifier = Modifier
                            .testTag("open_tutorial_button")
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrawlGreen)
                            .border(2.5.dp, ArenaInk, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.School, contentDescription = "Öğretici", tint = ArenaInk)
                    }
                }
            }

            // Center Selected Brawler Stage Showcase
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBrawlers() },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val primary = if (skinDef != null) Color(skinDef.primaryTint) else brawler.primaryColor
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(185.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.55f), Color.Transparent)),
                            radius = size.minDimension * 0.52f
                        )
                        // Stylized arena mascot emblem
                        drawCircle(
                            color = primary,
                            radius = size.minDimension * 0.34f,
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                        drawCircle(
                            color = ArenaInk,
                            radius = size.minDimension * 0.34f,
                            center = Offset(size.width / 2f, size.height / 2f),
                            style = Stroke(width = 10f)
                        )
                        drawCircle(
                            color = brawler.accentColor,
                            radius = size.minDimension * 0.14f,
                            center = Offset(size.width * 0.65f, size.height * 0.36f)
                        )
                        drawCircle(
                            color = ArenaInk,
                            radius = size.minDimension * 0.14f,
                            center = Offset(size.width * 0.65f, size.height * 0.36f),
                            style = Stroke(width = 6f)
                        )
                    }
                    Text(
                        text = brawler.symbol,
                        color = Color.White,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp)
                    )
                }
                ComicPillBadge(
                    text = "${brawler.name} • Sv.${if (friendlyMode) 11 else player.brawlerLevel(brawler.id)}" +
                        if (friendlyMode) " (MAX)" else "",
                    backgroundColor = brawler.rarity.color,
                    contentColor = ArenaInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${brawler.roleLabel} • Süper: ${brawler.superName}",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Bottom Action Dock: Mode Selector + Friendly Modifiers + Giant PLAY
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComicCard(
                        containerColor = selectedMode.accentColor,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_selector_card")
                            .clickable { showModeDialog = true }
                    ) {
                        Column {
                            Text(
                                text = selectedMode.label,
                                color = ArenaInk,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Modu değiştir • ${selectedMode.teamSize} kişilik",
                                color = ArenaInk.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    ComicButton(
                        text = if (friendlyMode) "DOSTLUK AÇIK" else "DOSTLUK",
                        onClick = { showFriendlyDialog = true },
                        leadingIcon = Icons.Default.Tune,
                        containerColor = if (friendlyMode) HyperPurple else ArenaNavySurface,
                        bevelColor = if (friendlyMode) HyperPurpleDeep else ArenaInk,
                        contentColor = Color.White,
                        testTag = "friendly_settings_button",
                        height = 54.dp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComicButton(
                        text = "TAKIM",
                        onClick = onOpenSocial,
                        leadingIcon = Icons.Default.Groups,
                        containerColor = CyanSpark,
                        bevelColor = CyanSparkDeep,
                        testTag = "lobby_team_button",
                        height = 58.dp,
                        modifier = Modifier.weight(0.36f)
                    )
                    ComicButton(
                        text = "OYNA!",
                        onClick = onPlayClick,
                        leadingIcon = Icons.Default.PlayArrow,
                        containerColor = BrawlGold,
                        bevelColor = BrawlGoldShadow,
                        testTag = "lobby_play_button",
                        height = 58.dp,
                        modifier = Modifier.weight(0.64f)
                    )
                }
            }
        }
    }

    if (showModeDialog) {
        ModePickerDialog(
            selected = selectedMode,
            onPick = {
                onSelectMode(it)
                showModeDialog = false
            },
            onDismiss = { showModeDialog = false }
        )
    }

    if (showFriendlyDialog) {
        FriendlyModifiersDialog(
            friendlyEnabled = friendlyMode,
            modifiers = modifiers,
            onToggleFriendly = onToggleFriendly,
            onUpdate = onUpdateModifiers,
            onDismiss = { showFriendlyDialog = false }
        )
    }
}

@Composable
private fun ModePickerDialog(
    selected: GameModeId,
    onPick: (GameModeId) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ComicCard(containerColor = ArenaNavySurface, borderColor = BrawlGold, borderWidth = 3.dp) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Oyun Modu Seç", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(GameModeId.entries) { mode ->
                        val active = mode == selected
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(mode.accentColor)
                                .border(if (active) 4.dp else 2.dp, if (active) Color.White else ArenaInk, RoundedCornerShape(14.dp))
                                .clickable { onPick(mode) }
                                .padding(10.dp)
                        ) {
                            Column {
                                Icon(Icons.Default.SportsEsports, contentDescription = null, tint = ArenaInk, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(mode.label, color = ArenaInk, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                                Text(mode.description, color = ArenaInk.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            }
                        }
                    }
                }
                ComicButton(text = "KAPAT", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FriendlyModifiersDialog(
    friendlyEnabled: Boolean,
    modifiers: FriendlyModifiers,
    onToggleFriendly: (Boolean) -> Unit,
    onUpdate: (FriendlyModifiers) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ComicCard(containerColor = ArenaNavySurface, borderColor = HyperPurple, borderWidth = 3.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Dostluk Maçı Ayarları", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Dostluk maçlarında tüm karakterler Seviye 11 (tüm güçlendirmeler açık) oynanır!",
                    color = Color(0xFFD6E3FF),
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dostluk Maçı Aktif", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Switch(checked = friendlyEnabled, onCheckedChange = onToggleFriendly)
                }

                ModifierSlider("Süper Dolum Hızı", "${String.format("%.1f", modifiers.superChargeRate)}x", modifiers.superChargeRate, 0.5f..5f) {
                    onUpdate(modifiers.copy(superChargeRate = it))
                }
                ModifierSlider("Hiperşarj Dolum Hızı", "${String.format("%.1f", modifiers.hyperchargeChargeRate)}x", modifiers.hyperchargeChargeRate, 0.5f..5f) {
                    onUpdate(modifiers.copy(hyperchargeChargeRate = it))
                }
                ModifierSlider("Hareket Hızı", "${String.format("%.1f", modifiers.moveSpeedMultiplier)}x", modifiers.moveSpeedMultiplier, 0.7f..2.5f) {
                    onUpdate(modifiers.copy(moveSpeedMultiplier = it))
                }
                ModifierSlider("Cephane Dolum Hızı", "${String.format("%.1f", modifiers.reloadSpeedMultiplier)}x", modifiers.reloadSpeedMultiplier, 0.5f..4f) {
                    onUpdate(modifiers.copy(reloadSpeedMultiplier = it))
                }
                ModifierSlider("Doğuş Kalkanı Süresi", "${modifiers.spawnShieldSeconds.toInt()} sn", modifiers.spawnShieldSeconds, 0f..10f) {
                    onUpdate(modifiers.copy(spawnShieldSeconds = it))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dost Ateşi", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = modifiers.friendlyFire,
                        onCheckedChange = { onUpdate(modifiers.copy(friendlyFire = it)) }
                    )
                }
                ComicButton(
                    text = "KAYDET",
                    onClick = onDismiss,
                    containerColor = BrawlGreen,
                    bevelColor = BrawlGreenDeep,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ModifierSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, color = BrawlGold, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = BrawlGold, activeTrackColor = HyperPurple)
        )
    }
}
