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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function makeTournamentPayload(creatorId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    creatorId,
    visibility: "PUBLIC",
    title: "बरमूडा Solo क्लैश #1",
    mode: "SOLO",
    mapName: "Bermuda",
    entryFee: 10,
    perKillReward: 5,
    booyahPrize: 50,
    prizePool: 290,
    maxSlots: 48,
    filledSlots: 12,
    status: "OPEN",
    matchTimeLabel: "आज • रात 8:00 बजे",
    matchStartTimeMs: Date.now() + 30 * 60 * 1000,
    roomReleased: false,
    roomAutoRelease: true,
    roomId: "78451236",
    roomPassword: "4421",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makeProfilePayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    displayName: "Devendra",
    email: "player@example.com",
    freeFireIgn: "OP_DEV_FF",
    freeFireUid: "1234567890",
    walletBalance: 100,
    totalKills: 0,
    totalEarnings: 0,
    matchesPlayed: 0,
    booyahCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makeKillProofPayload(userId, hostId, tournamentId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    hostId,
    tournamentId,
    tournamentTitle: "बरमूडा Solo क्लैश #1",
    mode: "SOLO",
    slotNumber: 13,
    playerIgn: "BOB_PRO",
    playerUid: "1122334455",
    claimedKills: 6,
    booyahClaimed: true,
    perKillReward: 5,
    booyahPrize: 50,
    screenshotBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=",
    playerNote: "Match ended with 6 kills",
    status: "PENDING",
    reviewerNote: "",
    verifiedKills: 0,
    verifiedReward: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("tournaments").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("kill_proofs").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    unauthDb
      .collection("tournaments")
      .doc("t_unauth")
      .set(makeTournamentPayload(ALICE_UID))
  );
});

