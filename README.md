# Win Launcher

A Windows 11 style home-screen launcher for Android, with a few upgrades.

## Features
- Centered taskbar with Start button, search, and pinned apps
- Start menu: pinned grid, all apps, instant search (Enter launches top result)
- Long-press any app to pin/unpin (Start menu or taskbar)
- Live clock + date on the taskbar and desktop widget
- Dark/light mode and 5 accent colors, saved between launches
- Home button closes the Start menu; Back closes it too

## Get the APK
1. Push this repo to GitHub.
2. Open the **Actions** tab, run **Build APK** (it also runs on every push).
3. Download the `WinLauncher-debug-apk` artifact, unzip, install the APK.
4. Press Home and choose **Win Launcher** > Always.

## Build locally
Android Studio (Koala+) can open the project directly, or run `gradle assembleDebug` with Gradle 8.7 and JDK 17.
