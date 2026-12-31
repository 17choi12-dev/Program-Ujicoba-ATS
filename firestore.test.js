const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "dinas_admin_1";
const ADMIN_EMAIL = "mochanam72@guru.smp.belajar.id";
const SCHOOL_A_UID = "school_a_uid";
const SCHOOL_B_UID = "school_b_uid";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 1000) {
  return new Date(Date.now() - msAgo);
}

function makeAtsPayload(ownerUid, overrides = {}) {
  const now = pastDate(2000);
  return {
    ownerUid,
    schoolName: "SDN Pekuncen",
    schoolNpsn: "20535501",
    schoolCategory: "SD_NEGERI",
    studentName: "Ahmad Fauzi",
    studentNameLower: "ahmad fauzi",
    nisn: "0123456789",
    gender: "L",
    birthDate: "2014-05-12",
    parentName: "Budi Santoso",
    address: "Jl. Panglima Sudirman No. 12 RT 02/RW 04",
    kecamatan: "Panggungrejo",
    kelurahan: "Pekuncen",
    atsStatus: "DROP_OUT",
    lastGrade: "Kelas 5",
    reason: "Ekonomi",
    semester: "2026/2027 Ganjil",
    verificationStatus: "PENDING",
    archived: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makeUserPayload(uid, email, role = "SCHOOL_OPERATOR", overrides = {}) {
  const now = pastDate(2000);
  return {
    uid,
    email,
    displayName: "Operator Sekolah",
    role,
    schoolName: "SMPN 1 Pasuruan",
    schoolNpsn: "20535401",
    schoolCategory: "SMP_NEGERI",
    kecamatan: "Purworejo",
    kelurahan: "Purworejo",
    registered: true,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("ats_records").get());
  await assertFails(unauth.collection("users").doc(SCHOOL_A_UID).get());
  await assertFails(unauth.collection("semester_archives").get());
  await assertFails(unauth.collection("audit_logs").get());
  await assertFails(unauth.collection("backups").get());
  await assertFails(unauth.collection("ats_records").doc("rec_1").set(makeAtsPayload(SCHOOL_A_UID)));
});

test("School operator cannot escalate role to ADMIN_DINAS or spoof verified admin email", async () => {
  const schoolA = testEnv.authenticatedContext(SCHOOL_A_UID, {
    email: "operator@sdn.sch.id",
    email_verified: true,
  }).firestore();

  // Self-assigned admin role must fail
  await assertFails(
    schoolA.collection("users").doc(SCHOOL_A_UID).set(
      makeUserPayload(SCHOOL_A_UID, "operator@sdn.sch.id", "ADMIN_DINAS")
    )
  );

  // Unverified spoofed admin email must fail admin actions
  const spoofed = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofed.collection("ats_records").get());
  await assertFails(spoofed.collection("users").get());

  // Valid school operator registration succeeds
  await assertSucceeds(
    schoolA.collection("users").doc(SCHOOL_A_UID).set(
      makeUserPayload(SCHOOL_A_UID, "operator@sdn.sch.id", "SCHOOL_OPERATOR")
    )
  );

  // Role escalation on update must fail
  await assertFails(
    schoolA.collection("users").doc(SCHOOL_A_UID).update({
      role: "ADMIN_DINAS",
      updatedAt: pastDate(500),
    })
  );
});

