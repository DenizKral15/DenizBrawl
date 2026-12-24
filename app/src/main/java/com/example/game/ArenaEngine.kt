package com.example.game

import com.example.model.AttackKind
import com.example.model.BrawlerDef
import com.example.model.FriendlyModifiers
import com.example.model.GameCatalog
import com.example.model.GameModeId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val ARENA_W = 1400f
const val ARENA_H = 1800f

enum class ObstacleKind { WALL, BUSH, CRATE }

data class ArenaObstacle(
    val id: Int,
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val kind: ObstacleKind,
    var hp: Int = 2400,
    var maxHp: Int = 2400,
    var alive: Boolean = true
)

data class ArenaPickup(
    val id: Int,
    val x: Float,
    val y: Float,
    val kind: String // GEM, POWER_CUBE, STAR
)

data class ArenaProjectile(
    val id: Int,
    val ownerId: String,
    val ownerTeam: Int,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Int,
    val radius: Float,
    val colorLong: Long,
    var life: Float,
    val isSuper: Boolean = false,
    val healAlly: Boolean = false,
    val pierces: Boolean = false
)

data class ArenaFloatingText(
    val id: Int,
    var x: Float,
    var y: Float,
    val text: String,
    val colorLong: Long,
    var life: Float
)

data class ArenaSpray(
    val x: Float,
    val y: Float,
    val emoji: String,
    val colorLong: Long,
    var life: Float
)

data class ArenaActor(
    val id: String,
    val name: String,
    val brawler: BrawlerDef,
    val team: Int, // 0 = blue/player, 1..4 = enemies/showdown teams
    val isPlayer: Boolean,
    val isSummon: Boolean = false,
    var x: Float,
    var y: Float,
    var angle: Float = -PI.toFloat() / 2f,
    var hp: Int,
    var maxHp: Int,
    var alive: Boolean = true,
    var respawnTimer: Float = 0f,
    var shieldTimer: Float = 0f,
    var ammo: Float = 3f,
    val maxAmmo: Float = 3f,
    var superCharge: Float = 0f, // 0..100
    var hyperCharge: Float = 0f, // 0..100
    var hyperActiveTimer: Float = 0f,
    var stealthTimer: Float = 0f,
    var gadgetCharges: Int = 3,
    var hasStarPower: Boolean = false,
    var hasHypercharge: Boolean = false,
    var hasBuffie: Boolean = false,
    var gems: Int = 0,
    var powerCubes: Int = 0,
    var bountyStars: Int = 2,
    var activePin: String = "",
    var pinTimer: Float = 0f,
    var skinTint: Long? = null,
    var aiFireCooldown: Float = 0.6f,
    var aiStrafeDir: Float = 1f,
    var aiTimer: Float = 0f
)

data class SafeObject(
    val team: Int,
    val x: Float,
    val y: Float,
    var hp: Int,
    val maxHp: Int = 24000
)

data class MatchResult(
    val victory: Boolean,
    val placementText: String,
    val trophyDelta: Int,
    val goldEarned: Int,
    val powerPointsEarned: Int,
    val passXpEarned: Int,
    val gemsEarned: Int,
    val modeLabel: String
)

