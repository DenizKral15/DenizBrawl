package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare
import com.example.ui.theme.RarityStarter
import com.example.ui.theme.RaritySuperRare

enum class BrawlerRarity(val label: String, val color: Color) {
    STARTER("İlk", RarityStarter),
    RARE("Ender", RarityRare),
    SUPER_RARE("Süper Ender", RaritySuperRare),
    LEGENDARY("Efsanevi", RarityLegendary)
}

enum class AttackKind {
    SHOTGUN, BURST, SHOCKWAVE, CHARGE_SLAM, HEAL_WAVE, LOBBER, RAPID_PUNCH, BOUNCE_ORB, ROCKET, STEALTH_SHURIKEN
}

data class UpgradeDef(
    val id: String,
    val brawlerId: String,
    val kind: String, // GADGET, STAR_POWER, HYPERCHARGE, BUFFIE
    val name: String,
    val description: String,
    val goldCost: Int
)

data class CosmeticDef(
    val id: String,
    val kind: String, // SKIN, PIN, SPRAY, AVATAR
    val name: String,
    val brawlerId: String = "",
    val primaryTint: Long = 0xFFFFC425,
    val diamondCost: Int = 29,
    val emoji: String = "⭐"
)

data class BrawlerDef(
    val id: String,
    val name: String,
    val rarity: BrawlerRarity,
    val roleLabel: String,
    val baseHp: Int,
    val baseDamage: Int,
    val speed: Float,
    val range: Float,
    val reloadSec: Float,
    val pellets: Int,
    val spreadDeg: Float,
    val attackKind: AttackKind,
    val superName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val unlockDiamonds: Int,
    val symbol: String
)

enum class GameModeId(
    val label: String,
    val shortLabel: String,
    val description: String,
    val teamSize: Int,
    val isShowdown: Boolean,
    val accentColor: Color,
    val durationSec: Int
) {
    SHOWDOWN_SOLO("Hesaplaşma (Tek)", "Tek", "10 savaşçı, güç küpleri ve daralan zehir!", 1, true, BrawlGreen, 150),
    SHOWDOWN_DUO("Hesaplaşma (Çift)", "Çift", "2'şerli takımlar, sona kalan kazanır!", 2, true, BrawlGreen, 150),
    SHOWDOWN_TRIO("Hesaplaşma (Üçleme)", "Üçleme", "3'erli takımlar, dev güç küpü savaşı!", 3, true, Color(0xFF1FE0A5), 150),
    GEM_GRAB("Elmas Kapmaca", "Elmas", "10 elması topla ve 15 sn koru!", 3, false, HyperPurple, 150),
    HEIST("Soygun", "Soygun", "Düşman kasasını patlat, seninkini koru!", 3, false, BrawlOrange, 150),
    KNOCKOUT("Nakavt", "Nakavt", "3 turda 2 galibiyet al, dirilme yok!", 3, false, BrawlRed, 120),
    BOUNTY("Ödül Avı", "Ödül", "Rakipleri ele ve yıldızları topla!", 3, false, CyanSpark, 120),
    HOT_ZONE("Sıcak Bölge", "Bölge", "Bölgeyi %100 ele geçir ve kazan!", 3, false, Color(0xFFFFD026), 150)
}

data class FriendlyModifiers(
    val superChargeRate: Float = 1.0f,       // 0.5x .. 5.0x
    val hyperchargeChargeRate: Float = 1.0f, // 0.5x .. 5.0x
    val friendlyFire: Boolean = false,
    val moveSpeedMultiplier: Float = 1.0f,   // 0.7x .. 2.5x
    val reloadSpeedMultiplier: Float = 1.0f, // 0.5x .. 4.0x
    val spawnShieldSeconds: Float = 3.0f     // 0 .. 10 sn
)

data class RewardTier(
    val tier: Int,
    val requiredValue: Int,
    val rewardKind: String, // GOLD, DIAMONDS, GEMS, POWER_POINTS, BRAWLER, COSMETIC
    val amount: Long,
    val refId: String = "",
    val label: String,
    val isPremium: Boolean = false
)

