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

function validMessage(uid, role = "user", text = "Hello JARVIS") {
  return {
    userId: uid,
    role,
    text,
    languageCode: "en",
    createdAt: new Date(Date.now() - 1000),
  };
}

function validSettings(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    languageMode: "en",
    autoSpeak: true,
    speechRate: 1.0,
    speechPitch: 1.0,
    responseStyle: "balanced",
    wakeWordEnabled: false,
    wakePhrase: "Hey Jarvis",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write messages or settings", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/messages`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/messages/msg_1`).set(validMessage(ALICE_UID))
  );
  await assertFails(unauth.doc(`users/${ALICE_UID}/settings/preferences`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/settings/preferences`).set(validSettings(ALICE_UID))
  );
});

test("Owner can create, list, order, and delete their messages", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/messages/msg_1`).set(validMessage(ALICE_UID, "user", "Hi"))
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/messages/msg_2`).set({
      userId: ALICE_UID,
      role: "model",
      text: "হ্যালো! আমি কীভাবে সাহায্য করতে পারি?",
      languageCode: "bn",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/messages`).orderBy("createdAt", "asc").get()
  );
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/messages/msg_1`).delete());
});

test("Messages reject updates, extra @DocumentId field, future timestamps, invalid roles, and empty text", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/messages/msg_1`).set(validMessage(ALICE_UID))
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/messages/msg_1`).update({ text: "Tampered" })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/messages/msg_id_field`).set({
      ...validMessage(ALICE_UID),
      id: "msg_id_field",
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/messages/msg_future`).set({
      ...validMessage(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/messages/msg_role`).set({
      ...validMessage(ALICE_UID),
      role: "system",
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/messages/msg_empty`).set({
      ...validMessage(ALICE_UID),
      text: "",
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/messages/msg_spoof`).set(validMessage(BOB_UID))
  );
});

test("Cross-user access is denied for messages and settings", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/messages/b1`).set(validMessage(BOB_UID));
    await db.doc(`users/${BOB_UID}/settings/preferences`).set(validSettings(BOB_UID));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.doc(`users/${BOB_UID}/messages/b1`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/messages`).get());
  await assertFails(alice.doc(`users/${BOB_UID}/messages/b1`).delete());
  await assertFails(alice.doc(`users/${BOB_UID}/settings/preferences`).get());
  await assertFails(
    alice.doc(`users/${BOB_UID}/settings/preferences`).update({ autoSpeak: false })
  );
});

test("Owner can create and partially update preferences including wake word fields while enforcing bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.doc(`users/${ALICE_UID}/settings/preferences`);

  await assertSucceeds(ref.set(validSettings(ALICE_UID)));
  await assertSucceeds(
    ref.update({
      languageMode: "bn",
      speechRate: 1.25,
      wakeWordEnabled: true,
      wakePhrase: "Hey Tonmoy",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    ref.update({
      wakePhrase: "",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    ref.update({
      wakePhrase: "x".repeat(45),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    ref.update({
      speechRate: 3.0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(ref.delete());
  await assertFails(
    alice.doc(`users/${ALICE_UID}/settings/other`).set(validSettings(ALICE_UID))
  );
});

test("Global safety net blocks undeclared collections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("public").get());
  await assertFails(alice.doc("admins/alice_123").set({ role: "admin" }));
});
