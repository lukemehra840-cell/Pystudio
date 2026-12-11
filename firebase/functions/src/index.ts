import * as crypto from "node:crypto";
import * as admin from "firebase-admin";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { onCall, HttpsError, CallableRequest } from "firebase-functions/v2/https";

admin.initializeApp();

const DATABASE_ID =
  process.env.PYSTUDIO_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-pystudio-e5917b15-cc59-4beb-a8ae-cc930f4c1cb8";
const db = getFirestore(DATABASE_ID);

/**
 * Verifies the caller is an authorized Teacher in the server-managed /teachers registry.
 * Never trusts client-supplied role parameters.
 */
async function requireTeacher(request: CallableRequest<unknown>): Promise<string> {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  const teacherSnap = await db.collection("teachers").doc(uid).get();
  const isBootstrappedEmail =
    request.auth?.token?.email === "yogwsh231@gmail.com" &&
    request.auth?.token?.email_verified === true;

  if (!teacherSnap.exists && !isBootstrappedEmail) {
    throw new HttpsError("permission-denied", "Teacher authorization required.");
  }
  if (teacherSnap.exists && teacherSnap.data()?.active === false) {
    throw new HttpsError("permission-denied", "Teacher account is disabled.");
  }
  return uid;
}

function generateSecureTempPassword(length = 12): string {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#";
  const bytes = crypto.randomBytes(length);
  let out = "";
  for (let i = 0; i < length; i++) {
    out += alphabet[bytes[i] % alphabet.length];
  }
  return out;
}

async function writeAuditLog(
  actorUid: string,
  action: string,
  targetId: string,
  metadata: Record<string, string | number | boolean>
): Promise<void> {
  // Never store passwords, secrets, or tokens in audit logs.
  await db.collection("auditLogs").add({
    actorUid,
    action,
    targetId,
    metadata,
    createdAt: FieldValue.serverTimestamp(),
  });
}

/**
 * 1. Create a single teacher-managed student account (PyStudio Faculty).
 * Returns the one-time temporary password ONLY in the immediate creation response.
 */
