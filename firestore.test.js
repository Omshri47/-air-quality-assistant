const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_family_01";
const BOB_UID = "bob_neighbor_02";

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

function validProfile(uid, ts) {
  return {
    userId: uid,
    cityName: "Salt Lake City",
    latitude: 40.7608,
    longitude: -111.891,
    housingType: "RENTER_APARTMENT",
    filtrationAccess: "NONE",
    mobilityMode: "TRANSIT_WALK",
    budgetTier: "ZERO_COST",
    sensitivityGroups: ["CHILDREN", "HEART_LUNG"],
    accessibilityNotes: "Stroller-friendly bus route preferred",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCheckIn(uid, ts) {
  return {
    userId: uid,
    dateLabel: "2026-11-20",
    cityName: "Salt Lake City",
    aqiAtCheckIn: 168,
    aqiAvailable: true,
    title: "Run kitchen exhaust hood and keep windows sealed until wind rises",
    category: "INDOOR",
    exposureBenefit: "High indoor PM2.5 reduction (Estimated)",
    emissionsBenefit: "Minimal direct emissions change (Qualitative)",
    completed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCommunityPost(uid, ts) {
  return {
    userId: uid,
    authorLabel: "Maya (East Side)",
    cityName: "Salt Lake City",
    category: "CLEAN_AIR_SPACE",
    title: "Main Library Quiet Reading Room has HEPA units",
    body: "Open until 8 PM today for families needing filtered indoor air during the inversion.",
    helpfulCount: 0,
    visibility: "COMMUNITY_PUBLIC",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write profiles, check-ins, or community posts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("checkIns").get()
  );
  await assertFails(
    unauthDb
      .collection("communityPosts")
      .where("visibility", "==", "COMMUNITY_PUBLIC")
      .get()
  );
});

test("HouseholdProfile: owner create, partial update, cross-user denial, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Valid partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      filtrationAccess: "DIY_FILTER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      budgetTier: "LOW_BUDGET",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      cityName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow/ghost field on create
  const ghostProfile = { ...validProfile(BOB_UID, created), isAdmin: true };
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(ghostProfile));
});

test("DailyCheckIn: owner subcollection CRUD, completion toggle, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkIns").get()
  );

  // Create check-in (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checkIns")
      .doc("checkin_01")
      .set(validCheckIn(ALICE_UID, created))
  );

  // Toggle completed via partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checkIns")
      .doc("checkin_01")
      .update({
        completed: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject @DocumentId `id` key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checkIns")
      .doc("checkin_02")
      .set({ id: "checkin_02", ...validCheckIn(ALICE_UID, created) })
  );

  // Cross-user list/get/delete fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("checkIns").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checkIns")
      .doc("checkin_01")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checkIns")
      .doc("checkin_01")
      .delete()
  );
});

test("CommunityPost: aligned visibility query, upvote action, author edit/delete, and tamper rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Alice creates post
  await assertSucceeds(
    aliceDb
      .collection("communityPosts")
      .doc("post_01")
      .set(validCommunityPost(ALICE_UID, created))
  );

  // Filtered Kotlin query succeeds for Bob
  await assertSucceeds(
    bobDb
      .collection("communityPosts")
      .where("visibility", "==", "COMMUNITY_PUBLIC")
      .get()
  );

  // Unfiltered query fails
  await assertFails(bobDb.collection("communityPosts").get());

  // Bob can upvote (+1)
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_01").update({
      helpfulCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot jump helpfulCount by +5 or edit title
  await assertFails(
    bobDb.collection("communityPosts").doc("post_01").update({
      helpfulCount: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("communityPosts").doc("post_01").update({
      title: "Tampered by neighbor",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("communityPosts").doc("post_01").delete());

  // Alice can edit her own post body
  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("post_01").update({
      body: "Updated: Library reading room has 2 HEPA purifiers running until 8 PM.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can delete her own post
  await assertSucceeds(aliceDb.collection("communityPosts").doc("post_01").delete());
});
