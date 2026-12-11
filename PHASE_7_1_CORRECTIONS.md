# PyStudio Phase 7.1 — Mandatory Corrections Log

## Issues Identified from Real-Device Inspection & Fixes Applied

### 1. Authentication Reconstruction (Google Sign-In Removed)
- **Removed:** `GoogleAuthManager.kt`, `CredentialManager` Google Sign-In triggers, and all `"Sign in with Google"` buttons/copy across `MainActivity.kt`, `ProfileAccountScreen.kt`, `ClassroomScreen.kt`, `PermissionsScreen.kt`, `FirestoreModelsAndRepo.kt`, and `PyStudioDatabase.kt`.
- **Implemented:**
  - `PyStudioAuthManager.kt` with `userIdToInternalEmail(userId)` (maps admin-issued User IDs to internal Firebase Auth identifiers without exposing `@...` in UI), `signInWithUserIdAndPassword(...)`, `restorePersistedSession(...)`, `updateCurrentUserPassword(...)`, and `performSafeSignOut(...)`.
  - `LoginScreen.kt` with User ID field, Password field with Show/Hide toggle, Sign-In button, loading indicator, error banner, administrator password-recovery notice, and offline studio continuation.

### 2. Role-Based Application Experiences (`ADMIN`, `TEACHER`, `STUDENT`)
- **Removed:** Public school/teacher registration and self-role escalation paths.
- **Implemented:**
  - `AppRole` (`ADMIN`, `TEACHER`, `STUDENT`) resolved from Firestore `users/{uid}` profile.
  - Role-specific bottom navigation labels in `LiquidGlassNavigation.kt`:
    - `STUDENT`: `Today`, `Learn`, `Studio`, `Classroom`, `Profile`
    - `TEACHER`: `Overview`, `Classes`, `Create`, `Submissions`, `Profile`
    - `ADMIN`: `Dashboard`, `Accounts`, `Classes`, `Activity`, `Settings`
  - Dedicated `TeacherDashboardScreen.kt` (assigned classes, publish assignments, review & grade submissions with marks/feedback/return).
  - Dedicated `AdminDashboardScreen.kt` (Student & Teacher account provisioning UI, Class XI & XII CS scope, temporary password issuance without storing plaintext passwords).

### 3. Terminal Inline `input()` & System Inset Fixes
- **Fixed:** Removed the oversized separate bottom stdin box from `TerminalScreen.kt`.
- **Implemented:** Inline `BasicTextField` cursor directly after `executionState.inputPrompt` inside the terminal console list with automatic focus (`FocusRequester`), Enter/Done submission, and `.navigationBarsPadding().imePadding()` so Android navigation buttons and keyboards never cover active input.

### 4. Profile & Student UX Cleanup
- **Fixed:** Removed the developer/Firebase provisioning note from `ProfileAccountScreen.kt` and fixed the `"Practicals"` stat label wrapping onto two lines using `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis`.
