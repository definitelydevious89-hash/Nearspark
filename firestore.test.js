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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "definitelydevious89@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, name = "Alice", status = "pending", now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: name,
    age: 26,
    city: "Seattle",
    bio: "Coffee and weekend hikes.",
    interests: ["Coffee", "Hiking"],
    photoData: "data:image/jpeg;base64,VALID_DATA_123",
    aiPhotoVerdict: "PG-13 verified: No nudity detected.",
    status,
    latitude: 47.61,
    longitude: -122.33,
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
  await assertFails(unauthDb.collection("users").where("status", "==", "approved").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("liveStreams").where("status", "==", "live").get());
});

test("User registration enforces pending status and blocks self-approval or underage/ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid pending registration succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Self-approval on create fails
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "approved"))
  );

  // Self-approval on update fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field ("id" or "isAdmin") fails
  await assertFails(
    aliceDb.collection("users").doc("ghost_user").set({
      ...validUserPayload("ghost_user"),
      id: "ghost_user",
    })
  );

  // Underage fails
  await assertFails(
    aliceDb.collection("users").doc("underage_user").set({
      ...validUserPayload("underage_user"),
      age: 17,
    })
  );
});

test("Admin email spoofing with email_verified=false is rejected; verified admin can list and approve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Unverified email spoof fails
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(
    spoofAdminDb.collection("users").doc(ALICE_UID).update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin succeeds
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Query alignment: non-admin cannot list pending users, only approved or own profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", "approved"));
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "pending"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Unfiltered list fails because Bob is pending
  await assertFails(aliceDb.collection("users").get());
  // Filtered approved list succeeds
  await assertSucceeds(aliceDb.collection("users").where("status", "==", "approved").get());
});

