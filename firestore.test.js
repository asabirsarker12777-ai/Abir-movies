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

test("Unauthenticated user: cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchHistory").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("mov_1").set({
      userId: ALICE_UID,
      subjectType: "MOVIE",
      title: "Unauthorized",
      posterUrl: "",
      backdropUrl: "",
      releaseYear: "2025",
      rating: 8.5,
      genre: "Sci-Fi",
      favorite: false,
      inWatchlist: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Authenticated owner: valid UserProfile create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Abir",
      email: "abir@example.com",
      preferredLanguage: "en",
      defaultQuality: "AUTO",
      subtitlesEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultQuality: "1080P",
      subtitlesEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: WatchlistItem create, update, list, and reject DocumentId field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("sintel_2010").set({
      userId: ALICE_UID,
      subjectType: "MOVIE",
      title: "Sintel",
      posterUrl: "https://example.com/sintel.jpg",
      backdropUrl: "https://example.com/sintel_bg.jpg",
      releaseYear: "2010",
      rating: 8.2,
      genre: "Fantasy, Animation",
      favorite: false,
      inWatchlist: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("sintel_2010").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );

  // Reject including @DocumentId subjectId inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("extra_id").set({
      subjectId: "extra_id",
      userId: ALICE_UID,
      subjectType: "MOVIE",
      title: "Invalid",
      posterUrl: "",
      backdropUrl: "",
      releaseYear: "2024",
      rating: 7.0,
      genre: "Drama",
      favorite: false,
      inWatchlist: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated owner: WatchProgressItem and SearchHistoryEntry create/update/delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").doc("tos_2012_s0_e0").set({
      userId: ALICE_UID,
      subjectId: "tos_2012",
      subjectType: "MOVIE",
      title: "Tears of Steel",
      posterUrl: "https://example.com/tos.jpg",
      backdropUrl: "https://example.com/tos_bg.jpg",
      seasonNumber: 0,
      episodeNumber: 0,
      episodeTitle: "",
      positionMs: 125000,
      durationMs: 734000,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").doc("tos_2012_s0_e0").update({
      positionMs: 360000,
      completed: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("searchHistory").doc("q_1").set({
      userId: ALICE_UID,
      queryText: "Sintel",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("searchHistory").doc("q_1").delete()
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's data", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).collection("watchlist").doc("bob_item").set({
      userId: BOB_UID,
      subjectType: "TV_SERIES",
      title: "Bob Series",
      posterUrl: "",
      backdropUrl: "",
      releaseYear: "2024",
      rating: 9.0,
      genre: "Thriller",
      favorite: true,
      inWatchlist: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("watchlist").doc("bob_item").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("watchlist").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("watchlist").doc("bob_item").update({
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
