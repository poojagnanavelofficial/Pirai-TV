# Pirai TV

A movie and series browser for Android TV. Pick a landscape for your profile, find a film or series and resume its preview with the TV remote.

![Pirai on Android TV. Salt Moon is the first feature in the illustrated collection.](docs/screenshots/home.jpg)

Pirai takes its name from the Tamil word for a crescent moon. The crescent and play symbol rotate into place at launch. The same night sky appears behind the profile picker, where each viewer can choose a small landscape of their own.

**What plays** • Every Play button opens the [30-second Samplelib MP4](https://samplelib.com/mp4/sample-30s.mp4) in a native Media3 player. The video is the same for every title and episode. TMDB provides metadata and artwork.

## Try it

1. Open the project in Android Studio and run the **app** configuration on an Android TV device or emulator running Android 8.0 or later.
2. Choose **Add profile**, press OK on the name field, enter a name and choose a landscape. Save it and select the new profile.
3. On Home, move right to **Details** or **+ My List**. Move down to browse. Press Up from the feature to reach Search, Movies, TV Shows, My List or the profile switcher.
4. Play a sample for several seconds and press Back. Reopen it from **Continue Watching**. Switch profiles to check that the other viewer has a separate list and history.

A checkout builds without credentials. It opens an explicitly labelled **DEMO** collection of eight fictional stories with original artwork, including *Salt Moon* and *Blue Mountain Mail*. Search, profiles, lists, episode selection and the native player work in this mode. Browsing that collection is offline. Video still needs internet access.

For **live TMDB**, configure one developer credential before building. Viewers never need to sign in or enter a key. A configured build starts with live data. Choose **About Pirai** on the profile screen to switch collections, or open the illustrated collection if the service is unavailable.

## Screens from Android TV

These are 1280 × 720 captures from an Android TV emulator. Open any image to inspect it at full size.

| Choose a profile | Return to a preview |
| --- | --- |
| ![Local profile selection](docs/screenshots/profiles.jpg) | ![Live feature with Continue Watching](docs/screenshots/continue.jpg) |
| **Enter a name with the remote** | **Choose a landscape** |
| ![D-pad text entry](docs/screenshots/keyboard.jpg) | ![Create a profile](docs/screenshots/create.jpg) |
| **Discover by type, genre or rating** | **Search for a title** |
| ![Illustrated catalogue and filters](docs/screenshots/discover.jpg) | ![Search for Moon](docs/screenshots/search.jpg) |
| **Explore a series** | **Choose an episode** |
| ![The Last Signal and its seasons](docs/screenshots/series.jpg) | ![Episode selection in season two](docs/screenshots/episodes.jpg) |
| **Playback paused on a decoded frame** | **Audio tracks reported by the source** |
| ![Samplelib video in the native player](docs/screenshots/player.jpg) | ![Audio track selector showing English stereo](docs/screenshots/audio.jpg) |

## What you can do

- Create, rename and remove local profiles. Each has independent saved titles and up to 80 recent progress entries. Movies, series, seasons and episode numbers have distinct identities. Finishing the clip removes the resume point.
- Browse five featured picks, Continue Watching, Trending Today, Trending This Week, Latest Movies, Popular Movies, Popular TV Shows, Ongoing Shows, Airing Today, Upcoming Movies, Top Rated Movies, Top Rated TV Shows, Genres, Recommendations and My List. The latest movie row uses TMDB’s now-playing feed. Ongoing Shows uses its on-the-air feed.
- Search by title and combine media type, genre and minimum rating. See posters, backdrops, release or first air dates, ratings, synopsis, runtime or season count, cast and recommendations. Open a season to browse episode names, dates, stills and summaries where available.
- Follow the lime focus outline across a dark landscape layout. A built-in keyboard handles D-pad entry. Each row remembers its place when you open a title and return.
- Watch in fullscreen with play, pause, seek, replay, progress, resume and a track selector. Loading, empty, unavailable and retry states are part of the app.

## Developer setup

Use JDK 17, Android SDK Platform 35, Build Tools 35.0.0, Android SDK Platform-Tools and an Android Studio version compatible with Android Gradle Plugin 8.9.2. The Gradle 8.11.1 wrapper is included. Set `ANDROID_HOME` or let Android Studio write the local SDK path. The first build needs access to Google Maven, Maven Central and the Gradle distribution service.

```sh
git clone https://github.com/poojagnanavelofficial/Pirai-TV.git
cd Pirai-TV
```

### Connect TMDB

1. Sign in at [TMDB API settings](https://www.themoviedb.org/settings/api) and register for the appropriate API access. See [TMDB application authentication](https://developer.themoviedb.org/docs/authentication-application).
2. Keep any existing `sdk.dir` line. Add the following property to `local.properties` beside `settings.gradle`. Replace the example with your raw API Read Access Token or v3 API key. Omit quotation marks and the Bearer prefix.

```properties
TMDB_TOKEN=replace_with_your_own_credential
```

3. Sync Gradle and rebuild. Alternatively, set the `TMDB_TOKEN` environment variable on the build machine. It takes precedence over the local property. Omit both to use the illustrated demo.

**Keep configured builds private.** The credential is compiled into BuildConfig and can be recovered from an APK. The repository excludes local configuration, APKs, signing keys and build products. Use a controlled backend for credentials before distributing a public production build.

### Build and install

Create a landscape Android TV virtual device in Device Manager or connect a TV with USB or wireless debugging enabled. Use a system image matching your host CPU. On an Apple silicon Mac, use an ARM64 TV image when available. In Android Studio, select the TV and run **app**, or run the following from the repository root.

```sh
./gradlew :app:assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n in.pirai.tv/.MainActivity
```

On Windows use `gradlew.bat`. If a downloaded archive lost executable permissions, run `chmod +x gradlew`. For multiple devices, pass `adb -s DEVICE_SERIAL` to select a target. Pirai appears in the TV launcher. It requires Leanback and has no phone launcher icon.

### Remote controls

| Screen | Remote input | Action |
| --- | --- | --- |
| Browse | Up / Down | Move between rows or reach the navigation bar |
| Browse | Left / Right | Move through a row or choose a featured arrow |
| Browse | OK | Open or activate the focused control |
| Name or search | OK | Open the on-screen keyboard |
| Keyboard | Arrows, OK, Done or Search | Enter text and submit. Back cancels entry |
| Player | OK or Play/Pause | Toggle playback, retry an error or replay after completion |
| Player | Left / Right | Seek back or ahead five seconds while Play is focused |
| Player | Down, then OK | Open audio selection. Up or Left returns to Play |
| Player | Back | Save progress and return to the previous screen |

## Implementation

| Part | Design |
| --- | --- |
| Android | Java 17, native Views, Canvas paths, drawables and property animations. Minimum API 26, compile and target API 35. Dark theme only |
| Navigation | [Board](app/src/main/java/in/pirai/tv/Board.java) tracks focus by logical row. [Scene](app/src/main/java/in/pirai/tv/Scene.java) binds content and rejects callbacks from screens that have been left |
| Catalogue | [Catalog](app/src/main/java/in/pirai/tv/Catalog.java) uses HTTPS, Android JSON, timeouts and a bounded ten-minute in-memory response cache. [Art](app/src/main/java/in/pirai/tv/Art.java) loads images off the UI thread and shares a 28 MiB bitmap cache |
| Local data | [Profiles](app/src/main/java/in/pirai/tv/Profiles.java) and [Shelf](app/src/main/java/in/pirai/tv/Shelf.java) use private SharedPreferences with a stable identifier per viewer. Clearing app storage removes the data |
| Video | [PlayerActivity](app/src/main/java/in/pirai/tv/PlayerActivity.java) uses AndroidX Media3 ExoPlayer 1.6.1 and a SurfaceView. It streams directly over HTTPS without a browser or embedded web content |
| Tests | [JUnit 4.13.2 and JVM JSON fixtures](app/src/test/java/in/pirai/tv) cover response parsing, filters, seasons, profile isolation, storage limits and progress restoration |

## Verification

[Read the emulator log excerpt and repeat the remote checks](docs/verification.md).

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
# With TMDB configured, force the optional network test to run
PIRAI_LIVE_TEST=1 ./gradlew :app:testDebugUnitTest --rerun-tasks
```

- The configured debug build passed 11 tests including live requests across all ten feeds, movie and TV search, filtered discovery, details, credits, artwork paths, recommendations and season episodes.
- A separate checkout without a credential built successfully. Ten tests passed and the opt-in live test was skipped.
- The app ran on the Android SDK’s Android TV API 28 x86 emulator at 1280 × 720 using software emulation. D-pad checks covered profile creation and selection, a rename, live Home and saved progress surviving a relaunch.
- ExoPlayer fetched the MP4 directly, rendered a video frame and reported 30,465 ms. After pausing at 696 ms and moving forward five seconds, playback reported ready at 5,696 ms. The saved position appeared on Home as **Resume 0:05** after reopening the profile. A separate check on the final APK resumed *Salt Moon* from Continue Watching at the saved 812 ms mark.

### Limitations and remaining checks

- The emulator ran from the Android SDK command line. The Android Studio GUI and a physical television were unavailable for testing. The recorded five-second seek took almost five minutes to decode under software emulation. Smooth playback, sustained frame rate, audible output and a full uninterrupted run on a TV remain unverified.
- The reference file contains 1920 × 1080 H.264 video and one AAC stereo track labelled English. The selector lists supported tracks. Switching between multiple languages cannot be tested on this file.
- Live results and imagery depend on TMDB and the network. The interface and metadata requests use English. Text search reads the first page, plus a second page when filtering by genre or rating. A season displays up to 24 episodes per page, with Previous and Next for longer seasons.
- This is a development build for Android TV. The local profiles separate viewing preferences on a shared TV and have no sign-in or PIN protection.

## Credits

<img src="app/src/main/res/drawable-nodpi/tmdb.png" alt="TMDB" width="140">

This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.

Live metadata and artwork are supplied by [The Movie Database](https://www.themoviedb.org/). [Samplelib](https://samplelib.com/) provides the playback test file. The illustrated collection uses fictional titles and cast with artwork generated for Pirai. The [launcher artwork](design/pirai.svg) and the app’s landscape icons are included in this project.
