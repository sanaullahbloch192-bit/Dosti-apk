const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_1";
const BOB = "bob_uid_2";
const CHARLIE = "charlie_uid_3";
const ADMIN_EMAIL = "sanaullahbloch804@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are blocked from all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("posts").where("audience", "==", "PUBLIC").get());
  await assertFails(db.collection("conversations").get());
  await assertFails(db.collection("reports").get());
});

test("User profiles: owner creates unverified profile, cannot self-verify, private PII isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      fullName: "Alice Khan",
      username: "alicekhan",
      bio: "Salam from Dosti",
      verified: false,
      friendsCount: 0,
      followersCount: 0,
      followingCount: 0,
      preferredLanguage: "ur",
      postVisibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-verification
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject @DocumentId "id" key injection
  await assertFails(
    bobDb.collection("users").doc(BOB).set({
      id: BOB,
      userId: BOB,
      fullName: "Bob",
      username: "bobuser",
      verified: false,
      friendsCount: 0,
      followersCount: 0,
      followingCount: 0,
      preferredLanguage: "en",
      postVisibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Public discovery query aligned with rule
  await assertSucceeds(
    bobDb.collection("users").where("postVisibility", "==", "PUBLIC").get()
  );
  // Unfiltered query denied
  await assertFails(bobDb.collection("users").get());

  // Private PII strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("private").doc("settings").set({
      userId: ALICE,
      email: "alice@example.com",
      phone: "+923001234567",
      twoFactorEnabled: true,
      hideOnlineStatus: false,
      disableReadReceipts: false,
      whoCanMessage: "EVERYONE",
      whoCanSendRequests: "EVERYONE",
      blockedUids: [],
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("private").doc("settings").get()
  );
});

test("Posts, comments, and reactions: query alignment, engagement, and ownership enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE,
      authorName: "Alice Khan",
      authorUsername: "alicekhan",
      authorVerified: false,
      content: "دوستی میں خوش آمدید! Welcome to Dosti!",
      postType: "TEXT",
      audience: "PUBLIC",
      backgroundStyle: "TEAL",
      hashtags: ["#Dosti", "#Urdu"],
      pollOptions: [],
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      pinned: false,
      commentsDisabled: false,
      sponsoredLabel: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE,
      authorName: "Alice Khan",
      authorUsername: "alicekhan",
      authorVerified: false,
      content: "Future",
      postType: "TEXT",
      audience: "PUBLIC",
      backgroundStyle: "NONE",
      hashtags: [],
      pollOptions: [],
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      pinned: false,
      commentsDisabled: false,
      sponsoredLabel: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Filtered public feed query succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("posts").where("audience", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob can react and bump likesCount, cannot edit Alice's content or delete Alice's post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("reactions").doc(BOB).set({
      userId: BOB,
      type: "LOVE",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hacked!",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Comments
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB,
      authorName: "Bob",
      text: "ماشاءاللہ!",
      reactionCount: 0,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("postId", "==", "post_1").get()
  );
});

test("E2EE Messenger: strictly participant-only, zero admin backdoor", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").set({
      participantUids: [ALICE, BOB],
      participantNames: { [ALICE]: "Alice", [BOB]: "Bob" },
      lastCipherPreview: "Encrypted message",
      disappearingHours: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").set({
      senderId: ALICE,
      memberUids: [ALICE, BOB],
      ciphertextBase64: "c2VjcmV0Y2lwaGVydGV4dA==",
      ivBase64: "MTIzNDU2Nzg5MDEy",
      senderPublicKeyBase64: "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE1234567890",
      encryptionScheme: "ECDH-P256-HKDF-AES256GCM-v1",
      messageType: "TEXT",
      createdAt: now,
    })
  );

  // Participant Bob reads
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ab").collection("messages").where("memberUids", "array-contains", BOB).get()
  );

  // Non-participant Charlie AND Admin CANNOT read E2EE messages
  await assertFails(charlieDb.collection("conversations").doc("conv_ab").get());
  await assertFails(
    charlieDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").get()
  );
  await assertFails(adminDb.collection("conversations").doc("conv_ab").get());
  await assertFails(
    adminDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").get()
  );
});

test("Friend requests, groups, pages, events, and email-verified admin moderation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(3000);

  // Friend request
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("alice_bob").set({
      senderId: ALICE,
      senderName: "Alice",
      receiverId: BOB,
      receiverName: "Bob",
      participantUids: [ALICE, BOB],
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Sender cannot self-accept
  await assertFails(
    aliceDb.collection("friend_requests").doc("alice_bob").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );
  // Receiver accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("alice_bob").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Group
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      name: "Urdu Poetry Club",
      description: "Share ghazals and nazms",
      privacy: "PUBLIC",
      creatorId: ALICE,
      memberUids: [ALICE],
      membersCount: 1,
      rulesText: "Be respectful",
      bannerKey: "group",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("groups").where("privacy", "==", "PUBLIC").get()
  );

  // Safety report & spoofed admin denial
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE,
      targetType: "POST",
      targetId: "post_1",
      reason: "Spam link detected",
      status: "OPEN",
      createdAt: now,
    })
  );
  await assertFails(spoofedAdminDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(realAdminDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
    })
  );
});
