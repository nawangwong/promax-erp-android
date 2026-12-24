# PROMAX ERP Android Studio - source package

## Build
1. Extract ZIP, open folder PROMAXERP in Android Studio.
2. Install Android SDK Platform 35 and JDK 17 (Android Studio bundled JDK is suitable).
3. Let Gradle sync and download dependencies with internet.
4. Build > Build APK(s). Install generated app-debug.apk on your Android device.
5. Grant camera permission. Test Scan, camera photo in an ERP upload field, and download.

## Configuration
- Home URL is `https://lgs.my.id/v2/` in MainActivity.java (assumed; edit if necessary).
- Android package `id.my.lgs.erp`.
- Minimum Android 6 (API 23).
- Camera scanner uses ML Kit bundled barcode scanning, all supported formats (EAN-13, Code 128, QR, etc.).
- Scan button sends text to focused web input and dispatches input/change/Enter keydown, plus `promaxNativeScan` event. **Some ERP forms require a custom integration** because synthetic Enter events are not trusted browser events and do not submit every form. In such a case listen for `promaxNativeScan` in your PHP page JavaScript.
- Hardware RDT scanner should use its own keyboard wedge configuration; this app does not reconfigure the hardware scanner.
- Photo chooser works for HTML file inputs; live getUserMedia camera permission only granted to https://lgs.my.id.
- Downloads saved in app-specific Downloads folder, not necessarily visible in shared Downloads on all Android versions.

## Testing checklist
- Login, scan EAN-13/Code128/QR, mode Auto/Confirm, flash, back navigation.
- Focus a PROMAX form input then scan; verify that module actually processes Enter.
- Test photo upload via a real `<input type="file" accept="image/*">`.
- Test live web camera via getUserMedia and Android permission prompt.
- Test authenticated file download and camera permission denial.

## Limitations
- Source project only, not a compiled APK. Gradle build and device tests were not run here.
- No guarantee that existing PROMAX web forms handle scanner result without JS integration.
- No custom autofocus/zoom controls, background scan service, scanner sound, or automatic keyboard hiding implemented.

## GitHub Actions (no Android Studio required)
1. Create an empty GitHub repository, e.g. `promax-erp-android`.
2. Extract this ZIP locally. Upload the **contents** of the `PROMAXERP` folder to the repository root, including the hidden `.github` folder. GitHub web uploader may not preserve empty directories (none required).
3. Commit to the `main` branch. Open **Actions > Build PROMAX Android APK > Run workflow** (or wait for push trigger).
4. After successful run, click workflow run > Artifacts > `PROMAX-ERP-debug-APK` to download the APK zip.
5. Unzip and install `app-debug.apk` on the Android phone. This is a debug APK for testing, not a Play Store signed release.

## Branding
- New generated logo is in `app/src/main/res/drawable-nodpi/promax_logo.png`.
- The Android launcher uses this logo as its icon. Dark navy loading splash appears while initial page loads.
- Visual in this file was generated with Microsoft Copilot.

### GitHub OTA Update (v1.1.0)
- Home page: https://lgs.my.id/v2/login.php.
- Tap the Settings gear, confirm the preconfigured public GitHub repository `nawangwong/promax-erp-android` (editable as `owner/repo`), and tap **Simpan & Cek Update**. This value is stored locally on each device. After that, app checks GitHub Releases at startup.
- Publish a GitHub Release with a tag such as `v1.2.0` and a signed `.apk` asset. Increase `versionCode` and `versionName` in `app/build.gradle` before each release. The release tag must match `versionName`.
- To use `.github/workflows/release-apk.yml`, create a permanent Android signing keystore securely outside the repository and configure GitHub Actions secrets `PROMAX_KEYSTORE_BASE64`, `PROMAX_STORE_PASSWORD`, `PROMAX_KEY_ALIAS`, `PROMAX_KEY_PASSWORD`. Never commit keystore or passwords. Example base64 command: `base64 -w 0 promax-release.jks`.
- Push a matching `v1.1.0` tag (or run the release workflow manually). Workflow builds a signed release APK and publishes it to GitHub Releases. Use a public repository for unauthenticated GitHub API access. Verify release workflow permissions allow writing releases.
- **Migration:** the original debug APK is signed with an ephemeral GitHub runner debug key. A release-signed APK will not install over it. Uninstall the old debug APK **once** (back up app data first), then install the first release APK. Future release APKs signed with the SAME permanent key update in place.
- Android may request **Install unknown apps** permission and final installation confirmation. Updates cannot silently install on ordinary Android devices. If the app is closed while downloading, reopen and retry the update.
- Version comparison is based on numeric release tags. Only publish APKs you trust. This implementation does not verify an APK checksum separately; Android verifies its signing certificate on update.
- Build and device installation have not been verified in this environment. Test first on a non-production Android device.