export const createStudent = onCall(async (request) => {
  const teacherUid = await requireTeacher(request);
  const data = (request.data ?? {}) as {
    fullName?: string;
    loginId?: string;
    classLevel?: "CLASS_XI" | "CLASS_XII" | "INDEPENDENT";
    section?: string;
    rollNumber?: string;
    classroomId?: string;
    schoolEmail?: string;
  };

  const fullName = String(data.fullName ?? "").trim();
  const loginId = String(data.loginId ?? "").trim().toLowerCase().replace(/[^a-z0-9._-]/g, "");
  const classLevel = data.classLevel ?? "CLASS_XI";

  if (fullName.length < 2 || loginId.length < 3) {
    throw new HttpsError("invalid-argument", "Valid fullName and loginId are required.");
  }

  const syntheticEmail = data.schoolEmail?.trim() || `${loginId}@students.pystudio.local`;
  const tempPassword = generateSecureTempPassword(12);

  const userRecord = await admin.auth().createUser({
    email: syntheticEmail,
    password: tempPassword,
    displayName: fullName,
    disabled: false,
  });

  await admin.auth().setCustomUserClaims(userRecord.uid, {
    role: "student",
    requirePasswordChange: true,
    loginId,
  });

  const batch = db.batch();
  batch.set(db.collection("users").doc(userRecord.uid), {
    uid: userRecord.uid,
    displayName: fullName,
    role: "student",
    classLevel,
    section: String(data.section ?? "").slice(0, 24),
    rollNumber: String(data.rollNumber ?? "").slice(0, 32),
    preferredLanguage: "English",
    totalXp: 0,
    streakDays: 0,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  // Protected identity mapping (never student-readable)
  batch.set(db.collection("protectedIdentityMappings").doc(loginId), {
    uid: userRecord.uid,
    loginId,
    createdByTeacher: teacherUid,
    requirePasswordChange: true,
    createdAt: FieldValue.serverTimestamp(),
  });

  if (data.classroomId) {
    batch.update(db.collection("classrooms").doc(data.classroomId), {
      memberUids: FieldValue.arrayUnion(userRecord.uid),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  await batch.commit();
  await writeAuditLog(teacherUid, "createStudent", userRecord.uid, {
    loginId,
    classLevel,
  });

  return {
    uid: userRecord.uid,
    loginId,
    temporaryPasswordOnce: tempPassword,
    requirePasswordChange: true,
  };
});

/**
 * 2. Reset a student's password, require change on next login, and revoke refresh tokens.
 */
export const resetStudentPassword = onCall(async (request) => {
  const teacherUid = await requireTeacher(request);
  const { studentUid } = (request.data ?? {}) as { studentUid?: string };
  if (!studentUid) {
    throw new HttpsError("invalid-argument", "studentUid is required.");
  }

  const tempPassword = generateSecureTempPassword(12);
  await admin.auth().updateUser(studentUid, { password: tempPassword });
  await admin.auth().revokeRefreshTokens(studentUid);
  await admin.auth().setCustomUserClaims(studentUid, {
    role: "student",
    requirePasswordChange: true,
  });

  await writeAuditLog(teacherUid, "resetStudentPassword", studentUid, {
    sessionsRevoked: true,
  });

  return {
    studentUid,
    temporaryPasswordOnce: tempPassword,
    sessionsRevoked: true,
    requirePasswordChange: true,
  };
});

/**
 * 3. Revoke active sessions & optionally disable/enable a student account.
 */
export const setStudentAccountStatus = onCall(async (request) => {
  const teacherUid = await requireTeacher(request);
  const { studentUid, disabled } = (request.data ?? {}) as {
    studentUid?: string;
    disabled?: boolean;
  };
  if (!studentUid || typeof disabled !== "boolean") {
    throw new HttpsError("invalid-argument", "studentUid and disabled boolean required.");
  }
  await admin.auth().updateUser(studentUid, { disabled });
  await admin.auth().revokeRefreshTokens(studentUid);
  await writeAuditLog(teacherUid, "setStudentAccountStatus", studentUid, { disabled });
  return { studentUid, disabled, sessionsRevoked: true };
});

/**
 * 4. Create a classroom and exact-lookup join invite code atomically.
 */
export const createClassroom = onCall(async (request) => {
  const teacherUid = await requireTeacher(request);
  const data = (request.data ?? {}) as {
    name?: string;
    classLevel?: "CLASS_XI" | "CLASS_XII" | "INDEPENDENT";
    section?: string;
    academicYear?: string;
    teacherName?: string;
    description?: string;
  };

  const name = String(data.name ?? "").trim();
  if (name.length < 2) {
    throw new HttpsError("invalid-argument", "Classroom name is required.");
  }

  const joinCode = crypto.randomBytes(4).toString("hex").toUpperCase();
  const classroomRef = db.collection("classrooms").doc();
  const batch = db.batch();
  batch.set(classroomRef, {
    name,
    classLevel: data.classLevel ?? "CLASS_XI",
    section: String(data.section ?? "A").slice(0, 24),
    academicYear: String(data.academicYear ?? "2026-27").slice(0, 20),
    joinCode,
    teacherId: teacherUid,
    teacherName: String(data.teacherName ?? "Computer Science Faculty").slice(0, 80),
    description: String(data.description ?? "").slice(0, 1000),
    memberUids: [teacherUid],
    active: true,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.set(db.collection("classroom_invites").doc(joinCode), {
    classroomId: classroomRef.id,
    classroomName: name,
    classLevel: data.classLevel ?? "CLASS_XI",
    section: String(data.section ?? "A").slice(0, 24),
    teacherName: String(data.teacherName ?? "Computer Science Faculty").slice(0, 80),
    active: true,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await batch.commit();
  await writeAuditLog(teacherUid, "createClassroom", classroomRef.id, { joinCode });
  return { classroomId: classroomRef.id, joinCode };
});

/**
 * 5. Publish marks & teacher feedback on a student submission and create an authoritative inbox alert.
 */
export const publishMarks = onCall(async (request) => {
  const teacherUid = await requireTeacher(request);
  const data = (request.data ?? {}) as {
    submissionId?: string;
    marksAwarded?: number;
    teacherFeedback?: string;
  };
  if (!data.submissionId || typeof data.marksAwarded !== "number") {
    throw new HttpsError("invalid-argument", "submissionId and marksAwarded are required.");
  }

  const subRef = db.collection("submissions").doc(data.submissionId);
  const subSnap = await subRef.get();
  if (!subSnap.exists) {
    throw new HttpsError("not-found", "Submission not found.");
  }
  const studentUid = String(subSnap.data()?.studentUid ?? "");
  const classroomId = String(subSnap.data()?.classroomId ?? "");

  const batch = db.batch();
  batch.update(subRef, {
    marksAwarded: Math.max(0, Math.min(1000, Math.round(data.marksAwarded))),
    teacherFeedback: String(data.teacherFeedback ?? "").slice(0, 4000),
    status: "graded",
    updatedAt: FieldValue.serverTimestamp(),
  });

  if (studentUid) {
    // Authoritative in-app inbox record (never exposes marks on lock-screen push preview)
    const notifRef = db.collection("users").doc(studentUid).collection("notifications").doc();
    batch.set(notifRef, {
      title: "Assignment Reviewed",
      body: "Your teacher has published feedback for a recent classroom submission. Open Classroom to view details.",
      category: "marks",
      read: false,
      classroomId,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  await batch.commit();
  await writeAuditLog(teacherUid, "publishMarks", data.submissionId, {
    marksAwarded: data.marksAwarded,
  });
  return { ok: true, submissionId: data.submissionId };
});

/**
 * 6. Send authoritative classroom notification to enrolled students.
 */
export const sendClassroomNotification = onCall(async (request) => {
  const teacherUid = await requireTeacher(request);
  const data = (request.data ?? {}) as {
    classroomId?: string;
    title?: string;
    body?: string;
    category?: "announcement" | "assignment" | "marks" | "doubt_reply";
  };
  if (!data.classroomId || !data.title || !data.body) {
    throw new HttpsError("invalid-argument", "classroomId, title, and body are required.");
  }

  const classSnap = await db.collection("classrooms").doc(data.classroomId).get();
  if (!classSnap.exists || classSnap.data()?.teacherId !== teacherUid) {
    throw new HttpsError("permission-denied", "Not authorized for this classroom.");
  }

  const members: string[] = (classSnap.data()?.memberUids ?? []).filter(
    (uid: string) => uid !== teacherUid
  );
  const batch = db.batch();
  for (const studentUid of members.slice(0, 120)) {
    const notifRef = db.collection("users").doc(studentUid).collection("notifications").doc();
    batch.set(notifRef, {
      title: data.title.slice(0, 140),
      body: data.body.slice(0, 1500),
      category: data.category ?? "announcement",
      read: false,
      classroomId: data.classroomId,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }
  await batch.commit();
  await writeAuditLog(teacherUid, "sendClassroomNotification", data.classroomId, {
    recipientCount: members.length,
  });
  return { deliveredInboxRecords: members.length };
});
