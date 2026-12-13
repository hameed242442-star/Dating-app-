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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("companion_profiles")
      .where("discoverable", "==", true)
      .where("registrationStatus", "==", "ACTIVE")
      .get()
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookings").get());
});

test("User account & 500 registration pass: owner CRUD, fee lock, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid create with 500 registration fee
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      gender: "Girl",
      lookingFor: "Boy",
      age: 24,
      city: "Mumbai",
      bio: "Love coffee dates and deep chats.",
      registrationFee: 500,
      registrationStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject wrong registration fee (must be 500 for everyone)
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      gender: "Boy",
      lookingFor: "Girl",
      age: 26,
      city: "Delhi",
      bio: "Trying to bypass fee",
      registrationFee: 0,
      registrationStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Activate 500 registration pass
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      registrationStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked (PII protection)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future edit",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Public companion_profiles: requires ACTIVE 500 registration and filtered query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice cannot publish before registrationStatus is ACTIVE
  await aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    gender: "Girl",
    lookingFor: "Boy",
    age: 24,
    city: "Mumbai",
    bio: "Warm coffee enthusiast.",
    registrationFee: 500,
    registrationStatus: "PENDING",
    createdAt: now,
    updatedAt: now,
  });

  await assertFails(
    aliceDb.collection("companion_profiles").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      age: 24,
      gender: "Girl",
      lookingFor: "Boy",
      vibeTag: "Coffee & Deep Chats",
      bio: "Looking for thoughtful weekend hangouts.",
      city: "Mumbai",
      hourlyRate: 500,
      interests: ["Coffee", "Music"],
      discoverable: true,
      registrationStatus: "ACTIVE",
      avatarKey: "girl_maya",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Activate Alice's 500 registration pass, then publish card
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      registrationStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("companion_profiles").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      age: 24,
      gender: "Girl",
      lookingFor: "Boy",
      vibeTag: "Coffee & Deep Chats",
      bio: "Looking for thoughtful weekend hangouts.",
      city: "Mumbai",
      hourlyRate: 500,
      interests: ["Coffee", "Music"],
      discoverable: true,
      registrationStatus: "ACTIVE",
      avatarKey: "girl_maya",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered Kotlin query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb
      .collection("companion_profiles")
      .where("discoverable", "==", true)
      .where("registrationStatus", "==", "ACTIVE")
      .get()
  );
  await assertFails(bobDb.collection("companion_profiles").get());

  // Bob cannot modify Alice's companion profile
  await assertFails(
    bobDb.collection("companion_profiles").doc(ALICE_UID).update({
      bio: "Hijacked bio",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Matches, Mood Check-Ins, Messages & Bookings: owner scoped and terminal-locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Create match with mood check-in
  const matchRef = aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("maya_ai");
  await assertSucceeds(
    matchRef.set({
      companionId: "maya_ai",
      companionName: "Maya",
      companionGender: "Girl",
      companionVibe: "Warm Listener & Coffee Mate",
      avatarKey: "girl_maya",
      currentMood: "Stressed",
      moodIntensity: 4,
      moodNote: "Long workday, need calm encouragement",
      preferredTone: "Comfort",
      lastMessage: "Hey, take a deep breath—I'm right here.",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Add message inside match
  await assertSucceeds(
    matchRef.collection("messages").doc("msg_1").set({
      sender: "USER",
      text: "Had a tough day today.",
      moodTag: "Stressed",
      toneUsed: "Comfort",
      createdAt: now,
    })
  );

  // Messages are immutable
  await assertFails(
    matchRef.collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );

  // Create mood log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mood_logs").doc("log_1").set({
      mood: "Stressed",
      intensity: 4,
      note: "Long workday",
      companionId: "maya_ai",
      companionName: "Maya",
      preferredTone: "Comfort",
      createdAt: now,
    })
  );

  // Create booking and test terminal lock
  const bookingRef = aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("book_1");
  await assertSucceeds(
    bookingRef.set({
      companionId: "leo_ai",
      companionName: "Leo",
      companionGender: "Boy",
      avatarKey: "boy_leo",
      activityType: "Coffee & Deep Talk",
      dateLabel: "Sat, Dec 19",
      timeSlot: "5:00 PM",
      durationHours: 2,
      hourlyRate: 500,
      totalCost: 1000,
      moodAtBooking: "Lonely",
      notes: "Casual coffee near Indiranagar",
      status: "CONFIRMED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid totalCost manipulation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("book_bad").set({
      companionId: "leo_ai",
      companionName: "Leo",
      companionGender: "Boy",
      avatarKey: "boy_leo",
      activityType: "Coffee & Deep Talk",
      dateLabel: "Sat, Dec 19",
      timeSlot: "5:00 PM",
      durationHours: 2,
      hourlyRate: 500,
      totalCost: 100,
      moodAtBooking: "Lonely",
      notes: "",
      status: "CONFIRMED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cancel booking (terminal transition)
  await assertSucceeds(
    bookingRef.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock prevents re-opening
  await assertFails(
    bookingRef.update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot list or read Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookings").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mood_logs").get());
});

test("Registration bank account settings: only verified owner admin can write; members can read enabled details", async () => {
  const OWNER_EMAIL = "lhwdbfarzananaaheed@gmail.com";
  const ownerDb = testEnv.authenticatedContext("owner_1", {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedOwnerDb = testEnv.authenticatedContext("spoof_1", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const memberDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  const validBank = {
    bankName: "Meezan Bank",
    accountHolderName: "Farzana Naheed",
    accountNumber: "01234567890123",
    routingOrIfsc: "MEZN0001",
    upiId: "farzana@wallet",
    instructions: "Send 500 registration fee and share your transaction reference.",
    registrationFee: 500,
    enabled: true,
    updatedByEmail: OWNER_EMAIL,
    createdAt: now,
    updatedAt: now,
  };

  // Signed-in member can check non-existent registration_bank without permission error
  await assertSucceeds(
    memberDb.collection("app_settings").doc("registration_bank").get()
  );

  // Non-owner and unverified spoofed email cannot write
  await assertFails(
    memberDb.collection("app_settings").doc("registration_bank").set(validBank)
  );
  await assertFails(
    spoofedOwnerDb.collection("app_settings").doc("registration_bank").set(validBank)
  );

  // Verified owner can save bank details
  await assertSucceeds(
    ownerDb.collection("app_settings").doc("registration_bank").set(validBank)
  );

  // Signed-in member can read the single enabled registration_bank doc, but cannot list app_settings
  await assertSucceeds(
    memberDb.collection("app_settings").doc("registration_bank").get()
  );
  await assertFails(memberDb.collection("app_settings").get());
});

