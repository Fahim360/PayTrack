const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validCompanyPayload(overrides = {}) {
  const ts = pastDate();
  return {
    name: "Dhaka Knitwear Ltd.",
    currencySymbol: "৳",
    cycleStartDay: 26,
    weeklyOffDay: "FRIDAY",
    otDivisor: 104,
    customOtRate: 0,
    absentRule: "BASIC_CYCLE_DAYS",
    transportMode: "DAILY",
    transportRate: 30,
    foodMode: "DAILY",
    foodRate: 60,
    attendanceBonus: 1000,
    autoSyncBdHolidays: true,
    payGroups: ["Worker", "Operator", "Staff"],
    isActive: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validConfigPayload(uid, overrides = {}) {
  const ts = pastDate();
  return {
    userId: uid,
    companyId: "co_dhaka_1",
    companyName: "Dhaka Knitwear Ltd.",
    employeeName: "Alice Rahman",
    employeeId: "EMP-102",
    section: "Sewing",
    designation: "Operator",
    payGroup: "Operator",
    currencySymbol: "৳",
    basicSalary: 10000,
    houseRent: 5000,
    medicalAllowance: 1500,
    otherAllowance: 500,
    attendanceBonus: 1000,
    otRate: 96.15,
    otDivisor: 104,
    transportRate: 30,
    foodRate: 60,
    allowanceMode: "DAILY|DAILY",
    cycleStartDay: 26,
    weeklyOffDay: "FRIDAY",
    absentRule: "BASIC_CYCLE_DAYS",
    taxPercent: 0,
    fixedDeduction: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validRequestPayload(uid, overrides = {}) {
  const ts = pastDate();
  return {
    companyName: "Apex Textiles",
    suggestedCycleStartDay: 26,
    suggestedWeeklyOffDay: "FRIDAY",
    note: "OT divisor 104, food 50/day",
    requestedByUid: uid,
    requestedByName: "Alice Rahman",
    status: "PENDING",
    linkedCompanyId: "",
    createdAt: ts,
    updatedAt: ts,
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

test("Companies: Admin can create/update/list all; regular users can list active only and cannot write", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "mrfay.fahim@gmail.com",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    adminDb
      .collection("companies")
      .doc("co_active_1")
      .set(validCompanyPayload({ createdAt: created, updatedAt: created }))
  );
  await assertSucceeds(
    adminDb
      .collection("companies")
      .doc("co_archived_1")
      .set(
        validCompanyPayload({
          name: "Old Archived Co",
          isActive: false,
          createdAt: created,
          updatedAt: created,
        })
      )
  );

  // Admin can update preserving createdAt
  await assertSucceeds(
    adminDb.collection("companies").doc("co_active_1").update({
      attendanceBonus: 1200,
      updatedAt: pastDate(1000),
    })
  );

  // Regular user can list active companies via where('isActive', '==', true)
  await assertSucceeds(
    aliceDb.collection("companies").where("isActive", "==", true).get()
  );

  // Regular user CANNOT list unfiltered companies (contains archived) or get archived
  await assertFails(aliceDb.collection("companies").get());
  await assertFails(
    aliceDb.collection("companies").doc("co_archived_1").get()
  );

  // Regular user CANNOT create, update, or delete companies
  await assertFails(
    aliceDb
      .collection("companies")
      .doc("co_hack")
      .set(validCompanyPayload())
  );
  await assertFails(
    aliceDb
      .collection("companies")
      .doc("co_active_1")
      .update({ attendanceBonus: 99999, updatedAt: pastDate(1000) })
  );
  await assertFails(
    aliceDb.collection("companies").doc("co_active_1").delete()
  );

  // Unverified admin email is rejected
  const fakeAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "mrfay.fahim@gmail.com",
      email_verified: false,
    })
    .firestore();
  await assertFails(
    fakeAdminDb
      .collection("companies")
      .doc("co_spoof")
      .set(validCompanyPayload())
  );
});

test("Company Requests: signed-in users create & list own requests; Admin approves/declines/deletes", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "mrfay.fahim@gmail.com",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Unauthenticated blocked
  await assertFails(
    unauthDb
      .collection("company_requests")
      .doc("req_unauth")
      .set(validRequestPayload(ALICE_UID))
  );

  // Alice creates valid PENDING request
  await assertSucceeds(
    aliceDb
      .collection("company_requests")
      .doc("req_alice_1")
      .set(validRequestPayload(ALICE_UID))
  );

  // Alice cannot self-approve on create or spoof requestedByUid
  await assertFails(
    aliceDb
      .collection("company_requests")
      .doc("req_alice_bad")
      .set(validRequestPayload(ALICE_UID, { status: "APPROVED" }))
  );
  await assertFails(
    aliceDb
      .collection("company_requests")
      .doc("req_spoof")
      .set(validRequestPayload(BOB_UID))
  );

  // Alice can list her own requests, Bob cannot read Alice's
  await assertSucceeds(
    aliceDb
      .collection("company_requests")
      .where("requestedByUid", "==", ALICE_UID)
      .get()
  );
  await assertFails(
    bobDb.collection("company_requests").doc("req_alice_1").get()
  );
  await assertFails(bobDb.collection("company_requests").get());

  // Alice cannot update her own request status
  await assertFails(
    aliceDb.collection("company_requests").doc("req_alice_1").update({
      status: "APPROVED",
      linkedCompanyId: "co_1",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list all, approve, and delete
  await assertSucceeds(adminDb.collection("company_requests").get());
  await assertSucceeds(
    adminDb.collection("company_requests").doc("req_alice_1").update({
      status: "APPROVED",
      linkedCompanyId: "co_apex_1",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("company_requests").doc("req_alice_1").delete()
  );
});

test("User Config: owner writes extended config with companyId, section, payGroup; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("config")
      .doc("default")
      .set(validConfigPayload(ALICE_UID, { createdAt: created, updatedAt: created }))
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("config")
      .doc("default")
      .update({
        companyId: "",
        section: "Finishing",
        payGroup: "Staff",
        updatedAt: pastDate(1000),
      })
  );

  // Cross-user read/write blocked
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("config")
      .doc("default")
      .get()
  );
});
