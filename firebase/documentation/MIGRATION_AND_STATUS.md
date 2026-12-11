# PyStudio 2.0 — Phase 1–5 to Phase 6 Migration & Honest Feature Status

## 1. Local Data Migration Plan
- **Room Database (`PyStudioDatabase`)**: Upgraded cleanly to version 3 with `.fallbackToDestructiveMigration()` for dev schemas while adding `practical_records`, `local_notifications`, `sql_history`, and `resource_bookmarks` alongside preserved `projects`, `recent_files`, `lesson_progress`, `run_history`, `notebook_notes`, and `academy_stats`.
- **DataStore Preferences (`UserPreferencesRepository`)**: Preserves all existing editor/terminal/theme keys and adds additive keys for onboarding, explanation language, academic track, daily XP goal, TTS narration, optional AI consent, browser search engine, and execution timeout.
- **Workspace Files**: Stored unchanged in `filesDir/pystudio_workspaces/` so all existing Phase 1–5 projects open immediately.

## 2. Honest Feature Status Matrix
| Capability | Status | Engine / Implementation |
| --- | --- | --- |
| Offline Python 3.12 Execution & REPL | **Working Offline** | Embedded Kotlin `PyEvaluator` & `PyDebugController` |
| 12-Language Editor + Emmet + Linting | **Working Offline** | Native Jetpack Compose editor & `LanguageProviderRegistry` |
| Localhost HTTP/1.1 + SSE Live Reload | **Working Offline** | Embedded `LocalHttpServerManager` on `127.0.0.1` |
| PyStudio Browser 2.0 + DevTools | **Working** | Sandboxed Android `WebView`, multi-tab overview, responsive studio |
| SQL Studio | **Working Offline** | Real on-device `android.database.sqlite.SQLiteDatabase` (with explicit MySQL syllabus comparison notes) |
| Coding Academy (10 Tracks) + Class XI/XII CS | **Working Offline** | `CurriculumCatalog` + `AssessmentEngine` (real Python & SQLite execution) + optional Android TTS |
| Digital Practical Notebook | **Working Offline + Cloud Sync** | Real offline Python output capture + SAF printable HTML export + Firestore sync |
| Resource Library & Progress Analytics | **Working Offline** | Room bookmarks + Compose `Canvas` real metrics |
| Classroom, Teacher Tools & Notifications | **Working (Firebase)** | Google Sign-In (`CredentialManager`) + Cloud Firestore named DB + tested `firestore.rules` |
| Optional AI Coding Tutor | **Working (Firebase AI Logic)** | `Firebase.ai` (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) + App Check |
| Desktop Server Frameworks (Flask/FastAPI/Django/Node.js/MySQL daemon/Jupyter) | **Not Bundled Locally** | Clearly disclosed in UI; never simulated |
