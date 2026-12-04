const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_miner_123";
const BOB_UID = "bob_miner_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Miner",
    email: "alice@example.com",
    planId: "FREE",
    hashRateHs: 80,
    btcBalance: 0.0,
    totalMinedBtc: 0.0,
    totalWithdrawnBtc: 0.0,
    miningActive: true,
    savedWalletAddress: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validWithdrawalPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    walletAddress: "bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh",
    addressType: "BTC Bech32",
    amountBtc: 0.00005,
    feeBtc: 0.0000005,
    netBtc: 0.0000495,
    planAtWithdrawal: "FREE",
    txHash: "tx_btc_9a8f12c4d8e3b7a1",
    status: "CONFIRMED",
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

test("Unauthenticated user cannot read or write miner profiles or withdrawals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
});

test("Owner can create Free 80 H/s profile, sync mining, upgrade to Premium 1250 H/s, and withdraw", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create Free plan profile (80 H/s)
  await assertSucceeds(aliceRef.set(validProfilePayload(ALICE_UID)));

  // Sync mining progress
  await assertSucceeds(
    aliceRef.update({
      btcBalance: 0.0001,
      totalMinedBtc: 0.0001,
      miningActive: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Upgrade to Premium plan (1250 H/s)
  await assertSucceeds(
    aliceRef.update({
      planId: "PREMIUM",
      hashRateHs: 1250,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Create withdrawal record & deduct balance
  const withdrawalRef = aliceRef.collection("withdrawals").doc("wd_001");
  await assertSucceeds(
    withdrawalRef.set(
      validWithdrawalPayload(ALICE_UID, {
        planAtWithdrawal: "PREMIUM",
        feeBtc: 0.0,
        netBtc: 0.00005,
      })
    )
  );
  await assertSucceeds(
    aliceRef.update({
      btcBalance: 0.00005,
      totalWithdrawnBtc: 0.00005,
      savedWalletAddress: "bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // List withdrawals on user-scoped subcollection succeeds
  await assertSucceeds(aliceRef.collection("withdrawals").get());
});

test("Reject invalid hashrate/plan mismatch, ghost fields, future timestamps, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject FREE plan with spoofed 1250 H/s or legacy 25 H/s on new profile creation
  await assertFails(
    aliceRef.set(validProfilePayload(ALICE_UID, { planId: "FREE", hashRateHs: 1250 }))
  );
  await assertFails(
    aliceRef.set(validProfilePayload(ALICE_UID, { planId: "FREE", hashRateHs: 25 }))
  );

  // Reject ghost `id` field
  await assertFails(
    aliceRef.set(validProfilePayload(ALICE_UID, { id: ALICE_UID }))
  );

  // Create valid profile first
  await assertSucceeds(aliceRef.set(validProfilePayload(ALICE_UID)));

  // Reject immutable createdAt mutation
  await assertFails(
    aliceRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceRef.update({
      btcBalance: 0.0002,
      totalMinedBtc: 0.0002,
      miningActive: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice profile or withdrawals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_alice_1")
      .set(validWithdrawalPayload(ALICE_UID))
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      planId: "PREMIUM",
      hashRateHs: 1250,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_bob_forged")
      .set(validWithdrawalPayload(BOB_UID))
  );
});

test("Confirmed withdrawal cannot be updated or deleted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(aliceRef.set(validProfilePayload(ALICE_UID)));

  const wdRef = aliceRef.collection("withdrawals").doc("wd_locked");
  await assertSucceeds(wdRef.set(validWithdrawalPayload(ALICE_UID, { status: "CONFIRMED" })));

  await assertFails(
    wdRef.update({
      status: "PROCESSING",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(wdRef.delete());
});
