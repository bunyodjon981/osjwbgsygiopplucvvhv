const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "bunyodjon888umaraliyev@gmail.com";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminCtx() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedAdminSpoofCtx() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("restaurants").get());
  await assertFails(db.collection("promos").get());
  await assertFails(db.collection("notifications").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("orders").where("userId", "==", ALICE_UID).get());
});

test("User profile enforces owner/admin PII isolation and blocks self-assigned role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phone: "+998901234567",
      addressLabel: "Uy",
      addressStreet: "Amir Temur 10",
      onboardingComplete: true,
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost role/isAdmin field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      onboardingComplete: false,
      notificationsEnabled: true,
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Owner partial update allowed (including location, language, favorites)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+998909998877",
      addressLat: 41.3111,
      addressLon: 69.2797,
      languageCode: "uz",
      favoriteIds: ["r_osh", "r_pizza"],
      updatedAt: pastDate(1000),
    })
  );
  // Reject invalid latitude
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      addressLat: 120.0,
      updatedAt: pastDate(800),
    })
  );
  // Owner cannot mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  // Admin can list users
  await assertSucceeds(adminCtx().collection("users").get());
  // Non-admin cannot list users
  await assertFails(aliceDb.collection("users").get());
});

test("Email spoofing with email_verified=false is rejected for admin ops", async () => {
  const spoofDb = unverifiedAdminSpoofCtx();
  const now = pastDate();
  await assertFails(
    spoofDb.collection("promos").doc("p_spoof").set({
      code: "FAKE99",
      title: "Fake promo",
      description: "Spoof",
      discountType: "FIXED",
      discountValue: 99000,
      minOrder: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Restaurants and dishes: admin CRUD succeeds, regular user write/delete denied", async () => {
  const adminDb = adminCtx();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  const restPayload = {
    name: "Max Way",
    cuisine: "Fastfud, Halol",
    categoryIds: ["burger", "lavash"],
    rating: 4.7,
    reviewCount: 1240,
    etaMin: 20,
    etaMax: 30,
    distanceKm: "1.1 km",
    deliveryFee: 0,
    freeDeliveryFrom: 60000,
    minOrder: 25000,
    discountPercent: 30,
    promoBadgeAmount: "-30%",
    open247: true,
    hasPickup: true,
    ultima: false,
    address: "Amir Temur 15",
    workingHours: "24/7",
    imageKey: "burger",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("restaurants").doc("r_maxway").set(restPayload));
  await assertSucceeds(adminDb.collection("restaurants").doc("r_maxway").set(restPayload));
  await assertSucceeds(aliceDb.collection("restaurants").get());

  // Dish CRUD
  const dishPayload = {
    restaurantId: "r_maxway",
    category: "Burgerlar",
    name: "Club Sandwich",
    description: "Tovuq, pishloq va kartoshka fri",
    price: 38000,
    weight: "320 g",
    calories: "580 kkal",
    imageKey: "burger",
    popular: true,
    likePercent: 95,
    likeCount: 300,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    adminDb.collection("restaurants").doc("r_maxway").collection("dishes").doc("d_1").set(dishPayload)
  );
  await assertFails(
    aliceDb.collection("restaurants").doc("r_maxway").collection("dishes").doc("d_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("restaurants").doc("r_maxway").collection("dishes").get()
  );
  await assertSucceeds(
    adminDb.collection("restaurants").doc("r_maxway").collection("dishes").doc("d_1").delete()
  );
  await assertSucceeds(adminDb.collection("restaurants").doc("r_maxway").delete());
});

test("Promo codes and broadcast notifications: admin creates/deletes, customers read", async () => {
  const adminDb = adminCtx();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    adminDb.collection("promos").doc("promo_borrason").set({
      code: "BORRASON",
      title: "-25 000 so'm chegirma",
      description: "70 000 so'mdan buyurtmalarga",
      discountType: "FIXED",
      discountValue: 25000,
      minOrder: 70000,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("promos").get());
  await assertFails(aliceDb.collection("promos").doc("promo_borrason").delete());

  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_1").set({
      title: "Yangi aksiya!",
      body: "Bugun barcha restoranlarga -30% chegirma.",
      promoCode: "BORRASON",
      targetSegment: "ALL",
      createdBy: ADMIN_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").get());
  await assertFails(
    aliceDb.collection("notifications").doc("notif_2").set({
      title: "Spam",
      body: "Spam",
      targetSegment: "ALL",
      createdBy: ALICE_UID,
      createdAt: now,
    })
  );
});

test("Orders enforce ownership, filtered queries, initial stage, and admin stage updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminCtx();
  const now = pastDate();

  const orderPayload = {
    userId: ALICE_UID,
    userName: "Alice",
    userPhone: "+998901234567",
    restaurantId: "r_maxway",
    restaurantName: "Max Way",
    imageKey: "burger",
    itemsSummary: "1× Club Sandwich",
    itemsCount: 1,
    totalAmount: 38000,
    addressLabel: "Uy • Amir Temur 10",
    paymentLabel: "Click / Payme",
    stage: "CONFIRMED",
    userRating: 0,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(orderPayload));
  // Cannot create future timestamp
  await assertFails(
    aliceDb.collection("orders").doc("ord_future").set({
      ...orderPayload,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Filtered query allowed for owner, unfiltered denied for non-admin
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Customer cannot self-advance order stage
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      stage: "DELIVERED",
      active: false,
      updatedAt: pastDate(1000),
    })
  );

  // Admin can advance stage to DELIVERED
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      stage: "DELIVERED",
      active: false,
      updatedAt: pastDate(1000),
    })
  );

  // After delivery, owner can rate the order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      userRating: 5,
      updatedAt: pastDate(500),
    })
  );
});

