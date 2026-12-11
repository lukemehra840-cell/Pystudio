# PyStudio Phase 7 — Engineering Progress & Requirement Matrix

**Status:** In Progress (Intermediate Milestone — NOT Complete)  
**Branch:** `phase-7-reconstruction`  
**Last Verified CI Run:** `48764191325` (`testDebugUnitTest`, `assembleDebug`, `lintDebug` passed on GitHub Actions)

---

## Status Legend
- **Verified working:** Implemented and verified by automated tests or CI execution.
- **Implemented but untested:** Code exists in the repository, but end-to-end/runtime/UI verification has not been executed yet.
- **Partially implemented:** Core foundation exists, but significant Phase 7 scope remains incomplete.
- **Not implemented:** Feature or capability does not exist yet.
- **Blocked by external configuration:** Requires external credentials, emulator/device hardware, or service setup outside the repository.

---

## Requirement Matrix (Phase 7 Master Prompt)

| Section | Requirement | Status | Evidence / Notes |
|---|---|---|---|
| **3. Design System** | Pure White Light, AMOLED Black, Midnight Blue, Obsidian, System Adaptive, Dynamic Color, Spacing/Radius tokens, Accessibility | **Partially implemented** | `IdeThemes.kt`, `PyStudioTheme.kt`, `PyStudioTypography.kt` implement all 5 theme modes + tokens; full screen-by-screen UI audit & emulator screenshot verification pending. |
| **3. Liquid Glass** | AGSL shaders, Android 12+ RenderEffect blur, spring animations, fallback | **Implemented but untested** | `LiquidGlassShaders.kt` implements AGSL shaders & `RenderEffect.createBlurEffect`; visual verification on physical/emulator API 24–36 devices pending. |
| **3. Navigation** | 5 primary tabs (`Today`, `Learn`, `Studio`, `Classroom`, `Profile`), rail, insets | **Partially implemented** | `LiquidGlassNavigation.kt` updated to 5 tabs + rail; deep links & full state restoration across all secondary screens need verification. |
| **4. Intelligent Onboarding** | Role (`Student`/`Self-Learner`/`Teacher`), 6 tracks, English/Hindi/Hinglish, prior knowledge, daily goal, placement check, offline mode | **Implemented but untested** | `OnboardingScreen.kt` & `UserPreferencesRepository.kt` updated; Compose UI tests for new placement/role flows pending. |
| **5. Today Dashboard** | Greeting, Today's Goal, Daily Challenge, Recent Projects/Files, Quick Tools | **Partially implemented** | `HomeDashboardScreen.kt` updated with goal progress & daily challenge; pending assignments, upcoming tests, teacher announcements & weekly activity charts not yet wired to live data. |
| **6. Learning Engine 2.0** | 200+ authored lessons across 17 tracks, multilingual (En/Hi/Hinglish), TTS, interactive exercises | **Partially implemented** | `CurriculumCatalog.kt` has 30 verified lessons across 10 tracks (plus `AssessmentEngine` & `RevisionScheduler`). **170+ lessons still needed** to reach 200+ target. |
| **7. Gamification** | XP, streaks, levels, badges, spaced repetition, weak-topic detection | **Partially implemented** | `AcademyStatsEntity`, `RevisionScheduler.kt`, `ProgressDashboardScreen.kt` exist; weekly missions, chapter certificates, and classroom leaderboards not implemented. |
| **8. School & Classroom** | 4-tier RBAC, school admin CSV bulk enrollment, academic sessions, tenant isolation, teacher dashboard | **Partially implemented** | `ClassroomScreen.kt`, `FirestoreModelsAndRepo.kt`, `firebase/functions/src/index.ts` support teacher classrooms, join codes, lessons, assignments, doubts. School Admin UI, CSV bulk import, section transfers, and multi-school tenant isolation UI are **Not implemented**. |
| **9. Advanced Assignments** | In-app rich-text builder, PDF/DOCX/code attachments, photo picker, draft/resubmit, hidden test cases, isolated server grader | **Partially implemented** | In-app Teacher Assignment Builder (`createAssignmentAsTeacher` in `ClassroomScreen.kt` & `FirestoreModelsAndRepo.kt`) and student code submission exist; PDF attachment upload/viewer, photo picker, draft/return/resubmit workflow, and isolated server-side code execution service are **Not implemented**. |
| **10. PDF & Document Studio** | Native PDF viewer, thumbnails, zoom, search, bookmarks, highlights, annotations, split-screen | **Not implemented** | `ResourceLibraryScreen.kt` handles resource links/list, but native `PdfRenderer` viewer with annotations/split-screen is not built. |
| **11. Digital Practical File** | Practical records, auto-captured output, native A4 PDF export with cover/index/signature boxes | **Implemented but untested** | `PracticalNotebookScreen.kt` & `PracticalPdfExporter.kt` (`android.graphics.pdf.PdfDocument`) implemented; Robolectric/device PDF output verification pending. |
| **12. Notebook & Revision** | Rich-text notes, code snippets, flashcards, mistake notebook, markdown, export/import | **Partially implemented** | `CodingNotebookScreen.kt` & `NotebookNoteEntity` exist; flashcards, markdown rendering, and teacher-shared notes sync are incomplete. |
| **13. Python Runtime & IDE** | Real Python execution, multi-file editor, debugger, interactive `input()`, cancellation | **Partially implemented** | **Audit Finding:** PyStudio uses a **custom pure-Kotlin AST interpreter** (`PyLexer`, `PyParser`, `PyEvaluator`, `PyBuiltinsAndStdlib` with 19 stdlib modules), **NOT CPython**. Core Python 3 syntax, classes, exceptions, file I/O, recursion, and `input()` are **Verified working** in `PythonRuntimeIntegrationTest`. Full CPython / Chaquopy integration is **Not implemented** (evaluated below). |
| **14. Terminal & REPL** | ANSI color/style parser, `\r` progress bars, selection/copy, REPL, clickable tracebacks | **Partially implemented** | `AnsiTextParser.kt` + `SelectionContainer` implemented & unit-tested (`Phase7AcceptanceTest`); live UI interaction & log export untested on device. |
| **15. Package Manager** | Built-in vs third-party inventory, PyPI metadata search, compatible wheel install | **Partially implemented** | `PackageManagerScreen.kt` exists; real wheel installation requires CPython/Chaquopy runtime. |
| **16. Web Studio** | Multi-file HTML/CSS/JS, local HTTP server, WebView preview, console | **Partially implemented** | `LocalHttpServerManager.kt`, `WebBrowserScreen.kt`, `ServerManagerScreen.kt` exist; JS console bridge, responsive viewport switcher, and ZIP export need verification. |
| **17. SQL Studio** | SQLite DB creation, schema viewer, query execution, CSV export, MySQL dialect notes | **Verified working** | `SqlStudioEngine.kt` & `SqlStudioScreen.kt` verified in `Phase6AcceptanceTest`. |
| **18. Git & GitHub** | Local Git init/commit/diff/branch, OAuth clone/pull/push | **Not implemented** | No JGit/Git client integration exists in `app/build.gradle.kts` or source. |
| **19–20. Firebase Auth & Cloud** | Google Sign-In, school accounts, Firestore, Storage, Functions, App Check, Emulator Suite | **Blocked by external configuration** | `GoogleAuthManager.kt`, `AppCheckSetup.kt`, `FirestoreModelsAndRepo.kt`, `firestore.rules`, `firestore.test.js`, and `firebase/functions` exist, but `google-services.json`, Firebase project deployment, and Emulator Suite CI run are not configured. |
| **27. GitHub Actions CI** | Automated build, lint, unit tests, APK upload without embedded secrets | **Verified working** | `.github/workflows/android-ci.yml` passes `testDebugUnitTest`, `assembleDebug`, and `lintDebug` on `lukemehra840-cell/Pystudio`. |

