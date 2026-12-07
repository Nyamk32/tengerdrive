# Tenger Drive

A landscape Android 8 (API 26+) home-screen launcher concept for 1024x600 car head units.

## Build

Open this folder in Android Studio (Jellyfish or newer), allow Gradle sync, then run **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Alternatively, push this project to a GitHub repository and run the **Build Tenger Drive APK** workflow under Actions. Download the `TengerDrive-debug-apk` artifact.

## Install and set as home

Install the APK, press the head unit's Home button, and choose **Tenger Drive**. Select **Always** if you want it as the default launcher.

## Notes

- Minimum Android version: 8.0 (API 26).
- Landscape interface scales to the available screen size; designed around 1024x600.
- Navigation opens Google Maps when installed, with a generic map intent fallback.
- Music buttons send standard media-button events. Actual behavior depends on the active music app and head-unit firmware.
- App shortcuts attempt common package names; use **Apps** to launch other installed apps.
- This is an unsigned debug build configuration; sign a release build before distributing it.

## Live music metadata and controls (v1.1)

Tenger Drive can read the active Android media session to show the current track, artist, and album artwork, and to control play/pause/previous/next. This works with music apps that publish a standard Android MediaSession (for example Spotify and many local music players).

### One-time setup on the head unit

1. Install and open Tenger Drive.
2. Tap the **Settings** gear in the left rail.
3. In Android Settings, open **Notification access** and enable **Tenger Drive media access**.
4. Return to Tenger Drive and start music in your preferred player.
5. The dashboard will display the active track and artwork when the player exposes them.

Android requires this explicit user permission to let a launcher inspect active media sessions. Tenger Drive does not read message contents or other notifications; the notification-listener service is used only as the Android authorization mechanism for media-session access.

If artwork or metadata does not appear, check that the music app is actively playing and supports Android media sessions. Some head-unit firmware builds restrict this feature.
