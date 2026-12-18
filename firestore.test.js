const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_other_2";
const ADMIN_UID = "admin_user_0";
const ADMIN_EMAIL = "upendrancr01@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validBookingPayload(customerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    customerId,
    customerName: "Aarav Sharma",
    customerPhone: "9876543210",
    customerAddress: "B-42, Sector 15, Noida",
    customerLandmark: "Near Metro Gate 2",
    customerLat: 28.5852,
    customerLng: 77.3112,
    applianceType: "WASHING_MACHINE",
    issueDescription: "Spin drum not rotating and water drain slow",
    scheduledDate: "2026-12-18",
    timeSlot: "10:00 AM - 11:00 AM",
    status: "BOOKED",
    visitCharge: 269,
    serviceCharge: 369,
    partsCharge: 0,
    extraWorkCharge: 0,
    partsNotes: "",
    totalAmount: 638,
    paymentStatus: "PENDING",
    paymentMethod: "UPI",
    paymentRef: "",
    warrantyDays: 90,
    technicianOwnerId: "",
    assignedTechName: "Rakesh Kumar",
    assignedTechPhone: "+91 98110 22334",
    techLat: 28.575,
    techLng: 77.302,
    rating: 0,
    reviewText: "",
    reviewTags: [],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validUserPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    displayName: "Aarav Sharma",
    email: "aarav@example.com",
    phone: "9876543210",
    phoneVerified: true,
    preferredLanguage: "HI",
    savedAddress: "B-42, Sector 15, Noida",
    savedLat: 28.5852,
    savedLng: 77.3112,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validNotificationPayload(recipientId, senderId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    recipientId,
    senderId,
    bookingId: "booking_1",
    titleEn: "Booking Confirmed",
    titleHi: "बुकिंग कन्फर्म हो गई",
    bodyEn: "Your technician will arrive in your 10 AM - 11 AM slot.",
    bodyHi: "तकनीशियन आपके 10 AM - 11 AM स्लॉट में पहुँचेंगे।",
    category: "BOOKING_UPDATE",
    readFlag: false,
    createdAt: now,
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

test("Unauthenticated access is denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("technicians").get());
  await assertFails(unauthDb.collection("notifications").get());
  await assertFails(
    unauthDb.collection("bookings").doc("b1").set(validBookingPayload(ALICE_UID))
  );
});

test("User profile isolation: owner succeeds, cross-user fails, immutable email blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "EN",
      phoneVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable email update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "spoof@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" })
  );
});

test("Booking create, filtered list, payment, tech workflow, terminal locking, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid booking create succeeds
  await assertSucceeds(
    aliceDb.collection("bookings").doc("b1").set(validBookingPayload(ALICE_UID))
  );

  // Tampered visitCharge rejected
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("b2")
      .set(validBookingPayload(ALICE_UID, { visitCharge: 0 }))
  );

  // Extra @DocumentId 'id' key rejected
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("b3")
      .set(validBookingPayload(ALICE_UID, { id: "b3" }))
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("b4")
      .set(
        validBookingPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("bookings").where("customerId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("bookings").get());

  // Cross-user read and update denied
  await assertFails(bobDb.collection("bookings").doc("b1").get());
  await assertFails(
    bobDb.collection("bookings").doc("b1").update({
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Payment update succeeds
  await assertSucceeds(
    aliceDb.collection("bookings").doc("b1").update({
      paymentStatus: "PAID",
      paymentMethod: "UPI",
      paymentRef: "UPI_12345",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Review before completion denied
  await assertFails(
    aliceDb.collection("bookings").doc("b1").update({
      rating: 5,
      reviewText: "Great",
      reviewTags: ["Punctual"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tech claim -> progress -> complete
  await assertSucceeds(
    aliceDb.collection("bookings").doc("b1").update({
      technicianOwnerId: ALICE_UID,
      assignedTechName: "Rakesh Kumar",
      assignedTechPhone: "+91 98110 22334",
      techLat: 28.578,
      techLng: 77.305,
      status: "ASSIGNED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    aliceDb.collection("bookings").doc("b1").update({
      status: "COMPLETED",
      partsCharge: 450,
      extraWorkCharge: 150,
      partsNotes: "Drain pump filter replaced",
      totalAmount: 1238,
      completedAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Terminal state locking: cannot revert COMPLETED back to BOOKED
  await assertFails(
    aliceDb.collection("bookings").doc("b1").update({
      status: "BOOKED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Rating succeeds once COMPLETED
  await assertSucceeds(
    aliceDb.collection("bookings").doc("b1").update({
      rating: 5,
      reviewText: "Quick repair and 90-day warranty card given!",
      reviewTags: ["Punctual", "Clean Work"],
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Admin access: verified admin email succeeds, spoofed unverified email denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("bookings")
      .doc("alice_b1")
      .set(validBookingPayload(ALICE_UID));
  });

  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(spoofedAdminDb.collection("bookings").get());

  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(realAdminDb.collection("bookings").get());
  await assertSucceeds(
    realAdminDb.collection("bookings").doc("alice_b1").update({
      status: "ASSIGNED",
      assignedTechName: "Suresh Verma",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Admin can send push notification to Alice
  await assertSucceeds(
    realAdminDb
      .collection("notifications")
      .doc("notif_admin_1")
      .set(validNotificationPayload(ALICE_UID, ADMIN_UID))
  );
});

test("Notifications: recipient scoped queries and readFlag toggle", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("notifications")
      .doc("n1")
      .set(validNotificationPayload(ALICE_UID, ALICE_UID))
  );

  await assertSucceeds(
    aliceDb
      .collection("notifications")
      .where("recipientId", "==", ALICE_UID)
      .get()
  );
  await assertFails(bobDb.collection("notifications").doc("n1").get());
  await assertSucceeds(
    aliceDb.collection("notifications").doc("n1").update({ readFlag: true })
  );
});
