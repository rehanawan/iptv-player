# IPTV Player for Android TV

A Kotlin Android TV app for Xtream Codes IPTV subscriptions. It uses Jetpack Compose for TV and Media3 ExoPlayer.

## Features
- Log in with server URL, username and password. The login is remembered on the TV.
- **Live TV:** categories, a Favorites list, channel logos, and a now/next EPG bar in the player.
  - Up/Down or CH+/CH− change channel; OK shows or hides the info bar.
  - Hold OK on a channel in the list to add or remove it from Favorites.
- **Movies:** poster grid by category.
- **Series:** poster grid, then seasons and episodes. The next episode plays automatically.
- Reconnects automatically when a stream drops, with up to 5 retries.
- **Settings:** account expiry and connection limits, a live format switch (MPEG-TS or HLS), reload, and log out.

## Build the APK

### Option A: Android Studio (Mac)
1. Open Android Studio, choose **File → Open**, and select this `IptvTv` folder.
2. Wait for the Gradle sync to finish. The first time, it downloads the dependencies.
   - If Studio offers to upgrade the Android Gradle Plugin, you can accept.
3. Choose **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
4. The APK is in `app/build/outputs/apk/debug/app-debug.apk`.

From the terminal you can run `./gradlew assembleRelease` instead. The APK is then in `app/build/outputs/apk/release/app-release.apk`.

### Option B: GitHub Actions (no Android Studio needed)
Push this folder to a **private** GitHub repo. The workflow **Build APK** runs on every push. Open the run under **Actions** and download the `iptv-player-apk` artifact.

## Install on the TCL TV

**Over ADB (from your Mac on the same Wi-Fi):**
1. On the TV, go to **Settings → System → About** and tap **Build** 7 times to turn on Developer options.
2. In **Settings → System → Developer options**, turn on **USB debugging** (also called network or ADB debugging).
3. Find the TV's IP address under **Settings → Network**.
4. On the Mac, run:
   ```bash
   adb connect 192.168.x.x:5555      # accept the prompt on the TV
   adb install -r app-release.apk
   ```

**Without ADB:** copy the APK to a USB stick, or use the "Send Files to TV" app. Open it with a file manager on the TV and allow "Install unknown apps" for that file manager.

The app then appears on the TV home screen as **IPTV Player**.

## Where to change things
| What | File |
|---|---|
| Xtream API calls and stream URLs | `data/XtreamClient.kt` |
| User-Agent sent to the provider | `USER_AGENT` in `data/XtreamClient.kt` |
| Player, zapping and retries | `player/PlayerActivity.kt` |
| Screens | `ui/...` |
| App name | `res/values/strings.xml` |
| Banner and icon | `res/drawable/banner.xml`, `res/drawable/ic_launcher.xml` |

## Notes
- The password is stored in app-private storage (DataStore) on the TV. It is not encrypted.
- Release builds are signed with the debug key so you can install them straight away. Create your own keystore before giving the app to anyone else.
- The app is only a player. It contains no channels or playlists.
