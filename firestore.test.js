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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsNow() {
  return new Date(Date.now() - 1000);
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

test("Unauthenticated user: cannot read user profile or class", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("classCodes").doc("482915").get());
  await assertFails(unauthDb.collection("classes").doc("class_1").get());
});

test("Authenticated user: can create and read their own profile with activeClassId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      displayName: "Alice",
      schoolShift: "FIRST_SHIFT",
      bellOffsetMinutes: -3,
      activeClassId: "",
      createdAt: tsNow(),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
});

test("Authenticated user: cannot read another user profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      createdAt: tsNow(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
});

test("Class creation + 6-digit lookup: works via batch and blocks listing all classCodes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const batch = aliceDb.batch();
  const classRef = aliceDb.collection("classes").doc("class_1");
  const codeRef = aliceDb.collection("classCodes").doc("482915");
  const memberRef = classRef.collection("members").doc(ALICE_UID);

  batch.set(classRef, {
    name: "10-A Physics",
    description: "Our study group",
    inviteCode: "482915",
    ownerId: ALICE_UID,
    ownerName: "Alice",
    memberCount: 1,
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
  batch.set(memberRef, {
    userId: ALICE_UID,
    displayName: "Alice",
    roleLabel: "STUDENT",
    isOwner: true,
    joinedAt: tsNow(),
    updatedAt: tsNow(),
  });
  batch.set(codeRef, {
    code: "482915",
    classId: "class_1",
    className: "10-A Physics",
    ownerId: ALICE_UID,
    createdAt: tsNow(),
  });
  await assertSucceeds(batch.commit());

  // Point lookup by exact 6-digit code succeeds for Bob, list fails
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("classCodes").doc("482915").get());
  await assertFails(bobDb.collection("classCodes").get());

  // Non-member Charlie cannot read class chat or details
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(charlieDb.collection("classes").doc("class_1").get());
  await assertFails(charlieDb.collection("classes").doc("class_1").collection("messages").get());
});

test("Joining by code, owner status updates on Ideas, Memogram likes/comments, and private Call signals", async () => {
  // Seed class created by Alice
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_1").set({
      name: "10-A",
      inviteCode: "123456",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      memberCount: 1,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    });
    await db.collection("classes").doc("class_1").collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      isOwner: true,
      joinedAt: tsNow(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Bob cannot join claiming isOwner: true
  const badBatch = bobDb.batch();
  badBatch.set(bobDb.collection("classes").doc("class_1").collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    displayName: "Bob",
    isOwner: true,
    joinedAt: tsNow(),
  });
  badBatch.update(bobDb.collection("classes").doc("class_1"), {
    memberCount: 2,
    updatedAt: tsNow(),
  });
  await assertFails(badBatch.commit());

  // Bob joins validly with isOwner: false
  const joinBatch = bobDb.batch();
  joinBatch.set(bobDb.collection("classes").doc("class_1").collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    displayName: "Bob",
    roleLabel: "STUDENT",
    isOwner: false,
    joinedAt: tsNow(),
    updatedAt: tsNow(),
  });
  joinBatch.update(bobDb.collection("classes").doc("class_1"), {
    memberCount: 2,
    updatedAt: tsNow(),
  });
  await assertSucceeds(joinBatch.commit());

  // Bob creates an idea
  const ideaRef = bobDb.collection("classes").doc("class_1").collection("ideas").doc("idea_1");
  await assertSucceeds(
    ideaRef.set({
      authorId: BOB_UID,
      authorName: "Bob",
      title: "Pizza Friday",
      description: "After physics",
      status: "PROPOSED",
      votesCount: 0,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Bob cannot change idea status; Alice (owner) can
  await assertFails(
    bobDb.collection("classes").doc("class_1").collection("ideas").doc("idea_1").update({
      status: "DONE",
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("classes").doc("class_1").collection("ideas").doc("idea_1").update({
      status: "IN_PROGRESS",
      updatedAt: tsNow(),
    })
  );

  // Alice votes validly via vote doc + votesCount increment
  const voteBatch = aliceDb.batch();
  voteBatch.set(aliceDb.collection("classes").doc("class_1").collection("ideas").doc("idea_1").collection("votes").doc(ALICE_UID), {
    userId: ALICE_UID,
    createdAt: tsNow(),
  });
  voteBatch.update(aliceDb.collection("classes").doc("class_1").collection("ideas").doc("idea_1"), {
    votesCount: 1,
    updatedAt: tsNow(),
  });
  await assertSucceeds(voteBatch.commit());

  // Memogram post & private call signals
  await assertSucceeds(
    bobDb.collection("classes").doc("class_1").collection("memes").doc("meme_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      caption: "Monday physics meme",
      likesCount: 0,
      commentsCount: 0,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("classes").doc("class_1").collection("callRooms").doc("room_general").collection("signals").doc("sig_1").set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      type: "offer",
      payload: "{\"sdp\":\"v=0\"}",
      createdAt: tsNow(),
    })
  );

  // Charlie (non-member and not recipient) cannot read signaling packets
  await assertFails(
    charlieDb.collection("classes").doc("class_1").collection("callRooms").doc("room_general").collection("signals").doc("sig_1").get()
  );

  // Bob leaves class validly (deletes own member doc + decrements memberCount)
  const leaveBatch = bobDb.batch();
  leaveBatch.delete(bobDb.collection("classes").doc("class_1").collection("members").doc(BOB_UID));
  leaveBatch.update(bobDb.collection("classes").doc("class_1"), {
    memberCount: 1,
    updatedAt: tsNow(),
  });
  await assertSucceeds(leaveBatch.commit());

  // After leaving, Bob can no longer read class messages
  await assertFails(
    bobDb.collection("classes").doc("class_1").collection("messages").get()
  );
});
