const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "taalways1016@gmail.com";
const ALICE_UID = "alice_uid_123";
const ALICE_EMAIL = "alice@student.com";
const BOB_UID = "bob_uid_456";
const BOB_EMAIL = "bob@student.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function serverTs(env) {
  return new Date();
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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function aliceCtx() {
  return testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  });
}

function bobCtx() {
  return testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated user: blocked from private collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("students").get());
  await assertFails(db.collection("attendance").get());
  await assertFails(db.collection("fees").get());
  await assertFails(db.collection("results").get());
  await assertFails(db.collection("teachers").get());
  await assertFails(db.collection("activity_logs").get());
  await assertFails(db.collection("users").get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const db = spoofedAdminCtx().firestore();
  await assertFails(db.collection("students").get());
  await assertFails(
    db.collection("institute_settings").doc("portal").set({
      instituteName: "Jamiah Muhammadia Badaria",
      academicYear: "2026-2027",
      isResultPortalOpen: true,
      updatedAt: new Date(),
    })
  );
});

test("Verified bootstrapped admin: can create student, fee, attendance, and publish result", async () => {
  const db = adminCtx().firestore();
  const now = new Date();

  await assertSucceeds(
    db.collection("students").doc("stu_1").set({
      studentUid: ALICE_UID,
      linkedEmail: ALICE_EMAIL,
      name: "Ayesha Khan",
      fatherName: "Tariq Khan",
      rollNumber: "JMB-101",
      username: "ayesha101",
      classId: "cls_1",
      className: "Hifz-ul-Quran A",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("attendance").doc("2026-11-12_stu_1").set({
      studentId: "stu_1",
      studentUid: ALICE_UID,
      studentName: "Ayesha Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz-ul-Quran A",
      date: "2026-11-12",
      month: "2026-11",
      status: "Present",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("fees").doc("fee_1").set({
      studentId: "stu_1",
      studentUid: ALICE_UID,
      studentName: "Ayesha Khan",
      rollNumber: "JMB-101",
      className: "Hifz-ul-Quran A",
      title: "November Tuition",
      feeType: "Tuition",
      month: "2026-11",
      year: "2026",
      totalAmount: 2500,
      paidAmount: 2500,
      pendingAmount: 0,
      status: "Paid",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("results").doc("exam1_stu_1").set({
      examId: "exam1",
      examName: "Midterm 2026",
      academicYear: "2026-2027",
      studentId: "stu_1",
      studentUid: ALICE_UID,
      studentName: "Ayesha Khan",
      fatherName: "Tariq Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz-ul-Quran A",
      subjectMarks: [{ subjectName: "Tajweed", obtainedMarks: 92, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 92,
      percentage: 92.0,
      grade: "A+",
      passFailStatus: "Pass",
      isPublished: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Student isolation: Alice reads her own data with matching filters, blocked from Bob and unfiltered queries", async () => {
  const now = new Date();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("students").doc("stu_alice").set({
      studentUid: ALICE_UID,
      linkedEmail: ALICE_EMAIL,
      name: "Alice",
      fatherName: "Father A",
      rollNumber: "R1",
      username: "alice1",
      classId: "c1",
      className: "Class 1",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("students").doc("stu_bob").set({
      studentUid: BOB_UID,
      linkedEmail: BOB_EMAIL,
      name: "Bob",
      fatherName: "Father B",
      rollNumber: "R2",
      username: "bob2",
      classId: "c1",
      className: "Class 1",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("results").doc("ex1_stu_alice_pub").set({
      examId: "ex1",
      examName: "Midterm",
      academicYear: "2026",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice",
      fatherName: "Father A",
      rollNumber: "R1",
      classId: "c1",
      className: "Class 1",
      subjectMarks: [{ subjectName: "Fiqh", obtainedMarks: 88, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 88,
      percentage: 88,
      grade: "A",
      passFailStatus: "Pass",
      isPublished: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("results").doc("ex2_stu_alice_unpub").set({
      examId: "ex2",
      examName: "Final",
      academicYear: "2026",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice",
      fatherName: "Father A",
      rollNumber: "R1",
      classId: "c1",
      className: "Class 1",
      subjectMarks: [{ subjectName: "Fiqh", obtainedMarks: 70, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 70,
      percentage: 70,
      grade: "B",
      passFailStatus: "Pass",
      isPublished: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = aliceCtx().firestore();
  await assertSucceeds(aliceDb.collection("students").where("studentUid", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("students").get());
  await assertFails(aliceDb.collection("students").doc("stu_bob").get());
  await assertFails(aliceDb.collection("students").doc("stu_alice").update({ name: "Hacked" }));

  // Results: published allowed, unpublished rejected
  await assertSucceeds(
    aliceDb.collection("results").where("studentUid", "==", ALICE_UID).where("isPublished", "==", true).get()
  );
  await assertFails(aliceDb.collection("results").doc("ex2_stu_alice_unpub").get());
  await assertFails(aliceDb.collection("results").where("studentUid", "==", ALICE_UID).get());
});

test("Privilege escalation guard: student cannot self-assign admin role", async () => {
  const aliceDb = aliceCtx().firestore();
  const now = new Date();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      role: "admin",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      role: "student",
      studentId: "",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Public Result Portal: exact lookup allowed only when portal is open and published; listing forbidden", async () => {
  const now = new Date();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("institute_settings").doc("portal").set({
      instituteName: "Jamiah Muhammadia Badaria",
      academicYear: "2026-2027",
      isResultPortalOpen: true,
      updatedAt: now,
    });
    await db.collection("public_results").doc("exam1_JMB_101").set({
      examId: "exam1",
      examName: "Annual 2026",
      academicYear: "2026-2027",
      studentName: "Zaid Ahmed",
      fatherName: "Imran Ahmed",
      rollNumber: "JMB-101",
      className: "Alimiyyah Year 1",
      subjectMarks: [{ subjectName: "Arabic", obtainedMarks: 90, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 90,
      percentage: 90.0,
      grade: "A+",
      passFailStatus: "Pass",
      isPublished: true,
      updatedAt: now,
    });
    await db.collection("public_results").doc("exam1_JMB_102").set({
      examId: "exam1",
      examName: "Annual 2026",
      academicYear: "2026-2027",
      studentName: "Secret Student",
      fatherName: "Father",
      rollNumber: "JMB-102",
      className: "Alimiyyah Year 1",
      subjectMarks: [{ subjectName: "Arabic", obtainedMarks: 50, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 50,
      percentage: 50.0,
      grade: "C",
      passFailStatus: "Pass",
      isPublished: false,
      updatedAt: now,
    });
  });

  const publicDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(publicDb.collection("public_results").doc("exam1_JMB_101").get());
  await assertSucceeds(publicDb.collection("public_results").doc("exam1_NON_EXISTENT").get());
  await assertFails(publicDb.collection("public_results").doc("exam1_JMB_102").get());
  await assertFails(publicDb.collection("public_results").get());

  // Close portal as admin
  await assertSucceeds(
    adminCtx().firestore().collection("institute_settings").doc("portal").update({
      isResultPortalOpen: false,
      updatedAt: new Date(),
    })
  );
  await assertFails(publicDb.collection("public_results").doc("exam1_JMB_101").get());
});

test("Privacy lockdown: students cannot read account_claims or list claim_tokens, and can claim only via valid token", async () => {
  const now = new Date();
  const tokenHash = "a".repeat(64);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("account_claims").doc("alice1").set({
      studentId: "stu_alice_claim",
      username: "alice1",
      rollNumber: "JMB-201",
      accessCode: "secret789",
      claimTokenHash: tokenHash,
      linkedEmail: "",
      studentUid: "",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("claim_tokens").doc(tokenHash).set({
      studentId: "stu_alice_claim",
      studentUid: "",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("students").doc("stu_alice_claim").set({
      studentUid: "",
      linkedEmail: "",
      name: "Alice Claim",
      fatherName: "Father A",
      rollNumber: "JMB-201",
      username: "alice1",
      classId: "c1",
      className: "Class 1",
      claimTokenHash: tokenHash,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();

  // account_claims must be completely unreadable to ordinary users
  await assertFails(aliceDb.collection("account_claims").doc("alice1").get());
  await assertFails(aliceDb.collection("account_claims").get());
  await assertFails(aliceDb.collection("claim_tokens").get());

  // Alice claims her student account atomically using claim_tokens
  const claimBatch = aliceDb.batch();
  claimBatch.update(aliceDb.collection("claim_tokens").doc(tokenHash), {
    studentUid: ALICE_UID,
    updatedAt: new Date(),
  });
  claimBatch.update(aliceDb.collection("students").doc("stu_alice_claim"), {
    studentUid: ALICE_UID,
    updatedAt: new Date(),
  });
  await assertSucceeds(claimBatch.commit());

  // Bob cannot hijack an already-claimed token or student profile
  await assertFails(
    bobDb.collection("claim_tokens").doc(tokenHash).update({
      studentUid: BOB_UID,
      updatedAt: new Date(),
    })
  );
  await assertFails(bobDb.collection("students").doc("stu_alice_claim").get());
});

test("Cross-student isolation: Alice cannot read or write Bob attendance or fee records", async () => {
  const now = new Date();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("attendance").doc("2026-11-12_bob").set({
      studentId: "stu_bob",
      studentUid: BOB_UID,
      studentName: "Bob",
      rollNumber: "R2",
      classId: "c1",
      className: "Class 1",
      date: "2026-11-12",
      month: "2026-11",
      status: "Present",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("fees").doc("fee_bob").set({
      studentId: "stu_bob",
      studentUid: BOB_UID,
      studentName: "Bob",
      rollNumber: "R2",
      className: "Class 1",
      title: "Tuition",
      feeType: "Tuition",
      month: "2026-11",
      year: "2026",
      totalAmount: 2000,
      paidAmount: 2000,
      pendingAmount: 0,
      status: "Paid",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = aliceCtx().firestore();
  await assertFails(aliceDb.collection("attendance").doc("2026-11-12_bob").get());
  await assertFails(aliceDb.collection("attendance").where("studentUid", "==", BOB_UID).get());
  await assertFails(aliceDb.collection("fees").doc("fee_bob").get());
  await assertFails(aliceDb.collection("fees").where("studentUid", "==", BOB_UID).get());
});

test("Examination Engine: Admin manages sessions, roll numbers, marks sheets, generated cards, grading config, and immutable audit logs; incomplete results cannot be published", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertSucceeds(
    adminDb.collection("exam_sessions").doc("sess_2026").set({
      name: "Salana Imtihan 2026",
      urduTitle: "سالانہ امتحان 2026",
      academicYear: "2026-2027",
      rollPrefix: "JMB",
      startingRollNumber: 1001,
      isActive: true,
      isPublished: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("roll_numbers").doc("sess_2026__12345").set({
      sessionId: "sess_2026",
      rollNumber: "12345",
      normalizedRoll: "12345",
      studentId: "stu_alice",
      studentName: "Muhammad Ahmad",
      classId: "cls_1",
      className: "Dars-e-Nizami",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("roll_numbers").doc("sess_2026__12345").get());

  await assertSucceeds(
    adminDb.collection("institute_settings").doc("grading").set({
      requireAllSubjectsPassed: true,
      passStatusUrdu: "پاس",
      failStatusUrdu: "فیل",
      bands: [
        { grade: "A+", minPercentage: 85, urduDivision: "ممتاز" },
        { grade: "A", minPercentage: 70, urduDivision: "اول" },
        { grade: "B", minPercentage: 55, urduDivision: "دوم" },
        { grade: "C", minPercentage: 40, urduDivision: "سوم" },
        { grade: "F", minPercentage: 0, urduDivision: "فیل" },
      ],
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("student_marks").doc("ex1_stu_alice").set({
      examId: "ex1",
      sessionId: "sess_2026",
      studentId: "stu_alice",
      rollNumber: "12345",
      classId: "cls_1",
      entries: [
        { subjectId: "sub1", subjectName: "Quran Majeed", urduName: "قرآن مجید", obtainedMarks: 95, maxMarks: 100, passingMarks: 40, isEntered: true }
      ],
      missingSubjectsCount: 0,
      updatedBy: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("student_marks").doc("ex1_stu_alice").get());

  // Incomplete result MUST be blocked if isPublished == true
  await assertFails(
    adminDb.collection("results").doc("ex1_stu_incomplete").set({
      examId: "ex1",
      examName: "Salana 2026",
      sessionId: "sess_2026",
      sessionName: "Salana Imtihan 2026",
      academicYear: "2026-2027",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Muhammad Ahmad",
      fatherName: "Muhammad Ismail",
      rollNumber: "12345",
      classId: "cls_1",
      className: "Dars-e-Nizami",
      district: "Lahore",
      subjectMarks: [],
      totalMarks: 100,
      obtainedMarks: 0,
      percentage: 0,
      grade: "Incomplete",
      urduDivision: "نامکمل",
      passFailStatus: "Incomplete",
      resultState: "Incomplete",
      missingSubjectsCount: 1,
      isPublished: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Incomplete result allowed only when unpublished
  await assertSucceeds(
    adminDb.collection("results").doc("ex1_stu_incomplete").set({
      examId: "ex1",
      examName: "Salana 2026",
      sessionId: "sess_2026",
      sessionName: "Salana Imtihan 2026",
      academicYear: "2026-2027",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Muhammad Ahmad",
      fatherName: "Muhammad Ismail",
      rollNumber: "12345",
      classId: "cls_1",
      className: "Dars-e-Nizami",
      district: "Lahore",
      subjectMarks: [],
      totalMarks: 100,
      obtainedMarks: 0,
      percentage: 0,
      grade: "Incomplete",
      urduDivision: "نامکمل",
      passFailStatus: "Incomplete",
      resultState: "Incomplete",
      missingSubjectsCount: 1,
      isPublished: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Generated result card: published readable by owner student only
  await assertSucceeds(
    adminDb.collection("generated_result_cards").doc("ex1_stu_alice").set({
      resultId: "ex1_stu_alice",
      examId: "ex1",
      examName: "Salana 2026",
      sessionId: "sess_2026",
      sessionName: "Salana Imtihan 2026",
      academicYear: "2026-2027",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Muhammad Ahmad",
      fatherName: "Muhammad Ismail",
      rollNumber: "12345",
      classId: "cls_1",
      className: "Dars-e-Nizami",
      district: "Lahore",
      subjectMarks: [{ subjectName: "Quran Majeed", obtainedMarks: 95, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 95,
      percentage: 95,
      grade: "A+",
      urduDivision: "اول",
      passFailStatus: "Pass",
      templateId: "jamiah_urdu_v1",
      isPublished: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("generated_result_cards").where("studentUid", "==", ALICE_UID).where("isPublished", "==", true).get()
  );
  await assertFails(bobCtx().firestore().collection("generated_result_cards").doc("ex1_stu_alice").get());

  // Audit logs: create allowed for admin, update/delete always denied
  await assertSucceeds(
    adminDb.collection("result_audit_logs").doc("audit_1").set({
      resultId: "ex1_stu_alice",
      examId: "ex1",
      studentId: "stu_alice",
      rollNumber: "12345",
      action: "Published",
      summary: "Published result for roll 12345",
      previousState: "Draft",
      newState: "Published",
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      createdAt: now,
    })
  );
  await assertFails(adminDb.collection("result_audit_logs").doc("audit_1").update({ action: "Tampered" }));
  await assertFails(adminDb.collection("result_audit_logs").doc("audit_1").delete());

  // Roll-number-only public_results lookup
  await assertSucceeds(
    adminDb.collection("public_results").doc("12345").set({
      examId: "ex1",
      examName: "Salana 2026",
      sessionId: "sess_2026",
      sessionName: "Salana Imtihan 2026",
      academicYear: "2026-2027",
      studentName: "Muhammad Ahmad",
      fatherName: "Muhammad Ismail",
      rollNumber: "12345",
      className: "Dars-e-Nizami",
      district: "Lahore",
      subjectMarks: [{ subjectName: "Quran Majeed", obtainedMarks: 95, totalMarks: 100, passingMarks: 40 }],
      totalMarks: 100,
      obtainedMarks: 95,
      percentage: 95,
      grade: "A+",
      urduDivision: "اول",
      passFailStatus: "Pass",
      cardId: "ex1_stu_alice",
      isPublished: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(publicDb.collection("public_results").doc("12345").get());
  await assertFails(publicDb.collection("public_results").get());
});

test("EasyPaisa Settings & Payment Submissions: admin configures EasyPaisa, student submits Pending proof only for own voucher, student cannot self-verify or hijack", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  // Seed a voucher belonging to Alice
  await assertSucceeds(
    adminDb.collection("fees").doc("vch_alice_1").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice",
      rollNumber: "JMB-101",
      className: "Dars-e-Nizami A",
      title: "December Tuition Fee",
      feeType: "Tuition",
      month: "2026-12",
      year: "2026",
      billingPeriod: "2026_2026-12_tuition",
      voucherNumber: "VCH-202612-101-001",
      issueDate: "2026-12-01",
      dueDate: "2026-12-10",
      totalAmount: 3000,
      paidAmount: 0,
      pendingAmount: 3000,
      status: "Unpaid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Students cannot edit EasyPaisa settings; unauthenticated users cannot read it
  await assertFails(
    aliceDb.collection("institute_settings").doc("easypaisa").set({
      isEnabled: true,
      accountNumber: "03001112233",
      instructions: "Hijack",
      updatedAt: now,
    })
  );
  await assertFails(publicDb.collection("institute_settings").doc("easypaisa").get());

  // Admin enables & sets EasyPaisa number
  await assertSucceeds(
    adminDb.collection("institute_settings").doc("easypaisa").set({
      isEnabled: true,
      accountNumber: "03110009999",
      accountTitle: "Jamiah Account",
      instructions: "Send fee and enter TID",
      requireProofImage: false,
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("institute_settings").doc("easypaisa").get());

  // Student cannot submit with status 'Paid' or 'Verified' directly
  await assertFails(
    aliceDb.collection("payment_submissions").doc("sub_bad_status").set({
      voucherId: "vch_alice_1",
      voucherNumber: "VCH-202612-101-001",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice",
      rollNumber: "JMB-101",
      className: "Dars-e-Nizami A",
      feeTitle: "December Tuition Fee",
      submittedAmount: 3000,
      paymentMethod: "EasyPaisa",
      transactionId: "EP-TID-998877",
      status: "Paid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot submit a payment against Alice's voucher
  await assertFails(
    bobDb.collection("payment_submissions").doc("sub_bob_hijack").set({
      voucherId: "vch_alice_1",
      voucherNumber: "VCH-202612-101-001",
      studentId: "stu_bob",
      studentUid: BOB_UID,
      studentName: "Bob",
      rollNumber: "JMB-102",
      className: "Dars-e-Nizami A",
      feeTitle: "December Tuition Fee",
      submittedAmount: 3000,
      paymentMethod: "EasyPaisa",
      transactionId: "EP-TID-12345",
      status: "Pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice submits a valid Pending payment for her own voucher
  await assertSucceeds(
    aliceDb.collection("payment_submissions").doc("sub_alice_1").set({
      voucherId: "vch_alice_1",
      voucherNumber: "VCH-202612-101-001",
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice",
      rollNumber: "JMB-101",
      className: "Dars-e-Nizami A",
      feeTitle: "December Tuition Fee",
      billingPeriod: "2026_2026-12_tuition",
      submittedAmount: 3000,
      paymentMethod: "EasyPaisa",
      transactionId: "EP-TID-554433",
      studentNote: "Paid today",
      status: "Pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student reads own submissions, blocked from others and unfiltered list; cannot self-approve
  await assertSucceeds(aliceDb.collection("payment_submissions").where("studentUid", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("payment_submissions").get());
  await assertFails(bobDb.collection("payment_submissions").doc("sub_alice_1").get());
  await assertFails(
    aliceDb.collection("payment_submissions").doc("sub_alice_1").update({
      status: "Paid",
      updatedAt: new Date(),
    })
  );

  // Admin can verify and mark Paid
  await assertSucceeds(
    adminDb.collection("payment_submissions").doc("sub_alice_1").update({
      status: "Paid",
      adminNote: "Verified on statement",
      reviewedBy: ADMIN_EMAIL,
      reviewedAt: new Date(),
      updatedAt: new Date(),
    })
  );
});

test("Eid Skin Collection Portal: strictly admin-only, schema-validated, and isolated from students", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  // Admin creates a registered portal student enrollment and a manual portal student
  await assertSucceeds(
    adminDb.collection("eid_skin_students").doc("reg_stu_1").set({
      sourceType: "REGISTERED",
      registeredStudentId: "stu_1",
      name: "محمد احمد رضا",
      rollNumber: "JMB-101",
      className: "Hifz A",
      photoBase64: "",
      photoUrl: "",
      totalSkins: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("eid_skin_students").doc("man_1").set({
      sourceType: "MANUAL",
      registeredStudentId: "",
      name: "محمد رضوان",
      rollNumber: "",
      className: "",
      photoBase64: "",
      photoUrl: "",
      totalSkins: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin adds and updates an individual skin record
  await assertSucceeds(
    adminDb.collection("eid_skin_records").doc("skin_1").set({
      portalStudentId: "reg_stu_1",
      studentName: "محمد احمد رضا",
      skinName: "بکری کی کھال",
      photoBase64: "abc123base64",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("eid_skin_records").doc("skin_1").update({
      skinName: "گائے کی کھال",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampering createdAt or portalStudentId
  await assertFails(
    adminDb.collection("eid_skin_records").doc("skin_1").update({
      portalStudentId: "man_1",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    adminDb.collection("eid_skin_students").doc("man_1").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Students and unauthenticated users cannot read or write Eid Skin collections
  await assertFails(aliceDb.collection("eid_skin_students").get());
  await assertFails(aliceDb.collection("eid_skin_records").get());
  await assertFails(publicDb.collection("eid_skin_students").get());
  await assertFails(publicDb.collection("eid_skin_records").get());
  await assertFails(
    aliceDb.collection("eid_skin_records").doc("skin_bad").set({
      portalStudentId: "reg_stu_1",
      studentName: "Alice",
      skinName: "Unauthorized",
      photoBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can list and delete
  await assertSucceeds(adminDb.collection("eid_skin_students").get());
  await assertSucceeds(adminDb.collection("eid_skin_records").get());
  await assertSucceeds(adminDb.collection("eid_skin_records").doc("skin_1").delete());
  await assertSucceeds(adminDb.collection("eid_skin_students").doc("man_1").delete());
});

test("Eid Skin quantity/notes validation: optional positive quantity allowed, negative rejected", async () => {
  const adminDb = adminCtx().firestore();
  const now = new Date();
  await assertSucceeds(
    adminDb.collection("eid_skin_records").doc("skin_qty_ok").set({
      portalStudentId: "reg_stu_1",
      studentName: "محمد احمد",
      skinName: "بکری کی کھال",
      quantity: 5,
      entryDate: "2026-06-17",
      notes: "Collected near Masjid",
      photoBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("eid_skin_records").doc("skin_qty_neg").set({
      portalStudentId: "reg_stu_1",
      studentName: "محمد احمد",
      skinName: "بکری کی کھال",
      quantity: -1,
      photoBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Student ID Cards & Public Verification: admin manages cards, student reads own card, public gets by token only with no listing", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();
  const token = "a1b2c3d4e5f60718293a4b5c6d7e8f90";

  await assertSucceeds(
    adminDb.collection("student_id_cards").doc("card_2026_2027_stu_alice").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      fullName: "Alice Khan",
      fatherName: "Tariq Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      photoBase64: "",
      photoUrl: "",
      qrToken: token,
      verificationUrl: `https://jamiahmuhammadiahbadaria.ai.studio/verify/${token}`,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student isolation on ID cards
  await assertSucceeds(aliceDb.collection("student_id_cards").doc("card_2026_2027_stu_alice").get());
  await assertSucceeds(aliceDb.collection("student_id_cards").where("studentUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("student_id_cards").doc("card_2026_2027_stu_alice").get());
  await assertFails(publicDb.collection("student_id_cards").doc("card_2026_2027_stu_alice").get());
  await assertFails(
    aliceDb.collection("student_id_cards").doc("card_2026_2027_stu_alice").update({
      status: "REVOKED",
      updatedAt: new Date(),
    })
  );

  // Public verification doc: get by exact token allowed, list DENIED, non-admin write DENIED
  await assertSucceeds(
    adminDb.collection("public_card_verifications").doc(token).set({
      cardId: "card_2026_2027_stu_alice",
      studentId: "stu_alice",
      fullName: "Alice Khan",
      rollNumber: "JMB-101",
      className: "Hifz A",
      academicSession: "2026-2027",
      photoBase64: "",
      photoUrl: "",
      status: "ACTIVE",
      updatedAt: now,
    })
  );
  await assertSucceeds(publicDb.collection("public_card_verifications").doc(token).get());
  await assertFails(publicDb.collection("public_card_verifications").get());
  await assertFails(aliceDb.collection("public_card_verifications").get());
  await assertFails(
    aliceDb.collection("public_card_verifications").doc(token).update({
      status: "REVOKED",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(adminDb.collection("public_card_verifications").doc(token).delete());
});

test("Student Document Management: strictly private, admin CRUD, student read gated on allowStudentAccess including chunks", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  // Document categories & checklist settings
  await assertSucceeds(
    adminDb.collection("document_categories").doc("custom_medical").set({
      name: "Medical Certificate",
      urduLabel: "میڈیکل سرٹیفکیٹ",
      isBuiltIn: false,
      sortOrder: 20,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("document_categories").doc("custom_medical").get());
  await assertFails(publicDb.collection("document_categories").doc("custom_medical").get());
  await assertFails(
    aliceDb.collection("document_categories").doc("custom_hack").set({
      name: "Hack",
      urduLabel: "",
      isBuiltIn: false,
      sortOrder: 99,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("institute_settings").doc("documents").set({
      mandatoryCategoryIds: ["admission_form", "student_b_form", "father_cnic"],
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("institute_settings").doc("documents").set({
      mandatoryCategoryIds: [],
      updatedBy: ALICE_EMAIL,
      updatedAt: now,
    })
  );

  // Private document (allowStudentAccess = false)
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_private").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      categoryId: "student_b_form",
      categoryName: "Student B-Form",
      fileName: "bform.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 12000,
      storageMode: "chunked_base64",
      inlineDataBase64: "",
      chunkCount: 1,
      status: "VERIFIED",
      notes: "Internal copy",
      rejectionReason: "",
      allowStudentAccess: false,
      uploadedBy: ADMIN_EMAIL,
      reviewedBy: ADMIN_EMAIL,
      reviewedAt: now,
      versionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_private").collection("chunks").doc("chunk_0").set({
      index: 0,
      data: "JVBERi0xLjQK",
      updatedAt: now,
    })
  );

  // Private document & chunks MUST be blocked for student, other student, and public
  await assertFails(aliceDb.collection("student_documents").doc("doc_alice_private").get());
  await assertFails(aliceDb.collection("student_documents").doc("doc_alice_private").collection("chunks").doc("chunk_0").get());
  await assertFails(bobDb.collection("student_documents").doc("doc_alice_private").get());
  await assertFails(publicDb.collection("student_documents").doc("doc_alice_private").get());
  await assertFails(aliceDb.collection("student_documents").get());

  // Shared document (allowStudentAccess = true)
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_shared").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      categoryId: "admission_form",
      categoryName: "Admission Form",
      fileName: "admission.jpg",
      mimeType: "image/jpeg",
      fileSizeBytes: 8500,
      storageMode: "chunked_base64",
      inlineDataBase64: "",
      chunkCount: 1,
      status: "VERIFIED",
      notes: "Shared with student",
      rejectionReason: "",
      allowStudentAccess: true,
      uploadedBy: ADMIN_EMAIL,
      reviewedBy: ADMIN_EMAIL,
      reviewedAt: now,
      versionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_shared").collection("chunks").doc("chunk_0").set({
      index: 0,
      data: "/9j/4AAQSkZJRg==",
      updatedAt: now,
    })
  );

  // Owning student CAN read explicitly permitted doc & list chunks; Bob & public CANNOT
  await assertSucceeds(aliceDb.collection("student_documents").doc("doc_alice_shared").get());
  await assertSucceeds(
    aliceDb.collection("student_documents")
      .where("studentUid", "==", ALICE_UID)
      .where("allowStudentAccess", "==", true)
      .get()
  );
  await assertSucceeds(aliceDb.collection("student_documents").doc("doc_alice_shared").collection("chunks").doc("chunk_0").get());
  await assertSucceeds(aliceDb.collection("student_documents").doc("doc_alice_shared").collection("chunks").get());
  await assertFails(aliceDb.collection("student_documents").doc("doc_alice_private").collection("chunks").get());
  await assertFails(bobDb.collection("student_documents").doc("doc_alice_shared").get());
  await assertFails(bobDb.collection("student_documents").doc("doc_alice_shared").collection("chunks").doc("chunk_0").get());
  await assertFails(bobDb.collection("student_documents").doc("doc_alice_shared").collection("chunks").get());
  await assertFails(publicDb.collection("student_documents").doc("doc_alice_shared").get());
  await assertFails(
    aliceDb.collection("student_documents").doc("doc_alice_shared").update({
      status: "REJECTED",
      updatedAt: new Date(),
    })
  );

  // JMB Native Storage chunked PDF up to 5 MB (40 chunks max) + jmb_vault storagePath
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_jmb_5mb").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      categoryId: "admission_form",
      categoryName: "Admission Form",
      fileName: "admission_scan_multipage.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 3670016,
      storageMode: "chunked_base64",
      googleDriveFileId: "",
      downloadUrl: "jmb://vault/student_documents/stu_alice/doc_alice_jmb_5mb",
      storagePath: "jmb_vault/student_documents/stu_alice/admission_form/doc_alice_jmb_5mb/admission_scan_multipage.pdf",
      inlineDataBase64: "",
      chunkCount: 28,
      status: "UPLOADED",
      notes: "Scanned Admission Form",
      rejectionReason: "",
      allowStudentAccess: true,
      uploadedBy: ADMIN_EMAIL,
      reviewedBy: "",
      reviewedAt: null,
      versionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_jmb_5mb").collection("chunks").doc("chunk_27").set({
      index: 27,
      data: "JVBERi0xLjQK",
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("student_documents").doc("doc_alice_jmb_5mb").collection("chunks").get());
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_jmb_5mb").collection("chunks").doc("chunk_27").delete()
  );

  // Firebase Storage document metadata (up to 15 MB) requires storagePath + downloadUrl
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_storage_1").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      categoryId: "certificates",
      categoryName: "Certificates",
      fileName: "character_cert.webp",
      mimeType: "image/webp",
      fileSizeBytes: 5242880,
      storageMode: "firebase_storage",
      downloadUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/cert.webp?alt=media",
      storagePath: "student_documents/stu_alice/certificates/doc_alice_storage_1_character_cert.webp",
      inlineDataBase64: "",
      chunkCount: 0,
      status: "UPLOADED",
      notes: "Scanned certificate",
      rejectionReason: "",
      allowStudentAccess: false,
      uploadedBy: ADMIN_EMAIL,
      reviewedBy: "",
      reviewedAt: null,
      versionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("student_documents").doc("doc_bad_storage_no_url").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      categoryId: "certificates",
      categoryName: "Certificates",
      fileName: "cert.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 120000,
      storageMode: "firebase_storage",
      downloadUrl: "",
      storagePath: "",
      inlineDataBase64: "",
      chunkCount: 0,
      status: "UPLOADED",
      notes: "",
      rejectionReason: "",
      allowStudentAccess: false,
      uploadedBy: ADMIN_EMAIL,
      reviewedBy: "",
      reviewedAt: null,
      versionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Google Drive document metadata (up to 15 MB) requires googleDriveFileId
  await assertSucceeds(
    adminDb.collection("student_documents").doc("doc_alice_drive_1").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice Khan",
      rollNumber: "JMB-101",
      classId: "cls_1",
      className: "Hifz A",
      academicSession: "2026-2027",
      categoryId: "certificates",
      categoryName: "Certificates",
      fileName: "degree_cert.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 10485760,
      storageMode: "google_drive",
      googleDriveFileId: "1AbCdEfGhIjKlMnOpQrStUvWxYz_123456",
      downloadUrl: "https://drive.google.com/uc?id=1AbCdEfGhIjKlMnOpQrStUvWxYz_123456&export=download",
      storagePath: "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz_123456/view",
      inlineDataBase64: "",
      chunkCount: 0,
      status: "UPLOADED",
      notes: "Saved in Google Drive",
      rejectionReason: "",
      allowStudentAccess: true,
      uploadedBy: ADMIN_EMAIL,
      reviewedBy: "",
      reviewedAt: null,
      versionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  // Shared Google Drive doc is readable by student
  await assertSucceeds(aliceDb.collection("student_documents").doc("doc_alice_drive_1").get());
});

test("Urdu Date Sheets: signed-in read, admin create/update/delete, non-admin write denied", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertSucceeds(
    adminDb.collection("date_sheets").doc("ds_2026_annual_hifz").set({
      jamiahNameUrdu: "جامعہ محمدیہ بدریہ",
      examType: "ANNUAL",
      examTitleUrdu: "سالانہ امتحان",
      academicSession: "2026-2027",
      classId: "cls_1",
      className: "حفظ القرآن",
      section: "الف",
      entries: [
        {
          id: "e1",
          subjectUrdu: "القرآن الکریم / تجوید",
          subjectArabic: "القرآن الكريم",
          dateIso: "2026-12-21",
          urduDayName: "پیر",
          startTime: "09:00",
          endTime: "12:00",
          roomOrNote: "ہال 1",
        },
      ],
      instructionsUrdu: "تمام طلبہ وقت پر حاضر ہوں۔",
      issueDateIso: "2026-12-01",
      authorizedSignatureTitle: "ناظم امتحانات",
      includePrincipalSignature: true,
      updatedBy: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("date_sheets").doc("ds_2026_annual_hifz").get());
  await assertSucceeds(aliceDb.collection("date_sheets").get());
  await assertFails(publicDb.collection("date_sheets").get());
  await assertFails(
    aliceDb.collection("date_sheets").doc("ds_2026_annual_hifz").update({
      examTitleUrdu: "Tampered",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(adminDb.collection("date_sheets").doc("ds_2026_annual_hifz").delete());
});

test("Student Portal Binding & Uploaded ID Cards: student data & uploaded ID cards load without any fee voucher, isolated across students", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();
  const now = new Date();
  const token1 = "f1e2d3c4b5a69788796a5b4c3d2e1f00";
  const token2 = "00112233445566778899aabbccddeeff";

  // Admin registers Student 1 (Alice) and Student 2 (Bob), NO vouchers created for either
  await assertSucceeds(
    adminDb.collection("students").doc("stu_v10_alice").set({
      studentUid: ALICE_UID,
      linkedEmail: ALICE_EMAIL,
      name: "Ayesha Siddiqua",
      fatherName: "Muhammad Usman",
      rollNumber: "JMB-901",
      username: "ayesha901",
      classId: "c1",
      className: "Alimiyyah 1",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("students").doc("stu_v10_bob").set({
      studentUid: BOB_UID,
      linkedEmail: BOB_EMAIL,
      name: "Bilal Ahmed",
      fatherName: "Tariq Ahmed",
      rollNumber: "JMB-902",
      username: "bilal902",
      classId: "c1",
      className: "Alimiyyah 1",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student user doc can bind ONLY their own verified studentId (cannot spoof another student's studentId)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Ayesha",
      role: "student",
      studentId: "stu_v10_bob",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Ayesha",
      role: "student",
      studentId: "stu_v10_alice",
      rollNumber: "JMB-901",
      username: "ayesha901",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: BOB_EMAIL,
      displayName: "Bilal",
      role: "student",
      studentId: "stu_v10_bob",
      rollNumber: "JMB-902",
      username: "bilal902",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin uploads an actual custom ID card file for Alice BEFORE backfill (simulating blank studentUid on card)
  await assertSucceeds(
    adminDb.collection("student_id_cards").doc("card_2026_2027_stu_v10_alice").set({
      studentId: "stu_v10_alice",
      studentUid: "",
      fullName: "Ayesha Siddiqua",
      fatherName: "Muhammad Usman",
      rollNumber: "JMB-901",
      classId: "c1",
      className: "Alimiyyah 1",
      academicSession: "2026-2027",
      photoBase64: "",
      photoUrl: "",
      qrToken: token1,
      verificationUrl: `https://jamiahmuhammadiahbadaria.ai.studio/verify/${token1}`,
      status: "ACTIVE",
      cardType: "UPLOADED",
      uploadedCardUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/card_alice.jpg?alt=media",
      uploadedCardStoragePath: "student_id_cards/stu_v10_alice/card_alice.jpg",
      uploadedCardFileName: "ayesha_id_card.jpg",
      uploadedCardMimeType: "image/jpeg",
      uploadedCardSizeBytes: 245000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin uploads an actual custom ID card PDF for Bob
  await assertSucceeds(
    adminDb.collection("student_id_cards").doc("card_2026_2027_stu_v10_bob").set({
      studentId: "stu_v10_bob",
      studentUid: BOB_UID,
      fullName: "Bilal Ahmed",
      fatherName: "Tariq Ahmed",
      rollNumber: "JMB-902",
      classId: "c1",
      className: "Alimiyyah 1",
      academicSession: "2026-2027",
      photoBase64: "",
      photoUrl: "",
      qrToken: token2,
      verificationUrl: `https://jamiahmuhammadiahbadaria.ai.studio/verify/${token2}`,
      status: "ACTIVE",
      cardType: "UPLOADED",
      uploadedCardUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/card_bob.pdf?alt=media",
      uploadedCardStoragePath: "student_id_cards/stu_v10_bob/card_bob.pdf",
      uploadedCardFileName: "bilal_id_card.pdf",
      uploadedCardMimeType: "application/pdf",
      uploadedCardSizeBytes: 512000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Issue a voucher ONLY for Alice (Student 1); Bob (Student 2) has ZERO vouchers
  await assertSucceeds(
    adminDb.collection("fees").doc("vch_alice_only").set({
      studentId: "stu_v10_alice",
      studentUid: ALICE_UID,
      studentName: "Ayesha Siddiqua",
      rollNumber: "JMB-901",
      className: "Alimiyyah 1",
      title: "Tuition",
      feeType: "Tuition",
      month: "2026-12",
      year: "2026",
      totalAmount: 1500,
      paidAmount: 0,
      pendingAmount: 1500,
      status: "Unpaid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // TEST B: Alice queries her uploaded ID card via BOTH studentId (even when studentUid was "") and studentUid
  await assertSucceeds(aliceDb.collection("student_id_cards").where("studentId", "==", "stu_v10_alice").get());
  await assertSucceeds(aliceDb.collection("student_id_cards").where("studentUid", "==", ALICE_UID).get());

  // TEST A & E: Bob has ZERO vouchers, yet reads his own profile, fees (empty), attendance, and uploaded ID card
  await assertSucceeds(bobDb.collection("students").where("studentUid", "==", BOB_UID).get());
  await assertSucceeds(bobDb.collection("student_id_cards").where("studentId", "==", "stu_v10_bob").get());
  await assertSucceeds(bobDb.collection("fees").where("studentId", "==", "stu_v10_bob").get());
  await assertSucceeds(bobDb.collection("attendance").where("studentId", "==", "stu_v10_bob").get());

  // Strict cross-student isolation: Alice cannot read Bob's uploaded card, nor can Bob read Alice's card or voucher
  await assertFails(aliceDb.collection("student_id_cards").where("studentId", "==", "stu_v10_bob").get());
  await assertFails(bobDb.collection("student_id_cards").where("studentId", "==", "stu_v10_alice").get());
  await assertFails(bobDb.collection("fees").doc("vch_alice_only").get());
  await assertFails(bobDb.collection("fees").where("studentId", "==", "stu_v10_alice").get());
});

test("v22 Homework/Behaviour/Cleanliness: admin create & update (including legacy doc missing createdAt)", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("cls_v22_1").set({
      name: "Class A",
      academicYear: "2026-2027",
      updatedAt: new Date(),
    });
    // Legacy records without createdAt
    await db.collection("homework_records").doc("hw_legacy_1").set({
      studentId: "stu_v22_1",
      studentName: "Zaid",
      classId: "cls_v22_1",
      className: "Class A",
      dateIso: "2026-12-20",
      isCompleted: true,
      status: "COMPLETE",
      updatedAt: new Date(),
    });
    await db.collection("behaviour_records").doc("beh_legacy_1").set({
      studentId: "stu_v22_1",
      studentName: "Zaid",
      classId: "cls_v22_1",
      className: "Class A",
      dateIso: "2026-12-20",
      rating: "NORMAL",
      updatedAt: new Date(),
    });
    await db.collection("cleanliness_records").doc("cln_legacy_1").set({
      studentId: "stu_v22_1",
      studentName: "Zaid",
      classId: "cls_v22_1",
      className: "Class A",
      dateIso: "2026-12-20",
      rating: "NORMAL",
      updatedAt: new Date(),
    });
  });

  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();

  // Admin can update legacy docs missing createdAt while backfilling createdAt
  await assertSucceeds(
    adminDb.collection("homework_records").doc("hw_legacy_1").update({
      isCompleted: false,
      status: "PARTIAL",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    adminDb.collection("behaviour_records").doc("beh_legacy_1").update({
      rating: "GOOD",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    adminDb.collection("cleanliness_records").doc("cln_legacy_1").update({
      rating: "GOOD",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  // Admin can create fresh homework/behaviour/cleanliness records
  await assertSucceeds(
    adminDb.collection("homework_records").doc("hw_new_1").set({
      studentId: "stu_v22_1",
      studentName: "Zaid",
      classId: "cls_v22_1",
      className: "Class A",
      dateIso: "2026-12-24",
      isCompleted: true,
      status: "COMPLETE",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  // Student cannot write homework records
  await assertFails(
    aliceDb.collection("homework_records").doc("hw_stu_bad").set({
      studentId: "stu_v22_1",
      studentName: "Alice",
      classId: "cls_v22_1",
      className: "Class A",
      dateIso: "2026-12-24",
      isCompleted: true,
      status: "COMPLETE",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
});

test("v22 Teacher class-scoping on homework records & student deletion restrictions", async () => {
  const TEACHER_UID = "teacher_uid_v22";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      role: "teacher",
      isActive: true,
      assignedClasses: ["cls_1"],
      updatedAt: new Date(),
    });
    await db.collection("teachers").doc("tchr_v22").set({
      teacherUid: TEACHER_UID,
      name: "Ustad Tariq",
      isActive: true,
      assignedClasses: ["cls_1"],
      updatedAt: new Date(),
    });
    await db.collection("students").doc("stu_del_1").set({
      fullName: "Delete Target",
      rollNumber: "10",
      classId: "cls_1",
      className: "Class 1",
      studentUid: ALICE_UID,
      username: "deletetarget",
      createdAt: new Date(),
      updatedAt: new Date(),
    });
    await db.collection("account_claims").doc("deletetarget").set({
      studentId: "stu_del_1",
      studentUid: ALICE_UID,
      username: "deletetarget",
      createdAt: new Date(),
      updatedAt: new Date(),
    });
    await db.collection("chat_directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Delete Target",
      role: "student",
      updatedAt: new Date(),
    });
    await db.collection("homework_records").doc("hw_del_1").set({
      studentId: "stu_del_1",
      studentName: "Delete Target",
      classId: "cls_1",
      className: "Class 1",
      dateIso: "2026-12-20",
      isCompleted: true,
      status: "COMPLETE",
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: "tariq@jmb.edu",
    email_verified: true,
  }).firestore();
  const aliceDb = aliceCtx().firestore();
  const adminDb = adminCtx().firestore();

  // Teacher allowed for assigned class cls_1, denied for unassigned cls_2
  await assertSucceeds(
    teacherDb.collection("homework_records").doc("hw_t_ok").set({
      studentId: "stu_del_1",
      studentName: "Delete Target",
      classId: "cls_1",
      className: "Class 1",
      dateIso: "2026-12-24",
      isCompleted: true,
      status: "COMPLETE",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
  await assertFails(
    teacherDb.collection("homework_records").doc("hw_t_denied").set({
      studentId: "stu_other",
      studentName: "Other",
      classId: "cls_2",
      className: "Class 2",
      dateIso: "2026-12-24",
      isCompleted: true,
      status: "COMPLETE",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  // Student and teacher cannot delete students
  await assertFails(aliceDb.collection("students").doc("stu_del_1").delete());
  await assertFails(teacherDb.collection("students").doc("stu_del_1").delete());

  // Admin can batch cascade-delete student and all related records
  const batch = adminDb.batch();
  batch.delete(adminDb.collection("students").doc("stu_del_1"));
  batch.delete(adminDb.collection("account_claims").doc("deletetarget"));
  batch.delete(adminDb.collection("chat_directory").doc(ALICE_UID));
  batch.delete(adminDb.collection("homework_records").doc("hw_del_1"));
  await assertSucceeds(batch.commit());
});

test("Master Upgrade v24: smart_notifications, schedules, settlements, absence_inquiries, vault, audit logs & fcm_tokens", async () => {
  const TEACHER_UID = "teacher_v24_uid";
  const now = new Date();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("teachers").doc("t_v24").set({
      teacherUid: TEACHER_UID,
      name: "Ustad Tariq",
      email: "tariq24@jmb.edu",
      phone: "0300-0000000",
      isActive: true,
      assignedClasses: ["cls_1"],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      role: "teacher",
      teacherId: "t_v24",
      email: "tariq24@jmb.edu",
      displayName: "Ustad Tariq",
      isActive: true,
      assignedClasses: ["cls_1"],
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = adminCtx().firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: "tariq24@jmb.edu",
    email_verified: true,
  }).firestore();
  const aliceDb = aliceCtx().firestore();

  // Admin & teacher can create smart notifications; student cannot read/write them
  await assertSucceeds(
    adminDb.collection("smart_notifications").doc("n_1").set({
      dedupeKey: "unmarked_2026-12-24_cls_1",
      title: "ATTENDANCE NOT MARKED",
      body: "Class 8 A attendance not marked.",
      category: "ATTENDANCE_NOT_MARKED",
      priority: "URGENT",
      classId: "cls_1",
      className: "Class 8 A",
      dateIso: "2026-12-24",
      isRead: false,
      targetRole: "teacher",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("smart_notifications").doc("n_1").get());
  await assertSucceeds(
    teacherDb.collection("smart_notifications").doc("n_1").update({
      isRead: true,
      updatedAt: now,
    })
  );

  // Schedules: admin creates, teacher reads only
  await assertSucceeds(
    adminDb.collection("attendance_reminder_schedules").doc("sch_1").set({
      title: "Morning Schedule",
      scope: "ALL",
      deadlineTime: "09:00",
      reminderTimes: ["09:00", "09:30", "10:00"],
      workingDays: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat"],
      holidays: [],
      intervalMinutes: 30,
      escalationEnabled: true,
      escalationAfterMinutes: 45,
      isEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(teacherDb.collection("attendance_reminder_schedules").doc("sch_1").get());
  await assertFails(
    teacherDb.collection("attendance_reminder_schedules").doc("sch_2").set({
      title: "Unauthorized",
      scope: "ALL",
      deadlineTime: "08:00",
      reminderTimes: ["08:00"],
      workingDays: ["Mon"],
      intervalMinutes: 15,
      escalationEnabled: false,
      escalationAfterMinutes: 30,
      isEnabled: true,
      updatedAt: now,
    })
  );

  // Deadline settlement log
  await assertSucceeds(
    teacherDb.collection("deadline_settlements").doc("set_1").set({
      dateIso: "2026-12-24",
      classId: "cls_1",
      className: "Class 8 A",
      originalDeadline: "09:00",
      revisedDeadline: "10:30",
      sessionClosed: false,
      reason: "Assembly",
      createdAt: now,
    })
  );

  // Absence inquiries: teacher allowed for assigned class cls_1, denied for cls_2
  await assertSucceeds(
    teacherDb.collection("absence_inquiries").doc("inq_1").set({
      studentId: "stu_1",
      studentName: "Ali Raza",
      rollNumber: "05",
      classId: "cls_1",
      className: "Class 8 A",
      absentDateIso: "2026-12-24",
      status: "PENDING",
      parentContacted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    teacherDb.collection("absence_inquiries").doc("inq_2").set({
      studentId: "stu_9",
      studentName: "Other",
      classId: "cls_2",
      className: "Class 9 A",
      absentDateIso: "2026-12-24",
      status: "PENDING",
      parentContacted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Vault folders & immutable document audit logs
  await assertSucceeds(
    adminDb.collection("vault_folders").doc("fld_1").set({
      name: "Fee Sheets",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    teacherDb.collection("document_audit_logs").doc("aud_1").set({
      documentId: "doc_1",
      fileName: "fees.xlsx",
      action: "UPLOAD",
      actorEmail: "tariq24@jmb.edu",
      createdAt: now,
    })
  );
  await assertFails(teacherDb.collection("document_audit_logs").doc("aud_1").get());
  await assertFails(adminDb.collection("document_audit_logs").doc("aud_1").delete());

  // FCM tokens: user can save own token only, cannot spoof another user's uid
  await assertSucceeds(
    aliceDb.collection("fcm_tokens").doc("tok_alice").set({
      token: "fcm_valid_token_string_123456",
      uid: ALICE_UID,
      email: ALICE_EMAIL,
      role: "student",
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("fcm_tokens").doc("tok_spoof").set({
      token: "fcm_spoof_token_string_123456",
      uid: TEACHER_UID,
      email: ALICE_EMAIL,
      role: "teacher",
      updatedAt: now,
    })
  );

  // Settings: storage_quota & fee_reminders
  await assertSucceeds(
    adminDb.collection("institute_settings").doc("storage_quota").set({
      quotaBytes: 5 * 1024 * 1024 * 1024,
      warn80Enabled: true,
      warn90Enabled: true,
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("institute_settings").doc("fee_reminders").set({
      isEnabled: true,
      daysBeforeDue: [3, 1],
      daysAfterDue: [1, 3, 7],
      notifyRoles: ["admin"],
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
});

test("V26 Institutional Upgrade: dynamic portal feature enforcement, Muhtamim controls strictly admin-only, immutable audit logs, approvals, tasks, backup logs", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = aliceCtx().firestore();
  const now = new Date();
  const MUHTAMIM_UID = "muhtamim_uid_v26";
  const MUHTAMIM_EMAIL = "muhtamim@jmb.edu";
  const FIN_UID = "finance_head_v26";
  const FIN_EMAIL = "finhead@jmb.edu";

  const muhtamimDb = testEnv.authenticatedContext(MUHTAMIM_UID, {
    email: MUHTAMIM_EMAIL,
    email_verified: true,
  }).firestore();
  const finDb = testEnv.authenticatedContext(FIN_UID, {
    email: FIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Seed Muhtamim & Finance Head user profiles
  await assertSucceeds(
    adminDb.collection("users").doc(MUHTAMIM_UID).set({
      userId: MUHTAMIM_UID,
      email: MUHTAMIM_EMAIL,
      displayName: "Maulana Muhtamim",
      role: "muhtamim",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(FIN_UID).set({
      userId: FIN_UID,
      email: FIN_EMAIL,
      displayName: "Finance Head",
      role: "department_head",
      assignedPortalIds: ["prt_finance_v26"],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin seeds a fee record
  await assertSucceeds(
    adminDb.collection("fees").doc("fee_v26_1").set({
      studentId: "stu_1",
      studentUid: ALICE_UID,
      studentName: "Alice",
      rollNumber: "101",
      className: "Class 8",
      title: "Monthly Fee",
      feeType: "Tuition",
      month: "2026-12",
      year: "2026",
      totalAmount: 5000,
      paidAmount: 2000,
      pendingAmount: 3000,
      status: "Partial",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. Dynamic Finance Portal: FEE_COLLECTION enabled -> Finance Head CAN read fees
  await assertSucceeds(
    adminDb.collection("management_portals").doc("prt_finance_v26").set({
      name: "Finance Department",
      departmentName: "Finance Department",
      headEmails: [FIN_EMAIL],
      headUids: [FIN_UID],
      memberEmails: [],
      memberUids: [],
      enabledFeatureKeys: ["FEE_COLLECTION", "FEE_RECEIPTS"],
      isActive: true,
      isArchived: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(finDb.collection("fees").doc("fee_v26_1").get());

  // 2. Admin disables FEE_COLLECTION & FEE_RECEIPTS -> Finance Head IMMEDIATELY DENIED by Firestore Rules
  await assertSucceeds(
    adminDb.collection("management_portals").doc("prt_finance_v26").update({
      enabledFeatureKeys: [],
      updatedAt: new Date(),
    })
  );
  await assertFails(finDb.collection("fees").doc("fee_v26_1").get());

  // 3. Muhtamim CAN read institutional records (students/fees/departments/audit), CANNOT read muhtamim_controls
  await assertSucceeds(
    adminDb.collection("muhtamim_controls").doc("ctrl_1").set({
      email: MUHTAMIM_EMAIL,
      displayName: "Maulana Muhtamim",
      isEnabled: true,
      isSuspended: false,
      responsibilities: "Executive leadership",
      enabledModules: ["OVERVIEW", "STUDENTS", "FINANCE"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(muhtamimDb.collection("fees").doc("fee_v26_1").get());
  await assertFails(muhtamimDb.collection("muhtamim_controls").doc("ctrl_1").get());
  await assertFails(muhtamimDb.collection("muhtamim_controls").get());
  await assertFails(aliceDb.collection("muhtamim_controls").doc("ctrl_1").get());

  // 4. Immutable Audit Log: create allowed for staff, update/delete DENIED even for Admin
  await assertSucceeds(
    adminDb.collection("institutional_audit_logs").doc("aud_v26_1").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "CREATE_PORTAL",
      entityType: "PORTAL",
      entityId: "prt_finance_v26",
      summary: "Created Finance portal",
      createdAt: now,
    })
  );
  await assertSucceeds(muhtamimDb.collection("institutional_audit_logs").doc("aud_v26_1").get());
  await assertFails(adminDb.collection("institutional_audit_logs").doc("aud_v26_1").update({ action: "TAMPERED" }));
  await assertFails(adminDb.collection("institutional_audit_logs").doc("aud_v26_1").delete());

  // 5. Approvals & Tasks & Departments
  await assertSucceeds(
    adminDb.collection("departments").doc("dept_v26_1").set({
      name: "Finance Department",
      headEmail: FIN_EMAIL,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    finDb.collection("approval_requests").doc("apr_v26_1").set({
      category: "EXPENSE",
      title: "Library Books",
      status: "PENDING",
      requestedByUid: FIN_UID,
      requestedByEmail: FIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    muhtamimDb.collection("approval_requests").doc("apr_v26_1").update({
      status: "APPROVED",
      decisionNote: "Approved by Muhtamim",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    muhtamimDb.collection("institutional_tasks").doc("tsk_v26_1").set({
      title: "Audit Q4 Fees",
      priority: "HIGH",
      status: "PENDING",
      progressPercent: 0,
      assignedToEmail: FIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("institutional_tasks").doc("tsk_v26_1").get());

  // 6. Backup logs: Admin-only, immutable
  await assertSucceeds(
    adminDb.collection("backup_logs").doc("bkp_v26_1").set({
      backupType: "MANUAL_JSON_EXPORT",
      status: "COMPLETED",
      recordCount: 120,
      sizeBytes: 4096,
      createdAt: now,
    })
  );
  await assertFails(muhtamimDb.collection("backup_logs").doc("bkp_v26_1").get());
  await assertFails(adminDb.collection("backup_logs").doc("bkp_v26_1").delete());

  // 7. First-time Department Head self-binding succeeds ONLY when listed in active portal
  const NEW_DEPT_UID = "new_dept_head_uid_v26";
  const NEW_DEPT_EMAIL = "newdept@jmb.edu";
  const newDeptDb = testEnv.authenticatedContext(NEW_DEPT_UID, {
    email: NEW_DEPT_EMAIL,
    email_verified: true,
  }).firestore();
  const eveDb = testEnv.authenticatedContext("eve_uid_v26", {
    email: "eve@jmb.edu",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("management_portals").doc("prt_hr_v26").set({
      name: "HR Portal",
      departmentName: "Human Resources",
      headEmails: [NEW_DEPT_EMAIL],
      headUids: [],
      memberEmails: [],
      memberUids: [],
      enabledFeatureKeys: ["HR"],
      isActive: true,
      isArchived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Escalation to admin or binding by unassigned user fails
  await assertFails(
    newDeptDb.collection("users").doc(NEW_DEPT_UID).set({
      userId: NEW_DEPT_UID,
      email: NEW_DEPT_EMAIL,
      displayName: "New Dept",
      role: "admin",
      assignedPortalIds: ["prt_hr_v26"],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    eveDb.collection("users").doc("eve_uid_v26").set({
      userId: "eve_uid_v26",
      email: "eve@jmb.edu",
      displayName: "Eve",
      role: "department_head",
      assignedPortalIds: ["prt_hr_v26"],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Valid first-time department_head self-binding succeeds & grants HR access
  await assertSucceeds(
    newDeptDb.collection("users").doc(NEW_DEPT_UID).set({
      userId: NEW_DEPT_UID,
      email: NEW_DEPT_EMAIL,
      displayName: "HR Head",
      role: "department_head",
      assignedPortalIds: ["prt_hr_v26"],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("teachers").doc("tch_hr_v26").set({
      name: "Ustad Tariq",
      qualification: "Fazil",
      subjectSpecialty: "Fiqh",
      email: "tariq@jmb.edu",
      assignedClasses: ["cls_1"],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(newDeptDb.collection("teachers").doc("tch_hr_v26").get());
  await assertFails(newDeptDb.collection("fees").doc("fee_v26_1").get());
});


