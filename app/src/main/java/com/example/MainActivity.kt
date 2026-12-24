package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performGoogleSignOut
import com.example.data.ConnectivityMonitor
import com.example.data.GameRepository
import com.example.game.ArenaScreen
import com.example.model.CreatorTier
import com.example.model.FriendlyModifiers
import com.example.model.GameModeId
import com.example.model.PlayerProfile
import com.example.model.PlayerTier
import com.example.model.StaffRole
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrawlersScreen
import com.example.ui.screens.GateBlocker
import com.example.ui.screens.LoadingGateScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.PassAndRoadScreen
import com.example.ui.screens.PunishmentPopupDialog
import com.example.ui.screens.SessionConflictDialog
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.SocialScreen
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.DenizBrawlTheme
import com.example.ui.theme.DiagonalArenaBackground
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.GemMagenta
import com.example.ui.theme.PowerPink
import com.example.ui.theme.ResourceChip
import com.example.viewmodel.DenizBrawlViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DenizBrawlTheme {
                DenizBrawlRoot()
            }
        }
    }
}

private enum class AppTab(val label: String) {
    LOBBY("Lobi"),
    BRAWLERS("Savaşçı"),
    PASS("Ödül"),
    SOCIAL("Sosyal"),
    ADMIN("Yetkili")
}

