const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_neon_123";
const BOB_UID = "bob_circuit_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, offsetMs = 1000) {
  const ts = new Date(Date.now() - offsetMs);
  return {
    userId: uid,
    displayName: "วิศวกรนีออน",
    avatarId: 2,
    totalScore: 250,
    highestLevel: 3,
    circuitsSolved: 2,
    rankTitle: "ช่างเทคนิคสายฟ้า",
    relaxLevel: 3,
    challengeLevel: 1,
    timeAttackBestScore: 0,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user: cannot read, list, or write users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").orderBy("totalScore", "desc").limit(20).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
});

test("Authenticated owner: valid create, profile update, and stats update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(docRef.set(validProfilePayload(ALICE_UID, 10000)));

  // Action: Update display name and avatar
  await assertSucceeds(
    docRef.update({
      displayName: "เจ้าแห่งวงจร",
      avatarId: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: Save level progress stats
  await assertSucceeds(
    docRef.update({
      totalScore: 600,
      highestLevel: 5,
      circuitsSolved: 5,
      rankTitle: "วิศวกรไซเบอร์",
      relaxLevel: 5,
      challengeLevel: 2,
      timeAttackBestScore: 420,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects spoofing, ghost fields, @DocumentId id field, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject creating profile for another UID
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID))
  );

  // Reject mismatched userId field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(BOB_UID))
  );

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      ...validProfilePayload(ALICE_UID),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Create valid doc, then test invalid updates
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, 10000)));

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: 700,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject negative score
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: -10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user write isolation and Top-20 leaderboard query alignment", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, 10000));
    await db.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, 10000),
      totalScore: 950,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user update & delete must fail
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      totalScore: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());

  // Top-20 leaderboard query matching Kotlin repository succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .where("totalScore", ">=", 0)
      .orderBy("totalScore", "desc")
      .limit(20)
      .get()
  );

  // Unbounded or limit > 20 list query must be rejected
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb
      .collection("users")
      .where("totalScore", ">=", 0)
      .orderBy("totalScore", "desc")
      .limit(21)
      .get()
  );
});
