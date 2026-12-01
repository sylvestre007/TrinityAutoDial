# Trinity Dialer — Android starter project

An original Android lead-calling queue inspired by the user-provided AutoDial reference APK. It does not reuse the reference app's code, branding, or assets.

## Included in this MVP
- Import a CSV with a header row. Expected columns: `Name,Phone,City,Time zone,Enquiry,Budget,Source` (Name and Phone are required; extra columns are ignored except City and Enquiry).
- Add contacts manually.
- Local lead list and campaign progress.
- Manual mode: open each number in the Android phone dialler; the user confirms the call.
- Queue mode: after the user records an outcome, advance to the next pending lead after a configurable 0–60 second delay.
- Outcomes: Interested, No Answer, Busy, Call Back, Not Interested, Wrong Number.
- Per-lead notes and local persistence.

## Important calling limitation
This starter intentionally uses Android `ACTION_DIAL`, not unattended `ACTION_CALL`. Android and carrier rules restrict background/automatic calling, and this version does not place calls without a per-number confirmation. Queue mode automates lead progression, not the act of placing calls. Call completion detection, system call-log access, scheduled notifications, XLSX import, cloud sync, and analytics dashboards are not implemented yet.

## Build
Open this folder in Android Studio (Giraffe or newer), allow Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The resulting debug APK is under `app/build/outputs/apk/debug/`.

The current execution environment has no Android SDK or Gradle installation, so an installable APK could not be compiled or device-tested here. This is the editable Android Studio source project.

## Build an APK in GitHub Actions (cloud build)

1. Create a **private** repository on GitHub (for example, `TrinityDialer`).
2. Upload the contents of this project folder to the repository's `main` branch (the `.github/workflows/build-apk.yml` file must be included).
3. Open the repository's **Actions** tab and select **Build Trinity Dialer APK**.
4. If it has not run automatically after upload, choose **Run workflow**.
5. When the run finishes successfully, open that run and download the artifact named **TrinityDialer-debug-apk**. Extract it; the installable file is `app-debug.apk`.
6. Transfer the APK to your Android phone and install it. Android may ask you to allow installation from that file manager/browser.

This workflow creates a **debug APK** for testing, not a Play Store release. It does not require you to share signing keys. The GitHub repository and build artifact are under your GitHub account; this project has not been uploaded to GitHub or compiled by this chat environment.
