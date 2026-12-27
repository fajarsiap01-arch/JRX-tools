# JRX Gaming Optimizer

Android companion app with a red/black interface.

## Login
Demo key: `JRX` (display label `KEY:JRX`).

## Shizuku integration
JRX detects the Shizuku binder, requests the Shizuku API permission, and displays connection/permission status. Install Shizuku separately, start its service using Wireless debugging or root, then grant JRX permission in the Shizuku prompt. The app can still display and edit local profiles without Shizuku; privileged Android operations must be explicitly implemented and permission-gated.

## Easy Drag X/Y profiles
- Normal: X 100%, Y 100%
- Medium: X 108%, Y 112%
- High: X 122%, Y 130%
- Ultra: X 142%, Y 152%
- Max: X 160%, Y 170%

Profiles have independent X/Y sliders and are saved in app preferences. These are relative tuning factors, not native Free Fire axis settings. Free Fire's public settings do not expose independent X/Y sensitivity controls, and Shizuku does not add such a game API. JRX does not inject touch events, automate aiming, or modify game memory. Apply corresponding supported sensitivity/HUD settings manually in the game.

## Build APK with GitHub Actions
1. Upload this project to a GitHub repository.
2. Open **Actions** and run **Build JRX APK** (or push to `main`).
3. Download the `JRX-debug-apk` artifact.
4. Extract `app-debug.apk` and install it on Android.

## Local build
Requires JDK 17, Android SDK and Gradle:
```bash
gradle :app:assembleDebug
```

Shizuku is an optional bridge for features that genuinely need privileged Android APIs; it cannot override app/game sandbox boundaries.