test("App settings (Telegram bot config) is strictly admin-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofDb = unverifiedAdminSpoofCtx();
  const adminDb = adminCtx();
  const ref = (db) => db.collection("app_settings").doc("telegram_bot");
  const now = pastDate();

  const validPayload = {
    botToken: "123456789:TEST_PLACEHOLDER_TOKEN_VALUE",
    botUsername: "borrason_test_bot",
    enabled: true,
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  // Unauthenticated, normal user, and unverified admin email spoof must fail
  await assertFails(ref(unauthDb).get());
  await assertFails(ref(aliceDb).get());
  await assertFails(ref(spoofDb).get());
  await assertFails(ref(unauthDb).set(validPayload));
  await assertFails(ref(aliceDb).set(validPayload));
  await assertFails(ref(spoofDb).set(validPayload));

  // Verified admin succeeds with valid payload
  await assertSucceeds(ref(adminDb).set(validPayload));
  await assertSucceeds(ref(adminDb).get());

  // Reject spoofed updatedBy or unexpected extra fields even for admin
  await assertFails(
    ref(adminDb).set({
      ...validPayload,
      updatedBy: ALICE_UID,
    })
  );
  await assertFails(
    ref(adminDb).set({
      ...validPayload,
      extraField: "disallowed",
    })
  );

  // Normal user still cannot read after creation
  await assertFails(ref(aliceDb).get());
  await assertFails(ref(aliceDb).delete());
  await assertSucceeds(ref(adminDb).delete());
});

test("Store config (zones, closed vendors, pickup info): signed-in read, admin-only write", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofDb = unverifiedAdminSpoofCtx();
  const adminDb = adminCtx();
  const ref = (db) => db.collection("store_config").doc("public_config");
  const now = pastDate();

  const validConfig = {
    deliveryZonesJson: '[{"id":"z1","name":"Toshkent","lat":41.31,"lon":69.27,"radiusKm":15}]',
    closedVendorIds: ["v_1"],
    supportPhone: "+998901234567",
    serviceFeePercent: 0,
    minOrderDefault: 20000,
    pickupAddress: "Amir Temur 10",
    pickupHours: "09:00 - 22:00",
    pickupPhone: "+998901234567",
    pickupInstructions: "Kirish oldida kuting",
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  await assertFails(ref(unauthDb).get());
  await assertFails(ref(aliceDb).set(validConfig));
  await assertFails(ref(spoofDb).set(validConfig));

  await assertSucceeds(ref(adminDb).set(validConfig));
  await assertSucceeds(ref(aliceDb).get());

  await assertFails(ref(adminDb).set({ ...validConfig, updatedBy: ALICE_UID }));
  await assertFails(ref(adminDb).set({ ...validConfig, extraKey: true }));
  await assertFails(ref(aliceDb).delete());
  await assertSucceeds(ref(adminDb).delete());
});