---

## Priority 1 Evaluation: Kotlin Subset Interpreter vs. CPython (Chaquopy)

### Current Reality
- `PyEvaluator.kt` + `PyBuiltinsAndStdlib.kt` is a **pure-Kotlin tree-walking AST interpreter**.
- **Strengths:** 100% offline, zero native `.so` APK bloat, instant startup, coroutine-cancellable infinite loops, supports `def`, `class`, `try/except`, `with open()`, recursion, f-strings, comprehensions, local `.py` imports, and 19 pure-Kotlin stdlib modules.
- **Limitations:** Not CPython 3.12; lacks C-extension wheels (`numpy`, `pandas`), `async/await` event loop, generators/`yield` edge cases, `threading`, and full `pip` compatibility.
- **Truthful Labeling:** `runtimeVersion` and UI copy must NOT claim "Python 3.12.4" compatibility; updated to `"PyStudio Embedded Python Engine (Kotlin Subset)"`.

### Chaquopy Integration Assessment
Integrating genuine CPython via **Chaquopy** (`com.chaquo.python`) requires:
1. Adding `com.chaquo.python` plugin to `build.gradle.kts` (must be verified against AGP `9.1.1` and Kotlin `2.4.21`).
2. Configuring `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }` (+30–50 MB APK size per ABI).
3. Installing Python 3.11/3.12 build toolchain in GitHub Actions Linux runner.
4. Wiring `Python.getInstance()` with redirected `sys.stdin`/`sys.stdout`/`sys.stderr` streams for interactive `input()` and cancellation.
5. Keeping `PyEvaluator` as a lightweight fallback or replacing it once Chaquopy passes all `PythonRuntimeIntegrationTest` cases.

---

## External Configuration Required from Project Owner
To unlock live **Firebase Auth, Firestore, Storage, Cloud Functions, and Emulator Suite tests**:
1. Place a valid `google-services.json` in `app/google-services.json` (do not commit secrets to public repos; use GitHub Secrets in CI).
2. Configure `default_web_client_id` (OAuth 2.0 Web Client ID from Firebase Console) and `FIREBASE_APPCHECK_DEBUG_TOKEN`.
3. Deploy `firestore.rules`, `firebase/storage.rules`, and `firebase/functions` to your Firebase Blaze project (`firebase deploy`).
4. Run `firebase emulators:exec --only firestore "node --test firestore.test.js"` with Node.js + Java to verify security rules against the emulator.
