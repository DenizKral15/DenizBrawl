package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ChatMessage
import com.example.model.Club
import com.example.model.CreatorTier
import com.example.model.FriendEntry
import com.example.model.GameModeId
import com.example.model.LiveMatch
import com.example.model.PlayerProfile
import com.example.model.PlayerTier
import com.example.model.PublicProfile
import com.example.model.Punishment
import com.example.model.PunishmentType
import com.example.model.ServerConfig
import com.example.model.StaffRole
import com.example.model.TeamRoom
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GameRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google ile giriş yapılmalıdır.")

    private fun <T> Flow<T>.handleStreamError(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- SERVER CONFIG ---

    fun observeServerConfig(): Flow<ServerConfig?> = flow {
        val uid = requireUserId()
        val path = "server_config/status"
        emitAll(
            db.collection("server_config").document("status")
                .snapshots()
                .map { it.toObject(ServerConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.GET, path, uid)
        )
    }

    suspend fun ensureServerConfigAndClaimOwnerIfFirst(): Result<Boolean> {
        val path = "server_config/status"
        return try {
            val uid = requireUserId()
            val ref = db.collection("server_config").document("status")
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "maintenanceActive" to false,
                    "maintenanceMessage" to "Sunucularımız bakım molasındadır. Lütfen daha sonra tekrar deneyin!",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(true)
            } else {
                Result.success(snap.getString("ownerUid") == uid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setMaintenanceMode(active: Boolean, message: String): Result<Unit> {
        val path = "server_config/status"
        return try {
            requireUserId()
            val cleanMsg = message.trim().take(290).ifBlank { "Sunucularımız bakım molasındadır." }
            db.collection("server_config").document("status").update(
                mapOf(
                    "maintenanceActive" to active,
                    "maintenanceMessage" to cleanMsg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PLAYER PROFILE & SESSION LOCK ---

    fun observePlayerProfile(uid: String): Flow<PlayerProfile?> = flow {
        val caller = requireUserId()
        val path = "players/$uid"
        emitAll(
            db.collection("players").document(uid)
                .snapshots()
                .map { it.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.GET, path, caller)
        )
    }

    suspend fun fetchPlayerProfileOnce(uid: String): Result<PlayerProfile?> {
        val path = "players/$uid"
        return try {
            requireUserId()
            val snap = db.collection("players").document(uid).get().await()
            Result.success(
                snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createOrClaimPlayerProfile(
        desiredUsername: String,
        email: String,
        sessionId: String,
        makeOwner: Boolean
    ): Result<PlayerProfile> {
        val path = "players/${auth.currentUser?.uid ?: "none"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("players").document(uid)
            val existing = ref.get().await()
            if (existing.exists()) {
                // Take over active session lock so any older device gets disconnected
                ref.update(
                    mapOf(
                        "activeSessionId" to sessionId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val profile = ref.get().await()
                    .toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Profil okunamadı.")
                syncPublicProfile(profile)
                Result.success(profile)
            } else {
                val safeName = desiredUsername.trim().take(24).ifBlank { "Savaşçı" }.padEnd(2, '_')
                val tag = "#DB" + uid.hashCode().toUInt().toString(16).uppercase().take(4).padStart(4, '0')
                val staffRole = if (makeOwner) StaffRole.OWNER.name else StaffRole.NONE.name
                val payload = mapOf(
                    "userId" to uid,
                    "username" to safeName,
                    "gamerTag" to tag,
                    "email" to email.take(155),
                    "avatarId" to "avatar_star",
                    "activeSessionId" to sessionId,
                    "trophies" to 0L,
                    "level" to 1L,
                    "xp" to 0L,
                    "diamonds" to 250L,
                    "gold" to 1200L,
                    "gems" to 60L,
                    "powerPoints" to 250L,
                    "passXp" to 0L,
                    "passPremium" to false,
                    "claimedPassTiers" to emptyList<String>(),
                    "claimedTrophyMilestones" to emptyList<String>(),
                    "selectedBrawlerId" to "shelly",
                    "unlockedBrawlerIds" to listOf("shelly"),
                    "brawlerLevels" to mapOf("shelly" to 1L),
                    "ownedCosmetics" to listOf("avatar_star", "pin_smile", "spray_star"),
                    "equippedSkins" to emptyMap<String, String>(),
                    "equippedPin" to "pin_smile",
                    "equippedSpray" to "spray_star",
                    "ownedUpgrades" to emptyList<String>(),
                    "equippedGadgets" to emptyMap<String, String>(),
                    "equippedStarPowers" to emptyMap<String, String>(),
                    "equippedHypercharges" to emptyMap<String, String>(),
                    "equippedBuffies" to emptyMap<String, String>(),
                    "staffRole" to staffRole,
                    "creatorTier" to CreatorTier.NORMAL.name,
                    "playerTier" to PlayerTier.NORMAL.name,
                    "clubId" to "",
                    "teamId" to "",
                    "tutorialCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                val created = ref.get().await()
                    .toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlayerProfile(userId = uid, username = safeName, gamerTag = tag, email = email, activeSessionId = sessionId, staffRole = staffRole)
                syncPublicProfile(created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerFields(targetUid: String, fields: Map<String, Any>): Result<Unit> {
        val path = "players/$targetUid"
        return try {
            requireUserId()
            val cleaned = fields.filterValues { true }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("players").document(targetUid).update(cleaned).await()
            val snap = db.collection("players").document(targetUid).get().await()
            snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let {
                syncPublicProfile(it)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPublicProfile(profile: PlayerProfile): Result<Unit> {
        val path = "public_profiles/${profile.userId}"
        return try {
            requireUserId()
            if (profile.userId.isBlank()) return Result.success(Unit)
            val payload = mapOf(
                "userId" to profile.userId,
                "username" to profile.username.take(24).ifBlank { "Savaşçı" },
                "gamerTag" to profile.gamerTag.take(20).ifBlank { "#DB0000" },
                "avatarId" to profile.avatarId.take(60),
                "trophies" to profile.trophies.coerceAtLeast(0L),
                "level" to profile.level.coerceIn(1L, 999L),
                "selectedBrawlerId" to profile.selectedBrawlerId.take(40),
                "staffRole" to StaffRole.safeParse(profile.staffRole).name,
                "creatorTier" to CreatorTier.safeParse(profile.creatorTier).name,
                "playerTier" to PlayerTier.safeParse(profile.playerTier).name,
                "clubId" to profile.clubId.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("public_profiles").document(profile.userId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereNotEqualTo("userId", "")
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    // --- PUNISHMENTS ---

    fun observeMyPunishments(uid: String): Flow<List<Punishment>> = flow {
        val caller = requireUserId()
        val path = "punishments"
        emitAll(
            db.collection("punishments")
                .whereEqualTo("targetUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Punishment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(OperationType.LIST, path, caller)
        )
    }

    suspend fun issuePunishment(
        targetUid: String,
        targetUsername: String,
        type: PunishmentType,
        reason: String,
        permanent: Boolean,
        durationLabel: String,
        durationMs: Long,
        issuedByName: String
    ): Result<Unit> {
        val path = "punishments"
        return try {
            val issuerUid = requireUserId()
            val cleanReason = reason.trim().take(235).ifBlank { "Kural ihlali" }
            val expiresAt = if (permanent || type == PunishmentType.WARN) 0L else System.currentTimeMillis() + durationMs
            val docId = "pun_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val payload = mapOf(
                "targetUid" to targetUid,
                "targetUsername" to targetUsername.take(40),
                "type" to type.name,
                "reason" to cleanReason,
                "permanent" to permanent,
                "durationLabel" to (if (permanent) "Kalıcı" else durationLabel.take(55)),
                "expiresAtEpochMs" to expiresAt,
                "active" to true,
                "acknowledged" to false,
                "issuedByUid" to issuerUid,
                "issuedByName" to issuedByName.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("punishments").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgePunishment(punishmentId: String): Result<Unit> {
        val path = "punishments/$punishmentId"
        return try {
            requireUserId()
            db.collection("punishments").document(punishmentId)
                .update("acknowledged", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearPunishment(punishmentId: String): Result<Unit> {
        val path = "punishments/$punishmentId"
        return try {
            requireUserId()
            db.collection("punishments").document(punishmentId)
                .update("active", false).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- FRIENDS ---

    fun observeFriends(uid: String): Flow<List<FriendEntry>> = flow {
        val caller = requireUserId()
        val path = "players/$uid/friends"
        emitAll(
            db.collection("players").document(uid).collection("friends")
                .snapshots()
                .map { snap -> snap.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, caller)
        )
    }

    suspend fun addFriend(target: PublicProfile, me: PlayerProfile): Result<Unit> {
        val path = "players/${me.userId}/friends/${target.userId}"
        return try {
            val uid = requireUserId()
            val myEntry = mapOf(
                "friendUid" to target.userId,
                "friendUsername" to target.username.take(40),
                "friendTag" to target.gamerTag.take(24),
                "avatarId" to target.avatarId.take(60),
                "trophies" to target.trophies.coerceAtLeast(0L),
                "status" to "ACCEPTED",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("players").document(uid).collection("friends").document(target.userId)
                .set(myEntry).await()
            val theirEntry = mapOf(
                "friendUid" to uid,
                "friendUsername" to me.username.take(40),
                "friendTag" to me.gamerTag.take(24),
                "avatarId" to me.avatarId.take(60),
                "trophies" to me.trophies.coerceAtLeast(0L),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("players").document(target.userId).collection("friends").document(uid)
                .set(theirEntry).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriend(friendUid: String): Result<Unit> {
        val path = "players/${auth.currentUser?.uid}/friends/$friendUid"
        return try {
            val uid = requireUserId()
            db.collection("players").document(uid).collection("friends").document(friendUid)
                .update("status", "ACCEPTED").await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> {
        val path = "players/${auth.currentUser?.uid}/friends/$friendUid"
        return try {
            val uid = requireUserId()
            db.collection("players").document(uid).collection("friends").document(friendUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CLUBS ---

    fun observeClubs(): Flow<List<Club>> = flow {
        val uid = requireUserId()
        val path = "clubs"
        emitAll(
            db.collection("clubs")
                .whereGreaterThanOrEqualTo("memberCount", 0L)
                .snapshots()
                .map { snap -> snap.toObjects(Club::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun createClub(name: String, description: String, leader: PlayerProfile): Result<String> {
        val clubId = "club_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "clubs/$clubId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "name" to name.trim().take(32).ifBlank { "Deniz Kulüp" },
                "description" to description.trim().take(235),
                "badgeId" to "shield_gold",
                "leaderUid" to uid,
                "leaderName" to leader.username.take(40),
                "memberUids" to listOf(uid),
                "memberCount" to 1L,
                "totalTrophies" to leader.trophies.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("clubs").document(clubId).set(payload).await()
            updatePlayerFields(uid, mapOf("clubId" to clubId))
            Result.success(clubId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinClub(club: Club, player: PlayerProfile): Result<Unit> {
        val path = "clubs/${club.id}"
        return try {
            val uid = requireUserId()
            val members = (club.memberUids + uid).distinct().take(50)
            db.collection("clubs").document(club.id).update(
                mapOf(
                    "memberUids" to members,
                    "memberCount" to members.size.toLong(),
                    "totalTrophies" to (club.totalTrophies + player.trophies).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            updatePlayerFields(uid, mapOf("clubId" to club.id))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveClub(club: Club, player: PlayerProfile): Result<Unit> {
        val path = "clubs/${club.id}"
        return try {
            val uid = requireUserId()
            val members = club.memberUids.filterNot { it == uid }
            db.collection("clubs").document(club.id).update(
                mapOf(
                    "memberUids" to members,
                    "memberCount" to members.size.toLong(),
                    "totalTrophies" to (club.totalTrophies - player.trophies).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            updatePlayerFields(uid, mapOf("clubId" to ""))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClubAdmin(
        clubId: String,
        newName: String,
        newDescription: String,
        newLeaderUid: String,
        newLeaderName: String
    ): Result<Unit> {
        val path = "clubs/$clubId"
        return try {
            requireUserId()
            db.collection("clubs").document(clubId).update(
                mapOf(
                    "name" to newName.trim().take(32).ifBlank { "Kulüp" },
                    "description" to newDescription.trim().take(235),
                    "leaderUid" to newLeaderUid,
                    "leaderName" to newLeaderName.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- TEAMS ---

    fun observeTeam(teamId: String): Flow<TeamRoom?> = flow {
        val uid = requireUserId()
        val path = "teams/$teamId"
        emitAll(
            db.collection("teams").document(teamId)
                .snapshots()
                .map { it.toObject(TeamRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.GET, path, uid)
        )
    }

    suspend fun createTeam(leader: PlayerProfile, modeId: GameModeId, friendly: Boolean): Result<TeamRoom> {
        val teamId = "team_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val code = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        val path = "teams/$teamId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "code" to code,
                "leaderUid" to uid,
                "modeId" to modeId.name,
                "friendly" to friendly,
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to leader.username),
                "readyMap" to mapOf(uid to true),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("teams").document(teamId).set(payload).await()
            updatePlayerFields(uid, mapOf("teamId" to teamId))
            Result.success(
                TeamRoom(
                    id = teamId,
                    code = code,
                    leaderUid = uid,
                    modeId = modeId.name,
                    friendly = friendly,
                    memberUids = listOf(uid),
                    memberNames = mapOf(uid to leader.username),
                    readyMap = mapOf(uid to true)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTeamByCode(code: String, player: PlayerProfile): Result<TeamRoom> {
        val path = "teams"
        return try {
            val uid = requireUserId()
            val clean = code.trim().uppercase()
            val snap = db.collection("teams").whereEqualTo("code", clean).get().await()
            val doc = snap.documents.firstOrNull() ?: return Result.failure(IllegalArgumentException("Takım kodu bulunamadı!"))
            val room = doc.toObject(TeamRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Takım okunamadı."))
            if (room.memberUids.size >= 3 && uid !in room.memberUids) {
                return Result.failure(IllegalStateException("Bu takım dolu (3/3)!"))
            }
            val newMembers = (room.memberUids + uid).distinct()
            val newNames = room.memberNames + (uid to player.username)
            val newReady = room.readyMap + (uid to true)
            db.collection("teams").document(doc.id).update(
                mapOf(
                    "memberUids" to newMembers,
                    "memberNames" to newNames,
                    "readyMap" to newReady,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            updatePlayerFields(uid, mapOf("teamId" to doc.id))
            Result.success(room.copy(memberUids = newMembers, memberNames = newNames, readyMap = newReady))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveTeam(team: TeamRoom, uid: String): Result<Unit> {
        val path = "teams/${team.id}"
        return try {
            requireUserId()
            val remaining = team.memberUids.filterNot { it == uid }
            if (remaining.isEmpty()) {
                db.collection("teams").document(team.id).delete().await()
            } else {
                db.collection("teams").document(team.id).update(
                    mapOf(
                        "memberUids" to remaining,
                        "memberNames" to team.memberNames.filterKeys { it != uid },
                        "readyMap" to team.readyMap.filterKeys { it != uid },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            updatePlayerFields(uid, mapOf("teamId" to ""))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CHAT (Global / Club / Team) ---

    fun observeChat(collectionPath: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(collectionPath)
                .whereNotEqualTo("senderUid", "")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(OperationType.LIST, collectionPath, uid)
        )
    }

    suspend fun sendChatMessage(collectionPath: String, sender: PlayerProfile, text: String): Result<Unit> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val fullPath = "$collectionPath/$msgId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(290)
            require(cleanText.isNotEmpty()) { "Boş mesaj gönderilemez." }
            val payload = mapOf(
                "senderUid" to uid,
                "senderName" to sender.username.take(32),
                "senderTag" to sender.gamerTag.take(24),
                "staffRole" to StaffRole.safeParse(sender.staffRole).name,
                "creatorTier" to CreatorTier.safeParse(sender.creatorTier).name,
                "playerTier" to PlayerTier.safeParse(sender.playerTier).name,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection(collectionPath).document(msgId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, fullPath)
            Result.failure(e)
        }
    }

    // --- LIVE MATCHES (Staff Live Auditing) ---

    fun observeLiveMatches(): Flow<List<LiveMatch>> = flow {
        val uid = requireUserId()
        val path = "live_matches"
        emitAll(
            db.collection("live_matches")
                .whereEqualTo("status", "LIVE")
                .snapshots()
                .map { snap -> snap.toObjects(LiveMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun pushLiveMatchSnapshot(
        matchId: String,
        ownerName: String,
        modeId: GameModeId,
        friendly: Boolean,
        status: String,
        timeLeftSec: Int,
        blueScore: Int,
        redScore: Int,
        stormRadiusRatio: Float,
        entitiesSummary: String
    ): Result<Unit> {
        val path = "live_matches/$matchId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to ownerName.take(32).ifBlank { "Savaşçı" },
                "modeId" to modeId.name,
                "modeLabel" to modeId.label.take(48),
                "friendly" to friendly,
                "status" to status,
                "timeLeftSec" to timeLeftSec.coerceIn(0, 600).toLong(),
                "blueScore" to blueScore.coerceIn(0, 100000).toLong(),
                "redScore" to redScore.coerceIn(0, 100000).toLong(),
                "stormRadiusRatio" to stormRadiusRatio.toDouble().coerceIn(0.0, 1.5),
                "entitiesSummary" to entitiesSummary.take(3900),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_matches").document(matchId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
