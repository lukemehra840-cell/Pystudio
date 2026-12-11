const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "student_alice_01";
const BOB_UID = "student_bob_02";
const TEACHER_UID = "teacher_admin_01";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("classrooms").get());
  await assertFails(unauthDb.collection("submissions").get());
  await assertFails(unauthDb.collection("classroom_invites").doc("CS11A").get());
});

test("Student profile: owner create/update works; role self-escalation and cross-user read fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(5000);

  // Valid student profile creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Sharma",
      role: "student",
      classLevel: "CLASS_XI",
      section: "A",
      preferredLanguage: "Hinglish",
      totalXp: 120,
      streakDays: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "Hindi",
      totalXp: 150,
      updatedAt: pastTime(1000),
    })
  );

  // Role self-escalation rejected on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "teacher",
      updatedAt: pastTime(500),
    })
  );

  // Role self-escalation rejected on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Fake Teacher",
      role: "teacher",
      classLevel: "CLASS_XII",
      preferredLanguage: "English",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ghost field shadow update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: pastTime(500),
    })
  );

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Tampered future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      role: "student",
      classLevel: "CLASS_XI",
      preferredLanguage: "English",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("User subcollections: lesson_progress, practicals, and notifications enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(4000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("py_01")
      .set({
        lessonId: "py_01",
        courseId: "python",
        completed: true,
        score: 100,
        xpEarned: 25,
        savedCode: "print('Hello')",
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("practicals")
      .doc("prac_xi_01")
      .set({
        title: "Check Prime Number",
        classLevel: "CLASS_XI",
        aim: "Write a Python program to check if a number is prime.",
        algorithm: "1. Read n. 2. Check divisors up to sqrt(n).",
        sourceCode: "n = 17\nprint(all(n % i != 0 for i in range(2, n)))",
        output: "True",
        remarks: "Verified offline",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Student cannot forge teacher announcement notification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("fake_ann")
      .set({
        title: "Exam Cancelled",
        body: "Spoofed notice",
        category: "announcement",
        read: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user subcollection read fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("practicals").get()
  );
});

test("Classroom join flow, lessons, assignments, and teacher-owned grading", async () => {
  const teacherDb = testEnv
    .authenticatedContext(TEACHER_UID, {
      email: "yogwsh231@gmail.com",
      email_verified: true,
    })
    .firestore();
  const spoofedTeacherDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "yogwsh231@gmail.com",
      email_verified: false,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(6000);

  // Unverified email spoof rejected
  await assertFails(
    spoofedTeacherDb.collection("classrooms").doc("cls_xi_a").set({
      name: "Spoof Class",
      classLevel: "CLASS_XI",
      joinCode: "SPOOF1",
      teacherId: "spoof_uid",
      teacherName: "Spoof",
      memberUids: [],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Verified teacher creates classroom and invite code
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("cls_xi_a").set({
      name: "Class XI Computer Science",
      classLevel: "CLASS_XI",
      section: "A",
      academicYear: "2026-27",
      joinCode: "CS11A26",
      teacherId: TEACHER_UID,
      teacherName: "Prof. Sharma",
      description: "CBSE Class XI Python & Fundamentals",
      memberUids: [TEACHER_UID],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    teacherDb.collection("classroom_invites").doc("CS11A26").set({
      classroomId: "cls_xi_a",
      classroomName: "Class XI Computer Science",
      classLevel: "CLASS_XI",
      section: "A",
      teacherName: "Prof. Sharma",
      active: true,
      updatedAt: ts,
    })
  );

  // Student can lookup exact invite code, cannot list all invite codes
  await assertSucceeds(aliceDb.collection("classroom_invites").doc("CS11A26").get());
  await assertFails(aliceDb.collection("classroom_invites").get());

  // Non-member cannot read classroom before joining
  await assertFails(aliceDb.collection("classrooms").doc("cls_xi_a").get());

  // Student joins classroom by appending only their own UID
  await assertSucceeds(
    aliceDb.collection("classrooms").doc("cls_xi_a").update({
      memberUids: [TEACHER_UID, ALICE_UID],
      updatedAt: pastTime(2000),
    })
  );

  // Member query matches Kotlin repository filter
  await assertSucceeds(
    aliceDb
      .collection("classrooms")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  // Unfiltered classroom list rejected
  await assertFails(aliceDb.collection("classrooms").get());

  // Teacher publishes assignment
  await assertSucceeds(
    teacherDb
      .collection("classrooms")
      .doc("cls_xi_a")
      .collection("assignments")
      .doc("asgn_01")
      .set({
        classroomId: "cls_xi_a",
        title: "Factorial Function",
        instructions: "Write a recursive factorial function in Python.",
        language: "Python",
        starterCode: "def fact(n):\n    pass",
        expectedOutput: "120",
        maxMarks: 10,
        dueLabel: "Friday",
        published: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Member submits assignment (marks must start at 0)
  await assertFails(
    aliceDb.collection("submissions").doc("sub_bad").set({
      classroomId: "cls_xi_a",
      assignmentId: "asgn_01",
      studentUid: ALICE_UID,
      studentName: "Alice",
      sourceCode: "print(120)",
      status: "graded",
      marksAwarded: 10,
      teacherFeedback: "Self graded",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("submissions").doc("sub_01").set({
      classroomId: "cls_xi_a",
      assignmentId: "asgn_01",
      studentUid: ALICE_UID,
      studentName: "Alice",
      sourceCode: "def fact(n): return 1 if n<=1 else n*fact(n-1)\nprint(fact(5))",
      runtimeOutput: "120",
      status: "submitted",
      marksAwarded: 0,
      teacherFeedback: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's submission
  await assertFails(bobDb.collection("submissions").doc("sub_01").get());

  // Teacher grades Alice's submission
  await assertSucceeds(
    teacherDb.collection("submissions").doc("sub_01").update({
      marksAwarded: 10,
      teacherFeedback: "Clean recursion!",
      status: "graded",
      updatedAt: pastTime(1000),
    })
  );

  // Terminal state lock: Alice cannot edit after graded
  await assertFails(
    aliceDb.collection("submissions").doc("sub_01").update({
      sourceCode: "edited after grading",
      updatedAt: pastTime(500),
    })
  );
});
