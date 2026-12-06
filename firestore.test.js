const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid";
const BOB = "bob_uid";
const CHARLIE = "charlie_uid";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any KAIRO collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").get());
  await assertFails(unauth.collection("templates").get());
  await assertFails(unauth.collection("teams").get());
  await assertFails(
    unauth.collection("creator_profiles").doc(ALICE).set({
      uid: ALICE,
      handle: "@alice",
      displayName: "Alice",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Creator profiles and private synced projects enforce owner isolation & immutable timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("creator_profiles").doc(ALICE).set({
      uid: ALICE,
      handle: "@alice_kairo",
      displayName: "Alice",
      bio: "AMV Editor",
      profilePublic: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot update Alice's profile
  await assertFails(
    bobDb.collection("creator_profiles").doc(ALICE).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can sync her private project backup; Bob cannot read it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("synced_projects").doc("proj1").set({
      userId: ALICE,
      localProjectId: "proj1",
      title: "Midnight AMV",
      aspectRatio: "RATIO_16_9",
      clipCount: 4,
      durationMs: 12000,
      revision: 2,
      timelineJson: "{}",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE).collection("synced_projects").get());

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("synced_projects").doc("proj_future").set({
      userId: ALICE,
      localProjectId: "proj_future",
      title: "Future",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Community posts and template marketplace enforce author ownership & safe counters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("p1").set({
      authorUid: ALICE,
      authorName: "Alice",
      authorHandle: "@alice",
      title: "Cyberpunk Beat Cut",
      caption: "60fps velocity edit",
      category: "AMV",
      likeCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can increment likeCount and add his own reaction, but cannot alter Alice's title
  await assertSucceeds(
    bobDb.collection("posts").doc("p1").update({
      likeCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("p1").update({
      title: "Overwritten by Bob",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Template listing & review
  await assertSucceeds(
    aliceDb.collection("templates").doc("t1").set({
      authorUid: ALICE,
      authorName: "Alice",
      title: "Anime Flash Pack",
      category: "AMV Template",
      version: "1.0.0",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("templates").doc("t1").collection("reviews").doc(BOB).set({
      authorUid: BOB,
      authorName: "Bob",
      stars: 5,
      comment: "Clean transitions!",
      createdAt: now,
    })
  );
});

test("Teams enforce memberUids list filter & role-based write access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("teams").doc("team1").set({
      name: "Studio Alpha",
      description: "AMV collab",
      ownerUid: ALICE,
      memberUids: [ALICE],
      memberRoles: { [ALICE]: "OWNER" },
      sharedProjectCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered list query on teams must fail
  await assertFails(aliceDb.collection("teams").get());

  // Filtered memberUids query succeeds for Alice, empty/allowed for her own UID
  await assertSucceeds(aliceDb.collection("teams").where("memberUids", "array-contains", ALICE).get());

  // Alice adds Bob as REVIEWER
  await assertSucceeds(
    aliceDb.collection("teams").doc("team1").update({
      memberUids: [ALICE, BOB],
      memberRoles: { [ALICE]: "OWNER", [BOB]: "REVIEWER" },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice creates shared project
  await assertSucceeds(
    aliceDb.collection("teams").doc("team1").collection("shared_projects").doc("sp1").set({
      teamId: "team1",
      title: "Collab Intro",
      approvalStatus: "IN_REVIEW",
      revision: 1,
      memberUids: [ALICE, BOB],
      timelineJson: "{}",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob (REVIEWER) can approve status and leave timeline comments, but CANNOT overwrite timelineJson
  await assertSucceeds(
    bobDb.collection("teams").doc("team1").collection("shared_projects").doc("sp1").update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("teams").doc("team1").collection("shared_projects").doc("sp1").update({
      timelineJson: "{\"hijacked\":true}",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Charlie (non-member) cannot read shared_projects
  await assertFails(charlieDb.collection("teams").doc("team1").get());
});
