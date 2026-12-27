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

// =========================================================================
// JMB SMART AUTOMATION SCHEDULED FUNCTIONS (Asia/Karachi, Idempotent)
// =========================================================================
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { getMessaging } = require("firebase-admin/messaging");

function karachiDateParts(date = new Date()) {
  const fmtDate = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Karachi",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  });
  const fmtTime = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Karachi",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
  const fmtDay = new Intl.DateTimeFormat("en-US", {
    timeZone: "Asia/Karachi",
    weekday: "short",
  });
  return {
    dateIso: fmtDate.format(date),
    timeHHmm: fmtTime.format(date),
    dayShort: fmtDay.format(date),
  };
}

function toMinutes(hhmm) {
  const parts = String(hhmm || "").split(":");
  if (parts.length !== 2) return null;
  const h = Number(parts[0]);
  const m = Number(parts[1]);
  if (Number.isNaN(h) || Number.isNaN(m)) return null;
  return h * 60 + m;
}

async function dispatchFcmToRoles(roles, payload) {
  try {
    const snap = await db.collection("fcm_tokens").get();
    const tokens = [];
    const elevatedRoles = ["admin", "super_admin", "muhtamim", "department_head"];
    snap.forEach((doc) => {
      const d = doc.data() || {};
      if (!roles.length || roles.includes(d.role) || elevatedRoles.includes(d.role)) {
        if (d.token) tokens.push(d.token);
      }
    });
    if (!tokens.length) return { sent: 0, failed: 0, status: "RECORDED", error: "" };
    const uniqueTokens = [...new Set(tokens)].slice(0, 500);
    const res = await getMessaging().sendEachForMulticast({
      tokens: uniqueTokens,
      notification: { title: payload.title, body: payload.body },
      data: {
        route: String(payload.deepLinkRoute || "notifications"),
        category: String(payload.category || "ADMIN_NOTICE"),
        classId: String(payload.classId || ""),
        dateIso: String(payload.dateIso || ""),
      },
      android: {
        priority: payload.priority === "URGENT" ? "high" : "normal",
        notification: {
          channelId: payload.priority === "URGENT" ? "jmb_attendance_urgent" : "jmb_attendance_reminders",
        },
      },
    });
    const status = res.successCount > 0 ? "DELIVERED" : (res.failureCount > 0 ? "FAILED" : "RECORDED");
    return { sent: res.successCount, failed: res.failureCount, status, error: "" };
  } catch (err) {
    console.warn("FCM dispatch error:", err?.message || err);
    return { sent: 0, failed: 1, status: "FAILED", error: String(err?.message || err) };
  }
}

