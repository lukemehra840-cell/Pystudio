# PyStudio 2.0 — Security & Student Privacy Architecture

## 1. Authentication & Role Enforcement
- **Google Sign-In Only**: Uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption`). Anonymous auth and weak password shortcuts are disabled.
- **Zero Client-Side Self-Elevation**: `firestore.rules` restricts client-created `users/{uid}` profiles strictly to `role == 'student'` unless the user is already verified in `/teachers/{uid}` or holds the verified bootstrap faculty email (`yogwsh231@gmail.com`).
- **Role Immutability**: Clients cannot change their own `role` field after profile creation.

## 2. Student Data Privacy
- **Private Progress & Practicals**: `/users/{uid}/lesson_progress/*`, `/users/{uid}/practicals/*`, and `/users/{uid}/notifications/*` are readable/writable only by the owning student (teachers have read-only access to lesson progress and practical records for academic review).
- **Private Submissions & Doubts**: Students can only read/write their own submissions and doubts; teachers can read and grade submissions only for classrooms they own.
- **Offline-First**: All core Python, Web, SQLite, Coding Academy, Practical Notebook, and Resource Library features work 100% offline with zero login required.

## 3. Sandboxed WebView & Permissions
- `WebBrowserScreen` disables `allowFileAccess`, `allowContentAccess`, and `databaseEnabled`, forbids mixed content, and registers **zero** `@JavascriptInterface` bridges.
- Localhost preview server binds strictly to loopback (`127.0.0.1`) by default.
- Zero broad external storage, camera, microphone, or location permissions are requested; file import/export uses Android Storage Access Framework (SAF).
- Optional AI Assistant requests explicit user consent before sending any code snippet to Firebase AI Logic.
