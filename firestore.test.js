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




