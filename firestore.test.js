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

function validCityPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    cityName: "青原镇",
    mapSeed: 42198,
    gridSize: 16,
    eraIndex: 0,
    treasury: 2500,
    population: 12,
    happiness: 75,
    taxRate: 9,
    gameDay: 1,
    builtTiles: [
      { x: 7, y: 7, type: "ROAD_DIRT", level: 1 },
      { x: 7, y: 8, type: "RESIDENTIAL", level: 1 },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user cannot list, read, or write cities", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cities").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cities")
      .doc("city_1")
      .set(validCityPayload(ALICE_UID))
  );
});

test("Owner can list empty subcollection, create city, partial update, rename, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const citiesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cities");

  // Empty subcollection list must succeed
  await assertSucceeds(citiesCol.get());

  // Create valid city (no @DocumentId `id` field)
  const cityRef = citiesCol.doc("city_alpha");
  await assertSucceeds(cityRef.set(validCityPayload(ALICE_UID)));

  // Get and list after create
  await assertSucceeds(cityRef.get());
  await assertSucceeds(citiesCol.get());

  // Partial update: sync city snapshot (preserving immutable fields)
  await assertSucceeds(
    cityRef.update({
      eraIndex: 1,
      treasury: 3450,
      population: 95,
      happiness: 82,
      taxRate: 10,
      gameDay: 14,
      builtTiles: [
        { x: 7, y: 7, type: "ROAD_STONE", level: 1 },
        { x: 7, y: 8, type: "RESIDENTIAL", level: 2 },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: rename city only
  await assertSucceeds(
    cityRef.update({
      cityName: "翡翠新都",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete own city
  await assertSucceeds(cityRef.delete());
});

test("Cross-user isolation blocks Bob from reading, listing, updating, or deleting Alice's city", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("cities")
      .doc("city_alice")
      .set(validCityPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCities = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cities");

  await assertFails(aliceCities.get());
  await assertFails(aliceCities.doc("city_alice").get());
  await assertFails(
    aliceCities.doc("city_alice").update({
      cityName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceCities.doc("city_alice").delete());
});

test("Red Team checks: reject ghost fields, @DocumentId id key, future timestamps, immutable mutation, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const citiesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cities");

  // Reject @DocumentId `id` field in create payload
  await assertFails(
    citiesCol.doc("city_bad_id").set(validCityPayload(ALICE_UID, { id: "city_bad_id" }))
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    citiesCol.doc("city_ghost").set(validCityPayload(ALICE_UID, { isAdmin: true }))
  );

  // Reject spoofed userId
  await assertFails(
    citiesCol.doc("city_spoof").set(validCityPayload(BOB_UID))
  );

  // Reject future timestamp
  await assertFails(
    citiesCol
      .doc("city_future")
      .set(validCityPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject out-of-bounds taxRate & eraIndex & oversized builtTiles (> 256)
  await assertFails(
    citiesCol.doc("city_tax").set(validCityPayload(ALICE_UID, { taxRate: 99 }))
  );
  await assertFails(
    citiesCol.doc("city_era").set(validCityPayload(ALICE_UID, { eraIndex: 5 }))
  );
  const hugeTiles = Array.from({ length: 257 }, (_, i) => ({
    x: i % 16,
    y: Math.floor(i / 16),
    type: "ROAD_DIRT",
    level: 1,
  }));
  await assertFails(
    citiesCol.doc("city_huge").set(validCityPayload(ALICE_UID, { builtTiles: hugeTiles }))
  );

  // Create valid doc, then verify immutable fields cannot change on update
  const validRef = citiesCol.doc("city_immut");
  await assertSucceeds(validRef.set(validCityPayload(ALICE_UID)));

  await assertFails(
    validRef.update({
      mapSeed: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    validRef.update({
      cityName: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
