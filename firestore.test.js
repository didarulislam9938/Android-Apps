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

function validProfilePayload(uid, username, privacy = "public") {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    fullName: `User ${uid}`,
    username,
    bio: "Hello from SocialConnect",
    country: "Bangladesh",
    language: "en",
    accountPrivacy: privacy,
    verificationStatus: "none",
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    onboardingCompleted: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validPrivatePayload(uid, email) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    email,
    gender: "prefer_not_to_say",
    dateOfBirth: "1998-05-14",
    emailVerified: true,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").where("accountPrivacy", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, "alice_sc"))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
  await assertFails(unauthDb.collection("usernames").doc("alice_sc").get());
  await assertFails(unauthDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).get());
});

test("User registration: owner can create profile, private PII, and username reservation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, "alice.sc"))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .set(validPrivatePayload(ALICE_UID, "alice@example.com"))
  );
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice.sc").set({
      userId: ALICE_UID,
      username: "alice.sc",
      createdAt: now,
    })
  );
});

test("Shadow updates & privilege escalation are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profile = validProfilePayload(ALICE_UID, "alice_sc");

  // Cannot create profile with verified status or inflated counters or @DocumentId 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...profile,
      verificationStatus: "verified",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...profile,
      followersCount: 100,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...profile,
      id: ALICE_UID,
    })
  );

  // Create valid profile first
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(profile));

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio",
      language: "bn",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot self-verify or mutate createdAt or followersCount arbitrarily
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verificationStatus: "verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      followersCount: 50,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("PII isolation & account privacy: private info is owner-only; private profile hidden from others", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_pub", "public"));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("private")
      .doc("info")
      .set(validPrivatePayload(BOB_UID, "bob@example.com"));

    await db
      .collection("users")
      .doc(CHARLIE_UID)
      .set(validProfilePayload(CHARLIE_UID, "charlie_priv", "private"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice can view Bob's public profile, NOT Bob's private PII
  await assertSucceeds(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("private").doc("info").get()
  );

  // Alice CANNOT view Charlie's private profile, but Charlie CAN
  await assertFails(aliceDb.collection("users").doc(CHARLIE_UID).get());
  await assertSucceeds(charlieDb.collection("users").doc(CHARLIE_UID).get());

  // Filtered public query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("users").where("accountPrivacy", "==", "public").get()
  );
  await assertFails(aliceDb.collection("users").get());
});

test("Follow and unfollow atomic batch updates succeed and enforce ownership", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, "alice_1", "public"));
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, "bob_1", "public"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const followId = `${ALICE_UID}_${BOB_UID}`;
  const now = new Date(Date.now() - 500);

  // Atomic follow batch
  const followBatch = aliceDb.batch();
  followBatch.set(aliceDb.collection("follows").doc(followId), {
    followerId: ALICE_UID,
    followingId: BOB_UID,
    createdAt: now,
  });
  followBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    followingCount: 1,
    updatedAt: now,
  });
  followBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    followersCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(followBatch.commit());

  // Scoped follow queries succeed; unfiltered fails
  await assertSucceeds(aliceDb.collection("follows").where("followerId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("follows").get());

  // Cannot inflate Bob's followersCount directly without creating/deleting follow doc
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      followersCount: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Atomic unfollow batch
  const unfollowBatch = aliceDb.batch();
  unfollowBatch.delete(aliceDb.collection("follows").doc(followId));
  unfollowBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    followingCount: 0,
    updatedAt: new Date(Date.now() - 100),
  });
  unfollowBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    followersCount: 0,
    updatedAt: new Date(Date.now() - 100),
  });
  await assertSucceeds(unfollowBatch.commit());
});
