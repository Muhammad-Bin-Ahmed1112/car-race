# Lane Racer (Android • Kotlin)

A clean, lightweight 3-lane car racing game designed so every button, score label, and car stays properly fitted inside any portrait phone screen.

## Features
- **Responsive Canvas:** Road width, lane dividers, player car, traffic cars, and coins scale directly from actual view dimensions.
- **Safe Bounded UI:** Fixed compact HUD bar (`Score`, `Best`, `Speed`), centered overlay card, and equal-width `LEFT` / `RIGHT` buttons at the bottom (tap either side of the road also works).
- **Persistent High Score:** Saves best score locally with `SharedPreferences`.

## Build APK
- **Android Studio:** Open `LaneRacer`, sync Gradle, and run **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
- **GitHub Actions:** Upload to GitHub, open **Actions**, and download **LaneRacer-debug-apk** when the build completes.
