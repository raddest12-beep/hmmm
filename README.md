# PROJECT V-TAPER

An offline-first Android workout tracker built with Kotlin and Jetpack Compose.

## Included
- Monday-Sunday training schedule from the agreed routine
- Exercise cards with original offline vector-style movement illustrations
- Sets, reps, technique cues and rest durations
- Per-exercise checklists saved locally with SharedPreferences (reset automatically each Monday)
- Simple rest timer
- Daily reminder time picker and local notification alarm
- Dark charcoal theme with green accents
- Progress summary

## Build an installable APK
1. Install Android Studio (current stable) and Android SDK Platform 35.
2. Open this folder in Android Studio.
3. Allow Gradle sync and install any requested SDK components.
4. Select Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Find the debug APK at `app/build/outputs/apk/debug/app-debug.apk`.
6. Transfer it to your Android phone and install it. Android may ask you to allow installs from that source.

## Notes
- The app does not need an internet connection at runtime.
- Allow notification permission when prompted.
- The app uses an inexact repeating alarm for daily reminders to avoid requiring special exact-alarm access. Android battery management can still affect delivery.
- Checklists are stored per weekday on the device.
- Exercise illustrations are original schematic pictograms, not instructional photographs. Use the written form cues and start with safe, manageable resistance.
- The routine is editable in `MainActivity.kt` in the `plans` list.

## Build in the cloud (no Android Studio needed)
Push this folder to a GitHub repository. The workflow in `.github/workflows/build-apk.yml` builds the APK automatically. Open the repo's **Actions** tab, click the latest run, and download `PROJECT-V-TAPER-debug-apk` from the Artifacts section.
