# PyStudio Phase 8 — Complete 130-Task Architecture, Schemas & Delivery Matrix

**Branch:** `phase-7-reconstruction`  
**Scope:** Dynamic Education Platform, Teacher Content OS, Productivity OS & Adaptive UI (Tasks 1–130)

---

## 1. Product Navigation Map

### Teacher Navigation (Sidebar OS — No Overloaded 5-Button Bottom Nav)
- **Workspace:** Overview, Classroom Switcher, Academic Calendar, Recent Activity, Tasks Requiring Attention
- **Classroom Management:** Classrooms, Students, Attendance, Timetable, Announcements
- **Academic Content:** Curriculum Studio, Lessons, Classwork, Homework, Assignments, Resources, Question Bank
- **Programming Lab:** Python Editor, Projects, Programs, Coding Tasks, Practicals, Execution Records, Live Sessions
- **Assessment:** Quizzes, Examinations, Viva, Submissions, Gradebook, Results
- **Automation:** Import Center, Prompt Library, JSON Schema Library, Content Packages, Scheduled Publishing, Import History
- **Management:** Analytics, Reports, Notifications, Academic Session, Content Settings, Account Settings, Security and Audit
- **Global Controls:** Universal Search (`TeacherUniversalSearchDialog`) + Single Contextual Universal Create FAB (`TeacherUniversalCreateSheet`)

### Student Navigation (5-Tab Capsule + Secondary Workspaces)
- **Home (`Today`)**: Today's schedule, deadlines, unfinished lessons, daily goal, quick launch
- **Learn**: Dynamic Curriculum Home, Interactive Block Renderer (`DynamicBlockCard`), Contextual Sticky Action Bar (`ContextualLearningActionBar`)
- **Studio**: Projects, Multi-file Code Editor, Terminal/REPL, SQL Studio, Web Server & Browser
- **Classroom**: Classrooms, Assignments, Doubts, Grades, Announcements
- **Profile**: Account, Progress Analytics, Practical Notebook (A4 PDF), Coding Notebook, Resource Library, Productivity Hub, Settings

---

## 2. Dynamic Curriculum Schema (Version `2.0`)

```json
{
  "packageId": "pkg_python_xi_custom",
  "title": "Class XI Python Custom Track",
  "description": "Teacher-authored offline-capable curriculum package",
  "author": "Department of CS",
  "version": "1.0.0",
  "schemaVersion": "2.0",
  "supportedLanguages": ["English", "Hindi", "Hinglish"],
  "targetClass": "Class XI",
  "courses": [
    {
      "id": "course_py_xi",
      "title": "Python Foundations",
      "language": "python",
      "isEnabled": true,
      "chapters": [
        {
          "id": "ch_loops",
          "title": "Loops & Iteration",
          "lessons": [
            {
              "id": "lesson_for_loop",
              "title": "The for Loop",
              "chapterId": "ch_loops",
              "courseId": "course_py_xi",
              "minAssessmentScore": 60,
              "blocks": [
                { "id": "b1", "type": "heading", "title": "The for Loop" },
                { "id": "b2", "type": "paragraph", "body": "Iterate over sequences cleanly." },
                { "id": "b3", "type": "editable_code", "language": "python", "code": "for i in range(3):\n    print(i)" },
                { "id": "b4", "type": "mcq", "body": "What does range(3) yield?", "options": ["0,1,2", "1,2,3"], "correctIndices": [0], "marks": 5 }
              ]
            }
          ]
        }
      ]
    }
  ]
}
```

### Supported Safe `ContentBlockType`s (33 Types)
`heading`, `paragraph`, `rich_text`, `definition`, `example`, `code`, `editable_code`, `terminal_output`, `interactive_exercise`, `mcq`, `multi_select`, `true_false`, `fill_blank`, `code_arrangement`, `output_prediction`, `debugging_challenge`, `matching`, `table`, `image_ref`, `diagram`, `flowchart`, `step_by_step`, `memory_viz`, `variable_viz`, `loop_trace`, `hint`, `warning`, `key_takeaway`, `audio_explanation`, `flashcard`, `viva_question`, `project_milestone`, `assessment`.

---

## 3. Prompt Library & Import Security

- **26 Schema-Locked Prompts** in `DynamicPromptLibrary` (`AutomationAndPromptEngine.kt`) covering Lessons, Chapters, Courses, Full Curriculum, Exercises, Debugging, Visual Execution, Quizzes, Exams, Practicals, Viva, Question Bank, Flashcards, Revision, Homework, Assignments, Programs, Projects, Timetable, Academic Planning, Rubrics, Announcements, and Remedial Packages.
- **Deterministic Import Correction (`ImportCorrectionAssistant`)**:
  - Strips Markdown code fences (` ```json ... ``` `).
  - Rejects payloads > 2 MB, nesting > 24 levels, `<script>`, `javascript:`, `Runtime.getRuntime`, `ProcessBuilder`, `eval(`, `exec(`.
  - Reports syntax line numbers, JSONPaths, duplicate IDs, invalid marks, and out-of-range `correctIndices` with a one-tap **Copy Error Report** action.

---

## 4. Deterministic Automation Engine & Security Rules

