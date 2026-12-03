const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();

const DATABASE_ID = "ai-studio-android-jamiahmu-c67dbc8b-19b6-4b20-a553-ba17475c4ceb";
const db = getFirestore(DATABASE_ID);
const auth = getAuth();

async function assertAdmin(request) {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  const email = request.auth.token.email;
  const emailVerified = request.auth.token.email_verified === true;
  if (emailVerified && email === "taalways1016@gmail.com") {
    return true;
  }
  const adminDoc = await db.collection("admins").doc(request.auth.uid).get();
  if (adminDoc.exists || request.auth.token.admin === true) {
    return true;
  }
  throw new HttpsError("permission-denied", "Administrator privileges required.");
}

/**
 * Protected Public Result Search
 * Returns ONLY a single published marksheet if the result portal is open.
 */
exports.searchPublishedResult = onCall(async (request) => {
  const { examId, rollNumber } = request.data || {};
  if (!rollNumber) {
    throw new HttpsError("invalid-argument", "rollNumber is required.");
  }

  const portalDoc = await db.collection("institute_settings").doc("portal").get();
  if (portalDoc.exists && portalDoc.data().isResultPortalOpen !== true) {
    throw new HttpsError("failed-precondition", "Result portal is currently closed.");
  }

  const normalizedRoll = String(rollNumber).trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "_");
  const primaryKey = examId && String(examId).trim() ? `${String(examId).trim()}_${normalizedRoll}` : normalizedRoll;
  let resultSnap = await db.collection("public_results").doc(primaryKey).get();

  if ((!resultSnap.exists || resultSnap.data().isPublished !== true) && primaryKey !== normalizedRoll) {
    resultSnap = await db.collection("public_results").doc(normalizedRoll).get();
  }

  if (!resultSnap.exists || resultSnap.data().isPublished !== true) {
    throw new HttpsError("not-found", "معذرت! اس رول نمبر کا کوئی نتیجہ موجود نہیں۔ براہِ کرم اپنا رول نمبر درست درج کریں۔");
  }

  return { marksheet: resultSnap.data() };
});

/**
 * Admin Student Account Management (Create, Update Username, Reset Password, Toggle Active)
 */
exports.adminManageStudentAccount = onCall(async (request) => {
  await assertAdmin(request);
  const { action, studentId, username, email, password, isActive } = request.data || {};

  if (!action || !studentId) {
    throw new HttpsError("invalid-argument", "action and studentId are required.");
  }

  const studentRef = db.collection("students").doc(studentId);
  const studentSnap = await studentRef.get();
  if (!studentSnap.exists) {
    throw new HttpsError("not-found", "Student record not found.");
  }
  const student = studentSnap.data();

  if (action === "createAuthAccount") {
    const authEmail = email || `${username}@jamiahbadaria.local`;
    const userRecord = await auth.createUser({
      email: authEmail,
      password: password || "Badaria@123",
      displayName: student.name,
      disabled: student.isActive === false,
    });
    await auth.setCustomUserClaims(userRecord.uid, { role: "student", studentId });
    await studentRef.update({ studentUid: userRecord.uid, updatedAt: FieldValue.serverTimestamp() });
    return { uid: userRecord.uid, status: "created" };
  }

  if (action === "resetPassword" && student.studentUid && password) {
    await auth.updateUser(student.studentUid, { password });
    return { status: "password_updated" };
  }

  if (action === "toggleActive" && typeof isActive === "boolean") {
    if (student.studentUid) {
      await auth.updateUser(student.studentUid, { disabled: !isActive });
    }
    await studentRef.update({ isActive, updatedAt: FieldValue.serverTimestamp() });
    return { status: "status_updated", isActive };
  }

  throw new HttpsError("invalid-argument", "Unsupported account action.");
});