test("User profile isolation and strict schema enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeProfilePayload(ALICE_UID))
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(makeProfilePayload(BOB_UID, { walletBalance: 5000 }))
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(makeProfilePayload(BOB_UID, { isAdmin: true }))
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      freeFireIgn: "HACKED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeFireIgn: "KING_DEV_99",
      freeFireUid: "9876543210",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Tournaments: scheduling, T-15m auto-release toggle, manual release, and guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("tournaments")
      .doc("t_solo_1")
      .set(makeTournamentPayload(ALICE_UID))
  );

  // Reject unfiltered list query
  await assertFails(bobDb.collection("tournaments").get());
  await assertSucceeds(
    bobDb.collection("tournaments").where("visibility", "==", "PUBLIC").get()
  );

  // Non-creator cannot toggle roomReleased
  await assertFails(
    bobDb.collection("tournaments").doc("t_solo_1").update({
      roomReleased: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Player can increment filledSlots by +1
  await assertSucceeds(
    bobDb.collection("tournaments").doc("t_solo_1").update({
      filledSlots: 13,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Host can manually release room, edit schedule, and toggle auto-release
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("t_solo_1").update({
      roomId: "99887766",
      roomPassword: "1234",
      roomReleased: true,
      roomAutoRelease: false,
      matchStartTimeMs: Date.now() + 10 * 60 * 1000,
      matchTimeLabel: "10 मिनट बाद • कस्टम रूम",
      status: "LIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Roster subcollection: public lobby list and owner-only slot creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("tournaments")
      .doc("t_squad_1")
      .set(makeTournamentPayload(ALICE_UID, { mode: "SQUAD", maxSlots: 12 }))
  );

  const rosterRef = bobDb
    .collection("tournaments")
    .doc("t_squad_1")
    .collection("roster");

  // Bob can create his own roster slot
  await assertSucceeds(
    rosterRef.doc(BOB_UID).set({
      userId: BOB_UID,
      tournamentId: "t_squad_1",
      visibility: "PUBLIC",
      mode: "SQUAD",
      slotNumber: 1,
      playerIgn: "BOB_LEADER",
      playerUid: "1122334455",
      teammates: ["MATE_1", "MATE_2"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot spoof Alice's roster slot
  await assertFails(
    rosterRef.doc(ALICE_UID).set({
      userId: ALICE_UID,
      tournamentId: "t_squad_1",
      visibility: "PUBLIC",
      mode: "SQUAD",
      slotNumber: 2,
      playerIgn: "SPOOFED",
      playerUid: "9999999999",
      teammates: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Host can read aligned public roster query
  await assertSucceeds(
    aliceDb
      .collection("tournaments")
      .doc("t_squad_1")
      .collection("roster")
      .where("visibility", "==", "PUBLIC")
      .get()
  );

  // Unfiltered roster query denied
  await assertFails(
    aliceDb.collection("tournaments").doc("t_squad_1").collection("roster").get()
  );
});

test("Kill proofs: submission, wrong-host block, self-approval block, host approval & lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("tournaments")
      .doc("t_solo_proof")
      .set(makeTournamentPayload(ALICE_UID))
  );

  // Bob cannot spoof wrong hostId
  await assertFails(
    bobDb
      .collection("kill_proofs")
      .doc("proof_bad_host")
      .set(makeKillProofPayload(BOB_UID, CHARLIE_UID, "t_solo_proof"))
  );

  // Bob submits valid PENDING kill proof
  await assertSucceeds(
    bobDb
      .collection("kill_proofs")
      .doc("proof_bob_1")
      .set(makeKillProofPayload(BOB_UID, ALICE_UID, "t_solo_proof"))
  );

  // Bob cannot self-approve
  await assertFails(
    bobDb.collection("kill_proofs").doc("proof_bob_1").update({
      status: "APPROVED",
      verifiedKills: 6,
      verifiedReward: 80,
      reviewerNote: "Self approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie (not host, not owner) cannot read or review Bob's proof
  await assertFails(charlieDb.collection("kill_proofs").doc("proof_bob_1").get());
  await assertFails(
    charlieDb.collection("kill_proofs").doc("proof_bob_1").update({
      status: "REJECTED",
      reviewerNote: "Fake host",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice (host) rejects proof first so Bob can resubmit
  await assertSucceeds(
    aliceDb.collection("kill_proofs").doc("proof_bob_1").update({
      status: "REJECTED",
      reviewerNote: "Screenshot blurry, re-upload clearly",
      verifiedKills: 0,
      verifiedReward: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob resubmits proof cleanly as PENDING
  await assertSucceeds(
    bobDb.collection("kill_proofs").doc("proof_bob_1").update({
      claimedKills: 5,
      booyahClaimed: true,
      playerNote: "Uploaded clearer screenshot",
      status: "PENDING",
      reviewerNote: "",
      verifiedKills: 0,
      verifiedReward: 0,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Alice (host) approves proof
  await assertSucceeds(
    aliceDb.collection("kill_proofs").doc("proof_bob_1").update({
      status: "APPROVED",
      reviewerNote: "Verified 5 kills + Booyah",
      verifiedKills: 5,
      verifiedReward: 75,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Terminal state lock: APPROVED proof cannot be modified or deleted
  await assertFails(
    bobDb.collection("kill_proofs").doc("proof_bob_1").update({
      claimedKills: 20,
      updatedAt: new Date(Date.now() - 700),
    })
  );
  await assertFails(
    aliceDb.collection("kill_proofs").doc("proof_bob_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 700),
    })
  );
  await assertFails(bobDb.collection("kill_proofs").doc("proof_bob_1").delete());

  // Aligned queries for player & host succeed
  await assertSucceeds(
    bobDb.collection("kill_proofs").where("userId", "==", BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("kill_proofs").where("hostId", "==", ALICE_UID).get()
  );
});

test("Leaderboard: owner writes, public signed-in filtered query succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      visibility: "PUBLIC",
      displayName: "Devendra",
      freeFireIgn: "OP_DEV_FF",
      kills: 8,
      booyahCount: 1,
      earnings: 90,
      matchesPlayed: 3,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      kills: 999,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(bobDb.collection("leaderboard").get());
});
