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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function makeValidItemPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    url: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    title: "Favorite Lo-fi Mix",
    description: "Late night coding soundtrack",
    imageUrl: "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
    platform: "YOUTUBE",
    domain: "youtube.com",
    collectionId: "col_default_0",
    note: "Remember to listen during deep work",
    tagIds: ["tag_default_0"],
    read: false,
    archived: false,
    clientCreatedAt: Date.now() - 5000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/items`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/items/item_1`).set(makeValidItemPayload(ALICE_UID))
  );
  await assertFails(unauth.collection(`users/${ALICE_UID}/collections`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/tags`).get());
});

test("Owner can create, update, list, and delete SavedItem matching Kotlin payload", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const itemRef = alice.doc(`users/${ALICE_UID}/items/item_1`);

  await assertSucceeds(itemRef.set(makeValidItemPayload(ALICE_UID)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/items`).get());

  await assertSucceeds(
    itemRef.update({
      read: true,
      note: "Updated personal memo",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    itemRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    itemRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra `id` field on create
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/items/item_with_id`)
      .set(makeValidItemPayload(ALICE_UID, { id: "item_with_id" }))
  );

  // Reject invalid platform enum
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/items/item_bad_plat`)
      .set(makeValidItemPayload(ALICE_UID, { platform: "TIKTOK" }))
  );

  await assertSucceeds(itemRef.delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .doc(`users/${BOB_UID}/items/bob_item`)
      .set(makeValidItemPayload(BOB_UID));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.doc(`users/${BOB_UID}/items/bob_item`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/items`).get());
  await assertFails(
    alice.doc(`users/${BOB_UID}/items/bob_item`).update({
      note: "hijack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Collections and Tags enforce ownership and schema validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/collections/col_1`).set({
      userId: ALICE_UID,
      name: "必聽歌單",
      emoji: "🎧",
      colorHex: "#7B9AFF",
      clientCreatedAt: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    alice.doc(`users/${ALICE_UID}/collections/col_bad_color`).set({
      userId: ALICE_UID,
      name: "Bad Color",
      emoji: "📁",
      colorHex: "blue",
      clientCreatedAt: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/tags/tag_1`).set({
      userId: ALICE_UID,
      name: "想聽的歌",
      clientCreatedAt: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