@Composable
private fun DenizBrawlRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val connectivity = remember(context) { ConnectivityMonitor(context) }
    val isOnline by connectivity.isOnline.collectAsStateWithLifecycle(initialValue = connectivity.isCurrentlyConnected())

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestProfile by remember { mutableStateOf<PlayerProfile?>(null) }
    var pendingUsername by remember { mutableStateOf("Savaşçı") }
    var authError by remember { mutableStateOf<String?>(null) }
    var showUpgradeAuthScreen by remember { mutableStateOf(false) }
    var guestSplashDone by remember { mutableStateOf(false) }
    var offlineBypassedToGuest by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            currentUser = user
            if (user != null) {
                // Wipe guest progress completely when upgrading to DenizBrawl ID
                guestProfile = null
                showUpgradeAuthScreen = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Short custom startup splash before auth screen
    var coldStartProgress by remember { mutableStateOf(0.25f) }
    LaunchedEffect(Unit) {
        while (coldStartProgress < 1f) {
            delay(180L)
            coldStartProgress = (coldStartProgress + 0.25f).coerceAtMost(1f)
        }
        guestSplashDone = true
    }

    when {
        !guestSplashDone -> {
            LoadingGateScreen(
                progress = coldStartProgress,
                statusText = "DenizBrawl başlatılıyor",
                blocker = GateBlocker.NONE,
                maintenanceMessage = "",
                activeBan = null,
                canBypassMaintenance = false,
                onRetry = {},
                onPlayOfflineGuest = {},
                onBypassMaintenance = {},
                onSignOut = {}
            )
        }

        !isOnline && guestProfile == null && !offlineBypassedToGuest -> {
            LoadingGateScreen(
                progress = 0.4f,
                statusText = "Bağlantı bekleniyor",
                blocker = GateBlocker.OFFLINE,
                maintenanceMessage = "",
                activeBan = null,
                canBypassMaintenance = false,
                onRetry = { /* ConnectivityMonitor updates reactively */ },
                onPlayOfflineGuest = {
                    offlineBypassedToGuest = true
                    guestProfile = PlayerProfile(
                        userId = "guest_local",
                        username = "Misafir",
                        gamerTag = "#MISAFIR",
                        diamonds = 150L,
                        gold = 800L,
                        gems = 40L,
                        powerPoints = 150L
                    )
                },
                onBypassMaintenance = {},
                onSignOut = {}
            )
        }

        currentUser == null && (guestProfile == null || showUpgradeAuthScreen) -> {
            AuthScreen(
                isGuestActive = guestProfile != null,
                errorMessage = authError,
                onAuthSuccess = { desiredName, wipedGuest ->
                    pendingUsername = desiredName
                    if (wipedGuest) guestProfile = null
                    showUpgradeAuthScreen = false
                    authError = null
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = { desiredName ->
                    guestProfile = PlayerProfile(
                        userId = "guest_local",
                        username = desiredName.ifBlank { "Misafir" },
                        gamerTag = "#MISAFIR",
                        diamonds = 150L,
                        gold = 800L,
                        gems = 40L,
                        powerPoints = 150L
                    )
                    showUpgradeAuthScreen = false
                }
            )
        }

        currentUser == null && guestProfile != null -> {
            GuestShell(
                initialProfile = guestProfile!!,
                onUpdateGuest = { guestProfile = it },
                onUpgradeToGoogle = { showUpgradeAuthScreen = true }
            )
        }

        else -> {
            val user = currentUser!!
            val uid = user.uid
            key(uid) {
                val repo = remember(context) { GameRepository(context) }
                val vm: DenizBrawlViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            DenizBrawlViewModel(
                                uid = uid,
                                email = user.email ?: "",
                                initialUsername = pendingUsername.ifBlank { user.displayName ?: "Savaşçı" },
                                repo = repo
                            )
                        }
                    }
                )
                CloudAuthenticatedShell(
                    isOnline = isOnline,
                    vm = vm,
                    onSignOut = {
                        performGoogleSignOut(credentialManager, scope) {
                            currentUser = null
                            guestProfile = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CloudAuthenticatedShell(
    isOnline: Boolean,
    vm: DenizBrawlViewModel,
    onSignOut: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val profile = state.profile

    var currentTab by remember { mutableStateOf(AppTab.LOBBY) }
    var selectedMode by remember { mutableStateOf(GameModeId.GEM_GRAB) }
    var friendlyMode by remember { mutableStateOf(false) }
    var modifiers by remember { mutableStateOf(FriendlyModifiers()) }
    var inArena by remember { mutableStateOf(false) }
    var tutorialMatch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val staffRole = StaffRole.safeParse(profile?.staffRole)
    val canAccessStaff = staffRole.hasPanelAccess || state.isServerOwner

    val blocker = when {
        !isOnline -> GateBlocker.OFFLINE
        state.activeBan != null -> GateBlocker.BANNED
        state.serverConfig?.maintenanceActive == true && !state.maintenanceBypassed -> GateBlocker.MAINTENANCE
        else -> GateBlocker.NONE
    }

    if (!state.initialized || profile == null || blocker != GateBlocker.NONE) {
        LoadingGateScreen(
            progress = state.loadingProgress,
            statusText = state.loadingText,
            blocker = blocker,
            maintenanceMessage = state.serverConfig?.maintenanceMessage ?: "Sunucularımız bakım molasındadır.",
            activeBan = state.activeBan,
            canBypassMaintenance = canAccessStaff,
            onRetry = { vm.bootstrap() },
            onPlayOfflineGuest = { /* handled on root */ },
            onBypassMaintenance = { vm.bypassMaintenance() },
            onSignOut = onSignOut
        )
        return
    }

    if (inArena) {
        ArenaScreen(
            player = profile,
            mode = if (tutorialMatch) GameModeId.GEM_GRAB else selectedMode,
            friendly = friendlyMode && !tutorialMatch,
            modifiers = modifiers,
            isTutorial = tutorialMatch,
            onLiveTelemetry = { timeLeft, blue, red, storm, summary, status ->
                if (!tutorialMatch) vm.pushTelemetry(selectedMode, friendlyMode, timeLeft, blue, red, storm, summary, status)
            },
            onMatchFinished = { res ->
                vm.applyMatchResult(res, tutorialMatch)
                inArena = false
                tutorialMatch = false
            },
            onExit = {
                inArena = false
                tutorialMatch = false
            }
        )
        return
    }

    val navTabs = remember(canAccessStaff) {
        if (canAccessStaff) AppTab.entries else AppTab.entries.filterNot { it == AppTab.ADMIN }
    }
    if (currentTab == AppTab.ADMIN && !canAccessStaff) currentTab = AppTab.LOBBY

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        containerColor = Color.Transparent,
        topBar = {
            ResourceTopBar(profile = profile)
        },
        bottomBar = {
            NavigationBar(
                containerColor = ArenaNavyDark,
                windowInsets = WindowInsets.navigationBars
            ) {
                navTabs.forEach { tab ->
                    val icon = when (tab) {
                        AppTab.LOBBY -> Icons.Default.Home
                        AppTab.BRAWLERS -> Icons.Default.Star
                        AppTab.PASS -> Icons.Default.CardGiftcard
                        AppTab.SOCIAL -> Icons.Default.Groups
                        AppTab.ADMIN -> Icons.Default.AdminPanelSettings
                    }
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ArenaInk,
                            selectedTextColor = BrawlGold,
                            indicatorColor = BrawlGold,
                            unselectedIconColor = Color(0xFFB5C7EE),
                            unselectedTextColor = Color(0xFFB5C7EE)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        DiagonalArenaBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.LOBBY -> LobbyScreen(
                    player = profile,
                    isGuest = false,
                    selectedMode = selectedMode,
                    friendlyMode = friendlyMode,
                    modifiers = modifiers,
                    onSelectMode = { selectedMode = it },
                    onToggleFriendly = { friendlyMode = it },
                    onUpdateModifiers = { modifiers = it },
                    onPlayClick = { tutorialMatch = false; inArena = true },
                    onTutorialClick = { tutorialMatch = true; inArena = true },
                    onOpenSettings = { showSettings = true },
                    onOpenBrawlers = { currentTab = AppTab.BRAWLERS },
                    onOpenSocial = { currentTab = AppTab.SOCIAL }
                )
                AppTab.BRAWLERS -> BrawlersScreen(
                    player = profile,
                    onSelectBrawler = { vm.selectBrawler(it) },
                    onUnlockBrawler = { vm.unlockBrawler(it) },
                    onUpgradeBrawlerLevel = { vm.upgradeBrawlerLevel(it) },
                    onBuyOrEquipUpgrade = { vm.buyOrEquipUpgrade(it) },
                    onBuyOrEquipCosmetic = { vm.buyOrEquipCosmetic(it) }
                )
                AppTab.PASS -> PassAndRoadScreen(
                    player = profile,
                    onClaimTrophyMilestone = { vm.claimReward(it, isPass = false) },
                    onClaimPassTier = { vm.claimReward(it, isPass = true) },
                    onBuyPremiumPass = { vm.buyPremiumPass() },
                    onShopPurchase = { _, label, cost, gold, gems, pp ->
                        vm.purchaseShopPack(label, cost, gold, gems, pp)
                    }
                )
                AppTab.SOCIAL -> SocialScreen(
                    player = profile,
                    isGuest = false,
                    activeMute = state.activeMute,
                    publicProfiles = state.publicProfiles,
                    friends = state.friends,
                    clubs = state.clubs,
                    currentTeam = state.currentTeam,
                    globalMessages = state.globalMessages,
                    clubMessages = state.clubMessages,
                    teamMessages = state.teamMessages,
                    onAddFriend = { vm.addFriend(it) },
                    onAcceptFriend = { vm.acceptFriend(it) },
                    onRemoveFriend = { vm.removeFriend(it) },
                    onCreateClub = { name, desc -> vm.createClub(name, desc) },
                    onJoinClub = { vm.joinClub(it) },
                    onLeaveClub = { vm.leaveClub(it) },
                    onCreateTeam = { vm.createTeam(selectedMode, friendlyMode) },
                    onJoinTeamByCode = { vm.joinTeamByCode(it) },
                    onLeaveTeam = { vm.leaveTeam(it) },
                    onSendChat = { ch, text -> vm.sendChat(ch, text) },
                    onUpgradeGuestClick = {}
                )
                AppTab.ADMIN -> AdminPanelScreen(
                    me = profile,
                    serverConfig = state.serverConfig,
                    publicProfiles = state.publicProfiles,
                    clubs = state.clubs,
                    liveMatches = state.liveMatches,
                    onRenamePlayer = { target, name -> vm.adminRenamePlayer(target, name) },
                    onAdjustDiamonds = { target, op, amt -> vm.adminAdjustDiamonds(target, op, amt) },
                    onAdjustTrophiesOrLevel = { target, dt, dl -> vm.adminAdjustTrophiesOrLevel(target, dt, dl) },
                    onGrantOrRemoveItem = { target, cat, item, add -> vm.adminGrantOrRemoveItem(target, cat, item, add) },
                    onSetRoles = { target, s, c, p -> vm.updateRoles(target, s, c, p) },
                    onIssuePunishment = { uid, name, type, reason, perm, label, ms ->
                        vm.adminIssuePunishment(uid, name, type, reason, perm, label, ms)
                    },
                    onEditClub = { id, name, desc, leaderUid, leaderName ->
                        vm.adminEditClub(id, name, desc, leaderUid, leaderName)
                    },
                    onToggleMaintenance = { active, msg -> vm.adminToggleMaintenance(active, msg) },
                    onSimulateSessionConflict = { vm.simulateAnotherDeviceLogin() }
                )
            }

            // Toast / status banner
            AnimatedVisibility(
                visible = state.statusBanner != null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
            ) {
                Snackbar(
                    containerColor = ArenaNavyDark,
                    contentColor = Color.White,
                    action = {
                        TextButton(onClick = { vm.clearBanner() }) {
                            Text("TAMAM", color = BrawlGold)
                        }
                    }
                ) {
                    Text(state.statusBanner ?: "")
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            player = profile,
            isGuest = false,
            onChangeMyRoles = { s, c, p -> vm.updateRoles(profile.userId, s, c, p) },
            onReplayTutorial = { tutorialMatch = true; inArena = true },
            onUpgradeGuestToGoogle = {},
            onTestSessionConflict = { vm.simulateAnotherDeviceLogin() },
            onSignOut = onSignOut,
            onDismiss = { showSettings = false }
        )
    }

    // Account Sharing Kick Popup
    if (state.sessionConflict) {
        SessionConflictDialog(
            onReconnect = { vm.reconnectSession() },
            onSignOut = onSignOut
        )
    }

    // Real-time Mute & Warn Popups
    val unackedMute = state.unackedMute
    val unackedWarn = state.unackedWarn
    when {
        unackedMute != null -> PunishmentPopupDialog(
            punishment = unackedMute,
            dismissible = false,
            buttonText = "ANLADIM",
            onConfirm = { vm.acknowledgePunishment(unackedMute.id) }
        )
        unackedWarn != null -> PunishmentPopupDialog(
            punishment = unackedWarn,
            dismissible = false,
            buttonText = "ANLADIM",
            onConfirm = { vm.acknowledgePunishment(unackedWarn.id) }
        )
    }
}

@Composable
private fun GuestShell(
    initialProfile: PlayerProfile,
    onUpdateGuest: (PlayerProfile) -> Unit,
    onUpgradeToGoogle: () -> Unit
) {
    var currentTab by remember { mutableStateOf(AppTab.LOBBY) }
    var selectedMode by remember { mutableStateOf(GameModeId.SHOWDOWN_SOLO) }
    var friendlyMode by remember { mutableStateOf(false) }
    var modifiers by remember { mutableStateOf(FriendlyModifiers()) }
    var inArena by remember { mutableStateOf(false) }
    var tutorialMatch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    if (inArena) {
        ArenaScreen(
            player = initialProfile,
            mode = if (tutorialMatch) GameModeId.GEM_GRAB else selectedMode,
            friendly = friendlyMode && !tutorialMatch,
            modifiers = modifiers,
            isTutorial = tutorialMatch,
            onLiveTelemetry = { _, _, _, _, _, _ -> },
            onMatchFinished = { res ->
                onUpdateGuest(
                    initialProfile.copy(
                        trophies = (initialProfile.trophies + res.trophyDelta).coerceAtLeast(0L),
                        gold = initialProfile.gold + res.goldEarned,
                        gems = initialProfile.gems + res.gemsEarned,
                        powerPoints = initialProfile.powerPoints + res.powerPointsEarned,
                        passXp = initialProfile.passXp + res.passXpEarned
                    )
                )
                inArena = false
                tutorialMatch = false
            },
            onExit = { inArena = false; tutorialMatch = false }
        )
        return
    }

    val guestTabs = listOf(AppTab.LOBBY, AppTab.BRAWLERS, AppTab.PASS, AppTab.SOCIAL)
    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        containerColor = Color.Transparent,
        topBar = { ResourceTopBar(profile = initialProfile) },
        bottomBar = {
            NavigationBar(containerColor = ArenaNavyDark, windowInsets = WindowInsets.navigationBars) {
                guestTabs.forEach { tab ->
                    val icon = when (tab) {
                        AppTab.LOBBY -> Icons.Default.Home
                        AppTab.BRAWLERS -> Icons.Default.Star
                        AppTab.PASS -> Icons.Default.CardGiftcard
                        else -> Icons.Default.Groups
                    }
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ArenaInk,
                            selectedTextColor = BrawlGold,
                            indicatorColor = BrawlGold,
                            unselectedIconColor = Color(0xFFB5C7EE),
                            unselectedTextColor = Color(0xFFB5C7EE)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        DiagonalArenaBackground(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentTab) {
                AppTab.LOBBY -> LobbyScreen(
                    player = initialProfile,
                    isGuest = true,
                    selectedMode = selectedMode,
                    friendlyMode = friendlyMode,
                    modifiers = modifiers,
                    onSelectMode = { selectedMode = it },
                    onToggleFriendly = { friendlyMode = it },
                    onUpdateModifiers = { modifiers = it },
                    onPlayClick = { tutorialMatch = false; inArena = true },
                    onTutorialClick = { tutorialMatch = true; inArena = true },
                    onOpenSettings = { showSettings = true },
                    onOpenBrawlers = { currentTab = AppTab.BRAWLERS },
                    onOpenSocial = { currentTab = AppTab.SOCIAL }
                )
                AppTab.BRAWLERS -> BrawlersScreen(
                    player = initialProfile,
                    onSelectBrawler = { onUpdateGuest(initialProfile.copy(selectedBrawlerId = it)) },
                    onUnlockBrawler = { b ->
                        if (initialProfile.diamonds >= b.unlockDiamonds) {
                            onUpdateGuest(
                                initialProfile.copy(
                                    diamonds = initialProfile.diamonds - b.unlockDiamonds,
                                    unlockedBrawlerIds = (initialProfile.unlockedBrawlerIds + b.id).distinct(),
                                    brawlerLevels = initialProfile.brawlerLevels + (b.id to 1L)
                                )
                            )
                        }
                    },
                    onUpgradeBrawlerLevel = { b ->
                        val lvl = initialProfile.brawlerLevel(b.id)
                        val gCost = (lvl * 120).toLong()
                        val ppCost = (lvl * 30).toLong()
                        if (lvl < 11 && initialProfile.gold >= gCost && initialProfile.powerPoints >= ppCost) {
                            onUpdateGuest(
                                initialProfile.copy(
                                    gold = initialProfile.gold - gCost,
                                    powerPoints = initialProfile.powerPoints - ppCost,
                                    brawlerLevels = initialProfile.brawlerLevels + (b.id to (lvl + 1).toLong())
                                )
                            )
                        }
                    },
                    onBuyOrEquipUpgrade = { up ->
                        val owned = initialProfile.ownedUpgrades.contains(up.id)
                        if (owned || initialProfile.gold >= up.goldCost) {
                            onUpdateGuest(
                                initialProfile.copy(
                                    gold = if (owned) initialProfile.gold else initialProfile.gold - up.goldCost,
                                    ownedUpgrades = (initialProfile.ownedUpgrades + up.id).distinct()
                                )
                            )
                        }
                    },
                    onBuyOrEquipCosmetic = { cos ->
                        val owned = initialProfile.ownedCosmetics.contains(cos.id)
                        if (owned || initialProfile.diamonds >= cos.diamondCost) {
                            onUpdateGuest(
                                initialProfile.copy(
                                    diamonds = if (owned) initialProfile.diamonds else initialProfile.diamonds - cos.diamondCost,
                                    ownedCosmetics = (initialProfile.ownedCosmetics + cos.id).distinct(),
                                    equippedPin = if (cos.kind == "PIN") cos.id else initialProfile.equippedPin,
                                    equippedSpray = if (cos.kind == "SPRAY") cos.id else initialProfile.equippedSpray,
                                    avatarId = if (cos.kind == "AVATAR") cos.id else initialProfile.avatarId,
                                    equippedSkins = if (cos.kind == "SKIN") initialProfile.equippedSkins + (cos.brawlerId to cos.id) else initialProfile.equippedSkins
                                )
                            )
                        }
                    }
                )
                AppTab.PASS -> PassAndRoadScreen(
                    player = initialProfile,
                    onClaimTrophyMilestone = { t ->
                        onUpdateGuest(initialProfile.copy(claimedTrophyMilestones = initialProfile.claimedTrophyMilestones + "road_${t.tier}", gold = initialProfile.gold + if (t.rewardKind == "GOLD") t.amount else 0L))
                    },
                    onClaimPassTier = { t ->
                        onUpdateGuest(initialProfile.copy(claimedPassTiers = initialProfile.claimedPassTiers + "pass_${t.tier}", gold = initialProfile.gold + if (t.rewardKind == "GOLD") t.amount else 0L))
                    },
                    onBuyPremiumPass = {
                        if (initialProfile.diamonds >= 99L) onUpdateGuest(initialProfile.copy(diamonds = initialProfile.diamonds - 99L, passPremium = true))
                    },
                    onShopPurchase = { _, _, cost, g, gm, pp ->
                        if (initialProfile.diamonds >= cost) onUpdateGuest(initialProfile.copy(diamonds = initialProfile.diamonds - cost, gold = initialProfile.gold + g, gems = initialProfile.gems + gm, powerPoints = initialProfile.powerPoints + pp))
                    }
                )
                else -> SocialScreen(
                    player = initialProfile,
                    isGuest = true,
                    activeMute = null,
                    publicProfiles = emptyList(),
                    friends = emptyList(),
                    clubs = emptyList(),
                    currentTeam = null,
                    globalMessages = emptyList(),
                    clubMessages = emptyList(),
                    teamMessages = emptyList(),
                    onAddFriend = {},
                    onAcceptFriend = {},
                    onRemoveFriend = {},
                    onCreateClub = { _, _ -> },
                    onJoinClub = {},
                    onLeaveClub = {},
                    onCreateTeam = {},
                    onJoinTeamByCode = {},
                    onLeaveTeam = {},
                    onSendChat = { _, _ -> },
                    onUpgradeGuestClick = onUpgradeToGoogle
                )
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            player = initialProfile,
            isGuest = true,
            onChangeMyRoles = { s, c, p ->
                onUpdateGuest(initialProfile.copy(staffRole = s.name, creatorTier = c.name, playerTier = p.name))
            },
            onReplayTutorial = { tutorialMatch = true; inArena = true },
            onUpgradeGuestToGoogle = onUpgradeToGoogle,
            onTestSessionConflict = {},
            onSignOut = {},
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun ResourceTopBar(profile: PlayerProfile) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ArenaNavyDark)
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "DENİZBRAWL",
            color = BrawlGold,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        ResourceChip(icon = Icons.Default.Diamond, iconTint = DiamondBlue, amount = profile.diamonds)
        ResourceChip(icon = Icons.Default.MonetizationOn, iconTint = BrawlGold, amount = profile.gold)
        ResourceChip(icon = Icons.Default.Star, iconTint = GemMagenta, amount = profile.gems)
        ResourceChip(icon = Icons.Default.FlashOn, iconTint = PowerPink, amount = profile.powerPoints)
    }
}
