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

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users cannot read or write any Trove user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_items").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("card_1")
      .set({
        userId: ALICE_UID,
        bankName: "HDFC Bank",
        cardVariant: "Millennia",
        cardType: "CREDIT",
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("User profile: owner create, partial update, cross-user denial, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ananya",
      email: "ananya@example.com",
      currency: "INR",
      monthlyIncome: 85000,
      essentialExpensesMonthly: 32000,
      reservedSavingsMonthly: 18000,
      contingencyReserve: 10000,
      monthlyBudgetLimit: 25000,
      aiTone: "BALANCED",
      notificationsEnabled: true,
      privacyRedactSensitive: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyIncome: 90000,
      aiTone: "STRICT_SAVER",
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
});

test("Collections & Saved Items: full Kotlin payload parity, multi-entity list, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("collections")
      .doc("col_travel")
      .set({
        userId: ALICE_UID,
        name: "Travel",
        categoryKey: "TRAVEL",
        description: "Trips, stays, and weekend escapes",
        customAiInstructions: "Extract itineraries and budget tiers",
        coreCollection: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_items")
      .doc("item_1")
      .set({
        userId: ALICE_UID,
        title: "Coorg 3-Day Coffee Estate Trip",
        summary: "Weekend escape from Bengaluru with homestay and waterfalls.",
        sourceType: "INSTAGRAM_REEL",
        sourceUrl: "https://instagram.com/reel/abc123",
        rawInputText: "3 days in Coorg under 9000 INR",
        analysisStatus: "ANALYZED",
        accessLimitationNote: "",
        primaryCollectionId: "col_travel",
        primaryCategory: "TRAVEL",
        secondaryCategories: ["FOOD_RECIPES"],
        tags: ["coorg", "weekend", "budget"],
        entities: [
          {
            name: "Abbey Falls",
            entityType: "ATTRACTION",
            detail: "Morning visit recommended",
            locationQuery: "Abbey Falls, Coorg",
            estimatedCost: 150,
            verified: false,
          },
        ],
        estimatedCost: 8500,
        costIsEstimate: true,
        locationName: "Madikeri, Coorg",
        merchantName: "MakeMyTrip",
        ottOrChannel: "",
        actionableSteps: ["Book KSRTC sleeper bus", "Reserve coffee homestay"],
        alternatives: ["Chikmagalur 2-day trip for ₹6,000"],
        ingredients: [],
        preparationSteps: [],
        missingInfoNotes: ["Exact homestay dates not mentioned"],
        costBreakdown: {
          transport: 2200,
          accommodation: 4200,
          food: 2100,
        },
        contentHash: "hash_coorg_1",
        archived: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollection succeeds for owner, fails for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_items").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_items").get()
  );

  // Reject `@DocumentId` id field injection
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("collections")
      .doc("col_bad")
      .set({
        id: "col_bad",
        userId: ALICE_UID,
        name: "Bad",
        categoryKey: "CUSTOM",
        description: "",
        customAiInstructions: "",
        coreCollection: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("collections")
      .doc("col_future")
      .set({
        userId: ALICE_UID,
        name: "Future",
        categoryKey: "CUSTOM",
        description: "",
        customAiInstructions: "",
        coreCollection: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Expenses, Budgets, Savings Goals, Cards, and Calendar Events: parity & safety bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // Expense: planned -> confirmed actual
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        userId: ALICE_UID,
        title: "Myntra Linen Shirt",
        category: "SHOPPING",
        originalAmount: 2000,
        discountAmount: 150,
        finalAmount: 1850,
        appliedCardLabel: "HDFC Bank Millennia",
        planned: true,
        linkedItemId: "item_1",
        merchantName: "Myntra",
        note: "10% instant discount capped at ₹150",
        expenseDateMillis: Date.now(),
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .update({
        planned: false,
        updatedAt: pastDate(1000),
      })
  );

  // Discount cannot exceed originalAmount
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_invalid")
      .set({
        userId: ALICE_UID,
        title: "Invalid Discount",
        category: "SHOPPING",
        originalAmount: 1000,
        discountAmount: 1500,
        finalAmount: 0,
        appliedCardLabel: "",
        planned: true,
        linkedItemId: "",
        merchantName: "Myntra",
        note: "",
        expenseDateMillis: Date.now(),
        createdAt: created,
        updatedAt: created,
      })
  );

  // Card variant (strictly no cardNumber/CVV/PIN)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("card_1")
      .set({
        userId: ALICE_UID,
        bankName: "HDFC Bank",
        cardVariant: "Millennia",
        cardType: "CREDIT",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject storing sensitive cardNumber field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("card_bad")
      .set({
        userId: ALICE_UID,
        bankName: "HDFC Bank",
        cardVariant: "Millennia",
        cardType: "CREDIT",
        cardNumber: "4111111111111111",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Budget, Goal, Calendar Event
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("budget_food")
      .set({
        userId: ALICE_UID,
        category: "FOOD",
        allocatedAmount: 8000,
        aiRecommendedAmount: 7500,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savings_goals")
      .doc("goal_1")
      .set({
        userId: ALICE_UID,
        title: "Goa Trip Fund",
        targetAmount: 30000,
        savedAmount: 12000,
        targetDateLabel: "Dec 2026",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calendar_events")
      .doc("evt_1")
      .set({
        userId: ALICE_UID,
        title: "Street Food Walk at VV Puram",
        category: "STREET_FOOD",
        dateIso: "2026-12-05",
        timeSlot: "18:30",
        locationName: "VV Puram Food Street, Bengaluru",
        estimatedCost: 450,
        linkedItemId: "item_1",
        notes: "Try dosa and holige",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Bob cannot access Alice's cards or expenses
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("calendar_events").get()
  );
});
