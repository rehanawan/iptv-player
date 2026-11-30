# IPTV Player for Android TV

A Kotlin Android TV app for Xtream Codes IPTV subscriptions. It uses Jetpack Compose for TV and Media3 ExoPlayer, and is tuned for low-power TVs such as TCL Google TV.

![Favorites tab](docs/screenshots/favorites.jpg)

![Live TV with categories, channel list and now/next panel](docs/screenshots/live.jpg)

## Features
- **Login:** enter the server URL, username and password once.
  - The app opens straight to your channels on later launches and checks the account quietly in the background.
  - Temporary server errors (such as HTTP 503) are retried automatically. You are only logged out if the provider rejects the account.
- **Favorites (first tab):** your favourite live channels as a grid of logos. A channel without a logo shows its name instead.
- **Live TV:** categories with channel counts, a channel list, and a panel showing what's on now and next for the selected channel.
  - Hold OK on a channel to add it to Favorites or remove it.
  - In the player, Up/Down or CH+/CH− change channel, and OK shows or hides the info bar.
  - The stream only opens once you stop pressing Up/Down, so fast channel changes don't hit the provider's connection limit.
- **Movies:** poster grid by category, with ratings.
- **Series:** poster grid, then seasons and episodes. The next episode plays automatically.
- **Search** on Live TV, Movies and Series: press OK on the search box to type, and Back when you're done.
- **Settings:** account status, expiry and connections, live stream format (MPEG-TS or HLS), reload, and log out.
- **Back on the home screen** asks before closing the app.
- Reconnects automatically when a stream drops, with up to 5 retries. Live streams close when the app goes to the background, which frees your connection.

![Exit confirmation](docs/screenshots/exit.jpg)

## Build the APK

The project builds with **Java 21**. Gradle runs the build on JDK 21 even if your default `java` is newer, and downloads JDK 21 if it isn't installed.

### Option A: Android Studio (Mac)
1. Open Android Studio, choose **File → Open**, and select this `IptvTv` folder.
2. Wait for the Gradle sync to finish. The first time, it downloads the dependencies.
3. Press **Run** to install on the emulator or a connected TV. This uses the debug build.

### Option B: Terminal
```bash
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
```

**Use the release build on the TV.** It is optimised with R8: it's about 3 MB instead of 15 MB, and scrolling and focus are noticeably smoother. The debug build is only for development.

### Option C: GitHub Actions
The **Build APK** workflow runs on every push. Download the APK from the run under **Actions**, as the `iptv-player-apk` artifact.

To publish a version, push a tag:
```bash
git tag v1.1
git push origin v1.1
```
The workflow creates a GitHub Release, **IPTV Player v1.1**, with `iptv-player-1.1.apk` attached and release notes generated from the commits. The tag sets the app's version name. The version code comes from the workflow run number, so every release installs over the previous one.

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
   Installing a local build over a GitHub release needs `-d`, because local builds have a lower version code: `adb install -r -d app-release.apk`. Your login and favorites are kept.

**Without ADB:** download the APK from the GitHub release, or copy it to a USB stick or use the "Send Files to TV" app. Open it with a file manager on the TV and allow "Install unknown apps" for that file manager.

The app then appears on the TV home screen as **IPTV Player**.

## Where to change things
| What | File |
|---|---|
| Xtream API calls, retries and stream URLs | `data/XtreamClient.kt` |
| User-Agent sent to the provider | `USER_AGENT` in `data/XtreamClient.kt` |
| Login, session and data loading | `ui/AppViewModel.kt` |
| Player, zapping, buffering and retries | `player/PlayerActivity.kt` |
| Colours and fonts | `ui/theme/Theme.kt` (fonts in `res/font/`) |
| Shared UI pieces (focus style, search, category list, posters) | `ui/Common.kt` |
| Screens | `ui/...` |
| App name | `res/values/strings.xml` |
| Banner and icon | `res/drawable/banner.xml`, `res/drawable/ic_launcher.xml` |
| CI build and releases | `.github/workflows/build-apk.yml` |

## Notes
- The password is stored in app-private storage (DataStore) on the TV. It is not encrypted.
- Release builds are signed with the debug key so you can install them straight away. Create your own keystore before giving the app to anyone else.
- The app is only a player. It contains no channels or playlists. The screenshots show a provider's channel names and logos.
- Fonts: [Barlow](https://github.com/jpt/barlow), SIL Open Font License.
