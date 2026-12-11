const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserSave(uid, now) {
  return {
    userId: uid,
    displayName: "Lukrowy Pączek",
    coins: 120,
    bestEndlessScore: 1850,
    bestEndlessDistance: 95,
    totalCoinsCollected: 250,
    highestUnlockedLevel: 2,
    unlockedSkins: ["strawberry", "chocolate"],
    equippedSkinId: "chocolate",
    jumpLevel: 1,
    doubleJumpLevel: 1,
    magnetLevel: 0,
    heartLevel: 1,
    coinMultiplierLevel: 0,
    soundEnabled: true,
    leftHandedControls: false,
    tapToJump: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validLeaderboardEntry(uid, now) {
  return {
    userId: uid,
    displayName: "Lukrowy Pączek",
    skinId: "chocolate",
    bestScore: 1850,
    bestDistance: 95,
    totalStars: 5,
    totalCoins: 250,
    visibility: "public",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write saves, records, or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserSave(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardEntry(ALICE_UID, now))
  );
});

test("Authenticated owner can create and partially update own save and level records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserSave(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      leftHandedControls: true,
      tapToJump: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("levelRecords")
      .doc("1")
      .set({
        userId: ALICE_UID,
        levelId: 1,
        completed: true,
        stars: 3,
        bestScore: 1400,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelRecords").get()
  );

  // Reject immutable createdAt modification or ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );
  // Reject future timestamp skew
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user reads and writes on private user saves are denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validUserSave(BOB_UID, now))
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ coins: 99999, updatedAt: now })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("levelRecords").get());
});

test("Leaderboard allows filtered public list, owner writes, and blocks cross-user tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardEntry(ALICE_UID, now))
  );
  await assertSucceeds(
    bobDb.collection("leaderboard").doc(BOB_UID).set(validLeaderboardEntry(BOB_UID, now))
  );

  // Filtered query matching allow list rule succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").where("visibility", "==", "public").get()
  );

  // Unfiltered query fails
  await assertFails(aliceDb.collection("leaderboard").get());

  // Cross-user write or score spoofing fails
  await assertFails(
    aliceDb.collection("leaderboard").doc(BOB_UID).update({
      bestScore: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      bestScore: -50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