object GameCatalog {
    val brawlers: List<BrawlerDef> = listOf(
        BrawlerDef(
            id = "shelly", name = "Shelly", rarity = BrawlerRarity.STARTER, roleLabel = "Hasar Verici",
            baseHp = 3700, baseDamage = 360, speed = 215f, range = 290f, reloadSec = 1.25f,
            pellets = 5, spreadDeg = 32f, attackKind = AttackKind.SHOTGUN, superName = "Süper Saçma",
            primaryColor = Color(0xFF9C42FF), accentColor = Color(0xFFFFD233), unlockDiamonds = 0, symbol = "S"
        ),
        BrawlerDef(
            id = "colt", name = "Colt", rarity = BrawlerRarity.RARE, roleLabel = "Keskin Nişancı",
            baseHp = 2800, baseDamage = 340, speed = 225f, range = 400f, reloadSec = 1.35f,
            pellets = 4, spreadDeg = 6f, attackKind = AttackKind.BURST, superName = "Kurşun Fırtınası",
            primaryColor = Color(0xFFFF4252), accentColor = Color(0xFF28D0FF), unlockDiamonds = 30, symbol = "C"
        ),
        BrawlerDef(
            id = "nita", name = "Nita", rarity = BrawlerRarity.RARE, roleLabel = "Hasar Verici",
            baseHp = 4000, baseDamage = 920, speed = 215f, range = 270f, reloadSec = 1.1f,
            pellets = 1, spreadDeg = 0f, attackKind = AttackKind.SHOCKWAVE, superName = "Büyük Ayı",
            primaryColor = Color(0xFFFF3366), accentColor = Color(0xFF47E6B1), unlockDiamonds = 30, symbol = "N"
        ),
        BrawlerDef(
            id = "bull", name = "Bull", rarity = BrawlerRarity.RARE, roleLabel = "Tank",
            baseHp = 5200, baseDamage = 440, speed = 225f, range = 210f, reloadSec = 1.35f,
            pellets = 5, spreadDeg = 38f, attackKind = AttackKind.CHARGE_SLAM, superName = "Bulldozer",
            primaryColor = Color(0xFF3E4A6B), accentColor = Color(0xFFFF981A), unlockDiamonds = 35, symbol = "B"
        ),
        BrawlerDef(
            id = "poco", name = "Poco", rarity = BrawlerRarity.RARE, roleLabel = "Destek",
            baseHp = 3900, baseDamage = 760, speed = 215f, range = 310f, reloadSec = 1.3f,
            pellets = 3, spreadDeg = 42f, attackKind = AttackKind.HEAL_WAVE, superName = "Şifa Şarkısı",
            primaryColor = Color(0xFF2CE6A8), accentColor = Color(0xFFFFC425), unlockDiamonds = 35, symbol = "P"
        ),
        BrawlerDef(
            id = "barley", name = "Barley", rarity = BrawlerRarity.RARE, roleLabel = "Fırlatıcı",
            baseHp = 2600, baseDamage = 880, speed = 210f, range = 350f, reloadSec = 1.55f,
            pellets = 1, spreadDeg = 0f, attackKind = AttackKind.LOBBER, superName = "Asit Yağmuru",
            primaryColor = Color(0xFF1F9CF0), accentColor = Color(0xFFB3FF40), unlockDiamonds = 45, symbol = "R"
        ),
        BrawlerDef(
            id = "el_primo", name = "El Primo", rarity = BrawlerRarity.RARE, roleLabel = "Tank",
            baseHp = 5800, baseDamage = 420, speed = 232f, range = 170f, reloadSec = 0.85f,
            pellets = 3, spreadDeg = 20f, attackKind = AttackKind.RAPID_PUNCH, superName = "Uçan Dirsek",
            primaryColor = Color(0xFF248CFF), accentColor = Color(0xFFFF3B4E), unlockDiamonds = 45, symbol = "E"
        ),
        BrawlerDef(
            id = "jessie", name = "Jessie", rarity = BrawlerRarity.SUPER_RARE, roleLabel = "Kontrolcü",
            baseHp = 3100, baseDamage = 1040, speed = 215f, range = 360f, reloadSec = 1.45f,
            pellets = 1, spreadDeg = 0f, attackKind = AttackKind.BOUNCE_ORB, superName = "Taret Scrappy",
            primaryColor = Color(0xFFFF7A18), accentColor = Color(0xFF33E2FF), unlockDiamonds = 69, symbol = "J"
        ),
        BrawlerDef(
            id = "brock", name = "Brock", rarity = BrawlerRarity.SUPER_RARE, roleLabel = "Keskin Nişancı",
            baseHp = 2500, baseDamage = 1180, speed = 220f, range = 430f, reloadSec = 1.65f,
            pellets = 1, spreadDeg = 0f, attackKind = AttackKind.ROCKET, superName = "Roket Yağmuru",
            primaryColor = Color(0xFF37C7FF), accentColor = Color(0xFFFF5252), unlockDiamonds = 69, symbol = "K"
        ),
        BrawlerDef(
            id = "leon", name = "Leon", rarity = BrawlerRarity.LEGENDARY, roleLabel = "Suikastçı",
            baseHp = 3400, baseDamage = 460, speed = 250f, range = 340f, reloadSec = 1.25f,
            pellets = 4, spreadDeg = 18f, attackKind = AttackKind.STEALTH_SHURIKEN, superName = "Duman Bombası",
            primaryColor = Color(0xFF32D96A), accentColor = Color(0xFF1F7AFF), unlockDiamonds = 149, symbol = "L"
        )
    )

