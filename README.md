# PayTrack

Personal payroll, smart spending tracker, attendance calendar, and cloud backup app for Android (Jetpack Compose).

## Key Features
- **Configurable Payroll & Unlimited Payslips**: Customize company profile, salary structure, overtime rate/divisor, allowances, pay cycle start day, weekly off day, and absent deduction formula (`Basic ÷ Cycle Days`, `Basic ÷ 30`, `Gross ÷ Cycle Days`, `Gross ÷ 30`).
- **Smart Expense Categorization**: Automatically suggests spending labels (`Groceries`, `Utilities`, `Rent`, `Dining`, `Transport`, `Healthcare`, etc.) based on merchant descriptions via Firebase AI Logic.
- **Attendance Calendar & BD Govt Holiday Sync**: Defaults to today's date and automatically syncs Bangladesh Government public holidays.
- **Cloud Backup & Restore**: Private per-user Google Sign-In and Cloud Firestore backup for config, payslips, attendance logs, and transactions.
- **GitHub Releases Auto-Updater**: Checks GitHub Releases when opening the app with an internet connection, prompts users when a newer version is available, downloads the APK with live progress, and launches the Android installer.

## Releasing on GitHub with Automatic Updates

1. **Set your GitHub repository slug** so every installed copy knows where to check for updates:
   - Edit `app/build.gradle.kts` and replace:
     ```kotlin
     buildConfigField("String", "GITHUB_RELEASE_REPO", "\"your-username/your-repo\"")
     ```
   - Users can also enter or override `owner/repo` at any time in **Config → GitHub Release Auto-Updates**.
2. **Bump the version** in `app/build.gradle.kts` before releasing a new update:
   - Increment `versionCode` (e.g., `1` → `2`)
   - Update `versionName` (e.g., `"1.0.0"` → `"1.1.0"`)
3. **Push a matching git tag** (e.g., `v1.1.0`):
   ```bash
   git tag v1.1.0
   git push origin v1.1.0
   ```
   The included GitHub Actions workflow (`.github/workflows/release.yml`) automatically builds `PayTrack.apk` signed with the consistent project keystore and publishes it as a GitHub Release asset.
4. **Automatic In-App Update**: Anyone who opens an older version of PayTrack while connected to the internet will automatically see the update popup with release notes and a **Download & Install** button.

> **Note:** Keep the same signing keystore across releases so Android allows in-place upgrades without uninstalling. If you ever distribute on Google Play instead of GitHub Releases, remove the `REQUEST_INSTALL_PACKAGES` permission from `AndroidManifest.xml`.
