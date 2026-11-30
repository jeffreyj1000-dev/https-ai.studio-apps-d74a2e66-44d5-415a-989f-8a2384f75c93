const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pilot_1";
const BOB_UID = "bob_pilot_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function buildLeaderboardEntry(uid, mode, score, createdAt, updatedAt) {
  return {
    userId: uid,
    pilotName: "ACE VIPER",
    jetId: "EAGLE",
    jetCallsign: "F-15J EAGLE",
    mode,
    score,
    stageReached: mode === "ARCADE" ? 3 : 2,
    endlessWave: mode === "ENDLESS" ? 12 : 1,
    pilotRank: "S",
    maxCombo: 8,
    enemiesDestroyed: 145,
    medalsCollected: 38,
    createdAt,
    updatedAt,
  };
}

function buildRunRecord(uid, mode, score, createdAt) {
  return {
    userId: uid,
    jetId: "EAGLE",
    jetCallsign: "F-15J EAGLE",
    mode,
    score,
    combatScore: 60000,
    medalScore: 15000,
    cancelBonusScore: 4500,
    clearBonusScore: 15000,
    stageReached: 3,
    endlessWave: mode === "ENDLESS" ? 9 : 1,
    pilotRank: "S",
    maxCombo: 7,
    enemiesDestroyed: 120,
    medalsCollected: 30,
    createdAt,
  };
}

function buildTrophyEntry(uid, platinum, gold, silver, bronze, createdAt, updatedAt) {
  const unlockedCount = platinum + gold + silver + bronze;
  const trophyPoints = platinum * 300 + gold * 90 + silver * 30 + bronze * 15;
  const trophyLevel = Math.min(100, Math.max(1, 1 + Math.floor(trophyPoints / 30)));
  return {
    userId: uid,
    pilotName: "ACE VIPER",
    favoriteJetId: "EAGLE",
    favoriteJetCallsign: "F-15J EAGLE",
    trophyLevel,
    trophyPoints,
    unlockedCount,
    platinumCount: platinum,
    goldCount: gold,
    silverCount: silver,
    bronzeCount: bronze,
    createdAt,
    updatedAt,
  };
}

test("Unauthenticated users cannot read or write leaderboards or runs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("arcade_leaderboard").where("score", ">=", 0).where("score", "<=", 999999999).orderBy("score", "desc").limit(50).get()
  );
  await assertFails(
    unauthDb.collection("endless_leaderboard").where("score", ">=", 0).where("score", "<=", 999999999).orderBy("score", "desc").limit(50).get()
  );
  await assertFails(
    unauthDb.collection("arcade_leaderboard").doc(ALICE_UID).set(
      buildLeaderboardEntry(ALICE_UID, "ARCADE", 82000, past, past)
    )
  );
  await assertFails(
    unauthDb.collection("trophy_leaderboard").where("trophyPoints", ">=", 0).where("trophyPoints", "<=", 2985).orderBy("trophyPoints", "desc").limit(50).get()
  );
  await assertFails(
    unauthDb.collection("trophy_leaderboard").doc(ALICE_UID).set(
      buildTrophyEntry(ALICE_UID, 0, 1, 2, 5, past, past)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
});

test("Authenticated pilot can create, update higher score, and query sorted global leaderboards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Alice posts initial Arcade & Endless records
  await assertSucceeds(
    aliceDb.collection("arcade_leaderboard").doc(ALICE_UID).set(
      buildLeaderboardEntry(ALICE_UID, "ARCADE", 75000, created, created)
    )
  );
  await assertSucceeds(
    aliceDb.collection("endless_leaderboard").doc(ALICE_UID).set(
      buildLeaderboardEntry(ALICE_UID, "ENDLESS", 120000, created, created)
    )
  );

  // Bob posts Arcade record
  await assertSucceeds(
    bobDb.collection("arcade_leaderboard").doc(BOB_UID).set(
      buildLeaderboardEntry(BOB_UID, "ARCADE", 92000, created, created)
    )
  );

  // Alice updates her Arcade score to a new higher personal best (preserving createdAt) up to stage 100
  await assertSucceeds(
    aliceDb.collection("arcade_leaderboard").doc(ALICE_UID).update({
      pilotName: "ACE PHOENIX",
      jetId: "OMEGA_PHOENIX",
      jetCallsign: "X-02S PHOENIX",
      score: 105000,
      stageReached: 100,
      endlessWave: 1,
      pilotRank: "S+",
      maxCombo: 10,
      enemiesDestroyed: 180,
      medalsCollected: 55,
      updatedAt: updated,
    })
  );

  // Stage > 100 is rejected
  await assertFails(
    aliceDb.collection("arcade_leaderboard").doc(ALICE_UID).update({
      score: 115000,
      stageReached: 101,
      updatedAt: updated,
    })
  );

  // Decreasing personal best score is rejected
  await assertFails(
    aliceDb.collection("arcade_leaderboard").doc(ALICE_UID).update({
      score: 40000,
      updatedAt: updated,
    })
  );

  // Exact Kotlin repository query succeeds
  await assertSucceeds(
    aliceDb.collection("arcade_leaderboard").where("score", ">=", 0).where("score", "<=", 999999999).orderBy("score", "desc").limit(50).get()
  );
  await assertSucceeds(
    bobDb.collection("endless_leaderboard").where("score", ">=", 0).where("score", "<=", 999999999).orderBy("score", "desc").limit(50).get()
  );

  // Unfiltered list without score >= 0 is rejected (Rule 8 query alignment)
  await assertFails(aliceDb.collection("arcade_leaderboard").get());
});

