/**
 * Secure one-time bootstrap script to register an initial Teacher administrator
 * in the server-managed /teachers/{uid} collection.
 *
 * Usage (with GOOGLE_APPLICATION_CREDENTIALS configured):
 *   npx ts-node firebase/scripts/bootstrap-teacher.ts <TEACHER_UID> <TEACHER_EMAIL> "<DISPLAY_NAME>"
 */
import * as admin from "firebase-admin";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

const DATABASE_ID =
  process.env.PYSTUDIO_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-pystudio-e5917b15-cc59-4beb-a8ae-cc930f4c1cb8";

async function main() {
  const [uid, email, displayName] = process.argv.slice(2);
  if (!uid || !email || !displayName) {
    console.error("Usage: ts-node bootstrap-teacher.ts <uid> <email> <displayName>");
    process.exit(1);
  }
  admin.initializeApp();
  const db = getFirestore(DATABASE_ID);

  await db.collection("teachers").doc(uid).set({
    email,
    displayName,
    active: true,
    createdAt: FieldValue.serverTimestamp(),
  });
  await admin.auth().setCustomUserClaims(uid, { role: "teacher" });
  console.log(`Bootstrapped teacher ${displayName} (${uid}) on database ${DATABASE_ID}`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
