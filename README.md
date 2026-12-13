# Sentinel Device Security

Sentinel is a privacy-first Android security companion. It runs a small set of read-only checks locally and gives you direct links to the relevant Android settings so you can make changes yourself.

## First version

- Secure screen-lock status.
- Android-reported storage-encryption status.
- USB debugging status, when Android allows the app to read it.
- Android release and security-patch date for manual currency review.
- A limited build-tag warning. This is not an integrity attestation.
- Shortcuts to Android Security, Privacy, app-management, and general Settings.

## Privacy and permissions

Sentinel requests no dangerous runtime permissions and declares no network permission. It has no analytics, advertising SDK, account system, data collection service, or background scanner. Checks execute on-device.

## Important limitations

Sentinel is not antivirus, a firewall, mobile-device management, or an Android Play Integrity verifier. Android intentionally restricts what ordinary applications can inspect or change. Some device settings may be unavailable to third-party apps. A “looks good” result is not proof that a device is malware-free or uncompromised. Follow the recommendations and verify important states in Android Settings.

The app does not silently change protected settings. Buttons only open Android's own Settings screens; you decide whether to make changes.

## Build

Requirements: current Android Studio that supports Android Gradle Plugin 9.1.1, JDK 17, Android SDK Platform 37, and Gradle 9.3.1.

1. Clone this repository and open it in Android Studio.
2. Sync the Gradle project and install Android SDK Platform 37 when prompted.
3. Run the app configuration on an Android 10+ device or emulator.
4. To build from a terminal, run gradle :app:assembleDebug with Gradle 9.3.1 installed.

The app targets Android 16 (API 36) while compiling against API 37 for its current AndroidX dependencies. A GitHub Actions workflow builds a debug APK and uploads it as a workflow artifact.

## Device hardening checklist

- Install Android security updates offered by the device manufacturer.
- Use a strong PIN or password and enable biometric unlock only as a convenience layered over it.
- Keep Google Play Protect enabled in Google Play.
- Review app permissions and remove apps you do not recognize or use.
- Turn off Developer options and USB debugging when not needed.
- Avoid installing APKs from untrusted sources and avoid unknown USB accessories.
- Use unique passwords and multifactor authentication for important accounts.
