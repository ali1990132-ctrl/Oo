# A&S TV

Original Android IPTV player app (Kotlin, ExoPlayer, Xtream Codes API).
Built from scratch as a separate project — no code or assets from any
other app were reused.

## Screens
- **Login**: host + username + password (no activation code / barcode).
- **Home**: vertical side menu — مباشر (Live) / أفلام (Movies) / مسلسلات (Series) / الإعدادات (Settings).
- **Category list** → **Content grid** (channels / movie posters / series posters) with search.
- **Series info**: seasons + episodes.
- **Settings**: subscription info (expiry, max connections) + logout.
- **Player**: ExoPlayer, HLS/VOD playback.

## Branding
- App name: **A&S TV**
- App icon / in-app logo: your AS IPTV logo (`res/drawable/logo_as.png`, also generated into every `mipmap-*/ic_launcher.png`)
- Color scheme: blue (`res/values/colors.xml`)

## How to build an APK
This sandbox has no network access to Google's Maven repo, so the Android
Gradle Plugin and SDK can't be downloaded here. To build:

1. Open this folder in **Android Studio** (Giraffe/Koala or newer).
2. Let it sync Gradle (needs internet — downloads AGP 8.5, Kotlin 1.9.24, AndroidX, ExoPlayer, Glide, OkHttp).
3. Build → Build Bundle(s)/APK(s) → Build APK(s).

Or from a machine with normal internet access:
```
./gradlew assembleDebug
```
The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Connecting to your servers
On the login screen, enter any Xtream-compatible host (e.g. one of your
own panels), plus a username/password for that panel. The app calls the
standard `player_api.php` endpoints — nothing is hardcoded to a specific
provider.
