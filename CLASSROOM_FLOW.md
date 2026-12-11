# PyStudio Classroom Flow (Teacher → Student → Grading)

1. **Provisioning:** Admin provisions `ADMIN_01`, `TEACHER_01`, `TEACHER_02`, and Student accounts (`STU11A01`, `STU12A01`) in Firebase Auth & Firestore (`users/{uid}`, `teachers/{uid}`).
2. **Sign-In:** Users sign in with User ID + Password (`PyStudioAuthManager.kt`). Role (`ADMIN`, `TEACHER`, `STUDENT`) and class/section are fetched automatically from Firestore.
3. **Teacher Publishes:** Teacher opens `Create` / `TeacherDashboardScreen`, enters title, instructions, starter code, max marks, and due date, and publishes to `classrooms/{id}/assignments`.
4. **Student Submits:** Student views the assignment in `Classroom`, runs/tests code, and submits to `submissions/{subId}`.
5. **Teacher Grades:** Teacher filters submissions (`All` / `Pending` / `Graded` / `Returned`), awards marks, writes feedback, and saves (`gradeSubmission`).
6. **Student Receives Feedback:** Student sees updated status (`graded` / `returned`), marks, and teacher feedback.
