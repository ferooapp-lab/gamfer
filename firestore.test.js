const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_alice_123";
const PARTNER_UID = "partner_bob_456";
const OUTSIDER_UID = "outsider_eve_789";
const ADMIN_UID = "admin_ferhat_001";
const COUPLE_ID = "couple_gamfer_01";
const INVITE_CODE = "GMF482";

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

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

function validCouplePayload(ownerUid = OWNER_UID) {
  const now = pastDate(5000);
  return {
    ownerUid,
    coupleName: "Gamfer Aşkımız",
    ownerName: "Ferhat",
    partnerName: "Gamze",
    startDateMillis: Date.now() - 86400000 * 365,
    inviteCode: INVITE_CODE,
    memberUids: [ownerUid],
    ownerMood: "Aşık 😍",
    ownerStatus: "Seni düşünüyorum",
    partnerMood: "Mutlu 😊",
    partnerStatus: "Kahve içiyorum",
    pulseCount: 0,
    lastPulseByUid: "",
    lastPulseByName: "",
    adminPin: "1402",
    createdAt: now,
    updatedAt: now,
  };
}

async function seedCoupleWithBothPartners() {
  const created = pastDate(20000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("couples").doc(COUPLE_ID).set({
      ...validCouplePayload(OWNER_UID),
      partnerUid: PARTNER_UID,
      memberUids: [OWNER_UID, PARTNER_UID],
      createdAt: created,
      updatedAt: created,
    });
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  await seedCoupleWithBothPartners();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("inviteCodes").doc(INVITE_CODE).get());
  await assertFails(unauthDb.collection("couples").where("memberUids", "array-contains", OWNER_UID).get());
  await assertFails(unauthDb.collection("couples").doc(COUPLE_ID).collection("notes").get());
  await assertFails(unauthDb.collection("couples").doc(COUPLE_ID).set(validCouplePayload(OWNER_UID)));
});

test("User profile isolation and strict schema validation", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      displayName: "Ferhat",
      email: "ferhat@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write must fail
  await assertFails(partnerDb.collection("users").doc(OWNER_UID).get());
  await assertFails(
    partnerDb.collection("users").doc(OWNER_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      coupleId: COUPLE_ID,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid update succeeds
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      coupleId: COUPLE_ID,
      updatedAt: pastDate(500),
    })
  );
});

