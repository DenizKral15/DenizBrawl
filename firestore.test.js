const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const PLAYER_UID = "player_002";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makePlayerPayload(uid, role, now) {
  return {
    userId: uid,
    username: uid === OWNER_UID ? "DenizOwner" : "KayaPro",
    gamerTag: uid === OWNER_UID ? "#DB0001" : "#DB0002",
    email: `${uid}@example.com`,
    avatarId: "avatar_star",
    activeSessionId: "sess_1",
    trophies: 0,
    level: 1,
    xp: 0,
    diamonds: 250,
    gold: 1200,
    gems: 60,
    powerPoints: 250,
    passXp: 0,
    passPremium: false,
    claimedPassTiers: [],
    claimedTrophyMilestones: [],
    selectedBrawlerId: "shelly",
    unlockedBrawlerIds: ["shelly"],
    brawlerLevels: { shelly: 1 },
    ownedCosmetics: ["avatar_star", "pin_smile", "spray_star"],
    equippedSkins: {},
    equippedPin: "pin_smile",
    equippedSpray: "spray_star",
    ownedUpgrades: [],
    equippedGadgets: {},
    equippedStarPowers: {},
    equippedHypercharges: {},
    equippedBuffies: {},
    staffRole: role,
    creatorTier: "NORMAL",
    playerTier: "NORMAL",
    clubId: "",
    teamId: "",
    tutorialCompleted: false,
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write players or global chat", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("players").doc(PLAYER_UID).get());
  await assertFails(unauth.collection("chat_global").get());
  await assertFails(unauth.collection("server_config").doc("status").get());
});

test("First signed-in user claims server_config Owner and creates OWNER profile", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    ownerDb.collection("server_config").doc("status").set({
      ownerUid: OWNER_UID,
      maintenanceActive: false,
      maintenanceMessage: "Bakım yok",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("players").doc(OWNER_UID).set(makePlayerPayload(OWNER_UID, "OWNER", now))
  );
});

test("Regular player cannot escalate staffRole or read another player's private profile", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("server_config").doc("status").set({
      ownerUid: OWNER_UID,
      maintenanceActive: false,
      maintenanceMessage: "Normal",
      updatedAt: now,
    });
    await db.collection("players").doc(OWNER_UID).set(makePlayerPayload(OWNER_UID, "OWNER", now));
  });

  const playerDb = testEnv.authenticatedContext(PLAYER_UID).firestore();
  await assertFails(
    playerDb.collection("players").doc(PLAYER_UID).set(makePlayerPayload(PLAYER_UID, "ADMIN", now))
  );
  await assertSucceeds(
    playerDb.collection("players").doc(PLAYER_UID).set(makePlayerPayload(PLAYER_UID, "NONE", now))
  );
  await assertFails(playerDb.collection("players").doc(OWNER_UID).get());
  await assertFails(
    playerDb.collection("players").doc(PLAYER_UID).update({
      staffRole: "OWNER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Staff can issue punishment; target can read & acknowledge only", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("server_config").doc("status").set({
      ownerUid: OWNER_UID,
      maintenanceActive: false,
      maintenanceMessage: "Normal",
      updatedAt: now,
    });
    await db.collection("players").doc(OWNER_UID).set(makePlayerPayload(OWNER_UID, "OWNER", now));
    await db.collection("players").doc(PLAYER_UID).set(makePlayerPayload(PLAYER_UID, "NONE", now));
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const playerDb = testEnv.authenticatedContext(PLAYER_UID).firestore();

  const pun = {
    targetUid: PLAYER_UID,
    targetUsername: "KayaPro",
    type: "WARN",
    reason: "Hile şüphesi",
    permanent: false,
    durationLabel: "",
    expiresAtEpochMs: 0,
    active: true,
    acknowledged: false,
    issuedByUid: OWNER_UID,
    issuedByName: "DenizOwner",
    createdAt: now,
  };

  await assertFails(playerDb.collection("punishments").doc("pun_bad").set(pun));
  await assertSucceeds(ownerDb.collection("punishments").doc("pun_1").set(pun));

  await assertSucceeds(
    playerDb.collection("punishments").where("targetUid", "==", PLAYER_UID).get()
  );
  await assertSucceeds(
    playerDb.collection("punishments").doc("pun_1").update({ acknowledged: true })
  );
  await assertFails(
    playerDb.collection("punishments").doc("pun_1").update({ active: false })
  );
});

test("Global chat and live match telemetry enforce sender/owner integrity", async () => {
  const now = new Date(Date.now() - 1000);
  const playerDb = testEnv.authenticatedContext(PLAYER_UID).firestore();

  await assertSucceeds(
    playerDb.collection("chat_global").doc("msg_1").set({
      senderUid: PLAYER_UID,
      senderName: "KayaPro",
      senderTag: "#DB0002",
      staffRole: "NONE",
      creatorTier: "NORMAL",
      playerTier: "NORMAL",
      text: "Selam arena!",
      createdAt: now,
    })
  );
  await assertFails(
    playerDb.collection("chat_global").doc("msg_spoof").set({
      senderUid: OWNER_UID,
      senderName: "Spoof",
      text: "Sahte mesaj",
      createdAt: now,
    })
  );
  await assertSucceeds(
    playerDb.collection("live_matches").doc("m_1").set({
      ownerUid: PLAYER_UID,
      ownerName: "KayaPro",
      modeId: "GEM_GRAB",
      modeLabel: "Elmas Kapmaca",
      friendly: false,
      status: "LIVE",
      timeLeftSec: 120,
      blueScore: 4,
      redScore: 2,
      stormRadiusRatio: 1.0,
      entitiesSummary: "0,0.5,0.5,100,S",
      updatedAt: now,
    })
  );
});