class ArenaEngine(
    val mode: GameModeId,
    val playerBrawler: BrawlerDef,
    val playerLevel: Int,
    val playerName: String,
    val skinTint: Long?,
    val equippedPinEmoji: String,
    val equippedSprayEmoji: String,
    val hasGadget: Boolean,
    val hasStarPower: Boolean,
    val hasHypercharge: Boolean,
    val hasBuffie: Boolean,
    val friendly: Boolean,
    val modifiers: FriendlyModifiers,
    val isTutorial: Boolean
) {
    val actors = mutableListOf<ArenaActor>()
    val obstacles = mutableListOf<ArenaObstacle>()
    val pickups = mutableListOf<ArenaPickup>()
    val projectiles = mutableListOf<ArenaProjectile>()
    val floatingTexts = mutableListOf<ArenaFloatingText>()
    val sprays = mutableListOf<ArenaSpray>()
    val safes = mutableListOf<SafeObject>()

    var timeLeft: Float = mode.durationSec.toFloat()
    var gemCountdown: Float = 0f
    var gemLeadingTeam: Int = -1
    var blueScore: Int = 0
    var redScore: Int = 0
    var blueRoundsWon: Int = 0
    var redRoundsWon: Int = 0
    var stormRadius: Float = hypot(ARENA_W, ARENA_H) * 0.56f
    var screenShake: Float = 0f
    var finished: Boolean = false
    var result: MatchResult? = null
    var kills: Int = 0
    var damageDealt: Int = 0
    var tutorialStep: Int = 0 // 0=move, 1=shoot, 2=crate/gem, 3=super, 4=done
    private var movedDist: Float = 0f
    private var shotCount: Int = 0
    private var usedSuper: Boolean = false
    private var nextId = 1
    private var gemSpawnTimer = 3.5f

    init {
        buildMap()
        spawnActors()
    }

    val player: ArenaActor get() = actors.first { it.isPlayer }

    private fun buildMap() {
        obstacles.clear()
        pickups.clear()
        safes.clear()

        // Central symmetric arena walls & bushes
        val cx = ARENA_W / 2f
        val cy = ARENA_H / 2f
        val wallSpecs = listOf(
            // Left & right side cover walls
            Triple(220f, 520f, 150f to 64f),
            Triple(ARENA_W - 370f, 520f, 150f to 64f),
            Triple(220f, ARENA_H - 584f, 150f to 64f),
            Triple(ARENA_W - 370f, ARENA_H - 584f, 150f to 64f),
            // Mid side barriers
            Triple(310f, cy - 32f, 130f to 64f),
            Triple(ARENA_W - 440f, cy - 32f, 130f to 64f)
        )
        wallSpecs.forEach { (x, y, wh) ->
            obstacles.add(ArenaObstacle(nextId++, x, y, wh.first, wh.second, ObstacleKind.WALL))
        }

        // Hiding bushes
        val bushSpecs = listOf(
            Triple(100f, cy - 150f, 150f to 300f),
            Triple(ARENA_W - 250f, cy - 150f, 150f to 300f),
            Triple(cx - 120f, 400f, 240f to 90f),
            Triple(cx - 120f, ARENA_H - 490f, 240f to 90f),
            Triple(cx - 260f, cy - 230f, 120f to 110f),
            Triple(cx + 140f, cy + 120f, 120f to 110f)
        )
        bushSpecs.forEach { (x, y, wh) ->
            obstacles.add(ArenaObstacle(nextId++, x, y, wh.first, wh.second, ObstacleKind.BUSH))
        }

        // Destructible crates (power cubes drop in Showdown!)
        if (mode.isShowdown || isTutorial) {
            val cratePositions = listOf(
                cx - 32f to cy - 32f,
                cx - 180f to cy - 120f,
                cx + 116f to cy - 120f,
                cx - 180f to cy + 120f,
                cx + 116f to cy + 120f,
                340f to 320f,
                ARENA_W - 404f to 320f,
                340f to ARENA_H - 384f,
                ARENA_W - 404f to ARENA_H - 384f
            )
            cratePositions.forEach { (x, y) ->
                obstacles.add(ArenaObstacle(nextId++, x, y, 64f, 64f, ObstacleKind.CRATE, hp = 2600, maxHp = 2600))
            }
        }

        if (mode == GameModeId.HEIST) {
            safes.add(SafeObject(team = 0, x = cx, y = ARENA_H - 220f, hp = 24000, maxHp = 24000))
            safes.add(SafeObject(team = 1, x = cx, y = 220f, hp = 24000, maxHp = 24000))
        }

        if (mode == GameModeId.BOUNTY) {
            pickups.add(ArenaPickup(nextId++, cx, cy, "STAR"))
        }
        if (mode == GameModeId.GEM_GRAB || isTutorial) {
            pickups.add(ArenaPickup(nextId++, cx - 40f, cy, "GEM"))
            pickups.add(ArenaPickup(nextId++, cx + 40f, cy, "GEM"))
        }
    }

    private fun spawnActors() {
        actors.clear()
        val effectiveLevel = if (friendly) 11 else playerLevel
        val mult = GameCatalog.levelMultiplier(effectiveLevel)
        val hpMult = mult * (if (hasBuffie || friendly) 1.08f else 1f)
        val maxHp = (playerBrawler.baseHp * hpMult).toInt()
        val spawnShield = if (friendly) modifiers.spawnShieldSeconds else 2.5f

        val playerX = ARENA_W / 2f
        val playerY = if (mode.isShowdown) ARENA_H - 260f else ARENA_H - 280f
        actors.add(
            ArenaActor(
                id = "player",
                name = playerName.ifBlank { "Sen" },
                brawler = playerBrawler,
                team = 0,
                isPlayer = true,
                x = playerX,
                y = playerY,
                hp = maxHp,
                maxHp = maxHp,
                shieldTimer = spawnShield,
                gadgetCharges = if (hasGadget || friendly) 3 else 0,
                hasStarPower = hasStarPower || friendly,
                hasHypercharge = hasHypercharge || friendly,
                hasBuffie = hasBuffie || friendly,
                skinTint = skinTint
            )
        )

        val botNames = listOf("Bot Kaya", "Bot Ece", "Bot Mert", "Bot Ada", "Bot Deniz", "Bot Tuna", "Bot Naz", "Bot Ege", "Bot Can")
        if (isTutorial) {
            val targetBrawler = GameCatalog.brawlerById("colt")
            actors.add(
                ArenaActor(
                    id = "bot_tut",
                    name = "Hedef Bot",
                    brawler = targetBrawler,
                    team = 1,
                    isPlayer = false,
                    x = ARENA_W / 2f,
                    y = ARENA_H / 2f - 280f,
                    hp = 2600,
                    maxHp = 2600
                )
            )
            return
        }

        if (mode.isShowdown) {
            val total = when (mode) {
                GameModeId.SHOWDOWN_SOLO -> 10
                GameModeId.SHOWDOWN_DUO -> 8
                else -> 9
            }
            for (i in 1 until total) {
                val b = GameCatalog.brawlers[i % GameCatalog.brawlers.size]
                val teamId = when (mode) {
                    GameModeId.SHOWDOWN_SOLO -> i
                    GameModeId.SHOWDOWN_DUO -> i / 2
                    else -> i / 3
                }
                val angle = (2.0 * PI * i / total).toFloat()
                val sx = (ARENA_W / 2f + cos(angle) * 480f).coerceIn(110f, ARENA_W - 110f)
                val sy = (ARENA_H / 2f + sin(angle) * 620f).coerceIn(140f, ARENA_H - 140f)
                val bHp = (b.baseHp * mult * 0.92f).toInt()
                actors.add(
                    ArenaActor(
                        id = "bot_$i",
                        name = botNames[(i - 1) % botNames.size],
                        brawler = b,
                        team = teamId,
                        isPlayer = false,
                        x = sx,
                        y = sy,
                        hp = bHp,
                        maxHp = bHp,
                        shieldTimer = 2.0f
                    )
                )
            }
        } else {
            // 3v3 teams: 2 blue teammates + 3 red enemies
            val allyOffsets = listOf(-240f to 0f, 240f to 0f)
            allyOffsets.forEachIndexed { idx, (ox, oy) ->
                val b = GameCatalog.brawlers[(idx + 1) % GameCatalog.brawlers.size]
                val bHp = (b.baseHp * mult).toInt()
                actors.add(
                    ArenaActor(
                        id = "ally_$idx",
                        name = botNames[idx],
                        brawler = b,
                        team = 0,
                        isPlayer = false,
                        x = ARENA_W / 2f + ox,
                        y = ARENA_H - 280f + oy,
                        hp = bHp,
                        maxHp = bHp,
                        shieldTimer = spawnShield
                    )
                )
            }
            val enemyOffsets = listOf(-250f to 0f, 0f to -40f, 250f to 0f)
            enemyOffsets.forEachIndexed { idx, (ox, oy) ->
                val b = GameCatalog.brawlers[(idx + 3) % GameCatalog.brawlers.size]
                val bHp = (b.baseHp * mult).toInt()
                actors.add(
                    ArenaActor(
                        id = "enemy_$idx",
                        name = botNames[idx + 2],
                        brawler = b,
                        team = 1,
                        isPlayer = false,
                        x = ARENA_W / 2f + ox,
                        y = 280f + oy,
                        angle = PI.toFloat() / 2f,
                        hp = bHp,
                        maxHp = bHp,
                        shieldTimer = spawnShield
                    )
                )
            }
        }
    }

    fun step(
        dtRaw: Float,
        moveX: Float,
        moveY: Float,
        aimActive: Boolean,
        aimX: Float,
        aimY: Float,
        fireTrigger: Boolean,
        autoAimTrigger: Boolean
    ) {
        if (finished) return
        val dt = dtRaw.coerceIn(0f, 0.05f)
        timeLeft = max(0f, timeLeft - dt)
        screenShake = max(0f, screenShake - dt * 28f)

        val p = player
        // Movement input for player
        if (p.alive) {
            val mag = hypot(moveX, moveY)
            if (mag > 0.08f) {
                val nx = moveX / max(1f, mag)
                val ny = moveY / max(1f, mag)
                val speed = p.brawler.speed *
                    (if (friendly) modifiers.moveSpeedMultiplier else 1f) *
                    (if (p.hyperActiveTimer > 0f) 1.28f else 1f) *
                    (if (p.hasBuffie) 1.07f else 1f)
                val oldX = p.x
                val oldY = p.y
                moveActorWithCollisions(p, nx * speed * dt, ny * speed * dt)
                movedDist += hypot(p.x - oldX, p.y - oldY)
                if (!aimActive) p.angle = atan2(ny, nx)
                if (isTutorial && tutorialStep == 0 && movedDist > 120f) tutorialStep = 1
            }
            if (aimActive && hypot(aimX, aimY) > 0.15f) {
                p.angle = atan2(aimY, aimX)
            }
            if (fireTrigger) {
                fireWeapon(p, p.angle, isSuper = false)
            } else if (autoAimTrigger) {
                val targetAngle = findNearestEnemyAngle(p) ?: p.angle
                p.angle = targetAngle
                fireWeapon(p, targetAngle, isSuper = false)
            }
        }

        // Update all actors (timers, reload, bots, stealth, storm)
        val stormCx = ARENA_W / 2f
        val stormCy = ARENA_H / 2f
        if (mode.isShowdown && !isTutorial) {
            stormRadius = max(140f, stormRadius - dt * 11.5f)
        }

        actors.toList().forEach { a ->
            if (!a.alive) {
                if (mode != GameModeId.KNOCKOUT && !mode.isShowdown) {
                    a.respawnTimer -= dt
                    if (a.respawnTimer <= 0f) {
                        a.alive = true
                        a.hp = a.maxHp
                        a.x = if (a.team == 0) ARENA_W / 2f + Random.nextFloat() * 140f - 70f else ARENA_W / 2f + Random.nextFloat() * 140f - 70f
                        a.y = if (a.team == 0) ARENA_H - 250f else 250f
                        a.shieldTimer = if (friendly) modifiers.spawnShieldSeconds else 2.5f
                        a.ammo = a.maxAmmo
                    }
                }
                return@forEach
            }
            if (a.shieldTimer > 0f) a.shieldTimer = max(0f, a.shieldTimer - dt)
            if (a.hyperActiveTimer > 0f) a.hyperActiveTimer = max(0f, a.hyperActiveTimer - dt)
            if (a.stealthTimer > 0f) a.stealthTimer = max(0f, a.stealthTimer - dt)
            if (a.pinTimer > 0f) a.pinTimer = max(0f, a.pinTimer - dt)

            val reloadMult = (if (friendly) modifiers.reloadSpeedMultiplier else 1f) *
                (if (a.hasBuffie) 1.15f else 1f) *
                (if (a.hyperActiveTimer > 0f) 1.25f else 1f)
            if (a.ammo < a.maxAmmo) {
                a.ammo = min(a.maxAmmo, a.ammo + (dt / a.brawler.reloadSec) * reloadMult)
            }

            // Passive Star Power regen
            if (a.hasStarPower && a.hp < a.maxHp && a.hp > 0) {
                a.hp = min(a.maxHp, a.hp + (95 * dt).toInt())
            }

            // Poison storm damage in Showdown
            if (mode.isShowdown && !isTutorial) {
                val dist = hypot(a.x - stormCx, a.y - stormCy)
                if (dist > stormRadius) {
                    applyDamage(a, (600 * dt).toInt().coerceAtLeast(1), null, "Zehir")
                }
            }

            // Pickup collection
            val it = pickups.iterator()
            while (it.hasNext()) {
                val pk = it.next()
                if (hypot(a.x - pk.x, a.y - pk.y) < 42f && !a.isSummon) {
                    when (pk.kind) {
                        "GEM" -> {
                            a.gems++
                            spawnText(a.x, a.y - 36f, "+1 Elmas", 0xFFFF46C6)
                            if (isTutorial && a.isPlayer && tutorialStep == 2) tutorialStep = 3
                        }
                        "POWER_CUBE" -> {
                            a.powerCubes++
                            a.maxHp += 400
                            a.hp = min(a.maxHp, a.hp + 400)
                            spawnText(a.x, a.y - 36f, "+1 Güç", 0xFF2BD94E)
                        }
                        "STAR" -> {
                            a.bountyStars++
                            if (a.team == 0) blueScore++ else redScore++
                            spawnText(a.x, a.y - 36f, "+★", 0xFFFFC425)
                        }
                    }
                    it.remove()
                }
            }

            if (!a.isPlayer) stepBot(a, dt)
        }

        // Update projectiles
        val pIt = projectiles.iterator()
        while (pIt.hasNext()) {
            val pr = pIt.next()
            pr.x += pr.vx * dt
            pr.y += pr.vy * dt
            pr.life -= dt
            var remove = pr.life <= 0f || pr.x < 0f || pr.x > ARENA_W || pr.y < 0f || pr.y > ARENA_H

            // Obstacle hits
            if (!remove) {
                for (ob in obstacles) {
                    if (!ob.alive || ob.kind == ObstacleKind.BUSH) continue
                    if (pr.x > ob.x - pr.radius && pr.x < ob.x + ob.w + pr.radius &&
                        pr.y > ob.y - pr.radius && pr.y < ob.y + ob.h + pr.radius
                    ) {
                        if (ob.kind == ObstacleKind.CRATE) {
                            ob.hp -= pr.damage
                            spawnText(ob.x + ob.w / 2f, ob.y, "-${pr.damage}", 0xFFFFE066)
                            if (ob.hp <= 0) {
                                ob.alive = false
                                pickups.add(ArenaPickup(nextId++, ob.x + ob.w / 2f, ob.y + ob.h / 2f, "POWER_CUBE"))
                                if (isTutorial && pr.ownerId == "player" && tutorialStep == 2) tutorialStep = 3
                            }
                        } else if (pr.isSuper && pr.ownerId == "player") {
                            // Super can chip walls visually!
                        }
                        if (!pr.pierces) remove = true
                        break
                    }
                }
            }

            // Heist safe hits
            if (!remove && mode == GameModeId.HEIST) {
                for (safe in safes) {
                    if (safe.hp > 0 && safe.team != pr.ownerTeam && hypot(pr.x - safe.x, pr.y - safe.y) < 58f) {
                        safe.hp = max(0, safe.hp - pr.damage)
                        spawnText(safe.x, safe.y - 45f, "-${pr.damage}", 0xFFFF7A18)
                        screenShake = max(screenShake, 4f)
                        if (!pr.pierces) remove = true
                        break
                    }
                }
            }

            // Actor hits
            if (!remove) {
                val shooter = actors.firstOrNull { it.id == pr.ownerId }
                for (target in actors) {
                    if (!target.alive || target.id == pr.ownerId) continue
                    if (pr.healAlly && target.team == pr.ownerTeam) {
                        if (hypot(pr.x - target.x, pr.y - target.y) < 34f) {
                            target.hp = min(target.maxHp, target.hp + pr.damage)
                            spawnText(target.x, target.y - 34f, "+${pr.damage}", 0xFF2BD94E)
                            if (!pr.pierces) { remove = true; break }
                        }
                    } else {
                        val canHitFriendly = friendly && modifiers.friendlyFire
                        if (target.team == pr.ownerTeam && !canHitFriendly) continue
                        if (hypot(pr.x - target.x, pr.y - target.y) < 28f + pr.radius) {
                            applyDamage(target, pr.damage, shooter)
                            if (shooter != null) {
                                val superGain = 14f * (if (friendly) modifiers.superChargeRate else 1f)
                                val hyperGain = 7f * (if (friendly) modifiers.hyperchargeChargeRate else 1f)
                                shooter.superCharge = min(100f, shooter.superCharge + superGain)
                                if (shooter.hasHypercharge) {
                                    shooter.hyperCharge = min(100f, shooter.hyperCharge + hyperGain)
                                }
                            }
                            if (!pr.pierces) { remove = true; break }
                        }
                    }
                }
            }
            if (remove) pIt.remove()
        }

        // Update floating text & sprays
        floatingTexts.removeAll { it.y -= dt * 42f; it.life -= dt; it.life <= 0f }
        sprays.removeAll { it.life -= dt; it.life <= 0f }

        // Mode rules & victory checks
        updateModeLogic(dt)
    }

    private fun stepBot(bot: ArenaActor, dt: Float) {
        bot.aiTimer -= dt
        bot.aiFireCooldown -= dt
        if (bot.aiTimer <= 0f) {
            bot.aiTimer = 1.4f + Random.nextFloat() * 1.2f
            bot.aiStrafeDir = if (Random.nextBoolean()) 1f else -1f
        }

        // Move toward safe center if Showdown storm closes in
        val stormCx = ARENA_W / 2f
        val stormCy = ARENA_H / 2f
        var tx = stormCx
        var ty = stormCy
        val nearestEnemy = actors.filter { it.alive && it.team != bot.team && it.stealthTimer <= 0f }
            .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }

        if (mode == GameModeId.HEIST) {
            val enemySafe = safes.firstOrNull { it.team != bot.team && it.hp > 0 }
            if (enemySafe != null) { tx = enemySafe.x; ty = enemySafe.y }
        } else if (mode == GameModeId.GEM_GRAB || mode == GameModeId.HOT_ZONE) {
            val gem = pickups.firstOrNull { it.kind == "GEM" }
            if (gem != null) { tx = gem.x; ty = gem.y }
        } else if (nearestEnemy != null) {
            tx = nearestEnemy.x
            ty = nearestEnemy.y
        }

        if (mode.isShowdown && hypot(bot.x - stormCx, bot.y - stormCy) > stormRadius - 90f) {
            tx = stormCx; ty = stormCy
        }

        val dx = tx - bot.x
        val dy = ty - bot.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val spd = bot.brawler.speed * 0.78f * (if (friendly) modifiers.moveSpeedMultiplier else 1f)
        if (dist > 150f || bot.isSummon) {
            moveActorWithCollisions(bot, (dx / dist) * spd * dt, (dy / dist) * spd * dt)
        } else {
            // Strafe around target
            moveActorWithCollisions(bot, (-dy / dist) * bot.aiStrafeDir * spd * 0.65f * dt, (dx / dist) * bot.aiStrafeDir * spd * 0.65f * dt)
        }

        if (nearestEnemy != null && bot.aiFireCooldown <= 0f) {
            val eDist = hypot(nearestEnemy.x - bot.x, nearestEnemy.y - bot.y)
            bot.angle = atan2(nearestEnemy.y - bot.y, nearestEnemy.x - bot.x)
            if (eDist < bot.brawler.range + 80f) {
                if (bot.isSummon) {
                    if (eDist < 70f) applyDamage(nearestEnemy, 420, bot)
                } else {
                    fireWeapon(bot, bot.angle, isSuper = bot.superCharge >= 100f)
                }
                bot.aiFireCooldown = 0.85f + Random.nextFloat() * 0.7f
            }
        }
    }

    private fun moveActorWithCollisions(a: ArenaActor, dx: Float, dy: Float) {
        val r = 24f
        val newX = (a.x + dx).coerceIn(r, ARENA_W - r)
        val newY = (a.y + dy).coerceIn(r, ARENA_H - r)
        val blockedX = obstacles.any { it.alive && it.kind != ObstacleKind.BUSH &&
            newX > it.x - r && newX < it.x + it.w + r && a.y > it.y - r && a.y < it.y + it.h + r }
        val blockedY = obstacles.any { it.alive && it.kind != ObstacleKind.BUSH &&
            a.x > it.x - r && a.x < it.x + it.w + r && newY > it.y - r && newY < it.y + it.h + r }
        if (!blockedX) a.x = newX
        if (!blockedY) a.y = newY
    }

    private fun fireWeapon(shooter: ArenaActor, angle: Float, isSuper: Boolean) {
        if (!shooter.alive) return
        if (!isSuper && shooter.ammo < 1f) return
        if (isSuper && shooter.superCharge < 100f) return

        if (isSuper) {
            shooter.superCharge = 0f
            if (shooter.isPlayer) {
                usedSuper = true
                if (isTutorial && tutorialStep == 3) tutorialStep = 4
            }
            spawnText(shooter.x, shooter.y - 42f, shooter.brawler.superName, 0xFFFFC425)
            // Special supers
            when (shooter.brawler.attackKind) {
                AttackKind.HEAL_WAVE -> {
                    shooter.hp = min(shooter.maxHp, shooter.hp + 1800)
                    spawnText(shooter.x, shooter.y - 60f, "+1800 ŞİFA", 0xFF2BD94E)
                }
                AttackKind.STEALTH_SHURIKEN -> {
                    shooter.stealthTimer = 5.0f
                    spawnText(shooter.x, shooter.y - 60f, "GÖRÜNMEZ!", 0xFF32D96A)
                }
                AttackKind.SHOCKWAVE, AttackKind.BOUNCE_ORB -> {
                    // Summon Bear / Turret ally
                    actors.add(
                        ArenaActor(
                            id = "sum_${nextId++}",
                            name = if (shooter.brawler.id == "nita") "Ayı" else "Taret",
                            brawler = shooter.brawler,
                            team = shooter.team,
                            isPlayer = false,
                            isSummon = true,
                            x = shooter.x + cos(angle) * 58f,
                            y = shooter.y + sin(angle) * 58f,
                            hp = 2600,
                            maxHp = 2600
                        )
                    )
                }
                else -> {}
            }
        } else {
            shooter.ammo -= 1f
            if (shooter.isPlayer) {
                shotCount++
                if (isTutorial && tutorialStep == 1 && shotCount >= 2) tutorialStep = 2
            }
        }

        val mult = GameCatalog.levelMultiplier(if (friendly) 11 else if (shooter.isPlayer) playerLevel else 5) *
            (1f + shooter.powerCubes * 0.1f) *
            (if (shooter.hyperActiveTimer > 0f) 1.32f else 1f) *
            (if (shooter.hasStarPower) 1.18f else 1f) *
            (if (isSuper) 1.45f else 1f)

        val pellets = if (isSuper) shooter.brawler.pellets + 3 else shooter.brawler.pellets
        val spread = shooter.brawler.spreadDeg * (PI.toFloat() / 180f)
        val projSpeed = when (shooter.brawler.attackKind) {
            AttackKind.ROCKET, AttackKind.BURST -> 780f
            AttackKind.LOBBER -> 520f
            else -> 640f
        }
        val colorLong = if (isSuper) 0xFFFFC425 else if (shooter.hyperActiveTimer > 0f) 0xFFB038FF else if (shooter.team == 0) 0xFF24C7FF else 0xFFFF4A5A

        for (i in 0 until pellets) {
            val offset = if (pellets == 1) 0f else ((i.toFloat() / (pellets - 1)) - 0.5f) * spread
            val a = angle + offset
            val life = shooter.brawler.range / projSpeed
            projectiles.add(
                ArenaProjectile(
                    id = nextId++,
                    ownerId = shooter.id,
                    ownerTeam = shooter.team,
                    x = shooter.x + cos(a) * 28f,
                    y = shooter.y + sin(a) * 28f,
                    vx = cos(a) * projSpeed,
                    vy = sin(a) * projSpeed,
                    damage = (shooter.brawler.baseDamage * mult).toInt(),
                    radius = if (isSuper) 13f else 9f,
                    colorLong = colorLong,
                    life = life,
                    isSuper = isSuper,
                    healAlly = shooter.brawler.attackKind == AttackKind.HEAL_WAVE && isSuper,
                    pierces = isSuper && shooter.brawler.attackKind == AttackKind.SHOCKWAVE
                )
            )
        }
        if (shooter.isPlayer) screenShake = max(screenShake, if (isSuper) 9f else 3f)
    }

    fun triggerSuper() {
        val p = player
        if (p.alive && p.superCharge >= 100f) {
            val targetAngle = findNearestEnemyAngle(p) ?: p.angle
            p.angle = targetAngle
            fireWeapon(p, targetAngle, isSuper = true)
        }
    }

    fun triggerGadget() {
        val p = player
        if (!p.alive || p.gadgetCharges <= 0) return
        p.gadgetCharges--
        p.hp = min(p.maxHp, p.hp + 1200)
        p.shieldTimer = max(p.shieldTimer, 1.5f)
        p.ammo = min(p.maxAmmo, p.ammo + 1f)
        spawnText(p.x, p.y - 45f, "AKSESUAR! +1200", 0xFF2BD94E)
    }

    fun triggerHypercharge() {
        val p = player
        if (!p.alive || !p.hasHypercharge || p.hyperCharge < 100f) return
        p.hyperCharge = 0f
        p.hyperActiveTimer = 6.0f
        p.shieldTimer = max(p.shieldTimer, 2.5f)
        screenShake = 12f
        spawnText(p.x, p.y - 54f, "HİPERŞARJ!", 0xFFB038FF)
    }

    fun triggerPin() {
        val p = player
        p.activePin = equippedPinEmoji.ifBlank { "😄" }
        p.pinTimer = 2.6f
    }

    fun triggerSpray() {
        val p = player
        sprays.add(ArenaSpray(p.x, p.y, equippedSprayEmoji.ifBlank { "⭐" }, 0xFFFFC425, 10f))
        if (sprays.size > 10) sprays.removeAt(0)
    }

    private fun applyDamage(target: ArenaActor, rawDmg: Int, attacker: ArenaActor?, customLabel: String? = null) {
        if (!target.alive) return
        val dmg = if (target.shieldTimer > 0f) (rawDmg * 0.25f).toInt() else rawDmg
        target.hp -= dmg
        if (attacker?.isPlayer == true) damageDealt += dmg
        if (customLabel == null) spawnText(target.x, target.y - 34f, "-$dmg", if (target.team == 0) 0xFFFF5959 else 0xFFFFFFFF)
        if (target.hp <= 0) {
            target.hp = 0
            target.alive = false
            target.respawnTimer = 4.0f
            if (attacker?.isPlayer == true) kills++

            // Drop gems & power cubes on death
            if (mode == GameModeId.GEM_GRAB && target.gems > 0) {
                repeat(min(5, target.gems)) {
                    pickups.add(ArenaPickup(nextId++, target.x + Random.nextFloat() * 44f - 22f, target.y + Random.nextFloat() * 44f - 22f, "GEM"))
                }
                target.gems = 0
            }
            if (mode.isShowdown && !target.isSummon) {
                pickups.add(ArenaPickup(nextId++, target.x, target.y, "POWER_CUBE"))
            }
            if (mode == GameModeId.BOUNTY && !target.isSummon) {
                if (target.team == 0) redScore += target.bountyStars else blueScore += target.bountyStars
                if (attacker != null && !attacker.isSummon) attacker.bountyStars = min(7, attacker.bountyStars + 1)
                target.bountyStars = 2
            }
        }
    }

    private fun updateModeLogic(dt: Float) {
        if (isTutorial) {
            if (tutorialStep >= 4 || !actors.any { !it.isPlayer && it.alive }) {
                finishMatch(victory = true, placement = "Öğretici Tamamlandı!")
            }
            return
        }

        when (mode) {
            GameModeId.GEM_GRAB -> {
                gemSpawnTimer -= dt
                if (gemSpawnTimer <= 0f && pickups.size < 6) {
                    gemSpawnTimer = 5.5f
                    pickups.add(ArenaPickup(nextId++, ARENA_W / 2f + Random.nextFloat() * 80f - 40f, ARENA_H / 2f + Random.nextFloat() * 80f - 40f, "GEM"))
                }
                blueScore = actors.filter { it.team == 0 }.sumOf { it.gems }
                redScore = actors.filter { it.team != 0 }.sumOf { it.gems }
                if (blueScore >= 10 && blueScore > redScore) {
                    if (gemLeadingTeam != 0) { gemLeadingTeam = 0; gemCountdown = 15f }
                    gemCountdown -= dt
                    if (gemCountdown <= 0f) finishMatch(true, "Zafer! ($blueScore - $redScore)")
                } else if (redScore >= 10 && redScore > blueScore) {
                    if (gemLeadingTeam != 1) { gemLeadingTeam = 1; gemCountdown = 15f }
                    gemCountdown -= dt
                    if (gemCountdown <= 0f) finishMatch(false, "Yenilgi ($blueScore - $redScore)")
                } else {
                    gemLeadingTeam = -1; gemCountdown = 0f
                }
                if (timeLeft <= 0f) finishMatch(blueScore >= redScore, if (blueScore >= redScore) "Süre Doldu - Zafer!" else "Süre Doldu - Yenilgi")
            }
            GameModeId.HEIST -> {
                val blueSafe = safes.firstOrNull { it.team == 0 }?.hp ?: 0
                val redSafe = safes.firstOrNull { it.team == 1 }?.hp ?: 0
                blueScore = 100 - (redSafe * 100 / 24000)
                redScore = 100 - (blueSafe * 100 / 24000)
                if (redSafe <= 0) finishMatch(true, "Düşman Kasası Patladı!")
                else if (blueSafe <= 0) finishMatch(false, "Kasanız Yıkıldı!")
                else if (timeLeft <= 0f) finishMatch(blueSafe >= redSafe, if (blueSafe >= redSafe) "Zafer!" else "Yenilgi")
            }
            GameModeId.HOT_ZONE -> {
                val cx = ARENA_W / 2f; val cy = ARENA_H / 2f
                val blueIn = actors.any { it.alive && it.team == 0 && hypot(it.x - cx, it.y - cy) < 155f }
                val redIn = actors.any { it.alive && it.team != 0 && hypot(it.x - cx, it.y - cy) < 155f }
                if (blueIn) blueScore = min(100, blueScore + if (Random.nextFloat() < dt * 8f) 1 else 0)
                if (redIn) redScore = min(100, redScore + if (Random.nextFloat() < dt * 8f) 1 else 0)
                if (blueScore >= 100) finishMatch(true, "Bölge Ele Geçirildi!")
                else if (redScore >= 100) finishMatch(false, "Rakip Bölgeyi Aldı!")
                else if (timeLeft <= 0f) finishMatch(blueScore >= redScore, "Süre Doldu")
            }
            GameModeId.KNOCKOUT -> {
                val blueAlive = actors.count { it.alive && it.team == 0 && !it.isSummon }
                val redAlive = actors.count { it.alive && it.team != 0 && !it.isSummon }
                if (blueAlive == 0 || redAlive == 0) {
                    if (redAlive == 0) blueRoundsWon++ else redRoundsWon++
                    blueScore = blueRoundsWon; redScore = redRoundsWon
                    if (blueRoundsWon >= 2) finishMatch(true, "Nakavt Zaferi (2-$redRoundsWon)")
                    else if (redRoundsWon >= 2) finishMatch(false, "Nakavt Yenilgisi ($blueRoundsWon-2)")
                    else spawnActors()
                }
            }
            GameModeId.BOUNTY -> {
                if (timeLeft <= 0f || blueScore >= 20 || redScore >= 20) {
                    finishMatch(blueScore >= redScore, "Ödül: $blueScore - $redScore")
                }
            }
            else -> {
                // Showdown Solo / Duo / Trio
                val aliveTeams = actors.filter { it.alive && !it.isSummon }.map { it.team }.distinct()
                val playerTeamAlive = actors.any { it.alive && it.team == 0 && !it.isSummon }
                blueScore = aliveTeams.size
                if (!playerTeamAlive) {
                    finishMatch(false, "${aliveTeams.size + 1}. Oldun!")
                } else if (aliveTeams.size <= 1) {
                    finishMatch(true, "1. Oldun! Hesaplaşma Şampiyonu!")
                }
            }
        }
    }

    private fun finishMatch(victory: Boolean, placement: String) {
        if (finished) return
        finished = true
        val trophies = when {
            isTutorial -> 10
            friendly -> 0
            victory -> 10
            else -> -3
        }
        result = MatchResult(
            victory = victory,
            placementText = placement,
            trophyDelta = trophies,
            goldEarned = if (friendly) 0 else if (victory) 80 else 25,
            powerPointsEarned = if (friendly) 0 else if (victory) 35 else 10,
            passXpEarned = if (friendly) 0 else if (victory) 120 else 45,
            gemsEarned = if (friendly) 0 else if (victory) 12 else 4,
            modeLabel = mode.label
        )
    }

    private fun findNearestEnemyAngle(from: ArenaActor): Float? {
        val target = actors.filter { it.alive && it.team != from.team && it.stealthTimer <= 0f }
            .minByOrNull { hypot(it.x - from.x, it.y - from.y) } ?: return null
        return atan2(target.y - from.y, target.x - from.x)
    }

    private fun spawnText(x: Float, y: Float, text: String, colorLong: Long) {
        floatingTexts.add(ArenaFloatingText(nextId++, x, y, text, colorLong, 0.85f))
        if (floatingTexts.size > 24) floatingTexts.removeAt(0)
    }

    fun exportTelemetry(): String {
        return actors.filter { it.alive && !it.isSummon }.joinToString(";") { a ->
            val nx = (a.x / ARENA_W).coerceIn(0f, 1f)
            val ny = (a.y / ARENA_H).coerceIn(0f, 1f)
            val hpPct = (a.hp * 100 / a.maxHp.coerceAtLeast(1))
            "${a.team},${"%.3f".format(nx)},${"%.3f".format(ny)},$hpPct,${a.brawler.symbol}"
        }
    }
}