test("Security bounds reject cross-user tampering, ghost fields, future timestamps, and invalid ranks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 120000);

  await assertSucceeds(
    aliceDb.collection("arcade_leaderboard").doc(ALICE_UID).set(
      buildLeaderboardEntry(ALICE_UID, "ARCADE", 80000, past, past)
    )
  );

  // Cross-user write / update / delete fails
  await assertFails(
    bobDb.collection("arcade_leaderboard").doc(ALICE_UID).update({
      score: 999999,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("arcade_leaderboard").doc(ALICE_UID).delete()
  );

  // Identity spoofing (writing under Bob's doc ID or mismatched userId) fails
  await assertFails(
    aliceDb.collection("arcade_leaderboard").doc(BOB_UID).set(
      buildLeaderboardEntry(ALICE_UID, "ARCADE", 80000, past, past)
    )
  );

  // Ghost field / @DocumentId "id" field fails
  await assertFails(
    aliceDb.collection("endless_leaderboard").doc(ALICE_UID).set({
      ...buildLeaderboardEntry(ALICE_UID, "ENDLESS", 80000, past, past),
      id: ALICE_UID,
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("endless_leaderboard").doc(ALICE_UID).set(
      buildLeaderboardEntry(ALICE_UID, "ENDLESS", 80000, future, future)
    )
  );

  // Invalid rank fails
  await assertFails(
    aliceDb.collection("endless_leaderboard").doc(ALICE_UID).set({
      ...buildLeaderboardEntry(ALICE_UID, "ENDLESS", 80000, past, past),
      pilotRank: "Z+",
    })
  );
});

test("Personal sortie run history is strictly isolated per pilot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_1").set(
      buildRunRecord(ALICE_UID, "ARCADE", 94500, past)
    )
  );

  // Alice can list her own runs ordered by createdAt desc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").orderBy("createdAt", "desc").limit(20).get()
  );

  // Bob cannot read or write Alice's runs
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_2").set(
      buildRunRecord(BOB_UID, "ARCADE", 99999, past)
    )
  );
});

test("Trophy leaderboard validates tier math, prevents tampering/spoofing, and aligns with Kotlin query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Alice creates valid trophy entry (0P, 1G, 2S, 5B = 8 trophies, 225 pts)
  await assertSucceeds(
    aliceDb.collection("trophy_leaderboard").doc(ALICE_UID).set(
      buildTrophyEntry(ALICE_UID, 0, 1, 2, 5, created, created)
    )
  );

  // Alice progresses to (0P, 2G, 4S, 10B = 16 trophies, 450 pts)
  await assertSucceeds(
    aliceDb.collection("trophy_leaderboard").doc(ALICE_UID).update({
      pilotName: "ACE PHOENIX",
      favoriteJetId: "OMEGA_PHOENIX",
      favoriteJetCallsign: "X-02S PHOENIX",
      trophyLevel: 16,
      trophyPoints: 450,
      unlockedCount: 16,
      platinumCount: 0,
      goldCount: 2,
      silverCount: 4,
      bronzeCount: 10,
      updatedAt: updated,
    })
  );

  // Decreasing trophy points is rejected
  await assertFails(
    aliceDb.collection("trophy_leaderboard").doc(ALICE_UID).update({
      trophyLevel: 4,
      trophyPoints: 90,
      unlockedCount: 6,
      platinumCount: 0,
      goldCount: 0,
      silverCount: 0,
      bronzeCount: 6,
      updatedAt: updated,
    })
  );

  // Tampered point math (claiming 2985 pts with only 6 bronze trophies) is rejected
  await assertFails(
    bobDb.collection("trophy_leaderboard").doc(BOB_UID).set({
      ...buildTrophyEntry(BOB_UID, 0, 0, 0, 6, created, created),
      trophyPoints: 2985,
    })
  );

  // Tampered unlockedCount (> sum of tiers) is rejected
  await assertFails(
    bobDb.collection("trophy_leaderboard").doc(BOB_UID).set({
      ...buildTrophyEntry(BOB_UID, 0, 0, 0, 6, created, created),
      unlockedCount: 50,
    })
  );

  // Ghost @DocumentId "id" field fails
  await assertFails(
    bobDb.collection("trophy_leaderboard").doc(BOB_UID).set({
      ...buildTrophyEntry(BOB_UID, 0, 0, 0, 6, created, created),
      id: BOB_UID,
    })
  );

  // Cross-user spoof / overwrite fails
  await assertFails(
    bobDb.collection("trophy_leaderboard").doc(ALICE_UID).update({
      trophyPoints: 600,
      updatedAt: updated,
    })
  );

  // Exact Kotlin query succeeds
  await assertSucceeds(
    bobDb.collection("trophy_leaderboard")
      .where("trophyPoints", ">=", 0)
      .where("trophyPoints", "<=", 2985)
      .orderBy("trophyPoints", "desc")
      .limit(50)
      .get()
  );

  // Unfiltered list fails
  await assertFails(bobDb.collection("trophy_leaderboard").get());
});
