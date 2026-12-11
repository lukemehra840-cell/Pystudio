# Firebase Setup & Provisioning Guide (PyStudio)

- **Firebase Project:** `gen-lang-client-0788874554`
- **Firestore Database ID:** `ai-studio-android-pystudio-e5917b15-cc59-4beb-a8ae-cc930f4c1cb8` (configured in `app/src/main/res/values/strings.xml`)
- **Authentication:** Email/Password enabled; User IDs map internally to `<userid>@pystudio.edu.local` via `userIdToInternalEmail()`.

## CI Secret for APK Builds
Add `google-services.json` as a GitHub Repository Secret named `GOOGLE_SERVICES_JSON` in **Settings → Secrets and variables → Actions**. `.github/workflows/android-ci.yml` automatically restores `app/google-services.json` during CI without committing it to Git.

## Deploying Rules & Functions
```bash
firebase deploy --only firestore:rules,storage,functions --project gen-lang-client-0788874554
```
