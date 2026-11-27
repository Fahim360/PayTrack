# PayTrack

Personal payroll, attendance calendar, and cloud backup app for Android (Jetpack Compose).

## Key Features
- **Configurable Payroll & Unlimited Payslips**: Customize company profile, salary structure, overtime rate/divisor, allowances, pay cycle start day, weekly off day, and absent deduction formula (`Basic ÷ Cycle Days`, `Basic ÷ 30`, `Gross ÷ Cycle Days`, `Gross ÷ 30`).
- **Attendance Calendar & BD Govt Holiday Sync**: Defaults to today's date and automatically syncs Bangladesh Government public holidays.
- **Cloud Backup & Restore**: Private per-user Google Sign-In and Cloud Firestore backup for config, payslips, and attendance logs.
- **GitHub Releases Auto-Updater**: Automatically checks `Fahim360/PayTrack` GitHub Releases on app launch when online, prompts users when a newer version is available, downloads the APK with live progress, and launches the Android installer.

## Setting Up GitHub Actions Releases (One-Time Setup)

Because `app/google-services.json` is excluded from Git pushes by default, add it once as a GitHub Actions secret so the release workflow can build `PayTrack.apk`:

1. Open your GitHub repository → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**.
2. Create a secret named **`GOOGLE_SERVICES_JSON`** and paste the full contents of your `app/google-services.json` file.
3. Whenever you want to publish a new version:
   - Bump `versionCode` and `versionName` in `app/build.gradle.kts` (e.g., `"1.0.1"`).
   - Push a matching tag:
     ```bash
     git tag v1.0.1
     git push origin v1.0.1
     ```
   - GitHub Actions builds `PayTrack.apk` and publishes the release automatically. Users on older versions will receive the in-app update popup immediately.