- **Safe Triggers (11):** `ASSIGNMENT_PUBLISHED`, `LESSON_PUBLISHED`, `STUDENT_SUBMITTED`, `DEADLINE_APPROACHING`, `REQUIRED_TESTS_PASSED`, `PRACTICAL_APPROVED`, `VIVA_COMPLETED`, `RESULT_PUBLISHED`, `CURRICULUM_UPDATED`, `LIVE_SESSION_STARTED`, `LESSON_COMPLETED`.
- **Safe Actions (10):** `CREATE_NOTIFICATION`, `SCHEDULE_REMINDER`, `UPDATE_TASK_STATE`, `UNLOCK_NEXT_LESSON`, `ADD_REVISION_TASK`, `UPDATE_GRADEBOOK`, `REQUEST_TEACHER_REVIEW`, `GENERATE_PRACTICAL_DRAFT`, `RELEASE_RESOURCE`, `ADD_CALENDAR_EVENT`.
- **Loop & Duplicate Guard:** Every `(ruleId, classroomId, targetId, trigger)` tuple is deduplicated in `DeterministicAutomationEngine`.
- **Firestore Security (`firestore.rules`):**
  - `curriculum_packages`: Published readable by signed-in users; writes restricted to `isTeacher()` owning `authorUid`.
  - `program_solutions`: Never exposed to students unless `released == true && isClassroomMember(classroomId)`.
  - `automation_rules`: Restricted to `isTeacher()`.

---

## 5. Cost & Infrastructure Transparency (Task 125)

| Capability | Free / Local Offline Mode | Requires Firebase Blaze / Cloud Functions |
|---|---|---|
| Dynamic Curriculum Studio & JSON Imports | Local `filesDir/curriculum_os` + bundled fallback | Cloud sync across devices via Firestore/Storage |
| Python Execution & Interactive Blocks | Pure-Kotlin AST interpreter (`PyEvaluator`) | Server-side CPython / isolated exam grader |
| FCM Push Notifications | Local `LocalNotificationEntity` inbox | Cloud Functions (`firebase/functions`) + FCM server dispatch |
| Google Sign-In & Classroom RBAC | Local offline mode | `google-services.json` + OAuth Web Client ID + deployed `firestore.rules` |

---

## 6. Phase 8 Task Status Summary (Tasks 79–130)

| Task Range | Area | Status | Primary Implementation Files |
|---|---|---|---|
| **79–81** | Adaptive Design, Tokens, Non-Monospace Labels, Light/Dark Contrast | Implemented | `IdeThemes.kt`, `PyStudioTheme.kt`, `PyStudioTypography.kt` |
| **82–84** | Teacher Sidebar OS, Universal Search, Universal Create FAB | Implemented | `TeacherSidebarDrawer.kt`, `TeacherWorkspaceShell.kt`, `MainActivity.kt` |
| **85–88** | Dynamic Curriculum OS, Built-In Management, Package Manager, Block Renderer | Implemented | `DynamicCurriculumEngine.kt`, `DynamicBlockRenderer.kt` |
| **89–93** | Visual Content Builder, Universal JSON Import, 26-Type Prompt Library, Error Report, Lifecycle | Implemented | `CurriculumStudioScreen.kt`, `AutomationCenterScreen.kt`, `AutomationAndPromptEngine.kt` |
| **94–98** | Learning Action Bar, Completion Flow, Classroom Rules, Incremental Checksum Sync | Implemented | `DynamicBlockRenderer.kt`, `DynamicCurriculumEngine.kt` |
| **99–104** | Productivity Hub, Smart Inbox, Timetable CSV/JSON Import, Focus Workspace, Reorderable Tasks | Implemented | `ProductivityEngine.kt`, `ProductivityHubScreen.kt` |
| **105–109** | Universal Program Library, 6 Distribution Modes, Execution Timeline, Solution Release Policy | Implemented | `ProgramLibraryScreen.kt`, `AutomationAndPromptEngine.kt`, `firestore.rules` |
| **110–113** | Deterministic Automation Engine, 6 Presets, Audit Log | Implemented | `AutomationAndPromptEngine.kt`, `AutomationCenterScreen.kt` |
| **114–117** | FCM Channels, Grouped Notifications, Deep-Link Actions, Android App Shortcuts | Implemented | `PyStudioMessagingService.kt`, `res/xml/shortcuts.xml`, `AndroidManifest.xml` |
| **118–125** | Contextual Bars, Empty States, Accessibility Labels, Import Security, Blaze Transparency | Implemented | All Phase 8 screens, `ImportCorrectionAssistant`, `firestore.rules` |
| **126–130** | Phase 8 Acceptance Tests & Complete Documentation | Implemented (CI build pending) | `Phase8AcceptanceTest.kt`, `PHASE_8_TASKS.md` |

---

## 7. Verification & Known Limitations

- **Local Environment Note:** `java` and `ANDROID_HOME` are not installed in this Linux container, so `./gradlew testDebugUnitTest assembleDebug` could not be executed locally. All Kotlin files, XML manifests/shortcuts, Firestore rules, and `Phase8AcceptanceTest.kt` should be verified via GitHub Actions (`.github/workflows/android-ci.yml`) on push.
- **Home-Screen Widgets (Task 117):** Deferred in favor of core Teacher OS, Dynamic Curriculum Engine, Productivity Hub, and App Shortcuts.
