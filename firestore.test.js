const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_123";
const BOB = "bob_uid_456";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("profiles").where("listed", "==", true).get());
  await assertFails(db.collection("groups").where("visibility", "==", "public").get());
  await assertFails(db.collection("statuses").where("visibility", "==", "public").get());
  await assertFails(db.collection("users").doc(ALICE).collection("private").doc("prefs").get());
});

test("Private user data is strictly owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("private").doc("prefs").set({
      userId: ALICE,
      phone: "+201000000000",
      email: "alice@example.com",
      sharePhone: false,
      shareEmail: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).collection("private").doc("prefs").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("private").doc("prefs").update({ phone: "hack" }));
});

test("Profiles support owner writes, public listed queries, and block cross-user edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE).set({
      userId: ALICE,
      name: "Alice",
      bio: "Hello",
      color: 1,
      banner: 2,
      tags: ["Music", "Gaming"],
      listed: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("profiles").where("listed", "==", true).get());
  await assertFails(bobDb.collection("profiles").get());
  await assertFails(bobDb.collection("profiles").doc(ALICE).update({ bio: "Hijacked", updatedAt: now }));
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Messages enforce author integrity, bot labelling, and per-user reaction diffing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("public").collection("messages").doc("m1").set({
      groupId: "public",
      visibility: "public",
      senderId: ALICE,
      authorOwnerId: ALICE,
      senderName: "Alice",
      senderIsBot: false,
      text: "Hey everyone!",
      reactions: {},
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bot reply written by Alice is permitted when senderIsBot=true and senderId matches bot_*
  await assertSucceeds(
    aliceDb.collection("groups").doc("public").collection("messages").doc("m2").set({
      groupId: "public",
      visibility: "public",
      senderId: "bot_nour",
      authorOwnerId: ALICE,
      senderName: "Nour",
      senderIsBot: true,
      text: "Hey Alice!",
      reactions: {},
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot impersonate Alice
  await assertFails(
    bobDb.collection("groups").doc("public").collection("messages").doc("m3").set({
      groupId: "public",
      visibility: "public",
      senderId: ALICE,
      authorOwnerId: BOB,
      senderName: "Alice",
      senderIsBot: false,
      text: "Fake!",
      reactions: {},
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can react using ONLY his own UID key
  await assertSucceeds(
    bobDb.collection("groups").doc("public").collection("messages").doc("m1").update({
      reactions: { [BOB]: "❤️" },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot overwrite Alice's reaction key
  await assertFails(
    bobDb.collection("groups").doc("public").collection("messages").doc("m1").update({
      reactions: { [ALICE]: "🔥", [BOB]: "❤️" },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered query succeeds, unfiltered fails
  await assertSucceeds(
    bobDb.collection("groups").doc("public").collection("messages").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("groups").doc("public").collection("messages").get());
});

test("Statuses allow author create/delete and block cross-user delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("statuses").doc("s1").set({
      userId: ALICE,
      authorName: "Alice",
      authorColor: 2,
      text: "Good morning!",
      colorIndex: 3,
      visibility: "public",
      createdAt: now,
      expiresAtMs: Date.now() + 86400000,
    })
  );
  await assertSucceeds(bobDb.collection("statuses").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("statuses").doc("s1").delete());
  await assertSucceeds(aliceDb.collection("statuses").doc("s1").delete());
});
