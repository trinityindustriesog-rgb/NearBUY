const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_alice";
const OWNER_UID = "owner_bob";
const STAFF_UID = "staff_carol";
const STAFF_EMAIL = "carol@shop.example";
const ADMIN_UID = "admin_super";
const ADMIN_EMAIL = "bjathushan04@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true });
}
function staffCtx() {
  return testEnv.authenticatedContext(STAFF_UID, { email: STAFF_EMAIL, email_verified: true });
}

function buildPendingShop(ownerId) {
  const now = pastDate(5000);
  return {
    ownerId,
    ownershipStatus: "CLAIMED",
    name: "Green Valley Mart",
    categoryId: "grocery_local",
    categoryName: "Grocery & Local Shops",
    address: "42 Main Street",
    openingHours: "08:00 - 21:00",
    openNow: true,
    latitude: 6.9271,
    longitude: 79.8612,
    approvalStatus: "PENDING",
    ratingAvg: 0,
    ratingCount: 0,
    activeProductCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function buildProduct(createdBy) {
  const now = pastDate(4000);
  return {
    name: "Coca-Cola 1L",
    normalizedName: "coca cola 1l",
    brand: "Coca-Cola",
    categoryId: "beverages",
    categoryName: "Beverages",
    unit: "1L",
    aliases: ["coke"],
    catalogPublic: true,
    createdBy,
    createdAt: now,
    updatedAt: now,
  };
}

function buildInventory(shopId, shopOwnerId, productId, status = "APPROVED") {
  const now = pastDate(3000);
  return {
    shopId,
    shopOwnerId,
    shopName: "Green Valley Mart",
    shopCategoryId: "grocery_local",
    shopLat: 6.9271,
    shopLng: 79.8612,
    shopApprovalStatus: status,
    productId,
    productName: "Coca-Cola 1L",
    brand: "Coca-Cola",
    productCategoryName: "Beverages",
    unit: "1L",
    aliases: ["coke"],
    price: 450,
    quantity: 20,
    availabilityStatus: "IN_STOCK",
    lastUpdated: now,
    createdAt: now,
    updatedAt: now,
  };
}

test("Default CUSTOMER account & blocked self-role escalation", async () => {
  const alice = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Alice",
      role: "CUSTOMER",
      preferredRadiusKm: 5,
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-assign SHOP_OWNER, SHOP_STAFF, or SUPER_ADMIN
  await assertFails(
    alice.collection("users").doc(CUSTOMER_UID).update({
      role: "SHOP_OWNER",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    testEnv.authenticatedContext("bad_user").firestore().collection("users").doc("bad_user").set({
      userId: "bad_user",
      displayName: "Bad",
      role: "SUPER_ADMIN",
      preferredRadiusKm: 5,
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin promotes Alice & writes immutable audit log
  const admin = adminCtx().firestore();
  await assertSucceeds(
    admin.collection("users").doc(CUSTOMER_UID).update({
      role: "SHOP_OWNER",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    admin.collection("audit_logs").doc("log_1").set({
      actorId: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "ROLE_CHANGED",
      targetType: "USER",
      targetId: CUSTOMER_UID,
      summary: "Promoted Alice to SHOP_OWNER",
      createdAt: pastDate(300),
    })
  );
  await assertFails(alice.collection("audit_logs").doc("log_1").get());
  await assertFails(admin.collection("audit_logs").doc("log_1").delete());
});

test("Pending shop owners CANNOT publish inventory until admin approves", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();
  const admin = adminCtx().firestore();

  await assertSucceeds(owner.collection("shops").doc("shop_1").set(buildPendingShop(OWNER_UID)));
  await assertSucceeds(owner.collection("products").doc("prod_1").set(buildProduct(OWNER_UID)));

  // Blocked while shop is PENDING
  await assertFails(
    owner.collection("shop_inventory").doc("inv_1").set(buildInventory("shop_1", OWNER_UID, "prod_1", "PENDING"))
  );
  await assertFails(
    owner.collection("shop_inventory").doc("inv_1").set(buildInventory("shop_1", OWNER_UID, "prod_1", "APPROVED"))
  );

  // Admin approves shop
  await assertSucceeds(
    admin.collection("shops").doc("shop_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Now owner can publish inventory
  await assertSucceeds(
    owner.collection("shop_inventory").doc("inv_1").set(buildInventory("shop_1", OWNER_UID, "prod_1", "APPROVED"))
  );
});

test("Community shop suggestions, unclaimed listings, and ownership claiming", async () => {
  const alice = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const bob = testEnv.authenticatedContext(OWNER_UID).firestore();
  const admin = adminCtx().firestore();
  const now = pastDate(5000);

  // Alice suggests missing shop
  await assertSucceeds(
    alice.collection("shop_suggestions").doc("sug_1").set({
      submittedBy: CUSTOMER_UID,
      submittedByName: "Alice",
      name: "Sunrise Bakery",
      categoryId: "bakeries",
      categoryName: "Bakeries",
      address: "15 Park Road",
      latitude: 6.92,
      longitude: 79.86,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's suggestion
  await assertFails(bob.collection("shop_suggestions").doc("sug_1").get());

  // Admin requests more info, Alice resubmits
  await assertSucceeds(
    admin.collection("shop_suggestions").doc("sug_1").update({
      status: "MORE_INFO_REQUESTED",
      adminNote: "Please add phone number",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    alice.collection("shop_suggestions").doc("sug_1").update({
      phone: "+94771234567",
      status: "PENDING",
      updatedAt: pastDate(1500),
    })
  );

  // Admin approves suggestion & creates UNCLAIMED public shop (Alice does NOT own it!)
  await assertSucceeds(
    admin.collection("shops").doc("shop_unclaimed").set({
      ownerId: "UNCLAIMED",
      ownershipStatus: "UNCLAIMED",
      suggestedBy: CUSTOMER_UID,
      name: "Sunrise Bakery",
      categoryId: "bakeries",
      categoryName: "Bakeries",
      address: "15 Park Road",
      openingHours: "07:00 - 20:00",
      openNow: true,
      latitude: 6.92,
      longitude: 79.86,
      approvalStatus: "APPROVED",
      ratingAvg: 0,
      ratingCount: 0,
      activeProductCount: 0,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot edit the unclaimed shop she suggested
  await assertFails(
    alice.collection("shops").doc("shop_unclaimed").update({
      name: "Hijacked Bakery",
      updatedAt: pastDate(500),
    })
  );

  // Bob submits ownership claim with deterministic doc ID preventing duplicates
  await assertSucceeds(
    bob.collection("ownership_claims").doc(`shop_unclaimed_${OWNER_UID}`).set({
      shopId: "shop_unclaimed",
      shopName: "Sunrise Bakery",
      claimantId: OWNER_UID,
      claimantName: "Bob",
      businessRole: "Owner",
      verificationPhone: "+94770001111",
      evidenceNotes: "Registered proprietor with business license",
      status: "PENDING",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject random non-deterministic claim ID (duplicate bypass attempt)
  await assertFails(
    bob.collection("ownership_claims").doc("dup_claim_id").set({
      shopId: "shop_unclaimed",
      shopName: "Sunrise Bakery",
      claimantId: OWNER_UID,
      claimantName: "Bob",
      businessRole: "Owner",
      verificationPhone: "+94770001111",
      evidenceNotes: "Duplicate claim",
      status: "PENDING",
      createdAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  // Admin approves claim and transfers shop ownership to Bob
  await assertSucceeds(
    admin.collection("ownership_claims").doc(`shop_unclaimed_${OWNER_UID}`).update({
      status: "APPROVED",
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    admin.collection("shops").doc("shop_unclaimed").update({
      ownerId: OWNER_UID,
      ownershipStatus: "CLAIMED",
      updatedAt: pastDate(200),
    })
  );
  // Bob can now manage Sunrise Bakery
  await assertSucceeds(
    bob.collection("shops").doc("shop_unclaimed").update({
      openNow: false,
      updatedAt: pastDate(100),
    })
  );
});

test("Shop staff invites and scoped price-only / toggle-open permissions", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staff = staffCtx().firestore();
  const admin = adminCtx().firestore();

  await assertSucceeds(owner.collection("shops").doc("shop_1").set(buildPendingShop(OWNER_UID)));
  await assertSucceeds(admin.collection("shops").doc("shop_1").update({ approvalStatus: "APPROVED", updatedAt: pastDate(2000) }));
  await assertSucceeds(owner.collection("products").doc("prod_1").set(buildProduct(OWNER_UID)));
  await assertSucceeds(owner.collection("shop_inventory").doc("inv_1").set(buildInventory("shop_1", OWNER_UID, "prod_1", "APPROVED")));

  // Owner invites Carol with price-only + toggle-open permissions (no full inventory edit)
  await assertSucceeds(
    owner.collection("shop_invites").doc("inv_carol").set({
      shopId: "shop_1",
      shopName: "Green Valley Mart",
      ownerId: OWNER_UID,
      staffEmail: STAFF_EMAIL,
      canEditInventory: false,
      canUpdatePrices: true,
      canToggleOpen: true,
      status: "PENDING",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Carol accepts invite and creates her active staff doc
  await assertSucceeds(
    staff.collection("shop_staff").doc(`shop_1_${STAFF_UID}`).set({
      shopId: "shop_1",
      shopName: "Green Valley Mart",
      ownerId: OWNER_UID,
      inviteId: "inv_carol",
      staffUid: STAFF_UID,
      staffEmail: STAFF_EMAIL,
      staffName: "Carol",
      canEditInventory: false,
      canUpdatePrices: true,
      canToggleOpen: true,
      active: true,
      createdAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    staff.collection("shop_invites").doc("inv_carol").update({
      status: "ACCEPTED",
      updatedAt: pastDate(750),
    })
  );

  // Carol CAN update price
  await assertSucceeds(
    staff.collection("shop_inventory").doc("inv_1").update({
      price: 420,
      lastUpdated: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  // Carol CANNOT change quantity or status (canEditInventory is false!)
  await assertFails(
    staff.collection("shop_inventory").doc("inv_1").update({
      quantity: 999,
      lastUpdated: pastDate(400),
      updatedAt: pastDate(400),
    })
  );
  // Carol CAN toggle openNow
  await assertSucceeds(
    staff.collection("shops").doc("shop_1").update({
      openNow: false,
      updatedAt: pastDate(300),
    })
  );
  // Carol CANNOT rename or delete the shop
  await assertFails(
    staff.collection("shops").doc("shop_1").update({
      name: "Carol Mart",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(staff.collection("shops").doc("shop_1").delete());
});
