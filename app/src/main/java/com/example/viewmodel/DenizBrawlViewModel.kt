package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.game.MatchResult
import com.example.model.BrawlerDef
import com.example.model.ChatMessage
import com.example.model.Club
import com.example.model.CosmeticDef
import com.example.model.CreatorTier
import com.example.model.FriendEntry
import com.example.model.FriendlyModifiers
import com.example.model.GameModeId
import com.example.model.LiveMatch
import com.example.model.PlayerProfile
import com.example.model.PlayerTier
import com.example.model.PublicProfile
import com.example.model.Punishment
import com.example.model.PunishmentType
import com.example.model.RewardTier
import com.example.model.ServerConfig
import com.example.model.StaffRole
import com.example.model.TeamRoom
import com.example.model.UpgradeDef
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CloudUiState(
    val initialized: Boolean = false,
    val loadingProgress: Float = 0.2f,
    val loadingText: String = "Sunucuya bağlanılıyor...",
    val serverConfig: ServerConfig? = null,
    val isServerOwner: Boolean = false,
    val maintenanceBypassed: Boolean = false,
    val profile: PlayerProfile? = null,
    val punishments: List<Punishment> = emptyList(),
    val publicProfiles: List<PublicProfile> = emptyList(),
    val friends: List<FriendEntry> = emptyList(),
    val clubs: List<Club> = emptyList(),
    val currentTeam: TeamRoom? = null,
    val globalMessages: List<ChatMessage> = emptyList(),
    val clubMessages: List<ChatMessage> = emptyList(),
    val teamMessages: List<ChatMessage> = emptyList(),
    val liveMatches: List<LiveMatch> = emptyList(),
    val sessionConflict: Boolean = false,
    val statusBanner: String? = null
) {
    val activeBan: Punishment?
        get() = punishments.firstOrNull {
            PunishmentType.safeParse(it.type) == PunishmentType.BAN && it.isCurrentlyEffective()
        }

    val activeMute: Punishment?
        get() = punishments.firstOrNull {
            PunishmentType.safeParse(it.type) == PunishmentType.MUTE && it.isCurrentlyEffective()
        }

    val unackedMute: Punishment?
        get() = punishments.firstOrNull {
            PunishmentType.safeParse(it.type) == PunishmentType.MUTE &&
                it.isCurrentlyEffective() &&
                !it.acknowledged
        }

    val unackedWarn: Punishment?
        get() = punishments.firstOrNull {
            PunishmentType.safeParse(it.type) == PunishmentType.WARN &&
                it.active &&
                !it.acknowledged
        }
}

