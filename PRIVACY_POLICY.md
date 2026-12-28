# Privacy Policy — Luma

**Last updated:** December 2026

Luma is designed to be local-first and user-controlled.

## Data Collection & Sharing

- **No developer-operated servers collect your data.**
- **No ads, analytics SDKs, or third-party trackers** are embedded in the app.
- Calendar, SMS, and audio features are optional and gated behind explicit user consent.

## Permissions Used

| Permission | Purpose |
| :--- | :--- |
| **Calendar** *(optional)* | Reads local calendar events on-device to show your schedule inside Luma. |
| **SMS** *(optional)* | Parses transaction alerts on-device for the Money view. Messages never leave your device unless you explicitly enable cloud AI features. |
| **Microphone** *(optional)* | Records voice notes locally when you tap record. |
| **Internet** *(optional)* | Used only if you configure and invoke an external AI API (such as Gemini) with your own API key. |

## Local Storage & Security

- Personal entries are stored locally in an Android Room database.
- App access can be protected with a local PIN lock (`PinSecurityManager`).

## Data Deletion

Uninstalling Luma or clearing its app storage in Android Settings permanently deletes all local data.

## Contact

For questions or privacy concerns, please open an issue in this repository.
