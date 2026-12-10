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

test("Unauthenticated user cannot read or write weather_cities or weather_settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/weather_cities`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/weather_cities`).doc("city_524901").set({
      userId: ALICE_UID,
      name: "Moscow",
      country: "Russia",
      admin1: "Moscow",
      latitude: 55.7558,
      longitude: 37.6173,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/weather_settings`).doc("preferences").get()
  );
});

test("Authenticated owner can create, list, update, and delete weather_cities", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const cityRef = aliceDb.collection(`users/${ALICE_UID}/weather_cities`).doc("city_524901");

  // List on empty subcollection succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/weather_cities`).get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    cityRef.set({
      userId: ALICE_UID,
      name: "Москва",
      country: "Россия",
      admin1: "Москва",
      latitude: 55.7558,
      longitude: 37.6173,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    cityRef.update({
      sortOrder: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    cityRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra ghost field or `@DocumentId` id field on create
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/weather_cities`).doc("city_2").set({
      id: "city_2",
      userId: ALICE_UID,
      name: "Tokyo",
      country: "Japan",
      admin1: "Tokyo",
      latitude: 35.6762,
      longitude: 139.6503,
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid delete
  await assertSucceeds(cityRef.delete());
});

test("Authenticated user cannot read or write another user's cities or settings", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection(`users/${BOB_UID}/weather_cities`).doc("city_2643743").set({
      userId: BOB_UID,
      name: "London",
      country: "United Kingdom",
      admin1: "England",
      latitude: 51.5074,
      longitude: -0.1278,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/weather_cities`).get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/weather_cities`).doc("city_2643743").get()
  );
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/weather_cities`).doc("city_2643743").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/weather_settings`).doc("preferences").set({
      userId: BOB_UID,
      themeMode: "DARK",
      accentColor: "SKY_BLUE",
      tempUnit: "CELSIUS",
      windUnit: "MS",
      pressureUnit: "MMHG",
      animationsEnabled: true,
      language: "RU",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated owner can create and update weather_settings with strict enum validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const settingsRef = aliceDb.collection(`users/${ALICE_UID}/weather_settings`).doc("preferences");

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      themeMode: "SYSTEM",
      accentColor: "SYSTEM",
      tempUnit: "CELSIUS",
      windUnit: "MS",
      pressureUnit: "MMHG",
      animationsEnabled: true,
      language: "RU",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    settingsRef.update({
      themeMode: "DARK",
      tempUnit: "FAHRENHEIT",
      animationsEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid enum value must fail
  await assertFails(
    settingsRef.update({
      tempUnit: "KELVIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp must fail
  await assertFails(
    settingsRef.update({
      themeMode: "LIGHT",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