class DenizBrawlViewModel(
    private val uid: String,
    private val email: String,
    private val initialUsername: String,
    private val repo: GameRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CloudUiState())
    val state: StateFlow<CloudUiState> = _state.asStateFlow()

    private val localSessionId: String = "sess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    private var clubChatJob: Job? = null
    private var teamJob: Job? = null
    private var teamChatJob: Job? = null
    private var currentClubId: String = ""
    private var currentTeamId: String = ""

    private val currentMatchId = "match_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _state.update { it.copy(loadingProgress = 0.25f, loadingText = "DenizBrawl İD doğrulanıyor...") }
            val ownerResult = repo.ensureServerConfigAndClaimOwnerIfFirst()
            val isOwner = ownerResult.getOrDefault(false)
            _state.update { it.copy(isServerOwner = isOwner, loadingProgress = 0.55f, loadingText = "Oyuncu verisi yükleniyor...") }

            val profileRes = repo.createOrClaimPlayerProfile(
                desiredUsername = initialUsername,
                email = email,
                sessionId = localSessionId,
                makeOwner = isOwner
            )
            profileRes.onSuccess { p ->
                _state.update {
                    it.copy(
                        profile = p,
                        loadingProgress = 0.9f,
                        loadingText = "Arena hazırlanıyor...",
                        sessionConflict = false
                    )
                }
                startRealtimeListeners()
                _state.update { it.copy(initialized = true, loadingProgress = 1f) }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        loadingProgress = 0.5f,
                        loadingText = "Bağlantı hatası",
                        statusBanner = err.localizedMessage ?: "Profil yüklenemedi."
                    )
                }
            }
        }
    }

    private fun startRealtimeListeners() {
        // Server config / maintenance status
        viewModelScope.launch {
            repo.observeServerConfig()
                .catch { handleFlowErr(it) }
                .collect { cfg ->
                    _state.update {
                        it.copy(
                            serverConfig = cfg,
                            isServerOwner = cfg?.ownerUid == uid
                        )
                    }
                }
        }

        // Player profile & activeSessionId lock detection
        viewModelScope.launch {
            repo.observePlayerProfile(uid)
                .catch { handleFlowErr(it) }
                .collect { prof ->
                    if (prof != null) {
                        val conflict = prof.activeSessionId.isNotBlank() && prof.activeSessionId != localSessionId
                        _state.update {
                            it.copy(
                                profile = prof,
                                sessionConflict = conflict
                            )
                        }
                        if (prof.clubId != currentClubId) {
                            currentClubId = prof.clubId
                            observeClubChat(prof.clubId)
                        }
                        if (prof.teamId != currentTeamId) {
                            currentTeamId = prof.teamId
                            observeTeam(prof.teamId)
                        }
                    }
                }
        }

        // Punishments (Ban / Mute / Warn)
        viewModelScope.launch {
            repo.observeMyPunishments(uid)
                .catch { handleFlowErr(it) }
                .collect { list ->
                    _state.update { it.copy(punishments = list) }
                }
        }

        // Public profiles directory
        viewModelScope.launch {
            repo.observePublicProfiles()
                .catch { handleFlowErr(it) }
                .collect { list ->
                    _state.update { it.copy(publicProfiles = list) }
                }
        }

        // Friends
        viewModelScope.launch {
            repo.observeFriends(uid)
                .catch { handleFlowErr(it) }
                .collect { list ->
                    _state.update { it.copy(friends = list) }
                }
        }

        // Clubs
        viewModelScope.launch {
            repo.observeClubs()
                .catch { handleFlowErr(it) }
                .collect { list ->
                    _state.update { it.copy(clubs = list) }
                }
        }

        // Global chat
        viewModelScope.launch {
            repo.observeChat("chat_global")
                .catch { handleFlowErr(it) }
                .collect { msgs ->
                    _state.update { it.copy(globalMessages = msgs) }
                }
        }

        // Live matches (for Staff Panel spectating)
        viewModelScope.launch {
            repo.observeLiveMatches()
                .catch { handleFlowErr(it) }
                .collect { matches ->
                    _state.update { it.copy(liveMatches = matches) }
                }
        }
    }

    private fun observeClubChat(clubId: String) {
        clubChatJob?.cancel()
        if (clubId.isBlank()) {
            _state.update { it.copy(clubMessages = emptyList()) }
            return
        }
        clubChatJob = viewModelScope.launch {
            repo.observeChat("clubs/$clubId/messages")
                .catch { handleFlowErr(it) }
                .collect { msgs -> _state.update { it.copy(clubMessages = msgs) } }
        }
    }

    private fun observeTeam(teamId: String) {
        teamJob?.cancel()
        teamChatJob?.cancel()
        if (teamId.isBlank()) {
            _state.update { it.copy(currentTeam = null, teamMessages = emptyList()) }
            return
        }
        teamJob = viewModelScope.launch {
            repo.observeTeam(teamId)
                .catch { handleFlowErr(it) }
                .collect { room -> _state.update { it.copy(currentTeam = room) } }
        }
        teamChatJob = viewModelScope.launch {
            repo.observeChat("teams/$teamId/messages")
                .catch { handleFlowErr(it) }
                .collect { msgs -> _state.update { it.copy(teamMessages = msgs) } }
        }
    }

    private fun handleFlowErr(error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        _state.update { it.copy(statusBanner = (fsError ?: error).message ?: "Bağlantı sorunu") }
    }

    fun clearBanner() {
        _state.update { it.copy(statusBanner = null) }
    }

    fun bypassMaintenance() {
        _state.update { it.copy(maintenanceBypassed = true) }
    }

    fun reconnectSession() {
        viewModelScope.launch {
            repo.updatePlayerFields(uid, mapOf("activeSessionId" to localSessionId))
                .onSuccess { _state.update { it.copy(sessionConflict = false) } }
                .onFailure { toast(it.localizedMessage ?: "Bağlanılamadı") }
        }
    }

    fun simulateAnotherDeviceLogin() {
        viewModelScope.launch {
            val otherId = "other_${UUID.randomUUID().toString().take(8)}"
            repo.updatePlayerFields(uid, mapOf("activeSessionId" to otherId))
        }
    }

    fun acknowledgePunishment(punishmentId: String) {
        viewModelScope.launch {
            repo.acknowledgePunishment(punishmentId)
        }
    }

    // --- MATCH RESULTS & TELEMETRY ---

    fun applyMatchResult(result: MatchResult, tutorial: Boolean) {
        val p = _state.value.profile ?: return
        viewModelScope.launch {
            val newTrophies = (p.trophies + result.trophyDelta).coerceAtLeast(0L)
            val newXp = p.xp + result.passXpEarned
            val newLevel = (p.level + if (newXp >= p.level * 120L) 1L else 0L).coerceAtMost(999L)
            val fields = mutableMapOf<String, Any>(
                "trophies" to newTrophies,
                "gold" to (p.gold + result.goldEarned),
                "gems" to (p.gems + result.gemsEarned),
                "powerPoints" to (p.powerPoints + result.powerPointsEarned),
                "passXp" to (p.passXp + result.passXpEarned),
                "xp" to newXp,
                "level" to newLevel
            )
            if (tutorial) fields["tutorialCompleted"] = true
            repo.updatePlayerFields(uid, fields)
        }
    }

    fun pushTelemetry(
        mode: GameModeId,
        friendly: Boolean,
        timeLeftSec: Int,
        blueScore: Int,
        redScore: Int,
        stormRatio: Float,
        summary: String,
        status: String
    ) {
        val p = _state.value.profile ?: return
        viewModelScope.launch {
            repo.pushLiveMatchSnapshot(
                matchId = currentMatchId,
                ownerName = p.username,
                modeId = mode,
                friendly = friendly,
                status = status,
                timeLeftSec = timeLeftSec,
                blueScore = blueScore,
                redScore = redScore,
                stormRadiusRatio = stormRatio,
                entitiesSummary = summary
            )
        }
    }

    // --- BRAWLERS / UPGRADES / COSMETICS ---

    fun selectBrawler(brawlerId: String) {
        viewModelScope.launch { repo.updatePlayerFields(uid, mapOf("selectedBrawlerId" to brawlerId)) }
    }

    fun unlockBrawler(b: BrawlerDef) {
        val p = _state.value.profile ?: return
        if (p.unlockedBrawlerIds.contains(b.id)) return
        if (p.diamonds < b.unlockDiamonds) { toast("Yetersiz Elmas!"); return }
        viewModelScope.launch {
            repo.updatePlayerFields(
                uid,
                mapOf(
                    "diamonds" to (p.diamonds - b.unlockDiamonds),
                    "unlockedBrawlerIds" to (p.unlockedBrawlerIds + b.id).distinct(),
                    "brawlerLevels" to (p.brawlerLevels + (b.id to 1L))
                )
            ).onSuccess { toast("${b.name} açıldı!") }
        }
    }

    fun upgradeBrawlerLevel(b: BrawlerDef) {
        val p = _state.value.profile ?: return
        val lvl = p.brawlerLevel(b.id)
        if (lvl >= 11) return
        val goldCost = (lvl * 120).toLong()
        val ppCost = (lvl * 30).toLong()
        if (p.gold < goldCost || p.powerPoints < ppCost) {
            toast("Gerekli: $goldCost Altın & $ppCost Güç Puanı")
            return
        }
        viewModelScope.launch {
            repo.updatePlayerFields(
                uid,
                mapOf(
                    "gold" to (p.gold - goldCost),
                    "powerPoints" to (p.powerPoints - ppCost),
                    "brawlerLevels" to (p.brawlerLevels + (b.id to (lvl + 1).toLong()))
                )
            ).onSuccess { toast("${b.name} Seviye ${lvl + 1} oldu!") }
        }
    }

    fun buyOrEquipUpgrade(up: UpgradeDef) {
        val p = _state.value.profile ?: return
        val owned = p.ownedUpgrades.contains(up.id)
        if (!owned && p.gold < up.goldCost) { toast("Yetersiz Altın!"); return }
        val fields = mutableMapOf<String, Any>()
        if (!owned) {
            fields["gold"] = p.gold - up.goldCost
            fields["ownedUpgrades"] = (p.ownedUpgrades + up.id).distinct()
        }
        when (up.kind) {
            "GADGET" -> fields["equippedGadgets"] = p.equippedGadgets + (up.brawlerId to up.id)
            "STAR_POWER" -> fields["equippedStarPowers"] = p.equippedStarPowers + (up.brawlerId to up.id)
            "HYPERCHARGE" -> fields["equippedHypercharges"] = p.equippedHypercharges + (up.brawlerId to up.id)
            else -> fields["equippedBuffies"] = p.equippedBuffies + (up.brawlerId to up.id)
        }
        viewModelScope.launch {
            repo.updatePlayerFields(uid, fields).onSuccess { toast("${up.name} kuşandı!") }
        }
    }

    fun buyOrEquipCosmetic(cos: CosmeticDef) {
        val p = _state.value.profile ?: return
        val owned = p.ownedCosmetics.contains(cos.id)
        if (!owned && p.diamonds < cos.diamondCost) { toast("Yetersiz Elmas!"); return }
        val fields = mutableMapOf<String, Any>()
        if (!owned) {
            fields["diamonds"] = p.diamonds - cos.diamondCost
            fields["ownedCosmetics"] = (p.ownedCosmetics + cos.id).distinct()
        }
        when (cos.kind) {
            "PIN" -> fields["equippedPin"] = cos.id
            "SPRAY" -> fields["equippedSpray"] = cos.id
            "AVATAR" -> fields["avatarId"] = cos.id
            else -> fields["equippedSkins"] = p.equippedSkins + (cos.brawlerId to cos.id)
        }
        viewModelScope.launch {
            repo.updatePlayerFields(uid, fields).onSuccess { toast("${cos.name} kuşandı!") }
        }
    }

    // --- BRAWL PASS / TROPHY ROAD / SHOP ---

    fun buyPremiumPass() {
        val p = _state.value.profile ?: return
        if (p.passPremium) return
        if (p.diamonds < 99L) { toast("99 Elmas gerekli!"); return }
        viewModelScope.launch {
            repo.updatePlayerFields(uid, mapOf("diamonds" to (p.diamonds - 99L), "passPremium" to true))
                .onSuccess { toast("Brawl Pass Premium aktif!") }
        }
    }

    fun claimReward(tier: RewardTier, isPass: Boolean) {
        val p = _state.value.profile ?: return
        val key = (if (isPass) "pass_" else "road_") + tier.tier
        val claimedList = if (isPass) p.claimedPassTiers else p.claimedTrophyMilestones
        if (claimedList.contains(key)) return

        val fields = mutableMapOf<String, Any>(
            if (isPass) "claimedPassTiers" to (claimedList + key)
            else "claimedTrophyMilestones" to (claimedList + key)
        )
        when (tier.rewardKind) {
            "GOLD" -> fields["gold"] = p.gold + tier.amount
            "DIAMONDS" -> fields["diamonds"] = p.diamonds + tier.amount
            "GEMS" -> fields["gems"] = p.gems + tier.amount
            "POWER_POINTS" -> fields["powerPoints"] = p.powerPoints + tier.amount
            "BRAWLER" -> {
                fields["unlockedBrawlerIds"] = (p.unlockedBrawlerIds + tier.refId).distinct()
                if (!p.brawlerLevels.containsKey(tier.refId)) {
                    fields["brawlerLevels"] = p.brawlerLevels + (tier.refId to 1L)
                }
            }
            "COSMETIC" -> fields["ownedCosmetics"] = (p.ownedCosmetics + tier.refId).distinct()
        }
        viewModelScope.launch {
            repo.updatePlayerFields(uid, fields).onSuccess { toast("${tier.label} alındı!") }
        }
    }

    fun purchaseShopPack(label: String, diamondsCost: Long, goldGain: Long, gemsGain: Long, ppGain: Long) {
        val p = _state.value.profile ?: return
        if (p.diamonds < diamondsCost) { toast("Yetersiz Elmas!"); return }
        viewModelScope.launch {
            repo.updatePlayerFields(
                uid,
                mapOf(
                    "diamonds" to (p.diamonds - diamondsCost),
                    "gold" to (p.gold + goldGain),
                    "gems" to (p.gems + gemsGain),
                    "powerPoints" to (p.powerPoints + ppGain)
                )
            ).onSuccess { toast("$label satın alındı!") }
        }
    }

    // --- SOCIAL & CHAT ---

    fun addFriend(target: PublicProfile) {
        val me = _state.value.profile ?: return
        viewModelScope.launch { repo.addFriend(target, me).onSuccess { toast("${target.username} eklendi!") } }
    }

    fun acceptFriend(friendUid: String) {
        viewModelScope.launch { repo.acceptFriend(friendUid) }
    }

    fun removeFriend(friendUid: String) {
        viewModelScope.launch { repo.removeFriend(friendUid) }
    }

    fun createClub(name: String, desc: String) {
        val me = _state.value.profile ?: return
        viewModelScope.launch { repo.createClub(name, desc, me).onSuccess { toast("$name kulübü kuruldu!") } }
    }

    fun joinClub(club: Club) {
        val me = _state.value.profile ?: return
        viewModelScope.launch { repo.joinClub(club, me).onSuccess { toast("${club.name} kulübüne katıldın!") } }
    }

    fun leaveClub(club: Club) {
        val me = _state.value.profile ?: return
        viewModelScope.launch { repo.leaveClub(club, me).onSuccess { toast("Kulüpten ayrıldın.") } }
    }

    fun createTeam(mode: GameModeId, friendly: Boolean) {
        val me = _state.value.profile ?: return
        viewModelScope.launch { repo.createTeam(me, mode, friendly).onSuccess { toast("Takım kuruldu: ${it.code}") } }
    }

    fun joinTeamByCode(code: String) {
        val me = _state.value.profile ?: return
        viewModelScope.launch {
            repo.joinTeamByCode(code, me)
                .onSuccess { toast("Takıma katıldın!") }
                .onFailure { toast(it.localizedMessage ?: "Katılım başarısız") }
        }
    }

    fun leaveTeam(team: TeamRoom) {
        viewModelScope.launch { repo.leaveTeam(team, uid) }
    }

    fun sendChat(channel: String, text: String) {
        val me = _state.value.profile ?: return
        if (_state.value.activeMute != null) { toast("Sessize alındın, mesaj gönderemezsin!"); return }
        val path = when (channel) {
            "CLUB" -> if (me.clubId.isNotBlank()) "clubs/${me.clubId}/messages" else return
            "TEAM" -> if (me.teamId.isNotBlank()) "teams/${me.teamId}/messages" else return
            else -> "chat_global"
        }
        viewModelScope.launch { repo.sendChatMessage(path, me, text) }
    }

    // --- ADMIN / STAFF PANEL ---

    fun updateRoles(targetUid: String, staffRole: StaffRole, creatorTier: CreatorTier, playerTier: PlayerTier) {
        viewModelScope.launch {
            repo.updatePlayerFields(
                targetUid,
                mapOf(
                    "staffRole" to staffRole.name,
                    "creatorTier" to creatorTier.name,
                    "playerTier" to playerTier.name
                )
            ).onSuccess { toast("Roller güncellendi!") }
        }
    }

    fun adminRenamePlayer(targetUid: String, newName: String) {
        val clean = newName.trim().take(24)
        if (clean.length < 2) { toast("En az 2 karakter gir."); return }
        viewModelScope.launch {
            repo.updatePlayerFields(targetUid, mapOf("username" to clean))
                .onSuccess { toast("Hesap adı güncellendi!") }
        }
    }

    fun adminAdjustDiamonds(targetUid: String, op: String, amount: Long) {
        viewModelScope.launch {
            val target = repo.fetchPlayerProfileOnce(targetUid).getOrNull() ?: return@launch
            val updated = when (op) {
                "ADD" -> (target.diamonds + amount).coerceAtMost(100_000_000L)
                "SUB" -> (target.diamonds - amount).coerceAtLeast(0L)
                else -> amount.coerceIn(0L, 100_000_000L)
            }
            repo.updatePlayerFields(targetUid, mapOf("diamonds" to updated))
                .onSuccess { toast("Elmas güncellendi: $updated") }
        }
    }

    fun adminAdjustTrophiesOrLevel(targetUid: String, deltaTrophies: Long, deltaLevel: Long) {
        viewModelScope.launch {
            val target = repo.fetchPlayerProfileOnce(targetUid).getOrNull() ?: return@launch
            val fields = mutableMapOf<String, Any>()
            if (deltaTrophies != 0L) fields["trophies"] = (target.trophies + deltaTrophies).coerceAtLeast(0L)
            if (deltaLevel != 0L) fields["level"] = (target.level + deltaLevel).coerceIn(1L, 999L)
            repo.updatePlayerFields(targetUid, fields).onSuccess { toast("Kupa/Seviye güncellendi!") }
        }
    }

    fun adminGrantOrRemoveItem(targetUid: String, category: String, itemId: String, add: Boolean) {
        viewModelScope.launch {
            val target = repo.fetchPlayerProfileOnce(targetUid).getOrNull() ?: return@launch
            val fields = mutableMapOf<String, Any>()
            when (category) {
                "GOLD" -> fields["gold"] = (target.gold + (itemId.toLongOrNull() ?: 500L) * (if (add) 1 else -1)).coerceAtLeast(0L)
                "GEMS" -> fields["gems"] = (target.gems + (itemId.toLongOrNull() ?: 100L) * (if (add) 1 else -1)).coerceAtLeast(0L)
                "POWER_POINTS" -> fields["powerPoints"] = (target.powerPoints + (itemId.toLongOrNull() ?: 100L) * (if (add) 1 else -1)).coerceAtLeast(0L)
                "BRAWLER" -> {
                    val list = if (add) (target.unlockedBrawlerIds + itemId).distinct() else target.unlockedBrawlerIds.filterNot { it == itemId || it == "shelly" }
                    fields["unlockedBrawlerIds"] = list.ifEmpty { listOf("shelly") }
                    if (add) fields["brawlerLevels"] = target.brawlerLevels + (itemId to 1L)
                }
                "UPGRADE" -> {
                    fields["ownedUpgrades"] = if (add) (target.ownedUpgrades + itemId).distinct() else target.ownedUpgrades.filterNot { it == itemId }
                }
                "COSMETIC" -> {
                    fields["ownedCosmetics"] = if (add) (target.ownedCosmetics + itemId).distinct() else target.ownedCosmetics.filterNot { it == itemId }
                }
            }
            repo.updatePlayerFields(targetUid, fields).onSuccess { toast(if (add) "Öğe eklendi!" else "Öğe silindi!") }
        }
    }

    fun adminIssuePunishment(
        targetUid: String,
        targetName: String,
        type: PunishmentType,
        reason: String,
        permanent: Boolean,
        durationLabel: String,
        durationMs: Long
    ) {
        val me = _state.value.profile ?: return
        viewModelScope.launch {
            repo.issuePunishment(targetUid, targetName, type, reason, permanent, durationLabel, durationMs, me.username)
                .onSuccess { toast("${type.name} cezası uygulandı!") }
                .onFailure { toast(it.localizedMessage ?: "Ceza uygulanamadı") }
        }
    }

    fun adminEditClub(clubId: String, newName: String, newDesc: String, newLeaderUid: String, newLeaderName: String) {
        viewModelScope.launch {
            repo.updateClubAdmin(clubId, newName, newDesc, newLeaderUid, newLeaderName)
                .onSuccess { toast("Kulüp güncellendi!") }
        }
    }

    fun adminToggleMaintenance(active: Boolean, message: String) {
        viewModelScope.launch {
            repo.setMaintenanceMode(active, message)
                .onSuccess { toast(if (active) "Bakım molası AÇILDI!" else "Bakım molası KAPATILDI!") }
        }
    }

    private fun toast(msg: String) {
        _state.update { it.copy(statusBanner = msg) }
    }
}