test("Couple creation, invite code lookup, partner join, and outsider denial", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  await assertSucceeds(ownerDb.collection("couples").doc(COUPLE_ID).set(validCouplePayload(OWNER_UID)));
  await assertSucceeds(
    ownerDb.collection("inviteCodes").doc(INVITE_CODE).set({
      code: INVITE_CODE,
      coupleId: COUPLE_ID,
      coupleName: "Gamfer Aşkımız",
      ownerUid: OWNER_UID,
      createdAt: pastDate(2000),
    })
  );

  // Invite code list must fail (enumeration blocked), get by exact code succeeds
  await assertFails(partnerDb.collection("inviteCodes").get());
  await assertSucceeds(partnerDb.collection("inviteCodes").doc(INVITE_CODE).get());

  // Partner joins couple via Action 1
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).update({
      partnerUid: PARTNER_UID,
      partnerName: "Gamze",
      memberUids: [OWNER_UID, PARTNER_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Third party cannot overwrite or hijack once partner joined
  await assertFails(
    outsiderDb.collection("couples").doc(COUPLE_ID).update({
      partnerUid: OUTSIDER_UID,
      memberUids: [OWNER_UID, OUTSIDER_UID],
      updatedAt: pastDate(500),
    })
  );
  await assertFails(outsiderDb.collection("couples").doc(COUPLE_ID).get());
  await assertFails(outsiderDb.collection("couples").get());

  // Filtered member query succeeds for both partners
  await assertSucceeds(
    ownerDb.collection("couples").where("memberUids", "array-contains", OWNER_UID).get()
  );
  await assertSucceeds(
    partnerDb.collection("couples").where("memberUids", "array-contains", PARTNER_UID).get()
  );
});

test("Shared couple mood, love pulse, and owner admin unlink", async () => {
  await seedCoupleWithBothPartners();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  // Partner updates mood & sends love pulse
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).update({
      partnerMood: "Özledim 🥺",
      partnerStatus: "Çabuk gel",
      pulseCount: 1,
      lastPulseByUid: PARTNER_UID,
      lastPulseByName: "Gamze",
      lastPulseAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Partner cannot change immutable ownerUid or delete couple
  await assertFails(
    partnerDb.collection("couples").doc(COUPLE_ID).update({
      ownerUid: PARTNER_UID,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(partnerDb.collection("couples").doc(COUPLE_ID).delete());
  await assertFails(outsiderDb.collection("couples").doc(COUPLE_ID).delete());

  // Owner updates settings in Secret Admin Panel
  await assertSucceeds(
    ownerDb.collection("couples").doc(COUPLE_ID).update({
      coupleName: "Gamfer Sonsuza Dek",
      adminPin: "2026",
      updatedAt: pastDate(200),
    })
  );
});

test("Couple subcollections: wheelSlices, spinHistory, notes, memories, bucketItems, coupons, countdowns", async () => {
  await seedCoupleWithBothPartners();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate(5000);

  // 1. Wheel Slice
  await assertSucceeds(
    ownerDb.collection("couples").doc(COUPLE_ID).collection("wheelSlices").doc("slice_1").set({
      coupleId: COUPLE_ID,
      authorUid: OWNER_UID,
      title: "Pizza Gecesi",
      category: "Ne Yiyelim?",
      colorHex: "#E11D48",
      emoji: "🍕",
      weight: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).collection("wheelSlices").doc("slice_1").update({
      title: "İtalyan Pizzası",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(outsiderDb.collection("couples").doc(COUPLE_ID).collection("wheelSlices").get());

  // 2. Spin History
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).collection("spinHistory").doc("spin_1").set({
      coupleId: COUPLE_ID,
      spunByUid: PARTNER_UID,
      spunByName: "Gamze",
      category: "Ne Yiyelim?",
      resultTitle: "İtalyan Pizzası",
      resultEmoji: "🍕",
      createdAt: pastDate(500),
    })
  );

  // 3. Love Notes (rejects @DocumentId `id` inside payload)
  await assertFails(
    ownerDb.collection("couples").doc(COUPLE_ID).collection("notes").doc("note_bad").set({
      id: "note_bad",
      coupleId: COUPLE_ID,
      authorUid: OWNER_UID,
      authorName: "Ferhat",
      title: "Selam",
      content: "Seni seviyorum",
      colorTag: "rose",
      pinned: true,
      heartCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("couples").doc(COUPLE_ID).collection("notes").doc("note_1").set({
      coupleId: COUPLE_ID,
      authorUid: OWNER_UID,
      authorName: "Ferhat",
      title: "Günaydın",
      content: "Seni çok seviyorum!",
      colorTag: "rose",
      pinned: true,
      heartCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).collection("notes").doc("note_1").update({
      heartCount: 1,
      updatedAt: pastDate(500),
    })
  );

  // 4. Memories
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).collection("memories").doc("mem_1").set({
      coupleId: COUPLE_ID,
      authorUid: PARTNER_UID,
      authorName: "Gamze",
      title: "İlk Kahvemiz",
      story: "Yağmurlu bir gündü.",
      location: "Kadıköy",
      memoryDateMillis: Date.now() - 86400000 * 30,
      moodTag: "Romantik",
      favorite: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Bucket Items
  await assertSucceeds(
    ownerDb.collection("couples").doc(COUPLE_ID).collection("bucketItems").doc("b_1").set({
      coupleId: COUPLE_ID,
      authorUid: OWNER_UID,
      title: "Kapadokya Balon Turu",
      category: "Gezi",
      completed: false,
      completedByName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. Love Coupons
  await assertSucceeds(
    ownerDb.collection("couples").doc(COUPLE_ID).collection("coupons").doc("c_1").set({
      coupleId: COUPLE_ID,
      creatorUid: OWNER_UID,
      creatorName: "Ferhat",
      title: "30 Dk Masaj Hakkı",
      description: "İstediğin zaman kullanabilirsin",
      emoji: "💆",
      redeemed: false,
      redeemedByName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 7. Countdowns
  await assertSucceeds(
    partnerDb.collection("couples").doc(COUPLE_ID).collection("countdowns").doc("cd_1").set({
      coupleId: COUPLE_ID,
      authorUid: PARTNER_UID,
      title: "Yıl Dönümümüz",
      targetDateMillis: Date.now() + 86400000 * 40,
      emoji: "💍",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot read or delete any subcollection doc
  await assertFails(outsiderDb.collection("couples").doc(COUPLE_ID).collection("notes").doc("note_1").get());
  await assertFails(outsiderDb.collection("couples").doc(COUPLE_ID).collection("memories").doc("mem_1").delete());
  await assertFails(outsiderDb.collection("couples").doc(COUPLE_ID).collection("coupons").get());
});

test("Email spoofing test: unverified admin email rejected, verified admin email allowed", async () => {
  await seedCoupleWithBothPartners();
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ferhat.krnn65@gmail.com",
    email_verified: false,
  }).firestore();

  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ferhat.krnn65@gmail.com",
    email_verified: true,
  }).firestore();

  await assertFails(spoofedAdminDb.collection("couples").doc(COUPLE_ID).get());
  await assertSucceeds(verifiedAdminDb.collection("couples").doc(COUPLE_ID).get());
  await assertSucceeds(
    verifiedAdminDb.collection("couples").doc(COUPLE_ID).update({
      coupleName: "Admin Düzenledi",
      updatedAt: pastDate(100),
    })
  );
});