    val upgrades: List<UpgradeDef> = brawlers.flatMap { b ->
        listOf(
            UpgradeDef("${b.id}_gadget", b.id, "GADGET", "Hızlı Destek", "Anında +1200 can veya hız patlaması!", 500),
            UpgradeDef("${b.id}_starpower", b.id, "STAR_POWER", "Yıldız Gücü", "+%18 hasar ve yenilenme bonusu.", 900),
            UpgradeDef("${b.id}_hypercharge", b.id, "HYPERCHARGE", "Hiperşarj", "Mor enerji: hız, hasar ve kalkan artışı!", 1500),
            UpgradeDef("${b.id}_buffie", b.id, "BUFFIE", "Buffie Modülü", "Maksimum +%15 cephane ve süper desteği.", 750)
        )
    }

    val cosmetics: List<CosmeticDef> = listOf(
        // Skins
        CosmeticDef("skin_shelly_star", "SKIN", "Yıldız Shelly", "shelly", 0xFF33D4FF, 49, "🌟"),
        CosmeticDef("skin_colt_royal", "SKIN", "Kraliyet Colt", "colt", 0xFFFFC425, 49, "👑"),
        CosmeticDef("skin_nita_panda", "SKIN", "Panda Nita", "nita", 0xFFEEEEEE, 49, "🐼"),
        CosmeticDef("skin_bull_viking", "SKIN", "Viking Bull", "bull", 0xFF6B8CFF, 49, "🛡️"),
        CosmeticDef("skin_poco_neon", "SKIN", "Neon Poco", "poco", 0xFFB038FF, 49, "🎸"),
        CosmeticDef("skin_leon_shark", "SKIN", "Köpekbalığı Leon", "leon", 0xFF1FB9FF, 79, "🦈"),
        // Pins
        CosmeticDef("pin_smile", "PIN", "Mutlu Yıldız", "", 0xFFFFC425, 19, "😄"),
        CosmeticDef("pin_fire", "PIN", "Ateşli", "", 0xFFFF5924, 19, "🔥"),
        CosmeticDef("pin_gg", "PIN", "Harika!", "", 0xFF2BD94E, 19, "👍"),
        CosmeticDef("pin_crown", "PIN", "Şampiyon", "", 0xFFFFD026, 29, "👑"),
        CosmeticDef("pin_laugh", "PIN", "Gülümseme", "", 0xFF24C7FF, 19, "😂"),
        // Sprays
        CosmeticDef("spray_star", "SPRAY", "Altın Yıldız Sprey", "", 0xFFFFC425, 29, "⭐"),
        CosmeticDef("spray_bolt", "SPRAY", "Hiper Şimşek", "", 0xFFB038FF, 29, "⚡"),
        CosmeticDef("spray_boom", "SPRAY", "Bum Spreyi", "", 0xFFFF3B4E, 29, "💥"),
        CosmeticDef("spray_gg", "SPRAY", "GG Spreyi", "", 0xFF2BD94E, 29, "🏆"),
        // Profile Icons
        CosmeticDef("avatar_star", "AVATAR", "Deniz Yıldızı", "", 0xFFFFC425, 0, "⭐"),
        CosmeticDef("avatar_flame", "AVATAR", "Arena Alevi", "", 0xFFFF6824, 29, "🔥"),
        CosmeticDef("avatar_gem", "AVATAR", "Kristal Mücevher", "", 0xFFFF46C6, 29, "💎"),
        CosmeticDef("avatar_crown", "AVATAR", "Owner Tacı", "", 0xFFFFD026, 49, "👑"),
        CosmeticDef("avatar_bolt", "AVATAR", "Hiper Şimşek", "", 0xFFB038FF, 39, "⚡")
    )

