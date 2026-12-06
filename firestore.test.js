const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_builder_123";
const BOB_UID = "bob_contractor_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Demo Residential House",
    buildingType: "RESIDENTIAL",
    location: "Shivamogga, Karnataka, India",
    plotAreaSqFt: 1500.0,
    builtUpAreaSqFt: 1200.0,
    floors: 1,
    bedrooms: 3,
    bathrooms: 2,
    quality: "STANDARD",
    expectedBudget: 2200000.0,
    stage: "Planning & Estimation",
    status: "PLANNING",
    estimatedMaterialCost: 1150000.0,
    estimatedLabourCost: 620000.0,
    estimatedOtherCost: 88500.0,
    estimatedTotalCost: 1858500.0,
    costPerSqFt: 1548.75,
    actualSpent: 0.0,
    gstPercent: 0.0,
    contingencyPercent: 5.0,
    thumbnailKey: "villa",
    demoData: true,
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

test("Unauthenticated users cannot read or write any BuildCost AI collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("p1").set(validProjectPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("boqItems").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("materialRates").get());
});

test("Owner can create, list, partially update, and delete projects; ghost fields and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  await assertSucceeds(col.doc("demo_house").set(validProjectPayload(ALICE_UID)));
  await assertSucceeds(col.get());

  // Valid partial update
  await assertSucceeds(
    col.doc("demo_house").update({
      stage: "Foundation Complete",
      status: "IN_PROGRESS",
      actualSpent: 350000.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    col.doc("demo_house").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field injection (including forbidden @DocumentId 'id')
  await assertFails(
    col.doc("ghost_proj").set({
      ...validProjectPayload(ALICE_UID),
      id: "ghost_proj",
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    col.doc("future_proj").set(validProjectPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  await assertSucceeds(col.doc("demo_house").delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_p1").set(validProjectPayload(ALICE_UID))
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_p1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_p1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner CRUD works for boqItems, materialRates, quotations, and expenses with strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("boqItems").doc("boq_1").set({
      userId: ALICE_UID,
      projectId: "demo_house",
      itemNumber: 1,
      category: "Structure",
      description: "Cement (50 kg Bags)",
      quantity: 504.0,
      unit: "Bags",
      materialRate: 395.0,
      labourRate: 0.0,
      totalAmount: 199080.0,
      formulaNote: "Area x 0.42",
      demoData: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("materialRates").doc("rate_cement").set({
      userId: ALICE_UID,
      name: "Cement (OPC 53)",
      category: "Structure",
      unit: "Bag",
      materialRate: 395.0,
      labourRate: 0.0,
      location: "Shivamogga, Karnataka",
      sampleRate: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("materialRates").doc("rate_cement").update({
      materialRate: 410.0,
      sampleRate: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotations").doc("q_1").set({
      userId: ALICE_UID,
      projectId: "demo_house",
      contractorName: "A1 Builders",
      totalCost: 1820000.0,
      materialCost: 1120000.0,
      labourCost: 700000.0,
      completionDays: 165,
      warrantyYears: 2,
      includedWork: "Full civil & finishing",
      excludedWork: "Borewell",
      paymentTerms: "Stage wise",
      demoData: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      projectId: "demo_house",
      title: "Cement 200 Bags",
      category: "Materials",
      amount: 79000.0,
      dateLabel: "10 Nov 2026",
      notes: "Site delivery",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject negative expense amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_bad").set({
      userId: ALICE_UID,
      projectId: "demo_house",
      title: "Invalid negative",
      category: "Materials",
      amount: -500.0,
      dateLabel: "10 Nov 2026",
      notes: "",
      demoData: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});
