/**
 * Provision PyStudio Admin, Teacher, and Student accounts in Firebase Auth & Firestore.
 *
 * Prerequisites:
 *   1. Download a Firebase Service Account JSON from Firebase Console -> Project Settings -> Service Accounts.
 *   2. Enable Email/Password sign-in in Firebase Console -> Authentication -> Sign-in method.
 *   3. Run:
 *        cd firebase/functions && npm install && cd ../..
 *        GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccount.json node firebase/scripts/provision-users.mjs
 */
import crypto from "node:crypto";
import admin from "firebase-admin";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
  console.error("ERROR: Set GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccountKey.json first.");
  process.exit(1);
}

admin.initializeApp();
const databaseId = process.env.PYSTUDIO_FIRESTORE_DATABASE_ID || "(default)";
const db = databaseId === "(default)" ? getFirestore() : getFirestore(databaseId);

function toInternalEmail(userId) {
  const clean = userId.trim().toLowerCase().replace(/[^a-z0-9._-]/g, "");
  return `${clean}@pystudio.edu.local`;
}

function generateTempPassword() {
  return "Py@" + crypto.randomBytes(6).toString("base64url");
}

const accounts = [
  { userId: "ADMIN_01", role: "admin", displayName: "System Administrator", classLevel: "CLASS_XI", section: "", rollNumber: "", assignedTeacher: "" },
  { userId: "TEACHER_01", role: "teacher", displayName: "CS Faculty 01", classLevel: "CLASS_XI", section: "A", rollNumber: "", assignedTeacher: "" },
  { userId: "TEACHER_02", role: "teacher", displayName: "CS Faculty 02", classLevel: "CLASS_XII", section: "A", rollNumber: "", assignedTeacher: "" },
  { userId: "STU11A01", role: "student", displayName: "Student 11A-01", classLevel: "CLASS_XI", section: "A", rollNumber: "1", assignedTeacher: "TEACHER_01" },
  { userId: "STU12A01", role: "student", displayName: "Student 12A-01", classLevel: "CLASS_XII", section: "A", rollNumber: "1", assignedTeacher: "TEACHER_02" },
];

async function provision() {
  console.log("\n=== Provisioning PyStudio Accounts ===\n");
  for (const acc of accounts) {
    const email = toInternalEmail(acc.userId);
    const tempPassword = generateTempPassword();
    let userRecord;
    try {
      userRecord = await admin.auth().getUserByEmail(email);
      await admin.auth().updateUser(userRecord.uid, { password: tempPassword, displayName: acc.displayName, disabled: false });
    } catch {
      userRecord = await admin.auth().createUser({ email, password: tempPassword, displayName: acc.displayName, emailVerified: true });
    }

    await admin.auth().setCustomUserClaims(userRecord.uid, { role: acc.role });
    await db.collection("users").doc(userRecord.uid).set({
      uid: userRecord.uid,
      userId: acc.userId,
      displayName: acc.displayName,
      role: acc.role,
      classLevel: acc.classLevel,
      section: acc.section,
      rollNumber: acc.rollNumber,
      assignedTeacher: acc.assignedTeacher,
      academicSession: "2026-27",
      accountStatus: "active",
      mustChangePassword: true,
      preferredLanguage: "English",
      totalXp: 0,
      streakDays: 1,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });

    if (acc.role === "teacher") {
      await db.collection("teachers").doc(userRecord.uid).set({
        userId: acc.userId,
        displayName: acc.displayName,
        active: true,
        createdAt: FieldValue.serverTimestamp(),
      }, { merge: true });
    }

    console.log(`Role: ${acc.role.toUpperCase().padEnd(8)} | User ID: ${acc.userId.padEnd(11)} | Temp Password: ${tempPassword}`);
  }
  console.log("\nSave these temporary passwords now — they are NOT stored in plaintext.\n");
}

provision().catch((err) => {
  console.error(err);
  process.exit(1);
});
