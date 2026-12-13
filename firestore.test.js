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

test("Taste Club: food_spots, food_lists, followed_foodies, and community taste_feed rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // Unauthenticated denied on taste_feed and personal food_spots
  await assertFails(unauthDb.collection("taste_feed").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("food_spots").get()
  );

  // Alice creates a ranked food spot
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("food_spots")
      .doc("spot_1")
      .set({
        userId: ALICE_UID,
        restaurantName: "Rameshwaram Cafe",
        city: "Bengaluru",
        neighborhood: "Indiranagar",
        cuisine: "South Indian",
        visitStatus: "BEEN",
        sentimentTier: "LOVED",
        rankScore: 9.2,
        comparisonsCount: 3,
        signatureDishes: ["Ghee Podi Idli", "Garlic Roast Dosa"],
        unfilteredNote: "Crisp edges and fragrant podi; go before 8 PM to skip queues.",
        estimatedCostForTwo: 400,
        sharedToFeed: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject out-of-range rankScore (> 10)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("food_spots")
      .doc("spot_bad")
      .set({
        userId: ALICE_UID,
        restaurantName: "Invalid Rank Spot",
        city: "Hyderabad",
        neighborhood: "Banjara Hills",
        cuisine: "Biryani",
        visitStatus: "BEEN",
        sentimentTier: "LOVED",
        rankScore: 12.5,
        comparisonsCount: 1,
        signatureDishes: [],
        unfilteredNote: "",
        estimatedCostForTwo: 600,
        sharedToFeed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Alice updates rankScore after head-to-head battle
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("food_spots")
      .doc("spot_1")
      .update({
        rankScore: 9.5,
        comparisonsCount: 4,
        updatedAt: pastDate(1000),
      })
  );

  // Bob cannot read Alice's private food_spots or food_lists
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("food_spots").get()
  );

  // Alice creates curated list and follows Bob
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("food_lists")
      .doc("list_1")
      .set({
        userId: ALICE_UID,
        title: "Best Dosa Spots in Bengaluru",
        city: "Bengaluru",
        description: "Crisp butter & podi dosas worth the wait.",
        spotIds: ["spot_1"],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("followed_foodies")
      .doc(BOB_UID)
      .set({
        userId: ALICE_UID,
        targetUid: BOB_UID,
        targetName: "Bob",
        createdAt: created,
      })
  );

  // Alice posts an unfiltered take to taste_feed
  await assertSucceeds(
    aliceDb.collection("taste_feed").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "Ananya",
      restaurantName: "Rameshwaram Cafe",
      city: "Bengaluru",
      cuisine: "South Indian",
      topDish: "Ghee Podi Idli",
      sentimentTier: "LOVED",
      rankScore: 9.5,
      unfilteredNote: "Piping hot ghee podi idli hits every single time.",
      estimatedCostForTwo: 400,
      clinkedByUids: [],
      clinkCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can read taste_feed and Clink (cheer) Alice's post
  await assertSucceeds(bobDb.collection("taste_feed").get());
  await assertSucceeds(
    bobDb.collection("taste_feed").doc("post_1").update({
      clinkedByUids: [BOB_UID],
      clinkCount: 1,
      updatedAt: pastDate(500),
    })
  );

  // Bob CANNOT tamper with Alice's review text or delete Alice's post
  await assertFails(
    bobDb.collection("taste_feed").doc("post_1").update({
      unfilteredNote: "Hacked review",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(bobDb.collection("taste_feed").doc("post_1").delete());

  // Alice can delete her own post
  await assertSucceeds(aliceDb.collection("taste_feed").doc("post_1").delete());
});

test("Food Map coordinates and Subscription Quota security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // Valid lat/lng accepted on food_spots
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("food_spots")
      .doc("spot_geo")
      .set({
        userId: ALICE_UID,
        restaurantName: "CTR Shri Sagar",
        city: "Bengaluru",
        neighborhood: "Malleshwaram",
        cuisine: "South Indian",
        visitStatus: "BEEN",
        sentimentTier: "LOVED",
        rankScore: 9.4,
        comparisonsCount: 2,
        signatureDishes: ["Benne Masala Dosa"],
        unfilteredNote: "Crisp golden butter dosa.",
        estimatedCostForTwo: 250,
        sharedToFeed: false,
        latitude: 12.9983,
        longitude: 77.5694,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Invalid latitude (> 90) rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("food_spots")
      .doc("spot_geo_bad")
      .set({
        userId: ALICE_UID,
        restaurantName: "Bad Lat Spot",
        city: "Bengaluru",
        neighborhood: "",
        cuisine: "Other",
        visitStatus: "BEEN",
        sentimentTier: "FINE",
        rankScore: 6.0,
        comparisonsCount: 0,
        signatureDishes: [],
        unfilteredNote: "",
        estimatedCostForTwo: 300,
        sharedToFeed: false,
        latitude: 145.0,
        longitude: 77.5,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Alice creates her subscription quota doc
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .set({
        userId: ALICE_UID,
        planTier: "FREE",
        billingPeriodKey: "2026-12",
        dailyDateKey: "2026-12-13",
        aiImportsUsedThisMonth: 2,
        aiQueriesUsedThisMonth: 1,
        aiCallsUsedToday: 3,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Alice upgrades planTier and increments usage
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .update({
        planTier: "PLUS_MONTHLY",
        aiImportsUsedThisMonth: 3,
        aiCallsUsedToday: 4,
        updatedAt: pastDate(1000),
      })
  );

  // Reject invalid planTier or negative usage counts
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .update({
        planTier: "UNLIMITED_HACK",
        updatedAt: pastDate(500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .update({
        aiImportsUsedThisMonth: -5,
        updatedAt: pastDate(400),
      })
  );

  // Bob cannot read or mutate Alice's subscription quota
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .update({ planTier: "FREE", updatedAt: pastDate(300) })
  );
});

test("Taste Feed photos, coordinates, and comments subcollection rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // Alice creates a photo-backed community post with map coordinates
  await assertSucceeds(
    aliceDb.collection("taste_feed").doc("post_photo").set({
      userId: ALICE_UID,
      authorName: "Ananya",
      restaurantName: "Vidyarthi Bhavan",
      city: "Bengaluru",
      cuisine: "South Indian",
      topDish: "Masala Dosa",
      sentimentTier: "LOVED",
      rankScore: 9.6,
      unfilteredNote: "Iconic crispy dosa with sagu.",
      estimatedCostForTwo: 300,
      clinkedByUids: [],
      clinkCount: 0,
      latitude: 12.9450,
      longitude: 77.5714,
      photoBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unauthenticated cannot read or write comments
  await assertFails(
    unauthDb.collection("taste_feed").doc("post_photo").collection("comments").get()
  );

  // Bob adds a comment on Alice's post
  await assertSucceeds(
    bobDb
      .collection("taste_feed")
      .doc("post_photo")
      .collection("comments")
      .doc("c_1")
      .set({
        userId: BOB_UID,
        authorName: "Bob",
        text: "Get there before 8 AM on Sundays!",
        createdAt: created,
      })
  );

  // Bob cannot impersonate Alice in a comment
  await assertFails(
    bobDb
      .collection("taste_feed")
      .doc("post_photo")
      .collection("comments")
      .doc("c_fake")
      .set({
        userId: ALICE_UID,
        authorName: "Ananya",
        text: "Spoofed comment",
        createdAt: created,
      })
  );

  // Alice cannot delete Bob's comment, but Bob can delete his own
  await assertFails(
    aliceDb.collection("taste_feed").doc("post_photo").collection("comments").doc("c_1").delete()
  );
  await assertSucceeds(
    bobDb.collection("taste_feed").doc("post_photo").collection("comments").doc("c_1").delete()
  );
});

test("Wellness category and Recurring Bills security rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // WELLNESS core collection, budget, and expense allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("core_wellness").set({
      userId: ALICE_UID,
      name: "Wellness",
      categoryKey: "WELLNESS",
      description: "Fitness, health, skincare & mindfulness",
      customAiInstructions: "Extract routines, studio names, and costs",
      coreCollection: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("budget_wellness").set({
      userId: ALICE_UID,
      category: "WELLNESS",
      allocatedAmount: 3500,
      aiRecommendedAmount: 3000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_wellness").set({
      userId: ALICE_UID,
      title: "Cult.fit Pilates Pack",
      category: "WELLNESS",
      originalAmount: 2200,
      discountAmount: 200,
      finalAmount: 2000,
      appliedCardLabel: "HDFC Bank Millennia",
      planned: false,
      linkedItemId: "",
      merchantName: "Cult.fit",
      note: "Monthly studio membership",
      expenseDateMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Recurring bill create, update, delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring_bills").doc("bill_1").set({
      userId: ALICE_UID,
      title: "Cult.fit Membership",
      category: "WELLNESS",
      amount: 1800,
      dueDayOfMonth: 5,
      merchantName: "Cult.fit",
      active: true,
      lastLoggedMonthKey: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring_bills").doc("bill_1").update({
      lastLoggedMonthKey: "2026-12",
      updatedAt: pastDate(1000),
    })
  );

  // Invalid dueDayOfMonth (> 31) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring_bills").doc("bill_bad").set({
      userId: ALICE_UID,
      title: "Bad Day Bill",
      category: "ESSENTIAL",
      amount: 999,
      dueDayOfMonth: 45,
      merchantName: "ISP",
      active: true,
      lastLoggedMonthKey: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unauthenticated and cross-user denied on recurring_bills
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("recurring_bills").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("recurring_bills").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("recurring_bills").doc("bill_1").delete()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring_bills").doc("bill_1").delete()
  );
});




