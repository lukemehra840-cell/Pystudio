# ElevenLabs Voice Education Setup & Fallback Policy

- **Current State:** Android native `TextToSpeech` (`en-US` / `hi-IN`) is active on Onboarding (Page 6) and Learning Academy (`LearningAcademyScreen.kt`).
- **ElevenLabs Backend Pipeline:** Not yet configured with an ElevenLabs API key. Per security rules, ElevenLabs API keys must **never** be embedded in the APK, `BuildConfig`, or GitHub repository.
- **When Configured:** Deploy a Firebase Cloud Function that reads `ELEVENLABS_API_KEY` from Google Secret Manager, pre-generates lesson MP3s into Cloud Storage (`narration/{lessonId}/{lang}_{versionHash}.mp3`), enforces per-project quotas, and serves cached URLs to Media3 on Android.
- **Fallback:** When ElevenLabs assets are unavailable, PyStudio transparently uses on-device Android TTS or text-only mode.