test("Dynamic primary admin: first verified claim locks permanently and supports transfer", async () => {
  const firstUid = "first_admin_uid";
  const firstEmail = "myshop@gmail.com";
  const secondUid = "second_admin_uid";
  const secondEmail = "newowner@gmail.com";
  const now = pastDate();

  const firstDb = testEnv.authenticatedContext(firstUid, { email: firstEmail, email_verified: true }).firestore();
  const secondDb = testEnv.authenticatedContext(secondUid, { email: secondEmail, email_verified: true }).firestore();
  const spoofSecondDb = testEnv.authenticatedContext("spoof_2", { email: secondEmail, email_verified: false }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();

  // Standalone /admins/{uid} create without primary lock must fail
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@gmail.com",
      displayName: "Alice",
      isPrimary: true,
      addedAt: now,
    })
  );

  // First verified account atomically claims /admin_config/primary + /admins/{uid}
  const claimBatch = firstDb.batch();
  claimBatch.set(firstDb.collection("admin_config").doc("primary"), {
    uid: firstUid,
    email: firstEmail,
    displayName: "Shop Owner",
    claimedAt: now,
    updatedAt: now,
  });
  claimBatch.set(firstDb.collection("admins").doc(firstUid), {
    uid: firstUid,
    email: firstEmail,
    displayName: "Shop Owner",
    isPrimary: true,
    addedAt: now,
  });
  await assertSucceeds(claimBatch.commit());

  // First admin can now create promos and list users
  await assertSucceeds(firstDb.collection("users").get());
  await assertSucceeds(
    firstDb.collection("promos").doc("p_dyn").set({
      code: "FIRST",
      title: "First admin promo",
      description: "Works",
      discountType: "FIXED",
      discountValue: 10000,
      minOrder: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another user CANNOT overwrite /admin_config/primary or read it or add self to /admins
  await assertFails(aliceDb.collection("admin_config").doc("primary").get());
  await assertFails(
    aliceDb.collection("admin_config").doc("primary").set({
      uid: ALICE_UID,
      email: "alice@gmail.com",
      displayName: "Hacker",
      claimedAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@gmail.com",
      displayName: "Hacker",
      isPrimary: false,
      addedAt: now,
    })
  );

  // Primary admin transfers / updates primary admin email to newowner@gmail.com
  await assertSucceeds(
    firstDb.collection("admin_config").doc("primary").update({
      uid: "",
      email: secondEmail,
      displayName: "New Owner",
      updatedAt: pastDate(500),
    })
  );

  // Unverified spoof of newowner@gmail.com MUST be denied
  await assertFails(spoofSecondDb.collection("users").get());

  // Verified newowner@gmail.com immediately has admin rights and persists /admins/{secondUid}
  await assertSucceeds(secondDb.collection("users").get());
  await assertSucceeds(
    secondDb.collection("admins").doc(secondUid).set({
      uid: secondUid,
      email: secondEmail,
      displayName: "New Owner",
      isPrimary: true,
      addedAt: pastDate(200),
    })
  );
  // Deleting /admin_config/primary is always forbidden
  await assertFails(secondDb.collection("admin_config").doc("primary").delete());
});

test("Telegram coordinator lease and phoneHash sessions enforce zero-conflict leader rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const coordRef = (db) => db.collection("telegram_verify").doc("coordinator");
  const sessionCode = "br_testcode999";
  const sessRef = (db) => db.collection("telegram_verify_sessions").doc(sessionCode);
  const now = pastDate();
  const futureLease = Date.now() + 20000;
  const fakeHash = "a".repeat(64);

  // Unauthenticated denied
  await assertFails(coordRef(unauthDb).get());
  await assertFails(sessRef(unauthDb).get());

  // Alice claims leader lease
  await assertSucceeds(
    coordRef(aliceDb).set({
      leaseOwnerId: ALICE_UID,
      leaseExpiresAtMs: futureLease,
      lastOffset: 100,
      updatedAt: now,
    })
  );

  // Bob CANNOT steal active lease
  await assertFails(
    coordRef(bobDb).update({
      leaseOwnerId: BOB_UID,
      leaseExpiresAtMs: futureLease + 5000,
      lastOffset: 100,
      updatedAt: pastDate(1000),
    })
  );

  // Alice CANNOT rewind offset backwards
  await assertFails(
    coordRef(aliceDb).update({
      leaseOwnerId: ALICE_UID,
      leaseExpiresAtMs: futureLease,
      lastOffset: 50,
      updatedAt: pastDate(1000),
    })
  );

  // Bob creates his own verification session with SHA-256 phoneHash
  await assertSucceeds(
    sessRef(bobDb).set({
      sessionCode,
      userId: BOB_UID,
      phoneHash: fakeHash,
      language: "uz",
      status: "waiting",
      botStarted: false,
      boundChatId: 0,
      telegramUserName: "",
      mismatchWarning: "",
      expiresAtMs: Date.now() + 300000,
      updatedAt: now,
    })
  );

  // Active leader (Alice) CAN update Bob's session to verified
  await assertSucceeds(
    sessRef(aliceDb).update({
      status: "verified",
      botStarted: true,
      boundChatId: 123456789,
      telegramUserName: "Bob",
      mismatchWarning: "",
      updatedAt: pastDate(500),
    })
  );

  // Alice releases lease cleanly (leaseExpiresAtMs = 0), advancing offset monotonically
  await assertSucceeds(
    coordRef(aliceDb).update({
      leaseOwnerId: ALICE_UID,
      leaseExpiresAtMs: 0,
      lastOffset: 105,
      updatedAt: pastDate(200),
    })
  );

  // Now Bob CAN take over expired/released lease with monotonic offset
  await assertSucceeds(
    coordRef(bobDb).update({
      leaseOwnerId: BOB_UID,
      leaseExpiresAtMs: futureLease,
      lastOffset: 106,
      updatedAt: pastDate(100),
    })
  );

  // Owner (Bob) can delete his finished session
  await assertSucceeds(sessRef(bobDb).delete());
});


