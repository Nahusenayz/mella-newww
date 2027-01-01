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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write listings or profiles", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("listings").where("status", "==", "active").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("reports").get());
});

test("Users can manage own profile but cannot read another user's PII or self-verify", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Selamawit",
      storeName: "Selam Store",
      phoneEt: "+251 911 234 567",
      email: "selam@example.com",
      businessAccount: true,
      signupMethod: "both",
      verified: false,
      verificationStatus: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ verified: true, updatedAt: nowPast(500) }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ signupMethod: "invalid", updatedAt: nowPast(500) }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({ email: "selam.shop@example.com", updatedAt: nowPast(500) }));
  await assertFails(
    alice.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      storeName: "Spoof Store",
      verified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Listings: active query succeeds, owner edits allowed, non-owner and self-promote denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  const listingPayload = {
    ownerId: ALICE_UID,
    ownerName: "Selam Store",
    ownerVerified: false,
    categoryKey: "products",
    titleEn: "Yirgacheffe Specialty Roast",
    titleAm: "የይርጋጨፌ ልዩ ቡና",
    descriptionEn: "Single origin beans.",
    descriptionAm: "ነጠላ ምንጭ ቡና።",
    priceEtb: 1450,
    priceUnitEn: "500g",
    priceUnitAm: "500 ግ",
    conditionKey: "new",
    cityEn: "Addis Ababa",
    cityAm: "አዲስ አበባ",
    subCityEn: "Bole",
    subCityAm: "ቦሌ",
    approxLat: 9.0012,
    approxLng: 38.7912,
    locationSource: "gps",
    photoKey: "coffee",
    phoneEt: "+251 911 452 890",
    ratingAvg: 5.0,
    reviewCount: 0,
    promoted: false,
    status: "active",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(alice.collection("listings").doc("lst_1").set(listingPayload));
  await assertFails(
    alice.collection("listings").doc("lst_2").set({ ...listingPayload, promoted: true })
  );
  await assertSucceeds(bob.collection("listings").where("status", "==", "active").get());
  await assertFails(bob.collection("listings").get());
  await assertSucceeds(alice.collection("listings").doc("lst_1").update({ priceEtb: 1600, updatedAt: nowPast(500) }));
  await assertFails(bob.collection("listings").doc("lst_1").update({ priceEtb: 1, updatedAt: nowPast(500) }));
  await assertFails(alice.collection("listings").doc("lst_1").update({ promoted: true, updatedAt: nowPast(500) }));
});

test("Admin (verified email) can feature, verify, pause, delete listings and triage reports", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: "itsnz333@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: "itsnz333@gmail.com",
    email_verified: false,
  }).firestore();
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("lst_1").set({
      ownerId: ALICE_UID,
      ownerName: "Selam Store",
      ownerVerified: false,
      categoryKey: "products",
      titleEn: "Habesha Kemis",
      priceEtb: 9800,
      cityEn: "Addis Ababa",
      subCityEn: "Bole",
      approxLat: 9.0,
      approxLng: 38.78,
      status: "active",
      promoted: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertFails(unverifiedAdmin.collection("reports").get());
  await assertSucceeds(admin.collection("listings").doc("lst_1").update({
    promoted: true,
    ownerVerified: true,
    status: "paused",
    updatedAt: nowPast(500),
  }));

  await assertSucceeds(
    alice.collection("reports").doc("rep_1").set({
      listingId: "lst_1",
      listingTitle: "Habesha Kemis",
      reason: "Price mismatch",
      reporterId: ALICE_UID,
      reporterName: "Selamawit",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(alice.collection("reports").get());
  await assertSucceeds(admin.collection("reports").get());
  await assertSucceeds(admin.collection("reports").doc("rep_1").update({
    status: "resolved",
    updatedAt: nowPast(500),
  }));
  await assertSucceeds(admin.collection("listings").doc("lst_1").delete());
});

test("Favorites and conversations enforce strict isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("favorites").doc("lst_1").set({
      listingId: "lst_1",
      savedAt: ts,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("favorites").get());

  await assertSucceeds(
    alice.collection("conversations").doc("conv_1").set({
      listingId: "lst_1",
      listingTitle: "Test Listing",
      buyerId: ALICE_UID,
      sellerId: BOB_UID,
      participantIds: [ALICE_UID, BOB_UID],
      peerName: "Bob Store",
      peerVerified: false,
      lastMessage: "Hello",
      unreadCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    testEnv.authenticatedContext("eve_999").firestore().collection("conversations").doc("conv_1").get()
  );
});