test("School operator can CRUD only own ATS records and cannot self-verify or read others", async () => {
  const schoolA = testEnv.authenticatedContext(SCHOOL_A_UID, {
    email: "a@sdn.sch.id",
    email_verified: true,
  }).firestore();
  const schoolB = testEnv.authenticatedContext(SCHOOL_B_UID, {
    email: "b@smp.sch.id",
    email_verified: true,
  }).firestore();

  // Create valid record (no @DocumentId id field)
  await assertSucceeds(
    schoolA.collection("ats_records").doc("rec_a1").set(makeAtsPayload(SCHOOL_A_UID))
  );

  // Reject extra id field
  await assertFails(
    schoolA.collection("ats_records").doc("rec_a2").set(
      makeAtsPayload(SCHOOL_A_UID, { id: "rec_a2" })
    )
  );

  // Reject self-verification on create
  await assertFails(
    schoolA.collection("ats_records").doc("rec_a3").set(
      makeAtsPayload(SCHOOL_A_UID, { verificationStatus: "VERIFIED" })
    )
  );

  // Reject future timestamp
  await assertFails(
    schoolA.collection("ats_records").doc("rec_a4").set(
      makeAtsPayload(SCHOOL_A_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Filtered query matching Kotlin repository succeeds; unfiltered fails
  await assertSucceeds(
    schoolA.collection("ats_records").where("ownerUid", "==", SCHOOL_A_UID).get()
  );
  await assertFails(schoolA.collection("ats_records").get());

  // Cross-school isolation
  await assertFails(schoolB.collection("ats_records").doc("rec_a1").get());
  await assertFails(
    schoolB.collection("ats_records").doc("rec_a1").update({
      studentName: "Hacked",
      studentNameLower: "hacked",
      updatedAt: pastDate(500),
    })
  );

  // Partial update by owner succeeds
  await assertSucceeds(
    schoolA.collection("ats_records").doc("rec_a1").update({
      studentName: "Ahmad Fauzi Pratama",
      studentNameLower: "ahmad fauzi pratama",
      updatedAt: pastDate(500),
    })
  );

  // Owner cannot self-verify on update
  await assertFails(
    schoolA.collection("ats_records").doc("rec_a1").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(400),
    })
  );
});

test("Dinas Pendidikan admin can read all records, verify, archive, and audit logs are immutable", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("ats_records").doc("rec_school_a").set(makeAtsPayload(SCHOOL_A_UID));
  });

  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const schoolA = testEnv.authenticatedContext(SCHOOL_A_UID, {
    email: "a@sdn.sch.id",
    email_verified: true,
  }).firestore();

  // Admin can list all records across schools
  await assertSucceeds(admin.collection("ats_records").get());

  // Admin can verify record
  await assertSucceeds(
    admin.collection("ats_records").doc("rec_school_a").update({
      verificationStatus: "VERIFIED",
      verificationNote: "Data valid sesuai Dapodik",
      verifiedByUid: ADMIN_UID,
      verifiedByEmail: ADMIN_EMAIL,
      verifiedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // School cannot delete verified record
  await assertFails(schoolA.collection("ats_records").doc("rec_school_a").delete());

  // Admin creates semester archive
  const now = pastDate(1000);
  await assertSucceeds(
    admin.collection("semester_archives").doc("2026_2027_ganjil").set({
      semester: "2026/2027 Ganjil",
      ownerUid: ADMIN_UID,
      totalAts: 12,
      dropOutCount: 5,
      neverEnrolledCount: 2,
      notContinuingCount: 3,
      returnedCount: 2,
      verifiedCount: 9,
      pendingCount: 3,
      sdNegeriCount: 4,
      sdSwastaCount: 2,
      smpNegeriCount: 4,
      smpSwastaCount: 2,
      bugulKidulCount: 2,
      gadingrejoCount: 3,
      panggungrejoCount: 4,
      purworejoCount: 3,
      locked: true,
      notes: "Arsip resmi semester ganjil",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in school can read non-PII semester archive but cannot modify it
  await assertSucceeds(schoolA.collection("semester_archives").get());
  await assertFails(
    schoolA.collection("semester_archives").doc("2026_2027_ganjil").update({
      totalAts: 999,
      updatedAt: pastDate(400),
    })
  );

  // Audit log creation succeeds; update and delete always fail (immutable)
  await assertSucceeds(
    admin.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      actorRole: "ADMIN_DINAS",
      action: "VERIFY",
      targetType: "ats_records",
      targetId: "rec_school_a",
      summary: "Verifikasi data siswa Ahmad Fauzi",
      schoolName: "SDN Pekuncen",
      createdAt: pastDate(500),
    })
  );
  await assertFails(admin.collection("audit_logs").doc("log_1").update({ summary: "Tampered" }));
  await assertFails(admin.collection("audit_logs").doc("log_1").delete());

  // School cannot claim ADMIN_DINAS actorRole or ALL_CITY backup scope
  await assertFails(
    schoolA.collection("audit_logs").doc("log_bad").set({
      actorUid: SCHOOL_A_UID,
      actorEmail: "a@sdn.sch.id",
      actorRole: "ADMIN_DINAS",
      action: "CREATE",
      targetType: "ats_records",
      targetId: "rec_1",
      summary: "Spoof",
      schoolName: "SDN Pekuncen",
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    schoolA.collection("backups").doc("bkp_bad").set({
      ownerUid: SCHOOL_A_UID,
      createdByEmail: "a@sdn.sch.id",
      label: "All city",
      semester: "2026/2027 Ganjil",
      recordCount: 1,
      format: "CLOUD_METADATA",
      checksum: "abc12345",
      scope: "ALL_CITY",
      createdAt: pastDate(500),
    })
  );
});