test("Likes, matches, and chat messages enforce approval and participant isolation", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", "approved", now));
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "approved", now));
    await db.collection("users").doc("pending_uid").set(validUserPayload("pending_uid", "Pending", "pending", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const pendingDb = testEnv.authenticatedContext("pending_uid").firestore();

  // Pending user cannot send likes
  await assertFails(
    pendingDb.collection("likes").doc(`pending_uid_${ALICE_UID}`).set({
      fromUserId: "pending_uid",
      toUserId: ALICE_UID,
      sharedInterests: ["Coffee"],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Approved Alice can check non-existent like doc and like approved Bob
  await assertSucceeds(aliceDb.collection("likes").doc(`${ALICE_UID}_${BOB_UID}`).get());
  await assertSucceeds(
    aliceDb.collection("likes").doc(`${ALICE_UID}_${BOB_UID}`).set({
      fromUserId: ALICE_UID,
      toUserId: BOB_UID,
      sharedInterests: ["Coffee"],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Re-liking sharedInterests succeeds cleanly while tampering with toUserId fails
  await assertSucceeds(
    aliceDb.collection("likes").doc(`${ALICE_UID}_${BOB_UID}`).update({
      sharedInterests: ["Coffee", "Hiking"],
    })
  );
  await assertFails(
    aliceDb.collection("likes").doc(`${ALICE_UID}_${BOB_UID}`).update({
      toUserId: "someone_else",
    })
  );

  // Match existence check before creation (allowed for BOTH Alice and Bob, denied for outsiders) and creation
  const matchId = `${ALICE_UID}_${BOB_UID}`;
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(aliceDb.collection("matches").doc(matchId).get());
  await assertSucceeds(bobDb.collection("matches").doc(matchId).get());
  await assertFails(pendingDb.collection("matches").doc(matchId).get());
  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).set({
      userAId: ALICE_UID,
      userBId: BOB_UID,
      userAName: "Alice",
      userBName: "Bob",
      userAPhoto: "data:image/jpeg;base64,VALID_A",
      userBPhoto: "data:image/jpeg;base64,VALID_B",
      participantIds: [ALICE_UID, BOB_UID],
      sharedInterests: ["Coffee"],
      lastMessage: "Hey!",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").set({
      matchId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantIds: [ALICE_UID, BOB_UID],
      text: "Want to grab espresso?",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Non-participant cannot read match, message doc, unfiltered list, or Alice's messages
  await assertFails(pendingDb.collection("matches").doc(matchId).get());
  await assertFails(pendingDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").get());
  await assertFails(pendingDb.collection("matches").doc(matchId).collection("messages").get());
  await assertFails(
    pendingDb.collection("matches").doc(matchId).collection("messages")
      .where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Spoofed unverified admin cannot read matches or chat messages
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdminDb.collection("matches").get());
  await assertFails(spoofAdminDb.collection("matches").doc(matchId).collection("messages").get());

  // Verified admin can view all matches and all chat messages
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collection("matches").get());
  await assertSucceeds(adminDb.collection("matches").doc(matchId).get());
  await assertSucceeds(adminDb.collection("matches").doc(matchId).collection("messages").get());
  await assertSucceeds(adminDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").get());
});

test("Live streams and moderation alerts enforce approval, terminal states, and bot logging", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", "approved", now));
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "pending", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Pending user cannot start live stream
  await assertFails(
    bobDb.collection("liveStreams").doc("stream_bob").set({
      hostId: BOB_UID,
      hostName: "Bob",
      hostPhoto: "data:image/jpeg;base64,VALID",
      title: "Evening Guitar",
      city: "Seattle",
      latitude: 47.61,
      longitude: -122.33,
      interests: ["Music"],
      status: "live",
      viewerCount: 1,
      botStatus: "Monitoring: Clean",
      violationCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Approved Alice can go live
  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("stream_alice").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      hostPhoto: "data:image/jpeg;base64,VALID",
      title: "Coffee Shop Acoustic",
      city: "Seattle",
      latitude: 47.61,
      longitude: -122.33,
      interests: ["Coffee"],
      status: "live",
      viewerCount: 1,
      botStatus: "Monitoring: Clean",
      violationCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Comment query aligned with streamId filter succeeds
  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("stream_alice").collection("comments").doc("c1").set({
      streamId: "stream_alice",
      authorId: ALICE_UID,
      authorName: "Alice",
      text: "Welcome everyone!",
      botMessage: false,
      flagged: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("stream_alice").collection("comments")
      .where("streamId", "==", "stream_alice").get()
  );

  // Admin can flag/end stream, access flagged streams + comments, and resolve moderation alerts
  await assertSucceeds(
    aliceDb.collection("moderationAlerts").doc("alert_1").set({
      streamId: "stream_alice",
      targetUserId: ALICE_UID,
      targetUserName: "Alice",
      reporterId: ALICE_UID,
      source: "live_bot",
      severity: "warning",
      reason: "Test warning",
      excerpt: "Sample",
      resolved: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("stream_alice").update({
      status: "flagged",
      violationCount: 1,
      botStatus: "Flagged by Live Bot",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Non-host Bob cannot list or view flagged streams, while Admin can access and restore/end them
  await assertFails(bobDb.collection("liveStreams").get());
  await assertFails(bobDb.collection("liveStreams").doc("stream_alice").get());
  await assertSucceeds(adminDb.collection("liveStreams").get());
  await assertSucceeds(adminDb.collection("liveStreams").doc("stream_alice").get());
  await assertSucceeds(
    adminDb.collection("liveStreams").doc("stream_alice").collection("comments")
      .where("streamId", "==", "stream_alice").get()
  );
  await assertSucceeds(
    adminDb.collection("liveStreams").doc("stream_alice").update({
      status: "live",
      botStatus: "Verified by Admin",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  await assertSucceeds(
    adminDb.collection("moderationAlerts").doc("alert_1").update({
      resolved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("liveStreams").doc("stream_alice").update({
      status: "ended",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all live streams (even ended/flagged) and their comments, whereas non-host Bob cannot list ended streams
  await assertSucceeds(adminDb.collection("liveStreams").get());
  await assertSucceeds(
    adminDb.collection("liveStreams").doc("stream_alice").collection("comments")
      .where("streamId", "==", "stream_alice").get()
  );
  await assertFails(bobDb.collection("liveStreams").get());

  // Terminal state locking: Alice cannot re-open ended stream
  await assertFails(
    aliceDb.collection("liveStreams").doc("stream_alice").update({
      status: "live",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Users can contact Admin via supportThreads while cross-user and fromAdmin spoofing fail", async () => {
  const now = new Date(Date.now() - 3000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Alice creates her own support thread and sends a message (no prior UserProfile needed)
  await assertSucceeds(
    aliceDb.collection("supportThreads").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      subject: "Account Approval",
      lastMessage: "Hi Admin, could you check my profile?",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("supportThreads").doc(ALICE_UID).collection("messages").doc("m1").set({
      threadId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      fromAdmin: false,
      text: "Hi Admin, could you check my profile?",
      createdAt: new Date(Date.now() - 2000),
    })
  );

  // Alice cannot spoof fromAdmin=true
  await assertFails(
    aliceDb.collection("supportThreads").doc(ALICE_UID).collection("messages").doc("m_spoof").set({
      threadId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "NearSpark Admin",
      fromAdmin: true,
      text: "Approved yourself",
      createdAt: new Date(Date.now() - 1500),
    })
  );

  // Bob cannot read or list Alice's support thread or messages
  await assertFails(bobDb.collection("supportThreads").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("supportThreads").get());
  await assertFails(bobDb.collection("supportThreads").doc(ALICE_UID).collection("messages").get());

  // Verified Admin can list all threads, read messages, reply with fromAdmin=true, and resolve thread
  await assertSucceeds(adminDb.collection("supportThreads").get());
  await assertSucceeds(adminDb.collection("supportThreads").doc(ALICE_UID).collection("messages").get());
  await assertSucceeds(
    adminDb.collection("supportThreads").doc(ALICE_UID).collection("messages").doc("m_admin").set({
      threadId: ALICE_UID,
      senderId: ADMIN_UID,
      senderName: "NearSpark Admin",
      fromAdmin: true,
      text: "Reviewed and approved!",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("supportThreads").doc(ALICE_UID).update({
      status: "resolved",
      lastMessage: "Reviewed and approved!",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Video calls allow only match participants to signal and update calls", async () => {
  const now = new Date(Date.now() - 4000);
  const matchId = `${ALICE_UID}_${BOB_UID}`;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", "approved", now));
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "approved", now));
    await db.collection("matches").doc(matchId).set({
      userAId: ALICE_UID,
      userBId: BOB_UID,
      userAName: "Alice",
      userBName: "Bob",
      userAPhoto: "data:image/jpeg;base64,VALID_A",
      userBPhoto: "data:image/jpeg;base64,VALID_B",
      participantIds: [ALICE_UID, BOB_UID],
      sharedInterests: ["Coffee"],
      lastMessage: "Hey!",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_999").firestore();

  // Outsider Charlie cannot read or create video call
  await assertFails(charlieDb.collection("videoCalls").doc(matchId).get());

  // Alice starts ringing Bob
  await assertSucceeds(
    aliceDb.collection("videoCalls").doc(matchId).set({
      matchId,
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      participantIds: [ALICE_UID, BOB_UID],
      status: "ringing",
      callerCameraOn: true,
      calleeCameraOn: true,
      callerMicMuted: false,
      calleeMicMuted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob answers and lists his active video calls
  await assertSucceeds(bobDb.collection("videoCalls").where("participantIds", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("videoCalls").doc(matchId).update({
      status: "active",
      calleeCameraOn: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot tamper with call
  await assertFails(
    charlieDb.collection("videoCalls").doc(matchId).update({
      status: "ended",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User progress protects coins/XP ownership and allows positive virtual gift credits; LiveStream co-hosts & battles work", async () => {
  const now = new Date(Date.now() - 4000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", "approved", now));
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "approved", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const initialProgress = (uid) => ({
    userId: uid,
    viewerXp: 0,
    streamerXp: 0,
    sparkCoins: 250,
    favoriteHostIds: [],
    claimedChallengeIds: [],
    swipesToday: 0,
    liveEngagementsToday: 0,
    hostedSessionsToday: 0,
    chatsAndCallsWeek: 0,
    battleAndGiftScoreWeek: 0,
    dailyKey: "2026-12-12",
    weeklyKey: "2026-W50",
    totalGiftsSent: 0,
    totalGiftsReceived: 0,
    createdAt: now,
    updatedAt: now,
  });

  await assertSucceeds(aliceDb.collection("userProgress").doc(ALICE_UID).set(initialProgress(ALICE_UID)));
  await assertSucceeds(bobDb.collection("userProgress").doc(BOB_UID).set(initialProgress(BOB_UID)));

  // Bob cannot steal or decrease Alice's sparkCoins
  await assertFails(
    bobDb.collection("userProgress").doc(ALICE_UID).update({
      sparkCoins: 10,
      streamerXp: 0,
      totalGiftsReceived: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CAN atomically credit Alice when sending a gift via FieldValue.increment without reading Alice's doc
  const firebaseCompat = require(
    require.resolve("firebase/compat/app", {
      paths: [require.resolve("@firebase/rules-unit-testing")],
    })
  );
  require(
    require.resolve("firebase/compat/firestore", {
      paths: [require.resolve("@firebase/rules-unit-testing")],
    })
  );
  const FieldValue = firebaseCompat.firestore.FieldValue;
  await assertSucceeds(
    bobDb.collection("userProgress").doc(ALICE_UID).update({
      sparkCoins: FieldValue.increment(12),
      streamerXp: FieldValue.increment(35),
      totalGiftsReceived: FieldValue.increment(1),
      battleAndGiftScoreWeek: FieldValue.increment(25),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // LiveStream co-hosts, spotlight, gestures, backgrounds, and battles
  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("stream_battle").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      hostPhoto: "data:image/jpeg;base64,VALID",
      title: "Late Night Acoustic Battle",
      city: "Seattle",
      latitude: 47.61,
      longitude: -122.33,
      interests: ["Live Music"],
      status: "live",
      viewerCount: 2,
      botStatus: "NearSpark Safety Bot: Clean",
      violationCount: 0,
      coHostIds: [],
      coHostNames: [],
      pendingGuestIds: [],
      pendingGuestNames: [],
      spotlightItem: "Acoustic Guitar Request",
      stageBackground: "neon_dusk",
      beautyFilter: "SOFT_GLOW",
      activeGesture: "",
      gestureSender: "",
      battleActive: true,
      battleOpponentName: "Team Sunset",
      battleHostScore: 0,
      battleOpponentScore: 0,
      battleEndsAtMs: Date.now() + 120000,
      totalGiftSparks: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Viewer Bob can request to join as co-streamer and cheer/send gift points
  await assertSucceeds(
    bobDb.collection("liveStreams").doc("stream_battle").update({
      pendingGuestIds: [BOB_UID],
      pendingGuestNames: ["Bob"],
      activeGesture: "Heart Burst",
      gestureSender: "Bob",
      battleHostScore: 25,
      totalGiftSparks: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Global chat rooms allow approved users anywhere and verified Admin to create, query, and chat while blocking pending users and unauthorized closes", async () => {
  const now = new Date(Date.now() - 4000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", "approved", now));
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "Bob", "approved", now));
    await db.collection("users").doc("pending_uid").set(validUserPayload("pending_uid", "Pending", "pending", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const pendingDb = testEnv.authenticatedContext("pending_uid").firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const validRoom = (uid, name) => ({
    title: "Coffee & Travel Worldwide",
    topic: "Travel & Culture",
    description: "Meet people from every timezone over morning coffee.",
    creatorId: uid,
    creatorName: name,
    lastMessage: "Room opened — say hello from anywhere!",
    messageCount: 0,
    status: "open",
    createdAt: now,
    updatedAt: now,
  });

  // Pending user cannot create a chat room
  await assertFails(
    pendingDb.collection("chatRooms").doc("room_pending").set(validRoom("pending_uid", "Pending"))
  );

  // Approved Alice creates an open global room
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("room_global_1").set(validRoom(ALICE_UID, "Alice"))
  );

  // Approved Bob (from anywhere) can list open global rooms (matching repository query)
  await assertSucceeds(
    bobDb.collection("chatRooms").where("status", "==", "open").get()
  );

  // Unfiltered list on chatRooms succeeds ONLY when all docs are open, fails if closed room exists
  await assertSucceeds(adminDb.collection("chatRooms").get());

  // Bob can post a message in Alice's open global room & update room activity
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("room_global_1").collection("messages").doc("rmsg_1").set({
      roomId: "room_global_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderCity: "Tokyo",
      senderPhoto: "data:image/jpeg;base64,VALID_B",
      text: "Hello everyone from Tokyo!",
      botMessage: false,
      flagged: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("room_global_1").update({
      lastMessage: "Bob: Hello everyone from Tokyo!",
      messageCount: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Pending user cannot post a message in an open global room
  await assertFails(
    pendingDb.collection("chatRooms").doc("room_global_1").collection("messages").doc("rmsg_pending").set({
      roomId: "room_global_1",
      senderId: "pending_uid",
      senderName: "Pending",
      senderCity: "Nowhere",
      senderPhoto: "data:image/jpeg;base64,VALID_P",
      text: "Trying to bypass approval",
      botMessage: false,
      flagged: false,
      createdAt: new Date(Date.now() - 800),
    })
  );

  // Querying messages filtered by roomId matches repository listener
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("room_global_1").collection("messages")
      .where("roomId", "==", "room_global_1").get()
  );

  // Non-creator Bob cannot close Alice's room
  await assertFails(
    bobDb.collection("chatRooms").doc("room_global_1").update({
      status: "closed",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Creator Alice CAN close her own room
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("room_global_1").update({
      status: "closed",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Terminal state locking: Bob cannot post in closed room or reopen it; non-creator Bob also cannot list closed rooms unfiltered
  await assertFails(
    bobDb.collection("chatRooms").doc("room_global_1").collection("messages").doc("rmsg_2").set({
      roomId: "room_global_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderCity: "Tokyo",
      senderPhoto: "data:image/jpeg;base64,VALID_B",
      text: "Hello after close",
      botMessage: false,
      flagged: false,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("chatRooms").get());

  // Verified Admin can still list all rooms (including closed) and moderate/reopen
  await assertSucceeds(adminDb.collection("chatRooms").get());
  await assertSucceeds(
    adminDb.collection("chatRooms").doc("room_global_1").update({
      status: "open",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Admin can post an official message into an open room and update activity/messageCount
  await assertSucceeds(
    adminDb.collection("chatRooms").doc("room_global_1").collection("messages").doc("rmsg_admin").set({
      roomId: "room_global_1",
      senderId: ADMIN_UID,
      senderName: "NearSpark Admin",
      senderCity: "Admin",
      senderPhoto: "drawable:admin",
      text: "Welcome back! Please keep chat respectful.",
      botMessage: false,
      flagged: false,
      createdAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    adminDb.collection("chatRooms").doc("room_global_1").update({
      lastMessage: "NearSpark Admin (Admin): Welcome back! Please keep chat respectful.",
      messageCount: 2,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Admin can inspect all messages; non-admin Bob cannot delete messages; Admin CAN delete a message
  await assertSucceeds(
    adminDb.collection("chatRooms").doc("room_global_1").collection("messages")
      .where("roomId", "==", "room_global_1").get()
  );
  await assertFails(
    bobDb.collection("chatRooms").doc("room_global_1").collection("messages").doc("rmsg_1").delete()
  );
  await assertSucceeds(
    adminDb.collection("chatRooms").doc("room_global_1").collection("messages").doc("rmsg_1").delete()
  );
});

test("Users can update their own onlineNow presence and verified Admin can see all online users", async () => {
  const now = new Date(Date.now() - 3000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserPayload(ALICE_UID, "Alice", "pending", now),
      onlineNow: true,
      lastActiveAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID, "Bob", "pending", now),
      onlineNow: false,
      lastActiveAt: now,
    })
  );

  // Alice can toggle her own online presence heartbeat without changing status
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onlineNow: false,
      lastActiveAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot spoof Alice's online status or self-approve while updating presence
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      onlineNow: true,
      lastActiveAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      onlineNow: true,
      status: "approved",
      lastActiveAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can mark himself online and verified Admin can list all users including online status
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      onlineNow: true,
      lastActiveAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  const adminSnapshot = await assertSucceeds(adminDb.collection("users").get());
  const bobDoc = adminSnapshot.docs.find((d) => d.id === BOB_UID);
  if (!bobDoc || bobDoc.data().onlineNow !== true) {
    throw new Error("Expected verified Admin to see Bob as onlineNow=true");
  }
});
