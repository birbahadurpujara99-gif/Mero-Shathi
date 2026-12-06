const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "birbahadurpujara99@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("verification_applications").get());
  await assertFails(
    unauthDb.collection("posts").doc("p1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "Hello",
      mediaType: "text",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles: owner create/edit, PII isolation, and privilege escalation blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const created = pastDate(5000);

  // Alice creates valid profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Thapa",
      username: "alice_thapa",
      bio: "Hello Kathmandu",
      verified: false,
      suspended: false,
      discoverable: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot self-verify (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(),
    })
  );

  // Alice cannot self-suspend or inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(),
    })
  );

  // Alice can edit allowed profile fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio",
      location: "Pokhara",
      updatedAt: pastDate(),
    })
  );

  // Filtered discoverable list succeeds; unfiltered list fails for non-admin
  await assertSucceeds(aliceDb.collection("users").where("discoverable", "==", true).get());
  await assertFails(aliceDb.collection("users").get());

  // Private PII doc: Alice can create & read; Bob cannot read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      uid: ALICE_UID,
      email: "alice@example.com",
      verificationStatus: "none",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
});

test("Posts, likes, comments, and verified badge spoofing prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      verified: false,
      suspended: false,
      discoverable: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Spoofing authorVerified = true while unverified must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_spoof").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorVerified: true,
      content: "Fake verified post",
      mediaType: "text",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid post creation succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorVerified: false,
      content: "Good morning Mero Sathi!",
      mediaType: "text",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Public feed query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob likes Alice's post and comments
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(),
    })
  );
  // Bob cannot jump likesCount by +10
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 11,
      updatedAt: pastDate(),
    })
  );

  // Bob comments on post_1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorVerified: false,
      text: "Welcome!",
      createdAt: pastDate(),
    })
  );
  // Bob cannot edit Alice's post content
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hijacked",
      updatedAt: pastDate(),
    })
  );
});

test("Friend requests, follows, messaging, and notifications isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_3").firestore();
  const created = pastDate(5000);

  // Friend request: Alice -> Bob
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("fr_1").set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: BOB_UID,
      toName: "Bob",
      participants: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Alice cannot accept her own sent request
  await assertFails(
    aliceDb.collection("friend_requests").doc("fr_1").update({
      status: "accepted",
      updatedAt: pastDate(),
    })
  );
  // Bob accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("fr_1").update({
      status: "accepted",
      updatedAt: pastDate(),
    })
  );
  // Charlie cannot read Alice-Bob friend request
  await assertFails(charlieDb.collection("friend_requests").doc("fr_1").get());

  // Follow
  await assertSucceeds(
    aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      createdAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("follows").where("followerUid", "==", ALICE_UID).get());
  await assertFails(charlieDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).get());

  // Conversation & Messages
  const convId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participants: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Namaste!",
      lastSenderId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").set({
      conversationId: convId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participants: [ALICE_UID, BOB_UID],
      text: "Namaste!",
      createdAt: created,
    })
  );
  // Charlie cannot read Alice-Bob conversation or messages; Bob's filtered query succeeds
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("m1").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertSucceeds(bobDb.collection("conversations").doc(convId).collection("messages").where("participants", "array-contains", BOB_UID).get());

  // Notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("n1").set({
      recipientUid: BOB_UID,
      actorUid: ALICE_UID,
      actorName: "Alice",
      type: "friend_request",
      title: "New Friend Request",
      body: "Alice sent you a friend request",
      read: false,
      createdAt: created,
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("notifications").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notifications").get());
});

test("Verification applications privacy & Admin-only blue tick approval + Email Spoofing Test", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      verified: false,
      suspended: false,
      discoverable: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("verification_applications").doc("ver_1").set({
      applicantUid: ALICE_UID,
      applicantName: "Alice",
      category: "Creator",
      fullName: "Alice Thapa",
      documentType: "National ID",
      documentNumberMasked: "****4321",
      documentImageData: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
      reason: "Public community creator in Kathmandu with 50k followers.",
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot view Alice's private verification document
  await assertFails(bobDb.collection("verification_applications").doc("ver_1").get());
  await assertFails(bobDb.collection("verification_applications").get());

  // Alice can list her own application, cannot self-approve
  await assertSucceeds(aliceDb.collection("verification_applications").where("applicantUid", "==", ALICE_UID).get());
  await assertFails(
    aliceDb.collection("verification_applications").doc("ver_1").update({
      status: "approved",
      updatedAt: pastDate(),
    })
  );

  // Email Spoofing Test: email matches admin, email_verified == false -> REJECTED!
  await assertFails(spoofedAdminDb.collection("verification_applications").get());
  await assertFails(
    spoofedAdminDb.collection("verification_applications").doc("ver_1").update({
      status: "approved",
      reviewedBy: "spoof_uid",
      reviewNote: "Spoofed",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    spoofedAdminDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(),
    })
  );

  // Real Admin can read all applications, approve verification, and grant blue badge
  await assertSucceeds(adminDb.collection("verification_applications").get());
  await assertSucceeds(
    adminDb.collection("verification_applications").doc("ver_1").update({
      status: "approved",
      reviewedBy: ADMIN_UID,
      reviewNote: "Identity document verified",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(),
    })
  );

  // Terminal state lock: once approved, cannot be re-updated
  await assertFails(
    adminDb.collection("verification_applications").doc("ver_1").update({
      status: "rejected",
      reviewedBy: ADMIN_UID,
      reviewNote: "Changed mind",
      updatedAt: pastDate(),
    })
  );

  // Admin can manage app_settings
  await assertSucceeds(
    adminDb.collection("app_settings").doc("global").set({
      appBanner: "Welcome to Mero Sathi!",
      verificationOpen: true,
      allowMediaPosts: true,
      maintenanceNotice: "",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("app_settings").doc("global").set({
      appBanner: "Hacked",
      verificationOpen: false,
      allowMediaPosts: false,
      maintenanceNotice: "",
      updatedBy: ALICE_UID,
      updatedAt: pastDate(),
    })
  );
});
