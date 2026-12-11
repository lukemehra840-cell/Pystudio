# PyStudio Phase 7.2 — User Journey & Experience Map

## 1. Multi-Page Onboarding (`OnboardingScreen.kt`)
8-page native `HorizontalPager` with animated dot indicators, Back/Next/Skip navigation, and light/dark theme support:
1. **Welcome:** PyStudio logo, *"Learn. Code. Create."*, Get Started + *"I already have a User ID"* shortcut.
2. **Discover Programming:** Real Python, School Practicals, and Teacher Classroom overview.
3. **Live Interactive Python Demo:** Editable `hello.py` executed against the real offline `PyEvaluator`.
4. **Your Coding Studio:** Python Studio, Web Studio, SQLite Lab preview.
5. **Learn With Your Teacher:** Visual 4-step Teacher → Student → Marks & Feedback flow.
6. **Choose Your Language:** English, Hindi, Hinglish + live Android TTS narration preview.
7. **Learning Preferences:** Experience level & daily study goal (`5, 10, 15, 30, 45 min/day`).
8. **Sign In:** Admin-issued User ID & Password sign-in (zero Google Sign-In) + Offline Independent Study option.

## 2. Role-Based Navigation & Experiences
- **STUDENT:** `Today` (`HomeDashboardScreen`), `Learn` (4-step `LearningAcademyScreen` player), `Studio` (`ProjectsScreen`), `Classroom` (`ClassroomScreen`), `Profile` (`ProfileAccountScreen`).
- **TEACHER:** `Overview`, `Classes`, `Create`, `Submissions` (`TeacherDashboardScreen`), `Profile` (`ProfileAccountScreen`).
- **ADMIN:** `Dashboard`, `Accounts`, `Classes`, `Activity` (`AdminDashboardScreen`), `Settings`.
