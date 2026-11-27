# Hijri Calendar for Android
Native Java, Android 8+ (API 26), no third-party runtime dependencies. English and Arabic date names, Hijri month grid, corresponding Gregorian dates, country detection with approximate location, manual calculation and ±2 day correction, and home-screen widget.

## Build/install
Open this folder in Android Studio, with JDK 17, Android SDK 35 and Gradle 8.9. Sync Gradle (choose local Gradle 8.9 if prompted; wrapper is not bundled). Select a device and Run, or Build > Generate App Bundles or APKs > Generate APKs. Debug APK normally appears in app/build/outputs/apk/debug/app-debug.apk. This is source code, not a prebuilt APK; no Android SDK was available in the creation environment, so compilation and device tests remain outstanding.

## Behavior
The app recalculates dates from the device time zone whenever opened and checks every 15 seconds while visible. Widget refreshes approximately every 30 minutes, on time-zone/time changes and reboot; Android power management can delay updates. No background location permission. Country is detected on opening after permission, using Android Geocoder (may need a network connection); manual fallback is available. Auto uses Umm al-Qura for Saudi Arabia, astronomical simulation for Egypt and civil calculation elsewhere. These are illustrative profiles, not government calendars or verified local crescent observations. Manual offset is limited to ±2 days and persists until reset. Dates roll at civil midnight, not sunset. No coordinate storage or custom server; Android location/geocoding services may process location.

## Device checks before release
Test permission denial, location unavailable, country switching, month navigation, ±2 correction, rotation, date/time-zone changes, widget refresh after reboot, and compare with local official dates. No APK or runtime verification claimed.
