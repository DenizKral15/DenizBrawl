package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.RoleAdmin
import com.example.ui.theme.RoleLeader
import com.example.ui.theme.RoleManager
import com.example.ui.theme.RoleModerator
import com.example.ui.theme.RoleOwner
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StaffRole(val label: String, val rank: Int, val color: Color) {
    NONE("Oyuncu", 0, Color(0xFF7B8AA8)),
    MODERATOR("Moderator", 1, RoleModerator),
    MANAGER("Manager", 2, RoleManager),
    ADMIN("Admin", 3, RoleAdmin),
    LEADER("Leader", 4, RoleLeader),
    OWNER("Owner", 5, RoleOwner);

    val hasPanelAccess: Boolean get() = rank >= 1

    companion object {
        fun safeParse(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: NONE
    }
}

enum class CreatorTier(val label: String, val color: Color) {
    NORMAL("Normal", Color(0xFF7B8AA8)),
    MASTER("Master", CyanSpark),
    LEGEND("Legend", HyperPurple),
    PRO("Pro", BrawlOrange);

    companion object {
        fun safeParse(raw: String?): CreatorTier =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: NORMAL
    }
}

enum class PlayerTier(val label: String, val color: Color) {
    NOOB("Noob", Color(0xFF8C97AD)),
    NORMAL("Normal", BrawlGreen),
    PRO("Pro", Color(0xFFFFC425));

    companion object {
        fun safeParse(raw: String?): PlayerTier =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: NORMAL
    }
}

enum class PunishmentType {
    BAN, MUTE, WARN;

    companion object {
        fun safeParse(raw: String?): PunishmentType =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: WARN
    }
}

@Keep
@IgnoreExtraProperties
data class ServerConfig(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val maintenanceActive: Boolean = false,
    val maintenanceMessage: String = "Sunucularımız bakım molasındadır. Lütfen daha sonra tekrar deneyin!",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Savaşçı",
    val gamerTag: String = "#DB0000",
    val email: String = "",
    val avatarId: String = "avatar_star",
    val activeSessionId: String = "local",
    val trophies: Long = 0L,
    val level: Long = 1L,
    val xp: Long = 0L,
    val diamonds: Long = 120L,
    val gold: Long = 650L,
    val gems: Long = 40L,
    val powerPoints: Long = 120L,
    val passXp: Long = 0L,
    val passPremium: Boolean = false,
    val claimedPassTiers: List<String> = emptyList(),
    val claimedTrophyMilestones: List<String> = emptyList(),
    val selectedBrawlerId: String = "shelly",
    val unlockedBrawlerIds: List<String> = listOf("shelly"),
    val brawlerLevels: Map<String, Long> = mapOf("shelly" to 1L),
    val ownedCosmetics: List<String> = listOf("avatar_star", "pin_smile", "spray_star"),
    val equippedSkins: Map<String, String> = emptyMap(),
    val equippedPin: String = "pin_smile",
    val equippedSpray: String = "spray_star",
    val ownedUpgrades: List<String> = emptyList(),
    val equippedGadgets: Map<String, String> = emptyMap(),
    val equippedStarPowers: Map<String, String> = emptyMap(),
    val equippedHypercharges: Map<String, String> = emptyMap(),
    val equippedBuffies: Map<String, String> = emptyMap(),
    val staffRole: String = StaffRole.NONE.name,
    val creatorTier: String = CreatorTier.NORMAL.name,
    val playerTier: String = PlayerTier.NORMAL.name,
    val clubId: String = "",
    val teamId: String = "",
    val tutorialCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun brawlerLevel(brawlerId: String): Int =
        (brawlerLevels[brawlerId] ?: 1L).toInt().coerceIn(1, 11)
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Savaşçı",
    val gamerTag: String = "#DB0000",
    val avatarId: String = "avatar_star",
    val trophies: Long = 0L,
    val level: Long = 1L,
    val selectedBrawlerId: String = "shelly",
    val staffRole: String = StaffRole.NONE.name,
    val creatorTier: String = CreatorTier.NORMAL.name,
    val playerTier: String = PlayerTier.NORMAL.name,
    val clubId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Punishment(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetUsername: String = "",
    val type: String = PunishmentType.WARN.name,
    val reason: String = "Kural ihlali",
    val permanent: Boolean = false,
    val durationLabel: String = "Kalıcı",
    val expiresAtEpochMs: Long = 0L,
    val active: Boolean = true,
    val acknowledged: Boolean = false,
    val issuedByUid: String = "",
    val issuedByName: String = "Yetkili",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun isCurrentlyEffective(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!active) return false
        if (permanent) return true
        return expiresAtEpochMs == 0L || expiresAtEpochMs > nowMs
    }

    fun popupTitle(): String = when (PunishmentType.safeParse(type)) {
        PunishmentType.BAN -> "Engellendin!"
        PunishmentType.MUTE -> "Sessize alındın!"
        PunishmentType.WARN -> "Bir uyarı aldın!"
    }

    fun popupMessage(): String = when (PunishmentType.safeParse(type)) {
        PunishmentType.BAN -> if (permanent) {
            "Hesabın $reason nedeniyle kalıcı olarak engellendi."
        } else {
            "Hesabın $reason nedeniyle $durationLabel boyunca engellendi. İhlallerin devam etmesi hesabının kalıcı olarak engellenmesine neden olabilir!"
        }
        PunishmentType.MUTE -> if (permanent) {
            "Hesabın $reason nedeniyle kalıcı olarak sessize alındı. İhlallerin devam etmesi daha ciddi yaptırımlara neden olabilir!"
        } else {
            "Hesabın $reason nedeniyle $durationLabel boyunca sessize alındı. İhlallerin devam etmesi daha ciddi yaptırımlara neden olabilir!"
        }
        PunishmentType.WARN -> {
            "Hay aksi! Bu hesapta $reason tespit edildi. Lütfen oyunu kurallarına uygun olarak oynayın!"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val friendUsername: String = "",
    val friendTag: String = "",
    val avatarId: String = "avatar_star",
    val trophies: Long = 0L,
    val status: String = "ACCEPTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Club(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val badgeId: String = "shield_gold",
    val leaderUid: String = "",
    val leaderName: String = "",
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 0L,
    val totalTrophies: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderTag: String = "",
    val staffRole: String = StaffRole.NONE.name,
    val creatorTier: String = CreatorTier.NORMAL.name,
    val playerTier: String = PlayerTier.NORMAL.name,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeamRoom(
    @DocumentId val id: String = "",
    val code: String = "",
    val leaderUid: String = "",
    val modeId: String = GameModeId.GEM_GRAB.name,
    val friendly: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val readyMap: Map<String, Boolean> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveMatch(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val modeId: String = GameModeId.GEM_GRAB.name,
    val modeLabel: String = "Elmas Kapmaca",
    val friendly: Boolean = false,
    val status: String = "LIVE",
    val timeLeftSec: Long = 150L,
    val blueScore: Long = 0L,
    val redScore: Long = 0L,
    val stormRadiusRatio: Double = 1.0,
    val entitiesSummary: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
