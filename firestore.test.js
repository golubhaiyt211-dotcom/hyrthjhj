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

test("Unauthenticated users cannot access accounts, creators, or reels", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("creators").where("publicProfile", "==", true).get());
  await assertFails(unauthDb.collection("reels").where("visibility", "==", "public").get());
});

test("Owner can create and update private UserAccount; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      handle: "@alice",
      bio: "Creator",
      avatarKey: "studio",
      creatorFundEnrolled: false,
      monetizationEnabled: true,
      notificationsEnabled: true,
      subscriptionPriceUsd: 4.99,
      subscriptionTierName: "VIP Circle",
      totalEarningsUsd: 240.5,
      pendingEarningsUsd: 120.5,
      creatorFundBonusUsd: 80.0,
      subscriptionRevenueUsd: 95.5,
      adRevenueUsd: 65.0,
      payoutMethod: "UPI • alice@upi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Owner partial update allowed; createdAt preserved
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creatorFundEnrolled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Phone-auth account creation without email allowed; oversized phoneNumber rejected
  const phoneUid = "phone_user_789";
  const phoneDb = testEnv.authenticatedContext(phoneUid).firestore();
  await assertSucceeds(
    phoneDb.collection("users").doc(phoneUid).set({
      userId: phoneUid,
      phoneNumber: "+919876543210",
      displayName: "Rohan",
      handle: "@rohan",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    phoneDb.collection("users").doc(phoneUid).update({
      phoneNumber: "+911234567890123456789012345",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Public creators query requires publicProfile filter; follower +/-1 allowed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("creators").doc(ALICE_UID).set({
      creatorId: ALICE_UID,
      publicProfile: true,
      displayName: "Alice",
      handle: "@alice",
      bio: "Daily reels",
      avatarKey: "studio",
      verified: true,
      followersCount: 100,
      followingCount: 20,
      subscriberCount: 12,
      reelsCount: 4,
      totalViews: 45000,
      subscriptionTierName: "Pulse VIP",
      subscriptionPriceUsd: 4.99,
      subscriptionPerks: "Exclusive reels & live Q&A",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("creators").where("publicProfile", "==", true).get());
  await assertFails(bobDb.collection("creators").get());

  // Bob can increment followersCount by +1
  await assertSucceeds(
    bobDb.collection("creators").doc(ALICE_UID).update({
      followersCount: 101,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot jump followersCount by +500 or rename Alice
  await assertFails(
    bobDb.collection("creators").doc(ALICE_UID).update({
      followersCount: 601,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("creators").doc(ALICE_UID).update({
      displayName: "Spoofed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Reels feed create, aligned query, audience engagement, and delete protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").set({
      authorId: ALICE_UID,
      visibility: "public",
      authorName: "Alice",
      authorHandle: "@alice",
      authorAvatarKey: "studio",
      caption: "Midnight neon run",
      audioTrack: "Pulse Drift - Original",
      coverKey: "neon_city",
      monetized: true,
      subscriberOnly: false,
      hashtags: ["#reels", "#creator"],
      likesCount: 10,
      commentsCount: 2,
      sharesCount: 1,
      viewsCount: 250,
      pulseScore: 40,
      watchTimeSec: 18,
      completionRate: 78.5,
      estimatedRevenueUsd: 4.2,
      pollQuestion: "Part 2 tonight?",
      pollOptionA: "Yes!",
      pollOptionB: "Tomorrow",
      pollOptionAVotes: 8,
      pollOptionBVotes: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad").set({
      id: "reel_bad",
      authorId: ALICE_UID,
      visibility: "public",
      authorName: "Alice",
      authorHandle: "@alice",
      caption: "Bad id field",
      coverKey: "neon_city",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Query aligned with rules succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("reels").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("reels").get());

  // Bob can like & vote
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_1").update({
      likesCount: 11,
      pollOptionAVotes: 9,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot edit caption or delete Alice's reel
  await assertFails(
    bobDb.collection("reels").doc("reel_1").update({
      caption: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("reels").doc("reel_1").delete());

  // Bob can comment with denormalized visibility & reelAuthorId
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_1").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      reelAuthorId: ALICE_UID,
      visibility: "public",
      text: "Clean edit!",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").collection("comments").where("visibility", "==", "public").get()
  );
});

test("User-scoped notifications, payouts, analytics, and subscriptions stay isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      actorName: "Riya",
      actorHandle: "@riya",
      type: "COMMENT",
      title: "New comment",
      body: "Loved the transition!",
      reelId: "reel_1",
      read: false,
      replied: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({
      read: true,
      replied: true,
      replyText: "Thanks so much!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").doc("p_1").set({
      userId: ALICE_UID,
      amountUsd: 50.0,
      source: "CREATOR_FUND",
      status: "PENDING",
      method: "UPI • alice@upi",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("payouts").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("analytics").doc("day_0").set({
      userId: ALICE_UID,
      dayLabel: "Mon",
      dayIndex: 0,
      reach: 12400,
      views: 19800,
      engagementRate: 8.4,
      watchMinutes: 640,
      revenueUsd: 38.5,
      newFollowers: 142,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("analytics").get());
});
