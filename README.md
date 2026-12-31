# Luma

A private, local-first Android personal intelligence app that connects your calendar, notes, thoughts, expenses, and decisions — with optional Gemini integration.

## Features

- **Unified life timeline:** Track activities, chapters, thoughts, decisions, and expenses in one calm interface.
- **Local-first storage:** All data lives in an on-device Room database protected by a PIN lock.
- **Optional integrations:** Local calendar and bank-SMS readers with explicit per-source consent dialogs.
- **Optional AI assistance:** Bring your own Gemini API key via `.env` (never required for core offline use).

## Build from source

### Prerequisites
- JDK 17
- Android SDK (compileSdk / targetSdk 36, minSdk 24)

### Configuration
Copy `.env.example` to `.env` if you want to supply an optional API key:
```bash
cp .env.example .env
```

### Build & test
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

> **Note for Play Store publishing:** Before uploading to Google Play for the first time, replace the placeholder `applicationId` (`com.aistudio.luma.poskvy`) with your own reverse-domain package ID in `app/build.gradle.kts`, and configure a release keystore.

## Privacy

See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for details.

## Support

Luma is free and open-source. If it helps you, optional donations are welcome via UPI: `raghuvaranchowdary1@ybl`

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
