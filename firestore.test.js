const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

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

function buildCreatorProfile(uid, ts) {
  return {
    ownerId: uid,
    displayName: "Alice Pulse",
    handle: "@alicepulse",
    bio: "Blogger and kinetic video maker",
    specialty: "Culture & Reels",
    accentHex: "#FF4D3D",
    publicProfile: true,
    followerCount: 0,
    postCount: 0,
    totalLikes: 0,
    totalViews: 0,
    helpfulScore: 0,
    trendScore: 10,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildPost(authorId, visibility, ts) {
  return {
    authorId,
    authorName: "Alice Pulse",
    authorHandle: "@alicepulse",
    authorAccentHex: "#FF4D3D",
    contentType: "BLOG",
    postCategory: "HELP_OFFER",
    visibility,
    title: "Why Short Video Storytelling Matters",
    summary: "Breaking down rhythm and hooks in 30 seconds.",
    body: "Long form blogs and fun kinetic videos work best together.",
    tags: ["Storytelling", "Creator"],
    coverAccentHex: "#FF4D3D",
    mediaLocalUri: "",
    musicTrackId: "lofi_sunrise",
    videoStyle: "CLEAN",
    videoMood: "Lo-Fi Chill",
    videoSpeed: 1.0,
    videoDurationSec: 0,
    kineticSlides: [],
    stickers: [],
    likeCount: 0,
    helpfulCount: 0,
    commentCount: 0,
    viewCount: 0,
    trendScore: 20,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("creator_profiles").where("publicProfile", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    handle: "@alice",
    createdAt: ts,
    updatedAt: ts,
  }));
});

test("User PII isolation, friends circle isolation, and private import queue ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    email: "alice@example.com",
    displayName: "Alice",
    handle: "@alice",
    createdAt: ts,
    updatedAt: ts,
  }));

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("import_jobs").get());

  // Friends Circle CRUD & isolation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendId: BOB_UID,
      friendName: "Bob",
      friendHandle: "@bob",
      accentHex: "#00D2FF",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("import_jobs").doc("job_1").set({
      userId: ALICE_UID,
      sourcePlatform: "INSTAGRAM",
      importMethod: "FILE",
      summaryTitle: "Instagram posts_1.json",
      itemCount: 3,
      publishedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("imported_items").doc("item_1").set({
      userId: ALICE_UID,
      jobId: "job_1",
      sourcePlatform: "INSTAGRAM",
      title: "Sunset Skate Reel",
      body: "Captured downtown at golden hour.",
      mediaType: "VIDEO",
      tags: ["Skate", "GoldenHour"],
      originalLikes: 42,
      originalDateLabel: "2026-10-01",
      status: "STAGED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("imported_items").doc("item_1").get()
  );
});

test("Creator profiles, Top Trends query alignment, and follow flows", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).set(buildCreatorProfile(ALICE_UID, ts))
  );

  await assertSucceeds(
    bobDb.collection("creator_profiles").where("publicProfile", "==", true).get()
  );
  await assertFails(bobDb.collection("creator_profiles").get());

  await assertFails(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("creator_profiles").doc(ALICE_UID).collection("followers").doc(BOB_UID).set({
      followerId: BOB_UID,
      creatorId: ALICE_UID,
      followerName: "Bob",
      followerHandle: "@bob",
      publicFollow: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).collection("followers").where("publicFollow", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("creator_profiles").doc(ALICE_UID).update({
      followerCount: 1,
      helpfulScore: 1,
      trendScore: 36,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Posts visibility, draft isolation, @DocumentId exclusion, helpful marks, and engagement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_pub_1").set(buildPost(ALICE_UID, "public", ts))
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_priv_1").set(buildPost(ALICE_UID, "private", ts))
  );

  // Reject invalid postCategory
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_cat").set({
      ...buildPost(ALICE_UID, "public", ts),
      postCategory: "UNKNOWN_CAT",
    })
  );

  // Reject 'id' field in write payload (@DocumentId protection)
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_id").set({
      id: "post_bad_id",
      ...buildPost(ALICE_UID, "public", ts),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set(buildPost(ALICE_UID, "public", new Date(Date.now() + 120000)))
  );

  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("posts").get());
  await assertFails(bobDb.collection("posts").doc("post_priv_1").get());
  await assertSucceeds(aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get());

  // Bob cannot edit Alice's post title, but can add a like, helpful mark, and comment on public post
  await assertFails(
    bobDb.collection("posts").doc("post_pub_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_pub_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_pub_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_pub_1").collection("helpful_marks").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_pub_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_pub_1").collection("comments").doc("c_1").set({
      postId: "post_pub_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Super helpful guide!",
      publicComment: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_pub_1").update({
      likeCount: 1,
      helpfulCount: 1,
      commentCount: 1,
      trendScore: 34,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