    val trophyRoad: List<RewardTier> = listOf(
        RewardTier(1, 0, "GOLD", 250, label = "250 Altın"),
        RewardTier(2, 30, "BRAWLER", 1, refId = "colt", label = "Colt"),
        RewardTier(3, 80, "POWER_POINTS", 150, label = "150 Güç Puanı"),
        RewardTier(4, 150, "BRAWLER", 1, refId = "nita", label = "Nita"),
        RewardTier(5, 250, "DIAMONDS", 30, label = "30 Elmas"),
        RewardTier(6, 400, "BRAWLER", 1, refId = "bull", label = "Bull"),
        RewardTier(7, 600, "GEMS", 120, label = "120 Mücevher"),
        RewardTier(8, 850, "BRAWLER", 1, refId = "poco", label = "Poco"),
        RewardTier(9, 1200, "DIAMONDS", 60, label = "60 Elmas"),
        RewardTier(10, 1600, "BRAWLER", 1, refId = "jessie", label = "Jessie")
    )

    val brawlPassTiers: List<RewardTier> = listOf(
        RewardTier(1, 0, "GOLD", 200, label = "200 Altın", isPremium = false),
        RewardTier(2, 100, "POWER_POINTS", 100, label = "100 Güç Puanı", isPremium = false),
        RewardTier(3, 250, "DIAMONDS", 25, label = "25 Elmas", isPremium = false),
        RewardTier(4, 450, "GEMS", 150, label = "150 Mücevher", isPremium = true),
        RewardTier(5, 700, "GOLD", 600, label = "600 Altın", isPremium = false),
        RewardTier(6, 1000, "DIAMONDS", 50, label = "50 Elmas", isPremium = true),
        RewardTier(7, 1350, "BRAWLER", 1, refId = "brock", label = "Brock", isPremium = false),
        RewardTier(8, 1750, "COSMETIC", 1, refId = "pin_crown", label = "Şampiyon Pin", isPremium = true),
        RewardTier(9, 2200, "GOLD", 1200, label = "1200 Altın", isPremium = false),
        RewardTier(10, 2700, "BRAWLER", 1, refId = "leon", label = "Leon", isPremium = true)
    )

    fun brawlerById(id: String): BrawlerDef =
        brawlers.firstOrNull { it.id == id } ?: brawlers.first()

    fun cosmeticById(id: String): CosmeticDef? =
        cosmetics.firstOrNull { it.id == id }

    fun upgradeById(id: String): UpgradeDef? =
        upgrades.firstOrNull { it.id == id }

    fun modeById(id: String): GameModeId =
        GameModeId.entries.firstOrNull { it.name == id } ?: GameModeId.GEM_GRAB

    fun levelMultiplier(level: Int): Float = 1f + ((level.coerceIn(1, 11) - 1) * 0.1f)
}
