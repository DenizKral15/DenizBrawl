package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FriendlyModifiers
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.PlayerProfile
import com.example.ui.theme.ArenaBushDark
import com.example.ui.theme.ArenaBushGreen
import com.example.ui.theme.ArenaCrateWood
import com.example.ui.theme.ArenaGroundDark
import com.example.ui.theme.ArenaGroundLight
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.ArenaNavySurface
import com.example.ui.theme.ArenaPoison
import com.example.ui.theme.ArenaWallStone
import com.example.ui.theme.ArenaWallTop
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.ComicPillBadge
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.GemMagenta
import com.example.ui.theme.HyperPurple
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun ArenaScreen(
    player: PlayerProfile,
    mode: GameModeId,
    friendly: Boolean,
    modifiers: FriendlyModifiers,
    isTutorial: Boolean,
    onLiveTelemetry: (timeLeftSec: Int, blueScore: Int, redScore: Int, stormRatio: Float, summary: String, status: String) -> Unit,
    onMatchFinished: (MatchResult) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val brawler = remember(player.selectedBrawlerId) { GameCatalog.brawlerById(player.selectedBrawlerId) }
    val skinDef = remember(player.equippedSkins, brawler.id) {
        player.equippedSkins[brawler.id]?.let { GameCatalog.cosmeticById(it) }
    }
    val pinEmoji = remember(player.equippedPin) { GameCatalog.cosmeticById(player.equippedPin)?.emoji ?: "😄" }
    val sprayEmoji = remember(player.equippedSpray) { GameCatalog.cosmeticById(player.equippedSpray)?.emoji ?: "⭐" }

    val engine = remember(mode, brawler.id, friendly, isTutorial) {
        ArenaEngine(
            mode = mode,
            playerBrawler = brawler,
            playerLevel = player.brawlerLevel(brawler.id),
            playerName = player.username,
            skinTint = skinDef?.primaryTint,
            equippedPinEmoji = pinEmoji,
            equippedSprayEmoji = sprayEmoji,
            hasGadget = player.ownedUpgrades.contains("${brawler.id}_gadget"),
            hasStarPower = player.ownedUpgrades.contains("${brawler.id}_starpower"),
            hasHypercharge = player.ownedUpgrades.contains("${brawler.id}_hypercharge"),
            hasBuffie = player.ownedUpgrades.contains("${brawler.id}_buffie"),
            friendly = friendly,
            modifiers = modifiers,
            isTutorial = isTutorial
        )
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var moveVec by remember { mutableStateOf(Offset.Zero) }
    var aimVec by remember { mutableStateOf(Offset.Zero) }
    var aimDragging by remember { mutableStateOf(false) }
    var pendingFire by remember { mutableStateOf(false) }
    var pendingAutoAim by remember { mutableStateOf(false) }

    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (!engine.finished) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                engine.step(
                    dtRaw = dt,
                    moveX = moveVec.x,
                    moveY = moveVec.y,
                    aimActive = aimDragging,
                    aimX = aimVec.x,
                    aimY = aimVec.y,
                    fireTrigger = pendingFire,
                    autoAimTrigger = pendingAutoAim
                )
                pendingFire = false
                pendingAutoAim = false
                frameTick++
            }
        }
        val res = engine.result
        if (res != null) {
            onLiveTelemetry(0, engine.blueScore, engine.redScore, engine.stormRadius / 1200f, engine.exportTelemetry(), "FINISHED")
        }
    }

    // Periodic telemetry upload for Staff Panel Live Spectating
    LaunchedEffect(engine) {
        if (!isTutorial) {
            while (!engine.finished) {
                onLiveTelemetry(
                    engine.timeLeft.toInt(),
                    engine.blueScore,
                    engine.redScore,
                    engine.stormRadius / 1200f,
                    engine.exportTelemetry(),
                    "LIVE"
                )
                delay(1800L)
            }
        }
    }

    val p = engine.player
    val readTick = frameTick // triggers redraws

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaInk)
    ) {
        // Real-time 2D Arena Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val unused = readTick
            val camX = (p.x - size.width / 2f).coerceIn(-120f, ARENA_W - size.width + 120f)
            val camY = (p.y - size.height / 2f).coerceIn(-120f, ARENA_H - size.height + 120f)
            val shakeX = if (engine.screenShake > 0f) (Random.nextFloat() - 0.5f) * engine.screenShake else 0f
            val shakeY = if (engine.screenShake > 0f) (Random.nextFloat() - 0.5f) * engine.screenShake else 0f
            val ox = -camX + shakeX
            val oy = -camY + shakeY

            // Ground tiles
            val tile = 90f
            var gx = 0f
            while (gx < ARENA_W) {
                var gy = 0f
                while (gy < ARENA_H) {
                    val alt = (((gx / tile).toInt() + (gy / tile).toInt()) % 2 == 0)
                    drawRect(
                        color = if (alt) ArenaGroundLight else ArenaGroundDark,
                        topLeft = Offset(gx + ox, gy + oy),
                        size = Size(tile, tile)
                    )
                    gy += tile
                }
                gx += tile
            }

            // Arena border
            drawRect(
                color = ArenaInk,
                topLeft = Offset(ox, oy),
                size = Size(ARENA_W, ARENA_H),
                style = Stroke(width = 16f)
            )

            // Hot Zone circle
            if (mode == GameModeId.HOT_ZONE) {
                drawCircle(
                    color = BrawlGold.copy(alpha = 0.25f),
                    radius = 155f,
                    center = Offset(ARENA_W / 2f + ox, ARENA_H / 2f + oy)
                )
                drawCircle(
                    color = BrawlGold,
                    radius = 155f,
                    center = Offset(ARENA_W / 2f + ox, ARENA_H / 2f + oy),
                    style = Stroke(width = 8f)
                )
            }

            // Ground sprays
            engine.sprays.forEach { sp ->
                drawCircle(
                    color = Color(sp.colorLong).copy(alpha = 0.45f),
                    radius = 30f,
                    center = Offset(sp.x + ox, sp.y + oy)
                )
                drawCircle(
                    color = ArenaInk.copy(alpha = 0.6f),
                    radius = 30f,
                    center = Offset(sp.x + ox, sp.y + oy),
                    style = Stroke(width = 4f)
                )
            }

            // Safes (Heist)
            engine.safes.forEach { safe ->
                if (safe.hp > 0) {
                    val sx = safe.x + ox
                    val sy = safe.y + oy
                    val col = if (safe.team == 0) CyanSpark else BrawlRed
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(sx - 44f, sy - 44f),
                        size = Size(88f, 88f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = ArenaInk,
                        topLeft = Offset(sx - 44f, sy - 44f),
                        size = Size(88f, 88f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 6f)
                    )
                    val pct = safe.hp.toFloat() / safe.maxHp
                    drawRect(ArenaInk, Offset(sx - 46f, sy - 64f), Size(92f, 12f))
                    drawRect(col, Offset(sx - 44f, sy - 62f), Size(88f * pct, 8f))
                }
            }

            // Obstacles
            engine.obstacles.forEach { ob ->
                if (!ob.alive) return@forEach
                val left = ob.x + ox
                val top = ob.y + oy
                when (ob.kind) {
                    ObstacleKind.WALL -> {
                        drawRoundRect(ArenaInk, Offset(left, top + 8f), Size(ob.w, ob.h), CornerRadius(12f, 12f))
                        drawRoundRect(ArenaWallStone, Offset(left, top), Size(ob.w, ob.h), CornerRadius(12f, 12f))
                        drawRoundRect(ArenaWallTop, Offset(left + 4f, top + 4f), Size(ob.w - 8f, ob.h * 0.55f), CornerRadius(8f, 8f))
                        drawRoundRect(ArenaInk, Offset(left, top), Size(ob.w, ob.h), CornerRadius(12f, 12f), style = Stroke(4f))
                    }
                    ObstacleKind.CRATE -> {
                        drawRoundRect(ArenaCrateWood, Offset(left, top), Size(ob.w, ob.h), CornerRadius(10f, 10f))
                        drawRoundRect(ArenaInk, Offset(left, top), Size(ob.w, ob.h), CornerRadius(10f, 10f), style = Stroke(4f))
                        drawLine(ArenaInk.copy(alpha = 0.5f), Offset(left + 8f, top + 8f), Offset(left + ob.w - 8f, top + ob.h - 8f), strokeWidth = 4f)
                        val pct = ob.hp.toFloat() / ob.maxHp
                        drawRect(ArenaInk, Offset(left + 4f, top - 12f), Size(ob.w - 8f, 8f))
                        drawRect(BrawlGold, Offset(left + 5f, top - 11f), Size((ob.w - 10f) * pct, 6f))
                    }
                    ObstacleKind.BUSH -> {
                        val playerInside = p.x > ob.x && p.x < ob.x + ob.w && p.y > ob.y && p.y < ob.y + ob.h
                        val alpha = if (playerInside) 0.45f else 0.92f
                        drawRoundRect(ArenaBushDark.copy(alpha = alpha), Offset(left, top + 4f), Size(ob.w, ob.h), CornerRadius(18f, 18f))
                        drawRoundRect(ArenaBushGreen.copy(alpha = alpha), Offset(left, top), Size(ob.w, ob.h), CornerRadius(18f, 18f))
                    }
                }
            }

            // Pickups
            engine.pickups.forEach { pk ->
                val cx = pk.x + ox
                val cy = pk.y + oy
                val col = when (pk.kind) {
                    "GEM" -> GemMagenta
                    "POWER_CUBE" -> BrawlGreen
                    else -> BrawlGold
                }
                drawCircle(col, radius = 15f, center = Offset(cx, cy))
                drawCircle(ArenaInk, radius = 15f, center = Offset(cx, cy), style = Stroke(4f))
                drawCircle(Color.White.copy(alpha = 0.7f), radius = 5f, center = Offset(cx - 4f, cy - 4f))
            }

            // Actors
            engine.actors.forEach { a ->
                if (!a.alive) return@forEach
                val hiddenInStealth = a.stealthTimer > 0f && !a.isPlayer && a.team != 0
                if (hiddenInStealth) return@forEach
                val ax = a.x + ox
                val ay = a.y + oy
                val radius = if (a.isSummon) 19f else 26f
                val alpha = if (a.stealthTimer > 0f) 0.42f else 1f
                val bodyColor = if (a.skinTint != null) Color(a.skinTint!!) else a.brawler.primaryColor

                // Team ring
                val ringColor = when {
                    a.isPlayer -> BrawlGold
                    a.team == 0 -> CyanSpark
                    else -> BrawlRed
                }
                drawCircle(ringColor.copy(alpha = alpha), radius = radius + 6f, center = Offset(ax, ay), style = Stroke(5f))

                // Hypercharge aura
                if (a.hyperActiveTimer > 0f) {
                    drawCircle(HyperPurple.copy(alpha = 0.5f), radius = radius + 14f, center = Offset(ax, ay))
                }
                // Spawn shield
                if (a.shieldTimer > 0f) {
                    drawCircle(CyanSpark.copy(alpha = 0.3f), radius = radius + 11f, center = Offset(ax, ay))
                    drawCircle(CyanSpark, radius = radius + 11f, center = Offset(ax, ay), style = Stroke(3f))
                }

                // Body
                drawCircle(bodyColor.copy(alpha = alpha), radius = radius, center = Offset(ax, ay))
                drawCircle(ArenaInk.copy(alpha = alpha), radius = radius, center = Offset(ax, ay), style = Stroke(5f))

                // Weapon direction dot
                val wx = ax + kotlin.math.cos(a.angle) * (radius + 6f)
                val wy = ay + kotlin.math.sin(a.angle) * (radius + 6f)
                drawCircle(a.brawler.accentColor.copy(alpha = alpha), radius = 9f, center = Offset(wx, wy))
                drawCircle(ArenaInk.copy(alpha = alpha), radius = 9f, center = Offset(wx, wy), style = Stroke(3f))

                // HP bar
                val hpPct = (a.hp.toFloat() / a.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                drawRect(ArenaInk, Offset(ax - 30f, ay - radius - 18f), Size(60f, 10f))
                drawRect(if (a.team == 0) BrawlGreen else BrawlRed, Offset(ax - 28f, ay - radius - 16f), Size(56f * hpPct, 6f))
            }

            // Projectiles
            engine.projectiles.forEach { pr ->
                drawCircle(Color(pr.colorLong), radius = pr.radius, center = Offset(pr.x + ox, pr.y + oy))
                drawCircle(ArenaInk, radius = pr.radius, center = Offset(pr.x + ox, pr.y + oy), style = Stroke(3f))
            }

            // Poison storm ring in Showdown
            if (mode.isShowdown && !isTutorial) {
                drawCircle(
                    color = ArenaPoison.copy(alpha = 0.7f),
                    radius = engine.stormRadius,
                    center = Offset(ARENA_W / 2f + ox, ARENA_H / 2f + oy),
                    style = Stroke(width = 18f)
                )
            }

            // Player aim line
            if (p.alive && aimDragging && hypot(aimVec.x, aimVec.y) > 0.15f) {
                val ax = p.x + ox
                val ay = p.y + oy
                val dist = p.brawler.range
                drawLine(
                    color = Color.White.copy(alpha = 0.75f),
                    start = Offset(ax, ay),
                    end = Offset(ax + aimVec.x * dist, ay + aimVec.y * dist),
                    strokeWidth = 10f
                )
            }
        }

        // Floating damage/pin overlays
        engine.actors.firstOrNull { it.isPlayer && it.pinTimer > 0f }?.let {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-64).dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(2.dp, ArenaInk, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(it.activePin, fontSize = 20.sp)
            }
        }

        // Top HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ComicPillBadge(
                text = if (isTutorial) "ÖĞRETİCİ" else if (friendly) "DOSTLUK • ${mode.shortLabel}" else mode.label,
                backgroundColor = if (friendly) HyperPurple else mode.accentColor,
                contentColor = ArenaInk
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaNavySurface.copy(alpha = 0.92f))
                    .border(2.dp, ArenaInk, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode.isShowdown) {
                    Text(
                        text = "Kalan: ${engine.blueScore}",
                        color = BrawlGold,
                        style = MaterialTheme.typography.titleLarge
                    )
                } else {
                    Text("${engine.blueScore}", color = CyanSpark, style = MaterialTheme.typography.titleLarge)
                    Text("  -  ", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text("${engine.redScore}", color = BrawlRed, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${engine.timeLeft.toInt()}s",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ArenaNavyDark.copy(alpha = 0.85f))
                    .border(2.dp, ArenaInk, CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Maçtan çık", tint = Color.White)
            }
        }

        // Gem grab countdown banner
        if (engine.gemCountdown > 0f) {
            ComicPillBadge(
                text = "GERİ SAYIM: ${engine.gemCountdown.toInt()} sn",
                backgroundColor = if (engine.gemLeadingTeam == 0) CyanSpark else BrawlRed,
                contentColor = ArenaInk,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            )
        }

        // Tutorial hint card
        if (isTutorial && !engine.finished) {
            val hint = when (engine.tutorialStep) {
                0 -> "1/4 Sol joystick ile hareket et!"
                1 -> "2/4 Sağ joystick veya dokunmayla ateş et!"
                2 -> "3/4 Kutuyu kır veya elması topla!"
                else -> "4/4 Altın Süper butonuna bas!"
            }
            ComicCard(
                containerColor = BrawlGold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 60.dp, start = 24.dp, end = 24.dp)
            ) {
                Text(hint, color = ArenaInk, style = MaterialTheme.typography.titleMedium)
            }
        }

        // Player ammo bar (bottom center)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) { idx ->
                    val fill = (p.ammo - idx).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(ArenaNavyDark)
                            .border(2.dp, ArenaInk, RoundedCornerShape(5.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .height(10.dp)
                                .background(if (fill >= 1f) BrawlOrange else BrawlGold.copy(alpha = 0.7f))
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Pin button
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ArenaNavySurface)
                        .border(2.5.dp, ArenaInk, CircleShape)
                        .clickable { engine.triggerPin() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.EmojiEmotions, contentDescription = "Pin gönder", tint = BrawlGold, modifier = Modifier.size(24.dp))
                }
                // Spray button
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ArenaNavySurface)
                        .border(2.5.dp, ArenaInk, CircleShape)
                        .clickable { engine.triggerSpray() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.FormatPaint, contentDescription = "Sprey bas", tint = CyanSpark, modifier = Modifier.size(22.dp))
                }
            }
        }

        // Left Movement Virtual Joystick
        VirtualJoystick(
            color = CyanSpark,
            onVector = { moveVec = it },
            onRelease = { moveVec = Offset.Zero },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 24.dp, bottom = 36.dp)
        )

        // Right Combat Controls (Hypercharge, Gadget, Super, Aim/Fire)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 30.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Hypercharge button
                val hyperReady = p.hasHypercharge && p.hyperCharge >= 100f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (hyperReady) HyperPurple else ArenaNavyDark.copy(alpha = 0.85f))
                        .border(2.5.dp, if (hyperReady) Color.White else ArenaInk, CircleShape)
                        .clickable { engine.triggerHypercharge() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.FlashOn, contentDescription = "Hiperşarj", tint = if (hyperReady) Color.White else Color(0xFF8C70B5), modifier = Modifier.size(24.dp))
                }
                // Gadget button
                val gadgetReady = p.gadgetCharges > 0
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (gadgetReady) BrawlGreen else ArenaNavyDark.copy(alpha = 0.85f))
                        .border(2.5.dp, ArenaInk, CircleShape)
                        .clickable { engine.triggerGadget() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Shield, contentDescription = "Aksesuar", tint = if (gadgetReady) ArenaInk else Color.Gray, modifier = Modifier.size(18.dp))
                        Text("${p.gadgetCharges}", color = if (gadgetReady) ArenaInk else Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // Super button
                val superReady = p.superCharge >= 100f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(if (superReady) BrawlGold else ArenaNavySurface)
                        .border(3.dp, if (superReady) Color.White else ArenaInk, CircleShape)
                        .clickable { engine.triggerSuper() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Star, contentDescription = "Süper", tint = if (superReady) ArenaInk else Color.Gray, modifier = Modifier.size(24.dp))
                        Text("${p.superCharge.toInt()}%", color = if (superReady) ArenaInk else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                // Aim / Fire Joystick
                VirtualJoystick(
                    color = BrawlRed,
                    icon = Icons.Default.GpsFixed,
                    sizeDp = 112,
                    onVector = {
                        aimDragging = true
                        aimVec = it
                    },
                    onRelease = {
                        if (hypot(aimVec.x, aimVec.y) > 0.15f) pendingFire = true
                        else pendingAutoAim = true
                        aimDragging = false
                        aimVec = Offset.Zero
                    }
                )
            }
        }

        // End of match overlay
        val matchResult = engine.result
        if (engine.finished && matchResult != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArenaInk.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                ComicCard(
                    containerColor = ArenaNavySurface,
                    borderColor = if (matchResult.victory) BrawlGold else BrawlRed,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .padding(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (matchResult.victory) "ZAFER!" else "YENİLGİ",
                            color = if (matchResult.victory) BrawlGold else BrawlRed,
                            style = MaterialTheme.typography.displaySmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(matchResult.placementText, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ComicPillBadge(
                                text = (if (matchResult.trophyDelta >= 0) "+" else "") + "${matchResult.trophyDelta} Kupa",
                                backgroundColor = if (matchResult.trophyDelta >= 0) BrawlGold else BrawlRed,
                                contentColor = ArenaInk
                            )
                            ComicPillBadge("+${matchResult.goldEarned} Altın", BrawlOrange, contentColor = ArenaInk)
                            ComicPillBadge("+${matchResult.passXpEarned} XP", HyperPurple)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Eliminasyon: ${engine.kills} • Hasar: ${engine.damageDealt}", color = Color(0xFFD6E3FF), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(18.dp))
                        ComicButton(
                            text = "LOBİYE DÖN",
                            onClick = { onMatchFinished(matchResult) },
                            containerColor = BrawlGreen,
                            bevelColor = Color(0xFF179634),
                            contentColor = ArenaInk,
                            testTag = "match_return_lobby_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    color: Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    sizeDp: Int = 118,
    onVector: (Offset) -> Unit,
    onRelease: () -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxR = sizeDp * 0.34f * 2.5f

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(ArenaNavyDark.copy(alpha = 0.55f))
            .border(3.dp, color.copy(alpha = 0.85f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val d = offset - c
                        val m = hypot(d.x, d.y).coerceAtLeast(1f)
                        val clamped = if (m > maxR) d * (maxR / m) else d
                        knob = clamped
                        onVector(Offset(clamped.x / maxR, clamped.y / maxR))
                    },
                    onDragEnd = {
                        knob = Offset.Zero
                        onRelease()
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onRelease()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val d = change.position - c
                        val m = hypot(d.x, d.y).coerceAtLeast(1f)
                        val clamped = if (m > maxR) d * (maxR / m) else d
                        knob = clamped
                        onVector(Offset(clamped.x / maxR, clamped.y / maxR))
                    }
                )
            }
            .clickable { onRelease() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset(x = (knob.x / 2.6f).dp, y = (knob.y / 2.6f).dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.88f))
                .border(2.5.dp, ArenaInk, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = "Nişan", tint = ArenaInk, modifier = Modifier.size(22.dp))
            } else {
                Icon(Icons.Default.Bolt, contentDescription = "Hareket", tint = ArenaInk, modifier = Modifier.size(20.dp))
            }
        }
    }
}
