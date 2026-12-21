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
const ADMIN_EMAIL = "njma6797@gmail.com";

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

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("adminAuditLogs").get());
});

test("User cannot self-verify or read another user's private PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Self-verify on create must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      userCode: "VN-123456",
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid unverified profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      userCode: "VN-123456",
      verified: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Self-verify on update must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can write private PII; Bob cannot read it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      ownerId: ALICE_UID,
      email: "alice@example.com",
      accountStatus: "ACTIVE",
      quietHoursEnabled: false,
      hideMessagePreview: false,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );
});

test("Verified admin can toggle verification badge and write immutable audit log; spoofed unverified email cannot", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      userCode: "VN-123456",
      verified: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(
    spoofAdmin.collection("users").doc(ALICE_UID).update({
      verified: true,
      verifiedReason: "Spoof",
      verifiedBy: "spoof_uid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const realAdmin = testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    realAdmin.collection("users").doc(ALICE_UID).update({
      verified: true,
      verifiedReason: "Official Creator",
      verifiedBy: "admin_uid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    realAdmin.collection("adminAuditLogs").doc("log_1").set({
      adminId: "admin_uid",
      adminEmail: ADMIN_EMAIL,
      action: "VERIFY_USER",
      targetUid: ALICE_UID,
      reason: "Official Creator",
      createdAt: now,
    })
  );
  await assertFails(
    realAdmin.collection("adminAuditLogs").doc("log_1").update({ reason: "Tampered" })
  );
});

test("Conversations and messages isolate non-members", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      groupChat: false,
      lastMessage: "Hello",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      type: "TEXT",
      text: "Welcome to VERA NEGM",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
});

test("Posts allow public filtered reads and block private reads from non-authors", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_pub").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      caption: "Public launch post",
      mediaType: "TEXT",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_priv").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      caption: "Private draft",
      mediaType: "TEXT",
      visibility: "PRIVATE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").doc("post_priv").get());
});

test("QR session allows one-time approval and blocks re-approval", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("qrSessions").doc("sess_1").set({
      status: "PENDING",
      deviceName: "Desktop Web",
      browser: "Chrome 130",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("qrSessions").doc("sess_1").update({
      status: "APPROVED",
      approvedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("qrSessions").doc("sess_1").update({
      status: "APPROVED",
      approvedBy: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Signed-in users can list public profiles for Friend Suggestions and manage only their own following list", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      ownerId: BOB_UID,
      displayName: "Bob",
      username: "bob_vn",
      userCode: "VN-654321",
      verified: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Public listing works for friend suggestions
  await assertSucceeds(aliceDb.collection("users").limit(20).get());

  // Self-follow denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      targetUid: ALICE_UID,
      createdAt: now,
    })
  );

  // Follow Bob succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID).set({
      ownerId: ALICE_UID,
      targetUid: BOB_UID,
      targetDisplayName: "Bob",
      targetUsername: "bob_vn",
      createdAt: now,
    })
  );

  // Bob cannot read or mutate Alice's following list
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID).delete()
  );
});

