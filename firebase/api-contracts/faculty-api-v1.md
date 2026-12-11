# PyStudio 2.0 & PyStudio Faculty — Backend API Contracts (v1)

## Architecture Summary
- **Application A (`PyStudio`)**: Android student & developer IDE (`com.aistudio.pystudio.vqxkzm`), authenticated via Google Sign-In (`CredentialManager`), offline-first Room + Firestore sync, built-in Coding Academy, SQL Studio, Localhost Server, Browser 2.0, and optional Firebase AI Logic assistant.
- **Application B (`PyStudio Faculty`, future companion app)**: Separate Android application ID sharing the same Firebase project (`gen-lang-client-0788874554`) and named Firestore database (`ai-studio-android-pystudio-e5917b15-cc59-4beb-a8ae-cc930f4c1cb8`).
- **Role System**: Exactly two roles — `teacher` (verified via server-managed `/teachers/{uid}` registry) and `student`. Ordinary clients can never self-assign `teacher` or modify `marksAwarded` / `teacherFeedback`.

## Callable Cloud Functions (`firebase/functions/src/index.ts`)

| Endpoint | Role | Purpose | Audit Logged |
| :--- | :--- | :--- | :--- |
| `createStudent` | Teacher | Creates Firebase Auth student record, `/users/{uid}` profile, `/protectedIdentityMappings/{loginId}`, returns one-time temp password | Yes (no secret logged) |
| `resetStudentPassword` | Teacher | Issues new temp password, sets `requirePasswordChange: true`, calls `revokeRefreshTokens(uid)` | Yes |
| `setStudentAccountStatus` | Teacher | Enables/disables student account and revokes refresh tokens | Yes |
| `createClassroom` | Teacher | Atomically creates `/classrooms/{id}` + `/classroom_invites/{joinCode}` | Yes |
| `publishMarks` | Teacher | Grades `/submissions/{id}`, locks terminal state (`graded`), writes authoritative notification inbox entry | Yes |
| `sendClassroomNotification` | Teacher | Creates authoritative `/users/{uid}/notifications/{id}` records for all enrolled students | Yes |

## Security, Privacy & Deployment Notes
1. **Zero-Trust Security Rules (`/firestore.rules`)**: Verified locally with `firestore.test.js` against the Firestore emulator (`port 8085`) and deployed to the provisioned database.
2. **Privacy & Minor Safety**: No ad SDKs, no GPS/IMEI/contacts tracking, no unsubmitted private code collection, lock-screen push notifications never expose marks.
3. **Manual Blaze/Console Steps for Full Faculty Rollout**: Deploying Cloud Functions (`firebase deploy --only functions`), Cloud Storage rules (`firebase/storage.rules`), and FCM push dispatch requires enabling the Firebase Blaze plan in the Firebase Console and running `firebase/scripts/bootstrap-teacher.ts` with Admin credentials.
4. **Honest Runtime Capability Matrix**:
   - **Verified Live in PyStudio APK**: Offline Python 3.12 runtime & debugger, 12-language editor + Emmet, Localhost HTTP + SSE Live Reload server, SQLite SQL Studio, PyStudio Browser 2.0 + DevTools, Built-in Multilingual Coding Academy + Assessment Engine, Digital Practical Notebook, Google Sign-In + Named Firestore Cloud Sync + Firebase AI Logic + App Check.
   - **Reference-Only / Requires External Server**: Flask/FastAPI/Node.js/npm/Vite/Jupyter servers, remote MySQL servers, and server-side custom student username/password Cloud Functions (documented and scaffolded in `/firebase/functions/`).