async function writeIdempotentNotification(notif) {
  const docId = String(notif.dedupeKey).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 140);
  const ref = db.collection("smart_notifications").doc(docId);
  const existing = await ref.get();
  if (existing.exists) return false;
  const fcmStats = await dispatchFcmToRoles(notif.targetRoles || ["admin", "teacher"], notif);
  const deliveryStatus = fcmStats.status || (fcmStats.sent > 0 ? "DELIVERED" : "RECORDED");
  await ref.set({
    dedupeKey: notif.dedupeKey,
    title: notif.title,
    titleUrdu: notif.titleUrdu || "",
    body: notif.body,
    category: notif.category,
    priority: notif.priority,
    classId: notif.classId || "",
    className: notif.className || "",
    dateIso: notif.dateIso || "",
    studentIds: notif.studentIds || [],
    rollNumbers: notif.rollNumbers || [],
    outstandingAmount: notif.outstandingAmount || 0,
    isRead: false,
    targetRole: (notif.targetRoles && notif.targetRoles[0]) || "admin",
    targetUid: "",
    deepLinkRoute: notif.deepLinkRoute || "notifications",
    deliveryStatus,
    deliveryNote: `Sent: ${fcmStats.sent}, Failed: ${fcmStats.failed}`,
    createdBy: "jmb_scheduler",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  await db.collection("notification_delivery_logs").doc(`log_${docId}`).set({
    notificationId: docId,
    dedupeKey: notif.dedupeKey,
    channel: "FCM",
    targetRoles: notif.targetRoles || ["admin", "muhtamim", "teacher"],
    sentCount: fcmStats.sent || 0,
    failedCount: fcmStats.failed || 0,
    status: deliveryStatus,
    errorMessage: fcmStats.error || "",
    createdAt: FieldValue.serverTimestamp(),
  });
  return true;
}

exports.jmbAttendanceReminderCheck = onSchedule(
  { schedule: "every 5 minutes", timeZone: "Asia/Karachi" },
  async () => {
    const { dateIso, timeHHmm, dayShort } = karachiDateParts();
    const nowMins = toMinutes(timeHHmm);
    if (nowMins === null) return;

    const [schSnap, setSnap, clsSnap, attSnap] = await Promise.all([
      db.collection("attendance_reminder_schedules").where("isEnabled", "==", true).get(),
      db.collection("deadline_settlements").where("dateIso", "==", dateIso).get(),
      db.collection("classes").get(),
      db.collection("attendance").where("date", "==", dateIso).get(),
    ]);

    const markedClasses = new Set();
    attSnap.forEach((doc) => {
      const d = doc.data();
      if (d.classId) markedClasses.add(d.classId);
      if (d.className) markedClasses.add(d.className);
    });

    const settlements = setSnap.docs.map((d) => d.data());
    const schedules = schSnap.empty
      ? [{ scope: "ALL", deadlineTime: "09:00", reminderTimes: ["09:00", "09:15", "09:30", "10:00"], workingDays: ["Mon","Tue","Wed","Thu","Fri","Sat"], holidays: [], escalationEnabled: true, escalationAfterMinutes: 45 }]
      : schSnap.docs.map((d) => d.data());

    for (const sch of schedules) {
      if ((sch.holidays || []).includes(dateIso)) continue;
      if ((sch.workingDays || []).length && !sch.workingDays.includes(dayShort)) continue;
      const targets = clsSnap.docs.filter((c) => sch.scope === "ALL" || !sch.classId || c.id === sch.classId);
      for (const clsDoc of targets) {
        const cls = clsDoc.data();
        const clsName = `${cls.name || ""} ${cls.section || ""}`.trim() || clsDoc.id;
        if (markedClasses.has(clsDoc.id) || markedClasses.has(clsName)) continue;

        const latestSet = settlements.find((s) => !s.classId || s.classId === clsDoc.id);
        if (latestSet && latestSet.sessionClosed) continue;
        const effectiveDeadline = (latestSet && latestSet.revisedDeadline) || sch.deadlineTime || "09:00";
        const deadlineMins = toMinutes(effectiveDeadline) ?? 540;
        const slots = (sch.reminderTimes || []).map((t) => ({ t, m: toMinutes(t) })).filter((x) => x.m !== null && x.m <= nowMins).sort((a, b) => a.m - b.m);
        if (!slots.length) continue;
        const due = slots[slots.length - 1];
        const isFinal = slots.length === (sch.reminderTimes || []).length;
        const isEscalated = sch.escalationEnabled && nowMins >= deadlineMins + (sch.escalationAfterMinutes || 45);
        await writeIdempotentNotification({
          dedupeKey: `att_rem_${dateIso}_${clsDoc.id}_${due.t}`,
          title: isFinal ? `ATTENDANCE NOT MARKED – ${clsName}` : `Attendance Reminder – ${clsName}`,
          titleUrdu: isFinal ? `حاضری درج نہیں ہوئی – ${clsName}` : `حاضری کی یاد دہانی – ${clsName}`,
          body: `Attendance has not been marked yet for ${clsName} on ${dateIso} (Deadline: ${effectiveDeadline}).${isEscalated ? " Escalated to head administrator." : ""} Please complete attendance.`,
          category: isFinal ? "ATTENDANCE_NOT_MARKED" : "ATTENDANCE_DEADLINE_REMINDER",
          priority: isFinal || isEscalated ? "URGENT" : "HIGH",
          classId: clsDoc.id,
          className: clsName,
          dateIso,
          targetRoles: isEscalated ? ["super_admin", "admin", "muhtamim", "department_head", "teacher"] : ["teacher", "department_head", "admin"],
          deepLinkRoute: "attendance",
        });
      }
    }
  }
);

exports.jmbYesterdayAbsenteesCheck = onSchedule(
  { schedule: "0 8 * * *", timeZone: "Asia/Karachi" },
  async () => {
    const yesterday = new Date(Date.now() - 24 * 60 * 60 * 1000);
    const { dateIso: prevDate } = karachiDateParts(yesterday);
    const snap = await db.collection("attendance").where("date", "==", prevDate).get();
    if (snap.empty) return;
    const byClass = {};
    snap.forEach((doc) => {
      const d = doc.data();
      const key = d.classId || d.className || "General";
      if (!byClass[key]) byClass[key] = { className: d.className || key, absentees: [] };
      if (String(d.status || "").toLowerCase() === "absent") {
        byClass[key].absentees.push(d);
      }
    });
    for (const [clsKey, info] of Object.entries(byClass)) {
      if (!info.absentees.length) continue;
      const rolls = info.absentees.map((a) => a.rollNumber || "—");
      const names = info.absentees.map((a) => a.studentName || "");
      await writeIdempotentNotification({
        dedupeKey: `yesterday_absent_${prevDate}_${clsKey}`,
        title: `YESTERDAY'S ABSENTEES – ${info.className}`,
        titleUrdu: `کل کے غیر حاضر طلباء – ${info.className}`,
        body: `Date: ${prevDate} | Roll Numbers: ${rolls.join(", ")}\nStudents: ${names.join(", ")}\nThese students were absent yesterday. Please follow up and record the necessary inquiry.`,
        category: "YESTERDAY_ABSENT",
        priority: "HIGH",
        classId: clsKey,
        className: info.className,
        dateIso: prevDate,
        studentIds: info.absentees.map((a) => a.studentId).filter(Boolean),
        rollNumbers: rolls,
        targetRoles: ["teacher", "admin"],
        deepLinkRoute: "absence_inquiries",
      });
    }
  }
);

exports.jmbFeeDueReminderCheck = onSchedule(
  { schedule: "0 9 * * *", timeZone: "Asia/Karachi" },
  async () => {
    const { dateIso: todayIso } = karachiDateParts();
    const cfgSnap = await db.collection("institute_settings").doc("fee_reminders").get();
    if (cfgSnap.exists && cfgSnap.data().isEnabled === false) return;
    const feesSnap = await db.collection("fees").get();
    const byClass = {};
    feesSnap.forEach((doc) => {
      const f = doc.data();
      const bal = Math.max(0, Number(f.totalAmount || 0) - Number(f.paidAmount || 0));
      if (bal <= 0.01) return;
      if (!f.dueDate || f.dueDate > todayIso) return;
      const clsKey = f.classId || f.className || "General";
      if (!byClass[clsKey]) byClass[clsKey] = { className: f.className || clsKey, items: [] };
      byClass[clsKey].items.push({ ...f, bal });
    });
    for (const [clsKey, group] of Object.entries(byClass)) {
      const rolls = [...new Set(group.items.map((x) => x.rollNumber || "—"))];
      const totalBal = group.items.reduce((sum, x) => sum + x.bal, 0);
      await writeIdempotentNotification({
        dedupeKey: `fee_overdue_${todayIso}_${clsKey}`,
        title: `FEE PAYMENT REMINDER – ${group.className}`,
        titleUrdu: `بقایا فیس کی یاد دہانی – ${group.className}`,
        body: `Roll Numbers: ${rolls.join(", ")}\n${group.items.length} student(s) have outstanding fees totaling Rs. ${Math.round(totalBal)} after due date. Please follow up.`,
        category: "UNPAID_FEE",
        priority: "HIGH",
        classId: clsKey,
        className: group.className,
        dateIso: todayIso,
        studentIds: group.items.map((x) => x.studentId).filter(Boolean),
        rollNumbers: rolls,
        outstandingAmount: totalBal,
        targetRoles: ["fee_staff", "admin"],
        deepLinkRoute: "fees",
      });
    }
  }
);

