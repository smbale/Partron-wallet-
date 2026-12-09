const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_patron_001";
const BOB_UID = "bob_patron_002";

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

test("Unauthenticated requests are denied on all wallet paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("payment_methods").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth Patron",
      preferredCurrency: "ZMW",
      biometricEnrolledOnDevice: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("WalletProfile create, update, shadow-field rejection, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Banda",
      preferredCurrency: "ZMW",
      biometricEnrolledOnDevice: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of preferred currency succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "USD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost / shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "KES",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredCurrency: "UGX",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("SavedPaymentMethod Kotlin-aligned CRUD, list query, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Mirrors WalletRepository.addPaymentMethod (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payment_methods")
      .doc("pm_momo_01")
      .set({
        userId: ALICE_UID,
        railType: "MTN_MOMO",
        label: "MTN MoMo ZMW",
        currency: "ZMW",
        maskedIdentifier: "+260 96••• 1204",
        defaultRail: true,
        autoRenewalCapable: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Owner list query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payment_methods").get()
  );

  // Partial update to defaultRail succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payment_methods")
      .doc("pm_momo_01")
      .update({
        defaultRail: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject unexpected @DocumentId `id` key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payment_methods")
      .doc("pm_bad_id")
      .set({
        id: "pm_bad_id",
        userId: ALICE_UID,
        railType: "VISA",
        label: "Visa Card",
        currency: "USD",
        maskedIdentifier: "•••• 4242",
        defaultRail: false,
        autoRenewalCapable: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user list & delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("payment_methods").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payment_methods")
      .doc("pm_momo_01")
      .delete()
  );
});

test("WalletTransaction create, webhook reconciliation update, and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 8000);

  // Create PENDING_WEBHOOK USSD transaction (optional carrierTxnRef omitted)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("txn_ussd_01")
      .set({
        userId: ALICE_UID,
        merchant: "ELEGANCE_POSSESSIONS",
        flowType: "ONE_TIME_CHECKOUT",
        railType: "MTN_MOMO",
        currency: "ZMW",
        amountMinorUnits: 25000,
        amountDisplay: "ZMW 250.00",
        description: "Elegance Possessions Order",
        status: "PENDING_WEBHOOK",
        stripeSessionRef: "STRIPE-INT-8841",
        biometricProofTag: "KS-GCM-A1B2C3D4",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reconcile pending webhook to SETTLED with carrierTxnRef
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("txn_ussd_01")
      .update({
        status: "SETTLED",
        carrierTxnRef: "MM-2026-99142",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal state lock: once SETTLED, further updates must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("txn_ussd_01")
      .update({
        status: "CANCELLED",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Invalid negative amount rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("txn_bad_amt")
      .set({
        userId: ALICE_UID,
        merchant: "ELEGANCE_POSSESSIONS",
        flowType: "ONE_TIME_CHECKOUT",
        railType: "VISA",
        currency: "USD",
        amountMinorUnits: -100,
        amountDisplay: "USD -1.00",
        description: "Negative",
        status: "SETTLED",
        stripeSessionRef: "STRIPE-INT-9999",
        biometricProofTag: "KS-GCM-A1B2C3D4",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("PatronSubscription and RecoveryTicket lifecycle + terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 6000);

  // Create Mpelembe Media subscription
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_01")
      .set({
        userId: ALICE_UID,
        merchant: "MPELEMBE_MEDIA",
        planName: "Mpelembe Media Monthly Pass",
        billingCycle: "MONTHLY",
        currency: "USD",
        amountDisplay: "USD 12.00",
        railType: "VISA",
        renewalMode: "AUTO_TOKENIZED",
        status: "ACTIVE",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cancel subscription -> succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_01")
      .update({
        status: "CANCELLED",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal state lock: CANCELLED subscription cannot be modified
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_01")
      .update({
        status: "ACTIVE",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Create Recovery Ticket
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recovery_tickets")
      .doc("rec_01")
      .set({
        userId: ALICE_UID,
        symptomKey: "DEBITED_PENDING",
        merchant: "ELEGANCE_POSSESSIONS",
        railType: "MTN_MOMO",
        currency: "ZMW",
        sessionRef: "STRIPE-INT-8841",
        carrierSmsRef: "MM-2026-99142",
        escalationBody: "URGENT — DEBITED BUT UNCONFIRMED for STRIPE-INT-8841.",
        status: "OPEN",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Resolve ticket -> succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recovery_tickets")
      .doc("rec_01")
      .update({
        status: "RESOLVED",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal state lock: RESOLVED ticket cannot be reopened
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recovery_tickets")
      .doc("rec_01")
      .update({
        status: "OPEN",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});
