# FINCH FLOAT

Native Android multitasking launcher with an HTML/WebView dashboard and Android overlay utility windows.

## Features
- Lists installed launcher apps and games visible to PackageManager.
- Search and launch installed apps.
- Multiple movable overlay windows: Notes, Calculator, Mini Browser.
- Requests Android display-over-other-apps permission.
- Split-screen guidance using Android's own Recents UI.

## Build on Android
1. Install AndroidIDE and open/import this project folder.
2. Allow Gradle sync and install the required Android SDK Platform 35 and Build Tools.
3. Run the `app` configuration, or run `gradle assembleDebug` in a terminal with Gradle installed.
4. Install `app/build/outputs/apk/debug/app-debug.apk`.
5. Open FINCH FLOAT and grant **Display over other apps** when prompted.

## Build with GitHub Actions
1. Create a GitHub repository and upload all files in this project.
2. Open **Actions** and run **Build FINCH FLOAT APK** (or push to main/master).
3. Download the `FINCH-FLOAT-debug` artifact from the completed workflow.

## Important Android limitations
- Android does not allow ordinary apps to embed arbitrary third-party apps inside custom floating windows. FINCH FLOAT launches apps normally and overlays its own tools.
- Split-screen availability and exact steps depend on the device launcher/Android build. The app provides instructions; Android controls split-screen.
- `QUERY_ALL_PACKAGES` is used for the installed-app launcher list. Google Play restricts broad package visibility for many app categories; this project is intended for personal sideloading/testing.
- The mini browser is a basic WebView panel. Some websites may block embedded browsers or require additional permissions/features.
- Overlay permission is sensitive. Grant it only to apps you trust.
