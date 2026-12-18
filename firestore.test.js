const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shikorr";
const BOB_UID = "bob_other";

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

function sampleOrder(userId, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId,
    customerName: "Rahim Uddin",
    phone: "+8801711223344",
    source: "Facebook Page",
    productDetails: "Pure Sundarban Honey 1kg",
    quantity: 2,
    totalAmount: 1950,
    advancePaid: 200,
    deliveryArea: "OUTSIDE_BRAHMANBARIA",
    address: "Mirpur 10, Dhaka",
    courier: "STEADFAST",
    assignedHandler: "মনির হোসেন",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write orders", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(
    unauth.collection(`users/${ALICE_UID}/orders`).doc("ord_1").set(sampleOrder(ALICE_UID))
  );
});

test("Owner can create, list, update status, and delete orders; future timestamp & ghost keys fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.collection(`users/${ALICE_UID}/orders`).doc("ord_1");

  await assertSucceeds(ref.set(sampleOrder(ALICE_UID)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/orders`).get());
  await assertSucceeds(
    ref.update({
      status: "CONFIRMED",
      trackingId: "SF-99881",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection(`users/${ALICE_UID}/orders`).doc("ord_2").set(
      sampleOrder(ALICE_UID, { isAdmin: true })
    )
  );
  // Reject @DocumentId key
  await assertFails(
    alice.collection(`users/${ALICE_UID}/orders`).doc("ord_3").set(
      sampleOrder(ALICE_UID, { id: "ord_3" })
    )
  );
  // Reject future timestamp
  await assertFails(
    alice.collection(`users/${ALICE_UID}/orders`).doc("ord_4").set(
      sampleOrder(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
  await assertSucceeds(ref.delete());
});

test("Cross-user access to orders, expenses, and notifications is denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(alice.collection(`users/${ALICE_UID}/orders`).doc("ord_1").set(sampleOrder(ALICE_UID)));
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").set({
      userId: ALICE_UID,
      category: "PACKAGING",
      title: "Boxes",
      amount: 450,
      expenseDate: "2026-12-18",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/notifications`).doc("n_1").set({
      userId: ALICE_UID,
      title: "Order Received",
      body: "New order from Dhaka",
      category: "ORDER",
      readState: false,
      createdAt: ts,
    })
  );

  await assertFails(bob.collection(`users/${ALICE_UID}/orders`).doc("ord_1").get());
  await assertFails(bob.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/notifications`).get());
});

test("Audit logs are append-only (update and delete denied)", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.collection(`users/${ALICE_UID}/auditLogs`).doc("aud_1");
  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      actor: "মনির হোসেন",
      action: "ORDER_CREATED",
      detail: "Created order for Rahim",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(ref.update({ detail: "tampered" }));
  await assertFails(ref.delete());
});
