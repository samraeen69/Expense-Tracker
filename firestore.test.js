const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_karobar_123";
const BOB_UID = "bob_karobar_456";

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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    fullName: "Samim Shrestha",
    email: "samim@example.com",
    monthlyBudget: 45000,
    seededStarterData: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTxPayload(uid, ts) {
  return {
    userId: uid,
    title: "Himalayan Java & Chiya",
    amount: 2850,
    type: "EXPENSE",
    category: "FOOD",
    note: "Coffee & momo in Patan",
    timestamp: Date.now() - 5000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validGoalPayload(uid, ts) {
  return {
    userId: uid,
    title: "Annapurna Base Camp Trek",
    targetAmount: 45000,
    savedAmount: 28500,
    iconName: "mountain",
    deadlineLabel: "Autumn Season",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write profiles, transactions, or goals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set(validTxPayload(ALICE_UID, ts))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set(validGoalPayload(ALICE_UID, ts))
  );
});

test("UserProfile: owner can create, read, and update; shadow/ghost fields and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing /users is forbidden (PII protection)
  await assertFails(aliceDb.collection("users").get());

  // Partial profile update matching Kotlin repository updateProfile()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Samim K.",
      monthlyBudget: 60000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Transactions: owner create, list query, partial update, delete succeed; invalid payloads & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty list query on user-scoped subcollection succeeds (no existing() access in allow list)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").orderBy("timestamp", "desc").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set(validTxPayload(ALICE_UID, created))
  );

  // Partial update mirroring Kotlin saveTransaction(existingId = ...)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      title: "Himalayan Java Patan",
      amount: 3100,
      type: "EXPENSE",
      category: "FOOD",
      note: "Updated note",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_id").set({
      id: "tx_bad_id",
      ...validTxPayload(ALICE_UID, created),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future").set(
      validTxPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject invalid amount or enum type
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_zero").set({
      ...validTxPayload(ALICE_UID, created),
      amount: 0,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_type").set({
      ...validTxPayload(ALICE_UID, created),
      type: "TRANSFER",
    })
  );

  // Reject cross-user list, get, update, delete
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete());
});

test("SavingsGoals: owner create, deposit update, list query, delete succeed; invalid payloads & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").orderBy("createdAt", "desc").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set(validGoalPayload(ALICE_UID, created))
  );

  // Partial deposit update mirroring Kotlin depositToGoal()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      savedAmount: 31500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative savedAmount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      savedAmount: -100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").delete());
});

function validReminderPayload(uid, ts) {
  return {
    userId: uid,
    title: "Monthly Bachat Deposit",
    note: "Transfer Rs. 5,000 to Emergency Fund",
    amount: 5000,
    triggerAtMillis: Date.now() + 3600000,
    repeatInterval: "MONTHLY",
    category: "SAVINGS",
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Reminders: owner create, list, toggle, delete succeed; unauth, invalid payloads & cross-user fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reminders").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set(validReminderPayload(ALICE_UID, created))
  );

  // Empty list query for owner succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").orderBy("triggerAtMillis", "asc").get()
  );

  // Owner create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set(validReminderPayload(ALICE_UID, created))
  );

  // Owner toggle active state succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid repeatInterval enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_bad_repeat").set({
      ...validReminderPayload(ALICE_UID, created),
      repeatInterval: "HOURLY",
    })
  );

  // Reject invalid category enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_bad_cat").set({
      ...validReminderPayload(ALICE_UID, created),
      category: "CRYPTO",
    })
  );

  // Reject cross-user list, get, update, delete
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").delete());
});

function validUdharoPayload(uid, ts) {
  return {
    userId: uid,
    personName: "Aarav Shrestha",
    amount: 3500,
    direction: "LENT",
    note: "Pokhara bus tickets split",
    timestamp: Date.now() - 5000,
    settled: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Udharo: owner create, list, settle, delete succeed; unauth, invalid payloads & cross-user fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("udharo").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").set(validUdharoPayload(ALICE_UID, created))
  );

  // Empty list query for owner succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").orderBy("timestamp", "desc").get()
  );

  // Owner create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").set(validUdharoPayload(ALICE_UID, created))
  );

  // Owner record partial payment succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").update({
      paidAmount: 1500,
      loggedToLedger: true,
      settled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject paidAmount exceeding total amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").update({
      paidAmount: 4000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner mark settled succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").update({
      settled: true,
      paidAmount: 3500,
      loggedToLedger: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid direction enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_bad_dir").set({
      ...validUdharoPayload(ALICE_UID, created),
      direction: "GIFT",
    })
  );

  // Reject zero or negative amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_zero").set({
      ...validUdharoPayload(ALICE_UID, created),
      amount: 0,
    })
  );

  // Reject cross-user list, get, update, delete
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("udharo").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("udharo").doc("udh_1").delete());
});

