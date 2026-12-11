# PyStudio 2.0 — Firebase Setup & Deployment Guide

## 1. Provisioned Firebase Configuration
PyStudio 2.0 is configured with:
- **Android Application ID**: `com.aistudio.pystudio.vqxkzm`
- **Firestore Named Database**: Defined in `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`)
- **Authentication**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`)
- **App Check**: `DebugAppCheckProviderFactory` (debug builds) and `RecaptchaEnterpriseAppCheckProviderFactory` (release builds)
- **Firebase AI Logic**: Optional on-demand Coding Tutor via `Firebase.ai(backend = GenerativeBackend.googleAI())`

## 2. Spark (Free) vs Blaze (Pay-as-you-go) Plan Notes
- **Works on Spark Plan**:
  - Firebase Authentication (Google Sign-In)
  - Cloud Firestore (within daily free tier quotas)
  - Firestore Security Rules & Composite Indexes
  - Firebase AI Logic (free tier developer quotas)
- **Requires Blaze Plan**:
  - Deploying server-side Cloud Functions in `/firebase/functions/` (`setFacultyRole`, `sendClassroomNotification`, `onSubmissionGraded`)
  - Firebase Cloud Storage beyond free bucket tiers

## 3. Initial Teacher Bootstrap (`yogwsh231@gmail.com`)
1. Sign in to PyStudio on Android using the Google account `yogwsh231@gmail.com`.
2. Firestore Security Rules automatically recognize `request.auth.token.email == 'yogwsh231@gmail.com' && request.auth.token.email_verified == true` as a verified faculty account.
3. For additional faculty members, run `/firebase/scripts/bootstrap-teacher.ts` via Firebase Admin SDK or deploy `/firebase/functions/` and invoke `setFacultyRole`.

## 4. Security Rules Verification & Deployment
Run automated rules verification locally against the Firestore Emulator:
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
Then deploy `firestore.rules` to the provisioned Firebase database.
