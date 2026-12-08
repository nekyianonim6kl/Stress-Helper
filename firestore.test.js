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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("moodEntries").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("moodEntries").doc("mood_1").set({
      userId: ALICE_UID,
      moodKey: "GOOD",
      note: "Nice day",
      dayKey: "2026-12-08",
      localCreatedMillis: 1700000000,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid mood entry, chat message, and preferences succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moodEntries").doc("mood_1").set({
      userId: ALICE_UID,
      moodKey: "GOOD",
      note: "Walked outside",
      facialCue: "SMILE",
      dayKey: "2026-12-08",
      localCreatedMillis: 1700000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "user",
      text: "Feeling calm today",
      languageCode: "en",
      botPersona: "girl",
      crisisFlag: false,
      localCreatedMillis: 1700000001,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").set({
      userId: ALICE_UID,
      nickname: "Alice",
      languageCode: "auto",
      botPersona: "boy",
      darkTheme: false,
      voiceRate: 1.0,
      voiceProfile: "default",
      cameraEnabled: true,
      micEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").update({
      botPersona: "girl",
      darkTheme: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moodEntries").get()
  );
});

test("Cross-user isolation and schema validation reject invalid writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("moodEntries").doc("bob_mood").set({
      userId: BOB_UID,
      moodKey: "SAD",
      note: "Tired",
      dayKey: "2026-12-08",
      localCreatedMillis: 1700000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot read or write Bob's documents
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("moodEntries").doc("bob_mood").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("moodEntries").get());

  // Reject extra @DocumentId 'id' field or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("moodEntries").doc("bad_1").set({
      id: "bad_1",
      userId: ALICE_UID,
      moodKey: "GOOD",
      note: "Extra id",
      dayKey: "2026-12-08",
      localCreatedMillis: 1700000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("moodEntries").doc("bad_2").set({
      userId: ALICE_UID,
      moodKey: "INVALID_MOOD",
      note: "Bad enum",
      dayKey: "2026-12-08",
      localCreatedMillis: 1700000000,
      createdAt: now,
      updatedAt: now,
    })
  );
});