function validRecurringPayload(uid, ts) {
  return {
    userId: uid,
    title: "WorldLink Fiber",
    amount: 1650,
    type: "EXPENSE",
    category: "RENT",
    dayOfMonth: 5,
    note: "Monthly home internet",
    active: true,
    lastLoggedMonthKey: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("RecurringItems: owner create, list, toggle, mark logged, edit, delete succeed; unauth, invalid payloads & cross-user fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("recurring").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_1").set(validRecurringPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring").orderBy("dayOfMonth", "asc").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_1").set(validRecurringPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_1").update({
      lastLoggedMonthKey: "BS-2083-08",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid dayOfMonth
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_bad_day").set({
      ...validRecurringPayload(ALICE_UID, created),
      dayOfMonth: 35,
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurring").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_1").delete());

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("recurring").doc("rec_1").delete());
});

function validCategoryBudgetPayload(uid, ts) {
  return {
    userId: uid,
    category: "FOOD",
    limitAmount: 12000,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("CategoryBudgets: owner create, list, update, delete succeed; unauth, invalid payloads & cross-user fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("FOOD").set(validCategoryBudgetPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("FOOD").set(validCategoryBudgetPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("FOOD").update({
      limitAmount: 15000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("INVALID").set({
      ...validCategoryBudgetPayload(ALICE_UID, created),
      category: "INVALID_CAT",
    })
  );

  // Reject zero limitAmount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("RENT").set({
      ...validCategoryBudgetPayload(ALICE_UID, created),
      category: "RENT",
      limitAmount: 0,
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("FOOD").delete());

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("categoryBudgets").doc("FOOD").delete());
});

function validFeedbackPayload(uid, ts) {
  return {
    userId: uid,
    userName: "Alice Gurung",
    rating: 5,
    helpfulness: "VERY_HELPFUL",
    category: "IDEA",
    message: "Love the Bikram Sambat calendar and Rs. 1000 banknote look!",
    email: "alice@example.com",
    appVersion: "1.0",
    createdAt: ts,
  };
}

test("Feedback: authenticated users can submit; only verified admin can list/delete; spoofing & edits fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const fakeAdminDb = testEnv.authenticatedContext("spoof_uid", { email: "samraeen69@gmail.com", email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", { email: "samraeen69@gmail.com", email_verified: true }).firestore();
  const created = new Date(Date.now() - 5000);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("feedback").get());
  await assertFails(unauthDb.collection("feedback").doc("fb_unauth").set(validFeedbackPayload(ALICE_UID, created)));

  // Authenticated user submits valid feedback
  await assertSucceeds(aliceDb.collection("feedback").doc("fb_1").set(validFeedbackPayload(ALICE_UID, created)));

  // Author can read own submission, cannot list all feedback, cannot edit or delete
  await assertSucceeds(aliceDb.collection("feedback").doc("fb_1").get());
  await assertFails(aliceDb.collection("feedback").get());
  await assertFails(aliceDb.collection("feedback").doc("fb_1").update({ rating: 1 }));
  await assertFails(aliceDb.collection("feedback").doc("fb_1").delete());

  // Other regular user cannot read Alice's feedback or list collection
  await assertFails(bobDb.collection("feedback").doc("fb_1").get());
  await assertFails(bobDb.collection("feedback").get());

  // User cannot spoof another userId or invalid rating/category
  await assertFails(
    aliceDb.collection("feedback").doc("fb_spoof").set(validFeedbackPayload(BOB_UID, created))
  );
  await assertFails(
    aliceDb.collection("feedback").doc("fb_bad_rating").set({
      ...validFeedbackPayload(ALICE_UID, created),
      rating: 6,
    })
  );
  await assertFails(
    aliceDb.collection("feedback").doc("fb_bad_cat").set({
      ...validFeedbackPayload(ALICE_UID, created),
      category: "SPAM",
    })
  );

  // Unverified email claiming admin address is denied
  await assertFails(fakeAdminDb.collection("feedback").get());
  await assertFails(fakeAdminDb.collection("feedback").doc("fb_1").delete());

  // Verified admin can list ordered feedback, inspect any feedback, and delete
  await assertSucceeds(adminDb.collection("feedback").orderBy("createdAt", "desc").get());
  await assertSucceeds(adminDb.collection("feedback").doc("fb_1").get());
  await assertSucceeds(adminDb.collection("feedback").doc("fb_1").delete());
});

